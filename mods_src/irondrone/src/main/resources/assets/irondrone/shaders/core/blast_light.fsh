#version 150

// The light of blasts and fires on what is round them, and the glow of the air they light (BlastLight): one pass over
// the whole frame. Each pixel's place comes back from the depth. A light is a hot body of some size: what it shines on
// takes its light falling off as the square of the distance, only on the sides turned to it (a little round the edge
// for a big body of flame), not where a wall or a hill stands between: looked up along the way through the blocks
// themselves (VolumeSampler: each light's blocks round it, how much of its light each stops), so a shadow lies the same
// from wherever it is seen and keeps to the blocks' edges, its edge soft (looked up toward four points of the flame's
// body, the same for every texel: no speckle). The air
// scatters some of it toward the eye all along each ray up to whatever the ray meets, so a fire stands in a glow that
// fades with distance, hidden behind what is in front of it: no flat discs, no stickers. On surfaces in the game's own
// manner: a light level that drops by one for each block it goes along the blocks' grid (so a diamond round the fire),
// a couple more round to a side turned away, shown through the game's own brightness curve and torchlight colour, and
// worked out once for each texel (a sixteenth of a block, on the blocks' own grid). Camera-relative world.

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
// each light's blocks (BlastLight.Volume): SIDE each way, how much of the light each stops (0 to 1); four blocks along x
// to a texel (r g b a), a layer of SIDE by SIDE for each z, 8 layers in a row; two lights' parts side by side
uniform sampler2D VolumeSampler;

uniform mat4 InvViewProj;
uniform float Count;
// 20 to a light: at xyz, radius (its body), surface light rgb, range, air light rgb, wrap, cloud (the size of the
// smoke and dust round it that glows), its blocks' part of VolumeSampler (-1: none yet, no shadows), the least corner of
// its blocks (from the camera's block), 3 spare
uniform float Lights[160];
// how bright the scene's own light is now, 1 by day, low at night: what a surface's colour is, from how it looks
uniform float Exposure;
// where the camera is within its block: the blocks' grid, from the camera-relative world
uniform vec3 CameraFrac;

in vec2 texCoord;

out vec4 fragColor;

vec3 unproject(vec2 ndc, float depth) {
    vec4 h = InvViewProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    return h.xyz / h.w;
}

const int SIDE = 40;

// the scene's place at a pixel (camera-relative), from the depth
vec3 placeAt(ivec2 px, ivec2 size) {
    px = clamp(px, ivec2(0), size - 1);
    float depth = texelFetch(DepthSampler, px, 0).r;
    return unproject((vec2(px) + 0.5) / vec2(size) * 2.0 - 1.0, depth);
}

// the points of a light's body its shadows are looked up toward (for its radius 2), round its middle
const vec3 BODY[4] = vec3[4](vec3(0.8, 0.3, 0.0), vec3(-0.8, 0.3, 0.0), vec3(0.0, -0.3, 0.8), vec3(0.0, -0.3, -0.8));

// how much of its light a block of a light's volume stops, 0 to 1 (outside the volume nothing)
float stops(ivec3 c, int slot) {
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, ivec3(SIDE)))) return 0.0;
    ivec2 t = ivec2((slot % 2) * (SIDE / 4 * 8) + (c.z % 8) * (SIDE / 4) + c.x / 4,
                    (slot / 2) * (SIDE * (SIDE / 8)) + (c.z / 8) * SIDE + c.y);
    vec4 v = texelFetch(VolumeSampler, t, 0);
    int k = c.x % 4;
    return k == 0 ? v.r : (k == 1 ? v.g : (k == 2 ? v.b : v.a));
}

