package ivf.forge.aircraft.client;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class Su25Collimator {
   private static final double TEXT = 8.0;
   private static final double SMALL = 5.5;
   private static final double LADDER = 5.5;
   public static final CollimatorHud.Layer FLIGHT = (sink, aircraft, partial) -> {
      if (aircraft instanceof Su25Entity e) {
         Su25Network.State s = e.shown();
         BodyState root = sink.carrier();
         sink.line(-9.0, 0.0, -3.0, 0.0);
         sink.line(3.0, 0.0, 9.0, 0.0);
         sink.line(0.0, -9.0, 0.0, -3.0);
         sink.line(0.0, 3.0, 0.0, 9.0);
         Vec3 forward = root.rotation().rotate(Vec3.Z);
         double heading = Math.toDegrees(Math.atan2(forward.x(), -forward.z()));
         heading = (heading % 360.0 + 360.0) % 360.0;
         sink.tape(0.0, 56.0, true, 62.0, heading, 5.0, 5.0, 10.0, 5.0, 5.5, vx -> f("%02.0f", (Math.rint(vx) % 360.0 + 360.0) % 360.0 / 10.0));
         sink.line(0.0, 49.0, -2.5, 45.0);
         sink.line(0.0, 49.0, 2.5, 45.0);
         double ias = s == null ? 0.0 : s.indicatedAirspeed() * 3.6;
         double alt = root.centerOfMass().y() - 63.0;
         double vario = root.linearVelocity().y() * 4.0;
         double aoa = s == null ? 0.0 : s.angleOfAttack();
         double n = s == null ? 1.0 : s.loadFactor();
         sink.text(-56.0, 2.0, 8.0, f("%.0f", ias), CollimatorHud.Align.RIGHT);
         sink.box(-86.0, -1.5, -52.0, 13.0);
         sink.text(-56.0, -10.5, 5.5, tr("ias"), CollimatorHud.Align.RIGHT);
         sink.text(60.0, 2.0, 8.0, f("%.0f", alt), CollimatorHud.Align.LEFT);
         sink.box(56.0, -1.5, 92.0, 13.0);
         sink.text(60.0, -10.5, 5.5, tr("altitude"), CollimatorHud.Align.LEFT);
         sink.text(60.0, -24.0, 8.0, tr("vario", String.format(Locale.ROOT, "%+d", Math.round(vario))), CollimatorHud.Align.LEFT);
         sink.text(-56.0, -24.0, 8.0, tr("aoa", ias < 60.0 ? "--" : f("%.1f", aoa)), CollimatorHud.Align.RIGHT);
         if (n > 6.5 || n < -2.0) {
            sink.intensity(flash() ? 1.0 : 0.35);
         }

         sink.text(-56.0, -37.0, 8.0, tr("g", f("%.1f", n)), CollimatorHud.Align.RIGHT);
         sink.intensity(1.0);
         ladder(sink, root, forward);
         Vec3 v = root.linearVelocity();
         if (v.length() > 3.0) {
            double[] a = sink.worldAngles(v.normalized());
            fpm(sink, a[0], a[1]);
         }

         if (s != null) {
            double gx = -70.0;
            double gy = -150.0;
            int phase = s.gearPhase();
            if (phase != 2) {
               for (double[] p : new double[][]{{0.0, 7.0}, {-6.0, 0.0}, {6.0, 0.0}}) {
                  if (phase == 0) {
                     sink.dot(gx + p[0], gy + p[1], 2.0);
                  } else {
                     sink.circle(gx + p[0], gy + p[1], 2.2);
                  }
               }
            }

            double flaps = s.surface("w4");
            if (flaps > 0.5) {
               sink.text(gx + 14.0, gy - 1.0, 8.0, tr("flaps", f("%.0f", flaps)), CollimatorHud.Align.LEFT);
            }

            if (s.airbrake() > 1.0F) {
               sink.text(gx - 10.0, gy - 16.0, 8.0, tr("airbrake"), CollimatorHud.Align.LEFT);
            }

            if (Su25Client.brakes > 0.0F) {
               sink.text(gx + 18.0, gy - 16.0, 8.0, tr("brakes"), CollimatorHud.Align.LEFT);
            }

            double ex = 50.0;
            double ey = -150.0;
            if (s.enginesOn()) {
               sink.text(ex, ey, 8.0, tr("engines", f("%.0f", s.spoolLeft() * 100.0F), f("%.0f", s.spoolRight() * 100.0F)), CollimatorHud.Align.LEFT);
            } else {
               sink.text(ex, ey, 8.0, tr("engines_off"), CollimatorHud.Align.LEFT);
            }

            double fuel = s.internalFuel() + s.externalFuel();
            if (fuel < 500.0) {
               sink.intensity(flash() ? 1.0 : 0.35);
            }

            sink.text(ex, ey - 14.0, 8.0, tr("fuel", f("%.0f", fuel)), CollimatorHud.Align.LEFT);
            sink.intensity(1.0);
            warnings(sink, e.damageFlags());
         }
      }
   };
   public static final CollimatorHud.Layer STUB = (sink, aircraft, partial) -> {
      reticle(sink, 0.0, 0.0);
      if (aircraft instanceof Su25Entity e) {
         Loadout loadout = e.loadout();
         StoreType next = null;
         int count = 0;

         for (int i = 0; i < 10; i++) {
            Loadout.Slot slot = loadout.slot(i);
            if (!slot.empty()) {
               if (next == null) {
                  next = slot.type();
               }

               if (slot.type() == next) {
                  count++;
               }
            }
         }

         weapon(sink, next == null ? tr("no_stores").getString() : next.name().split(" ")[0], count, null);
      }
   };
   public static volatile CollimatorHud.Layer sight = STUB;

   private Su25Collimator() {
   }

   static void register() {
      CollimatorHud.register(
         "su25",
         e -> Su25Client.inspect == null && !Su25Model.openCanopy,
         List.of((sink, e, partial) -> FLIGHT.draw(sink, e, partial), (sink, e, partial) -> sight.draw(sink, e, partial))
      );
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   private static Component tr(String key, Object... args) {
      return Component.translatable("hud.ivf_su25.glass." + key, args);
   }

   private static boolean flash() {
      return System.currentTimeMillis() % 500L < 333L;
   }

   private static void ladder(CollimatorHud.SymbolSink sink, BodyState root, Vec3 forward) {
      Vec3 level = new Vec3(forward.x(), 0.0, forward.z());
      if (!(level.length() < 0.05)) {
         Vec3 ahead = level.normalized();
         Vec3 side = ahead.cross(Vec3.Y);
         double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, forward.y()))));

         for (int deg = (int)Math.floor((pitch - 25.0) / 5.0) * 5; deg <= pitch + 25.0; deg += 5) {
            if (deg >= -90 && deg <= 90) {
               double t = Math.toRadians(deg);
               Vec3 centre = ahead.multiply(Math.cos(t)).add(Vec3.Y.multiply(Math.sin(t)));
               double width = deg == 0 ? 0.16 : 0.032;
               double gap = deg == 0 ? 0.014 : 0.011;

               for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                  double[] in = sink.worldAngles(centre.multiply(Math.cos(gap)).add(side.multiply(sideSign * Math.sin(gap))));
                  double[] out = sink.worldAngles(centre.multiply(Math.cos(width)).add(side.multiply(sideSign * Math.sin(width))));
                  if (deg < 0) {
                     sink.dashed(in[0], in[1], out[0], out[1], 4.0, 3.0);
                  } else {
                     sink.line(in[0], in[1], out[0], out[1]);
                  }

                  if (deg != 0) {
                     double[] tip = sink.worldAngles(
                        centre.multiply(Math.cos(width)).add(side.multiply(sideSign * Math.sin(width))).add(Vec3.Y.multiply(deg > 0 ? -0.006 : 0.006))
                     );
                     sink.line(out[0], out[1], tip[0], tip[1]);
                     double[] label = sink.worldAngles(centre.multiply(Math.cos(width + 0.006)).add(side.multiply(sideSign * Math.sin(width + 0.006))));
                     sink.text(
                        label[0], label[1] - 2.75, 5.5, Integer.toString(Math.abs(deg)), sideSign < 0 ? CollimatorHud.Align.RIGHT : CollimatorHud.Align.LEFT
                     );
                  }
               }
            }
         }
      }
   }

   private static void fpm(CollimatorHud.SymbolSink sink, double az, double el) {
      sink.circle(az, el, 4.0);
      sink.line(az - 4.0, el, az - 11.0, el);
      sink.line(az + 4.0, el, az + 11.0, el);
      sink.line(az, el + 4.0, az, el + 8.0);
   }

   private static void warnings(CollimatorHud.SymbolSink sink, int flags) {
      if (flags != 0) {
         ArrayList<Component> lines = new ArrayList<>();
         String[] side = new String[]{"left", "right"};

         for (int i = 0; i < 2; i++) {
            if ((flags & 1 << 22 + i) != 0) {
               lines.add(tr("fire_" + side[i]));
            } else if ((flags & 1 << 0 + i) != 0) {
               lines.add(tr("engine_out_" + side[i]));
            }
         }

         if ((flags & 224) != 0) {
            lines.add(tr("gear_lost"));
         } else if ((flags & 28) != 0) {
            lines.add(tr("gear_jammed"));
         }

         if ((flags & 32512) != 0) {
            lines.add(tr("controls_jammed"));
         }

         if ((flags & 4161536) != 0) {
            lines.add(tr("structure"));
         }

         sink.intensity(flash() ? 1.0 : 0.0);
         double y = -62.0;

         for (Component l : lines) {
            sink.text(0.0, y, 8.0, l, CollimatorHud.Align.CENTRE);
            y -= 12.0;
         }

         sink.intensity(1.0);
      }
   }

   public static void reticle(CollimatorHud.SymbolSink sink, double az, double el) {
      double r = 35.0;
      sink.circle(az, el, r);

      for (int k = 0; k < 12; k++) {
         double a = Math.toRadians(k * 30);
         double len = k % 3 == 0 ? 6.0 : 3.5;
         sink.line(az + r * Math.sin(a), el + r * Math.cos(a), az + (r + len) * Math.sin(a), el + (r + len) * Math.cos(a));
      }

      for (int m = -20; m <= 20; m += 10) {
         if (m != 0) {
            sink.line(az + m, el - 1.5, az + m, el + 1.5);
            sink.line(az - 1.5, el + m, az + 1.5, el + m);
         }
      }

      sink.dot(az, el, 1.1);
   }

   public static void weapon(CollimatorHud.SymbolSink sink, String name, int count, String mode) {
      sink.text(0.0, -120.0, 8.0, count > 0 ? tr("weapon", name, count).getString() : name, CollimatorHud.Align.CENTRE);
      if (mode != null) {
         sink.text(0.0, -133.0, 5.5, mode, CollimatorHud.Align.CENTRE);
      }
   }
}
