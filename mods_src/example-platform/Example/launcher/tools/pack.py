"""Pack a clean, distributable game client. Requires Python 3.11+."""
from pathlib import Path
import argparse
import hashlib
import json
import zipfile


def pack(source: Path, target: Path):
    source = source.resolve(strict=True)
    target = target.resolve()
    if not source.is_dir() or target.is_relative_to(source):
        raise ValueError("Choose a directory and an output path outside it")
    files = {}
    paths = sorted(source.rglob("*"))
    if any(p.is_symlink() or not p.resolve().is_relative_to(source) for p in paths):
        raise ValueError("Directory contains links outside the client or symbolic links")
    entries = [p for p in paths if p.is_file() and p != source / "manifest.json"]
    if not entries or len(entries) >= 100000:
        raise ValueError("Expected 1..99999 files")
    if sum(p.stat().st_size for p in entries) > 15 * 1024**3:
        raise ValueError("Client too large")
    with zipfile.ZipFile(target, "x", compression=zipfile.ZIP_DEFLATED) as archive:
        for path in entries:
            name = path.relative_to(source).as_posix()
            sha = hashlib.sha256()
            length = 0
            with path.open("rb") as src, archive.open(name, "w", force_zip64=True) as dst:
                while data := src.read(1024 * 1024):
                    length += len(data)
                    sha.update(data)
                    dst.write(data)
            files[name] = {"size": length, "sha256": sha.hexdigest()}
        manifest = json.dumps({"files": files}, ensure_ascii=False).encode("utf-8")
        archive.writestr("manifest.json", manifest)
    if target.stat().st_size > 8 * 1024**3:
        raise ValueError("ZIP exceeds 8 GiB")
    with target.open("rb") as f:
        print(json.dumps({"hash": hashlib.file_digest(f, "sha256").hexdigest(),
                          "manifest": hashlib.sha256(manifest).hexdigest(), "files": len(files)}, indent=2))


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source", type=Path)
    cli.add_argument("output", type=Path)
    args = cli.parse_args()
    pack(args.source, args.output)
