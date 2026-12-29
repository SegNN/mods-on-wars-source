package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.NeoForge;

public final class Wind {
    private static final double PUSH = 0.003;
    private static double angle = Math.random() * Math.PI * 2.0;
    private static double strength = 0.7;
    public static double x;
    public static double z;

    private Wind() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void tick() {
        angle = angle + (Math.random() - 0.5) * 0.006;
        strength = Mth.clamp(strength + (Math.random() - 0.5) * 0.01, 0.35, 1.0);
        x = Math.cos(angle) * strength * 0.003;
        z = Math.sin(angle) * strength * 0.003;
    }
}
