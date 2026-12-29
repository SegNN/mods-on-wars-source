#version 150

// Fire in the mod's own manner (com.irondrone.client.Fires), the same pixels as its smoke (smoke.fsh): square pixels a
// sixteenth of a block (coarser far off), each one flat colour or not there at all, thinning from its edges in and then
// scattered through it, as the smoke does; moving a step a tick. Four looks to choose from (ClientConfig fireStyle,
// here Style 0 to 3), all in a fire's five flat shades (pale yellow, yellow, orange, red-orange, dark red) and cooling
// into the smoke's own grey tones, lit from above:
//   0 «клубы»   lumps run together as the smoke's puffs are, hottest deep in, a flame a column of lumps rising
//   1 «языки»   the game's own fire: pixel columns flickering each on its own, yellow at the foot to red at the tips,
//               gaps rising through them; a fireball flares out all round in tongues
//   2 «магма»   lumps as 0, crusted dark red with glowing cracks running through, as a magma block
//   3 «свечение» a body of burning gas (noise) in the five shades, inside a soft glow of its own light
// What a quad carries:
//   UV0       its place in the fire, -1 to 1 each way (a flame: its foot at v = -1, its tip at v = 1; a spark: its
//             tail at v = -1, its head at v = 1)
//   Color.r   a seed, so that no two are alike
//   Color.g   what it is and how sooty, (kind + 0.05 + 0.9 * soot) / 4: kind 0 a ball of fire, 1 a flame, 2 a blast's
//             flash, 3 an ember or a spark
//   Color.b   how far it has burnt: 0 just lit (hottest), 1 burnt out
//   Color.a   how much of it there is (it thins away)
//   Normal.x  its half-width, sqrt(blocks / 16)
//   Normal.y  its half-height, sqrt(blocks / 16)
//   Normal.z  its pixels a block / 16
// Written premultiplied (blend ONE, ONE_MINUS_SRC_ALPHA): a pixel of fire or smoke covers what is behind it; the glow
// of look 3 adds on. Drawn in two passes as the game draws its particles (Pass, see Fires): first its solid pixels, no
// blending, into the depth as the game's opaque particles are, before the translucent blocks and the smoke (so smoke in
// front of a fire veils it, smoke behind it is hidden by it); then, after the smoke, only the glow of look 3, added on.
// Pass 0 both at once (under a shader pack, drawn after it).

in vec2 uv;
in vec4 vertexColor;
in vec3 info;
in float vertexDistance;

uniform mat4 ProjMat;
uniform vec4 ColorModulator;
// the scene's depth, when Soft > 0
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float GameTime;
uniform float FogStart;
uniform float FogEnd;
// > 0: it thins out where it meets what is behind it (the ground, a wall), no hard line along the cut
uniform float Soft;
// the light the sky throws on the smoke: grey by day, next to nothing at night
uniform vec3 Ambient;
// which look, 0 to 3
uniform float Style;
// what of it this pass draws: 0 all of it (blended), 1 its solid pixels (no blending, written into the depth), 2 only the
// glow round it (added on)
uniform float Pass;
// the fog's colour, for the solid pass (nothing behind it to fade into)
uniform vec4 FogColor;

out vec4 fragColor;

vec3 hash33(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx) * 2.0 - 1.0;
}

// gradient noise, about -1 to 1
float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = dot(hash33(i), f);
    float b = dot(hash33(i + vec3(1.0, 0.0, 0.0)), f - vec3(1.0, 0.0, 0.0));
    float c = dot(hash33(i + vec3(0.0, 1.0, 0.0)), f - vec3(0.0, 1.0, 0.0));
    float d = dot(hash33(i + vec3(1.0, 1.0, 0.0)), f - vec3(1.0, 1.0, 0.0));
    float e = dot(hash33(i + vec3(0.0, 0.0, 1.0)), f - vec3(0.0, 0.0, 1.0));
    float g = dot(hash33(i + vec3(1.0, 0.0, 1.0)), f - vec3(1.0, 0.0, 1.0));
    float h = dot(hash33(i + vec3(0.0, 1.0, 1.0)), f - vec3(0.0, 1.0, 1.0));
    float k = dot(hash33(i + vec3(1.0, 1.0, 1.0)), f - vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(a, b, u.x), mix(c, d, u.x), u.y), mix(mix(e, g, u.x), mix(h, k, u.x), u.y), u.z);
}

