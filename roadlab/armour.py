"""Parametric FT, using the active pack's joint names and local coordinates."""
from coachwork import Mesh, add, sub, mul, blend, dot, cross, unit, X,Y,Z,chunk,steps
from math import sin,cos,pi,sqrt,atan2,hypot
import json,re,zlib,struct,random
from pathlib import Path

S=1.16
SX=1.22
ORIGIN=(0,0,0)
def scaled(p):return (SX*p[0],S*p[1],S*p[2])
def finish(m):
    for g,faces in m.groups.items():
        m.groups[g]=[(a,[scaled(p) for p in vs],n,t,s) for a,vs,n,t,s in faces]
    return m.bake()

def enamel(name):
    key=name.split('_')[-1]
    coat={'olive':'93955a','gray':'828d8a','tan':'c1a06c','blue':'698ea4','burnt':'484340'}.get(key,'878654')
    palette=[coat,'1d2020','c7bfa2','27373b','4a514f','aa4731','d49748','eee4c6','815c43',coat,'926847','373535','656861','aca38a','89887a','946c4c']
    out=bytearray()
    rng=random.Random(49114)
    for y in range(512):
        out.append(0)
        t=1-y/511.
        for mat,color in enumerate(palette):
            c=[int(color[i:i+2],16) for i in (0,2,4)]
            f=.54+.62*t
            if mat in (0,9):f=.60+.6*t+(.13 if mat==9 else 0)
            if mat in (2,4,12,13,14):f=.48+.73*t+.24*(max(0,1-abs(t-.74)*6))**2
            if key=='burnt':f*=.53
            for x in range(32):
                dr=rng.randrange(-6,7)
                if mat in (0,9):
                    dr+=int(4*sin(.024*y+x*.35)+4*sin(.078*y-x*.28))
                    if y>259:dr-=int((y-259)*(.06+.027*sin(x)))
                out.extend(max(0,min(255,int(channel*f+dr))) for channel in c)
                out.append(136 if mat==15 else 255)
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',512,512,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(out,8))+chunk(b'IEND',b'')

class Armour(Mesh):
    def tex(self,m,p,t):
        x,y,z=p
        u=.5+.414*sin(1.47*z+1.93*x-.35*y)
        if m in (0,9):
            t=.074+.825*t+.055*sin(z*2.7+x*3.1)
        return ((m+u)/16,max(.018,min(.98,t)))
    def stud(self,g,p,d,r=.016,c=13):
        self.lathe(g,c,p,d,[(r,0),(r*.8,r*.52),(0,r*.83)],6)
    def row(self,g,a,b,d,count,r=.015,c=13):
        for t in steps(0,1,count-1):self.stud(g,blend(a,b,t),d,r,c)
    def pipe(self,g,c,p,q,r,n=10):
        self.tube(g,c,[p,q],r,n)
    def plate(self,g,c,x0,x1,yz):
        for x,s in [(x0,-1),(x1,1)]:
            v=[(x,*p) for p in yz]
            for a,b in zip(v[1:],v[2:]):self.face(g,c,[v[0],a,b],(s,0,0))
        mid=tuple(sum(v[i] for v in yz)/len(yz) for i in range(2))
        for a,b in zip(yz,yz[1:]+yz[:1]):
            self.face(g,c,[(x0,*a),(x1,*a),(x1,*b),(x0,*b)],(0,a[0]-mid[0],a[1]-mid[1]))
    def hoop(self,g,c,p,d,r,thick,width,n=24):
        self.lathe(g,c,p,d,[(r-thick,-width/2),(r,-width/2),(r,width/2),(r-thick,width/2),(r-thick,-width/2)],n)
    def grip(self,g,p,axis,normal,width):
        a,b=[add(p,mul(axis,s*width/2)) for s in [-1,1]]
        self.tube(g,4,[a,add(a,mul(normal,.041)),add(b,mul(normal,.041)),b],.012,8)
    def panel(self,g,c,x,w,a,b,h):
        angle=-atan2(b[0]-a[0],b[1]-a[1])
        self.box(g,c,(x,(a[0]+b[0])/2,(a[1]+b[1])/2),(w,h,hypot(b[0]-a[0],b[1]-a[1])),angle)

