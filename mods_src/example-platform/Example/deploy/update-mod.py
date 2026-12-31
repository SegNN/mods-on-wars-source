
import json,zipfile,hashlib,shutil,time,os,sys
from pathlib import Path
src=Path(sys.argv[1]);app=Path('/opt/example/app');state=Path('/opt/example/state')
assert src.is_file() and src.suffix=='.jar'
project=state/'project.json'
backup=Path('/opt/example/mod-backup-'+str(time.time_ns()));backup.mkdir()
for p in [app/'pack.zip',project,state/'github.json']:
 shutil.copy2(p,backup/p.name)
raw=src.read_bytes();sha=lambda b:hashlib.sha256(b).hexdigest();digest=sha(raw)
(app/'blobs'/digest).write_bytes(raw)
with zipfile.ZipFile(app/'pack.zip') as z:files=json.loads(z.read('files.json'))
name='mods/'+src.name
assert name in files
files[name]={'size':len(raw),'sha256':digest}
index=json.dumps(files,sort_keys=True,separators=(',',':')).encode()
manifest=json.dumps({'files':{'files.json':{'size':len(index),'sha256':sha(index)}}}).encode()
tmp=app/'pack.zip.next'
with zipfile.ZipFile(tmp,'w',zipfile.ZIP_DEFLATED) as z:
 z.writestr('files.json',index);z.writestr('manifest.json',manifest)
data=json.loads(project.read_bytes());data.update(hash=sha(tmp.read_bytes()),manifest=sha(manifest))
tmp.replace(app/'pack.zip')
nextfile=project.with_suffix('.next');nextfile.write_text(json.dumps(data,ensure_ascii=False,indent=2))
st=project.stat();os.chown(nextfile,st.st_uid,st.st_gid);os.chmod(nextfile,0o600);nextfile.replace(project)
print('Published',name,digest,'pack',data['hash'])
