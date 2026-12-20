"""Train Skadi's v2 GRU with PyTorch; export weights for native Java inference.

The reset gate is applied BEFORE the recurrent candidate matrix, matching NeuroGRU.java.
torch.nn.GRU uses a different convention and its weights cannot be substituted directly.
"""
from __future__ import annotations

import argparse
import copy
import json
import math
import os
from pathlib import Path
import random
import struct
import sys
import tempfile
import time

# Required for deterministic CUDA matrix operations; has no effect on the default CPU installation.
os.environ.setdefault("CUBLAS_WORKSPACE_CONFIG", ":4096:8")

try:
    import torch
    from torch import nn
except ImportError:
    print("NEURO ERROR: PyTorch is missing. Run setup.ps1 in this folder first.", flush=True)
    raise SystemExit(2)

INPUTS, MAX_SAMPLES, MIN_SEQUENCE, MIN_SAMPLES = 22, 200_000, 8, 16
HEADER = (0x534E4149, 4, INPUTS, 2)
SAMPLE = struct.Struct(f">{INPUTS + 2}fB")
PARAMETERS = ("wz", "uz", "bz", "wr", "ur", "br", "wn", "un", "bn", "wo", "bo")


def announce(message: str) -> None:
    print("NEURO " + message, flush=True)


def read_samples(path: Path):
    size = path.stat().st_size
    if size < 16 or size > 16 + MAX_SAMPLES * SAMPLE.size:
        raise ValueError("Invalid sample file size")
    data = path.read_bytes()
    if struct.unpack_from(">4i", data) != HEADER:
        raise ValueError("Incompatible recording: NeuroV2 MDN format 4 is required; record again")
    if (len(data) - 16) % SAMPLE.size:
        raise ValueError("Incomplete sample at end of file; stop/reopen the recorder before training")
    sequences, current = [], []
    count = (len(data) - 16) // SAMPLE.size
    for index, row in enumerate(SAMPLE.iter_unpack(data[16:])):
        features, yaw, pitch, start = row[:INPUTS], row[INPUTS], row[INPUTS + 1], row[INPUTS + 2]
        if (any(not math.isfinite(v) or abs(v) > 100 for v in features)
                or not math.isfinite(yaw) or abs(yaw) > 90
                or not math.isfinite(pitch) or abs(pitch) > 60 or start not in (0, 1)):
            raise ValueError(f"Invalid sample {index}")
        if start and current:
            sequences.append(current)
            current = []
        current.append((features, (yaw / 30, pitch / 20)))
    if current:
        sequences.append(current)
    sequences = [s for s in sequences if len(s) >= MIN_SEQUENCE]
    return sequences, count


FRAME_HEADER = (0x534E4652, 4, INPUTS, 2)
FRAME = struct.Struct(f">{INPUTS + 2}fBq")
HALF_TICK = 25_000_000


