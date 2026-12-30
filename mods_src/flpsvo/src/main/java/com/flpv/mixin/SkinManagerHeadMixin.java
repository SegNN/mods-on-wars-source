package com.flpv.mixin;

import com.flpv.client.heads.ClientHeads;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SkinManager.class})
public class SkinManagerHeadMixin {
   @Inject(
      method = {"getInsecureSkinLocation", "m_240306_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$head(GameProfile var1, CallbackInfoReturnable<ResourceLocation> var2) {
      var2.setReturnValue(ClientHeads.overlay(var1 == null ? null : var1.getId(), (ResourceLocation)var2.getReturnValue()));
   }
}
