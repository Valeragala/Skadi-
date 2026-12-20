"""Train New3 on the user's recordings; Old's train.py and its objective stay unchanged."""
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
import criteria3 as criteria


def windows(sequences, cap=2000):
    result = [(x[i:i + 128], y[i:i + 128]) for x, y in sequences
              for i in range(0, len(x) - 63, 64)]
    if len(result) > cap:
        result = [result[i * len(result) // cap] for i in range(cap)]
    return result


@torch.no_grad()
def timing_data(network, sequences, raw):
    blocks, labels = [], []
    device = next(network.parameters()).device
    for (x, _), rows in zip(sequences, raw):
        if len(rows[0]) != 4:
            continue  # Legacy recordings have unknown labels, not negative examples.
        x = x.to(device)
        state = x.new_zeros((1, network.hidden))
        age, ages, states = 100, [], []
        for observation, row in zip(x, rows):
            _, state = network.step(observation[None], state)
            states.append(state)
            ages.append(age)
            labels.append(row[3])
            age = 1 if row[3] else age + 1
        blocks.append(base.timing_features(torch.cat(states), x, x.new_tensor(ages)[:, None]).cpu())
    return (torch.cat(blocks) if blocks else torch.empty(0, network.hidden + 7),
            torch.tensor(labels, dtype=torch.float32))


def fit_timing(network, training, raw_train, validation, raw_val):
    # Freeze movement weights. Only this separate decision can request a click.
    x, y = timing_data(network, training, raw_train)
    test, truth = timing_data(network, validation, raw_val)
    report = {"train_ticks": len(y), "train_attacks": int(y.sum()),
              "validation_ticks": len(truth), "validation_attacks": int(truth.sum())}
    if not 0 < report["train_attacks"] < len(y):
        report["status"] = "NO_LABEL_VARIATION" if len(y) else "UNLABELLED"
        return None, report
    center, deviation = x.mean(0), x.std(0, unbiased=False)
    scale = deviation.clamp_min(0.01)
    normalized = (x - center) / scale
    head = nn.Linear(x.shape[1], 1)
    nn.init.zeros_(head.weight)
    nn.init.zeros_(head.bias)
    optimizer = torch.optim.Adam(head.parameters(), lr=0.03, weight_decay=0.001)
    criterion = nn.BCEWithLogitsLoss(pos_weight=(len(y) - y.sum()) / y.sum())
    for _ in range(150):
        optimizer.zero_grad(set_to_none=True)
        loss = criterion(head(normalized).squeeze(1), y)
        loss.backward()
        optimizer.step()
    with torch.no_grad():
        weights = head.weight[0].double() / scale.double()
        weights[deviation < 1e-7] = 0
        # Select an exact-tick F1 threshold from training only, grouping tied scores.
        scores, order = (x.double() @ weights).sort(descending=True)
        f1 = 2 * y[order].cumsum(0) / (y.sum() + torch.arange(1, len(y) + 1))
        f1[:-1].masked_fill_(scores[:-1] == scores[1:], -1)
        index = int(f1.argmax())
        threshold = (scores[index] + scores[min(index + 1, len(y) - 1)]) / 2
        report.update(status="TRAINED", train_f1=float(f1[index]), evaluation="recorded history, exact ticks")
        if len(truth):
            requested = test.double() @ weights >= threshold
            matched = int((requested & truth.bool()).sum())
            report.update(validation_requested=int(requested.sum()), matched=matched,
                          validation_f1=2 * matched / max(1, int(requested.sum() + truth.sum())))
        return weights.tolist() + [-float(threshold)], report


def run(args):
    # New3's minimum concerns continuous runtime samples, not raw render-frame count.
    base.MIN_SEQUENCE = 64
    base.MIN_SAMPLES = max(256, args.min_samples)
    sequences, count = base.read_recording(args.samples, with_attacks=True)
    raw_train, raw_val = base.split_sequences(sequences)
    training, validation = raw_train, raw_val
    training = [list(base.motion_features(s)) for s in base.runtime_sequences(training, augment=False)]
    validation = [list(base.motion_features(s)) for s in base.runtime_sequences(validation, augment=False)]
    training = [base.tensor_sequence(s) for s in training]
    validation = [base.tensor_sequence(s) for s in validation]
    train_windows = windows(training)
    if not train_windows or not windows(validation):
        raise ValueError("New3 requires continuous 64-tick segments in training AND held-out validation")
    if args.validate_only:
        base.announce(f"VALID New3 recording: {count} runtime samples; independent chronological validation")
        return
    for output in (args.output, args.report, args.probe):
        if output and (output.resolve() == args.samples.resolve() or
                       (args.samples.is_dir() and output.resolve().is_relative_to(args.samples.resolve())) or
                       output.resolve() == args.samples.with_suffix('.samples').resolve()):
            raise ValueError("New3 output cannot replace a recording")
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
    band = criteria.entropy_reference(training, per_axis=True)  # Never learn calibration from held-out validation.
    network = base.CompatibleGRU(args.hidden).to(device)
    optimizer = torch.optim.Adam(network.parameters(), lr=args.learning_rate)
    baseline = base.baseline_error(base.runtime_sequences(raw_train, False), validation)
    base.announce(f"New3 DATA samples={count}, train_windows={len(train_windows)}, entropy_band={band}, quantum={args.quantum:.8f}")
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
            predicted = base.mean_action(prediction).reshape_as(y) * y.new_tensor([30., 20.])
            teacher = criteria.step_loss(predicted, recorded)
            replay = criteria.step_loss(generated, recorded)
            loss = imitation + tracking.mean() + 0.5 * (teacher + replay) + 0.25 * statistics
            if not torch.isfinite(loss): raise ValueError("Non-finite New3 loss")
            loss.backward()
            nn.utils.clip_grad_norm_(network.parameters(), 5, error_if_nonfinite=True)
            optimizer.step()
        network.eval()
        error = base.validation_error(network, validation, device)
        measured = criteria.measurements(network, validation, args.quantum, base, band, device)
        tracking_deg = sum(measured['replay']['trajectory']['mae_deg'])
        step_deg = sum(measured['replay']['step']['mae_deg'])
        score = error + step_deg + 0.1 * tracking_deg + 0.25 * measured['score']
        if not math.isfinite(score): raise ValueError("Invalid New3 validation score")
        if score < best_score - 1e-4:
            best_score, best_error, best_epoch, stale = score, error, epoch, 0
            best_state = {key: value.detach().cpu().clone() for key, value in network.state_dict().items()}
        else: stale += 1
        history.append({'epoch': epoch, 'nll': error, 'tracking_deg': tracking_deg, 'step_deg': step_deg,
                        'criteria_score': measured['score'], 'score': score})
        base.announce(f"EPOCH {epoch}/{args.epochs} New3 NLL={error:.5f} track={tracking_deg:.3f} best_score={best_score:.4f} criteria={measured['score']:.5f}")
        if args.patience and stale >= args.patience: break
    if best_state is None: raise ValueError("Training produced no New3 model")
    network.load_state_dict(best_state); network.eval()
    measured = criteria.measurements(network, validation, args.quantum, base, band, device)
    timing, timing_report = fit_timing(network, training, raw_train, validation, raw_val)
    base.announce(f"New3 timing={timing_report['status']}, manual train attacks={timing_report['train_attacks']}")
    contexts = torch.stack([x[0] for x, _ in windows(validation)[:40]]).to(device)
    prototypes = contexts[torch.arange(40, device=device) % len(contexts)]
    with torch.no_grad():
        overshoot, residual = criteria.fixed_target(network, prototypes, args.quantum, base, differentiable=False)
    overshoot = (overshoot * 100).cpu().tolist()
    good = sum(3 <= value <= 10 for value in overshoot)
    measured['fixed_target_overshoot'] = {'trials': len(overshoot), 'percent': overshoot,
        'share_in_3_to_10_percent': good / len(overshoot), 'status': 'PASS' if good / len(overshoot) >= 0.9 else 'FAIL',
        'final_error_degrees': residual.cpu().tolist(), 'source': 'synthetic stationary targets with held-out recorded context'}
    report = {'objective': criteria.OBJECTIVE, 'sample_hz': 20, 'quantum_degrees': args.quantum,
              'inference': 'mixture_mean_residual_quantisation', 'entropy_reference': list(criteria.entropy_reference(training)),
              'entropy_reference_by_axis': dict(zip(('yaw', 'pitch'), zip(*band))),
              'movement_target': 'recorded steps and trajectory only', 'attack_timing': timing_report,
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
    if args.probe: base.write_probe(network, args.probe, timing)
    base.export_model(network, count, best_error, args.output, timing)
    base.announce(f"SAVED New3 {args.output}; best_epoch={best_epoch}; metrics in {args.report}")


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
        base.announce(f"ERROR New3: {error}")
        return 1
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
