#version 150

uniform sampler2D InSampler;
uniform sampler2D GlowSampler;
uniform sampler2D EnvironmentSampler;
uniform sampler2D DepthSampler;
uniform sampler2D OpticSampler;
uniform float MaskReady;
uniform float DepthCutoff;
uniform float NativeBackground;
uniform float MagnifiedAperture;
bool protectedPixel(vec2 uv){
    ivec2 size=textureSize(DepthSampler,0),p=clamp(ivec2(uv*vec2(size)),ivec2(0),size-1);
    return texelFetch(DepthSampler,p,0).r<DepthCutoff || (MaskReady>.5 && texelFetch(OpticSampler,p,0).r>.5);
}
layout(std140) uniform LensConfig {
    vec4 Optics;    // time, barrel distortion, vignette, sensor grain
    vec4 Sensor;    // chromatic separation, exposure, grade enabled, action-camera profile
    vec4 Artifact;  // variant, intensity, stable random seed, corner radius
    vec4 Viewport;  // physical framebuffer width/height, independent lens darkening
    vec4 Shutter; vec4 Solar;   // motion-linked, sub-pixel rolling-shutter displacement
};
// Native hands and optics are sampled at their original screen position.
// Reprojection samples the pre-hand background underneath them, not a blurred
// identity patch around the foreground silhouette.
bool backgroundCovered(vec2 uv){
    // Bilinear filtering touches four texels. Reject all four before choosing
    // the native composite, otherwise its weapon color leaks into the backdrop.
    vec2 halfPixel=.5/vec2(textureSize(InSampler,0));
    return protectedPixel(uv-halfPixel) || protectedPixel(uv+halfPixel)
        || protectedPixel(uv+vec2(halfPixel.x,-halfPixel.y))
        || protectedPixel(uv+vec2(-halfPixel.x,halfPixel.y));
}
vec3 backgroundLod(vec2 uv,float lod){
    if(NativeBackground>.5){
        // The observed native layer stores premultiplied world color and valid
        // coverage. Only supported samples replace the pre-hand backing.
        // The texture remains owned by TaCZ-SO.
        vec4 covered=textureLod(EnvironmentSampler,uv,lod);
        if(covered.a>.2)return covered.rgb/covered.a;
    }
    return textureLod(InSampler,uv,lod).rgb;
}
vec3 sceneLod(vec2 uv,float lod){
    return backgroundCovered(uv)?backgroundLod(uv,lod):textureLod(GlowSampler,uv,lod).rgb;
}
vec3 sceneGrad(vec2 uv,vec2 dx,vec2 dy){
    return backgroundCovered(uv)?backgroundLod(uv,0.0):textureGrad(GlowSampler,uv,dx,dy).rgb;
}
in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * .1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}
float luminance(vec3 c) { return dot(c, vec3(.2126, .7152, .0722)); }

