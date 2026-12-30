package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.client.dash.DashRenderer;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveePowertrain;
import ivf.humvee.HumveeRig;
import ivf.humvee.light.LightMode;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

final class DriverDashboard {
   static final int WIDTH = 160;
   static final int HEIGHT = 74;
   static final int LAMP_Y = 40;
   static final int FUEL_Y = 58;
   static final int FUEL_TEXT_X = 24;
   static final int FUEL_TEXT_W = 42;
   static final int FUEL_BAR_X = 69;
   static final int FUEL_CELLS = 16;
   private static final Component UNIT = DashboardStyle.translated("hud.ivf.dashboard.speed_unit");
   private static final Component RPM = DashboardStyle.translated("hud.ivf.dashboard.rpm_unit");
   private static final String[] FUEL_ICON = new String[]{
      "#######...",
      "#.....#...",
      "#.....#.#.",
      "#######..#",
      "#######..#",
      "#######..#",
      "#######..#",
      "#######.##",
      "#######.#.",
      "#######.#.",
      "#######...",
      "#########."
   };
   private static final Component P = DashboardStyle.literal("P");
   private static final Component LOW = DashboardStyle.literal("L");
   private static final Component HATCH = DashboardStyle.translated("hud.ivf.dashboard.hatch_lamp");
   private static final String[] ENGINE_ICON = new String[]{
      "....#####.....",
      "......#.......",
      "...#######....",
      "...#.....#....",
      "..##.....###.#",
      "..#........#.#",
      "###........###",
      "#.#..........#",
      "###........###",
      "..#........#.#",
      "..##......##.#",
      "...########..."
   };
   private static double rpmLimit = 3600.0;
   private static Object active;
   private static boolean tracked;
   private static int flags = -1;
   private static int lastSpeed = -1;
   private static int lastRpm = -1;
   private static String lastGear = "";
   private static String notice = "";
   private static String lastFuel = "";
   private static Component fuelText = DashboardStyle.literal("0");
   private static Component speedText = DashboardStyle.literal("0");
   private static Component rpmText = DashboardStyle.literal("0");
   private static Component gearText = DashboardStyle.literal("D1");
   private static Component messageText;
   private static String messageKey = "";
   private static long noticeUntil;
   static DriverDashboard.Frame lastFrame;

   private DriverDashboard() {
   }

