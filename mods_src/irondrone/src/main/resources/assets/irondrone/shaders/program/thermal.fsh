#version 150

// White-hot thermal imager. What it shows is heat, not light, so the picture is built from the scene's shape rather
// than from how brightly it happens to be lit: ThermalSight hands over the level's depth (DepthSampler, Depth = 1) with
// the camera's projection, and every face gets a temperature by the way it is turned - roofs and ground warmed from
// above, walls by the side the day's sun was on, undersides cool - then by what it is made of (water cold, leaves
// cool, brick and earth a little warm), with the block's own texture as fine grain. The sky is cold, darkest overhead;
// distance fades into the air's own grey; outlines are drawn where one thing ends in front of another, as an imager's
// edge enhancement does. Flames and lamps glow. Where the depth is too coarse to tell a face's turn (far off, or zoomed
// right in) and when no depth came (Depth = 0), it falls back on the lit picture, evened out by Gain for the night.
//
// Drones, missiles and running vehicles arrive drawn in a marker colour (magenta, shaded): those pixels become heat as
// hot as the marker says, shaded as they were drawn, with a bloom round the white-hot ones.
// Last comes the sensor: an S-curve, fine grain, row noise and a faint vignette - in plain grey, as an imager shows it
// (a green cast and scan lines made it a night-vision tube, which it is not).

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Time;

uniform float Depth;
uniform float ProjA;
uniform float ProjB;
uniform float TanX;
uniform float TanY;
uniform float UpX;
uniform float UpY;
uniform float UpZ;
uniform float SunX;
uniform float SunY;
uniform float SunZ;
uniform float Gain;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const float AIR = 0.36;          // what distance fades into
const float AIR_REACH = 650.0;   // blocks

float luma(vec3 c) {
    return dot(c, vec3(0.30, 0.59, 0.11));
}

// warmer or colder by what it is made of, told by its hue alone so the light it stands in does not matter (the night's
// blue cast taken out first, or every grey road reads as water); level: how far it lies flat, as water does
float material(vec3 c, float level) {
    c.b /= mix(1.0, 1.45, clamp((Gain - 1.0) / 1.6, 0.0, 1.0));
    float top = max(c.r, max(c.g, c.b));
    vec3 hue = c / max(top, 0.04);
    float sure = smoothstep(0.03, 0.14, top);
    float water = smoothstep(0.25, 0.6, hue.b - max(hue.r, hue.g)) * level;
    float leaf = clamp(hue.g - max(hue.r, hue.b), 0.0, 1.0);
    float clay = clamp(hue.r - hue.b, 0.0, 1.0) * (1.0 - step(0.02, leaf));
    return sure * (clay * 0.06 - leaf * 0.22 - water * 0.5);
}

// whether a pixel carries a heat marker: red, no green, blue at least a share of the red
float marked(vec3 c) {
    return clamp((c.r - 0.12) * 8.0, 0.0, 1.0) * (1.0 - smoothstep(0.03, 0.08, c.g)) * step(0.3 * c.r, c.b);
}

// how hot a marked pixel is: the blue's share of the red (the shading keeps it), 0.4 barely warm .. 1 white-hot
float heatOf(vec3 c) {
    return clamp((c.b / max(c.r, 0.001) - 0.4) / 0.6, 0.0, 1.0);
}

