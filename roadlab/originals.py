import sys
from pathlib import Path
from zipfile import ZipFile
from shutil import copyfile
base=Path(sys.argv[1])/'mods'
def path(token):
    file,=[f for f in base.glob('*.jar') if token.lower() in f.name.lower()]
    return file
mods={'medical':path('marbledsfirstaid-'),'vehicle':path('Immersive Vehicles-'),'guns':path('tacz-forge-1.20.1-1.2.0'),'effects':path('[FP]allah')}
if __name__=='__main__':
    cache=Path('deps')
    cache.mkdir(exist_ok=True)
    for name,p in dict(mods,gecko=path('geckolib-forge')).items():
        dst=cache/(name+'.jar')
        if not dst.exists():copyfile(p,dst)
        assert dst.read_bytes()==p.read_bytes(),p
    with ZipFile(mods['guns']) as z:
        for i in z.namelist():
            if i.startswith('META-INF/jarjar/commons-math3-'):
                dst=cache/'math.jar'
                if not dst.exists():dst.write_bytes(z.read(i))
