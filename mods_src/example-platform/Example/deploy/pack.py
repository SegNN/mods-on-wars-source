"""Build a file index from a clean staging tree. Never export a player's entire game folder."""
import hashlib, json, shutil, sys, zipfile
from pathlib import Path

def build(source, out):
    blobs = out/'blobs'
    blobs.mkdir(parents=True,exist_ok=True)
    files = {}
    seen = set()
    for folder in ('mods','config','tacz','emotes','shaderpacks','resourcepacks','defaultconfigs','datapacks'):
        for f in sorted((source/folder).rglob('*')):
            if not f.is_file(): continue
            if f.name.lower() in {'server_secret.txt','game-secret.txt','auth_credentials.json','wallet_outbox.json'}:
                raise ValueError('Server-only file in client staging: '+f.name)
            if folder=='shaderpacks' and f.name.lower().endswith('.txt'): continue
            name = f.relative_to(source).as_posix()
            if not f.resolve().is_relative_to(source.resolve()) or name.lower() in seen:
                raise ValueError(name)
            if folder=='mods' and (f.parent!=source/'mods' or f.suffix!='.jar' or f.name=='fpservers-1.0.2.jar'):
                continue
            seen.add(name.lower())
            with f.open('rb') as stream:
                sha=hashlib.file_digest(stream,'sha256').hexdigest()
            dest=blobs/sha
            if not dest.exists(): shutil.copyfile(f,dest)
            files[name]=dict(size=f.stat().st_size,sha256=sha)
    if not any(n.startswith('mods/') for n in files): raise ValueError('Missing mods')
    write_index(files,out)

def write_index(files,out):
    raw=json.dumps(files,sort_keys=True,separators=(',',':')).encode()
    digest=lambda b:hashlib.sha256(b).hexdigest()
    manifest=json.dumps({'files':{'files.json':dict(size=len(raw),sha256=digest(raw))}}).encode()
    with zipfile.ZipFile(out/'pack.zip','w',zipfile.ZIP_DEFLATED) as z:
        for name,data in [('files.json',raw),('manifest.json',manifest)]:
            z.writestr(zipfile.ZipInfo(name),data,compress_type=zipfile.ZIP_DEFLATED)
    meta=dict(program='files.json',hash=digest((out/'pack.zip').read_bytes()),manifest=digest(manifest))
    (out/'meta.json').write_text(json.dumps(meta))
    print(len(files),meta)

if __name__=='__main__': build(Path(sys.argv[1]),Path(sys.argv[2]))
