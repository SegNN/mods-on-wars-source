#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;
uniform mat4 InstanceModelView[16];
uniform mat4 ProjMat;
uniform mat3 InstanceNormal[16];
uniform sampler2D Sampler2;
uniform vec2 LightCoords;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform float Emissive;
uniform float Preview;
uniform int FogShape;
out vec2 texCoord;
out vec4 litColor;
out float distanceFromCamera;

void main() {
    vec4 viewPosition = InstanceModelView[gl_InstanceID] * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPosition;
    vec3 n = normalize(InstanceNormal[gl_InstanceID] * Normal);
    float directional = min(1.0, 0.4 + 0.6 * (max(0.0, dot(normalize(Light0_Direction), n)) + max(0.0, dot(normalize(Light1_Direction), n))));
    vec4 illumination = Preview > 0.5 ? vec4(1.0) : texture(Sampler2, clamp(LightCoords / 256.0, vec2(0.03125), vec2(0.96875)));
    litColor = Emissive > 0.5 ? Color : Color * vec4(vec3(directional), 1.0) * illumination;
    texCoord = UV0;
    distanceFromCamera = Preview > 0.5 ? 0.0 : (FogShape == 0 ? length(viewPosition.xyz) : max(length(viewPosition.xz), abs(viewPosition.y)));
}
