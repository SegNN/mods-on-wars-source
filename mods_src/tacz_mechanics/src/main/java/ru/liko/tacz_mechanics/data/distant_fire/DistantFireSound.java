package ru.liko.tacz_mechanics.data.distant_fire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record DistantFireSound(
    String caliberId,
    ResourceLocation closeSound,
    ResourceLocation midSound,
    ResourceLocation farSound,
    Optional<ResourceLocation> veryFarSound,
    int closeMaxDistance,
    int midMaxDistance,
    int farMaxDistance,
    float closeVolume,
    float midVolume,
    float farVolume,
    float veryFarVolume,
    int transitionBlocks
) {
    public static final Codec<DistantFireSound> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
                Codec.STRING.fieldOf("caliber_id").forGetter(DistantFireSound::caliberId),
                ResourceLocation.CODEC.fieldOf("close_sound").forGetter(DistantFireSound::closeSound),
                ResourceLocation.CODEC.fieldOf("mid_sound").forGetter(DistantFireSound::midSound),
                ResourceLocation.CODEC.fieldOf("far_sound").forGetter(DistantFireSound::farSound),
                ResourceLocation.CODEC.optionalFieldOf("very_far_sound").forGetter(DistantFireSound::veryFarSound),
                Codec.INT.optionalFieldOf("close_max_distance", 100).forGetter(DistantFireSound::closeMaxDistance),
                Codec.INT.optionalFieldOf("mid_max_distance", 200).forGetter(DistantFireSound::midMaxDistance),
                Codec.INT.optionalFieldOf("far_max_distance", 400).forGetter(DistantFireSound::farMaxDistance),
                Codec.FLOAT.optionalFieldOf("close_volume", 0.9F).forGetter(DistantFireSound::closeVolume),
                Codec.FLOAT.optionalFieldOf("mid_volume", 0.7F).forGetter(DistantFireSound::midVolume),
                Codec.FLOAT.optionalFieldOf("far_volume", 0.5F).forGetter(DistantFireSound::farVolume),
                Codec.FLOAT.optionalFieldOf("very_far_volume", 0.3F).forGetter(DistantFireSound::veryFarVolume),
                Codec.INT.optionalFieldOf("transition_blocks", 20).forGetter(DistantFireSound::transitionBlocks)
            )
            .apply(instance, DistantFireSound::new)
    );

    public DistantFireSound.SoundLevel getSoundLevel(double distance, int taczRange) {
        if (distance <= taczRange) {
            return DistantFireSound.SoundLevel.TACZ_DEFAULT;
        } else if (distance <= this.closeMaxDistance) {
            return DistantFireSound.SoundLevel.CLOSE;
        } else if (distance <= this.midMaxDistance) {
            return DistantFireSound.SoundLevel.MID;
        } else if (distance <= this.farMaxDistance) {
            return DistantFireSound.SoundLevel.FAR;
        } else {
            return this.veryFarSound.isPresent() ? DistantFireSound.SoundLevel.VERY_FAR : DistantFireSound.SoundLevel.FAR;
        }
    }

    public ResourceLocation getSoundForDistance(double distance, int taczRange) {
        DistantFireSound.SoundLevel level = this.getSoundLevel(distance, taczRange);

        return switch (level) {
            case TACZ_DEFAULT -> null;
            case CLOSE -> this.closeSound;
            case MID -> this.midSound;
            case FAR -> this.farSound;
            case VERY_FAR -> (ResourceLocation)this.veryFarSound.orElse(this.farSound);
        };
    }

    public float getBaseVolumeForDistance(double distance, int taczRange) {
        DistantFireSound.SoundLevel level = this.getSoundLevel(distance, taczRange);

        return switch (level) {
            case TACZ_DEFAULT -> 1.0F;
            case CLOSE -> this.closeVolume;
            case MID -> this.midVolume;
            case FAR -> this.farVolume;
            case VERY_FAR -> this.veryFarVolume;
        };
    }

    public float[] getCrossfadeVolumes(double distance, int taczRange) {
        float currentVol = 1.0F;
        float nextVol = 0.0F;
        if (distance > taczRange - this.transitionBlocks && distance <= taczRange + this.transitionBlocks) {
            float t = (float)(distance - (taczRange - this.transitionBlocks)) / (this.transitionBlocks * 2);
            currentVol = 1.0F - t;
            nextVol = t * this.closeVolume;
        } else if (distance > this.closeMaxDistance - this.transitionBlocks && distance <= this.closeMaxDistance + this.transitionBlocks) {
            float t = (float)(distance - (this.closeMaxDistance - this.transitionBlocks)) / (this.transitionBlocks * 2);
            currentVol = this.closeVolume * (1.0F - t);
            nextVol = this.midVolume * t;
        } else if (distance > this.midMaxDistance - this.transitionBlocks && distance <= this.midMaxDistance + this.transitionBlocks) {
            float t = (float)(distance - (this.midMaxDistance - this.transitionBlocks)) / (this.transitionBlocks * 2);
            currentVol = this.midVolume * (1.0F - t);
            nextVol = this.farVolume * t;
        } else if (this.veryFarSound.isPresent()
            && distance > this.farMaxDistance - this.transitionBlocks
            && distance <= this.farMaxDistance + this.transitionBlocks) {
            float t = (float)(distance - (this.farMaxDistance - this.transitionBlocks)) / (this.transitionBlocks * 2);
            currentVol = this.farVolume * (1.0F - t);
            nextVol = this.veryFarVolume * t;
        } else {
            currentVol = this.getBaseVolumeForDistance(distance, taczRange);
            nextVol = 0.0F;
        }

        return new float[]{Math.max(0.0F, currentVol), Math.max(0.0F, nextVol)};
    }

    public ResourceLocation getNextSoundForCrossfade(double distance, int taczRange) {
        if (distance > taczRange - this.transitionBlocks && distance <= taczRange + this.transitionBlocks) {
            return this.closeSound;
        } else if (distance > this.closeMaxDistance - this.transitionBlocks && distance <= this.closeMaxDistance + this.transitionBlocks) {
            return this.midSound;
        } else if (distance > this.midMaxDistance - this.transitionBlocks && distance <= this.midMaxDistance + this.transitionBlocks) {
            return this.farSound;
        } else {
            return this.veryFarSound.isPresent()
                    && distance > this.farMaxDistance - this.transitionBlocks
                    && distance <= this.farMaxDistance + this.transitionBlocks
                ? this.veryFarSound.get()
                : null;
        }
    }

    public static enum SoundLevel {
        TACZ_DEFAULT,
        CLOSE,
        MID,
        FAR,
        VERY_FAR;
    }
}
