#version 150
uniform vec3 FlashColor;
uniform float FlashAlpha;
uniform float Pass;
uniform vec2 SourceCenter;
uniform vec2 SourceRadius;
uniform float SourceGlow;
uniform float SourceCore;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    if (Pass > 0.5) {
        vec2 p = (texCoord - SourceCenter) / max(SourceRadius, vec2(1.0E-5));
        float r2 = dot(p, p);
        if (r2 >= 1.0) discard;
        float edge = 1.0 - r2;
        float core = exp(-r2 * 57.0) * 3.25 * SourceCore;
        float inner = exp(-r2 * 13.5) * 1.33 * SourceCore;
        float halo = exp(-r2 * 2.1) * edge * edge * 0.92;
        vec3 hot = mix(FlashColor, vec3(1.0, 0.97, 0.9), clamp(core + inner * 0.55, 0.0, 1.0));
        fragColor = vec4(hot * (core + inner + halo) * SourceGlow, 0.0);
    } else {
        fragColor = vec4(FlashColor, FlashAlpha);
    }
}
