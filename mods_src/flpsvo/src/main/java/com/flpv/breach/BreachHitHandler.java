package com.flpv.breach;

import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class BreachHitHandler {
   private BreachHitHandler() {
   }

   @SubscribeEvent
   public static void onAmmoHitBlock(AmmoHitBlockEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var1) {
         BlockHitResult var8 = var0.getHitResult();
         BallisticBlockTarget var3 = BallisticBlockTarget.fromHit(var1, var8.getBlockPos(), var0.getState());
         boolean var4 = BulletDamageCalculator.isShotgunImpact(var0.getAmmo(), var8.getLocation());
         boolean var5 = BulletDamageCalculator.isHighCaliber(var0.getAmmo());
         boolean var6 = BulletDamageCalculator.isArmorPiercing(var0.getAmmo());
         boolean var7 = BulletDamageCalculator.isAutomaticWeapon(var0.getAmmo());
         ImpactFxNetwork.sendImpact(var1, var8.getLocation(), var8.getDirection(), var3.hitState(), var3.hitPos(), var4, var5, var6, var7, false);
         if (MaterialPenetration.tryPenetrate(var1, var0.getAmmo(), var3.hitState(), var3.hitPos(), var8.getLocation(), var8.getDirection(), var4, var5, var6, var7)) {
            var0.setCanceled(true);
         }
      }
   }
}
