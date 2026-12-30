package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.blast.BlastBroadcast;
import com.flpv.vehicledmg.model.BlockPolicy;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import java.util.Map.Entry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public final class VehicleBlast {
   private VehicleBlast() {
   }

   public static boolean perform(
      ServerLevel var0, double var1, double var3, double var5, float var7, boolean var8, VehicleLifecycle.WreckBlast var9, boolean var10
   ) {
      if (var7 <= 0.0F) {
         return false;
      } else {
         VehicleDamageConfig var11 = VehicleDamageSettings.get();
         boolean var12 = var9 != null && BlockPolicy.wreckBlastBreaksBlocks(var11.blocks, var9.spec);
         VehicleLifecycle.pushBlast(var9);
         BlastBroadcast.vehicleDepth++;

         try {
            if (var12) {
               var0.explode(null, var1, var3, var5, var7, var8, ExplosionInteraction.TNT);
               if (!var10) {
                  VehicleBlastSound.play(var0, var1, var3, var5, var7, true);
               }

               return true;
            }

            Explosion var13 = new Explosion(var0, null, null, null, var1, var3, var5, var7, false, BlockInteraction.KEEP);
            if (ForgeEventFactory.onExplosionStart(var0, var13)) {
               return false;
            }

            var13.explode();
            var13.clearToBlow();
            knockback(var13);
            particles(var0, var1, var3, var5, var7);
         } catch (Throwable var18) {
            FLPV.LOGGER.warn("[VehicleDamage] vehicle blast failed", var18);
            return false;
         } finally {
            VehicleLifecycle.popBlast();
            BlastBroadcast.vehicleDepth--;
         }

         if (!var10) {
            VehicleBlastSound.play(var0, var1, var3, var5, var7, false);
         }

         return true;
      }
   }

   private static void knockback(Explosion var0) {
      for (Entry var2 : var0.getHitPlayers().entrySet()) {
         if (var2.getKey() instanceof ServerPlayer var3) {
            var3.setDeltaMovement(var3.getDeltaMovement().add((Vec3)var2.getValue()));
            var3.hurtMarked = true;
         }
      }
   }

   private static void particles(ServerLevel var0, double var1, double var3, double var5, float var7) {
      double var8 = Math.min(160.0, Math.max(48.0, VehicleDamageSettings.get().sound.maxDistance));
      double var10 = var8 * var8;
      int var12 = Math.min(40, 10 + (int)(var7 * 4.0F));
      int var13 = Math.min(24, 6 + (int)(var7 * 2.0F));

      for (ServerPlayer var15 : var0.players()) {
         double var16 = var15.getX() - var1;
         double var18 = var15.getY() - var3;
         double var20 = var15.getZ() - var5;
         double var22 = var16 * var16 + var18 * var18 + var20 * var20;
         if (!(var22 > var10)) {
            boolean var24 = var22 > 1024.0;
            var0.sendParticles(var15, var7 >= 2.0F ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, var24, var1, var3, var5, 1, 0.0, 0.0, 0.0, 0.0);
            var0.sendParticles(var15, ParticleTypes.FLAME, var24, var1, var3 + 0.5, var5, var12, 0.6, 0.4, 0.6, 0.07);
            var0.sendParticles(var15, ParticleTypes.LARGE_SMOKE, var24, var1, var3 + 0.7, var5, var13, 0.8, 0.5, 0.8, 0.03);
         }
      }
   }
}