// Five-tap bounded reconstruction only when magnifying. Minification uses
// derivative-selected mip levels and a dedicated, limited-anisotropy sampler.
vec3 sharpSample(vec2 uv,vec2 pixel) {
    vec2 pos=uv/pixel-.5, base=floor(pos), f=fract(pos), f2=f*f, f3=f2*f;
    vec2 w0=-.5*f+f2-.5*f3, w1=1.0-2.5*f2+1.5*f3;
    vec2 w2=.5*f+2.0*f2-1.5*f3, w3=-.5*f2+.5*f3, middle=w1+w2;
    vec2 center=(base+.5+w2/middle)*pixel;
    vec3 c=sceneLod(center,0).rgb;
    vec3 l=sceneLod(vec2((base.x-.5)*pixel.x,center.y),0).rgb;
    vec3 r=sceneLod(vec2((base.x+2.5)*pixel.x,center.y),0).rgb;
    vec3 b=sceneLod(vec2(center.x,(base.y-.5)*pixel.y),0).rgb;
    vec3 t=sceneLod(vec2(center.x,(base.y+2.5)*pixel.y),0).rgb;
    float weight=middle.x*middle.y+(w0.x+w3.x)*middle.y+middle.x*(w0.y+w3.y);
    vec3 result=(c*middle.x*middle.y+(l*w0.x+r*w3.x)*middle.y+(b*w0.y+t*w3.y)*middle.x)/weight;
    return clamp(result,min(c,min(min(l,r),min(b,t))),max(c,max(max(l,r),max(b,t))));
}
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
    vec2 uv = texCoord;
    if(protectedPixel(uv)){fragColor=texelFetch(GlowSampler,ivec2(gl_FragCoord.xy),0);return;}
    float aspect = Viewport.x / max(Viewport.y, 1.0);
    vec2 p = (uv - .5) * 2.0;
    // BodyCam radial distance uses square physical pixels, normalized to the sensor diagonal.
    float r2 = Sensor.w<.5 ? dot(p*vec2(aspect,1),p*vec2(aspect,1))/(aspect*aspect+1.0) : dot(p,p)*.5;
    // Inverse division lens with a fourth-order term: straight scene lines bend
    // continuously toward the periphery, rather than merely masking the corners.
    // The denominator stays positive for every supported setting. Corner-normalized
    // overscan keeps the sampled image inside the framebuffer at any aspect ratio.
    float k2 = clamp(Optics.y,0.0,.64);
    float k4 = k2 * .18;
    // Center-preserving inverse radial projection. Global center shrinkage
    // otherwise drags a wide area hidden by an unwarped optic into view.
    float lensScale = 1.0 / (1.0 + k2 * r2 + k4 * r2 * r2);
    vec2 lensUV = .5 + p * .5 * lensScale;
    lensUV += Shutter.xy * (uv.y - .5);
    if(Sensor.w<.5)lensUV+=Shutter.zw*.5; // Image moves within the fixed sensor mask.
    if(MaskReady>.5 && NativeBackground<.5 && MagnifiedAperture>.5){
        // A native INLINE aperture contains a different projection already in
        // the world image. Its pixels must never be pulled outside the optic.
        // Use a continuous annular projection, not a blurred foreground field:
        // displacement remains nonzero everywhere outside the aperture bounds.
        vec4 box=texelFetch(EnvironmentSampler,ivec2(0),0);
        if(all(greaterThan(box.zw,box.xy))){
            vec2 center=(box.xy+box.zw)*.5;
            vec2 radius=max((box.zw-box.xy)*.5,1.0/max(Viewport.xy,vec2(1)));
            vec2 q=abs((uv-center)/radius),delta=(lensUV-uv)/radius;
            // Use the measured aperture bounds as an ellipse. A Chebyshev
            // distance turns every optic into a box and exposes corners.
            float r=length(q),travel=length(delta);
            float freeDistance=max(0.0,r-1.0);
            lensUV=uv+(lensUV-uv)*clamp(freeDistance/max(max(r,travel),1e-5),0.0,1.0);
        }
    }
    float t = Optics.x;
    float event = Artifact.y;
    float kind = Artifact.x;
    float seed = Artifact.z;
    if(Sensor.w<.5 && event>0.0)event=min(event,.55)*artifactMask(uv,t,seed,kind);
    float band = Sensor.w<.5 ? 1.0 : 1.0 - smoothstep(.009, .035, abs(uv.y - fract(seed * .173)));
    vec2 pixel = 1.0 / max(Viewport.xy, vec2(1));
    // Brief row jitter, block compression, chroma drift, readout band, line dropout, gain hiccup.
    if (kind > .5 && kind < 1.5)
        lensUV.x += band * event * pixel.x * 1.8 * sin(uv.y * 800.0 + seed);
    if (kind > 1.5 && kind < 2.5) {
        if(Sensor.w<.5) {
            // Narrow analog row displacement; no quantized mosaic cells.
            lensUV.x+=event*pixel.x*(.8*sin(uv.y*970.0+seed)+.4*sin(uv.x*31.0+seed));
        } else {
            vec2 grid=vec2(160.0*aspect,160.0);
            float blocks=step(.92,hash(floor(uv*grid/8.0)+seed));
            lensUV=mix(lensUV,(floor(lensUV*grid)+.5)/grid,blocks*event*.25);
        }
    }
    vec2 chroma = p * Sensor.x * r2;
    if (kind > 2.5 && kind < 3.5) chroma += vec2(pixel.x * event * 2.1, 0);
    vec2 dx = dFdx(lensUV), dy = dFdy(lensUV);
    float footprint = max(length(dx / pixel), length(dy / pixel));
    vec3 linearCenter=sceneGrad(clamp(lensUV,pixel*.5,1.0-pixel*.5),dx,dy).rgb;
    vec3 color=linearCenter;
    // Supersampled input already has sufficient central density; do not pay
    // for magnification reconstruction a second time in the 1.25x–2x modes.
    if(Viewport.w>.5 && Viewport.w<1.5 && footprint<1.25)
        color=mix(sharpSample(lensUV,pixel),linearCenter,smoothstep(.85,1.25,footprint));
    // Apply only the chromatic difference, keeping reconstructed luminance detail.
    color.r += sceneGrad(clamp(lensUV+chroma,pixel*.5,1.0-pixel*.5),dx,dy).r-linearCenter.r;
    color.b += sceneGrad(clamp(lensUV-chroma,pixel*.5,1.0-pixel*.5),dx,dy).b-linearCenter.b;
    if (kind > 7.5 && kind < 8.5) {
        // Chroma subsampling smear: spread color horizontally, preserve luminance detail.
        vec3 neighbours = (sceneLod( lensUV + vec2(pixel.x * 2.5, 0),0.0).rgb
                         + sceneLod( lensUV - vec2(pixel.x * 2.5, 0),0.0).rgb) * .5;
        vec3 originalChroma = color - luminance(color);
        vec3 smearedChroma = neighbours - luminance(neighbours);
        color += (smearedChroma - originalChroma) * event * .38;
    }
    // Optical softness only beside the rounded sensor boundary; central detail stays intact.
    if(Sensor.w<.5 && Optics.y>.001) {
        float edge=smoothstep(.68,.98,max(abs(p.x),abs(p.y)));
        float strength=edge*min(1.0,Optics.y*4.0);
        if(strength>.001) {
            vec2 radius=vec2(.0035/aspect,.0035)*edge;
            if(Viewport.w>.5){
                float blurLod=clamp(log2(max(max(1.0,footprint),max(radius.x/pixel.x,radius.y/pixel.y)*1.6)),0.0,5.0);
                vec3 blur=sceneLod(lensUV,blurLod).rgb;
                color=mix(color,blur,strength*.566667);
            }else{
                vec3 blur=(sceneLod(lensUV+vec2(radius.x,0),0.0).rgb+sceneLod(lensUV-vec2(radius.x,0),0.0).rgb
                    +sceneLod(lensUV+vec2(0,radius.y),0.0).rgb+sceneLod(lensUV-vec2(0,radius.y),0.0).rgb+color*2.0)/6.0;
                color=mix(color,blur,strength*.85);
            }
        }
    }
    fragColor=vec4(clamp(color,0.0,1.0),1.0);
}
