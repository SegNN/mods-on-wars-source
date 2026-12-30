package com.flpv.compat.parcool;

import com.alrex.parcool.api.stamina.AbstractLocalStamina;
import com.alrex.parcool.common.Parkourability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FLPVParCoolClient {
   private FLPVParCoolClient() {
   }

   static void accept(FLPVParCoolS2CPacket var0) {
      if (var0.kind() == 2) {
         FLPVClingBlacklist.acceptFromServer(var0.blocks(), var0.message());
      } else if (var0.kind() == 1) {
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 != null) {
            Parkourability var2 = Parkourability.get(var1);
            if (var2 != null && var2.getStamina() instanceof AbstractLocalStamina var3) {
               if (var0.exhausted() && !var3.isExhausted()) {
                  var3.consume(var3.value() + 1.0);
               } else if (var3.value() > var0.value()) {
                  var3.setValue(var0.value());
               }
            }
         }
      }
   }
}
