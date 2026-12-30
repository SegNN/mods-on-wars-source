package com.flpv.optics.client;

import com.flpv.optics.OpticItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class OpticItemRenderer extends BlockEntityWithoutLevelRenderer {
   private static Player drawing;

   OpticItemRenderer() {
      super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
   }

   @SubscribeEvent
   public static void begin(Pre var0) {
      drawing = var0.getEntity();
   }

   @SubscribeEvent
   public static void end(Post var0) {
      drawing = null;
   }

   static boolean atTheEye(ItemDisplayContext var0, ItemStack var1) {
      if (drawing != null && drawing.isUsingItem()) {
         boolean var2 = var0 == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
         if (!var2 && var0 != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            return false;
         } else {
            HumanoidArm var3 = var2 ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
            InteractionHand var4 = var3 == drawing.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            return drawing.getUsedItemHand() == var4 && drawing.getItemInHand(var4).getItem() == var1.getItem();
         }
      } else {
         return false;
      }
   }

   public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      if (var1.getItem() instanceof OpticItem var7 && !atTheEye(var2, var1)) {
         Vector3f var9 = OpticGeo.centre(var7.kind());
         var3.pushPose();
         var3.translate(0.5F, 0.5F, 0.5F);
         var3.translate(-var9.x / 16.0F, -var9.y / 16.0F, -var9.z / 16.0F);
         OpticGeo.draw(var7.kind(), var3, var4, var5);
         var3.popPose();
      }
   }
}
