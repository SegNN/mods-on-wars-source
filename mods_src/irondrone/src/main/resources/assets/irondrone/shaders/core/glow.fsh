#version 150

// Light added on over what is behind it (see com.irondrone.client.Glows). A glow's quad carries its place in the glow
// as UV0: (0, 0) its middle, 1 out at its rim. Worked out at every pixel, so it falls away smoothly, as light in haze
// does, with no facets and no rings; redder out toward its rim, as fire's light is; and stirred by less than one step
// of the screen's colour, so a wide faint glow on a dark sky does not show in bands. Plain shapes (a tongue of flame)
// come with UV0 (0, 0) all over and are drawn as their own colours. Added on one to one (the blend is ONE, ONE); its
// alpha is next to nothing, only enough for a layer of the fabulous graphics' to count it as there, hiding nothing.

in vec2 texCoord0;
in vec4 vertexColor;

uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
// > 0 (a Glows.SOFT batch under a shader pack): Sampler0 holds the scene's depth, and the glow fades out over this
// many blocks in front of what is behind it, so it never ends in a hard cut the pack's TAA jitter makes flicker
uniform float Soft;

out vec4 fragColor;

// distance along the view of a depth-buffer value, for this perspective
float far(float depth) {
    return ProjMat[3][2] / (depth * 2.0 - 1.0 + ProjMat[2][2]);
}

void main() {
    float r2 = dot(texCoord0, texCoord0);
    float edge = clamp(1.0 - r2, 0.0, 1.0);
    float glow = edge * edge * exp(-2.6 * r2);
    vec3 tint = mix(vec3(1.0, 0.6, 0.36), vec3(1.0), smoothstep(0.0, 0.7, glow));
    float bright = vertexColor.a * glow;
    if (Soft > 0.0) {
        float scene = texture(Sampler0, gl_FragCoord.xy / ScreenSize).r;
        bright *= clamp((far(scene) - far(gl_FragCoord.z)) / Soft, 0.0, 1.0);
    }
    vec3 light = vertexColor.rgb * tint * bright;
    float stir = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(max(light + stir / 255.0, 0.0), clamp(bright * 40.0, 0.0, 1.0) * 0.006) * ColorModulator;
}
