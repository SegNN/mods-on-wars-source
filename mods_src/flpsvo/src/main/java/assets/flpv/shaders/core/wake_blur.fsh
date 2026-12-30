#version 150

// Round 196: one way of the blur of waking up; without a step the picture is only laid over the frame.
uniform sampler2D SceneSampler;
uniform vec4 Step; // one texel along the way (x, y), sigma in texels, alpha
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 sum = texture(SceneSampler, texCoord).rgb;
    float total = 1.0;
    if (Step.z > 0.0) for (int i = 1; i <= 18; i++) {
        float w = exp(-float(i * i) / (2.0 * Step.z * Step.z));
        vec2 d = Step.xy * float(i);
        sum += w * (texture(SceneSampler, texCoord + d).rgb + texture(SceneSampler, texCoord - d).rgb);
        total += 2.0 * w;
    }
    fragColor = vec4(sum / total, Step.w);
}
