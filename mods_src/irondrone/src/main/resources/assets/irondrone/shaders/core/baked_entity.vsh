#version 150

// A model part kept on the GPU: its vertices are in the part's own frame, PoseMat/NormalMat place it for this
// frame (the entity and bone transforms, camera-relative), and the block/sky light comes in as a uniform.
// Otherwise as vanilla's rendertype_entity_cutout_no_cull.

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 PoseMat;
uniform mat3 NormalMat;
uniform ivec2 LightCoords;
uniform int FogShape;

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec2 texCoord0;

void main() {
    vec4 pos = PoseMat * vec4(Position, 1.0);
    gl_Position = ProjMat * ModelViewMat * pos;

    vertexDistance = fog_distance(pos.xyz, FogShape);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(NormalMat * Normal), Color);
    lightMapColor = texelFetch(Sampler2, LightCoords / 16, 0);
    texCoord0 = UV0;
}