   static void render(GuiGraphics g) {
      lastFrame = null;
      Minecraft mc = Minecraft.getInstance();
      DriverDashboard.Reading s = mc.player == null
         ? null
         : (mc.player.getVehicle() instanceof HumveeEntity h ? wheeled(h) : (mc.player.getVehicle() instanceof Bmp2Entity b ? tracked(b) : null));
      if (s == null) {
         active = null;
         flags = -1;
         notice = "";
      } else if (!mc.options.hideGui
         && (Boolean)IvfClientConfig.DASHBOARD_VISIBLE.get()
         && (mc.screen == null || mc.screen instanceof DashboardSettingsScreen)) {
         rpmLimit = s.rpmLimit();
         tracked = s.tracked();
         long now = System.nanoTime() / 1000000L;
         int nextFlags = (s.running() ? 1 : 0) | (s.reverse() ? 2 : 0) | (s.lowRange() && !s.tracked() ? 4 : 0) | (s.parking() && !s.tracked() ? 8 : 0);
         if (active != s.vehicle()) {
            active = s.vehicle();
            flags = nextFlags;
            notice = "";
         } else if (nextFlags != flags) {
            int changed = (nextFlags ^ flags) & 13;
            if (changed != 0) {
               notice = (changed & 1) != 0
                  ? (s.running() ? "engine_on" : "engine_off")
                  : ((changed & 4) != 0 ? (s.lowRange() ? "low_range" : "high_range") : (s.parking() ? "park_on" : "park_off"));
               noticeUntil = now + 1800L;
            }

            flags = nextFlags;
         }

         boolean engineBroken = s.engineBroken();
         boolean gearboxBroken = s.gearboxBroken();
         boolean gas = s.gas();
         boolean parkingWarning = gas && s.parking() && !s.tracked();
         boolean dry = s.fuel() < 1.0E-4;
         String message = engineBroken
            ? (s.vehicle() instanceof HumveeEntity hx && hx.hydrolocked() ? "hydrolock" : "engine_broken")
            : (
               gearboxBroken
                  ? "gearbox_broken"
                  : (
                     !dry || !gas && s.running()
                        ? (
                           parkingWarning
                              ? "release_park"
                              : (
                                 gas && !s.running()
                                    ? "start_engine"
                                    : (
                                       warmth(s) < 1.0
                                          ? "engine_warming"
                                          : (waterWarning(s.vehicle()).isEmpty() ? (now < noticeUntil ? notice : "") : waterWarning(s.vehicle()))
                                    )
                              )
                        )
                        : "no_fuel"
                  )
            );
         String fuel = s.fuelCapacity() < 20.0 ? String.format(Locale.ROOT, "%.1f", s.fuel()) : Integer.toString((int)Math.floor(s.fuel()));
         if (!fuel.equals(lastFuel)) {
            lastFuel = fuel;
            fuelText = DashboardStyle.translated("hud.ivf.dashboard.fuel", fuel);
         }

         int speed = (int)Math.round(Math.abs(s.speed()) * 3.6);
         int rpm = s.running() ? Math.round(s.rpm() / 50.0F) * 50 : 0;
         String gear = s.gear();
         if (speed != lastSpeed) {
            lastSpeed = speed;
            speedText = DashboardStyle.literal(Integer.toString(speed));
         }

         if (rpm != lastRpm) {
            lastRpm = rpm;
            rpmText = DashboardStyle.literal(Integer.toString(rpm));
         }

         if (!gear.equals(lastGear)) {
            lastGear = gear;
            gearText = DashboardStyle.literal(gear);
         }

         KeyMapping key = message.equals("start_engine") ? HumveeClient.ENGINE : (message.equals("release_park") ? HumveeClient.PARK : null);
         String cache = key == null ? message : message + "|" + key.getTranslatedKeyMessage().getString();
         if (!cache.equals(messageKey)) {
            messageKey = cache;
            messageText = message.isEmpty()
               ? null
               : (
                  key == null
                     ? DashboardStyle.translated("hud.ivf.dashboard." + message)
                     : DashboardStyle.translated("hud.ivf.dashboard." + message + "_key", key.getTranslatedKeyMessage())
               );
         }

         Window window = mc.getWindow();
         int sw = window.getWidth();
         int sh = window.getHeight();
         double gui = window.getGuiScale();
         int pixelScale = Math.max(1, Math.min((Integer)IvfClientConfig.DASHBOARD_SCALE.get(), Math.min((sw - 16) / 160, (sh - 32) / 74)));
         int pw = 160 * pixelScale;
         int ph = 74 * pixelScale;
         IvfClientConfig.DashboardCorner corner = (IvfClientConfig.DashboardCorner)IvfClientConfig.DASHBOARD_CORNER.get();
         boolean right = corner == IvfClientConfig.DashboardCorner.BOTTOM_RIGHT || corner == IvfClientConfig.DashboardCorner.TOP_RIGHT;
         boolean bottom = corner == IvfClientConfig.DashboardCorner.BOTTOM_LEFT || corner == IvfClientConfig.DashboardCorner.BOTTOM_RIGHT;
         int x = right ? sw - pw - (Integer)IvfClientConfig.DASHBOARD_X.get() : (Integer)IvfClientConfig.DASHBOARD_X.get();
         x = Math.max(4, Math.min(sw - pw - 4, x));
         int inset = (Integer)IvfClientConfig.DASHBOARD_Y.get();
         double hotbarLeft = sw / 2.0 - 91.0 * gui;
         double hotbarRight = sw / 2.0 + 91.0 * gui;
         if (bottom && x < hotbarRight && x + pw > hotbarLeft) {
            inset = Math.max(inset, (int)Math.ceil(44.0 * gui) + 4);
         }

         int y = bottom ? sh - ph - inset : inset;
         y = Math.max(4, Math.min(sh - ph - 6, y));
         boolean blink = !parkingWarning || now / 350L % 2L == 0L;
         boolean plate = !FlightCoach.readOffPanel
            || mc.screen != null
            || !mc.options.getCameraType().isFirstPerson()
            || !DashRenderer.speedometer((Entity)s.vehicle());
         if (!plate) {
            if (messageText == null) {
               return;
            }

            if (bottom) {
               y = Math.max(4, sh - inset - 16 * pixelScale) + 20 * pixelScale;
            }
         }

         lastFrame = new DriverDashboard.Frame(
            x,
            y,
            pixelScale,
            speed,
            rpm,
            gear,
            s.running(),
            s.parking(),
            s.lowRange(),
            parkingWarning,
            blink,
            message,
            engineBroken,
            s.fuel(),
            s.fuelCapacity(),
            s.lights()
         );
         g.pose().pushPose();
         g.pose().translate(x / gui, y / gui, 0.0);
         g.pose().scale((float)(pixelScale / gui), (float)(pixelScale / gui), 1.0F);
         if (plate) {
            draw(g, lastFrame);
         }

         if (messageText != null) {
            int my = !plate ? (bottom ? -20 : 0) : (y >= 20 * pixelScale ? -20 : 78);
            DashboardStyle.plate(g, 0, my, 160, 16, 3, true);
            g.fill(7, my + 5, 9, my + 11, !engineBroken && !gearboxBroken && !message.equals("no_fuel") ? (parkingWarning ? -1007600 : -7368817) : -37024);
            DashboardStyle.inBox(g, messageText, 14, my, 132, 16, -1776412, 1, true);
            if (message.equals("engine_warming")) {
               g.fill(4, my + 14, 4 + (int)Math.round(152.0 * warmth(s)), my + 15, -1007600);
            }
         }

         g.pose().popPose();
      }
   }

