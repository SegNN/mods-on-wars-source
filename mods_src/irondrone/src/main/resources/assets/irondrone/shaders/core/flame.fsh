#version 150

// A flame's coloured body laid over what is behind it (see com.irondrone.client.Glows#FLAT): plain vertex colours with
// their alpha, so its orange stays orange on a bright day sky where added light (glow.fsh) only whitens.

in vec4 vertexColor;

uniform vec4 ColorModulator;

out vec4 fragColor;

void main() {
    vec4 colour = vertexColor * ColorModulator;
    if (colour.a < 0.004) {
        discard;
    }
    fragColor = colour;
}
