#version 150
uniform sampler2D InSampler;
uniform sampler2D EnvironmentSampler;
in vec2 texCoord;
out vec4 fragColor;
void main(){if(texelFetch(EnvironmentSampler,ivec2(gl_FragCoord.xy),0).r<.5)discard;fragColor=texelFetch(InSampler,ivec2(gl_FragCoord.xy),0);}
