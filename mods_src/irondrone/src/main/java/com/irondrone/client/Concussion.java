package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import com.irondrone.IronDrone;
import com.irondrone.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

public final class Concussion {
    private static final float EASE = 0.012F;
    private static final int LONGEST_STUN = 220;
    private static float suppressed;
    private static float jolt;
    private static float flash;
    private static float stun;
    private static float rumble;
    private static int stunLeft;
    private static int stunTicks;
    private static Concussion.Ringing ringing;

    private Concussion() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, IronDrone.id("concussion"), Concussion::render));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener(Concussion::shake);
    }

    public static boolean throughCamera() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isSpectator() && mc.getCameraEntity() != null && mc.getCameraEntity() != mc.player;
    }

    static void hit(float by, float stunned) {
        if (!throughCamera()) {
            suppressed = Math.min(1.0F, Math.max(suppressed, by) + 0.25F * by * suppressed);
            jolt = Math.max(jolt, by);
            if (stunned > stunLevel()) {
                stun = stunned;
                stunTicks = stunLeft = Math.round(220.0F * (0.3F + 0.7F * stunned));
                flash = Math.max(flash, 0.4F + 0.6F * stunned);
                SoundManager sounds = Minecraft.getInstance().getSoundManager();
                if (ringing == null || ringing.isStopped() || !sounds.isActive(ringing)) {
                    ringing = new Concussion.Ringing();
                    sounds.play(ringing);
                }
            }
        }
    }

    static void rumble(float by) {
        if (!throughCamera()) {
            float scale = ((Double)Minecraft.getInstance().options.screenEffectScale().get()).floatValue();
            rumble = Math.min(1.8F, Math.max(rumble, by * scale) + 0.2F * by * scale);
        }
    }

    public static float stunLevel() {
        return stunLeft <= 0 ? 0.0F : stun * Math.min(1.0F, 1.5F * stunLeft / stunTicks);
    }

    public static float deafness() {
        int since = stunTicks - stunLeft;
        return Math.min(1.0F, stunLevel() * 1.2F) * Mth.clamp((since - 5) / 10.0F, 0.0F, 1.0F);
    }

    private static void tick() {
        if (Minecraft.getInstance().level == null) {
            rumble = 0.0F;
            stun = 0.0F;
            flash = 0.0F;
            jolt = 0.0F;
            suppressed = 0.0F;
            stunLeft = 0;
        } else {
            suppressed = Math.max(0.0F, suppressed * 0.988F - 0.0015F);
            jolt *= 0.72F;
            rumble = rumble < 0.01F ? 0.0F : rumble * 0.86F;
            flash *= 0.82F;
            if (stunLeft > 0) {
                stunLeft--;
            }
        }
    }

    private static void shake(ComputeCameraAngles event) {
        float stunned = stunLevel();
        if (!(jolt < 0.01F) || !(suppressed < 0.02F) || !(stunned < 0.01F) || !(rumble < 0.01F)) {
            double t = (Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime()) + event.getPartialTick();
            float tremble = 3.2F * jolt * jolt + 0.5F * suppressed * suppressed;
            if (rumble > 0.01F) {
                float roll = 0.9F * rumble;
                event.setPitch(event.getPitch() + roll * (float)(Math.sin(t * 1.9 + 0.4) * 0.7 + Math.sin(t * 3.3) * 0.3));
                event.setYaw(event.getYaw() + roll * 0.6F * (float)(Math.sin(t * 2.3 + 1.7) * 0.6 + Math.sin(t * 4.1) * 0.4));
                event.setRoll(event.getRoll() + roll * 0.8F * (float)Math.sin(t * 2.1 + 2.9));
            }

            float yaw = tremble * (float)(Math.sin(t * 2.7) * 0.6 + Math.sin(t * 4.9 + 1.3) * 0.4);
            float pitch = tremble * (float)(Math.sin(t * 3.4 + 0.7) * 0.6 + Math.sin(t * 5.6 + 2.1) * 0.4);
            float roll = tremble * 1.4F * (float)Math.sin(t * 3.9 + 2.6) + stunned * 4.0F * (float)Math.sin(t * 0.09);
            event.setYaw(event.getYaw() + yaw);
            event.setPitch(event.getPitch() + pitch + stunned * 1.5F * (float)Math.sin(t * 0.13 + 1.0));
            event.setRoll(event.getRoll() + roll);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        float stunned = stunLevel();
        float dark = Math.min(0.85F, 0.6F * suppressed + 0.35F * stunned);
        int w = g.guiWidth();
        int h = g.guiHeight();
        if (dark > 0.01F) {
            int steps = 24;
            int reach = Math.min(w, h) / 2;

            for (int i = 0; i < steps; i++) {
                float a = dark * (float)Math.pow(1.0F - (float)i / steps, 2.2);
                int in = i * reach / steps;
                int out = (i + 1) * reach / steps;
                int colour = Math.min(255, Math.round(a * 255.0F)) << 24 | 657414;
                g.fill(in, in, w - in, out, colour);
                g.fill(in, h - out, w - in, h - in, colour);
                g.fill(in, out, out, h - out, colour);
                g.fill(w - out, out, w - in, h - out, colour);
            }
        }

        if (stunned > 0.01F) {
            g.fill(0, 0, w, h, Math.round(0.22F * stunned * 255.0F) << 24 | 9077880);
        }

        if (flash > 0.01F) {
            g.fill(0, 0, w, h, Math.min(255, Math.round(0.85F * flash * 255.0F)) << 24 | 16775404);
        }
    }

    private static final class Ringing extends AbstractTickableSoundInstance {
        Ringing() {
            super((SoundEvent)ModSounds.CONCUSSION_RINGING.get(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.looping = true;
            this.x = this.y = this.z = 0.0;
            this.volume = Math.max(0.001F, 0.8F * Concussion.stunLevel());
        }

        public void tick() {
            float level = Concussion.stunLevel();
            if (level < 0.02F) {
                this.stop();
            } else {
                this.volume = 0.8F * Mth.clamp(level, 0.0F, 1.0F);
            }
        }
    }
}
