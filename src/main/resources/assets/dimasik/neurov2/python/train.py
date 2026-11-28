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

INPUTS, MAX_SAMPLES, MIN_SEQUENCE, MIN_SAMPLES = 15, 200_000, 8, 12_000
HEADER = (0x534E4149, 3, INPUTS, 2)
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
        raise ValueError("Incompatible recording: NeuroV2 format 3 and the selected feature set are required; record again")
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


FRAME_HEADER = (0x534E4652, 3, INPUTS, 2)
FRAME = struct.Struct(f">{INPUTS + 2}fBq")
HALF_TICK = 25_000_000


def frame_sequences(points):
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
            rows.append((*regular, shifted))
    if rows:
        yield rows


def frame_point(features, yaw, pitch, dy, dp):
    # The stored error is for the start of this frame. Advance the observed view to the grid point.
    x = list(features)
    x[0] = ((x[0] * 180 - dy + 180) % 360 - 180) / 180
    x[1] = max(-2, min(2, x[1] - dp / 90))
    return x, yaw + dy, pitch + dp


def read_frame_part(path):
    sequences, points = [], []
    previous_end = next_grid = 0
    yaw = pitch = 0.0
    endpoint = None

    def finish():
        if endpoint is not None and next_grid == previous_end:
            points.append(endpoint)
        sequences.extend(frame_sequences(points))
        points.clear()

    with path.open("rb") as stream:
        header = stream.read(16)
        if not header:
            return []
        if header != struct.pack(">4i", *FRAME_HEADER):
            raise ValueError(f"Incompatible .frames: NeuroV2 format 3 and selected features required: {path}")
        while data := stream.read(FRAME.size):
            if len(data) != FRAME.size:
                announce(f"Skipping incomplete final frame in {path.name}")
                break
            *features, dy, dp, start, end = FRAME.unpack(data)
            interval = end - previous_end
            if (not 0 < interval < 250_000_000 or start not in (0, 1)
                    or not all(math.isfinite(v) and abs(v) <= 100 for v in features)
                    or not abs(dy) <= 90 or not abs(dp) <= 60):
                raise ValueError(f"Invalid frame in {path} at byte {stream.tell() - FRAME.size}")
            if start:
                finish()
                next_grid = previous_end
                yaw = pitch = 0.0
            while next_grid < end:
                fraction = (next_grid - previous_end) / interval
                points.append(frame_point(features, yaw, pitch, fraction * dy, fraction * dp))
                next_grid += HALF_TICK
            endpoint = frame_point(features, yaw, pitch, dy, dp)
            yaw += dy
            pitch += dp
            previous_end = end
    finish()
    return sequences


def read_recording(path):
    if not path.is_dir():
        return read_samples(path)
    legacy = path.with_suffix(".samples")
    sequences, count = read_samples(legacy) if legacy.exists() and legacy.stat().st_size else ([], 0)
    for part in sorted(path.glob("part-" + "[0-9]" * 8 + ".frames")):
        for sequence in read_frame_part(part):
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
        raise ValueError(f"Need {MIN_SAMPLES} usable samples ({MIN_SAMPLES / 1200:.1f} minutes) in sequences of at least 8 ticks; found {usable}")
    remaining = usable * 4 // 5
    training, validation = [], []
    for sequence in sequences:
        if remaining >= len(sequence):
            training.append(sequence)
        elif remaining <= 0:
            validation.append(sequence)
        else:
            cut = remaining
            if cut < MIN_SEQUENCE:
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
    if moving < 50:
        raise ValueError("Too few manual movements in the training split")
    return training, validation


class CompatibleGRU(nn.Module):
    def __init__(self, hidden=32):
        super().__init__()
        self.hidden = hidden
        for gate in ("z", "r", "n"):
            for prefix, shape in (("w", (INPUTS, hidden)), ("u", (hidden, hidden)), ("b", (hidden,))):
                parameter = nn.Parameter(torch.zeros(shape))
                if prefix != "b":
                    nn.init.xavier_uniform_(parameter)
                setattr(self, prefix + gate, parameter)
        self.wo = nn.Parameter(torch.empty(hidden, 4))
        nn.init.xavier_uniform_(self.wo)
        self.bo = nn.Parameter(torch.zeros(4))

    def step(self, x, state):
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
    log_sigma = prediction[..., 2:].clamp(-4, -0.5)
    residual = (prediction[..., :2] - target) * torch.exp(-log_sigma)
    return (.5 * residual.square() + log_sigma).sum(dim=-1)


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
    return [tensor_sequence(sequence[start:start + 32]) for sequence, start in result]


