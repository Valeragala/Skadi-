"""Train New2 on the user's recordings; Old's train.py and its objective stay unchanged."""
import argparse
import json
import math
from pathlib import Path
import random
import time
import traceback

import torch
from torch import nn
import train as base
import criteria


def windows(sequences, cap=2000):
    result = [(x[i:i + 128], y[i:i + 128]) for x, y in sequences
              for i in range(0, len(x) - 63, 64)]
    if len(result) > cap:
        result = [result[i * len(result) // cap] for i in range(cap)]
    return result


def run(args):
    # New2's minimum concerns continuous runtime samples, not raw render-frame count.
    base.MIN_SEQUENCE = 64
    base.MIN_SAMPLES = max(256, args.min_samples)
    sequences, count = base.read_recording(args.samples)
    training, validation = base.split_sequences(sequences)
    training = [list(base.motion_features(s)) for s in base.runtime_sequences(training, augment=False)]
    validation = [list(base.motion_features(s)) for s in base.runtime_sequences(validation, augment=False)]
    training = [base.tensor_sequence(s) for s in training]
    validation = [base.tensor_sequence(s) for s in validation]
    train_windows = windows(training)
    if not train_windows or not windows(validation):
        raise ValueError("New2 requires continuous 64-tick segments in training AND held-out validation")
    if args.validate_only:
        base.announce(f"VALID New2 recording: {count} runtime samples; independent chronological validation")
        return
    for output in (args.output, args.report, args.probe):
        if output and (output.resolve() == args.samples.resolve() or
                       (args.samples.is_dir() and output.resolve().is_relative_to(args.samples.resolve())) or
                       output.resolve() == args.samples.with_suffix('.samples').resolve()):
            raise ValueError("New2 output cannot replace a recording")
    outputs = [p.resolve() for p in (args.output, args.report, args.probe) if p]
    if len(outputs) != len(set(outputs)):
        raise ValueError("Model, report and probe must use different paths")
    if args.output.exists() and not args.overwrite:
        raise ValueError("Output exists; choose a new filename or use --overwrite")
    torch.set_num_threads(args.threads)
    random.seed(args.seed); torch.manual_seed(args.seed)
    torch.use_deterministic_algorithms(True)
    if args.device == "cuda" and not torch.cuda.is_available():
        raise ValueError("CUDA is unavailable")
    device = torch.device(args.device)
    band = criteria.entropy_reference(training)  # Never learn calibration from held-out validation.
    network = base.CompatibleGRU(args.hidden).to(device)
    optimizer = torch.optim.Adam(network.parameters(), lr=args.learning_rate)
    baseline = base.baseline_error([s for s in base.runtime_sequences(base.split_sequences(sequences)[0], False)], validation)
    base.announce(f"New2 DATA samples={count}, train_windows={len(train_windows)}, entropy_band={band}, quantum={args.quantum:.8f}")
    best_state, best_score, best_error, best_epoch, stale = None, math.inf, math.inf, 0, 0
    history = []
    started = time.monotonic()
    for epoch in range(1, args.epochs + 1):
        network.train(); random.shuffle(train_windows)
        for group in optimizer.param_groups:
            group['lr'] = args.learning_rate * (1 - 0.7 * (epoch - 1) / args.epochs)
        for offset in range(0, len(train_windows), args.batch_size):
            group = train_windows[offset:offset + args.batch_size]
            length = min(len(x) for x, _ in group)
            x = torch.stack([a[:length] for a, _ in group]).to(device)
            y = torch.stack([b[:length] for _, b in group]).to(device)
            optimizer.zero_grad(set_to_none=True)
            prediction, _ = network(x)
            imitation = base.nll(prediction, y).mean()
            generated, recorded, tracking = criteria.closed_loop(network, x, y, args.quantum, base)
            statistics = criteria.statistical_loss(generated, recorded, band)
            reach_loss, _, _ = criteria.fixed_target(network, x[:4, 0], args.quantum, base, ticks=48)
            # Demonstrations remain primary. Shape constraints must not train arbitrary motion
            # solely to improve an isolated spectrum/entropy score.
            ramp = min(1., epoch / 20)
            loss = imitation + tracking.mean() + ramp * (0.25 * statistics + 0.05 * reach_loss)
            if not torch.isfinite(loss): raise ValueError("Non-finite New2 loss")
            loss.backward()
            nn.utils.clip_grad_norm_(network.parameters(), 5, error_if_nonfinite=True)
            optimizer.step()
        network.eval()
        error = base.validation_error(network, validation, device)
        measured = criteria.measurements(network, validation, args.quantum, base, band, device)
        replay = base.rollout_diagnostics(network, validation, device)
        tracking_deg = replay['mean_abs_yaw_deg'] + replay['mean_abs_pitch_deg']
        score = error + tracking_deg + 0.25 * measured['score']
        if not math.isfinite(score): raise ValueError("Invalid New2 validation score")
        if score < best_score - 1e-4:
            best_score, best_error, best_epoch, stale = score, error, epoch, 0
            best_state = {key: value.detach().cpu().clone() for key, value in network.state_dict().items()}
        else: stale += 1
        history.append({'epoch': epoch, 'nll': error, 'tracking_deg': tracking_deg,
                        'criteria_score': measured['score'], 'score': score})
        base.announce(f"EPOCH {epoch}/{args.epochs} New2 NLL={error:.5f} track={tracking_deg:.3f} best_score={best_score:.4f} criteria={measured['score']:.5f}")
        if args.patience and stale >= args.patience: break
    if best_state is None: raise ValueError("Training produced no New2 model")
    network.load_state_dict(best_state); network.eval()
    measured = criteria.measurements(network, validation, args.quantum, base, band, device)
    contexts = torch.stack([x[0] for x, _ in windows(validation)[:40]]).to(device)
    prototypes = contexts[torch.arange(40, device=device) % len(contexts)]
    with torch.no_grad():
        _, overshoot, residual = criteria.fixed_target(network, prototypes, args.quantum, base, differentiable=False)
    overshoot = (overshoot * 100).cpu().tolist()
    good = sum(3 <= value <= 10 for value in overshoot)
    measured['fixed_target_overshoot'] = {'trials': len(overshoot), 'percent': overshoot,
        'share_in_3_to_10_percent': good / len(overshoot), 'status': 'PASS' if good / len(overshoot) >= 0.9 else 'FAIL',
        'final_error_degrees': residual.cpu().tolist(), 'source': 'synthetic stationary targets with held-out recorded context'}
    report = {'objective': criteria.OBJECTIVE, 'sample_hz': 20, 'quantum_degrees': args.quantum,
              'inference': 'mixture_mean_residual_quantisation', 'entropy_reference': list(band),
              'entropy_definition': 'soft 33-bin 0.1deg per-axis histogram; train-only 10th..90th percentile',
              'training_source': str(args.samples.resolve()), 'samples': count, 'best_epoch': best_epoch,
              'best_score': best_score, 'validation_nll': best_error, 'baseline_nll': baseline,
              'history': history, 'validation_metrics': measured, 'seed': args.seed,
              'seconds': time.monotonic() - started,
              'limitations': ['20 Hz cannot assess 0.5..30 Hz or resolve the full 8..12 Hz tremor band',
                             'No human-equivalence or server-acceptance guarantee',
                             'Short per-window spectra have uncertainty; failures remain failures',
                             'Direction intervals are measured from actual nonzero count sign reversals']}
    if args.report: base.atomic_write(args.report, json.dumps(report, indent=2, allow_nan=False).encode('utf-8'))
    if args.probe: base.write_probe(network, args.probe)
    base.export_model(network, count, best_error, args.output)
    base.announce(f"SAVED New2 {args.output}; best_epoch={best_epoch}; metrics in {args.report}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--samples', required=True, type=Path)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--report', type=Path)
    parser.add_argument('--probe', type=Path)
    parser.add_argument('--validate-only', action='store_true')
    parser.add_argument('--overwrite', action='store_true')
    parser.add_argument('--quantum', type=float, default=0.15)
    parser.add_argument('--epochs', type=base.bounded_int(1, 1000), default=350)
    parser.add_argument('--patience', type=base.bounded_int(0, 500), default=50)
    parser.add_argument('--hidden', type=base.bounded_int(4, 128), default=32)
    parser.add_argument('--batch-size', type=base.bounded_int(1, 64), default=8)
    parser.add_argument('--threads', type=base.bounded_int(1, 16), default=4)
    parser.add_argument('--learning-rate', type=float, default=0.003)
    parser.add_argument('--seed', type=int, default=42)
    parser.add_argument('--device', choices=('cpu', 'cuda'), default='cpu')
    parser.add_argument('--inputs', choices=(22,), type=int, default=22)
    parser.add_argument('--min-samples', type=int, default=256)
    args = parser.parse_args()
    if not math.isfinite(args.quantum) or args.quantum <= 0: parser.error('quantum must be positive and finite')
    if not math.isfinite(args.learning_rate) or not 0 < args.learning_rate <= 0.1: parser.error('invalid learning rate')
    try: run(args)
    except (OSError, ValueError, RuntimeError) as error:
        traceback.print_exc()
        base.announce(f"ERROR New2: {error}")
        return 1
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
