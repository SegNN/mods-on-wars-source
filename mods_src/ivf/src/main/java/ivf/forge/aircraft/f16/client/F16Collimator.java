package ivf.forge.aircraft.f16.client;

import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class F16Collimator {
   private static final double TEXT = 18.0;
   private static final double SMALL = 14.0;
   private static final double LADDER = 14.0;
   private static final double K = 1.6;
   public static final double FIELD = 218.0;
   private static final double EDGE = 188.0;
   private static final double TAPE = 110.0;
   private static final double TAPES = -60.0;
   private static final double HALF = 66.0;
   private static final double HEADING = -238.0;
   private static final double WARNING = -170.0;
   private static final double KNOTS = 1.9438461717893492;
   private static final double FEET = 3.280839895013123;
   private static double maxG = 1.0;
   private static int maxGOf;
   public static final CollimatorHud.Layer FLIGHT = (sink, aircraft, partial) -> {
      if (aircraft instanceof F16Entity e) {
         F16Network.State s = e.shown();
         BodyState root = sink.carrier();
         sink.line(-9.600000000000001, 0.0, 9.600000000000001, 0.0);
         sink.line(0.0, -9.600000000000001, 0.0, 9.600000000000001);
         Vec3 forward = root.rotation().rotate(Vec3.Z);
         Vec3 v = root.linearVelocity();
         boolean moving = v.length() > 3.0;
         double[] fpm = moving ? sink.worldAngles(v.normalized()) : new double[]{0.0, 0.0};
         ladder(sink, forward, fpm[0]);
         if (moving) {
            fpm(sink, fpm[0], fpm[1]);
         }

         double heading = Math.toDegrees(Math.atan2(forward.x(), -forward.z()));
         heading = (heading % 360.0 + 360.0) % 360.0;
         sink.tape(0.0, -238.0, true, 90.0, heading, 6.4, 5.0, 10.0, 6.0, 14.0, x -> f("%02.0f", (Math.rint(x) % 360.0 + 360.0) % 360.0 / 10.0));
         sink.line(0.0, -242.0, -3.0, -248.0);
         sink.line(0.0, -242.0, 3.0, -248.0);
         double kt = s == null ? 0.0 : s.indicatedAirspeed() * 1.9438461717893492;
         double ft = (root.centerOfMass().y() - 63.0) * 3.280839895013123;
         sink.tape(-110.0, -60.0, false, 66.0, kt, 1.6, 10.0, 50.0, 6.0, 14.0, x -> x < 0.0 ? "" : f("%.0f", x));
         sink.box(-188.0, -72.0, -119.0, -48.0);
         sink.text(-122.0, -69.0, 18.0, f("%.0f", kt), CollimatorHud.Align.RIGHT);
         sink.tape(110.0, -60.0, false, 66.0, ft / 10.0, 1.6, 10.0, 50.0, -6.0, 14.0, x -> f("%.1f", x / 100.0));
         sink.box(119.0, -72.0, 188.0, -48.0);
         sink.text(122.0, -69.0, 18.0, f("%,.0f", Math.max(-9999.0, ft)), CollimatorHud.Align.LEFT);
         if (s != null) {
            double n = s.loadFactor();
            if (maxGOf != e.getId()) {
               maxGOf = e.getId();
               maxG = 1.0;
            }

            maxG = Math.max(maxG, n);
            if (n > 9.0 || n < -3.0) {
               sink.intensity(flash() ? 1.0 : 0.35);
            }

            sink.text(-188.0, 45.0, 18.0, f("%.1f", n), CollimatorHud.Align.LEFT);
            sink.intensity(1.0);
            sink.text(-188.0, -105.0, 18.0, f("%.2f", s.mach()), CollimatorHud.Align.LEFT);
            sink.text(-188.0, -125.0, 14.0, f("%.1f", maxG), CollimatorHud.Align.LEFT);
            sink.text(-188.0, -143.0, 14.0, tr("aoa", kt < 60.0 ? "--" : f("%.1f", s.angleOfAttack())), CollimatorHud.Align.LEFT);
            if (s.gearPhase() != 2 && moving && kt > 60.0) {
               double el = fpm[1] + (s.angleOfAttack() - 13.0F) * 17.45;
               double az = fpm[0] - 24.0;
               sink.line(az, el - 35.0, az, el + 35.0);
               sink.line(az, el - 35.0, az + 6.0, el - 35.0);
               sink.line(az, el + 35.0, az + 6.0, el + 35.0);
            }

            if (s.afterburner() > 0.05) {
               sink.text(119.0, -105.0, 14.0, tr("ab"), CollimatorHud.Align.LEFT);
            }

            if (s.speedbrake() > 1.0F) {
               sink.text(119.0, -125.0, 14.0, tr("speedbrake"), CollimatorHud.Align.LEFT);
            }

            if (s.gearPhase() == 1 || s.gearPhase() == 3) {
               sink.text(119.0, -145.0, 14.0, tr("gear"), CollimatorHud.Align.LEFT);
            }

            int flags = e.damageFlags();
            if (e.wreckStage().fire() || (flags & 4194304) != 0) {
               sink.intensity(flash() ? 1.0 : 0.0);
               sink.text(0.0, -170.0, 18.0, tr("fire"), CollimatorHud.Align.CENTRE);
               sink.intensity(1.0);
            } else if ((flags & 1) != 0) {
               sink.intensity(flash() ? 1.0 : 0.0);
               sink.text(0.0, -170.0, 18.0, tr("engine"), CollimatorHud.Align.CENTRE);
               sink.intensity(1.0);
            }

            if ((flags & 2097024) != 0) {
               sink.text(0.0, -192.0, 14.0, tr("flcs"), CollimatorHud.Align.CENTRE);
            }
         }
      }
   };
   public static final CollimatorHud.Layer NAV = (sink, aircraft, partial) -> sink.text(-188.0, -193.0, 18.0, tr("nav"), CollimatorHud.Align.LEFT);
   public static volatile CollimatorHud.Layer weapons = NAV;

   private F16Collimator() {
   }

   static void register() {
      CollimatorHud.register(
         "f16",
         e -> F16Client.inspect == null,
         List.of((sink, e, partial) -> FLIGHT.draw(sink, e, partial), (sink, e, partial) -> weapons.draw(sink, e, partial))
      );
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   private static Component tr(String key, Object... args) {
      return Component.translatable("hud.ivf_f16.glass." + key, args);
   }

   private static boolean flash() {
      return System.currentTimeMillis() % 500L < 333L;
   }

   private static void ladder(CollimatorHud.SymbolSink sink, Vec3 forward, double centreAz) {
      Vec3 level = new Vec3(forward.x(), 0.0, forward.z());
      if (!(level.length() < 0.05)) {
         Vec3 ahead = level.normalized();
         Vec3 side = ahead.cross(Vec3.Y);
         double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, forward.y()))));

         for (int deg = (int)Math.floor((pitch - 20.0) / 5.0) * 5; deg <= pitch + 20.0; deg += 5) {
            if (deg >= -90 && deg <= 90) {
               double t = Math.toRadians(deg);
               Vec3 centre = ahead.multiply(Math.cos(t)).add(Vec3.Y.multiply(Math.sin(t)));
               double[] mid = sink.worldAngles(centre);
               double shift = centreAz - mid[0];
               double width = deg == 0 ? 0.2 : 0.065;
               double gap = deg == 0 ? 0.03 : 0.026;

               for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                  double[] in = sink.worldAngles(centre.multiply(Math.cos(gap)).add(side.multiply(sideSign * Math.sin(gap))));
                  double[] out = sink.worldAngles(centre.multiply(Math.cos(width)).add(side.multiply(sideSign * Math.sin(width))));
                  in[0] += shift;
                  out[0] += shift;
                  if (deg < 0) {
                     double bend = Math.toRadians(-deg / 2.0);
                     double dz = out[0] - in[0];
                     double drop = Math.abs(dz) * Math.tan(bend);
                     sink.dashed(in[0], in[1], out[0], out[1] - drop, 5.0, 4.0);
                     out[1] -= drop;
                  } else {
                     sink.line(in[0], in[1], out[0], out[1]);
                  }

                  if (deg != 0) {
                     double tick = deg > 0 ? -6.0 : 6.0;
                     sink.line(in[0], in[1], in[0], in[1] + tick);
                     sink.text(
                        out[0] + sideSign * 4,
                        out[1] - 7.0,
                        14.0,
                        Integer.toString(Math.abs(deg)),
                        sideSign < 0 ? CollimatorHud.Align.RIGHT : CollimatorHud.Align.LEFT
                     );
                  }
               }
            }
         }
      }
   }

   private static void fpm(CollimatorHud.SymbolSink sink, double az, double el) {
      sink.circle(az, el, 6.0);
      sink.line(az - 6.0, el, az - 17.0, el);
      sink.line(az + 6.0, el, az + 17.0, el);
      sink.line(az, el + 6.0, az, el + 12.0);
   }

   static String describe(F16Entity e) {
      F16Network.State s = e.shown();
      return s == null
         ? "no state"
         : f("IAS %.0f kt", s.indicatedAirspeed() * 1.9438461717893492)
            + f(" M %.2f", s.mach())
            + f(" G %.1f", s.loadFactor())
            + f(" AoA %.1f", s.angleOfAttack());
   }
}
