package com.flpv.client.render;

import com.flpv.client.gui.FLPVLumberScreen;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSmoothHud;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.lumber.LumberPieceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class LumberZonesClient {
   private static final String[] LABEL = new String[]{"Склад брёвен", "Пила", "Склад досок", "Сдача досок", "Выход пилы"};
   private static final float[][] COLOR = new float[][]{
      {0.85F, 0.45F, 0.12F}, {1.0F, 0.82F, 0.1F}, {0.95F, 0.85F, 0.6F}, {0.15F, 1.0F, 0.3F}, {1.0F, 1.0F, 1.0F}
   };
   private static volatile List<LumberZonesClient.Zone> zones = List.of();
   private static volatile int target = -1;
   private static volatile String shift = "";
   private static volatile Vec3 mark;
   private static volatile long markAt;
   private static final String[] TITLE = new String[]{"СКЛАД БРЁВЕН", "ПИЛА", "СКЛАД ДОСОК", "СДАЧА ДОСОК", "ВЫХОД ПИЛЫ"};
   private static final String[] HINT = new String[]{
      "неси сюда чурбаки (ПКМ — положить)",
      "ПКМ по пиле — распил чурбака",
      "неси сюда доски и фанеру (ПКМ — положить)",
      "привези стопки на грузовике",
      "здесь появляются доски"
   };
   private static final float ZONE_SIZE = 4.6F;
   private static final long HINT_MS = 5000L;
   private static String lastHint;
   private static long hintAt;

   private LumberZonesClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = Math.min(var1.readVarInt(), 16);
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(new LumberZonesClient.Zone(var1.readByte(), var1.readDouble(), var1.readDouble(), var1.readDouble(), var1.readFloat()));
         }

         zones = List.copyOf(var3);
         if (var1.isReadable()) {
            shift = var1.readUtf(16);
         }
      } else if (var0 == 2) {
         target = var1.readByte();
      } else if (var0 == 3) {
         FLPVLumberScreen.open(var1);
      } else if (var0 == 5) {
         mark = new Vec3(var1.readDouble(), var1.readDouble(), var1.readDouble());
         markAt = System.currentTimeMillis();
      }
   }

   public static LumberZonesClient.Zone targetZone() {
      int var0 = target;
      if (var0 < 0) {
         return null;
      } else {
         for (LumberZonesClient.Zone var2 : zones) {
            if (var2.kind() == var0) {
               return var2;
            }
         }

         return null;
      }
   }

   public static String label(LumberZonesClient.Zone var0) {
      return var0.kind() >= 0 && var0.kind() < LABEL.length ? LABEL[var0.kind()] : "Лесопилка";
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         List var1 = zones;
         if (!var1.isEmpty()) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.level != null && var2.player != null) {
               Vec3 var3 = var0.getCamera().getPosition();
               PoseStack var4 = FLPVLateRender.viewPose(var0);
               BufferSource var5 = var2.renderBuffers().bufferSource();
               float var6 = (float)var2.level.getGameTime() + var0.getPartialTick();
               int var7 = target;
               boolean var8 = false;

               for (LumberZonesClient.Zone var10 : (List<LumberZonesClient.Zone>)var1) {
                  double var11 = var10.x() - var3.x;
                  double var13 = var10.z() - var3.z;
                  double var15 = Math.sqrt(var11 * var11 + var13 * var13);
                  boolean var17 = var10.kind() == var7;
                  if ((var17 || !(var15 > 48.0)) && !(var15 > 400.0)) {
                     float var18 = var17 ? 1.0F : (float)Mth.clamp((48.0 - var15) / 16.0, 0.0, 0.6);
                     if (!(var18 <= 0.01F)) {
                        float[] var19 = COLOR[Mth.clamp(var10.kind(), 0, COLOR.length - 1)];
                        float var20 = var17 ? 0.8F + 0.2F * Mth.sin(var6 * 0.2F) : 1.0F;
                        ring(var4, var5, var11, var10.y() - var3.y, var13, Math.max(1.0F, var10.r()), var19, var18 * var20);
                        if (var17) {
                           beam(var4, var5, var11, var10.y() - var3.y, var13, var19, var20);
                        }

                        var8 = true;
                     }
                  }
               }

               if (var8) {
                  FLPVLateRender.Saved var21 = FLPVLateRender.begin(var0);
                  var5.endBatch();
                  FLPVLateRender.end(var21);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onHud(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && !var1.options.hideGui && var1.screen == null && !FLPVTab.open()) {
         List<LumberZonesClient.Zone> var2 = zones;
         Vec3 var3 = mark;
         boolean var4 = var3 != null && System.currentTimeMillis() - markAt < 2000L;
         if (!var2.isEmpty() || var4 || !shift.isEmpty()) {
            GuiGraphics var5 = var0.getGuiGraphics();
            int var6 = var1.getWindow().getGuiScaledWidth();
            int var7 = var1.getWindow().getGuiScaledHeight();
            double var8 = var1.getWindow().getGuiScale();
            float var10 = FLPVSmoothHud.scale(var1.getWindow().getHeight(), 540.0F, 1.0F);
            Vec3 var11 = var1.player.getEyePosition();
            int var12 = target;

            for (LumberZonesClient.Zone var14 : var2) {
               boolean var15 = var14.kind() == var12;
               double var16 = Math.sqrt(
                  (var14.x() - var11.x) * (var14.x() - var11.x) + (var14.z() - var11.z) * (var14.z() - var11.z)
               );
               if ((var15 || !(var16 > 64.0)) && !(var16 > 500.0)) {
                  Vec3 var18 = FLPVWorldProjection.project(new Vec3(var14.x(), var14.y() + 2.6, var14.z()), var6, var7);
                  if (var18 != null) {
                     int var19 = Mth.clamp(var14.kind(), 0, TITLE.length - 1);
                     float[] var20 = COLOR[Mth.clamp(var14.kind(), 0, COLOR.length - 1)];
                     int var21 = 0xFF000000 | (int)(var20[0] * 255.0F) << 16 | (int)(var20[1] * 255.0F) << 8 | (int)(var20[2] * 255.0F);
                     String var22 = (var15 ? "▼ " : "") + TITLE[var19] + " · " + (int)var16 + " м";
                     label(var5, var8, var10, var18.x, var18.y, var22, 4.6F, var15 ? -11713 : var21, 1.0F);
                     if (var16 < 12.0) {
                        label(var5, var8, var10, var18.x, var18.y + 8.6F * var10 / var8, HINT[var19], 4.0F, -2236963, 1.0F);
                     }
                  }
               }
            }

            if (var4) {
               Vec3 var23 = FLPVWorldProjection.project(var3, var6, var7);
               if (var23 != null) {
                  int var26 = (int)var23.x;
                  int var29 = (int)var23.y;
                  float var31 = 0.6F + 0.4F * Mth.sin((float)System.currentTimeMillis() / 120.0F);
                  int var17 = 0xFF000000 | (int)(255.0F * var31) << 16 | (int)(210.0F * var31) << 8 | 16;
                  var5.fill(var26 - 6, var29 - 1, var26 - 2, var29 + 1, var17);
                  var5.fill(var26 + 2, var29 - 1, var26 + 6, var29 + 1, var17);
                  var5.fill(var26 - 1, var29 - 6, var26 + 1, var29 - 2, var17);
                  var5.fill(var26 - 1, var29 + 2, var26 + 1, var29 + 6, var17);
                  label(var5, var8, var10, var26, var29 + 9, "БЕЙ СЮДА", 4.6F, -11713, 1.0F);
               }
            }

            for (LumberPieceEntity var27 : var1.level.getEntitiesOfClass(LumberPieceEntity.class, var1.player.getBoundingBox().inflate(20.0))) {
               int var30 = var27.secondsLeft();
               if (var30 >= 0 && var27.getCarrierId() < 0) {
                  Vec3 var32 = FLPVWorldProjection.project(var27.position().add(0.0, 1.2, 0.0), var6, var7);
                  if (var32 != null) {
                     String var34 = String.format(Locale.ROOT, "%d:%02d", var30 / 60, var30 % 60);
                     label(var5, var8, var10, var32.x, var32.y, var34, 4.6F, var30 < 60 ? -37024 : -11713, 1.0F);
                  }
               }
            }

            String var25 = stepHint(var12, var4);
            long var28 = System.currentTimeMillis();
            if (var25 != null && !var25.equals(lastHint)) {
               lastHint = var25;
               hintAt = var28;
            }

            if (var25 == null) {
               lastHint = null;
            }

            long var33 = var28 - hintAt;
            if (var25 != null && var33 < 5000L) {
               float var35 = var33 > 4400L ? (float)(5000L - var33) / 600.0F : 1.0F;
               label(var5, var8, var10, var6 / 2.0, var7 - 70, var25, 4.6F, -11713, var35);
            }
         }
      }
   }

   private static String stepHint(int var0, boolean var1) {
      if (var0 == 0) {
         return "Неси чурбак на «Склад брёвен» (жёлтая надпись) и нажми ПКМ";
      } else if (var0 == 1) {
         return "Неси чурбак к «Пиле» и нажми ПКМ по пиле";
      } else if (var0 == 2) {
         return "Неси связку на «Склад досок» и нажми ПКМ";
      } else if (var0 == 3) {
         return "Вези стопки на «Сдачу досок»";
      } else if (var1) {
         return "Бей топором (ПКМ) в жёлтую метку на стволе";
      } else {
         String var2 = shift;

         return switch (var2) {
            case "cutter" -> "Лесоруб: подойди к дереву в лесу и ударь топором (ПКМ); упавшее бревно бей топором — оно разлетится на чурбаки, их неси на склад";
            case "sawyer" -> "Рамщик: возьми чурбак на «Складе брёвен» (ПКМ) и неси к «Пиле»";
            case "driver" -> "Перевозчик: подъезжай на Урале, КамАЗе или M939 к «Складу досок» и грузи стопки (ПКМ)";
            default -> null;
         };
      }
   }

   private static void label(GuiGraphics var0, double var1, float var3, double var4, double var6, String var8, float var9, int var10, float var11) {
      FLPVPixelCanvas var12 = FLPVPixelCanvas.anchored(var0, 0, 0, 1, 1, var3);
      float var13 = var12.textWidth(var8, var9) + 6.0F;
      float var14 = var9 + 4.0F;
      int var15 = Math.round(var13 * var3);
      int var16 = Math.round(var14 * var3);
      FLPVPixelCanvas var17 = FLPVPixelCanvas.anchored(
         var0, Math.round((float)(var4 * var1) - var15 / 2.0F), Math.round((float)(var6 * var1) - var16 / 2.0F), Math.round(var13), Math.round(var14), var3
      );
      var17.alpha = var11;
      var17.begin();

      try {
         var17.rect(0.0F, 0.0F, var13, var14, -1609560048);
         var17.rect(0.0F, var14 - 0.5F, var13, 0.5F, var10);
         var17.text(var8, 0.0F, 0.0F, var13, var14, FLPVPixelCanvas.Align.CENTER, var9, var10);
      } finally {
         var17.end();
      }
   }

   private static void plateText(GuiGraphics var0, Minecraft var1, int var2, int var3, String var4, int var5, String var6) {
      int var7 = var1.font.width(var4) + 10;
      var0.fill(var2 - var7 / 2, var3 - 2, var2 + var7 / 2, var3 + 10, -1341124592);
      var0.fill(var2 - var7 / 2, var3 + 10, var2 + var7 / 2, var3 + 11, var5);
      var0.drawCenteredString(var1.font, var4, var2, var3, var5);
      if (var6 != null) {
         int var8 = var1.font.width(var6) + 8;
         var0.fill(var2 - var8 / 2, var3 + 12, var2 + var8 / 2, var3 + 23, -1877995504);
         var0.drawCenteredString(var1.font, var6, var2, var3 + 14, -2236963);
      }
   }

   private static void ring(PoseStack var0, BufferSource var1, double var2, double var4, double var6, float var8, float[] var9, float var10) {
      VertexConsumer var11 = var1.getBuffer(RenderType.debugQuads());
      Matrix4f var12 = var0.last().pose();
      int var13 = Mth.clamp((int)(var8 * 8.0F), 24, 96);
      float var14 = Mth.clamp(var8 * 0.5F, 1.2F, 3.0F);
      float var15 = (float)var4 + 0.05F;
      float var16 = (float)var2;
      float var17 = (float)var6;

      for (int var18 = 0; var18 < var13; var18++) {
         double var19 = (Math.PI * 2) * var18 / var13;
         double var21 = (Math.PI * 2) * (var18 + 1) / var13;
         float var23 = var16 + (float)Math.cos(var19) * var8;
         float var24 = var17 + (float)Math.sin(var19) * var8;
         float var25 = var16 + (float)Math.cos(var21) * var8;
         float var26 = var17 + (float)Math.sin(var21) * var8;
         put(var11, var12, var23, var15, var24, var9, 0.8F * var10);
         put(var11, var12, var25, var15, var26, var9, 0.8F * var10);
         put(var11, var12, var25, var15 + var14, var26, var9, 0.0F);
         put(var11, var12, var23, var15 + var14, var24, var9, 0.0F);
         put(var11, var12, var16, var15, var17, var9, 0.06F * var10);
         put(var11, var12, var16, var15, var17, var9, 0.06F * var10);
         put(var11, var12, var25, var15, var26, var9, 0.22F * var10);
         put(var11, var12, var23, var15, var24, var9, 0.22F * var10);
      }
   }

   private static void beam(PoseStack var0, BufferSource var1, double var2, double var4, double var6, float[] var8, float var9) {
      VertexConsumer var10 = var1.getBuffer(RenderType.debugQuads());
      Matrix4f var11 = var0.last().pose();
      float var12 = 0.18F;
      float var13 = (float)var4;
      float var14 = (float)var4 + 60.0F;
      float var15 = (float)var2;
      float var16 = (float)var6;
      float[][] var17 = new float[][]{
         {-var12, -var12, var12, -var12}, {var12, -var12, var12, var12}, {var12, var12, -var12, var12}, {-var12, var12, -var12, -var12}
      };

      for (float[] var21 : var17) {
         put(var10, var11, var15 + var21[0], var13, var16 + var21[1], var8, 0.75F * var9);
         put(var10, var11, var15 + var21[2], var13, var16 + var21[3], var8, 0.75F * var9);
         put(var10, var11, var15 + var21[2], var14, var16 + var21[3], var8, 0.0F);
         put(var10, var11, var15 + var21[0], var14, var16 + var21[1], var8, 0.0F);
      }
   }

   private static void put(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float[] var5, float var6) {
      var0.vertex(var1, var2, var3, var4).color(var5[0], var5[1], var5[2], Math.min(1.0F, var6)).endVertex();
   }

   public record Zone(int kind, double x, double y, double z, float r) {
   }
}
