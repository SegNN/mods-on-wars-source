#version 150
// TSS thermal sensor pass. Runs once per sensor cell into a small target (ah1z_thermal_display scales it up
// smoothly), so every value here is one bolometer pixel: anti-aliased scene samples, normals from neighbouring cells,
// terrain material blended between map cells, smooth world-anchored ground variation and air washing out the distance.
uniform sampler2D SceneSampler;
uniform sampler2D HeatSampler;
uniform sampler2D DepthSampler;
uniform sampler2D TerrainSampler;
uniform vec2 SensorSize;
uniform mat4 InverseProjection;
uniform mat4 InverseView;
uniform vec3 CameraOrigin;
uniform vec2 TerrainOrigin;
uniform float Solar;
uniform float Level;
uniform float Span;
uniform float Time;
in vec2 texCoord;
out vec4 fragColor;

const int MAP = 128;
const float CELL = 4.0;

uint pcg(uint v) {
    uint state = v * 747796405u + 2891336453u;
    uint word = ((state >> ((state >> 28u) + 4u)) ^ state) * 277803737u;
    return (word >> 22u) ^ word;
}
float hash(ivec3 c) { return float(pcg(uint(c.x) + pcg(uint(c.y) + pcg(uint(c.z))))) / 4294967295.0; }
// Smooth value noise (quintic fade): no visible lattice, unlike bilinear white noise.
float vnoise(vec2 p, int seed) {
    vec2 i = floor(p), f = p - i;
    vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    ivec2 c = ivec2(i);
    float a = hash(ivec3(c, seed)), b = hash(ivec3(c + ivec2(1, 0), seed));
    float d = hash(ivec3(c + ivec2(0, 1), seed)), e = hash(ivec3(c + ivec2(1, 1), seed));
    return mix(mix(a, b, u.x), mix(d, e, u.x), u.y);
}
// Rotated domain so ground patterns never line up with block axes.
const mat2 TURN = mat2(0.8, 0.6, -0.6, 0.8);
float field(vec2 p, float scale, int seed) { return vnoise(TURN * p * scale + vec2(float(seed) * 17.3), seed); }

vec3 viewAt(vec2 uv) {
    float depth = texture(DepthSampler, uv).r;
    vec4 at = InverseProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return at.xyz / max(0.00001, at.w);
}
// A sensor cell integrates the scene over its area: four samples instead of one aliasing pixel.
float luminance(vec2 uv, vec2 texel) {
    vec2 q = texel * 0.25;
    vec3 c = texture(SceneSampler, uv + vec2(-q.x, -q.y)).rgb + texture(SceneSampler, uv + vec2(q.x, -q.y)).rgb
           + texture(SceneSampler, uv + vec2(-q.x, q.y)).rgb + texture(SceneSampler, uv + vec2(q.x, q.y)).rgb;
    return dot(c * 0.25, vec3(0.2126, 0.7152, 0.0722));
}
// Heat of one map cell at a surface of height y: the top block, or the ground under a canopy well above it.
// Returns (heat, weight); weight 0 for cells not sampled yet or outside the window.
vec2 cellHeat(ivec2 cell, float y) {
    ivec2 local = cell - ivec2(TerrainOrigin);
    if (any(lessThan(local, ivec2(0))) || any(greaterThanEqual(local, ivec2(MAP)))) return vec2(0.0);
    ivec2 slot = (cell + ivec2(MAP * 4096)) % MAP;
    vec4 m = texelFetch(TerrainSampler, slot, 0);
    if (m.a <= 0.0) return vec2(0.0);
    float top = round(m.g * 255.0) + round(m.b * 255.0) * 256.0 - 1024.0;
    float heat = y < top - 1.5 ? m.a - 0.02 * Solar : m.r;
    return vec2(heat, 1.0);
}

