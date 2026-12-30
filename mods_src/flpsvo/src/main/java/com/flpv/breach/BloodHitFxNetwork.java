package com.flpv.breach;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

final class BloodHitFxNetwork {
   private static final double SEND_RADIUS = 48.0;

   private BloodHitFxNetwork() {
   }

   static void send(
      ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3, boolean var4, boolean var5, boolean var6, boolean var7, boolean var8, float var9, float var10
   ) {
      if ((Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()
         && (
            (Boolean)BallisticBlockConfig.ENABLE_BLOOD_MIST.get()
               || (Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get()
               || (Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()
         )) {
         if (BreachBudget.allow(var0, 3)) {
            Vec3 var11 = var3.lengthSqr() < 0.001 ? var1.getLookAngle() : var3.normalize();
            BloodHitFxPacket var12 = new BloodHitFxPacket(
               var2.x,
               var2.y,
               var2.z,
               var11.x,
               var11.y,
               var11.z,
               var1.getId(),
               var4,
               var5,
               var6,
               var7,
               var8,
               var9,
               var10
            );
            BreachNetwork.CHANNEL.send(PacketDistributor.NEAR.with(TargetPoint.p(var2.x, var2.y, var2.z, 48.0, var0.dimension())), var12);
         }
      }
   }
}
