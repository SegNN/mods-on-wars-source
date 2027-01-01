"""Build original pixel materials for Sever from procedural patterns. No external textures."""
from pathlib import Path
import math,random
import numpy as np
from PIL import Image,ImageDraw,ImageFont
out=Path(__file__).parent/'src/main/resources/assets/fielddynamics/textures/entity'
out.mkdir(parents=True,exist_ok=True)
rng=np.random.default_rng(814);r=random.Random(274)
S=256
sheet=Image.new("RGBA",(S*4,S*4))
def save(i): sheet.paste(im,((i%4)*S,(i//4)*S))
def fill(col,stress=1):
 global im,d
 shade=np.zeros((S,S))
 for scale,amp in [(1,5),(3,3),(7,3),(16,4),(32,4)]:
  g=rng.normal(size=(S//scale+1,S//scale+1))
  shade+=g.repeat(scale,0).repeat(scale,1)[:S,:S]*amp*stress
 shade+=np.linspace(10,-18,S)[:,None]
 a=shade[:,:,None]+np.array(col)
 im=Image.fromarray(np.uint8(a.clip(0,255)));d=ImageDraw.Draw(im)
def weather(n=340):
 for _ in range(n):
  x=r.randrange(S);y=r.randrange(S)
  c=im.getpixel((x,y))
  d.line((x,y,x+r.randint(0,5),y),tuple(max(0,min(255,v+r.randint(-26,23))) for v in c))
 for _ in range(45):
  x=r.randrange(S);y=r.choice([r.randrange(7),r.randrange(240,256)])
  d.line((x,y,x+r.randrange(2,11),y),(149,146,111))
def panel(x,y,X,Y):
 d.rectangle((x,y,X,Y),outline='#212620',width=4)
 d.line((x+3,Y-3,x+3,y+3,X-4,y+3),fill='#acaa83',width=2)
 d.line((x+4,Y-5,X-4,Y-5,X-4,y+4),fill='#34392c',width=3)
 for i in [x+11,X-11]:
  for j in [y+10,Y-10]:
   d.ellipse((i-3,j-3,i+3,j+4),fill='#343b30')
   d.rectangle((i-2,j-2,i+1,j+1),fill='#adb09b')
def txt(x,y,s,size,color='#e0ddbd'):
 d.text((x,y),s,font=ImageFont.truetype('consolab.ttf',size),fill=color,anchor='mm')
fill((218,218,218))
weather(190);save(0)
fill((98,103,75));panel(1,1,254,254)
for j in range(6):
 y=24+15*j;d.rectangle((26,y,133,y+7),fill='#2b3026');d.line((26,y,133,y),fill='#959978',width=2)
d.rectangle((28,177,128,222),fill='#404537')
txt(77,191,'SVR  //  07',13);txt(77,209,'EX  2140',12,'#b3b99e')
d.rounded_rectangle((183,84,219,168),8,fill='#262b21')
d.rectangle((192,92,211,148),fill='#83866e')
weather();save(1)
fill((96,102,77));panel(0,0,255,255)
d.line((0,43,251,43),fill='#333d33',width=4)
for y in [59,195]:d.rectangle((0,y,16,y+27),fill='#343b33')
txt(124,130,'07',102);txt(124,191,'С Е В Е Р',19)
weather(850);save(2)
fill((51,55,49))
for i in range(0,256,14):
 d.rectangle((0,i,255,i+5),fill='#171b1d')
 d.line((0,i+6,255,i+6),fill='#797d70',width=2)
for i in [15,73,182,239]:d.rectangle((i,0,i+6,255),fill='#40453f')
txt(128,123,'SEVER',34)
save(3)
fill((31,35,34),.6)
for x,y,a in [(53,88,45),(153,88,45),(217,53,22),(217,111,22),(103,161,22),(157,161,22),(51,161,22)]:
 for rad,c in [(a,'#090d0d'),(a-2,'#acada0'),(a-5,'#182127')]:d.ellipse((x-rad,y-rad,x+rad,y+rad),fill=c)
 for i in range(21):
  t=math.pi*(.75+1.5*i/20)
  p=lambda k:(x+math.cos(t)*k,y+math.sin(t)*k)
  d.line([p(a-6),p(a-(13 if i%4==0 else 9))],fill='#fa8866' if i>17 else '#edeccf',width=2)
 t=r.uniform(2.6,5.9);d.line([(x,y),p(a-8)],fill='#ffa452',width=3)
 d.ellipse((x-3,y-3,x+3,y+3),fill='#d2cdad')
for i,c in enumerate(['#a8e694','#dba644','#325c4a','#d7bd77','#d05d44','#262f2c','#a8e694','#dba644']):
 d.rectangle((11+i*30,202,30+i*30,218),fill=c)
txt(126,235,' 07    •    С Е В Е Р    •    МК II ',12)
save(4)
fill((72,75,68))
for i in range(-256,512,22):
 d.line((i,0,i+256,256),fill='#2a2e2c',width=4)
 d.line((i,0,i-256,256),fill='#86877a',width=2)
save(5)
fill((31,33,34),.52)
for i in range(0,256,18):
 d.line((i,0,i,255),fill='#454644',width=4)
for y in range(0,256,42):
 d.line((0,y,255,y),fill='#151919',width=5)
save(6)
fill((211,207,186))
for i in range(-256,512,96):d.polygon([(i,0),(i+49,0),(i+305,256),(i+256,256)],fill='#272d2a')
weather();save(7)
fill((103,113,80));panel(0,0,255,255)
for j in range(12):
 y=20+j*18;d.rectangle((24,y,231,y+11),fill='#242c25')
 d.line((24,y,231,y),fill='#9ea787',width=3)
save(8)
fill((248,221,157))
for j in range(0,256,13):
 d.line((0,j,255,j),fill='#e8a047',width=4)
 d.line((j,0,j,255),fill='#fff9df',width=5)
save(9)
fill((42,50,45))
d.rectangle((4,5,251,250),outline='#ced7bf',width=6)
txt(126,125,'EX 07',74);save(10)
fill((40,52,54))
d.rectangle((9,9,246,246),fill='#102426')
for x in range(20,240,20):
 d.line((x,15,x,239),fill='#1d4242');d.line((15,x,239,x),fill='#1d4242')
txt(125,40,'СЕВЕР   07',26,'#aed6b8')
for i in range(9):d.rectangle((37+20*i,80,49+20*i,98),fill='#80dcac' if i<6 else '#396151')
for i in range(6):d.rectangle((37,137+i*13,37+r.randint(41,178),141+i*13),fill='#78b3a5')
save(11)
for idx in range(12,16):
 fill((217,217,208))
 for j in range(4):
  for i in range(12):
   x=r.randrange(-35,256);y=r.randrange(256)
   c=r.choice([(182,184,169),(193,195,182),(238,234,216)])
   for k in range(8):
    a=x+r.randint(-4,4)*6;b=y+r.randint(-2,2)*6
    d.rectangle((a,b,a+12,b+6),fill=c)
 for j in [6,249]:
  d.line((0,j,255,j),fill='#8b8b83',width=2)
  for i in range(8,256,23):d.ellipse((i,j-2,i+4,j+2),fill='#515354')
 weather(290);save(idx)
sheet.save(out/'sever.png')

# Neutral, soft-edged translucent billboards for the plume. The GPU applies the colour.
yy,xx=np.mgrid[-1:1:128j,-1:1:128j]
rr=xx*xx+yy*yy
def sprite(name,opacity,value):
 a=np.empty((128,128,4),dtype=np.uint8)
 for c in range(3):a[:,:,c]=np.clip(value,0,255)
 a[:,:,3]=np.uint8(255*np.clip(opacity,0,1))
 Image.fromarray(a).save(out/(name+'.png'))
v=np.zeros_like(xx)
for scale,amount in [(3,.32),(5,.21),(9,.13),(17,.075),(48,.04)]:
 m=rng.normal(size=(scale,scale))
 v+=amount*np.array(Image.fromarray(m.astype(np.float32)).resize((128,128),Image.Resampling.BICUBIC))
sprite("sever_haze",np.maximum(0,1-rr)**1.85*(.94+v),214-yy*31+v*45)
sprite("sever_glow",np.exp(-rr*5.7)*(1-np.minimum(1,rr)),255)
