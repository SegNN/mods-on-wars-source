package com.flpv.compat.c4;

import com.flpv.FLPV;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpzSafeZone;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.combat.FLPVCombatDamagePipeline;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVC4Blast {
   public static final float SIZE_FACTOR = 2.0F;
   public static final double RADIUS = 8.0;
   public static final double LETHAL_RADIUS = 4.0;
   public static final float EDGE_DAMAGE = 18.0F;
   private static volatile boolean inBlast;
   private static volatile long inBlastTick = Long.MIN_VALUE;
   public static final double VEHICLE_PUSH = 0.2;

   private FLPVC4Blast() {
   }

   public static boolean inBlast() {
      if (!inBlast) {
         return false;
      } else {
         MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
         if (var0 != null && var0.getTickCount() != inBlastTick) {
            inBlast = false;
            return false;
         } else {
            return true;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonate(Detonate var0) {
      if (!var0.getLevel().isClientSide() && inBlast()) {
         var0.getAffectedEntities().removeIf(var0x -> var0x instanceof LivingEntity && !(var0x instanceof ArmorStand));
      }
   }

   public static void beforeBlast(ServerPlayer var0) {
      inBlast = true;
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      inBlastTick = var1 == null ? Long.MIN_VALUE : var1.getTickCount();
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator()) {
         FLPVKnockState.markFinalDeath(var0.getUUID());
      }
   }

   public static void afterBlast(ServerLevel var0, Entity var1, Vec3 var2, ServerPlayer var3) {
      inBlast = false;

      try {
         LivingEntity var4 = null;
         if (var1 instanceof FLPVC4Charge var5 && !(var1 instanceof LivingEntity)) {
            var4 = FLPVC4Body.bodyOf(var1, var5);
         }

         sweep(var0, var1, var2, var3, var4);
      } catch (Throwable var6) {
         FLPV.LOGGER.error("The C4 blast sweep failed", var6);
      }
   }

   public static int sweep(ServerLevel var0, Entity var1, Vec3 var2, ServerPlayer var3, LivingEntity var4) {
      DamageSource var5 = var0.damageSources().explosion(var1, var3);
      AABB var6 = new AABB(var2, var2).inflate(8.0);
      int var7 = 0;

      for (LivingEntity var9 : var0.getEntitiesOfClass(LivingEntity.class, var6, var0x -> var0x.isAlive() && !var0x.isSpectator())) {
         if (!(var9 instanceof Player var10 && (var10.isCreative() || var10.isSpectator()))) {
            boolean var17 = var9 == var3 || var9 == var4;
            if (var17 || !var9.ignoreExplosion() && !FLPVSpawnZone.inZone(var9)) {
               double var11 = var9.position().add(0.0, var9.getBbHeight() * 0.5, 0.0).distanceTo(var2);
               if (!(var11 > 8.0) || var17) {
                  boolean var13 = !var17 && coveredFromBlast(var0, var2, var9);
                  if (!var17 && (var13 || !(var11 <= 4.0))) {
                     double var14 = var13 ? 0.0 : 4.0;
                     float var16 = (float)(18.0 * Math.max(0.0, 1.0 - Math.max(0.0, var11 - var14) / (8.0 - var14)));
                     if (var13) {
                        var16 *= 0.5F;
                     }

                     if (var16 > 0.05F && var9.hurt(var5, var16)) {
                        var7++;
                     }
                  } else {
                     kill(var9, var5);
                     var7++;
                  }
               }
            }
         }
      }

      return var7;
   }

   public static boolean coveredFromBlast(ServerLevel var0, Vec3 var1, LivingEntity var2) {
      Vec3 var3 = var1.add(0.0, 0.5, 0.0);
      if (!var0.getBlockState(BlockPos.containing(var3)).getCollisionShape(var0, BlockPos.containing(var3)).isEmpty()) {
         var3 = var1;
      }

      return blocked(var0, var3, var2.getEyePosition(), var2) && blocked(var0, var3, var2.position().add(0.0, var2.getBbHeight() * 0.5, 0.0), var2);
   }

   private static boolean blocked(ServerLevel var0, Vec3 var1, Vec3 var2, LivingEntity var3) {
      BlockHitResult var4 = var0.clip(new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, var3));
      return var4.getType() == Type.BLOCK && var4.getLocation().distanceTo(var2) > 0.6;
   }

   public static void kill(LivingEntity var0, DamageSource var1) {
      ServerPlayer var2 = var0 instanceof ServerPlayer var3 ? var3 : null;
      if (var2 != null) {
         FLPVKnockState.markFinalDeath(var2.getUUID());
      }

      var0.hurt(var1, 100000.0F);
      if (var2 == null && var0.isAlive()) {
         var0.kill();
      }

      if (var2 != null && var2.isAlive()) {
         boolean var4 = FLPVSpawnZone.inZone(var2) || FLPVKpzSafeZone.protects(var2, var1) || FLPVServerEvents.isSpawnProtected(var2.getUUID());
         if (!var4) {
            FLPVCombatDamagePipeline.killPlayerCleanly(var2, var1);
         }

         FLPVKnockState.clearFinalDeath(var2.getUUID());
      }
   }
}
