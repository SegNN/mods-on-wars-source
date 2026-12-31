"""Build the encrypted GitHub fallback using ONLY the signed release's file list.
Run from Example with argument pointing at a private work directory containing
pack.zip from the release, a repo/ checkout and optionally missing blobs/.
Only repo/objects is public. Transfer github.json separately to server state.
"""
import json, hashlib, zipfile, os, sys
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

base = Path(sys.argv[1]).resolve()
objects = base / 'repo' / 'objects'
objects.mkdir(parents=True, exist_ok=True)
def digest(b):
    return hashlib.sha256(b).hexdigest()

pack = (base/'pack.zip').read_bytes()
files = json.loads(zipfile.ZipFile(base/'pack.zip').read('files.json'))
setup = Path('dist/GameSetup.exe').read_bytes()
source = [Path(os.environ['APPDATA'])/'Example/game', Path('E:/gh_sborka_check')]
missing = {}
paths = {}
for name, entry in sorted(files.items()):
    sha = entry['sha256']
    if sha in paths:
        continue
    for p in [base/'blobs'/sha, *(r/name for r in source)]:
        if p.is_file() and p.stat().st_size == entry['size'] and digest(p.read_bytes()) == sha:
            paths[sha] = p
            break
    else:
        missing[sha] = entry['size']
if missing:
    (base/'missing.txt').write_text(''.join(f'{h}\n' for h in missing))
    sys.exit(f'Missing {len(missing)} blobs ({sum(missing.values())} bytes)')
key = AESGCM.generate_key(bit_length=256)
cipher = AESGCM(key)
def publish(data):
    nonce = os.urandom(12)
    obj = nonce + cipher.encrypt(nonce, bytes(data), None)
    h = digest(obj)
    (objects/h).write_bytes(obj)
    return h

index, buf, spans = {}, bytearray(), []
def flush():
    if buf:
        h = publish(buf)
        for sha, offset, length in spans:
            index[sha].append([h, offset, length])
        buf.clear()
        spans.clear()

def add(data, sha):
    assert digest(data) == sha
    if sha in index:
        return
    index[sha] = []
    pos = 0
    while pos < len(data):
        n = min(len(data)-pos, 8*1024*1024-len(buf))
        spans.append((sha,len(buf),n))
        buf.extend(data[pos:pos+n])
        pos += n
        if len(buf) == 8*1024*1024:
            flush()
add(pack, digest(pack))
add(setup, digest(setup))
flush()
for sha, p in paths.items():
    add(p.read_bytes(),sha)
flush()
meta = dict(key=key.hex(),index=publish(json.dumps(index,separators=(',',':')).encode()),release=digest(pack))
(base/'github.json').write_text(json.dumps(meta))
print(len(files),'files,',len(index),'unique entries, release',digest(pack))

