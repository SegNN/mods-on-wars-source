package com.flpv.mixin;

import com.flpv.blood.client.BodyHolesClient;
import com.flpv.ragdoll.client.RagdollSkinHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollifiedpc.client.CorpseRenderer"},
   remap = false
)
public class RaiiidenCorpseRendererMixin {
   @Inject(
      method = {"getTextureLocation(Lcom/raiiiden/ragdollifiedpc/entity/CorpseEntity;)Lnet/minecraft/resources/ResourceLocation;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$resolveCorpseSkin(CorpseEntity var1, CallbackInfoReturnable<ResourceLocation> var2) {
      if (var1 != null && var1.getOwnerUUID() != null) {
         ResourceLocation var3 = RagdollSkinHelper.getSkin(var1.getOwnerUUID(), null);
         if (var3 != null) {
            var2.setReturnValue(var3);
         }
      }
   }

   @Inject(
      method = {"render(Lcom/raiiiden/ragdollifiedpc/entity/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", "m_7392_(Lcom/raiiiden/ragdollifiedpc/entity/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$holesOf(CorpseEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6, CallbackInfo var7) {
      BodyHolesClient.corpse(var1.getId());
   }

   @Inject(
      method = {"render(Lcom/raiiiden/ragdollifiedpc/entity/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", "m_7392_(Lcom/raiiiden/ragdollifiedpc/entity/CorpseEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private void flpv$holesDone(CorpseEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6, CallbackInfo var7) {
      BodyHolesClient.corpse(-1);
   }
}
