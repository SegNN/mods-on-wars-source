package com.flpv.mixin;

import com.flpv.client.FLPVClientData;
import com.flpv.client.heads.ClientHeads;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractClientPlayer.class})
public class AbstractClientPlayerMixin {
   private static final Map<String, ResourceLocation> UNIFORM_LOCATIONS = new ConcurrentHashMap<>();

   @Inject(
      method = {"getSkinTextureLocation", "m_108560_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetSkinTextureLocation(CallbackInfoReturnable<ResourceLocation> var1) {
      AbstractClientPlayer var2 = (AbstractClientPlayer)(Object)this;
      UUID var3 = var2.getUUID();
      String var4 = FLPVClientData.getUniform(var3);
      if (var4 != null && !var4.isEmpty()) {
         var1.setReturnValue(ClientHeads.overlay(var3, uniformLocation(var4)));
      }
   }

   @Inject(
      method = {"getSkinTextureLocation", "m_108560_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$head(CallbackInfoReturnable<ResourceLocation> var1) {
      var1.setReturnValue(ClientHeads.overlay(((AbstractClientPlayer)(Object)this).getUUID(), (ResourceLocation)var1.getReturnValue()));
   }

   private static ResourceLocation uniformLocation(String var0) {
      return UNIFORM_LOCATIONS.computeIfAbsent(var0, var0x -> new ResourceLocation("flpv", "textures/entity/" + var0x + ".png"));
   }

   @Inject(
      method = {"getCloakTextureLocation", "m_108561_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetCloakTextureLocation(CallbackInfoReturnable<ResourceLocation> var1) {
      AbstractClientPlayer var2 = (AbstractClientPlayer)(Object)this;
      UUID var3 = var2.getUUID();
      String var4 = FLPVClientData.getUniform(var3);
      if (var4 != null && !var4.isEmpty()) {
         var1.setReturnValue(null);
      }
   }

   @Inject(
      method = {"getModelName", "m_108564_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetModelName(CallbackInfoReturnable<String> var1) {
      AbstractClientPlayer var2 = (AbstractClientPlayer)(Object)this;
      UUID var3 = var2.getUUID();
      String var4 = FLPVClientData.getUniform(var3);
      if (var4 != null && !var4.isEmpty()) {
         var1.setReturnValue(FLPVClientData.slimUniform(var4) ? "slim" : "default");
      }
   }
}