def chassis(defn):
    m=Armour()
    g='body'
    # Lower tub, sloped transmission cover and ring under the rotating assembly.
    m.plate(g,0,-.556,.556,[(-.028,-1.37),(-.028,2.50),(.40,2.976),(.566,2.812),(.61,-1.60),(.226,-1.665)])
    m.plate(g,0,-.60,.60,[(.45,-1.623),(.49,1.869),(1.258,1.712),(1.353,.56),(1.355,-.675),(.958,-1.721)])
    m.plate(g,0,-.543,.543,[(1.267,.133),(1.241,1.731),(1.353,1.688),(1.405,.356),(1.399,-.614),(1.321,-.64)])
    for c,r,y,h in [(4,.652,1.347,.06),(0,.64,1.362,.045),(13,.612,1.384,.024)]:
        m.lathe(g,c,(0,y,1.107),Y,[(0,0),(r,0),(r,h),(0,h)],48)
    for s in (-1,1):
        m.box(g,4,(s*.237,.663,-1.676),(.408,.482,.065),-.114)
        for j in range(7):
            m.box(g,0,(s*.237,.491+j*.058,-1.706-j*.006),(.394,.037,.067),-.33)
        m.row(g,(s*.505,.412,-1.69),(s*.505,.903,-1.749),(0,0,-1),6,.017)
        m.hoop(g,12,(s*.333,.28,-1.647),X,.099,.029,.056,16)
        m.row(g,(s*.48,.139,2.641),(s*.48,.427,2.975),Z,5,.018)
        m.panel(g,9,s*.467,.078,(.107,2.622),(.436,2.981),.038)
    m.box(g,4,(0,.495,2.895),(1.112,.077,.165))
    m.box(g,0,(0,.514,2.883),(1.154,.071,.177))
    m.row(g,(-.49,.524,2.974),(.49,.524,2.974),Z,9,.019)
    m.box(g,1,(0,.961,1.756),(.79,.526,.026))
    m.box(g,1,(0,.675,2.218),(.84,.05,1.10),.41)
    # Independent driver's hatch, visor and access doors.
    k='$center_door'
    m.panel(k,9,0,.733,(.893,1.954),(1.298,1.736),.060)
    m.box(k,4,(0,1.12,1.869),(.49,.132,.096),-.44)
    m.box(k,1,(0,1.125,1.919),(.426,.061,.022),-.44)
    m.box(k,0,(0,1.197,1.908),(.557,.032,.141),-.17)
    m.grip(k,(0,.97,1.963),X,Z,.189)
    m.row(k,(-.322,1.252,1.802),(.322,1.252,1.802),Z,7,.013)
    m.pipe(k,12,(-.375,1.308,1.75),(.375,1.308,1.75),.032)
    for s,side in [(-1,'right'),(1,'left')]:
        d=(s,0,0)
        door='$'+side+'_door'
        m.panel(door,0,.241*s,.477,(.91,1.914),(.558,2.829),.052)
        for j in [0,1]:
            x=(.056+.354*j)*s
            m.row(door,(x,.912,2.006),(x,.615,2.776),(0,.93,.36),7,.014)
        m.grip(door,(.09*s,.766,2.37),unit((0,-.37,1)),(0,1,.36),.19)
        for z,y in [(2.09,.874),(2.681,.64)]:
            m.pipe(door,4,(.46*s,y-.035,z+.087),(.46*s,y+.035,z-.087),.026)
        m.plate(g,0,.47*s,.558*s,[(.5,1.637),(.52,2.859),(.952,1.897),(1.283,1.706)])
        m.plate(g,0,.362*s,.5*s,[(.84,1.65),(.829,1.943),(1.29,1.728)])
        for y in [.644,1.223]:
            m.row(g,(s*.601,y,-.55),(s*.601,y,1.69),d,16,.016)
        for z in [-1.522,-.596,.381,1.62]:
            top=.966 if z<-1 else 1.27
            m.box(g,9,(s*.607,(.65+top)/2,z),(.026,top-.65,.072))
            m.row(g,(s*.622,.704,z),(s*.622,top-.035,z),d,5,.014)
        m.panel(g,9,.6*s,.03,(1.004,-1.693),(1.386,-.618),.067)
        m.row(g,(s*.62,1.004,-1.693),(s*.62,1.386,-.618),d,9,.015)
        # Engine louvers and split top covers.
        hood='$'+side+'_hood'
        m.panel(hood,0,.339*s,.48,(.994,-1.701),(1.411,-.65),.058)
        for i in range(9):
            y=1.11+i*.031;z=-1.52+i*.079
            m.box(hood,1,(s*.333,y,z),(.316,.046,.048),-.38)
            m.box(hood,9,(s*.333,y+.013,z-.011),(.336,.044,.052),-.18)
        m.grip(hood,(s*.36,1.396,-.728),X,Y,.18)
        m.box(g,4,(s*.452,.802,-1.663),(.061,.48,.082),-.18)
        # Trench tail, braces and tow points.
        for a,b in [((.717,-1.509),(-.017,-2.085)),((.204,-1.459),(-.017,-2.085)),
                    ((-.017,-2.085),(.402,-2.748)),((.402,-2.748),(.948,-1.61))]:
            m.panel(g,0,s*.457,.085,a,b,.073)
            m.stud(g,(s*.502,*a),d,.034)
        m.hoop(g,12,(s*.39,.381,2.935),X,.082,.022,.042,16)
    m.panel('$center_hood',9,0,.196,(1.042,-1.651),(1.455,-.669),.054)
    m.box(g,0,(0,1.39,-.646),(1.147,.074,.105))
    m.panel(g,0,0,.953,(-.017,-2.085),(.402,-2.748),.026)
    m.pipe(g,4,(-.527,.413,-2.738),(.527,.413,-2.738),.036)
    # Silencer, heat rings and strapped tool chest.
    g='exhaustpipe'
    m.lathe(g,8,(-.707,.977,-1.30),Z,[(0,0),(.081,0),(.098,.034),(.098,.968),(.081,1),(0,1)],24)
    for z in [-1.24,-1.07,-.52,-.361]:
        m.hoop(g,4,(-.707,.977,z),Z,.105,.014,.032)
    m.tube(g,11,[(-.707,.977,-.32),(-.707,.977,-.206),(-.524,.977,-.177)],.043)
    m.tube(g,4,[(-.707,.977,-1.30),(-.707,.977,-1.486),(-.719,.902,-1.54)],.046)
    for z in [-1.09,-.516]:m.box(g,4,(-.645,.977,z),(.115,.19,.04))
    g='body'
    m.box(g,8,(.723,.977,-.809),(.244,.281,1.086))
    for j in range(3):m.box(g,10,(.846,.88+.093*j,-.809),(.022,.081,1.08))
    for z in [-1.196,-.42]:
        m.box(g,4,(.73,.982,z),(.268,.314,.048))
        m.box(g,13,(.87,.99,z),(.022,.066,.059))
    for s in (-1,1):
        m.box(g,7,(.616*s,1.002,.08),(.014,.286,.282))
        m.box(g,5,(.63*s,1.002,.08),(.015,.194,.194))
        m.box(g,7,(.642*s,1.002,.08),(.01,.114,.114))
    running_gear(m,defn)
    return finish(m)

