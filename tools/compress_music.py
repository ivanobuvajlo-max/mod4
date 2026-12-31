"""Пакетно сжимает MP3/WAV/FLAC/M4A в лёгкий .ogg (Vorbis) для Lumen.

Многопоточно (ThreadPoolExecutor), ~1 МБ на трек при 96–112 кбит/с.
Требует установленный ffmpeg в PATH.

Примеры:
    python3 tools/compress_music.py "D:/Music" --out ".minecraft/lumen_music"
    python3 tools/compress_music.py ./songs --bitrate 112 --jobs 8
"""
import argparse
import os
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

EXTS = {".mp3", ".wav", ".flac", ".m4a", ".aac", ".wma", ".ogg"}


def convert(src: Path, dst: Path, bitrate: int, force: bool) -> tuple[Path, bool, str]:
    if dst.exists() and not force:
        return src, True, "skip (exists)"
    dst.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        "ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
        "-i", str(src), "-vn",
        "-c:a", "libvorbis", "-b:a", f"{bitrate}k", "-ar", "44100", "-ac", "2",
        str(dst),
    ]
    try:
        proc = subprocess.run(cmd, capture_output=True, text=True)
        if proc.returncode == 0:
            return src, True, "ok"
        return src, False, proc.stderr.strip().splitlines()[-1] if proc.stderr.strip() else "ffmpeg error"
    except Exception as exc:  # noqa: BLE001
        return src, False, str(exc)


def main() -> int:
    parser = argparse.ArgumentParser(description="Batch-compress music to lightweight .ogg for Lumen.")
    parser.add_argument("input", nargs="?", default=".", help="folder with source tracks")
    parser.add_argument("--out", default="lumen_music", help="output folder (default: ./lumen_music)")
    parser.add_argument("--bitrate", type=int, default=112, help="Vorbis bitrate kbps (96-112 recommended)")
    parser.add_argument("--jobs", type=int, default=0, help="parallel workers (default: CPU count)")
    parser.add_argument("--force", action="store_true", help="re-encode even if .ogg exists")
    args = parser.parse_args()

    if shutil.which("ffmpeg") is None:
        print("ERROR: ffmpeg not found in PATH. Install it first (https://ffmpeg.org).", file=sys.stderr)
        return 1

    src_dir = Path(args.input).expanduser().resolve()
    out_dir = Path(args.out).expanduser().resolve()
    if not src_dir.is_dir():
        print(f"ERROR: input folder not found: {src_dir}", file=sys.stderr)
        return 1

    tracks = sorted(p for p in src_dir.rglob("*") if p.is_file() and p.suffix.lower() in EXTS)
    if not tracks:
        print(f"No audio files found in {src_dir}")
        return 0

    out_dir.mkdir(parents=True, exist_ok=True)
    jobs = args.jobs if args.jobs > 0 else (os.cpu_count() or 4)
    print(f"Compressing {len(tracks)} tracks -> {out_dir} @ {args.bitrate} kbps, {jobs} workers")

    ok = fail = 0
    with ThreadPoolExecutor(max_workers=jobs) as pool:
        futures = {
            pool.submit(convert, src, out_dir / (src.stem + ".ogg"), args.bitrate, args.force): src
            for src in tracks
        }
        for future in as_completed(futures):
            src, success, msg = future.result()
            if success:
                ok += 1
            else:
                fail += 1
                print(f"  FAIL {src.name}: {msg}", file=sys.stderr)

    print(f"Done: {ok} ok, {fail} failed. Put the .ogg files into .minecraft/lumen_music")
    return 0 if fail == 0 else 2


if __name__ == "__main__":
    raise SystemExit(main())