   private static double warmth(DriverDashboard.Reading s) {
      return !s.running() ? 1.0 : (s.vehicle() instanceof HumveeEntity h ? h.engineWarmth() : (s.vehicle() instanceof Bmp2Entity b ? b.engineWarmth() : 1.0));
   }

   private static DriverDashboard.Reading wheeled(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      if (h.seat(mc.player) == 0 && h.telemetry != null) {
         VehicleNetwork.State s = h.telemetry;
         boolean gas = mc.screen == null && (mc.options.keyUp.isDown() || s.throttle() > 0.05F);
         boolean own = h.ownGearbox();
         HumveeRig rig = h.rig();
         HumveePowertrain engine = rig.engine();
         boolean reverse = own ? engine.reverse() : s.reverse();
         boolean low = own ? engine.lowRange() : s.lowRange();
         int gear = own ? Math.max(1, rig.output().gear()) : s.gear();
         return new DriverDashboard.Reading(
            h,
            h.variant().profile().powertrain().limitRpm(),
            own ? rig.speed() : s.speed(),
            own ? (float)rig.output().rpm() : s.rpm(),
            reverse ? "R" : "D" + gear,
            s.running(),
            reverse,
            low,
            s.parking(),
            (s.broken() & HumveeDamage.Part.ENGINE.bit()) != 0,
            (s.broken() & HumveeDamage.Part.TRANSMISSION.bit()) != 0,
            gas,
            false,
            h.fuelLevel(),
            h.variant().fuel().capacity(),
            h.lightMode()
         );
      } else {
         return null;
      }
   }

   private static DriverDashboard.Reading tracked(Bmp2Entity b) {
      Minecraft mc = Minecraft.getInstance();
      if (b.seat(mc.player) != 0) {
         return null;
      } else {
         double speed = b.rig().speed();
         boolean back = mc.screen == null && mc.options.keyDown.isDown() && !mc.options.keyUp.isDown();
         boolean reverse = speed < -0.3 || Math.abs(speed) <= 0.3 && back;
         boolean gas = mc.screen == null && (mc.options.keyUp.isDown() || mc.options.keyDown.isDown());
         boolean engineBroken = (b.damageMask() & TrackedBallistics.bit(TrackedBallistics.Module.ENGINE)) != 0;
         boolean hatch = b.crew().open(b.spec().seat(0).hatch());
         return new DriverDashboard.Reading(
            b,
            b.maxRpm(),
            speed,
            b.rpm(speed),
            reverse ? "R" : "D",
            b.running(),
            reverse,
            hatch,
            b.parking(),
            engineBroken,
            false,
            gas,
            true,
            b.fuelLevel(),
            b.spec().drive().fuel().capacity(),
            null
         );
      }
   }

