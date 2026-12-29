package com.irondrone.client;

import com.irondrone.entity.SirenEntity;
import com.irondrone.network.SirenAlertsPayload;
import com.irondrone.registry.ModSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SirenSound {
    private static final double RANGE = 640.0;
    private static final double SOUND_SPEED = 17.15;
    private static final int CYCLE = 170;
    private static final int CALL_VOICE = 54;
    private static final int WAIL = 603;
    private static final int WAIL_VOICE = 190;
    private static final int CLEAR_VOICE = 10;
    private static final int TONE = 600;
    private static final int SIGNAL_VOICE = 40;
    private static final int REPEATS = 2;
    private static final SirenSound.Tone RED_TONE = new SirenSound.Tone(() -> (SoundEvent)ModSounds.SIREN_WAIL.get(), 603, 190);
    private static final SirenSound.Tone RADIATION_TONE = new SirenSound.Tone(() -> (SoundEvent)ModSounds.SIREN_RADIATION.get(), 600, 40);
    private static final SirenSound.Tone ARTILLERY_TONE = new SirenSound.Tone(() -> (SoundEvent)ModSounds.SIREN_ARTILLERY.get(), 600, 40);
    private static final SirenSound.Tone STREET_TONE = new SirenSound.Tone(() -> (SoundEvent)ModSounds.SIREN_STREET.get(), 600, 40);
    private static final SirenSound.Tone CHEMICAL_TONE = new SirenSound.Tone(() -> (SoundEvent)ModSounds.SIREN_CHEMICAL.get(), 600, 40);
    private static final Map<UUID, SirenSound.State> sirens = new HashMap<>();
    private static ClientLevel level;
    private static long clock;
    private static float blend = 1.0F;

    private static SirenSound.Tone tone(SirenEntity.Alert a) {
        return switch (a) {
            case RED_MISSILE, RED_BALLISTIC, NUCLEAR -> RED_TONE;
            case RADIATION -> RADIATION_TONE;
            case ARTILLERY -> ARTILLERY_TONE;
            case STREET_FIGHTS -> STREET_TONE;
            case CHEMICAL -> CHEMICAL_TONE;
            default -> null;
        };
    }

    private SirenSound() {
    }

    public static void heard(List<SirenAlertsPayload.Entry> list) {
        if (Minecraft.getInstance().level != null) {
            SirenEntity.Alert[] alerts = SirenEntity.Alert.values();
            Vec3 ear = ear();
            Set<UUID> named = new HashSet<>();

            for (SirenAlertsPayload.Entry e : list) {
                named.add(e.id());
                SirenSound.State s = sirens.computeIfAbsent(e.id(), k -> new SirenSound.State());
                s.x = e.x();
                s.y = e.y() + 0.75;
                s.z = e.z();
                s.lang = e.voice();
                tell(s, alerts[Math.floorMod(e.alert(), alerts.length)], ear);
            }

            for (Entry<UUID, SirenSound.State> e : sirens.entrySet()) {
                if (!named.contains(e.getKey())) {
                    tell(e.getValue(), SirenEntity.Alert.NONE, ear);
                }
            }
        }
    }

    private static void tell(SirenSound.State s, SirenEntity.Alert a, Vec3 ear) {
        if (a != s.told) {
            s.told = a;
            s.reaches = clock + Math.round(Math.sqrt(ear.distanceToSqr(s.x, s.y, s.z)) / 17.15);
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            for (SirenSound.State s : sirens.values()) {
                s.gone = true;
            }

            sirens.clear();
            level = mc.level;
        }

        if (level != null && !sirens.isEmpty()) {
            clock++;
            Vec3 ear = ear();
            double loudest = 0.0;
            double power = 0.0;

            for (SirenSound.State s : sirens.values()) {
                double f = Mth.clamp(1.0 - Math.sqrt(ear.distanceToSqr(s.x, s.y, s.z)) / 640.0, 0.0, 1.0);
                s.carry = (float)(0.15 * f + 0.85 * f * f);
                if (s.heard != SirenEntity.Alert.NONE || s.wailing > 0.01F || s.calling > 0.01F) {
                    loudest = Math.max(loudest, (double)s.carry);
                    power += s.carry * s.carry;
                }
            }

            blend = power > 0.0 ? (float)(loudest / Math.sqrt(power)) : 1.0F;
            Iterator<SirenSound.State> it = sirens.values().iterator();

            while (it.hasNext()) {
                SirenSound.State sx = it.next();
                step(sx);
                if (sx.told == SirenEntity.Alert.NONE && sx.heard == SirenEntity.Alert.NONE && sx.wailing < 0.01F && sx.calling < 0.01F && !sx.speaking()) {
                    sx.gone = true;
                    it.remove();
                }
            }
        }
    }

    private static void step(SirenSound.State s) {
        if (s.told != s.heard && clock >= s.reaches) {
            s.heard = s.told;
            s.since = 0;
        } else {
            s.since++;
        }

        SirenEntity.Alert a = s.heard;
        SirenSound.Tone tone = tone(a);
        s.red = tone != null && tone == s.tone ? s.red + 1 : (tone != null ? 0 : -1);
        s.tone = tone;
        boolean wails = tone != null && s.since < 2 * tone.cycle();
        boolean calls = a == SirenEntity.Alert.YELLOW && s.since < 340;
        s.duck = s.duck + ((s.speaking() ? 0.3F : 1.0F) - s.duck) * 0.15F;
        s.calling = a == SirenEntity.Alert.YELLOW ? 1.0F : s.calling * 0.88F;
        s.wailing = wails ? 1.0F : s.wailing * 0.93F;
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        boolean heard = s.wail != null && s.wail.goesOn();
        if (wails && (s.red == 0 || !heard) && !LoopingSound.muted(SoundSource.BLOCKS)) {
            s.red = 0;
            s.wail = new SirenSound.Wail(s, tone);
            manager.play(s.wail);
        }

        if (wails && s.red % tone.cycle() == tone.voiceAt()) {
            speak(s, a);
        }

        if (calls && s.since % 170 == 0) {
            s.call = new SirenSound.Call(s);
            manager.play(s.call);
        }

        if (calls && s.since % 170 == 54) {
            speak(s, a);
        }

        if (a == SirenEntity.Alert.CLEAR && s.since == 10) {
            speak(s, a);
        }
    }

    private static void speak(SirenSound.State s, SirenEntity.Alert a) {
        SoundEvent line = line(s.lang, a);
        if (line != null && s.carry > 0.0F) {
            s.voice = new SirenSound.Voice(s, line);
            Minecraft.getInstance().getSoundManager().play(s.voice);
        }
    }

    private static SoundEvent line(byte lang, SirenEntity.Alert a) {
        String key = switch (a) {
            case RED_MISSILE -> "red_missile";
            case RED_BALLISTIC -> "red_ballistic";
            case NUCLEAR -> "nuclear";
            case RADIATION -> "radiation";
            case ARTILLERY -> "artillery";
            case STREET_FIGHTS -> "street";
            case CHEMICAL -> "chemical";
            case YELLOW -> "yellow";
            case CLEAR -> "green";
            case NONE -> null;
        };
        if (key == null) {
            return null;
        } else {
            String in = lang == 1 ? "ru" : "en";
            DeferredHolder<SoundEvent, SoundEvent> holder = ModSounds.SIREN_VOICE.get(key + "_" + in);
            return holder == null ? null : (SoundEvent)holder.get();
        }
    }

    private static Vec3 ear() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    private static final class Call extends SirenSound.Heard {
        Call(SirenSound.State state) {
            super((SoundEvent)ModSounds.SIREN_YELLOW.get(), state, false);
        }

        public void tick() {
            if (!this.state.gone && this.state.call == this && !(this.state.calling < 0.01F)) {
                this.volume = Math.max(0.001F, this.state.calling * this.state.carry * SirenSound.blend);
            } else {
                this.end();
            }
        }
    }

    private abstract static class Heard extends LoopingSound implements RoomAcoustics.Lasting {
        final SirenSound.State state;

        Heard(SoundEvent sound, SirenSound.State state, boolean looping) {
            super(sound, SoundSource.BLOCKS);
            this.state = state;
            this.looping = looping;
            this.delay = 0;
            this.attenuation = Attenuation.NONE;
            this.volume = Math.max(0.001F, state.carry * SirenSound.blend);
            this.x = state.x;
            this.y = state.y;
            this.z = state.z;
        }

        void end() {
            this.stop();
        }
    }

    private static final class State {
        double x;
        double y;
        double z;
        byte lang;
        SirenEntity.Alert told = SirenEntity.Alert.NONE;
        long reaches;
        SirenSound.Wail wail;
        SirenSound.Voice voice;
        SirenSound.Call call;
        float duck = 1.0F;
        float calling;
        float wailing;
        float carry;
        SirenEntity.Alert heard = SirenEntity.Alert.NONE;
        int since;
        int red = -1;
        SirenSound.Tone tone;
        boolean gone;

        boolean speaking() {
            return this.voice != null && Minecraft.getInstance().getSoundManager().isActive(this.voice);
        }
    }

    private record Tone(Supplier<SoundEvent> sound, int cycle, int voiceAt) {
    }

    private static final class Voice extends SirenSound.Heard {
        Voice(SirenSound.State state, SoundEvent line) {
            super(line, state, false);
        }

        public void tick() {
            if (this.state.gone) {
                this.end();
            } else {
                this.volume = Math.max(0.001F, this.state.carry * SirenSound.blend);
            }
        }
    }

    private static final class Wail extends SirenSound.Heard {
        Wail(SirenSound.State state, SirenSound.Tone tone) {
            super(tone.sound().get(), state, true);
        }

        public void tick() {
            if (!this.state.gone && this.state.wail == this && !(this.state.wailing < 0.01F)) {
                this.volume = Math.max(0.001F, this.state.wailing * this.state.carry * SirenSound.blend * this.state.duck);
            } else {
                this.end();
            }
        }
    }
}
