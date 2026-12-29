#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 dx=dFdx(texCoord),dy=dFdy(texCoord);
    vec3 sum=vec3(0);
    for(int y=0;y<4;y++) for(int x=0;x<4;x++)
        sum+=texture(InSampler,texCoord+dx*((float(x)+.5)/4.0-.5)+dy*((float(y)+.5)/4.0-.5)).rgb;
    fragColor=vec4(sum/16.0,1);
}
