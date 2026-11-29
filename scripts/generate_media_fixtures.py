"""Generate synthetic media locally; never require users' files or large git fixtures."""
import argparse
import json
from pathlib import Path
import struct
import subprocess
import wave
import zlib


def generate(folder):
    folder.mkdir(parents=True, exist_ok=True)
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", 1, 1, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(b"\0\xff\0\0")) + chunk(b"IEND", b"")
    (folder / "synthetic.png").write_bytes(png)
    with wave.open(str(folder / "synthetic.wav"), "wb") as stream:
        stream.setparams((1, 2, 8000, 0, "NONE", "not compressed"))
        stream.writeframes(b"\0\0" * 8000)
    subprocess.run([
        "ffmpeg", "-nostdin", "-v", "error", "-y", "-f", "lavfi",
        "-i", "color=c=blue:s=32x32:r=2:d=1", "-an", "-c:v", "libx264",
        "-pix_fmt", "yuv420p", str(folder / "synthetic.mp4"),
    ], check=True)
    (folder / "empty.mp4").write_bytes(b"")
    (folder / "corrupt.png").write_bytes(png[:16])
    for name, size in [("video-limit.bin", 50 * 1024 * 1024), ("video-over-limit.bin", 50 * 1024 * 1024 + 1)]:
        with (folder / name).open("wb") as stream:
            stream.truncate(size)
    cases = [
        ("synthetic.png", "image/png", None, "valid"),
        ("synthetic.wav", "audio/wav", 1000, "valid"),
        ("synthetic.mp4", "video/mp4", 1000, "valid"),
        ("empty.mp4", "video/mp4", None, "empty"),
        ("corrupt.png", "image/png", None, "corrupted"),
        ("video-limit.bin", "application/octet-stream", None, "size-only"),
        ("video-over-limit.bin", "application/octet-stream", None, "size-only"),
    ]
    manifest = [
        dict(file=name, mime=mime, byte_count=(folder / name).stat().st_size,
             duration_ms=duration, purpose=purpose)
        for name, mime, duration, purpose in cases
    ]
    (folder / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return manifest


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, default=Path(".local/media-fixtures"))
    args = parser.parse_args()
    print(json.dumps(generate(args.out), indent=2))
