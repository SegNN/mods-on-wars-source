package com.flpv.inbound.target;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.util.Terrain;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class TargetPicker {
   private static final double SEGMENT = 16.0;

   private TargetPicker() {
   }

   @Nullable
   public static TargetPicker.Pick pick(Level var0, Entity var1, Vec3 var2, Vec3 var3, double var4) {
      Vec3 var6 = var2.add(var3.scale(var4));
      BlockHitResult var7 = var0.clip(new ClipContext(var2, Terrain.readyUntil(var0, var2, var6), Block.OUTLINE, Fluid.ANY, var1));
      Vec3 var8 = null;
      SubLevelAccess var9 = null;
      if (var7.getType() != Type.MISS) {
         var9 = SubLevels.containing(var0, var7.getLocation());
         var8 = var9 != null ? SubLevels.toWorld(var0, var7.getLocation()) : var7.getLocation();
      }

      Vec3 var10 = var8 != null ? var8 : var6;
      EntityHitResult var11 = entityAlong(var0, var1, var2, var10);
      if (var11 != null) {
         Entity var16 = var11.getEntity();
         TargetPicker.Kind var18 = var16 instanceof Player ? TargetPicker.Kind.PLAYER : TargetPicker.Kind.ENTITY;
         return new TargetPicker.Pick(Target.OfEntity.of(var16, var11.getLocation()), var11.getLocation(), var18, var16.getDisplayName(), var16);
      } else if (var8 != null) {
         if (var9 != null) {
            return new TargetPicker.Pick(new Target.OfSubLevel(var7.getLocation()), var8, TargetPicker.Kind.AIRCRAFT, SubLevels.describe(var9), (Entity)null);
         } else {
            BlockPos var15 = var7.getBlockPos();
            MutableComponent var17 = var0.getBlockState(var15).getBlock().getName();
            return new TargetPicker.Pick(new Target.Point(var8), var8, TargetPicker.Kind.BLOCK, var17, (Entity)null);
         }
      } else {
         BlockPos var12 = BlockPos.containing(var6);
         Terrain.Surface var13 = Terrain.estimate(var0, Types.MOTION_BLOCKING, var12.getX(), var12.getZ(), Terrain.Allowed.CHUNK);
         if (!var13.known()) {
            return null;
         } else {
            Vec3 var14 = new Vec3(var12.getX() + 0.5, var13.y(), var12.getZ() + 0.5);
            return new TargetPicker.Pick(new Target.Point(var14), var14, TargetPicker.Kind.SURFACE, Component.translatable("inbound.target.surface"), (Entity)null);
         }
      }
   }

   @Nullable
   private static EntityHitResult entityAlong(Level var0, Entity var1, Vec3 var2, Vec3 var3) {
      Predicate<Entity> var4 = aimable(var1);
      double var5 = var2.distanceTo(var3);
      if (var5 < 0.001) {
         return null;
      } else {
         Vec3 var7 = var3.subtract(var2).scale(1.0 / var5);
         Entity var8 = null;
         Vec3 var9 = null;
         double var10 = Double.MAX_VALUE;

         for (double var12 = 0.0; var12 < var5 && (var8 == null || !(var12 > var10 + 16.0)); var12 += 16.0) {
            Vec3 var14 = var2.add(var7.scale(var12));
            Vec3 var15 = var2.add(var7.scale(Math.min(var5, var12 + 16.0)));

            for (Entity var17 : var0.getEntities(var1, new AABB(var14, var15).inflate(2.0), var4)) {
               AABB var18 = var17.getBoundingBox().inflate(var17.getPickRadius() + 0.1);
               Vec3 var19 = var18.contains(var2) ? var2 : (Vec3)var18.clip(var2, var3).orElse(null);
               if (var19 != null) {
                  double var20 = var2.distanceTo(var19);
                  if (var20 < var10) {
                     var10 = var20;
                     var8 = var17;
                     var9 = var19;
                  }
               }
            }
         }

         return var8 == null ? null : new EntityHitResult(var8, var9);
      }
   }

   public static Predicate<Entity> aimable(Entity var0) {
      Entity var1 = var0.getRootVehicle();
      return var2 -> var2.isAlive()
         && !var2.isSpectator()
         && var2 != var0
         && var2.getRootVehicle() != var1
         && !(var2 instanceof StrikeProjectile)
         && !var2.getType().is(ModTags.AIM_IGNORE);
   }

   public static enum Kind {
      BLOCK,
      ENTITY,
      PLAYER,
      AIRCRAFT,
      SURFACE;
   }

   public record Pick(Target target, Vec3 point, TargetPicker.Kind kind, Component label, @Nullable Entity entity) {
   }
}
