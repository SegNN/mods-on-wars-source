package com.flpv.mixin;

import com.flpv.kit.KitData;
import com.flpv.ragdoll.client.RagdollWear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.client.ClientRagdoll;
import com.raiiiden.ragdollified.client.ClientRagdoll.TransformSnapshot;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.client.ClientRagdollRenderer"},
   remap = false
)
public class RaiiidenRagdollWearMixin {
   private static final String BODY = "renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V";
   private static final String RAGDOLL = "renderPlayerRagdoll(Lcom/raiiiden/ragdollified/client/ClientRagdoll;Lcom/raiiiden/ragdollified/client/ClientRagdoll$TransformSnapshot;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IFD)V";
   @Shadow(
      remap = false
   )
   private static PlayerModel<AbstractClientPlayer> normalModel;
   @Shadow(
      remap = false
   )
   private static PlayerModel<AbstractClientPlayer> slimModel;

   @Inject(
      method = {"renderPlayerRagdoll(Lcom/raiiiden/ragdollified/client/ClientRagdoll;Lcom/raiiiden/ragdollified/client/ClientRagdoll$TransformSnapshot;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IFD)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$wearOpen(
      ClientRagdoll var0, TransformSnapshot var1, PoseStack var2, MultiBufferSource var3, int var4, float var5, double var6, CallbackInfo var8
   ) {
      RagdollWear.open(var0);
   }

   @Inject(
      method = {"renderPlayerRagdoll(Lcom/raiiiden/ragdollified/client/ClientRagdoll;Lcom/raiiiden/ragdollified/client/ClientRagdoll$TransformSnapshot;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IFD)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$wearClose(
      ClientRagdoll var0, TransformSnapshot var1, PoseStack var2, MultiBufferSource var3, int var4, float var5, double var6, CallbackInfo var8
   ) {
      RagdollWear.close();
   }

   @ModifyVariable(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 2,
      remap = false,
      require = 0
   )
   private static RagdollTransform flpv$cuffedLeft(RagdollTransform var0, PoseStack var1, MultiBufferSource var2, int var3, double var4, RagdollTransform var6) {
      return RagdollWear.arm(var0, var6, false);
   }

   @ModifyVariable(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 3,
      remap = false,
      require = 0
   )
   private static RagdollTransform flpv$cuffedRight(RagdollTransform var0, PoseStack var1, MultiBufferSource var2, int var3, double var4, RagdollTransform var6) {
      return RagdollWear.arm(var0, var6, true);
   }

   @ModifyVariable(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false,
      require = 0
   )
   private static ItemStack flpv$coveredHelmet(ItemStack var0) {
      return KitData.covered(var0) ? ItemStack.EMPTY : var0;
   }

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$wearBegin(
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
      RagdollWear.begin(normalModel, slimModel);
   }

   @Inject(
      method = {"renderPlayerBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IDLcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lcom/raiiiden/ragdollified/RagdollTransform;Lnet/minecraft/resources/ResourceLocation;ZLnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/player/AbstractClientPlayer;FLjava/lang/Object;Ljava/util/List;)V"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$wearEnd(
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
      RagdollWear.end(normalModel, slimModel, var0, var1, var2, var5, var6, var7, var8, var9, var10, var18);
   }
}
