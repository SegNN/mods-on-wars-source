#version 150
// Normal-driven composition adapted from SardineFish/Raindrop FX (MIT).
// Desktop optics and conserved liquid simulation remain local to Bodycam.
uniform sampler2D InSampler;
uniform sampler2D EnvironmentSampler;
layout(std140) uniform WetConfig {
    vec4 Wet; // count, framebuffer aspect, draining film, shader-pack frame
    vec4 WetView;
    vec4 Drops[96]; // UV center, radius in screen-height units, opacity
    vec4 Shapes[96]; // stretch, stable contour factor, tan(half vertical FOV), impact spread
    vec4 Trails[96]; // two historical positions, UV
    vec4 Bins[512]; // 16x8 tiles, 16 candidates each; -2 means overflow
    vec4 SurfaceWater[128]; // conserved 32x16 water thickness, including persistent runoff residue
};
layout(std140) uniform RunoffConfig {vec4 Moisture;vec4 Runoff[768];};
float traceCell(ivec2 cell){
 cell=clamp(cell,ivec2(0),ivec2(191,95));int index=cell.y*192+cell.x;
 int word=index/6;float bits=Runoff[word/4][word%4];
 return mod(floor(bits/exp2(float(index%6)*4.0)),16.0)/15.0;
}
float residue(vec2 uv){vec2 p=uv*vec2(192,96)-.5;ivec2 c=ivec2(floor(p));vec2 t=fract(p);t=t*t*(3.0-2.0*t);
 return mix(mix(traceCell(c),traceCell(c+ivec2(1,0)),t.x),mix(traceCell(c+ivec2(0,1)),traceCell(c+ivec2(1,1)),t.x),t.y);}
