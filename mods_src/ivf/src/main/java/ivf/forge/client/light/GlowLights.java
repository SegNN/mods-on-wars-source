package ivf.forge.client.light;

import ivf.forge.client.particle.OilFireEffects;
import ivf.forge.fire.OilFires;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class GlowLights {
   static final float[] FLAME = new float[]{1.0F, 0.5F, 0.15F};
   static final float[] HOT = new float[]{1.0F, 0.74F, 0.38F};
   private static final long BURN_HOLD_MS = 260L;
   private static final long BURN_FADE_MS = 260L;
   private static final long FLASH_MS = 800L;
   private static final int MAX_CELLS = 24;
   private static final double BURN_RADIUS = 9.0;
   private static final List<GlowLights.Cell> CELLS = new ArrayList<>();
   private static final int SMALL = 16;
   private static final double[] SMALL_X = new double[16];
   private static final double[] SMALL_Y = new double[16];
   private static final double[] SMALL_Z = new double[16];
   private static final long[] SMALL_MS = new long[16];
   private static int smallNext;

   private GlowLights() {
   }

   private static long key(double x, double y, double z) {
      return ((long)Math.floor(x / 3.0) & 1048575L) << 40 | ((long)Math.floor(y / 3.0) & 1048575L) << 20 | (long)Math.floor(z / 3.0) & 1048575L;
   }

   public static void blast(double x, double y, double z, double scale) {
      particle("/fireball3.png", x, y, z, scale);
   }

   public static void smallBlast(double x, double y, double z) {
      synchronized (CELLS) {
         int i = smallNext;
         smallNext = (smallNext + 1) % 16;
         SMALL_X[i] = x;
         SMALL_Y[i] = y;
         SMALL_Z[i] = z;
         SMALL_MS[i] = System.currentTimeMillis();
      }
   }

   private static boolean small(GlowLights.Cell c) {
      for (int i = 0; i < 16; i++) {
         if (Math.abs(SMALL_MS[i] - c.bornMs) < 1000L && Math.abs(SMALL_X[i] - c.x) + Math.abs(SMALL_Y[i] - c.y) + Math.abs(SMALL_Z[i] - c.z) < 4.0) {
            return true;
         }
      }

      return false;
   }

   public static void particle(String texture, double x, double y, double z, double scale) {
      boolean fire = texture.endsWith("/fire0.png");
      boolean blast = texture.endsWith("/fireball3.png");
      if (fire || blast) {
         long now = System.currentTimeMillis();
         synchronized (CELLS) {
            if (blast) {
               for (GlowLights.Cell c : CELLS) {
                  if (c.flash && now - c.bornMs < 800L && Math.abs(c.x - x) + Math.abs(c.y - y) + Math.abs(c.z - z) < 12.0) {
                     return;
                  }
               }
            }

            long k = blast ? 0L : key(x, y, z);

            for (GlowLights.Cell cx : CELLS) {
               if (!blast && !cx.flash && cx.key == k) {
                  cx.lastMs = now;
                  cx.power = Math.min(1.6, Math.max(cx.power, 0.8 * Math.max(0.6, scale)));
                  return;
               }
            }

            if (CELLS.size() < 24) {
               GlowLights.Cell cxx = new GlowLights.Cell();
               cxx.key = k;
               cxx.x = x;
               cxx.y = y;
               cxx.z = z;
               cxx.flash = blast;
               cxx.bornMs = now;
               cxx.lastMs = now;
               cxx.power = blast ? Math.min(2.2, 1.3 + 0.5 * Math.max(0.5, scale)) : 0.8 * Math.max(0.6, scale);
               CELLS.add(cxx);
            }
         }
      }
   }

   public static List<double[]> snapshot() {
      List<double[]> out = new ArrayList<>(8);
      double t = System.currentTimeMillis() / 1000.0;

      for (OilFires.Fire f : OilFireEffects.fires()) {
         int p = f.weak() ? 1 : Math.max(1, Math.min(4, f.power()));
         double flick = 1.0 + 0.12 * Math.sin(t * 13.0 + f.id()) + 0.08 * Math.sin(t * 29.0 + f.id() * 1.7) + 0.05 * Math.sin(t * 53.0 + f.id() * 0.6);
         double power = (f.weak() ? 0.5 : 0.8 + 0.25 * p) * flick;
         double radius = f.weak() ? 8.0 : 10.0 + 3.0 * p;
         out.add(light(f.x(), f.y() + 1.5 + 0.4 * p, f.z(), radius, FLAME, power, f.weak() ? 1.8 : 2.5 + 1.2 * p));
      }

      long now = System.currentTimeMillis();
      synchronized (CELLS) {
         for (int i = CELLS.size() - 1; i >= 0; i--) {
            GlowLights.Cell c = CELLS.get(i);
            if (c.flash) {
               long age = now - c.bornMs;
               if (age >= 800L) {
                  CELLS.remove(i);
               } else {
                  double k = Math.exp(-age / 230.0) * (age < 60L ? age / 60.0 : 1.0);
                  if (small(c)) {
                     out.add(light(c.x, c.y + 0.5, c.z, 4.0 + 3.0 * k, HOT, c.power * 0.45 * k, 1.0 + 1.5 * k));
                  } else {
                     out.add(light(c.x, c.y + 0.5, c.z, 14.0 + 10.0 * k, HOT, c.power * 1.7 * k, 3.0 + 5.0 * k));
                  }
               }
            } else {
               long idle = now - c.lastMs;
               if (idle >= 520L) {
                  CELLS.remove(i);
               } else {
                  double fade = idle <= 260L ? 1.0 : 1.0 - (idle - 260L) / 260.0;
                  double flick = 1.0 + 0.14 * Math.sin(t * 17.0 + (c.key & 1023L)) + 0.09 * Math.sin(t * 41.0 + (c.key & 1023L) * 0.3);
                  out.add(light(c.x, c.y + 0.8, c.z, 9.0, FLAME, 1.35 * c.power * share(c) * fade * flick, 2.6));
               }
            }
         }

         return out;
      }
   }

   private static double share(GlowLights.Cell c) {
      double crowd = 1.0;

      for (GlowLights.Cell o : CELLS) {
         if (o != c && !o.flash) {
            double dx = o.x - c.x;
            double dy = o.y - c.y;
            double dz = o.z - c.z;
            crowd += Math.max(0.0, 1.0 - Math.sqrt(dx * dx + dy * dy + dz * dz) / 9.0);
         }
      }

      return Math.min(1.0, 1.4 / crowd);
   }

   private static double[] light(double x, double y, double z, double radius, float[] color, double power, double halo) {
      return new double[]{x, y, z, radius, color[0] * power, color[1] * power, color[2] * power, halo};
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut event) {
      synchronized (CELLS) {
         CELLS.clear();
      }
   }

   private static final class Cell {
      long key;
      double x;
      double y;
      double z;
      double power;
      long lastMs;
      boolean flash;
      long bornMs;
   }
}
