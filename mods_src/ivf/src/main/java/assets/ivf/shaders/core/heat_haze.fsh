#version 150

// IVF heat haze: the shimmer of what lies behind hot air (a jet's wake, an exhaust, a hot engine deck, a fire), as a screen-space refraction of the finished picture.
// Hot air has a lower refractive index; its turbulent cells bend the rays through them by a few milliradians, so the background seen through them wobbles.
// Each source is a tapered capsule A..B (camera-relative metres) with a strength in radians of bending, the speed the gas carries its cells along (m/s) and the size
// of the cells (their spatial frequency, 1/m). Per pixel: the ray's closest approach to each capsule, the length of the chord through it, whether that air lies in
// front of what the pixel shows; the bending is a flowing value noise sampled at the point of closest approach, its sum turned into a picture offset (radians times
// the focal length in pixels). Pixels whose displaced sample lands on something nearer than the hot air keep their own colour (no smearing of the foreground).

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
// 4 texels a source (one row each): A + radius at A; B + radius at B; flow (m/s) + strength (rad); cell frequency, fade-in end, fade-out start, unused
uniform sampler2D SourceSampler;
uniform mat4 InvViewProj;
uniform int SourceCount;
uniform vec2 ScreenSize;
// x time (s), y focal length (pixels per radian), z the player's strength, w debug (1: tint the hot air)
uniform vec4 Params;
// the camera's world position, wrapped (the noise is fixed in the world, not on the screen)
uniform vec3 CameraPos;

in vec2 texCoord;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i + vec3(0, 0, 0)), hash(i + vec3(1, 0, 0)), f.x),
                   mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
                   mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float sceneDistance(vec2 uv) {
    float depth = texture(DepthSampler, uv).r;
    vec4 p = InvViewProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return length(p.xyz / p.w);
}

void main() {
    vec4 near = InvViewProj * vec4(texCoord * 2.0 - 1.0, -1.0, 1.0);
    vec4 far = InvViewProj * vec4(texCoord * 2.0 - 1.0, 1.0, 1.0);
    vec3 dir = normalize(far.xyz / far.w - near.xyz / near.w);
    float tScene = sceneDistance(texCoord);
    float time = Params.x;
    float focal = Params.y;

    vec2 bend = vec2(0.0);
    float amount = 0.0;
    float tFront = 1e9;
    for (int i = 0; i < SourceCount; i++) {
        vec4 s0 = texelFetch(SourceSampler, ivec2(0, i), 0);
        vec4 s1 = texelFetch(SourceSampler, ivec2(1, i), 0);
        vec3 a = s0.xyz;
        vec3 u = s1.xyz - a;
        float c = dot(u, u);
        // closest approach of the ray (from the eye along dir) and the axis a..b
        float b = dot(dir, u);
        float d = dot(dir, a);
        float e = dot(u, a);
        float denom = c - b * b;
        float s = denom > 1e-6 ? clamp((b * d - e) / denom, 0.0, 1.0) : 0.0;
        float t = dot(dir, a + u * s);
        s = c > 1e-6 ? clamp(dot(dir * t - a, u) / c, 0.0, 1.0) : 0.0;
        t = max(dot(dir, a + u * s), 0.0);
        vec3 axis = a + u * s;
        float r = mix(s0.w, s1.w, s);
        vec3 off = dir * t - axis;
        float dist2 = dot(off, off);
        if (dist2 >= r * r) continue;
        float halfChord = sqrt(r * r - dist2);
        float tNear = t - halfChord;
        if (tNear >= tScene) continue;
        vec4 s2 = texelFetch(SourceSampler, ivec2(2, i), 0);
        vec4 s3 = texelFetch(SourceSampler, ivec2(3, i), 0);
        // the hot air the ray crosses in front of the surface, the core hotter than the edge, faded in off the source and out at the plume's end
        float visible = clamp((tScene - tNear) / max(2.0 * halfChord, 1e-3), 0.0, 1.0);
        float core = 1.0 - dist2 / (r * r);
        float along = smoothstep(0.0, max(s3.y, 1e-3), s) * (1.0 - smoothstep(s3.z, 1.0, s));
        float w = s2.w * core * core * along * visible;
        // no shimmer finer than the screen can show: cells under a few pixels fade out instead of sparkling
        float cellPixels = focal / (s3.x * max(t, 0.05));
        w *= smoothstep(2.5, 8.0, cellPixels);
        if (w <= 0.0) continue;
        vec3 q = (dir * t + CameraPos - s2.xyz * time) * s3.x;
        vec3 q2 = (dir * t + CameraPos - s2.xyz * time * 1.7) * (s3.x * 2.3) + vec3(time * 0.9);
        vec2 n = vec2(noise(q), noise(q + vec3(17.3, 9.1, 4.7))) - 0.5;
        n += 0.5 * (vec2(noise(q2 + vec3(3.1, 41.7, 8.2)), noise(q2 + vec3(29.5, 2.3, 13.9))) - 0.5);
        bend += n * w;
        amount += w;
        tFront = min(tFront, max(tNear, 0.0));
    }

    vec3 base = texture(SceneSampler, texCoord).rgb;
    if (amount <= 0.0) {
        fragColor = vec4(base, 1.0);
        return;
    }
    vec2 shift = bend * 2.6 * Params.z * focal / ScreenSize;
    vec2 uv1 = clamp(texCoord + shift, vec2(0.0), vec2(1.0));
    vec2 uv2 = clamp(texCoord + shift * 0.6 + vec2(-shift.y, shift.x) * 0.25, vec2(0.0), vec2(1.0));
    // a displaced sample that lands on something in front of the hot air would drag the foreground into it: that one keeps the pixel's own colour
    vec3 c1 = sceneDistance(uv1) < tFront ? base : texture(SceneSampler, uv1).rgb;
    vec3 c2 = sceneDistance(uv2) < tFront ? base : texture(SceneSampler, uv2).rgb;
    vec3 color = mix(c1, c2, 0.35);
    if (Params.w > 0.5) color = mix(color, vec3(1.0, 0.2, 0.1), clamp(amount * 120.0, 0.0, 0.6));
    fragColor = vec4(color, 1.0);
}
