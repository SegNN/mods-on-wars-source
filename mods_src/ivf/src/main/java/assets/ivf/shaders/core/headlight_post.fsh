#version 150

// IVF headlights (round 6): light of up to eight headlight beams added to the finished picture of the world, read back from its colour and depth.
//  * surface: every visible point inside a beam gets the beam's light (elliptic cone with a soft edge, inverse-square fall-off, the angle to the surface), shadowed by a
//    short march towards the lamp through the depth buffer (what stands between the point and the lamp on the screen casts the shadow);
//  * haze: the light the air scatters towards the eye along the view ray, integrated only where the ray is inside the cone (Henyey-Greenstein forward scattering);
//  * the light is added in proportion to an estimate of the surface colour: the scene colour divided by the brightness the lightmap gives a sky-lit surface tonight.
// The formulas are those of ivf.humvee.light.BeamMath (unit-tested there).

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D LightmapSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
// one beam per matrix: [0] = origin (camera-relative), range; [1] = axis, tan of the half-angle across; [2] = up, tan of the half-angle up/down; [3] = colour * intensity, fall-off
uniform mat4 Light0;
uniform mat4 Light1;
uniform mat4 Light2;
uniform mat4 Light3;
uniform mat4 Light4;
uniform mat4 Light5;
uniform mat4 Light6;
uniform mat4 Light7;
// what the blocks leave of each beam (round 34): a grid of 8 x 4 distances (metres) at which a block stops the ray through the cell, across the beam, as a float texture of
// 8 x 32 texels: beam i in the rows 4i..4i+3, the cell ix (from the left) in column ix, iy (from the bottom) in row 4i+iy. Round 53: it was 16 mat4 uniforms read with a
// run-time index (two if-chains of matrices and a dynamically indexed mat4, four times a lookup, 13 lookups a beam and a pixel): that alone made the pass cost 9-29 ms
// at 1920 x 1080 on an RTX 5060 whenever the camera stood in front of a lit vehicle (0.5-2.8 ms now). The texture's own bilinear filter does the same interpolation
// in one fetch.
uniform sampler2D OccSampler;
uniform int LightCount;
// round 157: the glow of up to 16 lit lamps (four a matrix): column xyz = the lamp (camera-relative), w = radius of its glow; colour * brightness
uniform mat4 GlowPos0;
uniform mat4 GlowPos1;
uniform mat4 GlowPos2;
uniform mat4 GlowPos3;
uniform mat4 GlowCol0;
uniform mat4 GlowCol1;
uniform mat4 GlowCol2;
uniform mat4 GlowCol3;
uniform int GlowCount;
uniform vec2 ScreenSize;
// x darkness (0 by day .. 1 at night), y haze density, z 1 under a shader pack, w surface gain
uniform vec4 Params;
// x fog start, y fog end, z shadows on, w debug view (1 surface light, 2 haze)
uniform vec4 Params2;

in vec2 texCoord;
out vec4 fragColor;

const float EDGE_START = 0.55;
const float CORE_DIP = 0.45;
const float NEAR = 0.35;
const float BIG = 1.0e6;

// How far a ray of the beam gets before a block stops it, towards the point at (h, v) of the beam's cross-section (-1..1 across and up), interpolated between the cells
// (texel centres; clamped to the beam's own block of rows, so nothing bleeds in from the next beam).
float occDistance(float beamIndex, float h, float v) {
    float fx = clamp((h * 0.5 + 0.5) * 8.0, 0.5, 7.5);
    float fy = clamp((v * 0.5 + 0.5) * 4.0, 0.5, 3.5) + 4.0 * beamIndex;
    return texture(OccSampler, vec2(fx * 0.125, fy * 0.03125)).r;
}

// 1 where the beam reaches a point d metres from the lamp, 0 behind the first block on its way (a soft edge of about a third of a metre plus a few percent of the distance)
float blockShadow(float beamIndex, float d, float h, float v) {
    float tol = 0.3 + 0.07 * d;
    return 1.0 - smoothstep(tol, 2.0 * tol, d - occDistance(beamIndex, h, v));
}

