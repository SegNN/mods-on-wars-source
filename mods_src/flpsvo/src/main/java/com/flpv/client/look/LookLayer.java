package com.flpv.client.look;

import com.flpv.FLPV;
import com.flpv.client.SafeLayer;
import com.flpv.client.face.FaceLayer;
import com.flpv.client.face.SeatFollow;
import com.flpv.client.view.FpBody;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitData;
import com.flpv.kit.client.KitBodyRender;
import com.flpv.kit.client.KitChest;
import com.flpv.look.LookAccessories;
import com.flpv.look.LookData;
import com.flpv.look.LookFaceMasks;
import com.flpv.look.LookSlot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Quaternionf;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class LookLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final Quaternionf Q = new Quaternionf();
   private static final float DEG = (float) (Math.PI / 180.0);
   private static boolean warned;
   public static float faceLift = 0.7F;
   public static float helmetLift = 1.2F;
   private static final float HELD = 0.35F;

   public LookLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      LookData var11 = ClientLook.lookFor(var4.getUUID());
      if (var11 != null && !var4.isInvisible() && !var4.isSpectator()) {
         try {
            float[] var12 = FaceLayer.ivfNeck(var4);
            boolean var13 = var12 != null && var12[3] > 0.0F;

            for (LookSlot var17 : LookSlot.ALL) {
               LookAccessories.Accessory var18 = LookAccessories.byId(var11.accessory(var17));
               if (var18 != null && (!var13 || var17 == LookSlot.BACK) && (var17 == LookSlot.BACK || !shut(var4.getItemBySlot(EquipmentSlot.HEAD)))) {
                  float var19 = var17 == LookSlot.FACE && LookFaceMasks.ofAccessory(var18.id()) != null ? maskLift(var4) : 0.0F;
                  accessory(
                     var1,
                     var2,
                     var3,
                     var4,
                     var17 == LookSlot.BACK ? ((PlayerModel)this.getParentModel()).body : ((PlayerModel)this.getParentModel()).head,
                     var17 == LookSlot.BACK,
                     var18,
                     var19
                  );
               }
            }

            if (var11.bust > 0 && !var13 && var4.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
               this.breasts(var1, var2, var3, var4, var7, var11);
            }
         } catch (Throwable var20) {
            warnOnce(var20);
         }
      }
   }

   private static boolean shut(ItemStack var0) {
      return KitData.covered(var0) || KitArmorItem.closed(var0);
   }

   private static void warnOnce(Throwable var0) {
      if (!warned) {
         warned = true;
         FLPV.LOGGER.warn("[Look] the look layer could not be drawn: {}", var0.toString());
      }
   }

   public static boolean wearsShopMask(AbstractClientPlayer var0) {
      LookData var1 = ClientLook.lookFor(var0.getUUID());
      return var1 != null && LookFaceMasks.ofAccessory(var1.accessory(LookSlot.FACE)) != null;
   }

   private static float maskLift(AbstractClientPlayer var0) {
      float var1 = var0.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ArmorItem ? helmetLift : 0.0F;

      try {
         Optional var2 = CuriosApi.getCuriosInventory(var0).resolve();
         if (var2.isPresent()) {
            Optional var3 = ((ICuriosItemHandler)var2.get()).getStacksHandler("flpv_face");
            if (var3.isPresent()
               && ((ICurioStacksHandler)var3.get()).getSlots() > 0
               && !((ICurioStacksHandler)var3.get()).getStacks().getStackInSlot(0).isEmpty()) {
               var1 = Math.max(var1, faceLift);
            }
         }
      } catch (Throwable var4) {
      }

      return var1;
   }

   public static int onBody(PoseStack var0, MultiBufferSource var1, int var2, LookData var3, ModelPart var4, ModelPart var5, ItemStack var6, ItemStack var7) {
      int var8 = 0;

      for (LookSlot var12 : LookSlot.ALL) {
         LookAccessories.Accessory var13 = LookAccessories.byId(var3.accessory(var12));
         boolean var14 = var12 == LookSlot.BACK;
         if (var13 != null && (var14 || var4 != null && !shut(var6))) {
            float var15 = 0.0F;
            if (var12 == LookSlot.FACE && LookFaceMasks.ofAccessory(var13.id()) != null) {
               var15 = Math.max(var6.getItem() instanceof ArmorItem ? helmetLift : 0.0F, var7.isEmpty() ? 0.0F : faceLift);
            }

            accessory(var0, var1, var2, null, var14 ? var5 : var4, var14, var13, var15);
            var8++;
         }
      }

      return var8;
   }

   private static void accessory(
      PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, ModelPart var4, boolean var5, LookAccessories.Accessory var6, float var7
   ) {
      if (var5 || var3 == null || !FpBody.ownEyes(var3)) {
         var0.pushPose();
         if (!SeatFollow.to(var3, var0, var4, var5 ? 4 : 5)) {
            var0.popPose();
         } else {
            var0.translate(var6.x() / 16.0F, var6.y() / 16.0F, (var6.z() - var7) / 16.0F);
            if (var6.pitch() != 0.0F) {
               var0.mulPose(Q.rotationX(var6.pitch() * (float) (Math.PI / 180.0)));
            }

            if (var6.yaw() != 0.0F) {
               var0.mulPose(Q.rotationY(var6.yaw() * (float) (Math.PI / 180.0)));
            }

            var0.mulPose(Q.rotationY((float) Math.PI));
            float var8 = 1.0F + var7 * 0.05F;
            var0.scale(var6.scale() * var8, -var6.scale() * var8, -var6.scale());
            var0.translate(-0.5F, -0.5F, -0.5F);
            Minecraft var9 = Minecraft.getInstance();
            VertexConsumer var10 = var1.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

            for (ResourceLocation var12 : var6.models()) {
               BakedModel var13 = var9.getModelManager().getModel(var12);
               var9.getItemRenderer().renderModelLists(var13, ItemStack.EMPTY, var2, OverlayTexture.NO_OVERLAY, var0, var10);
            }

            var0.popPose();
         }
      }
   }

   private void breasts(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, LookData var6) {
      KitChest.Cloth var7 = KitChest.of(var4);
      if (var7 != KitChest.COVERED) {
         if (var7 != KitChest.BARE || !KitBodyRender.preview || var4 != Minecraft.getInstance().player) {
            float var8 = var6.bust / 100.0F * 0.8F;
            LookPhysics.State[] var9 = LookPhysics.peek(var4.getUUID());
            float var10 = var9 == null ? var8 : var9[0].size(var5);
            float var11 = var6.bustX / 10.0F;
            float var12 = -var6.bustY / 10.0F;
            float var13 = -var6.bustZ / 10.0F;
            float var14 = Math.min((float)var6.bustRot, 10.0F);
            float var15 = 0.0F;
            if (var10 < 0.84F) {
               var15++;
            }

            if (var10 < 0.72F) {
               var15++;
            }

            int var16 = (int)(4.0F - var13 - var15);
            float var17 = var10 * 1.5F;
            if (var17 > 0.7F) {
               var17 = 0.7F;
            }

            if (var10 > 0.7F) {
               var17 = var10;
            }

            if (!(var17 < 0.02F)) {
               float var18 = 0.0625F - var10 * 0.0625F;
               var17 = var10 + 0.5F * Math.abs(var10 - 0.7F) * 2.0F;
               boolean var19 = var6.physics && var9 != null;
               float var20 = var19 ? var9[0].bounceY(var5) : 0.0F;
               float var21 = var19 ? var9[0].bounceX(var5) : 0.0F;
               float var22 = var19 ? var9[0].rotation(var5) : 0.0F;
               LookPhysics.State var23 = !var6.uniboob && var19 ? var9[1] : (var19 ? var9[0] : null);
               float var24 = var23 != null ? var23.bounceY(var5) : 0.0F;
               float var25 = var23 != null ? var23.bounceX(var5) : 0.0F;
               float var26 = var23 != null ? var23.rotation(var5) : 0.0F;
               boolean var27 = !var4.isUnderWater();
               int var28 = LivingEntityRenderer.getOverlayCoords(var4, 0.0F);
               if (var7 != KitChest.BARE) {
                  this.jacketOver(var1, var2, var3, var28, var4, var7, var17, var12, var13, var18, (var20 + var24) * 0.5F * 0.35F, var27, var16);
               } else {
                  VertexConsumer var29 = var2.getBuffer(RenderType.entityTranslucent(var4.getSkinTextureLocation()));
                  boolean var30 = var4.isModelPartShown(PlayerModelPart.JACKET);
                  ModelPart var31 = ((PlayerModel)this.getParentModel()).body;
                  one(
                     var1,
                     var29,
                     var3,
                     var28,
                     var4,
                     var31,
                     var19,
                     var21,
                     var20,
                     var22,
                     var17,
                     var11,
                     var12,
                     var13,
                     var18,
                     var14,
                     var6.uniboob,
                     var27,
                     true,
                     var16,
                     var30
                  );
                  one(
                     var1,
                     var29,
                     var3,
                     var28,
                     var4,
                     var31,
                     var19,
                     var25,
                     var24,
                     var26,
                     var17,
                     -var11,
                     var12,
                     var13,
                     var18,
                     -var14,
                     var6.uniboob,
                     var27,
                     false,
                     var16,
                     var30
                  );
               }
            }
         }
      }
   }

   private void jacketOver(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      int var4,
      AbstractClientPlayer var5,
      KitChest.Cloth var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      boolean var12,
      int var13
   ) {
      var1.pushPose();
      if (!SeatFollow.to(var5, var1, ((PlayerModel)this.getParentModel()).body, 4)) {
         var1.popPose();
      } else {
         float var14 = 0.9F + var8;
         var1.translate(0.0F, var14 / 16.0F + var11 / 32.0F, var6.z() / 16.0F + var10 + var9 * 0.0625F);
         float var15 = Math.min(Math.max(0.0F, var7 - var11 / 12.0F), Math.min(var7 + 0.2F, 1.0F));
         var1.mulPose(Q.rotationX(-35.0F * var15 * (float) (Math.PI / 180.0)));
         if (var12) {
            var1.mulPose(Q.rotationX((-Mth.cos(var5.tickCount * 0.09F) * 0.45F + 0.45F) * (float) (Math.PI / 180.0)));
         }

         KitChest.render(var6, var14, 5.0F, Math.max(3, var13), var1, var2.getBuffer(RenderType.armorCutoutNoCull(var6.texture())), var3, var4);
         var1.popPose();
      }
   }

   private static void one(
      PoseStack var0,
      VertexConsumer var1,
      int var2,
      int var3,
      AbstractClientPlayer var4,
      ModelPart var5,
      boolean var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      boolean var16,
      boolean var17,
      boolean var18,
      int var19,
      boolean var20
   ) {
      var0.pushPose();
      if (!SeatFollow.to(var4, var0, var5, 4)) {
         var0.popPose();
      } else {
         if (var6) {
            var0.translate(var7 / 32.0F, var8 / 32.0F, 0.0F);
         }

         var0.translate(var11 * 0.0625F, 0.05625F + var12 * 0.0625F, var14 - 0.125F + var13 * 0.0625F);
         float var21 = var18 ? 1.0F : -1.0F;
         if (!var16) {
            var0.translate(-0.125F * var21, 0.0F, 0.0F);
         }

         if (var6) {
            var0.mulPose(Q.rotationY(var9 * (float) (Math.PI / 180.0)));
         }

         if (!var16) {
            var0.translate(0.125F * var21, 0.0F, 0.0F);
         }

         float var22 = 0.0F;
         if (var6) {
            var0.translate(0.0F, -0.035F * var10, 0.0F);
            var22 = -var8 / 12.0F;
         }

         float var23 = var6 ? var10 + var22 : var10;
         var23 = Math.min(Math.min(var23, var10 + 0.2F), 1.0F);
         var0.mulPose(Q.rotationY(var15 * (float) (Math.PI / 180.0)));
         var0.mulPose(Q.rotationX(-35.0F * var23 * (float) (Math.PI / 180.0)));
         if (var17) {
            float var24 = -Mth.cos(var4.tickCount * 0.09F) * 0.45F + 0.45F;
            var0.mulPose(Q.rotationX(var24 * (float) (Math.PI / 180.0)));
         }

         var0.scale(0.9995F, 1.0F, 1.0F);
         BreastBoxes.render(BreastBoxes.skin(var18, var19), var0, var1, var2, var3, 1.0F, 1.0F, 1.0F, 1.0F);
         if (var20) {
            var0.translate(0.0F, 0.0F, -0.015F);
            var0.scale(1.05F, 1.05F, 1.05F);
            BreastBoxes.render(BreastBoxes.jacket(var18), var0, var1, var2, var3, 1.0F, 1.0F, 1.0F, 1.0F);
         }

         var0.popPose();
      }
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
               SafeLayer.add(var5, new LookLayer(var5));
            }
         }
      }

      @SubscribeEvent
      public static void models(RegisterAdditional var0) {
         for (ResourceLocation var2 : LookAccessories.allModels()) {
            var0.register(var2);
         }
      }

      @SubscribeEvent
      public static void reload(RegisterClientReloadListenersEvent var0) {
         var0.registerReloadListener(new LookMasks());
      }
   }
}
