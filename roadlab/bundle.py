"""Repack the four original, matching private distribution files. Fail closed on ABI loss."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from hashlib import sha256
from api import declarations,modname
from originals import mods
import sys,datetime,shutil

def check(path):
    if path.exists():
        bak=path.with_name(path.name+'.bak-'+datetime.date.today().isoformat())
        if not bak.exists():shutil.copy2(path,bak)

def pack():
    staging=Path('runtime')
    staging.mkdir(exist_ok=True)
    files={x:{} for x in mods}
    with ZipFile('build/libs/roadlab.jar') as patches:
        for path in patches.namelist():
            if path.endswith('.class'):
                files[modname(path)][path]=patches.read(path)
            if path.endswith('.glsl'):
                files['effects'][path]=patches.read(path)
    files['medical']['META-INF/voxel-license.txt']=Path('../mods_oss/Medical-Remedies-1.2.1.0/src/main/resources/META-INF/voxel-license.txt').read_bytes()
    import gear
    files['vehicle'].update(gear.build())
    for key,source in mods.items():
        dest=staging/(key+'.jar')
        if not files[key] or source.read_bytes()!=Path('deps',key+'.jar').read_bytes():raise ValueError(key)
        check(dest)
        with ZipFile(source) as incoming,ZipFile(dest,'w',compression=ZIP_DEFLATED,compresslevel=5) as outgoing:
            assert len(incoming.namelist())==len(set(incoming.namelist()))
            for path in incoming.namelist():
                assert not path.upper().endswith(('.RSA','.DSA','.SF'))
                if path in files[key]:
                    if path.endswith('.class'):
                        lost=declarations(incoming.read(path))-declarations(files[key][path])
                        assert not [d for d in lost if not d[2]&2 and d[0]!='<clinit>'],(path,lost)
                else:outgoing.writestr(path,incoming.read(path))
            for path,body in sorted(files[key].items()):outgoing.writestr(path,body)
        with ZipFile(dest) as z,ZipFile(source) as old:
            assert z.testzip() is None
            assert not set(old.namelist())-set(z.namelist())
            assert not any('.bak-' in n or n.startswith('lab/') for n in z.namelist())
            assert z.read('META-INF/mods.toml')==old.read('META-INF/mods.toml')
            assert all(old.read(n)==z.read(n) for n in old.namelist() if n not in files[key])
        print(key,len(files[key]),sha256(dest.read_bytes()).hexdigest())

if __name__=='__main__':pack()
