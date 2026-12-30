package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.drone.CameraDroneFlight;
import com.fullfud.fullfud.common.entity.drone.CameraOptics;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class CameraDroneHud {
   private static final ResourceLocation ICONS = new ResourceLocation("fullfud", "textures/gui/camera_drone_icons.png");
   static final int ICON_BACK = 0;
   static final int ICON_CLOUD = 1;
   static final int ICON_GIMBAL = 2;
   static final int ICON_SATELLITE = 5;
   static final int ICON_CAMERA = 6;
   static final int ICON_PLAYBACK = 7;
   static final int ICON_ARROW = 8;
   static final int ICON_PALETTE = 9;
   static final int ICON_PLUS = 10;
   static final int ICON_MINUS = 11;
   static final int ICON_TAKEOFF = 12;
   static final int ICON_LAND = 13;
   static final int ICON_HOME = 14;
   static final int ICON_WARNING = 15;
   static final int ICON_FFC = 16;
   static final int ICON_PINPOINT = 17;
   static final int WHITE = -1;
   static final int GREY = -4933442;
   static final int DIM = -9538694;
   static final int GREEN = -14694294;
   static final int FRAME_GREEN = -13703776;
   static final int YELLOW = -670440;
   static final int ORANGE = -681437;
   static final int RED = -1686203;
   static final int BLUE = -13660929;
   static final int BAR = -1275068416;
   static final int PANEL = -1946157056;
   private final List<CameraDroneHud.Hotspot> hotspots = new ArrayList<>();
   private float spotTemperature = Float.NaN;
   private float sceneMin = 0.0F;
   private float sceneMax = 40.0F;
   private int satellites = 19;
   private boolean mapExpanded;
   private final ArrayDeque<Vec3> track = new ArrayDeque<>();

   public List<CameraDroneHud.Hotspot> hotspots() {
      return this.hotspots;
   }

   public void tick(CameraDroneEntity drone) {
      Minecraft minecraft = Minecraft.getInstance();
      if (drone.getView() == CameraOptics.View.IR) {
         Vec3 camera = CameraDroneClient.cameraPosition(drone, 1.0F);
         float yaw = CameraDroneClient.cameraYaw(drone, 1.0F);
         float tilt = CameraDroneClient.cameraTilt(drone, 1.0F);
         float spot = CameraDroneThermometer.measure(drone, camera, Vec3.directionFromRotation(-tilt, yaw));
         this.spotTemperature = !Float.isNaN(this.spotTemperature) && !(Math.abs(spot - this.spotTemperature) > 25.0F)
            ? this.spotTemperature + (spot - this.spotTemperature) * 0.35F
            : spot;
         double half = CameraDroneClient.fieldOfView() * 0.4;
         float min = spot;
         float max = spot;

         for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
               if (i != 0 || j != 0) {
                  float t = CameraDroneThermometer.measure(drone, camera, Vec3.directionFromRotation((float)(-tilt + j * half), (float)(yaw + i * half * 1.25)));
                  min = Math.min(min, t);
                  max = Math.max(max, t);
               }
            }
         }

         this.sceneMin = this.sceneMin + (min - this.sceneMin) * 0.3F;
         this.sceneMax = this.sceneMax + (Math.max(max, min + 5.0F) - this.sceneMax) * 0.3F;
      }

      if (drone.tickCount % 40 == 0) {
         boolean sky = drone.level().canSeeSky(drone.blockPosition());
         int base = sky ? 18 : 7;
         this.satellites = base + Math.floorMod((int)(drone.level().getGameTime() / 400L) * 7 + drone.getId(), 5);
      }

      if (minecraft.level != null && drone.tickCount % 2 == 0) {
         CameraDroneMap.update(minecraft.level, drone.getX(), drone.getZ());
      }

      if (drone.isFlying() && drone.tickCount % 5 == 0 && (this.track.isEmpty() || this.track.peekLast().distanceToSqr(drone.position()) > 1.0)) {
         this.track.addLast(drone.position());

         while (this.track.size() > 600) {
            this.track.removeFirst();
         }
      }
   }

   public void render(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      this.hotspots.clear();
      CameraDroneEntity drone = ctx.drone();
      CameraOptics.View view = drone.getView();
      if (view == CameraOptics.View.IR) {
         renderPillarbox(g, w, h);
      }

      renderSignalArtifacts(g, w, h, drone);
      renderArProjection(g, font, w, h, ctx);
      this.renderCentre(g, font, w, h, ctx);
      this.renderTopBar(g, font, w, ctx);
      renderBatteryBar(g, font, w, drone);
      this.renderLeftColumn(g, w, h, ctx);
      this.renderViewSwitch(g, font, h, ctx);
      this.renderMap(g, font, w, h, ctx);
      this.renderNavigation(g, font, w, h, ctx);
      this.renderRightColumn(g, font, w, h, ctx);
      renderCentreWarning(g, font, w, h, drone);
      if (ctx.photoFlashUntil() > System.currentTimeMillis()) {
         g.fill(0, 0, w, h, 1358954495);
      }

      if (ctx.showHelp()) {
         renderHelp(g, font, w, h);
      }
   }

   private void renderTopBar(GuiGraphics g, Font font, int w, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      g.fill(0, 0, w, 14, -1275068416);
      icon(g, 0, 1, 1, 12);
      this.hotspots.add(new CameraDroneHud.Hotspot(0, 0, 16, 14, ctx.exit()));
      CameraDroneHud.Status status = status(drone);
      String statusText = status.text().getString();
      int pillW = small(font, statusText) + 10;
      roundRect(g, 17, 2, pillW, 10, status.color());
      smallText(g, font, statusText, 22, 4, -1);
      String flight = Component.translatable("hud.fullfud.camera_drone.mode_" + drone.getFlightMode().name().toLowerCase(Locale.ROOT)).getString()
         + " - "
         + flightStatus(drone).getString();
      int flightW = font.width(flight);
      int flightX = Math.max(17 + pillW + 6, (w - flightW) / 2);
      g.drawString(font, flight, flightX, 3, -1, true);
      this.hotspots.add(new CameraDroneHud.Hotspot(flightX - 2, 0, flightW + 4, 14, () -> ctx.command().accept(4)));
      int x = w - 12;
      smallText(g, font, "...", x, 3, -1);
      this.hotspots.add(new CameraDroneHud.Hotspot(x - 3, 0, 14, 14, ctx.toggleHelp()));
      x -= 34;
      float battery = drone.getBattery();
      int batteryColor = battery <= 0.1F ? -1686203 : (battery <= 0.2F ? -681437 : -1);
      g.fill(x, 4, x + 11, 10, -16777216);
      outline(g, x, 4, 11, 6, batteryColor);
      g.fill(x + 11, 6, x + 12, 8, batteryColor);
      g.fill(x + 1, 5, x + 1 + Math.round(9.0F * battery), 9, batteryColor);
      smallText(g, font, Math.round(battery * 100.0F) + "", x + 14, 4, batteryColor);
      x -= 26;
      renderLink(g, font, x, drone);
      x -= 26;
      icon(g, 5, x, 1, 12);
      smallText(g, font, String.valueOf(this.satellites), x + 13, 4, this.satellites >= 10 ? -1 : -681437);
   }

   private static void renderLink(GuiGraphics g, Font font, int x, CameraDroneEntity drone) {
      smallText(g, font, "RC", x, 4, -1);
      float signal = drone.getSignal();
      if (drone.hasWarning(8)) {
         smallText(g, font, "X", x + 12, 4, -1686203);
      } else {
         int bars = signal > 0.66F ? 3 : (signal > 0.33F ? 2 : 1);
         int color = bars == 3 ? -14694294 : (bars == 2 ? -670440 : -1686203);

         for (int i = 0; i < 3; i++) {
            g.fill(x + 11 + i * 3, 9 - i * 2, x + 13 + i * 3, 11, i < bars ? color : -9538694);
         }
      }
   }

   private static CameraDroneHud.Status status(CameraDroneEntity drone) {
      String k = "hud.fullfud.camera_drone.status.";
      if (drone.getState() == 5) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.crashed"), -1686203);
      } else if (drone.hasWarning(8)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.link_lost"), -1686203);
      } else if (drone.hasWarning(2)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.critical_battery"), -1686203);
      } else if (drone.getDamage().cameraLost() || drone.getDamage().weakestRotor() < 1.0F) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.damaged"), -1686203);
      } else if (drone.hasWarning(16)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.interference"), -681437);
      } else if (drone.hasWarning(32)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.smart_rth"), -681437);
      } else if (drone.hasWarning(1)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.low_battery"), -681437);
      } else if (drone.hasWarning(4)) {
         return new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.obstacle"), -681437);
      } else {
         return switch (drone.getState()) {
            case 0 -> new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.ready"), -14694294);
            default -> new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.in_flight"), -14694294);
            case 3 -> new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.returning"), -681437);
            case 4 -> new CameraDroneHud.Status(Component.translatable("hud.fullfud.camera_drone.status.landing"), -681437);
         };
      }
   }

   private static Component flightStatus(CameraDroneEntity drone) {
      String k = "hud.fullfud.camera_drone.flight.";

      return Component.translatable("hud.fullfud.camera_drone.flight." + switch (drone.getState()) {
         case 0, 5 -> "standby";
         case 1 -> "takeoff";
         default -> "manual";
         case 3 -> "rth";
         case 4 -> "landing";
      });
   }

   private static void renderBatteryBar(GuiGraphics g, Font font, int w, CameraDroneEntity drone) {
      int y = 14;
      g.fill(0, 14, w, 16, -1340071904);
      float battery = drone.getBattery();
      int fill = Math.round(w * battery);
      int color = battery <= 0.1F ? -1686203 : (battery <= 0.2F ? -681437 : -14694294);
      g.fill(0, 14, fill, 16, color);
      g.fill(0, 14, Math.round(w * 0.1F), 16, -5234656);
      if (drone.hasHome() && drone.isFlying()) {
         int hx = Mth.clamp(Math.round(w * drone.batteryNeededHome()), 4, w - 4);
         g.fill(hx - 4, 14, hx + 4, 22, -670440);
         letterH(g, hx, 18, -16777216);
      }

      int seconds = drone.remainingSeconds();
      String time = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
      smallText(g, font, time, w - small(font, time) - 2, 17, -1);
   }

   private void renderLeftColumn(GuiGraphics g, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      int y = h / 2 - 46;
      boolean landed = !drone.isFlying();
      roundButton(g, 6, y, landed ? 12 : 13, ctx.holdTakeoff());
      this.hotspots.add(new CameraDroneHud.Hotspot(6, y, 18, 18, () -> ctx.command().accept(1)));
      y += 23;
      roundButton(g, 6, y, 14, ctx.holdHome());
      this.hotspots.add(new CameraDroneHud.Hotspot(6, y, 18, 18, () -> ctx.command().accept(2)));
      y += 23;
      boolean down = drone.getGimbalTilt() > -45.0F;
      roundButton(g, 6, y, 2, 0.0F);
      this.hotspots.add(new CameraDroneHud.Hotspot(6, y, 18, 18, () -> ctx.command().accept(down ? 128 : 64)));
      y += 23;
      roundButton(g, 6, y, 17, 0.0F);
      this.hotspots.add(new CameraDroneHud.Hotspot(6, y, 18, 18, () -> ctx.command().accept(256)));
   }

   private void renderViewSwitch(GuiGraphics g, Font font, int h, CameraDroneHud.Context ctx) {
      CameraOptics.View current = ctx.drone().getView();
      CameraOptics.View[] order = new CameraOptics.View[]{CameraOptics.View.IR, CameraOptics.View.ZOOM, CameraOptics.View.WIDE};
      int y = h - 36;

      for (CameraOptics.View view : order) {
         boolean selected = view == current;
         String label = view.name();
         if (selected) {
            g.fill(2, y - 1, 4, y + 6, -13703776);
         }

         smallText(g, font, label, 6, y, selected ? -1 : -4933442);
         int index = view.ordinal();
         this.hotspots.add(new CameraDroneHud.Hotspot(0, y - 3, 26, 11, () -> ctx.selectView().accept(index)));
         y += 11;
      }
   }

   private void renderMap(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      int mw = this.mapExpanded ? Math.min(176, w / 2 - 70) : 96;
      int mh = this.mapExpanded ? Math.min(128, h - 90) : 60;
      int mx = 28;
      int my = h - mh - 4;
      g.fill(27, my - 1, 28 + mw + 1, my + mh + 1, -16777216);
      this.hotspots.add(new CameraDroneHud.Hotspot(28, my, mw, mh, () -> this.mapExpanded = !this.mapExpanded));
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         ResourceLocation map = CameraDroneMap.update(minecraft.level, drone.getX(), drone.getZ());
         float partialTick = ctx.partialTick();
         double droneX = Mth.lerp(partialTick, drone.xo, drone.getX());
         double droneZ = Mth.lerp(partialTick, drone.zo, drone.getZ());
         double u = Mth.clamp(droneX - CameraDroneMap.originX() - mw / 2.0, 0.0, 192 - mw);
         double v = Mth.clamp(droneZ - CameraDroneMap.originZ() - mh / 2.0, 0.0, 192 - mh);
         int t = 2;
         g.blit(map, 28, my, mw, mh, (float)(u * 2.0), (float)(v * 2.0), mw * 2, mh * 2, 384, 384);
         double left = 28.0 - u - CameraDroneMap.originX();
         double top = my - v - CameraDroneMap.originZ();
         g.enableScissor(28, my, 28 + mw, my + mh);
         Vec3 last = null;

         for (Vec3 p : this.track) {
            if (last != null) {
               line(g, left + last.x, top + last.z, left + p.x, top + p.z, -13703776);
            }

            last = p;
         }

         BlockPos home = drone.hasHome() ? drone.getHome() : null;
         if (ctx.pilot() != null && (home == null || ctx.pilot().distanceToSqr(home.getX() + 0.5, ctx.pilot().getY(), home.getZ() + 0.5) > 25.0)) {
            int rx = (int)Math.round(left + ctx.pilot().getX());
            int ry = (int)Math.round(top + ctx.pilot().getZ());
            evenDisc(g, rx, ry, 3, -1);
            evenDisc(g, rx, ry, 2, -13660929);
         }

         if (home != null) {
            homeMarker(g, font, (int)Math.round(left + home.getX() + 0.5), (int)Math.round(top + home.getZ() + 0.5));
         }

         rotatedIcon(g, 8, (int)Math.round(left + droneX), (int)Math.round(top + droneZ), 10, 180.0F + drone.getViewYRot(partialTick), -681437);
         g.disableScissor();
         g.fill(28 + mw - 9, my, 28 + mw, my + 9, -1610612736);
         smallText(g, font, "N", 28 + mw - 7, my + 2, -1);
         int bar = this.mapExpanded ? 50 : 20;
         String barText = bar + " m";
         int by = my + mh - 4;
         g.fill(29, by - 6, 37 + bar + small(font, barText), my + mh, -1610612736);
         g.fill(31, by, 31 + bar, by + 1, -1);
         g.fill(31, by - 2, 32, by + 1, -1);
         g.fill(30 + bar, by - 2, 31 + bar, by + 1, -1);
         smallText(g, font, barText, 34 + bar, by - 4, -1);
         outline(g, 27, my - 1, mw + 2, mh + 2, -2130706433);
      }
   }

   private void renderNavigation(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      float partialTick = ctx.partialTick();
      int cx = w / 2;
      int cy = h - 33;
      int r = 28;
      evenDisc(g, cx, cy, 28, 1879048192);
      evenRing(g, cx, cy, 28, -1325400065);
      float heading = drone.getViewYRot(partialTick);

      for (int bearing = 0; bearing < 360; bearing += 30) {
         double a = Math.toRadians(bearing - (heading + 180.0F));
         int tx = cx + (int)Math.round(Math.sin(a) * 26.0);
         int ty = cy - (int)Math.round(Math.cos(a) * 26.0);
         if (bearing % 90 == 0) {
            String letter = switch (bearing) {
               case 0 -> "N";
               case 90 -> "E";
               case 180 -> "S";
               default -> "W";
            };
            int lx = cx + (int)Math.round(Math.sin(a) * 21.0);
            int ly = cy - (int)Math.round(Math.cos(a) * 21.0);
            smallText(g, font, letter, lx - small(font, letter) / 2, ly - 3, bearing == 0 ? -1686203 : -1);
         } else {
            g.fill(tx, ty, tx + 1, ty + 1, -4933442);
         }
      }

      Vec3 motion = drone.getDeltaMovement();
      double speed = motion.horizontalDistance();
      if (speed > 0.01) {
         double course = Math.toDegrees(Math.atan2(-motion.x, motion.z));
         double a = Math.toRadians(course - heading);
         double len = Math.min(24.0, speed / CameraDroneFlight.Mode.S.speedPerTick() * 24.0);
         line(g, cx, cy, cx + Math.sin(a) * len, cy - Math.cos(a) * len, -1);
      }

      if (drone.hasHome()) {
         BlockPos home = drone.getHome();
         int[] p = navPoint(drone, home.getX() + 0.5, home.getZ() + 0.5, heading, cx, cy, 28);
         homeMarker(g, font, p[0], p[1]);
         if (ctx.pilot() != null && ctx.pilot().distanceToSqr(home.getX() + 0.5, ctx.pilot().getY(), home.getZ() + 0.5) > 25.0) {
            int[] q = navPoint(drone, ctx.pilot().getX(), ctx.pilot().getZ(), heading, cx, cy, 28);
            g.fill(q[0] - 1, q[1] - 1, q[0] + 2, q[1] + 2, -13660929);
         }
      }

      icon(g, 8, cx - 6, cy - 6, 12, -681437);
      if (!drone.getFlightMode().obstacleBraking()) {
         smallText(g, font, "OFF", cx - small(font, "OFF") / 2, cy + 8, -681437);
      }

      double hs = speed * 20.0;
      double vs = drone.getDeltaMovement().y * 20.0;
      double alt = drone.hasHome() ? drone.getY() - drone.getHome().getY() : drone.heightAboveGround();
      double asl = drone.getY() - drone.level().getSeaLevel();
      int lx = cx - 28 - 6;
      rightSmall(g, font, "WS 0.0 m/s", lx, cy - 19, -4933442);
      rightBig(g, font, String.format(Locale.ROOT, "%.1f", hs), lx - 15, cy - 9, -1);
      smallText(g, font, "SPD", lx - 13, cy - 10, -4933442);
      smallText(g, font, "m/s", lx - 13, cy - 3, -4933442);
      if (drone.hasHome()) {
         BlockPos home = drone.getHome();
         double d = Math.hypot(home.getX() + 0.5 - drone.getX(), home.getZ() + 0.5 - drone.getZ());
         rightSmall(g, font, String.format(Locale.ROOT, "D %.0fm", d), lx, cy + 6, -4933442);
      }

      int rx = cx + 28 + 6;
      smallText(g, font, String.format(Locale.ROOT, "VS %.1f m/s", vs), rx, cy - 19, -4933442);
      g.drawString(font, String.format(Locale.ROOT, "%.1f", alt), rx, cy - 9, -1, true);
      int altW = font.width(String.format(Locale.ROOT, "%.1f", alt));
      smallText(g, font, "ALT", rx + altW + 2, cy - 10, -4933442);
      smallText(g, font, "m", rx + altW + 2, cy - 3, -4933442);
      smallText(g, font, String.format(Locale.ROOT, "ASL %.1f m", asl), rx, cy + 6, -4933442);
      int gx = rx + 62;
      int top = cy - 22;
      int bottom = cy + 14;
      g.fill(gx, top, gx + 1, bottom, -1593835521);
      int zeroY = top + Math.round((bottom - top) * 35.0F / 125.0F);
      g.fill(gx - 2, zeroY, gx + 3, zeroY + 1, -1593835521);
      float tilt = CameraDroneClient.cameraTilt(drone, partialTick);
      int my = top + Math.round((bottom - top) * (35.0F - tilt) / 125.0F);
      g.fill(gx - 3, my - 1, gx + 4, my + 2, -13703776);
      smallText(g, font, Math.round(tilt) + "°", gx + 6, my - 2, -1);
   }

   private static int[] navPoint(CameraDroneEntity drone, double x, double z, float heading, int cx, int cy, int r) {
      double dx = x - drone.getX();
      double dz = z - drone.getZ();
      double distance = Math.hypot(dx, dz);
      double bearing = Math.toDegrees(Math.atan2(-dx, dz));
      double a = Math.toRadians(bearing - heading);
      double rr = Math.min((double)(r - 7), distance / 16.0 * (r - 7));
      return new int[]{cx + (int)Math.round(Math.sin(a) * rr), cy - (int)Math.round(Math.cos(a) * rr)};
   }

   private void renderRightColumn(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      CameraOptics.View view = drone.getView();
      String params;
      if (view == CameraOptics.View.IR) {
         params = CameraDroneEntity.ThermalPalette.NAMES[drone.getPalette()]
            + "   "
            + Component.translatable(drone.isHighGain() ? "hud.fullfud.camera_drone.high_gain" : "hud.fullfud.camera_drone.low_gain").getString();
      } else {
         int light = drone.level().getBrightness(LightLayer.SKY, drone.blockPosition()) * (drone.level().isDay() ? 1 : 0);
         int bright = Math.max(light, drone.level().getBrightness(LightLayer.BLOCK, drone.blockPosition()));
         int iso = bright >= 12 ? 100 : (bright >= 8 ? 400 : (bright >= 4 ? 1600 : 6400));
         String shutter = bright >= 12 ? "1/1000" : (bright >= 8 ? "1/250" : (bright >= 4 ? "1/60" : "1/30"));
         params = "ISO " + iso + "   " + shutter + "   EV 0   AUTO";
      }

      int pw = small(font, params) + 8;
      g.fill(w - pw - 2, 25, w - 2, 34, -1946157056);
      smallText(g, font, params, w - pw + 2, 27, -1);
      if (view == CameraOptics.View.IR) {
         this.hotspots.add(new CameraDroneHud.Hotspot(w - pw - 2, 25, pw, 9, () -> ctx.command().accept(16)));
      }

      int x = w - 21;
      int y = h / 2 - 34;
      if (view == CameraOptics.View.IR) {
         roundButton(g, x, y, 9, 0.0F);
         this.hotspots.add(new CameraDroneHud.Hotspot(x, y, 18, 18, () -> ctx.command().accept(16)));
      } else {
         roundButton(g, x, y, 6, 0.0F);
      }

      y += 22;
      evenDisc(g, x + 9, y + 9, 10, -1);
      evenDisc(g, x + 9, y + 9, 8, -14671840);
      evenDisc(g, x + 9, y + 9, 7, -1);
      this.hotspots.add(new CameraDroneHud.Hotspot(x - 1, y - 1, 20, 20, ctx.takePhoto()));
      y += 24;
      if (view == CameraOptics.View.IR) {
         roundButton(g, x, y, 16, 0.0F);
         this.hotspots.add(new CameraDroneHud.Hotspot(x, y, 18, 18, () -> ctx.command().accept(32)));
      } else {
         roundButton(g, x, y, 7, 0.0F);
      }

      if (view != CameraOptics.View.WIDE) {
         int sx = w - 34;
         int top = 42;
         int bottom = h - 64;
         double max = view.maxZoom();
         g.fill(sx, 42, sx + 1, bottom, -1593835521);

         for (double mark : new double[]{1.0, 2.0, 5.0, 7.0, 10.0, 20.0, 28.0, 56.0}) {
            if (!(mark > max)) {
               int my = zoomY(mark, max, 42, bottom);
               g.fill(sx - 2, my, sx + 3, my + 1, -1593835521);
               rightSmall(g, font, (int)mark + "", sx - 4, my - 2, -4933442);
            }
         }

         int ky = zoomY(CameraDroneClient.shownZoom(), max, 42, bottom);
         g.fill(sx - 4, ky - 1, sx + 5, ky + 2, -13703776);
         roundButton(g, w - 21, h - 62, 10, 0.0F);
         this.hotspots.add(new CameraDroneHud.Hotspot(w - 21, h - 62, 18, 18, () -> ctx.command().accept(-1)));
         roundButton(g, w - 21, h - 41, 11, 0.0F);
         this.hotspots.add(new CameraDroneHud.Hotspot(w - 21, h - 41, 18, 18, () -> ctx.command().accept(-2)));
      }
   }

   private static int zoomY(double zoom, double max, int top, int bottom) {
      double t = Math.log(Math.max(1.0, zoom)) / Math.log(max);
      return bottom - (int)Math.round(t * (bottom - top));
   }

   private void renderCentre(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      CameraOptics.View view = drone.getView();
      double zoom = CameraDroneClient.shownZoom();
      String label = view.name() + " " + String.format(Locale.ROOT, "%.1fX", view == CameraOptics.View.WIDE ? 1.0 : zoom);
      int lw = font.width(label) + 8;
      g.fill(w / 2 - lw / 2, 20, w / 2 + lw / 2, 31, -1946157056);
      outline(g, w / 2 - lw / 2, 20, lw, 11, -13703776);
      g.drawString(font, label, w / 2 - lw / 2 + 4, 22, -13703776, false);
      int cx = w / 2;
      int cy = h / 2;
      switch (view) {
         case WIDE:
            double zoomCam = Math.max(1.0, (double)drone.getZoom());
            int fh = (int)Math.round(h / zoomCam);
            int fw = (int)Math.round(w / zoomCam);
            if (zoomCam >= 1.5) {
               corners(g, cx - fw / 2, cy - fh / 2, fw, fh, Math.max(4, Math.min(fw, fh) / 5), -13703776);
               String z = String.format(Locale.ROOT, "%.1fX", zoomCam);
               g.drawString(font, z, cx - font.width(z) / 2, cy + fh / 2 + 3, -13703776, true);
            }

            cross(g, cx, cy, 5, 2, -1056964609);
            break;
         case ZOOM:
            cross(g, cx, cy, 6, 2, -13703776);
            break;
         case IR:
            this.renderThermalOverlay(g, font, w, h, drone);
      }
   }

   private void renderThermalOverlay(GuiGraphics g, Font font, int w, int h, CameraDroneEntity drone) {
      int cx = w / 2;
      int cy = h / 2;
      cross(g, cx, cy, 6, 2, -1);
      if (!Float.isNaN(this.spotTemperature)) {
         g.drawString(font, temperature(this.spotTemperature, drone.isHighGain()), cx + 8, cy - 12, -1, true);
      }

      int imageW = (int)Math.round(h * 1.25);
      int right = Math.min(w - 60, w / 2 + imageW / 2 - 8);
      int top = h / 2 - 40;
      int bottom = h / 2 + 40;

      for (int y = top; y < bottom; y++) {
         float t = 1.0F - (float)(y - top) / (bottom - top);
         g.fill(right - 4, y, right, y + 1, paletteColor(drone.getPalette(), t));
      }

      outline(g, right - 5, top - 1, 6, bottom - top + 2, -1862270977);
      rightSmall(g, font, temperature(this.sceneMax, drone.isHighGain()), right - 7, top - 1, -1);
      rightSmall(g, font, temperature(this.sceneMin, drone.isHighGain()), right - 7, bottom - 5, -1);
   }

   private static String temperature(float celsius, boolean highGain) {
      float max = highGain ? 150.0F : 500.0F;
      float min = highGain ? -20.0F : 0.0F;
      if (celsius > max) {
         return ">" + (int)max + "°C";
      } else {
         return celsius < min ? "<" + (int)min + "°C" : String.format(Locale.ROOT, "%.1f°C", celsius);
      }
   }

   private static void renderPillarbox(GuiGraphics g, int w, int h) {
      int imageW = (int)Math.round(h * 1.25);
      int side = Math.max(0, (w - imageW) / 2);
      if (side > 0) {
         g.fill(0, 0, side, h, -16777216);
         g.fill(w - side, 0, w, h, -16777216);
      }
   }

   private static void renderArProjection(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx) {
      CameraDroneEntity drone = ctx.drone();
      if (drone.hasHome()) {
         BlockPos home = drone.getHome();
         project(g, font, w, h, ctx, new Vec3(home.getX() + 0.5, home.getY(), home.getZ() + 0.5), true);
      }

      drone.getPinPoint().ifPresent(pin -> project(g, font, w, h, ctx, Vec3.atBottomCenterOf(pin), false));
   }

   private static void project(GuiGraphics g, Font font, int w, int h, CameraDroneHud.Context ctx, Vec3 point, boolean home) {
      CameraDroneEntity drone = ctx.drone();
      float partialTick = ctx.partialTick();
      Vec3 camera = CameraDroneClient.cameraPosition(drone, partialTick);
      float yaw = CameraDroneClient.cameraYaw(drone, partialTick);
      float pitch = -CameraDroneClient.cameraTilt(drone, partialTick);
      Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
      double yawRad = Math.toRadians(yaw);
      Vec3 right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
      Vec3 up = right.cross(forward);
      Vec3 d = point.subtract(camera);
      double z = d.dot(forward);
      double x = d.dot(right);
      double y = d.dot(up);
      double focal = h / 2.0 / Math.tan(Math.toRadians(CameraDroneClient.fieldOfView()) / 2.0);
      double sx = w / 2.0 + x / Math.max(z, 0.001) * focal;
      double sy = h / 2.0 - y / Math.max(z, 0.001) * focal;
      boolean inside = z > 0.1 && sx >= 8.0 && sx <= w - 8 && sy >= 24.0 && sy <= h - 70;
      if (!inside) {
         double angle = Math.atan2(-y, z > 0.0 ? x : -x);
         sx = Mth.clamp(w / 2.0 + Math.cos(angle) * w, 10.0, w - 10);
         sy = Mth.clamp(h / 2.0 + Math.sin(angle) * h, 26.0, h - 72);
         if (Math.abs(sx - w / 2.0) < 110.0 && sy > h - 80) {
            sy = h - 80;
         }
      }

      int px = (int)Math.round(sx);
      int py = (int)Math.round(sy);
      g.pose().pushPose();
      g.pose().translate(sx - px, sy - py, 0.0);
      if (home) {
         homeMarker(g, font, px, py);
      } else {
         g.fill(px - 3, py - 3, px + 4, py + 4, -13660929);
         g.fill(px - 2, py - 2, px + 3, py + 3, -6502145);
         String distance = String.format(Locale.ROOT, "%.0fm", d.horizontalDistance());
         smallText(g, font, distance, px - small(font, distance) / 2, py + 5, -1);
      }

      g.pose().popPose();
   }

   private static void renderCentreWarning(GuiGraphics g, Font font, int w, int h, CameraDroneEntity drone) {
      Component text = null;
      if (drone.hasWarning(8)) {
         text = Component.translatable("hud.fullfud.camera_drone.warning.link_lost");
      } else if (drone.getDamage().cameraLost()) {
         text = Component.translatable("hud.fullfud.camera_drone.warning.camera_error");
      } else if (drone.isFlying() && drone.getDamage().weakestRotor() < 1.0F) {
         text = Component.translatable("hud.fullfud.camera_drone.warning.propulsion");
      } else if (drone.hasWarning(2)) {
         text = Component.translatable("hud.fullfud.camera_drone.warning.critical_battery");
      }

      if (text != null) {
         String s = text.getString();
         int tw = font.width(s) + 26;
         g.fill(w / 2 - tw / 2, 36, w / 2 + tw / 2, 50, -793764322);
         icon(g, 15, w / 2 - tw / 2 + 3, 37, 12);
         g.drawString(font, s, w / 2 - tw / 2 + 20, 39, -1, true);
      }
   }

   private static void renderSignalArtifacts(GuiGraphics g, int w, int h, CameraDroneEntity drone) {
      if (drone.hasWarning(8)) {
         g.fill(0, 0, w, h, -267382252);
      } else if (drone.getDamage().cameraLost()) {
         g.fill(0, 0, w, h, -16777216);
      }
   }

   private static void renderHelp(GuiGraphics g, Font font, int w, int h) {
      String[] keys = new String[]{
         "help_move",
         "help_alt",
         "help_yaw",
         "help_gimbal",
         "help_zoom",
         "help_takeoff",
         "help_rth",
         "help_mode",
         "help_view",
         "help_palette",
         "help_gimbal_buttons",
         "help_pin",
         "help_photo",
         "help_exit"
      };
      int lineH = 10;
      int bw = 220;
      int bh = keys.length * 10 + 8;
      int x = (w - 220) / 2;
      int y = (h - bh) / 2;
      g.fill(x, y, x + 220, y + bh, -535817708);
      outline(g, x, y, 220, bh, -13703776);

      for (int i = 0; i < keys.length; i++) {
         g.drawString(font, Component.translatable("hud.fullfud.camera_drone." + keys[i]), x + 6, y + 5 + i * 10, -1, false);
      }
   }

   static void icon(GuiGraphics g, int index, int x, int y, int size) {
      icon(g, index, x, y, size, -1);
   }

   static void icon(GuiGraphics g, int index, int x, int y, int size, int color) {
      g.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
      g.blit(ICONS, x, y, size, size, index % 8 * 16 + 2, index / 8 * 16 + 2, 12, 12, 128, 128);
      g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void rotatedIcon(GuiGraphics g, int index, int cx, int cy, int size, float degrees, int color) {
      g.pose().pushPose();
      g.pose().translate(cx, cy, 0.0F);
      g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
      icon(g, index, -size / 2, -size / 2, size, color);
      g.pose().popPose();
   }

   private static void roundButton(GuiGraphics g, int x, int y, int icon, float hold) {
      evenDisc(g, x + 9, y + 9, 9, -1879048192);
      if (hold > 0.0F) {
         int steps = Math.round(hold * 36.0F);

         for (int i = 0; i < steps; i++) {
            double a = Math.toRadians(i * 10.0);
            int px = x + 9 + (int)Math.round(Math.sin(a) * 8.5);
            int py = y + 9 - (int)Math.round(Math.cos(a) * 8.5);
            g.fill(px - 1, py - 1, px + 1, py + 1, -13703776);
         }
      }

      icon(g, icon, x + 3, y + 3, 12);
   }

   private static void homeMarker(GuiGraphics g, Font font, int x, int y) {
      evenDisc(g, x, y, 6, -1073741824);
      evenDisc(g, x, y, 5, -670440);
      letterH(g, x, y, -16777216);
   }

   private static void letterH(GuiGraphics g, int cx, int cy, int color) {
      g.fill(cx - 2, cy - 3, cx - 1, cy + 3, color);
      g.fill(cx + 1, cy - 3, cx + 2, cy + 3, color);
      g.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
   }

   static void smallText(GuiGraphics g, Font font, String text, int x, int y, int color) {
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.pose().scale(0.75F, 0.75F, 1.0F);
      g.drawString(font, text, 0, 0, color, true);
      g.pose().popPose();
   }

   static int small(Font font, String text) {
      return Math.round(font.width(text) * 0.75F);
   }

   private static void rightSmall(GuiGraphics g, Font font, String text, int right, int y, int color) {
      smallText(g, font, text, right - small(font, text), y, color);
   }

   private static void rightBig(GuiGraphics g, Font font, String text, int right, int y, int color) {
      g.drawString(font, text, right - font.width(text), y, color, true);
   }

   static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
      g.fill(x, y, x + w, y + 1, color);
      g.fill(x, y + h - 1, x + w, y + h, color);
      g.fill(x, y, x + 1, y + h, color);
      g.fill(x + w - 1, y, x + w, y + h, color);
   }

   private static void roundRect(GuiGraphics g, int x, int y, int w, int h, int color) {
      g.fill(x + 1, y, x + w - 1, y + h, color);
      g.fill(x, y + 1, x + w, y + h - 1, color);
   }

   private static void corners(GuiGraphics g, int x, int y, int w, int h, int len, int color) {
      g.fill(x, y, x + len, y + 1, color);
      g.fill(x, y, x + 1, y + len, color);
      g.fill(x + w - len, y, x + w, y + 1, color);
      g.fill(x + w - 1, y, x + w, y + len, color);
      g.fill(x, y + h - 1, x + len, y + h, color);
      g.fill(x, y + h - len, x + 1, y + h, color);
      g.fill(x + w - len, y + h - 1, x + w, y + h, color);
      g.fill(x + w - 1, y + h - len, x + w, y + h, color);
   }

   private static void cross(GuiGraphics g, int cx, int cy, int len, int gap, int color) {
      g.fill(cx - gap - len, cy, cx - gap, cy + 1, color);
      g.fill(cx + gap + 1, cy, cx + gap + 1 + len, cy + 1, color);
      g.fill(cx, cy - gap - len, cx + 1, cy - gap, color);
      g.fill(cx, cy + gap + 1, cx + 1, cy + gap + 1 + len, color);
   }

   private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
      for (int dy = -r; dy <= r; dy++) {
         int dx = (int)Math.floor(Math.sqrt(r * r - dy * dy + 0.5));
         g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
      }
   }

   private static void evenDisc(GuiGraphics g, int cx, int cy, int r, int color) {
      for (int dy = -r; dy < r; dy++) {
         double fy = dy + 0.5;
         int dx = (int)Math.round(Math.sqrt(Math.max(0.0, r * r - fy * fy)));
         g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, color);
      }
   }

   private static void evenRing(GuiGraphics g, int cx, int cy, int r, int color) {
      int steps = r * 7;

      for (int i = 0; i < steps; i++) {
         double a = (Math.PI * 2) * i / steps;
         int x = (int)Math.floor(cx + Math.sin(a) * (r - 0.5));
         int y = (int)Math.floor(cy + Math.cos(a) * (r - 0.5));
         g.fill(x, y, x + 1, y + 1, color);
      }
   }

   private static void line(GuiGraphics g, double x0, double y0, double x1, double y1, int color) {
      int steps = (int)Math.max(1.0, Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));

      for (int i = 0; i <= steps; i++) {
         int x = (int)Math.round(Mth.lerp((double)i / steps, x0, x1));
         int y = (int)Math.round(Mth.lerp((double)i / steps, y0, y1));
         g.fill(x, y, x + 1, y + 1, color);
      }
   }

   static int paletteColor(int palette, float t) {
      float[][] stops = switch (palette) {
         case 1 -> new float[][]{{1.0F, 1.0F, 1.0F}, {0.0F, 0.0F, 0.0F}};
         case 2 -> new float[][]{{0.0F, 0.0F, 0.0F}, {0.43F, 0.43F, 0.43F}, {0.85F, 0.85F, 0.85F}, {1.0F, 0.15F, 0.1F}};
         case 3 -> new float[][]{{0.0F, 0.0F, 0.05F}, {0.35F, 0.0F, 0.55F}, {0.85F, 0.15F, 0.25F}, {1.0F, 0.6F, 0.0F}, {1.0F, 1.0F, 0.85F}};
         case 4 -> new float[][]{{0.0F, 0.0F, 0.0F}, {0.45F, 0.05F, 0.0F}, {0.85F, 0.3F, 0.0F}, {1.0F, 0.75F, 0.2F}, {1.0F, 1.0F, 1.0F}};
         case 5 -> new float[][]{{0.0F, 0.0F, 0.1F}, {0.05F, 0.2F, 0.5F}, {0.4F, 0.6F, 0.85F}, {0.95F, 0.75F, 0.2F}, {1.0F, 0.95F, 0.6F}};
         case 6 -> new float[][]{{0.1F, 0.1F, 0.5F}, {0.0F, 0.6F, 0.9F}, {0.2F, 0.85F, 0.2F}, {1.0F, 0.85F, 0.0F}, {1.0F, 0.1F, 0.1F}};
         case 7 -> new float[][]{{0.05F, 0.0F, 0.15F}, {0.3F, 0.1F, 0.6F}, {0.6F, 0.6F, 0.9F}, {0.9F, 0.9F, 1.0F}, {1.0F, 1.0F, 1.0F}};
         case 8 -> new float[][]{{0.0F, 0.0F, 0.3F}, {0.0F, 0.5F, 1.0F}, {0.0F, 0.9F, 0.3F}, {1.0F, 0.9F, 0.0F}, {1.0F, 0.0F, 0.0F}};
         case 9 -> new float[][]{{0.2F, 0.0F, 0.3F}, {0.0F, 0.2F, 0.9F}, {0.0F, 0.8F, 0.8F}, {0.9F, 0.9F, 0.1F}, {1.0F, 0.2F, 0.6F}};
         default -> new float[][]{{0.0F, 0.0F, 0.0F}, {1.0F, 1.0F, 1.0F}};
      };
      float scaled = Mth.clamp(t, 0.0F, 1.0F) * (stops.length - 1);
      int i = Math.min(stops.length - 2, (int)scaled);
      float f = scaled - i;
      int r = Math.round(Mth.lerp(f, stops[i][0], stops[i + 1][0]) * 255.0F);
      int gr = Math.round(Mth.lerp(f, stops[i][1], stops[i + 1][1]) * 255.0F);
      int b = Math.round(Mth.lerp(f, stops[i][2], stops[i + 1][2]) * 255.0F);
      return 0xFF000000 | r << 16 | gr << 8 | b;
   }

   public record Context(
      CameraDroneEntity drone,
      Player pilot,
      float partialTick,
      boolean showHelp,
      float holdTakeoff,
      float holdHome,
      long photoFlashUntil,
      IntConsumer command,
      Runnable exit,
      Runnable toggleHelp,
      Runnable takePhoto,
      IntConsumer selectView
   ) {
   }

   public record Hotspot(int x, int y, int w, int h, Runnable action) {
      public boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private record Status(Component text, int color) {
   }
}
