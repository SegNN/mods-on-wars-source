#version 150
uniform sampler2D depthMap;
uniform sampler3D field;
uniform mat4 invView;
uniform vec3 origin;
uniform vec2 viewport;
uniform float age, scale, seed, floorY;
uniform int soil, layers;
out vec4 fragColor;

float n(vec3 p) { return texture(field, p / 64.0).r; }
float fbm(vec3 p) {
    return n(p)*.52+n(p.yzx*2.07)*.27+n(p.zxy*4.29)*.14+n(p*8.9)*.07;
}
vec3 fire(float t) {
    vec3 coal=mix(vec3(.051,.037,.033),vec3(.69,.103,.015),smoothstep(.0,.32,t));
    vec3 flame=mix(coal,vec3(1.45,.49,.038),smoothstep(.26,.65,t));
    return mix(flame,vec3(1.6,1.42,.84),smoothstep(.61,1.,t));
}
void main() {
    vec2 uv=gl_FragCoord.xy/viewport;
    float depth=texture(depthMap,uv).r;
    vec4 farPoint=invView*vec4(uv*2.-1.,depth*2.-1.,1.);
    vec3 world=farPoint.xyz/farPoint.w;
    float endRay=length(world)/scale;
    vec3 rd=normalize(world);
    vec3 eye=-origin/scale;
    float t=age;
    float wave=1.-exp(-t*5.8);
    float blast=1.-exp(-t*10.);
    float lift=1.6*wave+1.48*log(1.+t*1.25)+.49*t;
    vec3 wind=vec3(.41,.0,.13)*t;
    float radius=.28+2.65*blast+1.34*(1.-exp(-.15*t));
    float light=exp(-max(0.,t-.038)*14.)*(.46+.54*smoothstep(0.,.037,t));
    vec3 center=wind+vec3(0,lift,0);
    float nearD=dot(center-eye,rd);
    float bound=radius*(1.68+.12*sqrt(t));
    float vis=length(eye+nearD*rd-center);
    vec3 color=vec3(0.);
    float trans=1.;
    if (t<.62) {
        float mid=dot(-eye,rd);
        float b=length(eye+mid*rd);
        float glow=exp(-.36*b)*light*step(.0,mid)*smoothstep(mid-3.,mid,endRay);
        float dist=length(world/scale+eye);
        float local=pow(max(0.,1.-dist/16.),2.)*light;
        color+=vec3(1.,.68,.29)*(local*1.18+glow*.91);
        float ring=exp(-abs(b-t*39.)*6.)*(1.-smoothstep(.08,.32,t))*step(0.,mid)*step(mid,endRay);
        color+=vec3(.97,.84,.71)*ring*.11;
    }
    // Dust is a separate low torus sampled along the real view ray.
    if (soil>=0 && t<5.4) {
        vec3 tint=soil==1?vec3(.86,.7,.46):soil==2?vec3(.94,.965,.985):
            soil==3?vec3(.64,.81,.89):soil==4?vec3(.47,.37,.27):vec3(.49,.457,.412);
        float plane=floorY/scale+.32+.26*sqrt(t);
        float delta=max(.02,abs(rd.y));
        float crossing=(plane-eye.y)/(rd.y>=0.?delta:-delta);
        float spread=1.+1.2*sqrt(t);
        float r=.25+8.5*(1.-exp(-3.39*t));
        float d0=max(0.,max(crossing-spread/delta,dot(-eye,rd)-12.));
        float d1=min(endRay,min(crossing+spread/delta,dot(-eye,rd)+12.));
        if(d1>d0){
            float dust=0.;
            for(int i=0;i<10;i++){
                vec3 p=eye+rd*mix(d0,d1,(float(i)+.5)*.1);
                float y=abs(p.y-plane);
                float radial=length(p.xz);
                float noise=fbm((p-vec3(.37*t,.5*t,.2*t))*1.6+seed);
                dust+=smoothstep(.01,.47,noise-.15)*exp(-2.*y*y/spread)
                     *smoothstep(0.,.9,r-radial+noise*1.7)
                     *(.22+.78*exp(-abs(radial-r*.78)/1.7));
            }
            float opacity=(1.-exp(-dust*.145*(d1-d0)))*wave*(1.-smoothstep(.45,5.4,t));
            color+=opacity*(tint+vec3(1.,.48,.13)*light);
            trans*=1.-opacity;
        }
    }
    if (vis<bound) {
        float halfLen=sqrt(max(0.,bound*bound-vis*vis));
        float start=max(0.,nearD-halfLen),stop=min(endRay,nearD+halfLen);
        float dz=max(0.,(stop-start)/float(layers));
        float drift=sin(seed+t*.51);
        vec3 sun=normalize(vec3(.46,.79,-.26));
        float jitter=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
        float hot=1.-smoothstep(.15,1.27,t);
        for(int i=0;i<44;i++) {
            if(i>=layers || dz<.001 || trans<.018)break;
            vec3 p=eye+rd*(start+dz*(float(i)+jitter));
            vec3 u=(p-center)/radius;
            u.x+=.125*sin(2.6*u.y+t*.7+seed)+.06*drift;
            u.z+=.13*cos(3.2*u.y+t*.56);
            u.y/=1.+.09*sqrt(t);
            float cap=length(u);
            float column=length(vec3(u.x*1.92,(u.y+.62)*.83,u.z*1.92))+.29;
            float form=min(cap,column);
            if(form>1.55)continue;
            vec3 q=u*3.1+vec3(seed,-.69*t,.15*t);
            vec3 swirl=vec3(n(q.yzx),n(q.zxy+13.),n(q+19.))-.5;
            float f=fbm(q+swirl*1.34);
            float mass=1.-form+(f-.5)*1.46;
            if(mass<=0.)continue;
            float d=1.-exp(-dz*min(1.,mass*3.6)*(1.-smoothstep(3.,22.3,t))*1.92);
            float shade=clamp(.24+.52*dot(u,sun)+(f-.47)*1.45,.03,1.);
            vec3 soot=mix(vec3(.038,.041,.045),vec3(.38,.366,.35),shade);
            soot=mix(soot,vec3(.6,.59,.56)*(.76+.33*shade),smoothstep(1.8,20.,t)*.83);
            float heat=hot*(1.44-cap*1.08+(.49-f)*2.3+swirl.y*.42);
            vec3 firelight=mix(soot,fire(heat),smoothstep(.0,.18,heat));
            if(soil==3)firelight=mix(vec3(.27,.39,.5),vec3(.89,.94,.98),shade);
            color+=trans*d*firelight;
            trans*=1.-d;
        }
    }
    fragColor=vec4(color,1.-trans);
}
