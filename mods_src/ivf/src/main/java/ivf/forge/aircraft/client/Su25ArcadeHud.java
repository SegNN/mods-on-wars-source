package ivf.forge.aircraft.client;

import ivf.aircraft.Su25Points;
import ivf.aircraft.Su25SightPicture;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.client.DashboardStyle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

public final class Su25ArcadeHud {
   public static final int PLATE = 2014056462;
   public static final int RIM = 1356390608;
   public static final int TEXT = -1446172;
   public static final int DIM = -6642278;
   public static final int GREEN = -8529089;
   public static final int AMBER = -1007600;
   public static final int RED = -42424;
   public static final int ROW = 12;
   public static final int WIDTH = 126;

   private Su25ArcadeHud() {
   }

   static boolean shown() {
      return Su25Client.piloted() != null && MouseAim.on() && !Minecraft.getInstance().options.getCameraType().isFirstPerson();
   }

   public static Component t(String key, Object... args) {
      return DashboardStyle.translated("hud.ivf_su25.arcade." + key, args);
   }

   public static Component n(String pattern, double v) {
      return DashboardStyle.literal(String.format(Locale.ROOT, pattern, v));
   }

   static void vanilla(Pre event) {
      if (Su25Client.piloted() != null && MouseAim.on()) {
         ResourceLocation id = event.getOverlay().id();
         if (id.equals(VanillaGuiOverlay.HOTBAR.id()) || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id()) || id.equals(VanillaGuiOverlay.ITEM_NAME.id())) {
            event.setCanceled(true);
         }
      }
   }

   static void render(GuiGraphics g, Su25Entity e, float partial) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      Su25Network.State s = e.shown();
      ArcadeFlight law = Su25Client.flying();
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
      if (root != null && !e.wreckStage().destroyed()) {
         double speed = root.linearVelocity().length() * 4.0 * 3.6;
         double climb = root.linearVelocity().y();
         double up = law == null ? Double.NaN : law.height();
         boolean ground = law != null && law.state() == ArcadeFlight.State.WHEELS;
         double gui = mc.getWindow().getGuiScale();
         float k = (float)(Math.max(1.0, Math.floor(gui * 0.7)) / gui);
         g.pose().pushPose();
         g.pose().scale(k, k, 1.0F);
         int rows = 6;
         int x = Math.round(12.0F / k);
         int h = rows * 12 + 8;
         int y = Math.round((g.guiHeight() / 2.0F + 16.0F) / k) - h / 2;
         plate(g, x, y, 140, h);
         int bh = h - 8;
         int open = Math.round(Su25Client.throttle * bh);
         double spool = s != null && s.enginesOn() ? Math.max(0.0, (0.5 * (s.spoolLeft() + s.spoolRight()) - 0.33) / 0.67) : 0.0;
         g.fill(x + 4, y + 4, x + 9, y + 4 + bh, 1610612736);
         g.fill(x + 4, y + 4 + bh - (int)Math.round(spool * bh), x + 9, y + 4 + bh, Su25Client.throttle > 0.98 ? -1007600 : -8529089);
         g.fill(x + 3, y + 4 + bh - open - 1, x + 10, y + 4 + bh - open, -1446172);
         int tx = x + 15;
         int ty = y + 5;
         boolean running = s != null && s.enginesOn();
         ty = row(g, tx, ty, t("throttle"), running ? n("%.0f%%", Su25Client.throttle * 100.0F) : t("off"), running ? -1446172 : -1007600);
         ty = row(
            g,
            tx,
            ty,
            t("speed"),
            t("kmh", String.format(Locale.ROOT, "%.0f", speed)),
            speed > 1000.0 ? -42424 : (!ground && speed < 200.0 ? -1007600 : -1446172)
         );
         ty = row(
            g,
            tx,
            ty,
            t("height"),
            t("metres", String.format(Locale.ROOT, "%.0f", Double.isFinite(up) ? Math.max(0.0, up) : root.centerOfMass().y() - 63.0)),
            -1446172
         );
         ty = row(g, tx, ty, t("climb"), n("%+.0f", climb), climb < -25.0 ? -1007600 : -1446172);
         double load = s == null ? 1.0 : (law == null ? s.loadFactor() : e.assembly().aircraft().airframe().loadFactor());
         ty = row(g, tx, ty, t("load"), n("%.1f", load), load > 6.0 ? -1007600 : -1446172);
         int phase = s == null ? 0 : s.gearPhase();
         boolean brake = Su25Client.airbrake;
         row(
            g,
            tx,
            ty,
            brake ? t("airbrake") : t("gear"),
            brake ? t("out") : (phase == 0 ? t("down") : (phase == 2 ? t("up") : t("moving"))),
            !brake && phase != 1 && phase != 3 ? (phase == 0 ? -8529089 : -6642278) : -1007600
         );
         g.pose().popPose();
         Su25SightPicture p = Su25WeaponsHud.picture(e, partial);
         Su25Hud.last = p;
         if (p != null) {
            int hung = 0;
            if (s != null) {
               for (int i = 0; i < 10; i++) {
                  if (!s.stations().get(i).store().isEmpty()) {
                     hung++;
                  }
               }
            }

            Component[] cells = new Component[]{
               t("gun", p.gunRounds()),
               p.weapon().isEmpty()
                  ? (hung > 0 ? t("choose", hung, Su25Client.WEAPON_KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT)) : t("no_store"))
                  : t("store", p.weapon(), p.count()),
               t("flares", p.flares())
            };
            int[] colours = new int[]{
               p.gunRounds() > 0 ? -1446172 : -42424,
               p.weapon().isEmpty() ? (hung > 0 ? -1007600 : -6642278) : (p.count() > 0 ? -1446172 : -42424),
               p.flares() > 0 ? -1446172 : -1007600
            };
            int total = 0;

            for (Component c : cells) {
               total += font.width(c) + 18;
            }

            int cx = (g.guiWidth() - total) / 2;
            int cy = g.guiHeight() - 24;
            plate(g, cx, cy, total, 16);

            for (int ix = 0; ix < cells.length; ix++) {
               int w = font.width(cells[ix]) + 18;
               if (ix > 0) {
                  g.fill(cx, cy + 3, cx + 1, cy + 13, 1356390608);
               }

               g.drawString(font, cells[ix], cx + 9, cy + 4, colours[ix], false);
               cx += w;
            }

            marks(g, e, root, p, partial);
         }

         Component warn = null;
         int colour = -42424;
         double down = -climb;
         double seconds = down > 1.0 && Double.isFinite(up) ? up / down : 99.0;
         int damage = e.damageFlags();
         if (!ground && !Su25Client.gearDown && seconds < 3.0) {
            warn = t("ground");
         } else if ((damage & 12582912) != 0) {
            warn = t("fire");
         } else if ((damage & 4161536) != 0) {
            warn = t("torn");
         } else if ((damage & 3) != 0) {
            warn = t("engine");
         } else if (!ground && !Su25Client.gearDown && up < 30.0 && Su25Client.throttle < 0.35) {
            warn = t("no_gear");
            colour = -1007600;
         } else if (!ground && speed < 190.0 && (!Su25Client.gearDown || !(up < 20.0))) {
            warn = t("slow");
            colour = -1007600;
         }

         if (warn == null && ground && !running) {
            warn = t("hint");
            colour = -1446172;
         }

         if (warn != null && (colour != -42424 || System.currentTimeMillis() % 500L < 350L)) {
            int w = font.width(warn);
            int wx = (g.guiWidth() - w) / 2;
            int wy = g.guiHeight() / 2 + 52;
            plate(g, wx - 7, wy - 4, w + 14, 16);
            g.drawString(font, warn, wx, wy, colour, false);
         }
      }
   }

   public static int row(GuiGraphics g, int x, int y, Component name, Component value, int colour) {
      Font font = Minecraft.getInstance().font;
      g.drawString(font, name, x, y, -6642278, false);
      g.drawString(font, value, x + 126 - 5 - font.width(value), y, colour, false);
      return y + 12;
   }

   public static void plate(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, 2014056462);
      g.fill(x, y, x + 1, y + h, 1356390608);
   }

   private static void marks(GuiGraphics g, Su25Entity e, BodyState root, Su25SightPicture p, float partial) {
      Vec3 eye = root.worldPoint(Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0)));
      if (p.hasImpact()) {
         float[] at = screen(g, point(root, eye, p.impactAzimuth(), p.impactElevation(), Math.max(5.0, p.impactRange())));
         if (at != null) {
            int c = p.fuzeArms() ? -8529089 : -42424;
            MouseAim.smoothRing(g, at[0], at[1], 5.0F, c);
            int x = Math.round(at[0]);
            int y = Math.round(at[1]);
            g.fill(x, y, x + 1, y + 1, c);
            g.fill(x - 11, y, x - 7, y + 1, c);
            g.fill(x + 8, y, x + 12, y + 1, c);
         }
      }

      if (p.hasGunPipper() && !Double.isNaN(p.gunRange())) {
         float[] at = screen(g, point(root, eye, p.gunAzimuth(), p.gunElevation(), p.gunRange()));
         if (at != null) {
            int x = Math.round(at[0]);
            int y = Math.round(at[1]);
            g.fill(x - 1, y - 1, x + 2, y + 2, -1007600);
         }
      }

      if (p.hasLockMarker() && !Double.isNaN(p.lockRange())) {
         float[] at = screen(g, point(root, eye, p.lockAzimuth(), p.lockElevation(), p.lockRange()));
         if (at != null) {
            int x = Math.round(at[0]);
            int y = Math.round(at[1]);
            int r = 9;
            int c = p.lock() == Su25SightPicture.Lock.AIR ? -42424 : -8529089;

            for (int sx = -1; sx <= 1; sx += 2) {
               for (int sy = -1; sy <= 1; sy += 2) {
                  g.fill(Math.min(x + sx * r, x + sx * (r - 4)), y + sy * r, Math.max(x + sx * r, x + sx * (r - 4)) + 1, y + sy * r + 1, c);
                  g.fill(x + sx * r, Math.min(y + sy * r, y + sy * (r - 4)), x + sx * r + 1, Math.max(y + sy * r, y + sy * (r - 4)) + 1, c);
               }
            }
         }
      }
   }

   private static Vec3 point(BodyState root, Vec3 eye, double azimuth, double elevation, double range) {
      double a = azimuth / 1000.0;
      double l = elevation / 1000.0;
      return eye.add(root.rotation().rotate(new Vec3(-Math.sin(a) * Math.cos(l), Math.sin(l), Math.cos(a) * Math.cos(l))).multiply(range));
   }

   public static float[] screen(GuiGraphics g, Vec3 at) {
      Camera c = Minecraft.getInstance().gameRenderer.getMainCamera();
      net.minecraft.world.phys.Vec3 p = c.getPosition();
      Vec3 d = at.subtract(new Vec3(p.x, p.y, p.z));
      double l = d.length();
      return l < 1.0 ? null : MouseAim.project(c, d.multiply(1.0 / l), g.guiWidth(), g.guiHeight());
   }
}
