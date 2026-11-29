"""Synthetic fixture checks; FFmpeg is required for the media generator."""
import importlib.util
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "generate_media_fixtures.py"
spec = importlib.util.spec_from_file_location("media_fixtures", SCRIPT)
fixtures = importlib.util.module_from_spec(spec)
spec.loader.exec_module(fixtures)


@unittest.skipUnless(shutil.which("ffmpeg"), "FFmpeg required")
class MediaFixturesTest(unittest.TestCase):
    def test_generated_media_and_exact_byte_boundaries(self):
        with tempfile.TemporaryDirectory() as temporary:
            folder = Path(temporary)
            manifest = fixtures.generate(folder)
            self.assertEqual(7, len(manifest))
            for name in ["synthetic.png", "synthetic.wav", "synthetic.mp4"]:
                with self.subTest(name=name):
                    subprocess.run(
                        ["ffmpeg", "-v", "error", "-i", str(folder / name), "-f", "null", "-"],
                        capture_output=True, check=True,
                    )
            self.assertEqual(52428800, (folder / "video-limit.bin").stat().st_size)
            self.assertEqual(52428801, (folder / "video-over-limit.bin").stat().st_size)
            self.assertEqual(0, (folder / "empty.mp4").stat().st_size)
            corrupt = subprocess.run(
                ["ffmpeg", "-v", "error", "-i", str(folder / "corrupt.png"), "-f", "null", "-"],
                capture_output=True,
            )
            self.assertNotEqual(0, corrupt.returncode)
