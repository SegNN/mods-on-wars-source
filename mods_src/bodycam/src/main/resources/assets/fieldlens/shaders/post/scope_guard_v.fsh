#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;
void main(){
    float total=0.0,weights=0.0;
    for(int i=-24;i<=24;i++){
        float w=exp(-float(i*i)/128.0);
        total+=w*texture(InSampler,clamp(texCoord+vec2(0,float(i)/36.0),vec2(0),vec2(1))).r;weights+=w;
    }
    fragColor=vec4(vec3(total/weights),1);
}
