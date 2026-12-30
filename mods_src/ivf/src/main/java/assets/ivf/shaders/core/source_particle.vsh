#version 150

#moj_import <fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out float vertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;
out float additive;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(ModelViewMat, Position, FogShape);
    texCoord0 = UV0;
    // an additive sprite carries 256 on its block light (SourceParticleRenderTypes.ADDITIVE_LIGHT)
    ivec2 light = UV2;
    additive = 0.0;
    if (light.x >= 256) { light.x -= 256; additive = 1.0; }
    vertexColor = Color * texelFetch(Sampler2, light / 16, 0);
}
