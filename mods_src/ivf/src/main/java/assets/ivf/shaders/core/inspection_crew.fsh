#version 150
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float Hit;
in vec2 texCoord;
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    vec4 skin = texture(Sampler0, texCoord) * vertexColor;
    if (skin.a < 0.1) discard;
    float gray = dot(skin.rgb, vec3(0.2126,0.7152,0.0722));
    fragColor = vec4(mix(vec3(gray), skin.rgb * vec3(1.0,0.45,0.38), Hit), skin.a) * ColorModulator;
}
