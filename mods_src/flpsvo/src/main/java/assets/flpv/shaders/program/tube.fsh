#version 150

// round 274 (owner's pictures of a real tube): a round field on black, one colour of phosphor, its own gain, grain that grows in the dark, light that spreads, warm bodies brighter
uniform sampler2D DiffuseSampler;
uniform sampler2D SoftSampler;
uniform sampler2D HeatSampler;
uniform vec2 InSize;
uniform vec2 OutSize;
uniform float Time;
uniform vec3 Dark;
uniform vec3 Mid;
uniform vec3 Light;
uniform vec3 Peak;
in vec2 texCoord;
flat in float gain;
out vec4 fragColor;

const vec3 LUM = vec3(0.30, 0.59, 0.11);
const float FIELD = 0.535;   // radius of the round field in heights of the screen

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

// the targets of a chain are read by the nearest texel: the soft copy is stretched here by hand
vec3 soft(vec2 uv) {
    vec2 size = vec2(textureSize(SoftSampler, 0)), p = uv * size - 0.5, f = fract(p);
    ivec2 a = ivec2(floor(p)), m = ivec2(size) - 1;
    f = f * f * (3.0 - 2.0 * f);
    vec3 c00 = texelFetch(SoftSampler, clamp(a, ivec2(0), m), 0).rgb, c10 = texelFetch(SoftSampler, clamp(a + ivec2(1, 0), ivec2(0), m), 0).rgb;
    vec3 c01 = texelFetch(SoftSampler, clamp(a + ivec2(0, 1), ivec2(0), m), 0).rgb, c11 = texelFetch(SoftSampler, clamp(a + ivec2(1, 1), ivec2(0), m), 0).rgb;
    return mix(mix(c00, c10, f.x), mix(c01, c11, f.x), f.y);
}

vec3 phosphor(float v) {
    return v < 0.34 ? mix(Dark, Mid, v / 0.34) : v < 0.72 ? mix(Mid, Light, (v - 0.34) / 0.38) : mix(Light, Peak, min((v - 0.72) / 0.28, 1.0));
}

void main() {
    vec2 q = (texCoord - 0.5) * vec2(OutSize.x / OutSize.y, 1.0);
    float r = length(q) / FIELD, px = OutSize.y / 1080.0;
    vec3 wide = soft(texCoord);
    if (r > 1.03) {
        // past the tube the bare eye sees what is there, faintly; next to the rim the body of the tube is black, and the phosphor shines on it a little
        float out1 = smoothstep(1.06, 1.45, r);
        fragColor = vec4(wide * 0.10 * out1 + Mid * 0.10 * exp(-(r - 1.03) * 26.0), 1.0);
        return;
    }
    // the lens is sharp in the middle and soft at the rim
    vec2 s = (0.8 + 1.6 * r * r) * px / InSize;
    float mid = dot(texture(DiffuseSampler, texCoord).rgb, LUM);
    float near = mid * 0.36 + 0.16 * (dot(texture(DiffuseSampler, texCoord + vec2(s.x, 0.0)).rgb, LUM) + dot(texture(DiffuseSampler, texCoord - vec2(s.x, 0.0)).rgb, LUM)
        + dot(texture(DiffuseSampler, texCoord + vec2(0.0, s.y)).rgb, LUM) + dot(texture(DiffuseSampler, texCoord - vec2(0.0, s.y)).rgb, LUM));
    float around = dot(wide, LUM);
    float v = near * gain + (near - around) * gain * 0.55;             // local contrast: the snow does not swallow what lies on it
    v += max(around * gain - 0.55, 0.0) * 0.45;                        // light spreads round what is bright
    v = 1.0 - exp(-max(v, 0.0) * 1.35);
    v = 0.035 + v * 0.93;

    float heat = texture(HeatSampler, texCoord).r, halo = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7854 + 0.39;
        halo += texture(HeatSampler, texCoord + vec2(cos(a), sin(a)) * (i % 2 == 0 ? 4.0 : 9.0) * px / OutSize).r;
    }
    halo /= 8.0;
    v = mix(v, 0.80 + 0.20 * clamp(near * gain, 0.0, 1.0), heat * 0.85) + halo * (1.0 - heat) * 0.22;

    float dark = clamp(gain / 9.0, 0.0, 1.0), frame = floor(Time * 24.0);
    vec2 cell = floor(texCoord * OutSize / (1.6 * px));
    float grain = hash(cell + frame * vec2(37.0, 17.0)) - 0.5, clump = hash(floor(cell / 2.6) + frame * vec2(13.0, 71.0)) - 0.5;
    v += (grain * 0.75 + clump * 0.45) * (0.045 + 0.17 * dark) * (1.0 - 0.45 * v);
    float spark = hash(floor(texCoord * OutSize / (2.2 * px)) + frame * vec2(91.0, 53.0));
    v += smoothstep(1.0 - 0.00025 - 0.0011 * dark, 1.0, spark) * 0.55;

    v *= 1.0 - 0.42 * pow(r, 5.0);
    float edge = 1.0 - smoothstep(0.955, 1.012, r);
    vec3 c = phosphor(clamp(v, 0.0, 1.0)) * edge;
    c += Mid * 0.10 * (1.0 - edge) * smoothstep(1.03, 1.0, r) + Mid * 0.10 * step(1.0, r) * smoothstep(1.0, 1.03, r);
    fragColor = vec4(c, 1.0);
}
