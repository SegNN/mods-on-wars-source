#version 150
uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
in vec2 texCoord;
out vec4 fragColor;
void main(){
    vec2 size=vec2(textureSize(DepthSampler,0));
    float total=0.0,weights=0.0;
    for(int i=-24;i<=24;i++){
        float w=exp(-float(i*i)/128.0);
        vec2 uv=clamp(texCoord+vec2(float(i)*size.y/(36.0*size.x),0),vec2(0),vec2(1));
        total+=w*texture(InSampler,uv).r;weights+=w;
    }
    fragColor=vec4(vec3(total/weights),1);
}
