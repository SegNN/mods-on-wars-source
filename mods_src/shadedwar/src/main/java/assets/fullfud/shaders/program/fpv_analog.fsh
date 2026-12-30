#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float NoiseTime;
uniform float SignalQuality;
uniform vec3 TearState;

in vec2 texCoord;
out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// Spatially and temporally coherent fields, rather than independent RGB pixels.
float fieldNoise(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(cell), hash12(cell + vec2(1.0, 0.0)), f.x),
               mix(hash12(cell + vec2(0.0, 1.0)), hash12(cell + vec2(1.0)), f.x), f.y);
}

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

vec2 chroma(vec3 c) {
    float y = luma(c);
    return vec2((c.b - y) * 0.492, (c.r - y) * 0.877);
}

vec3 fromYuv(float y, vec2 c) {
    return vec3(y + 1.140 * c.y,
                y - 0.395 * c.x - 0.581 * c.y,
                y + 2.033 * c.x);
}

vec3 feed(vec2 uv, vec2 pixel) {
    return texture(DiffuseSampler, clamp(uv, pixel * 0.5, vec2(1.0) - pixel * 0.5)).rgb;
}

void main() {
    vec2 size = max(OutSize, vec2(1.0));
    vec2 pixel = 1.0 / size;
    float t = floor(NoiseTime * 30.0) / 30.0;
    float loss = 1.0 - clamp(SignalQuality, 0.0, 1.0);
    float damage = loss * loss * (3.0 - 2.0 * loss);

    // Sync faults persist across video fields, but the analog waveform is
    // always live. An analog receiver cannot retain codec blocks or old frames.
    float slot = TearState.y;
    float burst = TearState.x;
    float fieldStep = floor(TearState.z / 3.0);
    // Terms below are skipped only where their weight is exactly zero, so the
    // result is unchanged; healthy reception then avoids most of the hashing.
    float disturbance = 0.0;
    if (burst != 0.0) {
        float bandCenter = hash12(vec2(slot, 43.9));
        float line = floor(texCoord.y * size.y);
        float bandLine = floor(bandCenter * size.y)
            + floor((hash12(vec2(fieldStep, slot + 19.0)) - 0.5) * 8.0);
        float halfLines = max(1.0, floor(mix(0.05, 0.25, damage) * size.y * mix(0.2, 1.0, burst)));
        float band = step(abs(line - bandLine), halfLines);
        disturbance = burst * band;
    }

    // Only disturbed rows move. Healthy reception keeps the complete frame
    // stationary: no lens warp, screen shrink, CRT border or persistent mask.
    float row = floor(texCoord.y * size.y / 2.0);
    float rowField = fieldNoise(vec2(texCoord.y * 32.0, t * 18.0)) - 0.5;
    float rowSlip = 0.0;
    if (disturbance != 0.0) {
        rowSlip = (hash12(vec2(floor(texCoord.y * 24.0), slot + 8.0 + fieldStep)) - 0.5) * disturbance;
    }
    float offset = rowField * damage * 2.2 + rowSlip * size.x * (0.035 + damage * 0.16);
    // The vertical sync separator loses lock only near the noise floor.
    // Wrap the live raster and expose a moving blanking interval during roll.
    float syncLoss = smoothstep(0.70, 0.98, loss) * burst;
    float roll = 0.0;
    if (syncLoss != 0.0) roll = syncLoss * (TearState.z * 0.037 + hash12(vec2(slot, 61.0)) * 0.2);
    vec2 uv = vec2(texCoord.x + offset * pixel.x, fract(texCoord.y + roll));

    // Fixed image samples in one reduced-resolution pass. Luma keeps
    // more detail than chroma; all blur widths vary continuously with quality.
    float yWidth = 1.0 + damage * 1.5;
    vec3 center = feed(uv, pixel);
    float y = luma(center) * 0.58
        + luma(feed(uv - vec2(yWidth * pixel.x, 0.0), pixel)) * 0.21
        + luma(feed(uv + vec2(yWidth * pixel.x, 0.0), pixel)) * 0.21;
    float cWidth = 1.10 + damage * 2.8;
    float cDelay = 0.80 + rowField * (damage * 2.0 + disturbance * 10.0);
    vec2 cuv = uv + vec2(cDelay * pixel.x, 0.0);
    vec2 c = chroma(feed(cuv - vec2(cWidth * pixel.x, 0.0), pixel)) * 0.30
        + chroma(feed(cuv + vec2(cWidth * pixel.x, 0.0), pixel)) * 0.30
        + chroma(feed(cuv - vec2(cWidth * 3.0 * pixel.x, 0.0), pixel)) * 0.20
        + chroma(feed(cuv + vec2(cWidth * 3.0 * pixel.x, 0.0), pixel)) * 0.20;
    float edgeDetail = luma(center) - y;

    // Reflected RF paths produce a horizontally delayed copy of the current
    // line, never a temporally frozen region. Keep it subtle and intermittent.
    float reflection = damage * (0.035 + disturbance * 0.10);
    if (reflection != 0.0) {
        vec3 echo = feed(uv - vec2((5.0 + damage * 15.0) * pixel.x, 0.0), pixel);
        y = mix(y, luma(echo), reflection);
    }

    // Mild camera response: soft detail, limited highlights and deeper blacks.
    y = clamp((y - 0.025) * 1.055, 0.0, 1.0);
    c *= 0.93 * (1.0 - damage * 0.30);

    float videoFrame = floor(t * 30.0);
    vec2 p = floor(texCoord * size);
    float grain = hash12(p + vec2(videoFrame * 11.0, videoFrame * 7.0)) - 0.5;
    // Snow only shows through sync bands and dropouts, both of which need damage or a disturbance.
    float snow = 0.0;
    if (disturbance != 0.0 || damage != 0.0) snow = hash12(vec2(p.x * 0.71 + videoFrame * 23.0, row)) - 0.5;
    y += grain * (0.008 + damage * 0.20) + snow * disturbance * 0.16;

    // Colour interference survives over readable scene contours, as in the
    // flight recording. Separate scales create mottling and moving fine waves.
    vec2 field = vec2(texCoord.x * 86.0, texCoord.y * size.y * 0.16);
    vec2 colored = vec2(fieldNoise(field + vec2(t * 7.0, -t * 11.0)),
                         fieldNoise(field * vec2(0.73, 1.31) + vec2(-t * 9.0, t * 6.0) + 47.0)) - 0.5;
    float carrier = p.x * 1.7 + p.y * 0.63 + t * 29.0 + rowField * 4.0;
    // Imperfect Y/C separation gives bright OSD strokes small rainbow fringes,
    // even though their original RGB colour is neutral white.
    c += vec2(sin(carrier), cos(carrier)) * edgeDetail * (0.10 + damage * 0.10);
    c += colored * (0.003 + damage * 0.15 + disturbance * 0.13)
        + vec2(sin(carrier), cos(carrier * 0.93 + 1.7)) * damage * 0.015;
    float colorUnlock = max(smoothstep(0.28, 0.85, disturbance), smoothstep(0.70, 0.98, loss));
    c *= 1.0 - colorUnlock;

    // Loss of sync changes local brightness and snow, not just saturation.
    if (disturbance != 0.0) {
        float rowLevel = hash12(vec2(floor(texCoord.y * 18.0), slot + 71.0)) - 0.5;
        y += rowLevel * disturbance * 0.80;
    }
    // Thin RF dropout streaks sit inside broader sync-disturbed bands. Their
    // distribution follows video rows and changes at the receiver field rate.
    float impulse = 0.0;
    if (damage != 0.0) {
        impulse = smoothstep(0.90 - damage * 0.15, 0.99,
            hash12(vec2(floor(texCoord.y * size.y), videoFrame + 93.0))) * damage;
    }
    if (impulse != 0.0) {
        float streak = hash12(vec2(floor(texCoord.x * size.x * 0.16), row + videoFrame * 19.0));
        y += (streak - 0.5) * impulse * 0.65;
    }
    float dropout = clamp(damage * damage * damage * 0.26 + disturbance * 0.20
        + smoothstep(0.82, 1.0, loss) * 0.72 + impulse * 0.14, 0.0, 1.0);
    y = mix(y, 0.5 + snow, dropout);
    if (syncLoss != 0.0) {
        float blanking = (1.0 - smoothstep(0.012, 0.030, uv.y)) * syncLoss;
        y = mix(y, 0.025 + grain * 0.10, blanking);
    }
    fragColor = vec4(clamp(fromYuv(y, c), 0.0, 1.0), 1.0);
}