void main() {
    vec2 texel = 1.0 / SensorSize;
    vec2 uv = texCoord;
    float depth = texture(DepthSampler, uv).r;
    vec3 position = viewAt(uv);
    vec3 look = normalize((InverseView * vec4(position, 0.0)).xyz);
    float luma = luminance(uv, texel);
    float range = length(position);
    float air = 0.30 + 0.03 * Solar;
    float background;
    if (depth > 0.99999) {
        // Clear sky: coldest overhead, warming toward the horizon's thick air.
        background = mix(0.21 + 0.02 * Solar, 0.07, smoothstep(-0.02, 0.45, look.y));
        range = 4000.0;
    } else {
        vec3 world = CameraOrigin + (InverseView * vec4(position, 0.0)).xyz;
        // Normal from the neighbouring cells, taking the nearer side so silhouettes do not smear across edges.
        vec3 px = viewAt(uv + vec2(texel.x, 0.0)), nx = viewAt(uv - vec2(texel.x, 0.0));
        vec3 py = viewAt(uv + vec2(0.0, texel.y)), ny = viewAt(uv - vec2(0.0, texel.y));
        vec3 dx = abs(px.z - position.z) < abs(position.z - nx.z) ? px - position : position - nx;
        vec3 dy = abs(py.z - position.z) < abs(position.z - ny.z) ? py - position : position - ny;
        vec3 normal = normalize(cross(dx, dy) + vec3(0.0, 0.0, 0.00001));
        if (dot(normal, position) > 0.0) normal = -normal;
        vec3 surface = normalize((InverseView * vec4(normal, 0.0)).xyz);
        // Material blended between the four nearest map cells; unmapped cells fall back to generic ground.
        vec2 g = world.xz / CELL - 0.5;
        ivec2 c = ivec2(floor(g));
        vec2 f = g - floor(g);
        vec2 h00 = cellHeat(c, world.y), h10 = cellHeat(c + ivec2(1, 0), world.y);
        vec2 h01 = cellHeat(c + ivec2(0, 1), world.y), h11 = cellHeat(c + ivec2(1, 1), world.y);
        float w00 = (1.0 - f.x) * (1.0 - f.y) * h00.y, w10 = f.x * (1.0 - f.y) * h10.y;
        float w01 = (1.0 - f.x) * f.y * h01.y, w11 = f.x * f.y * h11.y;
        float weight = w00 + w10 + w01 + w11;
        float generic = 0.345 + 0.065 * Solar;
        float mapped = weight > 0.0001 ? (h00.x * w00 + h10.x * w10 + h01.x * w01 + h11.x * w11) / weight : generic;
        vec2 fromCentre = abs(g - (TerrainOrigin + float(MAP / 2)));
        float edge = 1.0 - smoothstep(float(MAP / 2) - 14.0, float(MAP / 2) - 3.0, max(fromCentre.x, fromCentre.y));
        float base = mix(generic, mapped, clamp(weight, 0.0, 1.0) * edge);
        // Soil moisture and exposure vary smoothly over the ground.
        float broad = (field(world.xz, 0.025, 1) - 0.5) * 0.06;
        float patches = (field(world.xz, 0.16, 2) - 0.5) * 0.04;
        float fine = (field(world.xz + world.y * 0.3, 0.9, 3) - 0.5) * 0.014;
        float exposure = Solar * 0.04 * max(0.0, dot(surface, normalize(vec3(-0.45, 0.85, 0.25)))) - Solar * 0.012;
        // Local contrast of the visible picture carries shapes (walls, roads, edges), gently.
        float neighbours = (log(luminance(uv + vec2(texel.x, 0.0), texel) + 0.04) + log(luminance(uv - vec2(texel.x, 0.0), texel) + 0.04)
                          + log(luminance(uv + vec2(0.0, texel.y), texel) + 0.04) + log(luminance(uv - vec2(0.0, texel.y), texel) + 0.04)) * 0.25;
        float detail = clamp(log(luma + 0.04) - neighbours, -0.5, 0.5) * 0.07;
        background = base + broad + patches + fine + exposure + detail + 0.02 * (sqrt(max(0.0, luma)) - 0.5);
    }
    // Air between camera and ground washes contrast toward its own temperature.
    float wash = smoothstep(90.0, 900.0, range) * 0.55;
    background = mix(background, air, depth > 0.99999 ? 0.0 : wash);
    // Hot bodies: average the mask over the cell, weighted by coverage.
    vec2 q = texel * 0.25;
    vec4 a = texture(HeatSampler, uv + vec2(-q.x, -q.y)), b = texture(HeatSampler, uv + vec2(q.x, -q.y));
    vec4 d = texture(HeatSampler, uv + vec2(-q.x, q.y)), e = texture(HeatSampler, uv + vec2(q.x, q.y));
    float coverage = (a.a + b.a + d.a + e.a) * 0.25;
    float body = coverage > 0.0 ? (a.r * a.a + b.r * b.a + d.r * d.a + e.r * e.a) / (coverage * 4.0) : background;
    body = mix(body, air, wash * 0.6);
    float signal = mix(background, body, coverage);
    float noise = hash(ivec3(ivec2(floor(uv * SensorSize)), int(floor(Time * 25.0)) + 7)) - 0.5;
    float value = clamp((signal - Level) / max(0.2, Span) + 0.5 + noise * 0.01, 0.025, 0.975);
    fragColor = vec4(vec3(value), 1.0);
}
