package ru.liko.tacz_mechanics.client.sound;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.resources.sounds.SoundInstance;

public class SoundFilterRegistry {
    private static final List<SoundFilterRegistry.MuffledSound> trackedSounds = new CopyOnWriteArrayList<>();

    public static void register(SoundInstance sound, float muffleAmount) {
        trackedSounds.add(new SoundFilterRegistry.MuffledSound(sound, muffleAmount));
    }

    public static List<SoundFilterRegistry.MuffledSound> getAll() {
        return Collections.unmodifiableList(trackedSounds);
    }

    public static void tick() {
        for (SoundFilterRegistry.MuffledSound muffled : trackedSounds) {
            if (!muffled.filterApplied && SoundFilterUtil.applyLowPassFilter(muffled.sound, muffled.muffleAmount)) {
                muffled.filterApplied = true;
            }
        }

        trackedSounds.removeIf(m -> m.filterApplied);
    }

    public static void cleanup() {
        trackedSounds.clear();
    }

    public static class MuffledSound {
        public final SoundInstance sound;
        public final float muffleAmount;
        public boolean filterApplied = false;

        public MuffledSound(SoundInstance sound, float muffleAmount) {
            this.sound = sound;
            this.muffleAmount = muffleAmount;
        }
    }
}
