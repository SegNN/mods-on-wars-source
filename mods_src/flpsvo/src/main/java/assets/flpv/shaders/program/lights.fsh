#version 150

// Round 89: the light of fire. Up to eight POINT lights (oil wells, burning hulls, the flash of a blast; worked out on the CPU in view space) are added over the finished
// picture: the surfaces near a light take its colour (the position of each pixel is rebuilt from the depth, the falloff is smooth and ends at the radius of the light) and the
// light itself glows on the screen as a soft halo, hidden where something stands in front of it. A pass with no light on the screen is not made at all.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

uniform vec2 InSize;
uniform vec2 NearFar;
uniform vec2 ProjScale; // 1 / projection[0][0], 1 / projection[1][1]
uniform float LightN;
uniform float LightData[64]; // per light: x y z (view space), radius, r g b (times the strength), halo (m)

in vec2 texCoord;

out vec4 fragColor;

float linearDepth(float d) {
    float z = d * 2.0 - 1.0;
    return 2.0 * NearFar.x * NearFar.y / (NearFar.y + NearFar.x - z * (NearFar.y - NearFar.x));
}

void main() {
    vec3 col = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth > 0.99999;
    float dist = sky ? 100000.0 : linearDepth(depth);
    vec3 view = vec3((texCoord * 2.0 - 1.0) * ProjScale * dist, -dist);
    float aspect = InSize.x / InSize.y;
    int n = int(LightN + 0.5);
    vec3 add = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        if (i >= n) break;
        int o = i * 8;
        vec3 lp = vec3(LightData[o], LightData[o + 1], LightData[o + 2]);
        float rad = LightData[o + 3];
        vec3 lc = vec3(LightData[o + 4], LightData[o + 5], LightData[o + 6]);
        float halo = LightData[o + 7];

        // the surfaces: a soft falloff that reaches zero at the radius; the texture shows through (col) and a little is added to what is very dark
        if (!sky) {
            vec3 dv = view - lp;
            float r2 = rad * rad;
            float d2 = dot(dv, dv);
            if (d2 < r2) {
                float f = 1.0 - d2 / r2;
                f *= f;
                add += lc * f * (col * 0.95 + 0.07);
            }
        }

        // the halo on the screen: only for a light in front of the camera, only near it on the screen, only where it is not covered
        if (lp.z < -0.2 && halo > 0.0) {
            float lz = -lp.z;
            vec2 suv = lp.xy / (lz * ProjScale) * 0.5 + 0.5;
            float hr = halo / (lz * ProjScale.y * 2.0);
            vec2 delta = (texCoord - suv) * vec2(aspect, 1.0);
            float dd = length(delta);
            if (dd < hr * 6.0 && suv.x > -0.2 && suv.x < 1.2 && suv.y > -0.2 && suv.y < 1.2) {
                vec2 s = clamp(suv, 0.002, 0.998);
                float open = 0.0;
                for (int k = 0; k < 4; k++) {
                    vec2 oo = vec2(float(k & 1) * 2.0 - 1.0, float(k >> 1) * 2.0 - 1.0) * 0.006;
                    float dk = texture(DepthSampler, clamp(s + oo, 0.002, 0.998)).r;
                    open += (dk > 0.99999 || linearDepth(dk) > lz - 0.8) ? 0.25 : 0.0;
                }
                float q = dd / hr;
                float g = 0.55 / (1.0 + 9.0 * q * q) + 0.45 * exp(-2.2 * q);
                add += lc * g * open * 0.55;
            }
        }
    }
    fragColor = vec4(col + add, 1.0);
}
