#version 150

// Fire (see com.irondrone.client.Fires): a quad, its place in the fire as UV0 (-1 to 1 each way), what the fire is in
// its colour and normal (see fire.fsh).

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec4 vertexColor;
out vec3 info;
out float vertexDistance;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    uv = UV0;
    vertexColor = Color;
    info = Normal;
    vertexDistance = length(view.xyz);
}
