package com.flpv.mixin;

import com.flpv.server.admin.FLPVVanish;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerList.class})
public class VanishJoinLineMixin {
   @Inject(
      method = {"broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", "m_240416_(Lnet/minecraft/network/chat/Component;Z)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$hideVanishedLine(Component var1, boolean var2, CallbackInfo var3) {
      if (FLPVVanish.hidesSystemLine(var1)) {
         var3.cancel();
      }
   }
}
