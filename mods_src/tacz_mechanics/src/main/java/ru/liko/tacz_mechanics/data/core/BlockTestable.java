package ru.liko.tacz_mechanics.data.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public sealed interface BlockTestable permits BlockTestable.BlockMatch, BlockTestable.BlockTagMatch {
    Codec<BlockTestable> CODEC = Codec.STRING
        .flatXmap(
            str -> {
                if (str.startsWith("#")) {
                    try {
                        ResourceLocation id = new ResourceLocation(str.substring(1));
                        return DataResult.success(new BlockTestable.BlockTagMatch(TagKey.create(Registries.BLOCK, id)));
                    } catch (Exception var2) {
                        return DataResult.error(() -> "Invalid tag: " + str);
                    }
                } else {
                    try {
                        ResourceLocation id = new ResourceLocation(str);
                        return BuiltInRegistries.BLOCK
                            .getOptional(id)
                            .map(BlockTestable.BlockMatch::new)
                            .map(b -> DataResult.success(b))
                            .orElse(DataResult.error(() -> "Unknown block: " + str));
                    } catch (Exception var3) {
                        return DataResult.error(() -> "Invalid block: " + str);
                    }
                }
            },
            testable -> testable instanceof BlockTestable.BlockTagMatch btm
                ? DataResult.success("#" + btm.tag.location())
                : DataResult.success(BuiltInRegistries.BLOCK.getKey(((BlockTestable.BlockMatch)testable).block()).toString())
        );

    boolean test(ServerLevel var1, BlockPos var2, BlockState var3);

    public record BlockMatch(Block block) implements BlockTestable {
        public static final Codec<BlockTestable.BlockMatch> CODEC = BuiltInRegistries.BLOCK
            .byNameCodec()
            .xmap(BlockTestable.BlockMatch::new, BlockTestable.BlockMatch::block);

        @Override
        public boolean test(ServerLevel level, BlockPos pos, BlockState state) {
            return state.is(this.block);
        }
    }

    public record BlockTagMatch(TagKey<Block> tag) implements BlockTestable {
        public static final Codec<BlockTestable.BlockTagMatch> CODEC = ResourceLocation.CODEC
            .flatXmap(
                id -> DataResult.success(new BlockTestable.BlockTagMatch(TagKey.create(Registries.BLOCK, id))),
                btm -> DataResult.success(btm.tag.location())
            );

        @Override
        public boolean test(ServerLevel level, BlockPos pos, BlockState state) {
            return state.is(this.tag);
        }
    }
}