// turbulence: each octave twice as fine and turned, half as strong, changing a little faster
float fbm3(vec3 p, int octaves) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        if (i >= octaves) break;
        v += a * noise(p);
        p.xy = mat2(1.6, 1.2, -1.2, 1.6) * p.xy;
        p.z *= 1.7;
        p += vec3(7.13, 3.71, 1.93);
        a *= 0.5;
    }
    return v;
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

// value noise, 0 to 1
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

// a fire's five flat shades, hottest first
const vec3 FIRE[5] = vec3[5](vec3(1.0, 0.95, 0.72), vec3(1.0, 0.82, 0.27), vec3(1.0, 0.57, 0.12), vec3(0.87, 0.32, 0.08),
        vec3(0.55, 0.15, 0.06));
// the smoke's tones (as smoke.fsh): its undersides in shadow, up to its lit tops
const vec3 TONE[4] = vec3[4](vec3(0.53, 0.55, 0.58), vec3(0.71, 0.72, 0.74), vec3(0.87, 0.87, 0.87), vec3(1.0));

// heat 1 (or more) the hottest shade, down to 0 the dark red
vec3 fireShade(float heat) {
    return FIRE[int(clamp(floor((1.0 - heat) * 5.0), 0.0, 4.0))];
}

// soot that no longer burns: the smoke's grey in its tones by how it is lit, warm where the fire is under it
vec3 smokeShade(float lit, float warm) {
    vec3 grey = vec3(0.3, 0.29, 0.29) * (Ambient * 1.6 + 0.2);
    return grey * TONE[int(clamp(floor(lit * 4.0), 0.0, 3.0))] + vec3(0.55, 0.2, 0.05) * (floor(clamp(warm, 0.0, 1.0) * 3.0) / 3.0) * 0.5;
}

// how far inside a lumpy puff a point is (0 at its edge, about 1 deep in): a few lumps run together as the smoke's are,
// rolling slowly, their edges stirred
float lumps(vec2 p, float s, float t) {
    float k = 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float a = s * 6.2831853 + fi * 2.39996 + t * (0.12 + 0.1 * fract(fi * 0.37)) * (mod(fi, 2.0) * 2.0 - 1.0);
        float dist = i == 0 ? 0.0 : 0.28 + 0.3 * fract(s * 13.7 + fi * 0.37);
        vec2 c = vec2(cos(a), sin(a) * 0.8 + 0.12) * dist;
        float r = (i == 0 ? 0.5 : 0.21 + 0.2 * fract(s * 7.3 + fi * 0.61) + 0.06 * step(0.0, c.y)) * (1.0 + 0.07 * sin(t * 2.3 + fi * 1.7));
        k += exp(6.0 * (1.0 - length(p - c) / r));
    }
    return log(k) / 6.0 + (fbm(p * 2.6 + vec2(s * 31.0, s * 17.0 - t * 0.5)) - 0.5) * 0.7;
}

// a flame as lumps: a steady foot, lumps swelling up out of it and shrinking as they climb, the next one under it
float column(vec2 p, float s, float t, float rate) {
    float k = exp(6.0 * (1.0 - length((p - vec2(0.0, -0.78)) * vec2(1.0, 1.7)) / 0.6));
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float y = fract(t * rate * 0.6 + fi / 5.0 + s * 3.1);
        vec2 c = vec2((fract(s * 7.1 + fi * 0.43) - 0.5) * 0.5 * y, -0.7 + y * 1.55);
        float r = mix(0.52, 0.1, y);
        k += exp(6.0 * (1.0 - length((p - c) * vec2(1.0, 0.75)) / r));
    }
    return log(k) / 6.0 + (fbm(p * vec2(2.6, 1.6) + vec2(s * 23.0, -t * rate * 1.5)) - 0.5) * 0.55;
}

