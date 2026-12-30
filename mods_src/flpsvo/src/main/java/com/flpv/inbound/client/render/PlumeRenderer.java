package com.flpv.inbound.client.render;

import com.flpv.inbound.client.far.FarSprites;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.fx.Exhaust;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.NozzleGlow;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PlumeRenderer {
   static final float HALO = 1.115F;
   static final int SHEATH = 0;
   static final int CORE = 1;
   static final int FLAME_DISC = 2;
   static final int CORE_DISC = 3;
   private static final Map<Entity, PlumeRenderer.Jet> FRAME = new IdentityHashMap<>();
   private static final Map<Entity, PlumeRenderer.Hot> HOT = new IdentityHashMap<>();

   private PlumeRenderer() {
   }

   public static void glow(NozzleGlow.Shine var0, Entity var1, Quaternionf var2, Vec3 var3, float var4) {
      Minecraft var5 = Minecraft.getInstance();
      if (var5.getCameraEntity() != var1 || !var5.options.getCameraType().isFirstPerson()) {
         HOT.put(var1, new PlumeRenderer.Hot(var0, new Quaternionf(var2), var3, var4));
      }
   }

   public static void render(Exhaust.Plume var0, Entity var1, Quaternionf var2, Vec3 var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.getCameraEntity() != var1 || !var4.options.getCameraType().isFirstPerson()) {
         FRAME.put(var1, new PlumeRenderer.Jet(var0, new Quaternionf(var2), var3));
      }
   }

   public static void collect(FarView var0, FarSprites var1) {
      if (!FRAME.isEmpty() || !HOT.isEmpty()) {
         Vec3 var2 = var0.camera();
         double var3 = var0.exposure();

         for (PlumeRenderer.Jet var6 : FRAME.values()) {
            draw(var6, var2, var3, var0, var1);
         }

         for (PlumeRenderer.Hot var8 : HOT.values()) {
            draw(var8, var2, var3, var0, var1);
         }
      }
   }

   public static void endFrame() {
      FRAME.clear();
      HOT.clear();
   }

   public static void reset() {
      FRAME.clear();
      HOT.clear();
   }

   private static void draw(PlumeRenderer.Jet var0, Vec3 var1, double var2, FarView var4, FarSprites var5) {
      Exhaust.Plume var6 = var0.plume();
      Flame var7 = var6.flame();
      Quaternionf var8 = var0.rotation();
      Quaternionf var9 = new Quaternionf(var8).conjugate();
      Vec3 var10 = var0.origin();
      Vector3f var11 = new Vector3f((float)(var1.x - var10.x), (float)(var1.y - var10.y), (float)(var1.z - var10.z))
         .rotate(var9)
         .sub(0.0F, var6.y(), 0.0F);
      Vector3f var12 = new Vector3f(var4.left()).rotate(var9);
      Vector3f var13 = new Vector3f(var4.up()).rotate(var9);
      float var14 = (float)(var10.x - var1.x);
      float var15 = (float)(var10.y - var1.y);
      float var16 = (float)(var10.z - var1.z);
      Flame.Sheath var17 = var7.sheath();
      double var18 = Math.sqrt(var14 * var14 + var15 * var15 + var16 * var16);
      float var20 = var6.near();
      Vector3f var21 = new Vector3f(0.0F, var6.y(), var6.z()).rotate(var8).add(var14, var15, var16);
      Vector3f var22 = new Vector3f(0.0F, var6.y(), var6.z() - (float)var7.length()).rotate(var8).add(var14, var15, var16);
      float var23 = (float)Math.max(0.001, Math.min(var21.length(), var22.length()) - 2.0 * var7.spread());
      double var24 = var2 * var4.air(var18, var15);
      layout(
         var7,
         var6.z(),
         var11,
         var12,
         var13,
         (var12x, var13x, var14x, var15x, var16x, var17x) -> {
            for (Vector3f var21x : new Vector3f[]{var14x, var15x, var16x, var17x}) {
               var21x.add(0.0F, var6.y(), 0.0F).rotate(var8).add(var14, var15, var16);
            }

            switch (var12x) {
               case 0:
                  double var26 = var17.luminance()[var13x] * var24;
                  double var29 = var17.luminance()[var13x + 1] * var24;
                  float[] var31 = Sight.onScreen(var17.color()[var13x], var26, var20);
                  float[] var23x = Sight.onScreen(var17.color()[var13x + 1], var29, var20);
                  var5.glowStrip(
                     var14x,
                     var15x,
                     var16x,
                     var17x,
                     var31[0],
                     var31[1],
                     var31[2],
                     var23x[0],
                     var23x[1],
                     var23x[2],
                     (float)var7.widthAt(var17.x()[var13x]),
                     var23,
                     (float)var26,
                     (float)var29
                  );
                  break;
               case 1:
                  double var25 = var7.coreLuminance() * var24;
                  float[] var28 = Sight.onScreen(var7.coreColor(), var25, var20);
                  var5.glowStrip(
                     var14x,
                     var15x,
                     var16x,
                     var17x,
                     var28[0],
                     var28[1],
                     var28[2],
                     var28[0],
                     var28[1],
                     var28[2],
                     (float)var7.width(),
                     var23,
                     (float)var25,
                     (float)var25
                  );
                  break;
               default:
                  boolean var24x = var12x == 3;
                  double var27 = (var24x ? var7.coreLuminance() : var7.flameLuminance()) * var24;
                  float[] var30 = Sight.onScreen(var24x ? var7.coreColor() : var7.flameColor(), var27, var20);
                  double var22x = new Vector3f(var16x).sub(var14x).length() / 2.0F / Math.sqrt(2.0) / 1.115F;
                  var5.glowDisc(
                     (var14x.x + var16x.x) / 2.0F,
                     (var14x.y + var16x.y) / 2.0F,
                     (var14x.z + var16x.z) / 2.0F,
                     var22x,
                     var30[0],
                     var30[1],
                     var30[2],
                     (float)var22x,
                     (float)var27
                  );
            }
         }
      );
   }

   private static void draw(PlumeRenderer.Hot var0, Vec3 var1, double var2, FarView var4, FarSprites var5) {
      NozzleGlow.Shine var6 = var0.shine();
      Quaternionf var7 = var0.rotation();
      Vector3f var8 = new Vector3f(0.0F, 0.0F, -1.0F).rotate(var7);
      Vector3f var9 = new Vector3f(1.0F, 0.0F, 0.0F).rotate(var7);
      Vector3f var10 = new Vector3f(0.0F, 1.0F, 0.0F).rotate(var7);
      float var11 = (float)(var0.nozzle().x - var1.x);
      float var12 = (float)(var0.nozzle().y - var1.y);
      float var13 = (float)(var0.nozzle().z - var1.z);
      double var14 = Math.sqrt(var11 * var11 + var12 * var12 + var13 * var13);
      if (!(var14 < 0.001)) {
         double var16 = -(var8.x * var11 + var8.y * var12 + var8.z * var13) / var14;
         if (!(var16 <= 0.0)) {
            double var18 = var2 * var4.air(var14, var12);
            double var20 = var6.throatSeen(var16) * var6.throatRadius() * var6.throatRadius() / (var6.exitRadius() * var6.exitRadius());
            plate(
               var5,
               var4,
               new Vector3f(var8).mul(0.01F).add(var11, var12, var13),
               var9,
               var10,
               var6.exitRadius(),
               var16,
               var14,
               NozzleGlow.color(var6.coneKelvin()),
               var6.coneLuminance() * (1.0 - var20) * var18,
               var0.near()
            );
            plate(
               var5,
               var4,
               new Vector3f(var8).mul((float)(-var6.depth())).add(var11, var12, var13),
               var9,
               var10,
               var6.throatRadius(),
               var16,
               var14,
               NozzleGlow.color(var6.throatKelvin()),
               var6.throatLuminance() * var6.throatSeen(var16) * var18,
               var0.near()
            );
         }
      }
   }

   private static void plate(
      FarSprites var0, FarView var1, Vector3f var2, Vector3f var3, Vector3f var4, double var5, double var7, double var9, int var11, double var12, float var14
   ) {
      if (!(var12 <= 0.0)) {
         double var15 = 0.75 * var1.pixel() * var9;
         if (var5 * var7 < var15) {
            double var17 = Math.max(var15, var5 * Math.sqrt(var7));
            double var19 = var12 * var5 * var5 * var7 / (var17 * var17);
            float[] var21 = Sight.onScreen(var11, var19, var14);
            var0.glowDisc(var2.x, var2.y, var2.z, var17, var21[0], var21[1], var21[2], 0.0F, (float)var19);
         } else {
            float[] var22 = Sight.onScreen(var11, var12, var14);
            var0.glowPlate(
               var2, new Vector3f(var3).mul((float)var5), new Vector3f(var4).mul((float)var5), var22[0], var22[1], var22[2], var2.length(), (float)var12
            );
         }
      }
   }

   static void layout(Flame var0, float var1, Vector3f var2, Vector3f var3, Vector3f var4, PlumeRenderer.Quads var5) {
      double[] var6 = var0.sheath().x();
      Vector3f var7 = null;

      for (int var8 = 0; var8 < var6.length; var8++) {
         Vector3f var9 = side(var2, var1 - (float)var6[var8]).mul((float)var0.widthAt(var6[var8]));
         if (var7 != null) {
            float var10 = var1 - (float)var6[var8 - 1];
            float var11 = var1 - (float)var6[var8];
            var5.quad(
               0,
               var8 - 1,
               new Vector3f(-var7.x, -var7.y, var10),
               new Vector3f(var7.x, var7.y, var10),
               new Vector3f(var9.x, var9.y, var11),
               new Vector3f(-var9.x, -var9.y, var11)
            );
         }

         var7 = var9;
      }

      Vector3f var12 = side(var2, var1 - (float)var0.core() / 2.0F).mul((float)var0.width());
      float var13 = var1 - (float)var0.core();
      var5.quad(
         1,
         0,
         new Vector3f(-var12.x, -var12.y, var1),
         new Vector3f(var12.x, var12.y, var1),
         new Vector3f(var12.x, var12.y, var13),
         new Vector3f(-var12.x, -var12.y, var13)
      );
      disc(var5, 2, new Vector3f(0.0F, 0.0F, var1 - (float)var0.width()), var3, var4, 1.115F * (float)var0.widthAt(var0.flame()));
      disc(var5, 3, new Vector3f(0.0F, 0.0F, var1 - 0.5F * (float)var0.width()), var3, var4, 1.115F * (float)var0.width());
   }

   private static Vector3f side(Vector3f var0, float var1) {
      Vector3f var2 = new Vector3f(var0).sub(0.0F, 0.0F, var1);
      Vector3f var3 = new Vector3f(0.0F, 0.0F, -1.0F).cross(var2);
      if (var3.lengthSquared() < 1.0E-6F) {
         var3.set(1.0F, 0.0F, 0.0F);
      }

      return var3.normalize();
   }

   private static void disc(PlumeRenderer.Quads var0, int var1, Vector3f var2, Vector3f var3, Vector3f var4, float var5) {
      Vector3f var6 = new Vector3f(var3).mul(var5);
      Vector3f var7 = new Vector3f(var4).mul(var5);
      var0.quad(
         var1,
         0,
         new Vector3f(var2).sub(var6).sub(var7),
         new Vector3f(var2).sub(var6).add(var7),
         new Vector3f(var2).add(var6).add(var7),
         new Vector3f(var2).add(var6).sub(var7)
      );
   }

   private record Hot(NozzleGlow.Shine shine, Quaternionf rotation, Vec3 nozzle, float near) {
   }

   private record Jet(Exhaust.Plume plume, Quaternionf rotation, Vec3 origin) {
   }

   interface Quads {
      void quad(int var1, int var2, Vector3f var3, Vector3f var4, Vector3f var5, Vector3f var6);
   }
}
