#version 150

uniform sampler2D DepthSampler;
// Copy of the already rendered frame.  Needed so light is multiplied by the
// surface colour (true diffuse) instead of being pasted on top as a glow.
uniform sampler2D SceneSampler;
uniform sampler2D WorldShadowSampler;
// FP.733: depth before the particles were drawn. Nearer than it = smoke, fire, rain: a sprite, not a surface.
uniform sampler2D SurfaceSampler;
uniform float WorldLightStrength;
// x: world-space source, y: finite emitter radius, z: radial shadow atlas slot.
uniform vec3 LightWorld0;
uniform vec3 LightWorld1;
uniform vec3 LightWorld2;
uniform vec3 LightWorld3;
uniform vec3 LightWorld4;
uniform vec3 LightWorld5;
uniform vec3 LightWorld6;
uniform vec3 LightWorld7;
uniform mat4 ProjectionMat;
uniform mat4 ViewMat;
uniform mat4 InvProjectionMat;
uniform mat4 InvViewMat;
uniform vec2 TexelSize;
uniform vec3 CameraPos;
uniform float AmbientStrength;
uniform float BloomStrength;
uniform float SceneContribution;
uniform float NightBoost;
uniform float NightAmount;
uniform float AmbientFloor;
uniform int LightCount;
uniform vec3 LightPos0;
uniform vec3 LightColor0;
uniform float LightRadius0;
uniform float LightIntensity0;
uniform float LightShadow0;
uniform vec3 LightPos1;
uniform vec3 LightColor1;
uniform float LightRadius1;
uniform float LightIntensity1;
uniform float LightShadow1;
uniform vec3 LightPos2;
uniform vec3 LightColor2;
uniform float LightRadius2;
uniform float LightIntensity2;
uniform float LightShadow2;
uniform vec3 LightPos3;
uniform vec3 LightColor3;
uniform float LightRadius3;
uniform float LightIntensity3;
uniform float LightShadow3;
uniform vec3 LightPos4;
uniform vec3 LightColor4;
uniform float LightRadius4;
uniform float LightIntensity4;
uniform float LightShadow4;
uniform vec3 LightPos5;
uniform vec3 LightColor5;
uniform float LightRadius5;
uniform float LightIntensity5;
uniform float LightShadow5;
uniform vec3 LightPos6;
uniform vec3 LightColor6;
uniform float LightRadius6;
uniform float LightIntensity6;
uniform float LightShadow6;
uniform vec3 LightPos7;
uniform vec3 LightColor7;
uniform float LightRadius7;
uniform float LightIntensity7;
uniform float LightShadow7;

in vec2 texCoord;
out vec4 fragColor;

const int VISIBILITY_STEPS = 18;
const int AO_SAMPLES = 8;
// Part of the light a puff of smoke scatters to the eye, the same from every side.
const float LAYER_SCATTER = 0.30;
bool layerPixel = false;

float readDepth(vec2 uv) {
    return texture(DepthSampler, clamp(uv, 0.0, 1.0)).r;
}

/** View-space distance (blocks) from a [0,1] depth-buffer value. */
float linearDepth(float depth) {
    float ndcZ = depth * 2.0 - 1.0;
    return -ProjectionMat[3][2] / (-ndcZ - ProjectionMat[2][2]);
}

float luminance(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

/** Per-pixel noise used to jitter shadow/AO rays so steps turn into soft penumbra instead of bands. */
float interleavedNoise(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))));
}

vec3 worldFromDepth(vec2 uv, float depth) {
    vec4 ndc = vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 viewPosition = InvProjectionMat * ndc;
    viewPosition /= viewPosition.w;
    return (InvViewMat * viewPosition).xyz;
}

/**
 * Screen-space shadow ray with a soft penumbra.  Marches from the shaded
 * surface toward the light and removes a fraction of visibility for every
 * occluded sample, which reads as long directional shadows cast by terrain and
 * entities rather than a flat contact disc.
 */
