#version 150
// Air distortion of a blast: the shock ring bends what lies behind it as it runs out,
// then hot air over the cloud shimmers and calms. Pure refraction, no colour added.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform vec2 ScreenSize;
uniform vec3 Proj;          // m22, m32 of the projection, seconds
uniform vec4 Wave0; uniform vec4 Wave1; uniform vec4 Wave2; uniform vec4 Wave3;   // centre px, ring radius px, strength
uniform vec4 Haze0; uniform vec4 Haze1; uniform vec4 Haze2; uniform vec4 Haze3;   // centre px, haze radius px, strength
uniform vec4 WaveDist;      // camera distance of each blast, blocks
uniform vec4 WaveRange;     // world radius of each wave, blocks (front of the sphere = dist - range)
in vec2 texCoord;
out vec4 fragColor;

float sceneDistance(vec2 uv) {
    float ndc = texture(DepthSampler, uv).r * 2.0 - 1.0;
    return Proj.y / max(1e-5, ndc + Proj.x);
}

vec2 contribution(vec4 wave, vec4 haze, float dist, float range, vec2 px, float sceneDist) {
    if (wave.w <= 0.0 && haze.w <= 0.0) return vec2(0.0);
    // things in front of the blast are not bent
    float behind = smoothstep(dist - range - 3.0, dist - range * 0.5, sceneDist);
    if (behind <= 0.0) return vec2(0.0);
    vec2 off = vec2(0.0);
    vec2 d = px - wave.xy;
    float len = length(d);
    vec2 dir = len > 0.001 ? d / len : vec2(0.0);
    if (wave.w > 0.0 && wave.z > 0.0) {
        float width = max(5.0, wave.z * 0.16);
        float x = (len - wave.z) / width;
        // the lens of a compressed shell: pulls in ahead of the front, pushes out behind it
        float lens = x * exp(-x * x) * 2.0;
        off += dir * lens * wave.w * width * 0.55;
    }
    if (haze.w > 0.0 && haze.z > 0.0) {
        vec2 h = px - haze.xy - vec2(0.0, haze.z * 0.25);
        float r = length(h * vec2(1.0, 0.8)) / haze.z;
        float fall = 1.0 - smoothstep(0.35, 1.0, r);
        if (fall > 0.0) {
            float t = Proj.z;
            float s = 6.2832 / max(8.0, haze.z * 0.22);
            vec2 q = px * s;
            vec2 shimmer = vec2(sin(q.y * 1.7 + t * 13.0 + sin(q.x * 0.9 + t * 3.0) * 1.6),
                                cos(q.x * 1.3 - t * 11.0 + sin(q.y * 1.1 - t * 2.0) * 1.4));
            off += shimmer * fall * haze.w * clamp(haze.z * 0.03, 1.0, 5.0);
        }
    }
    return off * behind;
}

void main() {
    vec2 px = texCoord * ScreenSize;
    float sceneDist = sceneDistance(texCoord);
    vec2 off = contribution(Wave0, Haze0, WaveDist.x, WaveRange.x, px, sceneDist)
             + contribution(Wave1, Haze1, WaveDist.y, WaveRange.y, px, sceneDist)
             + contribution(Wave2, Haze2, WaveDist.z, WaveRange.z, px, sceneDist)
             + contribution(Wave3, Haze3, WaveDist.w, WaveRange.w, px, sceneDist);
    vec2 uv = clamp(texCoord + off / ScreenSize, vec2(0.0), vec2(1.0));
    // do not pull foreground pixels into the bent background
    if (sceneDistance(uv) < sceneDist - 4.0) uv = texCoord;
    fragColor = vec4(texture(SceneSampler, uv).rgb, 1.0);
}
