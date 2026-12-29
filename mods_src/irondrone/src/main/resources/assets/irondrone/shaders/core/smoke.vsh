#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord0;
out vec4 vertexColor;
out vec2 pixels;
out float seed;
out float vertexDistance;

void main() {
    vec4 at = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * at;
    vertexDistance = length(at.xyz);
    texCoord0 = UV0;
    vertexColor = Color;
    pixels = Normal.xy * 160.0;   // how many pixels of the puff there are from its middle to its edge, across and up
    seed = Normal.z;              // which puff it is, 0 to 1
}
