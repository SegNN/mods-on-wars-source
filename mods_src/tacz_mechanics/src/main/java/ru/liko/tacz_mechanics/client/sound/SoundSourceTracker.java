package ru.liko.tacz_mechanics.client.sound;

import com.mojang.blaze3d.audio.Channel;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.sounds.SoundInstance;

public class SoundSourceTracker {
    private static final Map<SoundInstance, Integer> sourceMap = new ConcurrentHashMap<>();
    private static Field sourceField;
    private static boolean fieldSearched = false;

    private static Field findSourceField() {
        if (fieldSearched) {
            return sourceField;
        } else {
            fieldSearched = true;

            try {
                String[] possibleNames = new String[]{"source", "f_83679_"};

                for (String name : possibleNames) {
                    try {
                        Field field = Channel.class.getDeclaredField(name);
                        field.setAccessible(true);
                        sourceField = field;
                        System.out.println("[SoundSourceTracker] Found source field by name: " + name);
                        return field;
                    } catch (NoSuchFieldException var6) {
                    }
                }

                System.out.println("[SoundSourceTracker] Falling back to search by type...");

                for (Field field : Channel.class.getDeclaredFields()) {
                    if (field.getType() == int.class) {
                        field.setAccessible(true);
                        sourceField = field;
                        System.out.println("[SoundSourceTracker] Found source field by type: " + field.getName());
                        return field;
                    }
                }
            } catch (Exception var7) {
                System.err.println("[SoundSourceTracker] Failed to find source field: " + var7.getMessage());
            }

            return null;
        }
    }

    public static void put(SoundInstance instance, Channel channel) {
        Field field = findSourceField();
        if (field == null) {
            System.out.println("[SoundSourceTracker] Error: sourceField is null!");
        } else {
            try {
                int sourceId = (Integer)field.get(channel);
                sourceMap.put(instance, sourceId);
                System.out.println("[SoundSourceTracker] Mapped sound " + instance + " to OpenAL source: " + sourceId);
            } catch (Exception var4) {
                System.err.println("[SoundSourceTracker] Failed to get source ID: " + var4.getMessage());
            }
        }
    }

    public static int get(SoundInstance instance) {
        Integer sourceId = sourceMap.get(instance);
        return sourceId != null ? sourceId : -1;
    }

    public static void remove(SoundInstance instance) {
        sourceMap.remove(instance);
    }

    public static void cleanup() {
        sourceMap.clear();
    }

    static {
        try {
            System.out.println("[SoundSourceTracker] Class loaded! Listing Channel fields:");

            for (Field field : Channel.class.getDeclaredFields()) {
                System.out.println("[SoundSourceTracker] Channel Field: " + field.getName() + " of type " + field.getType());
            }
        } catch (Exception var4) {
            var4.printStackTrace();
        }
    }
}
