"""Refresh the Example client using the server-side verified profile export."""
import hashlib, json, shutil, sys, zipfile
from pathlib import Path
src,release,out=map(Path,sys.argv[1:])
out.mkdir(parents=True,exist_ok=True)
target=out/'Example.mrpack'
base='https://31-77-120-180.sslip.io'
def digest(path):
    with path.open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
with zipfile.ZipFile(src) as z, zipfile.ZipFile(target,'x',zipfile.ZIP_DEFLATED,compresslevel=1) as new:
    for old in z.infolist():
        n=old.filename
        if n=='overrides/mods/fpservers-1.0.2.jar':continue
        if n=='overrides/mods/flpsvo-1.0.2.jar':
            new.write(release,n,compress_type=zipfile.ZIP_STORED)
        elif n=='overrides/config/fpsvo/menu.json':
            cfg=json.loads(z.read(old))
            cfg.update(title='Example',serverName='Example',serverAddress='31.77.120.180:25567',newsUrl=base+'/api/news',statusUrl=base+'/api/status')
            new.writestr(n,json.dumps(cfg,ensure_ascii=False,indent=2))
        elif n=='modrinth.index.json':
            spec=json.loads(z.read(old))
            spec['versionId']='1.0.1'
            new.writestr(n,json.dumps(spec))
        else:
            with z.open(old) as r,new.open(n,'w') as w:shutil.copyfileobj(r,w,1<<20)
with zipfile.ZipFile(target) as z:
    assert z.testzip() is None
    assert hashlib.sha256(z.read('overrides/mods/flpsvo-1.0.2.jar')).hexdigest()==digest(release)
    assert 'overrides/config/fpsvo/menu.json' in z.namelist()
    print('mods',sum(i.startswith('overrides/mods/') for i in z.namelist()))
manifest=json.dumps({'files':{target.name:dict(size=target.stat().st_size,sha256=digest(target))}}).encode()
bundle=out/'pack.zip'
with zipfile.ZipFile(bundle,'x') as z:
    z.write(target,target.name)
    z.writestr('manifest.json',manifest)
meta=dict(hash=digest(bundle),manifest=hashlib.sha256(manifest).hexdigest(),program=target.name)
(out/'meta.json').write_text(json.dumps(meta))
print(meta,flush=True)
