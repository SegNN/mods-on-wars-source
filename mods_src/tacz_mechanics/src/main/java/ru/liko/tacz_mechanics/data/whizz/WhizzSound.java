package ru.liko.tacz_mechanics.data.whizz;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

public record WhizzSound(double minSpeed, List<WhizzSound.DistanceSound> sounds) {
    public static final WhizzSound DEFAULT = new WhizzSound(
        5.0,
        List.of(
            new WhizzSound.DistanceSound(2.0, new ResourceLocation("taczmechanics:generic.whizz.near"), 1.0F, 1.0F),
            new WhizzSound.DistanceSound(5.0, new ResourceLocation("taczmechanics:generic.whizz.mid"), 1.0F, 1.0F),
            new WhizzSound.DistanceSound(10.0, new ResourceLocation("taczmechanics:generic.whizz.far"), 1.0F, 1.0F)
        )
    );

    public static WhizzSound fromJson(JsonObject json) {
        double minSpeed = GsonHelper.getAsDouble(json, "min_speed", 5.0);
        List<WhizzSound.DistanceSound> sounds = new ArrayList<>();
        if (json.has("sounds")) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "sounds")) {
                sounds.add(WhizzSound.DistanceSound.fromJson(element.getAsJsonObject()));
            }
        }

        sounds.sort(Comparator.comparingDouble(WhizzSound.DistanceSound::threshold));
        return new WhizzSound(minSpeed, sounds);
    }

    public WhizzSound.DistanceSound getSoundForDistance(double distance) {
        for (WhizzSound.DistanceSound sound : this.sounds) {
            if (distance <= sound.threshold()) {
                return sound;
            }
        }

        return null;
    }

    public record DistanceSound(double threshold, ResourceLocation sound, float volume, float pitch) {
        public static WhizzSound.DistanceSound fromJson(JsonObject json) {
            double threshold = GsonHelper.getAsDouble(json, "threshold", 5.0);
            String soundStr = GsonHelper.getAsString(json, "sound");
            float volume = GsonHelper.getAsFloat(json, "volume", 1.0F);
            float pitch = GsonHelper.getAsFloat(json, "pitch", 1.0F);
            return new WhizzSound.DistanceSound(threshold, new ResourceLocation(soundStr), volume, pitch);
        }
    }
}
