#version 150
uniform sampler2D Scene;
uniform vec2 DisplayAnchor;
uniform vec2 SourceAnchor;
uniform float Zoom;
uniform int Aa;
in vec2 uv;out vec4 fragColor;
vec4 scene(vec2 p){vec2 pixel=1.0/vec2(textureSize(Scene,0));return texture(Scene,clamp(p,pixel*.5,1.0-pixel*.5));}
float luma(vec3 c){return dot(c,vec3(.299,.587,.114));}
void main(){
 vec2 pixel=1.0/vec2(textureSize(Scene,0));
 vec2 p=SourceAnchor+(uv-DisplayAnchor)/max(Zoom,1.0);
 vec4 center=scene(p);if(Aa==0){fragColor=center;return;}
 float nw=luma(scene(p+pixel*vec2(-1,1)).rgb),ne=luma(scene(p+pixel*vec2(1,1)).rgb);
 float sw=luma(scene(p+pixel*vec2(-1,-1)).rgb),se=luma(scene(p+pixel*vec2(1,-1)).rgb),m=luma(center.rgb);
 float lo=min(m,min(min(nw,ne),min(sw,se))),hi=max(m,max(max(nw,ne),max(sw,se)));
 if(hi-lo<max(.0312,hi*.125)){fragColor=center;return;}
 vec2 dir=vec2(-((nw+ne)-(sw+se)),(nw+sw)-(ne+se));
 float reduce=max((nw+ne+sw+se)*.03125,.0078125);
 dir=clamp(dir/(min(abs(dir.x),abs(dir.y))+reduce),vec2(-8),vec2(8))*pixel;
 vec3 a=.5*(scene(p-dir/6).rgb+scene(p+dir/6).rgb);
 vec3 b=a*.5+.25*(scene(p-dir*.5).rgb+scene(p+dir*.5).rgb);
 float lb=luma(b);fragColor=vec4(lb<lo || lb>hi?a:b,center.a);
}
