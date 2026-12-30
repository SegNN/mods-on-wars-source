#version 150

// Round 237: one background of the main menu, alive: a picture and its map (how near, smoke, fire). SvoMenuScene fills the numbers and keeps them on the soundtrack.
uniform sampler2D Img;    // the picture
uniform sampler2D Map;    // r: how near (1 = at the camera, 0 = the sky), g: smoke and clouds, b: fire
uniform sampler2D Heli;   // the helicopter that crosses the sky

uniform vec4 View;        // shift of the camera (x, y), the nearness that stays in its place, alpha of the whole picture
uniform vec4 Crop;        // the shown part: centre (x, y), width, height
uniform vec4 Clock;       // seconds, loudness, stroke of the drums, width / height of the picture
uniform vec4 Lamp0;       // a light that breathes: u, v, radius, how much brighter now
uniform vec4 Lamp1;
uniform vec4 Lamp2;
uniform vec4 Lamp3;
uniform vec4 Man0;        // a fighter who breathes: u, v, half width, half height
uniform vec4 Man1;
uniform vec4 Boom;        // a flash behind the horizon: u, v, radius, strength
uniform vec4 Shot0;       // a tracer: head (u, v), tail (u, v)
uniform vec4 Shot1;
uniform vec4 Shot2;
uniform vec4 Shot3;
uniform vec4 Tint0;       // its colour with the strength in it, the nearest thing it may cross
uniform vec4 Tint1;
uniform vec4 Tint2;
uniform vec4 Tint3;
uniform vec4 Beam0;       // a searchlight: foot (u, v), its angle from the zenith, strength
uniform vec4 Beam1;
uniform vec4 Snow;        // how thick it falls, wind, speed, snow driven over the ground
uniform vec4 SnowCol;     // its colour, how strong
uniform vec4 RotA;        // the plane of a rotor: screen -> plane (one row each), a: turn, b: strength
uniform vec4 RotB;
uniform vec4 RotC;
uniform vec4 Fly0;        // a helicopter in the sky: centre (u, v), half width, half height
uniform vec4 Fly1;
uniform vec4 Haze;        // the colour of the far air, how much of it lies on the helicopters

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float near(vec2 u) {
    return texture(Map, clamp(u, 0.001, 0.999)).r;
}

vec2 breath(vec2 u, vec4 m, float phase) {
    if (m.z < 0.001) return u;
    vec2 q = (u - m.xy) / m.zw;
    float k = smoothstep(1.0, 0.2, length(q));
    return u + vec2(0.0, k * (0.0011 * sin(Clock.x * 1.7 + phase) + 0.0005));
}

float glow(vec2 u, vec4 l) {
    vec2 q = (u - l.xy) * vec2(Clock.w, 1.0);
    return l.w * exp(-dot(q, q) / max(l.z * l.z, 1e-5));
}

vec3 shot(vec2 u, float d, vec4 s, vec4 tint) {
    if (dot(tint.rgb, tint.rgb) < 1e-4) return vec3(0.0);
    vec2 a = vec2(Clock.w, 1.0), p = (u - s.zw) * a, b = (s.xy - s.zw) * a;
    float h = clamp(dot(p, b) / max(dot(b, b), 1e-7), 0.0, 1.0), r = length(p - b * h);
    return tint.rgb * h * (1.5 * smoothstep(0.0019, 0.0005, r) + 0.34 * exp(-r * r / 0.00007)) * step(d, tint.w);
}

float beam(vec2 u, vec4 b) {
    if (b.w < 0.001) return 0.0;
    vec2 p = (u - b.xy) * vec2(Clock.w, 1.0);
    float l = length(p), k = (atan(p.x, -p.y) - b.z) / 0.040;
    return b.w * exp(-k * k) * smoothstep(0.0, 0.05, l) * exp(-l * 1.25) * (0.75 + 0.5 * noise(u * vec2(9.0, 6.0) + Clock.x * 0.12));
}

// the level of a rotor "up" metres over its hub: the point of it under this pixel (1 = the tip of a blade), how near it is
vec3 disc(vec2 u, float up) {
    vec3 h = vec3(u.x, u.y + up * 1.452 * dot(RotC.xyz, vec3(u, 1.0)), 1.0);
    float w = dot(RotC.xyz, h);
    return vec3(dot(RotA.xyz, h) / w, dot(RotB.xyz, h) / w, 4.6 * w * inversesqrt(1.0 + dot((u - 0.5) * vec2(1.224, 0.689), (u - 0.5) * vec2(1.224, 0.689))));
}

