#version 150
// Shows the TSS sensor image (ah1z_thermal) at window size: bilinear between cell centres, because nearest cells at a
// non-integer scale come out one or two screen pixels wide in turn and read as banding. WHOT or BHOT, faint vignette.
uniform sampler2D SensorSampler;
uniform float Mode;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    float value = texture(SensorSampler, texCoord).r;
    vec2 centred = texCoord - 0.5;
    if (Mode > 0.5) value = 1.0 - value;
    value *= 1.0 - dot(centred, centred) * 0.08;
    fragColor = vec4(vec3(value), 1.0);
}
