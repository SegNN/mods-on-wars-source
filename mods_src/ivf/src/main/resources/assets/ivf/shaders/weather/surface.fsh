#version 330 core
uniform sampler2D Scene, Roof, Atlas;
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
// An elliptical cap with a smooth contact angle, a trailing meniscus and
// a thinning wake. Filter subpixel beads before computing their optical slope.
float bead(vec2 coord,vec2 flow,float water,float stretch,float footprint) {
    vec2 id=floor(coord);
    float h=hash(id),phase=h*6.2831853;
    vec2 p=fract(coord)-.5-(vec2(h,hash(id+7.13))-.5)*.49;
    float vibration=.006+.011*Motion.y+.009*Motion.z;
    p+=vibration*sin(vec2(7.5,10.4)*Motion.x+vec2(phase,2.1*phase));
    float size=.062+.152*pow(hash(id+13.8),1.42);
    vec2 t=vec2(dot(p,vec2(flow.y,-flow.x)),dot(p,flow));
    t.x+=.016*sin(11.0*t.y+phase+Motion.x*2.7)*stretch;
    float lengthening=1.0+.42*stretch+.051*sin(Motion.x*4.8+phase);
    vec2 q=t/vec2(size/sqrt(lengthening),size*lengthening);
    float aa=min(.56,.35*footprint/size);
    float r=length(q)*(1.0-.08*clamp(q.y,-1.0,1.0));
    float cap=(1.0-smoothstep(.05,1.17+aa,r))*(.97-.14*sat(r));
    float lag=max(0.0,-t.y);
    float width=size*mix(.52,.12,smoothstep(.0,.32,lag))+.32*footprint;
    float trail=exp(-t.x*t.x/(width*width))*exp(-lag*7.0)
        *smoothstep(.0,.055,-t.y)*(1.0-smoothstep(.22,.37,lag));
    float window=1.0-smoothstep(.405,.50,max(abs(fract(coord).x-.5),abs(fract(coord).y-.5)));
    return window*mix(.55,1.0,size/.18)*(cap+.42*trail*stretch)
        *smoothstep(0.0,.38,water-.77*h)*(1.0-smoothstep(.21,.62,footprint));
}
void main() {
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
    float stretch=smoothstep(.0,.08,speed)*.48+.52*smoothstep(.08,1.4,speed);
    vec3 tangent=Drift-N*dot(Drift,N);
    vec3 moved=localPos-tangent;
    vec2 adv=abs(N.y)>.62?moved.xz:(abs(N.x)>.70?moved.zy:moved.xy);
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
    float ridge=0.0;
    if(Mode==3 && Climate.y>0.0) {
        vec2 arm=(uv-vec2(.5,-.06))*vec2(1.46,1.0);
        float angle=atan(arm.x,arm.y);
        float phase=acos(clamp(-angle/1.26,-1.0,1.0))/6.2831853;
        float age=min(fract(Climate.y-phase),fract(Climate.y+phase));
        float blade=-1.26*cos(6.2831853*Climate.y);
        float sweep=smoothstep(.08,.18,length(arm))*(1.0-smoothstep(.89,1.0,length(arm)));
        float mask=sweep*(1.0-smoothstep(1.17,1.31,abs(angle)));
        ridge=sweep*exp(-155.0*(blade-angle)*(blade-angle));
        float smear=mix(.11,.82,smoothstep(0.0,.93,age));
        wet*=mix(1.0,smear,mask);
        snow*=1.0-mask*.93;
    }
    float water=pow(sat(wet),.415);
    float drops=bead(adv*17.0,along,water,stretch,pix*17.0)
              +.65*bead(plane*32.0+5.9,along,water,.05,pix*32.0)
              +.56*bead(mix(plane,adv,.54)*13.0+3.1,along,water*water,stretch,pix*13.0);
    float streams=smoothstep(.48,.92,noise(adv*24.0+wave*.38))*wet*wet;
    float lens=1.0-exp(-1.68*(drops+streams*.17+ridge*film.x*.45));
    vec2 slope=vec2(dFdx(lens),dFdy(lens));
    // Normalise the cap gradient for the projected size. Keep the two lobes
    // separate so a bright sky still gives the bead a dark, refracting side.
    slope*=clamp(.004/max(pix,.0001),.85,4.0);
    float rim=smoothstep(.022,.24,length(slope))*smoothstep(.012,.19,lens);
    vec2 dir=slope/max(length(slope),.0001);
    float key=dot(dir,vec2(-.52,.854));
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
    result*=1.0-shade*(.73+.27*daylight);
    vec3 soft=halo*(.071*wet+.13*lens+scatter*.66)+cabin*(.24+scatter+.41*lens);
    soft+=vec3(.73,.85,1.0)*(glint*(.27+.36*daylight)+.13*shine*wet+.067*lens+.049*rim+edge*ice*.042*grain);
    result+=(vec3(1)-result)*(vec3(1)-exp(-soft));
    color=vec4(mix(result,powder,slush*.80),1);
}
