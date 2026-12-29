#version 150
uniform mat4 view;
uniform vec3 a,b;
uniform vec2 viewport,style;
out vec3 data;
void main(){
    vec4 s=view*vec4(a,1.),e=view*vec4(b,1.);
    vec2 direction=(e.xy/max(.01,e.w)-s.xy/max(.01,s.w))*viewport;
    direction/=max(length(direction),.001);
    float side=float(gl_VertexID%2)*2.-1.;
    vec4 p=gl_VertexID>=2 ? e : s;
    p.xy+=vec2(-direction.y,direction.x)*side*(style.x<1.5?4.8:3.+style.x*1.6)*p.w/viewport;
    gl_Position=p;
    data=vec3(side,style);
}
