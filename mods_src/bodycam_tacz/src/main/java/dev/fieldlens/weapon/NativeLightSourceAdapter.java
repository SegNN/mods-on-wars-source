package dev.fieldlens.weapon;

public final class NativeLightSourceAdapter {
    private static final String MODULE = "#ifndef BODYCAM_WEAPON_LIGHT\n#define BODYCAM_WEAPON_LIGHT\nuniform vec3 bcWeaponLightPosition;\nuniform vec3 bcWeaponLightForward;\nuniform vec3 bcWeaponLightData;\nuniform vec4 bcMuzzlePulse0;\nuniform vec4 bcMuzzlePulse1;\nuniform vec4 bcMuzzlePulse2;\nuniform vec4 bcMuzzlePulse3;\nfloat bcPulseEnergy(vec4 pulse, vec3 surface) {\n    if (pulse.w <= 0.0) return 0.0;\n    vec3 delta = surface - pulse.xyz;\n    float distanceSquared = dot(delta, delta);\n    float falloff = max(0.0, 1.0 - distanceSquared / 64.0);\n    return pulse.w * falloff * falloff * 5.0 / (1.0 + 0.8 * distanceSquared);\n}\nvec3 bcWeaponBeam(vec3 surface) {\n    if (bcWeaponLightData.x < 0.001) return vec3(0.0);\n    vec3 delta = surface - bcWeaponLightPosition;\n    float distanceSquared = dot(delta, delta);\n    if (distanceSquared > 676.0) return vec3(0.0);\n    float distanceToLight = sqrt(max(distanceSquared, 0.000001));\n    float alignment = dot(delta / distanceToLight, bcWeaponLightForward);\n    float spill = smoothstep(0.9063, 0.9781, alignment);\n    float hotspot = smoothstep(0.963, 0.997, alignment);\n    float range = pow(max(0.0, 1.0 - distanceToLight / 26.0), 1.2);\n    float energy = bcWeaponLightData.x * spill * (0.16 + 0.84 * hotspot)\n        * range * 11.0 / (1.0 + 0.035 * distanceSquared);\n    return vec3(1.0, 0.985, 0.94) * energy;\n}\nvec3 bcWeaponLight(vec3 surface) {\n    float flash = bcPulseEnergy(bcMuzzlePulse0, surface) + bcPulseEnergy(bcMuzzlePulse1, surface)\n        + bcPulseEnergy(bcMuzzlePulse2, surface) + bcPulseEnergy(bcMuzzlePulse3, surface);\n    return bcWeaponBeam(surface) + vec3(1.0, 0.64, 0.22) * flash;\n}\n#endif\n";

    private NativeLightSourceAdapter() {
    }

    public static String adaptSource(String source) {
        if (source.contains("void DoLighting(")) {
            return adapt("/lib/lighting/mainLighting.glsl", source);
        } else {
            return source.contains("#define INCLUDE_LIGHTING_DIFFUSE_LIGHTING") ? adapt("/include/lighting/diffuse_lighting.glsl", source) : source;
        }
    }