// the game's own fire: each column of pixels reaching its own height, flickering, gaps rising through it. Returns how
// far inside (in the flame's height) and how hot (1 at the foot, 0 at the column's top)
vec2 tongues(vec2 p, float column, float rows, float s, float t, float rate) {
    float y = p.y * 0.5 + 0.5;
    float h = (1.0 - p.x * p.x * 0.85) * (0.45 + 0.55 * vnoise(vec2(column * 0.8 + s * 40.0, t * rate * 3.0)));
    float gaps = vnoise(vec2(column * 0.6 + s * 13.0, y * rows * 0.3 - t * rate * 5.0));
    float inside = h - y - (gaps - 0.45) * 0.35 * y;
    return vec2(inside, 1.0 - y / max(h, 0.05));
}

// a fireball in tongues: flaring out all round, longer upward; how far inside and how hot
vec2 flares(vec2 p, float s, float t) {
    float r = length(p);
    vec2 dir = p / max(r, 1.0e-4);
    float reach = 0.3 + 0.6 * pow(fbm(dir * 3.0 + vec2(s * 17.0, t * 0.9)), 1.5) + 0.15 * max(dir.y, 0.0);
    return vec2(reach - r, 1.0 - r / reach);
}

// the cracks of a crust: 1 on a crack, 0 on a plate (cells' second distance less their first)
float cracks(vec2 q) {
    vec2 i = floor(q), f = fract(q);
    float d1 = 8.0, d2 = 8.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(float(x), float(y));
            vec2 r = g + hash22(i + g) - f;
            float d = dot(r, r);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return 1.0 - smoothstep(0.05, 0.22, sqrt(d2) - sqrt(d1));
}

// a ball of fire: a roiling lump of burning gas, big rounded lobes over finer folds, hottest in its middle, burning out
// from its edge in and cooling into black smoke
vec3 ball(vec2 p, float t, float seed, float life, float size) {
    float r = length(p);
    float ang = seed * 6.2831853;
    p = mat2(cos(ang), sin(ang), -sin(ang), cos(ang)) * p;
    // a big one has more lobes for its size, and rolls more slowly
    float detail = 1.3 + 0.5 * clamp(log(1.0 + size), 0.0, 2.2);
    float slow = t * 0.5 / sqrt(max(size, 0.25));
    vec3 q = vec3(p * detail, slow + seed * 37.0);
    q.y -= slow * 0.6;
    // swelling as it burns: its lobes open out
    q.xy *= 1.0 - 0.2 * life;
    vec2 warp = vec2(noise(q * 0.8), noise(q * 0.8 + vec3(5.2, 1.3, 2.8))) * 0.9;
    // the lobes make its outline; the finer folds only its light
    float lobes = fbm3(vec3(q.xy + warp * 1.2, q.z), 3);
    float folds = fbm3(vec3(q.xy * 3.0 + warp * 2.0, q.z * 1.6), 2);
    float body = 1.0 - length(p + warp * 0.15) / 0.8;
    float shape = body + lobes * 0.8 + folds * 0.12;
    float dens = smoothstep(0.0, 0.4, shape) * (0.5 + 0.5 * sqrt(clamp(1.0 - r * r, 0.0, 1.0)));
    dens *= 1.0 - smoothstep(0.84, 1.0, r);
    // hottest in its heart, in rings out to its rim (bent by its lobes), burning out from the rim in
    float hot = clamp(body * 0.9 + lobes * 0.5 + folds * 0.25 + 0.42 - 1.15 * life, 0.0, 1.0);
    float peak = mix(1900.0, 1150.0, smoothstep(0.0, 0.85, life));
    float temp = mix(900.0, peak, hot);
    return vec3(dens, temp, clamp(body + 0.6 - life, 0.0, 1.0));
}

