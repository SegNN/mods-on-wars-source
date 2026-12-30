#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
// x: soft-particle fade depth in 1/16 block; 0 keeps the hard depth edge.
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord;
out vec4 vertexColor;
out float vertexDistance;
out float softRange;
flat out int fieldKind;
out float fieldTime;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord = UV0;
    vertexColor = Color;
    // Vertices are camera-relative with the view rotation already baked in,
    // so their length is the camera distance whatever ModelViewMat holds.
    vertexDistance = length(Position);
    softRange = float(UV2.x) / 16.0;
    fieldKind=UV2.y >> 12;
    fieldTime=float(UV2.y & 4095)/4095.0;
}