// round 243: five thin blades on their sleeves, each at its own distance: what is behind the helicopter is hidden by it, the far ones fade in the storm
vec4 rotor(vec2 u, float d) {
    if (RotB.w < 0.001 || dot(RotC.xyz, vec3(u, 1.0)) < 0.004) return vec4(0.0);
    vec3 q = disc(u, 0.0);
    if (dot(q.xy, q.xy) > 1.3) return vec4(0.0);
    q = disc(u, 0.30 * dot(q.xy, q.xy));                                             // the ends stand a little higher than the hub
    vec2 g = fwidth(q.xy);
    float r = length(q.xy), e = max(g.x, g.y) + 1e-4, k = fract((atan(q.y, q.x) - RotA.w) / 1.2566371 + 0.5) - 0.5, side = r * sin(k * 1.2566371);
    float leaf = smoothstep(0.023 + e, 0.023 - e, abs(side)) * min(1.0, 0.040 / e), tail = k > 0.0 ? 0.42 * exp(-k * 13.0) : 0.0;
    float seen = smoothstep(-0.012, 0.006, q.z - d), far = mix(0.50, 1.0, smoothstep(0.13, 0.24, q.z));
    float a = max(0.86 * leaf, tail) * smoothstep(0.125, 0.140, r) * smoothstep(1.0 + e, 1.0 - e, r) + 0.035 * smoothstep(0.14, 0.30, r) * smoothstep(1.0, 0.97, r);
    vec3 c = mix(vec3(0.17, 0.20, 0.25), vec3(0.27, 0.31, 0.37), smoothstep(-0.010, 0.024, side)) * (0.92 + 0.10 * sin(RotA.w + floor((atan(q.y, q.x) - RotA.w) / 1.2566371 + 0.5) * 1.2566371));
    c = mix(c, vec3(0.84, 0.66, 0.16), smoothstep(0.955, 0.960, r) * 0.85);
    vec4 o = vec4(c, a * seen * far);
    if (r < 0.30) for (int i = 0; i < 12; i++) {                                     // the sleeves have a height: twelve slices of them, the lowest is the nearest
        float up = 0.06 - 0.021 * float(i);
        q = disc(u, up);
        r = length(q.xy);
        k = fract((atan(q.y, q.x) - RotA.w) / 1.2566371 + 0.5) - 0.5;
        float l = r * cos(k * 1.2566371), x = abs(r * sin(k * 1.2566371)), h = l > 0.085 ? 0.0110 : 0.0080;
        float cover = smoothstep(h + e * 0.7, h - e * 0.7, x) * smoothstep(0.018, 0.022, l) * smoothstep(0.140 + e * 0.5, 0.140 - e * 0.5, l) * (d < 0.10 ? 1.0 : smoothstep(0.2265, 0.2285, q.z));
        vec3 metal = mix(vec3(0.50, 0.58, 0.72), vec3(0.42, 0.50, 0.64), smoothstep(-0.0015, 0.0015, abs(l - 0.085) - 0.004)) * (0.94 + 0.10 * smoothstep(0.05, 0.0, abs(up + 0.06)));
        o = mix(o, vec4(i > 9 ? vec3(0.27, 0.33, 0.45) : metal, 1.0), cover);
    }
    return vec4(o.rgb, o.a * RotB.w);
}

vec4 heli(vec2 u, float d, vec4 f) {
    if (f.z < 0.0005 || d > 0.055) return vec4(0.0);
    vec2 p = (u - f.xy) / f.zw;
    if (abs(p.x) > 1.0 || abs(p.y) > 1.0) return vec4(0.0);
    vec4 c = texture(Heli, p * 0.5 + 0.5);
    return vec4(mix(c.rgb, Haze.rgb, Haze.w), c.a);
}

// one sheet of falling snow, n cells in the height of the picture: soft round flakes, drawn out a little along the way they fly (round 243: they were slanted squares)
float flakes(vec2 p, float n, float size, float speed, float seed, float many) {
    float t = Clock.x * Snow.z, lean = Snow.y * 0.35, px = n * fwidth(p.y);
    vec2 g = vec2(p.x + p.y * lean + t * Snow.y * speed, p.y) * n;
    float fall = 0.75 + 0.5 * hash(vec2(floor(g.x), seed));
    g.y -= t * speed * n * fall;
    vec2 i = floor(g), f = fract(g) - 0.5;
    float a = hash(i + seed), b = hash(i * 1.37 + seed + 7.7);
    if (a > Snow.x * many) return 0.0;
    vec2 way = vec2(-Snow.y * (1.0 + 0.35 * fall), fall);
    float s = size * (0.60 + 0.55 * b), k = max(s, 0.80 * px), drawn = k + min(0.16, length(way) * speed * Snow.z * n * 0.0065), room = max(0.0, 0.46 - drawn);
    vec2 q = f - (vec2(fract(a * 57.3), fract(b * 91.7)) * 2.0 - 1.0) * room * vec2(0.90, 1.0);
    q.x -= q.y * lean + 0.05 * sin(Clock.x * 1.3 + b * 40.0) * room;
    way = normalize(way);
    float h = length(vec2(dot(q, way) / drawn, (q.x * way.y - q.y * way.x) / k));
    return smoothstep(1.0, 0.15, h) * (0.50 + 0.50 * b) * s * s / (k * k);
}

