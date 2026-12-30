#version 150

// The hands and the items in them are drawn after the world, so the shader of the world does not see them: this pass gives them the light of
// the weather too (hot yellow light by day, cold dark by night, the dust of a sand storm). Only what the hand covers is changed: the depth
// buffer was cleared before the hands, so every pixel that has a depth now belongs to a hand or an item.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

uniform vec2 InSize;
uniform vec2 OutSize;
uniform float Storm;
uniform float Day;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 col = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    if (depth > 0.99999) {
        fragColor = vec4(col, 1.0);
        return;
    }
    float luma = dot(col, vec3(0.299, 0.587, 0.114));

    float hot = Day * (1.0 - Storm);
    vec3 warm = mix(vec3(luma), col, 1.10) * vec3(1.105, 1.0, 0.835);
    col = mix(col, warm * 1.04, hot);

    // round 50: no cold grey grade at night (the same as the world)

    if (Storm > 0.001) {
        col = mix(col, mix(vec3(luma), col, 0.7) * vec3(1.05, 0.80, 0.52), Storm * 0.62);
        col *= 1.0 - Storm * 0.20;
    }
    fragColor = vec4(max(col, vec3(0.0)), 1.0);
}
