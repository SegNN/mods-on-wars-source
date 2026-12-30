#version 150

// The way back of the headlight pass when the hardware copy of the picture is refused: the lit picture is drawn over the main one, colour only.
uniform sampler2D Source;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    fragColor = vec4(texture(Source, texCoord).rgb, 1.0);
}
