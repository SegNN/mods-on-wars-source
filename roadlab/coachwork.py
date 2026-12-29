"""Parametric road meshes. Units and animation pivots are in the MTS pack coordinate system."""
from math import *
from pathlib import Path
from collections import defaultdict
from datetime import date
import struct,zlib,sys,shutil,re,zipfile

def save(path,data):
    if path.exists() and path.read_bytes()==data:return
    path.parent.mkdir(parents=True,exist_ok=True)
    backup=path.with_name(path.name+'.bak-'+str(date.today()))
    if path.exists() and not backup.exists():shutil.copy2(path,backup)
    path.write_bytes(data)

def chunk(tag,b):
    return struct.pack('>I',len(b))+tag+b+struct.pack('>I',zlib.crc32(tag+b)&0xffffffff)

# Individual UV strips contain continuous studio light gradients. No pixel art or scaled textures.
PAINT={'red':'a12224','silver':'8e999f','yellow':'e69c22','seagreen':'337668','lime':'70ad42','white':'d8d5c9','black':'262831','orange':'cc521b','bluestripe':'163662','redstripe':'9a2028','whitestripe':'d6dadb','extravagant':'482c54','police':'20252e','burnt':'302d2b'}
def atlas(name):
    key=name.split('_')[-1]
    paint=PAINT.get(key,'354c67')
    stripe={'whitestripe':'932329','redstripe':'ede9d3','bluestripe':'ddd9c8','police':'f2eade'}.get(key,paint)
    rim={'spokescopper':'a96b4a','rusty':'7a493e','gold':'b69758','goth':'3a353f','police':'474946'}.get(key,'a8adb3')
    colors=[paint,'14161a','9da5ad','223746','333438','a51a20','ffb239','f2eed1','524138',stripe,'735138','191b1d','44484e',rim,'686c6d','de2322']
    n=256
    raster=bytearray()
    for y in range(n):
        line=b''
        for k,rgb in enumerate(colors):
            t=1-y/(n-1)
            f=.48+.65*t
            tint=0
            if k in (0,9):
                f=.53+.48*t+.19*exp(-((t-.72)*8)**2)
                tint=43*exp(-((t-.79)*29)**2)+10*exp(-((t-.5)*17)**2)
            if k in (2,13,14):f=.37+.83*t+.76*exp(-((t-.7)*13)**2)+.54*exp(-((t-.33)*28)**2)
            if k==3:f=.21+.93*t;tint=47*exp(-((t-.73)*10)**2)
            if k in (5,6,7):f=.51+.84*t
            if key=='burnt':f*=.46;tint=0
            line+=bytes([min(255,round(int(rgb[i:i+2],16)*f+tint)) for i in [0,2,4]]+[0 if k==15 and key!='police' else 152 if k==3 else 255])*16
        raster+=b'\0'+line
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',n,n,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raster,9))+chunk(b'IEND',b'')

