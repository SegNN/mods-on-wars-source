package ivf.forge.aircraft.client;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.particle.WreckSmokeDefinitions;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25WreckEffects {
   private static final Vec3[] NOZZLES = new Vec3[]{Su25Geometry.ENGINE_LEFT.nozzle(), Su25Geometry.ENGINE_RIGHT.nozzle()};
   private static final Vec3[] NACELLES = new Vec3[]{new Vec3(1.05, 1.3, -1.5), new Vec3(-1.05, 1.3, -1.5)};
   private static final Vec3[] TANKS = new Vec3[]{new Vec3(0.0, 1.2, 0.8), new Vec3(2.6, 1.0, -0.4), new Vec3(-2.6, 1.0, -0.4)};
   private static final Map<UUID, Su25Wreck.Stage> SEEN = new HashMap<>();
   private static final Map<UUID, Long> SINCE = new HashMap<>();
   private static final Map<UUID, Vec3[]> LAST = new HashMap<>();
   private static final double TRAIL_SPEED = 15.0;
   private static final double FAR = 700.0;
   private static long ticks;
   private static volatile Su25Wreck.Stage forced;
   private static volatile int forcedAge;
   private static volatile long forcedAt;

   public static void force(Su25Wreck.Stage stage, int age) {
      forced = stage;
      forcedAge = age;
      forcedAt = ticks;
   }

   private Su25WreckEffects() {
   }

   static int thinning(double distance) {
      return distance < 80.0 ? 1 : (distance < 200.0 ? 2 : 3);
   }

   static void enginesBurning(Map<UUID, Vec3[]> last, UUID id, BodyState root, int engines, int thinning, int phase) {
      Vec3 v = root.linearVelocity();

      for (int i = 0; i < 2; i++) {
         if ((engines & 1 << i) != 0) {
            VehicleParticleClient.wreck(root.worldPoint(NOZZLES[i]), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
         }
      }

      if (v.length() < 15.0 && phase % (2 * thinning) == 0) {
         int k = phase / (2 * thinning) & 1;
         if ((engines & 1 << k) == 0) {
            k ^= 1;
         }

         VehicleParticleClient.wreckSmoke(root.worldPoint(NACELLES[k]), WreckSmokeDefinitions.Puff.ENGINE, 1);
      }

      if (v.length() >= 15.0) {
         trail(last, id, root, thinning, engines);
      } else {
         last.remove(id);
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            SEEN.clear();
            SINCE.clear();
            LAST.clear();
         } else if (!mc.isPaused()) {
            ticks++;
            HashSet<UUID> alive = new HashSet<>();
            net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Su25Entity e && !e.isRemoved()) {
                  Su25Wreck.Stage stage = forced != null ? forced : e.wreckStage();
                  UUID id = e.getUUID();
                  Su25Wreck.Stage before = SEEN.put(id, stage);
                  alive.add(id);
                  if (before != stage) {
                     SINCE.put(id, ticks - (before == null && stage == Su25Wreck.Stage.SMOULDERING ? 1200 : 0));
                  }

                  if (stage.destroyed() && stage != Su25Wreck.Stage.COLD) {
                     BodyState root = e.assembly().binding().renderFrame(0.0).snapshot().bodies().get(e.assembly().fuselage().id());
                     if (root != null) {
                        double dx = root.position().x() - camera.x;
                        double dy = root.position().y() - camera.y;
                        double dz = root.position().z() - camera.z;
                        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (distance > 700.0) {
                           LAST.remove(id);
                        } else {
                           Vec3 v = root.linearVelocity();
                           int n = thinning(distance);
                           int phase = (int)(ticks + e.getId());
                           if (stage == Su25Wreck.Stage.BLAZING && before != null && before != stage) {
                              VehicleParticleClient.wreck(root.centerOfMass(), v, 1.0, VehicleParticleClient.WreckFire.BLAST);
                              VehicleParticleClient.wreckSmoke(root.centerOfMass(), WreckSmokeDefinitions.Puff.BILLOW, 12);
                           }

                           switch (stage) {
                              case BURNING:
                                 enginesBurning(LAST, id, root, 3, n, phase);
                                 break;
                              case BLAZING:
                                 for (Vec3 p : NOZZLES) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 for (Vec3 p : NACELLES) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 for (Vec3 p : TANKS) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(TANKS[0]), WreckSmokeDefinitions.Puff.BLAZE, 1);
                                 }

                                 if (distance < 160.0 && phase % n == 0) {
                                    int seat = phase / n % 5;
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(seat < 2 ? NACELLES[seat] : TANKS[seat - 2]), WreckSmokeDefinitions.Puff.BASE, 1
                                    );
                                 }
                                 break;
                              case SMOULDERING:
                                 long age = forced != null ? forcedAge + ticks - forcedAt : ticks - SINCE.get(id);
                                 int level = age < 800L ? 0 : (age < 1600L ? 1 : 2);
                                 int every = (3 + level) * n;
                                 if (phase % every == 0) {
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(NACELLES[phase / every & 1]),
                                       WreckSmokeDefinitions.Puff.values()[WreckSmokeDefinitions.Puff.SMOULDER_0.ordinal() + level],
                                       1
                                    );
                                 }
                           }

                           if (stage == Su25Wreck.Stage.BLAZING && v.length() >= 15.0) {
                              trail(LAST, id, root, n, 3);
                           } else if (stage != Su25Wreck.Stage.BURNING) {
                              LAST.remove(id);
                           }
                        }
                     }
                  } else {
                     LAST.remove(id);
                  }
               }
            }

            SEEN.keySet().retainAll(alive);
            SINCE.keySet().retainAll(alive);
            LAST.keySet().retainAll(alive);
         }
      }
   }

   private static void trail(Map<UUID, Vec3[]> last, UUID id, BodyState root, int thinning, int engines) {
      Vec3[] now = new Vec3[]{root.worldPoint(NOZZLES[0]), root.worldPoint(NOZZLES[1])};
      Vec3[] before = last.put(id, now);
      if (before != null) {
         for (int i = 0; i < 2; i++) {
            if ((engines & 1 << i) != 0) {
               double step = now[i].subtract(before[i]).length();
               if (!(step > 40.0)) {
                  int count = Math.min(4, (int)Math.ceil(step / (2.5 * Math.min(thinning, 2))));

                  for (int k = 1; k <= count; k++) {
                     VehicleParticleClient.wreckSmoke(
                        before[i].add(now[i].subtract(before[i]).multiply((double)k / count)), WreckSmokeDefinitions.Puff.TRAIL, 1
                     );
                  }
               }
            }
         }
      }
   }
}
