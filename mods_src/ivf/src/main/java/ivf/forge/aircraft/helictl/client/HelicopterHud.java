package ivf.forge.aircraft.helictl.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ivf.aircraft.helictl.HelicopterCautions;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterLimits;
import ivf.aircraft.helictl.HelicopterSpec;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class HelicopterHud {
   static final int W = 480;
   static final int H = 270;
   static final int CX = 240;
   static final int CY = 128;
   private static final int GREEN = 8191868;
   private static final int AMBER = 16760896;
   private static final int RED = 16732240;
   private static final int GREY = 9474192;
   private static final int WHITE = 15263976;
   private static final int DIM = 1081933692;
   private static final float PPD = 3.0F;
   private static final float TAPE = 2.0F;
   static final double DRIFT_SPEED = 12.0;
   private static final double DRIFT_RING = 5.0;
   private static final double DRIFT_PX = 25.0;
   private static final String[] CARDINAL = new String[]{"N", "3", "6", "E", "12", "15", "S", "21", "24", "W", "30", "33"};

   private HelicopterHud() {
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   private static Component t(String key, Object... args) {
      return Component.translatable("hud.ivf_helicopter." + key, args);
   }

   private static void box(GuiGraphics g, int x, int y, int w, int h, int c) {
      g.fill(x, y, x + w, y + 1, c);
      g.fill(x, y + h - 1, x + w, y + h, c);
      g.fill(x, y, x + 1, y + h, c);
      g.fill(x + w - 1, y, x + w, y + h, c);
   }

   private static void dot(GuiGraphics g, double x, double y, int r, int c) {
      int ix = (int)Math.round(x);
      int iy = (int)Math.round(y);
      g.fill(ix - r, iy - r, ix + r + 1, iy + r + 1, c);
   }

   private static int opaque(int rgb) {
      return 0xFF000000 | rgb;
   }

   public static void render(GuiGraphics g, HelicopterInstruments i, HelicopterHud.Display d, HelicopterSpec spec, long ticks) {
      render(g, i, d, spec, ticks, false);
   }

   public static void render(GuiGraphics g, HelicopterInstruments i, HelicopterHud.Display d, HelicopterSpec spec, long ticks, boolean collimated) {
      Font font = Minecraft.getInstance().font;
      float k = Math.min(g.guiWidth() / 480.0F, g.guiHeight() / 270.0F);
      float ox = (g.guiWidth() - 480.0F * k) / 2.0F;
      float oy = (g.guiHeight() - 270.0F * k) / 2.0F;
      PoseStack pose = g.pose();
      pose.pushPose();
      pose.translate(ox, oy, 0.0F);
      pose.scale(k, k, 1.0F);

      try {
         HelicopterControls controls = d.controls() != null ? d.controls() : (i == null ? null : i.controls());
         if (i != null) {
            if (!collimated) {
               attitude(g, font, i, spec.units(), ox, oy, k);
               heading(g, font, i);
               airData(g, font, i, spec.units(), spec.limits());
            }

            engines(g, font, i, spec.limits(), spec.units());
            cautions(g, font, HelicopterCautions.evaluate(i, spec.limits()), i.engineCount(), ticks);
         } else {
            g.drawCenteredString(font, t("no_data"), 240, 124, 16760896);
         }

         if (!collimated) {
            controls(g, font, controls, d);
         }

         if (!collimated) {
            afcs(g, font, controls, i, Math.min(258, (int)Math.floor((g.guiHeight() - 40 - oy) / k) - 10));
         }
      } finally {
         pose.popPose();
      }
   }

   private static void attitude(GuiGraphics g, Font font, HelicopterInstruments i, HelicopterSpec.Units u, float ox, float oy, float k) {
      int hw = 72;
      int hh = 58;
      g.enableScissor(
         (int)Math.floor(ox + k * (240 - hw)), (int)Math.floor(oy + k * (128 - hh)), (int)Math.ceil(ox + k * (240 + hw)), (int)Math.ceil(oy + k * (128 + hh))
      );
      PoseStack pose = g.pose();
      pose.pushPose();
      pose.translate(240.0F, 128.0F, 0.0F);
      pose.mulPose(Axis.ZP.rotationDegrees(-i.roll()));
      float pitch = i.pitch();
      int hy = Math.round(pitch * 3.0F);
      g.fill(-150, hy, -12, hy + 1, opaque(8191868));
      g.fill(12, hy, 150, hy + 1, opaque(8191868));

      for (int a = -60; a <= 60; a += 5) {
         if (a != 0) {
            int y = Math.round((pitch - a) * 3.0F);
            if (Math.abs(y) <= hh + 30) {
               int len = a % 10 == 0 ? 22 : 10;
               int c = a % 10 == 0 ? opaque(8191868) : -1333985412;
               if (a > 0) {
                  g.fill(-12 - len, y, -12, y + 1, c);
                  g.fill(12, y, 12 + len, y + 1, c);
                  g.fill(-12, y, -11, y + 3, c);
                  g.fill(11, y, 12, y + 3, c);
               } else {
                  for (int s = 0; s < len; s += 4) {
                     g.fill(-12 - len + s, y, -12 - len + s + 2, y + 1, c);
                     g.fill(12 + s, y, 12 + s + 2, y + 1, c);
                  }
               }

               if (a % 10 == 0) {
                  String n = Integer.toString(Math.abs(a));
                  g.drawString(font, n, -14 - len - font.width(n), y - 4, 8191868, false);
                  g.drawString(font, n, 14 + len, y - 4, 8191868, false);
               }
            }
         }
      }

      pose.popPose();
      g.disableScissor();
      int r = hh + 4;

      for (int ax : new int[]{-60, -45, -30, -20, -10, 0, 10, 20, 30, 45, 60}) {
         double t = Math.toRadians(ax);
         dot(g, 240.0 + r * Math.sin(t), 128.0 - r * Math.cos(t), Math.abs(ax) % 30 == 0 ? 1 : 0, opaque(8191868));
      }

      double t = Math.toRadians(-i.roll());
      dot(g, 240.0 + (r - 4) * Math.sin(t), 128.0 - (r - 4) * Math.cos(t), 1, opaque(15263976));
      g.fill(224, 128, 234, 129, opaque(15263976));
      g.fill(246, 128, 256, 129, opaque(15263976));
      g.fill(234, 128, 235, 131, opaque(15263976));
      g.fill(245, 128, 246, 131, opaque(15263976));
      g.fill(240, 128, 241, 129, opaque(15263976));
      double gs = i.groundSpeed();
      if (gs >= 12.0) {
         double drift = Math.toDegrees(Math.atan2(i.groundRight(), i.groundForward()));
         double path = Math.toDegrees(Math.atan2(i.verticalSpeed(), gs));
         double x = 240.0 + Math.max(-22.0, Math.min(22.0, drift)) * 3.0;
         double y = 128.0 + Math.max(-17.0, Math.min(17.0, i.pitch() - path)) * 3.0;

         for (int ax = 0; ax < 360; ax += 30) {
            double w = Math.toRadians(ax);
            dot(g, x + 4.0 * Math.cos(w), y + 4.0 * Math.sin(w), 0, opaque(8191868));
         }

         int ix = (int)Math.round(x);
         int iy = (int)Math.round(y);
         g.fill(ix - 11, iy, ix - 4, iy + 1, opaque(8191868));
         g.fill(ix + 5, iy, ix + 12, iy + 1, opaque(8191868));
         g.fill(ix, iy - 8, ix + 1, iy - 4, opaque(8191868));
      } else {
         for (int ax = 0; ax < 360; ax += 15) {
            double w = Math.toRadians(ax);
            dot(g, 240.0 + 25.0 * Math.cos(w), 128.0 + 25.0 * Math.sin(w), 0, -1602420868);
         }

         double scale = 5.0;
         double lenx = Math.min(gs, 10.0) / Math.max(gs, 1.0E-9);
         double ex = i.groundRight() * scale * lenx;
         double ey = -i.groundForward() * scale * lenx;
         int n = (int)Math.ceil(Math.hypot(ex, ey) / 2.0);

         for (int s = 1; s <= n; s++) {
            dot(g, 240.0 + ex * s / n, 128.0 + ey * s / n, 0, opaque(16760896));
         }

         dot(g, 240.0 + ex, 128.0 + ey, 1, opaque(16760896));
         g.drawCenteredString(
            font,
            t("drift", f("%.1f", u.speed(i.groundSpeed())), t(u == HelicopterSpec.Units.METRIC ? "unit.speed.metric" : "unit.speed.imperial")),
            240,
            128 + hh - 26,
            16760896
         );
      }

      int by = 128 + hh + 8;
      int half = 22;
      box(g, 240 - half, by, 2 * half + 1, 7, -1862270977);
      g.fill(236, by - 1, 237, by + 8, opaque(15263976));
      g.fill(244, by - 1, 245, by + 8, opaque(15263976));
      int bx = 240 + Math.round(Math.max(-1.0F, Math.min(1.0F, i.slipBall() / 0.2F)) * (half - 4));
      g.fill(bx - 2, by + 1, bx + 3, by + 6, opaque(15263976));
   }

   private static void heading(GuiGraphics g, Font font, HelicopterInstruments i) {
      double h = (i.heading() % 360.0F + 360.0F) % 360.0F;
      int y = 10;
      int span = 40;
      g.fill(240 - span * 2 - 2, y, 240 + span * 2 + 3, y + 1, -1862270977);

      for (int d = (int)Math.floor((h - span) / 5.0) * 5; d <= h + span; d += 5) {
         int x = 240 + (int)Math.round((d - h) * 2.0);
         int deg = (d % 360 + 360) % 360;
         g.fill(x, y, x + 1, y + (deg % 10 == 0 ? 6 : 3), opaque(8191868));
         if (deg % 30 == 0) {
            String s = CARDINAL[deg / 30];
            g.drawString(font, s, x - font.width(s) / 2 + 1, y + 8, 8191868, false);
         }
      }

      String now = String.format(Locale.ROOT, "%03d", Math.round(h) % 360L);
      int w = font.width(now) + 4;
      g.fill(240 - w / 2, y - 10, 240 + w / 2 + 1, y - 1, -1073741824);
      box(g, 240 - w / 2, y - 10, w + 1, 10, opaque(8191868));
      g.drawString(font, now, 240 - font.width(now) / 2 + 1, y - 9, 15263976, false);
   }

   private static void airData(GuiGraphics g, Font font, HelicopterInstruments i, HelicopterSpec.Units u, HelicopterLimits l) {
      String unit = u == HelicopterSpec.Units.METRIC ? "metric" : "imperial";
      int lx = 116;
      int rx = 326;
      int y = 122;
      label(g, font, t("ias"), t("unit.speed." + unit), lx, y - 11);
      String ias = f("%.0f", Math.max(0.0, u.speed(i.indicatedAirspeed())));
      g.fill(lx, y, lx + 38, y + 12, -1610612736);
      box(g, lx, y, 38, 12, opaque(8191868));
      g.drawString(font, ias, lx + 35 - font.width(ias), y + 2, 15263976, false);
      boolean radar = !Float.isNaN(i.radarAltitude()) && i.radarAltitude() <= l.radarMax();
      String r = radar ? f("%.0f", Math.max(0.0, u.height(i.radarAltitude()))) : "----";
      label(g, font, t("radar"), t("unit.height." + unit), rx, y - 11);
      g.fill(rx, y, rx + 40, y + 12, -1610612736);
      box(g, rx, y, 40, 12, opaque(radar && u.height(i.radarAltitude()) < (u == HelicopterSpec.Units.METRIC ? 15 : 50) ? 16760896 : 8191868));
      g.drawString(font, r, rx + 37 - font.width(r), y + 2, 15263976, false);
      double vs = u.climb(i.verticalSpeed());
      g.drawString(
         font,
         t("vsi", f(u == HelicopterSpec.Units.METRIC ? "%+.1f" : "%+.0f", vs), t("unit.climb." + unit)),
         rx,
         y + 15,
         i.verticalSpeed() < -l.vrsDescent() ? 16760896 : 8191868,
         false
      );
      int bx = rx + 46;
      int top = 98;
      int bottom = 158;
      g.fill(bx, top, bx + 1, bottom, 1627389951);
      g.fill(bx - 2, 128, bx + 3, 129, opaque(15263976));
      int len = Math.round(Math.max(-1.0F, Math.min(1.0F, i.verticalSpeed() / 10.0F)) * 30.0F);
      g.fill(bx + 1, Math.min(128, 128 - len), bx + 4, Math.max(128, 128 - len) + 1, opaque(8191868));
      if (i.loadFactor() > 1.5 || i.loadFactor() < 0.5) {
         g.drawString(font, t("load", f("%.1f", i.loadFactor())), lx, y + 15, !(i.loadFactor() > 2.5) && !(i.loadFactor() < 0.3) ? 8191868 : 16760896, false);
      }
   }

   private static void label(GuiGraphics g, Font font, Component label, Component unit, int x, int y) {
      g.drawString(font, label, x, y, 9474192, false);
      g.drawString(font, unit, x + font.width(label) + 4, y, 9474192, false);
   }

   private static void bar(GuiGraphics g, Font font, int x, int top, int height, double value, double max, double amber, double red, boolean low, String label) {
      int w = 9;
      g.fill(x, top, x + w, top + height, 1610612736);
      box(g, x, top, w, height, -1862270977);
      double v = Math.max(0.0, Math.min(max, value));
      int fill = (int)Math.round(v / max * (height - 2));
      int c = low ? (value < amber ? 16732240 : (value > red ? 16732240 : 8191868)) : (value > red ? 16732240 : (value > amber ? 16760896 : 8191868));
      g.fill(x + 1, top + height - 1 - fill, x + w - 1, top + height - 1, opaque(c));

      for (double mark : new double[]{amber, red}) {
         int my = top + height - 1 - (int)Math.round(Math.min(max, mark) / max * (height - 2));
         g.fill(x - 2, my, x + w + 2, my + 1, opaque(!low && mark != red ? 16760896 : 16732240));
      }

      String n = f("%.0f", value);
      g.drawString(font, n, x + w / 2 - font.width(n) / 2 + 1, top - 9, 15263976, false);
      g.drawString(font, label, x + w / 2 - font.width(label) / 2 + 1, top + height + 2, 9474192, false);
   }

   private static void engines(GuiGraphics g, Font font, HelicopterInstruments i, HelicopterLimits l, HelicopterSpec.Units u) {
      int n = i.engineCount();
      int x = 8;
      int top = 198;
      int height = 46;

      for (int e = 0; e < n; e++) {
         bar(g, font, x, top, height, i.torque(e), 130.0, l.torqueContinuous(), l.torqueTransient(), false, t("torque", e + 1).getString());
         x += 22;
      }

      bar(g, font, x, top, height, i.rotorRpm(), 120.0, l.rotorLow(), l.rotorHigh(), true, t("nr").getString());
      x += 24;
      int line = 10;
      int y = top;
      StringBuilder tgt = new StringBuilder();
      int tgtColour = 8191868;

      for (int e = 0; e < n; e++) {
         tgt.append(f(" %4.0f", i.turbineTemp(e)));
         if (i.turbineTemp(e) > l.tgtTransient()) {
            tgtColour = 16732240;
         } else if (i.turbineTemp(e) > l.tgtContinuous() && tgtColour != 16732240) {
            tgtColour = 16760896;
         }
      }

      if (tgtColour != 8191868) {
         g.drawString(font, t("tgt").getString() + tgt, x, top, tgtColour, false);
         y = top + line;
      }

      for (int ex = 0; ex < n; ex++) {
         if (!i.running(ex) || i.fire(ex)) {
            Component state;
            int c;
            if (i.fire(ex)) {
               state = t("engine.fire", ex + 1);
               c = 16732240;
            } else if (i.starting(ex)) {
               state = t("engine.start", ex + 1);
               c = 16760896;
            } else {
               state = t("engine.off", ex + 1);
               c = 9474192;
            }

            g.drawString(font, state, x, y, c, false);
            y += line;
         }
      }

      double fuel = u == HelicopterSpec.Units.METRIC ? i.fuel() : i.fuel() / 0.45359237;
      if (i.fuel() < l.fuelLow()) {
         g.drawString(font, t(u == HelicopterSpec.Units.METRIC ? "fuel.metric" : "fuel.imperial", f("%.0f", fuel)), x, y, 16760896, false);
      }
   }

   private static void cautions(GuiGraphics g, Font font, int bits, int engines, long ticks) {
      int x = 380;
      int y = 30;
      int w = 96;
      int line = 11;
      if (HelicopterCautions.warning(bits) && ticks / 5L % 2L == 0L) {
         g.fill(x, y, x + w, y + 10, -3137504);
         g.drawCenteredString(font, t("caution.master"), x + w / 2, y + 1, 16777215);
      } else if (HelicopterCautions.warning(bits)) {
         box(g, x, y, w, 10, opaque(16732240));
      }

      y += line + 2;

      for (int e = 0; e < engines; e++) {
         if ((bits & 4096 << e) != 0) {
            y = light(g, font, t("caution.fire", e + 1), x, y, w, true);
         }
      }

      for (int ex = 0; ex < engines; ex++) {
         if ((bits & 256 << ex) != 0) {
            y = light(g, font, t("caution.engine_out", ex + 1), x, y, w, true);
         }
      }

      Object[][] list = new Object[][]{
         {1, "low_rotor", true},
         {2, "high_rotor", true},
         {4, "vrs", true},
         {8, "torque_limit", true},
         {16, "tgt_limit", true},
         {65536, "torque_high", false},
         {131072, "tgt_high", false},
         {262144, "fuel_low", false},
         {524288, "scas_off", false},
         {1048576, "rotor_brake", false}
      };

      for (Object[] c : list) {
         if ((bits & (Integer)c[0]) != 0) {
            y = light(g, font, t("caution." + c[1]), x, y, w, (Boolean)c[2]);
         }
      }
   }

   private static int light(GuiGraphics g, Font font, Component text, int x, int y, int w, boolean warning) {
      g.fill(x, y, x + w, y + 10, warning ? -5236712 : -7315440);
      g.drawCenteredString(font, text, x + w / 2, y + 1, warning ? 16777215 : 1052688);
      return y + 11;
   }

   private static void controls(GuiGraphics g, Font font, HelicopterControls c, HelicopterHud.Display d) {
      int s = 40;
      int x = 480 - s - 8;
      int y = 270 - s - 22;
      int half = s / 2;
      g.fill(x, y, x + s, y + s, 1342177280);
      box(g, x, y, s, s, -2130706433);
      g.fill(x + half, y + 2, x + half + 1, y + s - 2, 822083583);
      g.fill(x + 2, y + half, x + s - 2, y + half + 1, 822083583);
      if (!d.mouseStick() || d.freeLook()) {
         Component mode = t(d.mouseStick() ? "look" : "keys");
         g.drawString(font, mode, x + s - font.width(mode), y - 10, 16760896, false);
      }

      if (c != null) {
         int tx = x + half + Math.round(c.trimRoll() * (half - 3));
         int ty = y + half + Math.round(c.trimPitch() * (half - 3));
         g.fill(tx - 3, ty, tx + 4, ty + 1, opaque(16760896));
         g.fill(tx, ty - 3, tx + 1, ty + 4, opaque(16760896));
         if (!Double.isNaN(d.virtualPitch()) && d.mouseStick()) {
            int vx = x + half + (int)Math.round(d.virtualRoll() * (half - 3));
            int vy = y + half + (int)Math.round(d.virtualPitch() * (half - 3));
            box(g, vx - 3, vy - 3, 7, 7, opaque(16760896));
         }

         int px = x + half + Math.round(c.cyclicRoll() * (half - 3));
         int py = y + half + Math.round(c.cyclicPitch() * (half - 3));
         g.fill(px - 2, py - 2, px + 3, py + 3, opaque(8191868));
         int cx = x - 14;
         g.fill(cx, y, cx + 7, y + s, 1342177280);
         box(g, cx, y, 7, s, -2130706433);
         int ch = Math.round(c.collective() * (s - 2));
         g.fill(cx + 1, y + s - 1 - ch, cx + 6, y + s - 1, opaque(8191868));
         String coll = f("%.0f", c.collective() * 100.0F);
         g.drawString(font, coll, cx - font.width(coll) - 2, y + s - 8, 15263976, false);
         int py2 = y + s + 4;
         g.fill(x, py2, x + s, py2 + 5, 1342177280);
         box(g, x, py2, s, 5, -2130706433);
         g.fill(x + half, py2 - 1, x + half + 1, py2 + 6, -2130706433);
         int pt = x + half + Math.round(c.trimPedals() * (half - 3));
         g.fill(pt, py2 - 2, pt + 1, py2 + 7, opaque(16760896));
         int pp = x + half + Math.round(c.pedals() * (half - 3));
         g.fill(pp - 2, py2 + 1, pp + 3, py2 + 4, opaque(8191868));
         if (c.trimRelease()) {
            g.drawString(font, t("trim_release"), x, py2 + 7, 16760896, false);
         }
      }
   }

   private static void afcs(GuiGraphics g, Font font, HelicopterControls c, HelicopterInstruments i, int y) {
      int[] bits = new int[]{1, 2, 4, 8};
      String[] names = new String[]{"scas", "attitude", "heading", "hover"};
      int armed = c == null ? 0 : c.aids();
      int engaged = i == null ? armed & 1 : i.afcsEngaged();
      int on = engaged | armed;
      if (on != 0) {
         int total = 0;
         int gap = 8;

         for (int n = 0; n < 4; n++) {
            if ((on & bits[n]) != 0) {
               total += font.width(t("afcs." + names[n])) + gap;
            }
         }

         int x = 240 - (total - gap) / 2;

         for (int nx = 0; nx < 4; nx++) {
            if ((on & bits[nx]) != 0) {
               Component word = t("afcs." + names[nx]);
               g.drawString(font, word, x, y, (engaged & bits[nx]) != 0 ? 8191868 : 16760896, false);
               x += font.width(word) + gap;
            }
         }
      }
   }

   public record Display(HelicopterControls controls, double virtualPitch, double virtualRoll, boolean mouseStick, boolean freeLook) {
   }
}