// a flame: a tongue of burning gas licking up, broad and steady at its foot, swaying and torn into flickering wisps
// toward its tip, yellow in its body, redder at its edges and tip
vec3 flame(vec2 p, float t, float seed, float life, float size) {
    float y = p.y * 0.5 + 0.5;
    // a flame puffs about 1.5 / sqrt(its width in metres) times a second: a small one quick, a big one slow
    float rate = 1.5 / sqrt(max(size * 1.2, 0.15));
    float up = t * rate * 1.8;
    float lean = fbm3(vec3(seed * 13.7, t * rate * 0.3, 5.1), 2);
    vec3 q = vec3(p.x * 1.1, y * 1.8 - up, t * rate * 0.5 + seed * 29.0);
    // eddies rising through it
    vec2 warp = vec2(fbm3(q, 3), fbm3(q + vec3(3.1, 7.7, 1.3), 3));
    float x = p.x - (warp.x * 0.6 + lean * 0.8) * y * (0.3 + y);
    float foot = (y - 0.15) / 0.22;
    float width = 0.72 * pow(max(1.0 - y, 0.0), 0.6) * (1.0 + 0.35 * exp(-foot * foot)) * (0.85 + 0.3 * fract(seed * 5.3));
    float d = 1.0 - abs(x) / max(width, 0.02);
    float n = fbm3(vec3(x * 2.2 + warp.x * 0.8, y * 3.2 - up * 1.6 + warp.y * 0.8, q.z * 1.3), 4);
    d += n * (0.4 + 1.4 * y) + warp.y * 0.3 * y;
    float dens = smoothstep(0.0, 0.5, d) * smoothstep(0.0, 0.08, y) * (1.0 - smoothstep(0.82, 1.0, y));
    float core = smoothstep(0.15, 1.0, d);
    float temp = mix(1850.0, 1150.0, pow(y, 0.8)) * mix(0.86, 1.0, core) + n * 200.0 - life * 260.0;
    return vec3(dens, temp, clamp(1.0 - y, 0.0, 1.0));
}

// distance along the view of a depth-buffer value, for this perspective
float far(float depth) {
    return ProjMat[3][2] / (depth * 2.0 - 1.0 + ProjMat[2][2]);
}

