package ru.liko.tacz_mechanics.client.sound;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

public class SoundFilterUtil {
    public static boolean applyLowPassFilter(SoundInstance instance, float muffleAmount) {
        int source = SoundSourceTracker.get(instance);
        if (source == -1) {
            return false;
        } else {
            int sourceState = AL10.alGetSourcei(source, 4112);
            if (sourceState != 4114 && sourceState != 4115) {
                return false;
            } else {
                try {
                    int filter = EXTEfx.alGenFilters();
                    if (filter == 0) {
                        return false;
                    } else {
                        EXTEfx.alFilteri(filter, 32769, 1);
                        float gain = Math.max(0.1F, 1.0F - muffleAmount * 0.7F);
                        float gainHF = Math.max(0.05F, 1.0F - muffleAmount * 0.95F);
                        EXTEfx.alFilterf(filter, 1, gain);
                        EXTEfx.alFilterf(filter, 2, gainHF);
                        AL10.alSourcei(source, 131077, filter);
                        int error = AL10.alGetError();
                        if (error != 0) {
                            EXTEfx.alDeleteFilters(filter);
                            return false;
                        } else {
                            return true;
                        }
                    }
                } catch (Exception var8) {
                    System.err.println("[SoundFilter] Exception while applying filter: " + var8.getMessage());
                    return false;
                }
            }
        }
    }

    public static float calculateMuffleFromDistance(double distance, double nearDistance, double farDistance) {
        if (distance <= nearDistance) {
            return 0.0F;
        } else {
            return distance >= farDistance ? 1.0F : (float)((distance - nearDistance) / (farDistance - nearDistance));
        }
    }
}
