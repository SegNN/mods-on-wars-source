package ivf.forge.aircraft.mi8.client;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.aircraft.helictl.HelicopterCautions;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterLimits;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class Mi8Hud {
   private static final int FACE = -535818224;
   private static final int RIM = -10855846;
   private static final int WHITE = -1513240;
   private static final int TICK = -5197648;
   private static final int GREEN = -12799933;
   private static final int RED = -2084816;
   private static final int AMBER = -2056160;
   private static final int NEEDLE2 = -995232;
   private static final double SWEEP = Math.toRadians(270.0);
   private static final double START = Math.toRadians(-225.0);

   private Mi8Hud() {
   }

   private static Component t(String key, Object... args) {
      return Component.translatable("hud.ivf_mi8." + key, args);
   }

   private static Component h(String key, Object... args) {
      return Component.translatable("hud.ivf_helicopter." + key, args);
   }

   public static void render(GuiGraphics g, HelicopterInstruments i, HelicopterControls controls, HelicopterLimits limits, long ticks) {
      Font font = Minecraft.getInstance().font;
      int r = 17;
      int gap = 3;
      int x0 = 6;
      int d = 2 * r + gap;
      int gh = g.guiHeight();
      int y0 = Math.max(6, Math.min((int)(gh * 0.52), gh - 2 * d - 60));
      g.fill(x0 - 3, y0 - 3, x0 + 3 * d, y0 + 2 * d + 12, 1879048192);
      if (i == null) {
         g.drawString(font, h("no_data"), x0, y0, -2056160, false);
      } else {
         double kmh = i.indicatedAirspeed() * 3.6;
         dial(
            g,
            font,
            x0 + r,
            y0 + r,
            r,
            t("speed"),
            new double[]{kmh / 400.0},
            new int[]{-1513240},
            new String[]{"", "100", "200", "300", ""},
            null,
            String.format(Locale.ROOT, "%.0f", kmh)
         );
         double ra = i.radarAltitude();
         double raf = Double.isNaN(ra) ? 1.02 : (ra <= 100.0 ? 0.5 * Math.max(0.0, ra) / 100.0 : 0.5 + 0.5 * Math.log(ra / 100.0) / Math.log(15.0));
         dial(
            g,
            font,
            x0 + d + r,
            y0 + r,
            r,
            t("height"),
            new double[]{raf},
            new int[]{-1513240},
            new String[]{"", "50", "100", "400", ""},
            null,
            Double.isNaN(ra) ? "---" : String.format(Locale.ROOT, "%.0f", ra)
         );
         vario(g, font, x0 + 2 * d + r, y0 + r, r, i.verticalSpeed());
         int y1 = y0 + d;
         double nr = i.rotorRpm();
         dial(
            g,
            font,
            x0 + r,
            y1 + r,
            r,
            t("rotor"),
            new double[]{nr / 120.0},
            new int[]{-1513240},
            new String[]{"", "30", "60", "90", ""},
            new double[]{limits.rotorLow() / 120.0, limits.rotorHigh() / 120.0},
            String.format(Locale.ROOT, "%.0f", nr)
         );
         int n = i.engineCount();
         double[] ng = new double[n];
         int[] colours = new int[n];
         StringBuilder text = new StringBuilder();

         for (int e = 0; e < n; e++) {
            ng[e] = i.gasGenerator()[e] / 120.0F;
            colours[e] = e == 0 ? -1513240 : -995232;
            if (e > 0) {
               text.append('/');
            }

            text.append(String.format(Locale.ROOT, "%.0f", i.gasGenerator()[e]));
         }

         dial(g, font, x0 + d + r, y1 + r, r, t("engines"), ng, colours, new String[]{"", "30", "60", "90", ""}, null, text.toString());
         double pitch = controls == null ? Double.NaN : 1.0F + 13.0F * controls.collective();
         dial(
            g,
            font,
            x0 + 2 * d + r,
            y1 + r,
            r,
            t("pitch"),
            new double[]{Double.isNaN(pitch) ? 0.0 : pitch / 16.0},
            new int[]{-1513240},
            new String[]{"", "4", "8", "12", ""},
            null,
            Double.isNaN(pitch) ? "--" : String.format(Locale.ROOT, "%.1f", pitch)
         );
         int ly = y1 + d + 1;
         MutableComponent line = Component.empty()
            .append(t("fuel", String.format(Locale.ROOT, "%.0f", i.fuel())))
            .append("  ")
            .append(t("heading", String.format(Locale.ROOT, "%03.0f", i.heading())));
         int holds = i.afcsEngaged();
         if ((holds & 4) != 0) {
            line.append("  ").append(t("hold_heading"));
         }

         if ((holds & 8) != 0) {
            line.append("  ").append(t("hold_hover"));
         }

         if ((holds & 2) != 0) {
            line.append("  ").append(t("hold_attitude"));
         }

         small(g, font, line, x0, ly, -1513240);
         lamps(g, font, HelicopterCautions.evaluate(i, limits), n, x0, ly + 8, 3 * d, ticks);
      }
   }

   private static void dial(
      GuiGraphics g, Font font, int cx, int cy, int r, Component label, double[] values, int[] needles, String[] figures, double[] band, String readout
   ) {
      disc(g, cx, cy, r, -10855846);
      disc(g, cx, cy, r - 1, -535818224);
      if (band != null) {
         for (double f = band[0]; f <= band[1]; f += 0.004) {
            plot(g, cx, cy, r - 2.5, f, -12799933, 1);
         }

         for (double f = band[1]; f <= Math.min(1.0, band[1] + 0.02); f += 0.004) {
            plot(g, cx, cy, r - 2.5, f, -2084816, 1);
         }

         for (double f = Math.max(0.0, band[0] - 0.02); f <= band[0]; f += 0.004) {
            plot(g, cx, cy, r - 2.5, f, -2084816, 1);
         }
      }

      int major = figures.length - 1;

      for (int k = 0; k <= major * 5; k++) {
         double f = (double)k / (major * 5);
         boolean big = k % 5 == 0;

         for (double q = r - (big ? 4.0 : 2.5); q <= r - 1.5; q += 0.5) {
            plot(g, cx, cy, q, f, big ? -1513240 : -5197648, 0);
         }
      }

      for (int k = 0; k <= major; k++) {
         if (!figures[k].isEmpty()) {
            double a = START + SWEEP * k / major;
            tiny(g, font, figures[k], cx + (r - 8.5) * Math.cos(a), cy + (r - 8.5) * Math.sin(a) - 2.0, -5197648, true);
         }
      }

      tiny(g, font, label.getString(), cx, cy + 3, -5197648, true);
      tiny(g, font, readout, cx, cy + r - 6, -1513240, true);

      for (int kx = values.length - 1; kx >= 0; kx--) {
         needle(g, cx, cy, r - 3, START + SWEEP * Math.max(-0.02, Math.min(1.02, values[kx])), needles[kx]);
      }

      disc(g, cx, cy, 1, -1513240);
   }

   private static void vario(GuiGraphics g, Font font, int cx, int cy, int r, double vs) {
      disc(g, cx, cy, r, -10855846);
      disc(g, cx, cy, r - 1, -535818224);

      for (int v = -30; v <= 30; v += 5) {
         double a = varioAngle(v);
         boolean big = v % 10 == 0;

         for (double q = r - (big ? 4.0 : 2.5); q <= r - 1.5; q += 0.5) {
            put(g, cx + q * Math.cos(a), cy + q * Math.sin(a), big ? -1513240 : -5197648);
         }
      }

      tiny(g, font, "0", cx - (r - 7), cy - 2, -5197648, true);
      tiny(g, font, "10", cx, cy - (r - 5), -5197648, true);
      tiny(g, font, "30", cx + (r - 8), cy - 2, -5197648, true);
      tiny(g, font, t("climb").getString(), cx + 2, cy + 3, -5197648, true);
      tiny(g, font, String.format(Locale.ROOT, "%+.1f", vs), cx + 3, cy + r - 6, -1513240, true);
      needle(g, cx, cy, r - 3, varioAngle(Math.max(-31.0, Math.min(31.0, vs))), -1513240);
      disc(g, cx, cy, 1, -1513240);
   }

   private static double varioAngle(double vs) {
      double f = Math.signum(vs) * Math.sqrt(Math.min(30.0, Math.abs(vs)) / 30.0);
      return Math.PI + f * Math.toRadians(165.0);
   }

   private static void lamps(GuiGraphics g, Font font, int bits, int engines, int x, int y, int width, long ticks) {
      ArrayList<Object[]> lit = new ArrayList<>();

      for (int e = 0; e < engines; e++) {
         if ((bits & 4096 << e) != 0) {
            lit.add(new Object[]{h("caution.fire", e + 1), -2084816, true});
         }

         if ((bits & 256 << e) != 0) {
            lit.add(new Object[]{h("caution.engine_out", e + 1), -2084816, false});
         }
      }

      add(lit, bits, 1, "low_rotor", -2084816, true);
      add(lit, bits, 2, "high_rotor", -2084816, false);
      add(lit, bits, 4, "vrs", -2084816, true);
      add(lit, bits, 8, "torque_limit", -2084816, false);
      add(lit, bits, 16, "tgt_limit", -2084816, false);
      add(lit, bits, 65536, "torque_high", -2056160, false);
      add(lit, bits, 131072, "tgt_high", -2056160, false);
      add(lit, bits, 262144, "fuel_low", -2056160, false);
      add(lit, bits, 1048576, "rotor_brake", -2056160, false);
      int lx = x;
      int ly = y;

      for (Object[] l : lit) {
         String text = ((Component)l[0]).getString();
         int colour = (Integer)l[1];
         boolean flash = (Boolean)l[2];
         int w = (int)Math.ceil(font.width(text) * 0.6) + 6;
         if (lx + w > x + width) {
            lx = x;
            ly += 9;
         }

         boolean on = !flash || ticks / 5L % 2L == 0L;
         g.fill(lx, ly, lx + w, ly + 8, on ? colour & 16777215 | -1073741824 : 1613770800);
         tiny(g, font, text, lx + w / 2.0, ly + 1.5, on ? -15724528 : -8355712, true);
         lx += w + 2;
      }
   }

   private static void add(List<Object[]> lit, int bits, int bit, String key, int colour, boolean flash) {
      if ((bits & bit) != 0) {
         lit.add(new Object[]{h("caution." + key), colour, flash});
      }
   }

   private static void put(GuiGraphics g, double x, double y, int c) {
      int ix = (int)Math.floor(x);
      int iy = (int)Math.floor(y);
      g.fill(ix, iy, ix + 1, iy + 1, c);
   }

   private static void plot(GuiGraphics g, int cx, int cy, double r, double fraction, int c, int thick) {
      double a = START + SWEEP * fraction;
      put(g, cx + r * Math.cos(a), cy + r * Math.sin(a), c);
      if (thick > 0) {
         put(g, cx + (r - 0.7) * Math.cos(a), cy + (r - 0.7) * Math.sin(a), c);
      }
   }

   private static void disc(GuiGraphics g, int cx, int cy, int r, int c) {
      for (int dy = -r; dy <= r; dy++) {
         int w = (int)Math.floor(Math.sqrt(r * r - dy * dy + 0.25));
         g.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, c);
      }
   }

   private static void needle(GuiGraphics g, int cx, int cy, double length, double angle, int c) {
      double dx = Math.cos(angle);
      double dy = Math.sin(angle);

      for (double s = -2.0; s <= length; s += 0.4) {
         put(g, cx + 0.5 + s * dx, cy + 0.5 + s * dy, c);
      }
   }

   private static void small(GuiGraphics g, Font font, Component text, int x, int y, int c) {
      PoseStack p = g.pose();
      p.pushPose();
      p.translate(x, y, 0.0F);
      p.scale(0.7F, 0.7F, 1.0F);
      g.drawString(font, text, 0, 0, c, false);
      p.popPose();
   }

   private static void tiny(GuiGraphics g, Font font, String text, double x, double y, int c, boolean centre) {
      PoseStack p = g.pose();
      p.pushPose();
      p.translate(x, y, 0.0);
      p.scale(0.5F, 0.5F, 1.0F);
      g.drawString(font, text, centre ? -font.width(text) / 2 : 0, 0, c, false);
      p.popPose();
   }
}
