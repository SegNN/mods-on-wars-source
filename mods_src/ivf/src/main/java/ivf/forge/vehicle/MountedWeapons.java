package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.fire.GroundFires;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LockTargets;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.humvee.BulletRules;
import ivf.humvee.GlassPanes;
import ivf.humvee.GlassState;
import ivf.humvee.GradLaying;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.ModuleRules;
import ivf.humvee.QmpTowFlight;
import ivf.humvee.RocketFlight;
import ivf.humvee.RocketTruck;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.VehicleArmor;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import ivf.render.projectile.ProjectilePath;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "ivf"
)
public final class MountedWeapons {
   public static BiConsumer<HumveeEntity, MountedWeapons.Effect> effects = (vehicle, effect) -> {};
   public static BiConsumer<HumveeEntity, WeaponNetwork.ProjectileFrame> projectiles = (vehicle, frame) -> {};
   public static BiConsumer<Bmp2Entity, MountedWeapons.Effect> trackedEffects = (vehicle, effect) -> {};
   public static BiConsumer<Bmp2Entity, WeaponNetwork.ProjectileFrame> trackedProjectiles = (vehicle, frame) -> {};
   public static BiConsumer<Entity, MountedWeapons.Effect> aircraftEffects = (vehicle, effect) -> {};
   public static BiConsumer<Entity, WeaponNetwork.ProjectileFrame> aircraftProjectiles = (vehicle, frame) -> {};
   private static final Map<ServerLevel, List<MountedWeapons.Round>> ROUNDS = new IdentityHashMap<>();
   private static final Map<ServerLevel, List<MountedWeapons.Cloud>> CLOUDS = new IdentityHashMap<>();
   private static final int MAX_ROUNDS = 512;
   private static final int MAX_CLOUDS = 64;
   private static final GunLaying.Lay SERVER_LAY = new GunLaying.Lay();
   static final double SETTLE_DEGREES = 8.0;
   public static final double GRAVITY = 9.81;
   public static final double MAX_RANGE = 768.0;
   public static final int MAX_TICKS = 160;
   private static long projectileSequence;
   public static final float TOS_POWER = 12.0F;
   private static final double ROCKET_PUSH = 0.012;
   public static final MountedWeapons.AircraftGun M197_HE = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.MK19,
      new HumveeWeaponSystem.Spec(
         750,
         20,
         1.0,
         1030.0,
         42.0F,
         1.15F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.102, 20.0, 1030.0, 4.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final MountedWeapons.AircraftGun GSH30_HE = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.MK19,
      new HumveeWeaponSystem.Spec(
         250,
         20,
         1.0,
         870.0,
         90.0F,
         2.5F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.39, 30.0, 870.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final MountedWeapons.AircraftGun GSH30_AP = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.DSHK,
      new HumveeWeaponSystem.Spec(
         250,
         20,
         1.0,
         870.0,
         90.0F,
         0.0F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.4, 30.0, 870.0, 50.0, ArmorBallistics.Kind.KINETIC)
   );
   public static final MountedWeapons.AircraftGun GSH23_HE = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.MK19,
      new HumveeWeaponSystem.Spec(
         260,
         20,
         1.0,
         715.0,
         60.0F,
         1.6F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.18, 23.0, 715.0, 6.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final MountedWeapons.AircraftGun GSH23_AP = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.DSHK,
      new HumveeWeaponSystem.Spec(
         260,
         20,
         1.0,
         715.0,
         60.0F,
         0.0F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.19, 23.0, 715.0, 25.0, ArmorBallistics.Kind.KINETIC)
   );
   public static final MountedWeapons.AircraftGun ZU23_HE = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.MK19,
      new HumveeWeaponSystem.Spec(
         50,
         20,
         1.0,
         980.0,
         60.0F,
         1.6F,
         -180.0F,
         180.0F,
         -5.0F,
         85.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.188, 23.0, 980.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final MountedWeapons.AircraftGun ZU23_AP = new MountedWeapons.AircraftGun(
      HumveeWeaponSystem.Weapon.DSHK,
      new HumveeWeaponSystem.Spec(
         50,
         20,
         1.0,
         970.0,
         60.0F,
         0.0F,
         -180.0F,
         180.0F,
         -5.0F,
         85.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(0.19, 23.0, 970.0, 25.0, ArmorBallistics.Kind.KINETIC)
   );
   public static final double ZU23_PROXIMITY = 1.5;
   public static final int LOB_TICKS = 900;
   public static final HumveeWeaponSystem.Weapon MORTAR_SLOT = HumveeWeaponSystem.Weapon.S60_HE;
   public static final MountedWeapons.AircraftGun MORTAR_82 = new MountedWeapons.AircraftGun(
      MORTAR_SLOT,
      new HumveeWeaponSystem.Spec(
         1,
         0,
         1.0,
         108.5,
         100.0F,
         3.5F,
         -180.0F,
         180.0F,
         45.0F,
         85.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(3.1, 82.0, 108.5, 20.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final MountedWeapons.AircraftGun MORTAR_120 = new MountedWeapons.AircraftGun(
      MORTAR_SLOT,
      new HumveeWeaponSystem.Spec(
         1,
         0,
         1.0,
         153.0,
         150.0F,
         5.0F,
         -180.0F,
         180.0F,
         45.0F,
         80.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      ),
      new ArmorBallistics.Projectile(16.0, 120.0, 153.0, 30.0, ArmorBallistics.Kind.EXPLOSIVE)
   );
   public static final double MORTAR_82_REACH = 25.0;
   public static final double MORTAR_82_FRAGMENTS = 70.0;
   public static final double MORTAR_120_REACH = 42.0;
   public static final double MORTAR_120_FRAGMENTS = 120.0;
   public static final double LOB_SPAN = 2.0;
   static final float MORTAR_120_BLOCKS = 3.5F;
   static final float MORTAR_82_BLOCKS = 1.5F;
   static final float TOS_BLOCKS = 6.0F;
   static final float GRAD_BLOCKS = 2.5F;
   public static final double MORTAR_SPEED_SPREAD = 0.003;
   private static final int DROP_TICKS = 70;
   static final double WHISTLE_LEAD = 1.6;
   static final double ROCKET_WHISTLE_LEAD = 1.8;
   static final double SHELL_WHISTLE_CALIBRE = 57.0;
   static final double SHELL_WHISTLE_RANGE = 300.0;
   static final double SHELL_WHISTLE_DIVE = 0.34;
   public static final double KONKURS_MM = 600.0;
   static final ArmorBallistics.Projectile KONKURS = new ArmorBallistics.Projectile(0.12, 135.0, 65.0, 600.0, ArmorBallistics.Kind.HEAT);
   public static final double KOBRA_MM = 600.0;
   public static final double KOMBAT_MM = 750.0;
   static final ArmorBallistics.Projectile KOBRA_WARHEAD = new ArmorBallistics.Projectile(0.12, 125.0, 65.0, 600.0, ArmorBallistics.Kind.HEAT);
   static final ArmorBallistics.Projectile KOMBAT_WARHEAD = new ArmorBallistics.Projectile(0.12, 125.0, 65.0, 750.0, ArmorBallistics.Kind.HEAT);
   public static final double ARKAN_MM = 750.0;
   public static final double KORNET_MM = 850.0;
   static final ArmorBallistics.Projectile ARKAN_WARHEAD = new ArmorBallistics.Projectile(0.12, 100.0, 65.0, 750.0, ArmorBallistics.Kind.HEAT);
   static final ArmorBallistics.Projectile KORNET_WARHEAD = new ArmorBallistics.Projectile(0.12, 152.0, 65.0, 850.0, ArmorBallistics.Kind.HEAT);
   public static final double AP_30MM_MM = 55.0;
   public static final double HE_BURST_MM = 8.0;
   public static final double AP_30MM_SPEED = 970.0;
   public static final double HE_30MM_SPEED = 960.0;
   public static final double PKT_SPEED = 855.0;
   public static final double APFSDS_125_SPEED = 1785.0;
   public static final double HEAT_125_SPEED = 905.0;
   public static final double HE_125_SPEED = 850.0;
   public static final double APFSDS_120_SPEED = 1555.0;
   public static final double MPAT_120_SPEED = 1410.0;
   public static final double AP_25_SPEED = 1420.0;
   public static final double HE_25_SPEED = 1100.0;
   public static final double NSVT_SPEED = 845.0;
   public static final double M2HB_SPEED = 890.0;
   public static final double M240_SPEED = 853.0;
   public static final double APFSDS_125_MM = 420.0;
   public static final double HEAT_125_MM = 550.0;
   public static final double APFSDS_120_MM = 750.0;
   public static final double MPAT_120_MM = 600.0;
   public static final double AP_25_MM = 100.0;
   public static final double DM53_SPEED = 1750.0;
   public static final double DM12_SPEED = 1140.0;
   public static final double DM11_SPEED = 1015.0;
   public static final double DM53_MM = 750.0;
   public static final double DM12_MM = 550.0;
   public static final double OF_100_SPEED = 250.0;
   public static final double VOG17_SPEED = 185.0;
   public static final double AP_35_SPEED = 1400.0;
   public static final double HE_35_SPEED = 1050.0;
   public static final double AP_35_MM = 140.0;
   public static final double OFL_120_SPEED = 1740.0;
   public static final double OFL_120_MM = 690.0;
   public static final double OECC_120_SPEED = 1100.0;
   public static final double OECC_120_MM = 450.0;
   public static final double OE_120_SPEED = 1050.0;
   public static final double ANF1_SPEED = 830.0;
   public static Consumer<MountedWeapons.VehicleHit> vehicleHits = hit -> {};
   private static final GradLaying GRAD_LAY = new GradLaying();
   private static final GradLaying HIMARS_LAY = new GradLaying(RocketTruck.HIMARS);
   private static Method taczBox;
   private static boolean taczBoxResolved;
   static final double SEEN_REACH = 3.0;
   private static final double TURRET_JET = 0.6;
   public static final Map<String, ArmorBallistics.Projectile> TACZ_WARHEADS = Map.of(
      "tacz:rpg_rocket", new ArmorBallistics.Projectile(0.12, 105.0, 65.0, 500.0, ArmorBallistics.Kind.HEAT)
   );
   static final double TACZ_ROCKET_SPEED = 300.0;
   private static Method taczAmmo;
   private static boolean taczAmmoResolved;
   public static Function<Entity, String> ammoOf = MountedWeapons::taczAmmoId;
   public static final double GLASS_CARRY = 0.85;
   public static final double GLASS_RANGE = 4.5;
   private static Method gunDamage;
   private static boolean gunDamageResolved;

   public static double trackedSpeed(Bmp2Weapons.Ammo ammo) {
      return ammo == Bmp2Weapons.Ammo.SMOKE ? 0.0 : trackedLoad(ammo).spec().velocity();
   }

   private static double bore(ArmorBallistics.Projectile p) {
      return p.kind() == ArmorBallistics.Kind.KINETIC && !(p.massKg() < 3.0) ? (p.massKg() < 4.0 ? 125.0 : 120.0) : p.diameterMm();
   }

   private MountedWeapons() {
   }

   private static long step(Entity vehicle) {
      VehicleWorld world = VehicleWorld.find(vehicle.level());
      return world == null ? 0L : world.physics().stepIndex();
   }

   private static void effect(MountedWeapons.Round round, MountedWeapons.Effect effect) {
      emit(round.vehicle, effect.at(round.launch));
   }

   private static void effect(MountedWeapons.Cloud cloud, MountedWeapons.Effect effect) {
      emit(cloud.vehicle, effect.at(cloud.launch));
   }

   private static WeaponNetwork.ProjectileFrame frame(MountedWeapons.Round round, int age, ProjectilePath path) {
      return new WeaponNetwork.ProjectileFrame(round.vehicle.getUUID(), round.id, round.shot.weapon().ordinal(), age, round.launch, path);
   }

   private static WeaponNetwork.ProjectileFrame frame(MountedWeapons.Cloud cloud, int age, ProjectilePath path) {
      return new WeaponNetwork.ProjectileFrame(cloud.vehicle.getUUID(), cloud.id, HumveeWeaponSystem.Weapon.SMOKE.ordinal(), age, cloud.launch, path);
   }

   private static void ended(MountedWeapons.Round round, int age) {
      if (age > 0 && age <= 2000) {
         emit(round.vehicle, frame(round, age, new ProjectilePath(List.of(new ProjectilePath.Node(0.0, round.position, round.velocity)), false)));
      }
   }

   private static void ended(MountedWeapons.Cloud cloud, int age) {
      if (!cloud.landed && age > 0 && age <= 2000) {
         emit(cloud.vehicle, frame(cloud, age, new ProjectilePath(List.of(new ProjectilePath.Node(0.0, cloud.position, cloud.velocity)), false)));
      }
   }

   private static void evicted(MountedWeapons.Round round) {
      ended(round, round.age + 1);
   }

   private static void evicted(MountedWeapons.Cloud cloud) {
      ended(cloud, cloud.age + 1);
   }

   private static void emit(Entity vehicle, MountedWeapons.Effect effect) {
      if (vehicle instanceof HumveeEntity h) {
         effects.accept(h, effect);
      } else if (vehicle instanceof Bmp2Entity b) {
         trackedEffects.accept(b, effect);
      } else if (vehicle instanceof AircraftEntity || vehicle instanceof Zu23Entity || vehicle instanceof TowedGunEntity) {
         aircraftEffects.accept(vehicle, effect);
      }
   }

   private static void emit(Entity vehicle, WeaponNetwork.ProjectileFrame frame) {
      if (vehicle instanceof HumveeEntity h) {
         projectiles.accept(h, frame);
      } else if (vehicle instanceof Bmp2Entity b) {
         trackedProjectiles.accept(b, frame);
      } else if (vehicle instanceof AircraftEntity || vehicle instanceof Zu23Entity || vehicle instanceof TowedGunEntity) {
         aircraftProjectiles.accept(vehicle, frame);
      }
   }

   public static boolean fireTracked(Bmp2Entity vehicle, LivingEntity operator) {
      return fireTracked(vehicle, operator, Bmp2Weapons.Ammo.AP);
   }

   public static boolean fireTracked(Bmp2Entity vehicle, LivingEntity operator, Bmp2Weapons.Ammo ammo) {
      if (vehicle.level() instanceof ServerLevel level
         && operator != null
         && operator.isAlive()
         && operator.getVehicle() == vehicle
         && vehicle.seat(operator) == vehicle.gunnerSeat()) {
         PhysicsWorld world = vehicle.assembly().owner().physics();
         if (ammo == Bmp2Weapons.Ammo.SMOKE) {
            trackedSmoke(level, vehicle, world.state(vehicle.rig().turret()));
            return true;
         } else if (ammo.group == Bmp2Weapons.Group.MISSILE) {
            return trackedMissile(level, vehicle, operator, ammo);
         } else if (ammo.group == Bmp2Weapons.Group.ROCKET) {
            return trackedRocket(level, vehicle, operator, ammo);
         } else {
            BodyState gun = world.state(vehicle.rig().barrel());
            boolean pkt = ammo.group == Bmp2Weapons.Group.COAX;
            TrackedSpec.Turret turret = vehicle.spec().turret();
            ivf.physics.math.Vec3 origin = vehicle.turretMuzzle(ammo)
               ? world.state(vehicle.rig().turret()).worldPoint(vehicle.boreMuzzle(ammo))
               : gun.worldPoint(vehicle.boreMuzzle(ammo).subtract(turret.pivot()));
            ivf.physics.math.Vec3 direction = gun.rotation().rotate(ivf.physics.math.Vec3.Z);
            if (ammo.group == Bmp2Weapons.Group.CANNON) {
               vehicle.rig().recoil(origin, direction);
            }

            double spread = pkt ? 0.0025 : (ammo == Bmp2Weapons.Ammo.AGS30 ? 0.004 : 0.00175);
            direction = direction.add(
                  new ivf.physics.math.Vec3(level.random.nextGaussian() * spread, level.random.nextGaussian() * spread, level.random.nextGaussian() * spread)
               )
               .normalized();
            ivf.physics.math.Vec3 inherited = gun.pointVelocity(origin);
            MountedWeapons.TrackedLoad load = trackedLoad(ammo);
            HumveeWeaponSystem.Weapon weapon = load.weapon();
            HumveeWeaponSystem.Spec spec = load.spec();
            MountedWeapons.Round round = new MountedWeapons.Round(
               vehicle,
               operator,
               null,
               new HumveeWeaponSystem.Shot(weapon, spec, 0.0F, 0.0F, 0L),
               origin,
               direction.multiply(spec.velocity()).add(inherited),
               gun.rotation(),
               load.profile()
            );
            List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
            if (rounds.size() >= 512) {
               evicted(rounds.remove(0));
            }

            rounds.add(round);
            effect(
               round,
               new MountedWeapons.Effect(
                  vehicle.getUUID(), weapon.ordinal(), origin, direction, inherited, null, false, false, round.id, 0, null, -1, 0, false, 3
               )
            );
            if (pkt) {
               VehicleAudioNetwork.emit(
                  level,
                  VehicleAcoustics.Kind.M2,
                  origin,
                  (ammo == Bmp2Weapons.Ammo.M2_COAX ? 1.0F : 1.18F) + level.random.nextFloat() * 0.06F,
                  vehicle.getUUID(),
                  round.launch
               );
            } else if (ammo == Bmp2Weapons.Ammo.AP || ammo == Bmp2Weapons.Ammo.HE) {
               VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.BMP2_CANNON, origin, 1.0F, vehicle.getUUID(), round.launch);
            } else if (ammo == Bmp2Weapons.Ammo.AP_2A72 || ammo == Bmp2Weapons.Ammo.HE_2A72) {
               VehicleAudioNetwork.emit(
                  level, VehicleAcoustics.Kind.BMP2_CANNON, origin, 0.94F + level.random.nextFloat() * 0.06F, vehicle.getUUID(), round.launch
               );
            } else if (ammo == Bmp2Weapons.Ammo.AGS30) {
               VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.MK19, origin, 1.12F + level.random.nextFloat() * 0.06F, vehicle.getUUID(), round.launch);
            } else if (ammo == Bmp2Weapons.Ammo.OF_100) {
               VehicleAudioNetwork.emit(
                  level, VehicleAcoustics.Kind.T72_CANNON, origin, 1.1F + level.random.nextFloat() * 0.06F, vehicle.getUUID(), round.launch
               );
            } else {
               boolean bushmaster = ammo == Bmp2Weapons.Ammo.AP_25
                  || ammo == Bmp2Weapons.Ammo.HE_25
                  || ammo == Bmp2Weapons.Ammo.AP_35
                  || ammo == Bmp2Weapons.Ammo.HE_35;
               boolean nato = ammo == Bmp2Weapons.Ammo.APFSDS_120
                  || ammo == Bmp2Weapons.Ammo.HEAT_120
                  || ammo == Bmp2Weapons.Ammo.DM53
                  || ammo == Bmp2Weapons.Ammo.DM12
                  || ammo == Bmp2Weapons.Ammo.DM11
                  || ammo == Bmp2Weapons.Ammo.OFL_120
                  || ammo == Bmp2Weapons.Ammo.OECC_120
                  || ammo == Bmp2Weapons.Ammo.OE_120;
               VehicleAudioNetwork.emit(
                  level,
                  bushmaster ? VehicleAcoustics.Kind.BRADLEY_CANNON : (nato ? VehicleAcoustics.Kind.ABRAMS_CANNON : VehicleAcoustics.Kind.T72_CANNON),
                  origin,
                  (ammo != Bmp2Weapons.Ammo.AP_35 && ammo != Bmp2Weapons.Ammo.HE_35 ? 0.96F : 0.84F) + level.random.nextFloat() * 0.08F,
                  vehicle.getUUID(),
                  round.launch
               );
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean trackedRocket(ServerLevel level, Bmp2Entity vehicle, LivingEntity operator, Bmp2Weapons.Ammo ammo) {
      PhysicsWorld world = vehicle.assembly().owner().physics();
      BodyState gun = world.state(vehicle.rig().barrel());
      TrackedSpec.Turret turret = vehicle.spec().turret();
      ivf.physics.math.Vec3 origin = gun.worldPoint(vehicle.boreMuzzle(ammo).subtract(turret.pivot()));
      double half = Math.toRadians(0.375);
      ivf.physics.math.Vec3 direction = gun.rotation()
         .rotate(
            new ivf.physics.math.Vec3(Math.tan((level.random.nextDouble() * 2.0 - 1.0) * half), Math.tan((level.random.nextDouble() * 2.0 - 1.0) * half), 1.0)
               .normalized()
         );
      ivf.physics.math.Vec3 inherited = gun.pointVelocity(origin);
      MountedWeapons.TrackedLoad load = trackedLoad(ammo);
      MountedWeapons.Round round = new MountedWeapons.Round(
         vehicle,
         operator,
         null,
         new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
         origin,
         direction.multiply(RocketFlight.TOS.launchSpeed).add(inherited),
         gun.rotation(),
         load.profile()
      );
      round.flight = RocketFlight.TOS;
      round.push = 1.0 + level.random.nextGaussian() * 0.012;
      List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
      if (rounds.size() >= 512) {
         evicted(rounds.remove(0));
      }

      rounds.add(round);
      effect(
         round,
         new MountedWeapons.Effect(
            vehicle.getUUID(), load.weapon().ordinal(), origin, direction, inherited, null, false, false, round.id, 0, null, -1, 0, false, 3
         )
      );
      VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.TOS_LAUNCH, origin, 0.94F + level.random.nextFloat() * 0.12F, vehicle.getUUID(), round.launch);
      return true;
   }

   public static boolean fireRoof(Bmp2Entity vehicle, LivingEntity operator, int gun, double yaw, double elevation) {
      TrackedSpec spec = vehicle.spec();
      if (vehicle.level() instanceof ServerLevel level
         && operator != null
         && operator.isAlive()
         && operator.getVehicle() == vehicle
         && gun >= 0
         && gun < spec.roofGuns().size()) {
         TrackedSpec.RoofGun roof = spec.roofGuns().get(gun);
         if (vehicle.seat(operator) != roof.seat()) {
            return false;
         } else {
            Bmp2Weapons.Ammo ammo = vehicle.weapons().roof().get(gun);
            BodyState turret = vehicle.assembly().owner().physics().state(vehicle.rig().turret());
            Quat lay = Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.toRadians(yaw))
               .multiply(Quat.axisAngle(ivf.physics.math.Vec3.X, Math.toRadians(-elevation)));
            ivf.physics.math.Vec3 pivot = turret.worldPoint(roof.pivot());
            ivf.physics.math.Vec3 direction = turret.rotation().multiply(lay).rotate(ivf.physics.math.Vec3.Z);
            ivf.physics.math.Vec3 origin = pivot.add(direction.multiply(roof.muzzle().subtract(roof.pivot()).length()));
            double spread = 0.003;
            direction = direction.add(
                  new ivf.physics.math.Vec3(level.random.nextGaussian() * spread, level.random.nextGaussian() * spread, level.random.nextGaussian() * spread)
               )
               .normalized();
            ivf.physics.math.Vec3 inherited = turret.pointVelocity(origin);
            MountedWeapons.TrackedLoad load = trackedLoad(ammo);
            MountedWeapons.Round round = new MountedWeapons.Round(
               vehicle,
               operator,
               null,
               new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
               origin,
               direction.multiply(load.spec().velocity()).add(inherited),
               turret.rotation().multiply(lay),
               load.profile()
            );
            List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
            if (rounds.size() >= 512) {
               evicted(rounds.remove(0));
            }

            rounds.add(round);
            effect(
               round,
               new MountedWeapons.Effect(
                  vehicle.getUUID(), load.weapon().ordinal(), origin, direction, inherited, null, false, false, round.id, 0, null, -1, 0, false, 3
               )
            );
            VehicleAudioNetwork.emit(
               level,
               load.weapon() == HumveeWeaponSystem.Weapon.DSHK ? VehicleAcoustics.Kind.DSHK : VehicleAcoustics.Kind.M2,
               origin,
               0.96F + level.random.nextFloat() * 0.08F,
               vehicle.getUUID(),
               round.launch
            );
            return true;
         }
      } else {
         return false;
      }
   }

   public static long fireAircraft(
      Entity aircraft,
      LivingEntity shooter,
      MountedWeapons.AircraftGun gun,
      ivf.physics.math.Vec3 origin,
      ivf.physics.math.Vec3 direction,
      ivf.physics.math.Vec3 inherited,
      double spread,
      VehicleAcoustics.Kind sound,
      float pitch
   ) {
      if (aircraft.level() instanceof ServerLevel level && aircraft instanceof AircraftEntity) {
         ivf.physics.math.Vec3 d = direction.add(
               new ivf.physics.math.Vec3(level.random.nextGaussian() * spread, level.random.nextGaussian() * spread, level.random.nextGaussian() * spread)
            )
            .normalized();
         MountedWeapons.Round round = new MountedWeapons.Round(
            aircraft,
            shooter,
            null,
            new HumveeWeaponSystem.Shot(gun.weapon(), gun.spec(), 0.0F, 0.0F, 0L),
            origin,
            d.multiply(gun.spec().velocity()).add(inherited),
            QmpTowFlight.facing(d),
            gun.profile()
         );
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         effect(
            round,
            new MountedWeapons.Effect(aircraft.getUUID(), gun.weapon().ordinal(), origin, d, inherited, null, false, false, round.id, 0, null, -1, 0, false, 3)
         );
         if (sound != null) {
            VehicleAudioNetwork.emit(level, sound, origin, pitch, aircraft.getUUID(), round.launch);
         }

         return round.id;
      } else {
         return -1L;
      }
   }

   public static long fireZu23(
      Entity gun, LivingEntity gunner, boolean he, ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction, double spread, float pitch
   ) {
      if (gun.level() instanceof ServerLevel level && gun instanceof Zu23Entity) {
         MountedWeapons.AircraftGun load = he ? ZU23_HE : ZU23_AP;
         ivf.physics.math.Vec3 d = direction.add(
               new ivf.physics.math.Vec3(level.random.nextGaussian() * spread, level.random.nextGaussian() * spread, level.random.nextGaussian() * spread)
            )
            .normalized();
         MountedWeapons.Round round = new MountedWeapons.Round(
            gun,
            gunner,
            null,
            new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
            origin,
            d.multiply(load.spec().velocity()),
            QmpTowFlight.facing(d),
            load.profile()
         );
         if (he) {
            round.proximity = 1.5;
            round.airburst = true;
         }

         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         effect(
            round,
            new MountedWeapons.Effect(
               gun.getUUID(), load.weapon().ordinal(), origin, d, ivf.physics.math.Vec3.ZERO, null, false, false, round.id, 0, null, -1, 0, false, 3
            )
         );
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.ZU23, origin, pitch, gun.getUUID(), round.launch);
         return round.id;
      } else {
         return -1L;
      }
   }

   private static void airburst(ServerLevel level, MountedWeapons.Round round) {
      MountedWeapons.Contact contact = new MountedWeapons.Contact(
         0.0,
         round.position,
         round.velocity.lengthSquared() > 1.0E-12 ? round.velocity.normalized().multiply(-1.0) : ivf.physics.math.Vec3.Y,
         null,
         null,
         Set.of(),
         null,
         -1,
         null,
         0.0
      );
      explode(level, round, contact);
      effect(
         round,
         new MountedWeapons.Effect(
            round.vehicle.getUUID(),
            round.shot.weapon().ordinal(),
            round.position,
            round.velocity.normalized(),
            round.velocity,
            round.position,
            true,
            true,
            round.id,
            round.age,
            ivf.physics.math.Vec3.Y,
            -1,
            0,
            false
         )
      );
   }

   public static double mortarFragments(boolean heavy, double distance) {
      double reach = heavy ? 42.0 : 25.0;
      double k = Math.max(0.0, 1.0 - distance / reach);
      return (heavy ? 120.0 : 70.0) * k * k;
   }

   public static long fireMortar(
      Entity mortar, LivingEntity gunner, boolean heavy, double speed, ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction, double spread
   ) {
      if (mortar.level() instanceof ServerLevel level && mortar instanceof TowedGunEntity) {
         MountedWeapons.AircraftGun load = heavy ? MORTAR_120 : MORTAR_82;
         ivf.physics.math.Vec3 d = direction.add(
               new ivf.physics.math.Vec3(level.random.nextGaussian() * spread, level.random.nextGaussian() * spread, level.random.nextGaussian() * spread)
            )
            .normalized();
         double v = speed * (1.0 + level.random.nextGaussian() * 0.003);
         MountedWeapons.Round round = new MountedWeapons.Round(
            mortar,
            gunner,
            null,
            new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
            origin,
            d.multiply(v),
            QmpTowFlight.facing(d),
            load.profile()
         );
         round.lob = true;
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         effect(
            round,
            new MountedWeapons.Effect(
               mortar.getUUID(), load.weapon().ordinal(), origin, d, ivf.physics.math.Vec3.ZERO, null, false, false, round.id, 0, null, -1, 0, false, 3
            )
         );
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.MORTAR, origin, 0.96F + level.random.nextFloat() * 0.08F, mortar.getUUID(), round.launch);
         return round.id;
      } else {
         return -1L;
      }
   }

   public static long dropBomb(ServerLevel level, LivingEntity gunner, boolean heavy, ivf.physics.math.Vec3 target) {
      TowedGunEntity mortar = (TowedGunEntity)((EntityType)(heavy ? LauncherRegistry.MORTAR_2B11_ENTITY : LauncherRegistry.MORTAR_2B14_ENTITY).get())
         .create(level);
      if (mortar == null) {
         return -1L;
      } else {
         mortar.setPos(target.x(), target.y(), target.z());
         mortar.addTag("ivf_called");
         double a = level.random.nextDouble() * Math.PI * 2.0;
         double side = 22.0;
         double vy = -60.0;
         double down = 0.0;

         for (int k = 1; k <= 70; k++) {
            down += (vy - 0.49050000000000005 * k) / 20.0;
         }

         ivf.physics.math.Vec3 v = new ivf.physics.math.Vec3(Math.cos(a) * side, vy, Math.sin(a) * side);
         ivf.physics.math.Vec3 origin = target.subtract(new ivf.physics.math.Vec3(v.x() * 70.0 / 20.0, down, v.z() * 70.0 / 20.0));
         MountedWeapons.AircraftGun load = heavy ? MORTAR_120 : MORTAR_82;
         MountedWeapons.Round round = new MountedWeapons.Round(
            mortar,
            gunner,
            null,
            new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
            origin,
            v,
            QmpTowFlight.facing(v.normalized()),
            load.profile()
         );
         round.lob = true;
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         return round.id;
      }
   }

   public static double lobRange(double speed, double elevation, double height) {
      double r = Math.toRadians(elevation);
      double vx = speed * Math.cos(r);
      double vy = speed * Math.sin(r);
      double x = 0.0;
      double y = height;

      for (int tick = 0; tick < 900; tick++) {
         vy -= 0.49050000000000005;

         for (int sub = 0; sub < 4; sub++) {
            double next = y + vy / 80.0;
            if (next <= 0.0 && vy < 0.0) {
               return x + vx / 80.0 * (y / (y - next));
            }

            y = next;
            x += vx / 80.0;
         }
      }

      return x;
   }

   public static long fireTripodTow(Entity tripod, LivingEntity gunner, ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction) {
      if (tripod.level() instanceof ServerLevel level && tripod instanceof TowedGunEntity) {
         HumveeWeaponSystem.Spec spec = HumveeWeaponSystem.forVariant(HumveeVariant.M1036_TOW).spec(HumveeWeaponSystem.Weapon.TOW);
         MountedWeapons.Round round = new MountedWeapons.Round(
            tripod,
            gunner,
            null,
            new HumveeWeaponSystem.Shot(HumveeWeaponSystem.Weapon.TOW, spec, 0.0F, 0.0F, 0L),
            origin,
            direction.multiply(spec.velocity()),
            QmpTowFlight.facing(direction),
            BallisticDamage.profile(HumveeWeaponSystem.Weapon.TOW)
         );
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         effect(
            round,
            new MountedWeapons.Effect(
               tripod.getUUID(),
               HumveeWeaponSystem.Weapon.TOW.ordinal(),
               origin,
               direction,
               ivf.physics.math.Vec3.ZERO,
               null,
               false,
               false,
               round.id,
               0,
               null,
               -1,
               0,
               false,
               3
            )
         );
         VehicleAudioNetwork.emit(
            level, VehicleAcoustics.Kind.forSound("weapon_tow"), origin, 0.96F + level.random.nextFloat() * 0.08F, tripod.getUUID(), round.launch
         );
         return round.id;
      } else {
         return -1L;
      }
   }

   private static boolean whistles(MountedWeapons.Round round) {
      return round.flight != null
         ? round.age >= 36.0
         : round.profile.diameterMm() >= 57.0
            && round.shot.spec().explosion() > 0.0F
            && round.distance > 300.0
            && -round.velocity.y() > 0.34 * round.velocity.length();
   }

   private static void whistle(ServerLevel level, MountedWeapons.Round round) {
      boolean rocket = round.flight != null;
      VehicleAcoustics.Kind kind = round.lob
         ? VehicleAcoustics.Kind.MORTAR_INCOMING
         : (rocket ? VehicleAcoustics.Kind.ROCKET_INCOMING : VehicleAcoustics.Kind.SHELL_INCOMING);
      double lead = rocket ? 1.8 : 1.6;
      ivf.physics.math.Vec3 end = round.position.add(round.velocity.multiply(lead));
      BlockHitResult hit = new MountedWeapons.LoadedSight(level)
         .clip(new ClipContext(minecraft(round.position), minecraft(end), Block.COLLIDER, Fluid.NONE, (Entity)null));
      if (hit.getType() != Type.MISS) {
         round.whistled = true;
         if (!(ForgeGeometry.physics(hit.getLocation()).subtract(round.position).length() < round.velocity.length() * lead * 0.6)) {
            VehicleAudioNetwork.emit(level, kind, ForgeGeometry.physics(hit.getLocation()), 0.95F + level.random.nextFloat() * 0.1F);
         }
      }
   }

   public static int rounds(ServerLevel level) {
      List<MountedWeapons.Round> rounds = ROUNDS.get(level);
      return rounds == null ? 0 : rounds.size();
   }

   private static boolean trackedMissile(ServerLevel level, Bmp2Entity vehicle, LivingEntity operator, Bmp2Weapons.Ammo ammo) {
      if (ammo != Bmp2Weapons.Ammo.TOW || vehicle.launcherRaised() && !(Math.abs(vehicle.rig().speed()) > 1.4)) {
         PhysicsWorld world = vehicle.assembly().owner().physics();
         BodyState turret = world.state(vehicle.rig().turret());
         BodyState gun = world.state(vehicle.rig().barrel());
         TrackedSpec.Turret mount = vehicle.spec().turret();
         ivf.physics.math.Vec3 origin = mount.launcher() != null ? turret.worldPoint(mount.launcher()) : gun.worldPoint(mount.muzzle().subtract(mount.pivot()));
         ivf.physics.math.Vec3 direction = gun.rotation().rotate(ivf.physics.math.Vec3.Z);
         ivf.physics.math.Vec3 inherited = turret.pointVelocity(origin);
         HumveeWeaponSystem.Spec spec = HumveeWeaponSystem.forVariant(HumveeVariant.M1036_TOW).spec(HumveeWeaponSystem.Weapon.TOW);

         ArmorBallistics.Projectile warhead = switch (ammo) {
            case TOW -> BallisticDamage.profile(HumveeWeaponSystem.Weapon.TOW);
            case KOBRA -> KOBRA_WARHEAD;
            case KOMBAT -> KOMBAT_WARHEAD;
            case ARKAN -> ARKAN_WARHEAD;
            case KORNET -> KORNET_WARHEAD;
            default -> KONKURS;
         };
         MountedWeapons.Round round = new MountedWeapons.Round(
            vehicle,
            operator,
            null,
            new HumveeWeaponSystem.Shot(HumveeWeaponSystem.Weapon.TOW, spec, 0.0F, 0.0F, 0L),
            origin,
            direction.multiply(spec.velocity()).add(inherited),
            QmpTowFlight.facing(direction),
            warhead
         );
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            evicted(rounds.remove(0));
         }

         rounds.add(round);
         effect(
            round,
            new MountedWeapons.Effect(
               vehicle.getUUID(),
               HumveeWeaponSystem.Weapon.TOW.ordinal(),
               origin,
               direction,
               inherited,
               null,
               false,
               false,
               round.id,
               0,
               null,
               -1,
               0,
               false,
               3
            )
         );
         VehicleAudioNetwork.emit(
            level, VehicleAcoustics.Kind.forSound("weapon_tow"), origin, 0.96F + level.random.nextFloat() * 0.08F, vehicle.getUUID(), round.launch
         );
         return true;
      } else {
         if (operator instanceof Player player) {
            player.displayClientMessage(Component.translatable(vehicle.launcherRaised() ? "message.ivf.tow_halt" : "message.ivf.tow_raising"), true);
         }

         return false;
      }
   }

   private static MountedWeapons.TrackedLoad trackedLoad(Bmp2Weapons.Ammo ammo) {
      return switch (ammo) {
         case APFSDS_125 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               14,
               20,
               140.0,
               1785.0,
               200.0F,
               0.0F,
               -180.0F,
               180.0F,
               -6.0F,
               14.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(3.6, 40.0, 1785.0, 420.0, ArmorBallistics.Kind.KINETIC)
         );
         case HEAT_125 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               8,
               20,
               140.0,
               905.0,
               125.0F,
               2.5F,
               -180.0F,
               180.0F,
               -6.0F,
               14.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(19.0, 125.0, 905.0, 550.0, ArmorBallistics.Kind.HEAT)
         );
         case HE_125 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               22,
               20,
               140.0,
               850.0,
               240.0F,
               5.0F,
               -180.0F,
               180.0F,
               -6.0F,
               14.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(23.0, 125.0, 850.0, 40.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case APFSDS_120 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               28,
               20,
               130.0,
               1555.0,
               200.0F,
               0.0F,
               -180.0F,
               180.0F,
               -10.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(4.6, 30.0, 1555.0, 750.0, ArmorBallistics.Kind.KINETIC)
         );
         case HEAT_120 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               14,
               20,
               130.0,
               1410.0,
               120.0F,
               3.0F,
               -180.0F,
               180.0F,
               -10.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(11.4, 120.0, 1410.0, 600.0, ArmorBallistics.Kind.HEAT)
         );
         case DM53 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               24,
               20,
               130.0,
               1750.0,
               200.0F,
               0.0F,
               -180.0F,
               180.0F,
               -9.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(4.6, 30.0, 1750.0, 750.0, ArmorBallistics.Kind.KINETIC)
         );
         case DM12 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               10,
               20,
               130.0,
               1140.0,
               120.0F,
               3.0F,
               -180.0F,
               180.0F,
               -9.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(11.4, 120.0, 1140.0, 550.0, ArmorBallistics.Kind.HEAT)
         );
         case DM11 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               8,
               20,
               130.0,
               1015.0,
               200.0F,
               4.0F,
               -180.0F,
               180.0F,
               -9.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(11.4, 120.0, 1015.0, 40.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case AP_35 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               80,
               20,
               6.0,
               1400.0,
               105.0F,
               0.0F,
               -180.0F,
               180.0F,
               -8.0F,
               37.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.297, 35.0, 1400.0, 140.0, ArmorBallistics.Kind.KINETIC)
         );
         case HE_35 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               120,
               20,
               6.0,
               1050.0,
               100.0F,
               2.2F,
               -180.0F,
               180.0F,
               -8.0F,
               37.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.75, 35.0, 1050.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case OFL_120 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               20,
               20,
               120.0,
               1740.0,
               200.0F,
               0.0F,
               -180.0F,
               180.0F,
               -8.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(4.5, 27.0, 1740.0, 690.0, ArmorBallistics.Kind.KINETIC)
         );
         case OECC_120 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               10,
               20,
               120.0,
               1100.0,
               120.0F,
               3.0F,
               -180.0F,
               180.0F,
               -8.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(14.4, 120.0, 1100.0, 450.0, ArmorBallistics.Kind.HEAT)
         );
         case OE_120 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               10,
               20,
               120.0,
               1050.0,
               220.0F,
               4.5F,
               -180.0F,
               180.0F,
               -8.0F,
               20.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(15.5, 120.0, 1050.0, 40.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case OF_100 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               34,
               20,
               120.0,
               250.0,
               180.0F,
               3.5F,
               -180.0F,
               180.0F,
               -6.0F,
               60.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(15.8, 100.0, 250.0, 30.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case AP_2A72 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               150,
               20,
               3.6,
               970.0,
               90.0F,
               0.0F,
               -180.0F,
               180.0F,
               -6.0F,
               60.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.4, 30.0, 970.0, 55.0, ArmorBallistics.Kind.KINETIC)
         );
         case HE_2A72 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               350,
               20,
               3.6,
               960.0,
               90.0F,
               2.0F,
               -180.0F,
               180.0F,
               -6.0F,
               60.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.39, 30.0, 960.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case TOS_220 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.TOS,
            new HumveeWeaponSystem.Spec(
               24,
               20,
               10.0,
               RocketFlight.TOS.launchSpeed,
               240.0F,
               12.0F,
               -180.0F,
               180.0F,
               -5.0F,
               45.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(173.0, 220.0, RocketFlight.TOS.launchSpeed, 40.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case AGS30 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               300,
               20,
               3.0,
               185.0,
               40.0F,
               1.5F,
               -180.0F,
               180.0F,
               -5.0F,
               74.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.28, 30.0, 185.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case AP_25 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               225,
               20,
               6.0,
               1420.0,
               75.0F,
               0.0F,
               -180.0F,
               180.0F,
               -9.0F,
               57.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.13, 25.0, 1420.0, 100.0, ArmorBallistics.Kind.KINETIC)
         );
         case HE_25 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               675,
               20,
               6.0,
               1100.0,
               75.0F,
               1.5F,
               -180.0F,
               180.0F,
               -9.0F,
               57.0F,
               1.0F,
               1.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.18, 25.0, 1100.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case NSVT, M2HB, M2_COAX -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               ammo.capacity,
               20,
               ammo.fireDelay,
               ammo == Bmp2Weapons.Ammo.NSVT ? 845.0 : 890.0,
               30.0F,
               0.0F,
               -180.0F,
               180.0F,
               -10.0F,
               75.0F,
               3.0F,
               3.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.048, 12.7, ammo == Bmp2Weapons.Ammo.NSVT ? 845.0 : 890.0, 24.0, ArmorBallistics.Kind.KINETIC)
         );
         case ANF1 -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.M2,
            new HumveeWeaponSystem.Spec(
               ammo.capacity,
               20,
               1.3,
               830.0,
               8.0F,
               0.0F,
               -180.0F,
               180.0F,
               -10.0F,
               45.0F,
               3.0F,
               3.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.0095, 7.62, 830.0, 10.0, ArmorBallistics.Kind.KINETIC)
         );
         case M240, M240_LOADER -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.M2,
            new HumveeWeaponSystem.Spec(
               ammo.capacity,
               20,
               1.6,
               853.0,
               8.0F,
               0.0F,
               -180.0F,
               180.0F,
               -10.0F,
               60.0F,
               3.0F,
               3.0F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.0095, 7.62, 853.0, 10.0, ArmorBallistics.Kind.KINETIC)
         );
         case HE -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.MK19,
            new HumveeWeaponSystem.Spec(
               340,
               20,
               2.7,
               960.0,
               90.0F,
               2.0F,
               -180.0F,
               180.0F,
               -5.0F,
               74.0F,
               2.7F,
               2.7F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.39, 30.0, 960.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE)
         );
         case PKT -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.M2,
            new HumveeWeaponSystem.Spec(
               2000,
               20,
               1.6,
               855.0,
               8.0F,
               0.0F,
               -180.0F,
               180.0F,
               -5.0F,
               74.0F,
               2.7F,
               2.7F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.0096, 7.62, 855.0, 10.0, ArmorBallistics.Kind.KINETIC)
         );
         default -> new MountedWeapons.TrackedLoad(
            HumveeWeaponSystem.Weapon.DSHK,
            new HumveeWeaponSystem.Spec(
               160,
               20,
               2.7,
               970.0,
               90.0F,
               0.0F,
               -180.0F,
               180.0F,
               -5.0F,
               74.0F,
               2.7F,
               2.7F,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO,
               ivf.physics.math.Vec3.ZERO
            ),
            new ArmorBallistics.Projectile(0.4, 30.0, 970.0, 55.0, ArmorBallistics.Kind.KINETIC)
         );
      };
   }

   public static ArmorBallistics.Projectile trackedProfile(Bmp2Weapons.Ammo ammo) {
      if (ammo == Bmp2Weapons.Ammo.SMOKE) {
         throw new IllegalArgumentException("Smoke is not an armor projectile");
      } else {
         return trackedLoad(ammo).profile();
      }
   }

   public static void testTrackedRound(
      Bmp2Entity vehicle, LivingEntity shooter, Bmp2Weapons.Ammo ammo, ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 velocity
   ) {
      if (!Boolean.getBoolean("forge.gameTestServer")) {
         throw new IllegalStateException("Ballistic fixture disabled");
      } else {
         MountedWeapons.TrackedLoad load = trackedLoad(ammo);
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent((ServerLevel)vehicle.level(), k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            throw new IllegalStateException("Round fixture budget");
         } else {
            rounds.add(
               new MountedWeapons.Round(
                  vehicle,
                  shooter,
                  null,
                  new HumveeWeaponSystem.Shot(load.weapon(), load.spec(), 0.0F, 0.0F, 0L),
                  origin,
                  velocity,
                  QmpTowFlight.facing(velocity),
                  load.profile()
               )
            );
         }
      }
   }

   public static void dropRounds(Entity vehicle) {
      if (!Boolean.getBoolean("forge.gameTestServer")) {
         throw new IllegalStateException("Ballistic fixture disabled");
      } else {
         List<MountedWeapons.Round> rounds = ROUNDS.get(vehicle.level());
         if (rounds != null) {
            rounds.removeIf(round -> round.vehicle == vehicle);
         }
      }
   }

   private static void report(MountedWeapons.Round round, Entity target, HumveePicker.BallisticHit hit, ArmorBallistics.Result result) {
      vehicleHits.accept(
         new MountedWeapons.VehicleHit(
            target,
            round.shot.weapon().ordinal(),
            hit.layer(),
            hit.part() == null ? "hull" : hit.part().name(),
            hit.material(),
            hit.thicknessMm(),
            result.effectiveThicknessMm(),
            result.outcome(),
            envelope(hit)
         )
      );
   }

   private static void report(MountedWeapons.Round round, Entity target, TrackedBallistics.Hit hit, ArmorBallistics.Result result) {
      if (target instanceof Bmp2Entity tracked) {
         tracked.noteAttacker(round.shooter);
      }

      vehicleHits.accept(
         new MountedWeapons.VehicleHit(
            target,
            round.shot.weapon().ordinal(),
            hit.layer(),
            hit.module().name(),
            hit.material(),
            hit.thicknessMm(),
            result.effectiveThicknessMm(),
            result.outcome(),
            hit.envelope() && !hit.startedInside()
         )
      );
   }

   private static void trackedSmoke(ServerLevel level, Bmp2Entity vehicle, BodyState turret) {
      List<MountedWeapons.Cloud> clouds = CLOUDS.computeIfAbsent(level, k -> new ArrayList<>());

      for (int side : new int[]{-1, 1}) {
         for (int tube = 0; tube < 3; tube++) {
            ivf.physics.math.Vec3 local = new ivf.physics.math.Vec3(side * 1.1, 0.56 + tube * 0.08, 0.35 - tube * 0.12);
            ivf.physics.math.Vec3 position = turret.worldPoint(local);
            ivf.physics.math.Vec3 direction = turret.rotation()
               .rotate(new ivf.physics.math.Vec3(side * (0.35 + tube * 0.18), 0.55, 0.75 - tube * 0.12).normalized());
            if (clouds.size() >= 64) {
               evicted(clouds.remove(0));
            }

            MountedWeapons.Cloud cloud = new MountedWeapons.Cloud(vehicle, position, direction.multiply(18.0).add(turret.linearVelocity()));
            clouds.add(cloud);
            effect(
               cloud,
               new MountedWeapons.Effect(
                  vehicle.getUUID(),
                  HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
                  position,
                  direction,
                  turret.linearVelocity(),
                  null,
                  false,
                  false,
                  cloud.id,
                  0,
                  null,
                  -1,
                  0,
                  false
               )
            );
         }
      }

      sound(level, turret.position(), "weapon_smoke");
   }

   public static void testRound(
      HumveeEntity vehicle, LivingEntity shooter, HumveeWeaponSystem.Weapon weapon, ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 velocity
   ) {
      if (!Boolean.getBoolean("forge.gameTestServer")
         && !Boolean.getBoolean("ivf.ballisticsSmoke")
         && !Boolean.getBoolean("ivf.inspectionSmoke")
         && !Boolean.getBoolean("ivf.impactEffectsSmoke")
         && !Boolean.getBoolean("ivf.damageBenchmark")) {
         throw new IllegalStateException("Ballistic fixture disabled");
      } else {
         ServerLevel level = (ServerLevel)vehicle.level();
         HumveeWeaponSystem system = HumveeWeaponSystem.forVariant(vehicle.variant());
         List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
         if (rounds.size() >= 512) {
            throw new IllegalStateException("Round fixture budget");
         } else {
            rounds.add(
               new MountedWeapons.Round(vehicle, shooter, system, new HumveeWeaponSystem.Shot(weapon, system.spec(weapon), 0.0F, 0.0F, 0L), origin, velocity)
            );
         }
      }
   }

   private static ivf.physics.math.Vec3 gradPoint(HumveeEntity vehicle, HumveeWeaponSystem system, ivf.physics.math.Vec3 point) {
      HumveeWeaponSystem.Snapshot at = system.snapshot();
      return HumveeWeaponSystem.sightPoint(vehicle.variant().weaponMount(), system.spec(system.installed()), point, at.yaw(), at.elevation());
   }

   private static void layGrad(ServerLevel level, HumveeEntity vehicle, HumveeWeaponSystem system, LivingEntity operator, ivf.physics.math.Vec3 target) {
      long now = level.getGameTime();
      boolean standing = Math.abs(vehicle.rig().speed()) <= 1.2;
      boolean laid = system.laidByGunner(now);
      boolean manned = operator != null && vehicle.isGunner(operator);
      system.standing(standing);
      if (!standing) {
         if (!laid) {
            system.aim(0.0, 0.0);
         }
      } else if (target != null && manned && vehicle.mainWeaponOperational() && (!laid || now % 5L == 0L)) {
         BodyState root = VehicleWorld.get(level).root(vehicle);
         GradLaying fire = system.installed() == HumveeWeaponSystem.Weapon.GRAD ? GRAD_LAY : HIMARS_LAY;
         fire.solve(root.worldPoint(vehicle.variant().weaponMount()), root.rotation(), target);
         system.ring(fire.ring());
         if (!laid) {
            system.aim(fire.yaw, fire.elevation);
         }
      }

      if (manned && system.triggered() && now % 10L == 0L && operator instanceof Player player && (!standing || system.overCabTooLow())) {
         player.displayClientMessage(
            Component.translatable(
               standing ? (system.installed() == HumveeWeaponSystem.Weapon.GRAD ? "message.ivf.grad_low" : "message.ivf.himars_low") : "message.ivf.grad_halt"
            ),
            true
         );
      }
   }

   public static void serverTick(HumveeEntity vehicle, HumveeWeaponSystem system, LivingEntity operator) {
      if (vehicle.level() instanceof ServerLevel level && !vehicle.isRemoved()) {
         if (operator != null && system.reloadRequested() && operator instanceof Player player) {
            HumveeWeaponSystem.Weapon weapon = system.snapshot().selected();
            int capacity = system.spec(weapon).capacity();
            if (player.getAbilities().instabuild) {
               if (system.snapshot().reserve() == 0) {
                  system.replenish(weapon, capacity);
               }
            } else {
               Item ammunition = WeaponItems.forWeapon(system, weapon);
               int perItem = weapon == HumveeWeaponSystem.Weapon.SMOKE ? 1 : system.itemRounds(weapon);
               int limit = system.reserveLimit(weapon);

               for (int i = 0; i < player.getInventory().getContainerSize() && perItem > 0 && ammunition != Items.AIR; i++) {
                  ItemStack stack = player.getInventory().getItem(i);

                  int add;
                  while (!stack.isEmpty() && stack.is(ammunition) && system.snapshot().reserve() + (add = WeaponItems.holds(stack, perItem)) <= limit) {
                     stack.shrink(1);
                     system.replenish(weapon, add);
                  }
               }
            }
         }

         ivf.physics.math.Vec3 target = system.target();
         RocketTruck truck = RocketTruck.of(system.installed());
         boolean grad = truck != null;
         if (grad) {
            layGrad(level, vehicle, system, operator, target);
         } else if (target != null
            && operator != null
            && vehicle.isGunner(operator)
            && vehicle.mainWeaponOperational()
            && !system.laidByGunner(level.getGameTime())) {
            BodyState mountRoot = VehicleWorld.get(level).root(vehicle);
            HumveeWeaponSystem.Weapon chosen = system.snapshot().selected();
            HumveeWeaponSystem.Spec bore = system.spec(
               chosen != HumveeWeaponSystem.Weapon.SMOKE && chosen != HumveeWeaponSystem.Weapon.NONE ? chosen : system.installed()
            );
            GunLaying.Lay lay = GunLaying.solveWorld(
               bore.pivot(), system.layingPoint(chosen), mountRoot.worldPoint(vehicle.variant().weaponMount()), mountRoot.rotation(), target, SERVER_LAY
            );
            system.aim(lay.yaw, lay.elevation);
         } else if (target != null && operator != null && vehicle.isGunner(operator) && vehicle.mainWeaponOperational() && !system.cabGuard()) {
            BodyState mountRoot = VehicleWorld.get(level).root(vehicle);
            HumveeWeaponSystem.Weapon chosen = system.snapshot().selected();
            HumveeWeaponSystem.Spec bore = system.spec(
               chosen != HumveeWeaponSystem.Weapon.SMOKE && chosen != HumveeWeaponSystem.Weapon.NONE ? chosen : system.installed()
            );
            GunLaying.Lay lay = GunLaying.solveWorld(
               bore.pivot(), system.layingPoint(chosen), mountRoot.worldPoint(vehicle.variant().weaponMount()), mountRoot.rotation(), target, SERVER_LAY
            );
            double now = system.continuousYaw();
            double yaw = HumveeTurretAim.wrap(lay.yaw - HumveeTurretAim.wrap(now));
            if (Math.abs(yaw) <= 8.0 && Math.abs(lay.elevation - system.snapshot().elevation()) <= 8.0) {
               system.settle(now + yaw, lay.elevation);
            }
         }

         int reloadBefore = system.snapshot().reloadTicks();
         Optional<HumveeWeaponSystem.Shot> shot = system.tick(
            level.getGameTime(),
            operator != null
               && operator.isAlive()
               && operator.getVehicle() == vehicle
               && (vehicle.mainWeaponOperational() || system.snapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE)
         );
         if (grad) {
            if (system.snapshot().reloadTicks() > reloadBefore) {
               sound(
                  level,
                  VehicleWorld.get(level).root(vehicle).worldPoint(gradPoint(vehicle, system, new ivf.physics.math.Vec3(0.0, truck.middle.y(), truck.breechZ))),
                  "tow_reload"
               );
            }
         } else if (reloadBefore == 0 && system.snapshot().reloadTicks() > 0) {
            BodyState reloadRoot = VehicleWorld.get(level).root(vehicle);
            boolean tow = system.snapshot().selected() == HumveeWeaponSystem.Weapon.TOW;
            sound(
               level,
               !tow && !system.cabGuard() ? reloadRoot.position() : reloadRoot.worldPoint(vehicle.variant().weaponMount()),
               tow ? "tow_reload" : (system.cabGuard() ? "bmp2.reload" : "weapon_reload")
            );
         }

         if (!shot.isEmpty()) {
            HumveeWeaponSystem.Shot value = shot.get();
            BodyState root = VehicleWorld.get(level).root(vehicle);
            if (value.weapon() == HumveeWeaponSystem.Weapon.SMOKE) {
               smokeBank(level, vehicle, root);
            } else {
               ivf.physics.math.Vec3 origin = root.worldPoint(
                  HumveeWeaponSystem.muzzle(vehicle.variant().weaponMount(), value.spec(), value.yaw(), value.elevation())
               );
               ivf.physics.math.Vec3 direction = root.rotation().rotate(HumveeWeaponSystem.direction(value.yaw(), value.elevation()));
               if (grad) {
                  origin = root.worldPoint(gradPoint(vehicle, system, truck.muzzle(system.snapshot().ammo() + 1)));
               }

               vehicle.rig().recoil(value.weapon(), origin, direction);
               if (value.weapon() == HumveeWeaponSystem.Weapon.M2
                  || value.weapon() == HumveeWeaponSystem.Weapon.DSHK
                  || value.weapon() == HumveeWeaponSystem.Weapon.KPVT
                  || value.weapon() == HumveeWeaponSystem.Weapon.A72_AP
                  || value.weapon() == HumveeWeaponSystem.Weapon.A72_HE) {
                  direction = direction.add(
                        new ivf.physics.math.Vec3(
                           level.random.nextGaussian() * 0.00175, level.random.nextGaussian() * 0.00175, level.random.nextGaussian() * 0.00175
                        )
                     )
                     .normalized();
               }

               if (value.weapon() == HumveeWeaponSystem.Weapon.PKT) {
                  direction = direction.add(
                        new ivf.physics.math.Vec3(level.random.nextGaussian() * 0.0025, level.random.nextGaussian() * 0.0025, level.random.nextGaussian() * 0.0025)
                     )
                     .normalized();
               }

               if (grad) {
                  double s = Math.toRadians(0.35 * truck.scatter);
                  direction = direction.add(
                        new ivf.physics.math.Vec3(level.random.nextGaussian() * s, level.random.nextGaussian() * s, level.random.nextGaussian() * s)
                     )
                     .normalized();
               }

               ivf.physics.math.Vec3 inherited = root.linearVelocity().add(root.angularVelocity().cross(origin.subtract(root.centerOfMass())));
               List<MountedWeapons.Round> rounds = ROUNDS.computeIfAbsent(level, k -> new ArrayList<>());
               if (rounds.size() == 512) {
                  evicted(rounds.remove(0));
               }

               MountedWeapons.Round round = new MountedWeapons.Round(
                  vehicle,
                  operator,
                  system,
                  value,
                  origin,
                  direction.multiply(value.spec().velocity()).add(inherited),
                  root.rotation().multiply(HumveeWeaponSystem.aimRotation(value.yaw(), value.elevation())),
                  BallisticDamage.profile(system, value.weapon())
               );
               rounds.add(round);
               if (grad) {
                  round.flight = RocketFlight.GRAD;
                  round.ring = system.ring();
                  round.push = 1.0 + level.random.nextGaussian() * 0.006 * truck.scatter;
               }

               effect(
                  round,
                  new MountedWeapons.Effect(
                     vehicle.getUUID(),
                     value.weapon().ordinal(),
                     origin,
                     direction,
                     inherited,
                     null,
                     false,
                     value.spec().explosion() > 0.0F,
                     round.id,
                     0,
                     null,
                     -1,
                     0,
                     false,
                     system.snapshot().cooldownTicks()
                  )
               );
               if (grad) {
                  VehicleAudioNetwork.emit(
                     level, VehicleAcoustics.Kind.TOS_LAUNCH, origin, 1.1F + level.random.nextFloat() * 0.12F, vehicle.getUUID(), round.launch
                  );
               } else {
                  VehicleAudioNetwork.emit(
                     level,
                     VehicleAcoustics.Kind.forSound(switch (value.weapon()) {
                        case M2 -> "weapon_m2";
                        case DSHK -> "weapon_dshk";
                        case MK19 -> "weapon_mk19";
                        case TOW -> "weapon_tow";
                        case KPVT -> "weapon_kpvt";
                        case S60_HE, S60_AP -> "s60.cannon";
                        case A72_AP, A72_HE -> "bmp2.cannon";
                        case SPRUT_AP, SPRUT_HEAT, SPRUT_HE -> "t72.cannon";
                        default -> "weapon_m2";
                     }),
                     value.weapon() == HumveeWeaponSystem.Weapon.TOW ? root.worldPoint(vehicle.variant().weaponMount()) : origin,
                     (value.weapon() == HumveeWeaponSystem.Weapon.PKT ? 1.18F : (system.ags30() ? 1.12F : 0.96F))
                        + level.random.nextFloat() * (value.weapon() == HumveeWeaponSystem.Weapon.PKT ? 0.06F : 0.08F),
                     vehicle.getUUID(),
                     round.launch
                  );
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         List<MountedWeapons.Round> rounds = ROUNDS.get(level);
         if (rounds != null) {
            rounds.removeIf(round -> !advance(level, round));
            if (rounds.isEmpty()) {
               ROUNDS.remove(level);
            }
         }

         List<MountedWeapons.Cloud> clouds = CLOUDS.get(level);
         if (clouds != null) {
            clouds.removeIf(cloud -> !advanceCloud(level, cloud));
            if (clouds.isEmpty()) {
               CLOUDS.remove(level);
            }
         }
      }
   }

   @SubscribeEvent
   public static void unloaded(Unload event) {
      ROUNDS.remove(event.getLevel());
      CLOUDS.remove(event.getLevel());
   }

   private static boolean advance(ServerLevel level, MountedWeapons.Round round) {
      ArrayList<ProjectilePath.Node> path = new ArrayList<>();
      node(path, 0.0, round.position, round.velocity);
      WeaponDamage.Batch batch = WeaponDamage.batch();

      boolean alive;
      try {
         alive = advancePath(level, round, path);
      } finally {
         batch.close();
      }

      if (round.shot.weapon() != HumveeWeaponSystem.Weapon.TOW) {
         InspectionService.endShot(round.shooter, round.id, round.position);
      }

      emit(round.vehicle, frame(round, round.age, new ProjectilePath(path, alive)));
      return alive;
   }

   private static void node(List<ProjectilePath.Node> path, double time, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 velocity) {
      double previous = path.isEmpty() ? 0.0 : path.get(path.size() - 1).time();
      ProjectilePath.Node value = new ProjectilePath.Node(Math.max(previous, Math.max(0.0, Math.min(1.0, time))), point, velocity);
      if (!path.isEmpty() && value.time() == previous) {
         path.set(path.size() - 1, value);
      } else {
         path.add(value);
      }
   }

   private static boolean advancePath(ServerLevel level, MountedWeapons.Round round, List<ProjectilePath.Node> path) {
      boolean rocket = round.flight != null;
      if (++round.age <= (round.tow != null ? 348 : (round.lob ? 900 : (rocket ? 700 : 160)))
         && (round.tow != null || round.lob || rocket || !(round.distance > 768.0))
         && (!round.lob && !rocket || !(round.position.y() < level.getMinBuildHeight()))) {
         if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TOW) {
            if (round.vehicle instanceof HumveeEntity guided
               && round.shooter.isAlive()
               && round.shooter.getVehicle() == round.vehicle
               && !round.vehicle.isRemoved()) {
               BodyState root = VehicleWorld.get(level).root(guided);
               HumveeWeaponSystem.Snapshot aim = round.system.snapshot();
               ivf.physics.math.Vec3 sight = root.worldPoint(round.system.sightPosition(guided.variant().weaponMount(), aim.yaw(), aim.elevation()));
               ivf.physics.math.Vec3 direction = root.rotation().rotate(HumveeWeaponSystem.direction(aim.yaw(), aim.elevation()));
               BlockHitResult hit = new MountedWeapons.LoadedSight(level)
                  .clip(new ClipContext(minecraft(sight), minecraft(sight.add(direction.multiply(2048.0))), Block.COLLIDER, Fluid.NONE, round.shooter));
               round.guidanceTarget = hit.getType() == Type.BLOCK ? ForgeGeometry.physics(hit.getLocation()) : sight.add(direction.multiply(1024.0));
            } else if (round.vehicle instanceof Bmp2Entity tracked
               && round.shooter.isAlive()
               && round.shooter.getVehicle() == tracked
               && tracked.seat(round.shooter) == tracked.gunnerSeat()
               && !tracked.isRemoved()) {
               PhysicsWorld world = tracked.assembly().owner().physics();
               BodyState gun = world.state(tracked.rig().gun());
               BodyState turret = world.state(tracked.rig().turret());
               TrackedSpec.Turret mount = tracked.spec().turret();
               ivf.physics.math.Vec3 sight = mount.launcher() != null
                  ? turret.worldPoint(mount.launcher())
                  : gun.worldPoint(mount.muzzle().subtract(mount.pivot()));
               ivf.physics.math.Vec3 direction = gun.rotation().rotate(ivf.physics.math.Vec3.Z);
               BlockHitResult hit = new MountedWeapons.LoadedSight(level)
                  .clip(new ClipContext(minecraft(sight), minecraft(sight.add(direction.multiply(2048.0))), Block.COLLIDER, Fluid.NONE, round.shooter));
               round.guidanceTarget = hit.getType() == Type.BLOCK ? ForgeGeometry.physics(hit.getLocation()) : sight.add(direction.multiply(1024.0));
            } else if (round.vehicle instanceof TowedGunEntity tripod
               && round.shooter != null
               && round.shooter.isAlive()
               && round.shooter.getVehicle() == tripod
               && !tripod.isRemoved()) {
               ivf.physics.math.Vec3 sight = ForgeGeometry.physics(tripod.sightPoint());
               ivf.physics.math.Vec3 direction = ForgeGeometry.physics(tripod.bore());
               BlockHitResult hit = new MountedWeapons.LoadedSight(level)
                  .clip(new ClipContext(minecraft(sight), minecraft(sight.add(direction.multiply(2048.0))), Block.COLLIDER, Fluid.NONE, round.shooter));
               round.guidanceTarget = hit.getType() == Type.BLOCK ? ForgeGeometry.physics(hit.getLocation()) : sight.add(direction.multiply(1024.0));
            }

            round.velocity = round.tow.step(round.age, round.velocity, round.position, round.guidanceTarget);
         } else if (rocket) {
            double[] v = new double[]{round.velocity.x(), round.velocity.y(), round.velocity.z()};
            round.flight.step(round.age, v, round.ring, round.push);
            round.velocity = new ivf.physics.math.Vec3(v[0], v[1], v[2]);
         } else {
            round.velocity = round.velocity.add(new ivf.physics.math.Vec3(0.0, -0.49050000000000005, 0.0));
         }

         if (!round.whistled && round.velocity.y() < 0.0 && round.age % 4 == 0 && (round.lob || whistles(round))) {
            whistle(level, round);
         }

         node(path, 0.0, round.position, round.velocity);

         for (int sub = 0; sub < 4; sub++) {
            double time = 0.0125;
            int contacts = 0;

            while (true) {
               if (time > 1.0E-7 && contacts < 16) {
                  ivf.physics.math.Vec3 start = round.position;
                  ivf.physics.math.Vec3 end = start.add(round.velocity.multiply(time));
                  MountedWeapons.Contact contact = contact(level, round, start, end);
                  if (contact != null) {
                     double fraction = Math.max(0.0, Math.min(1.0, contact.fraction));
                     round.distance = round.distance + contact.point.subtract(start).length();
                     round.position = contact.point;
                     time *= 1.0 - fraction;
                     node(path, (sub + 1) * 0.25 - time * 20.0, round.position, round.velocity);
                     WeaponDamage.Source source = round.source;
                     ivf.physics.math.Vec3 incoming = round.velocity;
                     ArmorBallistics.Projectile profile = round.profile;
                     round.replayStart = start;
                     if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TOW
                        || round.shot.weapon() == HumveeWeaponSystem.Weapon.MK19
                        || round.shot.weapon() == HumveeWeaponSystem.Weapon.S60_HE
                        || round.shot.weapon() == HumveeWeaponSystem.Weapon.SPRUT_HEAT
                        || round.shot.weapon() == HumveeWeaponSystem.Weapon.SPRUT_HE
                        || round.shot.weapon() == HumveeWeaponSystem.Weapon.A72_HE
                        || rocket) {
                        if (profile.kind() == ArmorBallistics.Kind.HEAT && round.distance > 2.0) {
                           heatJet(level, round, contact, source);
                        } else if (contact.target instanceof HumveeEntity target) {
                           ArmorBallistics.Result result = ArmorBallistics.hit(
                              profile, incoming, contact.armor.surfaceVelocity(), contact.normal, contact.armor.material(), contact.armor.thicknessMm(), 0.0
                           );
                           report(round, target, contact.armor, result);
                           InspectionService.beginHit(round.shooter, round.id, target);
                           BallisticDamage.apply(target, contact.armor, result, incoming, profile, source);
                           InspectionService.hit(round.shooter, round.id, target, start, contact.point, contact.armor.part(), result.outcome());
                           if (round.distance > 2.0 && burstsInside(profile, result) && envelope(contact.armor)) {
                              inside(round, target, WeaponBalance.burstInside(profile), source);
                              burstInside(round, target, contact, source);
                           }
                        } else if (contact.target instanceof Bmp2Entity targetx) {
                           TrackedBallistics.Hit hit = contact.tracked;
                           ArmorBallistics.Result result = ArmorBallistics.hit(
                              profile, incoming, hit.velocity(), contact.normal, hit.material(), hit.thicknessFor(profile.kind()), 0.0
                           );
                           report(round, targetx, hit, result);
                           InspectionService.beginTrackedHit(round.shooter, round.id, targetx);
                           TrackedBallistics.apply(targetx, hit, result, incoming, profile, source);
                           InspectionService.hitTracked(round.shooter, round.id, targetx, start, contact.point, hit.module(), result.outcome());
                           if (round.distance > 2.0 && burstsInside(profile, result) && hit.envelope() && !hit.startedInside()) {
                              inside(round, targetx, WeaponBalance.burstInside(profile), source);
                              burstInside(round, targetx, contact, source);
                           }
                        } else if (contact.target instanceof AircraftEntity aircraft) {
                           aircraft.round(contact.point, incoming, profile, WeaponBalance.aircraft(profile, incoming.length()), source);
                        } else if (contact.target != null) {
                           damage(contact.target, WeaponBalance.body(profile), source);
                           WeaponNetwork.entityHit(round.shooter, contact.target, contact.point, incoming);
                        }

                        if (round.distance > 2.0) {
                           explode(level, round, contact);
                        }

                        impact(round, contact, incoming);
                        return false;
                     }

                     if (contact.target instanceof AircraftEntity aircraft) {
                        aircraft.round(contact.point, incoming, profile, WeaponBalance.aircraft(profile, incoming.length()), source);
                        round.victims.add(aircraft.getUUID());
                        round.velocity = incoming.multiply(0.8);
                        impact(round, contact, incoming);
                     } else if (contact.target != null && !(contact.target instanceof HumveeEntity) && !(contact.target instanceof Bmp2Entity)) {
                        crewImpact(round, contact.target, start, contact.point);
                        damage(contact.target, WeaponBalance.body(profile, incoming.length()), source);
                        WeaponNetwork.entityHit(round.shooter, contact.target, contact.point, incoming);
                        round.victims.add(contact.target.getUUID());
                        round.velocity = incoming.multiply(0.75);
                        impact(round, contact, incoming);
                     } else {
                        HumveePicker.BallisticHit armor = contact.armor;
                        ArmorBallistics.Result result = ArmorBallistics.hit(
                           profile,
                           incoming,
                           armor == null ? ivf.physics.math.Vec3.ZERO : armor.surfaceVelocity(),
                           contact.normal,
                           armor == null ? contact.material : armor.material(),
                           armor == null
                              ? (contact.tracked != null ? contact.tracked.thicknessFor(profile.kind()) : contact.thickness)
                              : armor.thicknessFor(profile.kind()),
                           0.0
                        );
                        if (contact.target instanceof HumveeEntity targetxx) {
                           report(round, targetxx, armor, result);
                           InspectionService.beginHit(round.shooter, round.id, targetxx);
                           BallisticDamage.apply(targetxx, armor, result, incoming, profile, source);
                           mark(round, targetxx, contact, result.outcome());
                           InspectionService.hit(round.shooter, round.id, targetxx, start, contact.point, armor.part(), result.outcome());
                           if (result.outcome() != ArmorBallistics.Outcome.RICOCHET) {
                              round.entered.addAll(contact.layers);
                           }

                           if (result.outcome() == ArmorBallistics.Outcome.PENETRATE && envelope(armor)) {
                              double left = profile.energy(result.velocity().subtract(armor.surfaceVelocity()).length());
                              inside(round, targetxx, WeaponBalance.kineticHull(profile, left), source);
                              spall(round, targetxx, contact.point, result.velocity(), ArmorBallistics.Kind.KINETIC, left, 0.0, source);
                           }
                        } else if (contact.target instanceof Bmp2Entity targetxx) {
                           TrackedBallistics.Hit hit = contact.tracked;
                           report(round, targetxx, hit, result);
                           InspectionService.beginTrackedHit(round.shooter, round.id, targetxx);
                           TrackedBallistics.apply(targetxx, hit, result, incoming, profile, source);
                           mark(round, targetxx, contact, result.outcome());
                           InspectionService.hitTracked(round.shooter, round.id, targetxx, start, contact.point, hit.module(), result.outcome());
                           if (result.outcome() != ArmorBallistics.Outcome.RICOCHET) {
                              round.entered.addAll(contact.layers);
                           }

                           if (result.outcome() == ArmorBallistics.Outcome.PENETRATE && hit.envelope() && !hit.startedInside()) {
                              double left = profile.energy(result.velocity().subtract(hit.velocity()).length());
                              inside(round, targetxx, WeaponBalance.kineticHull(profile, left), source);
                              spall(round, targetxx, contact.point, result.velocity(), ArmorBallistics.Kind.KINETIC, left, 0.0, source);
                           }
                        } else if (result.outcome() == ArmorBallistics.Outcome.PENETRATE) {
                           round.piercedBlocks.add(contact.block);
                           BlockState var60 = level.getBlockState(contact.block);
                        }

                        impact(round, contact, incoming, result.outcome());
                        if (result.outcome() == ArmorBallistics.Outcome.STOP) {
                           return false;
                        }

                        round.velocity = result.velocity();
                     }

                     node(path, (sub + 1) * 0.25 - time * 20.0, round.position, round.velocity);
                     double speed = round.velocity.length();
                     if (speed < 20.0) {
                        return false;
                     }

                     double epsilon = Math.min(time, 0.002 / speed);
                     round.position = round.position.add(round.velocity.multiply(epsilon));
                     round.distance += speed * epsilon;
                     time -= epsilon;
                     contacts++;
                     continue;
                  }

                  round.distance = round.distance + end.subtract(start).length();
                  round.position = end;
                  time = 0.0;
                  if (!rocket || sub == 3) {
                     node(path, (sub + 1) * 0.25, round.position, round.velocity);
                  }
               }

               if (time > 1.0E-7) {
                  return false;
               }

               node(path, (sub + 1) * 0.25, round.position, round.velocity);
               break;
            }
         }

         if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TOW) {
            effect(
               round,
               new MountedWeapons.Effect(
                  round.vehicle.getUUID(),
                  round.shot.weapon().ordinal(),
                  round.position,
                  round.velocity.normalized(),
                  round.velocity,
                  null,
                  false,
                  false,
                  round.id,
                  round.age,
                  null,
                  -1,
                  0,
                  true
               )
            );
         }

         return true;
      } else {
         if (round.airburst) {
            airburst(level, round);
         }

         return false;
      }
   }

   private static void mark(MountedWeapons.Round round, Entity target, MountedWeapons.Contact contact, ArmorBallistics.Outcome outcome) {
      ArmorBallistics.Projectile profile = round.profile;
      if (!round.marked.contains(target.getUUID())) {
         boolean bullet = profile.diameterMm() < 20.0;
         int kind = outcome == ArmorBallistics.Outcome.PENETRATE ? 0 : (bullet ? 2 : 1);
         double radius = bullet
            ? (outcome == ArmorBallistics.Outcome.PENETRATE ? HitMarks.bullet(profile.diameterMm()) : HitMarks.dent(profile.diameterMm()))
            : (
               outcome == ArmorBallistics.Outcome.PENETRATE && profile.kind() == ArmorBallistics.Kind.HEAT
                  ? HitMarks.hole(profile.diameterMm() * 0.5)
                  : HitMarks.hole(profile.diameterMm()) * (outcome == ArmorBallistics.Outcome.STOP ? 1.6 : 1.0)
            );
         if (target instanceof HumveeEntity v) {
            HumveePicker.BallisticHit a = contact.armor;
            if (a == null || a.part() != null && !a.part().panel() || a.kit() || a.internal() || a.glassPane() >= 0 || a.startedInside()) {
               return;
            }

            round.marked.add(v.getUUID());
            HitMarks.wheeled(v, a.part(), contact.point, contact.normal, kind, radius);
         } else if (target instanceof Bmp2Entity v) {
            TrackedBallistics.Hit h = contact.tracked;
            if (h == null
               || h.startedInside()
               || h.layer().contains("kit/")
               || h.module() != TrackedBallistics.Module.STRUCTURE && h.module() != TrackedBallistics.Module.TURRET) {
               return;
            }

            if (!h.body().equals(v.rig().hull()) && !h.body().equals(v.rig().turret())) {
               return;
            }

            round.marked.add(v.getUUID());
            HitMarks.tracked(v, h.body(), contact.point, contact.normal, kind, radius);
         }
      }
   }

   private static void bulletMark(HumveeEntity v, HumveePicker.BallisticHit a, double calibre, boolean through) {
      if (a != null && (a.part() == null || a.part().panel()) && !a.kit() && !a.internal() && a.glassPane() < 0 && !a.startedInside()) {
         HitMarks.wheeled(v, a.part(), a.point(), a.normal(), bulletKind(calibre, through), bulletRadius(calibre, through));
      }
   }

   private static void bulletMark(Bmp2Entity v, TrackedBallistics.Hit h, double calibre, boolean through) {
      if (h != null
         && !h.startedInside()
         && !h.layer().contains("kit/")
         && (h.module() == TrackedBallistics.Module.STRUCTURE || h.module() == TrackedBallistics.Module.TURRET)) {
         HitMarks.tracked(v, h.body(), h.point(), h.normal(), bulletKind(calibre, through), bulletRadius(calibre, through));
      }
   }

   private static int bulletKind(double calibre, boolean through) {
      return through ? 0 : (calibre < 20.0 ? 2 : 1);
   }

   private static double bulletRadius(double calibre, boolean through) {
      return calibre < 20.0 ? (through ? HitMarks.bullet(calibre) : HitMarks.dent(calibre)) : HitMarks.hole(calibre) * (through ? 1.0 : 1.6);
   }

   private static void occupied(MountedWeapons.Round round, Entity vehicle, List<MountedWeapons.Occupied> leaves) {
      HashSet<String> keep = new HashSet<>();

      for (MountedWeapons.Occupied seed : leaves) {
         if (seed.inside() && round.entered.contains(seed.key())) {
            double begin = seed.enter();
            double end = seed.exit();

            while (true) {
               boolean changed = false;

               for (MountedWeapons.Occupied leaf : leaves) {
                  if (leaf.group().equals(seed.group()) && leaf.enter() <= end + 1.0E-7 && leaf.exit() >= begin - 1.0E-7) {
                     keep.add(leaf.key());
                     if (leaf.enter() < begin) {
                        begin = leaf.enter();
                        changed = true;
                     }

                     if (leaf.exit() > end) {
                        end = leaf.exit();
                        changed = true;
                     }
                  }
               }

               if (!changed) {
                  break;
               }
            }
         }
      }

      String prefix = vehicle.getUUID() + "/";
      round.entered.removeIf(key -> key.startsWith(prefix));
      round.entered.addAll(keep);
   }

   private static MountedWeapons.Contact contact(ServerLevel level, MountedWeapons.Round round, ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 end) {
      MountedWeapons.Contact closest = blockContact(level, round, start, end);
      double nearest = closest == null ? Double.POSITIVE_INFINITY : closest.fraction;
      AABB line = new AABB(minecraft(start), minecraft(end)).inflate(0.3 + round.proximity);

      for (Entity entity : level.getEntities(
         (Entity)null,
         round.shooter instanceof Player ? line.inflate(3.0) : line,
         e -> validTarget(e, round) && (e instanceof Player || e.getBoundingBox().intersects(line))
      )) {
         if (entity instanceof HumveeEntity vehicle) {
            List<HumveePicker.BallisticHit> hits = VehicleWorld.get(level).ballistic(vehicle, start, end);
            occupied(
               round,
               vehicle,
               hits.stream()
                  .map(
                     hitx -> new MountedWeapons.Occupied(
                        vehicle.getUUID() + "/" + hitx.layer(),
                        hitx.part() + "/" + hitx.internal() + "/" + hitx.material() + "/" + hitx.thicknessMm(),
                        hitx.fraction(),
                        hitx.exit(),
                        hitx.startedInside()
                     )
                  )
                  .toList()
            );

            for (HumveePicker.BallisticHit hit : hits) {
               String key = vehicle.getUUID() + "/" + hit.layer();
               if (!round.entered.contains(key)) {
                  if (!(hit.fraction() >= nearest)) {
                     HashSet<String> keys = new HashSet<>();
                     double exit = hit.exit();

                     boolean changed;
                     do {
                        changed = false;

                        for (HumveePicker.BallisticHit leaf : hits) {
                           if (leaf.part() == hit.part()
                              && leaf.internal() == hit.internal()
                              && leaf.material() == hit.material()
                              && leaf.thicknessMm() == hit.thicknessMm()
                              && leaf.fraction() <= exit + 1.0E-7
                              && leaf.exit() >= hit.fraction() - 1.0E-7) {
                              keys.add(vehicle.getUUID() + "/" + leaf.layer());
                              if (leaf.exit() > exit) {
                                 exit = leaf.exit();
                                 changed = true;
                              }
                           }
                        }
                     } while (changed);

                     nearest = hit.fraction();
                     closest = new MountedWeapons.Contact(
                        nearest, hit.point(), hit.normal(), vehicle, hit, Set.copyOf(keys), null, -1, hit.material(), hit.thicknessMm()
                     );
                  }
                  break;
               }
            }
         } else if (entity instanceof Bmp2Entity tracked) {
            List<TrackedBallistics.Hit> hits = tracked.assembly().ballistics().cast(start, end);
            occupied(
               round,
               tracked,
               hits.stream()
                  .map(
                     hitx -> new MountedWeapons.Occupied(
                        tracked.getUUID() + "/" + hitx.layer(),
                        hitx.body().id() + "/" + hitx.module() + "/" + hitx.material() + "/" + hitx.thicknessMm(),
                        hitx.fraction(),
                        hitx.exit(),
                        hitx.startedInside()
                     )
                  )
                  .toList()
            );

            for (TrackedBallistics.Hit hitx : hits) {
               String key = tracked.getUUID() + "/" + hitx.layer();
               if (!round.entered.contains(key)) {
                  if (hitx.fraction() >= nearest) {
                     break;
                  }

                  HashSet<String> keys = new HashSet<>();
                  double exit = hitx.exit();

                  boolean changed;
                  do {
                     changed = false;

                     for (TrackedBallistics.Hit leafx : hits) {
                        if (leafx.body().equals(hitx.body())
                           && leafx.module() == hitx.module()
                           && leafx.material() == hitx.material()
                           && leafx.thicknessMm() == hitx.thicknessMm()
                           && leafx.fraction() <= exit + 1.0E-7
                           && leafx.exit() >= hitx.fraction() - 1.0E-7) {
                           keys.add(tracked.getUUID() + "/" + leafx.layer());
                           if (leafx.exit() > exit) {
                              exit = leafx.exit();
                              changed = true;
                           }
                        }
                     }
                  } while (changed);

                  nearest = hitx.fraction();
                  closest = new MountedWeapons.Contact(
                     nearest, hitx.point(), hitx.normal(), tracked, null, Set.copyOf(keys), null, -1, hitx.material(), hitx.thicknessMm(), hitx
                  );
                  break;
               }
            }
         } else if (!round.victims.contains(entity.getUUID())
            && !(entity instanceof AircraftEntity)
            && (CrewProtection.airframeOf(entity) == null || CrewProtection.airframeOf(entity) instanceof Ah1zEntity)) {
            Entity resolved = (Entity)(CrewProtection.airframeOf(entity) instanceof Ah1zEntity craft ? craft : entity);
            if (!round.victims.contains(resolved.getUUID())) {
               double reach = round.proximity > 0.0 && LockTargets.air(entity) ? round.proximity : 0.0;
               AABB box = CrewProtection.vehicleOf(entity) != null ? CrewHits.body(entity.getBoundingBox()) : seenBox(entity, round.shooter).inflate(0.05 + reach);
               ivf.physics.math.Vec3 point = null;
               if (box.contains(minecraft(start))) {
                  point = start;
               } else {
                  Optional<Vec3> clip = box.clip(minecraft(start), minecraft(end));
                  if (clip.isPresent()) {
                     point = ForgeGeometry.physics(clip.get());
                  }
               }

               if (point != null) {
                  double fraction = point.subtract(start).length() / Math.max(1.0E-9, end.subtract(start).length());
                  if (fraction < nearest) {
                     nearest = fraction;
                     closest = new MountedWeapons.Contact(
                        fraction, point, round.velocity.normalized().multiply(-1.0), resolved, null, Set.of(), null, -1, null, 0.0
                     );
                  }
               }
            }
         }
      }

      for (AircraftEntity aircraft : level.getEntitiesOfClass(
         AircraftEntity.class, new AABB(minecraft(start), minecraft(end)).inflate(15.0), e -> validTarget(e, round) && !round.victims.contains(e.getUUID())
      )) {
         AircraftHitboxes.Hit hitxx = aircraft.hitboxCast(start, end);
         if (hitxx != null && !(hitxx.fraction() >= nearest)) {
            nearest = hitxx.fraction();
            closest = new MountedWeapons.Contact(
               nearest, hitxx.point(), round.velocity.normalized().multiply(-1.0), aircraft, null, Set.of(), null, -1, ArmorBallistics.Material.ALUMINUM, 2.0
            );
         }
      }

      return closest;
   }

   private static AABB seenBox(Entity target, LivingEntity shooter) {
      if (target instanceof ServerPlayer && shooter instanceof ServerPlayer) {
         if (!taczBoxResolved) {
            taczBoxResolved = true;

            try {
               taczBox = Class.forName("com.tacz.guns.util.HitboxHelper").getMethod("getFixedBoundingBox", Entity.class, Entity.class);
            } catch (LinkageError | ReflectiveOperationException var5) {
               taczBox = null;
            }
         }

         if (taczBox != null) {
            try {
               if (taczBox.invoke(null, target, shooter) instanceof AABB box) {
                  return box;
               }
            } catch (RuntimeException | ReflectiveOperationException var4) {
            }
         }
      }

      return target.getBoundingBox();
   }

   private static CompoundRaycast blockGeometry(ServerLevel level, BlockPos pos) {
      ArrayList<ShapeChild> parts = new ArrayList<>();
      int index = 0;

      for (AABB box : level.getBlockState(pos).getCollisionShape(level, pos).toAabbs()) {
         ivf.physics.math.Vec3 size = new ivf.physics.math.Vec3(box.getXsize(), box.getYsize(), box.getZsize()).multiply(0.5);
         if (!(size.x() <= 0.0) && !(size.y() <= 0.0) && !(size.z() <= 0.0)) {
            parts.add(
               new ShapeChild(
                  Integer.toString(index++),
                  new ivf.physics.math.Vec3((box.minX + box.maxX) / 2.0, (box.minY + box.maxY) / 2.0, (box.minZ + box.maxZ) / 2.0),
                  Quat.IDENTITY,
                  new ShapeSpec.Box(size)
               )
            );
         }
      }

      return parts.isEmpty() ? null : new CompoundRaycast(parts);
   }

   private static MountedWeapons.Contact blockContact(ServerLevel level, MountedWeapons.Round round, ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 end) {
      ivf.physics.math.Vec3 query = start;

      for (int skip = 0; skip < 16; skip++) {
         BlockHitResult block = new MountedWeapons.LoadedSight(level)
            .clip(new ClipContext(minecraft(query), minecraft(end), Block.COLLIDER, Fluid.NONE, round.shooter));
         if (block.getType() == Type.MISS) {
            return null;
         }

         BlockPos pos = block.getBlockPos();
         CompoundRaycast geometry = blockGeometry(level, pos);
         if (geometry == null) {
            return null;
         }

         List<CompoundRaycast.Interval> intervals = geometry.intervals(
            new ivf.physics.math.Vec3(pos.getX(), pos.getY(), pos.getZ()), Quat.IDENTITY, start, end
         );
         if (intervals.isEmpty()) {
            return null;
         }

         CompoundRaycast.Interval hit = intervals.get(0);
         if (!hit.startedInside() || !round.piercedBlocks.contains(pos)) {
            round.piercedBlocks.remove(pos);
            BlockState state = level.getBlockState(pos);
            String id = ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath();
            ArmorBallistics.Material material = id.contains("glass")
               ? ArmorBallistics.Material.GLASS
               : (
                  id.contains("iron") || id.contains("anvil") || id.contains("metal")
                     ? ArmorBallistics.Material.STEEL
                     : (
                        !id.contains("planks") && !id.contains("log") && !id.contains("wood") && !id.contains("fence") && !id.contains("leaves")
                           ? (
                              !id.contains("dirt") && !id.contains("sand") && !id.contains("mud") && !id.contains("snow")
                                 ? ArmorBallistics.Material.STONE
                                 : ArmorBallistics.Material.SOIL
                           )
                           : ArmorBallistics.Material.WOOD
                     )
               );
            double thickness = Math.max(
               1.0, (hit.exit() - hit.enter()) * end.subtract(start).length() * Math.abs(end.subtract(start).normalized().dot(hit.normal())) * 1000.0
            );
            return new MountedWeapons.Contact(
               hit.enter(),
               start.lerp(end, hit.enter()),
               hit.normal(),
               null,
               null,
               Set.of(),
               pos.immutable(),
               net.minecraft.world.level.block.Block.getId(state),
               material,
               thickness
            );
         }

         double exit = intervals.stream().filter(i -> i.startedInside()).mapToDouble(CompoundRaycast.Interval::exit).max().orElse(hit.exit());
         if (exit >= 1.0) {
            return null;
         }

         query = start.lerp(end, Math.min(1.0, exit + 1.0E-5));
      }

      return null;
   }

   private static void impact(MountedWeapons.Round round, MountedWeapons.Contact contact, ivf.physics.math.Vec3 incoming) {
      impact(round, contact, incoming, null);
   }

   private static void impact(MountedWeapons.Round round, MountedWeapons.Contact contact, ivf.physics.math.Vec3 incoming, ArmorBallistics.Outcome outcome) {
      if (round.shot.weapon() != HumveeWeaponSystem.Weapon.TOW && !round.lob) {
         sound((ServerLevel)round.vehicle.level(), contact.point, "weapon_impact");
      }

      effect(
         round,
         new MountedWeapons.Effect(
            round.vehicle.getUUID(),
            round.shot.weapon().ordinal(),
            round.position,
            incoming.normalized(),
            incoming,
            contact.point,
            true,
            round.shot.spec().explosion() > 0.0F && round.distance > 2.0,
            round.id,
            round.age,
            contact.normal,
            !(contact.target instanceof HumveeEntity) && !(contact.target instanceof Bmp2Entity)
               ? contact.state
               : BallisticDamage.surfaceState(contact.material),
            !(contact.target instanceof HumveeEntity) && !(contact.target instanceof Bmp2Entity) ? (contact.target != null ? 1 : 0) : 2,
            false,
            round.profile.diameterMm() >= 100.0
               ? 1
               : (
                  outcome != null && (contact.target instanceof HumveeEntity || contact.target instanceof Bmp2Entity)
                     ? MountedWeapons.Effect.bullet(round.profile.diameterMm(), outcome == ArmorBallistics.Outcome.PENETRATE)
                     : 0
               )
         )
      );
   }

   private static boolean envelope(HumveePicker.BallisticHit hit) {
      HumveeDamage.Part part = hit.part();
      return !hit.startedInside() && !hit.internal() && (part == null || part.panel() || hit.material() == ArmorBallistics.Material.GLASS);
   }

   private static boolean burstsInside(ArmorBallistics.Projectile profile, ArmorBallistics.Result result) {
      return profile.kind() == ArmorBallistics.Kind.EXPLOSIVE && result.effectiveThicknessMm() < profile.penetrationMm();
   }

   private static void inside(MountedWeapons.Round round, Entity target, double points, DamageSource source) {
      if (points > 0.0 && !target.isRemoved() && round.inside.add(target.getUUID())) {
         if (target instanceof HumveeEntity vehicle) {
            WeaponDamage.hull(vehicle, source, (float)(points * VehicleArmor.hullScale(vehicle.variant())));
         } else if (target instanceof Bmp2Entity tracked) {
            WeaponDamage.hull(tracked, source, (float)(points * tracked.hullScale()));
         }
      }
   }

   private static void spall(
      MountedWeapons.Round round,
      Entity target,
      ivf.physics.math.Vec3 point,
      ivf.physics.math.Vec3 velocity,
      ArmorBallistics.Kind kind,
      double joules,
      double remainingMm,
      DamageSource source
   ) {
      if (round.spalled.add(target.getUUID()) && !(velocity.lengthSquared() < 1.0E-12)) {
         ivf.physics.math.Vec3 direction = velocity.normalized();
         ArrayList<Entity> onLine = new ArrayList<>();

         for (CrewHits.Rider rider : CrewHits.onLine(target, point, point.add(direction.multiply(3.5)), round.shooter)) {
            onLine.add(rider.entity());
         }

         for (Entity hurt : CrewHits.spall(target, point, direction, kind, joules, remainingMm, source, onLine)) {
            crewImpact(round, hurt, point, ForgeGeometry.physics(hurt.getBoundingBox().getCenter()));
         }
      }
   }

   private static void burstInside(MountedWeapons.Round round, Entity target, MountedWeapons.Contact contact, DamageSource source) {
      double power = round.shot.spec().explosion();
      if (!(power > 0.0)) {
         power = 1.0;
      }

      CrewHits.insideBlast(
         target,
         contact.point.add(round.velocity.lengthSquared() > 1.0E-12 ? round.velocity.normalized().multiply(0.3) : ivf.physics.math.Vec3.ZERO),
         power,
         source
      );
   }

   public static void sparks(Entity vehicle, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 normal, ivf.physics.math.Vec3 direction) {
      sparks(vehicle, point, normal, direction, 0);
   }

   public static void sparks(Entity vehicle, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 normal, ivf.physics.math.Vec3 direction, int bullet) {
      if (vehicle.level() instanceof ServerLevel && point != null) {
         ivf.physics.math.Vec3 n = normal != null && normal.lengthSquared() > 1.0E-12 ? normal.normalized() : ivf.physics.math.Vec3.Y;
         ivf.physics.math.Vec3 d = direction != null && direction.lengthSquared() > 1.0E-12 ? direction.normalized() : n.multiply(-1.0);
         emit(
            vehicle,
            new MountedWeapons.Effect(
               vehicle.getUUID(),
               HumveeWeaponSystem.Weapon.M2.ordinal(),
               point,
               d,
               ivf.physics.math.Vec3.ZERO,
               point,
               true,
               false,
               ++projectileSequence,
               0,
               n,
               BallisticDamage.surfaceState(ArmorBallistics.Material.STEEL),
               2,
               false,
               bullet
            )
         );
      }
   }

   public static void cookOffBurst(Entity vehicle, ivf.physics.math.Vec3 point, double fireball) {
      if (vehicle.level() instanceof ServerLevel level) {
         emit(
            vehicle,
            new MountedWeapons.Effect(
               vehicle.getUUID(),
               HumveeWeaponSystem.Weapon.MK19.ordinal(),
               point,
               ivf.physics.math.Vec3.Y,
               ivf.physics.math.Vec3.ZERO,
               point,
               true,
               true,
               ++projectileSequence,
               0,
               ivf.physics.math.Vec3.Y,
               -1,
               0,
               false,
               MountedWeapons.Effect.cookOffCode(fireball)
            )
         );
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.EXPLOSION, point, 0.8F + level.random.nextFloat() * 0.3F);
      }
   }

   public static void destroyed(Bmp2Entity vehicle) {
      if (vehicle.level() instanceof ServerLevel level) {
         BodyState var5 = vehicle.assembly().owner().physics().state(vehicle.rig().hull());
         boolean cookOff = vehicle.cookedOff();
         ivf.physics.math.Vec3 centre = cookOff ? vehicle.stowagePoint() : var5.position();
         VehicleAudioNetwork.emit(
            level,
            cookOff ? VehicleAcoustics.Kind.BLAST_HEAVY : VehicleAcoustics.Kind.EXPLOSION,
            cookOff ? centre : var5.position().add(new ivf.physics.math.Vec3(0.0, 1.0, 0.0)),
            1.0F
         );
         trackedEffects.accept(
            vehicle,
            new MountedWeapons.Effect(
               vehicle.getUUID(),
               HumveeWeaponSystem.Weapon.M2.ordinal(),
               centre,
               var5.rotation().rotate(ivf.physics.math.Vec3.Z),
               var5.linearVelocity(),
               var5.position(),
               true,
               true,
               ++projectileSequence,
               0,
               null,
               -1,
               3,
               false,
               cookOff ? MountedWeapons.Effect.cookOffCode(vehicle.cookOffFireball()) : 0
            )
         );
      }
   }

   public static void trackedBullet(Bmp2Entity vehicle, DamageSource source, float amount) {
      Entity bullet = source.getDirectEntity();
      if (bullet != null && !vehicle.isRemoved()) {
         double damage = fullDamage(bullet, amount);
         BulletRules.Tier tier = BulletRules.Tier.of(damage);
         double calibre = BulletCalibre.of(ammoOf.apply(bullet), damage);
         boolean light = tier == BulletRules.Tier.LIGHT || BulletArmour.stops(vehicle, bullet, damage);
         ivf.physics.math.Vec3 motion = ForgeGeometry.physics(bullet.getDeltaMovement());
         if (!(motion.lengthSquared() < 1.0E-8)) {
            ivf.physics.math.Vec3 direction = motion.normalized();
            ivf.physics.math.Vec3 position = ForgeGeometry.physics(bullet.position());
            ivf.physics.math.Vec3 start = position.subtract(direction.multiply(4.0));
            ivf.physics.math.Vec3 end = position.add(direction.multiply(8.0));
            ArmorBallistics.Projectile projectile = BulletRules.projectile(damage);
            ivf.physics.math.Vec3 velocity = direction.multiply(800.0);
            LivingEntity shooter = source.getEntity() instanceof LivingEntity living ? living : null;
            long id = ++projectileSequence;
            int solid = 0;
            double covered = -1.0;
            boolean first = true;
            ivf.physics.math.Vec3 last = start;

            for (TrackedBallistics.Hit hit : vehicle.assembly().ballistics().cast(start, end)) {
               if (!hit.startedInside() && !(hit.fraction() < covered - 1.0E-6)) {
                  covered = Math.max(covered, hit.exit());
                  if (++solid > tier.layers()) {
                     break;
                  }

                  ArmorBallistics.Result result = ArmorBallistics.hit(
                     projectile, velocity, hit.velocity(), hit.normal(), hit.material(), hit.thicknessMm(), 0.0
                  );
                  if (first) {
                     InspectionService.beginTrackedHit(shooter, id, vehicle);
                     boolean through = !light && result.outcome() == ArmorBallistics.Outcome.PENETRATE;
                     sparks(vehicle, hit.point(), hit.normal(), velocity, MountedWeapons.Effect.bullet(calibre, through));
                     bulletMark(vehicle, hit, calibre, through);
                     first = false;
                  }

                  InspectionService.hitTracked(shooter, id, vehicle, last, hit.point(), hit.module(), result.outcome());
                  last = hit.point();
                  if (light) {
                     break;
                  }

                  if (hit.module() != TrackedBallistics.Module.STRUCTURE) {
                     TrackedBallistics.apply(vehicle, hit, result, velocity, projectile, source);
                  }

                  if (result.outcome() != ArmorBallistics.Outcome.PENETRATE) {
                     break;
                  }

                  if (hit.envelope()) {
                     vehicle.applyHullDamage((float)(BulletRules.hullDamage(damage) * vehicle.hullScale()), source);
                     ArrayList<Entity> line = new ArrayList<>();

                     for (CrewHits.Rider rider : CrewHits.onLine(vehicle, hit.point(), hit.point().add(direction.multiply(3.5)), source.getEntity())) {
                        line.add(rider.entity());
                     }

                     for (Entity hurt : CrewHits.spall(
                        vehicle, hit.point(), direction, ArmorBallistics.Kind.KINETIC, projectile.energy(result.velocity().length()), 0.0, source, line
                     )) {
                        Integer seat = vehicle.seatMap().get(hurt.getUUID());
                        if (seat != null) {
                           InspectionService.hitTrackedCrew(shooter, id, vehicle, seat, hit.point(), ForgeGeometry.physics(hurt.getBoundingBox().getCenter()));
                        }
                     }

                     List<CrewHits.Rider> onLine = CrewHits.onLine(vehicle, hit.point(), hit.point().add(direction.multiply(3.5)), source.getEntity());
                     if (!onLine.isEmpty()) {
                        CrewHits.Rider rider = onLine.get(0);
                        float hurtx = ModuleRules.directDamage(damage, projectile.energy(result.velocity().length()) / projectile.energy(800.0));
                        if (CrewHits.hit(rider.entity(), source, hurtx)) {
                           Integer seat = vehicle.seatMap().get(rider.entity().getUUID());
                           if (seat != null) {
                              InspectionService.hitTrackedCrew(shooter, id, vehicle, seat, hit.point(), rider.point());
                           }
                        }
                     }
                     break;
                  }

                  velocity = result.velocity();
               }
            }

            if (shooter != null) {
               InspectionService.endShot(shooter, id, last);
            }
         }
      }
   }

   public static void detached(
      HumveeEntity vehicle, HumveeDamage.Part part, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 normal, ivf.physics.math.Vec3 velocity
   ) {
      effects.accept(
         vehicle,
         new MountedWeapons.Effect(
            vehicle.getUUID(),
            HumveeWeaponSystem.Weapon.M2.ordinal(),
            point,
            normal,
            velocity,
            point,
            true,
            false,
            ++projectileSequence,
            0,
            normal,
            BallisticDamage.surfaceState(ArmorBallistics.Material.STEEL),
            4,
            false,
            0,
            part.ordinal()
         )
      );
   }

   private static double jetLength(ArmorBallistics.Projectile profile) {
      return !heavyCharge(profile) && !(profile.diameterMm() >= 80.0) ? 1.0 : 4.0;
   }

   private static float jetDamage(ArmorBallistics.Projectile profile) {
      return WeaponBalance.body(profile);
   }

   private static double jetSpeed(ArmorBallistics.Projectile profile) {
      return heavyCharge(profile) ? 5000.0 : 400.0;
   }

   private static double jetSpeed(HumveeWeaponSystem.Weapon weapon, ArmorBallistics.Projectile profile) {
      return weapon == HumveeWeaponSystem.Weapon.TOW ? 5000.0 : jetSpeed(profile);
   }

   private static boolean heavyCharge(ArmorBallistics.Projectile profile) {
      return profile.penetrationMm() >= 300.0;
   }

   public static void heatWarhead(
      Entity vehicle,
      LivingEntity shooter,
      ivf.physics.math.Vec3 point,
      ivf.physics.math.Vec3 axis,
      ArmorBallistics.Projectile profile,
      WeaponDamage.Source source
   ) {
      if (vehicle.level() instanceof ServerLevel level && profile != null && profile.kind() == ArmorBallistics.Kind.HEAT) {
         ivf.physics.math.Vec3 direction = axis.normalized();
         HumveeWeaponSystem.Spec spec = new HumveeWeaponSystem.Spec(
            1,
            1,
            1.0,
            profile.referenceSpeed(),
            WeaponBalance.body(profile),
            0.0F,
            -180.0F,
            180.0F,
            -90.0F,
            90.0F,
            0.0F,
            0.0F,
            ivf.physics.math.Vec3.ZERO,
            ivf.physics.math.Vec3.ZERO,
            ivf.physics.math.Vec3.ZERO
         );
         MountedWeapons.Round round = new MountedWeapons.Round(
            vehicle,
            shooter,
            null,
            new HumveeWeaponSystem.Shot(HumveeWeaponSystem.Weapon.TOW, spec, 0.0F, 0.0F, 0L),
            point,
            direction.multiply(profile.referenceSpeed()),
            QmpTowFlight.facing(direction),
            profile,
            source
         );
         round.replayStart = point.subtract(direction.multiply(0.1));
         ivf.physics.math.Vec3 from = point.subtract(direction.multiply(0.25));
         MountedWeapons.Contact first = contact(level, round, from, from.add(direction.multiply(4.0)));
         if (first != null) {
            heatJet(level, round, first, source);
         }
      }
   }

   private static void heatJet(ServerLevel level, MountedWeapons.Round round, MountedWeapons.Contact first, DamageSource source) {
      ivf.physics.math.Vec3 direction = round.velocity.normalized();
      ArmorBallistics.Projectile profile = round.profile;
      HumveeWeaponSystem.Weapon weapon = round.shot.weapon();
      double penetration = profile.penetrationMm();
      double travel = 0.0;
      double reach = jetLength(profile);
      ivf.physics.math.Vec3 start = first.point.subtract(direction.multiply(0.001));
      LinkedHashMap<Entity, Double> burnt = new LinkedHashMap<>();

      for (int layers = 0; layers < 32 && travel < reach && penetration > 0.0; layers++) {
         ivf.physics.math.Vec3 end = start.add(direction.multiply(reach - travel));
         MountedWeapons.Contact hit = contact(level, round, start, end);
         if (hit == null) {
            break;
         }

         double length = hit.point.subtract(start).length();
         travel += length;
         if (hit.target instanceof AircraftEntity aircraft) {
            ArmorBallistics.Projectile remaining = new ArmorBallistics.Projectile(
               profile.massKg(), profile.diameterMm(), profile.referenceSpeed(), penetration, ArmorBallistics.Kind.HEAT
            );
            aircraft.round(
               hit.point,
               direction.multiply(jetSpeed(weapon, profile)),
               remaining,
               (float)(WeaponBalance.aircraft(profile, profile.referenceSpeed()) * penetration / profile.penetrationMm()),
               source
            );
            round.victims.add(aircraft.getUUID());
            penetration *= 0.8;
         } else if (hit.target != null && !(hit.target instanceof HumveeEntity) && !(hit.target instanceof Bmp2Entity)) {
            crewImpact(round, hit.target, start, hit.point);
            damage(hit.target, (float)(jetDamage(profile) * penetration / profile.penetrationMm()), source);
            round.victims.add(hit.target.getUUID());
            penetration *= 0.8;
            WeaponNetwork.entityHit(round.shooter, hit.target, hit.point, direction);
         } else {
            HumveePicker.BallisticHit armor = hit.armor;
            ivf.physics.math.Vec3 jet = direction.multiply(jetSpeed(profile));
            ArmorBallistics.Result result = ArmorBallistics.hit(
               profile,
               jet,
               armor == null ? ivf.physics.math.Vec3.ZERO : armor.surfaceVelocity(),
               hit.normal,
               armor == null ? hit.material : armor.material(),
               armor == null ? (hit.tracked != null ? hit.tracked.thicknessFor(profile.kind()) : hit.thickness) : armor.thicknessFor(profile.kind()),
               penetration
            );
            if (hit.target instanceof HumveeEntity target) {
               report(round, target, armor, result);
               InspectionService.beginHit(round.shooter, round.id, target);
               BallisticDamage.apply(target, armor, result, jet, profile, source);
               mark(round, target, hit, result.outcome());
               InspectionService.hit(round.shooter, round.id, target, layers == 0 ? round.replayStart : start, hit.point, armor.part(), result.outcome());
               round.entered.addAll(hit.layers);
               double into = result.outcome() != ArmorBallistics.Outcome.PENETRATE
                  ? 0.0
                  : (
                     envelope(armor)
                        ? 1.0
                        : (armor.part() == HumveeDamage.Part.TURRET && !armor.startedInside() && ModuleRules.enclosedTurret(target.variant()) ? 0.6 : 0.0)
                  );
               if (into > 0.0) {
                  burnt.putIfAbsent(target, into * VehicleArmor.heatPoints(result.remainingPenetrationMm()));
                  spall(round, target, hit.point, direction, ArmorBallistics.Kind.HEAT, 0.0, result.remainingPenetrationMm(), source);
               }
            } else if (hit.target instanceof Bmp2Entity targetx) {
               report(round, targetx, hit.tracked, result);
               InspectionService.beginTrackedHit(round.shooter, round.id, targetx);
               TrackedBallistics.apply(targetx, hit.tracked, result, jet, profile, source);
               mark(round, targetx, hit, result.outcome());
               InspectionService.hitTracked(
                  round.shooter, round.id, targetx, layers == 0 ? round.replayStart : start, hit.point, hit.tracked.module(), result.outcome()
               );
               round.entered.addAll(hit.layers);
               if (result.outcome() == ArmorBallistics.Outcome.PENETRATE && hit.tracked.envelope() && !hit.tracked.startedInside()) {
                  burnt.putIfAbsent(targetx, VehicleArmor.heatPoints(result.remainingPenetrationMm()));
                  spall(round, targetx, hit.point, direction, ArmorBallistics.Kind.HEAT, 0.0, result.remainingPenetrationMm(), source);
               }
            } else {
               round.piercedBlocks.add(hit.block);
            }

            penetration = result.remainingPenetrationMm();
            if (result.outcome() == ArmorBallistics.Outcome.STOP) {
               break;
            }
         }

         start = hit.point.add(direction.multiply(0.003));
         travel += 0.003;
      }

      burnt.forEach((targetxx, points) -> inside(round, targetxx, points, source));
   }

   public static ivf.physics.math.Vec3 handheldWarhead(
      ServerLevel level,
      Entity rocket,
      LivingEntity shooter,
      ivf.physics.math.Vec3 start,
      ivf.physics.math.Vec3 end,
      ivf.physics.math.Vec3 velocity,
      ArmorBallistics.Projectile profile,
      float directDamage,
      double travelled
   ) {
      HumveeWeaponSystem.Spec spec = new HumveeWeaponSystem.Spec(
         1,
         0,
         0.0,
         Math.max(1.0, velocity.length()),
         directDamage,
         0.0F,
         -180.0F,
         180.0F,
         -90.0F,
         90.0F,
         0.0F,
         0.0F,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.ZERO
      );
      MountedWeapons.Round round = new MountedWeapons.Round(
         rocket,
         shooter,
         null,
         new HumveeWeaponSystem.Shot(HumveeWeaponSystem.Weapon.MK19, spec, 0.0F, 0.0F, 0L),
         start,
         velocity,
         QmpTowFlight.facing(velocity),
         profile
      );
      round.distance = travelled;
      MountedWeapons.Contact contact = contact(level, round, start, end);
      if (contact == null) {
         return null;
      } else {
         WeaponDamage.Source source = round.source;
         round.position = contact.point;
         round.replayStart = start;
         if (profile.kind() == ArmorBallistics.Kind.HEAT) {
            heatJet(level, round, contact, source);
         } else if (contact.target instanceof HumveeEntity target) {
            ArmorBallistics.Result result = ArmorBallistics.hit(
               profile, velocity, contact.armor.surfaceVelocity(), contact.normal, contact.armor.material(), contact.armor.thicknessMm(), 0.0
            );
            report(round, target, contact.armor, result);
            InspectionService.beginHit(shooter, round.id, target);
            BallisticDamage.apply(target, contact.armor, result, velocity, profile, source);
            InspectionService.hit(shooter, round.id, target, start, contact.point, contact.armor.part(), result.outcome());
            if (burstsInside(profile, result) && envelope(contact.armor)) {
               inside(round, target, 30.0, source);
               burstInside(round, target, contact, source);
            }
         } else if (contact.target instanceof Bmp2Entity targetx) {
            TrackedBallistics.Hit hit = contact.tracked;
            ArmorBallistics.Result result = ArmorBallistics.hit(
               profile, velocity, hit.velocity(), contact.normal, hit.material(), hit.thicknessFor(profile.kind()), 0.0
            );
            report(round, targetx, hit, result);
            InspectionService.beginTrackedHit(shooter, round.id, targetx);
            TrackedBallistics.apply(targetx, hit, result, velocity, profile, source);
            InspectionService.hitTracked(shooter, round.id, targetx, start, contact.point, hit.module(), result.outcome());
            if (burstsInside(profile, result) && hit.envelope() && !hit.startedInside()) {
               inside(round, targetx, 30.0, source);
               burstInside(round, targetx, contact, source);
            }
         }

         if (contact.target != null
            && !(contact.target instanceof HumveeEntity)
            && !(contact.target instanceof Bmp2Entity)
            && !round.victims.contains(contact.target.getUUID())) {
            damage(contact.target, directDamage, source);
         }

         if (shooter != null) {
            InspectionService.endShot(shooter, round.id, contact.point);
         }

         return contact.point;
      }
   }

   private static String taczAmmoId(Entity bullet) {
      if (bullet == null) {
         return null;
      } else {
         try {
            if (!taczAmmoResolved) {
               taczAmmoResolved = true;

               try {
                  taczAmmo = Class.forName("com.tacz.guns.entity.EntityKineticBullet").getMethod("getAmmoId");
               } catch (LinkageError | ReflectiveOperationException var2) {
                  taczAmmo = null;
               }
            }

            if (taczAmmo != null && taczAmmo.getDeclaringClass().isInstance(bullet)) {
               Object id = taczAmmo.invoke(bullet);
               return id == null ? null : id.toString();
            }
         } catch (RuntimeException | ReflectiveOperationException var3) {
         }

         return null;
      }
   }

   public static boolean taczWarhead(Entity vehicle, DamageSource source) {
      Entity rocket = source == null ? null : source.getDirectEntity();
      if (rocket != null && vehicle != null && !vehicle.isRemoved() && vehicle.level() instanceof ServerLevel level) {
         String ammo = ammoOf.apply(rocket);
         ArmorBallistics.Projectile profile = ammo == null ? null : TACZ_WARHEADS.get(ammo);
         if (profile == null) {
            return false;
         } else if (rocket.getPersistentData().getBoolean("IvfWarhead")) {
            return true;
         } else {
            ivf.physics.math.Vec3 motion = ForgeGeometry.physics(rocket.getDeltaMovement());
            if (motion.lengthSquared() < 1.0E-8) {
               return false;
            } else {
               ivf.physics.math.Vec3 direction = motion.normalized();
               ivf.physics.math.Vec3 position = ForgeGeometry.physics(rocket.position());
               LivingEntity shooter = source.getEntity() instanceof LivingEntity living ? living : null;
               if (shooter != null && shooter.getVehicle() == vehicle) {
                  return false;
               } else {
                  ivf.physics.math.Vec3 hit = handheldWarhead(
                     level,
                     rocket,
                     shooter,
                     position.subtract(direction.multiply(4.0)),
                     position.add(direction.multiply(8.0)),
                     direction.multiply(300.0),
                     profile,
                     20.0F,
                     30.0
                  );
                  if (hit == null) {
                     return false;
                  } else {
                     rocket.getPersistentData().putBoolean("IvfWarhead", true);
                     return true;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   public static boolean groundVehicle(Entity entity) {
      return (entity instanceof HumveeEntity || entity instanceof Bmp2Entity) && entity.isAlive();
   }

   public static boolean externalDamage(HumveeEntity vehicle, DamageSource source, float amount) {
      if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK)) {
         BodyState root = VehicleWorld.get(vehicle.level()).root(vehicle);
         Vec3 location = source.getSourcePosition();
         ivf.physics.math.Vec3 origin = location == null ? root.worldPoint(new ivf.physics.math.Vec3(0.0, 1.0, 3.0)) : ForgeGeometry.physics(location);
         if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            ivf.physics.math.Vec3 centre = CrewProtection.detonation(source);
            double charge = VehicleExplosions.customCharge(source);
            if (DroneBlastWave.wave(source) != null) {
               ivf.physics.math.Vec3 at = centre != null ? centre : origin;
               if (DroneBlastWave.gap(vehicle.getBoundingBox(), ForgeGeometry.minecraft(at)) < 1.0) {
                  at = VehicleExplosions.struck(vehicle, at, source);
               }

               DroneBlastWave.strike(
                  vehicle,
                  at,
                  source,
                  VehicleExplosions.fpvTargetPoints(vehicle, source, amount, vehicle.variant().modelId(), 400.0, VehicleArmor.hullScale(vehicle.variant()), 1.5)
               );
               if (charge > 0.0 && !vehicle.isRemoved()) {
                  VehicleExplosions.blast(vehicle, at, charge, source);
               }

               return true;
            } else {
               if (charge > 0.0) {
                  ivf.physics.math.Vec3 atx = centre != null ? centre : origin;
                  if (VehicleExplosions.droneBlast(source)) {
                     atx = VehicleExplosions.struck(vehicle, atx, source);
                  }

                  VehicleExplosions.blast(vehicle, atx, charge, source);
                  if (!VehicleExplosions.droneBlast(source) || vehicle.isRemoved()) {
                     double hull = ThrownObjects.grenadeHull(source, charge, DroneBlastWave.gap(vehicle.getBoundingBox(), ForgeGeometry.minecraft(atx)));
                     if (hull > 0.0 && !vehicle.isRemoved()) {
                        vehicle.applyWeaponDamage((float)(hull * VehicleArmor.hullScale(vehicle.variant())), source);
                     }

                     return true;
                  }
               } else {
                  BallisticDamage.blast(vehicle, centre != null ? centre : origin, amount * 1200.0F, source);
               }

               double drone = VehicleExplosions.droneHullPointsWheeled(source, amount);
               double armoured = VehicleExplosions.fpvTargetPoints(
                  vehicle, source, amount, vehicle.variant().modelId(), 400.0, VehicleArmor.hullScale(vehicle.variant()), 1.5
               );
               if (armoured >= 0.0) {
                  drone = armoured;
               } else {
                  drone *= KitGuard.drone(vehicle, source);
               }

               if (drone > 0.0 && !vehicle.isRemoved()) {
                  vehicle.applyWeaponDamage((float)(drone * VehicleArmor.hullScale(vehicle.variant())), source);
               }

               return true;
            }
         } else {
            Entity direct = source.getDirectEntity();
            ivf.physics.math.Vec3 direction = direct != null && direct.getDeltaMovement().lengthSqr() > 1.0E-8
               ? ForgeGeometry.physics(direct.getDeltaMovement())
               : root.worldPoint(new ivf.physics.math.Vec3(0.0, 1.0, 0.0)).subtract(origin);
            direction = direction.lengthSquared() > 1.0E-12 ? direction.normalized() : root.rotation().rotate(ivf.physics.math.Vec3.Z);
            ivf.physics.math.Vec3 start = direct != null && direct != source.getEntity() ? origin.subtract(direction.multiply(1.0)) : origin;
            ivf.physics.math.Vec3 end = start.add(direction.multiply(Math.max(4.0, start.subtract(root.position()).length() + 3.0)));
            List<HumveePicker.BallisticHit> layers = VehicleWorld.get(vehicle.level()).ballistic(vehicle, start, end);
            if (BallisticDamage.gunBullet(source) && source.getEntity() != null && source.getEntity().getVehicle() == vehicle) {
               return false;
            } else if (BallisticDamage.gunBullet(source) && taczWarhead(vehicle, source)) {
               return true;
            } else if (BallisticDamage.gunBullet(source)) {
               return gunBullet(vehicle, source, amount, layers, start, end, direction);
            } else {
               HumveePicker.BallisticHit hit = layers.stream().findFirst().orElse(null);
               if (hit == null) {
                  return false;
               } else {
                  double speed = direct != null ? Math.max(10.0, direct.getDeltaMovement().length() * 20.0) : 10.0;
                  ArmorBallistics.Projectile projectile = new ArmorBallistics.Projectile(
                     0.08, 8.0, 60.0, Math.max(0.1, amount * 0.12), ArmorBallistics.Kind.KINETIC
                  );
                  ivf.physics.math.Vec3 velocity = direction.multiply(speed);
                  ArmorBallistics.Result result = ArmorBallistics.hit(
                     projectile, velocity, hit.surfaceVelocity(), hit.normal(), hit.material(), hit.thicknessMm(), 0.0
                  );
                  long id = ++projectileSequence;
                  LivingEntity shooter = source.getEntity() instanceof LivingEntity living ? living : null;
                  InspectionService.beginHit(shooter, id, vehicle);
                  BallisticDamage.apply(vehicle, hit, result, velocity, projectile, source);
                  smallArms(vehicle, source, amount, hit, velocity);
                  if (hit.material() == ArmorBallistics.Material.GLASS && result.outcome() == ArmorBallistics.Outcome.PENETRATE) {
                     throughGlass(vehicle, source, amount, hit.point(), direction);
                  }

                  if (shooter != null) {
                     InspectionService.hit(shooter, id, vehicle, start, hit.point(), hit.part(), result.outcome());
                     InspectionService.endShot(shooter, id, hit.point());
                  }

                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static void throughGlass(HumveeEntity vehicle, DamageSource source, float amount, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 direction) {
      carry(vehicle, source, amount, point, direction, 4.5, true);
   }

   private static void carry(
      HumveeEntity vehicle, DamageSource source, float amount, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 direction, double range, boolean splinters
   ) {
      if (vehicle.level() instanceof ServerLevel level) {
         Entity bullet = source.getDirectEntity();
         if (bullet == null || vehicle.countGlassBullet(bullet.getId())) {
            Vec3 start = ForgeGeometry.minecraft(point);
            Vec3 end = start.add(ForgeGeometry.minecraft(direction).scale(range));
            if (splinters) {
               level.levelEvent(2001, BlockPos.containing(start), net.minecraft.world.level.block.Block.getId(Blocks.GLASS.defaultBlockState()));
            }

            Entity victim = null;
            double best = Double.MAX_VALUE;

            for (Entity passenger : vehicle.getPassengers()) {
               if (passenger != source.getEntity() && passenger.isAlive()) {
                  Optional<Vec3> clip = passenger.getBoundingBox().inflate(0.1).clip(start, end);
                  if (clip.isPresent()) {
                     double d = start.distanceToSqr(clip.get());
                     if (d < best) {
                        best = d;
                        victim = passenger;
                     }
                  }
               }
            }

            if (victim != null && CrewProtection.carried(victim, source)) {
               CrewProtection.hurtResolved(victim, source, (float)(amount * 0.85));
            }
         }
      }
   }

   public static double fullDamage(Entity bullet, float amount) {
      if (bullet == null) {
         return amount;
      } else {
         try {
            if (!gunDamageResolved) {
               gunDamageResolved = true;

               try {
                  gunDamage = Class.forName("com.tacz.guns.entity.EntityKineticBullet").getMethod("getDamage", Vec3.class);
               } catch (LinkageError | ReflectiveOperationException var4) {
                  gunDamage = null;
               }
            }

            if (gunDamage != null
               && gunDamage.getDeclaringClass().isInstance(bullet)
               && gunDamage.invoke(bullet, bullet.position()) instanceof Float f
               && Float.isFinite(f)
               && f > 0.0F) {
               return Math.max(f, amount);
            }
         } catch (RuntimeException | ReflectiveOperationException var5) {
         }

         return amount;
      }
   }

   private static boolean gunBullet(
      HumveeEntity vehicle,
      DamageSource source,
      float amount,
      List<HumveePicker.BallisticHit> layers,
      ivf.physics.math.Vec3 start,
      ivf.physics.math.Vec3 end,
      ivf.physics.math.Vec3 direction
   ) {
      return gunBullet(vehicle, source, amount, layers, start, end, direction, false);
   }

   private static boolean gunBullet(
      HumveeEntity vehicle,
      DamageSource source,
      float amount,
      List<HumveePicker.BallisticHit> layers,
      ivf.physics.math.Vec3 start,
      ivf.physics.math.Vec3 end,
      ivf.physics.math.Vec3 direction,
      boolean fragment
   ) {
      Entity bullet = source.getDirectEntity();
      if (bullet != null && !vehicle.countBullet(bullet.getId())) {
         return true;
      } else {
         double damage = fullDamage(bullet, amount);
         double calibre = BulletCalibre.of(ammoOf.apply(bullet), damage);
         LivingEntity shooter = source.getEntity() instanceof LivingEntity living ? living : null;
         long id = ++projectileSequence;
         if (layers.isEmpty()) {
            carry(vehicle, source, (float)damage, start, direction, Math.max(4.0, end.subtract(start).length()), false);
            return false;
         } else {
            BulletRules.Tier tier = BulletRules.Tier.of(damage);
            boolean armoured = vehicle.variant().armored();
            boolean soft = vehicle.variant().soft();
            boolean kitMet = false;
            int reach = tier.layers() + (soft ? 3 : 0);
            boolean proof = BulletArmour.stops(vehicle, bullet, damage);
            if (proof) {
               reach = 1;
            }

            ArmorBallistics.Projectile projectile = BulletRules.projectile(damage);
            ivf.physics.math.Vec3 velocity = direction.multiply(800.0);
            EnumSet<HumveeDamage.Part> counted = EnumSet.noneOf(HumveeDamage.Part.class);
            InspectionService.beginHit(shooter, id, vehicle);
            List<CrewHits.Rider> riders = CrewHits.onLine(vehicle, start, end, source.getEntity());
            int nextRider = 0;
            int solid = 0;
            boolean struck = false;
            boolean stopped = false;
            boolean glassPassed = false;
            boolean sparked = false;
            boolean spalledCrew = false;
            double covered = -1.0;
            ivf.physics.math.Vec3 last = layers.get(0).point();

            for (HumveePicker.BallisticHit layer : layers) {
               if (vehicle.isRemoved()) {
                  break;
               }

               if (nextRider < riders.size() && riders.get(nextRider).fraction() <= layer.fraction()) {
                  reachRider(vehicle, source, damage, projectile, velocity, glassPassed, riders.get(nextRider), shooter, id, last);
                  stopped = true;
                  break;
               }

               if (!soft || !layer.kit()) {
                  boolean glass = layer.material() == ArmorBallistics.Material.GLASS;
                  boolean sameWall = layer.fraction() < covered - 1.0E-6;
                  covered = Math.max(covered, layer.exit());
                  if (!glass && !sameWall && solid >= reach) {
                     stopped = true;
                     break;
                  }

                  double thickness = layer.thicknessMm() * (!soft || glass || layer.internal() || layer.part() != null && !layer.part().panel() ? 1.0 : 0.4);
                  ArmorBallistics.Result result = sameWall
                     ? null
                     : ArmorBallistics.hit(projectile, velocity, layer.surfaceVelocity(), layer.normal(), layer.material(), thickness, 0.0);
                  ArmorBallistics.Outcome outcome = result == null ? ArmorBallistics.Outcome.PENETRATE : result.outcome();
                  if (proof && !glass && result != null && outcome == ArmorBallistics.Outcome.PENETRATE) {
                     outcome = ArmorBallistics.Outcome.STOP;
                  }

                  if (glass) {
                     if (VehicleGlass.window(vehicle, layer)) {
                        VehicleGlass.struck(vehicle, layer, GlassState.points(damage), outcome == ArmorBallistics.Outcome.PENETRATE, fragment ? 3.0 : calibre);
                     } else if (layer.glassPane() >= 0 && layer.thicknessMm() > 0.0) {
                        windowHit(vehicle, layer, damage);
                     }

                     if (outcome == ArmorBallistics.Outcome.PENETRATE && layer.thicknessMm() > 0.0) {
                        glassPassed = true;
                     }
                  } else {
                     if (!sameWall) {
                        solid++;
                     }

                     struck = true;
                     if (!sparked && !layer.internal()) {
                        sparks(
                           vehicle,
                           layer.point(),
                           layer.normal(),
                           velocity,
                           MountedWeapons.Effect.bullet(calibre, outcome == ArmorBallistics.Outcome.PENETRATE)
                        );
                        sparked = true;
                        bulletMark(vehicle, layer, calibre, outcome == ArmorBallistics.Outcome.PENETRATE);
                     }
                  }

                  HumveeDamage.Part part = layer.part();
                  if (part != null && !glass && (!proof || !part.internal()) && counted.add(part)) {
                     int points = BulletRules.count(part, damage, armoured);
                     if (soft && part.internal()) {
                        points = (int)Math.round(points * 1.5);
                     }

                     if (points > 0) {
                        double joules = Math.min(5000.0, Math.max(600.0, damage * 60.0));
                        BulletRules.Effect effect = vehicle.bulletPoints(
                           part, points, source, new BallisticDamage.Separation(layer.point(), velocity, layer.normal(), joules)
                        );
                        if (effect == BulletRules.Effect.BURST && vehicle.level() instanceof ServerLevel level) {
                           VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.IMPACT, layer.point(), 1.0F);
                        }

                        push(
                           vehicle,
                           part,
                           layer,
                           result == null ? ivf.physics.math.Vec3.ZERO : velocity.subtract(result.velocity()).multiply(projectile.massKg())
                        );
                     }

                     if (part.internal()) {
                        ModuleHits.struck(
                           vehicle,
                           part,
                           layer.point(),
                           layer.normal(),
                           velocity,
                           ArmorBallistics.Kind.KINETIC,
                           projectile.energy((result == null ? velocity : result.velocity()).length()),
                           0.0,
                           outcome == ArmorBallistics.Outcome.PENETRATE,
                           source
                        );
                     }
                  }

                  if (!sameWall && shooter != null) {
                     InspectionService.hit(shooter, id, vehicle, layer == layers.get(0) ? start : last, layer.point(), part, outcome);
                  }

                  last = layer.point();
                  if (result != null) {
                     if (outcome != ArmorBallistics.Outcome.PENETRATE) {
                        stopped = true;
                        break;
                     }

                     velocity = result.velocity();
                     if (!glass && !layer.internal() && tier.ordinal() >= BulletRules.Tier.HEAVY.ordinal() && (part == null || part.panel()) && !spalledCrew) {
                        spalledCrew = true;
                        ArrayList<Entity> line = new ArrayList<>();

                        for (int i = nextRider; i < riders.size(); i++) {
                           line.add(riders.get(i).entity());
                        }

                        for (Entity hurt : CrewHits.spall(
                           vehicle, layer.point(), direction, ArmorBallistics.Kind.KINETIC, projectile.energy(velocity.length()), 0.0, source, line
                        )) {
                           Integer seat = vehicle.seatMap().get(hurt.getUUID());
                           if (seat != null) {
                              InspectionService.hitCrew(shooter, id, vehicle, seat, layer.point(), ForgeGeometry.physics(hurt.getBoundingBox().getCenter()));
                           }
                        }
                     }
                  }
               } else if (!kitMet) {
                  kitMet = true;
                  damage *= BulletRules.kitShare(layer.material(), layer.thicknessMm() * layer.material().resistance);
                  projectile = BulletRules.projectile(damage);
               }
            }

            if (!stopped && !vehicle.isRemoved() && nextRider < riders.size()) {
               reachRider(vehicle, source, damage, projectile, velocity, glassPassed, riders.get(nextRider), shooter, id, last);
            }

            float hull = soft ? BulletRules.softHullDamage(damage) : BulletRules.hullDamage(damage);
            if (fragment && struck && !proof) {
               hull = ThrownObjects.ofBurst(vehicle, hull);
            }

            if (struck && hull > 0.0F && !proof && !vehicle.isRemoved()) {
               vehicle.applyWeaponDamage((float)(hull * VehicleArmor.hullScale(vehicle.variant())), source);
            }

            if (shooter != null) {
               InspectionService.endShot(shooter, id, last);
            }

            return true;
         }
      }
   }

   static void fragment(
      HumveeEntity vehicle,
      DamageSource source,
      float points,
      List<HumveePicker.BallisticHit> layers,
      ivf.physics.math.Vec3 start,
      ivf.physics.math.Vec3 end,
      ivf.physics.math.Vec3 direction
   ) {
      gunBullet(vehicle, source, points, layers, start, end, direction, true);
   }

   static void fragment(Bmp2Entity vehicle, TrackedBallistics.Hit hit, double points, ivf.physics.math.Vec3 direction) {
      double calibre = BulletCalibre.of(null, points);
      sparks(vehicle, hit.point(), hit.normal(), direction.multiply(800.0), MountedWeapons.Effect.bullet(calibre, false));
      bulletMark(vehicle, hit, calibre, false);
   }

   private static void reachRider(
      HumveeEntity vehicle,
      DamageSource source,
      double damage,
      ArmorBallistics.Projectile projectile,
      ivf.physics.math.Vec3 velocity,
      boolean glass,
      CrewHits.Rider rider,
      LivingEntity shooter,
      long id,
      ivf.physics.math.Vec3 from
   ) {
      double kept = projectile.energy(velocity.length()) / projectile.energy(800.0);
      float amount = ModuleRules.directDamage(damage, kept * (glass ? 0.85 : 1.0));
      if (CrewHits.hit(rider.entity(), source, amount)) {
         Integer seat = vehicle.seatMap().get(rider.entity().getUUID());
         if (seat != null) {
            InspectionService.hitCrew(shooter, id, vehicle, seat, from, rider.point());
         }
      }
   }

   private static void windowHit(HumveeEntity vehicle, HumveePicker.BallisticHit layer, double damage) {
      boolean armoured = layer.thicknessMm() > 20.0;
      int pane = layer.glassPane();
      int points = GlassPanes.points(damage, armoured);
      boolean shattered = vehicle.damageState().glassHit(pane, points, armoured ? 300 : 24);
      if (vehicle.level() instanceof ServerLevel level) {
         level.levelEvent(
            2001, BlockPos.containing(ForgeGeometry.minecraft(layer.point())), net.minecraft.world.level.block.Block.getId(Blocks.GLASS.defaultBlockState())
         );
      }

      if (shattered) {
         VehicleWorld.get(vehicle.level()).syncDamage(vehicle);
      }
   }

   private static void push(HumveeEntity vehicle, HumveeDamage.Part part, HumveePicker.BallisticHit layer, ivf.physics.math.Vec3 impulse) {
      if (!(impulse.lengthSquared() < 1.0E-12) && !vehicle.isRemoved()) {
         HumveeRig rig = vehicle.rig();
         BodyHandle body = rig.car().chassis();
         if (part.wheel()) {
            WheeledVehicle.Wheel wheel = rig.car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElse(null);
            if (wheel == null) {
               return;
            }

            body = wheel.body();
         } else if (part.panel()) {
            HumveeRig.Door door = rig.doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElse(null);
            if (door == null) {
               return;
            }

            body = door.body();
         } else {
            if (rig.detachedWeapon(part) == null) {
               return;
            }

            body = rig.detachedWeapon(part);
         }

         VehicleWorld.get(vehicle.level()).physics().addImpulse(body, impulse, layer.point());
      }
   }

   private static void smallArms(HumveeEntity vehicle, DamageSource source, float amount, HumveePicker.BallisticHit hit, ivf.physics.math.Vec3 velocity) {
      ResourceKey<DamageType> key = (ResourceKey<DamageType>)source.typeHolder().unwrapKey().orElse(null);
      if (key != null && hit.part() != null && BulletRules.gunBullet(key.location().getNamespace(), key.location().getPath())) {
         Entity bullet = source.getDirectEntity();
         if (bullet == null || vehicle.countBullet(bullet.getId())) {
            BulletRules.Effect effect = vehicle.bulletHit(
               hit.part(), amount, source, new BallisticDamage.Separation(hit.point(), velocity, hit.normal(), 600.0)
            );
            if (effect == BulletRules.Effect.BURST && vehicle.level() instanceof ServerLevel level) {
               VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.IMPACT, hit.point(), 1.0F);
            }
         }
      }
   }

   private static void crewImpact(MountedWeapons.Round round, Entity target, ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 point) {
      if (target.getVehicle() instanceof HumveeEntity vehicle) {
         Integer seat = vehicle.seatMap().get(target.getUUID());
         if (seat != null) {
            InspectionService.hitCrew(round.shooter, round.id, vehicle, seat, start, point);
         }
      } else if (target.getVehicle() instanceof Bmp2Entity tracked) {
         Integer seat = tracked.seatMap().get(target.getUUID());
         if (seat != null) {
            InspectionService.hitTrackedCrew(round.shooter, round.id, tracked, seat, start, point);
         }
      }
   }

   private static boolean validTarget(Entity entity, MountedWeapons.Round round) {
      return entity.isAlive()
         && entity != round.vehicle
         && entity != round.shooter
         && entity.getRootVehicle() != round.vehicle
         && !(entity instanceof Player player && player.isSpectator())
         && (entity instanceof LivingEntity || entity instanceof HumveeEntity || entity.isPickable());
   }

   private static void damage(Entity target, float amount, DamageSource source) {
      if (target instanceof HumveeEntity vehicle) {
         BallisticDamage.blast(vehicle, ForgeGeometry.physics(source.getSourcePosition() == null ? vehicle.position() : source.getSourcePosition()), amount * 600.0F, source);
      } else {
         target.invulnerableTime = 0;
         CrewProtection.hurtResolved(target, source, amount);
      }
   }

   private static void explode(ServerLevel level, MountedWeapons.Round round, MountedWeapons.Contact contact) {
      ivf.physics.math.Vec3 center = contact.point;
      WeaponDamage.Source source = WeaponDamage.explosion(level, round.vehicle, round.shooter, center, round.source);
      float power = round.shot.spec().explosion();
      double radius = power * 2.0F * (round.lob ? 2.0 : 1.0);
      boolean heavyBomb = round.lob && round.profile.diameterMm() >= 100.0;
      double reach = round.lob ? Math.max(radius, heavyBomb ? 42.0 : 25.0) : radius;
      Vec3 position = minecraft(center);
      AABB area = new AABB(position, position).inflate(reach);

      for (AircraftEntity aircraft : level.getEntitiesOfClass(AircraftEntity.class, area.inflate(15.0), e -> validTarget(e, round))) {
         aircraft.blast(center, power * 12.0F, radius, source);
      }

      for (Entity entity : level.getEntities((Entity)null, area, e -> validTarget(e, round))) {
         if (!(entity instanceof AircraftEntity)) {
            boolean vehicle = entity instanceof HumveeEntity || entity instanceof Bmp2Entity;
            boolean fragments = round.lob && !vehicle && CrewProtection.vehicleOf(entity) == null && CrewProtection.airframeOf(entity) == null;
            double distance = vehicle ? nearest(entity.getBoundingBox(), position) : entity.getBoundingBox().getCenter().distanceTo(position);
            if (!(distance >= (fragments ? reach : radius))) {
               BlockHitResult ray = new MountedWeapons.LoadedSight(level)
                  .clip(
                     new ClipContext(
                        fragments ? minecraft(center.add(contact.normal.multiply(0.05))) : position,
                        entity.getBoundingBox().getCenter(),
                        Block.COLLIDER,
                        Fluid.NONE,
                        round.shooter
                     )
                  );
               if (!fragments || !(distance >= radius) || ray.getType() == Type.MISS) {
                  double cover = ray.getType() == Type.MISS ? 1.0 : (power >= 4.0F ? 0.5 : 0.2);
                  double blast = Math.max(0.0, 1.0 - distance / radius) * power * 12.0;
                  float amount = (float)((fragments ? Math.max(blast, mortarFragments(heavyBomb, distance)) : blast) * cover);
                  if (entity instanceof HumveeEntity wheeled) {
                     BallisticDamage.blast(wheeled, center, amount * 1200.0F, source, radius);
                  } else if (entity instanceof Bmp2Entity tracked) {
                     TrackedBallistics.blast(tracked, center.add(contact.normal.multiply(0.05)), amount * 1200.0F, source);
                  } else if (CrewProtection.vehicleOf(entity) != null) {
                     CrewProtection.hurtResolved(entity, source, (float)(amount * CrewProtection.blastShare(entity, center.add(contact.normal.multiply(0.05)))));
                  } else if (CrewProtection.airframeOf(entity) != null) {
                     CrewProtection.hurtResolved(entity, source, (float)(amount * CrewProtection.airframeOf(entity).crewBlastShare(entity)));
                  } else {
                     damage(entity, amount, source);
                  }

                  Vec3 away = entity.position().subtract(position);
                  if (away.lengthSqr() > 1.0E-8 && distance < radius) {
                     entity.setDeltaMovement(entity.getDeltaMovement().add(away.normalize().scale((1.0 - distance / radius) * 0.6)));
                  }
               }
            }
         }
      }

      if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TOS) {
         GroundFires.burst(level, center.x(), center.y(), center.z());
      }

      float blocks = power > 0.0F ? HeBlockBlast.blockPower(round.profile.diameterMm()) : 0.0F;
      if (blocks > 0.0F && round.lob) {
         blocks = heavyBomb ? 3.5F : 1.5F;
      } else if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TOS) {
         blocks = 6.0F;
      } else if (round.shot.weapon() == HumveeWeaponSystem.Weapon.GRAD) {
         blocks = 2.5F;
      } else if (round.shot.weapon() == HumveeWeaponSystem.Weapon.TURNTABLE) {
         blocks = 4.0F;
      }

      if (blocks > 0.0F) {
         ivf.physics.math.Vec3 at = center.subtract(contact.normal.multiply(-0.3));
         HeBlockBlast.blast(level, source, at.x(), at.y(), at.z(), blocks);
      }

      boolean tow = round.shot.weapon() == HumveeWeaponSystem.Weapon.TOW;
      if (tow) {
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.TOW_EXPLOSION, center, 1.0F);
      }

      ivf.physics.math.Vec3 vanilla = tow && contact.block != null ? center.add(contact.normal) : center;
      if (tow) {
         level.sendParticles(ParticleTypes.EXPLOSION, vanilla.x(), vanilla.y(), vanilla.z(), 0, 1.0, 0.0, 0.0, 1.0);
      }

      float pitch = tow ? (1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F : 0.9F + level.random.nextFloat() * 0.2F;
      VehicleAudioNetwork.emit(
         level,
         round.lob
            ? VehicleAcoustics.Kind.MORTAR_BLAST
            : (
               round.shot.weapon() == HumveeWeaponSystem.Weapon.TOS
                  ? VehicleAcoustics.Kind.BLAST_HEAVY
                  : (tow ? VehicleAcoustics.Kind.BLAST_SHELL : blastKind(round.profile.diameterMm()))
            ),
         vanilla,
         pitch
      );
   }

   public static VehicleAcoustics.Kind blastKind(double calibreMm) {
      return calibreMm < 50.0 ? VehicleAcoustics.Kind.BLAST_SMALL : (calibreMm < 110.0 ? VehicleAcoustics.Kind.BLAST_SHELL : VehicleAcoustics.Kind.BLAST_TANK);
   }

   private static double nearest(AABB box, Vec3 p) {
      double x = Math.max(box.minX - p.x, Math.max(0.0, p.x - box.maxX));
      double y = Math.max(box.minY - p.y, Math.max(0.0, p.y - box.maxY));
      double z = Math.max(box.minZ - p.z, Math.max(0.0, p.z - box.maxZ));
      return Math.sqrt(x * x + y * y + z * z);
   }

   private static void smokeBank(ServerLevel level, HumveeEntity vehicle, BodyState root) {
      List<MountedWeapons.Cloud> clouds = CLOUDS.computeIfAbsent(level, k -> new ArrayList<>());

      for (int side : new int[]{-1, 1}) {
         for (int rear : new int[]{-1, 1}) {
            ivf.physics.math.Vec3 local = new ivf.physics.math.Vec3(side * 1.23375, rear > 0 ? 2.4538 : 2.22573, rear > 0 ? 0.96937 : -1.61427);
            ivf.physics.math.Vec3 position = root.worldPoint(local);
            ivf.physics.math.Vec3 direction = root.rotation().rotate(new ivf.physics.math.Vec3(side * 0.65, 0.6, rear * 0.45).normalized());
            vehicle.rig().recoil(HumveeWeaponSystem.Weapon.SMOKE, position, direction);
            if (clouds.size() >= 64) {
               evicted(clouds.remove(0));
            }

            MountedWeapons.Cloud cloud = new MountedWeapons.Cloud(vehicle, position, direction.multiply(15.0).add(root.linearVelocity()));
            clouds.add(cloud);
            effect(
               cloud,
               new MountedWeapons.Effect(
                  vehicle.getUUID(),
                  HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
                  position,
                  direction,
                  root.linearVelocity(),
                  null,
                  false,
                  false,
                  cloud.id,
                  0,
                  null,
                  -1,
                  0,
                  false
               )
            );
         }
      }

      sound(level, root.position(), "weapon_smoke");
   }

   public static void destroyed(HumveeEntity vehicle) {
      if (vehicle.level() instanceof ServerLevel level) {
         BodyState var5 = VehicleWorld.get(level).root(vehicle);
         vehicle.rig().engine().stop();
         VehicleAudioNetwork.engine(vehicle);
         boolean cookOff = vehicle.cookedOff();
         ivf.physics.math.Vec3 centre = cookOff ? vehicle.stowagePoint() : var5.position();
         VehicleAudioNetwork.emit(
            level,
            cookOff ? VehicleAcoustics.Kind.BLAST_HEAVY : VehicleAcoustics.Kind.EXPLOSION,
            cookOff ? centre : new ivf.physics.math.Vec3(vehicle.getX(), vehicle.getY() + 1.0, vehicle.getZ()),
            1.0F
         );
         effects.accept(
            vehicle,
            new MountedWeapons.Effect(
               vehicle.getUUID(),
               HumveeWeaponSystem.Weapon.M2.ordinal(),
               centre,
               var5.rotation().rotate(ivf.physics.math.Vec3.Z),
               var5.linearVelocity(),
               var5.position(),
               true,
               true,
               ++projectileSequence,
               0,
               null,
               -1,
               3,
               false,
               cookOff ? MountedWeapons.Effect.cookOffCode(vehicle.cookOffFireball()) : 0
            )
         );
      }
   }

   private static boolean advanceCloud(ServerLevel level, MountedWeapons.Cloud cloud) {
      if (++cloud.age <= 100 && loaded(level, cloud.position)) {
         if (!cloud.landed) {
            ivf.physics.math.Vec3 start = cloud.position;
            ivf.physics.math.Vec3 incoming = cloud.velocity;
            ivf.physics.math.Vec3 end = cloud.position.add(cloud.velocity.multiply(0.05));
            BlockHitResult block = level.clip(new ClipContext(minecraft(cloud.position), minecraft(end), Block.COLLIDER, Fluid.NONE, (Entity)null));
            if (block.getType() != Type.MISS) {
               cloud.position = ForgeGeometry.physics(block.getLocation());
               cloud.landed = true;
               ivf.physics.math.Vec3 normal = new ivf.physics.math.Vec3(
                  block.getDirection().getStepX(), block.getDirection().getStepY(), block.getDirection().getStepZ()
               );
               effect(
                  cloud,
                  new MountedWeapons.Effect(
                     cloud.vehicle.getUUID(),
                     HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
                     cloud.position,
                     cloud.velocity.normalized(),
                     cloud.velocity,
                     cloud.position,
                     true,
                     false,
                     cloud.id,
                     cloud.age,
                     normal,
                     net.minecraft.world.level.block.Block.getId(level.getBlockState(block.getBlockPos())),
                     0,
                     false
                  )
               );
               cloud.velocity = ivf.physics.math.Vec3.ZERO;
            } else {
               cloud.position = end;
               cloud.velocity = cloud.velocity.add(new ivf.physics.math.Vec3(0.0, -0.49, 0.0)).multiply(0.96);
            }

            double endTime = cloud.landed ? Math.min(1.0, cloud.position.subtract(start).length() / Math.max(1.0E-9, end.subtract(start).length())) : 1.0;
            ArrayList<ProjectilePath.Node> path = new ArrayList<>();
            node(path, 0.0, start, incoming);
            node(path, endTime, cloud.position, incoming);
            emit(cloud.vehicle, frame(cloud, cloud.age, new ProjectilePath(path, !cloud.landed)));
         }

         if (cloud.landed) {
            return false;
         } else {
            effect(
               cloud,
               new MountedWeapons.Effect(
                  cloud.vehicle.getUUID(),
                  HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
                  cloud.position,
                  cloud.velocity.normalized(),
                  cloud.velocity,
                  null,
                  false,
                  false,
                  cloud.id,
                  cloud.age,
                  null,
                  -1,
                  0,
                  true
               )
            );
            return true;
         }
      } else {
         ended(cloud, cloud.age);
         return false;
      }
   }

   private static void sound(ServerLevel level, ivf.physics.math.Vec3 position, String id) {
      VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.forSound(id), position, 0.96F + level.random.nextFloat() * 0.08F);
   }

   private static Vec3 minecraft(ivf.physics.math.Vec3 point) {
      return new Vec3(point.x(), point.y(), point.z());
   }

   private static boolean loaded(ServerLevel level, ivf.physics.math.Vec3 point) {
      return level.hasChunk((int)Math.floor(point.x()) >> 4, (int)Math.floor(point.z()) >> 4);
   }

   public record AircraftGun(HumveeWeaponSystem.Weapon weapon, HumveeWeaponSystem.Spec spec, ArmorBallistics.Projectile profile) {
   }

   private static final class Cloud {
      private final long id = ++MountedWeapons.projectileSequence;
      private final Entity vehicle;
      private final long launch;
      private ivf.physics.math.Vec3 position;
      private ivf.physics.math.Vec3 velocity;
      private int age;
      private boolean landed;

      Cloud(Entity vehicle, ivf.physics.math.Vec3 position, ivf.physics.math.Vec3 velocity) {
         this.vehicle = vehicle;
         this.position = position;
         this.velocity = velocity;
         this.launch = MountedWeapons.step(vehicle);
      }
   }

   private record Contact(
      double fraction,
      ivf.physics.math.Vec3 point,
      ivf.physics.math.Vec3 normal,
      Entity target,
      HumveePicker.BallisticHit armor,
      Set<String> layers,
      BlockPos block,
      int state,
      ArmorBallistics.Material material,
      double thickness,
      TrackedBallistics.Hit tracked
   ) {
      Contact(
         double fraction,
         ivf.physics.math.Vec3 point,
         ivf.physics.math.Vec3 normal,
         Entity target,
         HumveePicker.BallisticHit armor,
         Set<String> layers,
         BlockPos block,
         int state,
         ArmorBallistics.Material material,
         double thickness
      ) {
         this(fraction, point, normal, target, armor, layers, block, state, material, thickness, null);
      }
   }

   public record Effect(
      UUID vehicle,
      int weapon,
      ivf.physics.math.Vec3 muzzle,
      ivf.physics.math.Vec3 direction,
      ivf.physics.math.Vec3 velocity,
      ivf.physics.math.Vec3 hit,
      boolean impact,
      boolean explosive,
      long projectile,
      int age,
      ivf.physics.math.Vec3 normal,
      int blockState,
      int hitKind,
      boolean flight,
      int cooldownTicks,
      int detachedPart,
      long step
   ) {
      public static final int HEAVY = 1;
      public static final int COOK_OFF = 2;
      public static final int SMALL = 3;
      public static final int SMALL_STOPPED = 4;

      public Effect(
         UUID vehicle,
         int weapon,
         ivf.physics.math.Vec3 muzzle,
         ivf.physics.math.Vec3 direction,
         ivf.physics.math.Vec3 velocity,
         ivf.physics.math.Vec3 hit,
         boolean impact,
         boolean explosive,
         long projectile,
         int age,
         ivf.physics.math.Vec3 normal,
         int blockState,
         int hitKind,
         boolean flight,
         int cooldownTicks,
         int detachedPart,
         long step
      ) {
         if (step >= -1L
            && age >= 0
            && age <= 2000
            && hitKind >= 0
            && hitKind <= 4
            && blockState >= -1
            && cooldownTicks >= 0
            && cooldownTicks <= 200
            && (!flight || !impact)
            && detachedPart >= -1
            && detachedPart < HumveeDamage.Part.values().length
            && (
               hitKind != 4
                  || impact
                     && !explosive
                     && !flight
                     && hit != null
                     && normal != null
                     && detachedPart >= 0
                     && HumveeDamage.Part.values()[detachedPart].detachable()
            )
            && (hitKind == 4 || detachedPart == -1)) {
            this.vehicle = vehicle;
            this.weapon = weapon;
            this.muzzle = muzzle;
            this.direction = direction;
            this.velocity = velocity;
            this.hit = hit;
            this.impact = impact;
            this.explosive = explosive;
            this.projectile = projectile;
            this.age = age;
            this.normal = normal;
            this.blockState = blockState;
            this.hitKind = hitKind;
            this.flight = flight;
            this.cooldownTicks = cooldownTicks;
            this.detachedPart = detachedPart;
            this.step = step;
         } else {
            throw new IllegalArgumentException("Source particle event");
         }
      }

      public Effect(
         UUID vehicle,
         int weapon,
         ivf.physics.math.Vec3 muzzle,
         ivf.physics.math.Vec3 direction,
         ivf.physics.math.Vec3 velocity,
         ivf.physics.math.Vec3 hit,
         boolean impact,
         boolean explosive,
         long projectile,
         int age,
         ivf.physics.math.Vec3 normal,
         int blockState,
         int hitKind,
         boolean flight,
         int cooldownTicks,
         int detachedPart
      ) {
         this(
            vehicle,
            weapon,
            muzzle,
            direction,
            velocity,
            hit,
            impact,
            explosive,
            projectile,
            age,
            normal,
            blockState,
            hitKind,
            flight,
            cooldownTicks,
            detachedPart,
            -1L
         );
      }

      public Effect(
         UUID vehicle,
         int weapon,
         ivf.physics.math.Vec3 muzzle,
         ivf.physics.math.Vec3 direction,
         ivf.physics.math.Vec3 velocity,
         ivf.physics.math.Vec3 hit,
         boolean impact,
         boolean explosive,
         long projectile,
         int age,
         ivf.physics.math.Vec3 normal,
         int blockState,
         int hitKind,
         boolean flight,
         int cooldownTicks
      ) {
         this(vehicle, weapon, muzzle, direction, velocity, hit, impact, explosive, projectile, age, normal, blockState, hitKind, flight, cooldownTicks, -1);
      }

      public Effect(
         UUID vehicle,
         int weapon,
         ivf.physics.math.Vec3 muzzle,
         ivf.physics.math.Vec3 direction,
         ivf.physics.math.Vec3 velocity,
         ivf.physics.math.Vec3 hit,
         boolean impact,
         boolean explosive,
         long projectile,
         int age,
         ivf.physics.math.Vec3 normal,
         int blockState,
         int hitKind,
         boolean flight
      ) {
         this(vehicle, weapon, muzzle, direction, velocity, hit, impact, explosive, projectile, age, normal, blockState, hitKind, flight, 0);
      }

      public Effect(
         UUID vehicle,
         int weapon,
         ivf.physics.math.Vec3 muzzle,
         ivf.physics.math.Vec3 direction,
         ivf.physics.math.Vec3 velocity,
         ivf.physics.math.Vec3 hit,
         boolean impact,
         boolean explosive
      ) {
         this(vehicle, weapon, muzzle, direction, velocity, hit, impact, explosive, -1L, 0, null, -1, 0, false);
      }

      public int lingerTicks() {
         if (this.impact && this.hit != null) {
            return this.hitKind == 3 ? 520 : (this.weapon == HumveeWeaponSystem.Weapon.SMOKE.ordinal() ? 460 : (this.explosive ? 110 : 0));
         } else {
            return 0;
         }
      }

      public MountedWeapons.Effect at(long step) {
         return new MountedWeapons.Effect(
            this.vehicle,
            this.weapon,
            this.muzzle,
            this.direction,
            this.velocity,
            this.hit,
            this.impact,
            this.explosive,
            this.projectile,
            this.age,
            this.normal,
            this.blockState,
            this.hitKind,
            this.flight,
            this.cooldownTicks,
            this.detachedPart,
            step
         );
      }

      public boolean heavy() {
         return this.impact && this.cooldownTicks == 1;
      }

      public boolean cookOff() {
         return this.impact && this.cooldownTicks >= 2 && this.cooldownTicks != 3 && this.cooldownTicks != 4;
      }

      public boolean small() {
         return this.impact && (this.cooldownTicks == 3 || this.cooldownTicks == 4);
      }

      public boolean stopped() {
         return this.impact && this.cooldownTicks == 4;
      }

      public static int bullet(double calibre, boolean through) {
         return calibre < 20.0 ? (through ? 3 : 4) : 0;
      }

      public double cookOffRadius() {
         return this.cooldownTicks / 10.0;
      }

      public static int cookOffCode(double radius) {
         return (int)Math.max(20L, Math.min(200L, Math.round(radius * 10.0)));
      }
   }

   private record LoadedSight(ServerLevel level) implements BlockGetter {
      private boolean loaded(BlockPos p) {
         return this.level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null;
      }

      public BlockEntity getBlockEntity(BlockPos p) {
         return this.loaded(p) ? this.level.getBlockEntity(p) : null;
      }

      public BlockState getBlockState(BlockPos p) {
         return this.loaded(p) ? this.level.getBlockState(p) : Blocks.AIR.defaultBlockState();
      }

      public FluidState getFluidState(BlockPos p) {
         return this.loaded(p) ? this.level.getFluidState(p) : Fluids.EMPTY.defaultFluidState();
      }

      public int getHeight() {
         return this.level.getHeight();
      }

      public int getMinBuildHeight() {
         return this.level.getMinBuildHeight();
      }
   }

   private record Occupied(String key, String group, double enter, double exit, boolean inside) {
   }

   private static final class Round {
      private final long id = ++MountedWeapons.projectileSequence;
      private final Entity vehicle;
      private final long launch;
      private final ArmorBallistics.Projectile profile;
      private final LivingEntity shooter;
      private final WeaponDamage.Source source;
      private final HumveeWeaponSystem system;
      private final HumveeWeaponSystem.Shot shot;
      private ivf.physics.math.Vec3 position;
      private ivf.physics.math.Vec3 velocity;
      private final QmpTowFlight tow;
      private ivf.physics.math.Vec3 guidanceTarget;
      private ivf.physics.math.Vec3 replayStart;
      private int age;
      private double distance;
      private final Set<String> entered = new HashSet<>();
      private final Set<UUID> victims = new HashSet<>();
      private final Set<BlockPos> piercedBlocks = new HashSet<>();
      private final Set<UUID> inside = new HashSet<>();
      private final Set<UUID> spalled = new HashSet<>();
      private final Set<UUID> marked = new HashSet<>();
      private double proximity;
      private boolean airburst;
      private boolean lob;
      private boolean whistled;
      private RocketFlight flight;
      private int ring;
      private double push = 1.0;

      Round(
         HumveeEntity vehicle,
         LivingEntity shooter,
         HumveeWeaponSystem system,
         HumveeWeaponSystem.Shot shot,
         ivf.physics.math.Vec3 position,
         ivf.physics.math.Vec3 velocity
      ) {
         this(vehicle, shooter, system, shot, position, velocity, QmpTowFlight.facing(velocity));
      }

      Round(
         HumveeEntity vehicle,
         LivingEntity shooter,
         HumveeWeaponSystem system,
         HumveeWeaponSystem.Shot shot,
         ivf.physics.math.Vec3 position,
         ivf.physics.math.Vec3 velocity,
         Quat launchOrientation
      ) {
         this(vehicle, shooter, system, shot, position, velocity, launchOrientation, BallisticDamage.profile(shot.weapon()));
      }

      Round(
         Entity vehicle,
         LivingEntity shooter,
         HumveeWeaponSystem system,
         HumveeWeaponSystem.Shot shot,
         ivf.physics.math.Vec3 position,
         ivf.physics.math.Vec3 velocity,
         Quat launchOrientation,
         ArmorBallistics.Projectile profile
      ) {
         this(
            vehicle,
            shooter,
            system,
            shot,
            position,
            velocity,
            launchOrientation,
            profile,
            WeaponDamage.projectile((ServerLevel)vehicle.level(), vehicle, shooter)
         );
      }

      Round(
         Entity vehicle,
         LivingEntity shooter,
         HumveeWeaponSystem system,
         HumveeWeaponSystem.Shot shot,
         ivf.physics.math.Vec3 position,
         ivf.physics.math.Vec3 velocity,
         Quat launchOrientation,
         ArmorBallistics.Projectile profile,
         WeaponDamage.Source source
      ) {
         this.vehicle = vehicle;
         this.shooter = shooter;
         this.system = system;
         this.shot = shot;
         this.position = position;
         this.velocity = velocity;
         this.profile = profile;
         this.launch = MountedWeapons.step(vehicle);
         this.source = source.fired(MountedWeapons.bore(profile));
         this.tow = shot.weapon() == HumveeWeaponSystem.Weapon.TOW ? new QmpTowFlight(velocity, launchOrientation) : null;
         this.guidanceTarget = position.add(velocity.normalized().multiply(1024.0));
      }
   }

   private record TrackedLoad(HumveeWeaponSystem.Weapon weapon, HumveeWeaponSystem.Spec spec, ArmorBallistics.Projectile profile) {
   }

   public record VehicleHit(
      Entity vehicle,
      int weapon,
      String layer,
      String part,
      ArmorBallistics.Material material,
      double thicknessMm,
      double effectiveMm,
      ArmorBallistics.Outcome outcome,
      boolean envelope
   ) {
   }
}
