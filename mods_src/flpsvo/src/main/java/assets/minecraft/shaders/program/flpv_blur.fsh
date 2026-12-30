#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform vec2 BlurDir;
uniform float Radius;

out vec4 fragColor;

void main() {
    if (Radius < 0.2) {
        fragColor = texture(DiffuseSampler, texCoord);
        return;
    }

    vec3 blurred = vec3(0.0);
    float totalWeight = 0.0;
    int rLimit = int(ceil(Radius));
    if (rLimit > 16) rLimit = 16;

    float sigma = max(Radius * 0.45, 0.5);
    float twoSigmaSq = 2.0 * sigma * sigma;

    for (int r = -rLimit; r <= rLimit; r++) {
        float offset = float(r);
        float weight = exp(-(offset * offset) / twoSigmaSq);
        vec4 sampleVal = texture(DiffuseSampler, texCoord + oneTexel * offset * BlurDir);
        blurred += sampleVal.rgb * weight;
        totalWeight += weight;
    }

    fragColor = vec4(blurred / max(totalWeight, 0.0001), 1.0);
}
