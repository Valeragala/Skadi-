"""New-only learning regressions, with actual PyTorch training and retained fixtures for Java."""
import hashlib
import importlib.util
import json
import math
from pathlib import Path
import struct
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[4]
SCRIPTS = ROOT / 'src/main/resources/assets/dimasik/neurov2/python'
sys.path.insert(0, str(SCRIPTS))
import train as old
import criteria3 as criteria
import torch


def recording(path, count):
    data = bytearray(struct.pack('>4i', *old.HEADER))
    yaw = pitch = 0.
    for i in range(count):
        target_yaw = 12 * math.sin(i * 0.035)
        target_pitch = 4 * math.cos(i * 0.027)
        dy = 0.45 * (target_yaw - yaw) + 0.12 * math.sin(i * 0.19)
        dp = 0.35 * (target_pitch - pitch)
        features = [0.] * 22
        features[0] = (target_yaw - yaw) / 180
        features[1] = (target_pitch - pitch) / 90
        features[6] = 3 / 8
        features[17], features[18] = 0.6 / 4, 1.8 / 4
        data.extend(old.SAMPLE.pack(*features, dy, dp, i == 0))
        yaw += dy; pitch += dp
    path.write_bytes(data)


class NewTrainingTest(unittest.TestCase):
    def test_new2_uses_previous_training_and_does_not_export_timing(self):
        fixture = ROOT / 'work/neurov2-new-training-check'
        fixture.mkdir(exist_ok=True)
        source = fixture / 'new2.samples'
        recording(source, 1007)
        model, report, probe = fixture / 'new2.model', fixture / 'new2.json', fixture / 'new2.probe'
        run = subprocess.run([sys.executable, str(SCRIPTS / 'train_new.py'), '--samples', str(source),
            '--output', str(model), '--report', str(report), '--probe', str(probe), '--overwrite',
            '--epochs', '1', '--hidden', '4', '--threads', '1'], capture_output=True, text=True)
        self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
        self.assertEqual(struct.unpack_from('>4i', model.read_bytes()), (0x534E4149, 5, 24, 2))
        result = json.loads(report.read_text())
        self.assertNotIn('attack_timing', result)
        self.assertNotIn('movement_target', result)
        self.assertEqual(result['validation_metrics']['acf_common_lags'], 18)
        self.assertIn('New2 DATA', run.stdout)

    def test_timestamped_clicks_do_not_move_across_resets(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / 'clicks.frames'
            data = bytearray(struct.pack('>4i', old.FRAME_HEADER[0], 5, 22, 2))
            for ms, flags in [(15, 1), (50, 2), (100, 0), (125, 1), (150, 0), (160, 2), (200, 0)]:
                data.extend(old.FRAME.pack(*([0.] * 24), flags, ms * 1_000_000))
            path.write_bytes(data)
            rows = old.read_frame_part(path, with_attacks=True)
            self.assertEqual([[row[3] for row in s] for s in rows], [[1, 0], [0, 1]])
            with self.assertRaises(ValueError):
                old.read_frame_part(path)

    def test_timing_trained_and_exported(self):
        fixture = ROOT / 'work/neurov2-new-training-check'
        source = fixture / 'timed.frames'
        source.mkdir(exist_ok=True, parents=True)
        data = bytearray(struct.pack('>4i', old.FRAME_HEADER[0], 5, 22, 2))
        for i in range(768):
            x = [0.] * 22
            x[11] = (i % 10 + 1) / 10
            flags = (1 if i == 0 else 0) | (2 if i % 10 == 9 else 0)
            data.extend(old.FRAME.pack(*x, math.sin(i / 8), 0.15, flags, (i + 1) * 50_000_000))
        (source / 'part-00000001.frames').write_bytes(data)
        model, report, probe = fixture / 'timed.model', fixture / 'timed.json', fixture / 'timed.probe'
        run = subprocess.run([sys.executable, str(SCRIPTS / 'train_new3.py'), '--samples', str(source),
            '--output', str(model), '--report', str(report), '--probe', str(probe), '--overwrite',
            '--epochs', '1', '--hidden', '4', '--threads', '1'], capture_output=True, text=True)
        self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
        self.assertEqual(struct.unpack_from('>4i', model.read_bytes()), (0x534E4149, 6, 24, 2))
        result = json.loads(report.read_text())
        timing = result['attack_timing']
        self.assertEqual(timing['train_attacks'], 61)
        self.assertEqual(timing['validation_attacks'], 15)
        self.assertGreater(timing['validation_f1'], 0.8)
        replay = result['validation_metrics']['replay']
        self.assertEqual(replay['trajectory']['ticks'], 154)
        self.assertEqual(sum(g['ticks'] for g in replay['by_phase'].values()), 154)
        self.assertEqual(set(result['entropy_reference_by_axis']), {'yaw', 'pitch'})

    def test_recorded_motion_is_the_reference_even_for_abrupt_changes(self):
        action = torch.zeros(1, 128, 2)
        action[:, ::2, 0] = 15
        action[:, 1::2, 0] = -2
        self.assertEqual(float(criteria.step_loss(action, action)), 0)
        self.assertEqual(float(criteria.statistical_loss(action, action, (2., 3.))), 0)
        self.assertGreater(float(criteria.step_loss(action * 0.5, action)), 0)

    def test_measurements_accept_different_valid_tail_lengths(self):
        torch.manual_seed(17)
        network = old.CompatibleGRU(4)
        sequences = [(torch.zeros(n, 24), torch.zeros(n, 2)) for n in (128, 79, 64)]
        report = criteria.measurements(network, sequences, 0.37311396, old, (2.7, 3.9), torch.device('cpu'))
        self.assertEqual(report['windows'], 3)
        self.assertEqual(report['acf_common_lags'], 16)
        self.assertEqual(len(report['direction_intervals_by_sequence']), 3)
        self.assertTrue(math.isfinite(report['score']))
        for axis in report['axes']:
            self.assertEqual(len(axis['acf']), 16)
            self.assertTrue(all(math.isfinite(value) for value in axis['acf']))

    def test_training_with_short_validation_tail_exports_model(self):
        with tempfile.TemporaryDirectory() as folder:
            source = Path(folder) / 'human.samples'
            output, report = Path(folder) / 'new.model', Path(folder) / 'metrics.json'
            # 1007 -> 805 train + 202 validation: windows of 128 and 74 ticks,
            # whose ACFs have 20 and 18 lags respectively.
            recording(source, 1007)
            before = source.read_bytes()
            run = subprocess.run([sys.executable, str(SCRIPTS / 'train_new3.py'), '--samples', str(source),
                '--output', str(output), '--report', str(report), '--epochs', '1', '--hidden', '4',
                '--threads', '1', '--batch-size', '4'], capture_output=True, text=True)
            self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
            self.assertTrue(output.is_file())
            metrics = json.loads(report.read_text())['validation_metrics']
            self.assertEqual(metrics['windows'], 2)
            self.assertEqual(metrics['acf_common_lags'], 18)
            self.assertEqual(before, source.read_bytes())

    def test_residual_quantisation_matches_java_rounding(self):
        action = torch.tensor([[0.075, -0.075]], dtype=torch.float64, requires_grad=True)
        residual = torch.zeros_like(action)
        emitted = torch.zeros_like(action)
        for _ in range(21):
            step, residual = criteria.quantize(action, residual, 0.15)
            emitted = emitted + step
        self.assertTrue(torch.all((emitted - 21 * action).abs() <= 0.0750001))
        emitted.sum().backward()
        self.assertTrue(torch.isfinite(action.grad).all())
        self.assertGreater(float(action.grad.abs().sum()), 0)
        step, _ = criteria.quantize(action.detach(), torch.zeros_like(action), 0.15, False)
        self.assertEqual(step.tolist(), [[0.15, 0.]])

    def test_statistics_are_differentiable_and_not_constant(self):
        torch.manual_seed(7)
        reference = torch.randn(2, 128, 2).cumsum(1) * 0.05
        generated = torch.randn(2, 128, 2, requires_grad=True)
        loss = criteria.statistical_loss(generated, reference, (0.5, 2.0))
        loss.backward()
        self.assertTrue(torch.isfinite(generated.grad).all())
        self.assertGreater(float(generated.grad.abs().sum()), 0)
        same = float(criteria.statistical_loss(reference, reference, (0.5, 2.0)))
        self.assertLess(same, float(loss.detach()))

    def test_entropy_reference_comes_from_training_values(self):
        quiet = [(torch.zeros(128, 24), torch.zeros(128, 2))]
        moving = [(torch.zeros(128, 24), torch.randn(128, 2) * 0.03)]
        a = criteria.entropy_reference(quiet)
        b = criteria.entropy_reference(moving)
        self.assertGreater(b[0], a[0])

    def test_direction_intervals_do_not_cross_resets(self):
        self.assertEqual(criteria.ks_intervals([[1, 0]] * 128)['status'], 'NOT_ASSESSED')
        counts = [[(-1) ** i, 0] for i in range(128)]
        self.assertEqual(criteria.ks_intervals(counts)['status'], 'FAIL')

    def test_short_new_recording_is_rejected_without_changing_source(self):
        with tempfile.TemporaryDirectory() as folder:
            source, output = Path(folder) / 'human.samples', Path(folder) / 'new.model'
            recording(source, 40)
            before = source.read_bytes()
            run = subprocess.run([sys.executable, str(SCRIPTS / 'train_new3.py'), '--samples', str(source),
                                  '--output', str(output), '--validate-only'], capture_output=True, text=True)
            self.assertNotEqual(run.returncode, 0)
            self.assertIn('256', run.stdout)
            self.assertEqual(before, source.read_bytes())
            self.assertFalse(output.exists())

    def test_new_training_export_and_old_isolation(self):
        fixture = ROOT / 'work/neurov2-new-training-check'
        fixture.mkdir(exist_ok=True)
        source = fixture / 'human.samples'
        recording(source, 768)
        old_script_hash = hashlib.sha256((SCRIPTS / 'train.py').read_bytes()).hexdigest()
        old_sentinel = fixture / 'old.model'
        old_sentinel.write_bytes(b'old model must remain untouched')
        source_hash = hashlib.sha256(source.read_bytes()).hexdigest()
        model, report, probe = fixture / 'new.model', fixture / 'metrics.json', fixture / 'compatibility.probe'
        run = subprocess.run([sys.executable, str(SCRIPTS / 'train_new3.py'), '--samples', str(source),
            '--output', str(model), '--report', str(report), '--probe', str(probe), '--overwrite',
            '--epochs', '2', '--hidden', '4', '--threads', '1', '--batch-size', '4'], capture_output=True, text=True)
        self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
        self.assertEqual(struct.unpack_from('>4i', model.read_bytes()), (0x534E4149, 5, 24, 2))
        data = json.loads(report.read_text())
        self.assertEqual(data['attack_timing']['status'], 'UNLABELLED')
        self.assertEqual(data['objective'], 'human_criteria_v1')
        self.assertEqual(data['sample_hz'], 20)
        self.assertEqual(len(data['history']), 2)
        self.assertEqual(len(data['validation_metrics']['axes']), 2)
        self.assertTrue(math.isfinite(data['best_score']))
        self.assertEqual(data['validation_metrics']['requested_30hz_status'], 'NOT_ASSESSABLE_AT_20HZ')
        self.assertEqual(data['validation_metrics']['fixed_target_overshoot']['trials'], 40)
        self.assertEqual(source_hash, hashlib.sha256(source.read_bytes()).hexdigest())
        self.assertEqual(old_sentinel.read_bytes(), b'old model must remain untouched')
        self.assertEqual(old_script_hash, hashlib.sha256((SCRIPTS / 'train.py').read_bytes()).hexdigest())
        self.assertEqual(struct.unpack_from('>2i', probe.read_bytes()), (24, 4))


if __name__ == '__main__':
    unittest.main()
