"""Generate original, unit-scale running gear. No QMP resources are copied."""
from armour import Armour, ORIGIN, enamel
from coachwork import X,Y,Z,steps,add,mul
from math import sin,cos,pi

def wheel(m,g,bolts,rubber):
    # Axle runs from -1 to 1. Both faces are finished to support mirrored packs.
    m.lathe(g,11 if rubber else 12,ORIGIN,X,[(.72,-.976),(.94,-.976),(1,-.876),(1,-.122),(.935,-.105),(.935,.105),(1,.122),(1,.876),(.94,.976),(.72,.976)],32)
    for s in (-1,1):
        d=(s,0,0)
        m.lathe(g,0,ORIGIN,d,[(0,.63),(.735,.63),(.735,.988),(.806,.99),(.843,.95),(.847,.92)],28)
        m.hoop(g,4,(s*.968,0,0),d,.83,.038,.058,28)
        m.lathe(g,9,ORIGIN,d,[(.765,.838),(.69,.876),(.625,.885),(.453,.704),(.337,.927),(.293,1.006),(0,1.006)],28)
        m.lathe(g,12,ORIGIN,d,[(.311,.966),(.299,1.014),(.238,1.025),(.211,1.091),(0,1.091)],20)
        m.hoop(g,14,(s*1.041,0,0),d,.239,.038,.034,20)
        for t in steps(0,2*pi,bolts)[:-1]:
            z,y=cos(t),sin(t)
            m.stud(g,(s*.971,y*.314,z*.314),d,.053,13)
            m.lathe(g,1,(s*.85,.543*y,.543*z),d,[(.078,0),(0,0)],8)
            m.stud(g,(s*.902,y*.687,z*.687),d,.032,4)
        if not rubber:
            for a in steps(0,2*pi,16)[:-1]:
                m.box(g,14,(s*.952,-sin(a)*.954,cos(a)*.954),(.091,.09,.078),a)

def link(m,g,kind):
    # Unit dimensions, material variation and a forged hinge.
    m.box(g,4,(0,0,0),(1,.051,.906))
    for s in (-1,1):
        m.box(g,12,(s*.301,0,.433),(.164,.068,.13))
        m.box(g,11,(s*.456,0,-.331),(.083,.068,.297))
        m.lathe(g,13,(s*.495,0,-.31),(s,0,0),[(.038,0),(.031,.033),(0,.033)],7)
        if kind in (0,3):
            m.box(g,11,(s*.205,.041,0),(.352,.04,.57))
            m.box(g,14,(s*.44,.027,.186),(.073,.017,.108))
        if kind==1:
            m.box(g,14,(s*.22,.032,-.283),(.4,.026,.13))
            m.box(g,12,(s*.235,.034,.23),(.383,.034,.112))
    m.box(g,12,(0,-.047,.031),(.064,.066,.328))
    if kind==2:
        for j in [-1,0,1]:m.box(g,14,(0,.032,j*.308),(.893,.027,.074))
    if kind==3:m.box(g,12,(0,.049,-.372),(.841,.04,.087))

def build():
    m=Armour()
    for i in range(4):link(m,'shoe'+str(i),i)
    wheel(m,'wheel6',6,True)
    wheel(m,'wheel8',8,True)
    wheel(m,'wheel10',10,True)
    wheel(m,'gear',10,False)
    return {'assets/mts/objmodels/road/gear.obj':m.bake(),
            'assets/mts/textures/road/gear.png':enamel('armor_olive')}
