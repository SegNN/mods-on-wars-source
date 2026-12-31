
import json,hashlib,zipfile,os
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
base=Path('E:/example-publish'); objects=base/'repo/objects'
meta=json.loads((base/'github.json').read_bytes()); cipher=AESGCM(bytes.fromhex(meta['key']))
def sha(b):return hashlib.sha256(b).hexdigest()
raw=(objects/meta['index']).read_bytes()
assert sha(raw)==meta['index']
index=json.loads(cipher.decrypt(raw[:12],raw[12:],None))
def put(data):
 nonce=os.urandom(12); raw=nonce+cipher.encrypt(nonce,data,None); h=sha(raw);(objects/h).write_bytes(raw);return h
pack=(base/'pack.zip').read_bytes()
entries=json.loads(zipfile.ZipFile(base/'pack.zip').read('files.json'))
setup=Path('dist/GameSetup.exe').read_bytes()
required={e['sha256']:e['size'] for e in entries.values()}
required.update({sha(pack):len(pack),sha(setup):len(setup)})
new=0
for h,size in required.items():
 if h in index:continue
 if h==sha(pack):data=pack
 elif h==sha(setup):data=setup
 else:
  paths=[base/'blobs'/h,*[Path(os.environ['APPDATA'])/'Example/game'/n for n,e in entries.items() if e['sha256']==h]]
  p=next((p for p in paths if p.is_file() and p.stat().st_size==size and sha(p.read_bytes())==h),None)
  assert p is not None, h
  data=p.read_bytes()
 assert sha(data)==h
 spans=[]
 for pos in range(0,len(data),8*1024*1024):
  block=data[pos:pos+8*1024*1024];spans.append([put(block),0,len(block)])
 index[h]=spans;new+=1
index={h:index[h] for h in required}
meta.update(index=put(json.dumps(index,separators=(',',':')).encode()),release=sha(pack))
(base/'github.json').write_text(json.dumps(meta))
print('Updated entries',new,'release',sha(pack))
