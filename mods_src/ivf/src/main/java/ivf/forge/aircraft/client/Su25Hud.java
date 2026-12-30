package ivf.forge.aircraft.client;

import ivf.aircraft.Su25SightPicture;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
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

final class Su25Hud {
   private static final int GREEN = 8191868;
   private static final int AMBER = 16760896;
   private static final int RED = 16732240;
   private static final int GREY = 10526880;
   private static final double FUEL_LOW = 500.0;
   static volatile Su25SightPicture last;
   private static final int STICK_BOX = 40;

   private Su25Hud() {
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   static void render(GuiGraphics g, Su25Entity e, float partial) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      RenderAssembly.Frame frame = e.assembly().binding().renderFrame(partial);
      BodyState root = frame.snapshot().bodies().get(e.assembly().fuselage().id());
      Su25Network.State s = e.shown();
      if (root != null) {
         if (CollimatorHud.shown(e)) {
            if (Su25Client.mouseStick) {
               int lx = g.guiWidth() / 2 - 190;
               int ly = g.guiHeight() / 2 + 30;
               g.drawString(font, Su25Client.mouseStickLabel(), lx, ly, 16760896, true);
               stick(g, lx + 4, ly + 12);
            }
         } else if (Su25ArcadeHud.shown()) {
            Su25ArcadeHud.render(g, e, partial);
         } else if (!mc.options.getCameraType().isFirstPerson()) {
            last = Su25WeaponsHud.picture(e, partial);
            if (Su25Client.mouseStick) {
               stick(g, g.guiWidth() / 2 - 186, g.guiHeight() / 2 + 42);
            }
         } else {
            Vec3 v = root.linearVelocity();
            int x = g.guiWidth() / 2 + 70;
            int y = g.guiHeight() / 2 - 50;
            int line = 11;
            double ias = s == null ? 0.0 : s.indicatedAirspeed() * 3.6;
            double aoa = s == null ? 0.0 : s.angleOfAttack();
            g.drawString(font, Component.translatable("hud.ivf_su25.ias", new Object[]{f("%.0f", ias)}), x, y, 8191868, true);
            y += line;
            g.drawString(font, Component.translatable("hud.ivf_su25.altitude", new Object[]{f("%.0f", root.centerOfMass().y() - 63.0)}), x, y, 8191868, true);
            y += line;
            g.drawString(font, Component.translatable("hud.ivf_su25.vario", new Object[]{f("%+.1f", v.y() * 4.0)}), x, y, 8191868, true);
            y += line;
            g.drawString(font, Component.translatable("hud.ivf_su25.aoa", new Object[]{f("%.1f", aoa)}), x, y, Math.abs(aoa) > 14.0 ? 16760896 : 8191868, true);
            y += line;
            double n = s == null ? 1.0 : s.loadFactor();
            g.drawString(font, Component.translatable("hud.ivf_su25.g", new Object[]{f("%.1f", n)}), x, y, !(n > 6.5) && !(n < -2.0) ? 8191868 : 16732240, true);
            y += line;
            Su25SightPicture picture = Su25WeaponsHud.picture(e, partial);
            last = picture;
            if (picture != null) {
               Su25WeaponsHud.draw(g, e, partial, picture);
               y = Su25WeaponsHud.text(g, font, picture, x, y + 4, line);
            }

            int lx = g.guiWidth() / 2 - 190;
            int ly = g.guiHeight() / 2 - 50;
            if (s != null && s.enginesOn()) {
               g.drawString(
                  font,
                  Component.translatable(
                     "hud.ivf_su25.engines",
                     new Object[]{f("%.0f", s.spoolLeft() * 100.0F), f("%.0f", s.spoolRight() * 100.0F), f("%.0f", s.throttle() * 100.0F)}
                  ),
                  lx,
                  ly,
                  8191868,
                  true
               );
            } else {
               g.drawString(font, Component.translatable("hud.ivf_su25.engines_off"), lx, ly, 16760896, true);
            }

            ly += line;
            if (s != null) {
               MutableComponent gear = switch (s.gearPhase()) {
                  case 0 -> Component.translatable("hud.ivf_su25.gear_down");
                  case 2 -> Component.translatable("hud.ivf_su25.gear_up");
                  default -> Component.translatable("hud.ivf_su25.gear_moving", new Object[]{f("%.0f", s.gearProgress() * 100.0F)});
               };
               g.drawString(font, gear, lx, ly, s.gearPhase() == 0 ? 8191868 : (s.gearPhase() == 2 ? 10526880 : 16760896), true);
               ly += line;
               double flaps = s.surface("w4");
               g.drawString(font, Component.translatable("hud.ivf_su25.flaps", new Object[]{f("%.0f", flaps)}), lx, ly, flaps > 0.5 ? 16760896 : 8191868, true);
               ly += line;
               if (s.airbrake() > 1.0F) {
                  g.drawString(font, Component.translatable("hud.ivf_su25.airbrake"), lx, ly, 16760896, true);
                  ly += line;
               }
            }

            if (Su25Client.brakes > 0.0F) {
               g.drawString(font, Component.translatable("hud.ivf_su25.brakes"), lx, ly, 16760896, true);
               ly += line;
            }

            if (s != null) {
               double internal = s.internalFuel();
               double external = s.externalFuel();
               g.drawString(
                  font,
                  Component.translatable("hud.ivf_su25.fuel", new Object[]{f("%.0f", internal), f("%.0f", external)}),
                  lx,
                  ly,
                  internal + external < 500.0 ? 16760896 : 8191868,
                  true
               );
               ly += line;
               int hung = 0;

               for (int i = 0; i < 10; i++) {
                  if (!s.stations().get(i).store().isEmpty()) {
                     hung++;
                  }
               }

               g.drawString(font, Component.translatable("hud.ivf_su25.stores", new Object[]{hung}), lx, ly, hung > 0 ? 8191868 : 10526880, true);
               ly += line;
            }

            ly = warnings(g, font, e.damageFlags(), lx, ly, line);
            if (Su25Client.mouseStick) {
               g.drawString(font, Su25Client.mouseStickLabel(), lx, ly, 16760896, true);
               ly += line;
            }

            stick(g, lx + 4, ly + 6);
         }
      }
   }

