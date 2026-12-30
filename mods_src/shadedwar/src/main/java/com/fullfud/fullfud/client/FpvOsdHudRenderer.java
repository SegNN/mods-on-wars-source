package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DroneBattery;
import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.common.entity.drone.P1SunPack;
import com.fullfud.fullfud.core.Edition;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class FpvOsdHudRenderer {
   private static final int GRID_COLS = 30;
   private static final int GRID_ROWS = 16;
   private static final int SYM_VOLT = 6;
   private static final int SYM_RSSI = 1;
   private static final int SYM_ON_M = 155;
   private static final int SYM_KPH = 158;
   private static final int SYM_METRE = 12;
   private static final int SYM_SPEED = 112;
   private static final int SYM_ALTITUDE = 127;
   private static final int SYM_AMP = 154;
   private static final int SYM_MAH = 7;
   private static final int SYM_HOMEFLAG = 17;
   private static final int SYM_ARROW_EAST = 100;
   private static final int SYM_ARROW_SOUTH = 96;
   private static final int SYM_LINK_QUALITY = 123;
   private static final int SYM_THR = 4;
   private static final int SYM_AH_LEFT = 3;
   private static final int SYM_AH_RIGHT = 2;
   private static final int SYM_AH_CENTER_LINE = 114;
   private static final int SYM_AH_CENTER = 115;
   private static final int SYM_AH_CENTER_LINE_RIGHT = 116;
   private static final int SYM_AH_BAR9_0 = 128;
   private static final int SYM_AH_DECORATION = 19;
   private static final int SYM_HEADING_LINE = 29;
   private static final int SYM_HEADING_DIVIDED_LINE = 28;
   private static final int SYM_HEADING_N = 24;
   private static final int SYM_HEADING_S = 25;
   private static final int SYM_HEADING_E = 26;
   private static final int SYM_HEADING_W = 27;
   private static final int SYM_BATT_FULL = 144;
   private static final int SYM_BATT_EMPTY = 150;
   private static final int SYM_FLY_M = 156;
   private static final int SYM_MPS = 159;
   private static final int SYM_ARROW_SMALL_UP = 117;
   private static final int SYM_ARROW_SMALL_DOWN = 118;
   private static final int[] COMPASS_BAR_BASE = new int[]{27, 29, 28, 29, 24, 29, 28, 29, 26, 29, 28, 29, 25, 29, 28, 29};
   private static final BfGlyphFont GLYPH_FONT = new BfGlyphFont();
   private static final BfGlyphFont CROSSHAIR_FONT = new BfGlyphFont(
      new ResourceLocation("fullfud", "osd/crosshair_thin.mcm"),
      new ResourceLocation("fullfud", "osd/default.mcm"),
      new ResourceLocation("fullfud", "osd/betaflight.mcm")
   );
   private static final int OSD_FG_COLOR = -1;
   private static final int OSD_BG_COLOR = -872415232;
   private static final int CROSSHAIR_BG_COLOR = -872415232;
   private static final int BATTERY_MAX_TICKS = 12000;
   private static UUID sessionDroneId;
   private static long sessionStartMillis;
   private static long lastFrameNanos;
   private static float headingSmooth;
   private static float horizonOffsetSmoothPx;
   private static float ampSmooth;
   private static double launchX;
   private static double launchY;
   private static double launchZ;
   private static float varioSmooth;

   private FpvOsdHudRenderer() {
   }

   public static void render(
      GuiGraphics guiGraphics,
      Minecraft minecraft,
      FpvDroneEntity drone,
      double speedMs,
      double groundSpeedKmh,
      double distanceToPilot,
      float throttleDisplayMax,
      float pilotThrottle
   ) {
      if (guiGraphics != null && minecraft != null && drone != null) {
         GLYPH_FONT.ensureLoaded();
         if (GLYPH_FONT.isLoaded()) {
            CROSSHAIR_FONT.ensureLoaded();
            DroneDamage damage = drone.getDamage();
            if (damage.cameraLost()) {
               guiGraphics.fill(0, 0, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight(), -16777216);
            }

            if (!damage.controllerLost()) {
               long nowMillis = System.currentTimeMillis();
               long nowNanos = System.nanoTime();
               if (sessionDroneId == null || !sessionDroneId.equals(drone.getUUID())) {
                  sessionDroneId = drone.getUUID();
                  sessionStartMillis = nowMillis;
                  lastFrameNanos = nowNanos;
                  headingSmooth = 0.0F;
                  horizonOffsetSmoothPx = 0.0F;
                  ampSmooth = 0.0F;
                  launchX = drone.getX();
                  launchY = drone.getY();
                  launchZ = drone.getZ();
                  varioSmooth = 0.0F;
               }

               double dtSeconds = lastFrameNanos == 0L ? 0.0 : (nowNanos - lastFrameNanos) / 1.0E9;
               lastFrameNanos = nowNanos;
               int guiW = minecraft.getWindow().getGuiScaledWidth();
               int guiH = minecraft.getWindow().getGuiScaledHeight();
               int preferredCellH = Mth.clamp(guiH / 20, 14, 18);
               int preferredCellW = Math.round(preferredCellH * 0.9444444F);
               float fit = Math.min(1.0F, Math.min((guiW - 24.0F) / (30 * preferredCellW), (guiH - 24.0F) / (16 * preferredCellH)));
               int cellH = Math.max(1, Math.round(preferredCellH * Math.max(0.1F, fit)));
               int cellW = Math.max(1, Math.round(preferredCellW * Math.max(0.1F, fit)));
               float glyphScale = Math.min(1.0F, cellH / 18.0F);
               int gridW = 30 * cellW;
               int gridH = 16 * cellH;
               int gridX = (guiW - gridW) / 2;
               int gridY = (guiH - gridH) / 2;
               String warning = warning(drone, pilotThrottle);
               if (warning != null && nowMillis / 300L % 3L != 2L) {
                  int[] warningCodes = ascii(warning);
                  drawCodesAt(
                     guiGraphics,
                     gridX + 15 * cellW - codesWidth(warningCodes, glyphScale) / 2,
                     rowToGlyphY(gridY, cellH, 10, glyphScale),
                     warningCodes,
                     glyphScale
                  );
               }

               if (drone.isP1Sun()) {
                  renderP1Sun(guiGraphics, minecraft, drone, gridX, gridY, cellW, cellH, glyphScale, nowMillis, dtSeconds, groundSpeedKmh, throttleDisplayMax);
               } else {
                  int batteryPercent = Mth.clamp(drone.getBatteryPercent(), 0, 100);
                  DronePreset preset = drone.getSyncedDronePreset();
                  float charge = drone.hasBattery() ? drone.getBatteryCharge() : 0.0F;
                  float ampTarget = drone.isArmed() ? drone.getBatteryAmps() : 0.0F;
                  ampSmooth = ampSmooth + (ampTarget - ampSmooth) * (dtSeconds > 0.0 ? (float)Mth.clamp(dtSeconds * 8.0, 0.02, 0.4) : 0.1F);
                  float packVolts = preset.batteryCells * DroneBattery.cellVolts(charge, ampSmooth, preset.batteryMah);
                  int batteryDecivolts = Mth.clamp(Math.round(packVolts * 10.0F), 0, 999);
                  int amperageDeci = Mth.clamp(Math.round(ampSmooth * 10.0F), 0, 9999);
                  int mahUsed = Mth.clamp(DroneBattery.usedMah(charge, preset.batteryMah), 0, 99999);
                  int rssi = Mth.clamp(Math.round(drone.getSignalQuality() * 100.0F), 0, 100);
                  int speed = Mth.clamp((int)Math.round(groundSpeedKmh), 0, 999);
                  int altitude = (int)Math.round(drone.getY());
                  int timerSeconds = sessionStartMillis > 0L ? (int)((nowMillis - sessionStartMillis) / 1000L) : 0;
                  double homeDx = launchX - drone.getX();
                  double homeDz = launchZ - drone.getZ();
                  int homeDistance = Mth.clamp((int)Math.round(Math.sqrt(homeDx * homeDx + homeDz * homeDz)), 0, 99999);
                  float displayMax = Math.max(throttleDisplayMax, 0.01F);
                  int throttle = Mth.clamp(Math.round(Mth.clamp(drone.getThrust() / displayMax, 0.0F, 1.0F) * 100.0F), 0, 100);
                  float partialTick = minecraft.getPartialTick();
                  float rawHeading = normalizeDegrees(drone.getVisualYaw(partialTick));
                  if (!Float.isFinite(rawHeading)) {
                     rawHeading = 0.0F;
                  }

                  if (!Float.isFinite(headingSmooth)) {
                     headingSmooth = rawHeading;
                  }

                  headingSmooth = lerpAngleDegrees(headingSmooth, rawHeading, 0.22F);
                  int heading = Math.floorMod(Math.round(headingSmooth), 360);
                  int headingArrowSymbol = directionArrowSymbol(headingSmooth);
                  float bearingToHome = (float)Math.toDegrees(Math.atan2(-homeDx, homeDz));
                  float relativeHomeHeading = Mth.wrapDegrees(bearingToHome - headingSmooth);
                  int homeDirectionSymbol = directionArrowSymbol(relativeHomeHeading);
                  float roll = drone.getVisualRoll(partialTick);
                  float pitch = Mth.clamp(drone.getVisualPitch(partialTick), -75.0F, 75.0F);
                  float horizonOffsetPx = -pitch * 2.5F;
                  String craftName = sanitizeCraftName(minecraft.player != null ? minecraft.player.getName().getString() : "FULLFUD5");
                  int leftX = gridX + cellW;
                  int rightX = gridX + 29 * cellW;
                  int topRow = 1;
                  int bottomRow = 14;
                  int[] craftCodes = ascii(craftName);
                  int[] batteryCodes = concat(
                     new int[]{batterySymbolForPercent(batteryPercent)}, ascii(batteryDecivolts / 10 + "." + batteryDecivolts % 10), new int[]{6}
                  );
                  int[] rssiCodes = concat(new int[]{1}, ascii(String.valueOf(rssi)));
                  int[] timerCodes = concat(new int[]{155}, ascii(formatTime(timerSeconds)));
                  int[] speedCodes = concat(new int[]{112}, ascii(String.valueOf(speed)), new int[]{158});
                  int[] altitudeCodes = concat(new int[]{127}, ascii(String.valueOf(altitude)), new int[]{12});
                  int[] homeCodes = concat(new int[]{homeDirectionSymbol}, ascii(String.valueOf(homeDistance)), new int[]{12});
                  int[] headingCodes = concat(new int[]{headingArrowSymbol}, ascii(String.valueOf(heading)));
                  int[] linkCodes = concat(new int[]{GLYPH_FONT.hasVisiblePixels(123) ? 123 : 1}, ascii(String.valueOf(rssi)));
                  int[] throttleCodes = concat(new int[]{4}, ascii(String.valueOf(throttle)));
                  int[] ampCodes = concat(ascii(amperageDeci / 10 + "." + amperageDeci % 10), new int[]{154});
                  int[] mahCodes = concat(ascii(String.valueOf(mahUsed)), new int[]{7});
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 1, glyphScale), craftCodes, glyphScale);
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 14, glyphScale), batteryCodes, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(rssiCodes, glyphScale), rowToGlyphY(gridY, cellH, 1, glyphScale), rssiCodes, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(timerCodes, glyphScale), rowToGlyphY(gridY, cellH, 14, glyphScale), timerCodes, glyphScale);
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 3, glyphScale), speedCodes, glyphScale);
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 4, glyphScale), altitudeCodes, glyphScale);
                  if (drone.carriesLauncher()) {
                     drawCodesAt(
                        guiGraphics,
                        leftX,
                        rowToGlyphY(gridY, cellH, 6, glyphScale),
                        ascii(Edition.name("RPG", "RKT") + (drone.isRpgLoaded() ? " RDY" : " ---")),
                        glyphScale
                     );
                  }

                  drawCrosshair(guiGraphics, gridX, gridY, cellW, cellH, 14, 7, glyphScale);
                  drawHorizon(guiGraphics, gridX, gridY, cellW, cellH, 14, 7, horizonOffsetPx * glyphScale, roll, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(homeCodes, glyphScale), rowToGlyphY(gridY, cellH, 3, glyphScale), homeCodes, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(headingCodes, glyphScale), rowToGlyphY(gridY, cellH, 4, glyphScale), headingCodes, glyphScale);
                  drawCompassBarSmooth(guiGraphics, gridX, gridY, cellW, cellH, 10, 0, headingSmooth, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(linkCodes, glyphScale), rowToGlyphY(gridY, cellH, 5, glyphScale), linkCodes, glyphScale);
                  drawCodesAt(guiGraphics, rightX - codesWidth(throttleCodes, glyphScale), rowToGlyphY(gridY, cellH, 6, glyphScale), throttleCodes, glyphScale);
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 5, glyphScale), ampCodes, glyphScale);
                  drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 6, glyphScale), mahCodes, glyphScale);
               }
            }
         }
      }
   }

   private static void renderP1Sun(
      GuiGraphics guiGraphics,
      Minecraft minecraft,
      FpvDroneEntity drone,
      int gridX,
      int gridY,
      int cellW,
      int cellH,
      float glyphScale,
      long nowMillis,
      double dtSeconds,
      double groundSpeedKmh,
      float throttleDisplayMax
   ) {
      float thrust = Mth.clamp(drone.getThrust() / Math.max(throttleDisplayMax, 0.01F), 0.0F, 1.0F);
      float signal = Mth.clamp(drone.getSignalQuality(), 0.0F, 1.0F);
      boolean frameStep = dtSeconds > 0.0 && dtSeconds < 0.5;
      float amps = P1SunPack.current(drone.isArmed(), drone.getThrust());
      ampSmooth = ampSmooth + (amps - ampSmooth) * (frameStep ? (float)Mth.clamp(dtSeconds * 6.0, 0.02, 0.3) : 0.1F);
      float charge = Mth.clamp(drone.getBatteryTicks() / 12000.0F, 0.0F, 1.0F);
      int mahUsedP1 = P1SunPack.usedMah(charge);
      float cellVolts = Mth.clamp(P1SunPack.cellVolts(charge, ampSmooth), 2.8F, 4.35F);
      float climb = (float)(drone.getY() - drone.yo) * 20.0F;
      varioSmooth = varioSmooth + (climb - varioSmooth) * (frameStep ? (float)Mth.clamp(dtSeconds * 4.0, 0.02, 0.25) : 0.1F);
      double altitude = drone.getY() - launchY;
      int timerSeconds = sessionStartMillis > 0L ? (int)((nowMillis - sessionStartMillis) / 1000L) : 0;
      int leftX = gridX + cellW;
      int rightX = gridX + 27 * cellW;
      int centerX = gridX + 15 * cellW;
      int[] modeCodes = ascii("ACRO");
      int[] craftCodes = ascii("P1SUN");
      int[] rssiCodes = concat(new int[]{1}, ascii(String.format(Locale.ROOT, "%3d", Math.round(-50.0F - (1.0F - signal) * 65.0F))));
      int[] rfCodes = ascii("L:1:2.5");
      int[] linkCodes = concat(new int[]{glyphOr(123, 76)}, ascii(String.format(Locale.ROOT, "%3d", Math.round(signal * 100.0F))));
      int[] throttleCodes = concat(new int[]{4}, ascii(String.format(Locale.ROOT, "%3d", Math.round(thrust * 100.0F))));
      int[] varioCodes = concat(
         new int[]{glyphOr(varioSmooth >= 0.0F ? 117 : 118, varioSmooth >= 0.0F ? 43 : 45)},
         ascii(String.format(Locale.ROOT, "%4.1f", Math.min(99.9F, Math.abs(varioSmooth)))),
         new int[]{glyphOr(159, 77)}
      );
      int[] altitudeCodes = concat(new int[]{127}, ascii(String.format(Locale.ROOT, "%.1f", Mth.clamp(altitude, -999.9, 9999.9))), new int[]{12});
      int[] speedCodes = concat(new int[]{112}, ascii(String.format(Locale.ROOT, "%3d", Mth.clamp((int)Math.round(groundSpeedKmh), 0, 999))), new int[]{158});
      int[] ampCodes = concat(ascii(String.format(Locale.ROOT, "%5.2f", ampSmooth)), new int[]{154});
      int[] cellCodes = concat(
         new int[]{batterySymbolForPercent(Math.round(charge * 100.0F))}, ascii(String.format(Locale.ROOT, "%.1f", cellVolts)), new int[]{6}
      );
      int[] mahCodes = concat(ascii(String.format(Locale.ROOT, "%4d", mahUsedP1)), new int[]{7});
      int[] timerCodes = concat(new int[]{glyphOr(156, 155)}, ascii(formatTime(timerSeconds)));
      drawCodesAt(guiGraphics, centerX - codesWidth(craftCodes, glyphScale) / 2, rowToGlyphY(gridY, cellH, 1, glyphScale), craftCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(rssiCodes, glyphScale), rowToGlyphY(gridY, cellH, 1, glyphScale), rssiCodes, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 2, glyphScale), modeCodes, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 3, glyphScale), rfCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(linkCodes, glyphScale), rowToGlyphY(gridY, cellH, 3, glyphScale), linkCodes, glyphScale);
      drawCrosshair(guiGraphics, gridX, gridY, cellW, cellH, 14, 7, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 7, glyphScale), throttleCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(varioCodes, glyphScale), rowToGlyphY(gridY, cellH, 6, glyphScale), varioCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(altitudeCodes, glyphScale), rowToGlyphY(gridY, cellH, 8, glyphScale), altitudeCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(speedCodes, glyphScale), rowToGlyphY(gridY, cellH, 9, glyphScale), speedCodes, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 11, glyphScale), ampCodes, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 12, glyphScale), cellCodes, glyphScale);
      drawCodesAt(guiGraphics, leftX, rowToGlyphY(gridY, cellH, 13, glyphScale), mahCodes, glyphScale);
      drawCodesAt(guiGraphics, rightX - codesWidth(timerCodes, glyphScale), rowToGlyphY(gridY, cellH, 13, glyphScale), timerCodes, glyphScale);
   }

   private static String warning(FpvDroneEntity drone, float pilotThrottle) {
      if (drone.isFailsafe()) {
         return "FAILSAFE";
      } else if (drone.isArmed()) {
         if (drone.isTurtle()) {
            return "CRASH FLIP";
         } else {
            return drone.getBatteryCharge() < 0.2F ? "LOW BATTERY" : null;
         }
      } else if (Float.isNaN(pilotThrottle)) {
         return null;
      } else {
         FpvDroneEntity.ArmBlock block = drone.armBlock(pilotThrottle);
         return block != null ? block.osd : null;
      }
   }

   private static int glyphOr(int code, int fallback) {
      return GLYPH_FONT.hasVisiblePixels(code) ? code : fallback;
   }

   private static void drawCrosshair(GuiGraphics guiGraphics, int gridX, int gridY, int cellW, int cellH, int cellX, int cellY, float glyphScale) {
      int x = gridX + cellX * cellW;
      int y = gridY + cellY * cellH;
      int centerX = x + cellW;
      int centerY = y + cellH;
      int glyphW = glyphWidth(glyphScale);
      int leftGlyphX = centerX - glyphW * 3 / 2;
      int glyphY = centerY - glyphHeight(glyphScale) / 2;
      BfGlyphFont font = CROSSHAIR_FONT.isLoaded() ? CROSSHAIR_FONT : GLYPH_FONT;
      font.drawCodeScaled(guiGraphics, 114, leftGlyphX, glyphY, glyphScale, -1, -872415232);
      font.drawCodeScaled(guiGraphics, 115, leftGlyphX + glyphW, glyphY, glyphScale, -1, -872415232);
      font.drawCodeScaled(guiGraphics, 116, leftGlyphX + glyphW * 2, glyphY, glyphScale, -1, -872415232);
   }

   private static void drawHorizon(
      GuiGraphics guiGraphics, int gridX, int gridY, int cellW, int cellH, int baseX, int baseY, float offsetPx, float rollDegrees, float glyphScale
   ) {
      int x = gridX + baseX * cellW;
      int y = gridY + baseY * cellH;
      int centerX = x + cellW;
      int centerY = y + cellH;
      int glyphW = glyphWidth(glyphScale);
      int glyphH = glyphHeight(glyphScale);
      float radians = (float)Math.toRadians(-rollDegrees);
      float cos = Mth.cos(radians);
      float sin = Mth.sin(radians);

      for (int dx = -4; dx <= 4; dx++) {
         float localX = dx * cellW;
         float rotatedX = localX * cos - offsetPx * sin;
         float rotatedY = localX * sin + offsetPx * cos;
         int glyphX = Math.round(centerX + rotatedX - glyphW / 2.0F);
         int glyphY = Math.round(centerY + rotatedY - glyphH / 2.0F);
         GLYPH_FONT.drawCodeScaled(guiGraphics, 132, glyphX, glyphY, glyphScale, -1, -872415232);
      }
   }

   private static void drawCompassBarSmooth(
      GuiGraphics guiGraphics, int gridX, int gridY, int cellW, int cellH, int cellX, int cellY, float headingDegrees, float glyphScale
   ) {
      int x = gridX + cellX * cellW;
      int y = gridY + cellY * cellH;
      float direction = normalizeDegrees(headingDegrees) * 0.044444446F;
      int baseIndex = Mth.floor(direction);
      float frac = direction - baseIndex;
      int shiftPx = Math.round(frac * cellW);
      int visibleCells = 9;
      int drawCells = visibleCells + 1;
      int maxX = x + visibleCells * cellW;
      int glyphW = Math.max(1, Math.round(12.0F * glyphScale));
      int glyphH = Math.max(1, Math.round(18.0F * glyphScale));
      int glyphY = y + (cellH - glyphH) / 2;

      for (int i = 0; i < drawCells; i++) {
         int code = COMPASS_BAR_BASE[Math.floorMod(baseIndex + i, COMPASS_BAR_BASE.length)];
         int cellPixelX = x + i * cellW - shiftPx;
         int glyphX = cellPixelX + (cellW - glyphW) / 2;
         if (glyphX + glyphW > x && glyphX < maxX) {
            GLYPH_FONT.drawCodeScaled(guiGraphics, code, glyphX, glyphY, glyphScale, -1, -872415232);
         }
      }
   }

   private static void drawCodes(
      GuiGraphics guiGraphics, int gridX, int gridY, int cellW, int cellH, int startCellX, int startCellY, int[] codes, float glyphScale
   ) {
      for (int i = 0; i < codes.length; i++) {
         drawGlyphInCell(guiGraphics, gridX, gridY, cellW, cellH, startCellX + i, startCellY, codes[i], 0, glyphScale);
      }
   }

   private static int glyphWidth(float glyphScale) {
      return Math.max(1, Math.round(12.0F * glyphScale));
   }

   private static int glyphHeight(float glyphScale) {
      return Math.max(1, Math.round(18.0F * glyphScale));
   }

   private static int codesWidth(int[] codes, float glyphScale) {
      return codes != null && codes.length != 0 ? codes.length * glyphWidth(glyphScale) : 0;
   }

   private static int rowToGlyphY(int gridY, int cellH, int row, float glyphScale) {
      return gridY + row * cellH + (cellH - glyphHeight(glyphScale)) / 2;
   }

   private static void drawCodesAt(GuiGraphics guiGraphics, int startX, int y, int[] codes, float glyphScale) {
      if (codes != null && codes.length != 0) {
         int step = glyphWidth(glyphScale);

         for (int i = 0; i < codes.length; i++) {
            GLYPH_FONT.drawCodeScaled(guiGraphics, codes[i], startX + i * step, y, glyphScale, -1, -872415232);
         }
      }
   }

   private static void drawGlyphInCell(
      GuiGraphics guiGraphics, int gridX, int gridY, int cellW, int cellH, int cellX, int cellY, int code, int yPixelOffset, float glyphScale
   ) {
      if (cellX >= 0 && cellX < 30 && cellY >= 0 && cellY < 16) {
         int glyphW = glyphWidth(glyphScale);
         int glyphH = glyphHeight(glyphScale);
         int glyphX = gridX + cellX * cellW + (cellW - glyphW) / 2;
         int glyphY = gridY + cellY * cellH + (cellH - glyphH) / 2 + yPixelOffset;
         GLYPH_FONT.drawCodeScaled(guiGraphics, code, glyphX, glyphY, glyphScale, -1, -872415232);
      }
   }

   private static int batterySymbolForPercent(int percent) {
      float t = Mth.clamp(percent / 100.0F, 0.0F, 1.0F);
      int step = Math.round((1.0F - t) * 6.0F);
      return Mth.clamp(144 + step, 144, 150);
   }

   private static String sanitizeCraftName(String value) {
      String upper = value == null ? "" : value.toUpperCase(Locale.ROOT);
      StringBuilder clean = new StringBuilder(upper.length());

      for (int i = 0; i < upper.length(); i++) {
         char c = upper.charAt(i);
         if (c >= ' ' && c <= '~') {
            clean.append(c);
         }
      }

      String out = clean.toString().trim();
      if (out.isEmpty()) {
         out = "FULLFUD5";
      }

      return out.length() > 12 ? out.substring(0, 12) : out;
   }

   private static float normalizeDegrees(float degrees) {
      float wrapped = degrees % 360.0F;
      return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
   }

   private static float lerpAngleDegrees(float current, float target, float alpha) {
      float delta = Mth.wrapDegrees(target - current);
      return normalizeDegrees(current + delta * Mth.clamp(alpha, 0.0F, 1.0F));
   }

   private static int directionArrowSymbol(float headingDegrees) {
      int heading = Math.round(normalizeDegrees(headingDegrees));
      int direction = (heading * 16 + 180) / 360;
      direction = Math.floorMod(direction, 16);
      direction = 16 - direction;
      direction = (direction + 8) % 16;
      return 96 + direction;
   }

   private static String formatTime(int seconds) {
      int minutes = seconds / 60;
      int secs = seconds % 60;
      return String.format("%02d:%02d", minutes, secs);
   }

   private static int[] ascii(String text) {
      int[] out = new int[text.length()];

      for (int i = 0; i < text.length(); i++) {
         out[i] = text.charAt(i) & 255;
      }

      return out;
   }

   private static int[] concat(int[]... arrays) {
      int total = 0;

      for (int[] array : arrays) {
         total += array.length;
      }

      int[] result = new int[total];
      int offset = 0;

      for (int[] array : arrays) {
         System.arraycopy(array, 0, result, offset, array.length);
         offset += array.length;
      }

      return result;
   }
}
