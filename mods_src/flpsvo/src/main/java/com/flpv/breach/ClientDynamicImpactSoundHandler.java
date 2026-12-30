package com.flpv.breach;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientDynamicImpactSoundHandler {
   private ClientDynamicImpactSoundHandler() {
   }

   public static void playBlockImpact(ImpactFxPacket var0, ImpactMaterial var1) {
   }

   public static void playArmorImpact(ArmorHitFxPacket var0) {
   }

   public static boolean enabled() {
      return true;
   }
}
