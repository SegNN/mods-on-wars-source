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

out vec4 fragColor;

float linearDepth(float depth) {
    float ndc = depth * 2.0 - 1.0;
    return 2.0 * NearPlane * FarPlane / (FarPlane + NearPlane - ndc * (FarPlane - NearPlane));
}

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    // Large sprites carry a nearly transparent rectangular fringe.  Dropping it
    // keeps the quad outline from greying the denser smoke behind it.
    if (texel.a < 0.02) discard;
    vec4 color = texel * vertexColor;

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
    fragColor = color;
}
