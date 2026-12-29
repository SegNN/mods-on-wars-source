#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
out float vertexDistance;
out vec4 vertexColor;
void main(){
 gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
 vertexDistance=FogShape==0?length(Position):max(length(Position.xz),abs(Position.y));
 // Interpolate associated colour. Otherwise transparent pale rim vertices
 // inject white into the dark cavity before alpha blending even happens.
 vertexColor=vec4(Color.rgb*Color.a,Color.a)*texelFetch(Sampler2,UV2/16,0);
}
