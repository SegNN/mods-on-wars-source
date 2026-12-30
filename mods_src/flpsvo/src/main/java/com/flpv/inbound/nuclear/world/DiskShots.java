package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.util.DiskStatus;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.util.SimpleBitStorage.InitializationException;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.PalettedContainer.Strategy;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jetbrains.annotations.Nullable;

final class DiskShots {
   private static final Codec<PalettedContainer<BlockState>> BLOCK_STATE_CODEC = PalettedContainer.codecRW(
      Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState()
   );
   static final int PRIME_COST = 6;

   private DiskShots() {
   }

   static CompletableFuture<DiskShots.Read> read(DiskShots.Format var0, ChunkPos var1, RuinWorkers.Priority var2) {
      long var3 = NukeDiag.readStart();
      return var0.storage
         .read(var1)
         .whenComplete((var2x, var3x) -> NukeDiag.readDone(var3))
         .thenApplyAsync(
            var2x -> var2x.<DiskShots.Read>map(var2xx -> parse(var0, var1, var2xx)).orElseGet(() -> DiskShots.Read.skipped(var1, "not on disk")),
            RuinWorkers.executor(var2)
         )
         .exceptionally(var1x -> DiskShots.Read.skipped(var1, "read error: " + var1x));
   }

   static DiskShots.Read parse(ServerLevel var0, ChunkPos var1, CompoundTag var2) {
      return parse(DiskShots.Format.of(var0), var1, var2);
   }

   static DiskShots.Read parse(DiskShots.Format var0, ChunkPos var1, CompoundTag var2) {
      DiskShots.Checked var3 = check(var0, var2);
      if (var3.skip != null) {
         return DiskShots.Read.skipped(var1, var3.skip);
      } else {
         int[] var4 = new int[RuinPlan.HEIGHTMAP_TYPES.length * 256];
         int var5 = heights(var0, var3.tag, var4);
         PalettedContainer<BlockState>[] var6 = blankStates(var0);
         ListTag var7 = var3.tag.getList("sections", 10);

         for (int var8 = 0; var8 < var7.size(); var8++) {
            CompoundTag var9 = var7.getCompound(var8);
            int var10 = var9.getByte("Y") - var0.minSection;
            if (var10 >= 0 && var10 < var0.sections && var9.contains("block_states", 10)) {
               Optional var11 = BLOCK_STATE_CODEC.parse(NbtOps.INSTANCE, var9.getCompound("block_states")).result();
               if (var11.isEmpty()) {
                  return DiskShots.Read.skipped(var1, "section " + var10 + " not parsed");
               }

               PalettedContainer<BlockState> var12 = (PalettedContainer<BlockState>)var11.get();
               if (var12.maybeHas(var0x -> !var0x.isAir())) {
                  var6[var10] = var12;
               }
            }
         }

         return new DiskShots.Read(var1, var0.minY, var6, var4, var5, (String)null, flashLayer(var0, var3.tag));
      }
   }

   private static int flashLayer(DiskShots.Format var0, CompoundTag var1) {
      return var1.getCompound("inbound_attachments").getInt(var0.flashLayerKey);
   }

   private static PalettedContainer<BlockState>[] blankStates(DiskShots.Format var0) {
      return new PalettedContainer[var0.sections];
   }

   private static int heights(DiskShots.Format var0, CompoundTag var1, int[] var2) {
      CompoundTag var3 = var1.getCompound("Heightmaps");
      int var4 = Mth.ceillog2(var0.height + 1);
      int var5 = 0;

      for (int var6 = 0; var6 < RuinPlan.HEIGHTMAP_TYPES.length; var6++) {
         String var7 = RuinPlan.HEIGHTMAP_TYPES[var6].getSerializationKey();
         SimpleBitStorage var8 = null;
         if (var3.contains(var7, 12)) {
            try {
               var8 = new SimpleBitStorage(var4, 256, var3.getLongArray(var7));
            } catch (InitializationException var10) {
            }
         }

         if (var8 == null) {
            var5 |= 1 << var6;
         } else {
            for (int var9 = 0; var9 < 256; var9++) {
               var2[var6 * 256 + var9] = var8.get(var9) + var0.minY;
            }
         }
      }

      return var5;
   }

