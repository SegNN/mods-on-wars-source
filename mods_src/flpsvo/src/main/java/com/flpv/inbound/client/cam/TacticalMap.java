package com.flpv.inbound.client.cam;

import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.hud.HudDraw;
import com.flpv.inbound.client.map.MapProjection;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.registry.ModEntities;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class TacticalMap {
   private static final double FOLLOW = 0.15;
   private static final int BG = -267774960;
   private static final int GRID = 677445520;
   private static final int GRID_TEXT = -1872691312;
   private static final int INK = -2559776;
   private static final int TRAIL = -262092545;
   private static final int ROUTE = -251690944;
   private static final int TARGET = -53200;
   private static final int CRAFT = -12224;
   private static final int OTHER = -1600081752;
   private static final int OPERATOR = -1;
   private static final int VIDEO_RING = -2139029600;
   private static final int TERRAIN_DIM = -1878387696;
   private static double cx;
   private static double cz;
   private static double scale;
   private static double cxO;
   private static double czO;
   private static double scaleO;
   private static boolean placed;

   private TacticalMap() {
   }

   static void reset() {
      placed = false;
   }

   static void tick(ClientFlights.Tracked var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         Vec3 var2 = var0.position(0.0F);
         Vec3 var3 = var1.player.position();
         double var4 = Math.min(var2.x, var3.x);
         double var6 = Math.max(var2.x, var3.x);
         double var8 = Math.min(var2.z, var3.z);
         double var10 = Math.max(var2.z, var3.z);
         double var12 = var1.getWindow().getGuiScaledWidth();
         double var14 = var1.getWindow().getGuiScaledHeight();
         double var16 = Math.min((var12 - 80.0) / Math.max(60.0, var6 - var4), (var14 - 120.0) / Math.max(60.0, var10 - var8));
         double var18 = (var4 + var6) / 2.0;
         double var20 = (var8 + var10) / 2.0;
         cxO = cx;
         czO = cz;
         scaleO = scale;
         if (!placed) {
            cxO = var18;
            cx = var18;
            czO = var20;
            cz = var20;
            scaleO = var16;
            scale = var16;
            placed = true;
         } else {
            cx = cx + (var18 - cx) * 0.15;
            cz = cz + (var20 - cz) * 0.15;
            scale = Math.exp(Mth.lerp(0.15, Math.log(scale), Math.log(var16)));
         }
      }
   }

   static int videoRange(ClientFlights.Tracked var0) {
      Minecraft var1 = Minecraft.getInstance();
      double var2 = ModEntities.of(var0.weapon()).clientTrackingRange() * 16;
      if (var1.hasSingleplayerServer()) {
         var2 *= var1.options.entityDistanceScaling().get();
      }

      int var4 = var1.options.getEffectiveRenderDistance();
      if (var1.level != null) {
         var4 = Math.min(var4, var1.level.getServerSimulationDistance());
      }

      return (int)Math.min(var2, (double)(var4 * 16));
   }

   static void render(GuiGraphics var0, Font var1, ClientFlights.Tracked var2, float var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null && placed) {
         int var5 = var0.guiWidth();
         int var6 = var0.guiHeight();
         double var7 = Mth.lerp(var3, cxO, cx);
         double var9 = Mth.lerp(var3, czO, cz);
         double var11 = Math.exp(Mth.lerp(var3, Math.log(scaleO), Math.log(scale)));
         MapProjection var13 = new MapProjection(var5 / 2.0, var6 / 2.0 + 10.0, var7, var9, var11);
         var0.fill(0, 0, var5, var6, -267774960);
         TerrainTiles.render(var0, var13, 0, 0, var5, var6);
         var0.fill(0, 0, var5, var6, -1878387696);
         grid(var0, var1, var13, var5, var6);
         Vec3 var14 = var4.player.getPosition(var3);
         int var15 = videoRange(var2);
         HudDraw.dottedCircle(var0, var13.x(var14.x), var13.y(var14.z), var15 * var11, -2139029600);
         int[] var16 = var13.at(var14);
         var0.fill(var16[0] - 3, var16[1] - 3, var16[0] + 4, var16[1] + 4, -1342177280);
         var0.fill(var16[0] - 2, var16[1] - 2, var16[0] + 3, var16[1] + 3, -1);
         label(var0, var1, Component.translatable("inbound.map.you"), var16[0], var16[1] + 5, -1);

         for (ClientFlights.Tracked var18 : ClientFlights.all()) {
            if (var18 != var2 && var18.phase() != FlightPhase.READY) {
               int[] var19 = var13.at(var18.position(var3));
               var0.fill(var19[0] - 2, var19[1] - 2, var19[0] + 3, var19[1] + 3, -1342177280);
               var0.fill(var19[0] - 1, var19[1] - 1, var19[0] + 2, var19[1] + 2, -1600081752);
            }
         }

         Vec3 var23 = var2.position(var3);
         int[] var24 = var13.at(var23);
         int[] var25 = null;

         for (Vec3 var21 : var2.trail()) {
            int[] var22 = var13.at(var21);
            if (var25 != null) {
               HudDraw.haloLine(var0, var25[0], var25[1], var22[0], var22[1], 2, -262092545);
            }

            var25 = var22;
         }

         if (var25 != null) {
            HudDraw.haloLine(var0, var25[0], var25[1], var24[0], var24[1], 2, -262092545);
         }

         Vec3 var26 = var2.velocity();
         HudDraw.heading(var0, var24[0], var24[1], (float)Math.toDegrees(Math.atan2(-var26.x, var26.z)), -12224);
         label(
            var0,
            var1,
            Component.translatable("inbound.hud.number", new Object[]{var2.number}).append(var2.nuclear() ? " ☢" : ""),
            var24[0],
            var24[1] - 16,
            -12224
         );
         telemetry(var0, var1, var2, var23, var26, var3);
         status(var0, var1, var2, var23, var14, var15, var5, var6);
      }
   }

   private static void grid(GuiGraphics var0, Font var1, MapProjection var2, int var3, int var4) {
      var2.drawGrid(var0, var1, 0, 0, var3, var4, 677445520, -1872691312);
      MutableComponent var5 = Component.translatable("inbound.map.north_up");
      var0.drawString(var1, var5, var3 / 2 - var1.width(var5) / 2, 26, -1872691312);
   }

   private static void telemetry(GuiGraphics var0, Font var1, ClientFlights.Tracked var2, Vec3 var3, Vec3 var4, float var5) {
      byte var6 = 10;
      int var7 = 8;
      var0.drawString(var1, Component.translatable("inbound.camera.no_link").withStyle(ChatFormatting.BOLD), var6, var7, -16320);
      var7 += 14;
      MutableComponent var8 = Component.translatable("inbound.hud.flight", new Object[]{var2.displayName().getString().toUpperCase(Locale.ROOT), var2.number});
      var0.drawString(var1, var8, var6, var7, -2559776);
      var7 += 11;
      var0.drawString(
         var1, var2.phase().displayName().getString().toUpperCase(Locale.ROOT), var6, var7, var2.phase() == FlightPhase.TERMINAL ? -49088 : -2559776
      );
      var7 += 14;
      double var9 = ClientFlights.kmh(var4.length());
      Component[] var11 = new Component[]{
         Component.translatable("inbound.map.height", new Object[]{String.format(Locale.ROOT, "%.0f", var3.y)}),
         Component.translatable("inbound.camera.speed", new Object[]{String.format(Locale.ROOT, "%.0f", var9)})
      };

      for (int var12 = 0; var12 < var11.length; var12++) {
         var0.drawString(var1, var11[var12], var6, var7, var12 == var11.length - 1 ? -16320 : -2559776);
         var7 += 11;
      }
   }

   private static void status(GuiGraphics var0, Font var1, ClientFlights.Tracked var2, Vec3 var3, Vec3 var4, int var5, int var6, int var7) {
      double var8 = var3.x - var4.x;
      double var10 = var3.z - var4.z;
      int var12 = (int)Math.sqrt(var8 * var8 + var10 * var10);
      MutableComponent var13 = var12 > var5
         ? Component.translatable("inbound.map.video_at", new Object[]{var5, var12})
         : Component.translatable("inbound.map.connecting");
      var0.drawString(var1, var13.copy().withStyle(ChatFormatting.GRAY), var6 / 2 - var1.width(var13) / 2, var7 - 48, -2559776);
   }

   private static void label(GuiGraphics var0, Font var1, Component var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3 - var1.width(var2) / 2, var4, var5);
   }
}
