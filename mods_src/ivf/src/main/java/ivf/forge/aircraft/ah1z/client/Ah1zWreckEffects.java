package ivf.forge.aircraft.ah1z.client;

import ivf.aircraft.ah1z.Ah1zAirframe;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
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
public final class Ah1zWreckEffects {
   private static final Vec3[] ENGINES = new Vec3[]{Ah1zPoints.EXHAUST_LEFT, Ah1zPoints.EXHAUST_RIGHT, Ah1zPoints.ENGINE_LEFT, Ah1zPoints.ENGINE_RIGHT};
   private static final Vec3[] FIRES = new Vec3[]{Ah1zAirframe.FUEL_CELLS, new Vec3(0.0, 1.6, -2.4), new Vec3(0.0, 1.9, 2.4)};
   private static final Map<UUID, Su25Wreck.Stage> SEEN = new HashMap<>();
   private static final Map<UUID, Long> SINCE = new HashMap<>();
   private static final double FAR = 700.0;
   private static long ticks;

   private Ah1zWreckEffects() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            SEEN.clear();
            SINCE.clear();
         } else if (!mc.isPaused()) {
            ticks++;
            HashSet<UUID> alive = new HashSet<>();
            net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Ah1zEntity e && !e.isRemoved()) {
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
                        double distance = Math.sqrt(e.distanceToSqr(camera));
                        if (!(distance > 700.0)) {
                           Vec3 v = root.linearVelocity();
                           int n = distance < 80.0 ? 1 : (distance < 200.0 ? 2 : 3);
                           int phase = (int)(ticks + e.getId());
                           if (stage == Su25Wreck.Stage.BLAZING && before != null && before != stage) {
                              Vec3 at = root.worldPoint(Ah1zAirframe.FUEL_CELLS);
                              VehicleParticleClient.wreck(at, v, 1.2, VehicleParticleClient.WreckFire.BLAST);
                              VehicleParticleClient.wreckSmoke(at, WreckSmokeDefinitions.Puff.BILLOW, 12);
                           }

                           switch (stage) {
                              case BURNING:
                                 for (int i = 0; i < 2; i++) {
                                    VehicleParticleClient.wreck(root.worldPoint(ENGINES[i]), v, 0.8, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % 2 == 0) {
                                    VehicleParticleClient.wreck(root.worldPoint(ENGINES[2 + phase / 2 % 2]), v, 0.8, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(ENGINES[2 + phase / (2 * n) % 2]),
                                       v.length() < 15.0 ? WreckSmokeDefinitions.Puff.ENGINE : WreckSmokeDefinitions.Puff.TRAIL,
                                       1
                                    );
                                 }
                                 break;
                              case BLAZING:
                                 for (Vec3 p : ENGINES) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 0.9, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 for (Vec3 p : FIRES) {
                                    VehicleParticleClient.wreck(root.worldPoint(p), v, 1.1, VehicleParticleClient.WreckFire.FIRE);
                                 }

                                 if (phase % (2 * n) == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(FIRES[0]), WreckSmokeDefinitions.Puff.BLAZE, 1);
                                 }

                                 if (distance < 160.0 && phase % n == 0) {
                                    VehicleParticleClient.wreckSmoke(root.worldPoint(FIRES[phase / n % FIRES.length]), WreckSmokeDefinitions.Puff.BASE, 1);
                                 }
                                 break;
                              case SMOULDERING:
                                 long age = ticks - SINCE.getOrDefault(id, ticks);
                                 int level = age < 800L ? 0 : (age < 1600L ? 1 : 2);
                                 int every = (3 + level) * n;
                                 if (phase % every == 0) {
                                    VehicleParticleClient.wreckSmoke(
                                       root.worldPoint(FIRES[phase / every % 2]),
                                       WreckSmokeDefinitions.Puff.values()[WreckSmokeDefinitions.Puff.SMOULDER_0.ordinal() + level],
                                       1
                                    );
                                 }
                           }
                        }
                     }
                  }
               }
            }

            SEEN.keySet().retainAll(alive);
            SINCE.keySet().retainAll(alive);
         }
      }
   }
}
