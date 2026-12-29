#version 150
uniform sampler2D InSampler;
out vec4 fragColor;
void main(){
    vec2 smallest=vec2(1),largest=vec2(0);
    for(int y=0;y<18;y++)for(int x=0;x<32;x++){
        vec4 box=texelFetch(InSampler,ivec2(x,y),0);
        smallest=min(smallest,box.xy);largest=max(largest,box.zw);
    }
    vec2 pad=1.0/vec2(256,144);
    fragColor=vec4(smallest-pad,largest+pad);
}
