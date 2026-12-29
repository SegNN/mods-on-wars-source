package ru.liko.tacz_mechanics.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import ru.liko.tacz_mechanics.data.codec.CodecUtils;
import ru.liko.tacz_mechanics.data.core.ValueRange;

public record DistantFire(List<ResourceLocation> ammoTypes, List<DistantFire.SoundLayer> layers, int priority) {
    public static final Codec<DistantFire> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
                CodecUtils.singleOrListCodec(ResourceLocation.CODEC).fieldOf("ammo").forGetter(DistantFire::ammoTypes),
                Codec.list(DistantFire.SoundLayer.CODEC).fieldOf("layers").forGetter(DistantFire::layers),
                CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(DistantFire::priority)
            )
            .apply(instance, DistantFire::new)
    );

    public Optional<DistantFire.SoundLayer> getLayerForDistance(double distance) {
        for (DistantFire.SoundLayer layer : this.layers) {
            if (layer.matchesDistance(distance)) {
                return Optional.of(layer);
            }
        }

        return Optional.empty();
    }

    public boolean matchesAmmo(ResourceLocation ammoId) {
        return this.ammoTypes.isEmpty() ? true : this.ammoTypes.contains(ammoId);
    }

    public record SoundLayer(ValueRange range, ResourceLocation sound, float volume, float pitch, float delayPerBlock) {
        public static final Codec<DistantFire.SoundLayer> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    ValueRange.CODEC.fieldOf("range").forGetter(DistantFire.SoundLayer::range),
                    ResourceLocation.CODEC.fieldOf("sound").forGetter(DistantFire.SoundLayer::sound),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "volume", 1.0F).forGetter(DistantFire.SoundLayer::volume),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "pitch", 1.0F).forGetter(DistantFire.SoundLayer::pitch),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "delay_per_block", 0.0F).forGetter(DistantFire.SoundLayer::delayPerBlock)
                )
                .apply(instance, DistantFire.SoundLayer::new)
        );

        public boolean matchesDistance(double distance) {
            return this.range.contains((float)distance);
        }

        public int calculateDelayTicks(double distance) {
            return (int)(distance * this.delayPerBlock);
        }
    }
}
