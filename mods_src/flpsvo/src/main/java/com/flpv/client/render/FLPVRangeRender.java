package com.flpv.client.render;

import com.flpv.client.hud.FLPVRangeHud;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVRangeRender {
   private static volatile List<FLPVRangeRender.Box> boxes = List.of();
   private static final int AMBER = 16762680;
   private static final int DARK = 1315860;
   private static final float LINE_A = 0.75F;
   private static final float DASH_A = 0.42F;
   private static final float GAP_A = 0.22F;
   private static final float CURTAIN_A = 0.18F;
   private static final double LINE_H = 0.07;
   private static final double DASH_H = 0.3;
   private static final double CURTAIN_H = 1.9;
   private static final double DASH_LEN = 0.5;
   private static final double REACH = 11.0;
   private static final long REBUILD_NS = 500000000L;
   private static final int RING_SEGMENTS = 20;
   private static List<FLPVRangeRender.Piece> pieces = List.of();
   private static List<FLPVRangeRender.Box> builtFor;
   private static long builtKey = Long.MIN_VALUE;
   private static long builtAt;

   private FLPVRangeRender() {
   }

   public static void receive(FriendlyByteBuf var0) {
      int var1 = Math.min(var0.readVarInt(), 32);
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         String var4 = var0.readUtf(64);
         double var5 = var0.readDouble();
         double var7 = var0.readDouble();
         double var9 = var0.readDouble();
         double var11 = var0.readDouble();
         var0.readInt();
         var0.readInt();
         var2.add(new FLPVRangeRender.Box(var4, var5, var7, var9, var11));
      }

      boxes = List.copyOf(var2);
   }

   public static int count() {
      return boxes.size();
   }

   public static int pieceCount() {
      return pieces.size();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         List var1 = boxes;
         long var2 = System.currentTimeMillis();
         boolean var4 = FLPVRangeHud.recentHit(var2);
         if (var1.isEmpty()) {
            pieces = List.of();
         }

         if (!var1.isEmpty() || var4) {
            Minecraft var5 = Minecraft.getInstance();
            if (var5.level != null && var5.player != null) {
               Camera var6 = var0.getCamera();
               Vec3 var7 = var6.getPosition();
               if (!var1.isEmpty()) {
                  long var8 = BlockPos.asLong(Mth.floor(var7.x), Mth.floor(var5.player.getY()), Mth.floor(var7.z));
                  long var10 = System.nanoTime();
                  if (var1 != builtFor || var8 != builtKey || var10 - builtAt > 500000000L) {
                     pieces = build(var5.level, var1, var7, var5.player.getY());
                     builtFor = var1;
                     builtKey = var8;
                     builtAt = var10;
                  }
               }

               List var24 = pieces;
               if (!var24.isEmpty() || var4) {
                  PoseStack var9 = FLPVLateRender.viewPose(var0);
                  Matrix4f var25 = var9.last().pose();
                  if (var4) {
                     FLPVRangeHud.captureView(var0.getProjectionMatrix(), var25, var7.x, var7.y, var7.z);
                  }

                  BufferSource var11 = var5.renderBuffers().bufferSource();
                  VertexConsumer var12 = var11.getBuffer(RenderType.debugQuads());
                  boolean var13 = false;

                  for (FLPVRangeRender.Piece var15 : (List<FLPVRangeRender.Piece>)var24) {
                     float var16 = FLPVCrateZoneRender.fade(
                        Math.hypot((var15.xa() + var15.xb()) / 2.0 - var7.x, (var15.za() + var15.zb()) / 2.0 - var7.z)
                     );
                     if (!(var16 <= 0.005F)) {
                        float var17 = (float)(var15.xa() - var7.x);
                        float var18 = (float)(var15.za() - var7.z);
                        float var19 = (float)(var15.xb() - var7.x);
                        float var20 = (float)(var15.zb() - var7.z);
                        float var21 = (float)(var15.ya() - var7.y);
                        float var22 = (float)(var15.yb() - var7.y);
                        int var23 = var15.rgb();
                        put(var12, var25, var17, var21, var18, var23, var15.aa() * var16);
                        put(var12, var25, var19, var21, var20, var23, var15.aa() * var16);
                        put(var12, var25, var19, var22, var20, var23, var15.ab() * var16);
                        put(var12, var25, var17, var22, var18, var23, var15.ab() * var16);
                        var13 = true;
                     }
                  }

                  if (var4) {
                     var13 |= flashes(var12, var25, var6, var7, var2);
                  }

                  if (var13) {
                     FLPVLateRender.Saved var26 = FLPVLateRender.begin(var0);
                     var11.endBatch();
                     FLPVLateRender.end(var26);
                  }
               }
            }
         }
      }
   }

   private static boolean flashes(VertexConsumer var0, Matrix4f var1, Camera var2, Vec3 var3, long var4) {
      Vector3f var6 = var2.getLeftVector();
      Vector3f var7 = var2.getUpVector();
      boolean var8 = false;

      for (int var9 = 0; var9 < FLPVRangeHud.hitCount(); var9++) {
         long var10 = FLPVRangeHud.hitAge(var9, var4);
         if (var10 >= 450L) {
            break;
         }

         float var12 = (float)var10 / 450.0F;
         double var13 = FLPVRangeHud.hitX(var9) - var3.x;
         double var15 = FLPVRangeHud.hitY(var9) - var3.y;
         double var17 = FLPVRangeHud.hitZ(var9) - var3.z;
         double var19 = Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
         float var21 = (float)Math.max(1.0, var19 / 18.0);
         if (var19 > 0.5) {
            double var22 = (0.08 + var19 * 0.004) / var19;
            var13 -= var13 * var22;
            var15 -= var15 * var22;
            var17 -= var17 * var22;
         }

         float var33 = (0.05F + 0.22F * (1.0F - (1.0F - var12) * (1.0F - var12))) * var21;
         float var23 = var33 - 0.035F * var21;
         float var24 = 0.9F * (1.0F - var12);
         int var25 = FLPVRangeHud.hitColor(var9) & 16777215;

         for (int var26 = 0; var26 < 20; var26++) {
            float var27 = var26 * (float) (Math.PI * 2) / 20.0F;
            float var28 = (var26 + 1) * (float) (Math.PI * 2) / 20.0F;
            float var29 = Mth.cos(var27);
            float var30 = Mth.sin(var27);
            float var31 = Mth.cos(var28);
            float var32 = Mth.sin(var28);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, var29 * var23, var30 * var23, var25, var24);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, var31 * var23, var32 * var23, var25, var24);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, var31 * var33, var32 * var33, var25, var24);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, var29 * var33, var30 * var33, var25, var24);
         }

         if (var10 < 120L) {
            float var34 = 0.06F * var21;
            float var35 = 1.0F - (float)var10 / 120.0F;
            ringVertex(var0, var1, var13, var15, var17, var6, var7, -var34, 0.0F, 16777215, var35);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, 0.0F, -var34, 16777215, var35);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, var34, 0.0F, 16777215, var35);
            ringVertex(var0, var1, var13, var15, var17, var6, var7, 0.0F, var34, 16777215, var35);
         }

         var8 = true;
      }

      return var8;
   }

   private static void ringVertex(
      VertexConsumer var0, Matrix4f var1, double var2, double var4, double var6, Vector3f var8, Vector3f var9, float var10, float var11, int var12, float var13
   ) {
      float var14 = (float)(var2 + var8.x() * var10 + var9.x() * var11);
      float var15 = (float)(var4 + var8.y() * var10 + var9.y() * var11);
      float var16 = (float)(var6 + var8.z() * var10 + var9.z() * var11);
      var0.vertex(var1, var14, var15, var16)
         .color((var12 >> 16 & 0xFF) / 255.0F, (var12 >> 8 & 0xFF) / 255.0F, (var12 & 0xFF) / 255.0F, Math.min(1.0F, var13))
         .endVertex();
   }

   private static List<FLPVRangeRender.Piece> build(Level var0, List<FLPVRangeRender.Box> var1, Vec3 var2, double var3) {
      String var5 = var0.dimension().location().toString();
      ArrayList var6 = new ArrayList();

      for (FLPVRangeRender.Box var8 : var1) {
         if (var8.dim().isEmpty() || var8.dim().equals(var5)) {
            side(var6, var0, true, var8.z1(), var8.x1(), var8.x2(), var2, var3);
            side(var6, var0, true, var8.z2(), var8.x1(), var8.x2(), var2, var3);
            side(var6, var0, false, var8.x1(), var8.z1(), var8.z2(), var2, var3);
            side(var6, var0, false, var8.x2(), var8.z1(), var8.z2(), var2, var3);
         }
      }

      return List.copyOf(var6);
   }

   private static void side(List<FLPVRangeRender.Piece> var0, Level var1, boolean var2, double var3, double var5, double var7, Vec3 var9, double var10) {
      double var12 = var2 ? var9.x : var9.z;
      double var14 = var2 ? var9.z : var9.x;
      if (!(Math.abs(var14 - var3) > 11.0)) {
         double var16 = Math.max(var5, var12 - 11.0);
         double var18 = Math.min(var7, var12 + 11.0);
         if (!(var18 - var16 < 0.001)) {
            int var20 = Mth.floor(var3 - 0.01);
            int var21 = Mth.floor(var3 + 0.01);
            int var22 = Mth.floor(var10);
            MutableBlockPos var23 = new MutableBlockPos();
            MutableBlockPos var24 = new MutableBlockPos();

            for (double var25 = Math.floor(var16); var25 < var18; var25++) {
               double var27 = Math.max(var16, var25);
               double var29 = Math.min(var18, var25 + 1.0);
               if (!(var29 - var27 < 0.001)) {
                  int var31 = Mth.floor((var27 + var29) / 2.0);
                  int var32 = Integer.MIN_VALUE;

                  for (int var33 = var22 + 2; var33 >= var22 - 5; var33--) {
                     if (free(var1, var23, var24, var2, var31, var33, var20, var21) && !free(var1, var23, var24, var2, var31, var33 - 1, var20, var21)) {
                        var32 = var33;
                        break;
                     }
                  }

                  if (var32 != Integer.MIN_VALUE) {
                     int var45 = 1;

                     while (var45 < 3 && free(var1, var23, var24, var2, var31, var32 + var45, var20, var21)) {
                        var45++;
                     }

                     double var34 = floorOf(var1, var23, var24, var2, var31, var32, var20, var21) + 0.02;
                     double var36 = Math.min(var32 + var45 - 0.02, var34 + 1.9);
                     add(var0, var2, var3, var27, var29, var34, var34 + 0.07, 0.75F, 0.75F, 16762680);

                     for (double var38 = Math.floor(var27 / 0.5) * 0.5; var38 < var29; var38 += 0.5) {
                        double var40 = Math.max(var27, var38);
                        double var42 = Math.min(var29, var38 + 0.5);
                        if (!(var42 - var40 < 0.001)) {
                           boolean var44 = Math.floorMod((long)Math.floor(var38 / 0.5 + 1.0E-6), 2L) == 0L;
                           add(
                              var0,
                              var2,
                              var3,
                              var40,
                              var42,
                              var34 + 0.07,
                              var34 + 0.07 + 0.3,
                              var44 ? 0.42F : 0.22F,
                              var44 ? 0.336F : 0.132F,
                              var44 ? 16762680 : 1315860
                           );
                        }
                     }

                     double var46 = var34 + 0.07 + 0.3;
                     if (var36 > var46 + 0.05) {
                        add(var0, var2, var3, var27, var29, var46, var36, 0.18F, 0.0F, 16762680);
                     }
                  }
               }
            }
         }
      }
   }

   private static double floorOf(Level var0, MutableBlockPos var1, MutableBlockPos var2, boolean var3, int var4, int var5, int var6, int var7) {
      double var8 = Double.NEGATIVE_INFINITY;

      for (int var10 = -1; var10 <= 0; var10++) {
         free(var0, var1, var2, var3, var4, var5 + var10, var6, var7);

         for (MutableBlockPos var14 : new MutableBlockPos[]{var1, var2}) {
            BlockState var15 = var0.getBlockState(var14);
            if (!var15.isAir()) {
               if (var10 < 0) {
                  VoxelShape var16 = var15.getCollisionShape(var0, var14);
                  if (!var16.isEmpty()) {
                     var8 = Math.max(var8, var5 - 1 + var16.max(Axis.Y));
                  }
               } else {
                  VoxelShape var19 = var15.getShape(var0, var14);
                  double var17 = var19.isEmpty() ? 0.0 : var19.max(Axis.Y);
                  if (var17 > 0.0 && var17 <= 0.5) {
                     var8 = Math.max(var8, var5 + var17);
                  }
               }
            }
         }
      }

      return var8 == Double.NEGATIVE_INFINITY ? var5 : var8;
   }

   private static void add(
      List<FLPVRangeRender.Piece> var0, boolean var1, double var2, double var4, double var6, double var8, double var10, float var12, float var13, int var14
   ) {
      var0.add(
         var1
            ? new FLPVRangeRender.Piece(var4, var2, var6, var2, var8, var10, var12, var13, var14)
            : new FLPVRangeRender.Piece(var2, var4, var2, var6, var8, var10, var12, var13, var14)
      );
   }

   private static boolean free(Level var0, MutableBlockPos var1, MutableBlockPos var2, boolean var3, int var4, int var5, int var6, int var7) {
      if (var3) {
         var1.set(var4, var5, var6);
         var2.set(var4, var5, var7);
      } else {
         var1.set(var6, var5, var4);
         var2.set(var7, var5, var4);
      }

      return !blocked(var0, var1) && !blocked(var0, var2);
   }

   private static boolean blocked(Level var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      return !var2.isAir() && !var2.getCollisionShape(var0, var1).isEmpty();
   }

   private static void put(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, int var5, float var6) {
      var0.vertex(var1, var2, var3, var4)
         .color((var5 >> 16 & 0xFF) / 255.0F, (var5 >> 8 & 0xFF) / 255.0F, (var5 & 0xFF) / 255.0F, Math.min(1.0F, var6))
         .endVertex();
   }

   private record Box(String dim, double x1, double z1, double x2, double z2) {
   }

   private record Piece(double xa, double za, double xb, double zb, double ya, double yb, float aa, float ab, int rgb) {
   }
}