vec3 worldAt(vec2 uv, float depth) {
    vec4 p = InvViewProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// The beam's strength at the point (h, v) of its cross-section: h = across / (along * tanH), v = up / (along * tanV); 0 outside the ellipse.
float cone(float h, float v) {
    float e2 = h * h + v * v;
    if (e2 >= 1.0) return 0.0;
    float e = sqrt(e2);
    return (1.0 - smoothstep(EDGE_START, 1.0, e)) * (1.0 - CORE_DIP * e2);
}

float attenuation(float d, float falloff, float range) {
    float x = d / range;
    if (x >= 1.0) return 0.0;
    float w = 1.0 - x * x * x * x;
    w *= w;
    return w / (1.0 + (d * d) / (falloff * falloff));
}

float phase(float c, float g) {
    float k = 1.0 + g * g - 2.0 * g * c;
    return (1.0 - g * g) / (k * sqrt(k));
}

float fogFade(float dist) {
    return Params2.y > Params2.x ? 1.0 - smoothstep(Params2.x, Params2.y, dist) : 1.0;
}

// interleaved gradient noise: a fixed (not animated) dither, so nothing shimmers from frame to frame
float dither(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

bool insideCone(vec3 d, vec3 apex, vec3 axis, float c, float t) {
    vec3 p = d * t - apex;
    float along = dot(p, axis);
    return along >= 0.0 && along >= length(p) * c - 1.0e-5;
}

// the part [x, y] of the view ray t * d (from the camera at the origin) inside the round cone (cosine of the half-angle c), 0..range along the axis; empty when x >= y
vec2 rayCone(vec3 d, vec3 apex, vec3 axis, float c, float range) {
    vec3 co = -apex;
    float dd = dot(d, axis);
    float coa = dot(co, axis);
    float cc = c * c;
    float qa = dd * dd - cc;
    float qb = 2.0 * (dd * coa - cc * dot(d, co));
    float qc = coa * coa - cc * dot(co, co);
    float lo;
    float hi;
    if (abs(qa) < 1.0e-7) {
        if (abs(qb) < 1.0e-7) return vec2(1.0, 0.0);
        float t = -qc / qb;
        if (insideCone(d, apex, axis, c, t + 1.0)) { lo = t; hi = BIG; }
        else if (insideCone(d, apex, axis, c, t - 1.0)) { lo = -BIG; hi = t; }
        else return vec2(1.0, 0.0);
    } else {
        float disc = qb * qb - 4.0 * qa * qc;
        if (disc < 0.0) {
            if (disc > -1.0e-5 * (qb * qb + abs(4.0 * qa * qc))) disc = 0.0;
            else return vec2(1.0, 0.0);
        }
        float s = sqrt(disc);
        float t1 = (-qb - s) / (2.0 * qa);
        float t2 = (-qb + s) / (2.0 * qa);
        if (t1 > t2) { float t = t1; t1 = t2; t2 = t; }
        bool middle = t2 - t1 > 1.0e-5 && insideCone(d, apex, axis, c, 0.5 * (t1 + t2));
        if (insideCone(d, apex, axis, c, t2 + 1.0 + abs(t2))) { lo = middle ? t1 : t2; hi = BIG; }
        else if (insideCone(d, apex, axis, c, t1 - 1.0 - abs(t1))) { lo = -BIG; hi = middle ? t2 : t1; }
        else if (middle) { lo = t1; hi = t2; }
        else return vec2(1.0, 0.0);
    }
    if (abs(dd) < 1.0e-7) {
        if (coa < 0.0 || coa > range) return vec2(1.0, 0.0);
    } else {
        float ta = -coa / dd;
        float tb = (range - coa) / dd;
        lo = max(lo, min(ta, tb));
        hi = min(hi, max(ta, tb));
    }
    return vec2(lo, hi);
}

// The surface normal from the depth of the neighbours (the side with the closer depth, so edges do not smear).
vec3 normalAt(vec2 uv, float depth, vec3 p) {
    vec2 px = 1.0 / ScreenSize;
    float dl = texture(DepthSampler, uv - vec2(px.x, 0.0)).r;
    float dr = texture(DepthSampler, uv + vec2(px.x, 0.0)).r;
    float dd = texture(DepthSampler, uv - vec2(0.0, px.y)).r;
    float du = texture(DepthSampler, uv + vec2(0.0, px.y)).r;
    vec3 dx = abs(dr - depth) < abs(depth - dl) ? worldAt(uv + vec2(px.x, 0.0), dr) - p : p - worldAt(uv - vec2(px.x, 0.0), dl);
    vec3 dy = abs(du - depth) < abs(depth - dd) ? worldAt(uv + vec2(0.0, px.y), du) - p : p - worldAt(uv - vec2(0.0, px.y), dd);
    vec3 n = cross(dx, dy);
    float len = length(n);
    if (len < 1.0e-10) return -normalize(p);
    n /= len;
    return dot(n, p) > 0.0 ? -n : n;
}

// 1 when nothing on the screen stands between p and the lamp, 0 in its shadow. The last metre before the lamp is not marched (the vehicle's own nose and fenders), and only
// surfaces less than ~0.7 m in front of a step count as occluders: a thicker object seen in front of the ray from the side is usually not on it (the vehicle's flank).
float shadow(vec3 p, vec3 lamp, float jitter) {
    vec3 delta = lamp - p;
    float len = length(delta);
    float stopAt = len - 1.0;
    if (stopAt < 0.2) return 1.0;
    vec3 dir = delta / len;
    const int STEPS = 14;
    for (int k = 0; k < STEPS; k++) {
        float t = 0.12 + (stopAt - 0.12) * (float(k) + jitter) / float(STEPS);
        vec3 s = p + dir * t;
        vec4 clip = ViewProj * vec4(s, 1.0);
        if (clip.w <= 0.05) continue;
        vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
        if (uv.x <= 0.0 || uv.y <= 0.0 || uv.x >= 1.0 || uv.y >= 1.0) continue;
        float dz = texture(DepthSampler, uv).r;
        if (dz >= 0.99999) continue;
        float sampleDist = length(s);
        float sceneDist = length(worldAt(uv, dz));
        float diff = sampleDist - sceneDist;
        float bias = 0.04 + 0.006 * sampleDist;
        if (diff > bias && diff < 0.7 + 0.01 * sampleDist) return 0.0;
    }
    return 1.0;
}

// What one beam adds to this pixel: the light on the surface seen here and the haze along the view ray (round 53: one call per light slot with its own uniform,
// and the beam's coordinates along the view ray computed as the linear functions of t they are; the results are those of the round-34 loop).
void addBeam(mat4 L, float beamIndex, vec3 p, vec3 view, float depth, bool sky, float sceneDist, float jitter,
             inout vec3 surface, inout vec3 hot, inout vec3 haze, inout bool haveNormal, inout vec3 n) {
    vec3 origin = L[0].xyz;
    float range = L[0].w;
    vec3 axis = L[1].xyz;
    float tanH = L[1].w;
    vec3 up = L[2].xyz;
    float tanV = L[2].w;
    vec3 color = L[3].rgb;
    float falloff = L[3].w;
    vec3 right = cross(up, axis);
    if (!sky) {
        vec3 rel = p - origin;
        float along = dot(rel, axis);
        if (along > 1.0e-6 && along < range) {
            float h = dot(rel, right) / (along * tanH);
            float v = dot(rel, up) / (along * tanV);
            float c = cone(h, v);
            if (c > 0.0) {
                if (!haveNormal) { n = normalAt(texCoord, depth, p); haveNormal = true; }
                float d = length(rel);
                vec3 l = -rel / d;
                float ndl = dot(n, l);
                if (ndl > 0.0) {
                    float e = c * attenuation(d, falloff, range) * smoothstep(0.0, NEAR, along) * pow(ndl, 0.45);
                    if (e > 0.0 && Params2.z > 0.5) e *= blockShadow(beamIndex, d, h, v);
                    if (e > 0.002 && Params2.z > 0.5 && Params2.w < 5.5) e *= shadow(p + n * 0.05, origin, jitter);
                    surface += color * e;
                    hot += color * e * e;
                }
            }
        }
    }
    if (Params.y > 0.0) {
        float tm = max(tanH, tanV) * 1.06;
        float cb = inversesqrt(1.0 + tm * tm);
        vec2 iv = rayCone(view, origin, axis, cb, range);
        float t0 = max(iv.x, 0.05);
        float t1 = min(iv.y, sceneDist);
        if (t1 > t0) {
            const int SAMPLES = 12;
            float dt = (t1 - t0) / float(SAMPLES);
            // rel = view * t - origin: along, across / tanH and up / tanV are linear in t, and |view| = 1
            float a1 = dot(view, axis);
            float a0 = -dot(origin, axis);
            float h1 = dot(view, right) / tanH;
            float h0 = -dot(origin, right) / tanH;
            float v1 = dot(view, up) / tanV;
            float v0 = -dot(origin, up) / tanV;
            float ov = dot(origin, view);
            float hazeFalloff = falloff * 1.6;
            float acc = 0.0;
            for (int k = 0; k < SAMPLES; k++) {
                float t = t0 + (float(k) + jitter) * dt;
                float along = a1 * t + a0;
                if (along <= 1.0e-6) continue;
                float h = (h1 * t + h0) / along;
                float v = (v1 * t + v0) / along;
                float c = cone(h, v);
                if (c <= 0.0) continue;
                float d = length(view * t - origin);
                float lit = Params2.z > 0.5 ? blockShadow(beamIndex, d, h, v) : 1.0;
                acc += lit * c * attenuation(d, hazeFalloff, range) * smoothstep(0.0, NEAR, along) * (0.8 * phase((ov - t) / d, 0.35) + 0.2) * fogFade(t);
            }
            haze += color * acc * dt;
        }
    }
}

// The glow of one lamp: the light its air scatters along the view ray up to the surface seen here (the integral of 1 / distance^2 has a closed form: it is soft and
// what stands in front hides it), and the light that falls on the surfaces next to it.
// round 159: how much a rocket's launch lights the pixel (0..1)
float launchFire = 0.0;

void addGlow(vec4 lamp, vec4 glow, vec3 p, vec3 view, bool sky, float sceneDist, inout vec3 air, inout vec3 near) {
    float r = lamp.w;
    if (r <= 0.0) return;
    vec3 color = glow.rgb;
    if (glow.a > 0.0) {
        if (!sky) {
            float f = clamp(1.0 - length(lamp.xyz - p) / (r * 1.6), 0.0, 1.0);
            launchFire = max(launchFire, glow.a * f * f * (3.0 - 2.0 * f));
        }
        return;
    }
    float b = dot(lamp.xyz, view);
    float d2 = max(dot(lamp.xyz, lamp.xyz) - b * b, 0.0);
    if (b > -r && d2 < r * r) {
        float h = sqrt(d2 + 0.0036);
        float w = 1.0 - d2 / (r * r);
        air += color * (atan((min(sceneDist, 400.0) - b) / h) + atan(b / h)) / h * w * w;
    }
    if (!sky) {
        vec3 rel = lamp.xyz - p;
        float q = dot(rel, rel) / (r * r * 4.0);
        if (q < 1.0) near += color * (1.0 - q) * (1.0 - q) / (1.0 + q * 24.0);
    }
}

void addGlows(mat4 P, mat4 C, vec3 p, vec3 view, bool sky, float sceneDist, inout vec3 air, inout vec3 near) {
    addGlow(P[0], C[0], p, view, sky, sceneDist, air, near);
    addGlow(P[1], C[1], p, view, sky, sceneDist, air, near);
    addGlow(P[2], C[2], p, view, sky, sceneDist, air, near);
    addGlow(P[3], C[3], p, view, sky, sceneDist, air, near);
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth >= 0.99999;
    vec3 p = worldAt(texCoord, sky ? 0.9999 : depth);
    float sceneDist = sky ? BIG : length(p);
    vec3 view = normalize(p);
    float jitter = dither(gl_FragCoord.xy);
    vec3 surface = vec3(0.0);
    vec3 hot = vec3(0.0);
    vec3 haze = vec3(0.0);
    bool haveNormal = false;
    vec3 n = vec3(0.0, 1.0, 0.0);
    // one call per light slot, each with its own matrix (the light matrices are never picked by a run-time index)
    if (LightCount > 0) addBeam(Light0, 0.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 1) addBeam(Light1, 1.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 2) addBeam(Light2, 2.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 3) addBeam(Light3, 3.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 4) addBeam(Light4, 4.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 5) addBeam(Light5, 5.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 6) addBeam(Light6, 6.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    if (LightCount > 7) addBeam(Light7, 7.0, p, view, depth, sky, sceneDist, jitter, surface, hot, haze, haveNormal, n);
    float darkness = Params.x;
    surface *= darkness * fogFade(sceneDist);
    hot *= darkness * fogFade(sceneDist);
    // the haze saturates softly: looking straight into a lamp through its own beam must not paint the screen white
    haze = (vec3(1.0) - exp(-haze * Params.y)) * darkness;
    vec3 air = vec3(0.0);
    vec3 near = vec3(0.0);
    if (GlowCount > 0) addGlows(GlowPos0, GlowCol0, p, view, sky, sceneDist, air, near);
    if (GlowCount > 4) addGlows(GlowPos1, GlowCol1, p, view, sky, sceneDist, air, near);
    if (GlowCount > 8) addGlows(GlowPos2, GlowCol2, p, view, sky, sceneDist, air, near);
    if (GlowCount > 12) addGlows(GlowPos3, GlowCol3, p, view, sky, sceneDist, air, near);
    haze += vec3(1.0) - exp(-air * 0.03);
    surface += near * 0.45 * darkness;
    if (Params2.w > 0.5) {
        // tuning views: 1 surface light, 2 haze, 3 uniforms (red = beams / 8, green = darkness, blue = depth), 4 reconstructed world position (1 m grid)
        if (Params2.w < 1.5 || Params2.w > 5.5) fragColor = vec4(surface, 1.0);
        else if (Params2.w < 2.5) fragColor = vec4(haze, 1.0);
        else if (Params2.w < 3.5) fragColor = vec4(float(LightCount) / 8.0, darkness, pow(depth, 64.0), 1.0);
        else if (Params2.w < 4.5) fragColor = vec4(sky ? vec3(0.0) : fract(p + 1000.0), 1.0);
        else fragColor = vec4(vec3(sky ? 1.0 : length(p) / 40.0), 1.0);
        return;
    }
    if (launchFire > 0.0) {
        float lum = dot(scene, vec3(0.2126, 0.7152, 0.0722));
        // not the fire itself: it is the brightest thing in the picture and stays white
        float fire = smoothstep(0.92, 0.995, max(scene.r, scene.g));
        scene = mix(scene, vec3(lum * 1.55 + 0.05, lum * 0.74, lum * 0.36), launchFire * 0.8 * (1.0 - fire));
    }
    if (surface.r + surface.g + surface.b + haze.r + haze.g + haze.b < 1.0e-5) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec3 albedo;
    if (Params.z < 0.5) {
        // tonight's brightness of a sky-lit surface (lightmap: block light 0, sky light 15)
        float ambient = max(dot(texture(LightmapSampler, vec2(0.5 / 16.0, 15.5 / 16.0)).rgb, vec3(0.2126, 0.7152, 0.0722)), 0.06);
        albedo = min(scene / ambient, vec3(1.0));
    } else {
        // under a shader pack the lightmap means nothing: the hue of the pixel at a middle brightness
        float m = max(max(scene.r, scene.g), scene.b);
        albedo = scene / max(m, 0.3) * 0.75;
    }
    // plus a flat white that grows with the square of the light: what stands right in front of a lamp is blown out
    vec3 c = scene + surface * (albedo * Params.w + 0.02) + hot * 0.15 + haze;
    float over = max(max(c.r, max(c.g, c.b)) - 1.0, 0.0);
    c = mix(c, vec3(1.0), clamp(over * 0.35, 0.0, 0.8));
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
