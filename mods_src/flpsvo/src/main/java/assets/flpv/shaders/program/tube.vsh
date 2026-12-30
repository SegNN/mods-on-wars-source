#version 150

in vec4 Position;
uniform vec2 OutSize;
uniform sampler2D SoftSampler;
out vec2 texCoord;
flat out float gain;

void main() {
    gl_Position = vec4(Position.xy / OutSize * 2.0 - 1.0, 0.2, 1.0);   // not by ProjMat: it is of the screen, and a smaller target would get only its corner
    texCoord = Position.xy / OutSize;
    // the tube opens and closes by itself: the mean light of the round field, once a corner and not once a pixel
    float light = 0.0, n = 0.0;
    for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) {
        vec2 q = (vec2(x, y) - 3.0) / 3.5;
        if (dot(q, q) > 1.0) continue;
        light += dot(textureLod(SoftSampler, vec2(0.5) + q * 0.5 * vec2(OutSize.y / OutSize.x, 1.0), 0.0).rgb, vec3(0.30, 0.59, 0.11));
        n += 1.0;
    }
    gain = clamp(0.41 / (light / n + 0.02), 0.52, 9.0);
}