   private static int warnings(GuiGraphics g, Font font, int f, int x, int y, int line) {
      if (f == 0) {
         return y;
      } else {
         String[] side = new String[]{"left", "right"};

         for (int i = 0; i < 2; i++) {
            if ((f & 1 << 22 + i) != 0) {
               g.drawString(font, Component.translatable("hud.ivf_su25.fire_" + side[i]), x, y, 16732240, true);
               y += line;
            } else if ((f & 1 << 0 + i) != 0) {
               g.drawString(font, Component.translatable("hud.ivf_su25.engine_out_" + side[i]), x, y, 16732240, true);
               y += line;
            }
         }

         if ((f & 224) != 0) {
            g.drawString(font, Component.translatable("hud.ivf_su25.gear_lost"), x, y, 16732240, true);
            y += line;
         } else if ((f & 28) != 0) {
            g.drawString(font, Component.translatable("hud.ivf_su25.gear_jammed"), x, y, 16760896, true);
            y += line;
         }

         if ((f & 32512) != 0) {
            g.drawString(font, Component.translatable("hud.ivf_su25.controls_jammed"), x, y, 16760896, true);
            y += line;
         }

         if ((f & 4161536) != 0) {
            g.drawString(font, Component.translatable("hud.ivf_su25.structure"), x, y, 16732240, true);
            y += line;
         }

         return y;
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
      int px = x + half + Math.round(Su25Client.stickRoll * (half - 3));
      int py = y + half + Math.round(Su25Client.stickPitch * (half - 3));
      g.fill(px - 2, py - 2, px + 3, py + 3, -8585348);
      if (Su25Client.mouseStick) {
         int vx = x + half + (int)Math.round(Su25Client.virtualRoll() * (half - 3));
         int vy = y + half + (int)Math.round(Su25Client.virtualPitch() * (half - 3));
         int a = -16320;
         g.fill(vx - 3, vy - 3, vx + 4, vy - 2, a);
         g.fill(vx - 3, vy + 3, vx + 4, vy + 4, a);
         g.fill(vx - 3, vy - 3, vx - 2, vy + 4, a);
         g.fill(vx + 3, vy - 3, vx + 4, vy + 4, a);
      }
   }
}
