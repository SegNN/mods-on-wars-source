#version 150

// The picture enhancement of the mod, in ONE pass over the finished world (after the desert atmosphere has coloured it, so the two never fight):
//   1. smooth edges  - FXAA (five reads; four more only where there is an edge)
//   2. sharpness     - a laplace sharpen from the same reads, clamped to the neighbourhood (no halos)
//   3. contact shadows (quality 1 and 2) - the picture's depth read in a small spiral: corners, the foot of a wall and the space under things get a little darker
//   4. a soft glow of what is really bright (quality 1 and 2) - the sun, flashes, lamps; the sand is not bright enough to glow
// Quality 0 is the cheap one (steps 1 and 2 only), 1 is the normal one, 2 takes more samples for the shadows and the glow.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

uniform vec2 InSize;
uniform vec2 OutSize;
uniform float Quality;
uniform float Time;
uniform vec2 NearFar;

in vec2 texCoord;

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

float linearDepth(float d) {
    float z = d * 2.0 - 1.0;
    return 2.0 * NearFar.x * NearFar.y / (NearFar.y + NearFar.x - z * (NearFar.y - NearFar.x));
}

// interleaved gradient noise: a cheap, even dither so that the few samples do not make a pattern
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    vec2 px = 1.0 / InSize;
    vec2 uv = texCoord;

    vec3 rgbM = texture(DiffuseSampler, uv).rgb;
    vec3 rgbNW = texture(DiffuseSampler, uv + vec2(-1.0, -1.0) * px).rgb;
    vec3 rgbNE = texture(DiffuseSampler, uv + vec2(1.0, -1.0) * px).rgb;
    vec3 rgbSW = texture(DiffuseSampler, uv + vec2(-1.0, 1.0) * px).rgb;
    vec3 rgbSE = texture(DiffuseSampler, uv + vec2(1.0, 1.0) * px).rgb;
    float lM = luma(rgbM), lNW = luma(rgbNW), lNE = luma(rgbNE), lSW = luma(rgbSW), lSE = luma(rgbSE);
    float lMin = min(lM, min(min(lNW, lNE), min(lSW, lSE)));
    float lMax = max(lM, max(max(lNW, lNE), max(lSW, lSE)));

    vec3 col = rgbM;
    float edge = lMax - lMin;

    // 1. FXAA, only where there is an edge
    if (edge > max(0.04, lMax * 0.125)) {
        vec2 dir;
        dir.x = -((lNW + lNE) - (lSW + lSE));
        dir.y = ((lNW + lSW) - (lNE + lSE));
        float reduce = max((lNW + lNE + lSW + lSE) * 0.03125, 1.0 / 128.0);
        float rcp = 1.0 / (min(abs(dir.x), abs(dir.y)) + reduce);
        dir = clamp(dir * rcp, vec2(-6.0), vec2(6.0)) * px;
        vec3 a = 0.5 * (texture(DiffuseSampler, uv + dir * (1.0 / 3.0 - 0.5)).rgb + texture(DiffuseSampler, uv + dir * (2.0 / 3.0 - 0.5)).rgb);
        vec3 b = a * 0.5 + 0.25 * (texture(DiffuseSampler, uv + dir * -0.5).rgb + texture(DiffuseSampler, uv + dir * 0.5).rgb);
        float lB = luma(b);
        col = (lB < lMin || lB > lMax) ? a : b;
    } else {
        // 2. sharpness where the picture is flat enough: the laplace of the diagonals, kept inside what the neighbours have
        vec3 lap = rgbM * 4.0 - (rgbNW + rgbNE + rgbSW + rgbSE);
        vec3 lo = min(min(rgbNW, rgbNE), min(rgbSW, rgbSE));
        vec3 hi = max(max(rgbNW, rgbNE), max(rgbSW, rgbSE));
        col = clamp(rgbM + lap * 0.16, min(lo, rgbM) * 0.96, max(hi, rgbM) * 1.04);
    }

    float depth = texture(DepthSampler, uv).r;
    bool sky = depth > 0.99999;

    // 3. contact shadows from the depth: what is nearer to the camera than the point, close to it on the screen, shades it
    if (Quality > 0.5 && !sky) {
        float d0 = linearDepth(depth);
        float fade = 1.0 - smoothstep(40.0, 120.0, d0);
        if (fade > 0.0) {
            int taps = Quality > 1.5 ? 10 : 5;
            float radius = clamp(34.0 / (d0 * 0.45 + 1.0), 3.0, 26.0);
            float rot = ign(gl_FragCoord.xy) * 6.2831853;
            float occ = 0.0;
            for (int i = 0; i < 10; i++) {
                if (i >= taps) break;
                float t = (float(i) + 0.5) / float(taps);
                float a = rot + float(i) * 2.39996323;
                vec2 off = vec2(cos(a), sin(a)) * (t * radius) * px;
                float ds = linearDepth(texture(DepthSampler, uv + off).r);
                float diff = d0 - ds;
                // a neighbour that is clearly in front (but not a far-away thing that only happens to be in front) shades the point
                occ += smoothstep(0.05, 0.30, diff) * (1.0 - smoothstep(1.2, 3.0, diff));
            }
            occ /= float(taps);
            col *= 1.0 - clamp(occ * 0.62, 0.0, 0.5) * fade;
        }
    }

    // 4. a soft glow of what is really bright
    if (Quality > 0.5) {
        float spread = Quality > 1.5 ? 11.0 : 8.0;
        vec3 glow = vec3(0.0);
        for (int i = 0; i < 6; i++) {
            float a = float(i) * 1.0471976 + 0.3;
            vec3 s = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * spread * px).rgb;
            glow += s * smoothstep(0.86, 1.0, luma(s));
        }
        if (Quality > 1.5) {
            for (int i = 0; i < 6; i++) {
                float a = float(i) * 1.0471976 + 0.9;
                vec3 s = texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * spread * 2.4 * px).rgb;
                glow += s * smoothstep(0.86, 1.0, luma(s)) * 0.7;
            }
        }
        col += glow * (Quality > 1.5 ? 0.045 : 0.05);
    }

    fragColor = vec4(max(col, vec3(0.0)), 1.0);
}
