#version 330 core
layout(location=0) in vec3 Position;
layout(location=1) in vec3 Normal;
layout(location=2) in vec2 UV;
uniform mat4 MVP, Model;
uniform vec3 Films[6], Warm, Up, Eye;
uniform vec4 Zones[16];
uniform int Heaters, Mode;
uniform float Radius;
out vec3 localPos, nrm, film;
out vec2 uv;
out vec3 skyPos;
vec3 projectRoof(vec3 p) {
    vec3 right=normalize(cross(Up,abs(Up.z)<0.90?vec3(0,0,1):vec3(1,0,0)));
    return vec3(dot(right,p),dot(cross(right,Up),p),-dot(Up,p))/Radius;
}
void main() {
    vec3 p=(Model*vec4(Position,1)).xyz;
    uv=UV;
    localPos=p;
    skyPos=projectRoof(p);
    if(Mode==5){gl_Position=MVP*vec4(p,1);return;}
    if(Mode==0){gl_Position=vec4(skyPos,1);return;}
    vec3 n=mat3(Model)*Normal;
    nrm=length(n)>0.0001?normalize(n):Up;
    vec3 weights=nrm*nrm;
    film=weights.x*Films[nrm.x<0.0?3:0]+weights.y*Films[nrm.y<0.0?4:1]+weights.z*Films[nrm.z<0.0?5:2];
    float heat=0.0;
    for(int i=0;i<Heaters;i++) {
        vec3 d=(p-Zones[i].xyz)/Zones[i].w;
        heat=max(heat,1.0-smoothstep(0.0,1.6,dot(d,d)));
    }
    float warmDepth=mix(film.y,Warm.y,heat);
    if(Mode==1) {
        float depth=0.045*warmDepth*max(0.0,dot(nrm,Up));
        p+=nrm*(0.0014+depth*0.28)+Up*(depth*0.72);
    }
    gl_Position=MVP*vec4(p,1);
}
