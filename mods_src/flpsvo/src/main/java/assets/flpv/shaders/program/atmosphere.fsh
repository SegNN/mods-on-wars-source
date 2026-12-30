#version 150

// The desert, in one pass over the finished picture of the world: hot light by day with a glare around the sun, the night as the game draws it (round 50), and a sand storm - an orange dust that thickens with the distance (the depth of the picture is
// read), is stirred by the wind and eats the sky. The dust has the colour of the fog of the game, so that nothing shows a seam.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

uniform vec2 InSize;
uniform vec2 OutSize;
uniform float Time;
uniform float Storm;
uniform float Day;
uniform float Night;
uniform float LampLift;
uniform float Indoor; // round 47: 0 in the open, 1 with no sky light over the camera (a room, a cave); worked out on the CPU
uniform float IndoorFloor; // round 47: the strength of the soft floor of brightness in closed rooms at night
uniform float Heat;
uniform float Pack; // 1 = a shader pack draws the day and the night: only the storm is added
uniform vec2 SunPos;
uniform float SunVisible;
uniform vec2 NearFar;

in vec2 texCoord;

out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float linearDepth(float d) {
    float z = d * 2.0 - 1.0;
    return 2.0 * NearFar.x * NearFar.y / (NearFar.y + NearFar.x - z * (NearFar.y - NearFar.x));
}

void main() {
    vec2 uv = texCoord;
    vec3 col = texture(DiffuseSampler, uv).rgb;
    float depth = texture(DepthSampler, uv).r;
    bool sky = depth > 0.99999;
    float dist = sky ? 100000.0 : linearDepth(depth);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));

    // the hot day: yellow-white light, a little more colour, a bright sandy haze far away
    float hot = Day * (1.0 - Storm) * (1.0 - Pack);
    vec3 warm = mix(vec3(luma), col, 1.08) * vec3(1.105, 1.0, 0.835);
    col = mix(col, warm * 1.04, hot);
    float haze = sky ? 0.0 : (1.0 - exp(-dist / 330.0)) * 0.285 * hot;
    col = mix(col, vec3(0.94, 0.82, 0.62), haze);

    // round 50: the night has no grade of its own any more (the owner: the cold grey dimming "cut the eyes", the night looked colourless): no cold tint, no loss of
    // colour, no extra darkening and no vignette, by day or in the open alike. What stays: the warm light of lanterns, torches and fires is a bit brighter at night
    // (round 46) and the soft floor of brightness in closed rooms (round 47)
    float lamp = smoothstep(0.03, 0.17, col.r - col.b) * smoothstep(0.10, 0.32, luma);
    col *= 1.0 + LampLift * lamp * clamp(Night, 0.0, 1.0) * (1.0 - Pack);

    // round 47: a soft floor of brightness in closed rooms and caves at night. Indoor comes from the CPU (no sky light over the camera), so there is no extra texture read: the very dark
    // pixels are lifted a little (a bluish dark grey instead of black), what is lit is not touched, the sky seen through a window is left alone, and by day or in the open nothing changes
    float floorK = IndoorFloor * Indoor * clamp(Night, 0.0, 1.0) * (1.0 - Pack);
    if (floorK > 0.0 && !sky) {
        float dark = 1.0 - smoothstep(0.0, 0.25, dot(col, vec3(0.299, 0.587, 0.114)));
        col += vec3(0.92, 0.98, 1.10) * (floorK * dark * dark);
    }

    // glare around the sun (the sun itself and its glow are drawn in the sky). Only the pixels near the sun, and only when it is up and in front, pay for it: the five reads of the depth
    // that tell whether the sun is covered ran for every pixel of the screen before (round 27)
    float aspect = InSize.x / InSize.y;
    if (SunVisible > 0.5 && Day > 0.01 && Storm < 0.99) {
        float d = length((texCoord - SunPos) * vec2(aspect, 1.0));
        if (d < 1.4) {
            float off = max(max(-SunPos.x, SunPos.x - 1.0), max(-SunPos.y, SunPos.y - 1.0));
            float occluded = 0.0;
            vec2 s = clamp(SunPos, 0.002, 0.998);
            for (int i = 0; i < 5; i++) {
                vec2 o = vec2(float(i - 2) * 0.012, float((i * 2) % 5 - 2) * 0.012);
                occluded += step(0.99999, texture(DepthSampler, clamp(s + o, 0.002, 0.998)).r);
            }
            float open = occluded / 5.0;
            float g = 0.20 * exp(-d * 7.0) + 0.08 * exp(-d * 2.4) + 0.025 * exp(-d * 0.8);
            float sunK = SunVisible * open * Day * (1.0 - smoothstep(0.0, 0.4, off)) * (1.0 - Storm * 0.9);
            col += vec3(1.0, 0.80, 0.52) * g * sunK * 0.7;
        }
    }

    // the sand storm
    if (Storm > 0.001) {
        float visibility = mix(300.0, 40.0, Storm);
        float fogged = sky ? 1.0 : 1.0 - exp(-pow(dist / visibility, 1.15));
        float swirl = noise(vec2(uv.x * 3.5 + Time * 0.35 + min(dist, 300.0) * 0.006, uv.y * 4.5 - Time * 0.06));
        float light = 0.25 + 0.75 * Day;
        // the colour of the fog of the game in a storm (see FLPVAtmosphere), a little deeper and darker towards the top
        vec3 dust = vec3(0.80, 0.44, 0.14) * light * (0.93 + 0.14 * swirl) * mix(1.10, 0.86, uv.y);
        float amount = clamp(fogged, 0.0, 1.0) * clamp(Storm * 1.08, 0.0, 1.0);
        // even the near things take the colour of the dust and lose their contrast
        col = mix(col, mix(vec3(luma), col, 0.7) * vec3(1.05, 0.80, 0.52), Storm * 0.55);
        col = mix(col, dust, amount);
        // sand in the air: a fine moving grain
        float grain = hash(floor(texCoord * InSize * 0.5) + floor(Time * 24.0));
        col += vec3(0.30, 0.15, 0.04) * (grain - 0.5) * 0.16 * Storm * light;
        // darker at the edges
        float edge = length((texCoord - 0.5) * vec2(aspect * 0.55, 0.9));
        col *= 1.0 - Storm * 0.30 * smoothstep(0.35, 1.0, edge);
    }

    fragColor = vec4(max(col, vec3(0.0)), 1.0);
}
