#version 150
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
out vec4 fragColor;
void main(){
 // The batch applies this bias with fixed-function polygon offset. Keeping depth
 // out of the fragment shader allows the GPU to reject hidden decal fragments early.
 vec4 ink=vertexColor*ColorModulator;
 ink.rgb/=max(vertexColor.a,0.000001);
 float fog=FogEnd>FogStart?smoothstep(FogStart,FogEnd,vertexDistance):step(FogStart,vertexDistance);
 fragColor=vec4(mix(ink.rgb,FogColor.rgb,fog*FogColor.a),ink.a);
}
