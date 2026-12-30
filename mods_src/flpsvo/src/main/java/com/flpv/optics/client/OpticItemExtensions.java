package com.flpv.optics.client;

import com.flpv.optics.OpticItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class OpticItemExtensions implements IClientItemExtensions {
   private BlockEntityWithoutLevelRenderer renderer;

   private OpticItemExtensions() {
   }

   public static IClientItemExtensions create() {
      return new OpticItemExtensions();
   }

   public BlockEntityWithoutLevelRenderer getCustomRenderer() {
      if (this.renderer == null) {
         this.renderer = new OpticItemRenderer();
      }

      return this.renderer;
   }

   public ArmPose getArmPose(LivingEntity var1, InteractionHand var2, ItemStack var3) {
      if (var1.isUsingItem() && var1.getUsedItemHand() == var2 && var3.getItem() instanceof OpticItem var4) {
         return var4.kind().twoHanded() ? OpticPoses.BINOCULARS : OpticPoses.RANGEFINDER;
      } else {
         return null;
      }
   }

   public boolean applyForgeHandTransform(PoseStack var1, LocalPlayer var2, HumanoidArm var3, ItemStack var4, float var5, float var6, float var7) {
      return OpticFirstPerson.apply(var1, var2, var3, var4, var5, var6, var7);
   }
}
