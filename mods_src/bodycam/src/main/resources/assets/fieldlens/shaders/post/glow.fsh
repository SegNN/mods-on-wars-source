#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 stepUV=1.0/vec2(textureSize(InSampler,0));
    vec2 radius=max(vec2(dFdx(texCoord.x),dFdy(texCoord.y))*.6,stepUV);
    vec2 lo=stepUV*.5,hi=1.0-lo;
    vec3 a=pow(max(texture(InSampler,clamp(texCoord+vec2(radius.x,0),lo,hi)).rgb,vec3(0)),vec3(2.2));
    vec3 b=pow(max(texture(InSampler,clamp(texCoord-vec2(radius.x,0),lo,hi)).rgb,vec3(0)),vec3(2.2));
    vec3 c=pow(max(texture(InSampler,clamp(texCoord+vec2(0,radius.y),lo,hi)).rgb,vec3(0)),vec3(2.2));
    vec3 d=pow(max(texture(InSampler,clamp(texCoord-vec2(0,radius.y),lo,hi)).rgb,vec3(0)),vec3(2.2));
    // Encode for RGBA8 storage; the sensor decodes one filtered sample per output pixel.
    fragColor=vec4(pow((a+b+c+d)*.25,vec3(1.0/2.2)),1);
}
