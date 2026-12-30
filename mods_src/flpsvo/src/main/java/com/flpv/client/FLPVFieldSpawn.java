package com.flpv.client;

import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FLPVFieldSpawn {
   static final List<FLPVFieldSpawn.Card> CARDS = new ArrayList<>();
   private static BlockPos terminal = BlockPos.ZERO;
   private static final int KIND_OUT = 1;
   private static final int KIND_DESTROYED = 2;
   private static final int DW = 480;
   private static final int DH = 270;
   private static final float CARD_W = 62.0F;
   private static final float CARD_H = 62.0F;
   private static final float GAP = 4.0F;

   private FLPVFieldSpawn() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         BlockPos var2 = var1.readBlockPos();
         float var3 = var1.readFloat();
         var1.readFloat();
         int var4 = Math.min(80, var1.readVarInt());
         CARDS.clear();

         for (int var5 = 0; var5 < var4; var5++) {
            String var6 = var1.readUtf(80);
            String var7 = var1.readUtf(80);
            String var8 = var1.readUtf(64);
            String var9 = var1.readUtf(60);
            byte var10 = var1.readByte();
            long var11 = var1.readVarLong();
            CARDS.add(
               new FLPVFieldSpawn.Card(
                  var6,
                  var7,
                  var8,
                  var9,
                  var10,
                  System.currentTimeMillis() + var11,
                  var1.readUtf(40),
                  var1.readFloat(),
                  var1.readFloat(),
                  var1.readFloat(),
                  var1.readUtf(120)
               )
            );
         }

         terminal = var2;
         if (Minecraft.getInstance().screen != null) {
            return;
         }

         FLPVVehicleSpawnMode.enterField(var2.getX() + 0.5, var2.getY(), var2.getZ() + 0.5, var3);
      } else if (var0 == 2) {
         boolean var13 = var1.readBoolean();
         String var14 = var1.readUtf(300);
         if (var13) {
            if (FLPVVehicleSpawnMode.field) {
               FLPVVehicleSpawnMode.exit();
            }

            Minecraft var15 = Minecraft.getInstance();
            if (var15.player != null) {
               var15.player.displayClientMessage(Component.literal("§a" + var14), true);
            }
         } else {
            FLPVVehicleSpawnMode.setNotice(var14, true);
         }
      }
   }

   private static FLPVFieldSpawn.Card selected() {
      int var0 = FLPVVehicleSpawnMode.selected;
      return var0 >= 0 && var0 < CARDS.size() ? CARDS.get(var0) : null;
   }

   static boolean nearTerminal() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && var0.player.distanceToSqr(terminal.getX() + 0.5, terminal.getY(), terminal.getZ() + 0.5) <= 64.0;
   }

   private static String problem(FLPVFieldSpawn.Card var0) {
      if (var0.kind() == 1) {
         return "УЖЕ НА КАРТЕ";
      } else {
         if (var0.kind() == 2) {
            long var1 = var0.readyAt() - System.currentTimeMillis();
            if (var1 > 0L) {
               return "ВОССТАНОВИТСЯ ЧЕРЕЗ " + (var1 / 60000L + 1L) + " МИН";
            }
         }

         return var0.rank().isEmpty() ? "" : "НУЖНО ЗВАНИЕ: " + var0.rank().toUpperCase(Locale.ROOT);
      }
   }

   static void request() {
      FLPVFieldSpawn.Card var0 = selected();
      if (var0 != null) {
         String var1 = problem(var0);
         if (!var1.isEmpty()) {
            FLPVVehicleSpawnMode.setNotice(var1, true);
         } else if (FLPVVehicleSpawnMode.hasTarget && FLPVVehicleSpawnMode.targetValid) {
            FLPVVehicleSpawnMode.setNotice("Запрос отправлен…", false);
            AppsClient.send("field", 1, var1x -> {
               var1x.writeBlockPos(terminal);
               var1x.writeUtf(var0.ref(), 80);
               var1x.writeDouble(FLPVVehicleSpawnMode.targetX);
               var1x.writeDouble(FLPVVehicleSpawnMode.targetY);
               var1x.writeDouble(FLPVVehicleSpawnMode.targetZ);
               var1x.writeFloat(FLPVVehicleSpawnMode.targetYaw);
            });
         } else {
            FLPVVehicleSpawnMode.setNotice("Здесь не встанет: нужна ровная свободная площадка не дальше 20 блоков", true);
         }
      }
   }

   static boolean clear(Minecraft var0, double var1, double var3, double var5, float var7) {
      FLPVFieldSpawn.Card var8 = selected();
      if (var8 != null && var0.level != null) {
         double var9 = Math.max(0.6, var8.w() / 2.0 - 0.2);
         double var11 = Math.max(0.0, var8.l() / 2.0 - var9);
         double var13 = Math.toRadians(var7);
         double var15 = -Math.sin(var13);
         double var17 = Math.cos(var13);

         for (int var19 = -1; var19 <= 1; var19++) {
            double var20 = var1 + var15 * var11 * var19;
            double var22 = var5 + var17 * var11 * var19;
            AABB var24 = new AABB(var20 - var9, var3 + 0.7, var22 - var9, var20 + var9, var3 + Math.max(1.5, (double)var8.h()), var22 + var9);

            for (VoxelShape var26 : var0.level.getBlockCollisions(null, var24)) {
               if (!var26.isEmpty()) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static void renderGhost(PoseStack var0, BufferSource var1, Vec3 var2) {
      FLPVFieldSpawn.Card var3 = selected();
      if (var3 != null && FLPVVehicleSpawnMode.hasTarget) {
         boolean var4 = FLPVVehicleSpawnMode.targetValid && problem(var3).isEmpty();
         float var5 = var4 ? 0.08F : 0.88F;
         float var6 = var4 ? 0.82F : 0.08F;
         float var7 = var4 ? 0.12F : 0.06F;
         var0.pushPose();
         var0.translate(
            FLPVVehicleSpawnMode.targetX - var2.x, FLPVVehicleSpawnMode.targetY - var2.y + 0.03, FLPVVehicleSpawnMode.targetZ - var2.z
         );
         var0.mulPose(Axis.YP.rotationDegrees(-FLPVVehicleSpawnMode.targetYaw));
         double var8 = Math.max(0.6, (double)var3.w()) / 2.0;
         double var10 = Math.max(0.8, (double)var3.l()) / 2.0;
         double var12 = Math.max(0.8, (double)var3.h());
         AABB[] var14 = new AABB[]{
            new AABB(-var8, 0.0, -var10, var8, var12 * 0.55, var10), new AABB(-var8 * 0.8, var12 * 0.55, -var10 * 0.55, var8 * 0.8, var12, var10 * 0.35)
         };

         for (AABB var18 : var14) {
            VertexConsumer var19 = var1.getBuffer(RenderType.debugFilledBox());
            LevelRenderer.addChainedFilledBoxVertices(
               var0, var19, var18.minX, var18.minY, var18.minZ, var18.maxX, var18.maxY, var18.maxZ, var5, var6, var7, 0.22F
            );
            var1.endBatch(RenderType.debugFilledBox());
         }

         VertexConsumer var21 = var1.getBuffer(RenderType.lines());

         for (AABB var27 : var14) {
            LevelRenderer.renderLineBox(var0, var21, var27, var5, var6, var7, 0.85F);
         }

         for (int var23 = 0; var23 < 4; var23++) {
            double var25 = 0.6 - var23 * 0.15;
            double var28 = var10 + 0.5 + var23 * 0.35;
            LevelRenderer.renderLineBox(var0, var21, new AABB(-var25, 0.05, var28, var25, 0.15, var28 + 0.2), 1.0F, 0.82F, 0.23F, 0.9F);
         }

         var1.endBatch(RenderType.lines());
         var0.popPose();
      }
   }

   static void renderHud(GuiGraphics var0) {
      FLPVPixelCanvas var1 = FLPVPixelCanvas.ofFit(var0, 480, 270);
      var1.begin();

      try {
         int var2 = CARDS.size();
         int var3 = Math.min(7, var2);
         int var4 = FLPVVehicleSpawnMode.selected;
         if (var2 != 0) {
            int var5 = Math.max(0, Math.min(var4 - var3 / 2, var2 - var3));
            float var6 = Math.max(250.0F, var3 * 62.0F + (var3 - 1) * 4.0F + 12.0F);
            float var7 = (480.0F - var6) / 2.0F;
            float var8 = 184.0F;
            float var9 = (480.0F - var3 * 62.0F - (var3 - 1) * 4.0F) / 2.0F;
            FLPVMilUi.plate(var1, var7, var8, var6, 86.0F, 2, FLPVMilUi.TONE_PANEL);

            for (int var10 = 0; var10 < var3; var10++) {
               int var11 = var5 + var10;
               FLPVFieldSpawn.Card var12 = CARDS.get(var11);
               float var13 = var9 + var10 * 66.0F;
               float var14 = var8 + 6.0F;
               boolean var15 = var11 == var4;
               boolean var16 = !problem(var12).isEmpty();
               FLPVMilUi.plate(var1, var13, var14, 62.0F, 62.0F, 1, var15 ? FLPVMilUi.toneOf(var16 ? -1687492 : -2307672) : FLPVMilUi.TONE_TRACK);
               ResourceLocation var17 = VehiclePics.of(var12.registry(), var12.sub(), var12.icon());
               if (var17 != null) {
                  var1.texture(var17, var13 + 11.0F, var14 + 2.0F, 40.0F, 40.0F, var16 ? 2013265919 : -1);
               }

               var1.text(
                  clip(var1, var12.name().toUpperCase(Locale.ROOT), 4.6F, 56.0F),
                  var13 + 3.0F,
                  var14 + 42.0F,
                  56.0F,
                  8.0F,
                  FLPVPixelCanvas.Align.CENTER,
                  4.6F,
                  -3094857
               );
               String var18 = var12.ref().startsWith("p:") ? "ЛИЧНАЯ" : (var12.ref().startsWith("u:") ? "ПОДРАЗДЕЛЕНИЯ" : "СТОРОНЫ");
               var1.text(var18, var13 + 3.0F, var14 + 51.0F, 56.0F, 8.0F, FLPVPixelCanvas.Align.CENTER, 4.2F, var16 ? -1687492 : -7634833);
            }

            var1.text(
               "КОЛЕСО — ТЕХНИКА    R — ПОВЕРНУТЬ    ЛКМ — ПОСТАВИТЬ    ПКМ — ВЫЙТИ", var7, 255.0F, var6, 9.0F, FLPVPixelCanvas.Align.CENTER, 4.6F, -7634833
            );
            FLPVFieldSpawn.Card var22 = selected();
            String var23 = FLPVVehicleSpawnMode.notice();
            String var24 = var22 == null ? "" : problem(var22);
            boolean var25 = var23.isEmpty() ? !var24.isEmpty() : FLPVVehicleSpawnMode.noticeIsError();
            String var26 = !var23.isEmpty() ? var23 : (var22 == null ? "" : var22.name().toUpperCase(Locale.ROOT) + (var24.isEmpty() ? "" : " · " + var24));
            if (!var26.isEmpty()) {
               var26 = clip(var1, var26, 6.0F, 440.0F);
               float var28 = var1.textWidth(var26, 6.0F) + 18.0F;
               float var29 = (480.0F - var28) / 2.0F;
               float var30 = var8 - 18.0F;
               FLPVMilUi.plate(var1, var29, var30, var28, 14.0F, 1, FLPVMilUi.TONE_PANEL);
               var1.text(var26, var29, var30 + 2.5F, var28, 9.0F, FLPVPixelCanvas.Align.CENTER, 6.0F, var25 ? -1687492 : -3094857);
            }

            return;
         }
      } finally {
         var1.end();
      }
   }

   private static String clip(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      if (var0.textWidth(var1, var2) <= var3) {
         return var1;
      } else {
         String var4 = var1;

         while (var4.length() > 1 && var0.textWidth(var4 + "…", var2) > var3) {
            var4 = var4.substring(0, var4.length() - 1);
         }

         return var4 + "…";
      }
   }

   record Card(String ref, String registry, String sub, String name, int kind, long readyAt, String rank, float w, float h, float l, String icon) {
   }
}
