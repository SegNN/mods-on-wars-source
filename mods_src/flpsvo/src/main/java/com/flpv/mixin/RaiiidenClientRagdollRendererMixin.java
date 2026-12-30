package com.flpv.mixin;

import com.flpv.ragdoll.client.RagdollSkinHelper;
import com.flpv.ragdoll.client.RagdollWear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.client.ClientRagdollRenderer"},
   remap = false
)
public class RaiiidenClientRagdollRendererMixin {
   @ModifyVariable(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false
   )
   private static ResourceLocation flpv$modifyTexture(
      ResourceLocation var0,
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      double var4,
      RagdollTransform var6,
      RagdollTransform var7,
      RagdollTransform var8,
      RagdollTransform var9,
      RagdollTransform var10,
      RagdollTransform var11,
      ResourceLocation var12,
      boolean var13,
      ItemStack var14,
      ItemStack var15,
      ItemStack var16,
      ItemStack var17,
      AbstractClientPlayer var18,
      float var19,
      Object var20,
      List var21
   ) {
      ResourceLocation var22 = RagdollWear.skin();
      if (var22 != null) {
         return var22;
      } else {
         if (var20 instanceof Entity var23) {
            Object var24 = null;
            Object var25 = null;
            if (var20 instanceof CorpseEntity var26) {
               var24 = var26.getOwnerUUID();
               var25 = var26.getDisplayName().getString();
            } else {
               var24 = var23.getUUID();
               var25 = var23.getDisplayName().getString();
            }

            ResourceLocation var30 = RagdollSkinHelper.getSkin((UUID)var24, (String)var25);
            if (var30 != null) {
               return var30;
            }
         } else if (var18 != null) {
            ResourceLocation var28 = RagdollSkinHelper.getSkin(var18.getUUID(), var18.getScoreboardName());
            if (var28 != null) {
               return var28;
            }
         }

         return var0;
      }
   }

   @ModifyVariable(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false,
      require = 0
   )
   private static boolean flpv$slimBody(boolean var0) {
      return RagdollWear.slim(var0);
   }
}
