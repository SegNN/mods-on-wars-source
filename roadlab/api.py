"""Inspect class descriptors in production namespaces. Do not initialize any mods."""
import struct
from io import BytesIO
from zipfile import ZipFile
from pathlib import Path
def declarations(data):
    f=BytesIO(data)
    def u(n=2):return int.from_bytes(f.read(n),'big')
    assert u(4)==0xcafebabe
    f.read(4)
    cp=[None]*u()
    i=1
    while i<len(cp):
        kind=u(1)
        if kind==1:cp[i]=f.read(u()).decode('utf8','replace')
        else:f.read({3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}[kind])
        i+=1+(kind in (5,6))
    f.read(6+0)
    f.read(u()*2)
    result=set()
    for group in range(2):
        for k in range(u()):
            flags=u()
            name,desc=cp[u()],cp[u()]
            if not name.startswith('lambda$') and not flags&0x1000:result.add((name,desc,flags&15))
            for j in range(u()):u();f.read(u(4))
    return result
def modname(f):
    return {'net/marblednull':'medical','mcinterface1201':'vehicle','minecrafttransportsimulator/rendering':'vehicle','com/example':'effects','com/tacz':'guns','minecrafttransportsimulator/baseclasses':'vehicle','minecrafttransportsimulator/entities':'vehicle','minecrafttransportsimulator/systems':'vehicle','minecrafttransportsimulator/items':'vehicle'}[f.split('/')[0] if f.startswith('mcinterface1201/') else '/'.join(f.split('/')[:2])]
if __name__=='__main__':
    with ZipFile('build/libs/roadlab.jar') as z:
        for f in z.namelist():
            if f.endswith('.class'):
                with ZipFile('deps/'+modname(f)+'.jar') as o:
                    if f not in o.namelist():continue
                    a,b=declarations(o.read(f)),declarations(z.read(f))
                    if a-b:print(f,'lost',len(a-b),list(a-b)[:2])
                    if b-a:print(f,'new',len(b-a),list(b-a)[:2])
