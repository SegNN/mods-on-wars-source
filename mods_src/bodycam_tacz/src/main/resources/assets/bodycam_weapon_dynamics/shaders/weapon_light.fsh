#version 150
uniform sampler2D Depth;
uniform mat4 InverseViewProjection;
uniform mat4 ViewProjection;
uniform vec3 LightPosition;
uniform vec3 LightForward;
uniform float Power;
uniform float ScopeZoom;
uniform float NearAdaptation;
uniform float Fringe;
uniform int FlashCount;
uniform vec4 FlashLights[4]; // camera-relative source position, pulse strength
in vec2 uv;
out vec4 fragColor;
vec3 position(vec2 p,float d){
    if(ScopeZoom>0.0){
        if(d>=.5)d=2.0*d-1.0;
        else if(d>=.499)d=1.0;
        else{d/=.499;p=.5+(p-.5)/ScopeZoom;}
    }
    vec4 v=InverseViewProjection*vec4(p*2.0-1.0,d*2.0-1.0,1);return v.xyz/v.w;}
float blocker(vec3 rayPoint,vec2 screen,float bias,float thickness){
    float d=texture(Depth,screen).r;
    if(d>=.999999)return 0.0;
    float gap=length(rayPoint)-length(position(screen,d));
    return smoothstep(bias,bias*2.0,gap)*(1.0-smoothstep(thickness,thickness*1.5,gap));
}
float visibility(vec3 start,vec3 world,float distance,int budget,float footprint){
    // March in SCREEN space with perspective-correct positions. Uniform world
    // steps miss small foreground blockers when a receiver is far away.
    vec4 a=ViewProjection*vec4(start,1),b=ViewProjection*vec4(world,1);
    if(b.w<=.06)return 1.0;
    if(a.w<.06){
        float t=clamp((.06-a.w)/max(b.w-a.w,.0001),0.0,1.0);
        start=mix(start,world,t);a=ViewProjection*vec4(start,1);
    }
    vec2 first=a.xy/a.w*.5+.5;
    if(ScopeZoom>0.0 && texture(Depth,uv).r<.499)first=.5+(first-.5)*ScopeZoom;
    float pixels=length((uv-first)*vec2(textureSize(Depth,0)));
    // Short contact rays need fewer fetches; long ones have a fixed upper bound.
    int steps=int(clamp(ceil(pixels/6.0),4.0,float(budget)));
    float bias=.025+distance*.0015;
    float thickness=.35+min(distance,16.0)*.015;
    float shadow=0.0;
    vec3 qa=start/a.w,qb=world/b.w;
    float ka=1.0/a.w,kb=1.0/b.w;
    for(int i=1;i<12;i++){
        if(i>=steps)break;
        float t=float(i)/float(steps);
        vec2 screen=mix(first,uv,t);
        if(any(lessThan(screen,vec2(0)))||any(greaterThan(screen,vec2(1))))continue;
        float d=texture(Depth,screen).r;if(d>=.999999)continue;
        vec3 rayPoint=mix(qa,qb,t)/mix(ka,kb,t);
        vec3 surface=position(screen,d);
        float gap=length(rayPoint)-length(surface);
        // A coarse step can land exactly on a block's front face. Probe two
        // screen pixels further only near that contact, rather than doubling
        // all ray steps (or letting the thin blocker disappear).
        if(gap>-bias && gap<bias*2.0){
            float next=min(t+min(.5/float(steps),2.0/max(pixels,1.0)),.98);
            vec2 p=mix(first,uv,next);float nd=texture(Depth,p).r;
            if(nd<.999999){
                vec3 q=mix(qa,qb,next)/mix(ka,kb,next);
                gap=max(gap,length(q)-length(position(p,nd)));
            }
        }
        // Finite thickness avoids extending an unrelated foreground surface
        // through the whole ray. Bias prevents the receiver shadowing itself.
        float hit=smoothstep(bias,bias*2.0,gap)*(1.0-smoothstep(thickness,thickness*1.5,gap));
        if(hit>.995){
            // Filter only a confirmed blocker, once per ray. The central weight
            // retains thin objects; two bounded side taps soften silhouettes.
            if(footprint>0.0){
                vec2 extent=vec2(textureSize(Depth,0));
                vec2 line=(uv-first)*extent;
                vec2 side=vec2(-line.y,line.x)*inversesqrt(max(dot(line,line),1e-6))/extent;
                float radius=clamp((1.0-t)*distance*.012/max(footprint,.002),.5,1.5);
                vec2 lo=clamp(screen-side*radius,.5/extent,1.0-.5/extent);
                vec2 hi=clamp(screen+side*radius,.5/extent,1.0-.5/extent);
                hit=.8*hit+.1*blocker(rayPoint,lo,bias,thickness)+.1*blocker(rayPoint,hi,bias,thickness);
            }
            shadow=max(shadow,hit);break;
        }
        shadow=max(shadow,hit);
    }
    return 1.0-.96*shadow;
}
void main(){
    float depth=texture(Depth,uv).r;
    if(depth>=.999999 || (Power<.001 && FlashCount==0)){fragColor=vec4(0,0,0,1.0-NearAdaptation);return;}
    vec3 world=position(uv,depth),delta=world-LightPosition;
    float distance=length(delta);
    vec3 ray=delta/max(distance,.001);
    float alignment=dot(ray,normalize(LightForward));
    float cone=smoothstep(.9063,.9781,alignment);
    vec3 dx=dFdx(world),dy=dFdy(world);
    vec3 gradient=cross(dx,dy);
    vec3 normal=gradient*inversesqrt(max(dot(gradient,gradient),1e-10));
    vec3 lighting=vec3(0);
    if(Power>=.001 && cone>=.001 && distance<=26.0){
        float diffuse=.18+.82*abs(dot(normal,-ray));
        float range=pow(max(0.0,1.0-distance/26.0),1.2);
        // A focused hotspot and a weaker smooth spill keep surface detail at
        // the edge instead of presenting one uniformly bright disk.
        float hotspot=smoothstep(.963,.997,alignment);
        float profile=cone*(.16+.84*hotspot);
        float energy=Power*profile*diffuse*range*(11.0/(1.0+.035*distance*distance));
        float edge=1.0-smoothstep(.9063,.96,alignment);
        lighting=mix(vec3(1,.985,.94),vec3(.90,.95,1),edge*Fringe)*energy;
    }
    for(int i=0;i<4;i++){
        if(i>=FlashCount)break;
        vec3 d=world-FlashLights[i].xyz;float r=length(d);if(r>=8.0)continue;
        float falloff=max(0.0,1.0-r*r/64.0);falloff*=falloff;
        float facing=.25+.75*abs(dot(normal,-d/max(r,.001)));
        float seen=visibility(FlashLights[i].xyz,world,r,6,0.0);
        lighting+=vec3(1.0,.64,.22)*(FlashLights[i].w*falloff*facing*8.0/(1.0+.8*r*r))*seen;
    }
    // GL_DST_COLOR / GL_ONE retains destination texture detail without reading
    // the color attachment or creating a second full-resolution scene copy.
    fragColor=vec4(lighting,1.0-NearAdaptation);
}
