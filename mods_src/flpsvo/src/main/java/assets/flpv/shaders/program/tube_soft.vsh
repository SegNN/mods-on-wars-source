#version 150

in vec4 Position;
uniform vec2 OutSize;
out vec2 texCoord;

void main() {
    gl_Position = vec4(Position.xy / OutSize * 2.0 - 1.0, 0.2, 1.0);   // not by ProjMat: it is of the screen, and a smaller target would get only its corner
    texCoord = Position.xy / OutSize;
}
