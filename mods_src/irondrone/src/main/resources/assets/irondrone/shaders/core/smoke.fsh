#version 150

// Smoke in the game's own pixels (see com.irondrone.client.Smokes): a puff of it is a few lumps run together (never a
// ball), its edge stirred ragged, lit from above as the blocks are (light tops, shadowed undersides) in four flat tones of
// its colour; drawn as Minecraft draws everything, in square pixels all the one size (a sixteenth of a block, coarser far
// off), each pixel whole or not there at all. Thinning, it loses its pixels from its edges in and then scattered through
// it, as pixel art fades. A quad carries its place in the puff as UV0 (-1 to 1 each way); how many pixels it is from its
// middle to its edge, across and up, and which puff it is (0 to 1) in Normal; its colour (lit as where it hangs) in
// Color's rgb, how thick it is (1 whole, 0 gone) in its alpha. Hidden by fog far off, as the land is.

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

// the tones a puff is drawn in, of its colour: its undersides in shadow (a little cool), then up to its sunlit tops
const vec3 TONE[4] = vec3[4](vec3(0.53, 0.55, 0.58), vec3(0.71, 0.72, 0.74), vec3(0.87, 0.87, 0.87), vec3(1.0));

void main() {
    if (dot(texCoord0, texCoord0) > 1.0) {
        discard;
    }
    vec2 n = max(pixels, vec2(1.0));
    // the pixel this is a part of: all the one size
    vec2 cell = floor(texCoord0 * n + n);
    vec2 uv = (cell + 0.5) / n - 1.0;
    float thick = vertexColor.a;
    float f = field(uv, seed);
    float ragged = f + (fbm(uv * 6.0 + vec2(seed * 7.0, 3.0)) - 0.5) * 0.18;   // ragged at the pixels' own scale too
    // thinning: its edges go first, then pixels scattered through it
    if (ragged - (1.0 - thick) * 0.55 <= 0.02 || hash12(cell + seed * 97.0) > thick * 1.6) {
        discard;
    }
    // lit from above and a little to one side: the field's slope taken as the puff's surface
    vec2 e = 1.0 / n;
    float gx = (field(uv + vec2(e.x, 0.0), seed) - f) / e.x;
    float gy = (field(uv + vec2(0.0, e.y), seed) - f) / e.y;
    vec3 normal = normalize(vec3(-gx, -gy, 1.2));
    float lit = dot(normal, normalize(vec3(-0.35, 0.85, 0.45)));
    float shade = 0.5 + 0.45 * lit + 0.18 * uv.y + 0.12 * clamp(f, 0.0, 1.0) + (hash12(cell * 1.7 + 5.0) - 0.5) * 0.12;
    int level = int(clamp(floor(shade * 4.0), 0.0, 3.0));
    vec3 colour = vertexColor.rgb * TONE[level];
    if (vertexDistance > FogStart) {
        float fog = vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0;
        colour = mix(colour, FogColor.rgb, fog * FogColor.a);
    }
    fragColor = vec4(colour, 1.0) * ColorModulator;
}
