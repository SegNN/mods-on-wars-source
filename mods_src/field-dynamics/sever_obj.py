"""Build the Sever vehicle mesh & UVs in IVF's OBJ coordinate system (Y up, +Z front).
Run with Python, Pillow and numpy. The generated assets ship with the mod.
"""
from pathlib import Path
import math as m
import random
from collections import defaultdict
import numpy as np
from PIL import Image, ImageDraw, ImageFont

out=Path(__file__).parent/'src/main/resources/assets/fielddynamics'
model=out/'models/entity'
model.mkdir(exist_ok=True,parents=True)
tex=out/'textures/entity'
rng=np.random.default_rng(42)
R=random.Random(42)
S=2048
image=Image.new("RGBA",(S,S))
tiles={}
def start(name,x,y,w,h,rgb,metal=True):
    global im,d,W,H,key
    W,H=w,h
    key=name
    tiles[name]=x,y,w,h
    shade=np.zeros((h,w))
    for scale,amp in [(1,3.8),(3,3),(7,3),(20,3),(43,4)]:
        src=Image.fromarray(rng.normal(0,amp,(h//scale+1,w//scale+1)).astype('f'))
        shade+=np.array(src.resize((w,h),Image.Resampling.BILINEAR))
    if metal:
        shade+=np.linspace(10,-10,h)[:,None]
        shade+=rng.normal(0,1.3,(1,w))
    if name in ('coat','olive','edge','pine','door','shadow'):
        shade*=.33 if name=='coat' else .50
    im=Image.fromarray(np.uint8((shade[:,:,None]+rgb).clip(0,255))).convert('RGBA')
    d=ImageDraw.Draw(im)
def text(x,y,t,k,c='#efe8ce'):
    d.text((x,y),t,font=ImageFont.truetype('consolab.ttf',k),anchor='mm',fill=c)
def rivet(x,y,r=3):
    d.ellipse((x-r-1,y-r,x+r+1,y+r+2),fill='#212526')
    d.ellipse((x-r,y-r,x+r,y+r),fill='#868a75')
    d.line((x-r+1,y-1,x+1,y-r+1),fill='#dad6a8')
def panel(x,y,u,v):
    d.rounded_rectangle((x,y,u,v),7,outline='#21261e',width=4)
    d.line((x+5,v-8,x+5,y+5,u-7,y+5),fill='#999b80',width=2)
    d.line((x+7,v-5,u-5,v-5,u-5,y+7),fill='#34382c',width=3)
    for i in [x+12,u-12]:
        for j in [y+12,v-12]:rivet(i,j)
def finish(wear=False):
    if wear:
        for i in range(W*H//170):
            x=R.randrange(W);y=R.randrange(H)
            c=R.choice(['#958d74','#373b30','#686454','#827f66'])
            d.line((x,y,x+R.randrange(1,6),y+R.randrange(-1,2)),fill=c)
        for i in range(W//3):
            x=R.randrange(W);y=R.randrange(H-15,H)
            d.line((x,y,x+R.randrange(9),y),fill='#afa68c')
    image.paste(im,tiles[key][:2])

# Separate grain maps. Large sheets are projected at a fixed density, not stretched to fit each face.
for i,(name,col) in enumerate([
    ('olive',[103,100,66]),('pine',[76,74,52]),('edge',[119,116,83]),('rubber',[39,40,39]),
    ('black',[23,28,29]),('steel',[75,74,64]),('iron',[48,47,40]),('dust',[88,82,70]),
    ('rust',[146,80,40]),('ivory',[216,213,196]),('seat',[65,72,65]),('sand',[161,151,117]),
    ('red',[220,57,38]),('amber',[254,155,42]),('lamp',[255,238,187]),('cool',[76,183,164])]):
    start(name,i%8*256,i//8*256,256,256,col)
    if i in (0,1,2,5,6):
        for j in range(55):
            x=R.randrange(252);y=R.randrange(252)
            d.line((x,y,x+R.randrange(6),y),fill='#797862')
    finish()
start('badge',1408,512,384,128,[33,37,35])
d.rounded_rectangle((5,5,378,122),10,outline='#babf9f',width=5)
text(193,61,'С Е В Е Р',57)
finish()
start('plate',1408,640,384,128,[226,223,203])
d.rounded_rectangle((4,4,379,123),7,outline='#303333',width=7)
text(193,64,'Е 071 ХТ',76,'#212623')
finish()
start('mirror',1792,640,256,128,[81,114,127])
for i in range(128):
    d.line((0,i,255,i),fill=(160-i//2,186-i//2,195-i//2) if i<72 else (85-i//5,88-i//5,71-i//5))
finish()
# Glass, lamps and stamped metal.
start('glass',0,768,512,256,[0,0,0])
for j in range(256):
    d.line((0,j,511,j),fill=(176,194,188,int(18+12*m.exp(-j/60))))
for i in [20,293]:
    d.polygon([(i,0),(i+30,0),(i-95,255),(i-128,255)],fill=(208,222,215,34))
finish()
start('grate',512,768,384,256,[54,59,57])
for i in range(-256,700,17):
    d.line((i,0,i+256,256),fill='#171d1b',width=5)
    d.line((i,0,i-256,256),fill='#9d9b8a',width=3)
finish()
start('lens',896,768,256,256,[255,224,158])
for x in range(0,256,9):d.line((x,0,x,255),fill='#fffcde',width=4)
for j in range(0,256,21):d.line((0,j,255,j),fill='#cba56b',width=2)
for i in range(121,48,-13):d.ellipse((128-i,128-i,128+i,128+i),outline='#fff8e2',width=3)
finish()
start('dash',1152,768,512,256,[23,29,30])
for x,y,a in [(114,112,96),(310,112,96),(454,59,45),(454,163,45)]:
    for rad,c in [(a,'#090d0d'),(a-3,'#9b9e8d'),(a-6,'#0c161b')]:
        d.ellipse((x-rad,y-rad,x+rad,y+rad),fill=c)
    for i in range(41):
        t=m.pi*(.75+1.5*i/40)
        pt=lambda k:(x+m.cos(t)*k,y+m.sin(t)*k)
        d.line([pt(a-9),pt(a-(22 if i%5==0 else 14))],fill='#fa7651' if i>33 else '#edeccf',width=2)
        if i%5==0 and a>50:text(*pt(a-35),str(i*2),14)
    t=3.82 if x==114 else 5.2
    d.line([(x,y),pt(a-19)],fill='#ff7030',width=4)
    d.ellipse((x-6,y-6,x+6,y+6),fill='#bfc9bf')
    if a>50:text(x,y+47,'КМ/Ч' if x==114 else '×100',16)
for j in range(16):
    x=19+j*30
    d.rounded_rectangle((x,219,x+19,236),3,fill=['#3c8270','#faae41','#b04f40','#303b37'][j%4])
finish()
start('lcd',1664,768,384,256,[19,32,31])
panel(0,0,383,255)
for x in range(25,368,16):d.line((x,22,x,233),fill='#284740')
for y in range(25,234,16):d.line((24,y,366,y),fill='#284740')
text(189,53,'СЕВЕР   /   07',30,'#9ddfc9')
for j,t in enumerate(['СЕТЬ','МОТОР','СВЕТ']):
    text(90,107+42*j,t,20,'#bcddc4')
    for i in range(10):
        x=151+i*19;y=98+j*42
        d.rectangle((x,y,x+13,y+19),fill='#6cc9a5' if i<8-j else '#36493c')
finish()
start('tyre',0,1024,1024,1024,[40,41,39],False)
yy,xx=np.mgrid[-512:512,-512:512]
rad=np.hypot(xx,yy);th=np.arctan2(yy,xx)
a=np.asarray(im).copy().astype(float)
noise=9*np.cos(rad*.47)+15*np.sin((rad-280)*.019)+9*np.sin(th*80)*(rad>453)
a[:,:,:3]+=(noise*.45)[:,:,None]
im=Image.fromarray(np.uint8(a.clip(0,255)));d=ImageDraw.Draw(im)
def circle(radius,c,w=3):
    d.ellipse((512-radius,512-radius,512+radius,512+radius),outline=c,width=w)
for radius in [305,328,349,442,457,475,489]:
    circle(radius,'#151616',7);circle(radius-6,'#565652',4)
for i in range(96):
    t=i*m.pi/48
    point=lambda a,b:(512+a*m.cos(b),512+a*m.sin(b))
    d.line([point(480,t),point(510,t+.025)],fill='#181919',width=10)
    if i%3==0:
        d.line([point(345,t),point(366,t)],fill='#61615c',width=4)
for title,mid in [('SEVER    •    TERRAIN',-m.pi/2),('16 R  •  HEAVY DUTY',m.pi/2)]:
    for i,c in enumerate(title):
        t=mid+(i-(len(title)-1)/2)*.098
        x,y=point(395,t)
        glyph=Image.new("RGBA",(72,72));g=ImageDraw.Draw(glyph)
        for dx,col in [(3,'#151615'),(0,'#696963')]:
            g.text((36,36+dx),c,font=ImageFont.truetype('consolab.ttf',52),anchor='mm',fill=col)
        im.alpha_composite(glyph.rotate(-m.degrees(t)-90,resample=Image.Resampling.BICUBIC),(round(x)-36,round(y)-36))
finish()
start('wheel',1024,1024,512,512,[95,103,82])
for v,c in [(253,'#191d1b'),(249,'#a1a48f'),(241,'#545949'),(215,'#202623'),(208,'#565f4b'),(154,'#737b63'),(133,'#262926'),(126,'#5b6351')]:
    d.ellipse((256-v,256-v,256+v,256+v),fill=c)
for i in range(12):
    a=i*m.pi/6
    xy=lambda k:(round(256+k*m.cos(a)),round(256+k*m.sin(a)))
    x,y=xy(179)
    d.ellipse((x-19,y-19,x+19,y+19),fill='#171a1c',outline='#929885',width=3)
    rivet(*xy(226),6);rivet(*xy(110),9)
finish(True)
# Unwrapped fuselage panel with markings on both sides.
for j,title in enumerate(['ОРЕШНИК','ОРЕШНИК']):
    start('livery'+str(j),1536,1024+j*256,512,256,[216,213,196] if j==0 else [161,151,117],False)
    for y in (64,192):
        ink='#364749'
        text(164,y,title,30,ink)
        d.line((27,y+19,250,y+19),fill=ink,width=2)
        for k in range(3):
            x=25+k*13
            d.polygon([(x,y+12),(x+8,y+12),(x+18,y-11),(x+10,y-11)],fill=ink)
        d.rounded_rectangle((310,y-12,392,y+10),5,outline='#847e69',width=1)
        for k in range(3):d.line((318,y-7+k*5,381-10*(k%2),y-7+k*5),fill='#686658',width=2)
    finish()
# Muted olive enamel, with grain and faint streaking under the seams.
start('door',0,512,512,256,[103,100,66])
d.rounded_rectangle((7,4,504,250),14,outline='#45432d',width=4)
d.rounded_rectangle((12,8,499,245),10,outline='#85805b',width=2)
for i in [31,480]:
    for j in [17,112,227]:rivet(i,j,2)
d.rectangle((365,165,397,184),fill='#b9b394')
text(381,175,'1',14,'#483f24')
finish()
for k in range(3):
    start('number'+str(k),896+128*k,512,128,128,[185,181,160])
    text(64,65,str([2,4,8][k]),108,'#373630')
    finish()
start('serial',896,640,512,128,[90,89,61])
text(254,66,'SV  0716',86,'#c7c3ab')
finish()
start('shadow',1792,512,256,128,[56,55,40])
finish()
start('coat',1024,1536,1024,384,[107,104,69],False)
a=np.asarray(im).copy().astype(float)
yy,xx=np.mgrid[0:384,0:1024]
angle=yy/383*m.tau
light=10*np.sin(angle)+22*np.maximum(0,np.sin(angle*2))**12-9*np.maximum(0,-np.sin(angle))**2
light+=10*np.maximum(0,-np.sin(angle*2))**16
a[:,:,:3]+=(light-8*np.exp(-np.minimum(xx,1023-xx)/11))[:,:,None]
im=Image.fromarray(np.uint8(a.clip(0,255)))
finish()
start('belt',1024,1920,1024,128,[37,37,35])
for i in range(-32,1024,32):
    d.line((i,0,i+20,64,i,128),fill='#191b1a',width=12)
    d.line((i+5,0,i+25,64,i+5,128),fill='#5a5a55',width=3)
finish()
texture=tex/'sever_body.png'
image.save(texture)
texture.with_suffix('.png.mcmeta').write_text('{"texture":{"blur":false,"clamp":true}}\n')

# OBJ builder: split quads, preserve smooth normals on curved components, separate moving meshes.
V=lambda a:np.array(a,dtype=float)
X,Y,Z=np.eye(3)
def unit(v):return v/np.linalg.norm(v)
def cross(u,v):return np.cross(u,v)
P={};N={};T={};groups=defaultdict(list)
def ix(tab,vec):
    k=tuple(round(float(f),6) for f in vec)
    return tab.setdefault(k,len(tab)+1)
def section(s):
    global group
    group=s
def poly(points,mat,uv=None,normals=None,normal=None):
    points=list(map(V,points))
    w,h=tiles[mat][2:]
    if uv is None:
        # Project panels using world-space pixel density; preserve the aspect of every small facet.
        u=unit(points[1]-points[0]); n=unit(cross(u,points[-1]-points[0]))
        v=cross(n,u)
        q=np.array([[p@u,p@v] for p in points])
        q-=q.min(axis=0)
        q*=min(176,(w-5)/max(.001,q[:,0].max()),(h-5)/max(.001,q[:,1].max()))
        uv=(q+np.array([R.random()*(w-5-q[:,0].max()),R.random()*(h-5-q[:,1].max())]))/[w-5,h-5]
    x,y=tiles[mat][:2]
    ind=[]
    for j,(p,(a,b)) in enumerate(zip(points,uv)):
        assert -.001<=a<=1.001 and -.001<=b<=1.001
        ref=str(ix(P,p))+'/'+str(ix(T,((x+2+a*(w-5))/S,1-(y+2+b*(h-5))/S)))
        if normals is not None:ref+='/'+str(ix(N,normals[j]))
        ind.append(ref)
    if normal is not None and cross(points[1]-points[0],points[2]-points[0])@normal<0:ind.reverse()
    for j in range(1,len(ind)-1):
        groups[group].append('f '+ind[0]+' '+ind[j]+' '+ind[j+1])
def patch(a,b,c,d,mat,normal=None):
    poly([a,b,c,d],mat,[(0,0),(1,0),(1,1),(0,1)],normal=normal)
def wall(x,y,z,l,h,mat):
    k=m.copysign(l/2,x)
    patch((x,y+h/2,z+k),(x,y+h/2,z-k),(x,y-h/2,z-k),(x,y-h/2,z+k),mat,m.copysign(1,x)*X)
def face(x,y,z,w,h,mat,f=1):
    a=f*w/2
    patch((x-a,y+h/2,z),(x+a,y+h/2,z),(x+a,y-h/2,z),(x-a,y-h/2,z),mat,f*Z)
def box(x,y,z,w,h,l,mat,axes=(X,Y,Z)):
    p=V((x,y,z))
    a,b,c=[q*size/2 for q,size in zip(axes,(w,h,l))]
    for n,i,j in [(a,b,c),(b,c,a),(c,a,b)]:
        for s in (-1,1):
            o=p+s*n
            poly([o-i-j,o+i-j,o+i+j,o-i+j],mat,normal=s*n)
def basis(axis):
    a=unit(axis)
    u=unit(cross(Y if abs(a@Y)<.9 else Z,a))
    return u,cross(a,u),a
def beam(a,b,w,h,mat):
    a,b=V(a),V(b)
    box(*((a+b)*.5),w,h,np.linalg.norm(b-a),mat,basis(b-a))
def roundbar(a,b,r,mat,count=8,close=True):
    a,b=V(a),V(b)
    u,v,n=basis(b-a)
    ring=[m.cos(i*m.tau/count)*u+m.sin(i*m.tau/count)*v for i in range(count)]
    for i,z in enumerate(ring):
        q=ring[i-1]
        poly([a+r*q,a+r*z,b+r*z,b+r*q],mat,normals=[q,z,z,q])
    if close:
        for p,s in [(a,-1),(b,1)]:poly([p+r*q for q in ring],mat,normal=n*s)
def pipe(points,r,mat,count=7):
    for a,b in zip(points,points[1:]):roundbar(a,b,r,mat,count,False)
def loft(profile,mat,open_cab=False):
    # Height, half width, back, front, front-corner chamfer, rear chamfer
    rings=[]
    for y,x,b,f,k,j in profile:
        rings.append([V((u,y,z)) for u,z in [(-x+j,b),(x-j,b),(x,b+j),(x,f-k),(x-k,f),(-x+k,f),(-x,f-k),(-x,b+j)]])
    for a,b in zip(rings,rings[1:]):
        for i in range(8):
            if open_cab and i in (3,7):
                # Stop the side skin at the two jambs, leaving the doorway open.
                for j,z in [(i-1,2.371 if i==3 else 3.297),(i,3.297 if i==3 else 2.371)]:
                    edge=[a[j],b[j],V((b[j][0],b[j][1],z)),V((a[j][0],a[j][1],z))]
                    poly(edge if j==i-1 else edge[::-1],mat)
            else:
                poly([a[i-1],b[i-1],b[i],a[i]],mat)
    if not open_cab:
        poly(rings[0],mat,normal=-Y);poly(rings[-1],mat,normal=Y)
# Reference silhouette in block coordinates, +Z forward. All six axles share a single rigid frame.
axles=(1.34,-1.43,-4.87,-6.43,-7.99,-9.55)
def rib(x,y,z,w,h,l,mat='pine'):
    box(x,y,z,w,h,l,mat)
def bolt(x,y,z,r=.018):
    s=m.copysign(1,x)
    roundbar((x,y,z),(x+s*.023,y,z),r,'edge',6)
def lamp(x,y,z,r,mat='lamp',side=1):
    roundbar((x,y,z),(x,y,z+side*.055),r,'iron',12)
    roundbar((x,y,z+side*.055),(x,y,z+side*.074),r*.78,mat,16)
def frame(x,y,z,w,h,mat='olive'):
    # Raised seams and dark gasket around a recessed hatch.
    sign=m.copysign(1,x)
    rib(x,y,z,.028,h,w,'shadow')
    rib(x+sign*.019,y,z,.029,h-.039,w-.039,mat)
    for k in (-1,1):
        rib(x+sign*.041,y+k*(h/2-.022),z,.024,.021,w-.02,'edge' if k>0 else 'pine')
        rib(x+sign*.041,y,z+k*(w/2-.02),.023,h-.03,.021,mat)
    for k in (-1,1):
        rib(x+sign*.052,y+k*h*.29,z+w*.483,.029,.08,.028,'steel')
    rib(x+sign*.045,y+.096,z-w*.31,.023,.048,.083,'shadow')
    rib(x+sign*.061,y+.101,z-w*.31,.022,.021,.068,'edge')
def chamfer(x,y,z,w,h,l,mat,cut=.12):
    pts=[(-w/2,0),(w/2,0),(w/2,h-cut),(w/2-cut,h),(-w/2+cut,h),(-w/2,h-cut)]
    top,bot=([V((x+a,y+b,z+t*l/2)) for a,b in pts] for t in (1,-1))
    poly(top,mat,normal=Z);poly(bot,mat,normal=-Z)
    for j in range(len(top)):
        poly([bot[j-1],bot[j],top[j],top[j-1]],mat if j not in (3,5) else 'edge')
section('tractor')
for s in [-1,1]:
    rib(.72*s,1.12,-4.27,.184,.457,14.74,'iron')
    rib(.745*s,1.351,-4.184,.33,.109,14.72,'black')
    rib(1.207*s,1.518,-4.831,.831,.12,13.553,'shadow')
    rib(1.532*s,1.574,-4.882,.115,.086,13.544,'pine')
    for z in axles:
        for dz in (-.43,.43):
            beam((.84*s,1.246,z+dz),(1.212*s,.74,z),.139,.134,'iron')
        rib(1.27*s,1.536,z,.663,.086,1.432,'iron')
    for z in [.031,-3.04]:
        rib(s*1.21,.942,z,.582,.789,1.154,'black')
        for k in (-1,1):rib(s*1.51,.94,z+.393*k,.04,.74,.075,'iron')
    for y in [.531,.679]:
        rib(1.517*s,y,.005,.268,.086,1.121,'steel')
        rib(1.65*s,y,.005,.023,.033,1.146,'iron')
    for z in [2.18,-.642,-4.073,-10.318]:
        rib(1.288*s,1.201,z,.731,.652,.048,'rubber')
    for z in [.011,-3.348,-11.059]:
        rib(1.29*s,1.187,z,.461,.694,.49)
        rib(1.29*s,.865,z,.526,.086,.557,'iron')
    for z in [-2.167,-10.763]:
        beam((1.26*s,1.544,z+.314),(1.26*s,.867,z),.71,.123,'pine')
for z in axles:
    roundbar((-1.37,.735,z),(1.37,.735,z),.152,'iron',10)
    rib(0,.728,z,.6,.411,.394,'black')
rib(0,1.612,-4.827,1.989,.394,13.551,'iron')

# Forward cab, flat three-light windscreen, small corner lights, chamfered roof.
loft([(1.049,1.437,2.095,3.669,.138,.049),(1.253,1.546,2.063,3.79,.155,.067),
      (1.945,1.546,2.063,3.79,.155,.067)],'olive',True)
rib(0,1.178,2.896,2.885,.178,1.58,'iron')
rib(0,1.936,2.116,2.947,1.662,.096)
loft([(2.713,1.551,2.047,3.789,.151,.077),(2.764,1.558,2.039,3.79,.151,.083),
      (2.955,1.414,2.126,3.656,.131,.083)],'olive')
for x in [-1.373,-.462,.462,1.373]:
    rib(x,2.323,3.755,.066,.813,.086)
    rib(x,2.323,3.804,.035,.802,.018,'olive')
for y in [1.961,2.708]:
    rib(0,y,3.766,2.784,.055,.084)
    rib(0,y,3.811,2.775,.021,.012,'edge')
for x in [-.916,0,.916]:
    section('windows')
    face(x,2.334,3.769,.896,.74,'glass')
    section('trim')
    rib(x,2.869,3.719,.204,.039,.049,'iron')
    beam((x+.181,2.708,3.834),(x-.142,2.387,3.849),.017,.022,'iron')
    beam((x-.185,2.303,3.861),(x+.081,2.647,3.855),.024,.019,'rubber')
    lamp(x+.181,2.716,3.811,.034,'steel')
section('tractor')
for s in [-1,1]:
    # Corner pane, pillars and door surround.
    beam((s*1.38,1.95,3.76),(s*1.55,1.95,3.594),.057,.069,'olive')
    rib(s*1.515,2.32,3.611,.063,.804,.064)
    rib(s*1.508,2.32,3.37,.085,.815,.112,'olive')
    rib(s*1.481,2.32,2.11,.07,.822,.111,'pine')
    rib(s*1.508,2.32,2.220,.083,.814,.304,'olive')
    rib(s*1.508,2.32,3.34,.083,.814,.086,'olive')
    rib(s*1.508,2.689,2.827,.083,.048,.946,'olive')
    rib(s*1.57,2.016,2.827,.045,.213,.923,'olive')
    rib(s*1.519,1.966,3.49,.062,.054,.299,'olive')
    section('windows')
    patch((1.376*s,2.705,3.771),(1.531*s,2.705,3.619),(1.531*s,1.961,3.619),(1.376*s,1.961,3.771),'glass',Z+s*X)
    wall(s*1.522,2.337,3.488,.229,.707,'glass')
    section('tractor')
    rib(s*1.553,1.617,2.834,.031,.916,.981,'shadow')
    rib(s*1.575,1.617,2.834,.031,.886,.931,'olive')
    wall(s*1.594,1.617,2.834,.927,.88,'door')
    for k in (-1,1):
        rib(s*1.57,2.37,2.827+k*.397,.063,.631,.158,'olive')
        rib(s*1.602,2.294,2.827+k*.318,.041,.412,.035,'black')
        rib(s*1.602,2.294+k*.192,2.827,.041,.032,.654,'black')
    rib(s*1.57,2.581,2.827,.063,.209,.678,'olive')
    rib(s*1.57,2.081,2.827,.063,.054,.678,'olive')
    section('windows')
    wall(1.59*s,2.294,2.827,.611,.373,'glass')
    section('tractor')
    rib(s*1.609,1.849,2.468,.05,.083,.148,'shadow')
    rib(s*1.644,1.865,2.471,.036,.034,.124,'iron')
    for y in [1.356,1.965]:
        roundbar((s*1.61,y,3.316),(s*1.61,y+.117,3.316),.021,'steel')
    pipe([(s*1.53,2.697,3.47),(s*1.813,2.697,3.486),(s*1.813,1.998,3.486),(s*1.54,1.998,3.472)],.013,'steel')
    rib(s*1.765,2.325,3.483,.172,.41,.075,'black')
    face(s*1.765,2.325,3.443,.151,.378,'mirror',-1)
    rib(s*1.765,2.325,3.525,.144,.358,.023,'pine')
    rib(s*1.786,2.325,3.536,.035,.337,.021,'edge')
    for z in [2.405,3.24]:
        pipe([(s*1.28,1.095,z),(s*1.521,.931,z),(s*1.521,.674,z)],.025,'iron')
    for y in [.654,.861]:
        rib(s*1.49,y,2.823,.312,.046,.941,'black')
    rib(s*.929,2.956,2.835,.772,.049,.845)
    rib(s*.929,2.991,2.835,.705,.041,.779,'olive')
    lamp(s*.883,3.061,3.491,.101,'lens')
    for z in [3.453,3.591]:
        pipe([(s*.758,2.953,z),(s*.758,3.172,z),(s*1.008,3.172,z),(s*1.008,2.953,z)],.012,'iron')
    rib(s*1.019,1.291,3.907,1.168,.371,.313,'black')
    lamp(s*1.267,1.269,4.063,.104,'lens')
    lamp(s*1.488,1.367,4.063,.069,'amber')
    rib(s*1.483,1.174,4.074,.146,.069,.024,'lamp')
    rib(s*1.611,1.355,3.976,.037,.057,.095,'red')
    rib(s*.498,1.271,3.988,.238,.416,.212,'iron')
    rib(s*.114,1.409,3.93,.222,.196,.16,'black')
    lamp(s*.11,1.414,4.01,.087)
    beam((s*.745,1.021,3.648),(s*.745,.609,2.117),.126,.132,'iron')
    section('trim')
    for z in [2.324,3.292]:
        for y in [1.198,1.709,2.56]:bolt(1.594*s,y,z)
    section('tractor')
rib(0,1.237,3.912,.821,.302,.231,'iron')
rib(0,1.249,4.039,.319,.184,.049,'black')
roundbar((0,1.25,4.022),(0,1.25,4.174),.071,'iron',12)
rib(0,1.663,3.793,.782,.331,.031,'pine')
for j in range(5):
    rib(0,1.537+.061*j,3.823,.741,.036,.039,'black')
    rib(0,1.554+.061*j,3.849,.744,.011,.014,'edge')

# The centre channel leaves the raised body visible between the two rows of lockers.
section('hull')
for s in [-1,1]:
    def pod(a,b,base=1.583,top=2.719,at=1.278,w=.687):
        chamfer(s*at,base,(a+b)*.5,w,top-base,b-a,'olive',.178)
        rib(s*1.615,base+.048,(a+b)*.5,.047,.058,b-a,'pine')
    rib(s*1.234,2.014,-4.502,.673,.864,13.191,'shadow')
    rib(s*1.184,2.511,-4.502,.46,.165,13.191,'pine')
    pod(.174,2.019,1.598,2.751)
    pod(-2.569,.121)
    pod(-4.212,-2.61)
    pod(-5.914,-4.24)
    pod(-7.496,-5.936)
    pod(-9.095,-7.521)
    pod(-11.033,-9.116)
    for i,(z,w,h) in enumerate([(1.504,.729,.77),(.736,.739,.77),(-.356,.708,.65),(-1.149,.727,.65),
                                 (-1.953,.707,.65),(-4.728,.596,.526),(-5.482,.578,.526),(-6.526,.815,.751),
                                 (-7.149,.325,.392),(-8.04,.47,.562),(-8.654,.49,.539),(-10.162,.709,.656)]):
        frame(s*1.633,2.073,z,w,h,'olive')
        if i in (0,3,7,10):
            wall(s*1.676,1.889,z+.17,.085,.112,'number'+str(i%3))
    for z in [1.907,.329,-.133,-2.384]:
        pipe([(s*1.629,1.766,z),(s*1.718,1.81,z),(s*1.718,2.371,z),(s*1.629,2.423,z)],.018,'edge')
    for z in [-2.235,-1.62]:
        roundbar((s*1.695,2.079,z),(s*1.733,2.079,z),.148,'pine',18)
        roundbar((s*1.734,2.079,z),(s*1.751,2.079,z),.128,'olive',18)
    for z in [.63,1.41,-.321,-.988,-1.655]:
        pipe([(s*1.237,2.71,z-.148),(s*1.237,2.806,z-.148),(s*1.237,2.806,z+.148),(s*1.237,2.71,z+.148)],.013,'iron')
    for z in [-2.738,-3.026]:
        rib(s*1.694,2.074,z,.076,1.107,.042,'edge')
    for i in range(7):
        roundbar((s*1.703,1.638+i*.151,-3.045),(s*1.703,1.638+i*.151,-2.721),.016,'steel')
    for z in [-.054,-3.668,-10.789]:
        rib(s*1.254,1.229,z,.417,.712,.432,'pine')
        rib(s*1.521,1.221,z,.179,.732,.51,'olive')
        rib(s*1.626,.972,z,.065,.339,.578,'pine')
    for z in [-3.23,-4.107,-6.727,-9.42,-10.912]:
        for y in [1.829,2.397]:bolt(s*1.626,y,z)
    rib(s*1.339,1.354,-11.278,.524,1.427,.391,'pine')
    rib(s*1.612,1.043,-11.19,.084,.694,.436,'olive')
    rib(s*1.399,.927,-11.559,.449,.25,.165,'black')
    lamp(s*1.47,.949,-11.644,.075,'red',-1)
    lamp(s*1.324,.949,-11.644,.052,'amber',-1)
    roundbar((s*1.616,1.52,-11.265),(s*1.657,1.52,-11.265),.067,'amber',10)
    beam((s*1.278,1.166,-11.283),(s*.713,1.96,-11.311),.108,.15,'steel')
    rib(s*1.093,2.132,-11.31,.282,.921,.242,'pine')
rib(0,.919,-11.409,2.563,.092,.259,'iron')
for x in np.linspace(-.97,.97,9):rib(x,1.089,-11.498,.031,.331,.164,'steel')
section('leg')
roundbar((0,-.806,0),(0,0,0),.137,'steel',16)
roundbar((0,-.842,0),(0,-.757,0),.23,'iron',16)
rib(0,-.858,0,.49,.071,.541,'pine')

# Cab instrument binnacle, steering wheel, seats.
section('cab')
roundbar((-.57,2.30,2.841),(-.57,2.324,2.621),.055,'iron')
def seat_cushion(x,y,z,w,h,d,r,mat,lean=0):
    rings=[]
    for yy,ww,dd,rr in [(y-h/2,w-.025,d-.025,r*.8),(y-h/2+.025,w,d,r),
                         (y+h/2-.025,w,d,r),(y+h/2,w-.035,d-.035,r*.7)]:
        pts=[]
        for cx,cz,startangle in [(x+ww/2-rr,z+dd/2-rr,0),(x-ww/2+rr,z+dd/2-rr,90),
                                 (x-ww/2+rr,z-dd/2+rr,180),(x+ww/2-rr,z-dd/2+rr,270)]:
            for i in range(5):
                t=m.radians(startangle+i*22.5)
                pts.append((cx+rr*m.cos(t),yy,cz+rr*m.sin(t)-lean*(yy-y)))
        rings.append(pts)
    poly(rings[0],mat,normal=-Y);poly(rings[-1],mat,normal=Y)
    for a,b in zip(rings,rings[1:]):
        for i in range(20):j=(i+1)%20;poly([a[i],a[j],b[j],b[i]],mat)

for s in [-1,1]:
    sx=.29+s*.86
    # Suspension pedestal, adjustable rails and separate upholstered bolsters.
    box(sx,1.482,2.18,.40,.16,.43,'iron')
    for side in (-1,1):
        box(sx+side*.225,1.563,2.20,.048,.045,.58,'steel')
        box(sx+side*.245,1.592,2.20,.065,.028,.60,'black')
        seat_cushion(sx+side*.278,1.779,2.215,.137,.195,.631,.046,'rubber')
        seat_cushion(sx+side*.268,2.19,1.99,.123,.66,.171,.035,'rubber',.10)
    seat_cushion(sx,1.745,2.216,.478,.172,.661,.073,'seat')
    seat_cushion(sx,2.183,2.002,.448,.655,.134,.043,'seat',.10)
    for side in (-1,1):
        roundbar((sx+side*.13,2.464,1.96),(sx+side*.13,2.609,1.96),.012,'steel',12)
    seat_cushion(sx,2.615,1.96,.417,.212,.177,.054,'rubber')
    # Fine upholstery seams replace the old hard horizontal bars.
    for side in (-1,1):
        xx=sx+side*.193
        pipe([(xx,1.83,1.99),(xx,1.834,2.24),(xx,1.824,2.47)],.0022,'sand',5)
        pipe([(xx,1.924,2.099),(xx,2.196,2.069),(xx,2.462,2.041)],.0022,'sand',5)
    for yy in (2.065,2.245):
        roundbar((sx,yy,2.073),(sx,yy,2.081),.007,'rubber',8)
    box(sx-s*.326,1.77,2.21,.038,.058,.075,'black')
    box(sx-s*.326,1.803,2.21,.027,.008,.047,'red')
    pipe([(sx+.205,1.581,2.43),(sx+.205,1.61,2.54),(sx+.125,1.61,2.54)],.011,'steel',10)
    roundbar((sx+.125,1.61,2.54),(sx+.055,1.61,2.54),.017,'rubber',12)
    box(.29+s*1.394,2.83,2.05,.085,.05,.329,'pine')
    box(.29+s*.9,2.912,3.27,.838,.085,.09,'rubber')
box(.01,1.83,2.29,.284,.45,.97,'pine')
roundbar((0,2.023,2.392),(.031,2.235,2.351),.022,'steel')
roundbar((.031,2.221,2.351),(.031,2.296,2.351),.043,'rubber')
box(.29,2.839,3.149,.307,.124,.048,'black')
face(.29,2.84,3.122,.275,.093,'mirror',-1)
for s in (-1,1):
    beam((-.57+s*.051,2.284,2.714),(-.57+s*.226,2.343,2.707),.012,.013,'steel')
    beam((-.57+s*.197,2.335,2.707),(-.57+s*.271,2.361,2.702),.025,.021,'rubber')
from sever_cabin import build as build_cabin
build_cabin(tex,tiles,section,poly,box,face,roundbar,beam,pipe)
section('steer')
def revolve(axis,profile,n,mat,origin=V([0,0,0]),smooth=True):
    u,v,d=basis(axis)
    for k,((a,r),(b,s)) in enumerate(zip(profile,profile[1:])):
        def tangent(i):
            p,h=profile[max(0,i-1)]
            q,j=profile[min(len(profile)-1,i+1)]
            return (q-p,j-h)
        for j in range(n):
            angle=lambda i:m.tau*i/n
            ray=lambda i:u*m.cos(angle(i))+v*m.sin(angle(i))
            x,y=ray(j),ray(j+1)
            pts=[origin+d*a+x*r,origin+d*a+y*r,origin+d*b+y*s,origin+d*b+x*s]
            def normal(i,radial):
                da,dr=tangent(i)
                return unit(radial*da-d*dr)
            ns=[normal(k,x),normal(k,y),normal(k+1,y),normal(k+1,x)] if smooth else None
            uv=None
            if mat in ['tyre','wheel']:
                size=.98/(.627 if mat=='tyre' else .349)
                uv=[(.5+rad*size*.5*(vec@u),.5-rad*size*.5*(vec@v)) for vec,rad in [(x,r),(y,r),(y,s),(x,s)]]
            if mat=='coat':
                u0=(a-profile[0][0])/(profile[-1][0]-profile[0][0])
                u1=(b-profile[0][0])/(profile[-1][0]-profile[0][0])
                uv=[(u0,j/n),(u0,(j+1)/n),(u1,(j+1)/n),(u1,j/n)]
            if group in ('comet','aurora'):
                t=lambda h:(h-profile[0][0])/(profile[-1][0]-profile[0][0])
                uv=[(j/n,t(a)),((j+1)/n,t(a)),((j+1)/n,t(b)),(j/n,t(b))]
            if mat.startswith('livery'):
                v0=(.25-j/n)%1 or 1
                v1=v0-1/n
                left,right=(1,0) if v0<=.5 else (0,1)
                uv=[(left,v0),(left,v1),(right,v1),(right,v0)]
            if mat=='belt':
                uv=[(j/n,0),((j+1)/n,0),((j+1)/n,1),(j/n,1)]
            poly(pts,mat,uv,ns)
revolve(Z,[(.018*m.sin(t),.204+.018*m.cos(t)) for t in np.linspace(0,m.tau,9)],32,'rubber')
for side in [-1,1]:
    beam((0,0,0),(side*.199,.049,-.003),.028,.036,'iron')
    beam((side*.016,-.024,0),(side*.077,-.19,0),.025,.031,'iron')
revolve(Z,[(-.043,.061),(-.039,.074),(-.025,.082),(.017,.082),(.031,.063)],32,'rubber')
roundbar((0,0,-.041),(0,0,.03),.066,'black',24)
for s in (-1,1):
    for j in range(3):roundbar((s*(.093+j*.025),.022+j*.006,-.022),(s*(.093+j*.025),.022+j*.006,-.016),.005,'steel',8)
    for i in range(7):
        a=.33+i*.088
        pt=V((s*.201*m.cos(a),.201*m.sin(a),0))
        v=V((-s*m.sin(a),m.cos(a),0))
        roundbar(pt-.001*v,pt+.001*v,.020,'iron',10)
face(0,0,-.042,.124,.041,'badge',-1)

# Isolated wheel, origin on axle. Outer side faces +X.
section('tire')
revolve(X,[(-.237,.329),(-.25,.447),(-.225,.558),(-.18,.606)],24,'rubber')
revolve(X,[(-.18,.606),(.18,.606)],32,'belt')
revolve(X,[(.18,.606),(.219,.565),(.251,.455),(.238,.337)],32,'tyre')
revolve(X,[(.235,.337),(.256,.322),(.247,.292),(.211,.271)],24,'iron')
revolve(X,[(.21,.273),(.211,.001)],24,'wheel')
revolve(X,[(.21,.154),(.234,.153),(.264,.128),(.281,.101),(.285,.001)],24,'iron')
revolve(-X,[(.237,.331),(.237,.001)],12,'black')
section('tread')
for j in range(26):
    for sign in [-1,1]:
        a=(j+.21*sign)*m.tau/26
        x=Y*m.cos(a)+Z*m.sin(a);t=cross(X,x)
        center=x*.624+X*(.116*sign)
        # Diagonal alternating tread blocks, open undersides.
        pts=[center+X*(sign*i)+t*(k+.39*i) for i,k in [(-.109,-.049),(.118,-.048),(.118,.054),(-.109,.051)]]
        poly(pts,'rubber',normal=x)
        for i in range(4):poly([pts[i-1],pts[i],pts[i]-x*.06,pts[i-1]-x*.06],'black',normal=pts[i]+pts[i-1]-2*center)
for j in range(10):
    t=j*m.tau/10
    p=V((.207,.168*m.cos(t),.168*m.sin(t)))
    roundbar(p,p+X*.043,.021,'steel',6)
section('farwheel')
revolve(X,[(-.212,.001),(-.212,.598),(.216,.609),(.238,.344)],12,'rubber',smooth=False)
revolve(X,[(.239,.345),(.24,.001)],12,'wheel')

# Cosmetic canister. Local Z follows the body. The cap and carrier share the same pivot.
section('canister')
def skin(profile,material,n=64):
    revolve(Z,profile,n,material)
skin([(-1.26,.841),(-1.224,.886),(-1.158,.911),(-.712,.911),(-.646,.954),(-.351,.954)],'pine')
for a,b in [(-.351,.747),(.747,3.911),(3.911,6.169),(6.169,8.898),(8.898,11.413)]:
    skin([(a,.948),(b,.948)],'coat')
    skin([(a-.018,.947),(a-.014,.955),(a+.009,.955),(a+.016,.947)],'pine')
for a in [-1.188,-1.015,-.804,-.612,-.41,.016,5.878,10.718,11.22]:
    w=.039 if a<0 else .024
    r=.91 if a<-.64 else .953
    skin([(a-w,r-.014),(a-w*.68,r+.017),(a+w*.68,r+.017),(a+w,r-.014)],'olive')
# Concentric relief on the visible end face.
roundbar((0,0,-1.278),(0,0,-1.257),.846,'shadow',48)
for j in range(4):
    a=-1.263-j*.015
    r=.856-j*.197
    skin([(a+.021,r),(a-.031,r-.019),(a-.044,r-.048),(a-.038,r-.084),(a-.009,r-.107),(a-.009,r-.19)],'olive',48)
roundbar((0,0,-1.323),(0,0,-1.275),.118,'pine',24)
# Hollow rim behind the dome.
skin([(11.394,.945),(11.421,.924),(11.421,.828),(11.377,.811),(10.121,.811)],'iron')
roundbar((0,0,10.102),(0,0,10.123),.818,'black',40)
for s in [-1,1]:
    # Asymmetric raised fairings, narrow side lines and brackets.
    if s>0:
        chamfer(.41,.78,5.451,.337,.223,10.763,'olive',.061)
        for k in range(17):
            z=.312+.613*k
            rib(.589,.874,z,.069,.156,.441,'pine')
            rib(.61,.931,z,.077,.064,.441,'edge')
        roundbar((.691,.658,.141),(.691,.658,9.089),.035,'pine',12)
        for k in range(6):
            rib(.951,.041,.199+k*.496,.037,.179,.062,'pine')
    else:
        roundbar((-.419,.844,.174),(-.419,.844,11.327),.164,'olive',18)
        for z in [5.74,9.814]:
            arc=[(-.421,.839,z),(-.691,.712,z),(-.878,.499,z),(-.933,.243,z)]
            pipe(arc,.048,'olive',10)
        for z in [4.483,4.713]:
            curve=[(-.434,.925,z),(-.733,.743,z)]
            for a in np.linspace(.62,0,9):
                curve.append((-1.056*m.cos(a),1.056*m.sin(a),z))
            curve.extend([(-1.056,-.325,z),(-1.063,-.635,z)])
            pipe(curve,.078,'edge',12)
            for y in [-.13,-.238,-.316]:roundbar((-1.056,y,z),(-1.056,y+.059,z),.087,'iron',10)
    rib(s*.961,.133,10.077,.38,.633,.606,'olive')
    rib(s*1.168,.069,10.027,.049,.46,.384,'pine')
    pipe([(s*1.13,.124,10.037),(s*1.128,-.19,9.882),(s*.988,-.179,9.559),(s*.972,.162,9.42)],.046,'shadow')
    for z in [5.687,6.574]:rib(s*.955,.005,z,.012,.123,.039,'sand')
    wall(s*.956,.032,8.325,.322,.088,'serial')
rib(0,.949,4.813,.226,.069,9.204,'pine')
for z in [1.1,5.831,9.273]:
    skin([(z-.064,.944),(z-.054,.985),(z+.048,.985),(z+.067,.945)],'olive')
    rib(0,.995,z,.227,.072,.113,'edge')
section('platform')
for s in (-1,1):
    rib(s*.551,-.869,5.031,.127,.182,10.135,'pine')
    rib(s*.551,-.968,5.031,.158,.036,10.138,'edge')
for i in range(7):
    z=.139+i*1.42
    rib(0,-.869,z,1.047,.149,.112,'olive')
    beam((-.511,-.883,z),(.511,-.883,z+1.386),.067,.088,'pine')
section('cover')
skin([(0,.944),(.021,.966),(.114,.966),(.143,.943),(.211,.938)],'olive')
skin([(.206,.938),(.268,.935),(.337,.918),(.406,.89),(1.382,.329),(1.461,.272),
      (1.515,.2),(1.548,.126),(1.567,.055),(1.571,.001)],'coat')
roundbar((0,0,.012),(0,0,.035),.919,'pine',48)

# Artistic Oreshnik reconstruction fitted to the existing game canister.
# Block units below are modelling proportions, not measured weapon dimensions.
section('comet')
n=96
r=.72
revolve(Z,[(0,.49),(.08,.51),(.24,.62),(.37,.70),(.48,r),(.63,r)],n,'iron')
poly([(.49*m.cos(a),.49*m.sin(a),0) for a in np.linspace(0,-m.tau,n,endpoint=False)],'black')
for a,b,rr,mat in [(.63,3.78,.72,'ivory'),(3.78,3.82,.72,'steel'),
                       (3.82,3.91,.714,'pine'),(3.91,7.61,.704,'ivory'),
                       (7.61,7.65,.704,'steel'),(7.65,7.74,.698,'pine'),
                       (7.74,8.35,.684,'livery0')]:
    revolve(Z,[(a,rr),(b,rr)],n,mat)
# A tangent-continuous rounded fairing, with a closed pole.
profile=[(8.35,.684)]
for i in range(1,29):
    t=i*m.pi/56
    profile.append((8.35+2.25*m.sin(t),max(.001,.684*m.cos(t))))
revolve(Z,profile,n,'ivory')
roundbar((0,0,10.598),(0,0,10.6),.001,'ivory',12)
# Fine section seams and mounting pads, kept below the tube's inner radius.
for zz,rr in [(1.02,.72),(3.8,.72),(7.63,.704),(8.35,.684)]:
    revolve(Z,[(zz-.018,rr),(zz-.012,rr+.007),(zz+.012,rr+.007),(zz+.018,rr)],n,'steel')
for zz,rr in [(1.08,.72),(3.74,.72),(7.56,.704)]:
    for i in range(12):
        t=i*m.tau/12
        a=V((rr*m.cos(t),rr*m.sin(t),zz))
        roundbar(a,a+V((m.cos(t),m.sin(t),0))*.008,.009,'steel',8)
for side in (-1,1):
    # Low-profile external conduit, with short saddles and a rounded terminal.
    pipe([(side*.710,.08,.72),(side*.724,.08,.80),(side*.724,.08,3.60),
          (side*.703,.08,3.75),(side*.703,.08,7.40),(side*.683,.08,7.52)],.014,'pine',10)
    for zz in (1.2,2.4,3.5,4.8,6.1,7.2):
        rr=.72 if zz<3.8 else .704
        box(side*rr,.08,zz,.033,.048,.045,'iron')
# Move door panels and glazing to articulated meshes without altering UVs.
positions={i:p for p,i in P.items()}
for name in ['tractor','windows','trim']:
    keep=[]
    for f in groups[name]:
        xyz=np.asarray([positions[int(v.split('/')[0])] for v in f.split()[1:]])
        center=xyz.mean(0)
        if xyz[:,2].min()>=2.33 and xyz[:,2].max()<=3.35 and xyz[:,1].min()>=1.15 and xyz[:,1].max()<=2.716 and 1.53<abs(center[0])<1.69:
            label=('doorGlass' if name=='windows' else 'door')+('Left' if center[0]<0 else 'Right')
            groups[label].append(f)
        else:keep.append(f)
    groups[name]=keep
# Door hardware is authored directly in the articulated groups. Inner fittings
# extend into the cab, so the spatial extraction above must not classify them.
def door_pad(s,x,y,z,h,w,depth,r,mat):
    rings=[]
    for xx,rr in [(x,r),(x-s*depth,r*.8)]:
        pts=[]
        for cy,cz,angle in [(y+h/2-r,z+w/2-r,0),(y-h/2+r,z+w/2-r,90),
                            (y-h/2+r,z-w/2+r,180),(y+h/2-r,z-w/2+r,270)]:
            for i in range(5):
                t=m.radians(angle+i*22.5)
                pts.append((xx,cy+rr*m.cos(t),cz+rr*m.sin(t)))
        rings.append(pts)
    poly(rings[1],mat,normal=-s*X)
    for i in range(len(rings[0])):
        j=(i+1)%len(rings[0])
        poly([rings[0][i],rings[0][j],rings[1][j],rings[1][i]],mat)

for s in (-1,1):
    section('doorLeft' if s<0 else 'doorRight')
    # Layered padded card, lower pressed-metal protection and screw bosses.
    door_pad(s,s*1.548,1.614,2.833,.805,.856,.033,.055,'rubber')
    door_pad(s,s*1.512,1.626,2.833,.745,.794,.012,.048,'seat')
    door_pad(s,s*1.495,1.378,2.833,.186,.738,.008,.025,'black')
    for z in [2.523+i*.052 for i in range(13)]:
        box(s*1.481,1.373,z,.009,.127,.008,'rubber')
    for y in (1.29,1.92):
        for z in (2.49,3.18):
            roundbar((s*1.491,y,z),(s*1.477,y,z),.012,'steel',10)
            box(s*1.475,y,z,.002,.003,.012,'black')
    # Rounded elbow rest on two brackets, recessed grab handle and release.
    for z in (2.66,3.03):
        beam((s*1.495,1.655,z),(s*1.395,1.704,z),.031,.037,'iron')
    door_pad(s,s*1.49,1.733,2.837,.077,.494,.119,.024,'rubber')
    for z in (2.663,3.014):
        roundbar((s*1.481,1.808,z),(s*1.414,1.808,z),.018,'steel',12)
    pipe([(s*1.413,1.808,2.663),(s*1.392,1.808,2.687),
          (s*1.392,1.808,2.99),(s*1.413,1.808,3.014)],.014,'black',12)
    door_pad(s,s*1.49,1.915,2.545,.083,.162,.012,.018,'black')
    beam((s*1.466,1.919,2.491),(s*1.452,1.919,2.599),.013,.018,'steel')
    # Window winder with spindle, angled crank and rotating grip.
    roundbar((s*1.485,1.858,3.145),(s*1.445,1.858,3.145),.032,'black',20)
    beam((s*1.437,1.858,3.145),(s*1.433,1.791,3.097),.016,.015,'steel')
    roundbar((s*1.431,1.791,3.097),(s*1.397,1.791,3.097),.018,'rubber',16)
    # Sealing bead and drain holes along the leaf rather than the fixed jamb.
    pipe([(s*1.535,1.225,2.408),(s*1.535,1.205,2.44),
          (s*1.535,1.205,3.224),(s*1.535,1.232,3.256),
          (s*1.535,1.96,3.256)],.009,'rubber',8)
    for z in (2.58,2.92,3.14):box(s*1.611,1.197,z,.003,.011,.033,'black')
    # Exposed hinge leaves, pin collars and screw heads on the exterior.
    for y in (1.39,1.998):
        box(s*1.612,y,3.281,.023,.104,.074,'olive')
        roundbar((s*1.632,y-.06,3.318),(s*1.632,y+.06,3.318),.024,'steel',16)
        for yy in (y-.046,y+.046):
            roundbar((s*1.632,yy-.007,3.318),(s*1.632,yy+.007,3.318),.028,'iron',16)
        for yy in (y-.031,y+.031):bolt(s*1.623,yy,3.273,.007)
    # Recessed exterior latch and key barrel.
    for z in (2.417,2.519):bolt(s*1.628,1.839,z,.006)
    roundbar((s*1.612,1.782,2.47),(s*1.627,1.782,2.47),.017,'steel',16)
    box(s*1.63,1.782,2.47,.002,.018,.003,'black')
with (model/'sever.obj').open('w',encoding='ascii',newline='\n') as f:
    for prefix,tab in (('v',P),('vt',T),('vn',N)):
        for values in tab:
            assert all(map(m.isfinite,values))
            f.write(prefix+' '+' '.join(str(v) for v in values)+'\n')
    for name,faces in groups.items():
        f.write('o '+name+'\n'+'\n'.join(faces)+'\n')
        print(name,len(faces))