   private static DiskShots.Checked check(DiskShots.Format var0, CompoundTag var1) {
      if (!DiskStatus.of(var1).blocksFinal()) {
         return new DiskShots.Checked(var1, "not fully generated on disk");
      } else {
         int var2 = ChunkStorage.getVersion(var1);
         if (var2 != SharedConstants.getCurrentVersion().getDataVersion().getVersion()) {
            try {
               var1 = var0.storage.upgradeChunkTag(var0.dimension, () -> null, var1, var0.generator);
            } catch (RuntimeException var4) {
               return new DiskShots.Checked(var1, "data upgrade failed from version " + var2);
            }
         }

         return new DiskShots.Checked(var1, (String)null);
      }
   }

   static CompletableFuture<DiskShots.Sections> readSections(DiskShots.Format var0, ChunkPos var1) {
      return var0.storage
         .read(var1)
         .thenApplyAsync(
            var2 -> var2.<DiskShots.Sections>map(var2x -> parseSections(var0, var1, var2x))
               .orElseGet(() -> new DiskShots.Sections(var1, new LevelChunkSection[0], "not on disk")),
            RuinWorkers.executor(RuinWorkers.Priority.FAR)
         )
         .exceptionally(var1x -> new DiskShots.Sections(var1, new LevelChunkSection[0], "read error: " + var1x));
   }

   static DiskShots.Sections parseSections(DiskShots.Format var0, ChunkPos var1, CompoundTag var2) {
      DiskShots.Checked var3 = check(var0, var2);
      return var3.skip != null ? new DiskShots.Sections(var1, new LevelChunkSection[0], var3.skip) : sections(var0, var1, var3.tag);
   }

   private static DiskShots.Sections sections(DiskShots.Format var0, ChunkPos var1, CompoundTag var2) {
      Codec var3 = PalettedContainer.codecRO(var0.biomes.asHolderIdMap(), var0.biomes.holderByNameCodec(), Strategy.SECTION_BIOMES, var0.biomes.getHolderOrThrow(Biomes.PLAINS));
      LevelChunkSection[] var4 = new LevelChunkSection[var0.sections];
      ListTag var5 = var2.getList("sections", 10);

      for (int var6 = 0; var6 < var5.size(); var6++) {
         CompoundTag var7 = var5.getCompound(var6);
         int var8 = var7.getByte("Y") - var0.minSection;
         if (var8 >= 0 && var8 < var0.sections) {
            PalettedContainer var9;
            if (var7.contains("block_states", 10)) {
               Optional var10 = BLOCK_STATE_CODEC.parse(NbtOps.INSTANCE, var7.getCompound("block_states")).result();
               if (var10.isEmpty()) {
                  return new DiskShots.Sections(var1, new LevelChunkSection[0], "section " + var8 + " not parsed");
               }

               var9 = (PalettedContainer)var10.get();
            } else {
               var9 = new PalettedContainer(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), Strategy.SECTION_STATES);
            }

            Object var13;
            if (var7.contains("biomes", 10)) {
               Optional var11 = var3.parse(NbtOps.INSTANCE, var7.getCompound("biomes")).result();
               if (var11.isEmpty()) {
                  return new DiskShots.Sections(var1, new LevelChunkSection[0], "biomes of section " + var8 + " not parsed");
               }

               var13 = (PalettedContainerRO)var11.get();
            } else {
               var13 = new PalettedContainer(var0.biomes.asHolderIdMap(), var0.biomes.getHolderOrThrow(Biomes.PLAINS), Strategy.SECTION_BIOMES);
            }

            var4[var8] = new LevelChunkSection(var9, (PalettedContainerRO)var13);
         }
      }

      for (int var12 = 0; var12 < var4.length; var12++) {
         if (var4[var12] == null) {
            var4[var12] = new LevelChunkSection(var0.biomes);
         }
      }

