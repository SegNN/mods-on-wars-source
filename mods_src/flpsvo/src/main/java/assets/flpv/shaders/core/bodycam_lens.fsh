#version 150

// Round 158: the slight bulge of a body camera's lens.
uniform sampler2D SceneSampler;
uniform vec4 Lens; // bulge, unused, width, height
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    float aspect = Lens.z / max(Lens.w, 1.0);
    vec2 p = (uv - 0.5) * 2.0;
    float r2 = dot(p * vec2(aspect, 1.0), p * vec2(aspect, 1.0)) / (aspect * aspect + 1.0);
    // an inverse division lens, scaled so that the corner stays a corner: nothing is read from outside the picture
    float k2 = Lens.x;
    float k4 = k2 * 0.18;
    vec2 at = 0.5 + p * 0.5 * (1.0 - k2 - k4) / (1.0 - k2 * r2 - k4 * r2 * r2);
    vec3 color = texture(SceneSampler, at).rgb;
    // the dark corners are gone (owner: «затемнение по углам убери»)
    fragColor = vec4(color, 1.0);
}
