"""Sever cab. Interior coordinates are local to the same cab as the steering wheel."""
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFont

def build(tex, tiles, section, poly, box, face, roundbar, beam, pipe):
    size=2048
    atlas=Image.new("RGB",(size,size),(24,26,26))
    rng=np.random.default_rng(907)
    def plate(key,u,v,w,h,base,grain=3):
        nonlocal img,draw
        tiles[key]=(u,v,w,h)
        y,x=np.mgrid[:h,:w]
        edge=np.minimum.reduce((x,w-x,y,h-y))
        noise=rng.normal(0,grain,(h,w))+rng.normal(0,grain*.22,(h,1))
        shade=noise+12*(.5-y/h)-17*np.exp(-edge/11)
        img=Image.fromarray(np.uint8(np.clip(shade[:,:,None]+base,0,255)))
        draw=ImageDraw.Draw(img)
    img=draw=None
    def save():
        atlas.paste(img,tiles[name][:2])
    def label(x,y,t,k,c='#e1ddc6'):
        draw.text((x,y),t,font=ImageFont.truetype('arialbd.ttf',k),anchor='mm',fill=c)
    def stripe(a,b,c,d,ink,width=3):
        draw.line((a,b,c,d),ink,width)
    def disc(x,y,r,color):
        draw.ellipse((x-r,y-r,x+r,y+r),fill=color)
    def fastener(x,y):
        for r,c in [(14,'#141515'),(11,'#82827a'),(9,'#565852')]:disc(x,y,r,c)
        angle=rng.random()*math.pi
        a,b=math.cos(angle)*8,math.sin(angle)*8
        stripe(x-a,y-b,x+a,y+b,'#222322',4)
    def frame(w,h):
        for i,col in enumerate(['#151614','#727269','#323631']):
            draw.rounded_rectangle((7+i*3,7+i*3,w-7-i*3,h-7-i*3),17,outline=col,width=3)
        for x in (34,w-34):
            for y in (35,h-35):fastener(x,y)
        for _ in range(w//5):
            x=int(rng.integers(30,w-30))
            y=int(rng.choice((16,h-18))+rng.integers(-4,5))
            stripe(x,y,x+int(rng.integers(2,13)),y,'#727264',1)
    def contact(x,y,r):
        # Occlusion cast by a dial or a switch on the stamped face.
        data=np.asarray(img).copy()
        yy,xx=np.mgrid[:img.height,:img.width]
        distance=np.sqrt((yy-y-6)**2+(xx-x)**2)-r
        data[:]=data*(1-.64*np.exp(-np.maximum(0,distance)/14))[:,:,None]
        img.paste(Image.fromarray(data))
    def scale(cx,cy,r,n,angle=120):
        for i in range(n):
            t=math.radians(-angle+2*angle*i/(n-1))
            s,c=math.sin(t),math.cos(t)
            stripe(cx+r*s,cy-r*c,cx+(r+10)*s,cy-(r+10)*c,'#dfd7b6',4)
    def unit_plate(name_,start,width):
        plate(name_,start,512 if width==2048 else 1152,width,640,[66,71,65],4)
        frame(width,640)

    for i,(name,limit,unit) in enumerate([('km',120,'КМ/Ч'),('rpm',40,'×100  ОБ/МИН'),('fuel',4,'ДТ     /     295 Л')]):
        plate(name,512*i,0,512,512,[21,25,25])
        for r,c in [(251,'#070909'),(243,'#999c90'),(239,'#191a19'),(231,'#0e1111')]:disc(256,256,r,c)
        data=np.asarray(img).astype(float)
        y,x=np.mgrid[:512,:512]
        # A soft reflection in the upper half of convex instrument glass.
        data+=(18*np.exp(-((y-112+x*.12)/110)**2)+rng.normal(0,1.9,(512,512)))[:,:,None]
        img.paste(Image.fromarray(np.uint8(data.clip(0,255))))
        count=[60,40,20][i]
        for j in range(count+1):
            t=math.radians(-126+252*j/count)
            pt=lambda r:(256+math.sin(t)*r,256-math.cos(t)*r)
            major=j%5==0
            c='#ff8055' if (i==1 and j>32 or i==2 and j<4) else '#f7eed3'
            stripe(*pt(215),*pt(180 if major else 197),c,6 if major else 3)
            if major:
                val=str(round(j*limit/count)) if i!=2 else ['0','¼','½','¾','1'][j//5]
                label(*pt(149),val,37 if i!=0 else 31,c)
        label(256,316,unit,25 if i!=1 else 21)
        stripe(192,365,320,365,'#707264',3)
        label(256,394,['СП  •  07','ТА  •  04','ТОПЛИВО'][i],22,'#acb19d')
        save()
    # Directional highlights, grain and small scuffs on machined trim and moulded plastic.
    for i,(name,col) in enumerate([
        ('vinyl',(47,50,48)),('bead',(92,96,88)),('rim',(155,153,136)),('piano',(24,26,25)),
        ('recess',(12,15,16)),('ochre',(209,142,57)),('oxide',(163,57,38)),('paper',(225,220,192)),
        ('bright',(246,122,53)),('jade',(97,207,137)),('gold',(255,175,59)),('ruby',(242,66,34)),
        ('oliveDrab',(87,88,68)),('zinc',(120,123,111)),('stitch',(148,139,112)),('needle',(254,101,43))]):
        plate(name,1536+(i%4)*128,i//4*128,128,128,col,4 if i<5 else 2)
        save()
    name='rightPlate'
    unit_plate(name,0,2048)
    # Local X runs from right to left when seated in the vehicle.
    px=lambda x:round((1.57-x)*2048/1.04)
    py=lambda y:round((2.555-y)*640/.345)
    for x in [1.315,1.036]:
        stripe(px(x),38,px(x),602,'#232722',5)
        stripe(px(x)+5,38,px(x)+5,602,'#888879',2)
    contact(px(1.175),py(2.404),205)
    label(px(1.204),py(2.261),'ТОПЛИВО',34)
    for x,t in [(.94,'СИГНАЛ'),(.785,'СТОЯН.'),(.630,'СВЕТ')]:
        u,v=px(x),py(2.397)
        contact(u,v,96)
        label(u,py(2.501),t,41)
        if x==.63:scale(u,v,105,3,53)
        if x==.785:
            draw.arc((u-108,v-108,u+108,v+108),135,405,fill='#dc8b66',width=6)
    stripe(px(1.01),py(2.322),px(.56),py(2.322),'#20231f',4)
    stripe(px(1.01),py(2.322)+5,px(.56),py(2.322)+5,'#848579',2)
    for x,t in [(.94,'СЕТЬ'),(.785,'ТОРМОЗ'),(.63,'ФАРЫ')]:
        label(px(x),py(2.250),t,27,'#c7c7b1')
        contact(px(x),py(2.288),22)
    label(px(1.441),py(2.491),'ОБДУВ',30)
    save()
    name='switchPlate'
    unit_plate(name,0,1024)
    for x,t in [(.398,'ПУСК'),(.24,'РЕВЕРС'),(.082,'РЯД')]:
        u=int((.505-x)*1024/.53)
        label(u,100,t,43)
        contact(u,309,94)
        if x==.398:scale(u,309,117,6,56)
        label(u,530,'0   /   I' if x==.398 else 'D   /   R' if x==.24 else 'H   /   L',32)
    save()
    name='cluster'
    plate(name,1024,1152,1024,640,[53,56,52])
    frame(1024,640)
    for u in (265,759):contact(u,307,213)
    save()
    name='tag'
    plate(name,0,1792,640,256,[38,43,41])
    draw.rounded_rectangle((9,10,630,245),10,outline='#b7b29d',width=5)
    label(320,82,'С Е В Е Р   •   07',68)
    stripe(68,134,574,134,'#c7c5aa',4)
    label(317,188,'24 В    /    № 0716',47)
    fastener(35,128);fastener(605,128)
    save()
    name='hornFace'
    plate(name,640,1792,256,256,[42,46,43],4)
    draw.polygon([(49,108),(88,108),(148,68),(148,185),(88,148),(49,148)],fill='#efe3bf')
    for r in (45,71):draw.arc((115-r,128-r,115+r,128+r),-39,39,fill='#efe3bf',width=10)
    save()
    name='parkFace'
    plate(name,896,1792,256,256,[163,53,35])
    draw.ellipse((43,43,213,213),outline='#f4d6b7',width=9)
    label(128,126,'P',127)
    save()
    name='socket'
    plate(name,1152,1792,256,256,[32,34,32])
    label(128,125,'24В',80)
    save()
    atlas.save(tex/'sever_panel.png')
    (tex/'sever_panel.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n')

    # Cut-corner castings with a rolled edge. z is the face nearest the occupant.
    def slab(x,y,z,w,h,depth,mat='vinyl',r=.014):
        r=min(r,h*.37,w*.37)
        def loop(offset,dz):
            a,b=w/2-offset,h/2-offset
            return [(x+u,y+v,z+dz) for u,v in
                    [(-a+r,-b),(a-r,-b),(a,-b+r),(a,b-r),(a-r,b),(-a+r,b),(-a,b-r),(-a,-b+r)]]
        a,b,c=loop(.44*r,0),loop(0,.52*r),loop(0,depth)
        poly(a,mat,normal=np.array([0,0,-1]))
        for j in range(8):
            poly([a[j-1],a[j],b[j],b[j-1]],'bead' if mat=='vinyl' else mat)
            poly([b[j-1],b[j],c[j],c[j-1]],mat)
    def ring(x,y,z,profile,n=24):
        for i in range(n):
            def point(r,d,j):
                return (x+r*math.cos(j*math.tau/n),y+r*math.sin(j*math.tau/n),z+d)
            for (r,d,_),(s,e,mat) in zip(profile,profile[1:]):
                poly([point(r,d,i),point(s,e,i),point(s,e,i+1),point(r,d,i+1)],mat)
    def disk(x,y,z,r,mat,n=24):
        a=np.arange(n)*math.tau/n
        poly([(x+r*math.cos(t),y+r*math.sin(t),z) for t in a],mat,
             [(.5-.5*math.cos(t),.5-.5*math.sin(t)) for t in a],normal=np.array([0,0,-1]))
    def rivet3(x,y,z):
        roundbar((x,y,z),(x,y,z-.005),.007,'zinc',8)
        beam((x-.004,y-.003,z-.0055),(x+.004,y+.003,z-.0055),.001,.0017,'recess')
    def bezel(x,y,z,r):
        ring(x,y,z,[(r,.012,''),(r,-.002,'piano'),(.97*r,-.008,'bead'),(.93*r,-.011,'rim'),
              (.90*r,-.011,'zinc'),(.86*r,-.008,'piano'),(.83*r,-.003,'recess')],36)
    def louver(x,y,w,h):
        slab(x,y,2.788,w,h,.032,'piano')
        slab(x,y,2.786,w-.018,h-.018,.008,'recess')
        for i in range(7):
            yy=y+(i-3)*(h-.03)/7
            box(x,yy,2.783,w-.03,.009,.016,'vinyl')
            box(x,yy+.004,2.774,w-.034,.002,.003,'bead')
        box(x-.02,y,2.77,.028,.025,.014,'bead')
        for i in (-1,0,1):box(x-.02,y+i*.006,2.762,.021,.002,.002,'piano')
    def lens(x,y,z,r):
        roundbar((x,y,z+.004),(x,y,z-.007),r,'piano',12)
        roundbar((x,y,z-.007),(x,y,z-.01),r*.78,'bead',12)
        disk(x,y,z-.0105,r*.68,'recess',12)
    section('dashTrim')
    slab(.29,2.365,2.868,2.63,.442,.53,'vinyl',.045)
    slab(.29,2.178,2.825,2.62,.052,.26,'piano')
    # Stitched crash pad and lip over the instruments.
    slab(.29,2.578,2.742,2.63,.066,.57,'vinyl',.021)
    box(.29,2.567,2.741,2.57,.0025,.002,'stitch')
    for u,w in [(-.57,1.055),(.24,.551),(1.05,1.072)]:
        slab(u,2.382,2.817,w,.373,.172,'piano',.018)
        slab(u,2.382,2.807,w-.014,.359,.018,'bead')
    for x in (-.975,-.165):louver(x,2.404,.142,.209)
    louver(1.441,2.392,.196,.137)
    for x in (-.414,-.726):bezel(x,2.397,2.795,.142)
    bezel(1.175,2.404,2.795,.113)
    for x in (-.975,-.165):
        for i in (-1,0,1):lens(x+.037*i,2.263,2.80,.013)
    # Passenger grab handle with cast feet, recessed bolts and grip ribs.
    for x in (1.102,1.512):
        slab(x,2.252,2.791,.052,.078,.026,'vinyl')
        for y in (2.229,2.275):rivet3(x,y,2.791)
    pipe([(1.102,2.252,2.794),(1.102,2.252,2.728),(1.123,2.252,2.703),
          (1.491,2.252,2.703),(1.512,2.252,2.728),(1.512,2.252,2.794)],.011,'zinc',10)
    roundbar((1.158,2.252,2.703),(1.456,2.252,2.703),.017,'piano',16)
    for i in range(12):
        x=1.167+i*.025
        roundbar((x,2.252,2.703),(x+.004,2.252,2.703),.0176,'vinyl',10)
    # Lower fascia: glove compartment, latch, DC socket and manufacturer's plate.
    slab(1.128,2.034,2.864,.893,.203,.169,'vinyl',.024)
    slab(1.128,2.034,2.857,.843,.17,.016,'oliveDrab',.019)
    slab(1.128,2.079,2.85,.171,.065,.016,'piano')
    slab(1.128,2.091,2.836,.131,.022,.021,'bead',.006)
    for x in (.77,1.486):
        box(x,1.964,2.85,.07,.019,.018,'piano')
        roundbar((x-.035,1.964,2.838),(x+.035,1.964,2.838),.006,'zinc')
    slab(.309,2.039,2.859,.636,.177,.133,'vinyl')
    face(.399,2.04,2.857,.269,.108,'tag',-1)
    roundbar((.106,2.038,2.861),(.106,2.038,2.829),.054,'piano',20)
    disk(.106,2.038,2.828,.048,'socket')
    for x in (.63,.785,.94):
        lens(x,2.288,2.798,.015)
        ring(x,2.397,2.797,[(.053,.011,''),(.053,-.003,'piano'),(.049,-.008,'zinc'),(.044,-.008,'bead'),(.041,0,'piano')])
        roundbar((x,2.397,2.801),(x,2.397,2.791),.042,'recess',24)
    for x in (.398,.24,.082):
        roundbar((x,2.39,2.808),(x,2.39,2.79),.048,'piano',20)
        ring(x,2.39,2.8,[(.043,.004,''),(.043,-.012,'bead'),(.035,-.015,'rim'),(.028,-.008,'piano')],12)
    for x in (.24,.082):
        for s in (-1,1):
            xx=x+s*.054
            pipe([(xx,2.338,2.806),(xx,2.338,2.756),(xx,2.351,2.744),
                  (xx,2.429,2.744),(xx,2.442,2.756),(xx,2.442,2.806)],.005,'zinc',6)
    section('dashPrint')
    face(1.05,2.3825,2.805,1.04,.345,'rightPlate',-1)
    face(.24,2.3825,2.805,.53,.345,'switchPlate',-1)
    face(-.57,2.3825,2.805,.646,.345,'cluster',-1)
    for x,y,r,mat in [(-.414,2.397,.119,'km'),(-.726,2.397,.119,'rpm'),(1.175,2.404,.095,'fuel')]:
        disk(x,y,2.793,r,mat,40)
    section('dashNeedle')
    poly([(-.004,-.026,0),(.004,-.026,0),(.0011,.093,0),(-.0011,.093,0)],'needle',normal=np.array([0,0,-1]))
    roundbar((0,0,.001),(0,0,-.007),.012,'piano',14)
    disk(0,0,-.008,.006,'rim',12)
    section('dashKey')
    roundbar((0,0,0),(0,0,-.019),.025,'zinc',16)
    box(0,0,-.032,.023,.005,.028,'rim')
    slab(0,0,-.068,.068,.026,.031,'piano',.009)
    box(.019,0,-.069,.016,.005,.002,'paper')
    section('dashToggle')
    roundbar((0,0,0),(0,0,-.052),.009,'rim',12)
    roundbar((0,0,-.038),(0,0,-.074),.016,'piano',14)
    roundbar((0,0,-.061),(0,0,-.066),.0165,'paper',14)
    section('dashSelector')
    roundbar((0,0,0),(0,0,-.026),.039,'vinyl',24)
    for i in range(16):
        t=i*math.pi/8
        a,b=.038*math.sin(t),.038*math.cos(t)
        roundbar((a,b,-.003),(a,b,-.022),.0025,'piano',5)
    slab(0,0,-.043,.024,.072,.022,'piano',.006)
    box(0,.024,-.044,.006,.02,.002,'paper')
    section('dashPark')
    roundbar((0,0,0),(0,0,-.042),.012,'rim',12)
    roundbar((0,0,-.031),(0,0,-.053),.038,'oxide',24)
    disk(0,0,-.054,.037,'parkFace')
    section('dashHorn')
    roundbar((0,0,0),(0,0,-.017),.037,'ochre',24)
    disk(0,0,-.018,.034,'hornFace')
    for name,color in [('dashGreen','jade'),('dashAmber','gold'),('dashRed','ruby')]:
        section(name)
        disk(0,0,0,.0105,color,14)
