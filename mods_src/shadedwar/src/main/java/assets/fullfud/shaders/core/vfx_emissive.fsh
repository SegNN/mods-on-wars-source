#version 150

// Purely emissive, additive (ONE, ONE) geometry: the FP-5 exhaust streak and
// the blinding nozzle glare.  Nothing here is lit; it IS the light source.

uniform float Time;
uniform float FogStart;
uniform float FogEnd;
// 0 = trail ribbon, 1 = nozzle glare billboard, 2 = hot exhaust jet.
uniform float Mode;
// Scales the soft halo / streak terms (bloom toggle).
uniform float GlowStrength;

in vec4 vertexColor;
in vec2 texCoord;
in float vertexDistance;

out vec4 fragColor;

const vec3 WHITE_HOT = vec3(1.0, 0.97, 0.90);

void main() {
    vec3 color;
    float energy;
    if (Mode < 0.5) {
        // Ribbon: texCoord.y runs across the width.  A razor thin white core
        // plus a soft coloured halo reads as a long-exposure rocket streak.
        float x = texCoord.y * 2.0 - 1.0;
        float core = exp(-x * x * 26.0);
        float halo = exp(-x * x * 3.5) * (1.0 - x * x) * 0.32 * GlowStrength;
        energy = (core * 1.15 + halo) * vertexColor.a;
        color = mix(vertexColor.rgb, WHITE_HOT, core * 0.8);
    } else if (Mode < 1.5) {
        // Glare: tiny over-exposed core, hot inner bloom, wide soft halo and a
        // horizontal lens streak.  All terms reach zero at the quad edge.
        vec2 p = texCoord * 2.0 - 1.0;
        float r2 = dot(p, p);
        if (r2 >= 1.0) discard;
        float edge = 1.0 - r2;
        float edge2 = edge * edge;
        float core = exp(-r2 * 85.0) * 4.5;
        float inner = exp(-r2 * 14.0) * 1.6;
        float halo = exp(-r2 * 2.0) * edge2 * 1.35 * GlowStrength;
        float sx = clamp(1.0 - abs(p.x), 0.0, 1.0);
        float streak = exp(-abs(p.y) * 40.0) * sx * sx * edge * 0.25 * GlowStrength;
        float flicker = 0.98 + 0.012 * sin(Time * 12.0) + 0.008 * sin(Time * 7.7 + 1.7);
        energy = (core + inner + halo + streak) * flicker * vertexColor.a;
        color = mix(vertexColor.rgb, WHITE_HOT, clamp(core * 0.7 + inner * 0.4, 0.0, 1.0));
    } else {
        // Procedural exhaust: longitudinal hot core, turbulent orange edge,
        // and a soft falloff into the smoke.  The quad uses no texture.
        float axial = clamp(texCoord.x, 0.0, 1.0);
        float lateral = abs(texCoord.y * 2.0 - 1.0);
        float wave = sin(axial * 28.0 - Time * 27.0 + sin(axial * 13.0 + Time * 12.0) * 1.4);
        float ripple = sin(axial * 47.0 + Time * 38.0 + lateral * 13.0);
        // Solid motor plume narrows into a bright spear before it breaks into smoke.
        float edgeWidth = mix(0.57, 0.12, axial) + wave * 0.045 + ripple * 0.020;
        float hotCore = exp(-lateral * lateral * 18.0) * (1.0 - smoothstep(0.24, 0.88, axial));
        float orangeShell = 1.0 - smoothstep(edgeWidth - 0.18, edgeWidth + 0.18, lateral);
        float endFade = 1.0 - smoothstep(0.64, 1.0, axial);
        float throat = smoothstep(0.0, 0.07, axial);
        float flicker = 0.94 + 0.04 * sin(Time * 32.0) + 0.02 * sin(Time * 61.0 + axial * 11.0);
        energy = (hotCore * 2.6 + orangeShell * 0.72 * GlowStrength)
            * endFade * throat * flicker * vertexColor.a;
        color = mix(vec3(1.0, 0.39, 0.08), WHITE_HOT, clamp(hotCore * 1.2, 0.0, 1.0));
    }
    // An emitter punches through fog far better than lit geometry does.
    float fog = FogEnd > FogStart ? smoothstep(FogStart, FogEnd, vertexDistance) : 0.0;
    energy *= 1.0 - fog * 0.5;
    if (energy < 0.02) discard;
    fragColor = vec4(color * energy, energy);
}
