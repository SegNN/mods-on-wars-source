package ivf.forge.aircraft.client;

import ivf.aircraft.Su25Points;
import ivf.aircraft.Su25Sight;
import ivf.aircraft.Su25SightPicture;
import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Weapons;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;

public final class Su25WeaponsHud {
   private static final int GREEN = 8191868;
   private static final int AMBER = 16760896;
   private static final int RED = 16732240;
   private static final int GREY = 10526880;
   private static final double SMALL = 5.5;
   public static final CollimatorHud.Layer LAYER = (sink, aircraft, partial) -> {
      if (aircraft instanceof Su25Entity e) {
         Su25SightPicture p = picture(e, partial);
         Su25Hud.last = p;
         if (p == null) {
            Su25Collimator.STUB.draw(sink, aircraft, partial);
         } else {
            boolean flash = System.currentTimeMillis() % 500L < 333L;
            switch (p.mode()) {
               case GUN:
               case GUN_POD:
                  if (!p.hasGunPipper()) {
                     Su25Collimator.reticle(sink, 0.0, 0.0);
                  } else {
                     Su25Collimator.reticle(sink, p.gunAzimuth(), p.gunElevation());
                     if (!Double.isNaN(p.gunRange())) {
                        sink.text(p.gunAzimuth() + 44.0, p.gunElevation() - 3.0, 5.5, f("%.0f", p.gunRange()), CollimatorHud.Align.LEFT);
                     }
                  }
                  break;
               case BOMB:
                  double[] line = p.fallLine();

                  for (int i = 0; i + 3 < line.length; i += 2) {
                     sink.line(line[i], line[i + 1], line[i + 2], line[i + 3]);
                  }

                  if (p.hasImpact()) {
                     if (!p.fuzeArms()) {
                        sink.intensity(flash ? 1.0 : 0.3);
                     }

                     sink.circle(p.impactAzimuth(), p.impactElevation(), 6.0);
                     sink.dot(p.impactAzimuth(), p.impactElevation(), 1.1);
                     sink.intensity(1.0);
                  }

                  if (p.hasGunPipper()) {
                     sink.circle(p.gunAzimuth(), p.gunElevation(), 3.0);
                  }
                  break;
               case ROCKET:
                  if (p.hasImpact()) {
                     Su25Collimator.reticle(sink, p.impactAzimuth(), p.impactElevation());
                  } else {
                     Su25Collimator.reticle(sink, 0.0, 0.0);
                  }
                  break;
               case GUIDED_GROUND:
               case GUIDED_AIR:
                  Su25Collimator.reticle(sink, 0.0, 0.0);
                  if (!Double.isNaN(p.searchRadius())) {
                     sink.intensity(0.5);
                     sink.circle(0.0, 0.0, p.searchRadius());
                     sink.intensity(1.0);
                  }
            }

            if (p.hasLockMarker()) {
               double a = p.lockAzimuth();
               double l = p.lockElevation();
               sink.box(a - 7.0, l - 7.0, a + 7.0, l + 7.0);
               if (p.lock() == Su25SightPicture.Lock.AIR) {
                  sink.line(a, l + 4.0, a + 4.0, l);
                  sink.line(a + 4.0, l, a, l - 4.0);
                  sink.line(a, l - 4.0, a - 4.0, l);
                  sink.line(a - 4.0, l, a, l + 4.0);
               }

               if (!Double.isNaN(p.lockRange())) {
                  sink.text(a + 10.0, l + 3.0, 5.5, f("%.0f", p.lockRange()), CollimatorHud.Align.LEFT);
               }
            }

            String mode = null;
            if (!p.weapon().isEmpty()) {
               mode = Component.translatable("hud.ivf_su25.mode." + p.releaseMode().name().toLowerCase(Locale.ROOT)).getString();
               if (p.mode() == Su25SightPicture.Mode.BOMB) {
                  mode = mode + "  " + Component.translatable("hud.ivf_su25.fuze." + p.fuze().name().toLowerCase(Locale.ROOT)).getString();
               }
            }

            Su25Collimator.weapon(sink, p.weapon().isEmpty() ? Component.translatable("hud.ivf_su25.no_store").getString() : p.weapon(), p.count(), mode);
            sink.text(
               0.0,
               -146.0,
               5.5,
               Component.translatable("hud.ivf_su25.gun_rounds", new Object[]{p.gunRounds()}).getString()
                  + "   "
                  + Component.translatable("hud.ivf_su25.flares", new Object[]{p.flares()}).getString(),
               CollimatorHud.Align.CENTRE
            );
            if (p.mode() == Su25SightPicture.Mode.BOMB && p.hasImpact() && !p.fuzeArms() && flash) {
               sink.text(0.0, -100.0, 5.5, Component.translatable("hud.ivf_su25.low").getString(), CollimatorHud.Align.CENTRE);
            }
         }
      }
   };

   private Su25WeaponsHud() {
   }

