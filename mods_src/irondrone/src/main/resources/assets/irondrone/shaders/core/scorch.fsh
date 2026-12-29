#version 150

// The scorch a blast leaves on the ground (see com.irondrone.client.Scorches), laid over the tops of the blocks round it
// and multiplied into them, so the blocks' own texture shows through it, only burnt: soot black at its middle, going over
// to a scorched brown at its rim, its edge torn ragged, burnt streaks thrown out from it, a few pale flecks of ash on it.
// In square pixels a sixteenth of a block, lined up with the blocks' own, each pixel whole or not there at all; fading, it
// loses its pixels one by one, scattered. A quad carries where it is from the blast's middle, in blocks, as UV0; the
// scorch's radius (blocks / 32) and which scorch it is (0 to 1) in Normal.xy; how strong it still is (1 fresh, 0 gone)
// in Color's alpha. Far off it fades into the fog as the land does.

in vec2 texCoord0;
in vec4 vertexColor;
in vec2 shape;
in float vertexDistance;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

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

// the burn, darkest first: soot, charred, scorched, singed
const vec3 TONE[4] = vec3[4](vec3(0.22, 0.21, 0.2), vec3(0.36, 0.34, 0.31), vec3(0.53, 0.49, 0.45), vec3(0.72, 0.68, 0.62));

void main() {
    float radius = shape.x * 32.0, seed = shape.y;
    vec2 cell = floor(texCoord0 * 16.0);
    vec2 p = (cell + 0.5) / 16.0;
    float d = length(p) / max(radius, 0.5);
    vec2 way = p / max(length(p), 1e-3);
    vec2 o = vec2(seed * 41.0, seed * 23.0);
    // streaks thrown out from the middle, longer in some ways than others (noise round the circle, so no seam)
    float streak = pow(vnoise(way * 2.2 + o), 2.0) * 0.6 + pow(vnoise(way * 6.5 + o.yx), 3.0) * 0.55;
    float rag = (fbm(p * (1.6 / max(radius, 1.0)) * 4.0 + o) - 0.5) * 0.5 + (fbm(p * 1.3 + o.yx) - 0.5) * 0.22;
    // under 1: burnt (never past 1.5 radii, where the quads it is drawn on end)
    float burnt = d - streak * smoothstep(0.25, 0.8, d) + rag + smoothstep(1.2, 1.45, d) * 2.0;
    float strength = vertexColor.a;
    if (burnt >= 1.0 || hash12(cell + seed * 113.0) > strength * 1.4 + 0.05 - (1.0 - strength) * 0.2) {
        discard;
    }
    // the rim breaks up into scattered pixels
    float rim = smoothstep(0.72, 1.0, burnt);
    if (hash12(cell * 1.31 + seed * 7.0) < rim * 0.75) {
        discard;
    }
    float shade = burnt * 4.2 + (hash12(cell * 0.7 + 3.0) - 0.5) * 0.7 + (fbm(p * 0.8 + o) - 0.5) * 1.6 - 0.6;
    int level = int(clamp(floor(shade), 0.0, 3.0));
    vec3 colour = TONE[level];
    if (hash12(cell * 2.3 + seed * 31.0) > 0.965 && burnt < 0.8) {
        colour = vec3(0.86, 0.84, 0.8);   // a fleck of pale ash
    }
    if (vertexDistance > FogStart) {
        float fog = vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0;
        colour = mix(colour, vec3(1.0), fog);
    }
    fragColor = vec4(colour, 1.0) * ColorModulator;
}
