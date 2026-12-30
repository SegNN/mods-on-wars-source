package com.flpv.breach;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

final class ArmorHitFxNetwork {
   private static final double SEND_RADIUS = 48.0;

   private ArmorHitFxNetwork() {
   }

   static void send(ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3, boolean var4, boolean var5, boolean var6, boolean var7, boolean var8, boolean var9) {
      if ((Boolean)BallisticBlockConfig.ENABLE_ARMOR_HIT_EFFECTS.get() && BreachBudget.allow(var0, 2)) {
         Vec3 var10 = var3.lengthSqr() < 0.001 ? new Vec3(0.0, 1.0, 0.0) : var3.normalize();
         ArmorHitFxPacket var11 = new ArmorHitFxPacket(
            var2.x, var2.y, var2.z, var10.x, var10.y, var10.z, var1.getId(), var4, var5, var6, var7, var8, var9
         );
         BreachNetwork.CHANNEL.send(PacketDistributor.NEAR.with(TargetPoint.p(var2.x, var2.y, var2.z, 48.0, var0.dimension())), var11);
      }
   }
}
