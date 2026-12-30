package ivf.forge.client;

import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWater;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleProfile;
import ivf.physics.body.BodyState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class VehicleWaterClient {
   private static final double RANGE = 64.0;
   private static final Map<UUID, VehicleWaterClient.State> STATES = new HashMap<>();
   private static long last = Long.MIN_VALUE;

   private VehicleWaterClient() {
   }

   public static float wetness(UUID vehicle) {
      VehicleWaterClient.State s = STATES.get(vehicle);
      return s == null ? 0.0F : s.wetness;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level == null) {
            STATES.clear();
         } else if (!mc.isPaused() && level.getGameTime() != last) {
            last = level.getGameTime();
            long now = last;
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();

            for (Entity e : level.entitiesForRendering()) {
               if (!(e.distanceToSqr(camera) > 4096.0)) {
                  if (e instanceof HumveeEntity h && !h.isRemoved() && h.poseBuffer.ready()) {
                     VehicleProfile p = h.variant().profile();
                     process(
                        level,
                        e,
                        VehicleWorld.get(level).root(h),
                        h.wheelHubs(),
                        p.wheelRadius(),
                        h.variant().curbMass(),
                        h.variant().enginePoint(),
                        h.telemetry != null && h.telemetry.running(),
                        now
                     );
                  } else if (e instanceof Bmp2Entity b && !b.isRemoved()) {
                     process(level, e, b.hullPose(), b.wheelHubs(), b.hubRadius(), b.spec().mass(), b.spec().engine(), false, now);
                  }
               }
            }

            STATES.values().removeIf(s -> s.stamp != now);
         }
      }
   }

   private static void process(
      ClientLevel level,
      Entity e,
      BodyState hull,
      ivf.physics.math.Vec3[] hubs,
      double radius,
      double mass,
      ivf.physics.math.Vec3 engine,
      boolean engineRunning,
      long now
   ) {
      VehicleWaterClient.State st = STATES.computeIfAbsent(e.getUUID(), kx -> new VehicleWaterClient.State());
      st.stamp = now;
      ivf.physics.math.Vec3 velocity = hull.linearVelocity();
      double speed = Math.hypot(velocity.x(), velocity.z());
      if (!(speed > 0.2) && !st.wet ? (now + e.getId()) % 10L == 0L : now % 2L == 0L) {
         if (st.depths == null || st.depths.length != hubs.length) {
            st.depths = new double[hubs.length];
         }

         VehicleWater.Wade wade = VehicleWater.sample(level, hull, hubs, radius, st.depths);
         float target = wade.wet() ? (float)Math.min(1.0, wade.max() / (2.0 * radius)) : 0.0F;
         st.wetness = st.wetness + (target - st.wetness) * 0.5F;
         if (st.wetness < 0.01F) {
            st.wetness = 0.0F;
         }

         boolean was = st.wet;
         st.wet = wade.wet();
         if (st.wet) {
            RandomSource random = level.random;
            boolean heavy = mass > 7000.0;
            double centreX = hull.position().x();
            double centreY = hull.position().y();
            double centreZ = hull.position().z();
            if (!was && speed > 1.5 && now - st.lastSplash > 12L) {
               st.lastSplash = now;
               level.playLocalSound(
                  centreX, centreY, centreZ, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, (float)Math.min(1.5, 0.5 + speed * 0.08), heavy ? 0.7F : 0.9F, false
               );

               for (int i = 0; i < hubs.length; i++) {
                  if (st.depths[i] > 0.05) {
                     ivf.physics.math.Vec3 at = hull.worldPoint(hubs[i]);
                     double surface = at.y() - radius + st.depths[i];

                     for (int k = 0; k < 4; k++) {
                        if (VehicleParticleClient.washBudget(new Vec3(at.x(), surface, at.z()), 20)) {
                           level.addParticle(
                              ParticleTypes.SPLASH,
                              at.x() + (random.nextDouble() - 0.5) * 0.8,
                              surface + random.nextDouble() * 0.3,
                              at.z() + (random.nextDouble() - 0.5) * 0.8,
                              (random.nextDouble() - 0.5) * 0.3,
                              0.0,
                              (random.nextDouble() - 0.5) * 0.3
                           );
                        }
                     }
                  }
               }
            }

            if (speed > 0.6) {
               ivf.physics.math.Vec3 side = hull.rotation().rotate(ivf.physics.math.Vec3.X);
               double alongSpeed = velocity.dot(hull.rotation().rotate(ivf.physics.math.Vec3.Z));
               double lead = Math.signum(alongSpeed);

               for (int ix = 0; ix < hubs.length; ix++) {
                  double depth = st.depths[ix];
                  if (!(depth < 0.05)) {
                     ivf.physics.math.Vec3 at = hull.worldPoint(hubs[ix]);
                     double surface = at.y() - radius + depth;
                     double sign = Math.signum(hubs[ix].x());
                     double throw_ = 0.04 + 0.012 * speed;
                     int count = speed > 6.0 ? 2 : 1;

                     for (int kx = 0; kx < count; kx++) {
                        if (VehicleParticleClient.washBudget(new Vec3(at.x(), surface, at.z()), 18)) {
                           level.addParticle(
                              ParticleTypes.SPLASH,
                              at.x() + (random.nextDouble() - 0.5) * 0.4,
                              surface + random.nextDouble() * 0.25,
                              at.z() + (random.nextDouble() - 0.5) * 0.4,
                              side.x() * sign * throw_ - velocity.x() * 0.01 * lead,
                              0.0,
                              side.z() * sign * throw_ - velocity.z() * 0.01 * lead
                           );
                        }
                     }
                  }
               }

               if (now >= st.nextRipple && speed > 1.2) {
                  double best = -1.0;
                  int lead_ = -1;

                  for (int ixx = 0; ixx < hubs.length; ixx++) {
                     if (st.depths[ixx] > 0.1 && hubs[ixx].z() * lead > best) {
                        best = hubs[ixx].z() * lead;
                        lead_ = ixx;
                     }
                  }

                  if (lead_ >= 0) {
                     ivf.physics.math.Vec3 at = hull.worldPoint(hubs[lead_].add(new ivf.physics.math.Vec3(0.0, 0.0, 0.5 * lead)));
                     double surface = at.y() - radius + st.depths[lead_];
                     VehicleParticleClient.ripple(at.x(), surface + 0.02, at.z(), 0.05 + 0.006 * Math.min(speed, 10.0));
                  }

                  st.nextRipple = now + (speed > 5.0 ? 4 : 6);
               }

               if (now >= st.nextSwim) {
                  level.playLocalSound(
                     centreX,
                     centreY,
                     centreZ,
                     SoundEvents.GENERIC_SWIM,
                     SoundSource.NEUTRAL,
                     (float)Math.min(0.9, 0.25 + speed * 0.04 + 0.3 * st.wetness),
                     (heavy ? 0.55F : 0.7F) + random.nextFloat() * 0.15F,
                     false
                  );
                  if (speed > 5.0 && st.wetness > 0.3F) {
                     level.playLocalSound(
                        centreX, centreY, centreZ, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, (float)Math.min(0.6, speed * 0.04), heavy ? 0.6F : 0.8F, false
                     );
                  }

                  st.nextSwim = now + 8L + random.nextInt(7);
               }
            }

            if (engineRunning && st.wetness > 0.45F && now >= st.nextBubble) {
               ivf.physics.math.Vec3 at = hull.worldPoint(engine);
               level.playLocalSound(at.x(), at.y(), at.z(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL, 0.35F, 0.6F + random.nextFloat() * 0.3F, false);
               if (VehicleParticleClient.washBudget(new Vec3(at.x(), at.y(), at.z()), 20)) {
                  level.addParticle(
                     ParticleTypes.BUBBLE,
                     at.x() + (random.nextDouble() - 0.5) * 0.3,
                     at.y() - 0.2,
                     at.z() + (random.nextDouble() - 0.5) * 0.3,
                     0.0,
                     0.05,
                     0.0
                  );
               }

               st.nextBubble = now + 5L + random.nextInt(7);
            }
         }
      }
   }

   private static final class State {
      long stamp;
      long lastSplash;
      long nextSwim;
      long nextRipple;
      long nextBubble;
      boolean wet;
      float wetness;
      double[] depths;
   }
}
