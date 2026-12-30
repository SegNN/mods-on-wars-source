package ivf.forge.client.particle;

import ivf.forge.fire.OilFires;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class OilFireEffects {
   static final double FAR = 700.0;
   static final double FLAMES = 220.0;
   static final double BILLOW = 160.0;
   private static volatile List<OilFires.Fire> fires = List.of();
   private static long ticks;

   private OilFireEffects() {
   }

   public static void install() {
      OilFires.clientList = list -> fires = List.copyOf(list);
   }

   public static List<OilFires.Fire> fires() {
      return fires;
   }

   static int every(int power, boolean weak) {
      if (weak) {
         return 4;
      } else {
         return switch (power) {
            case 3, 4 -> 2;
            default -> 3;
         };
      }
   }

   static int thinning(double distance, boolean thin) {
      return distance < 80.0 ? 1 : (!(distance < 200.0) && !thin ? 3 : 2);
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut event) {
      fires = List.of();
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused()) {
            List<OilFires.Fire> now = fires;
            if (!now.isEmpty()) {
               ticks++;
               Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
               RandomSource random = mc.level.random;

               for (OilFires.Fire f : now) {
                  double dx = f.x() - camera.x;
                  double dy = f.y() - camera.y;
                  double dz = f.z() - camera.z;
                  double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  if (!(distance > 700.0)) {
                     int p = f.weak() ? 1 : f.power();
                     int n = thinning(distance, f.weak() || p <= 2);
                     int phase = (int)(ticks + f.id() * 7L);
                     if (distance < 220.0 && (!f.weak() || phase % 2 == 0)) {
                        int tongues = f.weak() ? 1 : p;
                        double scale = f.weak() ? 0.7 : 0.9 + 0.35 * p;
                        double ring = tongues == 1 ? 0.0 : 0.6 + 0.4 * p;

                        for (int i = 0; i < tongues; i++) {
                           double a = (Math.PI * 2) * i / tongues + f.id();
                           VehicleParticleClient.wreck(
                              new ivf.physics.math.Vec3(f.x() + Math.cos(a) * ring, f.y() + 0.2, f.z() + Math.sin(a) * ring),
                              ivf.physics.math.Vec3.ZERO,
                              scale,
                              VehicleParticleClient.WreckFire.FIRE
                           );
                        }
                     }

                     if (phase % (every(p, f.weak()) * n) == 0) {
                        double spread = f.weak() ? 0.5 : 0.4 * p;
                        WreckSmokeDefinitions.Puff puff = f.weak()
                           ? WreckSmokeDefinitions.Puff.OIL_WEAK
                           : WreckSmokeDefinitions.Puff.values()[WreckSmokeDefinitions.Puff.OIL_1.ordinal() + p - 1];
                        VehicleParticleClient.wreckSmoke(
                           new ivf.physics.math.Vec3(
                              f.x() + (random.nextDouble() - 0.5) * spread, f.y() + 1.5 + p * 0.5, f.z() + (random.nextDouble() - 0.5) * spread
                           ),
                           puff,
                           1
                        );
                     }

                     if (!f.weak() && p >= 2 && distance < 160.0 && phase % ((7 - p) * n) == 0) {
                        double a = random.nextDouble() * Math.PI * 2.0;
                        double r = 1.0 + random.nextDouble() * p;
                        VehicleParticleClient.wreckSmoke(
                           new ivf.physics.math.Vec3(f.x() + Math.cos(a) * r, f.y() + 0.8, f.z() + Math.sin(a) * r), WreckSmokeDefinitions.Puff.BASE, 1
                        );
                     }
                  }
               }
            }
         }
      }
   }

   public static int puffsPer(int power, boolean weak, double distance, int ticks) {
      if (distance > 700.0) {
         return 0;
      } else {
         int step = every(weak ? 1 : power, weak) * thinning(distance, weak || power <= 2);
         int count = 0;

         for (int t = 0; t < ticks; t++) {
            if (t % step == 0) {
               count++;
            }
         }

         return count;
      }
   }
}
