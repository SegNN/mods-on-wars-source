package com.flpv.breach;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

enum ImpactMaterial {
   STONE(0),
   WOOD(1),
   GLASS(2),
   METAL(3),
   GENERIC(4),
   DIRT(5);

   private final int id;

   private ImpactMaterial(int var3) {
      this.id = var3;
   }

   int id() {
      return this.id;
   }

   static ImpactMaterial byId(int var0) {
      for (ImpactMaterial var4 : values()) {
         if (var4.id == var0) {
            return var4;
         }
      }

      return GENERIC;
   }

   static ImpactMaterial classify(BlockState var0) {
      if (BallisticBlockRules.isGlassTarget(var0)) {
         return GLASS;
      } else {
         ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
         SoundType var3 = var0.getSoundType();
         if (isVanillaMetal(var0)
            || var3 == SoundType.METAL
            || var3 == SoundType.COPPER
            || var2.contains("iron")
            || var2.contains("steel")
            || var2.contains("metal")
            || var2.contains("copper")
            || var2.contains("vault")
            || var2.contains("bars")
            || var2.contains("barrier_door")
            || var2.contains("grate")
            || var2.contains("anvil")) {
            return METAL;
         } else if (var0.is(BlockTags.PLANKS)
            || var0.is(BlockTags.LOGS)
            || var0.is(BlockTags.WOODEN_DOORS)
            || var0.is(BlockTags.WOODEN_TRAPDOORS)
            || var0.is(BlockTags.FENCES)
            || var3 == SoundType.WOOD
            || var3 == SoundType.BAMBOO_WOOD
            || var3 == SoundType.CHERRY_WOOD
            || var2.contains("wood")
            || var2.contains("plank")
            || var2.contains("log")
            || var2.contains("crate")
            || var2.contains("barrel")
            || var2.contains("fence")) {
            return WOOD;
         } else if (var0.is(BlockTags.MINEABLE_WITH_PICKAXE)
            || var3 == SoundType.STONE
            || var2.contains("stone")
            || var2.contains("concrete")
            || var2.contains("brick")
            || var2.contains("deepslate")) {
            return STONE;
         } else {
            return var3 != SoundType.GRAVEL
                  && var3 != SoundType.SAND
                  && !var2.contains("dirt")
                  && !var2.contains("sand")
                  && !var2.contains("gravel")
                  && !var2.contains("mud")
                  && !var2.contains("clay")
                  && !var2.contains("soil")
               ? GENERIC
               : DIRT;
         }
      }
   }

   private static boolean isVanillaMetal(BlockState var0) {
      return var0.is(Blocks.IRON_DOOR)
         || var0.is(Blocks.IRON_TRAPDOOR)
         || var0.is(Blocks.IRON_BLOCK)
         || var0.is(Blocks.RAW_IRON_BLOCK)
         || var0.is(Blocks.COPPER_BLOCK)
         || var0.is(Blocks.EXPOSED_COPPER)
         || var0.is(Blocks.WEATHERED_COPPER)
         || var0.is(Blocks.OXIDIZED_COPPER)
         || var0.is(Blocks.IRON_BARS)
         || var0.is(Blocks.CHAIN)
         || var0.is(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE)
         || var0.is(Blocks.HOPPER)
         || var0.is(Blocks.CAULDRON)
         || var0.is(Blocks.ANVIL)
         || var0.is(Blocks.CHIPPED_ANVIL)
         || var0.is(Blocks.DAMAGED_ANVIL);
   }

   static boolean isHardEnoughForSmoke(Level var0, BlockPos var1, BlockState var2) {
      ImpactMaterial var3 = classify(var2);
      if (var3 != STONE && var3 != METAL) {
         float var4 = var2.getDestroySpeed(var0, var1);
         return var4 < 0.0F || var4 >= 1.5F;
      } else {
         return true;
      }
   }
}
