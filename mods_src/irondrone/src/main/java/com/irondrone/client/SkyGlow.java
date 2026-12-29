package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public final class SkyGlow {
    private static final double REACH = 2000.0;
    private static final Vec3 HOT = Fires.blackbody(2600.0);
    private static final Vec3 FIRE = Fires.blackbody(1350.0);
    private static final List<SkyGlow.Flare> flares = new ArrayList<>();
    private static float burningSum;
    private static float last;
    private static float now;
    private static float hot;
    private static float lastHot;
    private static long ticks;

    private SkyGlow() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor event) -> {
            float k = strength((float)event.getPartialTick()) * 0.07F;
            if (k > 0.002F) {
                Vec3 c = colour((float)event.getPartialTick());
                event.setRed(Math.min(1.0F, event.getRed() + (float)c.x * k));
                event.setGreen(Math.min(1.0F, event.getGreen() + (float)c.y * k));
                event.setBlue(Math.min(1.0F, event.getBlue() + (float)c.z * k));
            }
        });
    }

    public static void flare(Vec3 at, float power, boolean ground) {
        if (flares.size() < 64) {
            float size = Mth.clamp(power / 6.0F, 0.03F, 1.6F);
            flares.add(new SkyGlow.Flare(at, 0.8F * (float)Math.pow(size, 0.85), size, ticks));
        }
    }

    public static void burn(Vec3 at, float size) {
        burningSum = burningSum + 0.1F * size * falloff(ClientSounds.listener().distanceTo(at));
    }

    private static void tick() {
        ticks++;
        last = now;
        lastHot = hot;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            flares.clear();
            burningSum = 0.0F;
            hot = 0.0F;
            now = 0.0F;
        } else {
            Vec3 eye = ClientSounds.listener();
            float sum = burningSum;
            float white = 0.0F;
            burningSum = 0.0F;
            Iterator<SkyGlow.Flare> it = flares.iterator();

            while (it.hasNext()) {
                SkyGlow.Flare f = it.next();
                long age = ticks - f.start();
                float k = curve(age, f.size());
                if (age > 4L && k < 0.006F) {
                    it.remove();
                } else {
                    float s = f.strength() * k * falloff(eye.distanceTo(f.at()));
                    sum += s;
                    white += s * heat(age);
                }
            }

            now = Math.min(0.75F, sum);
            hot = now > 0.0F ? Math.min(1.0F, white / now) : 0.0F;
        }
    }

    private static float fade(float size) {
        return 22.0F + 14.0F * size;
    }

    private static float curve(double age, float size) {
        if (age < 0.0) {
            return 0.0F;
        } else {
            float rise = (float)Mth.clamp((age + 0.4) / 1.6, 0.0, 1.0);
            rise = rise * rise * (3.0F - 2.0F * rise);
            return rise * (0.55F * (float)Math.exp(-age / 5.0) + 0.45F * (float)Math.exp(-age / fade(size)));
        }
    }

    private static float heat(double age) {
        return (float)Math.exp(-Math.max(0.0, age) / 4.0);
    }

    private static float falloff(double d) {
        float t = (float)Mth.clamp(1.0 - d / 2000.0, 0.0, 1.0);
        return t * t;
    }

    static float night(float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        float night = level == null ? 0.0F : Mth.clamp((1.0F - BlastFlash.unlit(level, partial)) / 0.8F, 0.0F, 1.0F);
        return night * night;
    }

    private static float strength(float partial) {
        float k = Mth.lerp(partial, last, now);
        return k <= 0.001F ? 0.0F : k * night(partial);
    }

    private static Vec3 colour(float partial) {
        return FIRE.lerp(HOT, Mth.lerp(partial, lastHot, hot));
    }

    public static Vec3 sky(Vec3 colour, float partial) {
        colour = BlastFlash.sky(AirIntercepts.sky(colour, partial), partial);
        float k = strength(partial) * 0.08F;
        return k <= 0.002F ? colour : add(colour, colour(partial), k);
    }

    public static Vec3 clouds(Vec3 colour, float partial) {
        colour = BlastFlash.sky(AirIntercepts.clouds(colour, partial), partial);
        float k = strength(partial) * 0.22F;
        return k <= 0.002F ? colour : add(colour, colour(partial), k);
    }

    private static Vec3 add(Vec3 colour, Vec3 glow, float k) {
        return new Vec3(Math.min(1.0, colour.x + glow.x * k), Math.min(1.0, colour.y + glow.y * k), Math.min(1.0, colour.z + glow.z * k));
    }

    private record Flare(Vec3 at, float strength, float size, long start) {
    }
}