def running_gear(m,d):
    joints={o['objectName']:o['animations'][0]['centerPoint'] for o in d['rendering']['animatedObjects'] if re.fullmatch(r'\$[LR]_roller_\d\d',o['objectName'])}
    assert len(joints)==34
    for g,(_,y,z) in joints.items():
        s=1 if g[1]=='L' else -1
        i=int(g[-2:])
        p=(s*.850915,y,z)
        axis=(s,0,0)
        if i not in (9,16):
            r=.124 if i<9 else .085
            m.lathe(g,4,p,axis,[(0,-.071),(r*.89,-.071),(r,-.06),(r,.06),(r*.92,.072),(0,.072)],16)
            m.lathe(g,9,p,axis,[(r*.88,.072),(r*.67,.079),(r*.36,.079),(r*.32,.094),(0,.094)],12)
            continue
        r=.52734 if i==16 else .3125
        m.hoop(g,4,p,axis,r,.041,.154,48)
        m.hoop(g,9,p,axis,r-.031,.021,.172,48)
        m.lathe(g,12,p,axis,[(0,-.11),(.123,-.11),(.123,.11),(.086,.126),(0,.126)],24)
        if i==16:
            # Segmented timber idler, rim and bolted radial reinforcing bars.
            for j in range(-5,6):
                a=j*.078
                w=sqrt((r-.048)**2-(abs(a)+.039)**2)
                m.box(g,10 if j%2 else 8,(s*.851,y+a,z),(.095,.076,w*2))
        for k in range(10):
            a=2*pi*k/10
            v=(0,-sin(a),cos(a))
            u=add(p,(.068*s,0,0))
            m.box(g,0,add(u,mul(v,r*.55)),(.036,.054,r*.79),a)
            m.stud(g,add(add(u,mul(v,r-.056)),(.018*s,0,0)),axis,.017)
            m.stud(g,add(p,(s*.113,.099*sin(a),.099*cos(a))),axis,.013)
        if i==9:
            for a in steps(0,2*pi,16)[:-1]:
                m.box(g,12,add(p,(0,-.292*sin(a),.292*cos(a))),(.19,.035,.035),a)
    for s,k in [(1,'l'),(-1,'r')]:
        g='suspension_'+k
        # Cast suspension frames with open lower edge. Brakes and return beam.
        m.panel(g,4,.85*s,.102,(.268,-.586),(.621,2.127),.083)
        m.panel(g,0,.92*s,.064,(.251,-.582),(.609,2.128),.061)
        m.row(g,(s*.958,.255,-.55),(s*.958,.608,2.11),(s,0,0),15,.016)
        m.plate(g,0,.949*s,1.005*s,[(-.20,-.498),(-.227,2.02),(.06,2.75),(.242,2.631),(.108,-.922),(-.082,-.854)])
        m.box(g,9,(1.012*s,.145,.842),(.056,.05,3.54),-.037)
        for z in [-.405,.22,.85,1.472,2.094]:
            m.pipe(g,4,(s*.61,.013,z),(s*1.014,.013,z),.066)
            m.stud(g,(s*1.014,.013,z),(s,0,0),.043)
            for i in range(4):m.box(g,12 if i%2 else 4,(s*.937,.166+i*.018,z),(.107,.015,.574-.085*i))
            m.box(g,14,(s*.937,.206,z),(.121,.083,.05))
        m.row(g,(s*1.009,-.15,-.469),(s*1.009,-.15,2.051),(s,0,0),16,.013)
        m.panel(g,9,.858*s,.11,(.191,2.061),(.662,2.176),.073)
        p=(s*.986,.213,1.946)
        m.pipe(g,4,p,add(p,(0,.377,0)),.033)
        for y in (.22,.567):
            m.lathe(g,9,(s*.986,y,1.946),Y,[(0,0),(.09,0),(.09,.035),(0,.035)],16)
        m.tube(g,14,[add(p,(.064*cos(a),.024+a*.31/(pi*16),.064*sin(a))) for a in steps(0,pi*16,80)],.015,6)
        for z,y in [(-.855,.065),(2.583,.255)]:
            m.lathe(g,9,(.928*s,y,z),(s,0,0),[(.125,0),(.125,.086),(.084,.102),(.071,.14),(0,.14)],24)
            m.stud(g,(1.069*s,y,z),(s,0,0),.04,4)
        # Mud layer driven by the original terrain-sensitive animation.
        m.panel('#translucent_mudAcc_sus_'+k,15,s*1.013,.009,(-.17,-.41),(-.189,2.012),.049)