float visibilityToLight(vec3 worldPosition, vec3 normal, vec3 lightPosition, float radius, float jitter) {
    vec3 delta = lightPosition - worldPosition;
    float distanceToLight = length(delta);
    if (distanceToLight < 1.0E-3) {
        return 1.0;
    }
    vec3 direction = delta / distanceToLight;
    // Stop short of the emitter so the missile/flame itself never shadows the pad.
    float marchLength = max(0.0, min(distanceToLight - 1.2, radius));
    if (marchLength <= 0.05) {
        return 1.0;
    }
    // Normal offset keeps a surface from shadowing itself.
    vec3 origin = worldPosition + normal * 0.06;
    float visibility = 1.0;
    // Screen confidence for the shaded pixel itself: smoothly fades out screen-space shadows
    // near the viewport edges so tilting/pitching the camera never causes a hard cut.
    vec2 originEdgeDist = min(texCoord, 1.0 - texCoord);
    float screenConfidence = smoothstep(0.0, 0.12, originEdgeDist.x) * smoothstep(0.0, 0.12, originEdgeDist.y);
    if (screenConfidence <= 1.0E-4) {
        return 1.0;
    }

    for (int i = 0; i < VISIBILITY_STEPS; i++) {
        float f = (float(i) + jitter) / float(VISIBILITY_STEPS);
        // Quadratic spacing: dense near the receiver (contact shadow), sparse
        // towards the light (long cast shadow).
        float t = f * f * marchLength + 0.08;
        vec3 samplePosition = origin + direction * t;
        vec4 viewPosition = ViewMat * vec4(samplePosition, 1.0);
        // Fade occlusion to zero as a ray approaches the near plane.  A hard
        // accept/reject here creates a horizontal band while pitching up.
        float nearConfidence = smoothstep(0.05, 0.80, -viewPosition.z);
        if (nearConfidence <= 1.0E-4) continue;
        vec4 clipPosition = ProjectionMat * viewPosition;
        if (clipPosition.w <= 0.0) continue;
        vec3 ndc = clipPosition.xyz / clipPosition.w;
        vec2 sampleUv = ndc.xy * 0.5 + 0.5;
        if (sampleUv.x <= 0.0 || sampleUv.x >= 1.0 || sampleUv.y <= 0.0 || sampleUv.y >= 1.0) continue;

        // Edge weight: smoothly fades shadow occlusion to 0 as the sample ray approaches the screen edge.
        // This eliminates the knife-edge artifact when rays cross the screen boundary!
        vec2 sampleEdgeDist = min(sampleUv, 1.0 - sampleUv);
        float edgeWeight = smoothstep(0.0, 0.12, sampleEdgeDist.x) * smoothstep(0.0, 0.12, sampleEdgeDist.y);
        if (edgeWeight <= 1.0E-4) continue;

        float sceneDepth = readDepth(sampleUv);
        if (sceneDepth >= 0.99999) continue;
        float sampleDistance = -viewPosition.z;
        float sceneDistance = linearDepth(sceneDepth);
        float gap = sampleDistance - sceneDistance;

        // Thickness test with soft falloff: only geometry just in front of the ray occludes.
        float thickness = max(32.0, 8.0 + t * 0.5);
        float minGap = 0.05 + sampleDistance * 0.003;
        if (gap > minGap && gap < thickness) {
            float thickFade = 1.0 - smoothstep(thickness * 0.50, thickness, gap);
            float stepOcc = (0.30 + 0.70 * (1.0 - f * 0.3)) * edgeWeight * thickFade * screenConfidence * nearConfidence;
            visibility -= stepOcc;
            if (visibility <= 0.0) {
                visibility = 0.0;
                break;
            }
        }
    }
    return clamp(visibility, 0.0, 1.0);
}

/**
 * Physical window: the light reaches its full footprint with a long inverse
 * square tail instead of dying abruptly at the radius, so distant walls still
 * catch the gradient the way they do in the reference lighting.
 */
float attenuation(float distanceToLight, float radius) {
    float x = clamp(distanceToLight / radius, 0.0, 1.0);
    float window = 1.0 - x * x;
    window *= window;
    float inverseSquare = 1.0 / (1.0 + 9.0 * x * x);
    return window * inverseSquare * 4.0;
}

float worldShadowSample(ivec2 cell, int slot, float receiverDistance) {
    int x = (cell.x % 32 + 32) % 32;
    int y = clamp(cell.y, 0, 15) + slot * 16;
    float blockerDistance = texelFetch(WorldShadowSampler, ivec2(x, y), 0).r;
    return 1.0 - smoothstep(blockerDistance + 0.8, blockerDistance + 3.3, receiverDistance);
}

float worldVisibility(vec3 receiver, vec3 emitter, float slotValue) {
    if (slotValue < -0.5) return 1.0;
    vec3 delta = receiver - emitter;
    float distance = length(delta);
    if (distance < 1.0E-4) return 1.0;
    vec3 direction = delta / distance;
    vec2 uv = vec2(atan(direction.z, direction.x) / 6.2831853 + 0.5,
                   asin(clamp(direction.y, -1.0, 1.0)) / 3.14159265 + 0.5);
    vec2 coordinate = uv * vec2(32.0, 16.0) - 0.5;
    ivec2 cell = ivec2(floor(coordinate));
    vec2 f = fract(coordinate);
    int slot = int(slotValue + 0.5);
    // Blend visibility, not depths, to keep thin walls from leaking at angular cell edges.
    return mix(mix(worldShadowSample(cell, slot, distance), worldShadowSample(cell + ivec2(1, 0), slot, distance), f.x),
               mix(worldShadowSample(cell + ivec2(0, 1), slot, distance), worldShadowSample(cell + ivec2(1, 1), slot, distance), f.x), f.y);
}