      return new DiskShots.Sections(var1, var4, (String)null);
   }

   static CompletableFuture<DiskShots.Scorch> readScorch(DiskShots.Format var0, ChunkPos var1) {
      return var0.storage
         .read(var1)
         .thenApplyAsync(
            var2 -> var2.<DiskShots.Scorch>map(var2x -> parseScorch(var0, var1, var2x)).orElseGet(() -> skippedScorch(var1, "not on disk")),
            RuinWorkers.executor(RuinWorkers.Priority.FAR)
         )
         .exceptionally(var1x -> skippedScorch(var1, "read error: " + var1x));
   }

   static DiskShots.Scorch parseScorch(DiskShots.Format var0, ChunkPos var1, CompoundTag var2) {
      DiskShots.Checked var3 = check(var0, var2);
      if (var3.skip != null) {
         return skippedScorch(var1, var3.skip);
      } else {
         DiskShots.Sections var4 = sections(var0, var1, var3.tag);
         if (var4.skip() != null) {
            return skippedScorch(var1, var4.skip());
         } else {
            int[] var5 = new int[RuinPlan.HEIGHTMAP_TYPES.length * 256];
            int var6 = heights(var0, var3.tag, var5);
            PalettedContainer<BlockState>[] var7 = blankStates(var0);

            for (int var8 = 0; var8 < var7.length; var8++) {
               PalettedContainer<BlockState> var9 = var4.sections()[var8].getStates();
               if (var9.maybeHas(var0x -> !var0x.isAir())) {
                  var7[var8] = var9;
               }
            }

            return new DiskShots.Scorch(var4, new DiskShots.Read(var1, var0.minY, var7, var5, var6, (String)null, flashLayer(var0, var3.tag)));
         }
      }
   }

   private static DiskShots.Scorch skippedScorch(ChunkPos var0, String var1) {
      return new DiskShots.Scorch(new DiskShots.Sections(var0, new LevelChunkSection[0], var1), DiskShots.Read.skipped(var0, var1));
   }

   private record Checked(CompoundTag tag, @Nullable String skip) {
   }

   record Format(
      ChunkMap storage,
      ResourceKey<Level> dimension,
      Optional<ResourceKey<Codec<? extends ChunkGenerator>>> generator,
      int minSection,
      int sections,
      int minY,
      int height,
      Registry<Biome> biomes,
      String flashLayerKey
   ) {
      static DiskShots.Format of(ServerLevel var0) {
         return new DiskShots.Format(
            var0.getChunkSource().chunkMap,
            var0.dimension(),
            var0.getChunkSource().getGenerator().getTypeNameForDataFixer(),
            var0.getMinSection(),
            var0.getSectionsCount(),
            var0.getMinBuildHeight(),
            var0.getHeight(),
            var0.registryAccess().registryOrThrow(Registries.BIOME),
            "flash_layer"
         );
      }
   }

   record Read(ChunkPos pos, int minY, PalettedContainer<BlockState>[] states, int[] heights, int unprimed, @Nullable String skip, int flashLayer) {
      static DiskShots.Read skipped(ChunkPos var0, String var1) {
         return new DiskShots.Read(var0, 0, empty(), new int[0], 0, var1, 0);
      }

      DiskShots.Read primed(Blast.PropsView var1) {
         if (this.unprimed == 0) {
            return this;
         } else {
            int[] var2 = (int[])this.heights.clone();
            int var3 = RuinPlan.HEIGHTMAP_TYPES.length;
            BlockState var4 = null;
            int var5 = 0;

            for (int var6 = 0; var6 < 256; var6++) {
               int var7 = this.unprimed;

               for (int var8 = 0; var8 < var3; var8++) {
                  if ((var7 & 1 << var8) != 0) {
                     var2[var8 * 256 + var6] = this.minY;
                  }
               }

               for (int var13 = this.states.length - 1; var13 >= 0 && var7 != 0; var13--) {
                  if (this.states[var13] != null) {
                     for (int var9 = 15; var9 >= 0 && var7 != 0; var9--) {
                        BlockState var10 = (BlockState)this.states[var13].get(var6 & 15, var9, var6 >> 4);
                        if (var10 != var4) {
                           var4 = var10;
                           Blast.Props var11 = var1.get(var10);
                           var5 = 0;

                           for (int var12 = 0; var12 < var3; var12++) {
                              if (var11.opaque(var12)) {
                                 var5 |= 1 << var12;
                              }
                           }
                        }

                        int var14 = var7 & var5;
                        if (var14 != 0) {
                           for (int var15 = 0; var15 < var3; var15++) {
                              if ((var14 & 1 << var15) != 0) {
                                 var2[var15 * 256 + var6] = this.minY + (var13 << 4) + var9 + 1;
                              }
                           }

                           var7 &= ~var14;
                        }
                     }
                  }
               }
            }

            return new DiskShots.Read(this.pos, this.minY, this.states, var2, 0, (String)null, this.flashLayer);
         }
      }

      int cost() {
         return this.unprimed == 0 ? 1 : 6;
      }

      int[] motion() {
         int var1 = ChunkShot.type(Types.MOTION_BLOCKING);
         return Arrays.copyOfRange(this.heights, var1 * 256, var1 * 256 + 256);
      }

      private static PalettedContainer<BlockState>[] empty() {
         return new PalettedContainer[0];
      }
   }

   record Scorch(DiskShots.Sections sections, DiskShots.Read read) {
   }

   record Sections(ChunkPos pos, LevelChunkSection[] sections, @Nullable String skip) {
   }
}
