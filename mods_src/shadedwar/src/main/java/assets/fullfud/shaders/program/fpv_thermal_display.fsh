#version 150

// Shows the thermal sensor image (fpv_thermal) at window size: each pixel takes its sensor cell's signal and the
// microbolometer's faint vignette, which varies per screen pixel rather than per cell. The signal is then coloured
// with the selected palette (the FPV camera always uses White Hot), and low gain trades contrast for range.

uniform sampler2D DiffuseSampler;
uniform float Palette;
uniform float LowGain;
// 1 on the camera drone: its image is scaled up smoothly and its optics barely vignette.
uniform float SensorGrade;

in vec2 texCoord;
out vec4 fragColor;

vec3 ramp(float t, vec3 a, vec3 b, vec3 c, vec3 d, vec3 e) {
    t = clamp(t, 0.0, 1.0) * 4.0;
    if (t < 1.0) return mix(a, b, t);
    if (t < 2.0) return mix(b, c, t - 1.0);
    if (t < 3.0) return mix(c, d, t - 2.0);
    return mix(d, e, t - 3.0);
}

vec3 colorize(float t, int palette) {
    if (palette == 1) return vec3(1.0 - t);                                     // Black Hot
    if (palette == 2) {                                                         // Tint: white hot, red at the top
        return t > 0.85 ? mix(vec3(t), vec3(1.0, 0.15, 0.1), (t - 0.85) / 0.15) : vec3(t);
    }
    if (palette == 3) return ramp(t, vec3(0.0, 0.0, 0.05), vec3(0.35, 0.0, 0.55), vec3(0.85, 0.15, 0.25),
                                  vec3(1.0, 0.6, 0.0), vec3(1.0, 1.0, 0.85));   // Iron Red
    if (palette == 4) return ramp(t, vec3(0.0), vec3(0.45, 0.05, 0.0), vec3(0.85, 0.3, 0.0),
                                  vec3(1.0, 0.75, 0.2), vec3(1.0, 1.0, 1.0));   // Hot Iron
    if (palette == 5) return ramp(t, vec3(0.0, 0.0, 0.1), vec3(0.05, 0.2, 0.5), vec3(0.4, 0.6, 0.85),
                                  vec3(0.95, 0.75, 0.2), vec3(1.0, 0.95, 0.6)); // Arctic
    if (palette == 6) return ramp(t, vec3(0.1, 0.1, 0.5), vec3(0.0, 0.6, 0.9), vec3(0.2, 0.85, 0.2),
                                  vec3(1.0, 0.85, 0.0), vec3(1.0, 0.1, 0.1));   // Medical
    if (palette == 7) return ramp(t, vec3(0.05, 0.0, 0.15), vec3(0.3, 0.1, 0.6), vec3(0.6, 0.6, 0.9),
                                  vec3(0.9, 0.9, 1.0), vec3(1.0, 1.0, 1.0));    // Fulgurite
    if (palette == 8) return ramp(t, vec3(0.0, 0.0, 0.3), vec3(0.0, 0.5, 1.0), vec3(0.0, 0.9, 0.3),
                                  vec3(1.0, 0.9, 0.0), vec3(1.0, 0.0, 0.0));    // Rainbow 1
    if (palette == 9) return ramp(t, vec3(0.2, 0.0, 0.3), vec3(0.0, 0.2, 0.9), vec3(0.0, 0.8, 0.8),
                                  vec3(0.9, 0.9, 0.1), vec3(1.0, 0.2, 0.6));    // Rainbow 2
    return vec3(t);                                                             // White Hot
}

float signalAt(ivec2 cell, ivec2 sensor) {
    vec2 code = floor(texelFetch(DiffuseSampler, clamp(cell, ivec2(0), sensor - 1), 0).rg * 255.0 + 0.5);
    return (code.x * 256.0 + code.y) * (2.0 / 65535.0);
}

void main() {
    ivec2 sensor = textureSize(DiffuseSampler, 0);
    vec2 position = texCoord * vec2(sensor);
    float signal;
    if (SensorGrade > 0.5) {
        // Bilinear between cell centres. Nearest cells at a non-integer scale come out one or two screen pixels
        // wide in turn, which reads as vertical banding.
        vec2 p = position - 0.5;
        ivec2 base = ivec2(floor(p));
        vec2 f = p - vec2(base);
        signal = mix(mix(signalAt(base, sensor), signalAt(base + ivec2(1, 0), sensor), f.x),
                     mix(signalAt(base + ivec2(0, 1), sensor), signalAt(base + ivec2(1, 1), sensor), f.x), f.y);
    } else {
        signal = signalAt(ivec2(floor(position)), sensor);
    }
    vec2 centered = texCoord - 0.5;
    float vignette = 1.0 - dot(centered, centered) * 0.35 * (1.0 - 0.8 * SensorGrade);
    float level = clamp(signal * vignette, 0.0, 1.0);
    if (LowGain > 0.5) {
        // Low gain spans up to 500 C instead of 150 C: everyday scenes crowd into the bottom of the range.
        level = 0.18 + level * 0.55;
    }
    fragColor = vec4(colorize(level, int(Palette + 0.5)), 1.0);
}
