"""Build the aftermath update on top of the published wheel/shader fix."""
from pathlib import Path
import hashlib,zipfile,argparse
p=argparse.ArgumentParser();p.add_argument('--base',type=Path,required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
root=Path(__file__).resolve().parent
assert hashlib.sha256(a.base.read_bytes()).hexdigest()=='a847ba9f94820794f91f9e31f647c12020e40584b0cb19bd9d733a4f01ac6883'
assert a.base.resolve()!=a.out.resolve()
classes=('com/fullfud/fullfud/client/particle/DroneParticleManager','com/fullfud/fullfud/core/DroneExplosionEffects')
with zipfile.ZipFile(root/'build/libs/field-dynamics-1.0.0.jar') as patch:
 changes={n:patch.read(n) for n in patch.namelist() if any(n==c+'.class' or n.startswith(c+'$') for c in classes)}
 assert all(c+'.class' in changes for c in classes)
 a.out.parent.mkdir(parents=True,exist_ok=True)
 with zipfile.ZipFile(a.base) as old,zipfile.ZipFile(a.out,'w',zipfile.ZIP_DEFLATED) as z:
  oldnames=set(old.namelist())
  for info in old.infolist():z.writestr(info,changes.pop(info.filename,old.read(info)))
  for n,b in changes.items():
   info=zipfile.ZipInfo(n,(2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,b)
 with zipfile.ZipFile(a.out) as z:assert z.testzip() is None
print(hashlib.sha256(a.out.read_bytes()).hexdigest())
