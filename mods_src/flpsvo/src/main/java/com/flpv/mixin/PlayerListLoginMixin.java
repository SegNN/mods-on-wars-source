package com.flpv.mixin;

import com.flpv.server.moderation.FLPVModeration;
import com.mojang.authlib.GameProfile;
import java.net.SocketAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerList.class})
public class PlayerListLoginMixin {
   @Inject(
      method = {"canPlayerLogin(Ljava/net/SocketAddress;Lcom/mojang/authlib/GameProfile;)Lnet/minecraft/network/chat/Component;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$banCheck(SocketAddress var1, GameProfile var2, CallbackInfoReturnable<Component> var3) {
      flpv$refuse(var2, var3);
   }

   @Inject(
      method = {"m_6418_(Ljava/net/SocketAddress;Lcom/mojang/authlib/GameProfile;)Lnet/minecraft/network/chat/Component;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("SRG method name is required in production when no refmap is loaded.")
   private void flpv$banCheckSrg(SocketAddress var1, GameProfile var2, CallbackInfoReturnable<Component> var3) {
      flpv$refuse(var2, var3);
   }

   private static void flpv$refuse(GameProfile var0, CallbackInfoReturnable<Component> var1) {
      Component var2 = FLPVModeration.loginRefusal(var0);
      if (var2 != null) {
         var1.setReturnValue(var2);
      }
   }
}
