#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;
void main(){
    vec2 tile=floor(gl_FragCoord.xy);
    vec2 smallest=vec2(1),largest=vec2(0);
    for(int y=0;y<8;y++)for(int x=0;x<8;x++){
        vec2 uv=(tile*8.0+vec2(x,y)+.5)/vec2(256,144);
        if(texture(InSampler,uv).r>.5){smallest=min(smallest,uv);largest=max(largest,uv);}
    }
    fragColor=vec4(smallest,largest);
}
