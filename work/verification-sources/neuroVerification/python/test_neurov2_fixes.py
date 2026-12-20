"""Regression checks for NeuroV2 recording preparation and preflight."""
import importlib.util
from pathlib import Path
import struct
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[4]
SCRIPT = ROOT / "src/main/resources/assets/dimasik/neurov2/python/train.py"
SPEC = importlib.util.spec_from_file_location("neurov2_trainer", SCRIPT)
trainer = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(trainer)


def make_recording(root, frames):
    root.mkdir()
    data = bytearray(struct.pack(">4i", *trainer.FRAME_HEADER))
    for i, (error_yaw, dy, start) in enumerate(frames):
        features = [0.0] * trainer.INPUTS
        features[0] = error_yaw / 180
        data.extend(trainer.FRAME.pack(*features, dy, 0.0, start, (i + 1) * 50_000_000))
    (root / "part-00000001.frames").write_bytes(data)


class NeuroV2FixesTest(unittest.TestCase):
    def test_v5_motion_wrap_and_reset(self):
        a, b = [0.] * 22, [0.] * 22
        a[0], b[0], b[2], b[3] = 179/180, -179/180, 1/30, -2/20
        rows = list(trainer.motion_features([(a, (0, 0)), (b, (0, 0))]))
        self.assertEqual(rows[0][0][-2:], (0, 0))
        self.assertAlmostEqual(rows[1][0][22], 3/30)
        self.assertAlmostEqual(rows[1][0][23], -2/20)

    def test_target_motion_is_interpolated_and_resets_are_respected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "capture.frames"
            make_recording(root, [(10 + i * 20, 0, i in (0, 10)) for i in range(20)])
            sequences = trainer.read_frame_part(root / "part-00000001.frames")
            first, second = sequences
            self.assertAlmostEqual(first[0][0][0] * 180, 10, places=4)
            self.assertAlmostEqual(first[0][2][0][0] * 180, 20, places=4)
            self.assertAlmostEqual(second[0][0][0] * 180, 210 - 360, places=4)

    def test_preflight_rejects_fragmented_recording_without_output(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "capture.frames"
            make_recording(root, [(0, 1, i % 2 == 0) for i in range(16)])
            output = Path(directory) / "candidate.model"
            result = subprocess.run([sys.executable, str(SCRIPT), "--samples", str(root),
                                     "--output", str(output), "--validate-only"],
                                    capture_output=True, text=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("Need 16 usable samples", result.stdout)
            self.assertFalse(output.exists())

    def test_preflight_accepts_valid_recording_without_training(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "capture.frames"
            make_recording(root, [(0, 1, i == 0) for i in range(24)])
            output = Path(directory) / "candidate.model"
            result = subprocess.run([sys.executable, str(SCRIPT), "--samples", str(root),
                                     "--output", str(output), "--validate-only"],
                                    capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("VALID recording", result.stdout)
            self.assertFalse(output.exists())

    def test_small_recording_trains_and_exports_probe(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "capture.frames"
            make_recording(root, [(i * 0.5, 0.5, i == 0) for i in range(32)])
            output, probe = Path(directory) / "candidate.model", Path(directory) / "probe.bin"
            result = subprocess.run([sys.executable, str(SCRIPT), "--samples", str(root),
                                     "--output", str(output), "--probe", str(probe),
                                     "--epochs", "2", "--hidden", "4", "--threads", "1"],
                                    capture_output=True, text=True)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertEqual(struct.unpack_from(">4i", output.read_bytes()), (0x534E4149, 5, 24, 2))
            self.assertEqual(struct.unpack_from(">2i", probe.read_bytes()), (24, 4))


if __name__ == "__main__":
    unittest.main()
