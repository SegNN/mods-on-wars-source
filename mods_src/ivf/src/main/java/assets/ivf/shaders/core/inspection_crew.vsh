#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec2 texCoord;
out vec4 vertexColor;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord = UV0;
    float shade = 0.55 + 0.45 * max(0.0, dot(normalize(Normal), normalize(vec3(0.35,0.8,0.48))));
    vertexColor = vec4(Color.rgb * shade, Color.a);
}
