package com.flpv.breach;

import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

final class BallisticBlockRules {
   private BallisticBlockRules() {
   }

   static boolean isDamageable(BlockState var0) {
      if (var0.isAir() || matchesBlockList(var0, (List<? extends String>)BallisticBlockConfig.BLOCK_BLACKLIST.get())) {
         return false;
      } else {
         return BallisticBlockConfig.USE_WHITELIST.get()
            ? matchesBlockList(var0, (List<? extends String>)BallisticBlockConfig.BLOCK_WHITELIST.get())
            : isDoorLike(var0) || isGlassTarget(var0) || matchesBlockList(var0, (List<? extends String>)BallisticBlockConfig.BLOCK_WHITELIST.get());
      }
   }

   static boolean isGlassTarget(BlockState var0) {
      return getGlassKind(var0) != BallisticBlockRules.GlassKind.NONE;
   }

   static double getMaxHp(BlockState var0) {
      OptionalDouble var1 = findConfiguredDouble(var0, (List<? extends String>)BallisticBlockConfig.BLOCK_HP_OVERRIDES.get());
      if (var1.isPresent()) {
         return Math.max(var1.getAsDouble(), 1.0);
      } else {
         BallisticBlockRules.GlassKind var2 = getGlassKind(var0);
         if (var2 == BallisticBlockRules.GlassKind.TINTED) {
            return (Double)BallisticBlockConfig.TINTED_GLASS_HP.get();
         } else if (var2 == BallisticBlockRules.GlassKind.PANE) {
            return (Double)BallisticBlockConfig.GLASS_PANE_HP.get();
         } else if (var2 == BallisticBlockRules.GlassKind.BLOCK) {
            return (Double)BallisticBlockConfig.GLASS_BLOCK_HP.get();
         } else {
            ResourceLocation var3 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
            String var4 = var3 == null ? "" : var3.getPath().toLowerCase(Locale.ROOT);
            if (var0.is(Blocks.IRON_DOOR)) {
               return (Double)BallisticBlockConfig.IRON_DOOR_HP.get();
            } else if (var0.is(Blocks.IRON_TRAPDOOR)) {
               return (Double)BallisticBlockConfig.IRON_TRAPDOOR_HP.get();
            } else if (var0.is(BlockTags.WOODEN_DOORS)) {
               return (Double)BallisticBlockConfig.WOODEN_DOOR_HP.get();
            } else if (var0.is(BlockTags.WOODEN_TRAPDOORS)) {
               return (Double)BallisticBlockConfig.WOODEN_TRAPDOOR_HP.get();
            } else {
               return var4.contains("glass") ? (Double)BallisticBlockConfig.GLASS_DOOR_HP.get() : (Double)BallisticBlockConfig.OTHER_SUPPORTED_BLOCK_HP.get();
            }
         }
      }
   }

   static double getConfiguredMultiplier(ResourceLocation var0, List<? extends String> var1, double var2) {
      if (var0 == null) {
         return var2;
      } else {
         for (String var5 : var1) {
            BallisticBlockRules.ParsedAssignment var6 = BallisticBlockRules.ParsedAssignment.parse(var5);
            if (var6 != null && !var6.tag()) {
               ResourceLocation var7 = ResourceLocation.tryParse(var6.key());
               if (var0.equals(var7)) {
                  return var6.value();
               }
            }
         }

         return var2;
      }
   }

   private static boolean isDoorLike(BlockState var0) {
      Block var1 = var0.getBlock();
      if (var1 instanceof DoorBlock || var1 instanceof TrapDoorBlock) {
         return true;
      } else if (!var0.is(BlockTags.DOORS) && !var0.is(BlockTags.TRAPDOORS)) {
         ResourceLocation var2 = ForgeRegistries.BLOCKS.getKey(var1);
         if (var2 == null) {
            return false;
         } else {
            String var3 = var2.getPath().toLowerCase(Locale.ROOT);
            return var3.contains("door") || var3.contains("trapdoor") || var3.contains("glass_door") || var3.contains("glass_trapdoor");
         }
      } else {
         return true;
      }
   }

   private static BallisticBlockRules.GlassKind getGlassKind(BlockState var0) {
      Block var1 = var0.getBlock();
      ResourceLocation var2 = ForgeRegistries.BLOCKS.getKey(var1);
      String var3 = var2 == null ? "" : var2.getPath().toLowerCase(Locale.ROOT);
      if (var1 instanceof TintedGlassBlock || var0.is(Blocks.TINTED_GLASS)) {
         return BallisticBlockRules.GlassKind.TINTED;
      } else if (var1 instanceof StainedGlassPaneBlock || var3.equals("glass_pane") || var3.endsWith("_glass_pane")) {
         return BallisticBlockRules.GlassKind.PANE;
      } else {
         return !(var1 instanceof GlassBlock) && !(var1 instanceof StainedGlassBlock) && !var3.equals("glass") && !var3.endsWith("_stained_glass")
            ? BallisticBlockRules.GlassKind.NONE
            : BallisticBlockRules.GlassKind.BLOCK;
      }
   }

   private static OptionalDouble findConfiguredDouble(BlockState var0, List<? extends String> var1) {
      for (String var3 : var1) {
         BallisticBlockRules.ParsedAssignment var4 = BallisticBlockRules.ParsedAssignment.parse(var3);
         if (var4 != null && var4.matches(var0)) {
            return OptionalDouble.of(var4.value());
         }
      }

      return OptionalDouble.empty();
   }

   private static boolean matchesBlockList(BlockState var0, List<? extends String> var1) {
      for (String var3 : var1) {
         BallisticBlockRules.ParsedTarget var4 = BallisticBlockRules.ParsedTarget.parse(var3);
         if (var4 != null && var4.matches(var0)) {
            return true;
         }
      }

      return false;
   }

   private static enum GlassKind {
      NONE,
      BLOCK,
      PANE,
      TINTED;
   }

   private record ParsedAssignment(boolean tag, String key, double value) {
      static BallisticBlockRules.ParsedAssignment parse(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String[] var1 = var0.trim().split("=", 2);
            if (var1.length != 2) {
               return null;
            } else {
               BallisticBlockRules.ParsedTarget var2 = BallisticBlockRules.ParsedTarget.parse(var1[0]);
               if (var2 == null) {
                  return null;
               } else {
                  try {
                     double var3 = Double.parseDouble(var1[1].trim());
                     return !Double.isFinite(var3) ? null : new BallisticBlockRules.ParsedAssignment(var2.tag(), var2.key(), var3);
                  } catch (NumberFormatException var5) {
                     return null;
                  }
               }
            }
         }
      }

      boolean matches(BlockState var1) {
         return new BallisticBlockRules.ParsedTarget(this.tag, this.key).matches(var1);
      }
   }

   private record ParsedTarget(boolean tag, String key) {
      static BallisticBlockRules.ParsedTarget parse(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.trim();
            if (var1.isEmpty()) {
               return null;
            } else {
               boolean var2 = var1.startsWith("#");
               String var3 = var2 ? var1.substring(1) : var1;
               return var3.isEmpty() ? null : new BallisticBlockRules.ParsedTarget(var2, var3);
            }
         }
      }

      boolean matches(BlockState var1) {
         ResourceLocation var2 = ResourceLocation.tryParse(this.key);
         if (var2 == null) {
            return false;
         } else {
            return this.tag ? var1.is(TagKey.create(Registries.BLOCK, var2)) : var1.is((Block)ForgeRegistries.BLOCKS.getValue(var2));
         }
      }
   }
}