def tread():
    m=Armour()
    k='track'
    m.box(k,11,ORIGIN,(.318,.038,.128))
    m.box(k,12,(0,.023,.013),(.325,.014,.026))
    m.box(k,14,(0,-.021,.013),(.32,.011,.021))
    for s in (-1,1):
        m.box(k,4,(.123*s,0,-.05),(.047,.046,.039))
        m.lathe(k,13,(s*.154,0,-.046),(s,0,0),[(.018,0),(.018,.014),(0,.014)],6)
    m.box('#translucent_mudAcc_main',15,(0,.023,-.026),(.327,.005,.041))
    return finish(m)

def turret():
    m=Armour()
    g='turret'
    m.lathe(g,4,ORIGIN,Y,[(0,-.226),(.611,-.226),(.625,-.182),(.625,-.136),(.602,-.128)],48)
    m.lathe(g,9,ORIGIN,Y,[(.623,-.172),(.635,-.162),(.635,-.125),(.626,-.114)],48)
    # Riveted conical Girod-style silhouette. Leave opening between rear door pivots.
    a0=2.916
    a1=2*pi+2.123
    def p(t,r,h):return (sin(t)*r,h,cos(t)*r)
    for k in range(40):
        a,b=[a0+(a1-a0)*j/40 for j in (k,k+1)]
        m.face(g,0,[p(a,.626,-.141),p(b,.626,-.141),p(b,.507,.349),p(a,.507,.349)],p(a,1,0),None,True)
        if k%2==0:
            for r,h in [(.616,-.088),(.524,.298)]:m.stud(g,p(a,r,h),p(a,1,.18),.017)
    m.lathe(g,0,ORIGIN,Y,[(.51,.342),(.491,.391),(.45,.414),(0,.414)],48)
    m.lathe(g,4,ORIGIN,Y,[(.272,.41),(.272,.513),(.227,.526)],36)
    for a in steps(0,2*pi,12)[:-1]:m.pipe(g,0,p(a,.26,.409),p(a,.26,.513),.026,10)
    m.lathe(g,9,ORIGIN,Y,[(.241,.474),(.305,.508),(.306,.532),(.282,.574),(.229,.609),(.149,.637),(0,.649)],48)
    m.hoop(g,0,(0,.441,0),Y,.286,.034,.033,32)
    for s in (-1,1):
        m.box(g,0,(s*.521,.125,.095),(.118,.308,.21),.09)
        m.box(g,1,(s*.583,.142,.094),(.019,.059,.14))
        m.box(g,9,(s*.586,.193,.09),(.052,.026,.188))
        m.grip(g,(.426*s,.405,-.03),Z,Y,.182)
    for k,start in [('$turretleftdoor',2.123),('$turretrightdoor',2.52)]:
        end=start+.397
        for a,b in zip(steps(start,end,4),steps(start,end,4)[1:]):
            m.face(k,9,[p(a,.636,-.137),p(b,.636,-.137),p(b,.519,.349),p(a,.519,.349)],p(a,1,0),None,True)
            m.stud(k,p(a,.627,-.086),p(a,1,.22))
        for a in (start,end):m.pipe(k,4,p(a,.637,-.135),p(a,.519,.349),.014)
        m.grip(k,p(start+.19,.586,.12),Y,p(start+.19,1,0),.121)
    for a in (2.12,2.92):m.pipe(g,12,p(a,.649,-.11),p(a,.545,.299),.03)
    m.box(g,4,(-.042,.05,.569),(.473,.399,.126))
    for s in [-1,1]:
        m.box(g,9,(-.044+s*.216,.054,.613),(.061,.443,.113),.11)
        m.row(g,(-.044+s*.216,-.116,.685),(-.044+s*.216,.201,.643),Z,4,.015)
    k='$recoilpiston'
    m.lathe(k,0,(-.067,.05,.611),Z,[(0,0),(.175,0),(.161,.059),(.118,.082),(0,.083)],28)
    m.lathe(k,12,(-.067,-.062,.61),Z,[(.057,0),(.057,.238),(.045,.252),(0,.252)],20)
    m.lathe('$barrel',4,(-.067,.051,.618),Z,[(.082,0),(.082,.131),(.065,.15),(.057,.29),(.068,.297),(.068,.355),(.044,.358)],32)
    m.lathe('$barrel',1,(-.067,.051,.618),Z,[(.044,.358),(.042,.22),(0,.215)],24)
    for k,r,h,c in [('&mflash',.168,.41,6),('&mflash_inner',.091,.52,7)]:
        m.lathe(k,c,(-.067,.051,.977),Z,[(.031,0),(r,.126),(.002,h)],8)
    return finish(m)

def resize(d):
    if isinstance(d,dict):
        for k,v in d.items():
            if k in ('pos','centerPoint','center','dismountPos') and isinstance(v,list) and len(v)==3:
                d[k]=[round(x,7) for x in scaled(v)]
            elif k in ('width','height','extraCollisionBoxOffset','spacing') and isinstance(v,(int,float)):
                d[k]=round(v*S,7)
            else:resize(v)
    elif isinstance(d,list):
        for child in d:resize(child)

def build(src,prefix):
    out={}
    for name in ('vehicles/ft17','parts/gunft17turret','parts/ft17track'):
        key='jsondefs/'+name+'.json'
        cfg=json.loads(re.sub(r',\s*([}\]])',r'\1',re.sub(r'//[^\n]*','',src.read(prefix+key).decode('utf-8-sig'))))
        out['objmodels/'+name+'.obj']=chassis(cfg) if name=='vehicles/ft17' else turret() if name.endswith('turret') else tread()
        resize(cfg)
        out[key]=json.dumps(cfg,ensure_ascii=False,indent=2).encode()
        for file in src.namelist():
            if file.startswith(prefix+'textures/'+name) and file.endswith('.png'):
                out[file[len(prefix):]]=enamel(Path(file).stem)
    return out
