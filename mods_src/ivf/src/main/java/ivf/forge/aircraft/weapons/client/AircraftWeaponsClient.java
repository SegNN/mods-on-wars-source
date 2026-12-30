package ivf.forge.aircraft.weapons.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.client.Su25BuffetClient;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.aircraft.weapons.WeaponFx;
import ivf.forge.client.CameraShakeClient;
import ivf.forge.client.ProjectileClient;
import ivf.forge.client.audio.WeaponFxAudio;
import ivf.forge.client.particle.BlastClient;
import ivf.forge.client.particle.GunClass;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.QmpTowFlight;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class AircraftWeaponsClient {
   private static final Map<Integer, AircraftWeaponNetwork.Status> STATUS = new HashMap<>();
   private static final Map<Long, Integer> VISUALS = new LinkedHashMap<Long, Integer>() {
      @Override
      protected boolean removeEldestEntry(Entry<Long, Integer> e) {
         return this.size() > 256;
      }
   };
   private static final List<AircraftWeaponsClient.Flare> FLARES = new ArrayList<>();
   private static final LinkedHashMap<Long, WeaponFx.Warhead> LAUNCHES = new LinkedHashMap<Long, WeaponFx.Warhead>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<Long, WeaponFx.Warhead> e) {
         return this.size() > 256;
      }
   };
   private static final ArrayDeque<AircraftWeaponsClient.Pending> QUEUE = new ArrayDeque<>();
   public static final int BURSTS_PER_TICK = 2;
   private static int drawnThisTick;
   private static final Map<String, Long> MUZZLES = new HashMap<>();
   public static final double SHAKE_RANGE = 90.0;
   public static final double SHAKE_DEGREES = 2.5;
   private static double flash;
   private static int bursts;
   private static int lateBursts;
   private static int splashes;
   private static int muzzles;
   private static int particles;

   private AircraftWeaponsClient() {
   }

   public static int bursts() {
      return bursts;
   }

   public static int lateBursts() {
      return lateBursts;
   }

   public static int splashes() {
      return splashes;
   }

   public static int muzzles() {
      return muzzles;
   }

   public static int burstParticles() {
      return particles;
   }

   public static int flares() {
      return FLARES.size();
   }

   public static double shake() {
      return CameraShakeClient.level();
   }

   public static AircraftWeaponNetwork.Status status(int entity) {
      return STATUS.get(entity);
   }

   static void effect(MountedWeapons.Effect e) {
      if (e.weapon() == MountedWeapons.MORTAR_SLOT.ordinal()) {
         VehicleParticleClient.aircraftEffect(e);
      } else if (HumveeWeaponSystem.Weapon.byId(e.weapon()) == HumveeWeaponSystem.Weapon.TOW) {
         WeaponFx.Warhead look = LAUNCHES.get(e.projectile());
         if (look == null) {
            VehicleParticleClient.aircraftEffect(e);
         } else {
            Quat heading = QmpTowFlight.facing(e.direction());
            Vec3 velocity = e.velocity().multiply(0.05);
            if (e.flight()) {
               VehicleParticleClient.weaponTrail(
                  e.projectile(), "ivf_rocket_motor", e.muzzle(), heading, velocity, look.trail, Map.of("ivf_burning", e.age() < look.burnTicks() ? 1.0 : 0.0)
               );
            } else if (!e.impact()) {
               CameraShakeClient.effect(e);
               Su25BuffetClient.kick(e.vehicle(), 0.12);
               VehicleParticleClient.weaponFx("ivf_rocket_launch", e.muzzle(), heading, velocity, look.launch, null, null, Map.of(), 0, true);
            } else {
               VehicleParticleClient.aircraftEffect(e);
            }
         }
      } else if (!e.flight() && !e.impact() && GunClass.of(e) == GunClass.Kind.ZU23) {
         VehicleParticleClient.aircraftEffect(e);
      } else if (!e.flight() && !e.impact()) {
         CameraShakeClient.effect(e);
         muzzle(e);
      } else {
         VehicleParticleClient.aircraftEffect(e);
         if (e.impact()) {
            water(e);
         }
      }
   }

   private static void muzzle(MountedWeapons.Effect e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         boolean cannon = true;
         long side = 0L;

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Su25Entity a && a.getUUID().equals(e.vehicle())) {
               BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
               if (root != null) {
                  Vec3 local = root.rotation().conjugate().rotate(e.muzzle().subtract(root.position()));
                  cannon = Math.abs(local.x()) < 1.2;
                  side = Math.round(local.x());
               }
               break;
            }
         }

         Su25BuffetClient.recoil(e.vehicle(), cannon ? 0.5 : 0.2);
         long now = mc.level.getGameTime();
         String key = e.vehicle() + ":" + side;
         Long last = MUZZLES.get(key);
         if (last == null || last != now) {
            if (MUZZLES.size() > 64) {
               MUZZLES.clear();
            }

            MUZZLES.put(key, now);
            muzzles++;
            VehicleParticleClient.weaponFx(
               "ivf_gun_muzzle",
               e.muzzle(),
               QmpTowFlight.facing(e.direction()),
               e.velocity().multiply(0.05),
               cannon ? 1.0 : 0.7,
               null,
               null,
               Map.of(),
               0,
               false
            );
         }
      }
   }

   private static void water(MountedWeapons.Effect e) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null && e.hit() != null && e.direction() != null) {
         Vec3 d = e.direction().length() < 1.0E-6 ? Vec3.Z : e.direction().normalized();
         Vec3 hit = e.hit();
         Vec3 from = hit.subtract(d.multiply(48.0));
         BlockHitResult result = level.clip(new ClipContext(mc(from), mc(hit.add(d.multiply(0.1))), Block.COLLIDER, Fluid.ANY, null));
         if (result.getType() == Type.BLOCK && level.getFluidState(result.getBlockPos()).is(FluidTags.WATER)) {
            net.minecraft.world.phys.Vec3 at = result.getLocation();
            splashes++;
            VehicleParticleClient.weaponFx(
               "ivf_gun_splash",
               new Vec3(at.x, at.y, at.z),
               Quat.IDENTITY,
               Vec3.ZERO,
               e.explosive() ? 1.25 : 1.0,
               Vec3.Y,
               result.getBlockPos(),
               Map.of(),
               0,
               false
            );
            VehicleParticleClient.ripple(at.x, at.y + 0.02, at.z, 0.08);
         }
      }
   }

   public static void burst(AircraftWeaponNetwork.BlastFx fx, int late) {
      if (drawnThisTick < 2 && QUEUE.isEmpty()) {
         draw(fx, late);
      } else if (QUEUE.size() < 64) {
         QUEUE.add(new AircraftWeaponsClient.Pending(fx, late));
      }
   }

   public static void burst(AircraftWeaponNetwork.BlastFx fx) {
      burst(fx, 0);
   }

   private static void draw(AircraftWeaponNetwork.BlastFx fx, int late) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         drawnThisTick++;
         bursts++;
         if (late > 0) {
            lateBursts++;
         }

         WeaponFx.Warhead look = WeaponFx.Warhead.byId(fx.warhead());
         double s = fx.scale();
         Vec3 p = fx.point();
         double kg = look.kg > 0.0 ? look.kg : 100.0 * Math.pow(Math.max(0.05, s), 2.7777777777777777);
         BlastClient.Kind kind = look == WeaponFx.Warhead.HELLFIRE ? BlastClient.Kind.HEAT : BlastClient.Kind.HE;
         int made = VehicleParticleClient.landmark(() -> BlastClient.at(kind, kg, p, fx.ground() ? Vec3.Y : null, fx.buried(), late));
         particles += made;
         if (late == 0) {
            lit(p, s, fx.ground());
         }
      }
   }

   private static void lit(Vec3 p, double s, boolean ground) {
      if (!(s < 0.8)) {
         Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
         net.minecraft.world.phys.Vec3 at = camera.getPosition();
         net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(p.x() - at.x, p.y() - at.y, p.z() - at.z);
         double d = to.length();
         double range = 260.0 * Math.sqrt(s);
         if (!(d >= range)) {
            net.minecraft.world.phys.Vec3 look = new net.minecraft.world.phys.Vec3(camera.getLookVector());
            double facing = d < 1.0 ? 1.0 : Math.max(0.0, (to.dot(look) / d + 0.3) / 1.3);
            double f = 1.0 - d / range;
            flash = Math.max(flash, Math.min(0.75, 0.45 * Math.sqrt(s)) * f * f * facing * (ground ? 1.0 : 0.8));
         }
      }
   }

   static void heard(VehicleAcoustics.Kind kind, double distance) {
      double degrees;
      double range;
      switch (kind) {
         case BLAST_HEAVY:
            degrees = 4.0;
            range = 520.0;
            break;
         case BLAST_MEDIUM:
            degrees = 2.8;
            range = 360.0;
            break;
         case BLAST_AIR:
            degrees = 1.6;
            range = 420.0;
            break;
         case BLAST_SMALL:
         case BLAST_SHELL:
         case BLAST_TANK:
            return;
         default:
            degrees = 1.3;
            range = 160.0;
      }

      if (!(distance >= range)) {
         double f = 1.0 - distance / range;
         CameraShakeClient.push(Math.min(1.6, degrees * 0.35) * f * f);
      }
   }

   static void flares(AircraftWeaponNetwork.Flares f) {
      List<Vec3> points = f.points();
      int n = points.size();
      Vec3 v = f.velocity();
      Vec3 side = new Vec3(-v.z(), 0.0, v.x());
      side = side.length() < 1.0E-6 ? Vec3.X : side.normalized();
      Random rnd = new Random(f.entity() * 31L + points.hashCode());

      for (int i = 0; i < n; i++) {
         double fan = n < 2 ? 0.0 : (i / (n - 1.0) - 0.5) * 2.0;
         Vec3 out = side.multiply(fan * 6.0 + rnd.nextGaussian()).add(new Vec3(0.0, -2.0 - rnd.nextDouble() * 3.0, 0.0));
         FLARES.add(new AircraftWeaponsClient.Flare(rnd.nextLong(), points.get(i), v.add(out)));
      }

      while (FLARES.size() > 96) {
         FLARES.remove(0);
      }
   }

   private static net.minecraft.world.phys.Vec3 mc(Vec3 v) {
      return new net.minecraft.world.phys.Vec3(v.x(), v.y(), v.z());
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Events {
      @SubscribeEvent
      public static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
               AircraftWeaponsClient.FLARES.clear();
               AircraftWeaponsClient.STATUS.clear();
               AircraftWeaponsClient.QUEUE.clear();
               AircraftWeaponsClient.LAUNCHES.clear();
               AircraftWeaponsClient.VISUALS.clear();
               AircraftWeaponsClient.MUZZLES.clear();
               AircraftWeaponsClient.flash = 0.0;
            } else if (!mc.isPaused()) {
               AircraftWeaponsClient.drawnThisTick = 0;

               while (AircraftWeaponsClient.drawnThisTick < 2 && !AircraftWeaponsClient.QUEUE.isEmpty()) {
                  AircraftWeaponsClient.Pending next = AircraftWeaponsClient.QUEUE.poll();
                  AircraftWeaponsClient.draw(next.fx(), next.late());
               }

               AircraftWeaponsClient.flash *= 0.55;
               if (AircraftWeaponsClient.flash < 0.01) {
                  AircraftWeaponsClient.flash = 0.0;
               }

               Iterator<AircraftWeaponsClient.Flare> it = AircraftWeaponsClient.FLARES.iterator();

               while (it.hasNext()) {
                  AircraftWeaponsClient.Flare f = it.next();
                  f.velocity = f.velocity.multiply(0.94).add(new Vec3(0.0, -0.49050000000000005, 0.0));
                  f.position = f.position.add(f.velocity.multiply(0.05));
                  if (++f.age > LaunchedWeapons.FLARE_LIFE) {
                     it.remove();
                  } else {
                     double burn = Math.min(1.0, (LaunchedWeapons.FLARE_LIFE - f.age) / 15.0);
                     VehicleParticleClient.weaponTrail(f.key, "ivf_flare", f.position, Quat.IDENTITY, f.velocity.multiply(0.05), 0.4 + 0.6 * burn, Map.of());
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void overlay(Post event) {
         if (!(AircraftWeaponsClient.flash <= 0.01)) {
            GuiGraphics g = event.getGuiGraphics();
            int a = (int)Math.round(Math.min(1.0, AircraftWeaponsClient.flash) * 255.0);
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 16773590);
         }
      }
   }

   private static final class Flare {
      final long key;
      Vec3 position;
      Vec3 velocity;
      int age;

      Flare(long k, Vec3 p, Vec3 v) {
         this.key = k;
         this.position = p;
         this.velocity = v;
      }
   }

   private record Pending(AircraftWeaponNetwork.BlastFx fx, int late) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         event.enqueueWork(() -> {
            AircraftWeaponNetwork.effectsReceiver = e -> ProjectileClient.schedule(e.effect(), AircraftWeaponsClient::effect);
            AircraftWeaponNetwork.projectileReceiver = f -> ProjectileClient.receiveAircraft(f, AircraftWeaponsClient.VISUALS.getOrDefault(f.id(), 0));
            AircraftWeaponNetwork.blastReceiver = fx -> {
               if (fx.clock() != null) {
                  ProjectileClient.at(fx.clock(), fx.step(), () -> AircraftWeaponsClient.burst(fx, 0));
               } else {
                  AircraftWeaponsClient.burst(fx, 0);
               }
            };
            AircraftWeaponNetwork.lateBlastReceiver = l -> AircraftWeaponsClient.burst(l.fx(), Math.max(1, l.elapsed()));
            AircraftWeaponNetwork.launchReceiver = l -> {
               AircraftWeaponsClient.LAUNCHES.put(l.projectile(), WeaponFx.Warhead.byId(l.warhead()));
               AircraftWeaponsClient.VISUALS.put(l.projectile(), l.visual());
            };
            AircraftWeaponNetwork.flareReceiver = AircraftWeaponsClient::flares;
            AircraftWeaponNetwork.statusReceiver = s -> {
               AircraftWeaponsClient.STATUS.put(s.entity(), s);

               while (AircraftWeaponsClient.STATUS.size() > 8) {
                  AircraftWeaponsClient.STATUS.remove(AircraftWeaponsClient.STATUS.keySet().iterator().next());
               }
            };
            WeaponFxAudio.arrived = AircraftWeaponsClient::heard;
         });
      }
   }
}
