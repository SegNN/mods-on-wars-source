#version 150

// A digital video link going bad the way an H.264 decoder shows it. No analog snow, and no hard blocks either: the
// codec's deblocking filter smooths block edges away. Short of bitrate, the link drops resolution and the encoder
// throws fine detail out, so the picture turns soft and mushy and colour bleeds. A lost keyframe freezes the
// picture, then the frames predicted from it drag the stale picture along the new motion while their residuals
// slowly paint the new scene in, until the next keyframe snaps it clean. At the cliff there is no picture at all.

uniform sampler2D DiffuseSampler;
uniform sampler2D PreviousSampler;
uniform vec2 OutSize;
uniform float NoiseTime;
uniform float SignalQuality;
uniform float PreviousValid;
uniform vec3 DigitalState;
// Camera motion since the reference frame: shift in pixels, scale about the centre, vector error in pixels.
uniform vec4 Motion;

in vec2 texCoord;
out vec4 fragColor;

const float MACROBLOCK = 16.0;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec3 toYcc(vec3 c) {
    float y = dot(c, vec3(0.299, 0.587, 0.114));
    return vec3(y, (c.b - y) * 0.564, (c.r - y) * 0.713);
}

vec3 toRgb(vec3 v) {
    return vec3(v.x + 1.403 * v.z, v.x - 0.344 * v.y - 0.714 * v.z, v.x + 1.773 * v.y);
}

vec3 live(vec2 px, vec2 size) {
    return texture(DiffuseSampler, clamp(px / size, 0.5 / size, vec2(1.0) - 0.5 / size)).rgb;
}

vec3 previous(vec2 px, vec2 size) {
    return texture(PreviousSampler, clamp(px / size, 0.5 / size, vec2(1.0) - 0.5 / size)).rgb;
}

// The picture at a lower resolution: a soft twelve-tap disc of the given radius in pixels.
vec3 soft(vec2 px, vec2 size, float radius) {
    const vec2 taps[12] = vec2[](
        vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
        vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893),
        vec2(0.507, 0.064), vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598));
    vec3 sum = live(px, size);
    for (int i = 0; i < 12; i++) sum += live(px + taps[i] * radius, size);
    return sum / 13.0;
}

void main() {
    vec2 size = max(OutSize, vec2(1.0));
    vec2 px = texCoord * size;
    float loss = 1.0 - clamp(SignalQuality, 0.0, 1.0);
    float history = step(0.5, PreviousValid);

    // Bitrate and resolution fall with the link: detail goes first, then edges, and colour, coded at a quarter of
    // the resolution, bleeds further than brightness.
    float starve = smoothstep(0.2, 0.9, loss);
    vec3 color = live(px, size);
    if (starve > 0.01) {
        vec3 luma = soft(px, size, 0.6 + starve * 3.4);
        vec3 chroma = soft(px, size, 1.5 + starve * 7.0);
        vec3 ycc = vec3(toYcc(luma).x, toYcc(chroma).yz);
        // Flat areas are cheap to code and survive; busy texture is smeared into a few tones.
        ycc.x = mix(ycc.x, floor(ycc.x * 40.0 + 0.5) / 40.0, starve * 0.35);
        color = mix(color, toRgb(ycc), smoothstep(0.0, 0.5, starve));
    }

    if (history > 0.5 && DigitalState.x > 0.5) {
        // The decoder stalled: it keeps showing the last frame it finished.
        color = previous(px, size);
    } else if (history > 0.5 && DigitalState.y > 0.5) {
        // The keyframe was lost, so every frame is predicted from the stale picture. Each 16-pixel block carries
        // one motion vector, the camera's motion at the block centre and a little wrong, so the old picture is
        // dragged and stretched block by block.
        vec2 block = floor(px / MACROBLOCK);
        vec2 centre = (block + 0.5) * MACROBLOCK;
        vec2 middle = size * 0.5;
        vec2 from = middle + (centre + Motion.xy - middle) / max(0.5, Motion.z);
        vec2 error = (vec2(hash12(block + floor(NoiseTime * 3.0)), hash12(block.yx + 17.0 + floor(NoiseTime * 3.0))) - 0.5)
            * Motion.w;
        vec3 predicted = previous(px + from - centre + error, size);
        // The residuals were coded against the right picture; on the wrong one they only pull it slowly toward
        // the new scene, a little more each frame.
        color = mix(predicted, color, DigitalState.z);
    }

    // At the cliff the decoder has nothing left to show.
    float reconnect = 0.0;
    if (loss >= 0.94) reconnect = step(0.985, hash12(vec2(floor(NoiseTime * 6.0), 93.0)));
    float black = max(step(0.995, loss), reconnect);
    color *= 1.0 - black;
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