def batch(windows_, device):
    length = max(len(x) for x, _ in windows_)
    x = torch.zeros(len(windows_), length, INPUTS, device=device)
    y = torch.zeros(len(windows_), length, 2, device=device)
    mask = torch.zeros(len(windows_), length, device=device)
    for i, (xs, ys) in enumerate(windows_):
        x[i, :len(xs)] = xs.to(device)
        y[i, :len(xs)] = ys.to(device)
        mask[i, :len(xs)] = 1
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
    prediction = torch.cat((mean, log_sigma))
    total, steps = 0.0, 0
    for _, labels in validation:
        total += nll(prediction, labels.double()).sum().item()
        steps += len(labels)
    return total / steps


def trajectory_loss(network, x, y, mask, horizon=8):
    """Replay contiguous actions and penalize departure from the recorded view."""
    scale = x.new_tensor([30., 20.])
    angle_scale = x.new_tensor([180., 90.])
    limits = x.new_tensor([40., 25.])
    # Each training window contains at least MIN_SEQUENCE real samples.
    length = mask.sum(1).long()
    offsets = (torch.rand(len(x), device=x.device) * (length - horizon + 1)).long()
    rows = torch.arange(len(x), device=x.device)
    state = x.new_zeros((len(x), network.hidden))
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
        # NLL calibrates uncertainty. The replay teaches the mean to recover
        # from sampled motion without rewarding a collapse of variance.
        sigma = out[:, 2:].detach().clamp(-4, -0.5).exp()
        previous = ((out[:, :2] + sigma * torch.randn_like(sigma)) * scale).clamp(-limits, limits)
        drift = drift + y[rows, offsets + tick] * scale - previous
        penalties.append(torch.nn.functional.smooth_l1_loss(drift / scale, torch.zeros_like(drift)))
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
        return None
    if len(clips) > max_windows:
        clips = [clips[i * len(clips) // max_windows] for i in range(max_windows)]
    x = torch.stack([a for a, _ in clips]).to(device)
    y = torch.stack([b for _, b in clips]).to(device)
    angle_scale = x.new_tensor([180., 90.])
    action_scale = x.new_tensor([30., 20.])
    limits = x.new_tensor([40., 25.])
    generator = torch.Generator(device=device).manual_seed(481)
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
        noise = torch.randn(prediction[:, :2].shape, generator=generator, device=device, dtype=x.dtype)
        previous = ((prediction[:, :2] + prediction[:, 2:].clamp(-4, -0.5).exp() * noise) * action_scale).clamp(-limits, limits)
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


def export_model(network, samples, error, path):
    if not 1 <= samples <= MAX_SAMPLES or not math.isfinite(error) or abs(error) > 1000:
        raise ValueError("Invalid model metadata")
    payload = bytearray(struct.pack(">5id2i", *HEADER, samples, error, INPUTS, network.hidden))
    for name in PARAMETERS:
        values = getattr(network, name).detach().cpu().double().reshape(-1).tolist()
        if any(not math.isfinite(v) or abs(v) > 1e6 for v in values):
            raise ValueError("Invalid model weights")
        payload.extend(struct.pack(f">{len(values)}d", *values))
    atomic_write(path, payload)


@torch.no_grad()
def write_probe(network, path):
    """Deterministic recurrent traces, including a reset, for cross-language verification."""
    network = copy.deepcopy(network).cpu().double()
    state = torch.zeros(1, network.hidden, dtype=torch.float64)
    payload = bytearray(struct.pack(">2i", 24, network.hidden))
    for tick in range(24):
        reset = tick in (0, 13)
        if reset:
            state.zero_()
        x = torch.tensor([[math.sin((tick + 1) * (j + 1) * .17) * .5 for j in range(INPUTS)]], dtype=torch.float32)
        out, state = network.step(x.double(), state)
        payload.extend(struct.pack(f">?{INPUTS}f4d", reset, *x[0].tolist(), *out[0].tolist()))
        payload.extend(struct.pack(f">{network.hidden}d", *state[0].tolist()))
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
    training = runtime_sequences(training, augment=True)
    validation = runtime_sequences(validation, augment=False)
    train_windows = windows(training)
    val_sequences = [tensor_sequence(s) for s in validation]
    baseline = baseline_error(training, val_sequences)
    usable = sum(map(len, sequences))
    announce(f"DATA total={count} usable={usable} minutes={usable / 1200:.2f} sequences={len(sequences)} "
             f"train={sum(map(len, training))} validation={sum(map(len, validation))} device={device}")
    network = CompatibleGRU(args.hidden).to(device)
    optimizer = torch.optim.Adam(network.parameters(), lr=args.learning_rate)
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
            # Equal weight per window, matching Java; padded ticks never contribute.
            loss = ((nll(prediction, y) * mask).sum(dim=1) / mask.sum(dim=1)).mean()
            loss = loss + trajectory_loss(network, x, y, mask)
            if not torch.isfinite(loss):
                raise ValueError("Non-finite training loss")
            loss.backward()
            nn.utils.clip_grad_norm_(network.parameters(), 5.0, error_if_nonfinite=True)
            optimizer.step()
        error = validation_error(network, val_sequences, device)
        if error < best_error:
            best_error, best_epoch = error, epoch
            best_state = {k: v.detach().cpu().clone() for k, v in network.state_dict().items()}
        if error < patience_error - 1e-4:
            patience_error, stale = error, 0
        else:
            stale += 1
        history.append({"epoch": epoch, "nll": error})
        announce(f"EPOCH {epoch}/{args.epochs} NLL={error:.5f} best={best_error:.5f} "
                 f"best_epoch={best_epoch} baseline={baseline:.5f}")
        if args.patience and stale >= args.patience:
            break
    if best_state is None or best_error >= baseline - 1e-4:
        raise ValueError(f"GRU did not improve the baseline ({best_error:.5f} / {baseline:.5f}); previous model untouched")
    network.load_state_dict(best_state)
    diagnostics = rollout_diagnostics(network, val_sequences, device)
    if diagnostics:
        announce(f"REPLAY {diagnostics['windows']}x{diagnostics['horizon_ticks']} ticks; "
                 f"yaw={diagnostics['mean_abs_yaw_deg']:.2f}deg pitch={diagnostics['mean_abs_pitch_deg']:.2f}deg "
                 "(offline estimate, not hit rate)")
    # Persist reports before committing the model, so failures do not publish a partial result.
    if args.report:
        report = {"torch": torch.__version__, "samples": count, "usable": usable,
                  "best_epoch": best_epoch, "validation_nll": best_error, "baseline_nll": baseline,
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
    parser.add_argument("--epochs", type=bounded_int(1, 1000), default=1000)
    parser.add_argument("--patience", type=bounded_int(0, 500), default=50,
                        help="Early stopping patience; 0 runs all epochs")
    parser.add_argument("--hidden", type=bounded_int(4, 128), default=32)
    parser.add_argument("--batch-size", type=bounded_int(1, 256), default=16)
    parser.add_argument("--threads", type=bounded_int(1, 16), default=4)
    parser.add_argument("--learning-rate", type=float, default=.003)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--device", choices=("cpu", "cuda"), default="cpu")
    parser.add_argument("--overwrite", action="store_true")
    parser.add_argument("--report", type=Path)
    parser.add_argument("--probe", type=Path, help="Write a Java interoperability test trace")
    parser.add_argument("--inputs", type=int, choices=(15, 16), default=15)
    parser.add_argument("--min-samples", type=bounded_int(1, 200000), default=12000)
    args = parser.parse_args()
    global INPUTS, HEADER, SAMPLE, FRAME_HEADER, FRAME, MIN_SAMPLES
    INPUTS, MIN_SAMPLES = args.inputs, args.min_samples
    HEADER = (0x534E4149, 3, INPUTS, 2)
    SAMPLE = struct.Struct(f">{INPUTS + 2}fB")
    FRAME_HEADER = (0x534E4652, 3, INPUTS, 2)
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
