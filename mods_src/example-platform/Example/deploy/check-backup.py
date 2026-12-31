"""Verify the GitHub fallback checkout without writing decrypted files."""
import hashlib
import json
from pathlib import Path
import sys
import zipfile
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

base = Path(sys.argv[1])
meta = json.loads((base/'github.json').read_bytes())
cipher = AESGCM(bytes.fromhex(meta['key']))
seen = set()
def read_block(h):
    data = (base/'repo'/'objects'/h).read_bytes()
    assert hashlib.sha256(data).hexdigest() == h
    seen.add(h)
    return cipher.decrypt(data[:12], data[12:], None)

index = json.loads(read_block(meta['index']))
with zipfile.ZipFile(base/'pack.zip') as archive:
    manifest = json.loads(archive.read('manifest.json'))
    raw = archive.read('files.json')
    assert hashlib.sha256(raw).hexdigest() == manifest['files']['files.json']['sha256']
    entries = json.loads(raw)
assert hashlib.sha256((base/'pack.zip').read_bytes()).hexdigest() == meta['release']
expected = {entry['sha256']:entry['size'] for entry in entries.values()}
expected[meta['release']] = (base/'pack.zip').stat().st_size
setup = Path("dist/GameSetup.exe")
expected[hashlib.sha256(setup.read_bytes()).hexdigest()] = setup.stat().st_size
assert expected.keys() == index.keys()
last = None
for h, spans in index.items():
    digest = hashlib.sha256()
    size = 0
    for block,offset,length in spans:
        if block != last:
            data = read_block(block)
            last = block
        assert 0 <= offset < offset+length <= len(data)
        digest.update(data[offset:offset+length])
        size += length
    assert digest.hexdigest() == h and size == expected[h]
print(len(entries), "files verified,", len(seen), "encrypted blocks incl. index, setup and pack OK")

