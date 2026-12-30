package com.flpv.server;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRpg7Backblast {
   public static final ResourceLocation RPG7 = new ResourceLocation("tacz", "rpg7");
   public static final double REACH = 5.0;

   private FLPVRpg7Backblast() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fire(GunFireEvent var0) {
      if (!var0.isCanceled() && var0.getLogicalSide().isServer()) {
         LivingEntity var1 = var0.getShooter();
         if (var1 != null && var1.level() instanceof ServerLevel var2) {
            try {
               IGun var5 = IGun.getIGunOrNull(var0.getGunItemStack());
               if (var5 == null || !RPG7.equals(var5.getGunId(var0.getGunItemStack()))) {
                  return;
               }
            } catch (Throwable var4) {
               return;
            }

            blast(var2, var1);
         }
      }
   }

   public static int blast(ServerLevel var0, LivingEntity var1) {
      Vec3 var2 = var1.getViewVector(1.0F);
      Vec3 var3 = var2.scale(-1.0);
      Vec3 var4 = var1.getEyePosition().add(var2.scale(-0.7)).add(0.0, -0.1, 0.0);

      for (int var5 = 0; var5 < 14; var5++) {
         double var6 = 1.5 + var0.random.nextDouble() * 3.5;
         Vec3 var8 = var4.add(var3.scale(var6));
         SimpleParticleType var9 = var5 % 3 == 0 ? ParticleTypes.FLAME : (var5 % 3 == 1 ? ParticleTypes.POOF : ParticleTypes.LARGE_SMOKE);

         for (ServerPlayer var11 : var0.players()) {
            if (var11 != var1 && var11.distanceToSqr(var8) < 16384.0) {
               var0.sendParticles(var11, var9, false, var8.x, var8.y, var8.z, 1, 0.1 + var6 * 0.08, 0.1 + var6 * 0.08, 0.1 + var6 * 0.08, 0.02);
            }
         }
      }

      int var13 = 0;
      AABB var14 = new AABB(var4, var4.add(var3.scale(5.0))).inflate(1.5);

      for (LivingEntity var15 : var0.getEntitiesOfClass(LivingEntity.class, var14, var1x -> var1x != var1 && var1x.isAlive())) {
         Vec3 var16 = var15.getBoundingBox().getCenter().subtract(var4);
         double var17 = var16.dot(var3);
         if (!(var17 < 0.0) && !(var17 > 5.0) && !(var16.subtract(var3.scale(var17)).length() > 0.8 + var17 * 0.3)) {
            float var12 = (float)(12.0 * (1.0 - var17 / 5.0)) + 2.0F;
            var15.hurt(var0.damageSources().explosion(var1, var1), var12);
            var15.setSecondsOnFire(2);
            var15.push(var3.x * 0.6, 0.2, var3.z * 0.6);
            var13++;
         }
      }

      return var13;
   }
}
