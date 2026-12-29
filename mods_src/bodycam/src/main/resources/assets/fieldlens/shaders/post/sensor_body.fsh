#version 150
uniform sampler2D InSampler;
uniform sampler2D GlowSampler;
layout(std140) uniform BodyPhoto {vec4 PhotoLinear;vec4 PhotoScale;};
// Exact composition of sRGB decode, a uniform linear gain, and sRGB encode.
// Only the narrow crossover between the two transfer branches needs a per-pixel power.
float gainChannel(float value,float gain,float scale) {
    value=max(value,0.0);
    if(value<=.04045) {
        float y=value*gain;
        return y<=.040449936 ? y : 1.055*pow(y/12.92,1.0/2.4)-.055;
    }
    float y=(value+.055)*scale-.055;
    return y>.04045 ? y : pow((value+.055)/1.055,2.4)*gain*12.92;
}
vec3 photoGain(vec3 c,vec3 gain,vec3 scale) {
    c=max(c,vec3(0));
    bvec3 lower=lessThanEqual(c,vec3(.04045));
    vec3 result=mix((c+.055)*scale-.055,c*gain,lower);
    // Keep the expensive piecewise crossover out of the common vector path.
    if(any(notEqual(lower,lessThanEqual(result,vec3(.040449936)))))
        return vec3(gainChannel(c.r,gain.r,scale.r),gainChannel(c.g,gain.g,scale.g),gainChannel(c.b,gain.b,scale.b));
    return result;
}
layout(std140) uniform LensConfig {
    vec4 Optics; vec4 Sensor; vec4 Artifact; vec4 Viewport; vec4 Shutter; vec4 Solar;
};
in vec2 texCoord;
out vec4 fragColor;
float hash(vec2 p) {
    vec3 q=fract(vec3(p.xyx)*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z);
}
float luminance(vec3 c) { return dot(c,vec3(.2126,.7152,.0722)); }
vec3 decode(vec3 c){c=max(c,vec3(0));return mix(pow((c+.055)/1.055,vec3(2.4)),c/12.92,lessThanEqual(c,vec3(.04045)));}
vec3 encode(vec3 c){c=max(c,vec3(0));return mix(1.055*pow(c,vec3(1.0/2.4))-.055,c*12.92,lessThanEqual(c,vec3(.0031308)));}
// One to three narrow recording faults; coverage stays local even at maximum intensity.
float artifactMask(vec2 uv,float time,float seed,float kind) {
    float result=0.0;
    int count=1+int(mod(floor(seed+kind),3.0));
    for(int i=0;i<3;i++) {
        if(i>=count)break;
        float n=float(i);
        float center=fract(seed*.173+n*.317+time*(.006+.002*mod(kind,3.0)));
        float width=.002+.005*hash(vec2(seed,n+9.0));
        float line=1.0-smoothstep(width,width+.002,abs(uv.y-center));
        if(mod(kind+n,2.0)>.5) {
            float start=.04+.30*hash(vec2(seed,n+21.0));
            float end=min(.97,start+.30+.35*hash(vec2(seed,n+32.0)));
            line*=smoothstep(start,start+.025,uv.x)*(1.0-smoothstep(end-.025,end,uv.x));
        }
        result=max(result,line);
    }
    return result;
}
void main() {
    vec2 uv=texCoord, p=(uv-.5)*2.0;
    float aspect=Viewport.x/max(Viewport.y,1.0), r2=dot(p,p)*.5;
    vec2 pixel=1.0/max(Viewport.xy,vec2(1));
    float t=Optics.x, event=Artifact.y, kind=Artifact.x, seed=Artifact.z;
    float fire=Sensor.w<.5 ? Shutter.y : 0.0;
    if(fire>.001) {
        // Subtle rising heat at the lower frame; bounded well below one percent of the view.
        float lower=1.0-smoothstep(.02,.52,uv.y);
        float shimmer=sin(uv.y*37.0-t*7.0+sin(uv.x*21.0+t*2.0));
        uv.x=clamp(uv.x+shimmer*lower*fire*.00065/aspect,pixel.x*.5,1.0-pixel.x*.5);
    }
    float band=1.0-smoothstep(.009,.035,abs(uv.y-fract(seed*.173)));
    vec3 color=texture(InSampler,uv).rgb;
    if(Sensor.w<.5 && kind>.5 && event>.0001) {
        float mask=artifactMask(uv,t,seed,kind);
        // Retain at least 76% of the scene; no opaque replacement, even at maximum settings.
        float opacity=min(.24,event*.18)*mask;
        if(opacity>.00001) {
            float frameFault=floor(t*24.0);
            float fine=hash(floor(uv*Viewport.xy)+vec2(frameFault*7.0,seed))-.5;
            float carrier=sin(uv.x*Viewport.x*.38+uv.y*73.0+seed+t*3.0);
            vec3 fault=color;
            if(kind<1.5)fault+=fine*.14;
            else if(kind<2.5)fault+=vec3(carrier*.06);
            else if(kind<3.5) {
                vec2 shift=vec2(.0018/aspect,0);
                fault.r=texture(InSampler,clamp(uv+shift,pixel*.5,1.0-pixel*.5)).r;
                fault.b=texture(InSampler,clamp(uv-shift,pixel*.5,1.0-pixel*.5)).b;
            } else if(kind<4.5)fault*=.82;
            else if(kind<5.5)fault+=fine*.10+carrier*.025;
            else if(kind<6.5)fault*=1.12;
            else if(kind<7.5)fault*=vec3(1.12,.98,.90);
            else if(kind<8.5) {
                vec3 neighbour=texture(InSampler,clamp(uv+vec2(.002/aspect,0),pixel*.5,1.0-pixel*.5)).rgb;
                fault+=neighbour-luminance(neighbour)-(color-luminance(color));
            } else if(kind<9.5)fault=mix(color,vec3(luminance(color)),.65);
            else if(kind<10.5)fault+=vec3(fine*.13,carrier*.025,0);
            else if(kind<11.5)fault*=vec3(.93,1.10,.98);
            else if(kind<12.5)fault+=fine*.08*(.5+.5*sin(uv.x*93.0+seed));
            else if(kind<13.5)fault+=fine*.28;
            else if(kind<14.5)fault=fault*.72+fine*.12;
            else if(kind<15.5)fault=mix(color,vec3(luminance(color)),.45)+carrier*.055;
            else if(kind<16.5)fault+=vec3(sin(uv.x*29.0+seed),sin(uv.x*23.0+seed+2.0),sin(uv.x*31.0+seed+4.0))*.10;
            else if(kind<17.5)fault=texture(InSampler,clamp(uv+vec2(.004/aspect,0),pixel*.5,1.0-pixel*.5)).rgb;
            else if(kind<18.5) {
                vec2 spread=vec2(.003/aspect,.003);
                fault=(texture(InSampler,clamp(uv+spread,pixel*.5,1.0-pixel*.5)).rgb
                    +texture(InSampler,clamp(uv-spread,pixel*.5,1.0-pixel*.5)).rgb)*.5;
            } else if(kind<19.5)fault=mix(color,vec3(luminance(color)),.70)*.72+fine*.07;
            else {
                vec2 shift=vec2(.003/aspect,0);
                fault.r=texture(InSampler,clamp(uv+shift,pixel*.5,1.0-pixel*.5)).r;
                fault.b=texture(InSampler,clamp(uv-shift,pixel*.5,1.0-pixel*.5)).b;
                fault=fault*.88+fine*.18;
            }
            color=mix(color,clamp(fault,0.0,1.0),opacity);
        }
    }
    // Preserve the legacy HeadCam faults independently of the BodyCam style.
    if(Sensor.w>.5) {
        if(kind>6.5 && kind<7.5) {
            float direction=fract(seed*.618)>.5 ? 1.0 : -1.0;
            color*=1.0+vec3(.095,-.035,-.085)*direction*event;
        }
        if(kind>8.5 && kind<9.5)color=mix(color,vec3(luminance(color)),event*.18);
        if(kind>9.5 && kind<10.5) {
            float ribbon=1.0-smoothstep(.006,.020,abs(uv.y-fract(seed*.31+t*.11)));
            color*=1.0-ribbon*event*.075;color.r+=ribbon*event*.025;
        }
        if(kind>10.5 && kind<11.5)color*=1.0+event*vec3(.055,-.015,-.035);
        if(kind>11.5 && kind<12.5) {
            float noisePatch=step(.965,hash(floor(uv*vec2(36.0*aspect,36.0))+seed));
            color+=noisePatch*event*.035*(hash(floor(uv*Viewport.xy)+seed)-.5);
        }
    }
    if(Sensor.w<.5 && Shutter.x>.5) {
        vec3 local=pow(max(color,vec3(0)),vec3(2.2));
        vec3 surrounding=pow(max(texture(GlowSampler,uv).rgb,vec3(0)),vec3(2.2));
        float bright=smoothstep(.25,.85,luminance(surrounding));
        color=pow(local+max(surrounding-local,vec3(0))*.035*bright,vec3(1.0/2.2));
    }
    if (Sensor.z > .5) {
        if(Sensor.w < .5) {
            color=photoGain(color,vec3(PhotoLinear.y,1,PhotoLinear.z),vec3(PhotoScale.y,1,PhotoScale.z));
            float shadows=1.0-smoothstep(.06,.38,luminance(color));
            color=mix(color,vec3(luminance(color)),Shutter.w*shadows*.12);
        }
        float luma = luminance(color);
        float sat = mix(.92, 1.045, Sensor.w);
        color = mix(vec3(luma), color, sat);
        color = (color - .5) * mix(1.045, 1.025, Sensor.w) + .5;
        color *= mix(vec3(.99, 1.005, 1.018), vec3(1.01, 1.005, .995), Sensor.w);
        // Gentle highlight shoulder, preserving the vanilla day/night relationship.
        if(Sensor.w<.5) color -= max(color - .72, 0.0) * smoothstep(vec3(.72),vec3(.92),color) * .045;
        else color -= max(color - .78, 0.0) * .055;
    }
    // Lens shading is independent of the color grade and geometric distortion.
    // A gentle shadow toe gives recorded footage depth without hiding dark passages.
    float shadowToe = 1.0 - .065 * Viewport.z * (1.0 - smoothstep(.025, .42, luminance(color)));
    color = Sensor.w<.5 ? photoGain(color,vec3(PhotoLinear.x),vec3(PhotoScale.x))*shadowToe : color*shadowToe*Sensor.y;
    if(Solar.z>.001 && Sensor.w<.5) {
        vec2 delta=(uv-Solar.xy)*vec2(aspect,1);
        float radius=clamp(Solar.w,.007,.09);
        vec2 q=delta/radius;
        float d2=dot(q,q);
        vec3 source=texture(InSampler,clamp(Solar.xy,pixel*.5,1-pixel*.5)).rgb;
        float visible=Solar.z*smoothstep(.65,.96,luminance(source));
        // Broad veiling glare, soft sensor streaks and faint off-axis lens reflections.
        // Their geometry follows the light source, without changing the disc or shader-pack sky.
        float halo=.090*exp(-d2*.22)+.010*exp(-d2*.017);
        float streak=exp(-abs(q.y)*14.0)/(1.0+q.x*q.x*.13)*.030;
        streak+=exp(-abs(q.x)*22.0)/(1.0+q.y*q.y*.25)*.009;
        vec2 axis=(Solar.xy-.5)*vec2(aspect,1);
        vec2 ghost=(uv-.5)*vec2(aspect,1)+axis*.58;
        float reflection=exp(-dot(ghost,ghost)/(radius*radius*3.5))*.008;
        vec3 tint=vec3(1.0,.95,.85)*(halo+streak)+vec3(.42,.64,.50)*reflection;
        color=encode(decode(color)+tint*visible);
    }
    float frame = floor(t * 30.0);
    float noise = hash(floor(uv * Viewport.xy) + vec2(frame * 17.0, frame * 31.0)) - .5;
    color += noise * Optics.w * mix(1.3, .45, smoothstep(.05, .8, luminance(color)));
    if(Sensor.w < .5) {
        float shadowNoise=Shutter.w*(1.0-smoothstep(.035,.30,luminance(color)));
        if(shadowNoise>0.0 && Optics.w>0.0) {
            vec3 chromaNoise=vec3(hash(floor(uv*Viewport.xy)+frame*13.0),hash(floor(uv*Viewport.xy)+frame*19.0),hash(floor(uv*Viewport.xy)+frame*23.0))-.5;
            color+=(noise*.65+chromaNoise*.40)*Optics.w*shadowNoise;
        }
    }
    if (Sensor.w>.5 && kind > 3.5 && kind < 4.5) color *= 1.0 - event * band * .045;
    if (Sensor.w>.5 && kind > 4.5 && kind < 5.5) {
        float row = step(.993, hash(vec2(floor(uv.y * Viewport.y), seed)));
        color += row * event * .028;
    }
    if (Sensor.w>.5 && kind > 5.5 && kind < 6.5) color *= 1.0 - event * .022;
    if(fire>.001) {
        float lower=1.0-smoothstep(0.0,.55,texCoord.y);
        float flicker=.8+.12*sin(t*7.3)+.08*sin(t*11.7);
        color=encode(decode(color)+vec3(.034,.010,.001)*fire*lower*flicker);
    }
    // Small rounded sensor corners, evaluated in height units so widescreen stays correct.
    float radius = clamp(Artifact.w,0.0,.475);
    vec2 halfSize = vec2(aspect, 1.0) * .5;
    vec2 q = abs((uv - .5) * vec2(aspect, 1.0)) - halfSize + radius;
    float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float feather=max(pixel.y*2.0,min(.035,radius*.35));
    float cornerWeight=smoothstep(0.0,feather,min(q.x,q.y));
    float cornerMask=1.0-cornerWeight*smoothstep(-feather,feather,sdf);
    if(Sensor.w>.5 || Optics.z<0.0)cornerMask=1.0-smoothstep(-pixel.y*1.5,pixel.y*.5,sdf);
    vec3 windowMask=vec3(cornerMask);
    // Move the entire gradient in from beyond the corners as the housing closes.
    float reach=clamp(Optics.z/.96,0.0,1.0);
    reach*=1.25-.25*reach;
    vec2 aperture=p*p;
    float apertureRadius=sqrt(mix(2.0*r2,dot(aperture,aperture),.40));
    float housing=smoothstep(mix(1.42,.45,reach),mix(1.65,.99,reach),apertureRadius);
    // A negative housing setting carries the HeadCam profile's lighter shading.
    if(Optics.z<0.0)housing=smoothstep(.55,.99,apertureRadius)*min(1.0,-Optics.z/.48);
    fragColor = vec4(clamp(color, 0.0, 1.0) * windowMask * (1.0-housing), 1.0);
}
