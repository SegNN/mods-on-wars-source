#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;
in float additive;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0);
    // IV 24 mts_entity_cutout_noshadows: reject only empty texture pixels,
    // before applying the particle's colour/alpha and world light.
    if (color.a < 0.01) {
        discard;
    }
    color *= vertexColor * ColorModulator;
    color = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
    // premultiplied (ONE, ONE_MINUS_SRC_ALPHA): a translucent sprite covers by its alpha, an additive one adds its light and covers nothing
    fragColor = vec4(color.rgb * color.a, color.a * (1.0 - additive));
}
