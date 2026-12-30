package com.flpv.client.shovel;

import com.flpv.FLPV;
import com.flpv.client.axe.AxeClient;
import com.flpv.client.axe.TwoHands;
import com.flpv.item.FLPVItems;
import com.flpv.item.FLPVShovelItem;
import com.flpv.kit.client.KitArms;
import com.flpv.pvd.FLPVTrench;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ShovelDigClient {
   private static final float NECK = -0.215F;
   private static final float HAND_X = -1.0F;
   private static final float HAND_Y = 10.0F;
   private static final float GRIP_Y = 26.0F;
   private static final float TOP_Y = 28.0F;
   private static final float PITCH_MIN = 35.0F;
   private static final float PITCH_MAX = 70.0F;
   private static final float[][] BLOW = new float[][]{
      {0.0F, 0.15F, -0.56F, -0.76F, 0.32F, 0.8F, -0.34F, -0.85F, 0.1F, -0.62F, 7.9F},
      {0.1F, 0.2F, -0.38F, -0.74F, 0.48F, 0.84F, 0.06F, -0.8F, 0.3F, -0.6F, 8.6F},
      {0.16F, 0.24F, -0.31F, -0.7F, 0.52F, 0.8F, 0.28F, -0.75F, 0.42F, -0.55F, 8.6F},
      {0.22F, 0.06F, -0.52F, -0.64F, -0.02F, 0.42F, -0.9F, -0.88F, -0.46F, -0.12F, 7.4F},
      {0.26F, 0.06F, -0.55F, -0.62F, -0.05F, 0.37F, -0.92F, -0.88F, -0.46F, -0.12F, 7.4F},
      {0.33F, 0.06F, -0.56F, -0.63F, -0.04F, 0.39F, -0.91F, -0.88F, -0.46F, -0.12F, 7.4F},
      {0.44F, 0.1F, -0.54F, -0.66F, 0.12F, 0.62F, -0.72F, -0.88F, -0.2F, -0.35F, 7.6F},
      {0.62F, 0.15F, -0.56F, -0.76F, 0.32F, 0.8F, -0.34F, -0.85F, 0.1F, -0.62F, 7.9F}
   };
   private static final float[] RUNNING = new float[]{0.03F, -0.6F, -0.72F, 0.7F, 0.55F, -0.4F, -0.6F, 0.1F, -0.8F, 7.9F};
   private static final float[] TAKEN = new float[]{0.36F, -1.2F, -0.55F, 0.9F, 0.3F, 0.1F, -0.2F, -0.8F, -0.5F, 9.0F};
   private static final float SIZE = 0.62F;
   private static final float LOW = 1.0F;
   private static float dig;
   private static long digAt;
   private static float digTime;
   private static float digFrom;
   private static float digUsed;
   private static boolean dug;
   private static final Map<LivingEntity, double[]> OUTSIDE = new WeakHashMap<>();
   private static BlockPos digPos;
   private static int digStart;
   private static float progress = -1.0F;
   private static int ticks = 80;
   private static LivingEntity drawing;
   private static final float IDLE_GRIP_Y = 12.0F;
   private static final float IDLE_TILT = -12.0F;
   private static final float BLOW_GRIP_Y = 20.0F;
   private static final float BLOW_TILT = -35.0F;

   private ShovelDigClient() {
   }

   public static boolean holdsShovel(Player var0) {
      return var0 != null && var0.getMainHandItem().is((Item)FLPVItems.SHOVEL.get());
   }

   public static boolean digging(LivingEntity var0) {
      return var0.isUsingItem() && var0.getUseItem().is((Item)FLPVItems.SHOVEL.get());
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 != null && digging(var1)) {
            int var2 = var1.getTicksUsingItem();
            BlockPos var3 = FLPVTrench.snowTarget(var1.level(), var1);
            BlockPos var4 = var3 != null ? var3 : (FLPVShovelItem.mayDig(var1) ? FLPVTrench.target(var1.level(), var1) : null);
            ticks = var3 != null ? 20 : 80;
            if (var4 == null) {
               digPos = null;
               progress = -1.0F;
            } else {
               if (!var4.equals(digPos) || var2 < digStart) {
                  digPos = var4;
                  digStart = var2;
               }

               progress = (float)((var2 - digStart) % ticks) / ticks;
            }
         } else {
            digPos = null;
            progress = -1.0F;
         }
      }
   }

   @SubscribeEvent
   public static void hud(Post var0) {
      if (!(progress < 0.0F)) {
         Minecraft var1 = Minecraft.getInstance();
         if (!var1.options.hideGui && var1.screen == null) {
            float var2 = var0.getWindow().getGuiScaledWidth() / 2.0F;
            float var3 = var0.getWindow().getGuiScaledHeight() / 2.0F + 16.0F;
            float var4 = progress + var0.getPartialTick() / ticks;
            Matrix4f var5 = var0.getGuiGraphics().pose().last().pose();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            ring(var5, var2, var3, 6.0F, 9.5F, 1.0F, -1609559024);
            ring(var5, var2, var3, 6.8F, 8.7F, Math.min(1.0F, var4), -1587334);
            RenderSystem.disableBlend();
            int var6 = (int)Math.ceil((1.0F - var4) * ticks / 20.0F);
            String var7 = Math.max(0, var6) + " с";
            var0.getGuiGraphics().drawCenteredString(var1.font, var7, (int)var2, (int)(var3 + 12.0F), -855310);
         }
      }
   }

   private static void ring(Matrix4f var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      int var7 = Math.max(2, Math.round(48.0F * var5));
      float var8 = (var6 >>> 24) / 255.0F;
      float var9 = (var6 >> 16 & 0xFF) / 255.0F;
      float var10 = (var6 >> 8 & 0xFF) / 255.0F;
      float var11 = (var6 & 0xFF) / 255.0F;
      BufferBuilder var12 = Tesselator.getInstance().getBuilder();
      var12.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int var13 = 0; var13 <= var7; var13++) {
         double var14 = (-Math.PI / 2) + (Math.PI * 2) * var5 * var13 / var7;
         float var16 = (float)Math.cos(var14);
         float var17 = (float)Math.sin(var14);
         var12.vertex(var0, var1 + var16 * var4, var2 + var17 * var4, 0.0F).color(var9, var10, var11, var8).endVertex();
         var12.vertex(var0, var1 + var16 * var3, var2 + var17 * var3, 0.0F).color(var9, var10, var11, var8).endVertex();
      }

      BufferUploader.drawWithShader(var12.end());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hand(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      if (var2 != null && holdsShovel(var2) && (!var2.isPassenger() || digging(var2))) {
         var0.setCanceled(true);
         if (var0.getHand() == InteractionHand.MAIN_HAND) {
            try {
               drawFirstPerson(var2, var0.getPoseStack(), var0.getMultiBufferSource(), var0.getPackedLight(), var0.getPartialTick());
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("[FLPV] shovel hands: {}", var4.toString());
            }
         }
      }
   }

   private static void drawFirstPerson(LocalPlayer var0, PoseStack var1, MultiBufferSource var2, int var3, float var4) {
      boolean var5 = digging(var0);
      long var6 = Util.getMillis();
      dig = Mth.clamp(dig + (var5 ? 1.0F : -1.0F) * (float)Math.min(100L, var6 - digAt) / 1000.0F / 0.28F, 0.0F, 1.0F);
      digAt = var6;
      float var8 = dig * dig * (3.0F - 2.0F * dig);
      TwoHands.Held var9 = TwoHands.now(var0, var4, BLOW, 3, var5 ? -1.0F : AxeClient.time(var0, var4), RUNNING, TAKEN);
      Matrix4f var10 = TwoHands.arm(TwoHands.upper(var9, 0.62F), true);
      Matrix4f var11 = TwoHands.arm(var9.hand(), false);
      Matrix4f var12 = new Matrix4f().translate(var9.hand()).rotate(var9.turn()).scale(0.62F).rotateY((float) (Math.PI / 2)).translate(0.0F, -0.0625F, 0.0F);
      String var13 = "animation.shovel.dig_1p";
      float var14 = var5 ? (var0.getTicksUsingItem() + var4) / 20.0F : 0.0F;
      if (var5 && (!dug || var14 + 0.1F < digUsed)) {
         digFrom = dig > 0.06F ? digTime : 0.0F;
      }

      dug = var5;
      digUsed = var14;
      if (var5) {
         digTime = digFrom + var14;
      }

      float var15 = digTime;
      PlayerModel var16 = KitArms.plain("slim".equals(var0.getModelName()));
      PoseStack var17 = new PoseStack();
      var17.mulPose(Axis.XP.rotationDegrees(Mth.clamp(var0.getViewXRot(1.0F), 35.0F, 70.0F)));
      var17.translate(0.0F, -0.215F, 0.0F);
      var17.scale(-0.9375F, -0.9375F, 0.9375F);
      if (var8 > 0.0F) {
         posePart(var16.rightArm, var13, "rightArm", var15);
         posePart(var16.leftArm, var13, "leftArm", var15);
         Matrix4f var18 = joint(var17, var16.rightArm);
         Matrix4f var19 = joint(var17, var16.leftArm);
         Quaternionf var20 = ShovelAnim.turn(var13, "item", var15);
         float[] var21 = ShovelAnim.sample(var13, "item", "scale", var15);
         Matrix4f var22 = new Matrix4f(var18).translate(-0.0625F, 0.625F, 0.0F);
         if (var20 != null) {
            var22.rotate(var20);
         }

         if (var21 != null) {
            var22.scale(var21[0]);
         }

         var22.translate(0.0F, -0.125F, 0.0F);
         var16.rightArm.resetPose();
         var16.leftArm.resetPose();
         var10 = TwoHands.between(var10, var18, var8);
         var11 = TwoHands.between(var11, var19, var8);
         var12 = TwoHands.between(var12, var22, var8);
      }

      TwoHands.drawArm(var1, var2, var3, var0, var10, true);
      TwoHands.drawArm(var1, var2, var3, var0, var11, false);
      var1.pushPose();
      TwoHands.apply(var1, var12);
      var1.scale(1.0F, -1.0F, 1.0F);
      var1.translate(0.0F, -1.75F, 0.0F);
      ShovelModel.render(var1, var2, var3);
      float[] var23 = ShovelAnim.sample(var13, "dirt", "scale", var15);
      if (var5 && var23 != null && var23[0] > 0.02F) {
         dirt(var1, var2, var3, 0.0F, 6.0F, 0.4F, 2.2F * var23[0], 1.2F * var23[1]);
      }

      var1.popPose();
      if (var5 && !(var8 < 0.6F)) {
         var1.pushPose();
         var1.mulPoseMatrix(var17.last().pose());
         var1.last().normal().mul(var17.last().normal());

         for (int var24 = 0; var24 < 8; var24++) {
            bit(var1, var2, var3, var13, "fly" + var24, var15, 1.3F);
         }

         for (int var25 = 0; var25 < 6; var25++) {
            bit(var1, var2, var3, var13, "chip" + var25, var15, 0.9F);
         }

         var1.popPose();
      }
   }

   private static Matrix4f joint(PoseStack var0, ModelPart var1) {
      var0.pushPose();
      var1.translateAndRotate(var0);
      Matrix4f var2 = new Matrix4f(var0.last().pose());
      var0.popPose();
      return var2;
   }

   private static void posePart(ModelPart var0, String var1, String var2, float var3) {
      var0.resetPose();
      float[] var4 = ShovelAnim.sample(var1, var2, "rotation", var3);
      float[] var5 = ShovelAnim.sample(var1, var2, "position", var3);
      if (var4 != null) {
         var0.xRot = (float)Math.toRadians(var4[0]);
         var0.yRot = (float)Math.toRadians(var4[1]);
         var0.zRot = (float)Math.toRadians(var4[2]);
      }

      if (var5 != null) {
         var0.x = var0.x + var5[0];
         var0.y = var0.y - var5[1];
         var0.z = var0.z + var5[2];
      }
   }

   private static void bit(PoseStack var0, MultiBufferSource var1, int var2, String var3, String var4, float var5, float var6) {
      float[] var7 = ShovelAnim.sample(var3, var4, "scale", var5);
      float[] var8 = ShovelAnim.sample(var3, var4, "position", var5);
      if (var7 != null && var8 != null && !(var7[0] < 0.02F)) {
         var0.pushPose();
         var0.translate(var8[0] / 16.0F, (24.0F - var8[1]) / 16.0F, var8[2] / 16.0F);
         float[] var9 = ShovelAnim.sample(var3, var4, "rotation", var5);
         if (var9 != null) {
            var0.mulPose(new Quaternionf().rotationZYX((float)Math.toRadians(var9[2]), (float)Math.toRadians(var9[1]), (float)Math.toRadians(var9[0])));
         }

         dirt(var0, var1, var2, 0.0F, 0.0F, 0.0F, var6 * var7[0], var6 * var7[1]);
         var0.popPose();
      }
   }

   private static void dirt(PoseStack var0, MultiBufferSource var1, int var2, float var3, float var4, float var5, float var6, float var7) {
      TextureAtlasSprite var8 = (TextureAtlasSprite)Minecraft.getInstance()
         .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
         .apply(new ResourceLocation("minecraft", "block/dirt"));
      VertexConsumer var9 = var1.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
      float var10 = var8.getU(4.0);
      float var11 = var8.getU(8.0);
      float var12 = var8.getV(4.0);
      float var13 = var8.getV(8.0);
      float var14 = var6 / 32.0F;
      float var15 = var7 / 32.0F;
      float var16 = var3 / 16.0F;
      float var17 = var4 / 16.0F;
      float var18 = var5 / 16.0F;
      Matrix4f var19 = var0.last().pose();
      Matrix3f var20 = var0.last().normal();
      float[][] var21 = new float[][]{
         {-1.0F, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 0.0F, 0.0F, -1.0F},
         {-1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 0.0F, 0.0F, 1.0F},
         {-1.0F, -1.0F, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 0.0F, 0.0F},
         {1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 0.0F, 0.0F},
         {-1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F},
         {-1.0F, -1.0F, -1.0F, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 0.0F, -1.0F, 0.0F}
      };
      float[] var22 = new float[]{var10, var11, var11, var10};
      float[] var23 = new float[]{var13, var13, var12, var12};

      for (float[] var27 : var21) {
         for (int var28 = 0; var28 < 4; var28++) {
            var9.vertex(var19, var16 + var27[var28 * 3] * var14, var17 + var27[var28 * 3 + 1] * var15, var18 + var27[var28 * 3 + 2] * var14)
               .color(255, 255, 255, 255)
               .uv(var22[var28], var23[var28])
               .overlayCoords(OverlayTexture.NO_OVERLAY)
               .uv2(var2)
               .normal(var20, var27[12], var27[13], var27[14])
               .endVertex();
         }
      }
   }

   @SubscribeEvent
   public static void livingPre(Pre<?, ?> var0) {
      drawing = var0.getEntity();
   }

   @SubscribeEvent
   public static void livingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> var0) {
      drawing = null;
   }

   public static void thirdPerson(boolean var0, PoseStack var1, MultiBufferSource var2, int var3) {
      var1.pushPose();
      var1.translate(0.5F, 0.5F, 0.5F);
      var1.translate((var0 ? 1.0F : -1.0F) / 16.0F, -0.125F, 0.625F);
      var1.mulPose(Axis.YP.rotationDegrees(-180.0F));
      var1.mulPose(Axis.XP.rotationDegrees(90.0F));
      var1.translate(-0.0625F, 0.625F, 0.0F);
      LivingEntity var4 = drawing;
      float var5 = var4 == null ? 0.0F : outside(var4);
      float var6 = var4 instanceof Player var7 && var5 <= 0.0F ? AxeClient.striking(var7) : 0.0F;
      Quaternionf var10 = new Quaternionf().rotationX((float)Math.toRadians(Mth.lerp(var6, -12.0F, -35.0F)));
      if (var6 > 0.0F) {
         var10.rotateY((float)Math.toRadians(90.0F * var6));
      }

      float var8 = Mth.lerp(var6, 12.0F, 20.0F);
      if (var5 > 0.0F) {
         Quaternionf var9 = ShovelAnim.turn("animation.shovel.dig_3p", "item", (float)OUTSIDE.get(var4)[2]);
         if (var9 != null) {
            var10.slerp(var9, var5);
         }

         var8 = Mth.lerp(var5, var8, 26.0F);
      }

      var1.mulPose(var10);
      var1.scale(1.0F, -1.0F, 1.0F);
      var1.translate(0.0F, -var8 / 16.0F, 0.0F);
      ShovelModel.render(var1, var2, var3);
      var1.popPose();
   }

   private static float outside(LivingEntity var0) {
      boolean var1 = digging(var0);
      double[] var2 = OUTSIDE.get(var0);
      if (var2 == null) {
         if (!var1) {
            return 0.0F;
         }

         OUTSIDE.put(var0, var2 = new double[]{0.0, Util.getMillis(), 0.0});
      }

      long var3 = Util.getMillis();
      var2[0] = Mth.clamp(var2[0] + (var1 ? 1.0 : -1.0) * Math.min(100.0, var3 - var2[1]) / 250.0, 0.0, 1.0);
      var2[1] = var3;
      if (var1) {
         var2[2] = (var0.getTicksUsingItem() + Minecraft.getInstance().getFrameTime()) / 20.0F;
      }

      if (var2[0] <= 0.0 && !var1) {
         OUTSIDE.remove(var0);
      }

      return (float)(var2[0] * var2[0] * (3.0 - 2.0 * var2[0]));
   }

   public static void pose(LivingEntity var0, PlayerModel<?> var1) {
      if (var0 instanceof Player var2 && (digging(var2) || OUTSIDE.containsKey(var2))) {
         float var3 = holdsShovel(var2) ? outside(var2) : 0.0F;
         if (!(var3 <= 0.0F)) {
            float var4 = (float)OUTSIDE.get(var2)[2];
            float[] var5 = ShovelAnim.sample("animation.shovel.dig_3p", "rightArm", "rotation", var4);
            float[] var6 = ShovelAnim.sample("animation.shovel.dig_3p", "leftArm", "rotation", var4);
            if (var5 != null) {
               var1.rightArm.xRot = Mth.lerp(var3, var1.rightArm.xRot, (float)Math.toRadians(var5[0]));
               var1.rightArm.yRot = Mth.lerp(var3, var1.rightArm.yRot, (float)Math.toRadians(var5[1]));
               var1.rightArm.zRot = Mth.lerp(var3, var1.rightArm.zRot, (float)Math.toRadians(var5[2]));
            }

            if (var6 != null) {
               var1.leftArm.xRot = Mth.lerp(var3, var1.leftArm.xRot, (float)Math.toRadians(var6[0]));
               var1.leftArm.yRot = Mth.lerp(var3, var1.leftArm.yRot, (float)Math.toRadians(var6[1]));
               var1.leftArm.zRot = Mth.lerp(var3, var1.leftArm.zRot, (float)Math.toRadians(var6[2]));
            }

            var1.rightSleeve.copyFrom(var1.rightArm);
            var1.leftSleeve.copyFrom(var1.leftArm);
         }
      }
   }
}