// how strongly a pixel carries a white-hot signature (the drones and missiles), for the bloom
float signature(vec3 c) {
    return marked(c) * smoothstep(0.75, 0.95, heatOf(c));
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

// blocks from the camera, out of the depth buffer's value
float away(float d) {
    return ProjB / (d * 2.0 - 1.0 + ProjA);
}

vec3 placed(vec2 uv, float z) {
    return vec3((uv * 2.0 - 1.0) * vec2(TanX, TanY) * z, -z);
}

void main() {
    vec2 ox = vec2(oneTexel.x, 0.0), oy = vec2(0.0, oneTexel.y);
    vec3 here = texture(DiffuseSampler, texCoord).rgb;
    float l0 = luma(here);
    float round4 = (luma(texture(DiffuseSampler, texCoord + ox).rgb) + luma(texture(DiffuseSampler, texCoord - ox).rgb)
            + luma(texture(DiffuseSampler, texCoord + oy).rgb) + luma(texture(DiffuseSampler, texCoord - oy).rgb)) * 0.25;
    float lit = clamp((l0 * 0.5 + round4 * 0.5) * Gain, 0.0, 1.0);
    // the block's own texture, as a share of how bright it is: the same grain by day and by night
    float grain = clamp((l0 - round4) / (round4 + 0.06), -1.0, 1.0);

    // the lit picture read as heat: all there is without the depth
    float t = lit * 0.55 + 0.16 + material(here, 1.0);
    // flames, lava, lamps and lit windows: bright and warm-coloured in the lit picture
    float flame = smoothstep(0.72, 0.97, here.r) * smoothstep(0.18, 0.5, here.r - here.b);
    float edge = 0.0;

    if (Depth > 0.5) {
        float d = texture(DepthSampler, texCoord).r;
        float dl = texture(DepthSampler, texCoord - ox).r, dr = texture(DepthSampler, texCoord + ox).r;
        float dd = texture(DepthSampler, texCoord - oy).r, du = texture(DepthSampler, texCoord + oy).r;
        float zNear = ProjB / (ProjA - 1.0), zFar = ProjB / (ProjA + 1.0);
        float z = away(d);
        vec3 up = vec3(UpX, UpY, UpZ);
        if (z > zFar * 0.97) {
            // the sky: cold, a little of the air's warmth along the horizon
            float rise = dot(normalize(vec3((texCoord * 2.0 - 1.0) * vec2(TanX, TanY), -1.0)), up);
            t = mix(0.25, 0.05, smoothstep(-0.03, 0.45, rise)) + flame * 0.35;
        } else {
            vec3 p = placed(texCoord, z);
            // the depth buffer has steps: the turn of a face is measured over as many pixels as span a dozen of them
            // (a few, far off or zoomed in), or one step up and none the next shows as stripes down every wall
            float span = z * TanY * 2.0 / InSize.y, step24 = z * z / (zNear * 16777216.0);
            float wide = clamp(ceil(12.0 * step24 / span), 1.0, 12.0);
            vec2 wx = ox * wide, wy = oy * wide;
            float el = texture(DepthSampler, texCoord - wx).r, er = texture(DepthSampler, texCoord + wx).r;
            float ed = texture(DepthSampler, texCoord - wy).r, eu = texture(DepthSampler, texCoord + wy).r;
            vec3 pl = placed(texCoord - wx, away(el)), pr = placed(texCoord + wx, away(er));
            vec3 pd = placed(texCoord - wy, away(ed)), pu = placed(texCoord + wy, away(eu));
            // right across when both neighbours lie on this face (the buffer's value runs straight over a flat one),
            // else to the nearer of the two in depth
            float even = 0.012 * zNear / z;
            vec3 ax = abs(el + er - 2.0 * d) < even ? pr - pl : abs(er - d) < abs(d - el) ? pr - p : p - pl;
            vec3 ay = abs(ed + eu - 2.0 * d) < even ? pu - pd : abs(eu - d) < abs(d - ed) ? pu - p : p - pd;
            vec3 n = normalize(cross(ax, ay));
            float turned = 0.36 + 0.24 * max(dot(n, vec3(SunX, SunY, SunZ)), 0.0) + 0.08 * dot(n, up);
            // dark stuff takes up more of the sun than pale: tarmac warmer than concrete, snow and cloud cold
            float shaped = turned + (0.45 - lit) * 0.20 + material(here, smoothstep(0.8, 0.95, dot(n, up))) + grain * 0.09;
            // past a dozen pixels' width the steps win: the lit picture again
            t = mix(t, shaped, smoothstep(0.25, 1.0, span / step24));

            float air = 1.0 - exp(-z / AIR_REACH);
            t = mix(t, AIR, air * 0.9);
            // an outline where the depth breaks: the buffer's value runs straight across a flat face, so its second
            // difference is the break alone
            float bend = (abs(dl + dr - 2.0 * d) + abs(dd + du - 2.0 * d)) * z / zNear;
            edge = smoothstep(0.015, 0.06, bend) * (1.0 - air);
        }
    }

    t += flame * 0.30;
    t *= 1.0 - edge * 0.16;

    // heat markers: a body as hot as it is marked (a vehicle warm, a drone white-hot), a soft bloom round the hottest
    float body = marked(here);
    // from a mid grey (barely warm) to white (a drone), its faces' shading kept so its shape reads
    float hot = mix(0.55, 1.0, heatOf(here)) * mix(0.72, 1.0, clamp(here.r, 0.0, 1.0));
    float bloom = 0.0;
    float reach = max(1.0, InSize.y / 1080.0);
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5236;
        for (float r = 2.0; r <= 6.0; r += 2.0) {
            bloom += signature(texture(DiffuseSampler, texCoord + vec2(cos(a), sin(a)) * oneTexel * r * reach).rgb) / r;
        }
    }
    bloom = clamp(bloom / 6.0, 0.0, 1.0);
    t = mix(t, max(t, hot), body);
    t = max(t, mix(t, 1.0, bloom * 0.85));

    // the sensor
    t = clamp(t, 0.0, 1.0);
    t = mix(t, t * t * (3.0 - 2.0 * t), 0.6);
    vec2 px = floor(texCoord * InSize);
    t += (hash(px + fract(Time * 7.31) * 91.7) - 0.5) * 0.035;
    t += (hash(vec2(px.y, floor(Time * 30.0))) - 0.5) * 0.010;
    vec2 v = texCoord - 0.5;
    t *= 1.0 - dot(v, v) * 0.45;
    fragColor = vec4(t, t, t, 1.0);
}
