package com.flpv.client.couple;

import com.flpv.FLPV;
import com.flpv.client.SafeLayer;
import com.flpv.client.face.SeatFollow;
import com.flpv.couple.CarryPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Quaternionf;

public final class RingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final ResourceLocation BOX = model("wedding_ring");
   private static final ResourceLocation ONE = model("wedding_one");
   private static final ResourceLocation ONE_STONE = model("wedding_one_stone");
   private static final ResourceLocation WORN = model("wedding_worn");
   private static final ResourceLocation WORN_STONE = model("wedding_worn_stone");
   private static final Quaternionf UPRIGHT = new Quaternionf().rotationZ((float) Math.PI);
   private static final double FAR = 1600.0;
   private static final double ARM = 11.0;
   private static boolean broken;

   public RingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   private static ResourceLocation model(String var0) {
      return new ResourceLocation("flpv", "item/" + var0);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      int var11 = CarryClient.ringScene(var4);
      if ((var11 >= 0 || CoupleClient.kind(var4.getUUID()) == 2) && !var4.isInvisible() && !var4.isSpectator()) {
         if (var11 >= 0) {
            scene(var1, var2, var3, var4, var7, var11 == 4, CarryClient.ringTime(var4), CarryClient.ringFirst(var4));
         }

         if (worn(var4)
            && (!(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(var4.position()) > 1600.0) || var4 == Minecraft.getInstance().player)) {
            var1.pushPose();
            if (SeatFollow.to(var4, var1, ((PlayerModel)this.getParentModel()).rightArm, 6)) {
               band(var1, var2, var3, var4);
            }

            var1.popPose();
         }
      }
   }

   private static boolean worn(AbstractClientPlayer var0) {
      return CoupleClient.kind(var0.getUUID()) != 2
         ? false
         : CarryClient.ringScene(var0) != 4 || CarryClient.ringTime(var0) >= (CarryClient.ringFirst(var0) ? 3.45 : 1.5);
   }

   public static void arm(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, HumanoidModel<?> var4) {
      if (!broken && worn(var3)) {
         var0.pushPose();

         try {
            var4.rightArm.translateAndRotate(var0);
            band(var0, var1, var2, var3);
         } catch (RuntimeException var6) {
            broken = true;
            FLPV.LOGGER.warn("FrontPunch: the ring of the first person is switched off", var6);
         }

         var0.popPose();
      }
   }

   private static void band(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3) {
      boolean var4 = "slim".equals(var3.getModelName());
      var0.translate((var4 ? -0.5F : -1.0F) / 16.0F, 0.53125F, 0.03125F);
      if (var4) {
         var0.scale(0.8F, 1.0F, 1.0F);
      }

      draw(CoupleClient.woman(var3.getUUID()) ? WORN_STONE : WORN, var0, var1, var2);
   }

   private static void scene(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, float var4, boolean var5, float var6, boolean var7) {
      float var8 = !var7 ? 0.0F : (var5 ? 1.0F - (float)CarryPose.ease((var6 - 0.55) / 0.2) : (float)CarryPose.ease((var6 - 0.6) / 0.3));
      boolean var9 = var5 && (var7 ? var6 >= 0.55 && var6 < 1.5 : var6 >= 2.7F && var6 < 3.45);
      if (!(var8 <= 0.01F) || var9) {
         double[] var10 = CarryClient.numbers(var3, var4);
         if (var10 != null) {
            if (var8 > 0.01F) {
               double[] var11 = palm(var10, 1);
               double[] var12 = palm(var10, 0);
               at(var0, (var11[0] + var12[0]) / 2.0, Math.min(var11[1], var12[1]) - 1.5, (var11[2] + var12[2]) / 2.0 - 0.3, 0.44F * var8, 0.0F, BOX, var1, var2);
            }

            if (var9) {
               double[] var13 = palm(var10, 0);
               at(var0, var13[0] + 0.5, var13[1] - 1.1, var13[2] - 1.5, 0.62F, 8.0F, CarryClient.ringOther(var3) ? ONE_STONE : ONE, var1, var2);
            }
         }
      }
   }

   private static double[] palm(double[] var0, int var1) {
      int var2 = 11 + 9 * var1;
      double var3 = var0[var2 + 3] - var0[var2];
      double var5 = var0[var2 + 4] - var0[var2 + 1];
      double var7 = var0[var2 + 5] - var0[var2 + 2];
      double var9 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
      double var11 = var9 > 11.0 ? 11.0 / var9 : 1.0;
      return new double[]{var0[var2] + var3 * var11, var0[var2 + 1] + var5 * var11, var0[var2 + 2] + var7 * var11};
   }

   private static void at(
      PoseStack var0, double var1, double var3, double var5, float var7, float var8, ResourceLocation var9, MultiBufferSource var10, int var11
   ) {
      var0.pushPose();
      var0.translate(var1 / 16.0, var3 / 16.0, var5 / 16.0);
      var0.mulPose(UPRIGHT);
      var0.scale(var7, var7, var7);
      var0.translate(0.0F, (8.0F - var8) / 16.0F, 0.0F);
      draw(var9, var0, var10, var11);
      var0.popPose();
   }

   private static void draw(ResourceLocation var0, PoseStack var1, MultiBufferSource var2, int var3) {
      Minecraft var4 = Minecraft.getInstance();
      var1.translate(-0.5F, -0.5F, -0.5F);
      var4.getItemRenderer()
         .renderModelLists(
            var4.getModelManager().getModel(var0),
            ItemStack.EMPTY,
            var3,
            OverlayTexture.NO_OVERLAY,
            var1,
            var2.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS))
         );
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void layers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new RingLayer(var5));
            }
         }
      }

      @SubscribeEvent
      public static void models(RegisterAdditional var0) {
         for (ResourceLocation var4 : new ResourceLocation[]{RingLayer.BOX, RingLayer.ONE, RingLayer.ONE_STONE, RingLayer.WORN, RingLayer.WORN_STONE}) {
            var0.register(var4);
         }
      }
   }
}