def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def add(a,b):return tuple(x+y for x,y in zip(a,b))
def mul(a,x):return tuple(v*x for v in a)
def dot(a,b):return sum(x*y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def unit(a):return mul(a,1/max(1e-10,sqrt(dot(a,a))))
X,Y,Z=(1,0,0),(0,1,0),(0,0,1)
def blend(a,b,t):return add(mul(a,1-t),mul(b,t))
def curve(knots,x):
    if x<=knots[0][0]:return knots[0][1]
    for i,((a,u),(b,v)) in enumerate(zip(knots,knots[1:])):
        if x<=b:
            l,w=knots[max(i-1,0)];r,k=knots[min(i+2,len(knots)-1)]
            t=(x-a)/(b-a)
            return u+(v-u)*t*t*(3-2*t)+t*(1-t)*(b-a)*((v-w)/(b-l)*(1-t)-(k-u)/(r-a)*t)
    return knots[-1][1]
def steps(a,b,n):return [a+(b-a)*i/n for i in range(n+1)]
class Mesh:
    def __init__(self):self.groups=defaultdict(list)
    def face(self,g,m,pts,out=None,luma=None,smooth=False):
        pts=[tuple(round(t,6) for t in p) for p in pts]
        normal=unit(cross(sub(pts[1],pts[0]),sub(pts[-1],pts[0])))
        if dot(normal,normal)<.5:return
        if out and dot(normal,out)<0:pts.reverse();normal=mul(normal,-1)
        self.groups[g].append((m,pts,normal,luma,smooth))
    def box(self,g,m,p,size,rot=0):
        def pos(a,b,c):
            x,y,z=a*size[0]/2,b*size[1]/2,c*size[2]/2
            return add(p,(x,y*cos(rot)-z*sin(rot),y*sin(rot)+z*cos(rot)))
        for s in (-1,1):
            for f in (lambda u,v:pos(s,u,v),lambda u,v:pos(u,s,v),lambda u,v:pos(u,v,s)):
                q=[f(-1,-1),f(1,-1),f(1,1),f(-1,1)]
                self.face(g,m,q,sub(q[0],p))
    def lathe(self,g,m,c,axis,profile,count=24):
        axis=unit(axis)
        i=unit(cross(axis,Y if abs(axis[1])<.9 else Z));j=cross(axis,i)
        for k in range(count):
            def ring(a,r,h):return add(add(c,mul(axis,h)),add(mul(i,r*cos(a)),mul(j,r*sin(a))))
            a,b=2*pi*k/count,2*pi*(k+1)/count
            for (r,h),(rr,hh) in zip(profile,profile[1:]):
                pts=[ring(a,r,h),ring(b,r,h),ring(b,rr,hh),ring(a,rr,hh)]
                if r==0:pts=pts[1:]
                elif rr==0:pts=pts[:3]
                self.face(g,m,pts,None,None,True)
    def tube(self,g,m,points,r,n=10):
        for a,b in zip(points,points[1:]):
            d=sub(b,a)
            if dot(d,d)>1e-10:self.lathe(g,m,a,d,[(r,0),(r,sqrt(dot(d,d))+.001)],n)
    def tex(self,m,p,t):return ((m+.5)/16,max(.015,min(.985,t)))
    def bake(self):
        lines=['# RoadLab | smooth indexed mesh']
        indices=[{}, {}, {}]
        def index(k,v):
            v=tuple(round(x,5) for x in v)
            if v not in indices[k]:
                lines.append(['v ','vt ','vn '][k]+' '.join(str(t) for t in v));indices[k][v]=len(indices[k])+1
            return str(indices[k][v])
        for g,faces in self.groups.items():
            normals=defaultdict(list)
            lines.append('o '+g)
            for m,pts,N,shade,sm in faces:
                if sm:
                    for p in pts:normals[m,p].append(N)
            for m,pts,N,shade,sm in faces:
                parts=[]
                for p in pts:
                    n=N
                    if sm:
                        ns=[q for q in normals[m,p] if dot(q,N)>.55]
                        n=unit(tuple(map(sum,zip(*ns))))
                    t=shade(p) if callable(shade) else shade
                    if t is None:
                        if m in (0,9):t=.17+.47*p[1]+.3*n[1]+.025*cos(p[2]*4)
                        elif m==3:t=(p[1]-.74)*1.23
                        else:t=.55+.35*n[1]+.1*n[2]+.095*sin(11*p[1]+p[2]*2)
                    parts.append('/'.join([index(0,p),index(1,self.tex(m,p,t)),index(2,n)]))
                lines.append('f '+' '.join(parts))
        print('mesh',len(indices[0]),'points',sum(len(p)-2 for faces in self.groups.values() for _,p,*_ in faces),'triangles')
        return ('\n'.join(lines)+'\n').encode()
def wheel(radius,width,truck=False):
    mesh=Mesh()
    origin=(0,0,0)
    def spin(label,k,profile,n=40):
        mesh.lathe(label,k,origin,X,[(r*radius,d*width) for r,d in profile],n)
    spin('tire',11,[(.52,-.82),(.61,-1),(.81,-.99),(.91,-.9),(.973,-.73),(.99,-.58),(.99,.58),(.973,.73),(.91,.9),(.81,.99),(.61,1),(.52,.82)])
    for side in (-1,1):
        def metal(m,pts,n=36):spin('rim',m,[(r,h*side) for r,h in (pts if side==1 else pts[::-1])],n)
        metal(1,[(.54,.20),(.54,.91),(.48,.91),(.47,.38),(0,.38)])
        metal(13,[(.584,.69),(.586,.95),(.548,1.05),(.504,1.05),(.489,.94),(.489,.59)])
        metal(14,[(.46,.44),(.46,.51),(.15,.51)])
        metal(2,[(.177,.6),(.177,.92),(.137,1.06),(0,1.06)],24)
        metal(1,[(.10,1.064),(0,1.064)],18)
        for k in range(5 if not truck else 8):
            angle=k*2*pi/(5 if not truck else 8)
            def p(r,w,h):
                return (side*h*width,radius*(r*cos(angle)-w*sin(angle)),radius*(r*sin(angle)+w*cos(angle)))
            rim=[p(.115,-.076,.97),p(.485,-.095,.84),p(.542,-.063,.88),p(.542,.096,.89),p(.43,.11,.86),p(.115,.073,.97)]
            for j in range(len(rim)):
                a,b=rim[j],rim[(j+1)%len(rim)]
                mesh.face('rim',13,[a,b,p(.31,.015,1.04)],(side,0,0))
                mesh.face('rim',12,[a,add(a,(-side*.028,0,0)),add(b,(-side*.028,0,0)),b])
            mesh.lathe('rim',2,p(.139,0,1.025),(side,0,0),[(radius*.028,0),(radius*.028,.012),(0,.012)],6)
        for h in (.63,.78,.85):
            spin('tire',1,[(h,side*.995),(h+.013,side*.997)] if side==1 else [(h+.013,side*.997),(h,side*.995)])
    for k in range(36):
        a=k*2*pi/36
        for sign in (-1,1):
            b=a+.035*sign
            mesh.box('tire',1,(sign*.36*width,.985*radius*cos(b),.985*radius*sin(b)),(.61*width,.031*radius,.118*radius),b)
    return mesh.bake()

def fastback():
    m=Mesh();g='body'
    def width(z):
        return curve([(-1.62,1.08),(-1.35,1.237),(-.21,1.295),(.84,1.253),(1.6,1.233),(2.4,1.246),(3.48,1.286),(4.16,1.25),(4.47,1.155)],z)
    def hip(z):
        return curve([(-1.64,.82),(-1.34,.916),(-.12,1.011),(.72,.93),(1.37,.834),(2.3,.855),(3.32,.932),(4.36,.812)],z)
    def bottom(z):
        y=-.055
        for axle in (-.1875,3.50):
            d=abs(z-axle)
            if d<.562:y=max(y,.065+.53*sqrt(max(0,1-(d/.562)**2)))
        return y
    def flank(z,k):
        w,h,b=width(z),hip(z),bottom(z)
        return [(w-.065,b),(w-.035,b+.04),(w-.014,b+.095),(w-.026,b+(h-b)*.56),(w-.012,b+(h-b)*.80),
            (w+.003,h-.111),(w,h-.053),(w-.025,h-.018),(w-.084,h+.009),(w-.172,h+.016),(w-.267,h+.012)][k]
    def shell(z,k,s):
        x,y=flank(z,k);return s*x,y,z
    zs=sorted(set([round(z,5) for z in steps(-1.495,4.396,60)]+[.934,2.284,2.4,-.773,-.683,2.312]+[round(axle+.562*sin(a),5) for axle in (-.1875,3.50) for a in steps(-pi/2,pi/2,24)]))
    for s,side in [(1,'l'),(-1,'r')]:
        door='$door_'+side
        for a,b in zip(zs,zs[1:]):
            tag=door if a>=.934 and b<=2.284 else g
            for k in range(10):
                pts=[shell(a,k,s),shell(a,k+1,s),shell(b,k+1,s),shell(b,k,s)]
                m.face(tag,0 if k else 1,pts,(s,.25 if k<6 else 3,0),None,True)
            m.face(g,1,[shell(a,0,s),shell(b,0,s),(s*.8,bottom(b),b),(s*.8,bottom(a),a)],(0,-1,0))
        for axle in (-.1875,3.50):
            for i,(r,l,mat) in enumerate([(.564,.535,2),(.542,.505,1)]):
                pts=[]
                for angle in steps(-pi/2,pi/2,26):
                    z=axle+sin(angle)*r
                    pts.append((s*(width(z)-.016),.066+cos(angle)*l,z))
                m.tube(g,mat,pts,.014 if not i else .024,7)
        for z in [.93,2.288]:
            m.tube(g,1,[shell(z,k,s) for k in (0,1,2,3,4,5,6,7,8)],.005,6)
        m.tube(g,2,[(s*1.225,.028,.4),(s*1.205,.008,1.7),(s*1.21,.025,2.91)],.023,8)
        m.box(door,2,(s*1.259,.704,1.124),(.049,.031,.208))
        m.box(door,1,(s*1.246,.674,1.124),(.033,.039,.135))
        m.tube(door,2,[(s*1.18,.862,2.125),(s*1.364,.998,2.166)],.024)
        m.box(door,0,(s*1.36,1.017,2.165),(.223,.111,.137))
        m.box(door,2,(s*1.36,1.017,2.092),(.207,.104,.012))
        for j in range(3):m.box(g,1,(s*1.27,.59+j*.042,.638+j*.025),(.045,.018,.23),-.12)
    # Fastback roof, rear screen, pillars and chrome window surrounds.
    profile=[(-.803,.942,.89),(-.66,1.003,.94),(-.42,1.119,.96),(.02,1.311,.97),(.42,1.478,.965),(.63,1.538,.953),(.9,1.569,.941),(1.39,1.585,.95),(1.72,1.556,.957),(1.82,1.508,.985),(2.365,.891,1.094)]
    def lid(i,f):
        z,y,w=profile[i];return w*f,y+.047*(1-f*f),z
    for i in range(len(profile)-1):
        for j in range(-10,10):
            a,b=j/10,(j+1)/10
            window=i==9 or (i<4 and abs(a+b)<1.76)
            tag='translucent_windscreen' if i==9 else 'translucent_rear_screen' if window else g
            m.face(tag,3 if window else 0,[lid(i,a),lid(i+1,a),lid(i+1,b),lid(i,b)],(0,1,0),None,True)
        for s in (-1,1):
            def seat(k):
                z,y,w=profile[k]
                return s*(width(z)-.112),hip(z)+.013,z
            if i<4 or i==9:m.face(g,0,[seat(i),lid(i,s),lid(i+1,s),seat(i+1)],(s,0,0),None,True)
    for s,side in [(1,'l'),(-1,'r')]:
        rail=[lid(i,s) for i in range(4,10)]+[(s*1.131,.887,2.358)]
        m.tube(g,2,rail,.019,8)
        m.tube(g,0,[(s*.975,1.508,1.808),(s*1.143,.884,2.35)],.036)
        low=(s*1.136,.915,.919);high=(s*.952,1.551,.93)
        m.tube(g,1,[low,high],.03)
        m.tube(g,2,[(s*1.14,hip(z)+.036,z) for z in [.49,.93,1.56,2.28]],.018)
        win=[low,high,(s*.968,1.516,1.78),(s*1.13,.888,2.291)]
        m.face('translucent_glass_'+side,3,win,(s,0,0))
        m.face('$door_'+side+'_wlndow',3,win,(-s,0,0))
        m.face('translucent_rear_screen',3,[low,high,lid(4,s),(s*1.114,.971,.18)],(s,0,0))
        m.tube('wiper_'+side,1,[(s*.91,.96,2.334),(s*.064,.993,2.313)],.011,7)
    for i in [0,4,9,10]:m.tube(g,2,[lid(i,f) for f in steps(-1,1,16)],.016,6)
    def panel(z,f):
        x,y=flank(z,10)
        h=y+.031*(1-f*f)
        if z>2.34:h+=.081*(1-f*f)*sin((z-2.34)*pi/2.09)
        return x*f,h,z
    for begin,end,tag in [(2.328,4.396,'$hood'),(-1.495,-.725,g)]:
        for i in range(18):
            a,b=[begin+(end-begin)*k/18 for k in (i,i+1)]
            for j in range(-10,10):
                x,y=j/10,(j+1)/10
                m.face(tag,9 if 1<=abs(j+.5)<4 else 0,[panel(a,x),panel(b,x),panel(b,y),panel(a,y)],Y,None,True)
        for s in (-1,1):m.tube(tag,1,[panel(z,s) for z in steps(begin,end,16)],.009,6)
    m.box('$hood',1,(0,1.019,3.045),(.598,.07,.45),.09)
    m.box('$hood',0,(0,1.064,3.039),(.624,.029,.491),.09)
    for i in range(-4,5):m.box('$hood',12,(i*.058,1.021,3.269),(.026,.034,.033))
    # Recessed grille, headlamp buckets, rear valance, individual slats.
    for sign,za in [(1,4.378),(-1,-1.482)]:
        m.box(g,0,(0,.38,za),(2.28,.831,.117))
        m.box(g,1,(0,.544,za+sign*.063),(2.24,.446,.016))
        m.box(g,2,(0,.233,za+sign*.086),(2.34,.116,.14))
        m.box(g,1,(0,.135,za+sign*.045),(1.72,.094,.069))
        for s in (-1,1):
            m.tube(g,2,[(s*.63,.288,za+sign*.124),(s*1.099,.28,za+sign*.129),(s*1.207,.26,za-sign*.011),(s*1.214,.258,za-sign*.27)],.047)
    for k in range(13):
        m.box(g,12,(0,.35+.029*k,4.456),(1.319,.008,.021))
    m.box(g,2,(0,.556,4.486),(.149,.061,.034))
    m.box(g,1,(0,.036,4.418),(2.29,.061,.26))
    for s,side in [(1,'l'),(-1,'r')]:
        for x,r in [(1.0,.142),(.689,.111)]:
            center=(s*x,.547,4.46)
            m.lathe(g,2,center,Z,[(r*1.07,-.034),(r*1.07,.007),(r,.032),(r*.905,.024),(r*.87,0)],28)
            m.lathe('&headlights' if x>.9 else '&headlights_short',7,center,Z,[(r*.865,.008),(r*.61,.029),(0,.037)],28)
            for i in range(-2,3):m.box(g,14,(s*x+i*r*.26,.547,4.501),(.005,.152,.004))
        m.box('&blinkerfront_'+side,6,(s*.891,.142,4.466),(.18,.044,.036))
        for k in range(3):
            x=s*(.592+.205*k)
            m.box(g,2,(x,.548,-1.553),(.155,.344,.024))
            m.box('&taillight_'+side*(k+1),5,(x,.55,-1.58),(.128,.309,.039))
            for j in range(5):m.box('&brakelights',5,(x,.43+j*.057,-1.604),(.099,.024,.01))
        m.box('&backuplights',7,(s*.843,.129,-1.551),(.103,.057,.032))
        m.lathe('exhaust_a'+side,2,(s*.798,-.037,-1.561),Z,[(.085,.17),(.085,-.081),(.06,-.081),(.06,.029)],20)
        m.lathe(g,1,(s*.798,-.037,-1.561),Z,[(0,0),(.059,0)],16)
        m.box('&taillights',5,(s*1.208,.37,-1.291),(.021,.065,.141))
        for axle in (-.1875,3.50):
            m.lathe('disc_'+side,14,(s*1.04,.0625,axle),(s,0,0),[(.178,-.035),(.178,.033),(0,.033)],20)
    m.box(g,1,(0,.103,1.53),(1.91,.222,5.25))
    for x in [-.62,.62]:
        for i in range(-3,4):
            m.box(g,4,(x+.083*i,.668,1.201),(.078,.782,.116),-.135)
        m.box(g,1,(x,.337,1.53),(.68,.175,.734))
        m.box(g,4,(x,1.133,1.136),(.433,.241,.138),-.125)
        m.box(g,2,(x,1.083,1.136),(.115,.161,.044))
    m.box(g,1,(0,.662,2.218),(2.21,.331,.321))
    m.box(g,4,(0,.432,1.678),(.284,.18,1.11))
    m.box('gloveboxdoor',4,(-.63,.606,2.038),(.636,.198,.043))
    for i in range(4):
        m.lathe(g,2,(.236+i*.195,.688,2.048),(0,0,-1),[(.083,0),(.083,.032),(.073,.035)],18)
    m.tube('$steering_wheel',1,[(.615+.269*cos(a),.73+.248*sin(a),1.805+.061*sin(a)) for a in steps(0,2*pi,32)],.024,7)
    for a in [0,pi,1.5*pi]:
        m.tube('$steering_wheel',14,[(.615,.73,1.805),(.615+.269*cos(a),.73+.248*sin(a),1.805+.061*sin(a))],.02,6)
    m.tube('$gearshift',2,[(0,.49,1.743),(0,.728,1.647)],.016)
    m.box('$gearshift',1,(0,.729,1.646),(.068,.065,.071))
    m.box('$handbrake',1,(.174,.482,1.47),(.036,.054,.336))
    for key,x in [('key',.402),('switch_light',.903),('&button_siren',.122)]:
        m.box(key,2,(x,.531,2.02),(.028,.03,.044))
    for key,x in [('$pedalgas',.44),('$pedalbrake',.657)]:
        m.box(key,1,(x,.267,2.266),(.12,.168,.044),.24)
    m.box('&lightbar',15,(0,1.697,1.236),(1.161,.114,.206))
    return m.bake()

def build(pack,output):
    prefix='assets/mtsofficialpack/'
    files={'objmodels/vehicles/fordmustang69.obj':fastback()}
    for key,r,w in [('small',.25,.126),('medium',.375,.154),('large',.50,.205)]:
        files['objmodels/parts/wheel'+key+'.obj']=wheel(r,w,key=='large')
    with zipfile.ZipFile(pack) as src:
        import armour
        files.update(armour.build(src,prefix))
        carJson='jsondefs/vehicles/fordmustang69.json'
        spec=src.read(prefix+carJson).decode('utf-8')
        for side in ['r','l']:
            original='''"objectName": "$door_'''+side+'_wlndow",'
            if original not in spec:raise ValueError('animation anchor missing')
            spec=spec.replace(original,'"objectName": "translucent_glass_'+side+'", "applyAfter": "$door_'+side+'"}, { '+original)
        files[carJson]=spec.encode()
        for path in src.namelist():
            if path.startswith((prefix+'textures/vehicles/fordmustang69',prefix+'textures/parts/wheelmedium',prefix+'textures/parts/wheelsmall',prefix+'textures/parts/wheellarge')) and path.endswith('.png'):
                files[path[len(prefix):]]=atlas(Path(path).stem)
    for key,data in files.items():save(output/key,data)
    return {prefix+k:v for k,v in files.items()}

if __name__=='__main__':
    source=next((Path(sys.argv[1])/'mods').glob('*MTS Official Pack*.jar'))
    files=build(source,Path('build/geometry'))
    dest=Path('runtime/fleet.jar')
    dest.parent.mkdir(exist_ok=True)
    if dest.exists():
        backup=dest.with_name(dest.name+'.bak-'+str(date.today()))
        if not backup.exists():shutil.copy2(dest,backup)
    with zipfile.ZipFile(source) as src,zipfile.ZipFile(dest,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=5) as z:
        assert set(files)<=set(src.namelist())
        for key in src.namelist():z.writestr(key,files[key] if key in files else src.read(key))
    with zipfile.ZipFile(dest) as z:assert z.testzip() is None
    print(len(files),'replaced files')
