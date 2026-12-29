#version 150

// A gun's smoke as a see-through haze (see com.irondrone.client.GunHaze): the smoke shader's puff (smoke.fsh), a few
// lumps run together with a ragged edge, in square pixels all the one size (a sixteenth of a block, coarser far off) -
// but flat: one pale tone of its colour with a few darker blotches, no light and shadow, and see-through as a whole (how
// thick in Color's alpha), blended over what is behind it. Vertex data as smoke.vsh. Hidden by fog far off.

in vec2 texCoord0;
in vec4 vertexColor;
in vec2 pixels;
in float seed;
in float vertexDistance;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x), mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    mat2 m = mat2(1.6, 1.2, -1.2, 1.6);
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = m * p;
        a *= 0.5;
    }
    return v / 0.9375;
}

// how far inside the puff a point is (0 at its edge, 1 deep in): a few lumps run together, the ones above bigger (a
// cauliflower's), their edges stirred
float field(vec2 p, float s) {
    float k = 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float a = s * 6.2831853 + fi * 2.39996;
        float dist = i == 0 ? 0.0 : 0.28 + 0.34 * fract(s * 13.7 + fi * 0.37);
        vec2 c = vec2(cos(a), sin(a) * 0.8 + 0.12) * dist;
        float r = i == 0 ? 0.5 : 0.21 + 0.2 * fract(s * 7.3 + fi * 0.61) + 0.06 * step(0.0, c.y);
        k += exp(6.0 * (1.0 - length(p - c) / r));
    }
    return log(k) / 6.0 + (fbm(p * 2.6 + vec2(s * 31.0, s * 17.0)) - 0.5) * 0.75;
}

void main() {
    if (dot(texCoord0, texCoord0) > 1.0) {
        discard;
    }
    vec2 n = max(pixels, vec2(1.0));
    // the pixel this is a part of: all the one size
    vec2 cell = floor(texCoord0 * n + n);
    vec2 uv = (cell + 0.5) / n - 1.0;
    float f = field(uv, seed);
    float ragged = f + (fbm(uv * 6.0 + vec2(seed * 7.0, 3.0)) - 0.5) * 0.18;   // ragged at the pixels' own scale too
    if (ragged <= 0.02) {
        discard;
    }
    // flat: one tone, a few darker blotches, no light and shadow (that shading reads as balls)
    float blot = fbm(uv * 2.4 + vec2(seed * 11.0, seed * 5.0)) > 0.56 ? 0.9 : 1.0;
    vec3 colour = vertexColor.rgb * blot;
    if (vertexDistance > FogStart) {
        float fog = vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0;
        colour = mix(colour, FogColor.rgb, fog * FogColor.a);
    }
    fragColor = vec4(colour, vertexColor.a) * ColorModulator;
}
