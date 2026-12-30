package com.flpv.inbound.warhead;

import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.GroundShock;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

public enum GroundMaterial {
   DIRT(
      () -> Blocks.DIRT,
      0.36F,
      0.27F,
      0.18F,
      1.0F,
      "coarse_dirt",
      "dirt",
      "coarse_dirt",
      "rooted_dirt",
      "dirt",
      "grass_block",
      "coarse_dirt",
      "gravel",
      "dirt"
   ),
   STONE(
      () -> Blocks.STONE,
      0.5F,
      0.5F,
      0.5F,
      0.0F,
      "cobblestone",
      "cobblestone",
      "gravel",
      "stone",
      "cobblestone_slab",
      "andesite",
      "gravel",
      "cobblestone",
      "tuff"
   ),
   DEEPSLATE(
      () -> Blocks.DEEPSLATE,
      0.3F,
      0.3F,
      0.32F,
      0.0F,
      "cobbled_deepslate",
      "cobbled_deepslate",
      "cobbled_deepslate",
      "deepslate",
      "cobbled_deepslate_slab",
      "gravel",
      "tuff",
      "cobbled_deepslate",
      "gravel"
   ),
   SAND(
      () -> Blocks.SAND,
      0.85F,
      0.78F,
      0.58F,
      1.0F,
      "sand",
      "sand",
      "sand",
      "sandstone",
      "sandstone",
      "sandstone_slab",
      "sand",
      "smooth_sandstone",
      "gravel"
   ),
   SNOW(
      () -> Blocks.SNOW_BLOCK,
      0.95F,
      0.95F,
      0.97F,
      1.0F,
      "snow_block",
      "snow_block",
      "snow_block",
      "packed_ice",
      "snow",
      "dirt",
      "coarse_dirt",
      "snow_block",
      "ice"
   ),
   WOOD(
      () -> Blocks.OAK_PLANKS,
      0.45F,
      0.33F,
      0.2F,
      0.0F,
      "oak_planks",
      "spruce_planks",
      "stripped_dark_oak_log",
      "dark_oak_slab",
      "oak_slab",
      "spruce_fence",
      "oak_planks",
      "stripped_spruce_log",
      "dark_oak_planks"
   ),
   BRICK(
      () -> Blocks.STONE_BRICKS,
      0.55F,
      0.52F,
      0.5F,
      0.0F,
      "cracked_stone_bricks",
      "cracked_stone_bricks",
      "stone_brick_slab",
      "cobblestone",
      "cobblestone",
      "stone_brick_wall",
      "gravel",
      "bricks",
      "cobblestone_slab"
   ),
   TERRACOTTA(
      () -> Blocks.TERRACOTTA,
      0.6F,
      0.38F,
      0.28F,
      0.0F,
      "terracotta",
      "terracotta",
      "terracotta",
      "clay",
      "brown_terracotta",
      "coarse_dirt",
      "gravel",
      "terracotta",
      "dirt"
   ),
   GRAVEL(
      () -> Blocks.GRAVEL,
      0.45F,
      0.42F,
      0.38F,
      0.5F,
      "cobblestone",
      "gravel",
      "gravel",
      "stone",
      "cobblestone_slab",
      "andesite",
      "coarse_dirt",
      "dirt",
      "gravel"
   ),
   WATER(() -> Blocks.GRAVEL, 0.8F, 0.85F, 0.9F, 0.0F, "gravel", "gravel", "gravel", "sand", "sand", "clay", "clay", "dirt", "gravel");

   private final Supplier<Block> particle;
   public final float r;
   public final float g;
   public final float b;
   public final float porosity;
   private final String[] debris;
   private List<BlockState> debrisStates;
   private static final GroundMaterial[] VALUES = values();

   public CraterModel.Soil soil() {
      return switch (this) {
         case STONE, DEEPSLATE, BRICK -> CraterModel.Soil.ROCK;
         case WATER, SNOW -> CraterModel.Soil.WET;
         default -> CraterModel.Soil.DRY;
      };
   }

