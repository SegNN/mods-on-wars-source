#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec4 resolved = texture(Sampler0, texCoord);
    if (resolved.a < 0.001) discard;
    gl_FragDepth = texture(Sampler1, texCoord).r;
    fragColor = resolved * ColorModulator.a;
}
