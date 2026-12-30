package com.flpv.mixin;

import com.flpv.ragdoll.client.RagdollWear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.RagdollTransform;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.api.RagdollRenderApi"},
   remap = false
)
public class RaiiidenRagdollApiMixin {
   private static final String BODY = "renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I[Lcom/raiiiden/ragdollified/RagdollTransform;Ljava/util/UUID;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Ljava/util/List;)V";

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I[Lcom/raiiiden/ragdollified/RagdollTransform;Ljava/util/UUID;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Ljava/util/List;)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$corpseOpen(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      RagdollTransform[] var3,
      UUID var4,
      ItemStack var5,
      ItemStack var6,
      ItemStack var7,
      ItemStack var8,
      Object var9,
      List<?> var10,
      CallbackInfo var11
   ) {
      RagdollWear.open(var9, var4, var5, var6, var7, var8, var10);
   }

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I[Lcom/raiiiden/ragdollified/RagdollTransform;Ljava/util/UUID;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Ljava/util/List;)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$corpseClose(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      RagdollTransform[] var3,
      UUID var4,
      ItemStack var5,
      ItemStack var6,
      ItemStack var7,
      ItemStack var8,
      Object var9,
      List<?> var10,
      CallbackInfo var11
   ) {
      RagdollWear.close();
   }
}
