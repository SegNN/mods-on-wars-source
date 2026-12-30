package com.flpv.mixin;

import com.flpv.client.heads.ClientHeads;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerInfo.class})
public class PlayerInfoHeadMixin {
   @Inject(
      method = {"getSkinLocation", "m_105337_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$head(CallbackInfoReturnable<ResourceLocation> var1) {
      PlayerInfo var2 = (PlayerInfo)(Object)this;
      var1.setReturnValue(ClientHeads.overlay(var2.getProfile().getId(), (ResourceLocation)var1.getReturnValue()));
   }
}
