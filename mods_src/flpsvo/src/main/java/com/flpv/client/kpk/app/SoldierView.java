package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.view.DollOnFoot;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Arrays;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class SoldierView {
   static final float ASPECT = 0.66F;
   static final float BLOCKS = 2.22F;
   static final float GROUND = 0.1F;
   private static final long EVERY_NS = 33000000L;
   private static final long SEEN_MS = 300L;
   private static final long FREE_MS = 10000L;
   static final float TURN = 17.0F;
   private static TextureTarget target;
   private static boolean ready;
   private static boolean failed;
   private static long seen;
   private static long taken;
   private static int wanted = 900;
   private static float toX;
   private static float toY;
   private static float lookX;
   private static float lookY;
   private static final double[] STANCE = new double[47];

   private SoldierView() {
   }

   static int look(int var0, float var1, float var2) {
      seen = System.currentTimeMillis();
      wanted = Mth.clamp((var0 * 2 + 63) / 64 * 64, 384, 1408);
      toX = Mth.clamp(var1, -1.0F, 1.0F);
      toY = Mth.clamp(var2, -1.0F, 1.0F);
      return ready && target != null ? target.getColorTextureId() : 0;
   }

   static boolean failed() {
      return failed;
   }

   static boolean there() {
      return ready;
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (seen != 0L && !failed && var0.phase == Phase.START) {
         long var1 = System.currentTimeMillis() - seen;
         long var3 = System.nanoTime();
         if (var1 > 300L) {
            if (var1 > 10000L) {
               free();
            }
         } else if (var3 - taken >= 33000000L) {
            Minecraft var5 = Minecraft.getInstance();
            LocalPlayer var6 = var5.player;
            if (var6 != null && var5.level != null && !var6.isSleeping() && (var6.getPose() == Pose.STANDING || var6.getPose() == Pose.CROUCHING)) {
               float var7 = 1.0F - (float)Math.exp(-Math.min(0.2F, (float)(var3 - taken) / 1.0E9F) * 7.0F);
               taken = var3;
               lookX = lookX + (toX - lookX) * var7;
               lookY = lookY + (toY - lookY) * var7;

               try {
                  shoot(var5, var6, var3 / 1.0E9);
                  ready = true;
               } catch (Throwable var9) {
                  failed = true;
                  ready = false;
                  FLPV.LOGGER.warn("flpv: the figure of the statistics was not drawn: {}", var9.toString());
                  var5.getMainRenderTarget().bindWrite(true);
               }
            }
         }
      }
   }

   static void free() {
      if (target != null) {
         target.destroyBuffers();
      }

      target = null;
      ready = false;
      seen = 0L;
   }

   private static void shoot(Minecraft var0, LocalPlayer var1, double var2) {
      int var4 = wanted;
      int var5 = Math.round(var4 * 0.66F);
      if (target == null || target.height != var4) {
         if (target != null) {
            target.destroyBuffers();
         }

         target = new TextureTarget(var5, var4, true, Minecraft.ON_OSX);
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         target.setFilterMode(9729);
      }

      Matrix4f var6 = RenderSystem.getProjectionMatrix();
      VertexSorting var7 = RenderSystem.getVertexSorting();
      PoseStack var8 = RenderSystem.getModelViewStack();
      float var9 = var1.yBodyRot;
      float var10 = var1.yBodyRotO;
      float var11 = var1.getYRot();
      float var12 = var1.yRotO;
      float var13 = var1.getXRot();
      float var14 = var1.xRotO;
      float var15 = var1.yHeadRot;
      float var16 = var1.yHeadRotO;
      boolean var17 = var0.options.hideGui;
      CameraType var18 = var0.options.getCameraType();
      int var19 = var1.hurtTime;
      int var20 = var1.getInventory().selected;
      ItemStack var21 = var20 >= 0 && var20 < 9 ? (ItemStack)var1.getInventory().items.get(var20) : ItemStack.EMPTY;
      ItemStack var22 = (ItemStack)var1.getInventory().offhand.get(0);
      EntityRenderDispatcher var23 = var0.getEntityRenderDispatcher();
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      var8.pushPose();

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, var5, var4, 0.0F, -3000.0F, 3000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         var8.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         FogRenderer.setupNoFog();
         var0.options.hideGui = true;
         var0.options.setCameraType(CameraType.FIRST_PERSON);
         var1.hurtTime = 0;
         if (!var21.isEmpty()) {
            var1.getInventory().items.set(var20, ItemStack.EMPTY);
         }

         if (!var22.isEmpty()) {
            var1.getInventory().offhand.set(0, ItemStack.EMPTY);
         }

         float var24 = 163.0F;
         float var25 = 17.0F - lookX * 24.0F;
         float var26 = 1.0F + lookY * 13.0F;
         var1.yBodyRot = var1.yBodyRotO = var24;
         var1.setYRot(var24);
         var1.yRotO = var24;
         var1.setXRot(var26);
         var1.xRotO = var26;
         var1.yHeadRot = var1.yHeadRotO = var24 + var25;
         if (BodyScenes.register()) {
            BodyScenes.stand(var1, stance(STANCE, "slim".equals(var1.getModelName()), var24, var25, var26, var2));
         }

         float var27 = var4 / 2.22F;
         PoseStack var28 = new PoseStack();
         var28.translate(var5 / 2.0F, var4 - 0.1F * var27, 0.0F);
         var28.mulPoseMatrix(new Matrix4f().scaling(var27, var27, -var27));
         var28.mulPose(new Quaternionf().rotateZ((float) Math.PI));
         Lighting.setupForEntityInInventory();
         var23.overrideCameraOrientation(new Quaternionf());
         var23.setRenderShadow(false);
         BufferSource var29 = var0.renderBuffers().bufferSource();
         DollOnFoot.begin(var1);
         RenderSystem.runAsFancy(() -> var23.render(var1, 0.0, 0.0, 0.0, 0.0F, 1.0F, var28, var29, 15728880));
         var29.endBatch();
      } finally {
         DollOnFoot.end();
         BodyScenes.stand(null, null);
         var23.setRenderShadow(true);
         if (!var21.isEmpty()) {
            var1.getInventory().items.set(var20, var21);
         }

         if (!var22.isEmpty()) {
            var1.getInventory().offhand.set(0, var22);
         }

         var0.options.hideGui = var17;
         var0.options.setCameraType(var18);
         var1.hurtTime = var19;
         var1.yBodyRot = var9;
         var1.yBodyRotO = var10;
         var1.setYRot(var11);
         var1.yRotO = var12;
         var1.setXRot(var13);
         var1.xRotO = var14;
         var1.yHeadRot = var15;
         var1.yHeadRotO = var16;
         Lighting.setupFor3DItems();
         var8.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(var6, var7);
         var0.getMainRenderTarget().bindWrite(true);
      }
   }

   static double[] stance(double[] var0, boolean var1, float var2, float var3, float var4, double var5) {
      double var7 = Math.sin(var5 * 1.7);
      double var9 = Math.sin(var5 * 0.53);
      double var11 = 0.16 * var7;
      double var13 = 0.18 * var9;
      Arrays.fill(var0, 0.0);
      var0[0] = var2;
      var0[1] = var13;
      var0[2] = -var11;
      var0[3] = 0.25;
      var0[4] = 0.035 - 0.012 * var7;
      var0[5] = 0.006 * var9;
      var0[6] = 1.0;
      var0[7] = Math.toRadians(var4);
      var0[8] = Math.toRadians(var3);
      var0[9] = 0.02 * var9;
      double var15 = var1 ? 5.5 : 6.0;
      limb(var0, 0, -var15 + var13, -var11, 0.25, -4.7 + var13 * 0.6, 9.7, -3.1, -13.0, 4.4, 3.4);
      limb(var0, 1, var15 + var13, -var11, 0.25, 4.7 + var13 * 0.6, 9.7, -3.1, 13.0, 4.4, 3.4);
      limb(var0, 2, -2.1 + var13 * 0.4, 12.0, 0.2, -3.1, 23.95, 0.9, -3.2, 18.0, -6.0);
      limb(var0, 3, 2.1 + var13 * 0.4, 12.0, 0.2, 3.2, 23.95, -1.3, 3.3, 18.0, -6.0);
      return var0;
   }

   private static void limb(double[] var0, int var1, double... var2) {
      System.arraycopy(var2, 0, var0, 11 + 9 * var1, 9);
   }
}
