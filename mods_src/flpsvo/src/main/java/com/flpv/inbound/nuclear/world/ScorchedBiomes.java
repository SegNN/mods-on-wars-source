package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.registry.ModTags;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

public final class ScorchedBiomes {
   static final List<ResourceKey<Biome>> LEVELS = List.of(key("singed"), key("scorched"), key("charred"));
   static final double[] MEDIAN = new double[]{3.0, 6.0, 12.0};
   static final double BETA = 0.35;
   static final int BELOW = 8;
   private static final float SNOWY = 0.15F;

   private ScorchedBiomes() {
   }

   private static ResourceKey<Biome> key(String var0) {
      return ResourceKey.create(Registries.BIOME, Inbound.id(var0));
   }

   static int level(double var0, double var2) {
      for (int var4 = LEVELS.size(); var4 >= 1; var4--) {
         if (Fragility.hit(var0, MEDIAN[var4 - 1], 0.35, var2)) {
            return var4;
         }
      }

      return 0;
   }

   static int levelOf(Holder<Biome> var0) {
      for (int var1 = 0; var1 < LEVELS.size(); var1++) {
         if (var0.is(LEVELS.get(var1))) {
            return var1 + 1;
         }
      }

      return 0;
   }

   static boolean replaces(Holder<Biome> var0, int var1) {
      int var2 = levelOf(var0);
      return var2 > 0
         ? var1 > var2
         : !var0.is(ModTags.NUKE_KEEPS_BIOME) && ((Biome)var0.value()).hasPrecipitation() && ((Biome)var0.value()).getBaseTemperature() >= 0.15F;
   }

   static int write(Registry<Biome> var0, LevelChunkSection[] var1, int var2, ScorchedBiomes.Cells var3) {
      return 0;
   }

   static boolean write(ServerLevel var0, LevelChunk var1, ScorchedBiomes.Cells var2) {
      if (write(var0.registryAccess().registryOrThrow(Registries.BIOME), var1.getSections(), var1.getMinSection(), var2) == 0) {
         return false;
      } else {
         var1.setUnsaved(true);
         var0.getChunkSource().chunkMap.resendBiomesForChunks(List.of(var1));
         return true;
      }
   }

   record Cells(byte[] levels, int[] from) {
      boolean same(@Nullable ScorchedBiomes.Cells var1) {
         return var1 != null && Arrays.equals(this.levels, var1.levels) && Arrays.equals(this.from, var1.from);
      }

      @Override
      public String toString() {
         return Arrays.toString(this.levels);
      }
   }
}
