#version 150

in vec4 Position;
uniform mat4 ProjMat;
uniform vec2 InSize;
uniform vec2 OutSize;
uniform vec2 BlurDir;
out vec2 texCoord;
out vec2 sampleStep;

void main() {
    gl_Position = ProjMat * vec4(Position.xy, 0.0, 1.0);
    texCoord = Position.xy / OutSize;
    sampleStep = BlurDir / InSize;
}