in vec2 texCoord;
out vec4 fragColor;
vec3 scene(vec2 uv,vec2 pixel){return texture(InSampler,clamp(uv,pixel*.5,1.0-pixel*.5)).rgb;}
vec3 decode(vec3 c){return mix(pow((c+.055)/1.055,vec3(2.4)),c/12.92,lessThanEqual(c,vec3(.04045)));}
vec3 encode(vec3 c){return mix(1.055*pow(c,vec3(1.0/2.4))-.055,c*12.92,lessThanEqual(c,vec3(.0031308)));}
vec3 linearScene(vec2 uv,vec2 pixel){return decode(max(scene(uv,pixel),vec3(0)));}
vec3 environmentLight(vec2 uv){return decode(max(texture(EnvironmentSampler,clamp(uv,vec2(.03125,.041667),vec2(.96875,.958333))).rgb,vec3(0)));}
vec3 softScene(vec2 uv,vec2 radius,vec2 pixel){
    // Five taps only where wet: a center and diagonal footprint, without a full-screen 9-tap blur.
    return linearScene(uv,pixel)*.40+(linearScene(uv+radius*.7071,pixel)+linearScene(uv-radius*.7071,pixel)
        +linearScene(uv+vec2(radius.x,-radius.y)*.7071,pixel)
        +linearScene(uv+vec2(-radius.x,radius.y)*.7071,pixel))*.15;
}
float filmHash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float filmNoise(vec2 p){
    vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);
    return mix(mix(filmHash(i),filmHash(i+vec2(1,0)),f.x),mix(filmHash(i+vec2(0,1)),filmHash(i+vec2(1,1)),f.x),f.y);
}
float cellWater(ivec2 cell) {
    cell=clamp(cell,ivec2(0),ivec2(31,15));int i=cell.y*32+cell.x;
    return SurfaceWater[i/4][i%4];
}
float surfaceWater(vec2 uv) {
    vec2 grid=uv*vec2(32,16)-.5;ivec2 cell=ivec2(floor(grid));vec2 f=fract(grid);
    f=f*f*f*(f*(f*6.0-15.0)+10.0);
    return mix(mix(cellWater(cell),cellWater(cell+ivec2(1,0)),f.x),
               mix(cellWater(cell+ivec2(0,1)),cellWater(cell+ivec2(1,1)),f.x),f.y);
}
// Continuous cap field shared by the silhouette and its optical normal.
// The receding contact line is pinned and irregular; the advancing front is rounder.
float beadEdge(vec2 p,float contour,float travel,float impact){
 float neck=smoothstep(-.10,.95,p.y)*travel;
 float width=1.0-neck*(.30+.055*contour);
 p.x+=contour*(.055+.045*travel)*(p.y*p.y-.20);
 p.x/=width;
 float r=length(p);vec2 n=p/max(r,.0001);
 float harmonic=n.x*(n.x*n.x-3.0*n.y*n.y);
 float uneven=(.050+.020*impact)*contour*harmonic
     +.028*(1.0+contour)*n.x*n.y+.025*contour*(n.x*n.x-n.y*n.y);
 // Irregularity fades at the cap center, so the normal has no angular singularity.
 return r*(1.0+uneven*smoothstep(.05,.65,r));
}
void main() {
    bool shaderPack=Wet.w>.5;
    vec2 uv=texCoord,pixel=1.0/WetView.xy;
    vec2 offset=vec2(0),capNormal=vec2(0),trailNormal=vec2(0);
    float maskMax=0,capBlur=0,capCos=1.0,trailMask=0.0;
    ivec2 tile=clamp(ivec2(uv*vec2(16,8)),ivec2(0),ivec2(15,7));
    int start=(tile.y*16+tile.x)*4;
    bool overflow=Bins[start].x< -1.5;
    for(int slot=0;slot<96;slot++) {
        if(overflow ? slot>=int(Wet.x) : slot>=16)break;
        int i=overflow ? slot : int(Bins[start+slot/4][slot%4]);
        if(i<0)break;
        vec4 d=Drops[i],s=Shapes[i];
        float spread=1.0+.25*s.w;
        vec2 delta=(uv-d.xy)*vec2(Wet.y,1);
        vec4 trail=Trails[i];
        vec2 middle=(trail.xy-d.xy)*vec2(Wet.y,1), end=(trail.zw-d.xy)*vec2(Wet.y,1);
        float end2=dot(end,end),margin=d.z*.12+pixel.y*1.5;
        if(max(abs(delta.x),abs(delta.y))>d.z*s.x*1.3*spread)continue;
        vec2 axis=end2>1e-10 ? end*inversesqrt(end2) : vec2(0,1);
        vec2 crossAxis=vec2(axis.y,-axis.x);
        vec2 localDelta=vec2(dot(delta,crossAxis),dot(delta,axis));
        vec2 q=localDelta/(vec2(d.z/sqrt(s.x),d.z*sqrt(s.x))*spread);
        float travel=clamp((s.x-1.0)/.65,0.0,1.0);
        float edge=beadEdge(q,s.y,travel,s.w);
        float aa=clamp(1.25*pixel.y/max(d.z,.001),.025,.24);
        float mask=(1.0-smoothstep(1.0-aa,1.0+aa,edge))*d.w;
        if(mask>.001) {
            // A smooth spherical cap: transmission and reflection share the same surface.
            float cap=max(0.0,1.0-edge*edge);
            if(mask>maskMax) {
                maskMax=mask;
                capBlur=max(pixel.y*.45,d.z*.018)*cap;
                // Contact slope varies continuously with bead size and its flattened impact state.
                // The ellipse's gradient is used for light as well as for its silhouette.
                float contact=mix(.66,.82,smoothstep(.004,.025,d.z))*(1.0-.10*s.w);
                const float e=.018;
                vec2 slope=vec2(beadEdge(q+vec2(e,0),s.y,travel,s.w)-beadEdge(q-vec2(e,0),s.y,travel,s.w),
                    beadEdge(q+vec2(0,e),s.y,travel,s.w)-beadEdge(q-vec2(0,e),s.y,travel,s.w))/(2.0*e);
                vec2 radial=slope*min(edge,.999);
                vec2 gradient=crossAxis*radial.x*sqrt(s.x)+axis*radial.y/sqrt(s.x);
                vec3 normal=normalize(vec3(gradient*contact,sqrt(max(.20,1.0-contact*contact*dot(radial,radial)))));
                vec3 view=normalize(vec3((.5-uv)*2.0*vec2(Wet.y,1)*s.z,1.0));
                // Surface slope bends a view ray; a weak radial UV shrink made
                // the old drops almost invisible and did not read as glass.
                vec3 transmitted=refract(-view,normal,1.0/1.333);
                vec3 flatTransmission=refract(-view,vec3(0,0,1),1.0/1.333);
                vec2 bend=transmitted.xy/max(.22,-transmitted.z)-flatTransmission.xy/max(.22,-flatTransmission.z);
                offset=bend*(.010+d.z*.95)/vec2(Wet.y,1);
                capNormal=normal.xy;
                capCos=max(.03,dot(normal,view));
            }
        }

    }
    float trace=Moisture.y>0.0?residue(uv):0.0;
    if(trace>.012){
        vec2 stepUV=vec2(1.0/192.0,1.0/96.0);
        vec2 slope=vec2(residue(uv+vec2(stepUV.x,0))-residue(uv-vec2(stepUV.x,0)),residue(uv+vec2(0,stepUV.y))-residue(uv-vec2(0,stepUV.y)));
        trailMask=trace;trailNormal=clamp(slope,vec2(-.7),vec2(.7));
        offset+=trailNormal*vec2(.0045/Wet.y,.0045)*trace;
    }
    float mist=Moisture.x*smoothstep(.18,.85,length((uv-.5)*vec2(1.4,1.7)));
    if(mist>.001)mist*=.72+.28*filmNoise(uv*vec2(11,7)+WetView.z);
    // A wetting sheet breaks into uneven patches/rivulets, not a moving waterline.
    float sheet=0.0;vec2 filmOffset=vec2(0);
    if(Wet.z>.002) {
    vec2 gravity=vec2(sin(WetView.w),cos(WetView.w));
    vec2 physical=(uv-.5)*vec2(Wet.y,1);
    vec2 flow=physical+gravity*(1.0-Wet.z)*.12;
    float water=surfaceWater(uv),thickness=0.0;
    // No procedural film work in already dry portions of a partially wet lens.
    if(water>.008) {
        float pattern=.65*filmNoise(flow*4.0+WetView.z)+.35*filmNoise(flow*9.0+WetView.z*1.7);
        thickness=water*(.8+.2*pattern);
    }
    sheet=smoothstep(.008,.50,thickness);
    vec2 slope=vec2(dFdx(thickness)*WetView.x/Wet.y,dFdy(thickness)*WetView.y);
    filmOffset=sheet*.0018*clamp(slope,vec2(-3),vec2(3))/vec2(Wet.y,1);
    }
    // Dry fragments need neither radiance conversion nor blur; keep the original sample exact.
    if(maskMax==0.0 && sheet==0.0 && trailMask==0.0 && mist<.001 && all(equal(offset,vec2(0)))) {
        fragColor=vec4(scene(uv,pixel),1);
        return;
    }
    vec3 color=linearScene(shaderPack?uv:uv+filmOffset+(maskMax>.001?vec2(0):offset),pixel);
    if(maskMax>.001) {
        vec2 transmittedUV=uv+filmOffset+offset;
        // Subpixel clear beads do not need a five-sample defocus kernel.
        vec3 refracted=shaderPack ? color : capBlur<pixel.y*.55 ? linearScene(transmittedUV,pixel)
            : softScene(transmittedUV,vec2(capBlur/Wet.y,capBlur),pixel);
        // Water/air IOR 1.333 gives ~2% normal reflection, rising smoothly at grazing angles.
        // Screen-space environment approximation: never invent a fixed white lamp/dark rim.
        // Finite roughness spreads the grazing lobe instead of forming a sharp
        // mirror/transmission boundary across one half of an off-axis bead.
        float grazing=1.0-capCos,g2=grazing*grazing;
        float fresnel=.02037+.46*g2*g2;
        // A broad environment footprint makes edges reflect the room/sky, rather than
        // repeating the same tiny patch seen through the bead. Off-screen light is unknown.
        vec2 reflectedUV=.5+(uv-.5)*.45+capNormal*vec2(.42/Wet.y,.42);
        vec2 footprint=vec2(.025/Wet.y,.025);
        vec3 reflected=(environmentLight(reflectedUV-footprint)+environmentLight(reflectedUV+footprint))*.5;
        refracted=mix(refracted,reflected,fresnel);
        // Blend radiance, not sampling coordinates: avoids compressed stripes at the cap boundary.
        color=mix(color,refracted,maskMax);
    } else if(trailMask>.001) {
        // A shallow rivulet has weak surface reflection, not an opaque painted stripe.
        vec2 reflectedUV=.5+(uv-.5)*.45+trailNormal*vec2(.42/Wet.y,.42);
        if(!shaderPack)color=mix(color,softScene(uv+filmOffset+offset,pixel*1.2,pixel),trailMask*.55);
        color=mix(color,environmentLight(reflectedUV),trailMask*.07);
    }
    if(shaderPack)color=mix(color,environmentLight(uv),sheet*.075);
    else if(sheet>.001) {
        vec2 blur=vec2(.0025/Wet.y,.0025)*sheet;
        // A bead already received its defocus samples; avoid a second blur on the same fragment.
        vec3 filmColor=maskMax>.001 ? color : softScene(uv+filmOffset,blur,pixel);
        color=mix(color,filmColor,sheet*.55);
    }
    if(mist>.001){vec3 haze=shaderPack?color:softScene(uv,vec2(.004/Wet.y,.004),pixel);color=mix(color,haze*.94+environmentLight(uv)*.06,mist*.75);}
    fragColor=vec4(encode(clamp(color,0,1)),1);

}