   private static void draw(GuiGraphics g, DriverDashboard.Frame f) {
      DashboardStyle.plate(g, 0, 0, 160, 74, 4, true);
      DashboardStyle.inBox(g, speedText, 8, 4, 54, 22, -1776412, 2, true);
      DashboardStyle.inBox(g, UNIT, 8, 27, 54, 10, -7368817, 1, true);
      DashboardStyle.plate(g, 68, 7, 28, 28, 3, -14013910, -13619152, -12698050, -14277082, false);
      DashboardStyle.inBox(g, gearText, 68, 7, 28, 28, -1776412, 2, true);
      DashboardStyle.inBox(g, rpmText, 107, 5, 43, 14, -1776412, 1, true);
      DashboardStyle.inBox(g, RPM, 107, 21, 43, 12, -7368817, 1, true);
      int filled = (int)Math.ceil(Math.min(1.0, f.rpm() / rpmLimit) * 12.0);

      for (int i = 0; i < 12; i++) {
         int c = i < filled ? (i >= 10 ? -1007600 : -5197648) : -13619152;
         g.fill(111 + i * 3, 35, 113 + i * 3, 38, c);
      }

      int engine = f.engineBroken() ? -37024 : (f.running() ? -8529089 : -7368817);
      int parking = f.parking() ? (f.parkingWarning() ? (f.blink() ? -1007600 : -9551360) : -1007600) : -11513776;

      for (int i = 0; i < 3; i++) {
         int x = 10 + i * 22;
         int y = 40;
         if (i == 0) {
            icon(g, ENGINE_ICON, x, y, engine);
         } else if (i == 1) {
            DashboardStyle.pixels(g, x, y, 14, 12, 3, parking);
            DashboardStyle.pixels(g, x + 1, y + 1, 12, 10, 2, -233104613);
            DashboardStyle.inBox(g, P, x + 1, y + 1, 12, 10, parking, 1, true);
         } else {
            int lit = tracked ? -1007600 : -13870187;
            DashboardStyle.pixels(g, x, y, 14, 12, 2, f.lowRange() ? lit : -13619152);
            DashboardStyle.inBox(g, tracked ? HATCH : LOW, x, y, 14, 12, f.lowRange() ? (tracked ? -14803426 : -1776412) : -10329502, 1, true);
         }
      }

      if (f.lights() != null) {
         HeadlightDashboard.draw(g, f.lights());
      }

      g.fill(8, 55, 152, 56, DashboardStyle.a(-15461356));
      g.fill(8, 56, 152, 57, DashboardStyle.a(-14013910));
      fuel(g, f);
   }

   private static void fuel(GuiGraphics g, DriverDashboard.Frame f) {
      double share = f.fuelCapacity() > 0.0 ? Math.max(0.0, Math.min(1.0, f.fuel() / f.fuelCapacity())) : 0.0;
      boolean dry = f.fuel() < 1.0E-4;
      int color = dry ? -37024 : (share < 0.15 ? -1007600 : -5197648);
      icon(g, FUEL_ICON, 10, 58, dry ? -37024 : (share < 0.15 ? -1007600 : -7368817));
      DashboardStyle.inBox(g, fuelText, 24, 58, 42, 12, dry ? -37024 : -1776412, 1, false);
      int filled = (int)Math.ceil(share * 16.0 - 1.0E-9);

      for (int i = 0; i < 16; i++) {
         g.fill(69 + i * 5, 62, 73 + i * 5, 66, i < filled ? color : -13619152);
      }
   }

   private static void icon(GuiGraphics g, String[] mask, int x, int y, int color) {
      for (int row = 0; row < mask.length; row++) {
         for (int col = 0; col < mask[row].length(); col++) {
            if (mask[row].charAt(col) == '#') {
               g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
         }
      }
   }

   private static String waterWarning(Object vehicle) {
      if (!(vehicle instanceof HumveeEntity h && !h.hydrolocked())) {
         return "";
      } else if (h.engineWater() > 0.03) {
         return "engine_water";
      } else {
         return h.flooded() > 0.08 ? "flooding" : "";
      }
   }

   record Frame(
      int x,
      int y,
      int scale,
      int speed,
      int rpm,
      String gear,
      boolean running,
      boolean parking,
      boolean lowRange,
      boolean parkingWarning,
      boolean blink,
      String message,
      boolean engineBroken,
      float fuel,
      double fuelCapacity,
      LightMode lights
   ) {
   }

   private record Reading(
      Object vehicle,
      double rpmLimit,
      double speed,
      float rpm,
      String gear,
      boolean running,
      boolean reverse,
      boolean lowRange,
      boolean parking,
      boolean engineBroken,
      boolean gearboxBroken,
      boolean gas,
      boolean tracked,
      float fuel,
      double fuelCapacity,
      LightMode lights
   ) {
   }
}
