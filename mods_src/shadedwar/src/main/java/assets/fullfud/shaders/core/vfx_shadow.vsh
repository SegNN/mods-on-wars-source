#version 150

in vec4 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 texCoord;
out float distanceFromCamera;

void main() {
    vec4 viewPosition = ModelViewMat * Position;
    gl_Position = ProjMat * viewPosition;
    vertexColor = Color;
    texCoord = UV0;
    distanceFromCamera = length(viewPosition.xyz);
}
