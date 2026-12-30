#version 150

// White-hot thermal camera. The sensor is coarse (384 x 288), sees the sky as cold, the ground at a dull
// mid-grey that loses contrast with distance, and heat sources (living bodies, fire, lava, lit lamps) as bright.
// Fixed-pattern noise and a faint vignette come from the uncooled microbolometer.
//
// This pass runs once per sensor cell, into a 384 x 288 target: every screen pixel inside a cell read the same
// samples and hashes, so drawing it at window size repeated identical work millions of times. It stores the cell's
// signal before the vignette as a 16-bit fixed-point value packed into red and green, so the display pass
// (fpv_thermal_display) can apply the per-pixel vignette and clamp exactly as the single full-size pass did.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 OutSize;
uniform float NoiseTime;

in vec2 texCoord;
out vec4 fragColor;

// The sensor resolution: 384 x 288 on the FPV camera, 640 x 512 (less under digital zoom) on the camera drone.
uniform vec2 SensorSize;
#define SENSOR SensorSize
// 0 for the FPV's bare core; 1 for the camera drone's radiometric camera, whose flat-field correction removes the
// fixed pattern and the column stripes, with a sharper lens and much less temporal noise.
uniform float SensorGrade;
const float NEAR = 0.05;
const float FAR = 1024.0;

// PCG integer hash: independent values per sensor cell and per frame. Adding the frame number to the cell
// coordinate, as before, only slid one fixed pattern diagonally across the picture.
uint pcg(uint v) {
    uint state = v * 747796405u + 2891336453u;
    uint word = ((state >> ((state >> 28u) + 4u)) ^ state) * 277803737u;
    return (word >> 22u) ^ word;
}

float hash(vec2 cell, float frame) {
    uvec3 u = uvec3(ivec3(int(cell.x), int(cell.y), int(frame)));
    return float(pcg(u.x + pcg(u.y + pcg(u.z)))) / 4294967295.0;
}

float linearDepth(float depth) {
    float z = depth * 2.0 - 1.0;
    return 2.0 * NEAR * FAR / (FAR + NEAR - z * (FAR - NEAR));
}

float heatAt(vec2 uv) {
    vec3 color = texture(DiffuseSampler, uv).rgb;
    float depth = texture(DepthSampler, uv).r;
    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    if (depth >= 0.99999) {
        // Clear sky radiates almost nothing; it is coldest overhead.
        return 0.06 + 0.07 * (1.0 - uv.y);
    }
    float distance = linearDepth(depth);
    // In thermal mode the light map ignores daylight: every surface gets the same low light (0.30 of its colour),
    // and only block light at an emitter's own level brightens it toward full (LightTextureThermalMixin).
    // So a white block stays a mid-grey surface; torches, fire, lava, lit lamps and the full-bright bodies of
    // living things are what reach the top of the range.
    float peak = max(color.r, max(color.g, color.b));
    float ground = 0.22 + 0.80 * min(luma, 0.32) + 0.35 * max(luma - 0.32, 0.0);
    float hot = smoothstep(0.62, 0.90, peak);
    float heat = mix(ground, 1.0, hot);
    // Air between camera and target washes contrast toward its own temperature.
    return mix(heat, 0.30, smoothstep(48.0, 420.0, distance) * 0.75);
}

void main() {
    // At sensor resolution each fragment is one cell; the same mapping still holds at any target size.
    vec2 cell = (floor(texCoord * SENSOR) + 0.5) / SENSOR;
    vec2 texel = 1.0 / SENSOR;
    // A slightly soft lens: average the sensor cell with its neighbours.
    float side = mix(0.1, 0.04, SensorGrade);
    float heat = heatAt(cell) * (1.0 - 4.0 * side)
        + (heatAt(cell + vec2(texel.x, 0.0)) + heatAt(cell - vec2(texel.x, 0.0))
        + heatAt(cell + vec2(0.0, texel.y)) + heatAt(cell - vec2(0.0, texel.y))) * side;
    vec2 sensorCell = floor(texCoord * SENSOR);
    // Fixed pattern: each bolometer pixel's own offset, plus the column stripes of the readout amplifiers.
    float fixedPattern = ((hash(sensorCell, 0.0) - 0.5) * 0.025 + (hash(vec2(sensorCell.x, 0.0), 1.0) - 0.5) * 0.02)
        * (1.0 - SensorGrade);
    float temporal = (hash(sensorCell, 2.0 + floor(NoiseTime * 25.0)) - 0.5) * 0.03 * (1.0 - 0.7 * SensorGrade);
    // Signal in [0, 2) as 16-bit fixed point: hot cells may exceed 1.0 before the vignette dims them.
    float level = floor(clamp(heat + fixedPattern + temporal, 0.0, 2.0) * (65535.0 / 2.0) + 0.5);
    float high = floor(level / 256.0);
    fragColor = vec4(high / 255.0, (level - high * 256.0) / 255.0, 0.0, 1.0);
}
