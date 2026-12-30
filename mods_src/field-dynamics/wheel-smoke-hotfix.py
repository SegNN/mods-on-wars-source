"""Apply the wheel and smoke fix to the published mods without replacing unrelated patches."""
from pathlib import Path
import hashlib,zipfile,argparse
p=argparse.ArgumentParser();p.add_argument('--base',type=Path,required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
root=Path(__file__).resolve().parent
spec={
 'ivf-0.1.0.jar':('2076c7e25b284a6ca7dd7b708efd01203393c5c5ad6fb4ccd4b9cd3148de7f64',('ivf/humvee/HumveeRig','ivf/physics/vehicle/WheeledVehicle')),
 'shadedwar-3.0.0-FP.737+forge-1.20.1.jar':('0705e2ea28cc835ebb161c3a8dc5b8342095e1838f47d7f78cd5f9ff3ecadef2',('com/fullfud/fullfud/client/particle/DroneParticleManager','com/fullfud/fullfud/client/render/ShahedDroneRenderer','com/fullfud/fullfud/client/render/Shahed238DroneRenderer','com/fullfud/fullfud/client/render/DistantModelRendering'))}
a.out.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(root/'build/libs/field-dynamics-1.0.0.jar') as patch:
 for name,(expected,classes) in spec.items():
  base=a.base/name
  assert hashlib.sha256(base.read_bytes()).hexdigest()==expected,name
  changes={n:patch.read(n) for n in patch.namelist() if any(n==c+'.class' or n.startswith(c+'$') for c in classes)}
  assert all(c+'.class' in changes for c in classes)
  assert b'runningGearFailed' in changes.get('ivf/humvee/HumveeRig.class',b'runningGearFailed')
  out=a.out/name
  assert out.resolve()!=base.resolve()
  with zipfile.ZipFile(base) as old,zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
   for info in old.infolist():
    z.writestr(info,changes.pop(info.filename,old.read(info)))
   assert not changes
  with zipfile.ZipFile(out) as z:assert z.testzip() is None
  print(name,hashlib.sha256(out.read_bytes()).hexdigest())
