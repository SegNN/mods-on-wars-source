"""Private release, exact baseline names. Supply original pack directory and a NEW zip filename."""
from originals import mods, path
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile, ZIP_STORED
import io,sys

def publish():
    target=Path(sys.argv[2])
    assets={**mods, 'fleet':path('MTS Official Pack')}
    manifest=[]
    original=[]
    with ZipFile(target,'x',compression=ZIP_STORED,allowZip64=True) as outer:
        for key,source in assets.items():
            body=Path('runtime',key+'.jar').read_bytes()
            entry='mods/'+source.name
            with ZipFile(source) as before,ZipFile(io.BytesIO(body)) as after:
                names=after.namelist()
                assert len(set(names))==len(names)
                assert not any('.bak-' in n or n.startswith('lab/') for n in names)
                assert not set(before.namelist())-set(names)
                assert before.read('META-INF/mods.toml')==after.read('META-INF/mods.toml')
                assert after.testzip() is None
                if key=='fleet':
                    changed=[p for p in names if before.read(p)!=after.read(p)]
                    assert len(changed)==50,changed
                    assert all(p.startswith('assets/mtsofficialpack/') for p in changed)
            outer.writestr(entry,body)
            manifest.append(sha256(body).hexdigest()+'  '+entry)
            original.append(sha256(source.read_bytes()).hexdigest()+'  '+entry)
        for key,values in [('SHA256SUMS',manifest),('BASELINE-SHA256',original)]:
            outer.writestr(key+'.txt','\n'.join(values)+'\n')
        for f in ('INSTALL-RU.txt','README.md','Tracks-50.md'):
            outer.write(f)
    with ZipFile(target) as outer:
        assert outer.testzip() is None
        for line in manifest:
            digest,entry=line.split('  ',1)
            assert sha256(outer.read(entry)).hexdigest()==digest
    print(len(manifest),'jars verified',sha256(target.read_bytes()).hexdigest())

if __name__=='__main__':publish()