/**
 * Accumulates one light: shadowed radiance (what actually reaches the
 * surface), unshadowed radiance (what would have, used to darken blocked
 * zones) and footprint influence (where this light owns the local exposure).
 */
void accumulate(
    vec3 worldPosition, vec3 normal, float jitter,
    vec3 lightPosition, vec3 lightColor, float radius, float intensity, float shadowStrength, vec3 worldSource,
    inout vec3 radiance, inout vec3 stableRadiance, inout vec3 unshadowed, inout float stableEnergy, inout float influence
) {
    vec3 toLight = lightPosition - worldPosition;
    float distanceToLight = length(toLight);
    if (distanceToLight >= radius || distanceToLight < 1.0E-3 || intensity <= 0.0) return;
    if (worldSource.x > 0.5 && WorldLightStrength <= 0.0) return;
    float x = distanceToLight / radius;
    // Pure Lambert N.L: back-facing surfaces receive nothing and are never crushed by lights behind them.
    float ndotl = dot(normal, toLight / distanceToLight);
    float angularRadius = worldSource.x > 0.5 ? min(0.65, worldSource.y / distanceToLight) : 0.0;
    // A finite fireball illuminates grazing ground; a point at ground level cannot.
    // A sprite is a flat card turned to the camera: its normal says nothing about the smoke it stands for.
    float lambert = layerPixel ? LAYER_SCATTER : max(0.0, (ndotl + angularRadius) / (1.0 + angularRadius));
    if (lambert <= 0.0) return;

    // Edge fade: completely eliminates any sharp boundary seam at the outer perimeter of the light radius
    float edgeFade = 1.0 - smoothstep(0.82, 1.0, x);
    influence += (1.0 - x * x) * (1.0 - x * x) * clamp(intensity * 0.25, 0.0, 1.0) * edgeFade;
    // radiance.  This makes the footprint readable on the ground while walls
    // still follow their own N.L and the radius remains spatially local.
    float groundResponse = layerPixel ? 0.0 : max(0.0, normal.y) * max(0.0, toLight.y / distanceToLight);
    float diffuse = lambert * (1.0 + 0.28 * groundResponse);
    vec3 direct = lightColor * attenuation(distanceToLight, radius) * intensity * diffuse * edgeFade;
    if (worldSource.x > 0.5) {
        direct *= max(0.0, WorldLightStrength);
        float visibility = shadowStrength > 0.01 ? worldVisibility(worldPosition, lightPosition, worldSource.z) : 1.0;
        vec3 received = direct * mix(1.0, visibility, clamp(shadowStrength, 0.0, 1.0));
        unshadowed += direct;
        stableEnergy += luminance(direct);
        radiance += received;
        stableRadiance += received;
        return;
    }
    unshadowed += direct;
    // Skip the ray march where the light is negligible anyway.
    if (layerPixel || shadowStrength <= 0.01 || luminance(direct) < 0.02) {
        radiance += direct;
        return;
    }
    float visibility = visibilityToLight(worldPosition, normal, lightPosition, radius, jitter);
    float shadowFactor = mix(1.0, visibility * visibility, clamp(shadowStrength * 1.15, 0.0, 1.0));
    radiance += direct * shadowFactor;
}

/**
 * Light ambient occlusion from the depth buffer.  Darkens creases and the base
 * of walls, which is what stops the lighting from looking like a flat glow
 * decal pasted over the scene.
 */
