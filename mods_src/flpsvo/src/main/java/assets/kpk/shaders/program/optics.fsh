#version 150

// What a glass lens does to a picture, in one pass: a touch of pincushion bending towards the rim, colour fringes that grow
// with the square of the distance from the axis, a pull of focus while the magnification changes, crisper edges, light that
// bleeds out of bright spots, a slightly cooler and more contrasty colour, darker edges, and a fine grain.

uniform sampler2D DiffuseSampler;

uniform vec2 InSize;
uniform vec2 OutSize;
uniform float Seconds;
uniform float Strength;
uniform vec2 Centre;
uniform float Radius;
uniform float Aberration;
uniform float Sharpen;
uniform float Bloom;
uniform float Shade;
uniform float Grain;
uniform float Focus;
uniform float Saturation;
uniform float Contrast;
uniform vec3 Tint;

in vec2 texCoord;

out vec4 fragColor;

vec3 fetch(vec2 uv) {
    return texture(DiffuseSampler, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    vec3 source = texture(DiffuseSampler, texCoord).rgb;
    if (Strength <= 0.001) {
        fragColor = vec4(source, 1.0);
        return;
    }

    vec2 aspect = vec2(InSize.x / InSize.y, 1.0);
    vec2 dir = texCoord - Centre;
    float r = length(dir * aspect) / Radius;
    float r2 = r * r;

    vec2 uv = Centre + dir * (1.0 - 0.05 * r2 * Strength);
    vec2 fringe = dir * (Aberration * r2 * Strength);

    vec3 col;
    if (Focus > 0.003) {
        vec3 acc = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            float t = float(i) / 7.0;
            vec2 u = Centre + (uv - Centre) * (1.0 - Focus * t * 0.3);
            acc += vec3(fetch(u + fringe).r, fetch(u).g, fetch(u - fringe).b);
        }
        col = acc / 8.0;
    } else {
        col = vec3(fetch(uv + fringe).r, fetch(uv).g, fetch(uv - fringe).b);
    }

    vec2 px = 1.0 / InSize;
    vec3 around = (fetch(uv + vec2(px.x, 0.0)) + fetch(uv - vec2(px.x, 0.0)) + fetch(uv + vec2(0.0, px.y)) + fetch(uv - vec2(0.0, px.y))) * 0.25;
    col += (col - around) * Sharpen;

    if (Bloom > 0.001) {
        vec3 glow = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.7853982;
            vec2 o = vec2(cos(a), sin(a));
            glow += max(fetch(uv + o * px * 5.0) - 0.72, 0.0) + max(fetch(uv + o * px * 11.0) - 0.72, 0.0);
        }
        col += glow * (Bloom / 8.0);
    }

    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(luma), col, Saturation);
    col = (col - 0.5) * Contrast + 0.5;
    col *= Tint;

    float edge = smoothstep(0.55, 1.05, r);
    col *= 1.0 - Shade * edge;

    col += (hash(texCoord * OutSize + fract(Seconds) * 91.7) - 0.5) * Grain;

    fragColor = vec4(mix(source, max(col, 0.0), Strength), 1.0);
}
