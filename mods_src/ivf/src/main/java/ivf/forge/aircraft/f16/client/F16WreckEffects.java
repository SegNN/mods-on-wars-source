package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.f16.F16Entity;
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
public final class F16WreckEffects {
   private static final Vec3 NOZZLE = F16Points.NOZZLE_EXIT.add(new Vec3(0.0, 0.0, 0.3));
   private static final Vec3 BAY = new Vec3(0.0, 2.45, -3.2);
   private static final Vec3[] TANKS = new Vec3[]{new Vec3(0.0, 2.4, 2.3), new Vec3(0.0, 2.5, -0.3), new Vec3(2.2, 2.45, -0.5), new Vec3(-2.2, 2.45, -0.5)};
   private static final double TRAIL_SPEED = 15.0;
   private static final double FAR = 700.0;
   private static final Map<UUID, Su25Wreck.Stage> SEEN = new HashMap<>();
   private static final Map<UUID, Long> SINCE = new HashMap<>();
   private static final Map<UUID, Vec3> LAST = new HashMap<>();
   private static long ticks;

   private F16WreckEffects() {
   }

   private static int thinning(double distance) {
      return distance < 80.0 ? 1 : (distance < 200.0 ? 2 : 3);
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
               if (entity instanceof F16Entity e && !e.isRemoved()) {
                  UUID id = e.getUUID();
                  Su25Wreck.Stage stage = e.wreckStage();
                  Su25Wreck.Stage before = SEEN.put(id, stage);
                  alive.add(id);
                  if (before != stage) {
                     SINCE.put(id, ticks - (before == null && stage == Su25Wreck.Stage.SMOULDERING ? 1200 : 0));
                  }

                  int flags = e.damageFlags();
                  boolean hitFire = (flags & 4194304) != 0;
                  boolean hitSmoke = (flags & 8388608) != 0;
                  boolean wreck = stage.destroyed() && stage != Su25Wreck.Stage.COLD && stage != Su25Wreck.Stage.DISABLED;
                  if (!wreck && !hitFire && !hitSmoke) {
                     LAST.remove(id);
                  } else {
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

                           switch (wreck ? stage : Su25Wreck.Stage.INTACT) {
                              case BURNING:
                                 engineBurning(id, root, n, phase);
                                 break;
                              case BLAZING:
                                 VehicleParticleClient.wreck(root.worldPoint(NOZZLE), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 VehicleParticleClient.wreck(root.worldPoint(BAY), v, 1.0, VehicleParticleClient.WreckFire.FIRE);

                                 for (Vec3 p : TANKS) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(TANKS[1]), WreckSmokeDefinitions.Puff.BLAZE, 1);
                                 }

                                 if (distance < 160.0 && phase % n == 0) {
                                    int seat = phase / n % 5;
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(seat == 0 ? BAY : TANKS[seat - 1]), WreckSmokeDefinitions.Puff.BASE, 1);
                                 }

                                 if (v.length() >= 15.0) {
                                    trail(id, root, n);
                                 } else {
                                    LAST.remove(id);
                                 }
                                 break;
                              case SMOULDERING:
                                 long age = ticks - SINCE.getOrDefault(id, ticks);
                                 int level = age < 800L ? 0 : (age < 1600L ? 1 : 2);
                                 int every = (3 + level) * n;
                                 if (phase % every == 0) {
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(BAY), WreckSmokeDefinitions.Puff.values()[WreckSmokeDefinitions.Puff.SMOULDER_0.ordinal() + level], 1
                                    );
                                 }
                                 break;
                              default:
                                 if (hitFire) {
                                    engineBurning(id, root, n, phase);
                                 } else {
                                    LAST.remove(id);
                                 }

                                 if (hitSmoke && phase % (4 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(BAY), WreckSmokeDefinitions.Puff.SMOULDER_1, 1);
                                 }
                           }
                        }
                     }
                  }
               }
            }

            SEEN.keySet().retainAll(alive);
            SINCE.keySet().retainAll(alive);
            LAST.keySet().retainAll(alive);
         }
      }
   }

   private static void engineBurning(UUID id, BodyState root, int thinning, int phase) {
      Vec3 v = root.linearVelocity();
      VehicleParticleClient.wreck(root.worldPoint(NOZZLE), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
      if (v.length() < 15.0) {
         if (phase % (2 * thinning) == 0) {
            VehicleParticleClient.wreckSmoke(root.worldPoint(BAY), WreckSmokeDefinitions.Puff.ENGINE, 1);
         }

         LAST.remove(id);
      } else {
         trail(id, root, thinning);
      }
   }

   private static void trail(UUID id, BodyState root, int thinning) {
      Vec3 now = root.worldPoint(NOZZLE);
      Vec3 before = LAST.put(id, now);
      if (before != null) {
         double step = now.subtract(before).length();
         if (!(step > 40.0)) {
            int count = Math.min(4, (int)Math.ceil(step / (2.5 * Math.min(thinning, 2))));

            for (int k = 1; k <= count; k++) {
               VehicleParticleClient.wreckSmoke(before.add(now.subtract(before).multiply((double)k / count)), WreckSmokeDefinitions.Puff.TRAIL, 1);
            }
         }
      }
   }
}
