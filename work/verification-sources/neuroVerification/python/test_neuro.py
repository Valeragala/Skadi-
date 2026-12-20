"""Run with the project's Python environment: python -m unittest discover -s src/neuroVerification/python."""
import importlib.util
import math
from pathlib import Path
import struct
import tempfile
import unittest
from unittest import mock

ROOT = Path(__file__).resolve().parents[4]
SPEC = importlib.util.spec_from_file_location("trainer", ROOT / "src/main/resources/assets/dimasik/neuro/python/train.py")
trainer = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(trainer)
torch = trainer.torch


class NeuroPythonTest(unittest.TestCase):
    def setUp(self):
        torch.manual_seed(42)
        torch.set_num_threads(1)

    def test_java_layout_and_trace(self):
        network = trainer.CompatibleGRU(8)
        with tempfile.TemporaryDirectory() as directory:
            model, probe = Path(directory) / "test.model", Path(directory) / "test.probe"
            trainer.export_model(network, 1234, -2.5, model)
            trainer.write_probe(network, probe)
            data = model.read_bytes()
            self.assertEqual(struct.unpack_from(">5id2i", data), (*trainer.HEADER, 1234, -2.5, 16, 8))
            parameters = sum(getattr(network, n).numel() for n in trainer.PARAMETERS)
            self.assertEqual(len(data), 36 + parameters * 8)
            self.assertEqual(struct.unpack_from(">2i", probe.read_bytes()), (24, 8))

    def test_chronological_split_and_fragments(self):
        entries = [([i / 2000] + [0] * 15, (.1, .1)) for i in range(1260)]
        sequences = [entries[:1100]] + [entries[i:i + 16] for i in range(1100, 1260, 16)]
        train, val = trainer.split_sequences(sequences)
        self.assertEqual(sum(map(len, train)), 1008)
        self.assertEqual(sum(map(len, val)), 252)
        self.assertIs(train[0][0], entries[0])
        self.assertIs(val[0][0], entries[1008])
        self.assertIs(val[-1][-1], entries[-1])

    def test_reader_validation(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "data.samples"
            header = struct.pack(">4i", *trainer.HEADER)
            valid = trainer.SAMPLE.pack(*([0] * 16), 1, -1, 0)
            path.write_bytes(header + valid * 10)
            sequences, count = trainer.read_samples(path)
            self.assertEqual((len(sequences), count), (1, 10))
            path.write_bytes(header + valid * 10 + b"tail")
            with self.assertRaisesRegex(ValueError, "Incomplete"):
                trainer.read_samples(path)
            path.write_bytes(header + trainer.SAMPLE.pack(*([math.nan] + [0] * 15), 0, 0, 1))
            with self.assertRaisesRegex(ValueError, "Invalid sample"):
                trainer.read_samples(path)
            path.write_bytes(struct.pack(">4i", trainer.HEADER[0], 1, 6, 2))
            with self.assertRaisesRegex(ValueError, "v2"):
                trainer.read_samples(path)
            path.write_bytes(header + b"".join(trainer.SAMPLE.pack(*([0] * 16), 1, 1, 1) for _ in range(1200)))
            sequences, count = trainer.read_samples(path)
            self.assertEqual(count, 1200)
            with self.assertRaisesRegex(ValueError, "usable"):
                trainer.split_sequences(sequences)

    def test_frame_rates_boundaries_and_half_tick_motion(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "manual.frames"
            root.mkdir()
            header = struct.pack(">4i", *trainer.FRAME_HEADER)
            path = root / "part-00000001.frames"
            for fps in (12, 30, 60, 144):
                data = bytearray(header)
                for i in range(fps):
                    start, end = i * 10**9 // fps, (i + 1) * 10**9 // fps
                    # Constant 40 degrees/second, with a sequence break at half a second.
                    data.extend(trainer.FRAME.pack(*([0] * 16), (end-start) * 4e-8, 0, i in (0, fps//2), end))
                path.write_bytes(data)
                seqs, count = trainer.read_recording(root)
                self.assertEqual(([len(s) for s in seqs], count), ([10, 10], 20))
                for seq in trainer.runtime_sequences(seqs, augment=True):
                    self.assertEqual(seq[0][0][2], 0)
                    self.assertAlmostEqual(seq[1][0][2] * 30, 2, places=5)
                    for _, y in seq:
                        self.assertAlmostEqual(y[0] * 30, 2, places=5)

            # Regular tick endpoints miss this motion; the half-tick offset sees the reversal.
            data = bytearray(header)
            for i in range(40):
                dy = (1 if i % 4 in (0, 3) else -1)
                data.extend(trainer.FRAME.pack(*([0] * 16), dy, 0, i == 0, (i + 1) * trainer.HALF_TICK))
            path.write_bytes(data)
            (root / "part-00000002.frames").write_bytes(data + b"tail")
            seqs, count = trainer.read_recording(root)
            self.assertEqual(([len(s) for s in seqs], count), ([20, 20], 40))
            primary, shifted = trainer.runtime_sequences([seqs[0]], augment=True)
            self.assertTrue(all(y[0] == 0 for _, y in primary))
            self.assertAlmostEqual(shifted[0][1][0] * 30, -2)
            self.assertEqual(len(trainer.runtime_sequences(seqs, augment=False)), 2)

    def test_padding_does_not_change_window_loss(self):
        network = trainer.CompatibleGRU(8)
        first = (torch.randn(8, 16) * .1, torch.randn(8, 2) * .1)
        second = (torch.randn(32, 16) * .1, torch.randn(32, 2) * .1)
        x, y, mask = trainer.batch([first, second], "cpu")
        prediction, _ = network(x)
        batched = ((trainer.nll(prediction, y) * mask).sum(1) / mask.sum(1)).mean()
        individual = sum(trainer.nll(network(xs.unsqueeze(0))[0], ys.unsqueeze(0)).mean()
                         for xs, ys in (first, second)) / 2
        self.assertAlmostEqual(batched.item(), individual.item(), places=6)

    def test_training_windows_include_context_without_scoring_it(self):
        sequence = [([float(i)] + [0] * 15, (.1, .1)) for i in range(60)]
        first, second, third = trainer.windows([sequence])[:3]
        self.assertEqual((first[2], second[2], third[2]), (0, 16, 16))
        self.assertEqual(second[0][0, 0].item(), 0)
        self.assertEqual(second[0][16, 0].item(), 16)
        self.assertEqual(third[0][0, 0].item(), 16)
        _, _, mask = trainer.batch([first, second, third], "cpu")
        self.assertEqual(mask[1, :16].sum().item(), 0)
        self.assertEqual(mask[1, 16:].sum().item(), 32)

    def test_trajectory_warms_each_recurrent_state(self):
        class MemoryNetwork:
            hidden = 1

            def step(self, x, state):
                state = state + x[:, 4:5]
                output = torch.cat((state, state * 0, state * 0 - 100, state * 0 - 100), 1)
                return output, state

        x = torch.zeros(2, 2, 16)
        x[0, 0, 4] = 1
        y = torch.zeros(2, 2, 2)
        mask = torch.tensor([[0., 1.], [1., 0.]])
        with mock.patch.object(torch, "rand", return_value=torch.zeros(2)), \
             mock.patch.object(torch, "randn_like", side_effect=torch.zeros_like):
            loss = trainer.trajectory_loss(MemoryNetwork(), x, y, mask, horizon=1)
        self.assertAlmostEqual(loss.item(), .125, places=6)

    def test_recurrent_autograd(self):
        network = trainer.CompatibleGRU(4).double()
        x = torch.randn(1, 3, 16, dtype=torch.float64) * .1
        target = torch.randn(1, 3, 2, dtype=torch.float64) * .1
        trainer.nll(network(x)[0], target).mean().backward()
        epsilon = 1e-5
        for name in trainer.PARAMETERS:
            parameter = getattr(network, name)
            index = tuple(0 for _ in parameter.shape)
            analytic = parameter.grad[index].item()
            with torch.no_grad():
                original = parameter[index].item()
                parameter[index] = original + epsilon
                plus = trainer.nll(network(x)[0], target).mean().item()
                parameter[index] = original - epsilon
                minus = trainer.nll(network(x)[0], target).mean().item()
                parameter[index] = original
            self.assertAlmostEqual(analytic, (plus - minus) / (2 * epsilon), places=7, msg=name)

    def test_rollout_diagnostics_is_repeatable_and_held_out(self):
        network = trainer.CompatibleGRU(8)
        x = torch.zeros(32, 16)
        y = torch.zeros(32, 2)
        result = trainer.rollout_diagnostics(network, [(x, y)], "cpu")
        self.assertEqual(result["windows"], 2)
        self.assertEqual(result, trainer.rollout_diagnostics(network, [(x, y)], "cpu"))
        self.assertGreater(result["mean_abs_yaw_deg"], 0)
        self.assertIsNone(trainer.rollout_diagnostics(network, [(x[:8], y[:8])], "cpu"))

    def test_export_rejects_nan(self):
        network = trainer.CompatibleGRU(4)
        with torch.no_grad():
            network.bo[0] = math.nan
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "model.model"
            with self.assertRaisesRegex(ValueError, "weights"):
                trainer.export_model(network, 1000, -1, path)
            self.assertFalse(path.exists())


if __name__ == "__main__":
    unittest.main()
