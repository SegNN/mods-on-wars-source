"""Import the user-provided Skyfront flight mesh, preserving per-face UVs.
Run from Field Dynamics. Requires NumPy and Pillow. No source mod code is executed.
"""
from pathlib import Path
import json,math
import numpy as np
base=Path(__file__).parent
asset=base/'src/main/resources/assets/fielddynamics'
data=json.loads((base/'model_sources/oreshnik/oreshnik_flight.geo.json').read_bytes())['minecraft:geometry'][0]
width=data['description']['texture_width'];height=data['description']['texture_height']
# GeckoLib cube faces in Bedrock coordinates. The global root turn aligns the
# flight mesh with its old engine. We author directly along local +Z instead.
faces={'north':[(1,0,0),(0,0,0),(0,1,0),(1,1,0)],
'south':[(0,0,1),(1,0,1),(1,1,1),(0,1,1)],
'west':[(0,0,0),(0,0,1),(0,1,1),(0,1,0)],
'east':[(1,0,1),(1,0,0),(1,1,0),(1,1,1)],
'up':[(0,1,1),(1,1,1),(1,1,0),(0,1,0)],
'down':[(0,0,0),(1,0,0),(1,0,1),(0,0,1)]}
def rotation(degrees):
 x,y,z=np.radians(degrees);cx,sx,cy,sy,cz,sz=np.cos(x),np.sin(x),np.cos(y),np.sin(y),np.cos(z),np.sin(z)
 return np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
quads=[];allpoints=[]
for bone in data['bones']:
 for cube in bone.get('cubes',[]):
  origin=np.array(cube['origin']);size=np.array(cube['size']);pivot=np.array(cube.get('pivot',[0,0,0]));r=rotation(cube.get('rotation',[0,0,0]))
  assert isinstance(cube['uv'],dict),'Per-face UV required'
  for name,uv in cube['uv'].items():
   if name not in faces:continue
   points=[r@(origin+size*np.array(c)-pivot)+pivot for c in faces[name]]
   # Image origin is upper left. OBJ V is measured from the bottom.
   u,v=uv['uv'];w,h=uv['uv_size']
   coords=[(u+w,v+h),(u,v+h),(u,v),(u+w,v)]
   quads.append((points,[(a/width,1-b/height) for a,b in coords]));allpoints.extend(points)
points=np.asarray(allpoints);lo=points.min(0);hi=points.max(0)
scale=9.6/(hi[2]-lo[2]);center=(lo+hi)*.5
vertices=[];uvs=[];normals=[];outfaces=[]
for points,coords in quads:
 p=np.array([[-(a[0]-center[0]),a[1]-center[1],hi[2]-a[2]] for a in points])*scale
 normal=np.cross(p[1]-p[0],p[2]-p[0]);normal/=np.linalg.norm(normal)
 n=len(vertices)+1
 vertices.extend(p);uvs.extend(coords);normals.extend([normal]*4)
 outfaces.extend([(n,n+1,n+2),(n,n+2,n+3)])
out=asset/'models/entity/oreshnik.obj'
with out.open('w',encoding='ascii',newline='\n') as f:
 for kind,values in [('v',vertices),('vt',uvs),('vn',normals)]:
  for row in values:
   assert all(map(math.isfinite,row))
   f.write(kind+' '+' '.join(f'{v:.7f}' for v in row)+'\n')
 f.write('o oreshnik\n')
 for row in outfaces:f.write('f '+' '.join(f'{v}/{v}/{v}' for v in row)+'\n')
p=np.asarray(vertices);radius=np.hypot(p[:,0],p[:,1]).max()
assert radius<.811,(radius,'canister clearance')
print('Imported',len(quads),'faces',len(outfaces),'triangles; radius',radius,'length',np.ptp(p[:,2]))
