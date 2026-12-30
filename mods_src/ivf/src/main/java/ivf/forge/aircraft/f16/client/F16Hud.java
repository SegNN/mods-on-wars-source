package ivf.forge.aircraft.f16.client;

import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class F16Hud {
   private static final int GREEN = 8191868;
   private static final int AMBER = 16760896;
   private static final int RED = 16732240;
   private static final int GREY = 10526880;
   private static final double FUEL_LOW = 360.0;
   private static final int STICK_BOX = 40;

   private F16Hud() {
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   static void render(GuiGraphics g, F16Entity e, float partial) {
      if (!F16Client.arcadeOn() || !F16ArcadeHud.render(g, e, partial)) {
         Minecraft mc = Minecraft.getInstance();
         Font font = mc.font;
         RenderAssembly.Frame frame = e.assembly().binding().renderFrame(partial);
         BodyState root = frame.snapshot().bodies().get(e.assembly().fuselage().id());
         F16Network.State s = e.shown();
         if (root != null) {
            if (!CollimatorHud.shown(e) && mc.options.getCameraType().isFirstPerson()) {
               Vec3 v = root.linearVelocity();
               int x = g.guiWidth() / 2 + 70;
               int y = g.guiHeight() / 2 - 50;
               int line = 11;
               double kt = s == null ? 0.0 : s.indicatedAirspeed() / 0.514444;
               double aoa = s == null ? 0.0 : s.angleOfAttack();
               double n = s == null ? 1.0 : s.loadFactor();
               g.drawString(font, Component.translatable("hud.ivf_f16.ias", new Object[]{f("%.0f", kt)}), x, y, 8191868, true);
               y += line;
               g.drawString(
                  font, Component.translatable("hud.ivf_f16.altitude", new Object[]{f("%.0f", (root.centerOfMass().y() - 63.0) / 0.3048)}), x, y, 8191868, true
               );
               y += line;
               g.drawString(font, Component.translatable("hud.ivf_f16.vario", new Object[]{f("%+.0f", v.y() * 4.0 / 0.3048 * 60.0)}), x, y, 8191868, true);
               y += line;
               g.drawString(font, Component.translatable("hud.ivf_f16.aoa", new Object[]{f("%.1f", aoa)}), x, y, aoa > 20.0 ? 16760896 : 8191868, true);
               y += line;
               g.drawString(font, Component.translatable("hud.ivf_f16.g", new Object[]{f("%.1f", n)}), x, y, !(n > 9.0) && !(n < -3.0) ? 8191868 : 16732240, true);
               y += line;
               if (s != null) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.mach", new Object[]{f("%.2f", s.mach())}), x, y, 8191868, true);
               }

               int lx = g.guiWidth() / 2 - 190;
               int ly = g.guiHeight() / 2 - 50;
               if (s != null && s.engineOn()) {
                  g.drawString(
                     font,
                     Component.translatable("hud.ivf_f16.engine", new Object[]{f("%.0f", s.rpm() * 100.0F), f("%.0f", s.throttle() * 100.0F)}),
                     lx,
                     ly,
                     8191868,
                     true
                  );
               } else {
                  g.drawString(font, Component.translatable("hud.ivf_f16.engine_off"), lx, ly, 16760896, true);
               }

               ly += line;
               if (s != null && (s.afterburnerLever() > 0.0F || s.afterburner() > 0.01)) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.afterburner", new Object[]{f("%.0f", s.afterburner() * 100.0F)}), lx, ly, 16760896, true);
                  ly += line;
               }

               if (s != null) {
                  MutableComponent gear = switch (s.gearPhase()) {
                     case 0 -> Component.translatable("hud.ivf_f16.gear_down");
                     case 2 -> Component.translatable("hud.ivf_f16.gear_up");
                     default -> Component.translatable("hud.ivf_f16.gear_moving", new Object[]{f("%.0f", s.gearProgress() * 100.0F)});
                  };
                  g.drawString(font, gear, lx, ly, s.gearPhase() == 0 ? 8191868 : (s.gearPhase() == 2 ? 10526880 : 16760896), true);
                  ly += line;
                  if (s.speedbrake() > 1.0F) {
                     g.drawString(font, Component.translatable("hud.ivf_f16.speedbrake", new Object[]{f("%.0f", s.speedbrake())}), lx, ly, 16760896, true);
                     ly += line;
                  }

                  if (F16Client.altFlaps) {
                     g.drawString(font, Component.translatable("hud.ivf_f16.alt_flaps"), lx, ly, 16760896, true);
                     ly += line;
                  }

                  if (s.nws()) {
                     g.drawString(font, Component.translatable("hud.ivf_f16.nws"), lx, ly, 8191868, true);
                     ly += line;
                  }

                  if (s.brakes() > 0.0F) {
                     g.drawString(font, Component.translatable("hud.ivf_f16.brakes"), lx, ly, 16760896, true);
                     ly += line;
                  }

                  g.drawString(
                     font,
                     Component.translatable("hud.ivf_f16.fuel", new Object[]{f("%.0f", s.fuel() / 0.45359)}),
                     lx,
                     ly,
                     s.fuel() < 360.0 ? 16760896 : 8191868,
                     true
                  );
                  ly += line;
               }

               int flags = e.damageFlags();
               if (e.wreckStage().fire() || (flags & 4194304) != 0) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.fire"), lx, ly, 16732240, true);
                  ly += line;
               } else if ((flags & 1) != 0) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.engine_out"), lx, ly, 16732240, true);
                  ly += line;
               }

               if ((flags & 16256) != 0) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.flcs"), lx, ly, 16760896, true);
                  ly += line;
               }

               if ((flags & 2080768) != 0) {
                  g.drawString(font, Component.translatable("hud.ivf_f16.structure"), lx, ly, 16732240, true);
                  ly += line;
               }

               if (F16Client.mouseStick) {
                  g.drawString(font, F16Client.mouseStickLabel(), lx, ly, 16760896, true);
                  ly += line;
               }

               stick(g, lx + 4, ly + 6);
            } else {
               if (F16Client.mouseStick) {
                  int lxx = g.guiWidth() / 2 - 190;
                  int lyx = g.guiHeight() / 2 + 30;
                  g.drawString(font, F16Client.mouseStickLabel(), lxx, lyx, 16760896, true);
                  stick(g, lxx + 4, lyx + 12);
               }
            }
         }
      }
   }

   private static void stick(GuiGraphics g, int x, int y) {
      int s = 40;
      int c = 1627389951;
      int half = s / 2;
      g.fill(x, y, x + s, y + 1, c);
      g.fill(x, y + s - 1, x + s, y + s, c);
      g.fill(x, y, x + 1, y + s, c);
      g.fill(x + s - 1, y, x + s, y + s, c);
      g.fill(x + half, y + 2, x + half + 1, y + s - 2, 822083583);
      g.fill(x + 2, y + half, x + s - 2, y + half + 1, 822083583);
      int px = x + half + Math.round(F16Client.stickRoll * (half - 3));
      int py = y + half + Math.round(F16Client.stickPitch * (half - 3));
      g.fill(px - 2, py - 2, px + 3, py + 3, -8585348);
      if (F16Client.mouseStick) {
         int vx = x + half + (int)Math.round(F16Client.virtualRoll() * (half - 3));
         int vy = y + half + (int)Math.round(F16Client.virtualPitch() * (half - 3));
         int a = -16320;
         g.fill(vx - 3, vy - 3, vx + 4, vy - 2, a);
         g.fill(vx - 3, vy + 3, vx + 4, vy + 4, a);
         g.fill(vx - 3, vy - 3, vx - 2, vy + 4, a);
         g.fill(vx + 3, vy - 3, vx + 4, vy + 4, a);
      }
   }
}