void main() {
    float sort = vertexColor.g * 4.0;
    float kind = floor(sort);
    float soot = clamp((fract(sort) - 0.05) / 0.9, 0.0, 1.0);
    float seed = vertexColor.r;
    float life = vertexColor.b;
    float amount = vertexColor.a;
    int style = int(Style + 0.5);
    vec2 extent = 16.0 * info.xy * info.xy;
    float size = max(extent.x, extent.y);
    // the pixel this is in: a sixteenth of a block (coarser far off), as the smoke's
    vec2 n = max(floor(extent * max(info.z * 16.0, 0.25) + 0.5), vec2(1.0));
    vec2 cell = floor((uv + 1.0) * n);
    vec2 p = (cell + 0.5) / n - 1.0;
    if (kind > 2.5) {
        // an ember or a spark: an odd number of pixels each way, so there is one in its middle, where it is hottest (a
        // speck is one pixel, the whole quad); split in two each way, none would be, and none would show
        vec2 count = max(floor(extent * max(info.z * 16.0, 0.25) * 2.0 + 0.5), vec2(1.0));
        count = floor(count * 0.5) * 2.0 + 1.0;
        cell = min(floor((uv + 1.0) * 0.5 * count), count - 1.0);
        p = (cell + 0.5) / count * 2.0 - 1.0;
    }
    // a step a tick
    float t = floor(GameTime * 24000.0) / 20.0;
    if (Soft > 0.0) {
        float scene = texture(Sampler0, gl_FragCoord.xy / ScreenSize).r;
        amount *= clamp((far(scene) - far(gl_FragCoord.z)) / clamp(size * 0.5, 0.15, 2.5), 0.0, 1.0);
    }
    // a flame puffs about 1.5 / sqrt(its width) times a second
    float rate = 1.5 / sqrt(max(size * 1.2, 0.15));

    // how far inside its outline (0 on it), how hot (1 the hottest shade, below 0 cooled to soot), how it is lit
    // (0 to 1, for the soot), how warm the fire under the soot leaves it
    float inside, heat, lit, warm;
    float glow = 0.0;
    // a cinder's own colour (an ember that says it is sooty: PixelParticle.cinder), else below 0
    vec3 cinder = vec3(-1.0);
    if (kind > 2.5 && soot > 0.5) {
        // a pale heart in orange pixels, swelling and sinking smoothly, shrinking to its heart as it burns out; a lone
        // pixel (its tail, or far off) a shade redder
        float r = length(p);
        float pulse = 0.5 + 0.5 * sin(t * (4.0 + 4.0 * seed) + seed * 36.0);
        // each its own shade, some more golden, some redder
        float h = 0.22 + r * 1.9 + life * 1.2 - pulse * 0.4 + 0.35 * (fract(seed * 7.31 + 0.17) - 0.5)
                + (max(floor(size * max(info.z * 16.0, 0.25) * 2.0 + 0.5), 1.0) < 1.5 ? 0.45 : 0.0)
                // white-hot as it comes up (PixelParticle.kindle), told by how far its soot is under 1
                - 1.5 * clamp((1.0 - soot) / 0.45, 0.0, 1.0);
        inside = 0.95 - 0.55 * smoothstep(0.6, 1.0, life) - r;
        heat = 1.0;
        lit = 0.5;
        warm = 0.0;
        cinder = h < 0.3 ? vec3(1.0, 0.97, 0.78) : h < 0.75 ? vec3(1.0, 0.84, 0.42) : h < 1.2 ? vec3(1.0, 0.66, 0.18)
                : h < 1.75 ? vec3(1.0, 0.46, 0.08) : vec3(0.93, 0.3, 0.04);
    } else if (kind > 2.5) {
        // an ember or a spark: a pixel or a few, the hottest in its middle
        float d = exp(-dot(p, p) * 3.5) * (0.7 + 0.3 * (p.y * 0.5 + 0.5));
        inside = d - 0.4;
        heat = d * 1.1 - life * 0.9 + 0.1 * noise(vec3(seed * 91.0, t * 9.0, 0.5));
        lit = 0.5;
        warm = 0.0;
        if (style == 3) glow = pow(max(1.0 - length(uv), 0.0), 3.0) * 0.5;
    } else if (kind > 1.5) {
        // a blast's flash: one ball of fire bursting, no two alike, its edge torn into tongues, its shades in clots of
        // burning gas (they lay in even rings until 2026-12-21: a target, not a fire); gone in a few frames
        float r = length(p);
        vec2 dir = p / max(r, 1.0e-4), own = vec2(seed * 41.0, seed * 17.0);
        float torn = fbm(dir * 1.5 + own) * 0.55 + fbm(dir * 4.5 + own.yx) * 0.45;
        float reach = (0.52 + 0.46 * smoothstep(0.3, 0.8, torn)) * (0.88 + 0.2 * life);
        vec2 q = p * 2.0 + own;
        q += (vec2(fbm(q + 3.1), fbm(q + 9.7)) - 0.5) * 2.0;
        float clots = fbm(q * 1.5) - 0.5;
        inside = min(reach - r + clots * 0.3 * smoothstep(0.1, 0.5, r) - life * 0.1, 0.97 - r);
        heat = 1.3 - 0.62 * r / reach + clots * 1.5 - life * 0.75;
        lit = 0.5;
        warm = 0.0;
        if (style == 3) glow = pow(max(1.0 - length(uv), 0.0), 2.0) * 0.6;
    } else if (style == 1) {
        if (kind < 0.5) {
            vec2 f = flares(p, seed, t * 0.7);
            inside = f.x;
            heat = f.y * 1.3 + 0.15 - life * 1.35;
        } else {
            vec2 f = tongues(p, cell.x, n.y * 2.0, seed, t, rate);
            inside = f.x;
            heat = f.y * 1.1 + 0.05 - life * 0.4;
        }
        lit = clamp(0.5 + p.y * 0.35 + (vnoise(p * 4.0 + seed * 9.0) - 0.5) * 0.4, 0.0, 1.0);
        warm = clamp(1.0 - length(p) + 0.4 - life, 0.0, 1.0);
    } else if (style == 3) {
        vec3 f = kind < 0.5 ? ball(p * 1.3, t, seed, life, size) : flame(vec2(p.x * 1.25, p.y * 1.12 + 0.1), t, seed, life, size);
        inside = f.x - 0.4;
        heat = (f.y - 1000.0) / 850.0;
        lit = clamp(0.5 + p.y * 0.35 + (vnoise(p * 4.0 + seed * 9.0) - 0.5) * 0.4, 0.0, 1.0);
        warm = f.z;
        // its own light round it, smooth (not in pixels), fading as it burns out
        float r = kind < 0.5 ? length(uv) : length((uv - vec2(0.0, -0.25)) * vec2(1.0, 0.75));
        glow = pow(max(1.0 - r, 0.0), 2.5) * (1.0 - life) * (kind < 0.5 ? 0.6 : 0.45);
    } else {
        // the lumps, 0 «клубы» and 2 «магма»
        float f = kind < 0.5 ? lumps(p * 1.05, seed, t * 0.6) : column(p, seed, t, rate);
        inside = f;
        // lit from above and a little to one side, as the smoke: the field's slope taken as its surface
        vec2 e = 1.0 / n;
        float gx = ((kind < 0.5 ? lumps((p + vec2(e.x, 0.0)) * 1.05, seed, t * 0.6) : column(p + vec2(e.x, 0.0), seed, t, rate)) - f) / e.x;
        float gy = ((kind < 0.5 ? lumps((p + vec2(0.0, e.y)) * 1.05, seed, t * 0.6) : column(p + vec2(0.0, e.y), seed, t, rate)) - f) / e.y;
        vec3 normal = normalize(vec3(-gx, -gy, 1.2));
        float sun = dot(normal, normalize(vec3(-0.35, 0.85, 0.45)));
        lit = clamp(0.5 + 0.45 * sun + 0.18 * p.y + 0.12 * clamp(f, 0.0, 1.0), 0.0, 1.0);
        float y = p.y * 0.5 + 0.5;
        float body = kind < 0.5 ? f * 1.15 + 0.12 - life * 1.4 : f * 0.95 + (1.0 - y) * 0.35 - 0.05 - life * 0.45;
        if (style == 2) {
            // a crust going dark as it cools, glowing cracks through it, drifting slowly
            float crack = cracks(p * (kind < 0.5 ? 3.2 : 2.4) * vec2(1.0, kind < 0.5 ? 1.0 : 0.6) + vec2(seed * 19.0, -t * 0.25 * (kind < 0.5 ? 1.0 : 3.0)));
            heat = mix(body * 0.55 - 0.05, body + 0.35, crack);
            if (body < 0.0) heat = body;
        } else {
            heat = body + (sun - 0.3) * 0.35;
        }
        warm = clamp(f + 0.5 - life, 0.0, 1.0);
    }

    // thinning: from its edges in, then pixels scattered through it, as the smoke does
    float chance = hash12(cell + seed * 97.0);
    bool there = inside - (1.0 - amount) * 0.5 > 0.0 && chance <= amount * 1.6;
    // a flame, a flash, a spark leave no smoke of their own: what of them has cooled is gone
    if (kind > 0.5 && heat < 0.0) there = false;
    int pass = int(Pass + 0.5);
    vec3 colour;
    float cover;
    if (there) {
        if (pass == 2) discard;
        colour = heat >= 0.0 ? fireShade(heat) : smokeShade(lit, warm);
        cover = 1.0;
        if (kind > 1.5 && kind < 2.5 && heat > 1.0) colour = vec3(1.0, 1.0, 0.94);
        if (cinder.r >= 0.0) colour = cinder;
    } else if (glow > 0.0 && pass != 1) {
        // look 3: the glow round it, added on
        colour = vec3(1.0, 0.5, 0.16) * glow * amount * (kind > 1.5 && kind < 2.5 ? 1.6 : 1.0);
        cover = 0.0;
    } else {
        discard;
    }

    if (FogEnd > FogStart) {
        float fog = smoothstep(FogStart, FogEnd, vertexDistance);
        if (pass == 1) {
            // solid, as the game's opaque particles: into the fog's colour
            colour = mix(colour, FogColor.rgb, fog * FogColor.a);
        } else {
            colour *= 1.0 - fog;
            cover *= 1.0 - fog;
        }
    }
    fragColor = vec4(colour, cover) * ColorModulator;
}
