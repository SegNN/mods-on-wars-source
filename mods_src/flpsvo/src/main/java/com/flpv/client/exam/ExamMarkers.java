package com.flpv.client.exam;

import com.flpv.FLPV;
import com.flpv.client.render.FLPVLateRenderAccess;
import com.flpv.client.render.GroundLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ExamMarkers {
   private static final int SAND = 15324852;
   private static final int LIGHT = 16773590;
   private static final int GLOW = 16762726;
   private static final int DARK = 1709069;
   private static final int SEG = 48;
   private static final float[] COS = new float[49];
   private static final float[] SIN = new float[49];
   private static final int TM = 40;
   private static final int TS = 8;
   private static final float TUBE = 0.38F;
   private static final float POLE = 3.6F;
   private static final float THICK = 0.16F;
   private static final int STRIPES = 6;
   private static final long BURST = 550L;
   private static volatile ExamMarkers.Route route;
   private static volatile double[] preview;
   private static float[] previewGround;
   private static volatile String caption;
   private static long passedAt;
   private static int ticks;
   private static VertexConsumer vc;
   private static Matrix4f m;
   private static float cr;
   private static float cg;
   private static float cb;
   private static float ca;
   private static float leftX;
   private static float leftZ;

   private ExamMarkers() {
   }

   static void clear() {
      route = null;
      preview = null;
   }

   static ExamMarkers.Route route() {
      return route;
   }

   static double[] courseStart() {
      return preview;
   }

   static String caption() {
      return caption;
   }

   static long passedAt() {
      return passedAt;
   }

   static void receiveRoute(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      int var2 = Math.min(64, var0.readVarInt());
      double[] var3 = new double[var2];
      double[] var4 = new double[var2];
      double[] var5 = new double[var2];

      for (int var6 = 0; var6 < var2; var6++) {
         var3[var6] = var0.readDouble();
         var4[var6] = var0.readDouble();
         var5[var6] = var0.readDouble();
      }

      int var43 = var0.readVarInt();
      if (var1 != 0 && var2 != 0) {
         float var7 = var0.readFloat();
         float var8 = var0.readFloat();
         boolean var9 = var0.isReadable() && var0.readBoolean();
         caption = var0.isReadable() ? var0.readUtf(60) : "";
         boolean var10 = var0.isReadable();
         float var11 = var10 ? var0.readFloat() : 0.0F;
         double var12 = var10 ? var0.readDouble() : var3[0];
         double var14 = var10 ? var0.readDouble() : var5[0];
         ExamMarkers.Route var16 = route;
         if (var16 != null
            && var16.kind() == var1
            && var16.x().length == var2
            && !var16.preview()
            && !var9
            && var16.x()[0] == var3[0]
            && var16.z()[0] == var5[0]) {
            if (var43 > var16.next()) {
               passedAt = System.currentTimeMillis();
            }

            route = new ExamMarkers.Route(
               var1, var3, var4, var5, var43, var7, var8, var16.rings(), var16.dirX(), var16.dirZ(), var16.ground(), Long.MAX_VALUE, var11, var12, var14
            );
         } else {
            ExamMarkers.Ring[] var17 = new ExamMarkers.Ring[var2];
            float[] var18 = new float[var2];
            float[] var19 = new float[var2];

            for (int var20 = 0; var20 < var2; var20++) {
               double var21 = var20 > 0 ? var3[var20 - 1] : var12;
               double var23 = var20 > 0 ? var5[var20 - 1] : var14;
               double var25 = var3[var20] - var21;
               double var27 = var5[var20] - var23;
               double var29 = Math.sqrt(var25 * var25 + var27 * var27);
               double var31 = var20 < var2 - 1 ? var3[var20 + 1] - var3[var20] : 0.0;
               double var33 = var20 < var2 - 1 ? var5[var20 + 1] - var5[var20] : 0.0;
               double var35 = Math.sqrt(var31 * var31 + var33 * var33);
               double var37 = (var29 > 0.5 ? var25 / var29 : 0.0) + (var35 > 0.5 ? var31 / var35 : 0.0);
               double var39 = (var29 > 0.5 ? var27 / var29 : 0.0) + (var35 > 0.5 ? var33 / var35 : 0.0);
               double var41 = Math.sqrt(var37 * var37 + var39 * var39);
               if (var41 < 0.35) {
                  var37 = var29 > 0.5 ? var25 : var31;
                  var39 = var29 > 0.5 ? var27 : var33;
                  var41 = Math.sqrt(var37 * var37 + var39 * var39);
               }

               var18[var20] = var41 < 0.001 ? 0.0F : (float)(var37 / var41);
               var19[var20] = var41 < 0.001 ? 1.0F : (float)(var39 / var41);
            }

            if (var1 == 3) {
               for (int var44 = 0; var44 < var2 - 1; var44++) {
                  boolean var45 = var44 == 0;
                  var17[var44] = torus(
                     new Vector3f(
                        (float)(var45 ? var3[1] - var3[0] : var3[var44] - var3[var44 - 1]),
                        (float)(var45 ? var4[1] - var4[0] : var4[var44] - var4[var44 - 1]),
                        (float)(var45 ? var5[1] - var5[0] : var5[var44] - var5[var44 - 1])
                     ),
                     var7
                  );
               }
            }

            route = new ExamMarkers.Route(
               var1,
               var3,
               var4,
               var5,
               var43,
               var7,
               var8,
               var17,
               var18,
               var19,
               new float[var2][],
               var9 ? System.currentTimeMillis() + 60000L : Long.MAX_VALUE,
               var11,
               var12,
               var14
            );
            ticks = 0;
         }
      } else {
         route = null;
      }
   }

   static void receivePreview(FriendlyByteBuf var0) {
      if (!var0.readBoolean()) {
         preview = null;
      } else {
         previewGround = null;
         preview = new double[]{var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readFloat()};
         ticks = 0;
      }
   }

   private static ExamMarkers.Ring torus(Vector3f var0, float var1) {
      if (var0.lengthSquared() < 1.0E-6F) {
         var0.set(0.0F, 0.0F, 1.0F);
      }

      var0.normalize();
      Vector3f var2 = Math.abs(var0.y()) < 0.95F
         ? new Vector3f(0.0F, 1.0F, 0.0F).cross(var0).normalize()
         : new Vector3f(1.0F, 0.0F, 0.0F).cross(var0).normalize();
      Vector3f var3 = new Vector3f(var0).cross(var2).normalize();
      float[] var4 = new float[960];
      float[] var5 = new float[320];

      for (int var6 = 0; var6 < 40; var6++) {
         double var7 = (Math.PI * 2) * var6 / 40.0;
         float var9 = (float)Math.cos(var7);
         float var10 = (float)Math.sin(var7);
         float var11 = var2.x() * var9 + var3.x() * var10;
         float var12 = var2.y() * var9 + var3.y() * var10;
         float var13 = var2.z() * var9 + var3.z() * var10;

         for (int var14 = 0; var14 < 8; var14++) {
            double var15 = (Math.PI * 2) * var14 / 8.0;
            float var17 = (float)Math.cos(var15);
            float var18 = (float)Math.sin(var15);
            int var19 = (var6 * 8 + var14) * 3;
            var4[var19] = var11 * (var1 + 0.38F * var17) + var0.x() * 0.38F * var18;
            var4[var19 + 1] = var12 * (var1 + 0.38F * var17) + var0.y() * 0.38F * var18;
            var4[var19 + 2] = var13 * (var1 + 0.38F * var17) + var0.z() * 0.38F * var18;
            float var20 = var12 * var17 + var0.y() * var18;
            var5[var6 * 8 + var14] = 0.8F + 0.2F * Math.max(-1.0F, Math.min(1.0F, var20 * 0.5F + var17 * 0.5F));
         }
      }

      return new ExamMarkers.Ring(var4, var5, var0.x(), var0.y(), var0.z());
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         ExamMarkers.Route var1 = route;
         double[] var2 = preview;
         Minecraft var3 = Minecraft.getInstance();
         if ((var1 != null || var2 != null) && var3.level != null && var3.player != null && ticks++ % 20 == 0) {
            if (var2 != null) {
               previewGround = sample(var3.level, var2[0], var2[1], var2[2], (float)var2[3], previewGround);
            }

            if (var1 != null) {
               int var4 = var1.preview() ? 0 : Math.max(0, var1.next());
               int var5 = var1.preview() ? var1.last() : Math.min(var1.last(), var4 + 1);

               for (int var6 = var4; var6 <= var5; var6++) {
                  if (var1.kind() != 3 || var6 >= var1.last()) {
                     double var7 = var1.x()[var6] - var3.player.getX();
                     double var9 = var1.z()[var6] - var3.player.getZ();
                     if (var7 * var7 + var9 * var9 < 32400.0) {
                        var1.ground()[var6] = sample(
                           var3.level,
                           var1.x()[var6],
                           var1.y()[var6],
                           var1.z()[var6],
                           var6 == var1.last() ? var1.finalR() : var1.markR(),
                           var1.ground()[var6]
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static float[] sample(ClientLevel var0, double var1, double var3, double var5, float var7, float[] var8) {
      float[] var9 = var8 != null ? var8 : new float[49];
      MutableBlockPos var10 = new MutableBlockPos();

      for (int var11 = 0; var11 <= 48; var11++) {
         double var12 = var11 == 48 ? var1 : var1 + COS[var11] * var7;
         double var14 = var11 == 48 ? var5 : var5 + SIN[var11] * var7;
         var9[var11] = (float)(GroundLevel.at(var0, var10, var12, var14, Mth.floor(var3 + 0.01), (float)var3) - var3);
      }

      return var9;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         ExamMarkers.Route var1 = route;
         double[] var2 = preview;
         if (var1 != null || var2 != null) {
            Minecraft var3 = Minecraft.getInstance();
            if (var3.level != null && var3.player != null) {
               long var4 = System.currentTimeMillis();
               if (var1 != null && var4 > var1.until()) {
                  route = null;
                  var1 = null;
                  if (var2 == null) {
                     return;
                  }
               }

               try {
                  draw(var0, var3, var1, var2, var4);
               } catch (Throwable var7) {
                  FLPV.LOGGER.error("Exam markers failed", var7);
                  route = null;
                  preview = null;
               }
            }
         }
      }
   }

   private static void ink(int var0, float var1) {
      cr = (var0 >> 16 & 0xFF) / 255.0F;
      cg = (var0 >> 8 & 0xFF) / 255.0F;
      cb = (var0 & 0xFF) / 255.0F;
      ca = Mth.clamp(var1, 0.0F, 1.0F);
   }

   private static void put(float var0, float var1, float var2, float var3) {
      vc.vertex(m, var0, var1, var2).color(cr, cg, cb, var3).endVertex();
   }

   private static void put(float var0, float var1, float var2) {
      vc.vertex(m, var0, var1, var2).color(cr, cg, cb, ca).endVertex();
   }

   private static void draw(RenderLevelStageEvent var0, Minecraft var1, ExamMarkers.Route var2, double[] var3, long var4) {
      Camera var6 = var0.getCamera();
      Vec3 var7 = var6.getPosition();
      PoseStack var8 = FLPVLateRenderAccess.viewPose(var0);
      BufferSource var9 = var1.renderBuffers().bufferSource();
      vc = var9.getBuffer(RenderType.debugQuads());
      m = var8.last().pose();
      Vector3f var10 = var6.getLeftVector();
      float var11 = Math.max(0.001F, Mth.sqrt(var10.x() * var10.x() + var10.z() * var10.z()));
      leftX = var10.x() / var11;
      leftZ = var10.z() / var11;
      if (var2 != null) {
         boolean var12 = var2.preview();
         int var13 = var12 ? 0 : Math.max(0, var2.next());
         int var14 = var12 ? var2.last() : Math.min(var2.last(), var13 + 1);

         for (int var15 = var14; var15 >= var13; var15--) {
            mark(var2, var15, var7, !var12 && var15 != var13 ? 0.34F : 1.0F, var12 || var15 == var13, var4);
         }

         float var23 = (float)(var4 - passedAt) / 550.0F;
         if (!var12 && var23 < 1.0F && var2.next() > 0 && var2.next() <= var2.last()) {
            burst(var2, var2.next() - 1, var7, var23);
         }
      }

      if (var3 != null) {
         float var19 = (float)(var3[0] - var7.x);
         float var21 = (float)(var3[1] - var7.y);
         float var22 = (float)(var3[2] - var7.z);
         ring(var19, var21, var22, (float)var3[3], 0.3F, previewGround, 1.0F, false, var4);
         beam(var19, var21 + 2.6F, var22, 24.0F, 0.5F);
         falling(var19, var21 + 2.2F, var22, 2.2F, 0.42F, 1.0F, var4);
      }

      vc = null;
      Object var20 = FLPVLateRenderAccess.begin(var0);

      try {
         var9.endBatch(RenderType.debugQuads());
      } finally {
         FLPVLateRenderAccess.end(var20);
      }
   }

   private static void mark(ExamMarkers.Route var0, int var1, Vec3 var2, float var3, boolean var4, long var5) {
      float var7 = (float)(var0.x()[var1] - var2.x);
      float var8 = (float)(var0.y()[var1] - var2.y);
      float var9 = (float)(var0.z()[var1] - var2.z);
      boolean var10 = var1 == var0.last();
      float var11 = var4 ? 0.86F + 0.14F * Mth.sin((float)var5 / 260.0F) : 1.0F;
      float[] var12 = var0.ground()[var1];
      if (var0.kind() == 3) {
         if (!var10) {
            ExamMarkers.Ring var16 = var0.rings()[var1];
            torus(var7, var8, var9, var16, 1.0F, var4 ? 16762726 : 15324852, (var4 ? 0.96F : 1.2F) * var3 * var11);
            if (var4) {
               through(var7, var8, var9, var16, var0.markR(), var5);
            }
         } else {
            landing(var7, var8, var9, var0.finalR(), var12, var3, var4, var5);
         }
      } else {
         float var13 = var10 ? var0.finalR() : var0.markR();
         float var14 = var0.dirX()[var1];
         float var15 = var0.dirZ()[var1];
         ring(var7, var8, var9, var13, var0.kind() == 4 ? 0.22F : 0.34F, var12, var3 * var11, var10, var5);
         if (var0.kind() == 2 || var10) {
            gate(var7, var8, var9, var13, var14, var15, var12, var3, var10);
         }

         if (var4) {
            if (!var10) {
               arrows(var7, var8, var9, var13, var14, var15, var12, var5);
            }

            beam(var7, var8 + (var0.kind() != 2 && !var10 ? 2.6F : 4.6F), var9, 42.0F, 0.72F);
            if (var0.kind() == 4 && !var10) {
               falling(var7, var8 + 2.2F, var9, 1.8F, 0.36F, 1.0F, var5);
            }
         }
      }
   }

   private static float at(float[] var0, int var1) {
      return var0 == null ? 0.0F : var0[var1];
   }

   private static void ring(float var0, float var1, float var2, float var3, float var4, float[] var5, float var6, boolean var7, long var8) {
      float var10 = var3 - var4;
      float var11 = var3 + var4 * 1.6F;
      float var12 = var4 * 0.28F;

      for (int var13 = 0; var13 < 48; var13++) {
         int var14 = (var13 + 1) % 48;
         float var15 = COS[var13];
         float var16 = SIN[var13];
         float var17 = COS[var13 + 1];
         float var18 = SIN[var13 + 1];
         float var19 = var1 + at(var5, var13) + 0.06F;
         float var20 = var1 + at(var5, var14) + 0.06F;
         boolean var21 = var7 && (var13 / 2 & 1) == 0;
         if (!var7) {
            ink(1709069, var6 * 0.6F);
            put(var0 + var15 * (var10 - var12), var19, var2 + var16 * (var10 - var12));
            put(var0 + var17 * (var10 - var12), var20, var2 + var18 * (var10 - var12));
            put(var0 + var17 * var10, var20, var2 + var18 * var10);
            put(var0 + var15 * var10, var19, var2 + var16 * var10);
            put(var0 + var15 * var3, var19, var2 + var16 * var3);
            put(var0 + var17 * var3, var20, var2 + var18 * var3);
            put(var0 + var17 * (var3 + var12), var20, var2 + var18 * (var3 + var12));
            put(var0 + var15 * (var3 + var12), var19, var2 + var16 * (var3 + var12));
         }

         ink(var7 ? (var21 ? 1709069 : 16773590) : 16762726, var6 * 0.94F);
         put(var0 + var15 * var10, var19, var2 + var16 * var10);
         put(var0 + var17 * var10, var20, var2 + var18 * var10);
         put(var0 + var17 * var3, var20, var2 + var18 * var3);
         put(var0 + var15 * var3, var19, var2 + var16 * var3);
         if (var7) {
            float var22 = var10 - var4;
            ink(var21 ? 16773590 : 1709069, var6 * 0.92F);
            put(var0 + var15 * var22, var19, var2 + var16 * var22);
            put(var0 + var17 * var22, var20, var2 + var18 * var22);
            put(var0 + var17 * var10, var20, var2 + var18 * var10);
            put(var0 + var15 * var10, var19, var2 + var16 * var10);
         }

         ink(16762726, 0.0F);
         put(var0 + var15 * var3, var19 - 0.02F, var2 + var16 * var3, var6 * 0.4F);
         put(var0 + var17 * var3, var20 - 0.02F, var2 + var18 * var3, var6 * 0.4F);
         put(var0 + var17 * var11, var20 - 0.02F, var2 + var18 * var11, 0.0F);
         put(var0 + var15 * var11, var19 - 0.02F, var2 + var16 * var11, 0.0F);
         put(var0 + var15 * var3, var19, var2 + var16 * var3, var6 * 0.42F);
         put(var0 + var17 * var3, var20, var2 + var18 * var3, var6 * 0.42F);
         put(var0 + var17 * var3, var20 + 0.9F, var2 + var18 * var3, 0.0F);
         put(var0 + var15 * var3, var19 + 0.9F, var2 + var16 * var3, 0.0F);
      }
   }

   private static void gate(float var0, float var1, float var2, float var3, float var4, float var5, float[] var6, float var7, boolean var8) {
      float var9 = -var5;
      float var10 = var4;
      double var11 = Math.atan2(var4, var9);
      int var13 = Math.floorMod((int)Math.round(var11 / (Math.PI * 2) * 48.0), 48);
      int var14 = (var13 + 24) % 48;
      float var15 = at(var6, var13);
      float var16 = at(var6, var14);
      float var17 = Math.max(var15, var16) + 3.6F;
      pole(var0 + var9 * var3, var1 + var15, var2 + var4 * var3, var17 - var15, var7);
      pole(var0 - var9 * var3, var1 + var16, var2 - var4 * var3, var17 - var16, var7);
      if (!var8) {
         ink(16762726, var7 * 0.95F);
         bar(var0, var1 + var17 - 0.24F, var2, var9, var4, var3, 0.24F, 0.07F);
      } else {
         int var18 = Math.max(6, Math.round(var3 * 2.0F / 0.75F));
         float var19 = var3 * 2.0F / var18;
         float var20 = 0.62F;

         for (int var21 = 0; var21 < 2; var21++) {
            for (int var22 = 0; var22 < var18; var22++) {
               ink((var22 + var21 & 1) == 0 ? 16773590 : 1709069, var7 * 0.94F);
               float var23 = -var3 + var22 * var19;
               float var24 = var23 + var19;
               float var25 = var1 + var17 - var21 * var20;
               float var26 = var25 - var20;
               put(var0 + var9 * var23, var26, var2 + var10 * var23);
               put(var0 + var9 * var24, var26, var2 + var10 * var24);
               put(var0 + var9 * var24, var25, var2 + var10 * var24);
               put(var0 + var9 * var23, var25, var2 + var10 * var23);
            }
         }
      }
   }

   private static void pole(float var0, float var1, float var2, float var3, float var4) {
      float var5 = var3 / 6.0F;

      for (int var6 = 0; var6 < 6; var6++) {
         ink((var6 & 1) == 0 ? 16773590 : 1709069, var4 * 0.96F);
         box(var0, var1 + var6 * var5, var2, 0.16F, var5);
      }

      ink(15324852, var4 * 0.5F);
      float var8 = 0.41599998F;
      float var7 = var1 + 0.07F;
      put(var0 - var8, var7, var2 - var8);
      put(var0 + var8, var7, var2 - var8);
      put(var0 + var8, var7, var2 + var8);
      put(var0 - var8, var7, var2 + var8);
   }

   private static void box(float var0, float var1, float var2, float var3, float var4) {
      float var5 = cr;
      float var6 = cg;
      float var7 = cb;
      float var8 = var1 + var4;
      put(var0 - var3, var1, var2 - var3);
      put(var0 + var3, var1, var2 - var3);
      put(var0 + var3, var8, var2 - var3);
      put(var0 - var3, var8, var2 - var3);
      put(var0 - var3, var1, var2 + var3);
      put(var0 + var3, var1, var2 + var3);
      put(var0 + var3, var8, var2 + var3);
      put(var0 - var3, var8, var2 + var3);
      cr *= 0.8F;
      cg *= 0.8F;
      cb *= 0.8F;
      put(var0 - var3, var1, var2 - var3);
      put(var0 - var3, var1, var2 + var3);
      put(var0 - var3, var8, var2 + var3);
      put(var0 - var3, var8, var2 - var3);
      put(var0 + var3, var1, var2 - var3);
      put(var0 + var3, var1, var2 + var3);
      put(var0 + var3, var8, var2 + var3);
      put(var0 + var3, var8, var2 - var3);
      cr = var5;
      cg = var6;
      cb = var7;
      put(var0 - var3, var8, var2 - var3);
      put(var0 + var3, var8, var2 - var3);
      put(var0 + var3, var8, var2 + var3);
      put(var0 - var3, var8, var2 + var3);
   }

   private static void bar(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      float var8 = -var4 * var7;
      float var9 = var3 * var7;

      for (byte var10 = -1; var10 <= 1; var10 += 2) {
         put(var0 - var3 * var5 + var8 * var10, var1, var2 - var4 * var5 + var9 * var10);
         put(var0 + var3 * var5 + var8 * var10, var1, var2 + var4 * var5 + var9 * var10);
         put(var0 + var3 * var5 + var8 * var10, var1 + var6, var2 + var4 * var5 + var9 * var10);
         put(var0 - var3 * var5 + var8 * var10, var1 + var6, var2 - var4 * var5 + var9 * var10);
      }

      put(var0 - var3 * var5 - var8, var1, var2 - var4 * var5 - var9);
      put(var0 + var3 * var5 - var8, var1, var2 + var4 * var5 - var9);
      put(var0 + var3 * var5 + var8, var1, var2 + var4 * var5 + var9);
      put(var0 - var3 * var5 + var8, var1, var2 - var4 * var5 + var9);
   }

   private static void arrows(float var0, float var1, float var2, float var3, float var4, float var5, float[] var6, long var7) {
      double var9 = Math.atan2(var5, var4);
      int var11 = Math.floorMod((int)Math.round(var9 / (Math.PI * 2) * 48.0), 48);
      float var12 = at(var6, var11);
      float var13 = at(var6, (var11 + 24) % 48);
      float var14 = at(var6, 48);
      float var15 = Math.min(1.5F, var3 * 0.42F);
      float var16 = var15 * 0.62F;
      float var17 = var15 * 0.42F;
      float var18 = (float)(var7 % 1500L) / 1500.0F;
      float var19 = -var5;
      float var20 = var4;

      for (int var21 = 0; var21 < 3; var21++) {
         float var22 = (var21 + var18) / 3.0F;
         float var23 = (var22 * 2.0F - 1.0F) * var3 * 0.86F;
         float var24 = 0.95F * Mth.sin((float) Math.PI * var22);

         for (byte var25 = -1; var25 <= 1; var25 += 2) {
            for (int var26 = 0; var26 < 3; var26++) {
               float var27 = var26 == 0 ? 0.12F : (var26 == 1 ? 0.0F : -var17);
               float var28 = var26 == 0 ? 0.0F : (var26 == 1 ? -var17 : -var17 - 0.12F);
               ink(var26 == 1 ? 16762726 : 1709069, var26 == 1 ? var24 : var24 * 0.6F);
               corner(var0, var1, var2, var4, var5, var19, var20, var23 + var16 + var27, 0.0F, var3, var14, var12, var13);
               corner(var0, var1, var2, var4, var5, var19, var20, var23 - var16 * 0.4F + var27, var15 * var25, var3, var14, var12, var13);
               corner(var0, var1, var2, var4, var5, var19, var20, var23 - var16 * 0.4F + var28, var15 * var25, var3, var14, var12, var13);
               corner(var0, var1, var2, var4, var5, var19, var20, var23 + var16 + var28, 0.0F, var3, var14, var12, var13);
            }
         }
      }
   }

   private static void corner(
      float var0,
      float var1,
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
      float var12
   ) {
      float var13 = Mth.clamp(var7 / var9, -1.0F, 1.0F);
      float var14 = var13 >= 0.0F ? var10 + (var11 - var10) * var13 : var10 + (var12 - var10) * -var13;
      put(var0 + var3 * var7 + var5 * var8, var1 + var14 + 0.09F, var2 + var4 * var7 + var6 * var8);
   }

   private static void beam(float var0, float var1, float var2, float var3, float var4) {
      ink(16762726, 0.0F);
      float var5 = Math.max(1.0F, Mth.sqrt(var0 * var0 + var2 * var2) / 45.0F);

      for (int var6 = 0; var6 < 2; var6++) {
         float var7 = (var6 == 0 ? 0.55F : 0.16F) * var5;
         float var8 = var6 == 0 ? var4 * 0.36F : var4;
         put(var0 - leftX * var7, var1, var2 - leftZ * var7, var8);
         put(var0 + leftX * var7, var1, var2 + leftZ * var7, var8);
         put(var0 + leftX * var7 * 0.5F, var1 + var3, var2 + leftZ * var7 * 0.5F, 0.0F);
         put(var0 - leftX * var7 * 0.5F, var1 + var3, var2 - leftZ * var7 * 0.5F, 0.0F);
      }
   }

   private static void falling(float var0, float var1, float var2, float var3, float var4, float var5, long var6) {
      float var8 = (float)(var6 % 1400L) / 1400.0F;

      for (int var9 = 0; var9 < 2; var9++) {
         float var10 = (var9 + var8) / 2.0F;
         float var11 = var1 + var3 * (1.0F - var10);
         float var12 = var5 * Mth.sin((float) Math.PI * var10);
         ink(16762726, var12);

         for (byte var13 = -1; var13 <= 1; var13 += 2) {
            float var14 = leftX * var4 * var13;
            float var15 = leftZ * var4 * var13;
            put(var0, var11, var2);
            put(var0 + var14, var11 + var4 * 0.8F, var2 + var15);
            put(var0 + var14, var11 + var4 * 1.4F, var2 + var15);
            put(var0, var11 + var4 * 0.6F, var2);
         }
      }
   }

   private static void landing(float var0, float var1, float var2, float var3, float[] var4, float var5, boolean var6, long var7) {
      ring(var0, var1, var2, var3, 0.42F, var4, var5, false, var7);
      float var9 = var1 + at(var4, 48) + 0.1F;
      float var10 = var3 * 0.56F;
      float var11 = var3 * 0.2F;
      float var12 = 0.32F;
      float var13 = var6 ? ExamHud.landed(var7) : 0.0F;
      if (var13 > 0.0F) {
         ink(16762726, 0.0F);
         int var14 = Math.round(var13 * 48.0F);

         for (int var15 = 0; var15 < var14; var15++) {
            float var16 = var1 + at(var4, var15) + 0.05F;
            float var17 = var1 + at(var4, (var15 + 1) % 48) + 0.05F;
            put(var0, var9 - 0.04F, var2, 0.42F);
            put(var0, var9 - 0.04F, var2, 0.42F);
            put(var0 + COS[var15 + 1] * (var3 - 0.5F), var17, var2 + SIN[var15 + 1] * (var3 - 0.5F), 0.42F);
            put(var0 + COS[var15] * (var3 - 0.5F), var16, var2 + SIN[var15] * (var3 - 0.5F), 0.42F);
         }
      }

      float var19 = var3 * 0.2F;
      float var20 = var3 * 0.3F;
      float var21 = 0.1F;
      ink(16762726, var5 * 0.94F);

      for (byte var22 = -1; var22 <= 1; var22 += 2) {
         for (byte var18 = -1; var18 <= 1; var18 += 2) {
            flat(var0 + var22 * var10, var9, var2 + var18 * var10, var0 + var22 * (var10 - var11), var2 + var18 * (var10 - var12));
            flat(var0 + var22 * var10, var9, var2 + var18 * (var10 - var12), var0 + var22 * (var10 - var12), var2 + var18 * (var10 - var11));
         }

         flat(var0 + var22 * (var19 - var12), var9, var2 - var20, var0 + var22 * (var19 + var12), var2 + var20);
      }

      flat(var0 - var19 + var12, var9, var2 - var12, var0 + var19 - var12, var2 + var12);
      ink(1709069, var5 * 0.6F);

      for (byte var23 = -1; var23 <= 1; var23 += 2) {
         for (byte var24 = -1; var24 <= 1; var24 += 2) {
            flat(var0 + var23 * (var10 + var21), var9, var2 + var24 * (var10 + var21), var0 + var23 * (var10 - var11), var2 + var24 * var10);
            flat(var0 + var23 * (var10 + var21), var9, var2 + var24 * var10, var0 + var23 * var10, var2 + var24 * (var10 - var11));
            flat(var0 + var23 * (var10 - var12), var9, var2 + var24 * (var10 - var12), var0 + var23 * (var10 - var11), var2 + var24 * (var10 - var12 - var21));
            flat(
               var0 + var23 * (var10 - var12),
               var9,
               var2 + var24 * (var10 - var12 - var21),
               var0 + var23 * (var10 - var12 - var21),
               var2 + var24 * (var10 - var11)
            );
            flat(var0 + var23 * (var19 - var12 - var21), var9, var2 + var24 * var12, var0 + var23 * (var19 - var12), var2 + var24 * var20);
            flat(var0 + var23 * (var19 - var12 - var21), var9, var2 + var24 * var20, var0 + var23 * (var19 + var12 + var21), var2 + var24 * (var20 + var21));
         }

         flat(var0 + var23 * (var19 + var12), var9, var2 - var20, var0 + var23 * (var19 + var12 + var21), var2 + var20);
         flat(var0 - var19 + var12 + var21, var9, var2 + var23 * var12, var0 + var19 - var12 - var21, var2 + var23 * (var12 + var21));
      }

      if (var6) {
         beam(var0, var1 + 1.0F, var2, 60.0F, 0.72F);
         falling(var0, var1 + 5.0F, var2, 9.0F, 1.5F, 0.85F, var7);
      }
   }

   private static void flat(float var0, float var1, float var2, float var3, float var4) {
      put(var0, var1, var2);
      put(var3, var1, var2);
      put(var3, var1, var4);
      put(var0, var1, var4);
   }

   private static void through(float var0, float var1, float var2, ExamMarkers.Ring var3, float var4, long var5) {
      float var7 = (float)(var5 % 1500L) / 1500.0F;
      float var8 = Math.min(2.0F, var4 * 0.2F);
      float var9 = Mth.sqrt(var3.ax() * var3.ax() + var3.az() * var3.az());
      float var10 = var9 < 0.05F ? 1.0F : -var3.az() / var9;
      float var11 = var9 < 0.05F ? 0.0F : var3.ax() / var9;

      for (int var12 = 0; var12 < 3; var12++) {
         float var13 = (var12 + var7) / 3.0F;
         float var14 = (var13 * 2.0F - 1.0F) * var4 * 0.9F;
         ink(16762726, 0.95F * Mth.sin((float) Math.PI * var13));

         for (int var15 = 0; var15 < 2; var15++) {
            float var16 = var15 == 0 ? var10 : 0.0F;
            float var17 = var15 == 0 ? 0.0F : 1.0F;
            float var18 = var15 == 0 ? var11 : 0.0F;

            for (byte var19 = -1; var19 <= 1; var19 += 2) {
               along(var0, var1, var2, var3, var14 + var8, 0.0F, var16, var17, var18);
               along(var0, var1, var2, var3, var14, var8 * var19, var16, var17, var18);
               along(var0, var1, var2, var3, var14 - var8 * 0.55F, var8 * var19, var16, var17, var18);
               along(var0, var1, var2, var3, var14 + var8 * 0.45F, 0.0F, var16, var17, var18);
            }
         }
      }
   }

   private static void along(float var0, float var1, float var2, ExamMarkers.Ring var3, float var4, float var5, float var6, float var7, float var8) {
      put(var0 + var3.ax() * var4 + var6 * var5, var1 + var3.ay() * var4 + var7 * var5, var2 + var3.az() * var4 + var8 * var5);
   }

   private static void torus(float var0, float var1, float var2, ExamMarkers.Ring var3, float var4, int var5, float var6) {
      float[] var7 = var3.pos();
      float[] var8 = var3.shade();
      ink(var5, var6);
      float var9 = cr;
      float var10 = cg;
      float var11 = cb;

      for (int var12 = 0; var12 < 40; var12++) {
         int var13 = (var12 + 1) % 40;

         for (int var14 = 0; var14 < 8; var14++) {
            int var15 = (var14 + 1) % 8;
            vertex(var0, var1, var2, var7, var8, var12 * 8 + var14, var4, var9, var10, var11);
            vertex(var0, var1, var2, var7, var8, var13 * 8 + var14, var4, var9, var10, var11);
            vertex(var0, var1, var2, var7, var8, var13 * 8 + var15, var4, var9, var10, var11);
            vertex(var0, var1, var2, var7, var8, var12 * 8 + var15, var4, var9, var10, var11);
         }
      }
   }

   private static void vertex(float var0, float var1, float var2, float[] var3, float[] var4, int var5, float var6, float var7, float var8, float var9) {
      float var10 = var4[var5];
      vc.vertex(m, var0 + var3[var5 * 3] * var6, var1 + var3[var5 * 3 + 1] * var6, var2 + var3[var5 * 3 + 2] * var6)
         .color(var7 * var10, var8 * var10, var9 * var10, ca)
         .endVertex();
   }

   private static void burst(ExamMarkers.Route var0, int var1, Vec3 var2, float var3) {
      float var4 = (float)(var0.x()[var1] - var2.x);
      float var5 = (float)(var0.y()[var1] - var2.y);
      float var6 = (float)(var0.z()[var1] - var2.z);
      float var7 = 1.0F + 0.35F * var3;
      float var8 = (1.0F - var3) * (1.0F - var3);
      if (var0.kind() == 3) {
         if (var0.rings()[var1] != null) {
            torus(var4, var5, var6, var0.rings()[var1], var7, 16762726, var8);
         }
      } else {
         float var9 = var0.markR() * var7;
         float var10 = 0.4F + 2.8F * var3;
         ink(16762726, 0.0F);

         for (int var11 = 0; var11 < 48; var11++) {
            float var12 = var5 + at(var0.ground()[var1], var11);
            float var13 = var5 + at(var0.ground()[var1], (var11 + 1) % 48);
            put(var4 + COS[var11] * var9, var12, var6 + SIN[var11] * var9, var8 * 0.8F);
            put(var4 + COS[var11 + 1] * var9, var13, var6 + SIN[var11 + 1] * var9, var8 * 0.8F);
            put(var4 + COS[var11 + 1] * var9, var13 + var10, var6 + SIN[var11 + 1] * var9, 0.0F);
            put(var4 + COS[var11] * var9, var12 + var10, var6 + SIN[var11] * var9, 0.0F);
         }
      }
   }

   public static int routeSize() {
      ExamMarkers.Route var0 = route;
      return var0 == null ? 0 : var0.x().length;
   }

   static {
      for (int var0 = 0; var0 <= 48; var0++) {
         double var1 = (Math.PI * 2) * var0 / 48.0;
         COS[var0] = (float)Math.cos(var1);
         SIN[var0] = (float)Math.sin(var1);
      }

      caption = "";
   }

   private record Ring(float[] pos, float[] shade, float ax, float ay, float az) {
   }

   record Route(
      int kind,
      double[] x,
      double[] y,
      double[] z,
      int next,
      float markR,
      float finalR,
      ExamMarkers.Ring[] rings,
      float[] dirX,
      float[] dirZ,
      float[][] ground,
      long until,
      float corridor,
      double startX,
      double startZ
   ) {
      int last() {
         return this.x.length - 1;
      }

      boolean preview() {
         return this.until != Long.MAX_VALUE;
      }

      double turn(int var1) {
         if (var1 >= 0 && var1 < this.x.length - 1) {
            double var2 = var1 > 0 ? this.x[var1 - 1] : this.startX;
            double var4 = var1 > 0 ? this.z[var1 - 1] : this.startZ;
            double var6 = this.x[var1] - var2;
            double var8 = this.z[var1] - var4;
            double var10 = this.x[var1 + 1] - this.x[var1];
            double var12 = this.z[var1 + 1] - this.z[var1];
            return !(var6 * var6 + var8 * var8 < 1.0) && !(var10 * var10 + var12 * var12 < 1.0)
               ? Mth.wrapDegrees(Math.toDegrees(Math.atan2(var12, var10) - Math.atan2(var8, var6)))
               : 0.0;
         } else {
            return 0.0;
         }
      }
   }
}
