package com.irondrone.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record TabletLink(UUID munition, String nameKey) {
    public static final Codec<TabletLink> CODEC = RecordCodecBuilder.create(
        i -> i.group(UUIDUtil.CODEC.fieldOf("munition").forGetter(TabletLink::munition), Codec.STRING.fieldOf("name").forGetter(TabletLink::nameKey))
            .apply(i, TabletLink::new)
    );
    public static final StreamCodec<ByteBuf, TabletLink> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, TabletLink::munition, ByteBufCodecs.STRING_UTF8, TabletLink::nameKey, TabletLink::new
    );
}
