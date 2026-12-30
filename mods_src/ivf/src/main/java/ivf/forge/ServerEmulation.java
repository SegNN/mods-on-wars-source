package ivf.forge;

import com.mojang.logging.LogUtils;
import java.util.Random;
import java.util.concurrent.locks.LockSupport;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "ivf"
)
public final class ServerEmulation {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String SPEC = System.getProperty("ivf.emulateServer");
   public static final boolean ENABLED = SPEC != null && !SPEC.equalsIgnoreCase("false");
   private static final double PING;
   private static final double PEAK;
   private static final double DIP_TPS;
   private static final double HITCH;
   private static final long SEED;
   private static final double JITTER = 0.003;
   private static final Random NET;
   private static long netStart;
   private static double riseStart;
   private static double riseEnd;
   private static double fallStart;
   private static double fallEnd;
   private static double peakTrip;
   private static final Random TICKS;
   private static long tickStart;
   private static long dipStart;
   private static long dipEnd;
   private static long nextHitch;
   private static double dipTps;
   private static boolean inDip;

   private ServerEmulation() {
   }

   public static synchronized double oneWay() {
      long now = System.nanoTime();
      if (netStart == 0L) {
         netStart = now;
      }

      double t = (now - netStart) / 1.0E9;
      if (Double.isNaN(riseStart) || t > fallEnd) {
         planPing(Double.isNaN(riseStart) ? t : fallEnd);
      }

      double weight = 0.0;
      if (t >= riseStart && t < riseEnd) {
         weight = smooth((t - riseStart) / (riseEnd - riseStart));
      } else if (t >= riseEnd && t < fallStart) {
         weight = 1.0;
      } else if (t >= fallStart && t < fallEnd) {
         weight = 1.0 - smooth((t - fallStart) / (fallEnd - fallStart));
      }

      double trip = PING + (peakTrip - PING) * weight;
      return trip / 2.0 + Math.abs(NET.nextGaussian()) * 0.003 + (NET.nextDouble() < 0.01 ? 0.02 + 0.04 * NET.nextDouble() : 0.0);
   }

   private static void planPing(double after) {
      riseStart = after + 15.0 + NET.nextExponential() * 25.0;
      riseEnd = riseStart + 1.5 + 2.5 * NET.nextDouble();
      fallStart = riseEnd + 2.0 + 6.0 * NET.nextDouble();
      fallEnd = fallStart + 2.0 + 3.0 * NET.nextDouble();
      peakTrip = PING + (PEAK - PING) * (0.5 + 0.5 * NET.nextDouble());
      LOGGER.info(
         "IVF emulated server: next ping rise in {} s to {} ms ({} s up, {} s held, {} s down)",
         new Object[]{
            round(riseStart - after), Math.round(peakTrip * 1000.0), round(riseEnd - riseStart), round(fallStart - riseEnd), round(fallEnd - fallStart)
         }
      );
   }

   private static double smooth(double x) {
      return x * x * (3.0 - 2.0 * x);
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED) {
         long now = System.nanoTime();
         if (event.phase == Phase.START) {
            if (dipStart == 0L) {
               planDip(now);
               nextHitch = now + seconds(20.0 + TICKS.nextExponential() * 45.0);
            }

            tickStart = now;
         } else if (tickStart != 0L) {
            if (now >= dipEnd) {
               planDip(now);
            }

            boolean dipping = now >= dipStart;
            if (dipping != inDip) {
               inDip = dipping;
               if (dipping) {
                  LOGGER.info("IVF emulated server: TPS {} for {} s", round(dipTps), round((dipEnd - dipStart) / 1.0E9));
               } else {
                  LOGGER.info("IVF emulated server: TPS 20 again");
               }
            }

            long until = tickStart + (long)(1.0E9 / (dipping ? dipTps : 20.0));
            if (now >= nextHitch && HITCH > 0.0) {
               double hitch = HITCH * (0.35 + 0.65 * TICKS.nextDouble());
               LOGGER.info("IVF emulated server: {} ms hitch", Math.round(hitch * 1000.0));
               until = Math.max(until, now + seconds(hitch));
               nextHitch = now + seconds(20.0 + TICKS.nextExponential() * 45.0);
            }

            while ((now = System.nanoTime()) < until) {
               LockSupport.parkNanos(until - now);
            }
         }
      }
   }

   private static void planDip(long now) {
      dipStart = now + seconds(6.0 + TICKS.nextExponential() * 14.0);
      dipEnd = dipStart + seconds(3.0 + 9.0 * TICKS.nextDouble());
      dipTps = DIP_TPS + (19.5 - DIP_TPS) * TICKS.nextDouble() * TICKS.nextDouble();
   }

   private static long seconds(double s) {
      return (long)(s * 1.0E9);
   }

   private static double round(double v) {
      return Math.round(v * 10.0) / 10.0;
   }

   static {
      double[] values = new double[]{50.0, 300.0, 18.0, 400.0};
      if (ENABLED && !SPEC.isBlank() && !SPEC.equalsIgnoreCase("true")) {
         String[] parts = SPEC.split("[,:]");

         for (int i = 0; i < Math.min(parts.length, values.length); i++) {
            if (!parts[i].isBlank()) {
               values[i] = Double.parseDouble(parts[i].trim());
            }
         }
      }

      PING = values[0] / 1000.0;
      PEAK = Math.max(values[0], values[1]) / 1000.0;
      DIP_TPS = Math.max(1.0, Math.min(20.0, values[2]));
      HITCH = values[3] / 1000.0;
      if (ENABLED) {
         LOGGER.info(
            "IVF emulated server: ping {} ms, rising to {} ms now and then, TPS dips to {}, hitches up to {} ms",
            new Object[]{values[0], values[1], DIP_TPS, values[3]}
         );
      }

      SEED = Long.getLong("ivf.emulateServerSeed", 25L);
      NET = new Random(SEED);
      riseStart = Double.NaN;
      TICKS = new Random(SEED * 31L + 7L);
   }
}
