package ivf.forge.aircraft.client;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.gear.Su25Gear;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.rotorwash.RotorWashClient;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25FlightEffects {
   private static final Vec3[] TIPS = new Vec3[]{new Vec3(8.6, 1.42, -3.0), new Vec3(-8.6, 1.42, -3.0)};
   private static final Vec3[] WHEELS = new Vec3[]{Su25Gear.MAIN_LEFT.wheel(), Su25Gear.MAIN_RIGHT.wheel()};
   private static final double RADIUS = Su25Gear.MAIN_LEFT.wheelRadius();
   static final double VAPOR_G = 3.3;
   static final double VAPOR_SPEED = 45.0;
   static final double FAR = 500.0;
   static final double ROLL_SPEED = 2.5;
   static final double DOWN = 0.3;
   static final double SIZE = 2.2;
   static final double BLAST = 3.4;
   static final double BLAST_SIZE = 1.9;
   static final double BLAST_REACH = 26.0;
   static final double BLAST_HEIGHT = 11.0;
   static final double BLAST_SPOOL = 0.35;
   private static final Vec3[] NOZZLES = new Vec3[]{Su25Geometry.ENGINE_LEFT.nozzle(), Su25Geometry.ENGINE_RIGHT.nozzle()};
   private static final Map<UUID, boolean[]> DOWN_LAST = new HashMap<>();
   private static long ticks;
   private static volatile double forcedG = Double.NaN;

   public static void force(double g) {
      forcedG = g;
   }

   private Su25FlightEffects() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            DOWN_LAST.clear();
         } else if (!mc.isPaused()) {
            ticks++;
            HashSet<UUID> alive = new HashSet<>();
            net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Su25Entity e && !e.isRemoved() && !e.wreckStage().destroyed()) {
                  Su25Network.State shown = e.shown();
                  if (shown != null) {
                     BodyState root = e.assembly().binding().renderFrame(0.0).snapshot().bodies().get(e.assembly().fuselage().id());
                     if (root != null) {
                        double dx = root.position().x() - camera.x;
                        double dy = root.position().y() - camera.y;
                        double dz = root.position().z() - camera.z;
                        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (!(distance > 500.0)) {
                           alive.add(e.getUUID());
                           Vec3 v = root.linearVelocity();
                           double speed = v.length();
                           double ground = Math.hypot(v.x(), v.z());
                           long key = e.getId() * 8L;
                           Vec3 velocity = v.multiply(0.05);
                           double g = Double.isNaN(forcedG) ? shown.loadFactor() : forcedG;
                           if (g >= 3.3 && (speed >= 45.0 || !Double.isNaN(forcedG))) {
                              for (int i = 0; i < 2; i++) {
                                 VehicleParticleClient.weaponTrail(
                                    key + i, "ivf_wing_vapor", root.worldPoint(TIPS[i]), Quat.IDENTITY, velocity, 1.0, Map.of("ivf_g", g)
                                 );
                              }
                           }

                           if (shown.gearPhase() == 0 && distance < 250.0) {
                              wheels(mc.level, e.getUUID(), root, ground);
                           }

                           if (shown.enginesOn()) {
                              blast(mc.level, root, shown.spoolLeft(), shown.spoolRight(), distance);
                           }
                        }
                     }
                  }
               }
            }

            DOWN_LAST.keySet().retainAll(alive);
         }
      }
   }

   private static void blast(ClientLevel level, BodyState root, double left, double right, double distance) {
      double lod = RotorWashClient.lod(distance);
      if (!(lod <= 0.0)) {
         Vec3 back = root.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
         double flat = Math.hypot(back.x(), back.z());
         if (!(flat < 0.5)) {
            double bx = back.x() / flat;
            double bz = back.z() / flat;
            RandomSource random = level.random;

            for (int i = 0; i < 2; i++) {
               double thrust = ((i == 0 ? left : right) - 0.35) / 0.65;
               if (!(thrust <= 0.0)) {
                  Vec3 nozzle = root.worldPoint(NOZZLES[i]);
                  double top = level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(nozzle.x()), (int)Math.floor(nozzle.z()));
                  double near = Math.min(1.0, 1.0 - (nozzle.y() - top - 1.5) / 11.0);
                  if (!(near <= 0.0)) {
                     double expected = 3.4 * lod * Math.min(1.0, thrust) * near;
                     int n = (int)expected + (random.nextDouble() < expected - (int)expected ? 1 : 0);

                     for (int k = 0; k < n; k++) {
                        double along = -1.5 + 27.5 * random.nextDouble() * random.nextDouble();
                        double across = (random.nextDouble() * 2.0 - 1.0) * (0.7 + Math.max(0.0, along) * 0.12);
                        Vec3 push = new Vec3(bx, 0.0, bz).multiply(0.12 + 0.2 * Math.min(1.0, thrust) * Math.max(0.0, 1.0 - Math.max(0.0, along) / 39.0));
                        RotorWashClient.kickUp(level, nozzle.x() + bx * along - bz * across, nozzle.z() + bz * along + bx * across, 1.9, push);
                     }
                  }
               }
            }
         }
      }
   }

   private static void wheels(ClientLevel level, UUID id, BodyState root, double ground) {
      boolean[] before = DOWN_LAST.computeIfAbsent(id, kx -> new boolean[2]);
      RandomSource random = level.random;
      Vec3 v = root.linearVelocity();
      Vec3 trail = ground > 0.001 ? new Vec3(-v.x() / ground, 0.0, -v.z() / ground).multiply(Math.min(0.3, 0.05 + ground * 0.008)) : Vec3.ZERO;

      for (int i = 0; i < 2; i++) {
         Vec3 hub = root.worldPoint(WHEELS[i]);
         int x = (int)Math.floor(hub.x());
         int z = (int)Math.floor(hub.z());
         double foot = hub.y() - RADIUS;
         double top = level.getHeight(Types.MOTION_BLOCKING, x, z);
         double gap = foot - top;
         boolean down = gap < 0.3 && gap > -1.0;
         if (down && !before[i]) {
            for (int k = 0; k < 8; k++) {
               RotorWashClient.kickUp(level, hub.x() + (random.nextDouble() - 0.5) * 1.6, hub.z() + (random.nextDouble() - 0.5) * 1.6, 2.64, trail);
            }

            BlockPos below = BlockPos.containing(hub.x(), top - 0.5, hub.z());
            VehicleParticleClient.weaponFx(
               "wheellarge",
               new Vec3(hub.x(), top + 0.1, hub.z()),
               Quat.IDENTITY,
               Vec3.ZERO,
               2.2,
               Vec3.Y,
               below,
               Map.of("ground_onground", 1.0, "ground_contacted", 1.0, "speed", ground),
               0,
               true
            );
         } else if (down && ground >= 2.5) {
            double rate = Math.min(3.2, 1.2 + ground * 0.07);

            for (int k = 0; k < (int)rate + (random.nextDouble() < rate - (int)rate ? 1 : 0); k++) {
               RotorWashClient.kickUp(level, hub.x() + (random.nextDouble() - 0.5) * 1.2, hub.z() + (random.nextDouble() - 0.5) * 1.2, 2.2, trail);
            }
         }

         before[i] = down;
      }
   }
}
