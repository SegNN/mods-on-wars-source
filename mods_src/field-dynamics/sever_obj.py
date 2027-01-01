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
    ('olive',[101,109,82]),('pine',[68,78,62]),('edge',[136,138,109]),('rubber',[39,40,39]),
    ('black',[23,28,29]),('steel',[104,109,106]),('iron',[54,61,62]),('dust',[88,82,70]),
    ('rust',[146,80,40]),('ivory',[216,213,196]),('seat',[65,72,65]),('sand',[161,151,117]),
    ('red',[220,57,38]),('amber',[254,155,42]),('lamp',[255,238,187]),('cool',[76,183,164])]):
    start(name,i%8*256,i//8*256,256,256,col)
    if i<3:
        for j in range(75):
            x=R.randint(0,255);y=R.randint(0,255)
            c=tuple(int(v*R.uniform(.84,1.12)) for v in col)
            for k in range(6):
                a=x+R.randint(-3,3)*5;b=y+R.randint(-3,3)*5
                d.rectangle((a,b,a+12,b+7),fill=c)
    if i in (0,1,2,5,6):
        for j in range(55):
            x=R.randrange(252);y=R.randrange(252)
            d.line((x,y,x+R.randrange(6),y),fill='#797862')
    finish()
start('door',0,512,512,256,[99,106,82])
panel(4,4,507,251)
for i in [36,72,108,144,180,216]:
    rivet(23,i);rivet(489,i)
d.line((32,46,479,46),fill='#242f26',width=5)
d.line((32,50,479,50),fill='#919578',width=2)
text(264,126,'07',133)
text(262,213,'С Е В Е Р    /    С В - 1 0',19)
for y in [80,193]:
    d.rectangle((36,y,84,y+13),fill='#383f32')
    d.rectangle((36,y,84,y+4),fill='#bac0a1')
finish(True)
start('locker',512,512,384,256,[83,92,68])
panel(4,4,379,251)
for i in range(6):
    y=31+14*i
    d.rectangle((33,y,214,y+9),fill='#292f25')
    d.line((33,y+10,214,y+10),fill='#a4a386',width=2)
for i in [38,322]:
    d.rectangle((i,204,i+33,249),fill='#262920')
    d.rectangle((i+4,209,i+29,239),fill='#91927a')
d.rectangle((232,26,351,90),fill='#2e342a')
text(292,45,'SVR  07',18);text(292,70,'02 / 410',14)
finish(True)
start('louvre',896,512,512,256,[36,39,35])
panel(0,0,511,255)
for j in range(19,241,10):
    d.line((20,j,492,j),fill='#151a1a',width=6)
    d.line((20,j+4,492,j+4),fill='#676c59',width=3)
for i in range(31,495,61):d.rectangle((i,16,i+5,241),fill='#444a3d')
finish()
start('badge',1408,512,384,128,[33,37,35])
d.rounded_rectangle((5,5,378,122),10,outline='#babf9f',width=5)
text(193,61,'С Е В Е Р',57)
finish()
start('plate',1408,640,384,128,[226,223,203])
d.rounded_rectangle((4,4,379,123),7,outline='#303333',width=7)
text(193,64,'Е 071 ХТ',76,'#212623')
finish()
start('caution',1792,512,256,128,[234,214,162])
for i in range(-256,512,85):
    d.polygon([(i,0),(i+41,0),(i+169,128),(i+128,128)],fill='#292b2d')
finish(True)
start('mirror',1792,640,256,128,[81,114,127])
for i in range(128):
    d.line((0,i,255,i),fill=(160-i//2,186-i//2,195-i//2) if i<72 else (85-i//5,88-i//5,71-i//5))
finish()
# Glass, lamps and stamped metal.
start('glass',0,768,512,256,[0,0,0])
for j in range(256):
    d.line((0,j,511,j),fill=(61,112,135,int(28+43*m.exp(-j/60))))
for i in [20,293]:
    d.polygon([(i,0),(i+30,0),(i-95,255),(i-128,255)],fill=(152,198,213,54))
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
for j,title in enumerate(['КОМЕТА','АВРОРА']):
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
start('deck',1024,1536,1024,256,[69,79,63])
for i in range(0,1024,128):
    panel(i,0,i+127,255)
    for x in range(i+25,i+110,13):
        d.line((x,25,x,230),fill='#242823',width=5)
finish(True)
start('beam',1024,1792,1024,128,[86,94,71])
for i in range(16):
    rivet(i*64+25,20,5);rivet(i*64+25,107,5)
    d.line((0,35,1023,35),fill='#2d3025',width=4)
    d.line((0,90,1023,90),fill='#858970',width=2)
finish(True)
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
        for i in range(8):poly([a[i-1],b[i-1],b[i],a[i]],mat)
    if not open_cab:
        poly(rings[0],mat,normal=-Y);poly(rings[-1],mat,normal=Y)
section('tractor')
# Ladder frame and a three-level chamfered cab. Cab panels taper toward the windshield.
for s in (-1,1):
    box(.81*s,1.04,-.2,.19,.38,7.88,'iron')
    box(1.11*s,1.283,-.25,.78,.106,7.61,'pine')
    box(1.47*s,1.386,-.21,.094,.145,7.29,'edge')
    wall(1.519*s,1.394,-.21,7.19,.114,'beam')
for z in [3,1.45,-.1,-1.65,-3.2]:
    roundbar((-1.37,.64,z),(1.37,.64,z),.129,'iron')
    box(0,.64,z,.6,.38,.38,'black')
    for s in (-1,1):
        for dz in (-.41,.41):
            beam((s*.82,1.2,z+dz),(1.18*s,.65,z),.114,.114,'steel')
        box(1.37*s,1.369,z,.654,.095,1.28,'pine')
        for k in (-1,1):beam((1.37*s,1.36,z+k*.62),(1.37*s,1.16,z+k*.772),.65,.084,'pine')
box(0,1.04,-3.895,.58,.21,.6,'iron')
loft([(1.337,1.35,1.21,3.54,.29,.12),(1.53,1.495,1.15,3.88,.325,.163),
      (2.095,1.495,1.15,3.82,.35,.163),(2.307,1.43,1.2,3.596,.265,.125)],'olive',True)
loft([(2.297,1.449,1.18,3.625,.275,.14),(2.36,1.449,1.18,3.625,.275,.14)],'pine',True)
box(0,1.56,2.489,2.742,.098,2.467,'rubber')
box(0,1.961,1.254,2.556,.778,.078,'seat')
for s in (-1,1):
    box(s*1.382,1.96,2.396,.124,.794,1.945,'seat')
    box(s*1.271,2.082,2.189,.115,.084,.533,'black')
    box(s*1.197,2.107,2.218,.041,.044,.194,'steel')
loft([(3.178,1.39,1.186,3.338,.193,.105),(3.262,1.401,1.17,3.35,.221,.112),
      (3.399,1.31,1.27,3.254,.258,.141)],'olive')
loft([(3.146,1.4,1.18,3.385,.22,.11),(3.196,1.419,1.16,3.392,.223,.118)],'black')
box(0,2.77,1.258,2.54,.865,.112,'pine')
# Wraparound three-piece nose and raked glass.
for s in (-1,1):
    beam((1.43*s,2.31,3.35),(1.32*s,3.212,3.178),.103,.105,'pine')
    beam((1.169*s,2.315,3.579),(1.091*s,3.175,3.272),.11,.107,'olive')
    beam((1.41*s,2.32,1.34),(1.329*s,3.24,1.28),.19,.147,'olive')
    beam((1.441*s,2.32,1.86),(1.349*s,3.231,1.815),.097,.064,'black')
    beam((1.421*s,2.394,3.291),(1.392*s,2.388,1.32),.077,.06,'edge')
    beam((1.425*s,2.392,3.304),(1.17*s,2.392,3.564),.067,.06,'edge')
    beam((1.39*s,3.15,3.19),(1.11*s,3.15,3.314),.09,.08,'pine')
    wall(1.497*s,1.892,2.423,1.84,.821,'door')
    box(1.51*s,2.173,1.78,.061,.092,.247,'black')
    box(1.547*s,2.18,1.78,.034,.033,.206,'steel')
    for y in [1.57,2.12]:roundbar((s*1.508,y,3.319),(s*1.508,y+.145,3.319),.039,'steel')
    # Split bumper with inset headlamp and clipped end.
    beam((s*1.25,1.214,3.94),(s*1.58,1.214,3.591),.226,.313,'iron')
    box(s*1.096,1.809,3.858,.507,.315,.138,'black')
    for x in [.977,1.204]:
        roundbar((s*x,1.815,3.91),(s*x,1.815,3.955),.106,'steel',16)
        roundbar((s*x,1.815,3.953),(s*x,1.815,3.966),.082,'lens',16)
    box(s*1.143,1.543,3.911,.231,.059,.046,'amber')
    for y in [1.651,1.982]:
        roundbar((s*.826,y,3.994),(s*1.365,y,3.994),.018,'pine',6)
    for i in range(5):
        x=s*(.841+.128*i)
        roundbar((x,1.648,3.99),(x,1.99,3.99),.011,'iron',6)
    pipe([(s*1.279,2.458,3.428),(s*1.54,2.38,3.802),(s*1.844,2.464,3.546),(s*1.844,3.04,3.52),(s*1.305,3.105,3.126)],.025,'iron')
    box(s*1.811,2.829,3.49,.233,.361,.109,'black')
    face(s*1.811,2.833,3.428,.207,.324,'mirror',-1)
    box(s*1.807,2.538,3.49,.22,.147,.108,'black')
    face(s*1.807,2.541,3.43,.198,.126,'mirror',-1)
    box(s*1.27,2.148,3.697,.273,.074,.072,'amber')
    section('windows')
    patch((s*.038,3.157,3.288),(s*1.11,3.157,3.288),(s*1.176,2.36,3.57),(s*.038,2.36,3.57),'glass',Z)
    patch((s*1.11,3.157,3.288),(s*1.322,3.157,3.176),(s*1.423,2.36,3.322),(s*1.176,2.36,3.57),'glass',Z+s*X)
    patch((s*1.322,3.157,3.176),(s*1.322,3.157,1.28),(s*1.423,2.36,1.34),(s*1.423,2.36,3.322),'glass',s*X)
    section('tractor')
beam((0,2.316,3.57),(0,3.203,3.268),.093,.138,'pine')
box(0,1.207,3.912,2.54,.352,.278,'pine')
box(0,1.238,4.058,1.737,.27,.055,'iron')
face(0,1.24,4.09,.685,.204,'plate')
box(0,1.816,3.87,1.62,.695,.112,'black')
face(0,1.814,3.93,1.58,.669,'louvre')
for i in range(7):
    box(0,1.525+i*.095,3.936,1.566,.026,.057,'steel')
for x in [-.79,-.56,.56,.79]:box(x,1.819,3.96,.034,.684,.077,'pine')
box(0,1.887,4,.755,.207,.059,'iron')
face(0,1.887,4.035,.737,.198,'badge')
# Service enclosure with recessed intake, straps and accessory stowage.
loft([(1.25,1.241,-1.039,1.138,.102,.164),(2.578,1.33,-1.039,1.131,.07,.17),
      (2.79,1.14,-.877,1.12,.084,.093)],'pine')
box(0,1.475,-2.433,2.575,.21,2.827,'olive')
for s in (-1,1):
    wall(s*1.34,2.024,.103,1.835,.906,'louvre')
    for j in range(9):box(s*1.35,1.598+j*.103,.103,.071,.036,1.83,'olive')
    for z in [-.82,.08,.999]:box(s*1.38,2.013,z,.07,.914,.061,'edge')
    for z in [-1.76,-3.146]:
        box(s*.834,1.916,z,.956,.758,1.299,'olive')
        wall(s*1.316,1.917,z,1.255,.741,'locker')
        box(s*.846,2.313,z,1.008,.076,1.336,'edge')
        box(s*1.336,1.953,z+.237,.106,.133,.322,'pine')
        pipe([(s*1.39,1.955,z+.112),(s*1.43,1.955,z+.112),(s*1.43,1.955,z+.362),(s*1.39,1.955,z+.362)],.018,'steel',6)
        for k in (-1,1):box(s*.843,2.357,z+k*.48,.942,.042,.054,'iron')
    # Rear canisters, exhaust silencer, rolled cover.
    roundbar((s*1.071,1.402,-1.014),(s*1.071,2.778,-1.014),.174,'iron',12)
    roundbar((s*1.071,2.771,-1.014),(s*1.071,3.208,-1.014),.095,'black',12)
    pipe([(s*1.071,3.208,-1.014),(s*1.071,3.365,-1.037),(s*1.071,3.44,-1.197)],.097,'iron',12)
    for y in [2.414,2.675,2.901]:
        r=.181 if y<2.8 else .103
        roundbar((s*1.071,y,-1.014),(s*1.071,y+.047,-1.014),r,'steel',12)
    for j in range(6):
        box(s*1.524,1.411,-3.36+1.23*j,.047,.048,.118,'amber')
    box(s*1.326,.755,-3.873,.59,.831,.064,'rubber')
    for z in [2.089,2.361]:
        pipe([(s*1.421,1.388,z),(s*1.667,1.36,z),(s*1.667,.683,z),(s*1.375,.687,z)],.035,'steel')
    for y in [.681,.996,1.286]:box(s*1.585,y,2.225,.378,.046,.319,'grate')
roundbar((-.885,2.504,-3.301),(.885,2.504,-3.301),.198,'seat',12)
for x in [-.69,0,.69]:roundbar((x-.044,2.504,-3.301),(x+.044,2.504,-3.301),.208,'sand',12)
section('trim')
for s in (-1,1):
    # Wiper resting against the inclined windscreen.
    beam((s*.226,2.382,3.618),(s*.785,2.521,3.545),.027,.023,'black')
    beam((s*.234,2.492,3.551),(s*1.031,2.564,3.521),.034,.029,'rubber')
    for x in [.193,.377,.561]:
        box(s*x,3.391,3.067,.12,.064,.148,'amber')
    for z in [1.81,2.91]:
        pipe([(s*1.254,3.344,z),(s*1.254,3.5,z),(s*.995,3.5,z),(s*.995,3.373,z)],.022,'steel')
    pipe([(s*1.44,1.54,1.328),(s*1.568,1.54,1.328),(s*1.568,2.671,1.328),(s*1.35,2.671,1.328)],.026,'steel')
    # Clevis under bumper.
    pipe([(s*.927,1.27,4.021),(s*.927,1.27,4.172),(s*.927,1.061,4.172),(s*.927,1.061,4.01)],.046,'rust')
    for x in [1.121,.826,.471]:roundbar((s*x,1.31,4.036),(s*x,1.31,4.071),.034,'steel',6)
    for z in [1.14,-1.18,-3.45]:
        box(s*1.29,1.56,z,.086,.211,.152,'iron')
for z in [-.795,-.53,-.265,0,.265,.53,.795]:box(.016,2.805,z,1.949,.035,.159,'olive')
roundbar((0,3.381,2.01),(0,3.478,2.01),.548,'pine',18)
roundbar((0,3.477,2.01),(0,3.521,2.01),.494,'olive',18)
pipe([(-.14,3.525,2.01),(-.14,3.613,2.01),(.14,3.613,2.01),(.14,3.525,2.01)],.019,'black')
roundbar((-.946,3.328,1.586),(-.946,3.664,1.586),.059,'black')
roundbar((-.946,3.664,1.586),(-.946,4.47,1.44),.012,'iron',6)
# Cab instrument binnacle, steering wheel, seats.
section('cab')
box(0,2.38,3.151,2.75,.171,.623,'black')
box(-.57,2.397,2.926,1.05,.378,.251,'rubber')
face(-.57,2.405,2.792,.641,.317,'dash',-1)
for x in [-.972,-.166]:
    for j in range(6):box(x,2.31+j*.041,2.789,.124,.019,.036,'steel')
    for j in range(3):box(x-.048+j*.048,2.267,2.778,.028,.023,.039,['red','amber','cool'][j])
box(.23,2.406,2.944,.549,.419,.298,'black')
face(.23,2.407,2.79,.523,.365,'lcd',-1)
box(.887,2.381,2.989,.71,.253,.269,'rubber')
for j in range(7):
    x=.624+j*.091
    box(x,2.382,2.836,.068,.117,.077,'iron')
    box(x,2.411,2.789,.046,.026,.037,'cool' if j%3 else 'amber')
    roundbar((x,2.35,2.816),(x,2.336,2.774),.013,'steel',6)
roundbar((-.57,2.30,2.841),(-.57,2.324,2.621),.055,'iron')
for s in [-1,1]:
    box(s*.599,1.759,2.214,.671,.203,.682,'seat')
    beam((s*.599,1.829,1.965),(s*.599,2.531,1.794),.654,.159,'seat')
    box(s*.599,2.614,1.77,.426,.246,.158,'rubber')
    for k in range(5):box(s*.599,1.985+k*.093,2.021-k*.022,.477,.044,.057,'pine')
    box(s*1.268,2.83,1.847,.085,.05,.391,'pine')
    box(s*.61,3.1,3.154,1,.103,.155,'rubber')
box(.01,1.83,2.29,.284,.45,.97,'pine')
roundbar((0,2.023,2.392),(.031,2.235,2.351),.022,'steel')
roundbar((.031,2.221,2.351),(.031,2.296,2.351),.043,'rubber')
box(0,3.028,3.149,.307,.124,.048,'black')
face(0,3.029,3.122,.275,.093,'mirror',-1)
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
roundbar((0,0,-.041),(0,0,.03),.078,'black',14)
face(0,0,-.042,.124,.041,'badge',-1)

# Isolated wheel, origin on axle. Outer side faces +X.
section('tire')
revolve(X,[(-.237,.329),(-.25,.447),(-.225,.558),(-.18,.606)],24,'rubber')
revolve(X,[(-.18,.606),(.18,.606)],32,'belt')
revolve(X,[(.18,.606),(.219,.565),(.251,.455),(.238,.337)],32,'tyre')
revolve(X,[(.235,.337),(.256,.322),(.247,.292),(.211,.271)],24,'steel')
revolve(X,[(.21,.273),(.211,.001)],24,'wheel')
revolve(X,[(.21,.141),(.262,.118),(.279,.112),(.28,.001)],12,'pine',smooth=False)
revolve(-X,[(.237,.331),(.237,.001)],12,'black')
section('tread')
for j in range(26):
    for sign in [-1,1]:
        a=(j+.21*sign)*m.tau/26
        x=Y*m.cos(a)+Z*m.sin(a);t=cross(X,x)
        center=x*.624+X*(.116*sign)
        # Diagonal alternating tread blocks, open undersides.
        pts=[center+X*(sign*i)+t*(k+.36*i*sign) for i,k in [(-.109,-.048),(.108,-.056),(.108,.058),(-.109,.04)]]
        poly(pts,'rubber',normal=x)
        for i in range(4):poly([pts[i-1],pts[i],pts[i]-x*.06,pts[i-1]-x*.06],'black',normal=pts[i]+pts[i-1]-2*center)
for j in range(10):
    t=j*m.tau/10
    p=V((.207,.168*m.cos(t),.168*m.sin(t)))
    roundbar(p,p+X*.043,.021,'steel',6)
section('farwheel')
revolve(X,[(-.212,.001),(-.212,.598),(.216,.609),(.238,.344)],12,'rubber',smooth=False)
revolve(X,[(.239,.345),(.24,.001)],12,'wheel')
section('trailer')
beam((0,1.055,4.81),(-1.148,1.078,2.69),.238,.242,'pine')
beam((0,1.055,4.81),(1.148,1.078,2.69),.238,.242,'pine')
box(0,1.048,4.532,.353,.176,.627,'iron')
box(0,1.279,0,2.706,.156,6.81,'pine')
patch((-1.304,1.362,-3.365),(1.304,1.362,-3.365),(1.304,1.362,3.365),(-1.304,1.362,3.365),'deck',Y)
for s in (-1,1):
    box(.87*s,1.065,0,.17,.398,6.83,'iron')
    box(1.386*s,1.313,0,.119,.237,6.85,'olive')
    wall(1.449*s,1.315,0,6.808,.228,'beam')
    box(s*1.049,.906,2.493,.49,.59,1.088,'pine')
    wall(s*1.301,.907,2.493,1.075,.572,'locker')
    for j in range(8):
        box(1.451*s,1.333,-3.05+j*.884,.027,.064,.209,'amber' if j%2==0 else 'ivory')
    for j in range(3):
        z=-1.935+j*1.49
        box(s*1.236,1.401,z,.677,.092,1.448,'pine')
        beam((s*.867,1.256,z+.49),(s*1.15,.627,z),.082,.139,'iron')
        roundbar((0,.644,z),(s*1.283,.644,z),.127,'iron')
    for z in [-2.982,2.985]:
        box(s*1.225,1.031,z,.473,.353,.465,'pine')
        wall(s*1.465,1.03,z,.431,.243,'caution')
    box(s*1.25,.797,-2.682,.658,.788,.056,'rubber')
    box(s*1.083,1.022,-3.419,.579,.282,.112,'black')
    for k in range(3):
        roundbar((s*(.909+.164*k),1.01,-3.481),(s*(.909+.164*k),1.01,-3.512),.077,'red' if k!=1 else 'amber',10)
    pipe([(s*1.242,1.358,-3.273),(s*1.242,1.717,-3.273),(s*1.242,1.717,-2.256),(s*1.242,1.358,-2.256)],.033,'steel')
    box(s*.587,1.518,-2.45,.238,.322,.629,'olive')
    roundbar((s*.314,1.579,-2.45),(s*.755,1.579,-2.45),.176,'steel',14)
box(0,1.086,-3.438,1.55,.271,.13,'iron')
face(0,1.089,-3.507,1.455,.192,'caution',-1)
section('platform')
for s in (-1,1):
    box(s*.441,0,2.515,.16,.167,5.51,'pine')
    box(s*.441,.099,2.515,.183,.039,5.51,'steel')
    wall(s*.525,0,2.515,5.492,.155,'beam')
    for j in range(6):
        z=j*.81
        beam((s*.45,.09,z),(s*.45,.254,z+.554),.079,.081,'olive')
        beam((s*.45,.254,z+.554),(s*.45,.09,z+.81),.079,.081,'olive')
    for z in [1.32,3.717]:
        beam((s*.12,.092,z),(s*.51,.513,z),.172,.119,'iron')
        roundbar((s*.545,.453,z-.092),(s*.545,.453,z+.092),.077,'steel',8)
for j in range(8):box(0,0,j*.724,1.052,.128,.139,'olive')
section('leg')
roundbar((0,-.58,0),(0,0,0),.111,'steel',12)
roundbar((0,-.68,0),(0,-.573,0),.128,'iron',12)
roundbar((0,-.746,0),(0,-.678,0),.305,'pine',12)

# Both skins share a continuous lathed profile. The tip follows a half ellipse.
for name,r,length,body,accent in [('comet',.406,5.,'ivory','cool'),('aurora',.51,5.6,'sand','amber')]:
    section(name)
    n=64
    def band(a,b,mat,extra=0):
        revolve(Z,[(a,r+extra),(b,r+extra)],n,mat)
    revolve(Z,[(0,r*.78),(.04,r*.85),(.115,r*.9),(.18,r*.97),(.25,r)],n,'iron')
    poly([(r*.78*m.cos(a),r*.78*m.sin(a),0) for a in np.linspace(0,-m.tau,n,endpoint=False)],'black')
    z=length-1.42
    a=.25
    for b,col in [(.29,'steel'),(.34,accent),(.42,'iron'),(.48,body),(.492,'pine'),(1.13,body),
                  (1.15,'steel'),(1.185,'pine'),(1.216,accent),(z-.34,'livery0' if name=='comet' else 'livery1'),(z-.298,'iron'),
                  (z-.28,body),(z-.19,accent),(z-.17,'iron'),(z,body)]:
        band(a,b,col)
        a=b
    # Analytic normals keep the tangent continuous at the joint and at the pole.
    def arc(i,j):
        t=i*m.pi/40
        u=m.tau*j/n
        ray=X*m.cos(u)+Y*m.sin(u)
        return (Z*(z+1.42*m.sin(t))+ray*r*m.cos(t),
                unit(ray*(1.42*m.cos(t))+Z*r*m.sin(t)),(.5+.496*(1-i/20)*m.cos(u),.5+.496*(1-i/20)*m.sin(u)))
    for i in range(20):
        for j in range(n):
            row=[arc(i,j),arc(i,j+1),arc(i+1,j+1)]
            if i<19:row.append(arc(i+1,j))
            p,ns,uv=zip(*row)
            poly(p,body,uv,ns)
    for t in (1.17,z-.319):
        revolve(Z,[(t-.017,r-.002),(t-.013,r+.004),(t+.013,r+.004),(t+.017,r-.002)],n,'steel')
with (model/'sever.obj').open('w',encoding='ascii',newline='\n') as f:
    for prefix,tab in (('v',P),('vt',T),('vn',N)):
        for values in tab:
            assert all(map(m.isfinite,values))
            f.write(prefix+' '+' '.join(str(v) for v in values)+'\n')
    for name,faces in groups.items():
        f.write('o '+name+'\n'+'\n'.join(faces)+'\n')
        print(name,len(faces))
