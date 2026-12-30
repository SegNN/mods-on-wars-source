package ivf.forge.aircraft.mi8.client;

import ivf.aircraft.mi8.Mi8Airframe;
import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.mi8.Mi8Entity;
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
public final class Mi8WreckEffects {
   private static final Vec3[] EXHAUSTS = new Vec3[]{Mi8Points.EXHAUST_LEFT, Mi8Points.EXHAUST_RIGHT};
   private static final Vec3[] DECK = new Vec3[]{Mi8Points.ENGINE_LEFT, Mi8Points.ENGINE_RIGHT, Mi8Points.GEARBOX};
   private static final Vec3[] FIRES = new Vec3[]{new Vec3(1.83, 1.35, -0.45), new Vec3(-1.83, 1.35, -0.45), new Vec3(0.0, 1.9, -1.2), new Vec3(0.0, 1.9, 3.3)};
   private static final Map<UUID, Su25Wreck.Stage> SEEN = new HashMap<>();
   private static final Map<UUID, Long> SINCE = new HashMap<>();
   private static final Map<UUID, Vec3[]> LAST = new HashMap<>();
   private static final double TRAIL_SPEED = 15.0;
   private static final double FAR = 700.0;
   private static long ticks;

   private Mi8WreckEffects() {
   }

   static int thinning(double distance) {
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
               if (entity instanceof Mi8Entity e && !e.isRemoved()) {
                  Su25Wreck.Stage stage = e.wreckStage();
                  UUID id = e.getUUID();
                  Su25Wreck.Stage before = SEEN.put(id, stage);
                  alive.add(id);
                  if (before != stage) {
                     SINCE.put(id, ticks - (before == null && stage == Su25Wreck.Stage.SMOULDERING ? 1200 : 0));
                  }

                  if (stage.destroyed() && stage != Su25Wreck.Stage.COLD && stage != Su25Wreck.Stage.DISABLED) {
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
                              Vec3 at = root.worldPoint(Mi8Airframe.FUEL_CELLS);
                              VehicleParticleClient.wreck(at, v, 1.3, VehicleParticleClient.WreckFire.BLAST);
                              VehicleParticleClient.wreckSmoke(at, WreckSmokeDefinitions.Puff.BILLOW, 14);
                           }

                           switch (stage) {
                              case BURNING:
                                 for (Vec3 p : EXHAUSTS) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % 2 == 0) {
                                    VehicleParticleClient.wreck(root.worldPoint(DECK[phase / 2 % 3]), v, 0.8, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (v.length() < 15.0 && phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(DECK[phase / (2 * n) % 2]), WreckSmokeDefinitions.Puff.ENGINE, 1);
                                 }
                                 break;
                              case BLAZING:
                                 for (Vec3 p : EXHAUSTS) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 for (Vec3 p : DECK) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.0, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 for (Vec3 p : FIRES) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.2, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(FIRES[2]), WreckSmokeDefinitions.Puff.BLAZE, 1);
                                 }

                                 if (distance < 160.0 && phase % n == 0) {
                                    int seat = phase / n % (FIRES.length + 2);
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(seat < FIRES.length ? FIRES[seat] : DECK[seat - FIRES.length]), WreckSmokeDefinitions.Puff.BASE, 1
                                    );
                                 }
                                 break;
                              case SMOULDERING:
                                 long age = ticks - SINCE.getOrDefault(id, ticks);
                                 int level = age < 800L ? 0 : (age < 1600L ? 1 : 2);
                                 int every = (3 + level) * n;
                                 if (phase % every == 0) {
                                    int k = phase / every % 3;
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(k < 2 ? DECK[k] : FIRES[2]),
                                       WreckSmokeDefinitions.Puff.values()[WreckSmokeDefinitions.Puff.SMOULDER_0.ordinal() + level],
                                       1
                                    );
                                 }
                           }

                           if ((stage == Su25Wreck.Stage.BURNING || stage == Su25Wreck.Stage.BLAZING) && v.length() >= 15.0) {
                              trail(id, root, n);
                           } else {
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

   private static void trail(UUID id, BodyState root, int thinning) {
      Vec3[] now = new Vec3[]{root.worldPoint(EXHAUSTS[0]), root.worldPoint(EXHAUSTS[1])};
      Vec3[] before = LAST.put(id, now);
      if (before != null) {
         for (int i = 0; i < 2; i++) {
            double step = now[i].subtract(before[i]).length();
            if (!(step > 40.0)) {
               int count = Math.min(4, (int)Math.ceil(step / (2.5 * Math.min(thinning, 2))));

               for (int k = 1; k <= count; k++) {
                  VehicleParticleClient.wreckSmoke(before[i].add(now[i].subtract(before[i]).multiply((double)k / count)), WreckSmokeDefinitions.Puff.TRAIL, 1);
               }
            }
         }
      }
   }
}
