"""Run as root on the Example host after copying verified release files to a staging directory."""
import hashlib,json,os,shutil,sys,zipfile
from pathlib import Path
src=Path(sys.argv[1]).resolve()
root=Path('/opt/example')
app=root/'app'
state=root/'state'
def sha(f):
 with f.open('rb') as h:return hashlib.file_digest(h,'sha256').hexdigest()
meta=json.loads((src/'meta.json').read_text())
assert meta['program']=='files.json'
assert sha(src/'pack.zip')==meta['hash']
with zipfile.ZipFile(src/'pack.zip') as archive:
 assert hashlib.sha256(archive.read('manifest.json')).hexdigest()==meta['manifest']
 index=archive.read('files.json')
 assert json.loads(archive.read('manifest.json'))['files']['files.json']['sha256']==hashlib.sha256(index).hexdigest()
 entries=json.loads(index)
 assert entries and any(n.startswith('mods/') for n in entries)
blobs=app/'blobs'
for digest in set(e['sha256'] for e in entries.values()):
 assert len(digest)==64 and all(c in '0123456789abcdef' for c in digest)
 assert sha((src/'blobs'/digest) if (src/'blobs'/digest).exists() else blobs/digest)==digest
if not blobs.exists():
 (src/'blobs').rename(blobs)
else:
 for entry in entries.values():
  digest=entry['sha256']
  if (src/'blobs'/digest).exists(): (src/'blobs'/digest).replace(blobs/digest)
helper=sha(src/'GameSetup.exe')
assert (src/'setup.sha256').read_text().strip()==helper
(app/'components').mkdir(exist_ok=True)
component=app/'components'/(helper+'.exe')
shutil.copyfile(src/'GameSetup.exe',component.with_suffix('.next'))
component.with_suffix('.next').replace(component)
assert (src/'Example.exe').stat().st_size>1000000
project=state/'project.json'
data=json.loads(project.read_bytes())
for k in ('program','hash','manifest'):data[k]=meta[k]
tmp=project.with_suffix('.next')
tmp.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf8')
os.chown(tmp,1000,1000)
os.chmod(tmp,0o600)
for name in ('Example.exe','pack.zip'):
 staged=app/(name+'.next')
 shutil.copyfile(src/name,staged)
 staged.chmod(0o644)
 staged.replace(app/name)
tmp.replace(project)
print('Published',meta['hash'],sha(app/'Example.exe'))