float ambientOcclusion(vec2 uv, vec3 worldPosition, vec3 normal, float viewDistance, float jitter) {
    // Radius is constant in world space (~0.9 block), so corners darken the
    // same way near and far instead of a fixed pixel-size halo.
    float pixelRadius = clamp(0.9 * ProjectionMat[1][1] / max(viewDistance, 0.1) * 0.5 / TexelSize.y, 3.0, 48.0);
    float occlusion = 0.0;
    float angle = jitter * 6.2831853;
    for (int i = 0; i < AO_SAMPLES; i++) {
        float a = angle + float(i) * (6.2831853 / float(AO_SAMPLES));
        float r = pixelRadius * (0.35 + 0.65 * fract(jitter + float(i) * 0.618034));
        vec2 sampleUv = uv + vec2(cos(a), sin(a)) * r * TexelSize;
        if (sampleUv.x < 0.0 || sampleUv.x > 1.0 || sampleUv.y < 0.0 || sampleUv.y > 1.0) continue;
        float sampleDepth = readDepth(sampleUv);
        if (sampleDepth >= 0.99999) continue;
        vec3 delta = worldFromDepth(sampleUv, sampleDepth) - worldPosition;
        float distance = length(delta);
        if (distance < 1.0E-4) continue;
        float facing = max(0.0, dot(normal, delta / distance) - 0.08);
        occlusion += facing * (1.0 - smoothstep(0.4, 1.8, distance));
    }
    return clamp(1.0 - occlusion * (1.5 / float(AO_SAMPLES)), 0.30, 1.0);
}