void main() {
    vec2 s = Crop.xy + (texCoord - 0.5) * Crop.zw, u = s;
    for (int i = 0; i < 6; i++) u = s + View.xy * (near(u) - View.z);
    u = breath(breath(u, Man0, 0.0), Man1, 1.9);
    vec3 m = texture(Map, clamp(u, 0.001, 0.999)).rgb;
    float t = Clock.x, d = m.r;

    // smoke rolls, fire licks: the picture is taken from a little aside, never from something nearer
    vec2 w = u + (vec2(noise(u * vec2(11.0, 8.0) + vec2(t * 0.09, t * 0.42)), noise(u * vec2(9.0, 11.0) + vec2(7.3 - t * 0.07, t * 0.36))) - 0.5) * vec2(0.016, 0.022) * m.g
               + (vec2(noise(u * vec2(70.0, 42.0) + vec2(0.0, t * 3.4)), noise(u * vec2(58.0, 36.0) + vec2(4.0, t * 4.3))) - 0.5) * vec2(0.008, 0.015) * m.b;
    if (near(w) > d + 0.03) w = u;
    vec3 c = texture(Img, clamp(w, 0.001, 0.999)).rgb;

    float lit = 1.0 + 0.05 * Clock.y + 0.07 * Clock.z + m.b * (0.30 * (noise(vec2(u.x * 30.0, t * 7.0)) - 0.5) + 0.45 * Clock.z);
    c *= lit + glow(u, Lamp0) + glow(u, Lamp1) + glow(u, Lamp2) + glow(u, Lamp3);

    // what happens in the sky and behind the horizon
    float far = smoothstep(0.17, 0.06, d), sky = smoothstep(0.050, 0.030, d);
    if (Boom.w > 0.001) {
        vec2 q = (u - Boom.xy) * vec2(Clock.w, 1.0);
        float r = dot(q, q) / (Boom.z * Boom.z);
        c += Boom.w * vec3(1.0, 0.55, 0.22) * (exp(-r) * far + 0.10 * exp(-r * 0.05));
    }
    c += (beam(u, Beam0) + beam(u, Beam1)) * vec3(0.50, 0.60, 0.86) * sky;
    vec4 h = heli(u, d, Fly0);
    c = mix(c, h.rgb, h.a);
    h = heli(u, d, Fly1);
    c = mix(c, h.rgb, h.a);
    c += shot(u, d, Shot0, Tint0) + shot(u, d, Shot1, Tint1) + shot(u, d, Shot2, Tint2) + shot(u, d, Shot3, Tint3);
    h = rotor(u, d);
    c = mix(c, h.rgb, h.a);

    // snow: driven over the ground, then five sheets of it in the gusts of the wind, the far ones behind what is near
    float low = smoothstep(0.50, 0.70, u.y) * smoothstep(0.60, 0.25, d);
    c = mix(c, SnowCol.rgb, Snow.w * low * smoothstep(0.35, 0.95, noise(u * vec2(4.0, 15.0) + vec2(-t * 0.55, 0.0)) * 0.65 + noise(u * vec2(11.0, 34.0) + vec2(-t * 1.1, 3.0)) * 0.45));
    vec2 p = s * vec2(Clock.w, 1.0);
    float gust = 0.72 + 0.56 * noise(vec2(u.x * 2.2 + t * 0.30 * Snow.y, u.y * 1.2 - t * 0.16));
    float f = 0.70 * flakes(p, 86.0, 0.080, 0.055, 1.0, 1.00) * step(d, 0.13);
    f = max(f, 0.80 * flakes(p, 52.0, 0.075, 0.095, 5.0, 0.95) * step(d, 0.24));
    f = max(f, 0.90 * flakes(p + View.xy * 0.3, 31.0, 0.068, 0.160, 9.0, 0.80) * step(d, 0.42));
    f = max(f, 0.85 * flakes(p + View.xy * 0.8, 17.0, 0.058, 0.270, 13.0, 0.55) * step(d, 0.70));
    f = max(f, 0.40 * flakes(p + View.xy * 2.0, 8.0, 0.055, 0.480, 17.0, 0.30)) * gust;
    c = mix(c, SnowCol.rgb, min(1.0, f * SnowCol.w));

    fragColor = vec4(c + (hash(gl_FragCoord.xy * 0.37) - 0.5) / 255.0, View.w);
}
