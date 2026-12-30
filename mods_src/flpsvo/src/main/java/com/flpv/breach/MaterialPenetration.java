package com.flpv.breach;

import com.flpv.gunsmith.FLPVRangeGun;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class MaterialPenetration {
   private static final String PENETRATION_COUNT_KEY = "flpv:penetration_count";
   private static final int MAX_PENETRATIONS_PER_BULLET = 6;
   private static final double STEP = 0.1;
   private static final double DOOR_THICKNESS = 0.1875;

   private MaterialPenetration() {
   }

   static boolean tryPenetrate(
      ServerLevel var0,
      EntityKineticBullet var1,
      BlockState var2,
      BlockPos var3,
      Vec3 var4,
      Direction var5,
      boolean var6,
      boolean var7,
      boolean var8,
      boolean var9
   ) {
      if (!(Boolean)BallisticBlockConfig.ENABLE_MATERIAL_PENETRATION.get() || var2.isAir() || BallisticBlockRules.isGlassTarget(var2)) {
         return false;
      } else if (FLPVRangeGun.isTarget(var2)) {
         return false;
      } else {
         CompoundTag var10 = var1.getPersistentData();
         int var11 = var10.getInt("flpv:penetration_count");
         if (var11 >= 6) {
            return false;
         } else {
            Vec3 var12 = var1.getDeltaMovement();
            if (var12.lengthSqr() < 1.0E-5) {
               var12 = new Vec3(var5.getStepX(), var5.getStepY(), var5.getStepZ());
            }

            var12 = var12.normalize();
            MaterialPenetration.PenetrationMaterial var13 = MaterialPenetration.PenetrationMaterial.classify(var2);
            boolean var14 = isDoorLike(var2);
            if (var13 == null && var14) {
               var13 = MaterialPenetration.PenetrationMaterial.WOOD;
            }

            if (var13 == null) {
               return false;
            } else {
               double var15 = (Double)BallisticBlockConfig.MAX_PENETRATION_DEPTH.get() * var13.configMultiplier() * caliberMultiplier(var1, var6, var7, var8);
               if (var15 <= 0.02) {
                  FLPVBreach.LOGGER.debug("[breach] {} stops the bullet: capability {} ({})", new Object[]{var2.getBlock(), var15, var13});
                  return false;
               } else {
                  MaterialPenetration.TraceResult var17 = var14 ? thinTrace(var4, var12, var5) : traceExit(var0, var4, var12, var13);
                  if (var17 != null && !(var17.depth > var15)) {
                     double var18 = Math.max(0.0, var17.depth);
                     double var20 = Math.max(0.05, 1.0 - (Double)BallisticBlockConfig.DAMAGE_LOSS_PER_BLOCK.get() * var13.lossScale() * var18);
                     double var22 = Math.max(0.08, 1.0 - (Double)BallisticBlockConfig.VELOCITY_LOSS_PER_BLOCK.get() * var13.lossScale() * var18);
                     if (var8) {
                        var20 = Math.min(1.0, var20 + 0.18);
                        var22 = Math.min(1.0, var22 + 0.16);
                     }

                     float var24 = TaczBulletDamageCompat.getStoredMultiplier(var1, "flpv:penetration_damage_multiplier");
                     float var25 = (float)Math.max(0.0, var24 * var20);
                     TaczBulletDamageCompat.storeMultiplierAndTryApply(var1, "flpv:penetration_damage_multiplier", var25);
                     var10.putInt("flpv:penetration_count", var11 + 1);
                     var1.setDeltaMovement(var1.getDeltaMovement().scale(var22));
                     var1.setPos(
                        var17.exit.x + var12.x * 0.035,
                        var17.exit.y + var12.y * 0.035,
                        var17.exit.z + var12.z * 0.035
                     );
                     if ((Boolean)BallisticBlockConfig.ENABLE_EXIT_DECALS.get() || (Boolean)BallisticBlockConfig.ENABLE_PENETRATION_PARTICLES.get()) {
                        Direction var26 = Direction.getNearest(var12.x, var12.y, var12.z);
                        ImpactFxNetwork.sendImpact(var0, var17.exit, var26, var2, var17.exitPos, var6, var7, var8, var9, false, true);
                     }

                     return true;
                  } else {
                     FLPVBreach.LOGGER
                        .debug(
                           "[breach] {} stops the bullet: {} deep, capability {} ({})",
                           new Object[]{var2.getBlock(), var17 == null ? "no exit" : var17.depth, var15, var13}
                        );
                     return false;
                  }
               }
            }
         }
      }
   }

   private static boolean isDoorLike(BlockState var0) {
      if (!(var0.getBlock() instanceof DoorBlock)
         && !(var0.getBlock() instanceof TrapDoorBlock)
         && !(var0.getBlock() instanceof FenceGateBlock)
         && !var0.is(BlockTags.DOORS)
         && !var0.is(BlockTags.TRAPDOORS)
         && !var0.is(BlockTags.FENCE_GATES)) {
         ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
         return (var2.contains("door") || var2.contains("hatch")) && !var2.contains("glass");
      } else {
         return true;
      }
   }

   private static MaterialPenetration.TraceResult thinTrace(Vec3 var0, Vec3 var1, Direction var2) {
      double var3 = Math.abs(var1.x * var2.getStepX() + var1.y * var2.getStepY() + var1.z * var2.getStepZ());
      double var5 = Math.min(1.0, 0.1875 / Math.max(0.25, var3));
      Vec3 var7 = var0.add(var1.scale(var5));
      return new MaterialPenetration.TraceResult(var7, BlockPos.containing(var0), var5);
   }

   private static MaterialPenetration.TraceResult traceExit(ServerLevel var0, Vec3 var1, Vec3 var2, MaterialPenetration.PenetrationMaterial var3) {
      double var4 = (Double)BallisticBlockConfig.MAX_PENETRATION_DEPTH.get();
      Vec3 var6 = var1.add(var2.scale(0.03));
      BlockPos var7 = BlockPos.containing(var6);
      double var8 = 0.0;
      boolean var10 = false;

      for (double var11 = 0.1; var11 <= var4 + 0.1; var11 += 0.1) {
         Vec3 var13 = var6.add(var2.scale(var11));
         BlockPos var14 = BlockPos.containing(var13);
         BlockState var15 = var0.getBlockState(var14);
         if (!var15.isAir() && !var15.getCollisionShape(var0, var14).isEmpty()) {
            var10 = true;
            var7 = var14;
            var8 = var11;
            MaterialPenetration.PenetrationMaterial var16 = MaterialPenetration.PenetrationMaterial.classify(var15);
            if (var16 == null) {
               return null;
            }

            if (var16.ordinal() > var3.ordinal()) {
               var3 = var16;
            }
         } else if (var10) {
            return new MaterialPenetration.TraceResult(var13, var7, Math.max(0.1, var8));
         }
      }

      return null;
   }

   private static double caliberMultiplier(EntityKineticBullet var0, boolean var1, boolean var2, boolean var3) {
      ResourceLocation var4 = var0.getAmmoId();
      ResourceLocation var5 = var0.getGunId();
      String var6 = var4 == null ? "" : var4.getPath().toLowerCase(Locale.ROOT);
      String var7 = var5 == null ? "" : var5.getPath().toLowerCase(Locale.ROOT);
      double var8 = 0.75;
      if (var6.contains("9mm") || var6.contains("45acp") || var7.contains("pistol")) {
         var8 = 0.45;
      } else if (var6.contains("556") || var6.contains("5_56") || var6.contains("5.56")) {
         var8 = 0.9;
      } else if (var6.contains("762") || var6.contains("7_62") || var6.contains("7.62") || var6.contains("308")) {
         var8 = 1.25;
      } else if (var6.contains("12g") || var1) {
         var8 = var6.contains("slug") ? 0.95 : 0.38;
      }

      if (var2 || var6.contains("50") || var6.contains("338")) {
         var8 *= 1.45;
      }

      if (var3 || var6.contains("ap") || var6.contains("fmj") || var6.contains("steel_core")) {
         var8 *= 1.45;
      }

      return var8;
   }

   private static enum PenetrationMaterial {
      WOOD,
      STONE,
      METAL,
      REINFORCED;

      static MaterialPenetration.PenetrationMaterial classify(BlockState var0) {
         ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
         SoundType var3 = var0.getSoundType();
         if (!var0.is(Blocks.OBSIDIAN)
            && !var0.is(Blocks.CRYING_OBSIDIAN)
            && !var0.is(Blocks.REINFORCED_DEEPSLATE)
            && !var0.is(Blocks.NETHERITE_BLOCK)
            && !var2.contains("reinforced")
            && !var2.contains("armored")
            && !var2.contains("armoured")
            && !var2.contains("vault")
            && !var2.contains("blast")
            && !var2.contains("obsidian")) {
            ImpactMaterial var4 = ImpactMaterial.classify(var0);
            if (var4 == ImpactMaterial.METAL) {
               return METAL;
            } else if (var4 == ImpactMaterial.WOOD
               || var0.is(BlockTags.PLANKS)
               || var0.is(BlockTags.LOGS)
               || var0.is(BlockTags.FENCES)
               || var3 == SoundType.WOOD
               || var2.contains("crate")) {
               return WOOD;
            } else {
               return var4 != ImpactMaterial.STONE
                     && !var0.is(BlockTags.WALLS)
                     && var3 != SoundType.STONE
                     && var3 != SoundType.DEEPSLATE
                     && !var2.contains("stone")
                     && !var2.contains("concrete")
                     && !var2.contains("brick")
                     && !var2.contains("terracotta")
                     && !var2.contains("wall")
                     && !var2.contains("deepslate")
                  ? null
                  : STONE;
            }
         } else {
            return REINFORCED;
         }
      }

      double configMultiplier() {
         return switch (this) {
            case WOOD -> BallisticBlockConfig.WOOD_PENETRATION_MULTIPLIER.get();
            case STONE -> BallisticBlockConfig.STONE_PENETRATION_MULTIPLIER.get();
            case METAL -> BallisticBlockConfig.METAL_PENETRATION_MULTIPLIER.get();
            case REINFORCED -> BallisticBlockConfig.REINFORCED_PENETRATION_MULTIPLIER.get();
         };
      }

      double lossScale() {
         return switch (this) {
            case WOOD -> 0.65;
            case STONE -> 1.0;
            case METAL -> 1.65;
            case REINFORCED -> 3.0;
         };
      }
   }

   private record TraceResult(Vec3 exit, BlockPos exitPos, double depth) {
   }
}
