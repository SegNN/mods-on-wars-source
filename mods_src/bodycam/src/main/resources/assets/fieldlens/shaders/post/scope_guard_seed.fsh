#version 150
uniform sampler2D DepthSampler;
uniform sampler2D OpticSampler;
uniform float MaskReady;
uniform float DepthCutoff;
in vec2 texCoord;
out vec4 fragColor;
void main(){
    float occupied=0.0;
    for(int y=0;y<4;y++)for(int x=0;x<4;x++){
        vec2 uv=clamp(texCoord+(vec2(x,y)*.25-.375)/vec2(64,36),vec2(0),vec2(1));
        occupied+=(texture(DepthSampler,uv).r<DepthCutoff || (MaskReady>.5 && texture(OpticSampler,uv).r>.5))?1.0:0.0;
    }
    fragColor=vec4(vec3(occupied/16.0),1);
}
