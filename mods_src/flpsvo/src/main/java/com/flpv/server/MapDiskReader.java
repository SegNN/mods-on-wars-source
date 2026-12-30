package com.flpv.server;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.PalettedContainer.Strategy;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.ticks.ProtoChunkTicks;

final class MapDiskReader {
   private static final Codec<PalettedContainer<BlockState>> STATES = PalettedContainer.codecRW(
      Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState()
   );
   private final ServerLevel level;
   private final Registry<Biome> biomes;
   private final Codec<PalettedContainerRO<Holder<Biome>>> biomeCodec;

   MapDiskReader(ServerLevel var1) {
      this.level = var1;
      this.biomes = var1.registryAccess().registryOrThrow(Registries.BIOME);
      this.biomeCodec = PalettedContainer.codecRO(
         this.biomes.asHolderIdMap(), this.biomes.holderByNameCodec(), Strategy.SECTION_BIOMES, this.biomes.getHolderOrThrow(Biomes.PLAINS)
      );
   }

   CompletableFuture<Boolean> paint(int var1, int var2, Executor var3, Consumer<ChunkAccess> var4) {
      ChunkPos var5 = new ChunkPos(var1, var2);
      return this.level.getChunkSource().chunkMap.read(var5).thenApplyAsync(var3x -> {
         ChunkAccess var4x = var3x.isEmpty() ? null : this.parse(var5, (CompoundTag)var3x.get());
         if (var4x == null) {
            return false;
         } else {
            var4.accept(var4x);
            return true;
         }
      }, var3).exceptionally(var0 -> false);
   }

   @Nullable
   private ChunkAccess parse(ChunkPos var1, CompoundTag var2) {
      if (ChunkStorage.getVersion(var2) != SharedConstants.getCurrentVersion().getDataVersion().getVersion()) {
         return null;
      } else if (!var2.getString("Status").endsWith("full")) {
         return null;
      } else {
         LevelChunkSection[] var3 = new LevelChunkSection[this.level.getSectionsCount()];
         ListTag var4 = var2.getList("sections", 10);

         for (int var5 = 0; var5 < var4.size(); var5++) {
            CompoundTag var6 = var4.getCompound(var5);
            int var7 = var6.getByte("Y") - this.level.getMinSection();
            if (var7 >= 0 && var7 < var3.length && var6.contains("block_states", 10) && var6.contains("biomes", 10)) {
               Optional var8 = STATES.parse(NbtOps.INSTANCE, var6.getCompound("block_states")).promotePartial(var0 -> {}).result();
               Optional var9 = this.biomeCodec.parse(NbtOps.INSTANCE, var6.getCompound("biomes")).promotePartial(var0 -> {}).result();
               if (var8.isEmpty() || var9.isEmpty()) {
                  return null;
               }

               var3[var7] = new LevelChunkSection((PalettedContainer)var8.get(), (PalettedContainerRO)var9.get());
            }
         }

         ProtoChunk var10 = new ProtoChunk(var1, UpgradeData.EMPTY, var3, new ProtoChunkTicks(), new ProtoChunkTicks(), this.level, this.biomes, null);
         CompoundTag var11 = var2.getCompound("Heightmaps");
         String var12 = Types.WORLD_SURFACE.getSerializationKey();
         if (var11.contains(var12, 12)) {
            var10.setHeightmap(Types.WORLD_SURFACE, var11.getLongArray(var12));
         }

         return var10;
      }
   }
}
