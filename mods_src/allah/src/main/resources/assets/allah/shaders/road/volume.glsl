#version 150
uniform vec4 bounds;
void main(){
    vec2 p=vec2(gl_VertexID%2,gl_VertexID/2)*2.-1.;
    gl_Position=vec4(clamp(bounds.xy+p*bounds.zw,-1.,1.),0.,1.);
}
