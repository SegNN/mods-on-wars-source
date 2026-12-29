package ru.liko.tacz_mechanics.mixin;

import com.mojang.blaze3d.audio.Channel;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.client.sound.SoundSourceTracker;

@Mixin({SoundEngine.class})
public class SoundEngineMixin {
    private static Field channelsField;
    private static boolean fieldSearched = false;

    private static Field findChannelsField() {
        if (fieldSearched) {
            return channelsField;
        } else {
            fieldSearched = true;

            try {
                String[] possibleNames = new String[]{"instanceToChannel", "f_120232_", "channelAccess"};

                for (String name : possibleNames) {
                    try {
                        Field field = SoundEngine.class.getDeclaredField(name);
                        field.setAccessible(true);
                        if (Map.class.isAssignableFrom(field.getType())) {
                            channelsField = field;
                            return field;
                        }
                    } catch (NoSuchFieldException var6) {
                    }
                }

                for (Field field : SoundEngine.class.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        channelsField = field;
                        return field;
                    }
                }
            } catch (Exception var7) {
                System.err.println("[SoundEngineMixin] Error finding channels field: " + var7.getMessage());
            }

            return null;
        }
    }

    @Inject(
        method = {"play"},
        at = {@At("TAIL")}
    )
    private void tacz_mechanics$trackSourceId(SoundInstance instance, CallbackInfo ci) {
        try {
            Field field = findChannelsField();
            if (field == null) {
                System.out.println("[SoundEngineMixin] Error: channelsField is null!");
                return;
            }

            Map<SoundInstance, ?> map = (Map<SoundInstance, ?>)field.get(this);
            if (map == null) {
                System.out.println("[SoundEngineMixin] Error: instanceToChannel map is null!");
                return;
            }

            Object handle = map.get(instance);
            if (handle == null) {
                if (instance.getLocation().toString().contains("tacz")) {
                    System.out.println("[SoundEngineMixin] Handle is null for TACZ sound instance: " + instance);
                }

                return;
            }

            for (Field f : handle.getClass().getDeclaredFields()) {
                if (Channel.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Channel channel = (Channel)f.get(handle);
                    if (channel != null) {
                        SoundSourceTracker.put(instance, channel);
                    } else {
                        System.out.println("[SoundEngineMixin] Channel is null in handle for: " + instance);
                    }
                    break;
                }
            }
        } catch (Exception var11) {
            System.err.println("[SoundEngineMixin] Error tracking source ID: " + var11.getMessage());
            var11.printStackTrace();
        }
    }

    @Inject(
        method = {"stop(Lnet/minecraft/client/resources/sounds/SoundInstance;)V"},
        at = {@At("HEAD")}
    )
    private void tacz_mechanics$cleanupTracking(SoundInstance instance, CallbackInfo ci) {
        SoundSourceTracker.remove(instance);
    }
}
