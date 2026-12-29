#version 150
in vec3 data;
out vec4 fragColor;
void main(){
    float opacity=exp(-data.x*data.x*4.)*max(0.,data.z);
    if(data.y<1.5)fragColor=vec4(vec3(1.,.51,.06)*opacity,opacity*.8);
    else fragColor=vec4(.15,.125,.11,1.)*opacity*(.23-.022*data.y);
}