   public static Su25SightPicture picture(Su25Entity e, float partial) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level == null) {
         return null;
      } else {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root == null) {
            return null;
         } else {
            AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
            StoreType type = status != null && !status.selected().isEmpty() && StoreCatalog.exists(status.selected())
               ? StoreCatalog.byId(status.selected())
               : null;
            ReleaseMode mode = status == null ? ReleaseMode.PAIR : ReleaseMode.byId(status.mode());
            int station = Su25Weapons.next(e.loadout(), type, mode);
            Vec3 storePoint = station < 0 ? null : root.worldPoint(e.loadout().slot(station).center(station));
            Vec3 lockPoint = null;
            Su25SightPicture.Lock lock = Su25SightPicture.Lock.NONE;
            if (status != null && status.lockKind() != 0) {
               lockPoint = status.lockPoint();
               Entity target = status.lockEntity() >= 0 ? level.getEntity(status.lockEntity()) : null;
               if (target instanceof AircraftEntity a) {
                  lockPoint = a.trackPoint();
               } else if (target != null) {
                  net.minecraft.world.phys.Vec3 c = target.getBoundingBox().getCenter();
                  lockPoint = new Vec3(c.x, c.y, c.z);
               }

               lock = status.lockKind() == 3 ? Su25SightPicture.Lock.AIR : Su25SightPicture.Lock.GROUND;
            }

            Terrain ground = (x, z) -> Surface.top(level, x, z);
            Su25Sight.Input in = new Su25Sight.Input(
               root.worldPoint(Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0))),
               root.rotation(),
               root.linearVelocity(),
               root.worldPoint(Su25Points.CANNON),
               ground,
               StoreAerodynamics.isa(63.0),
               type,
               storePoint,
               type == null ? 0.0 : type.roundMass(),
               status == null ? 0 : status.count(),
               mode,
               status == null ? BombFuze.Setting.INSTANT : BombFuze.Setting.byId(status.fuze()),
               status == null ? e.assembly().gun().rounds() : status.gunRounds(),
               status == null ? 0 : status.flares(),
               lockPoint,
               lock
            );
            return Su25Sight.picture(in);
         }
      }
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   static int text(GuiGraphics g, Font font, Su25SightPicture p, int x, int y, int line) {
      g.drawString(font, Component.translatable("hud.ivf_su25.gun_rounds", new Object[]{p.gunRounds()}), x, y, p.gunRounds() > 0 ? 8191868 : 16732240, true);
      y += line;
      if (p.weapon().isEmpty()) {
         g.drawString(font, Component.translatable("hud.ivf_su25.no_store"), x, y, 10526880, true);
         y += line;
      } else {
         MutableComponent mode = Component.translatable("hud.ivf_su25.mode." + p.releaseMode().name().toLowerCase(Locale.ROOT));
         g.drawString(font, Component.translatable("hud.ivf_su25.store", new Object[]{p.weapon(), p.count(), mode}), x, y, p.count() > 0 ? 8191868 : 16732240, true);
         y += line;
         if (p.mode() == Su25SightPicture.Mode.BOMB) {
            g.drawString(font, Component.translatable("hud.ivf_su25.fuze." + p.fuze().name().toLowerCase(Locale.ROOT)), x, y, 8191868, true);
            y += line;
         }
      }

      switch (p.lock()) {
         case SEARCH:
            g.drawString(font, Component.translatable("hud.ivf_su25.lock.search"), x, y, 16760896, true);
            y += line;
            break;
         case GROUND:
            g.drawString(font, Component.translatable("hud.ivf_su25.lock.ground", new Object[]{f("%.0f", p.lockRange())}), x, y, 8191868, true);
            y += line;
            break;
         case AIR:
            g.drawString(font, Component.translatable("hud.ivf_su25.lock.air", new Object[]{f("%.0f", p.lockRange())}), x, y, 16732240, true);
            y += line;
      }

      if (p.hasImpact()) {
         g.drawString(font, Component.translatable("hud.ivf_su25.impact", new Object[]{f("%.0f", p.impactRange()), f("%.1f", p.impactTime())}), x, y, 8191868, true);
         y += line;
      }

      if (p.mode() == Su25SightPicture.Mode.BOMB && !p.fuzeArms()) {
         g.drawString(font, Component.translatable("hud.ivf_su25.low"), x, y, 16732240, true);
         y += line;
      }

      g.drawString(font, Component.translatable("hud.ivf_su25.flares", new Object[]{p.flares()}), x, y, p.flares() > 0 ? 8191868 : 16760896, true);
      return y + line;
   }

   static void draw(GuiGraphics g, Su25Entity e, float partial, Su25SightPicture p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.options.getCameraType().isFirstPerson()) {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            Quaternionf cam = mc.gameRenderer.getMainCamera().rotation();
            Quat camera = new Quat(cam.x(), cam.y(), cam.z(), cam.w());
            double tan = Math.tan(Math.toRadians(((Integer)mc.options.fov().get()).intValue()) / 2.0);
            int w = g.guiWidth();
            int h = g.guiHeight();
            Su25WeaponsHud.Projector view = new Su25WeaponsHud.Projector(root.rotation(), camera, tan, w, h);
            int c = -8585348;
            int[] b = view.at(0.0, 0.0);
            if (b != null) {
               cross(g, b[0], b[1], 4, c);
            }

            if (p.hasGunPipper()) {
               int[] q = view.at(p.gunAzimuth(), p.gunElevation());
               if (q != null) {
                  ring(g, q[0], q[1], 7, c);
                  g.fill(q[0], q[1], q[0] + 1, q[1] + 1, c);
                  if (!Double.isNaN(p.gunRange())) {
                     g.drawString(mc.font, f("%.0f", p.gunRange()), q[0] + 10, q[1] - 4, 8191868, true);
                  }
               }
            }

            if (p.hasImpact()) {
               double[] line = p.fallLine();
               int[] last = null;

               for (int i = 0; i + 1 < line.length; i += 2) {
                  int[] q = view.at(line[i], line[i + 1]);
                  if (q != null && last != null) {
                     line(g, last[0], last[1], q[0], q[1], -1065549956);
                  }

                  if (q != null) {
                     last = q;
                  }
               }

               int[] qx = view.at(p.impactAzimuth(), p.impactElevation());
               if (qx != null) {
                  int col = 0xFF000000 | (p.fuzeArms() ? 8191868 : 16732240);
                  diamond(g, qx[0], qx[1], 6, col);
                  g.fill(qx[0], qx[1], qx[0] + 1, qx[1] + 1, col);
               }
            }

            if (!Double.isNaN(p.searchRadius()) && b != null) {
               int r = (int)Math.round(Math.tan(p.searchRadius() / 1000.0) / tan * h / 2.0);
               ring(g, b[0], b[1], Math.max(6, Math.min(h / 2, r)), -2130722752);
            }

            if (p.hasLockMarker()) {
               int[] qx = view.at(p.lockAzimuth(), p.lockElevation());
               if (qx != null) {
                  int col = 0xFF000000 | (p.lock() == Su25SightPicture.Lock.AIR ? 16732240 : 8191868);
                  box(g, qx[0], qx[1], 8, col);
                  if (p.lock() == Su25SightPicture.Lock.AIR) {
                     diamond(g, qx[0], qx[1], 5, col);
                  }
               }
            }
         }
      }
   }

   private static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
      int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
      if (n <= 800) {
         for (int i = 0; i <= n; i++) {
            int x = n == 0 ? x0 : x0 + (x1 - x0) * i / n;
            int y = n == 0 ? y0 : y0 + (y1 - y0) * i / n;
            g.fill(x, y, x + 1, y + 1, c);
         }
      }
   }

   private static void cross(GuiGraphics g, int x, int y, int r, int c) {
      g.fill(x - r, y, x + r + 1, y + 1, c);
      g.fill(x, y - r, x + 1, y + r + 1, c);
   }

   private static void box(GuiGraphics g, int x, int y, int r, int c) {
      g.fill(x - r, y - r, x + r + 1, y - r + 1, c);
      g.fill(x - r, y + r, x + r + 1, y + r + 1, c);
      g.fill(x - r, y - r, x - r + 1, y + r + 1, c);
      g.fill(x + r, y - r, x + r + 1, y + r + 1, c);
   }

   private static void diamond(GuiGraphics g, int x, int y, int r, int c) {
      line(g, x - r, y, x, y - r, c);
      line(g, x, y - r, x + r, y, c);
      line(g, x + r, y, x, y + r, c);
      line(g, x, y + r, x - r, y, c);
   }

   private static void ring(GuiGraphics g, int x, int y, int r, int c) {
      int n = Math.max(12, r * 4);
      int px = x + r;
      int py = y;

      for (int i = 1; i <= n; i++) {
         double a = (Math.PI * 2) * i / n;
         int qx = x + (int)Math.round(r * Math.cos(a));
         int qy = y + (int)Math.round(r * Math.sin(a));
         line(g, px, py, qx, qy, c);
         px = qx;
         py = qy;
      }
   }

   private record Projector(Quat attitude, Quat camera, double tan, int width, int height) {
      int[] at(double azimuth, double elevation) {
         double a = azimuth / 1000.0;
         double el = elevation / 1000.0;
         Vec3 local = new Vec3(-Math.sin(a) * Math.cos(el), Math.sin(el), Math.cos(a) * Math.cos(el));
         Vec3 c = this.camera.conjugate().rotate(this.attitude.rotate(local));
         if (c.z() <= 0.001) {
            return null;
         } else {
            double x = -c.x() / c.z() / this.tan;
            double y = c.y() / c.z() / this.tan;
            int sx = (int)Math.round(this.width / 2.0 + x * this.height / 2.0);
            int sy = (int)Math.round(this.height / 2.0 - y * this.height / 2.0);
            return sx >= -50 && sy >= -50 && sx <= this.width + 50 && sy <= this.height + 50 ? new int[]{sx, sy} : null;
         }
      }
   }
}
