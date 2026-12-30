package com.flpv.mixin;

import com.flpv.server.FLPVPatience;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerList.class})
public abstract class DeadTwinMixin {
   @Inject(
      method = {"getPlayerForLogin", "m_215624_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$back(GameProfile var1, CallbackInfoReturnable<ServerPlayer> var2) {
      FLPVPatience.back((PlayerList)(Object)this, var1);
   }
}
