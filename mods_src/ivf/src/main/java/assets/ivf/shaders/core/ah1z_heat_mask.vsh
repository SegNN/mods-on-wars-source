#version 150
in vec3 Position;
in vec4 Color;
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out float radiance;
void main() { gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0); radiance = Color.r * (0.94 + 0.06 * abs(Normal.z)); }
