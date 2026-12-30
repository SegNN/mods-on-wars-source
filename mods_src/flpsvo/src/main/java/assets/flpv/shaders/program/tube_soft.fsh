#version 150

// round 274: the small soft copy of the picture for the tube of a thermal helmet: a part of the picture first, then a blur along Dir
uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform vec2 Dir;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = vec3(0.0);
    if (Dir.x + Dir.y == 0.0) {
        for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) c += texture(DiffuseSampler, texCoord + (vec2(x, y) - 1.5) * 0.25 / OutSize).rgb;
        fragColor = vec4(c / 16.0, 1.0);
        return;
    }
    vec2 d = Dir / OutSize;
    c = texture(DiffuseSampler, texCoord).rgb * 0.2;
    c += (texture(DiffuseSampler, texCoord + d).rgb + texture(DiffuseSampler, texCoord - d).rgb) * 0.17;
    c += (texture(DiffuseSampler, texCoord + d * 2.0).rgb + texture(DiffuseSampler, texCoord - d * 2.0).rgb) * 0.12;
    c += (texture(DiffuseSampler, texCoord + d * 3.0).rgb + texture(DiffuseSampler, texCoord - d * 3.0).rgb) * 0.07;
    c += (texture(DiffuseSampler, texCoord + d * 4.0).rgb + texture(DiffuseSampler, texCoord - d * 4.0).rgb) * 0.04;
    fragColor = vec4(c, 1.0);
}
