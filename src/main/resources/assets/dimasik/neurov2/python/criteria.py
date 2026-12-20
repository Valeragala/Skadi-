"""New2-only losses and measurements. Old train.py does not import this module.

All runtime statistics use 20 Hz, rounded mouse counts with carried residuals.
Training uses a straight-through derivative for rounding; diagnostics use the
actual rounded values. No synthetic noise or amplification is applied to steps.
"""
import math
import torch
from torch.nn import functional as F

HZ = 20.0
OBJECTIVE = "human_criteria_v1"


def quantize(action, residual, quantum, differentiable=True):
    accumulated = action / quantum + residual
    # Java Math.round is floor(x + 0.5), whereas torch.round uses ties-to-even.
    rounded = torch.floor(accumulated + 0.5)
    counts = accumulated + (rounded - accumulated).detach() if differentiable else rounded
    return counts * quantum, accumulated - counts


def soft_entropy(action):
    centers = action.new_tensor([i * 0.1 for i in range(-16, 17)])
    bounded = action.clamp(-1.6, 1.6)
    probability = torch.softmax(-((bounded.unsqueeze(-1) - centers) / 0.075).square(), -1).mean(dim=-2)
    return -(probability * probability.clamp_min(1e-9).log2()).sum(-1)


def features(action):
    """B,T,2 -> per-window spectrum, ACF and entropy. No concatenated resets."""
    centered = action - action.mean(1, keepdim=True)
    window = torch.hann_window(action.shape[1], periodic=False, device=action.device, dtype=action.dtype)
    spectrum = torch.fft.rfft(centered * window[None, :, None], dim=1).abs().square()
    frequency = torch.fft.rfftfreq(action.shape[1], 1 / HZ, device=action.device)
    selected = (frequency >= 0.5) & (frequency <= 9.5)
    log_power = (spectrum[:, selected] + 1e-8).log()
    log_frequency = frequency[selected].log()
    log_frequency = log_frequency - log_frequency.mean()
    slope = (log_power * log_frequency[None, :, None]).sum(1) / log_frequency.square().sum().clamp_min(1e-8)
    shape = log_power - log_power.mean(1, keepdim=True)
    # Local floor estimates from neighbouring bins; frequency boundaries are excluded.
    power = spectrum.transpose(1, 2)
    floor = F.avg_pool1d(power, 9, stride=1, padding=4).clamp_min(1e-8)
    peak = (10 / math.log(10) * (power.clamp_min(1e-8) / floor).log())[:, :, 3:-3].amax(-1)
    variance = centered.square().sum(1).clamp_min(1e-7)
    lags = min(20, action.shape[1] // 4)
    acf = torch.stack([(centered[:, lag:] * centered[:, :-lag]).sum(1) / variance for lag in range(1, lags + 1)], 1)
    entropy = soft_entropy(action.transpose(1, 2))
    return {"shape": shape, "slope": slope, "peak_db": peak, "acf": acf, "entropy": entropy}


def statistical_loss(generated, recorded, entropy_band):
    actual, reference = features(generated), features(recorded)
    loss = 0.05 * F.smooth_l1_loss(actual["shape"], reference["shape"])
    loss = loss + 0.25 * F.smooth_l1_loss(actual["acf"], reference["acf"])
    loss = loss + 0.1 * F.smooth_l1_loss(actual["entropy"], reference["entropy"])
    # Match the user's vertical marginal including its tails, rather than replacing it
    # with a white Gaussian perturbation or maximising variance/entropy.
    quantiles = generated.new_tensor([0.01, 0.05, 0.25, 0.5, 0.75, 0.95, 0.99])
    loss = loss + 0.05 * F.smooth_l1_loss(torch.quantile(generated[:, :, 1], quantiles, dim=1),
                                        torch.quantile(recorded[:, :, 1], quantiles, dim=1))
    low, high = entropy_band
    loss = loss + 0.1 * (F.relu(low - actual["entropy"]).square() + F.relu(actual["entropy"] - high).square()).mean()
    # Requested targets are soft constraints, not fabricated acceptance guarantees.
    loss = loss + 0.025 * (F.relu(-1.2 - actual["slope"]).square() + F.relu(actual["slope"] + 0.8).square()).mean()
    loss = loss + 0.005 * F.relu(actual["peak_db"] - 6).square().mean()
    acf = actual["acf"]
    loss = loss + 0.025 * (F.relu(-acf).square().mean() + F.relu(acf[:, 1:] - acf[:, :-1]).square().mean())
    # Differentiable event-rate surrogate; the independent report uses hard sign events and KS.
    soft_sign = torch.tanh(generated / 0.15)
    reversal = F.relu(-soft_sign[:, 1:] * soft_sign[:, :-1])
    loss = loss + 0.01 * (reversal.mean((1, 2)) * HZ - 0.3).square().mean()
    return loss


def closed_loop(network, x, y, quantum, base, differentiable=True):
    """Self-fed replay from a sequence boundary, with residual quantisation."""
    scale = x.new_tensor([30., 20.])
    angle_scale = x.new_tensor([180., 90.])
    limits = x.new_tensor([40., 25.])
    state = x.new_zeros((len(x), network.hidden))
    drift = x.new_zeros((len(x), 2))
    residual = torch.zeros_like(drift)
    previous = None
    actions, recorded, tracking = [], [], []
    for tick in range(x.shape[1]):
        observation = x[:, tick]
        error = observation[:, :2] + drift / angle_scale
        inputs = torch.cat(((error[:, :1] + 1).remainder(2) - 1, error[:, 1:],
                            observation[:, 2:4] if previous is None else previous / scale, observation[:, 4:]), 1)
        prediction, state = network.step(inputs, state)
        action = (base.mean_action(prediction) * scale).clamp(-limits, limits)
        action, residual = quantize(action, residual, quantum, differentiable)
        demonstration = y[:, tick] * scale
        tracking.append(F.smooth_l1_loss((drift + demonstration - action) / 10, torch.zeros_like(drift), reduction="none").mean(1))
        drift = drift + demonstration - action
        previous = action
        actions.append(action); recorded.append(demonstration)
    return torch.stack(actions, 1), torch.stack(recorded, 1), torch.stack(tracking, 1)


def fixed_target(network, prototypes, quantum, base, ticks=64, differentiable=True):
    """A separate reach benchmark; recorded context supplies width/distance, never acceptance labels."""
    n = len(prototypes)
    degrees = torch.linspace(20, 100, n, device=prototypes.device)
    signs = torch.where(torch.arange(n, device=prototypes.device) % 2 == 0, 1., -1.)
    goal = torch.stack((degrees * signs, degrees * 0.2), 1)
    position = torch.zeros_like(goal); previous = torch.zeros_like(goal); residual = torch.zeros_like(goal)
    state = prototypes.new_zeros((n, network.hidden))
    scale = prototypes.new_tensor([30., 20.]); angles = prototypes.new_tensor([180., 90.])
    limits = prototypes.new_tensor([40., 25.])
    distances = goal.square().sum(1).sqrt()
    projections = []
    for _ in range(ticks):
        observation = prototypes.clone()
        observation[:, :2] = (goal - position) / angles
        observation[:, 2:4] = previous / scale
        observation[:, 7:11] = 0  # Stationary relative target.
        observation[:, 22:24] = 0
        prediction, state = network.step(observation, state)
        previous, residual = quantize((base.mean_action(prediction) * scale).clamp(-limits, limits), residual, quantum, differentiable)
        position = position + previous
        projections.append((position * goal).sum(1) / distances.square())
    projection = torch.stack(projections, 1)
    overshoot = projection.amax(1) - 1
    loss = (F.relu(0.03 - overshoot).square() + F.relu(overshoot - 0.1).square()).mean()
    loss = loss + 0.1 * ((position - goal) / distances[:, None]).square().mean()
    # Fitts-derived underdamped reach shape is an auxiliary constraint. The main
    # imitation loss still comes from the user's real trajectory.
    distance_blocks = (prototypes[:, 6] * 8).clamp_min(0.1)
    width = torch.rad2deg(2 * torch.atan((prototypes[:, 17] * 4).clamp_min(0.01) / (2 * distance_blocks)))
    duration = 0.09 + 0.14 * torch.log2((2 * distances / width).clamp_min(1))
    omega = 2 * math.pi / duration
    t = torch.arange(1, ticks + 1, device=prototypes.device) / HZ
    damping = 0.72
    damped = omega[:, None] * math.sqrt(1 - damping * damping)
    expected = 1 - torch.exp(-damping * omega[:, None] * t) * (
        torch.cos(damped * t) + damping / math.sqrt(1 - damping * damping) * torch.sin(damped * t))
    loss = loss + 0.1 * F.smooth_l1_loss(projection, expected)
    return loss, overshoot, (position - goal).norm(dim=1)


def entropy_reference(sequences):
    values = []
    for _, y in sequences:
        for start in range(0, len(y) - 63, 64):
            degrees = y[start:start + 64] * y.new_tensor([30., 20.])
            values.append(soft_entropy(degrees.T).detach())
    if not values:
        raise ValueError("New2 needs continuous segments of at least 64 ticks (3.2 seconds)")
    entropy = torch.stack(values)
    return float(torch.quantile(entropy, 0.1)), float(torch.quantile(entropy, 0.9))


def ks_intervals(counts):
    # A direction event reverses a nonzero quantised axis. Zero counts do not invent events.
    events, previous = [], [0, 0]
    for tick, row in enumerate(counts):
        changed = False
        for axis, count in enumerate(row):
            sign = 1 if count > 0 else -1 if count < 0 else 0
            if sign:
                changed |= previous[axis] != 0 and sign != previous[axis]
                previous[axis] = sign
        if changed:
            events.append(tick / HZ)
    intervals = sorted(b - a for a, b in zip(events, events[1:]))
    if len(intervals) < 8:
        return {"intervals": len(intervals), "status": "NOT_ASSESSED", "reason": "fewer than 8 direction intervals"}
    n = len(intervals)
    d = max(max((i + 1) / n - (1 - math.exp(-0.3 * t)), 1 - math.exp(-0.3 * t) - i / n) for i, t in enumerate(intervals))
    z = (math.sqrt(n) + 0.12 + 0.11 / math.sqrt(n)) * d
    p = max(0., min(1., sum((2 if k % 2 else -2) * math.exp(-2 * k * k * z * z) for k in range(1, 200))))
    return {"intervals": n, "ks_d": d, "p_approx": p, "status": "PASS" if p > 0.05 else "FAIL",
            "note": "20 Hz event times are discrete; continuous-exponential KS p is approximate"}


@torch.no_grad()
def measurements(network, sequences, quantum, base, band, device, max_windows=32):
    windows = [(x[i:i + 128], y[i:i + 128]) for x, y in sequences for i in range(0, len(x) - 63, 128)]
    if len(windows) > max_windows:
        windows = [windows[i * len(windows) // max_windows] for i in range(max_windows)]
    measured, references, losses, gcds, intervals = [], [], [], [0, 0], []
    for x, y in windows:
        action, recorded, tracking = closed_loop(network, x[None].to(device), y[None].to(device), quantum, base, False)
        measured.append(features(action)); references.append(features(recorded))
        losses.append(float(statistical_loss(action, recorded, band) + tracking.mean()))
        counts = torch.floor(action[0].cpu() / quantum + 0.5).to(torch.int64).tolist()
        for row in counts:
            for axis in range(2): gcds[axis] = math.gcd(gcds[axis], abs(row[axis]))
        intervals.append(ks_intervals(counts))
    if not measured:
        raise ValueError("New2 validation requires a continuous 64-tick segment")
    # Valid tail windows can have 64..127 ticks and therefore fewer ACF lags.
    # Average only lags supported by every window; never pad missing lags with zeros
    # or join unrelated sequences just to make their tensors the same shape.
    common_lags = min(m["acf"].shape[1] for m in measured)
    axes = []
    for axis in range(2):
        slopes = torch.cat([m["slope"][:, axis].cpu() for m in measured])
        peaks = torch.cat([m["peak_db"][:, axis].cpu() for m in measured])
        entropy = torch.cat([m["entropy"][:, axis].cpu() for m in measured])
        acf = torch.cat([m["acf"][:, :common_lags, axis].cpu() for m in measured]).mean(0)
        decay = bool((acf >= -0.05).all() and (acf[1:] <= acf[:-1] + 0.05).all())
        slope = float(slopes.mean()); peak = float(peaks.max()); ent = float(entropy.mean())
        axes.append({"axis": "yaw" if axis == 0 else "pitch", "slope": slope,
                     "slope_status": "PASS" if -1.2 <= slope <= -0.8 else "FAIL",
                     "peak_db": peak, "peak_status": "PASS" if peak <= 6 else "FAIL",
                     "acf": acf.tolist(), "acf_status": "PASS" if decay else "FAIL",
                     "entropy_soft_bits": ent, "entropy_status": "PASS" if band[0] <= ent <= band[1] else "FAIL",
                     "gcd": gcds[axis], "gcd_status": "PASS" if gcds[axis] == 1 else "FAIL"})
    return {"windows": len(windows), "acf_common_lags": common_lags,
            "score": sum(losses) / len(losses), "axes": axes,
            "direction_intervals_by_sequence": intervals,
            "frequency_band_hz": [0.5, 9.5], "requested_30hz_status": "NOT_ASSESSABLE_AT_20HZ",
            "method": "per-sequence Hann periodogram, local 9-bin mean peak-floor proxy; soft histogram entropy",
            "note": "Short-window proxies guide selection. Use live Welch report on longer trajectories for acceptance."}