   public GroundShock.Medium shockMedium() {
      return switch (this) {
         case STONE, DEEPSLATE, BRICK, TERRACOTTA -> GroundShock.Medium.ROCK;
         case WATER -> GroundShock.Medium.SATURATED;
         case SNOW, SAND, GRAVEL -> GroundShock.Medium.LOOSE;
         case DIRT, WOOD -> GroundShock.Medium.SOIL;
      };
   }

   private GroundMaterial(Supplier<Block> var3, float var4, float var5, float var6, float var7, String... var8) {
      this.particle = var3;
      this.r = var4;
      this.g = var5;
      this.b = var6;
      this.porosity = var7;
      this.debris = var8;
   }

   public BlockState particleBlock() {
      return this.particle.get().defaultBlockState();
   }

   public List<BlockState> debris() {
      if (this.debrisStates == null) {
         this.debrisStates = states(this.debris);
      }

      return this.debrisStates;
   }

   public boolean isWater() {
      return this == WATER;
   }

   public static GroundMaterial sample(Level var0, BlockPos var1) {
      if (!Terrain.ready(var0, var1)) {
         return GRAVEL;
      } else {
         GroundMaterial var2 = of(var0.getBlockState(var1.below()));
         GroundMaterial var3 = of(var0.getBlockState(var1));
         return var3 != null ? var3 : (var2 != null ? var2 : GRAVEL);
      }
   }

   @Nullable
   public static GroundMaterial of(BlockState var0) {
      if (var0.is(Blocks.WATER)) {
         return WATER;
      } else if (var0.is(BlockTags.TERRACOTTA) || var0.is(Blocks.CLAY)) {
         return TERRACOTTA;
      } else if (var0.is(BlockTags.STONE_BRICKS) || var0.is(Blocks.COBBLESTONE) || var0.is(Blocks.BRICKS) || var0.is(Blocks.MOSSY_COBBLESTONE)) {
         return BRICK;
      } else if (var0.is(BlockTags.PLANKS)
         || var0.is(BlockTags.LOGS)
         || var0.is(BlockTags.LEAVES)
         || var0.is(BlockTags.WOODEN_SLABS)) {
         return WOOD;
      } else if (var0.is(BlockTags.SNOW) || var0.is(BlockTags.ICE)) {
         return SNOW;
      } else if (var0.is(BlockTags.SAND) || var0.is(Blocks.SANDSTONE)) {
         return SAND;
      } else if (var0.is(Blocks.DEEPSLATE) || var0.is(Blocks.COBBLED_DEEPSLATE) || var0.is(Blocks.TUFF)) {
         return DEEPSLATE;
      } else if (var0.is(Blocks.GRAVEL)) {
         return GRAVEL;
      } else if (var0.is(BlockTags.BASE_STONE_OVERWORLD)) {
         return STONE;
      } else if (!var0.is(BlockTags.DIRT) && !var0.is(Blocks.GRASS_BLOCK)) {
         return var0.is(ModTags.NUKE_MASONRY) ? STONE : null;
      } else {
         return DIRT;
      }
   }

   public static List<BlockState> states(String... var0) {
      ArrayList var1 = new ArrayList();

      for (String var5 : var0) {
         ResourceLocation var6 = var5.contains(":") ? new ResourceLocation(var5) : new ResourceLocation(var5);
         BuiltInRegistries.BLOCK.getOptional(var6).ifPresent(var1x -> {
            BlockState var2 = var1x.defaultBlockState();
            if (var2.hasProperty(BlockStateProperties.SLAB_TYPE)) {
               var2 = (BlockState)var2.setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM);
            }

            var1.add(var2);
         });
      }

      return List.copyOf(var1);
   }

   public static GroundMaterial byId(int var0) {
      return var0 >= 0 && var0 < VALUES.length ? VALUES[var0] : GRAVEL;
   }
}
