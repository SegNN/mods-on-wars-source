package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.blast.BlastBroadcast;
import com.flpv.vehicledmg.model.BlockPolicy;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import java.util.Map.Entry;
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
            // BlastBroadcast.onDetonate already forwards the vehicle flash to nearby clients.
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


}
