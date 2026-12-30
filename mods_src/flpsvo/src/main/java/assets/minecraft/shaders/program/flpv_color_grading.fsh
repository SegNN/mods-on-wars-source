#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform vec2 OutSize;

uniform float Saturation;
uniform float Contrast;
uniform float Brightness;
uniform vec3 ShadowTint;
uniform vec3 HighlightTint;
uniform float VignetteStrength;
uniform float OliveShift;
uniform float SkyDesat;
uniform float GrainStrength;

out vec4 fragColor;

float luminance(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec4 srcColor = texture(DiffuseSampler, texCoord);
    vec3 color = srcColor.rgb;

    float lum = luminance(color);

    // 1. Foliage Selective Treatment (Subtle organic olive shift without darkening)
    if (OliveShift > 0.001) {
        float maxRB = max(color.r, color.b);
        float greenDominance = clamp((color.g - maxRB) * 2.5, 0.0, 1.0);
        if (greenDominance > 0.001) {
            vec3 oliveColor = vec3(
                color.r * 1.02 + lum * 0.02,
                color.g * 0.92 + lum * 0.05,
                color.b * 0.82 + lum * 0.02
            );
            color = mix(color, oliveColor, greenDominance * OliveShift);
        }
    }

    // 2. Sky Selective Treatment (Subtle sky cooling)
    if (SkyDesat > 0.001) {
        float maxRG = max(color.r, color.g);
        float blueDominance = clamp((color.b - maxRG) * 2.0, 0.0, 1.0);
        if (blueDominance > 0.001) {
            vec3 coolSky = mix(color, vec3(lum * 0.98, lum * 0.99, color.b * 0.98), SkyDesat);
            color = mix(color, coolSky, blueDominance);
        }
    }

    // 3. Contrast (Neutral vanilla gamma curve)
    if (abs(Contrast - 1.0) > 0.001) {
        color = (color - 0.5) * Contrast + 0.5;
    }
    color += vec3(Brightness);

    // 4. Global Saturation
    if (abs(Saturation - 1.0) > 0.001) {
        lum = luminance(color);
        color = mix(vec3(lum), color, Saturation);
    }

    // 5. Subtle Split-Toning
    lum = luminance(color);
    float shadowFactor = clamp(1.0 - lum * 2.2, 0.0, 1.0);
    float highlightFactor = clamp((lum - 0.5) * 2.0, 0.0, 1.0);
    color *= mix(vec3(1.0), ShadowTint, shadowFactor * 0.15);
    color *= mix(vec3(1.0), HighlightTint, highlightFactor * 0.12);

    // 6. Subtle Peripheral Vignette
    if (VignetteStrength > 0.001) {
        vec2 aspect = vec2(InSize.x / max(InSize.y, 1.0), 1.0);
        vec2 uvFromCenter = (texCoord - 0.5) * aspect;
        float dist = length(uvFromCenter);
        float vig = smoothstep(0.95, 0.30, dist * VignetteStrength * 1.5);
        color *= mix(1.0, vig, 0.10);
    }

    // 7. Tactical Grain
    if (GrainStrength > 0.0001) {
        float noise = fract(sin(dot(texCoord * InSize, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
        color += vec3(noise * GrainStrength * clamp(1.0 - lum * 0.5, 0.3, 1.0));
    }

    color = clamp(color, 0.0, 1.0);

    fragColor = vec4(color, srcColor.a);
}