void main() {
    float depth = readDepth(texCoord);
    // Sky and empty pixels are never relit: the vanilla sky must survive intact.
    if (depth >= 0.99999) discard;
    // Exact copy of the same buffer: equal everywhere but where a sprite was drawn over the surface.
    layerPixel = depth < texture(SurfaceSampler, texCoord).r - 1.0E-7;
    vec3 worldPosition = worldFromDepth(texCoord, depth);
    vec3 dX = dFdx(worldPosition);
    vec3 dY = dFdy(worldPosition);
    vec3 crossN = cross(dX, dY);
    float normLenSq = dot(crossN, crossN);
    vec3 toCam = CameraPos - worldPosition;
    vec3 normal;
    // The old depth-derivative threshold switched whole rows of sloped ground
    // to a camera-facing normal as pitch changed.  Use the reconstructed
    // surface normal unless it is actually degenerate or non-finite.
    if (!(normLenSq > 1.0E-16) || isinf(normLenSq)) {
        float toCamLen = length(toCam);
        normal = toCamLen > 1.0E-4 ? toCam / toCamLen : vec3(0.0, 1.0, 0.0);
    } else {
        normal = crossN / sqrt(normLenSq);
        if (dot(normal, toCam) < 0.0) normal = -normal;
    }

    float viewDistance = linearDepth(depth);
    float jitter = interleavedNoise(gl_FragCoord.xy);
    vec3 radiance = vec3(0.0);
    vec3 stableRadiance = vec3(0.0);
    vec3 unshadowed = vec3(0.0);
    float stableEnergy = 0.0;
    float influence = 0.0;

    // Keep the contributions expanded instead of a loop so the fixed uniform
    // slots stay exactly as declared in the program JSON.
    if (LightCount > 0) accumulate(worldPosition, normal, jitter, LightPos0, LightColor0, LightRadius0, LightIntensity0, LightShadow0, LightWorld0, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 1) accumulate(worldPosition, normal, jitter, LightPos1, LightColor1, LightRadius1, LightIntensity1, LightShadow1, LightWorld1, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 2) accumulate(worldPosition, normal, jitter, LightPos2, LightColor2, LightRadius2, LightIntensity2, LightShadow2, LightWorld2, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 3) accumulate(worldPosition, normal, jitter, LightPos3, LightColor3, LightRadius3, LightIntensity3, LightShadow3, LightWorld3, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 4) accumulate(worldPosition, normal, jitter, LightPos4, LightColor4, LightRadius4, LightIntensity4, LightShadow4, LightWorld4, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 5) accumulate(worldPosition, normal, jitter, LightPos5, LightColor5, LightRadius5, LightIntensity5, LightShadow5, LightWorld5, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 6) accumulate(worldPosition, normal, jitter, LightPos6, LightColor6, LightRadius6, LightIntensity6, LightShadow6, LightWorld6, radiance, stableRadiance, unshadowed, stableEnergy, influence);
    if (LightCount > 7) accumulate(worldPosition, normal, jitter, LightPos7, LightColor7, LightRadius7, LightIntensity7, LightShadow7, LightWorld7, radiance, stableRadiance, unshadowed, stableEnergy, influence);

    influence = clamp(influence, 0.0, 1.0);
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    // Unlit pixels contribute nothing to the current frame.
    if (influence <= 1.0E-3 && luminance(unshadowed) <= 1.0E-4) {
        fragColor = vec4(0.0);
        return;
    }
    float night = clamp(NightAmount, 0.0, 1.0);
    if (layerPixel) {
        // Smoke takes the colour of the blast softly and stays smoke: no exposure drop, no occlusion, no white-out. What already
        // glows (fire) is left almost as the pack drew it.
        vec3 glow = vec3(1.0) - exp(-radiance * 0.11 * max(SceneContribution, 0.0) * mix(1.0, NightBoost, 0.6) * 1.6);
        float own = max(max(scene.r, scene.g), scene.b);
        vec3 soft = glow * (scene * mix(0.5, 1.2, night) + 0.035) * (1.0 - smoothstep(0.35, 0.85, own));
        if (any(isnan(soft)) || any(isinf(soft))) soft = vec3(0.0);
        fragColor = vec4(clamp(soft, 0.0, 1.0), 0.0);
        return;
    }
    // A fully blocked world source still owns its shadow. Using received energy
    // here fell back to screen-space AO/depth gates precisely inside dark shadows.
    float stableWeight = clamp(stableEnergy / max(1.0E-5, luminance(unshadowed)), 0.0, 1.0);
    float ao = stableWeight > 0.999 ? 1.0 : mix(ambientOcclusion(texCoord, worldPosition, normal, viewDistance, jitter), 1.0, stableWeight);

    // --- Multiplicative term: ambient * AO * shadow on the vanilla frame. ---
    // Inside a light's footprint the local exposure is owned by that light, so
    // the vanilla night ambient drops to AmbientFloor and blocked zones (energy
    // that was stopped by an occluder) sink further.  Outside the footprint the
    // frame is untouched, so a launch never dims the whole world at once.
    // Only blocked zones (energy stopped by an occluder) sink into deep shadow.
    // Unshadowed open terrain is never dimmed artificially, preventing an abrupt
    // perimeter boundary between lit and vanilla ground.
    float blocked = max(0.0, luminance(unshadowed) - luminance(radiance));
    float exposure = 0.11 * max(SceneContribution, 0.0) * mix(1.0, NightBoost, 0.6);
    float shadowAmount = clamp(blocked * exposure * 1.6, 0.0, 0.94);
    // Clouds, sky and distant atmosphere must never be shadowed by ground explosions
    if (stableWeight < 0.001 && (depth >= 0.998 || viewDistance >= 160.0 || worldPosition.y > 35.0)) {
        shadowAmount = 0.0;
    }

    // Physical shadow contrast: shadow of a light source must never crush night ambient into pitch black voids.
    // Preserves textures and detail while providing dramatic, readable shadows.
    float shadowDim = 0.22 * shadowAmount;
    float shadowEffect = 1.0 - shadowDim;
    float relight = shadowEffect * mix(1.0, ao, 0.30);
    float baseFactor = mix(1.0, relight, night * influence);
    vec3 base = scene * baseFactor;

    // --- Diffuse term: albedo * irradiance. ---
    // The vanilla night frame is already darkened by the lightmap; undo part
    // of that to estimate the surface colour the light should reveal.
    vec3 albedo = clamp(scene * mix(1.4, 4.0, night), 0.0, 1.0);
    albedo = max(albedo, vec3(0.05));
    vec3 irradiance = (stableRadiance + max(vec3(0.0), radiance - stableRadiance) * mix(1.0, ao, 0.7)) * exposure;
    // Floors facing the sky catch a little extra bounce, like the lit road in the reference.
    irradiance *= 1.0 + max(0.0, normal.y) * 0.18;
    // Per-channel exponential exposure: the long orange tail stays orange, the
    // core saturates all channels to white-hot.
    vec3 lit = albedo * (vec3(1.0) - exp(-irradiance * 1.6));
    // Screen-style combine: additive at night, cannot clip a bright day frame.
    vec3 color = base + lit * (vec3(1.0) - base);

    // --- Bloom spill: over-exposed energy washes out surface detail near the core. ---
    vec3 over = max(vec3(0.0), irradiance - vec3(1.25));
    color += (vec3(1.0) - exp(-over * 0.35)) * 0.55 * BloomStrength;
    // Faint cool sky fill so fully shadowed zones are dark, not a black hole.
    color += vec3(0.010, 0.012, 0.020) * AmbientStrength * night * influence * ao;
    
    // Safety guard against NaN/Inf from extreme overexposure
    if (isnan(color.r) || isnan(color.g) || isnan(color.b) || isinf(color.r) || isinf(color.g) || isinf(color.b) || dot(color, color) < 1.0E-6) {
        fragColor = vec4(0.0);
        return;
    }
    // ONE / ONE_MINUS_SRC_ALPHA: light + liveFramebuffer * baseFactor.
    // SceneSampler estimates albedo only; no old camera image can be pasted onto the screen.
    fragColor = vec4(clamp(color - base, 0.0, 1.0), clamp(1.0 - baseFactor, 0.0, 1.0));
}