// how much of light o gets from `from` to `to` (camera-relative) through its blocks: block by block along the way (each
// one the way crosses, as far as it goes through it), past the first `skip` of it; a block's worth or so stops it
float reaches(vec3 from, vec3 to, int o, float skip) {
    float slotF = Lights[o + 13];
    if (slotF < 0.0) return 1.0;
    int slot = int(slotF + 0.5);
    // in the volume's own blocks, 0 to SIDE each way
    vec3 a = from + CameraFrac - vec3(Lights[o + 14], Lights[o + 15], Lights[o + 16]);
    vec3 way = to - from;
    float len = length(way);
    if (len <= skip) return 1.0;
    vec3 dir = way / len;
    // only the part of the way inside the volume (nothing outside it stops anything)
    vec3 safe = vec3(abs(dir.x) < 1.0e-5 ? 1.0e-5 : dir.x, abs(dir.y) < 1.0e-5 ? 1.0e-5 : dir.y, abs(dir.z) < 1.0e-5 ? 1.0e-5 : dir.z);
    vec3 t0 = -a / safe, t1 = (vec3(float(SIDE)) - a) / safe;
    vec3 nearT = min(t0, t1), farT = max(t0, t1);
    float enter = max(max(nearT.x, nearT.y), max(nearT.z, 0.0));
    float leave = min(min(farT.x, farT.y), min(farT.z, len));
    if (leave <= max(enter, skip)) return 1.0;
    a += dir * (enter + 1.0e-4);
    float end = leave - enter;
    skip -= enter;

    ivec3 cell = ivec3(floor(a));
    ivec3 go = ivec3(sign(dir));
    vec3 delta = 1.0 / max(abs(dir), vec3(1.0e-5));
    vec3 f = a - floor(a);
    vec3 edge = vec3(dir.x > 0.0 ? 1.0 - f.x : f.x, dir.y > 0.0 ? 1.0 - f.y : f.y, dir.z > 0.0 ? 1.0 - f.z : f.z) * delta;
    float t = 0.0;
    float blocked = 0.0;
    for (int i = 0; i < 96; i++) {
        float next = min(min(edge.x, edge.y), min(edge.z, end));
        float begin = max(t, skip);
        if (next > begin) blocked += stops(cell, slot) * (next - begin);
        if (next >= end || blocked >= 1.0) break;
        t = next;
        if (edge.x <= edge.y && edge.x <= edge.z) {
            cell.x += go.x;
            edge.x += delta.x;
        } else if (edge.y <= edge.z) {
            cell.y += go.y;
            edge.y += delta.y;
        } else {
            cell.z += go.z;
            edge.z += delta.z;
        }
    }
    return 1.0 - smoothstep(0.08, 0.75, blocked) * 0.94;
}

// the game's own light curve: how bright a light level (0 to 15) looks, the brightness setting at its middle
float brightness(float level) {
    float f = clamp(level / 15.0, 0.0, 1.0);
    f = f / (4.0 - 3.0 * f);
    return mix(f, 1.0 - pow(1.0 - f, 4.0), 0.5);
}