    public static String adapt(String path, String source) {
        if (source.contains("BODYCAM_WEAPON_LIGHT")) {
            return source;
        } else if (path.equals("/lib/lighting/mainLighting.glsl")) {
            String anchor = "vec3 minLighting = GetMinimumLighting(lightmapYM);";
            return count(source, anchor) == 1 && source.contains("GetHeldLighting(playerPosForHeldLighting, color.rgb, emission)")
                ? "#ifndef BODYCAM_WEAPON_LIGHT\n#define BODYCAM_WEAPON_LIGHT\nuniform vec3 bcWeaponLightPosition;\nuniform vec3 bcWeaponLightForward;\nuniform vec3 bcWeaponLightData;\nuniform vec4 bcMuzzlePulse0;\nuniform vec4 bcMuzzlePulse1;\nuniform vec4 bcMuzzlePulse2;\nuniform vec4 bcMuzzlePulse3;\nfloat bcPulseEnergy(vec4 pulse, vec3 surface) {\n    if (pulse.w <= 0.0) return 0.0;\n    vec3 delta = surface - pulse.xyz;\n    float distanceSquared = dot(delta, delta);\n    float falloff = max(0.0, 1.0 - distanceSquared / 64.0);\n    return pulse.w * falloff * falloff * 5.0 / (1.0 + 0.8 * distanceSquared);\n}\nvec3 bcWeaponBeam(vec3 surface) {\n    if (bcWeaponLightData.x < 0.001) return vec3(0.0);\n    vec3 delta = surface - bcWeaponLightPosition;\n    float distanceSquared = dot(delta, delta);\n    if (distanceSquared > 676.0) return vec3(0.0);\n    float distanceToLight = sqrt(max(distanceSquared, 0.000001));\n    float alignment = dot(delta / distanceToLight, bcWeaponLightForward);\n    float spill = smoothstep(0.9063, 0.9781, alignment);\n    float hotspot = smoothstep(0.963, 0.997, alignment);\n    float range = pow(max(0.0, 1.0 - distanceToLight / 26.0), 1.2);\n    float energy = bcWeaponLightData.x * spill * (0.16 + 0.84 * hotspot)\n        * range * 11.0 / (1.0 + 0.035 * distanceSquared);\n    return vec3(1.0, 0.985, 0.94) * energy;\n}\nvec3 bcWeaponLight(vec3 surface) {\n    float flash = bcPulseEnergy(bcMuzzlePulse0, surface) + bcPulseEnergy(bcMuzzlePulse1, surface)\n        + bcPulseEnergy(bcMuzzlePulse2, surface) + bcPulseEnergy(bcMuzzlePulse3, surface);\n    return bcWeaponBeam(surface) + vec3(1.0, 0.64, 0.22) * flash;\n}\n#endif\n"
                    + source.replace(anchor, "blockLighting = sqrt(pow2(blockLighting) + bcWeaponLight(playerPos));\n    " + anchor)
                : source;
        } else if (path.equals("/include/lighting/diffuse_lighting.glsl")) {
            String anchor = "lighting += get_handheld_lighting(scene_pos, ao);\n#endif";
            return count(source, anchor) == 1 && source.contains("INCLUDE_LIGHTING_DIFFUSE_LIGHTING")
                ? "#ifndef BODYCAM_WEAPON_LIGHT\n#define BODYCAM_WEAPON_LIGHT\nuniform vec3 bcWeaponLightPosition;\nuniform vec3 bcWeaponLightForward;\nuniform vec3 bcWeaponLightData;\nuniform vec4 bcMuzzlePulse0;\nuniform vec4 bcMuzzlePulse1;\nuniform vec4 bcMuzzlePulse2;\nuniform vec4 bcMuzzlePulse3;\nfloat bcPulseEnergy(vec4 pulse, vec3 surface) {\n    if (pulse.w <= 0.0) return 0.0;\n    vec3 delta = surface - pulse.xyz;\n    float distanceSquared = dot(delta, delta);\n    float falloff = max(0.0, 1.0 - distanceSquared / 64.0);\n    return pulse.w * falloff * falloff * 5.0 / (1.0 + 0.8 * distanceSquared);\n}\nvec3 bcWeaponBeam(vec3 surface) {\n    if (bcWeaponLightData.x < 0.001) return vec3(0.0);\n    vec3 delta = surface - bcWeaponLightPosition;\n    float distanceSquared = dot(delta, delta);\n    if (distanceSquared > 676.0) return vec3(0.0);\n    float distanceToLight = sqrt(max(distanceSquared, 0.000001));\n    float alignment = dot(delta / distanceToLight, bcWeaponLightForward);\n    float spill = smoothstep(0.9063, 0.9781, alignment);\n    float hotspot = smoothstep(0.963, 0.997, alignment);\n    float range = pow(max(0.0, 1.0 - distanceToLight / 26.0), 1.2);\n    float energy = bcWeaponLightData.x * spill * (0.16 + 0.84 * hotspot)\n        * range * 11.0 / (1.0 + 0.035 * distanceSquared);\n    return vec3(1.0, 0.985, 0.94) * energy;\n}\nvec3 bcWeaponLight(vec3 surface) {\n    float flash = bcPulseEnergy(bcMuzzlePulse0, surface) + bcPulseEnergy(bcMuzzlePulse1, surface)\n        + bcPulseEnergy(bcMuzzlePulse2, surface) + bcPulseEnergy(bcMuzzlePulse3, surface);\n    return bcWeaponBeam(surface) + vec3(1.0, 0.64, 0.22) * flash;\n}\n#endif\n"
                    + source.replace(anchor, anchor + "\n    lighting += bcWeaponLight(scene_pos);")
                : source;
        } else {
            return source;
        }
    }

    private static int count(String source, String token) {
        int count = 0;
        int at = 0;

        while ((at = source.indexOf(token, at)) >= 0) {
            count++;
            at += token.length();
        }

        return count;
    }
}
