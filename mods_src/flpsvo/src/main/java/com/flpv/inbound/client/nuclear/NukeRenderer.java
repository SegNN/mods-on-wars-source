package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.FarSprites;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.far.Sight;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.render.FarDraw;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.MushroomModel;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class NukeRenderer {
   private static final ResourceLocation RAIN = Inbound.id("textures/nuke/rain.png");
   private static final float[][] ICOSPHERE = NukeRenderer.Icosphere.build(3);
   private static final double[] BALL = new double[4];
   private static final double[] CENTRE = new double[3];
   private static final double[] GLARE = new double[5];
   @Nullable
   static ShaderInstance flare;

   private NukeRenderer() {
   }

   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), Inbound.id("nuke_flare"), DefaultVertexFormat.POSITION_TEX_COLOR), var0x -> flare = var0x);
      } catch (IOException var2) {
         flare = null;
         Inbound.LOG.error("Nuclear glow shader failed to load: no re-entry streak head or afterimage", var2);
      }
   }

   static boolean setupFlare() {
      ShaderInstance var0 = flare;
      if (var0 == null) {
         return false;
      } else {
         RenderSystem.setShader(() -> var0);
         FarDraw.blend(true);
         return true;
      }
   }

   public static void render(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL && !ClientNuclear.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 != null) {
            Camera var3 = var0.getCamera();
            float var4 = var0.getPartialTick();
            float var5 = var1.gameRenderer.getDepthFar() * 0.97F;
            Vec3 var6 = FarDraw.eye(var0);
            FarDraw.begin(var0, var6);

            try {
               drawSkyGlow(var6, var4, var5);
               drawReentry(var2, var3, var6, var4, var5);
            } finally {
               FarDraw.end();
            }
         }
      }
   }

   public static void renderRain(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL && !(NukeSky.blackRain() <= 0.0F)) {
         ClientLevel var1 = Minecraft.getInstance().level;
         if (var1 != null) {
            Vec3 var2 = FarDraw.eye(var0);
            FarDraw.begin(var0, var2);

            try {
               drawBlackRain(var1, var2, var0.getPartialTick());
            } finally {
               FarDraw.end();
            }
         }
      }
   }

   public static void fireballs(FarView var0, FarSprites var1, FxLights var2) {
      List<ClientNuclear.Active> var3 = ClientNuclear.detonations();
      if (!var3.isEmpty()) {
         Vec3 var4 = var0.camera();

         for (ClientNuclear.Active var6 : var3) {
            MushroomModel.Shape var7 = MushroomField.shape(var6, var0.partial());
            if (var7 != null) {
               Detonation var8 = var6.d;
               BlackBody.light(MushroomModel.edgeTemperature(var7.t(), var8.yieldKt(), var8.surface()), BALL);
               double var9 = Sight.adapted(1.0, var0.ambient());
               double var11 = BALL[3] * var9;
               if (!(var11 < 0.001)) {
                  MushroomField.centre(var6, var7, CENTRE);
                  double var13 = CENTRE[0] - var4.x;
                  double var15 = CENTRE[1] - var4.y;
                  double var17 = CENTRE[2] - var4.z;
                  double var19 = var8.blocks(var7.capR());
                  double var21 = Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
                  float var23 = (float)(BALL[0] / BALL[3]);
                  float var24 = (float)(BALL[1] / BALL[3]);
                  float var25 = (float)(BALL[2] / BALL[3]);
                  double var26 = Math.max(BALL[0], Math.max(BALL[1], BALL[2]));
                  float var28 = (float)Math.pow(BALL[0] / var26, 0.45454545454545453);
                  float var29 = (float)Math.pow(BALL[1] / var26, 0.45454545454545453);
                  float var30 = (float)Math.pow(BALL[2] / var26, 0.45454545454545453);
                  double var31 = MushroomField.air(var8, var4, var0.range()).transmittance(var8.metres(var21), var8.metres(var15));
                  double var33 = var11 * var31;
                  double var35 = NukeExposure.filmShare(MushroomModel.rollUp(var7.t(), var8.yieldKt(), var8.surface()));
                  double var37 = var35 * NukeExposure.capShown(BALL[0] * var9 * var31, BALL[1] * var9 * var31, BALL[2] * var9 * var31, var9)
                     + (1.0 - var35) * Math.min(1.0, Math.pow(var33, 0.45454545454545453));
                  var2.add(var13, var15, var17, var19, var11, Math.min(1.0, Math.pow(var11, 0.45454545454545453)), var23, var24, var25);
                  double var39 = var33 * (var35 * NukeExposure.gain(var33, var9) + 1.0 - var35) * NukeFlash.overexposure(var6, var0.partial());
                  if (var33 > 0.02) {
                     var1.eyeLight(var13, var15, var17, var19, var39, var0.pixel(), var28, var29, var30, var37, GLARE);
                  }
               }
            }
         }
      }
   }

   private static void drawSkyGlow(Vec3 var0, float var1, float var2) {
      for (ClientNuclear.Active var4 : ClientNuclear.detonations()) {
         float var5 = NukeSky.amber(var4, var0, var1);
         if (!(var5 <= 0.004F)) {
            Vec3 var6 = var4.d.burst().subtract(var0).normalize();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            FarDraw.blend(false);
            BufferBuilder var7 = Tesselator.getInstance().getBuilder();
            var7.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            for (float[] var11 : ICOSPHERE) {
               double var12 = Math.max(0.0, var11[0] * var6.x + var11[1] * var6.y + var11[2] * var6.z);
               float var14 = var5 * (0.2F + 0.5F * (float)(var12 * var12 * var12));
               var7.vertex(var11[0] * var2, var11[1] * var2, var11[2] * var2).color(1.0F, 0.55F, 0.22F, var14).endVertex();
            }

            FarDraw.draw(var7);
         }
      }
   }

   private static void drawReentry(ClientLevel var0, Camera var1, Vec3 var2, float var3, float var4) {
      double var5 = (float)var0.getGameTime() + var3;

      for (S2C.NukeWarning var8 : ClientNuclear.warnings()) {
         double var9 = var8.detonateTime() - var5;
         if (!(var9 < 0.0) && !(var9 > 60.0)) {
            Vec3 var11 = var8.target().add(0.0, var8.airBurst() ? var8.burstHeight() : 0.0, 0.0);
            Vec3 var12 = reentryDirection(var8);
            double var13 = var9 / 60.0;
            double var15 = 60000.0F * var8.scale();
            Vec3 var17 = var11.add(var12.scale(-var15 * var13));
            Vec3 var18 = var17.add(var12.scale(-Math.min(var15 * 0.25, var15 * (1.0 - var13) + 2000.0F * var8.scale())));
            if (!setupFlare()) {
               return;
            }

            Vector3f var19 = var1.getLeftVector();
            Vector3f var20 = var1.getUpVector();
            BufferBuilder var21 = Tesselator.getInstance().getBuilder();
            var21.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            byte var22 = 24;

            for (int var23 = 0; var23 <= var22; var23++) {
               Vec3 var24 = var17.lerp(var18, (double)var23 / var22).subtract(var2);
               double var25 = var24.length();
               double var27 = var25 > var4 ? var4 / var25 : 1.0;
               float var29 = (float)(var25 * var27 * (var23 == 0 ? 0.035 : 0.012 * (1.0 - 0.7 * var23 / var22)));
               float var30 = (float)(var23 == 0 ? 1.0 : 0.8 * (1.0 - (double)var23 / var22));
               FarDraw.billboard(
                  var21,
                  var19,
                  var20,
                  (float)(var24.x * var27),
                  (float)(var24.y * var27),
                  (float)(var24.z * var27),
                  var29,
                  0.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  1.0F,
                  0.9F - 0.4F * var23 / var22,
                  0.7F - 0.5F * var23 / var22,
                  var30
               );
            }

            FarDraw.draw(var21);
         }
      }
   }

   static Vec3 reentryDirection(S2C.NukeWarning var0) {
      Vec3 var1 = var0.target().subtract(var0.launchPos());
      Vec3 var2 = new Vec3(var1.x, 0.0, var1.z);
      var2 = var2.lengthSqr() < 1.0 ? new Vec3(1.0, 0.0, 0.0) : var2.normalize();
      return var2.scale(0.34).add(0.0, -0.94, 0.0).normalize();
   }

   private static void drawBlackRain(ClientLevel var0, Vec3 var1, float var2) {
      float var3 = NukeSky.blackRain();
      if (!(var3 <= 0.0F)) {
         int var4 = Mth.floor(var1.x);
         int var5 = Mth.floor(var1.z);
         byte var6 = 10;
         float var7 = (float)(var0.getGameTime() % 100000L) + var2;
         FarDraw.setup(RAIN, false);
         BufferBuilder var8 = Tesselator.getInstance().getBuilder();
         var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

         for (int var9 = var4 - var6; var9 <= var4 + var6; var9++) {
            for (int var10 = var5 - var6; var10 <= var5 + var6; var10++) {
               double var11 = var9 + 0.5 - var1.x;
               double var13 = var10 + 0.5 - var1.z;
               double var15 = Math.sqrt(var11 * var11 + var13 * var13);
               if (!(var15 > var6)) {
                  int var17 = var0.getHeight(Types.MOTION_BLOCKING, var9, var10);
                  float var18 = (float)Math.max((double)var17, var1.y + 12.0);
                  float var19 = (float)Math.max((double)var17, var1.y - 6.0);
                  if (!(var18 <= var19)) {
                     long var20 = BlockPos.asLong(var9, 0, var10) * 3129871L;
                     float var22 = (float)(var20 & 255L) / 255.0F;
                     float var23 = (float)(-var13 / Math.max(var15, 0.01)) * 0.5F;
                     float var24 = (float)(var11 / Math.max(var15, 0.01)) * 0.5F;
                     float var25 = (float)var11;
                     float var26 = (float)var13;
                     float var27 = -(var7 * 0.045F + var22 * 7.0F);
                     float var28 = var27 + (var18 - var19) / 8.0F;
                     float var29 = (float)(0.55 * var3 * (1.0 - var15 / (var6 + 1)));
                     float var30 = (float)(var19 - var1.y);
                     float var31 = (float)(var18 - var1.y);
                     var8.vertex(var25 - var23, var31, var26 - var24).uv(0.0F, var27).color(0.12F, 0.11F, 0.1F, var29).endVertex();
                     var8.vertex(var25 + var23, var31, var26 + var24).uv(1.0F, var27).color(0.12F, 0.11F, 0.1F, var29).endVertex();
                     var8.vertex(var25 + var23, var30, var26 + var24).uv(1.0F, var28).color(0.12F, 0.11F, 0.1F, var29).endVertex();
                     var8.vertex(var25 - var23, var30, var26 - var24).uv(0.0F, var28).color(0.12F, 0.11F, 0.1F, var29).endVertex();
                  }
               }
            }
         }

         FarDraw.draw(var8);
      }
   }

   static final class Icosphere {
      private Icosphere() {
      }

      static float[][] build(int var0) {
         float var1 = (1.0F + Mth.sqrt(5.0F)) / 2.0F;
         ArrayList var2 = new ArrayList();
         float[][] var3 = new float[][]{
            {-1.0F, var1, 0.0F},
            {1.0F, var1, 0.0F},
            {-1.0F, -var1, 0.0F},
            {1.0F, -var1, 0.0F},
            {0.0F, -1.0F, var1},
            {0.0F, 1.0F, var1},
            {0.0F, -1.0F, -var1},
            {0.0F, 1.0F, -var1},
            {var1, 0.0F, -1.0F},
            {var1, 0.0F, 1.0F},
            {-var1, 0.0F, -1.0F},
            {-var1, 0.0F, 1.0F}
         };
         int[][] var4 = new int[][]{
            {0, 11, 5},
            {0, 5, 1},
            {0, 1, 7},
            {0, 7, 10},
            {0, 10, 11},
            {1, 5, 9},
            {5, 11, 4},
            {11, 10, 2},
            {10, 7, 6},
            {7, 1, 8},
            {3, 9, 4},
            {3, 4, 2},
            {3, 2, 6},
            {3, 6, 8},
            {3, 8, 9},
            {4, 9, 5},
            {2, 4, 11},
            {6, 2, 10},
            {8, 6, 7},
            {9, 8, 1}
         };

         for (int[] var8 : var4) {
            var2.add(new Vector3f(var3[var8[0]]).normalize());
            var2.add(new Vector3f(var3[var8[1]]).normalize());
            var2.add(new Vector3f(var3[var8[2]]).normalize());
         }

         for (int var14 = 0; var14 < var0; var14++) {
            ArrayList var16 = new ArrayList(var2.size() * 4);

            for (byte var18 = 0; var18 < var2.size(); var18 += 3) {
               Vector3f var20 = (Vector3f)var2.get(var18);
               Vector3f var9 = (Vector3f)var2.get(var18 + 1);
               Vector3f var10 = (Vector3f)var2.get(var18 + 2);
               Vector3f var11 = new Vector3f(var20).add(var9).normalize();
               Vector3f var12 = new Vector3f(var9).add(var10).normalize();
               Vector3f var13 = new Vector3f(var10).add(var20).normalize();
               var16.addAll(List.of(var20, var11, var13, var9, var12, var11, var10, var13, var12, var11, var12, var13));
            }

            var2 = var16;
         }

         float[][] var15 = new float[var2.size()][];

         for (byte var17 = 0; var17 < var2.size(); var17 += 3) {
            float[] var19 = new float[3];

            for (int var21 = 0; var21 < 3; var21++) {
               Vector3f var23 = (Vector3f)var2.get(var17 + var21);
               var19[var21] = (float)(Math.atan2(var23.z, var23.x) / (Math.PI * 2) + 0.5);
            }

            float var22 = Math.max(var19[0], Math.max(var19[1], var19[2]));

            for (int var24 = 0; var24 < 3; var24++) {
               if (var22 - var19[var24] > 0.5F) {
                  var19[var24]++;
               }

               Vector3f var25 = (Vector3f)var2.get(var17 + var24);
               var15[var17 + var24] = new float[]{
                  var25.x, var25.y, var25.z, var19[var24] * 2.0F, (float)(Math.acos(Mth.clamp(var25.y, -1.0F, 1.0F)) / Math.PI)
               };
            }
         }

         return var15;
      }
   }
}