void main() {
    vec4 scene = texture(SceneSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth >= 0.99999;
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 p = unproject(ndc, depth);
    vec3 ray = normalize(unproject(ndc, 1.0) - unproject(ndc, 0.0));
    // the surface's facing from the pixels beside it, each way the one on the same surface (not across an edge), and
    // square to the blocks' grid when it nearly is (the blocks' faces): the same all over a face, no seams at its edges
    ivec2 size = textureSize(DepthSampler, 0);
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec3 left = placeAt(px - ivec2(1, 0), size), right = placeAt(px + ivec2(1, 0), size);
    vec3 below = placeAt(px - ivec2(0, 1), size), above = placeAt(px + ivec2(0, 1), size);
    float here = dot(p, ray);
    vec3 across = abs(dot(right, ray) - here) < abs(here - dot(left, ray)) ? right - p : p - left;
    vec3 upward = abs(dot(above, ray) - here) < abs(here - dot(below, ray)) ? above - p : p - below;
    vec3 normal = cross(across, upward);
    normal = dot(normal, normal) > 1.0e-12 ? normalize(normal) : -ray;
    if (dot(normal, ray) > 0.0) normal = -normal;
    vec3 an = abs(normal);
    float most = max(an.x, max(an.y, an.z));
    if (most > 0.8) {
        normal = an.x == most ? vec3(sign(normal.x), 0.0, 0.0) : (an.y == most ? vec3(0.0, sign(normal.y), 0.0) : vec3(0.0, 0.0, sign(normal.z)));
    }
    float surfaceT = sky ? 1.0e9 : dot(p, ray);

    // the texel this pixel is on (a sixteenth of a block, on the blocks' grid): the light is the same all over it
    vec3 grid = p + CameraFrac - normal * 0.01;
    vec3 texel = (floor(grid * 16.0) + 0.5) / 16.0 - CameraFrac;
    vec3 surfaceAt = texel + normal * (0.5 / 16.0);

    // the surface's own colour, as near as the picture tells it: what it looks like over the light it is in now
    vec3 albedo = max(clamp(scene.rgb / max(Exposure, 0.05), 0.0, 1.0), vec3(0.03));

    vec3 lit = vec3(0.0);
    vec3 air = vec3(0.0);
    int count = int(Count + 0.5);
    for (int i = 0; i < 8; i++) {
        if (i >= count) break;
        int o = i * 20;
        vec3 at = vec3(Lights[o], Lights[o + 1], Lights[o + 2]);
        float radius = Lights[o + 3];
        vec3 surface = vec3(Lights[o + 4], Lights[o + 5], Lights[o + 6]);
        float range = Lights[o + 7];
        vec3 scatter = vec3(Lights[o + 8], Lights[o + 9], Lights[o + 10]);
        float wrap = Lights[o + 11];

        // the ground, walls, vehicles round it: the light's level where it stands from how strong it is (a fire 15 or
        // so, a blast more: past 15 it is full bright further out), less one for each block along the grid
        float strength = max(surface.r, max(surface.g, surface.b));
        if (!sky && strength > 0.0) {
            vec3 to = at - surfaceAt;
            vec3 steps = abs(to);
            float facing = dot(normal, normalize(to));
            float level = min(sqrt(strength / 0.35), 48.0)
                - max(steps.x + steps.y + steps.z - radius * (1.0 - wrap * 0.5), 0.0)
                - 3.0 * clamp(-facing, 0.0, 1.0);
            if (level > 0.0) {
                float b = brightness(level);
                // the game's torchlight, redder as it dims, tinted half way to the fire's own colour
                vec3 warm = vec3(1.0, (b * 0.6 + 0.4) * 0.6 + 0.4, b * b * 0.6 + 0.4);
                vec3 light = b * warm * mix(vec3(1.0), surface / strength, 0.5);
                // the shadows looked up only where the light is enough to show, toward four points of the light's
                // body, each stopping short of it, and the share that gets through: a soft edge, smooth from texel to
                // texel; the brightest light wins, as in the game
                if (b > 0.02) {
                    vec3 from = surfaceAt + normal * 0.3;
                    float gap = clamp(radius * 0.5, 0.5, 1.5);
                    float through = 0.0;
                    for (int k = 0; k < 4; k++) {
                        vec3 toward = at + BODY[k] * (radius * 0.5) - from;
                        float apart = length(toward);
                        through += apart > gap + 0.3 ? reaches(from, from + toward * ((apart - gap) / apart), o, 0.3) : 1.0;
                    }
                    light *= through * 0.25;
                }
                lit = max(lit, light);
            }
        }

        // the air: light scattered toward the eye all along the ray up to what it meets, from a body of light falling
        // off as the square of the distance. Most of it is the smoke and dust hanging round the fire, thinning out as
        // R^2 / (R^2 + r^2) (R its size): along a ray passing h from the light that is the integral of
        // 1 / (h^2 + s^2) - 1 / (g^2 + s^2), g^2 = h^2 + R^2, so the glow stands round the fire and fades fast away
        // from it, never tinting the whole sky; a little is the clear air's, fading only as 1 / h.
        float cloud = Lights[o + 12];
        float a = dot(at, ray);
        float h2 = max(dot(at, at) - a * a, 0.0) + radius * radius;
        float h = sqrt(h2);
        if (h < range) {
            float t1 = min(surfaceT, a + range);
            if (t1 > 0.0) {
                float g = sqrt(h2 + cloud * cloud);
                float clear = (atan((t1 - a) / h) - atan(-a / h)) / h;
                float smoke = clear - (atan((t1 - a) / g) - atan(-a / g)) / g;
                float w = 1.0 - (h / range) * (h / range);
                air += scatter * ((smoke + 0.06 * clear) * w * w);
            }
        }
    }

    // the light fills what room is left above each colour, never past it: the lit ground stays warm and keeps its
    // texture, not a flat white disc where it is brightest; the glowing air over that
    lit *= 1.3;
    vec3 headroom = max(1.0 - scene.rgb, vec3(0.02));
    vec3 colour = scene.rgb + headroom * (1.0 - exp(-albedo * lit / headroom));
    headroom = max(1.0 - colour, vec3(0.01));
    colour += headroom * (1.0 - exp(-air / headroom));
    fragColor = vec4(colour, scene.a);
}
