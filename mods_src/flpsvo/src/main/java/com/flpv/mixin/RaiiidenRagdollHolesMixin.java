package com.flpv.mixin;

import com.flpv.blood.client.BodyHolesClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.RagdollTransform;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.client.ClientRagdollRenderer"},
   remap = false
)
public class RaiiidenRagdollHolesMixin {
   private static final String BODY = "renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V";

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$holesBegin(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      double var3,
      RagdollTransform var5,
      RagdollTransform var6,
      RagdollTransform var7,
      RagdollTransform var8,
      RagdollTransform var9,
      RagdollTransform var10,
      ResourceLocation var11,
      boolean var12,
      ItemStack var13,
      ItemStack var14,
      ItemStack var15,
      ItemStack var16,
      AbstractClientPlayer var17,
      float var18,
      Object var19,
      List<?> var20,
      CallbackInfo var21
   ) {
      int var22 = BodyHolesClient.corpse();
      int var23 = var22 >= 0 ? var22 : (var19 instanceof Entity var24 ? var24.getId() : (var17 != null ? var17.getId() : -1));
      BodyHolesClient.ragdollBegin(var3 > 1600.0 ? -1 : var23, var2);
   }

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$holesEnd(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      double var3,
      RagdollTransform var5,
      RagdollTransform var6,
      RagdollTransform var7,
      RagdollTransform var8,
      RagdollTransform var9,
      RagdollTransform var10,
      ResourceLocation var11,
      boolean var12,
      ItemStack var13,
      ItemStack var14,
      ItemStack var15,
      ItemStack var16,
      AbstractClientPlayer var17,
      float var18,
      Object var19,
      List<?> var20,
      CallbackInfo var21
   ) {
      BodyHolesClient.ragdollEnd(var1);
   }

   @Inject(
      method = {"renderHumanoidPartPhysics(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/model/geom/ModelPart;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;ILcom/raiiiden/ragdollified/RagdollPart;Lcom/raiiiden/ragdollified/client/ClientRagdollRenderer$HumanoidScale;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/geom/ModelPart;m_104301_(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",
         shift = Shift.AFTER
      )},
      remap = false,
      require = 0
   )
   private static void flpv$holesPart(
      PoseStack var0,
      VertexConsumer var1,
      ModelPart var2,
      RagdollTransform var3,
      RagdollTransform var4,
      int var5,
      RagdollPart var6,
      @Coerce Object var7,
      CallbackInfo var8
   ) {
      if (var6 != null) {
         BodyHolesClient.ragdollPart(var0, var2, var6.index);
      }
   }
}
