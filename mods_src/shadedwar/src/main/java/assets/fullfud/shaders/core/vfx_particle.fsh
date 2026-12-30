#version 150

uniform sampler2D Sampler0;
// Copy of the world depth taken just before the particle pass.  The live
// attachment stays bound for the depth test, so it is never sampled here.
uniform sampler2D DepthSampler;
uniform vec2 ScreenSize;
uniform float NearPlane;
uniform float FarPlane;
uniform float SoftParticles;
// 1 = additive (fire, flash, sparks), 0 = alpha blended (smoke, dust, debris).
uniform float Additive;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec2 texCoord;
in vec4 vertexColor;
in float vertexDistance;
in float softRange;
flat in int fieldKind;
in float fieldTime;

out vec4 fragColor;

float linearDepth(float depth) {
    float ndc = depth * 2.0 - 1.0;
    return 2.0 * NearPlane * FarPlane / (FarPlane + NearPlane - ndc * (FarPlane - NearPlane));
}

// Continuous in UV and age. Frequencies are limited to avoid distant shimmer.
float grain(vec2 q) {
    vec3 n=fract(vec3(q.xyx)*vec3(.1031,.1030,.0973));
    n+=dot(n,n.yzx+33.33);
    return fract((n.x+n.y)*n.z);
}
float cells(vec2 p) {
    vec2 i=floor(p),f=fract(p);
    f=f*f*(3.0-2.0*f);
    return mix(mix(grain(i),grain(i+vec2(1,0)),f.x),
               mix(grain(i+vec2(0,1)),grain(i+vec2(1)),f.x),f.y);
}
float rolling(vec2 uv, float t, float farWeight) {
    const mat2 turn=mat2(1.61,1.24,-1.24,1.61);
    vec2 p=uv*4.4+vec2(.31,-.42)*t;
    float shell=cells(p);
    vec2 eddy=vec2(cells(p+vec2(13.71,.78*t)), shell)-.5;
    p=turn*(p+eddy*.91);
    float v=.55*shell+.29*cells(p-vec2(.4,.1)*t);
    if(farWeight<.999) {
        p=turn*p;
        float fine=.108*cells(p+eddy+t*.54)+.052*cells(turn*p-t*.3);
        v+=mix(fine,.08,farWeight);
    }else v+=.08;
    return v;
}

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    // Large sprites carry a nearly transparent rectangular fringe.  Dropping it
    // keeps the quad outline from greying the denser smoke behind it.
    vec4 color = texel * vertexColor;
    if(fieldKind>0 && (fieldKind<4 || fieldKind==5)) {
        vec2 q=texCoord*2.0-1.0;
        float r2=dot(q,q);
        if(r2>=1.0)discard;
        float age=fieldTime;
        float swell=rolling(texCoord,age*(fieldKind==1?1.45:5.7), smoothstep(45.,160.,vertexDistance));
        float thickness=1.-r2+(swell-.5)*.81;
        float fade=(1.-smoothstep(.48,1.,r2))*smoothstep(-.04,.39,thickness);
        float mass=smoothstep(.04,.77,swell+.28*thickness);
        if(fieldKind==1) {
            float heat=clamp(swell*1.32+.34*thickness-.71*age,.0,1.);
            vec3 coal=vec3(.25,.042,.008);
            vec3 flame=mix(coal,vec3(1.,.31,.017),smoothstep(.09,.56,heat));
            flame=mix(flame,vec3(1.,.83,.41),smoothstep(.68,.995,heat));
            color.rgb=flame*mix(.91,1.06,texel.r);
            color.a=vertexColor.a*fade*mass*(.84+.16*texel.a);
        } else {
            float light=smoothstep(.09,.9,swell);
            float shade=mix(.52,1.3,light)*(.969+.031*texel.r);
            color.rgb=vertexColor.rgb*shade;
            if(fieldKind==2){
                float ember=exp(-age*39.)*mass*smoothstep(.42,.91,swell);
                color.rgb+=vec3(.77,.208,.032)*ember;
                color.rgb+=vec3(.063,.064,.071)*(1.-thickness*.51)*light;
            }
            color.a=vertexColor.a*fade*(.22+.78*mass)*(.86+.14*texel.a);
        }
    } else if(fieldKind==6 || fieldKind==7){
        vec2 q=texCoord*2.0-1.0;
        bool glass=fieldKind==6;
        float halfWidth=glass?.22:.095;
        float edge=max(abs(q.x)-.93,abs(q.y-.091*q.x)-halfWidth*(1.-q.x));
        float blur=max(.004,.6*fwidth(edge));
        color=vertexColor;
        color.a*=1.-smoothstep(-blur,blur,edge);
        float glint=pow(.5+.5*cos(fieldTime*21.+vertexDistance*1.35),5.);
        color.rgb*=glass?.48+glint*1.36:1.04+glint*.49;
        if(color.a<.01)discard;
    } else if(fieldKind==4){
        vec2 q=texCoord*2.0-1.0;
        float falloff=dot(q,q)+.33*(cells(texCoord*6.37)-.5);
        if(falloff>.97) discard;
        color.a*=1.-smoothstep(.42,.97,falloff);
    } else if(texel.a<.02) discard;

    if (SoftParticles > 0.5 && softRange > 0.0) {
        // Fade where the billboard cuts into terrain instead of showing the
        // hard straight line of the depth test.
        float scene = linearDepth(texture(DepthSampler, gl_FragCoord.xy / ScreenSize).r);
        float self = linearDepth(gl_FragCoord.z);
        float fade = clamp((scene - self) / softRange, 0.0, 1.0);
        color.a *= fade * fade * (3.0 - 2.0 * fade);
    }

    // Vanilla linear fog, but capped: explosions are meant to stay readable
    // past the terrain render distance, so distant smoke takes the haze colour
    // instead of disappearing, and emitters only lose part of their energy.
    float fog = vertexDistance <= FogStart ? 0.0
        : (vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0);
    fog *= FogColor.a;
    if (Additive > 0.5) {
        color.a *= 1.0 - fog * 0.5;
    } else {
        color.rgb = mix(color.rgb, FogColor.rgb, fog * 0.75);
    }

    if (color.a < 0.004) discard;
    // Premultiply after fog and the intersection fade so low-opacity edges
    // cannot add the full light value of the particle to a resolved frame.
    fragColor = vec4(color.rgb*color.a,color.a);
}
