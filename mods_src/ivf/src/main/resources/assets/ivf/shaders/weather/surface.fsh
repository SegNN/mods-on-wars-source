#version 330 core
uniform sampler2D Scene, Roof, Atlas, Trails;
uniform vec2 Span, Extent;
uniform vec4 Wipers; // blades, lane width, tip radius, half-angle
uniform vec3 Eye, Up, Sun, Drift, Flow, Cabin, Warm;
uniform vec4 Zones[16], Flare;
uniform int Heaters;
uniform vec4 Climate; // fog, sweep cycle, daylight, onboard power
uniform vec3 Motion; // seconds, engine vibration, airflow
uniform int Mode;
uniform float Radius;
in vec3 localPos,nrm,film,skyPos;
in vec2 uv;
out vec4 color;

float sat(float v){return clamp(v,0.0,1.0);}
float hash(vec2 p){
    vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
float noise(vec2 p){
    vec2 i=floor(p),a=fract(p);a=a*a*(3.0-2.0*a);
    return mix(mix(hash(i),hash(i+vec2(1,0)),a.x),
               mix(hash(i+vec2(0,1)),hash(i+vec2(1)),a.x),a.y);
}
float lum(vec3 c){return dot(c,vec3(.2126,.7152,.0722));}
float exposure(vec2 tc,float height) {
    float gap=(height-texture(Roof,tc).r)*(2.0*Radius);
    return 1.0-smoothstep(.024,.146,gap);
}
// Fine pinned water between mobile fronts. Break up the contact line.
float mist(vec2 coord,float water,float footprint) {
    vec2 id=floor(coord);
    float h=hash(id);
    vec2 p=fract(coord)-.5-(vec2(h,hash(id+7.13))-.5)*.49;
    p.x+=.018*sin(p.y*18.0+6.283*h+Motion.y*sin(Motion.x*11.0)*.35);
    float size=.046+.105*pow(hash(id+13.8),1.6);
    p.y*=.82+.14*sin(23.0*h);
    p.x*=1.0+.19*sin(15.0*p.y+37.0*h);
    return (1.0-smoothstep(.01,size+.23*footprint,length(p)))
          *smoothstep(.0,.32,water-.98*h)*(1.0-smoothstep(.08,.38,footprint));
}
// Paint/wing runoff: a moving front and an unbroken wake in flow coordinates.
float runoff(vec2 p,vec2 drift,vec2 dir,float speed,float pix) {
    vec2 crossDir=vec2(dir.y,-dir.x);
    float across=dot(p,crossDir)*14.0;
    float lane=floor(across);
    float seed=hash(vec2(lane,3.8));
    float path=dot(p,dir);
    float bend=.07*sin(path*43.0+seed*35.0)+.025*sin(path*108.0+lane);
    float offset=fract(across)-.5+(seed-.5)*.60+bend/(1.0+speed*2.0);
    float age=fract((dot(drift,dir)*(.65+seed)-path)*1.85+seed);
    float tail=1.0-smoothstep(.0,.26+.61*seed,age);
    float width=.022+.048*tail+.044*exp(-age*52.0)+pix*4.0;
    return exp(-offset*offset/(width*width))*tail*smoothstep(.0,.012,age)
        *smoothstep(.004,.09,speed)*(1.0-smoothstep(.004,.024,pix));
}
// Cubic B-spline reconstructed from four bilinear taps. This keeps the
// refracted slope continuous even a few centimetres from the pane.
float filmAt(vec2 tc) {
    vec2 p=tc*Extent-.5, cell=floor(p), f=fract(p), g=1.0-f;
    vec2 a=g*g*g/6.0, b=(4.0-6.0*f*f+3.0*f*f*f)/6.0;
    vec2 d=f*f*f/6.0, c=1.0-a-b-d;
    vec2 first=a+b, last=c+d, texel=1.0/vec2(textureSize(Trails,0));
    vec2 lo=max(cell-.5+b/first,vec2(.5))*texel;
    vec2 hi=min(cell+1.5+d/last,Extent-.5)*texel;
    float x0=mix(texture(Trails,lo).r,texture(Trails,vec2(hi.x,lo.y)).r,last.x);
    float x1=mix(texture(Trails,vec2(lo.x,hi.y)).r,texture(Trails,hi).r,last.x);
    vec2 edge=min(tc,1.0-tc)*Span;
    return mix(x0,x1,last.y)*smoothstep(.0,.009,min(edge.x,edge.y));
}
void main() {
    if(Mode==6) {
        vec3 n=normalize(nrm);
        float diffuse=.57+.43*sat(dot(n,Sun));
        float highlight=pow(sat(dot(normalize(Eye-localPos),reflect(-Sun,n))),18.0);
        vec3 metal=vec3(.93,.97,1.0)*uv.x;
        color=vec4(metal*(.53+Climate.z*(diffuse+highlight*.58)),1.0);
        return;
    }
    if(Mode==5) {
        vec2 delta=uv*2.0-1.0;
        float d=dot(delta,delta);
        float scatter=.74*exp(-19.0*d)+.26*exp(-4.3*d);
        color=vec4(Flare.rgb*scatter*(1.0-smoothstep(.64,1.0,d)),1.0);
        return;
    }
    if(Mode<2 && texture(Atlas,uv).a<.45)discard;
    if(Mode==0){color=vec4(0);return;}
    bool glass=Mode>=2;
    vec3 N=normalize(nrm);
    vec3 V=normalize(Eye-localPos);
    float up=dot(N,Up);
    vec3 roof=skyPos*.5+.5;
    vec2 dr=.85/vec2(textureSize(Roof,0));
    float exposed=.40*exposure(roof.xy,roof.z)
        +.15*(exposure(roof.xy+dr,roof.z)+exposure(roof.xy-dr,roof.z)
        +exposure(roof.xy+vec2(dr.x,-dr.y),roof.z)+exposure(roof.xy+vec2(-dr.x,dr.y),roof.z));
    float heat=0.0;
    for(int i=0;i<Heaters;i++) {
        vec3 delta=(localPos-Zones[i].xyz)/Zones[i].w;
        heat=max(heat,1.0-smoothstep(.02,1.8,dot(delta,delta)));
    }
    vec3 surface=mix(film,Warm,heat);
    float wet=surface.x, snow=surface.y, ice=surface.z;
    vec2 pixel=1.0/vec2(textureSize(Scene,0));
    vec2 screen=gl_FragCoord.xy*pixel;
    vec3 scene=texture(Scene,screen).rgb;
    float night=1.0-Climate.z;
    vec3 d=localPos-Cabin-vec3(0,-.39,.51);
    vec3 l=localPos-Cabin-vec3(0,.27,-.23);
    vec3 cabin=(vec3(.24,.25,.16)*exp(-dot(d,d)*3.1)+vec3(.54,.32,.153)*exp(-dot(l,l)*1.8))
               *Climate.w*(.115+.61*night);
    vec2 plane=abs(N.y)>.62?localPos.xz:(abs(N.x)>.70?localPos.zy:localPos.xy);
    vec3 localFlow=Flow-N*dot(Flow,N);
    vec2 along=abs(N.y)>.62?localFlow.xz:(abs(N.x)>.70?localFlow.zy:localFlow.xy);
    float speed=length(along);
    along=speed<.001?vec2(0,-1):along/speed;
    vec3 tangent=Drift-N*dot(Drift,N);
    vec2 travel=abs(N.y)>.62?tangent.xz:(abs(N.x)>.70?tangent.zy:tangent.xy);
    if(glass)plane=uv*Span;
    float pix=max(length(dFdx(plane)),length(dFdy(plane)));
    float coarse=noise(plane*6.4);
    float grain=mix(noise(plane*132.0),.5,smoothstep(.002,.012,pix));
    float rough=coarse*.56+noise(plane*25.0)*.32+grain*.12;
    float wave=noise(plane*26.0-Drift.xz*.34+vec2(0,Motion.x*.43));
    float flutter=(.015+.025*Motion.y+.034*Motion.z)*sin(Motion.x*10.0+plane.x*43.0+plane.y*25.0);
    vec3 ripple=normalize(N+vec3(wave-.5,flutter,rough-.5)*vec3(.09,.43,.09)*wet);
    float facing=sat(dot(reflect(-Sun,ripple),V));
    float shine=(.37*pow(facing,14.0)+.63*pow(facing,52.0))*sat(dot(Sun,ripple)*2.1)*Climate.z;
    float fresnel=.022+.978*pow(1.0-sat(abs(dot(V,ripple))),5.0);
    float daylight=clamp(.15+.50*Climate.z+.32*lum(scene),.15,.94);
    // Diffuse wrap and a short transmission lobe approximate light scattered
    // through shallow snow, with warmer light near the melting boundary.
    float wrap=sat((dot(Sun,N)+.58)/1.58);
    float through=pow(sat(dot(-Sun,V)),3.0)*(1.0-wrap);
    vec3 powder=mix(vec3(.74,.82,.95),vec3(.98,.967,.94),wrap*.87+through*.12)
               *daylight*(.90+.15*rough+.035*grain);
    float edge=1.0-smoothstep(.0,.215,min(min(uv.x,1.0-uv.x),min(uv.y,1.0-uv.y)));
    if(Mode==4)edge*=.25;
    float ridge=0.0, wiped=1.0;
    if(Mode==3 && Climate.y>0.0) {
        float lane=min(floor(uv.x*Wipers.x),Wipers.x-1.0);
        vec2 arm=uv*Span-vec2((lane+.5)*Wipers.y,-.009);
        float angle=atan(arm.x,arm.y);
        float phase=acos(clamp(-angle/Wipers.w,-1.0,1.0))/6.2831853;
        float age=min(fract(Climate.y-phase),fract(Climate.y+phase));
        float blade=-Wipers.w*cos(6.2831853*Climate.y);
        float radius=length(arm);
        float sweep=smoothstep(.155*Wipers.z-.006,.155*Wipers.z+.006,radius)
                  *(1.0-smoothstep(Wipers.z-.009,Wipers.z+.005,radius));
        float mask=sweep*(1.0-smoothstep(Wipers.w-.02,Wipers.w+.02,abs(angle)));
        float distanceToBlade=(angle-blade)*radius;
        ridge=sweep*exp(-6900.0*distanceToBlade*distanceToBlade);
        float smear=mix(.035,.87,smoothstep(.04,.98,age));
        wiped=mix(1.0,smear,mask);
        wet*=wiped;
        snow*=1.0-mask*.93;
    }
    float water=pow(sat(wet),.415);
    float streams;
    if(glass) {
        streams=Extent.x>0.0 ? filmAt(uv) : 0.0;
        streams*=wiped*smoothstep(.0,.38,water)*(1.0-smoothstep(.004,.019,pix));
    } else {
        streams=runoff(plane,travel,along,speed,pix)*water;
    }
    float drops=(.49*mist(plane*33.0,water,pix*33.0)
                +.27*mist(plane*64.0+5.9,water,pix*64.0))*wiped*(1.0-sat(streams*4.0));
    float lens=1.0-exp(-1.68*(drops+streams*1.35+ridge*film.x*.45));
    vec2 slope=vec2(dFdx(lens),dFdy(lens));
    // Normalise the cap gradient for the projected size. Keep the two lobes
    // separate so a bright sky still gives the bead a dark, refracting side.
    slope*=clamp(.004/max(pix,.0001),.85,4.0);
    float rim=smoothstep(.014,.205,length(slope))*smoothstep(.012,.19,lens);
    vec2 dir=slope/max(length(slope),.0001);
    float key=dot(dir,vec2(-.73,.683));
    float glint=rim*pow(sat(key),3.0);
    float shade=rim*(.15+.22*sat(-key));
    if(!glass) {
        if(dot(N,V)<-.02)discard;
        float cover=snow*(.55+max(up,0.0))-.135*rough;
        float coverage=smoothstep(-.018,.39,cover)*exposed*smoothstep(.0,.05,snow);
        float melt=4.0*coverage*(1.0-coverage);
        float pool=smoothstep(.78,.99,up)*smoothstep(.18,.76,wet-rough*.32);
        float liquid=wet*(.21+.46*pool+.22*streams+.18*lens)+melt*heat*.30;
        float glaze=sat(ice*exposed+liquid*mix(.14,1.0,exposed));
        vec3 base=scene*(1.0-.15*glaze-.45*shade*wet)+cabin*mix(1.0,.065,exposed);
        base+=vec3(.57,.74,.92)*glaze*(.055+fresnel*.29+shine*.31+.28*glint);
        base+=vec3(.22,.31,.40)*ice*(rough*.65+.16*grain)*exposed;
        base+=vec3(.86,.95,1)*melt*.065*smoothstep(.58,.87,grain);
        if(coverage+glaze+lum(cabin)<.003)discard;
        color=vec4(mix(base,powder,coverage*.95),.96);
        return;
    }
    float fog=Climate.x*(.085+.165*edge);
    float rime=ice*(.085+edge*.51)*smoothstep(.06,.8,rough);
    float slush=smoothstep(.0,.40,snow*(.30+.92*edge)+edge*ice*.17-rough*.14);
    if(lens+fog+rime+slush+lum(cabin)+wet*.04<.003)discard;
    vec3 ray=refract(vec3(0,0,-1),normalize(vec3(-slope*3.6,1.0)),1.0/1.333);
    vec2 bend=ray.xy*pixel*min(28.0,17.0/max(.65,length(Eye-localPos)));
    float scatter=sat(fog+rime+wet*.015);
    float blur=sat(lens*.69+scatter*1.52+.08*wet);
    vec2 center=clamp(screen+bend,pixel,1.0-pixel);
    vec3 behind=texture(Scene,center).rgb;
    vec3 halo=vec3(0),diffuse=vec3(0);
    // Small non-uniform sample disk. Limit energy to the remaining headroom.
    for(int i=0;i<8;i++) {
        float a=float(i)*2.39996323;
        vec2 disk=vec2(cos(a),sin(a))*sqrt((float(i)+.5)/8.0);
        vec3 nearTap=texture(Scene,center+pixel*disk*(.45+blur*2.35)).rgb;
        diffuse+=nearTap*.125;
        vec3 tap=texture(Scene,center+disk*pixel*(3.5+7.0*scatter+3.0*lens)).rgb;
        halo+=tap*smoothstep(.54,.98,max(tap.r,max(tap.g,tap.b)))*.125;
    }
    vec3 result=mix(mix(behind,diffuse,blur*.80),vec3(.69,.77,.84)*daylight,scatter);
    result*=1.0-shade*(.73+.27*daylight)-.075*streams;
    vec3 soft=halo*(.071*wet+.13*lens+scatter*.66)+cabin*(.24+scatter+.41*lens);
    soft+=vec3(.73,.85,1.0)*(glint*(.27+.36*daylight)+.13*shine*wet+.067*lens+.049*rim+edge*ice*.042*grain);
    result+=(vec3(1)-result)*(vec3(1)-exp(-soft));
    color=vec4(mix(result,powder,slush*.80),1);
}
