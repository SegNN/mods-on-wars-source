package com.flpv.weed.client;

import com.flpv.weed.WeedPotBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public abstract class WeedPotGame extends Screen {
   static final ResourceLocation POT_TEXTURE = new ResourceLocation("flpv", "textures/block/weed_pot.png");
   static final ResourceLocation WHITE = new ResourceLocation("flpv", "textures/misc/weed_white.png");
   static final float INNER = 4.0F;
   static final float OUTER = 5.5F;
   static final float RIM = 9.0F;
   static final float SOIL_FULL = 7.5F;
   static final RandomSource RANDOM = RandomSource.create();
   private static final float INTRO_S = 0.7F;
   static final float REACH = 0.55F;
   static WeedPotGame active;
   static double fov = 70.0;
   private static long lastFrame;
   protected final BlockPos pos;
   protected final long openedAt = System.currentTimeMillis();
   private final float startYaw;
   private final float startPitch;
   protected boolean holding;
   protected double mouseX;
   protected double mouseY;
   protected long doneAt;
   private boolean sent;
   private boolean started;
   private boolean hideGuiBefore;

   protected WeedPotGame(String var1, BlockPos var2) {
      super(Component.literal(var1));
      this.pos = var2;
      LocalPlayer var3 = Minecraft.getInstance().player;
      this.startYaw = var3 == null ? 0.0F : var3.getYRot();
      this.startPitch = var3 == null ? 0.0F : var3.getXRot();
   }

   static void start(WeedPotGame var0) {
      active = var0;
      Minecraft.getInstance().setScreen(var0);
   }

   protected abstract void step(LocalPlayer var1, float var2);

   protected abstract void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3);

   protected abstract boolean ready(LocalPlayer var1);

   protected abstract void sendCancel();

   protected abstract void sendDone();

   protected boolean inPlace(Minecraft var1) {
      return var1.level.getBlockState(this.pos).getBlock() instanceof WeedPotBlock && var1.player.distanceToSqr(this.pos.getCenter()) <= 36.0;
   }

   protected void cleanup() {
   }

   protected void init() {
      Minecraft var1 = Minecraft.getInstance();
      if (!this.started) {
         this.started = true;
         this.hideGuiBefore = var1.options.hideGui;
         GLFW.glfwSetCursorPos(var1.getWindow().getWindow(), var1.getWindow().getScreenWidth() / 2.0, var1.getWindow().getScreenHeight() / 2.0);
      }

      var1.options.hideGui = true;
      GLFW.glfwSetInputMode(var1.getWindow().getWindow(), 208897, 212994);
      this.mouseX = this.width / 2.0;
      this.mouseY = this.height / 2.0;
   }

   public void removed() {
      Minecraft var1 = Minecraft.getInstance();
      var1.options.hideGui = this.hideGuiBefore;
      GLFW.glfwSetInputMode(var1.getWindow().getWindow(), 208897, 212993);
      this.cleanup();
      if (active == this) {
         active = null;
      }

      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      if (!this.sent) {
         this.sent = true;
         this.sendCancel();
      }

      super.onClose();
   }

   public void tick() {
      Minecraft var1 = Minecraft.getInstance();
      boolean var2 = var1.player == null || var1.level == null || !this.ready(var1.player) || !this.inPlace(var1);
      if (var2 && !this.sent) {
         this.onClose();
      } else {
         if (this.doneAt > 0L && System.currentTimeMillis() - this.doneAt > 1100L) {
            if (!this.sent) {
               this.sent = true;
               this.sendDone();
            }

            super.onClose();
         }
      }
   }

   protected float intro() {
      float var1 = Mth.clamp((float)(System.currentTimeMillis() - this.openedAt) / 1000.0F / 0.7F, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   protected double viewHalf() {
      return 0.8;
   }

   protected Vec3 target() {
      return new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 0.55, this.pos.getZ() + 0.5);
   }

   private void aim(LocalPlayer var1) {
      Vec3 var2 = this.target().subtract(var1.getEyePosition());
      float var3 = (float)(Mth.atan2(var2.z, var2.x) * 180.0F / (float)Math.PI) - 90.0F;
      float var4 = (float)(-(Mth.atan2(var2.y, Math.sqrt(var2.x * var2.x + var2.z * var2.z)) * 180.0F / (float)Math.PI));
      float var5 = this.intro();
      float var6 = Mth.rotLerp(var5, this.startYaw, var3);
      float var7 = Mth.lerp(var5, this.startPitch, var4);
      var1.setYRot(var6);
      var1.yRotO = var6;
      var1.setYHeadRot(var6);
      var1.yHeadRotO = var6;
      var1.setXRot(var7);
      var1.xRotO = var7;
   }

   protected static Vec3[] basis(LocalPlayer var0) {
      Vec3 var1 = var0.getLookAngle();
      Vec3 var2 = new Vec3(var1.x, 0.0, var1.z);
      var2 = var2.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : var2.normalize();
      return new Vec3[]{new Vec3(-var2.z, 0.0, var2.x), var2};
   }

   protected Vec3 hover(LocalPlayer var1, double var2) {
      return this.hover(var1, var2, 0.55F);
   }

   protected Vec3 hover(LocalPlayer var1, double var2, double var4) {
      Vec3[] var6 = basis(var1);
      Vec3 var7 = var6[0];
      Vec3 var8 = var6[1];
      float var9 = (float)(System.currentTimeMillis() - this.openedAt) / 1000.0F;
      float var10 = Math.max(1.0F, this.height * 0.42F);
      double var11 = Mth.clamp((this.mouseX - this.width / 2.0) / var10, -1.0, 1.0) * var4;
      double var13 = Mth.clamp((this.height / 2.0 - this.mouseY) / var10, -1.0, 1.0) * var4;
      var11 += 0.03 * Math.sin(var9 * 1.3) + 0.015 * Math.sin(var9 * 3.7);
      var13 += 0.025 * Math.sin(var9 * 1.1 + 1.0) + 0.012 * Math.sin(var9 * 4.3);
      Vec3 var15 = new Vec3(this.pos.getX() + 0.5, this.pos.getY() + var2, this.pos.getZ() + 0.5)
         .add(var7.scale(var11))
         .add(var8.scale(var13));
      float var16 = this.intro();
      if (var16 >= 1.0F) {
         return var15;
      } else {
         Vec3 var17 = var1.getEyePosition().add(var7.scale(0.35)).add(var8.scale(0.5)).add(0.0, -0.55, 0.0);
         return var17.lerp(var15, var16);
      }
   }

   @SubscribeEvent
   public static void fov(ComputeFov var0) {
      WeedPotGame var1 = active;
      LocalPlayer var2 = Minecraft.getInstance().player;
      if (var1 != null && var2 != null) {
         double var3 = var1.target().distanceTo(var2.getEyePosition());
         double var5 = Math.min(var0.getFOV(), Math.max(25.0, 2.0 * Math.toDegrees(Math.atan(var1.viewHalf() / Math.max(0.5, var3)))));
         var0.setFOV(Mth.lerp(var1.intro(), var0.getFOV(), var5));
         fov = var0.getFOV();
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent var0) {
      if (active != null) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void level(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft var1 = Minecraft.getInstance();
         long var2 = System.nanoTime();
         float var4 = lastFrame == 0L ? 0.0F : Math.min(0.05F, (float)(var2 - lastFrame) / 1.0E9F);
         lastFrame = var2;
         if (var1.level != null && var1.player != null) {
            WeedPotGame var5 = active;
            if (var5 != null) {
               var5.aim(var1.player);
               var5.step(var1.player, var4);
            }

            WeedPourGame.stepClumps(var4);
            WeedDumpGame.stepClumps(var4);
            WeedWaterGame.stepDrops(var4);
            if (var5 != null || !WeedPourGame.idle() || !WeedWaterGame.idle() || !WeedDumpGame.idle()) {
               Vec3 var6 = var0.getCamera().getPosition();
               PoseStack var7 = var0.getPoseStack();
               BufferSource var8 = var1.renderBuffers().bufferSource();
               var7.pushPose();
               var7.translate(-var6.x, -var6.y, -var6.z);
               if (var5 != null) {
                  var5.draw(var7, var8, var1.player);
               }

               WeedPourGame.drawClumps(var7, var8);
               WeedDumpGame.drawClumps(var7, var8);
               WeedWaterGame.drawDrops(var7, var8);
               var7.popPose();
               var8.endBatch();
               WeedOutline.finish(var0.getPartialTick());
            }
         } else {
            WeedPourGame.clear();
            WeedDumpGame.clear();
            WeedWaterGame.clear();
         }
      }
   }

   static void arm(PoseStack var0, MultiBufferSource var1, LocalPlayer var2, Vec3 var3, Vec3 var4, float var5, float var6) {
      if (!var2.isInvisible() && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(var2) instanceof PlayerRenderer var7) {
         boolean var12 = var2.getMainArm() == HumanoidArm.RIGHT;
         Vec3 var9 = var4.normalize().scale(-1.0);
         Vec3 var10 = var3.subtract(var9.scale(0.625F * var6));
         var0.pushPose();
         var0.translate(var10.x, var10.y, var10.z);
         var0.mulPose(new Quaternionf().rotateTo(0.0F, 1.0F, 0.0F, (float)var9.x, (float)var9.y, (float)var9.z));
         var0.scale(var5, var6, var5);
         var0.translate(var12 ? 0.3125F : -0.3125F, -0.125F, 0.0F);
         int var11 = LevelRenderer.getLightColor(var2.level(), BlockPos.containing(var3));
         if (var12) {
            var7.renderRightHand(var0, var1, var11, var2);
         } else {
            var7.renderLeftHand(var0, var1, var11, var2);
         }

         var0.popPose();
      }
   }

   static void vertex(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      int var9,
      float var10,
      float var11,
      float var12
   ) {
      var0.vertex(var1, var3, var4, var5)
         .color(var8 >> 16 & 0xFF, var8 >> 8 & 0xFF, var8 & 0xFF, var8 >>> 24)
         .uv(var6, var7)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var9)
         .normal(var2, var10, var11, var12)
         .endVertex();
   }

   static void flat(
      VertexConsumer var0,
      PoseStack var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      int var11,
      int var12
   ) {
      Matrix4f var13 = var1.last().pose();
      Matrix3f var14 = var1.last().normal();
      vertex(var0, var13, var14, var2, var6, var3, var7, var8, var11, var12, 0.0F, 1.0F, 0.0F);
      vertex(var0, var13, var14, var2, var6, var5, var7, var10, var11, var12, 0.0F, 1.0F, 0.0F);
      vertex(var0, var13, var14, var4, var6, var5, var9, var10, var11, var12, 0.0F, 1.0F, 0.0F);
      vertex(var0, var13, var14, var4, var6, var3, var9, var8, var11, var12, 0.0F, 1.0F, 0.0F);
   }

   static void cube(
      VertexConsumer var0, PoseStack var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10, int var11
   ) {
      box(var0, var1, var2 - var5, var3 - var5, var4 - var5, var2 + var5, var3 + var5, var4 + var5, var6, var7, var8, var9, var10, var11);
   }

   static void box(
      VertexConsumer var0,
      PoseStack var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      int var12,
      int var13
   ) {
      Matrix4f var14 = var1.last().pose();
      Matrix3f var15 = var1.last().normal();
      float[][] var16 = new float[][]{
         {0.0F, 1.0F, 0.0F, var2, var6, var4, var2, var6, var7, var5, var6, var7, var5, var6, var4},
         {0.0F, -1.0F, 0.0F, var2, var3, var4, var5, var3, var4, var5, var3, var7, var2, var3, var7},
         {0.0F, 0.0F, -1.0F, var2, var3, var4, var2, var6, var4, var5, var6, var4, var5, var3, var4},
         {0.0F, 0.0F, 1.0F, var2, var3, var7, var5, var3, var7, var5, var6, var7, var2, var6, var7},
         {-1.0F, 0.0F, 0.0F, var2, var3, var4, var2, var3, var7, var2, var6, var7, var2, var6, var4},
         {1.0F, 0.0F, 0.0F, var5, var3, var4, var5, var6, var4, var5, var6, var7, var5, var3, var7}
      };

      for (float[] var20 : var16) {
         vertex(var0, var14, var15, var20[3], var20[4], var20[5], var8, var9, var12, var13, var20[0], var20[1], var20[2]);
         vertex(var0, var14, var15, var20[6], var20[7], var20[8], var8, var11, var12, var13, var20[0], var20[1], var20[2]);
         vertex(var0, var14, var15, var20[9], var20[10], var20[11], var10, var11, var12, var13, var20[0], var20[1], var20[2]);
         vertex(var0, var14, var15, var20[12], var20[13], var20[14], var10, var9, var12, var13, var20[0], var20[1], var20[2]);
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
   }

   public void mouseMoved(double var1, double var3) {
      this.mouseX = var1;
      this.mouseY = var3;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.holding = true;
      }

      return true;
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.holding = false;
      }

      return true;
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      this.mouseX = var1;
      this.mouseY = var3;
      return true;
   }
}
