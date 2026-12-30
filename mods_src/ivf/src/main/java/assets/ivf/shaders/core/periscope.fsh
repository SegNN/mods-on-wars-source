#version 150

// The BMP-2 crew optics over the finished picture (see Bmp2Optics). Mode -1 copies the picture as it is. Mode 0 is the driver's
// TNPO prism periscope: a rectangular window in a steel frame, greenish thick glass and a faint second image from the prism faces.
// Mode 1 is the gunner's BPK-2 sight: a round field stop, a little barrel distortion and colour at the rim, the soft edge of the
// exit pupil that moves as the eye does, specks of dust on the reticle plate. Mode 2 is the commander's TKN-3: a binocular, two
// overlapping round fields. All of them: softer at the edge of the field, a light veil of scattered light, fine grain.
uniform sampler2D SceneSampler;
uniform vec2 ScreenSize;
uniform float Mode;
uniform float Time;
in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

// signed distance (in screen heights) to a rounded box of half size b and corner radius r
float roundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

vec3 scene(vec2 p, float aspect) { return texture(SceneSampler, p / vec2(aspect, 1.0) + 0.5).rgb; }

void main() {
    if (Mode < -0.5) { fragColor = vec4(texture(SceneSampler, texCoord).rgb, 1.0); return; }
    float aspect = ScreenSize.x / ScreenSize.y;
    float pixel = 1.0 / ScreenSize.y;
    vec2 p = (texCoord - 0.5) * vec2(aspect, 1.0);           // centred, in screen heights

    // the field: its signed distance, its size and the centre the optics bend around (each eye of the binocular has its own)
    float edge, size;
    vec2 centre = vec2(0.0);
    vec2 box = vec2(min(aspect * 0.45, 0.80), 0.18);
    if (Mode < 0.5) {
        edge = roundedBox(p, box, 0.012);
        size = box.y;
    } else if (Mode < 1.5) {
        size = 0.44;
        edge = length(p) - size;
    } else {
        size = 0.37;
        float dx = 0.25;
        centre = vec2(p.x < 0.0 ? -dx : dx, 0.0);
        edge = min(length(p - vec2(-dx, 0.0)), length(p - vec2(dx, 0.0))) - size;
    }
    float inside = 1.0 - smoothstep(-1.5 * pixel, 1.0 * pixel, edge);
    vec2 q = p - centre;
    // 0 in the middle of the field, 1 at its rim
    float rim = Mode < 0.5 ? clamp(max(abs(q.x) / box.x, abs(q.y) / box.y), 0.0, 1.0) : clamp(length(q) / size, 0.0, 1.0);

    // barrel distortion around the optical centre, blur and colour growing towards the rim
    float k = Mode < 0.5 ? 0.025 : Mode < 1.5 ? 0.06 : 0.05;
    vec2 s = p - q * k * rim * rim;
    vec2 dir = length(q) > 1e-4 ? normalize(q) : vec2(0.0);
    float fringe = (Mode < 0.5 ? 0.0012 : 0.0035) * rim * rim;
    float blur = (Mode < 0.5 ? 0.8 : 1.6) * pixel * rim * rim * rim;
    vec3 c = vec3(0.0);
    c.r = scene(s + dir * fringe, aspect).r;
    c.g = scene(s, aspect).g;
    c.b = scene(s - dir * fringe, aspect).b;
    if (blur > 0.25 * pixel) {
        vec3 soft = scene(s + vec2(blur, blur), aspect) + scene(s + vec2(-blur, blur), aspect)
                  + scene(s + vec2(blur, -blur), aspect) + scene(s + vec2(-blur, -blur), aspect);
        c = mix(c, soft * 0.25, 0.6);
    }

    if (Mode < 0.5) {
        // the prism: a faint second image from its faces, the thick glass darker and greener towards the top
        c += scene(s + vec2(0.0, 0.016), aspect) * 0.07;
        c *= 0.93;
        c *= mix(1.0, 0.82, smoothstep(-0.2, 1.0, q.y / box.y));
        c *= vec3(0.86, 1.0, 0.90);
    } else if (Mode < 1.5) {
        // coated sight optics: slightly warm, the deep blacks of a good day sight
        c *= vec3(1.0, 0.98, 0.88);
        c = (c - 0.5) * 1.08 + 0.5;
    } else {
        c *= vec3(0.95, 1.0, 0.96);
    }
    // the veil of light scattered in the glass lifts the blacks a little and takes some colour
    float grey = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(grey), c, 0.82);
    c = c * 0.95 + 0.025;

    // vignette: the round fields darken with the exit pupil, which drifts a little as the eye moves behind the eyepiece
    if (Mode > 0.5) {
        vec2 eye = vec2(sin(Time * 0.71) + 0.4 * sin(Time * 1.93), cos(Time * 0.53) + 0.4 * cos(Time * 1.37)) * 0.018 * size;
        float pupil = length(q - eye) / size;
        c *= 1.0 - 0.55 * smoothstep(0.62, 1.02, pupil);
    } else {
        c *= 1.0 - 0.35 * pow(rim, 4.0);
    }

    // dust on the reticle plate (the gunner's sight) or on the glass: still, dark, a pixel or two across
    float cell = 24.0;
    vec2 g = p / pixel / cell;
    vec2 id = floor(g);
    float h = hash(id + 7.0 * Mode);
    if (h > (Mode > 0.5 && Mode < 1.5 ? 0.993 : 0.997)) {
        vec2 at = (id + 0.2 + 0.6 * vec2(hash(id + 3.1), hash(id + 5.7))) * cell * pixel;
        float r = (0.6 + 1.0 * hash(id + 9.3)) * pixel;
        c *= 1.0 - 0.3 * (1.0 - smoothstep(r * 0.5, r * 1.6, length(p - at)));
    }
    // fine grain, stronger in the dark, at the rate of a film
    float grain = hash(floor(texCoord * ScreenSize / 1.5) + floor(Time * 24.0) * 1.37) - 0.5;
    c += grain * mix(0.045, 0.02, grey);

    // the housing: a black eyecup or steel frame, the field stop's dull edge right at the glass and a soft rubber sheen around it
    float out1 = max(edge, 0.0);
    float stop = exp(-out1 / (2.5 * pixel)) * (1.0 - inside);
    float sheen = Mode < 0.5 ? 0.0 : exp(-out1 / (40.0 * pixel)) * (1.0 - inside) * (0.6 + 0.4 * noise(p * 90.0));
    vec3 housing = vec3(0.012, 0.013, 0.012) + vec3(0.035, 0.037, 0.034) * sheen + vec3(0.06, 0.062, 0.058) * stop;
    if (Mode < 0.5) {
        // the periscope's steel frame: a lighter band round the window
        float frame = (1.0 - smoothstep(0.010, 0.013, out1)) * (1.0 - inside);
        housing += vec3(0.045, 0.048, 0.045) * frame * (0.75 + 0.25 * noise(p * 140.0));
    }
    fragColor = vec4(mix(housing, clamp(c, 0.0, 1.0), inside), 1.0);
}
