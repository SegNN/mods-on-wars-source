"""Готовит проверенный classpath из исходных модов или клона репозитория сборки."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parent
REVISIONS = (
    "d6d1907d12b0cf232376cb85f70623ae3857608b",
    "359215028f5fe944115959142d138ff2b9a5bd85",
)


def git(repo, *args, data=None):
    return subprocess.run(
        ["git", "-C", str(repo), *args],
        input=data, stdout=subprocess.PIPE, check=True,
    ).stdout


def from_git(repo):
    # Берём только JAR в корне mods. В новой ревизии нет части зависимостей.
    jars = {}
    for revision in REVISIONS:
        for record in git(repo, "ls-tree", "-z", revision + ":mods").split(b"\0"):
            if not record:
                continue
            entry, raw = record.split(b"\t", 1)
            name = raw.decode("utf-8")
            if entry.startswith(b"100") and name.endswith(".jar"):
                jars.setdefault(name.split("]")[-1], (revision, name))

    def load(name, expected):
        if name not in jars:
            raise FileNotFoundError(name)
        revision, filename = jars[name]
        obj = git(repo, "cat-file", "blob", f"{revision}:mods/{filename}")
        if obj.startswith(b"version https://git-lfs.github.com/spec/v1\n"):
            if f"oid sha256:{expected}".encode() not in obj.splitlines():
                raise ValueError(f"Другая версия Git LFS для {filename}")
            obj = git(repo, "lfs", "smudge", "--", f"mods/{filename}", data=obj)
        return obj
    return load


def from_folder(folder):
    def load(name, _expected):
        candidates = [p for p in folder.glob("*.jar") if p.name.split("]")[-1] == name]
        if len(candidates) != 1:
            raise FileNotFoundError(f"Ожидался один исходный JAR {name} в {folder}")
        return candidates[0].read_bytes()
    return load


def prepare(source, repo):
    if not source.is_dir():
        raise FileNotFoundError(source)
    dest = ROOT / "compilemods"
    if dest.resolve() == source.resolve():
        raise ValueError("Исходный каталог и compilemods должны различаться")
    dest.mkdir(exist_ok=True)
    inputs = (ROOT / "compile-list.txt").read_text(encoding="utf-8").splitlines()
    expected = {name: sha for sha, name in (line.split("  ", 1) for line in inputs)}
    if len(expected) != len(inputs):
        raise ValueError("Повтор имени в compile-list.txt")
    extra = {p.name for p in dest.glob("*.jar")} - set(expected)
    if extra:
        raise ValueError(f"Лишние JAR в compilemods: {sorted(extra)}")
    load = from_git(source) if repo else from_folder(source)
    for name, sha in expected.items():
        if Path(name).name != name or "/" in name or "\\" in name or not name.endswith(".jar"):
            raise ValueError(name)
        f = dest / name
        payload = f.read_bytes() if f.exists() else load(name, sha)
        if hashlib.sha256(payload).hexdigest() != sha:
            raise ValueError(f"Контрольная сумма {name} отличается. Нужен оригинал до установки патча.")
        if not f.exists():
            with f.open("xb") as out:
                out.write(payload)
        with zipfile.ZipFile(f) as z:
            if z.testzip() is not None:
                raise ValueError(name)
        print(name)
    print("Проверено зависимостей", len(expected))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--pack-repo", type=Path, help="Клон сборки с историей и Git LFS")
    source.add_argument("--mods", type=Path, help="Полная папка mods перед обновлением")
    args = parser.parse_args()
    prepare(args.pack_repo or args.mods, args.pack_repo is not None)
