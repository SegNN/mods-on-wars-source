#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float AlphaCutoff;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in vec2 texCoord;
in vec4 litColor;
in float distanceFromCamera;
out vec4 fragColor;

void main() {
    vec4 surface = texture(Sampler0, texCoord) * litColor * ColorModulator;
    if (surface.a < AlphaCutoff) discard;
    float fog = FogEnd > FogStart ? smoothstep(FogStart, FogEnd, distanceFromCamera) : step(FogEnd, distanceFromCamera);
    fragColor = vec4(mix(surface.rgb, FogColor.rgb, fog * FogColor.a), surface.a);
}