def frame_sequences(points, attacks=None):
    """Two 20 Hz views, 25 ms apart. Keep them paired until after the chronological split."""
    def step(i, first):
        features, yaw, pitch = points[i]
        dy, dp = points[i + 2][1] - yaw, points[i + 2][2] - pitch
        if abs(dy) > 90 or abs(dp) > 60:
            return None
        x = list(features)
        x[2] = 0 if first else max(-3, min(3, (yaw - points[i - 2][1]) / 30))
        x[3] = 0 if first else max(-3, min(3, (pitch - points[i - 2][2]) / 20))
        return tuple(x), (dy / 30, dp / 20)

    rows = []
    for i in range(0, len(points) - 2, 2):
        regular = step(i, not rows)
        shifted = step(i + 1, not rows) if i + 3 < len(points) else None
        if regular is None or (shifted is None and i + 3 < len(points)):
            if rows:
                yield rows
            rows = []
        else:
            row = (*regular, shifted)
            if attacks is not None:
                row += (int(i // 2 in attacks),)
            rows.append(row)
    if rows:
        yield rows


def frame_point(features, yaw, pitch, dy, dp, target_dyaw=0.0, target_dpitch=0.0):
    # Advance both the observed view and the target direction to the grid point.
    x = list(features)
    x[0] = ((x[0] * 180 - dy + target_dyaw + 180) % 360 - 180) / 180
    x[1] = max(-2, min(2, x[1] + (target_dpitch - dp) / 90))
    return x, yaw + dy, pitch + dp


def read_frame_part(path, with_attacks=False):
    sequences, points = [], []
    previous_end = next_grid = 0
    yaw = pitch = 0.0
    endpoint = None
    attacks = None
    sequence_start = 0

    def finish():
        if endpoint is not None and next_grid == previous_end:
            points.append(endpoint)
        sequences.extend(frame_sequences(points, attacks))
        points.clear()
        if attacks is not None:
            attacks.clear()

    with path.open("rb") as stream:
        header = stream.read(16)
        if not header:
            return []
        if with_attacks and header == struct.pack(">4i", FRAME_HEADER[0], 5, INPUTS, 2):
            attacks = set()
        elif header != struct.pack(">4i", *FRAME_HEADER):
            raise ValueError(f"Incompatible .frames: NeuroV2 format 4 with 22 features required: {path}")
        data = stream.read(FRAME.size)
        while data:
            if len(data) != FRAME.size:
                announce(f"Skipping incomplete final frame in {path.name}")
                break
            next_data = stream.read(FRAME.size)
            *features, dy, dp, flags, end = FRAME.unpack(data)
            start = flags & 1
            interval = end - previous_end
            if (not 0 < interval < 250_000_000 or flags > (3 if attacks is not None else 1)
                    or not all(math.isfinite(v) and abs(v) <= 100 for v in features)
                    or not abs(dy) <= 90 or not abs(dp) <= 60):
                raise ValueError(f"Invalid frame in {path} at byte {stream.tell() - FRAME.size}")
            if start:
                finish()
                next_grid = previous_end
                sequence_start = previous_end
                yaw = pitch = 0.0
            if flags & 2:
                # A click at exactly 50 ms closes the first action, not the second.
                attacks.add((end - sequence_start - 1) // (2 * HALF_TICK))
            target_dyaw = target_dpitch = 0.0
            if len(next_data) == FRAME.size:
                following = FRAME.unpack(next_data)
                if not (following[INPUTS + 2] & 1):
                    # Recover the target's change of direction from consecutive errors
                    # and the observed view movement. Never interpolate across a reset.
                    target_dyaw = ((following[0] * 180 - features[0] * 180 + dy + 180) % 360) - 180
                    target_dpitch = (following[1] - features[1]) * 90 + dp
            while next_grid < end:
                fraction = (next_grid - previous_end) / interval
                points.append(frame_point(features, yaw, pitch, fraction * dy, fraction * dp,
                                          fraction * target_dyaw, fraction * target_dpitch))
                next_grid += HALF_TICK
            endpoint = frame_point(features, yaw, pitch, dy, dp, target_dyaw, target_dpitch)
            yaw += dy
            pitch += dp
            previous_end = end
            data = next_data
    finish()
    return sequences


def read_recording(path, with_attacks=False):
    if not path.is_dir():
        return read_samples(path)
    legacy = path.with_suffix(".samples")
    sequences, count = read_samples(legacy) if legacy.exists() and legacy.stat().st_size else ([], 0)
    for part in sorted(path.glob("part-" + "[0-9]" * 8 + ".frames")):
        for sequence in read_frame_part(part, with_attacks):
            count += len(sequence)
            if len(sequence) >= MIN_SEQUENCE:
                sequences.append(sequence)
        if count > MAX_SAMPLES:
            raise ValueError(f"Profile exceeds {MAX_SAMPLES} runtime steps; start a new recording")
    return sequences, count


def runtime_sequences(sequences, augment):
    result = []
    for sequence in sequences:
        if len(sequence[0]) == 2:
            result.append(sequence)
            continue
        result.append([row[:2] for row in sequence])
        # An offset pair's last half-tick could be inside validation when a sequence was split.
        if augment and len(sequence) - 1 >= MIN_SEQUENCE:
            result.append([row[2] for row in sequence[:-1]])
    return result


def split_sequences(sequences):
    usable = sum(map(len, sequences))
    if usable < MIN_SAMPLES:
        raise ValueError(f"Need {MIN_SAMPLES} usable samples in sequences of at least 8 ticks; found {usable}")
    remaining = usable * 4 // 5
    training, validation = [], []
    for sequence in sequences:
        if remaining >= len(sequence):
            training.append(sequence)
        elif remaining <= 0:
            validation.append(sequence)
        else:
            cut = remaining
            if len(sequence) >= 2 * MIN_SEQUENCE:
                cut = max(MIN_SEQUENCE, min(cut, len(sequence) - MIN_SEQUENCE))
            elif cut < MIN_SEQUENCE:
                cut = 0
            elif len(sequence) - cut < MIN_SEQUENCE:
                cut = len(sequence)
            if cut:
                training.append(sequence[:cut])
            if cut < len(sequence):
                validation.append(sequence[cut:])
        remaining -= len(sequence)
    if not training or not validation:
        raise ValueError("Not enough independent validation data")
    # Test movement in angular units, as the Java trainer does.
    moving = sum(abs(row[1][0]) * 30 + abs(row[1][1]) * 20 > .02 for s in training for row in s)
    if moving < 1:
        raise ValueError("Too few manual movements in the training split")
    return training, validation


# Recordings retain the 22 original columns. Model v5 adds causal angular motion.
MODEL_INPUTS = 24


def motion_features(sequence):
    previous = None
    for x, y in sequence:
        dy = dp = 0.
        if previous is not None:
            dy = ((x[0] - previous[0]) * 180 + x[2] * 30 + 180) % 360 - 180
            dp = (x[1] - previous[1]) * 90 + x[3] * 20
        yield (*x, max(-3., min(3., dy / 30)), max(-3., min(3., dp / 20))), y
        previous = x


class CompatibleGRU(nn.Module):
    def __init__(self, hidden=32):
        super().__init__()
        self.hidden = hidden
        for gate in ("z", "r", "n"):
            for prefix, shape in (("w", (MODEL_INPUTS, hidden)), ("u", (hidden, hidden)), ("b", (hidden,))):
                parameter = nn.Parameter(torch.zeros(shape))
                if prefix != "b":
                    nn.init.xavier_uniform_(parameter)
                setattr(self, prefix + gate, parameter)
        self.wo = nn.Parameter(torch.empty(hidden, 15))
        nn.init.xavier_uniform_(self.wo)
        self.bo = nn.Parameter(torch.zeros(15))

    def step(self, x, state):
        angles = torch.stack((x[:, 0] * 6, x[:, 1] * 4.5), dim=1).clamp(-4, 4)
        x = torch.cat((angles, x[:, 2:]), dim=1)
        z = torch.sigmoid(x @ self.wz + state @ self.uz + self.bz)
        r = torch.sigmoid(x @ self.wr + state @ self.ur + self.br)
        candidate = torch.tanh(x @ self.wn + (r * state) @ self.un + self.bn)
        state = (1 - z) * state + z * candidate
        return state @ self.wo + self.bo, state

    def forward(self, x, state=None):
        if state is None:
            state = x.new_zeros((x.shape[0], self.hidden))
        outputs = []
        for tick in x.unbind(dim=1):
            out, state = self.step(tick, state)
            outputs.append(out)
        return torch.stack(outputs, dim=1), state


def nll(prediction, target):
    components = prediction.reshape(*prediction.shape[:-1], 3, 5)
    logits = components[..., 0].log_softmax(dim=-1)
    mean = components[..., 1:3]
    log_sigma = components[..., 3:5].clamp(-4, -0.5)
    residual = (mean - target.unsqueeze(-2)) * torch.exp(-log_sigma)
    component_nll = (.5 * residual.square() + log_sigma).sum(dim=-1)
    return -torch.logsumexp(logits - component_nll, dim=-1)


def mean_action(prediction):
    components = prediction.reshape(-1, 3, 5)
    return (components[..., 0].softmax(-1).unsqueeze(-1) * components[..., 1:3]).sum(1)


def tensor_sequence(sequence):
    return (torch.tensor([x for x, _ in sequence], dtype=torch.float32),
            torch.tensor([y for _, y in sequence], dtype=torch.float32))


def windows(sequences):
    result = []
    for sequence in sequences:
        for start in range(0, len(sequence) - MIN_SEQUENCE + 1, 16):
            result.append((sequence, start))
    # Same deterministic coverage cap as the built-in Java trainer.
    if len(result) > 4000:
        result = [result[i * len(result) // 4000] for i in range(4000)]
    windows_with_context = []
    for sequence, start in result:
        begin = max(0, start - 16)
        xs, ys = tensor_sequence(sequence[begin:start + 32])
        windows_with_context.append((xs, ys, start - begin))
    return windows_with_context


def batch(windows_, device):
    length = max(len(window[0]) for window in windows_)
    x = torch.zeros(len(windows_), length, MODEL_INPUTS, device=device)
    y = torch.zeros(len(windows_), length, 2, device=device)
    mask = torch.zeros(len(windows_), length, device=device)
    for i, (xs, ys, context) in enumerate(windows_):
        x[i, :len(xs)] = xs.to(device)
        y[i, :len(xs)] = ys.to(device)
        mask[i, context:len(xs)] = 1
    return x, y, mask


@torch.no_grad()
def validation_error(network, sequences, device):
    total, steps = 0.0, 0
    network.eval()
    for xs, ys in sequences:
        state = None
        # Preserve state for the entire sequence; chunking only bounds allocations.
        for start in range(0, len(xs), 256):
            x = xs[start:start + 256].unsqueeze(0).to(device)
            y = ys[start:start + 256].unsqueeze(0).to(device)
            output, state = network(x, state)
            total += nll(output, y).double().sum().item()
            steps += x.shape[1]
    error = total / steps
    if not math.isfinite(error):
        raise ValueError("Non-finite validation loss")
    return error


def baseline_error(training, validation):
    labels = torch.tensor([y for s in training for _, y in s], dtype=torch.float64)
    mean = labels.mean(dim=0)
    log_sigma = .5 * labels.var(dim=0, correction=0).clamp_min(1e-12).log()
    prediction = torch.cat((torch.zeros(1, dtype=mean.dtype), mean, log_sigma)).repeat(3)
    total, steps = 0.0, 0
    for _, labels in validation:
        total += nll(prediction, labels.double()).sum().item()
        steps += len(labels)
    return total / steps


def trajectory_loss(network, x, y, mask, feedback, horizon=16):
    """Replay contiguous actions and penalize departure from the recorded view."""
    scale = x.new_tensor([30., 20.])
    angle_scale = x.new_tensor([180., 90.])
    limits = x.new_tensor([40., 25.])
    # Each training window contains at least MIN_SEQUENCE real samples.
    context = mask.argmax(dim=1)
    length = mask.sum(1).long()
    horizon = min(horizon, int(length.min().item()))
    offsets = context + (torch.rand(len(x), device=x.device) * (length - horizon + 1)).long()
    rows = torch.arange(len(x), device=x.device)
    state = x.new_zeros((len(x), network.hidden))
    with torch.no_grad():
        for tick in range(int(offsets.max().item())):
            _, warmed = network.step(x[:, tick], state)
            state = torch.where((offsets > tick).unsqueeze(1), warmed, state)
    drift = x.new_zeros((len(x), 2))
    previous = None
    penalties = []
    for tick in range(horizon):
        features = x[rows, offsets + tick]
        error = features[:, :2] + drift / angle_scale
        yaw = (error[:, :1] + 1).remainder(2) - 1
        history = features[:, 2:4] if previous is None else previous / scale
        inputs = torch.cat((yaw, error[:, 1:], history, features[:, 4:]), dim=1)
        out, state = network.step(inputs, state)
        action = (mean_action(out) * scale).clamp(-limits, limits)
        recorded = y[rows, offsets + tick] * scale
        deviation = drift + recorded - action
        penalties.append(torch.nn.functional.smooth_l1_loss(deviation / 10., torch.zeros_like(drift)))
        # Restart from the demonstration on teacher-forced steps.
        use_model = torch.rand((len(x), 1), device=x.device) < feedback
        previous = torch.where(use_model, action, recorded)
        drift = torch.where(use_model, deviation, torch.zeros_like(drift))
    return torch.stack(penalties).mean()


@torch.no_grad()
def rollout_diagnostics(network, validation, device, horizon=16, max_windows=512):
    """Offline trajectory replay, not a hit-rate or a substitute for testing in game.

    Reconstruct recorded target angular motion and feed the model its own previous
    actions. All other observations follow the held-out demonstration. This only
    approximates deployment: it cannot model hitboxes, quantization or reactions.
    """
    clips = [(xs[i:i + horizon], ys[i:i + horizon]) for xs, ys in validation
             for i in range(0, len(xs) - horizon + 1, horizon)]
    if not clips:
        return rollout_diagnostics(network, validation, device, 8, max_windows) if horizon > 8 else None
    if len(clips) > max_windows:
        clips = [clips[i * len(clips) // max_windows] for i in range(max_windows)]
    x = torch.stack([a for a, _ in clips]).to(device)
    y = torch.stack([b for _, b in clips]).to(device)
    angle_scale = x.new_tensor([180., 90.])
    action_scale = x.new_tensor([30., 20.])
    limits = x.new_tensor([40., 25.])
    state = x.new_zeros((len(clips), network.hidden))
    drift = x.new_zeros((len(clips), 2))
    total = x.new_zeros(2)
    previous = None
    network.eval()
    for tick in range(horizon):
        inputs = x[:, tick].clone()
        inputs[:, :2] += drift / angle_scale
        inputs[:, 0] = (inputs[:, 0] + 1).remainder(2) - 1
        if previous is not None:
            inputs[:, 2:4] = previous / action_scale
        total += (inputs[:, :2] * angle_scale).abs().sum(dim=0)
        prediction, state = network.step(inputs, state)
        previous = (mean_action(prediction) * action_scale).clamp(-limits, limits)
        drift += y[:, tick] * action_scale - previous
    mean = (total / (len(clips) * horizon)).cpu().tolist()
    return {"windows": len(clips), "horizon_ticks": horizon,
            "mean_abs_yaw_deg": mean[0], "mean_abs_pitch_deg": mean[1]}


def atomic_write(path: Path, data: bytes):
    path.parent.mkdir(parents=True, exist_ok=True)
    name = None
    try:
        with tempfile.NamedTemporaryFile(dir=path.parent, prefix="neuro-", suffix=".tmp", delete=False) as stream:
            name = stream.name
            stream.write(data)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(name, path)
    finally:
        if name and os.path.exists(name):
            os.unlink(name)


def timing_features(state, x, age):
    return torch.cat((state, x[:, 11:13], x[:, :4].abs(), age.clamp(0, 100) / 20), dim=1)


def export_model(network, samples, error, path, timing=None):
    if not 1 <= samples <= MAX_SAMPLES or not math.isfinite(error) or abs(error) > 1000:
        raise ValueError("Invalid model metadata")
    version = 6 if timing is not None else 5
    payload = bytearray(struct.pack(">5id2i", HEADER[0], version, MODEL_INPUTS, 2, samples, error, MODEL_INPUTS, network.hidden))
    for name in PARAMETERS:
        values = getattr(network, name).detach().cpu().double().reshape(-1).tolist()
        if any(not math.isfinite(v) or abs(v) > 1e6 for v in values):
            raise ValueError("Invalid model weights")
        payload.extend(struct.pack(f">{len(values)}d", *values))
    if timing is not None:
        if len(timing) != network.hidden + 8 or any(not math.isfinite(v) or abs(v) > 1e6 for v in timing):
            raise ValueError("Invalid timing coefficients")
        payload.extend(struct.pack(f">{len(timing)}d", *timing))
    atomic_write(path, payload)


@torch.no_grad()
def write_probe(network, path, timing=None):
    """Deterministic recurrent traces, including a reset, for cross-language verification."""
    network = copy.deepcopy(network).cpu().double()
    state = torch.zeros(1, network.hidden, dtype=torch.float64)
    payload = bytearray(struct.pack(">2i", 24, network.hidden))
    for tick in range(24):
        reset = tick in (0, 13)
        if reset:
            state.zero_()
        x = torch.tensor([[math.sin((tick + 1) * (j + 1) * .17) * .5 for j in range(MODEL_INPUTS)]], dtype=torch.float32)
        out, state = network.step(x.double(), state)
        payload.extend(struct.pack(f">?{MODEL_INPUTS}f15d", reset, *x[0].tolist(), *out[0].tolist()))
        payload.extend(struct.pack(f">{network.hidden}d", *state[0].tolist()))
        if timing is not None:
            features = timing_features(state, x.double(), state.new_full((1, 1), tick))
            score = features[0] @ state.new_tensor(timing[:-1]) + timing[-1]
            payload.extend(struct.pack(">d", float(score)))
    for value in (-10.0, -4.0, -0.5, 0.0, 2.0):
        payload.extend(struct.pack(">d", math.exp(max(-4.0, min(-0.5, value)))))
    atomic_write(path, payload)


def train(args):
    if args.samples.is_dir():
        folder = args.samples.resolve()
        legacy = folder.with_suffix(".samples")
        for output in (args.output, args.report, args.probe):
            if output and (output.resolve() == legacy or output.resolve() in
                           (part.resolve() for part in folder.glob("part-*.frames"))):
                raise ValueError("Output cannot replace a recording part")
    if args.output.resolve() == args.samples.resolve():
        raise ValueError("Output cannot replace the recording")
    if args.output.exists() and not args.overwrite:
        raise ValueError("Output exists; choose a new filename or explicitly use --overwrite")
    for extra in (args.report, args.probe):
        if extra and extra.resolve() in (args.samples.resolve(), args.output.resolve()):
            raise ValueError("Report/probe paths must differ from the recording and model")
    if args.report and args.probe and args.report.resolve() == args.probe.resolve():
        raise ValueError("Report and probe paths must differ")
    random.seed(args.seed)
    torch.manual_seed(args.seed)
    torch.set_num_threads(args.threads)
    torch.use_deterministic_algorithms(True)
    if args.device == "cuda" and not torch.cuda.is_available():
        raise ValueError("CUDA is unavailable; use --device cpu or install a CUDA PyTorch build")
    device = torch.device(args.device)
    sequences, count = read_recording(args.samples)
    training, validation = split_sequences(sequences)
    if args.validate_only:
        announce(f"VALID recording: {sum(map(len, sequences))} usable samples")
        return
    training = runtime_sequences(training, augment=True)
    validation = runtime_sequences(validation, augment=False)
    training = [list(motion_features(seq)) for seq in training]
    validation = [list(motion_features(seq)) for seq in validation]
    train_windows = windows(training)
    val_sequences = [tensor_sequence(s) for s in validation]
    baseline = baseline_error(training, val_sequences)
    usable = sum(map(len, sequences))
    announce(f"DATA total={count} usable={usable} minutes={usable / 1200:.2f} sequences={len(sequences)} "
             f"train={sum(map(len, training))} validation={sum(map(len, validation))} device={device}")
    network = CompatibleGRU(args.hidden).to(device)
    optimizer = torch.optim.Adam(network.parameters(), lr=args.learning_rate)
    # Mild inverse-frequency weighting for hold, tracking, fast turns and corrections.
    def phase(x, y):
        speed = (y * y.new_tensor([30., 20.])).abs().sum(-1)
        reversal = (x[..., 2:4] * y).sum(-1) < 0
        return torch.where(speed < .5, 0, torch.where(speed >= 10, 2, torch.where(reversal, 3, 1)))

    counts = torch.bincount(torch.cat([phase(x[c:], y[c:]) for x, y, c in train_windows]), minlength=4)
    weights = (counts.sum() / (4 * counts.clamp_min(1))).sqrt().clamp(.5, 2).to(device)
    best_score = math.inf
    best_state, best_error, patience_error = None, math.inf, math.inf
    best_epoch, stale, history = 0, 0, []
    start_time = time.monotonic()
    for epoch in range(1, args.epochs + 1):
        network.train()
        random.shuffle(train_windows)
        lr = args.learning_rate * (1 - .7 * (epoch - 1) / args.epochs)
        for group in optimizer.param_groups:
            group["lr"] = lr
        for start in range(0, len(train_windows), args.batch_size):
            x, y, mask = batch(train_windows[start:start + args.batch_size], device)
            optimizer.zero_grad(set_to_none=True)
            prediction, _ = network(x)
            importance = weights[phase(x, y)] * mask
            loss = ((nll(prediction, y) * importance).sum(dim=1) / mask.sum(dim=1)).mean()
            loss = loss + trajectory_loss(network, x, y, mask, min(1., epoch / 20))
            if not torch.isfinite(loss):
                raise ValueError("Non-finite training loss")
            loss.backward()
            nn.utils.clip_grad_norm_(network.parameters(), 5.0, error_if_nonfinite=True)
            optimizer.step()
        error = validation_error(network, val_sequences, device)
        replay = rollout_diagnostics(network, val_sequences, device)
        tracking = replay["mean_abs_yaw_deg"] + replay["mean_abs_pitch_deg"]
        score = tracking + error
        if not math.isfinite(score):
            raise ValueError("Invalid rollout score")
        if score < best_score:
            best_score = score
            best_error, best_epoch = error, epoch
            best_state = {k: v.detach().cpu().clone() for k, v in network.state_dict().items()}
        if score < patience_error - 1e-4:
            patience_error, stale = score, 0
        else:
            stale += 1
        history.append({"epoch": epoch, "nll": error, "tracking_deg": tracking, "score": score})
        announce(f"EPOCH {epoch}/{args.epochs} NLL={error:.5f} track={tracking:.3f} best_score={best_score:.4f} "
                 f"best_epoch={best_epoch} baseline={baseline:.5f}")
        if args.patience and stale >= args.patience:
            break
    if best_state is None:
        raise ValueError("Training did not produce a valid model")
    if best_error >= baseline - 1e-4:
        announce(f"WARNING: GRU did not improve the baseline ({best_error:.5f} / {baseline:.5f}); more recording is recommended")
    network.load_state_dict(best_state)
    diagnostics = rollout_diagnostics(network, val_sequences, device)
    if diagnostics:
        announce(f"REPLAY {diagnostics['windows']}x{diagnostics['horizon_ticks']} ticks; "
                 f"yaw={diagnostics['mean_abs_yaw_deg']:.2f}deg pitch={diagnostics['mean_abs_pitch_deg']:.2f}deg "
                 "(offline estimate, not hit rate)")
    # Persist reports before committing the model, so failures do not publish a partial result.
    if args.report:
        report = {"torch": torch.__version__, "samples": count, "usable": usable,
                  "best_score": best_score, "best_epoch": best_epoch, "validation_nll": best_error, "baseline_nll": baseline,
                  "seconds": time.monotonic() - start_time, "seed": args.seed, "history": history,
                  "rollout_diagnostics": diagnostics}
        atomic_write(args.report, json.dumps(report, indent=2).encode("utf-8"))
    if args.probe:
        write_probe(network, args.probe)
    export_model(network, count, best_error, args.output)
    announce(f"SAVED {args.output} best_epoch={best_epoch} NLL={best_error:.5f}")


def bounded_int(low, high):
    def parse(value):
        number = int(value)
        if not low <= number <= high:
            raise argparse.ArgumentTypeError(f"Expected {low}..{high}")
        return number
    return parse


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--samples", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--epochs", type=bounded_int(1, 1000), default=350)
    parser.add_argument("--patience", type=bounded_int(0, 500), default=50,
                        help="Early stopping patience; 0 runs all epochs")
    parser.add_argument("--hidden", type=bounded_int(4, 128), default=32)
    parser.add_argument("--batch-size", type=bounded_int(1, 256), default=16)
    parser.add_argument("--threads", type=bounded_int(1, 16), default=4)
    parser.add_argument("--learning-rate", type=float, default=.003)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--device", choices=("cpu", "cuda"), default="cpu")
    parser.add_argument("--overwrite", action="store_true")
    parser.add_argument("--validate-only", action="store_true", help="Validate recording without training or writing a model")
    parser.add_argument("--report", type=Path)
    parser.add_argument("--probe", type=Path, help="Write a Java interoperability test trace")
    parser.add_argument("--inputs", type=int, choices=(22,), default=22)
    parser.add_argument("--min-samples", type=bounded_int(1, 200000), default=16)
    args = parser.parse_args()
    global INPUTS, HEADER, SAMPLE, FRAME_HEADER, FRAME, MIN_SAMPLES
    INPUTS, MIN_SAMPLES = args.inputs, args.min_samples
    HEADER = (0x534E4149, 4, INPUTS, 2)
    SAMPLE = struct.Struct(f">{INPUTS + 2}fB")
    FRAME_HEADER = (0x534E4652, 4, INPUTS, 2)
    FRAME = struct.Struct(f">{INPUTS + 2}fBq")
    if not math.isfinite(args.learning_rate) or not 0 < args.learning_rate <= .1:
        parser.error("learning-rate must be in (0, 0.1]")
    try:
        train(args)
    except (OSError, ValueError, RuntimeError) as error:
        announce(f"ERROR: {error}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
