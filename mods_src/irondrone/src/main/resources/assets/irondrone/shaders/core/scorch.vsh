#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord0;
out vec4 vertexColor;
out vec2 shape;
out float vertexDistance;

void main() {
    vec4 at = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * at;
    vertexDistance = length(at.xyz);
    texCoord0 = UV0;      // where it is from the blast's middle, in blocks
    vertexColor = Color;  // alpha: how strong the scorch still is
    shape = Normal.xy;    // the scorch's radius / 32, which scorch it is
}
