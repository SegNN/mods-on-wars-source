#version 150
out vec4 fragColor;
in float radiance;
void main() { fragColor = vec4(vec3(radiance), 1.0); }
