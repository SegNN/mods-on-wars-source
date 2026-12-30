package com.flpv.client.ui;

import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVWorldProjection {
   private static final long MAX_AGE_MS = 300L;
   private static final Matrix4f PROJECTION = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static Vec3 camera = Vec3.ZERO;
   private static long capturedAt = 0L;

   private FLPVWorldProjection() {
   }

   @SubscribeEvent
   public static void onLevelStage(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_SKY) {
         PROJECTION.set(var0.getProjectionMatrix());
         VIEW.set(var0.getPoseStack().last().pose());
         camera = var0.getCamera().getPosition();
         capturedAt = System.currentTimeMillis();
      }
   }

   public static boolean available() {
      return capturedAt != 0L && System.currentTimeMillis() - capturedAt <= 300L;
   }

   public static Vec3[] ray(double var0, double var2, int var4, int var5) {
      if (!available()) {
         return null;
      } else {
         Matrix4f var6 = new Matrix4f(PROJECTION).mul(VIEW).invert();
         float var7 = (float)(var0 / var4 * 2.0 - 1.0);
         float var8 = (float)(1.0 - var2 / var5 * 2.0);
         Vector4f var9 = new Vector4f(var7, var8, -1.0F, 1.0F);
         Vector4f var10 = new Vector4f(var7, var8, 1.0F, 1.0F);
         var6.transform(var9);
         var6.transform(var10);
         Vec3 var11 = new Vec3(var9.x / var9.w, var9.y / var9.w, var9.z / var9.w);
         Vec3 var12 = new Vec3(var10.x / var10.w, var10.y / var10.w, var10.z / var10.w);
         Vec3 var13 = var12.subtract(var11).normalize();
         return new Vec3[]{camera, var13};
      }
   }

   public static Vec3 project(Vec3 var0, int var1, int var2) {
      if (!available()) {
         return null;
      } else {
         Vec3 var3 = var0.subtract(camera);
         Vector4f var4 = new Vector4f((float)var3.x, (float)var3.y, (float)var3.z, 1.0F);
         VIEW.transform(var4);
         PROJECTION.transform(var4);
         if (var4.w <= 0.05F) {
            return null;
         } else {
            double var5 = var4.x / var4.w;
            double var7 = var4.y / var4.w;
            return new Vec3((var5 * 0.5 + 0.5) * var1, (0.5 - var7 * 0.5) * var2, var4.w);
         }
      }
   }
}
