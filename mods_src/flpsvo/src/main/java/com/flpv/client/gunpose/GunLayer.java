package com.flpv.client.gunpose;

import com.flpv.client.SafeLayer;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.face.SeatFollow;
import com.flpv.client.view.FpBody;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.client.model.functional.MuzzleFlashRender;
import com.tacz.guns.client.model.functional.ShellRender;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GunLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final ResourceLocation PICTURE = new ResourceLocation("flpv", "textures/entity/gun_sling.png");
   private static final float ON_BODY = 32.0F;
   private static final float PALM = 26.0F;
   private static final float SHADOWS = 14.0F;
   private static final Vector3f AT = new Vector3f();
   private static final Quaternionf TURN = new Quaternionf();
   private static Field current;
   private static boolean looked;

   public GunLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public static boolean on() {
      return !GunPoses.off;
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (on() && !FpBody.drawing() && !var4.isInvisible() && !var4.isSpectator()) {
         GunPoses.Man var11 = GunPoses.of(var4);
         boolean var12 = FLPVShaderPack.shadows();
         float var13 = GunPoses.gui() ? 0.0F : GunPoses.distance(var4);
         if (var11 != null && var11.body.now.gun != null && !var11.gun.isEmpty()) {
            inHands(var1, var2, var3, var4, var11, var13, var12);
         }

         if ((!var4.isPassenger() || CarryClient.carried(var4)) && !var4.isSleeping() && !(var13 > (var12 ? 14.0F : 32.0F)) && (!var12 || !FLPVShaderPack.shadowLess)
            )
          {
            List var14 = GunPoses.carried(var4);
            if (!var14.isEmpty()) {
               var1.pushPose();
               if (SeatFollow.to(var4, var1, ((PlayerModel)this.getParentModel()).body, 4)) {
                  onBody(var1, var2, var3, var4, var11, var14, var13, var12);
               }

               var1.popPose();
            }
         }
      }
   }

   private static void inHands(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, GunPoses.Man var4, float var5, boolean var6) {
      GunBody var7 = var4.body;
      shooter(var3);
      gun(var0, var1, var2, var3, var4.gun, var7.grip, var7.turn);
      shooter(null);
      if (!var6 && !(var5 > 26.0F)) {
         if (var7.magazine > 0.5F) {
            magazine(var0, var1.getBuffer(RenderType.entityCutoutNoCull(PICTURE)), var2, var7);
         }
      }
   }

   private static void onBody(
      PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, GunPoses.Man var4, List<ItemStack> var5, float var6, boolean var7
   ) {
      Object var8 = var4 != null ? var4.body.now.gun : GunPoses.id(var3.getMainHandItem());
      float var9 = var4 != null ? var4.want.pack : GunPoses.pack(var3);
      float var10 = var4 != null ? var4.want.vest : GunPoses.vest(var3);
      int var11 = 0;
      int var12 = 0;

      for (ItemStack var14 : var5) {
         Object var15 = GunPoses.id(var14);
         GunBody.Shape var16 = GunPoses.shape(var14);
         boolean var17 = var16.kind == 1;
         int var18 = var17 ? var12++ : var11++;
         if (var15 == var8) {
            var8 = null;
         } else if (var18 <= 1) {
            GunBody.slot(var16, var18, var9, var10, AT, TURN);
            gun(var0, var1, var2, var3, var14, AT, TURN);
         }
      }
   }

   private static void gun(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, ItemStack var4, Vector3f var5, Quaternionf var6) {
      var0.pushPose();
      var0.translate(var5.x / 16.0F, var5.y / 16.0F, var5.z / 16.0F);
      var0.mulPose(var6);

      try {
         Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
               var3, var4, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, var0, var1, var3.level(), var2, OverlayTexture.NO_OVERLAY, var3.getId()
            );
      } catch (Throwable var8) {
      }

      var0.popPose();
   }

   private static void shooter(LivingEntity var0) {
      if (!looked) {
         looked = true;

         try {
            current = Class.forName("com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager").getField("currentEntity");
         } catch (ReflectiveOperationException var4) {
         }
      }

      boolean var1 = var0 != null && var0 == Minecraft.getInstance().player;
      MuzzleFlashRender.isSelf = var1;
      ShellRender.isSelf = var1;
      if (current != null) {
         try {
            current.set(null, var0);
         } catch (ReflectiveOperationException var3) {
            current = null;
         }
      }
   }

   private static void magazine(PoseStack var0, VertexConsumer var1, int var2, GunBody var3) {
      boolean var4 = var3.now.shape.kind == 1;
      float var5 = var4 ? 0.42F : 0.5F;
      float var6 = var4 ? 1.45F : 1.9F;
      float var7 = var4 ? 0.65F : 0.95F;
      var0.pushPose();
      var0.translate(var3.palmLeft.x / 16.0F, var3.palmLeft.y / 16.0F, var3.palmLeft.z / 16.0F);
      var0.mulPose(var3.turn);
      var0.translate(0.025F, (var6 - 0.4F) / 16.0F, -0.03125F);
      Matrix4f var8 = var0.last().pose();
      Matrix3f var9 = var0.last().normal();
      side(var1, var8, var9, var2, var5, -var6, -var7, var5, var6, var7, 1, 0, 0);
      side(var1, var8, var9, var2, -var5, -var6, -var7, -var5, var6, var7, -1, 0, 0);
      side(var1, var8, var9, var2, -var5, -var6, var7, var5, var6, var7, 0, 0, 1);
      side(var1, var8, var9, var2, -var5, -var6, -var7, var5, var6, -var7, 0, 0, -1);
      side(var1, var8, var9, var2, -var5, var6, -var7, var5, var6, var7, 0, 1, 0);
      side(var1, var8, var9, var2, -var5, -var6, -var7, var5, -var6, var7, 0, -1, 0);
      var0.popPose();
   }

   private static void side(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      int var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      int var10,
      int var11,
      int var12
   ) {
      float var13 = 0.5F;
      float var14 = var10 != 0 ? 0.75F : 0.625F;
      float var15 = 0.0F;
      float var16 = var11 != 0 ? 0.125F : 0.5F;
      if (var11 != 0) {
         put(var0, var1, var2, var4, var5, var6, var13, var15, var3, var10, var11, var12);
         put(var0, var1, var2, var7, var5, var6, var14, var15, var3, var10, var11, var12);
         put(var0, var1, var2, var7, var5, var9, var14, var16, var3, var10, var11, var12);
         put(var0, var1, var2, var4, var5, var9, var13, var16, var3, var10, var11, var12);
      } else {
         put(var0, var1, var2, var4, var8, var6, var13, var15, var3, var10, var11, var12);
         put(var0, var1, var2, var7, var8, var9, var14, var15, var3, var10, var11, var12);
         put(var0, var1, var2, var7, var5, var9, var14, var16, var3, var10, var11, var12);
         put(var0, var1, var2, var4, var5, var6, var13, var16, var3, var10, var11, var12);
      }
   }

   private static void put(
      VertexConsumer var0, Matrix4f var1, Matrix3f var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9, int var10, int var11
   ) {
      var0.vertex(var1, var3 / 16.0F, var4 / 16.0F, var5 / 16.0F)
         .color(255, 255, 255, 255)
         .uv(var6, var7)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var8)
         .normal(var2, var9, var10, var11)
         .endVertex();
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
               SafeLayer.add(var5, new GunLayer(var5));
               SafeLayer.add(var5, new AimFace(var5));
            }
         }
      }
   }
}
