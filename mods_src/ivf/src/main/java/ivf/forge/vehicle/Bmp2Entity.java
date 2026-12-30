package ivf.forge.vehicle;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeGeometry;
import ivf.forge.IvfServerConfig;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.EngineWarmup;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeLivery;
import ivf.humvee.ImpactWatch;
import ivf.humvee.ModuleRules;
import ivf.humvee.RocketFlight;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Crew;
import ivf.physics.tracks.Bmp2CrewHistory;
import ivf.physics.tracks.Bmp2Drive;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TosPackage;
import ivf.physics.tracks.TrackLoop;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.tracks.TrackedStowage;
import ivf.physics.tracks.TrackedWater;
import ivf.physics.vehicle.FuelSpec;
import ivf.physics.vehicle.FuelTank;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class Bmp2Entity
   extends Entity
   implements ForgeAssemblyBinding.CullingTarget,
   IEntityAdditionalSpawnData,
   Paintable,
   Kitted,
   VehicleMarkings.Carrier,
   VehicleCages.Carrier {
   private static final EntityDataAccessor<Integer> LIVERY = SynchedEntityData.defineId(Bmp2Entity.class, EntityDataSerializers.INT);
   public static final String PAINT_FAMILY = "bmp2";
   private final TrackedSpec spec;
   private static final EntityDataAccessor<Integer> KITS = SynchedEntityData.defineId(Bmp2Entity.class, EntityDataSerializers.INT);
   private boolean displayMode;
   private long displaySince;
   private boolean exhibit;
   private UUID lastAttacker;
   private long lastAttackTick;
   private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(Bmp2Entity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> FLOOD = SynchedEntityData.defineId(Bmp2Entity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Byte> FX = SynchedEntityData.defineId(Bmp2Entity.class, EntityDataSerializers.BYTE);
   private int fireTicks;
   private int cookOffTicks;
   private DamageSource cookOffSource;
   private boolean cookedOff;
   private boolean turretTossed;
   private boolean doomed;
   private FuelTank fuel;
   private TrackedAssembly assembly;
   private final Map<UUID, Integer> seats = new LinkedHashMap<>();
   private Map<String, BodyState> saved = Map.of();
   private CompoundTag savedTag = new CompoundTag();
   private Quat savedRotation;
   private AABB culling;
   private final Map<UUID, Long> sequences = new HashMap<>();
   private long lastInput;
   private long lastGunnerInput;
   private float throttle;
   private float steer;
   private boolean brake = true;
   private boolean running;
   private boolean trigger;
   private boolean audible;
   private final Bmp2Weapons weapons;
   private double aimYaw;
   private double aimElevation;
   private Vec3 gunTarget;
   private final GunLaying.WorldLaying stabiliser = new GunLaying.WorldLaying();
   private final GunLaying.Lay wanted = new GunLaying.Lay();
   private final GunLaying.Lay laid = new GunLaying.Lay();
   private final GunLaying.Lay held = new GunLaying.Lay();
   private final Vec3[] roofTarget;
   private final double[] roofYaw;
   private final double[] roofPitch;
   private final boolean[] roofTrigger;
   private final long[] roofInput;
   private int launcherRaise;
   public static final int LAUNCHER_RAISE_TICKS = 40;
   public static final double TOW_HALT_SPEED = 1.4;
   private final Bmp2Crew crew;
   private final Bmp2CrewHistory crewHistory;
   private final Map<UUID, Long> hatchClicks = new HashMap<>();
   private int damageMask;
   private final double[] moduleDamage = new double[TrackedBallistics.Module.values().length];
   public static final Vec3 ENGINE_POINT = new Vec3(-0.28, 1.34, 2.88);
   public static final float MAX_HULL = 400.0F;
   public static final double HULL_SCALE = 0.7;
   private float hullHealth;
   private final HitMarks hitMarks = new HitMarks();
   private final VehicleMarkings markings = new VehicleMarkings();
   private final VehicleCages cages = new VehicleCages();
   private boolean chain;
   private Vec3[] hubs;
   private boolean wasWet;
   private double hubRadius;
   private WinterGround.Footprint winter;
   private VehicleRam ram;
   ImpactWatch knocks;
   private final EngineWarmup warmup = new EngineWarmup();
   private static final double COLD = HumveeEntity.cold(4.8);
   private double predictYaw;
   private double predictElevation;
   private final RocketFlight.Solution rocketSolution = new RocketFlight.Solution();
   private final GunLaying.Lay rocketLine = new GunLaying.Lay();
   private long rocketSolved = Long.MIN_VALUE;
   private double servoYaw;
   private double servoElevation;
   private double yawLeadRate;
   private double elevationLeadRate;
   private double yawTrim;
   private double elevationTrim;
   private boolean leadReady;
   private static final double LEAD_SMOOTHING = 0.03;
   private static final double TRIM_TIME = 0.35;
   private static final double TRIM_LIMIT = 3.0;
   private static final double TRIM_WINDOW = 1.5;
   private static final double TRIM_RATE = 1.0;
   private static final double LAYING_ACCELERATION = Double.parseDouble(System.getProperty("ivf.layAcceleration", "3"));
   private static final double LAY_YAW = Double.parseDouble(System.getProperty("ivf.layYaw", "38"));
   private static final double LAY_PITCH = Double.parseDouble(System.getProperty("ivf.layPitch", "14"));
   private static final double LAY_QUICKER = 1.3;
   private static final double LAY_LEAD = Double.parseDouble(System.getProperty("ivf.layLead", ".85"));
   public static final double BOT_AIM_TOLERANCE = 4.0;
   private boolean rocketLoading;
   private static final int LEAST_REST = 5;
   public static final double ENGINE_MAX_RPM = 2800.0;
   public static final int BOT_HOLD = 12;
   private boolean botReverse;
   private AABB looseTracks;

   public TrackedSpec spec() {
      return this.spec;
   }

   @Override
   public String paintFamily() {
      return this.spec.paintFamily();
   }

   @Override
   public HumveeLivery livery() {
      int i = (Integer)this.entityData.get(LIVERY);
      return i >= 0 && i < HumveeLivery.values().length ? HumveeLivery.values()[i] : HumveeLivery.GREEN;
   }

   @Override
   public void setPaint(HumveeLivery paint) {
      this.entityData.set(LIVERY, VehiclePaints.resolve(this.paintFamily(), paint).ordinal());
   }

   @Override
   public String kitKey() {
      return this.spec.modelId();
   }

   @Override
   public int kitMask() {
      return (Integer)this.entityData.get(KITS);
   }

   @Override
   public void setKits(Collection<VehicleKit> kits) {
      this.entityData.set(KITS, Kitted.fittingMask(this.kitKey(), kits));
   }

   public void setDisplayMode(boolean on) {
      if (!this.level().isClientSide && this.displayMode != on) {
         this.displayMode = on;
         this.displaySince = this.level().getGameTime();
         if (on) {
            this.ejectPassengers();
            this.setRunning(false);
            this.trigger = false;
         }
      }
   }

   public boolean displayMode() {
      return this.displayMode;
   }

   public boolean exhibit() {
      return this.exhibit;
   }

   public boolean displayFrozen() {
      return this.displayMode && this.level().getGameTime() - this.displaySince >= 60L;
   }

   void noteAttacker(DamageSource source) {
      if (source != null) {
         this.noteAttacker(source.getEntity());
      }
   }

   public void noteAttacker(Entity attacker) {
      if (!this.level().isClientSide && !this.displayMode && attacker instanceof Player player && player.getVehicle() != this && !player.isSpectator()) {
         this.lastAttacker = player.getUUID();
         this.lastAttackTick = this.level().getGameTime();
      }
   }

   public UUID lastAttacker() {
      return this.lastAttacker != null && this.level().getGameTime() - this.lastAttackTick <= 6000L ? this.lastAttacker : null;
   }

   public float flooded() {
      return (Float)this.entityData.get(FLOOD);
   }

   public int fx() {
      return (Byte)this.entityData.get(FX);
   }

   public boolean cookingOff() {
      return this.cookOffTicks > 0;
   }

   public boolean cookedOff() {
      return this.cookedOff || this.cookOffTicks > 0;
   }

   public double cookOffFireball() {
      return this.spec.role().equals("MLRS")
         ? 12.0
         : ModuleRules.cookOffFireball(true, this.spec.role().equals("MBT"), false, TrackedStowage.vented(this.spec));
   }

   public Vec3 stowagePoint() {
      List<Vec3> points = this.assembly().ballistics().stowagePoints();
      return points.isEmpty() ? this.hullPose().worldPoint(this.enginePoint()) : points.get(0);
   }

   public double engineIntegrity() {
      return (this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.ENGINE)) != 0
         ? 0.0
         : Math.max(
            0.0, 1.0 - this.moduleDamage[TrackedBallistics.Module.ENGINE.ordinal()] / TrackedBallistics.threshold(this.spec, TrackedBallistics.Module.ENGINE)
         );
   }

   public void startCookOff(DamageSource source) {
      List<TrackedStowage.Box> boxes = TrackedStowage.ammunition(this.spec);
      this.startCookOff(source, 0.3 * TrackedStowage.tossShare(this.spec, !boxes.isEmpty() && boxes.get(0).turret()));
   }

   public boolean turretTossed() {
      return this.turretTossed && this.cookedOff();
   }

   void startCookOff(DamageSource source, double toss) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && this.cookOffTicks <= 0) {
         this.turretTossed = ModuleHits.roll(this) < toss;
         this.noteAttacker(source);
         this.cookOffTicks = 80;
         this.cookOffSource = source;
         this.trigger = false;
         int bit = TrackedBallistics.bit(TrackedBallistics.Module.AMMO);
         if ((this.damageMask & bit) == 0) {
            this.damageMask |= bit;
            this.moduleDamage[TrackedBallistics.Module.AMMO.ordinal()] = Math.max(
               this.moduleDamage[TrackedBallistics.Module.AMMO.ordinal()], TrackedBallistics.threshold(this.spec, TrackedBallistics.Module.AMMO)
            );
         }

         this.updateFx();
      }
   }

   public boolean doomed() {
      return this.doomed;
   }

   void doom(DamageSource source, double toss) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && !this.doomed) {
         if (this.cookOffTicks > 0) {
            this.turretTossed = this.turretTossed | ModuleHits.roll(this) < toss;
         } else {
            this.startCookOff(source, toss);
         }

         this.doomed = true;
         this.cookOffTicks = Math.min(this.cookOffTicks, 45);
         this.hullHealth = 1.0F;
         this.updateFx();
      }
   }

   public void ignite(int ticks) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && ticks > 0) {
         this.fireTicks = Math.max(this.fireTicks, Math.min(100, ticks));
         this.updateFx();
      }
   }

   private void updateFx() {
      if (!this.level().isClientSide) {
         int fx = ModuleRules.engineSmoke(this.engineIntegrity(), (this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.ENGINE)) != 0) & 3;
         if (this.fireTicks > 0) {
            fx |= 4;
         }

         if (this.cookOffTicks > 0) {
            fx |= 12;
         }

         this.entityData.set(FX, (byte)fx);
      }
   }

   private void tickModules() {
      DamageSource fallback = this.level().damageSources().explosion(this, null);
      if (this.fireTicks > 0) {
         this.fireTicks--;
         this.applyHullDamage(4.0F * (float)this.hullScale(), this.level().damageSources().onFire());
         if (this.isRemoved()) {
            return;
         }
      }

      if (this.cookOffTicks > 0) {
         boolean vented = TrackedStowage.vented(this.spec);
         int elapsed = 80 - this.cookOffTicks;
         int every = 16;
         if (elapsed > 0 && elapsed % every == 0 && elapsed / every <= 4) {
            Vec3 point = this.stowagePoint();
            MountedWeapons.cookOffBurst(this, vented ? point.add(this.hullPose().rotation().rotate(new Vec3(0.0, 0.6, 0.0))) : point, this.cookOffFireball());
            float hurt = ModuleRules.cookOffBurstDamage(vented);
            if (hurt > 0.0F) {
               for (LivingEntity rider : CrewHits.crew(this)) {
                  CrewProtection.hurtResolved(rider, this.cookOffSource != null ? this.cookOffSource : fallback, hurt);
               }
            }
         }

         if (--this.cookOffTicks == 0) {
            this.cookedOff = true;
            this.applyHullDamage(this.hullHealth + 1.0F, this.cookOffSource != null ? this.cookOffSource : fallback);
            if (this.isRemoved()) {
               return;
            }
         }
      }

      this.updateFx();
   }

   public FuelTank fuelTank() {
      if (this.fuel == null) {
         FuelSpec spec = this.spec.drive().fuel();
         this.fuel = new FuelTank(spec, spec.capacity() * IvfServerConfig.get(IvfServerConfig.FUEL_START_FRACTION));
      }

      return this.fuel;
   }

   public float fuelLevel() {
      return (Float)this.entityData.get(FUEL);
   }

   void syncFuel(boolean force) {
      if (!this.level().isClientSide) {
         FuelTank tank = this.fuelTank();
         float now = (float)tank.litres();
         float sent = (Float)this.entityData.get(FUEL);
         if (force || Math.abs(now - sent) >= 0.05F || tank.dry() != sent < 1.0E-4 || tank.full() && now != sent) {
            this.entityData.set(FUEL, now);
         }
      }
   }

   private void burnFuel() {
      TrackedSpec.Drive drive = this.spec.drive();
      double work = this.rig().takeDriveWork() / drive.efficiency();
      if (this.running && this.rig().lightweight()) {
         work += drive.trackLoss(this.rig().speed(), this.spec.mass()) * 0.05 / drive.efficiency();
      }

      if (this.running
         && (this.damageMask & 4) == 0
         && !this.fuelTank().burn(drive.fuel().litres(work, drive.engineRpm(this.rig().speed()) * Math.PI / 30.0 * 0.05))) {
         this.setRunning(false);
         if (this.getControllingPassenger() instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("message.ivf.fuel_empty"), true);
         }
      }

      this.syncFuel(false);
   }

   public void setFuelFraction(double fraction) {
      if (!this.level().isClientSide && Double.isFinite(fraction)) {
         FuelTank tank = this.fuelTank();
         tank.set(tank.capacity() * Math.max(0.0, Math.min(1.0, fraction)));
         this.syncFuel(true);
      }
   }

   public void resupply() {
      if (!this.level().isClientSide) {
         for (Bmp2Weapons.Ammo ammo : this.weapons.all()) {
            this.weapons.fill(ammo);
         }

         FuelTank tank = this.fuelTank();
         tank.set(tank.capacity());
         this.syncFuel(true);
      }
   }

   private void start(Entity driver) {
      if (!this.running && this.fuelTank().dry()) {
         if (driver instanceof Player p) {
            p.displayClientMessage(Component.translatable("message.ivf.fuel_no_start"), true);
         }
      } else {
         this.setRunning(true);
      }
   }

   public double aimYaw() {
      return this.aimYaw;
   }

   public double aimElevation() {
      return this.aimElevation;
   }

   public Vec3 gunTarget() {
      return this.gunTarget;
   }

   public Vec3 layMuzzle(Bmp2Weapons.Ammo ammo) {
      return ammo.group == Bmp2Weapons.Group.ROCKET ? TosPackage.muzzle(0) : this.boreMuzzle(ammo);
   }

   public Vec3 boreMuzzle(Bmp2Weapons.Ammo ammo) {
      TrackedSpec.Turret t = this.spec.turret();
      if (ammo.group == Bmp2Weapons.Group.ROCKET) {
         return TosPackage.muzzle(this.weapons.rounds(ammo));
      } else {
         return ammo.group == Bmp2Weapons.Group.COAX && t.coaxMuzzle() != null
            ? t.coaxMuzzle()
            : (
               ammo.group == Bmp2Weapons.Group.MISSILE && t.launcher() != null
                  ? t.launcher()
                  : (ammo.group == Bmp2Weapons.Group.SECOND && t.second() != null ? t.second() : t.muzzle())
            );
      }
   }

   public boolean turretMuzzle(Bmp2Weapons.Ammo ammo) {
      TrackedSpec.Turret t = this.spec.turret();
      return ammo.group == Bmp2Weapons.Group.MISSILE && t.launcher() != null || ammo.group == Bmp2Weapons.Group.SECOND && t.second() != null && t.secondFixed();
   }

   public Bmp2Crew crew() {
      return this.crew;
   }

   public int gunnerSeat() {
      return this.spec.gunner();
   }

   public boolean turretSeat(int index) {
      return index >= 0 && index < this.spec.seats().size() && this.spec.seat(index).turret();
   }

   private Vec3 seatLocal(int index, Vec3 anchor) {
      return this.turretSeat(index) ? anchor.subtract(this.spec.turret().ring()) : anchor;
   }

   public int damageMask() {
      return this.damageMask;
   }

   public double moduleDamage(TrackedBallistics.Module module) {
      return this.moduleDamage[module.ordinal()];
   }

   public float hullHealth() {
      return this.hullHealth;
   }

   public float maxHull() {
      return (float)this.spec.hullReserve();
   }

   public double hullScale() {
      return this.spec.hullScale();
   }

   public Vec3 enginePoint() {
      return this.spec.engine();
   }

   public boolean applyHullDamage(float amount, DamageSource source) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && Float.isFinite(amount) && !(amount <= 0.0F)) {
         this.noteAttacker(source);
         if (this.doomed && this.cookOffTicks > 0) {
            return true;
         } else {
            this.hullHealth = Math.max(0.0F, this.hullHealth - amount);
            if (this.hullHealth == 0.0F) {
               MountedWeapons.destroyed(this);
               boolean vented = this.cookedOff && TrackedStowage.vented(this.spec);
               List<Entity> occupants = List.copyOf(this.getPassengers());
               this.ejectPassengers();
               WeaponDamage.wreckCrew(this, source, occupants, ModuleRules.destroyedCrewDamage(this.cookedOff, vented));
               this.level().explode(this, this.getX(), this.getY() + 1.5, this.getZ(), vented ? 1.5F : 3.0F, ExplosionInteraction.NONE);
               VehicleWrecks.leave(this);
               this.discard();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public void damageModule(TrackedBallistics.Module module, double joules, DamageSource source) {
      if (!this.displayMode && Double.isFinite(joules) && joules > 0.0) {
         this.noteAttacker(source);
      }

      this.hurtModule(module, joules, source);
   }

   public void damageModule(TrackedBallistics.Module module, double joules) {
      this.hurtModule(module, joules, null);
   }

   public void mendModule(TrackedBallistics.Module module, double joules) {
      if (!this.level().isClientSide && Double.isFinite(joules) && !(joules <= 0.0)) {
         int bit = TrackedBallistics.bit(module);
         if (bit != 0) {
            int i = module.ordinal();
            this.moduleDamage[i] = Math.max(0.0, Math.min(this.moduleDamage[i], TrackedBallistics.threshold(this.spec, module)) - joules);
            if (this.moduleDamage[i] == 0.0 && (this.damageMask & bit) != 0) {
               this.damageMask &= ~bit;
               this.rig().damageMask(this.damageMask & 31);
            }

            this.updateFx();
         }
      }
   }

   public void mendHull(float points) {
      if (!this.level().isClientSide && !this.isRemoved() && Float.isFinite(points) && points > 0.0F) {
         this.hullHealth = Math.min(this.maxHull(), this.hullHealth + points);
      }
   }

   @Override
   public HitMarks hitMarks() {
      return this.hitMarks;
   }

   @Override
   public VehicleMarkings markings() {
      return this.markings;
   }

   @Override
   public VehicleCages cages() {
      return this.cages;
   }

   @Override
   public String hitMarkBody(int body) {
      return body == 1 ? this.rig().turret().id() : this.rig().hull().id();
   }

   private void hurtModule(TrackedBallistics.Module module, double joules, DamageSource source) {
      if (!this.level().isClientSide && !this.displayMode && !VehicleSafeZones.safe(this) && Double.isFinite(joules) && !(joules <= 0.0)) {
         int bit = TrackedBallistics.bit(module);
         if (bit != 0) {
            this.moduleDamage[module.ordinal()] += joules;
            if (this.moduleDamage[module.ordinal()] >= TrackedBallistics.threshold(this.spec, module) && (this.damageMask & bit) == 0) {
               this.damageMask |= bit;
               if (module == TrackedBallistics.Module.ENGINE) {
                  this.setRunning(false);
                  ModuleHits.engineFailed(this);
               }

               this.rig().damageMask(this.damageMask & 31);
               if (module == TrackedBallistics.Module.AMMO) {
                  this.startCookOff(source != null ? source : this.level().damageSources().explosion(this, null));
               }
            }

            this.updateFx();
         }
      }
   }

   public Bmp2Entity(EntityType<? extends Bmp2Entity> type, Level level) {
      this(type, level, TrackedSpec.BMP2);
   }

   public Bmp2Entity(EntityType<? extends Bmp2Entity> type, Level level, TrackedSpec spec) {
      super(type, level);
      this.spec = spec;
      this.weapons = new Bmp2Weapons(spec);
      this.crew = Bmp2Crew.create(spec);
      this.crewHistory = new Bmp2CrewHistory(spec);
      this.hullHealth = this.maxHull();
      int roofs = spec.roofGuns().size();
      this.roofYaw = new double[roofs];
      this.roofPitch = new double[roofs];
      this.roofTrigger = new boolean[roofs];
      this.roofInput = new long[roofs];
      this.roofTarget = new Vec3[roofs];
      this.setNoGravity(true);
   }

   public static Bmp2Entity spawn(Level level, double x, double y, double z, float yaw) {
      return spawn(level, x, y, z, yaw, TrackedSpec.BMP2);
   }

   public static Bmp2Entity spawn(Level level, double x, double y, double z, float yaw, TrackedSpec spec) {
      return spawn(level, x, y, z, yaw, spec, false);
   }

   public static Bmp2Entity spawn(Level level, double x, double y, double z, float yaw, TrackedSpec spec, boolean exhibit) {
      Bmp2Entity e = (Bmp2Entity)VehicleRegistry.tracked(spec).create(level);
      if (e == null) {
         return null;
      } else {
         e.setPos(x, y, z);
         e.setYRot(yaw);
         if (exhibit ? VehicleWorld.exhibitClear(level, e, e.getBoundingBox()) : level.noCollision(e, e.getBoundingBox())) {
            e.exhibit = exhibit;
            e.syncFuel(true);
            level.addFreshEntity(e);
            e.assembly();
            return e;
         } else {
            return null;
         }
      }
   }

   public String physicsId() {
      return this.spec.entityId() + "/" + this.getUUID();
   }

   public boolean chain() {
      return this.chain;
   }

   public TrackedAssembly assembly() {
      VehicleWorld owner = VehicleWorld.get(this.level());
      if (this.assembly == null || this.assembly.owner() != owner || !owner.hasAuxiliary(this)) {
         if (this.level() instanceof ServerLevel server) {
            this.chain = IvfSettings.get(server.getServer()).tracks().chain() && this.spec.gear().chain();
         }

         this.assembly = new TrackedAssembly(this, owner);
      }

      return this.assembly;
   }

   public void retrack(boolean wantChain) {
      wantChain &= this.spec.gear().chain();
      if (!this.level().isClientSide && this.assembly != null && this.chain != wantChain) {
         VehicleWorld owner = VehicleWorld.find(this.level());
         if (owner != null && owner.hasAuxiliary(this) && !owner.physics().faulted()) {
            LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

            for (BodyHandle b : this.assembly.bodies()) {
               poses.put(b.id(), owner.physics().state(b));
            }

            this.remember(poses);
            owner.detachAuxiliary(this, false);
         }

         this.assembly = null;
         this.chain = wantChain;
         this.assembly();
      }
   }

   boolean follow(TrackedNetwork.State state) {
      int parts = state.poses().get(0).parts().size();
      boolean want;
      if (this.spec.gear().chain() && parts == Bmp2Rig.bodyCount(this.spec, false)) {
         want = true;
      } else {
         if (parts != Bmp2Rig.bodyCount(this.spec, true)) {
            return false;
         }

         want = false;
      }

      if (want == this.chain) {
         return false;
      } else {
         VehicleWorld owner = VehicleWorld.find(this.level());
         if (owner != null && owner.hasAuxiliary(this)) {
            owner.detachAuxiliary(this, false);
         }

         this.assembly = null;
         this.chain = want;
         this.assembly().receive(state);
         return true;
      }
   }

   public Bmp2Rig rig() {
      return this.assembly().rig();
   }

   public float launcherRaise(float partial) {
      int step = this.weapons.selected() == Bmp2Weapons.Ammo.TOW ? (this.launcherRaise < 40 ? 1 : 0) : (this.launcherRaise > 0 ? -1 : 0);
      double t = Math.max(0.0F, Math.min(1.0F, (this.launcherRaise + step * partial) / 40.0F));
      return (float)(t < 0.5 ? 8.0 * t * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 4.0) / 2.0);
   }

   public boolean launcherRaised() {
      return this.launcherRaise >= 40;
   }

   public BodyState hullPose() {
      return this.assembly().owner().physics().state(this.rig().hull());
   }

   public Quat initialRotation() {
      return this.savedRotation == null ? Quat.axisAngle(Vec3.Y, -Math.toRadians(this.getYRot())) : this.savedRotation;
   }

   protected void defineSynchedData() {
      this.entityData.define(LIVERY, HumveeLivery.GREEN.ordinal());
      this.entityData.define(FUEL, 0.0F);
      this.entityData.define(FX, (byte)0);
      this.entityData.define(FLOOD, 0.0F);
      this.entityData.define(KITS, 0);
   }

   public Vec3[] wheelHubs() {
      if (this.hubs == null) {
         TrackedSpec.Gear gear = this.spec.gear();
         TrackLoop.Roller first = gear.rollers().get(0);
         TrackLoop.Roller last = gear.rollers().get(gear.roadWheels() - 1);
         double x = gear.trackX();
         this.hubs = new Vec3[]{
            new Vec3(-x, first.center().y(), first.center().z()),
            new Vec3(x, first.center().y(), first.center().z()),
            new Vec3(-x, last.center().y(), last.center().z()),
            new Vec3(x, last.center().y(), last.center().z())
         };
         this.hubRadius = Math.max(first.radius(), last.radius()) + gear.padding();
      }

      return this.hubs;
   }

   public double hubRadius() {
      this.wheelHubs();
      return this.hubRadius;
   }

   private void waterTick() {
      TrackedWater water = this.rig().water();
      water.health(this.hullHealth / Math.max(1.0F, this.maxHull()));
      float flood = (float)water.flooded();
      if (Math.abs(flood - this.flooded()) >= 0.02F || flood != this.flooded() && (flood == 0.0F || flood == 1.0F)) {
         this.entityData.set(FLOOD, flood);
      }

      BodyState hull = this.hullPose();
      boolean moving = hull.linearVelocity().lengthSquared() > 0.04;
      if (!moving && !this.wasWet ? this.tickCount % 20 == 0 : this.tickCount % 2 == 0) {
         VehicleWater.Wade wade = VehicleWater.sample(this.level(), hull, this.wheelHubs(), this.hubRadius, null);
         this.rig().setWade(wade.max());
         this.wasWet = wade.wet();
      }
   }

   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         this.assembly();
         this.launcherRaise = this.weapons.selected() == Bmp2Weapons.Ammo.TOW ? Math.min(40, this.launcherRaise + 1) : Math.max(0, this.launcherRaise - 1);
         if (!this.level().isClientSide) {
            this.dropGhostSeats();
            HitMarks.flush(this);
            if (this.displayMode && this.running) {
               this.setRunning(false);
            }

            this.engineHeard();
            KitEffects.applyMass(this);
            this.crew.tick(this.seats.values());
            this.burnFuel();
            this.waterTick();
            if (!this.displayMode && !this.exhibit && WinterGround.due(this)) {
               if (this.winter == null) {
                  this.winter = WinterGround.footprint(this);
               }

               WinterGround.tick(this, this.winter, this.hullPose(), this.assembly().owner().physics().state(this.rig().barrel()), this.spec.mass());
            }

            if (!this.displayMode && !this.exhibit) {
               this.ram = VehicleRam.tick(this, this.ram, this.hullPose(), this.spec.mass());
            }

            if (this.running != this.audible || this.running && this.tickCount % 5 == 0) {
               VehicleAudioNetwork.trackedEngine(this, this.running);
               this.audible = this.running;
            }

            this.tickModules();
            if (this.isRemoved()) {
               return;
            }

            this.weapons.tick();
            if (this.level().getGameTime() - this.lastGunnerInput > 6L
               || this.cookOffTicks > 0
               || (this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.AMMO)) != 0) {
               this.trigger = false;
            }

            LivingEntity operator = this.getPassengers()
               .stream()
               .filter(p -> this.seat(p) == this.gunnerSeat() && p instanceof LivingEntity)
               .map(LivingEntity.class::cast)
               .findFirst()
               .orElse(null);
            if (operator == null && this.gunTarget != null) {
               this.gunTarget = null;
               this.stabiliser.reset();
            }

            if (this.rocketLoading) {
               this.loadRocket();
            }

            if (((this.damageMask & 24) == 0 || this.weapons.selected().group == Bmp2Weapons.Group.SMOKE)
               && this.trigger
               && this.weapons.ready()
               && MountedWeapons.fireTracked(this, operator, this.weapons.selected())) {
               this.weapons.spend();
               if (this.weapons.selected().single()) {
                  this.trigger = false;
               }

               if (this.weapons.selected().group == Bmp2Weapons.Group.CANNON && (this.kitMask() & VehicleKit.MUZZLE_COVER.bit()) != 0) {
                  ArrayList<VehicleKit> left = new ArrayList<>(this.kits());
                  left.remove(VehicleKit.MUZZLE_COVER);
                  this.setKits(left);
               }

               if (this.weapons.selected().group == Bmp2Weapons.Group.CANNON
                  && this.spec.seatRoles().contains(TrackedSpec.SeatRole.LOADER)
                  && !this.seats.containsValue(this.spec.seatRoles().indexOf(TrackedSpec.SeatRole.LOADER))) {
                  this.weapons.hold(Bmp2Weapons.Group.CANNON, this.weapons.selected().fireDelay);
               }
            }

            for (int k = 0; k < this.roofTrigger.length; k++) {
               TrackedSpec.RoofGun roof = this.spec.roofGuns().get(k);
               Bmp2Weapons.Ammo ammo = this.weapons.roof().get(k);
               int seat = roof.seat();
               if (this.level().getGameTime() - this.roofInput[k] > 6L) {
                  this.roofTrigger[k] = false;
               }

               if (this.roofTarget[k] != null) {
                  this.layRoof(k);
               }

               if (this.roofTrigger[k]
                  && (roof.remote() || this.crew.open(this.spec.seat(seat).hatch()) && !(this.crew.lift(seat, 1.0) < 0.8))
                  && this.weapons.ready(ammo)) {
                  LivingEntity gunner = this.getPassengers()
                     .stream()
                     .filter(p -> this.seat(p) == seat && p instanceof LivingEntity)
                     .map(LivingEntity.class::cast)
                     .findFirst()
                     .orElse(null);
                  if (MountedWeapons.fireRoof(this, gunner, k, this.roofYaw[k], this.roofPitch[k])) {
                     this.weapons.spend(ammo);
                  }
               }
            }
         } else {
            this.weapons.tickClient();
         }
      }
   }

   private void engineHeard() {
      this.warmup.heard(this.running, this.tickCount, COLD);
   }

   public double engineWarmth() {
      return this.warmup.progress(this.tickCount);
   }

   private void setRunning(boolean value) {
      if (value != this.running && (!value || (this.damageMask & 4) == 0 && !this.fuelTank().dry())) {
         this.engineHeard();
         this.running = value;
         this.engineHeard();
         if (this.level() instanceof ServerLevel level) {
            BodyState root = this.assembly().owner().physics().state(this.rig().hull());
            String family = this.spec.model().sounds();
            VehicleAudioNetwork.emit(
               level, value ? VehicleAcoustics.Kind.trackedStart(family) : VehicleAcoustics.Kind.trackedStop(family), root.worldPoint(this.enginePoint()), 1.0F
            );
            VehicleAudioNetwork.trackedEngine(this, value);
            this.audible = value;
         }
      }
   }

   public void predictAim() {
      double[] aim = this.assembly().driverAim();
      if (aim != null) {
         this.predictYaw = aim[0];
         this.predictElevation = aim[1];
      }
   }

   public void predictStep(Bmp2Entity.PredictInput input) {
      boolean brakes = input == null || input.brake();
      float drive = input == null ? 0.0F : input.throttle();
      float turn = input == null ? 0.0F : input.steer();
      double power = ModuleRules.enginePower(this.engineIntegrity(), (this.damageMask & 4) != 0);
      Bmp2Rig rig = this.rig();
      rig.damageMask(this.damageMask & 31);
      rig.controls(
         drive * (power > 0.0 ? power : 1.0) * this.warmup.pedal(this.tickCount),
         turn * (float)this.warmup.pedal(this.tickCount),
         brakes ? 1.0 : 0.0,
         brakes,
         this.running && (this.damageMask & 4) == 0
      );
      rig.aim(Math.toRadians(this.predictYaw), Math.toRadians(this.predictElevation));
      rig.hatches(this.crew);
      rig.water().flood(this.flooded());
      VehicleImpacts.watch(this, true);
   }

   public void beforePhysicsStep() {
      if (this.getControllingPassenger() == null || this.level().getGameTime() - this.lastInput > 10L) {
         this.throttle = this.steer = 0.0F;
         this.brake = !TowRopes.pulled(this);
      }

      double power = ModuleRules.enginePower(this.engineIntegrity(), (this.damageMask & 4) != 0);
      this.rig().damageMask(this.damageMask & 31);
      this.rig()
         .controls(
            this.throttle * (power > 0.0 ? power : 1.0) * this.warmup.pedal(this.tickCount),
            this.steer * (float)this.warmup.pedal(this.tickCount),
            this.brake ? 1.0 : 0.0,
            this.brake,
            this.running && (this.damageMask & 4) == 0
         );
      if (this.gunTarget != null) {
         this.stabilise();
         this.rig().aim(Math.toRadians(this.servoYaw), Math.toRadians(this.servoElevation));
      } else {
         this.leadReady = false;
         this.yawTrim = this.elevationTrim = 0.0;
         this.rig().aim(Math.toRadians(this.aimYaw), Math.toRadians(this.aimElevation));
      }

      this.rig().hatches(this.crew);
      VehicleImpacts.watch(this, !this.assembly().owner().clientDriven(this));
   }

   private void stabilise() {
      PhysicsWorld world = this.assembly().owner().physics();
      BodyState hull = world.state(this.rig().hull());
      TrackedSpec.Turret t = this.spec.turret();
      double dt = world.config().fixedStep();
      double lastYaw = this.aimYaw;
      double lastElevation = this.aimElevation;
      GunLaying.solveWorld(t.pivot(), this.layMuzzle(this.weapons.selected()), hull.worldPoint(t.ring()), hull.rotation(), this.gunTarget, this.wanted);
      if (this.weapons.selected().group == Bmp2Weapons.Group.ROCKET) {
         this.layRocket(world.state(this.rig().barrel()), hull);
      }

      double lineYaw = this.stabiliser.ready() ? this.stabiliser.yaw() : Double.NaN;
      double linePitch = this.stabiliser.pitch();
      double layYaw = this.layingYaw();
      double layPitch = this.layingPitch();
      this.stabiliser
         .step(
            hull.rotation(),
            this.wanted.yaw,
            this.wanted.elevation,
            this.aimYaw,
            this.aimElevation,
            layYaw,
            layPitch,
            layYaw * LAYING_ACCELERATION,
            layPitch * LAYING_ACCELERATION,
            dt,
            t.depression(),
            t.elevation(),
            this.laid
         );
      this.aimYaw = Mth.wrapDegrees(this.laid.yaw);
      this.aimElevation = this.laid.elevation;
      double yawRate = 0.0;
      double elevationRate = 0.0;
      if (this.leadReady && !Double.isNaN(lineYaw)) {
         double cp = Math.cos(Math.toRadians(linePitch));
         GunLaying.localAngles(
            hull.rotation(), Math.sin(Math.toRadians(lineYaw)) * cp, Math.sin(Math.toRadians(linePitch)), Math.cos(Math.toRadians(lineYaw)) * cp, this.held
         );
         yawRate = Mth.wrapDegrees(this.held.yaw - lastYaw) / dt;
         elevationRate = (Math.max(t.depression(), Math.min(t.elevation(), this.held.elevation)) - lastElevation) / dt;
      }

      double smooth = 1.0 - Math.exp(-dt / 0.03);
      this.yawLeadRate = this.yawLeadRate + (yawRate - this.yawLeadRate) * smooth;
      this.elevationLeadRate = this.elevationLeadRate + (elevationRate - this.elevationLeadRate) * smooth;
      this.leadReady = true;
      BodyState turret = world.state(this.rig().turret());
      BodyState gun = world.state(this.rig().gun());
      Vec3 cradle = turret.rotation().conjugate().multiply(gun.rotation()).rotate(Vec3.Z);
      Vec3 ring = hull.rotation().conjugate().multiply(turret.rotation()).rotate(Vec3.Z);
      double actualElevation = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, cradle.y()))));
      double actualYaw = Math.toDegrees(Math.atan2(ring.x(), ring.z()));
      double turnRate = Math.toDegrees(Math.abs(turret.angularVelocity().subtract(hull.angularVelocity()).dot(hull.rotation().rotate(Vec3.Y))));
      double pitchRate = Math.toDegrees(Math.abs(gun.angularVelocity().subtract(turret.angularVelocity()).dot(turret.rotation().rotate(Vec3.X))));
      double elevationError = this.aimElevation - actualElevation;
      double yawError = Mth.wrapDegrees(this.aimYaw - actualYaw);
      if (Math.abs(elevationError) < 1.5 && pitchRate < 1.0 && Math.abs(this.elevationLeadRate) < 1.0) {
         this.elevationTrim = Math.max(-3.0, Math.min(3.0, this.elevationTrim + elevationError * dt / 0.35));
      }

      if (Math.abs(yawError) < 1.5 && turnRate < 1.0 && Math.abs(this.yawLeadRate) < 1.0) {
         this.yawTrim = Math.max(-3.0, Math.min(3.0, this.yawTrim + yawError * dt / 0.35));
      }

      this.servoYaw = Mth.wrapDegrees(this.aimYaw + (this.yawLeadRate + this.stabiliser.yawSpeed() * LAY_LEAD) * t.yawServo()[1] / t.yawServo()[0] + this.yawTrim);
      this.servoElevation = Math.max(
         t.depression(),
         Math.min(
            t.elevation(),
            this.aimElevation + (this.elevationLeadRate + this.stabiliser.pitchSpeed() * LAY_LEAD) * t.pitchServo()[1] / t.pitchServo()[0] + this.elevationTrim
         )
      );
   }

   private void layRocket(BodyState gun, BodyState hull) {
      TrackedSpec.Turret t = this.spec.turret();
      Vec3 m = gun.worldPoint(this.layMuzzle(this.weapons.selected()).subtract(t.pivot()));
      double dx = this.gunTarget.x() - m.x();
      double dz = this.gunTarget.z() - m.z();
      double d = Math.sqrt(dx * dx + dz * dz);
      if (!(d < 1.0)) {
         long tick = this.level().getGameTime();
         if (tick != this.rocketSolved) {
            this.rocketSolved = tick;
            RocketFlight.TOS.solve(d, this.gunTarget.y() - m.y(), RocketFlight.TOS.minElevation, this.rocketSolution);
         }

         double e = Math.toRadians(this.rocketSolution.elevation);
         double c = Math.cos(e);
         GunLaying.localAngles(hull.rotation(), dx / d * c, Math.sin(e), dz / d * c, this.rocketLine);
         this.wanted.elevation = this.rocketLine.elevation;
      }
   }

   public RocketFlight.Solution rocketSolution() {
      return this.rocketSolution;
   }

   private double layingYaw() {
      TrackedSpec.Turret t = this.spec.turret();
      return this.weapons.carries(Bmp2Weapons.Ammo.TOS_220) ? t.traverseRate() : Math.max(LAY_YAW, t.traverseRate() * 1.3);
   }

   private double layingPitch() {
      TrackedSpec.Turret t = this.spec.turret();
      return this.weapons.carries(Bmp2Weapons.Ammo.TOS_220) ? t.elevationRate() : Math.max(LAY_PITCH, t.elevationRate());
   }

   private void layRoof(int k) {
      TrackedSpec.RoofGun roof = this.spec.roofGuns().get(k);
      BodyState turret = this.assembly().owner().physics().state(this.rig().turret());
      GunLaying.solveWorld(Vec3.ZERO, Vec3.Z, turret.worldPoint(roof.pivot()), turret.rotation(), this.roofTarget[k], this.wanted);
      this.roofYaw[k] = Mth.wrapDegrees(this.wanted.yaw);
      this.roofPitch[k] = Math.max(roof.depression(), Math.min(roof.elevation(), this.wanted.elevation));
   }

   private boolean sane(Vec3 point) {
      return point != null && point.subtract(new Vec3(this.getX(), this.getY(), this.getZ())).lengthSquared() < 1.6E7;
   }

   public int tracksLost() {
      return ((this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.LEFT_TRACK)) != 0 ? 1 : 0)
         + ((this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.RIGHT_TRACK)) != 0 ? 1 : 0);
   }

   public boolean driveLost() {
      return (this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.ENGINE)) != 0;
   }

   public boolean botFire(LivingEntity bot, double x, double y, double z, int kind, boolean fire) {
      if (this.level().isClientSide
         || this.isRemoved()
         || this.displayMode
         || bot == null
         || bot instanceof Player
         || !bot.isAlive()
         || bot.getVehicle() != this
         || this.seat(bot) != this.gunnerSeat()) {
         return false;
      } else if ((this.damageMask & 24) == 0 && (this.damageMask & TrackedBallistics.bit(TrackedBallistics.Module.AMMO)) == 0 && this.cookOffTicks <= 0) {
         Bmp2Weapons.Ammo ammo = this.botAmmo(kind);
         if (ammo == null) {
            this.trigger = false;
            return false;
         } else {
            if (this.weapons.selected() != ammo) {
               this.weapons.select(ammo);
            }

            if (this.weapons.rounds(ammo) <= 0 && this.weapons.reloadTicks(ammo) == 0) {
               this.weapons.replenish(ammo, this.weapons.capacity(ammo));
            }

            Vec3 point = new Vec3(x, y, z);
            if (this.sane(point)) {
               this.gunTarget = point;
            }

            this.lastGunnerInput = this.level().getGameTime();
            this.trigger = fire && this.gunTarget != null && this.boreError(ammo, this.gunTarget) <= 4.0;
            return true;
         }
      } else {
         this.trigger = false;
         return false;
      }
   }

   public boolean weaponReloading() {
      Bmp2Weapons.Ammo ammo = this.weapons.selected();
      return this.weapons.reloadTicks(ammo) > 0 || this.weapons.rounds(ammo) <= 0 || this.weapons.jamTicks(ammo) > 0;
   }

   private double boreError(Bmp2Weapons.Ammo ammo, Vec3 point) {
      PhysicsWorld world = this.assembly().owner().physics();
      BodyState gun = world.state(this.rig().barrel());
      TrackedSpec.Turret turret = this.spec.turret();
      Vec3 origin = this.turretMuzzle(ammo)
         ? world.state(this.rig().turret()).worldPoint(this.boreMuzzle(ammo))
         : gun.worldPoint(this.boreMuzzle(ammo).subtract(turret.pivot()));
      Vec3 bore = gun.rotation().rotate(Vec3.Z);
      Vec3 line = point.subtract(origin);
      double length = line.length();
      if (!(length > 1.0E-6)) {
         return 0.0;
      } else {
         double cos = Math.max(-1.0, Math.min(1.0, bore.dot(line) / (bore.length() * length)));
         return Math.toDegrees(Math.acos(cos));
      }
   }

   private Bmp2Weapons.Ammo botAmmo(int kind) {
      Bmp2Weapons.Ammo[] order = switch (kind) {
         case 1 -> new Bmp2Weapons.Ammo[]{Bmp2Weapons.Ammo.PKT, Bmp2Weapons.Ammo.M240};
         case 2 -> new Bmp2Weapons.Ammo[]{
            Bmp2Weapons.Ammo.APFSDS_125,
            Bmp2Weapons.Ammo.APFSDS_120,
            Bmp2Weapons.Ammo.DM53,
            Bmp2Weapons.Ammo.OFL_120,
            Bmp2Weapons.Ammo.AP_35,
            Bmp2Weapons.Ammo.AP_25,
            Bmp2Weapons.Ammo.AP,
            Bmp2Weapons.Ammo.AP_2A72,
            Bmp2Weapons.Ammo.HEAT_125,
            Bmp2Weapons.Ammo.HEAT_120,
            Bmp2Weapons.Ammo.DM12,
            Bmp2Weapons.Ammo.OECC_120,
            Bmp2Weapons.Ammo.HE_125,
            Bmp2Weapons.Ammo.DM11,
            Bmp2Weapons.Ammo.OE_120,
            Bmp2Weapons.Ammo.HE_35,
            Bmp2Weapons.Ammo.OF_100,
            Bmp2Weapons.Ammo.HE_25,
            Bmp2Weapons.Ammo.HE,
            Bmp2Weapons.Ammo.HE_2A72
         };
         default -> {
            Bmp2Weapons.Ammo now = this.weapons.selected();
            yield now.group != Bmp2Weapons.Group.SMOKE && now.group != Bmp2Weapons.Group.MISSILE
               ? new Bmp2Weapons.Ammo[]{now}
               : new Bmp2Weapons.Ammo[]{
                  Bmp2Weapons.Ammo.APFSDS_125,
                  Bmp2Weapons.Ammo.APFSDS_120,
                  Bmp2Weapons.Ammo.DM53,
                  Bmp2Weapons.Ammo.OFL_120,
                  Bmp2Weapons.Ammo.AP_35,
                  Bmp2Weapons.Ammo.AP_25,
                  Bmp2Weapons.Ammo.AP,
                  Bmp2Weapons.Ammo.AP_2A72,
                  Bmp2Weapons.Ammo.PKT,
                  Bmp2Weapons.Ammo.M240
               };
         }
      };
      Bmp2Weapons.Ammo first = null;

      for (Bmp2Weapons.Ammo a : order) {
         if (this.weapons.carries(a)) {
            if (first == null) {
               first = a;
            }

            if (this.weapons.rounds(a) > 0 && this.weapons.reloadTicks(a) == 0) {
               return a;
            }
         }
      }

      return first;
   }

   public void control(Player player, TrackedNetwork.Controls input) {
      if (player.getVehicle() == this && this.seat(player) >= 0 && input.sequence() > this.sequences.getOrDefault(player.getUUID(), -1L)) {
         this.sequences.put(player.getUUID(), input.sequence());
         if (input.cycleSeat()) {
            this.cycle(player);
         } else {
            if (this.seat(player) == 0) {
               this.lastInput = this.level().getGameTime();
               this.throttle = input.throttle();
               this.steer = input.steer();
               this.brake = input.brake();
               if (input.toggleEngine()) {
                  if (this.running) {
                     this.setRunning(false);
                  } else {
                     this.start(player);
                  }
               }
            }

            if (this.seat(player) == this.gunnerSeat()) {
               this.lastGunnerInput = this.level().getGameTime();
               TrackedSpec.Turret t = this.spec.turret();
               if (input.target() != null) {
                  if (this.sane(input.target())) {
                     this.gunTarget = input.target();
                  }
               } else {
                  if (this.gunTarget != null) {
                     this.gunTarget = null;
                     this.stabiliser.reset();
                  }

                  double yawStep = this.layingYaw() / 20.0;
                  double pitchStep = this.layingPitch() / 20.0;
                  double delta = Mth.wrapDegrees(input.yaw() - this.aimYaw);
                  this.aimYaw = Mth.wrapDegrees(this.aimYaw + Math.max(-yawStep, Math.min(yawStep, delta)));
                  this.aimElevation = this.aimElevation
                     + Math.max(
                        -pitchStep, Math.min(pitchStep, Math.max(t.depression(), Math.min(t.elevation(), (double)input.elevation())) - this.aimElevation)
                     );
               }

               if (input.ammo() >= 0) {
                  this.weapons.select(Bmp2Weapons.Ammo.byId(input.ammo()));
               }

               this.trigger = input.trigger();
               if (input.reload()) {
                  this.rearm(player, this.weapons.selected());
               }
            }

            TrackedSpec.RoofGun roof = this.spec.roofGun(this.seat(player));
            if (roof != null) {
               int k = this.spec.roofGuns().indexOf(roof);
               this.roofInput[k] = this.level().getGameTime();
               if (input.target() != null) {
                  if (this.sane(input.target())) {
                     this.roofTarget[k] = input.target();
                     this.layRoof(k);
                  }
               } else {
                  this.roofTarget[k] = null;
                  this.roofYaw[k] = Mth.wrapDegrees(input.yaw());
                  this.roofPitch[k] = Math.max(roof.depression(), Math.min(roof.elevation(), (double)input.elevation()));
               }

               this.roofTrigger[k] = input.trigger();
               if (input.reload()) {
                  this.rearm(player, this.weapons.roof().get(k));
               }
            }
         }
      }
   }

   private void loadRocket() {
      Bmp2Weapons.Ammo ammo = Bmp2Weapons.Ammo.TOS_220;
      if (!this.weapons.carries(ammo) || this.trigger) {
         this.rocketLoading = false;
      } else if (this.weapons.reloadTicks(ammo) <= 0) {
         if (!this.weapons.accepts(ammo)) {
            this.rocketLoading = false;
         } else {
            int commander = this.spec.seatRoles().indexOf(TrackedSpec.SeatRole.COMMANDER);
            Player gunner = null;
            int pass = 0;

            boolean creative;
            label85:
            while (true) {
               if (pass >= 2) {
                  this.rocketLoading = false;
                  if (gunner != null) {
                     gunner.displayClientMessage(
                        Component.translatable("message.ivf.bmp2_no_ammo", new Object[]{Component.translatable(WeaponItems.forBmp2(ammo).getDescriptionId())}), true
                     );
                  }

                  return;
               }

               for (Entity p : this.getPassengers()) {
                  if (p instanceof Player player && this.seat(p) == (pass == 0 ? this.gunnerSeat() : commander)) {
                     if (pass == 0) {
                        gunner = player;
                     }

                     creative = player.getAbilities().instabuild;
                     if (creative) {
                        break label85;
                     }

                     Inventory inventory = player.getInventory();
                     int slot = -1;

                     for (int i = 0; i < inventory.getContainerSize() && slot < 0; i++) {
                        if (inventory.getItem(i).is(WeaponItems.forBmp2(ammo))) {
                           slot = i;
                        }
                     }

                     if (slot >= 0) {
                        inventory.getItem(slot).shrink(1);
                        break label85;
                     }
                  }
               }

               pass++;
            }

            this.weapons.replenish(ammo, creative ? this.weapons.capacity(ammo) : 1);
            if (this.level() instanceof ServerLevel server) {
               VehicleAudioNetwork.emit(
                  server, VehicleAcoustics.Kind.BMP2_RELOAD, this.assembly().owner().physics().state(this.rig().turret()).position(), 0.8F
               );
            }
         }
      }
   }

   private void rearm(Player player, Bmp2Weapons.Ammo ammo) {
      if (ammo.group == Bmp2Weapons.Group.ROCKET) {
         if (!this.weapons.accepts(ammo) && this.weapons.reloadTicks(ammo) == 0) {
            player.displayClientMessage(Component.translatable("message.ivf.bmp2_load_full", new Object[]{Component.translatable(ammo.translationKey())}), true);
         } else {
            this.rocketLoading = true;
            this.loadRocket();
         }
      } else if (!this.weapons.accepts(ammo)) {
         if (this.weapons.reloadTicks(ammo) == 0) {
            player.displayClientMessage(Component.translatable("message.ivf.bmp2_load_full", new Object[]{Component.translatable(ammo.translationKey())}), true);
         }
      } else {
         int given = this.weapons.capacity(ammo);
         if (!player.getAbilities().instabuild) {
            Item item = WeaponItems.forBmp2(ammo);
            Inventory inventory = player.getInventory();
            int slot = -1;

            for (int i = 0; i < inventory.getContainerSize(); i++) {
               if (inventory.getItem(i).is(item)
                  && (slot < 0 || WeaponItems.left(inventory.getItem(slot)) == 0 && WeaponItems.left(inventory.getItem(i)) > 0)) {
                  slot = i;
               }
            }

            if (slot < 0) {
               player.displayClientMessage(Component.translatable("message.ivf.bmp2_no_ammo", new Object[]{Component.translatable(item.getDescriptionId())}), true);
               return;
            }

            ItemStack box = inventory.getItem(slot);
            int full = WeaponItems.perItem(ammo, this.weapons.capacity(ammo));
            given = WeaponItems.holds(box, full);
            int rest = ammo == Bmp2Weapons.Ammo.SMOKE
               ? 0
               : WeaponItems.percent(given - Math.min(given, this.weapons.capacity(ammo) - this.weapons.rounds(ammo)), full);
            box.shrink(1);
            if (rest >= 5) {
               ItemStack opened = WeaponItems.opened(item, rest);
               if (!inventory.add(opened)) {
                  player.drop(opened, false);
               }
            }
         }

         this.weapons.replenish(ammo, given);
         if (this.level() instanceof ServerLevel server) {
            VehicleAudioNetwork.emit(server, VehicleAcoustics.Kind.BMP2_RELOAD, this.assembly().owner().physics().state(this.rig().turret()).position(), 1.0F);
         }
      }
   }

   public static float engineRpm(double speed) {
      return (float)Bmp2Drive.engineRpm(speed);
   }

   public float rpm(double speed) {
      return (float)this.spec.drive().engineRpm(speed);
   }

   public double maxRpm() {
      return this.spec.drive().maxRpm();
   }

   public boolean running() {
      return this.running;
   }

   public boolean parking() {
      return this.brake;
   }

   public int ammunition() {
      return this.weapons.rounds(this.weapons.selected());
   }

   public Bmp2Weapons weapons() {
      return this.weapons;
   }

   public Map<UUID, Integer> seatMap() {
      return Map.copyOf(this.seats);
   }

   public int seat(Entity p) {
      return this.seats.getOrDefault(p.getUUID(), -1);
   }

   public void receive(TrackedNetwork.State state) {
      this.seats.clear();
      this.seats.putAll(state.seats());
      this.running = state.running();
      this.engineHeard();
      this.brake = state.parking();
      this.weapons.receive(state.selected(), state.loads(), state.reloads());
      this.weapons.receiveJam(state.jam());
      this.damageMask = state.damage();
      this.crew.restore(state.hatches(), state.hatchTimes());
      this.crewHistory.accept(state.poses().get(state.poses().size() - 1).step() * this.assembly().owner().physics().config().fixedStep(), state.hatchTimes());
   }

   public LivingEntity getControllingPassenger() {
      return this.getPassengers().stream().filter(p -> this.seat(p) == 0 && p instanceof LivingEntity).map(LivingEntity.class::cast).findFirst().orElse(null);
   }

   protected boolean canAddPassenger(Entity p) {
      return this.getPassengers().size() < this.spec.seats().size() && !this.displayMode;
   }

   public boolean shouldBeSaved() {
      return VehicleReconnect.shouldSave(this);
   }

   public boolean mount(Player player, int seat) {
      return this.mount(player, seat, false, false);
   }

   public boolean restoreRider(Player player, int seat) {
      return this.mount(player, seat, true, false);
   }

   public boolean mountBot(LivingEntity bot, int seat) {
      if (!this.level().isClientSide && !this.isRemoved() && bot != null && !(bot instanceof Player) && bot.isAlive()) {
         if (bot.getVehicle() == this) {
            if (this.seat(bot) == seat) {
               return true;
            }

            bot.stopRiding();
         }

         if (seat == 0 && this.fuelTank().dry()) {
            return false;
         } else if (!this.mount(bot, seat, false, true)) {
            return false;
         } else if (bot.getVehicle() == this && this.seat(bot) == seat) {
            this.positionRider(bot);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean botAtWheel() {
      LivingEntity d = this.getControllingPassenger();
      return d != null && !(d instanceof Player);
   }

   private boolean mount(Entity rider, int seat, boolean returning, boolean bot) {
      if (returning && !this.level().isClientSide) {
         this.dropGhostSeats();
      }

      if (!this.level().isClientSide
         && !this.isRemoved()
         && !this.displayMode
         && seat >= 0
         && seat < this.spec.seats().size()
         && !this.seats.containsValue(seat)
         && this.canAddPassenger(rider)
         && (returning || bot || !(Math.abs(this.rig().speed()) > IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED)))) {
         this.seats.put(rider.getUUID(), seat);
         if (!rider.startRiding(this, returning || bot)) {
            this.seats.remove(rider.getUUID());
            return false;
         } else {
            if (seat == 0) {
               if (!returning) {
                  this.start(rider);
               }

               this.brake = true;
               this.lastInput = this.level().getGameTime();
            }

            this.sequences.remove(rider.getUUID());
            return true;
         }
      } else {
         return false;
      }
   }

   public void driveBot(float drive, float turn, boolean brakes) {
      if (!this.level().isClientSide && !this.isRemoved() && this.botAtWheel()) {
         this.lastInput = this.level().getGameTime() + 12L - 10L;
         this.throttle = this.botReverse ? -drive : drive;
         this.steer = turn;
         this.brake = brakes;
      }
   }

   public boolean driveBotReverse(boolean reverse) {
      if (!this.level().isClientSide && !this.isRemoved() && this.botAtWheel()) {
         this.botReverse = reverse;
         return true;
      } else {
         return false;
      }
   }

   public String seatRefusal(Player player, int target) {
      if (player.getVehicle() != this) {
         return "message.ivf.seat_not_inside";
      } else if (Math.abs(this.rig().speed()) > IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED)) {
         return "message.ivf.seat_moving";
      } else if (target < 0 || target < this.spec.seats().size() && !this.seats.containsValue(target)) {
         return target < 0 && this.seats.size() >= this.spec.seats().size() ? "message.ivf.seat_none_free" : null;
      } else {
         return target == this.seat(player) ? "message.ivf.seat_already" : "message.ivf.seat_taken";
      }
   }

   public boolean moveToSeat(Player player, int target) {
      if (!this.level().isClientSide && target >= 0 && this.seatRefusal(player, target) == null) {
         this.occupy(player, target);
         return true;
      } else {
         return false;
      }
   }

   private void cycle(Player player) {
      String refusal = this.seatRefusal(player, -1);
      if (refusal != null) {
         player.displayClientMessage(Component.translatable(refusal), true);
      } else {
         int old = this.seat(player);
         int count = this.spec.seats().size();

         for (int n = 1; n < count; n++) {
            int next = (old + n) % count;
            if (!this.seats.containsValue(next)) {
               this.occupy(player, next);
               return;
            }
         }
      }
   }

   private void occupy(Player player, int next) {
      int previous = this.seat(player);
      SeatBelts.release(player);
      this.seats.put(player.getUUID(), next);
      if (previous == 0 || next == 0) {
         this.throttle = this.steer = 0.0F;
         this.brake = true;
         this.lastInput = this.level().getGameTime();
      }

      if (previous == this.gunnerSeat() || next == this.gunnerSeat()) {
         this.trigger = false;
         this.lastGunnerInput = this.level().getGameTime();
      }

      for (int k = 0; k < this.roofTrigger.length; k++) {
         if (this.spec.roofGuns().get(k).seat() == previous || this.spec.roofGuns().get(k).seat() == next) {
            this.roofTrigger[k] = false;
         }
      }

      this.positionRider(player);
   }

   public void shutAllHatches() {
      if (!this.isRemoved() && !this.level().isClientSide) {
         for (int i = 0; i < this.spec.hatches().size(); i++) {
            if (this.crew.open(i)) {
               this.crew.toggle(i);
            }
         }
      }
   }

   public void toggleSeatHatch(Player player) {
      if (player.getVehicle() == this && this.seat(player) >= 0) {
         this.toggleHatch(player, this.spec.seat(this.seat(player)).hatch());
      }
   }

   public boolean toggleHatch(Player player, int index) {
      return this.toggleHatch(player, index, null);
   }

   private boolean toggleHatch(Player player, int index, Vec3 at) {
      if (!this.level().isClientSide && index >= 0 && index < this.spec.hatches().size()) {
         long now = this.level().getGameTime();
         if (now - this.hatchClicks.getOrDefault(player.getUUID(), -4611686018427387904L) < 4L) {
            return false;
         } else {
            this.hatchClicks.put(player.getUUID(), now);
            this.crew.toggle(index);
            if (this.level() instanceof ServerLevel server) {
               Bmp2Rig.Hatch panel = this.rig().hatches().get(index);
               VehicleAudioNetwork.emit(
                  server,
                  this.crew.open(index) ? VehicleAcoustics.Kind.DOOR_OPEN : VehicleAcoustics.Kind.DOOR_CLOSE,
                  this.assembly().owner().physics().state(panel.body()).position(),
                  1.0F
               );
               BodyState lid = this.assembly().owner().physics().state(panel.body());
               HandNetwork.door(player, this, index, at == null ? Vec3.ZERO : lid.rotation().conjugate().rotate(at.subtract(lid.position())));
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public InteractionResult interactAt(Player player, net.minecraft.world.phys.Vec3 hit, InteractionHand hand) {
      return this.use(
         player,
         hand,
         hit != null && Double.isFinite(hit.x) && Double.isFinite(hit.y) && Double.isFinite(hit.z)
            ? hit.add(this.getX(), this.getY(), this.getZ())
            : null
      );
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      return this.use(player, hand, null);
   }

   private InteractionResult use(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 claimed) {
      if (hand == InteractionHand.MAIN_HAND && (!(player.getMainHandItem().getItem() instanceof Jerrycan) || this.displayMode)) {
         if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
         } else if (this.displayMode) {
            return InteractionResult.CONSUME;
         } else if (VehicleCustomization.isPaintGun(player.getMainHandItem())) {
            VehicleCustomization.paintGun(this, player);
            return InteractionResult.CONSUME;
         } else {
            Optional<VehicleKit> kitItem = VehicleCustomization.kitOf(player.getMainHandItem());
            if (kitItem.isPresent()) {
               VehicleCustomization.applyKit(this, player, player.getMainHandItem(), kitItem.get());
               return InteractionResult.CONSUME;
            } else if (VehicleRegistry.isWrench(player.getMainHandItem())) {
               return InteractionResult.CONSUME;
            } else {
               Bmp2Interaction.Hit hit = Bmp2Interaction.target(this, player, claimed);
               if (hit == null && claimed != null) {
                  hit = Bmp2Interaction.target(this, player);
               }

               if (hit == null) {
                  return InteractionResult.PASS;
               } else if (hit.hatch() >= 0) {
                  return this.toggleHatch(player, hit.hatch(), hit.point()) ? InteractionResult.CONSUME : InteractionResult.PASS;
               } else if (player.getVehicle() == this) {
                  return InteractionResult.PASS;
               } else if (hit.seat() >= 0 && this.overturned()) {
                  player.displayClientMessage(Component.translatable("message.ivf.bmp2_overturned"), true);
                  return InteractionResult.FAIL;
               } else if (hit.seat() >= 0 && !this.mount(player, hit.seat())) {
                  player.displayClientMessage(Component.translatable(this.seats.containsValue(hit.seat()) ? "message.ivf.seat_taken" : "message.ivf.seat_moving"), true);
                  return InteractionResult.FAIL;
               } else {
                  return InteractionResult.CONSUME;
               }
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isControlledByLocalInstance() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return this.isVehicle() || distance < 36864.0;
   }

   protected boolean updateInWaterStateAndDoFluidPushing() {
      return false;
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide
         && !this.isRemoved()
         && !this.displayMode
         && (!VehicleSafeZones.safe(this) || source.getDirectEntity() instanceof Player)
         && Float.isFinite(amount)
         && !(amount <= 0.0F)) {
         if (source.getEntity() instanceof Player kitPlayer
            && source.getDirectEntity() == kitPlayer
            && source.is(DamageTypes.PLAYER_ATTACK)
            && !kitPlayer.isShiftKeyDown()
            && this.kitMask() != 0
            && VehicleRegistry.isWrench(kitPlayer.getMainHandItem())) {
            VehicleCustomization.removeLastKit(this, kitPlayer);
            return true;
         } else if (source.getEntity() instanceof Player player
            && source.getDirectEntity() == player
            && source.is(DamageTypes.PLAYER_ATTACK)
            && player.isShiftKeyDown()
            && VehicleRegistry.isWrench(player.getMainHandItem())) {
            if (!this.getPassengers().isEmpty()) {
               player.displayClientMessage(Component.translatable("message.ivf.pickup_occupied"), true);
               return false;
            } else {
               ItemStack item = new ItemStack(VehicleRegistry.trackedItem(this.spec));
               item.getOrCreateTag().merge(this.storedState());
               this.discard();
               if (!player.getInventory().add(item)) {
                  player.drop(item, false);
               }

               return true;
            }
         } else if (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)) {
            return false;
         } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            this.noteAttacker(source);
            Vec3 origin = CrewProtection.detonation(source);
            BodyState root = this.assembly().owner().physics().state(this.rig().hull());
            Vec3 point = origin == null ? root.position() : origin;
            double charge = VehicleExplosions.customCharge(source);
            if (DroneBlastWave.wave(source) != null) {
               if (origin == null) {
                  point = ForgeGeometry.physics(source.getDirectEntity().position());
               }

               DroneBlastWave.strike(
                  this, point, source, VehicleExplosions.fpvTargetPoints(this, source, amount, this.spec.modelId(), this.maxHull(), this.hullScale(), 1.9)
               );
               if (charge > 0.0 && !this.isRemoved()) {
                  VehicleExplosions.blast(this, point, charge, source);
               }

               return true;
            } else {
               if (charge > 0.0) {
                  VehicleExplosions.blast(this, point, charge, source);
                  if (!VehicleExplosions.droneBlast(source) || this.isRemoved()) {
                     return true;
                  }
               } else {
                  TrackedBallistics.blast(this, point, amount * 1200.0F, source);
               }

               double drone = VehicleExplosions.droneHullPoints(source, amount);
               double armoured = VehicleExplosions.fpvTargetPoints(this, source, amount, this.spec.modelId(), this.maxHull(), this.hullScale(), 0.0);
               if (armoured >= 0.0) {
                  drone = armoured;
               } else {
                  drone *= KitGuard.drone(this, source);
               }

               if (drone > 0.0 && !this.isRemoved()) {
                  this.applyHullDamage((float)(drone * this.hullScale()), source);
               }

               return true;
            }
         } else {
            if (BallisticDamage.gunBullet(source)) {
               this.noteAttacker(source);
               if (MountedWeapons.taczWarhead(this, source)) {
                  return true;
               }

               MountedWeapons.trackedBullet(this, source, amount);
            }

            return CrewProtection.carry(this, source, amount);
         }
      } else {
         return false;
      }
   }

   public CompoundTag storedState() {
      CompoundTag tag = new CompoundTag();
      tag.putString("IvfPaint", this.livery().id());
      tag.put("IvfBmp2Weapons", this.weapons.save());
      tag.putInt("IvfBmp2DamageMask", this.damageMask);
      CompoundTag wear = new CompoundTag();

      for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
         wear.putDouble(m.name(), this.moduleDamage[m.ordinal()]);
      }

      tag.put("IvfBmp2ModuleDamage", wear);
      tag.putInt("IvfBmp2Hatches", this.crew.mask());
      tag.putFloat("IvfBmp2Hull", this.hullHealth);
      tag.putDouble("IvfBmp2Fuel", this.fuelTank().litres());
      VehicleCustomization.writeKits(tag, this.kits());
      this.hitMarks.save(tag);
      this.markings.save(tag);
      this.cages.save(tag);
      return tag;
   }

   public void restoreStored(CompoundTag tag) {
      if (tag != null) {
         if (tag.contains("IvfBmp2Weapons", 10)) {
            this.weapons.load(tag.getCompound("IvfBmp2Weapons"));
         } else if (tag.contains("IvfBmp2Ammunition", 3)) {
            this.weapons.loadLegacy(tag.getInt("IvfBmp2Ammunition"));
         }

         if (tag.contains("IvfBmp2DamageMask", 3)) {
            this.damageMask = tag.getInt("IvfBmp2DamageMask") & 63;
            this.rig().damageMask(this.damageMask & 31);
         }

         if (tag.contains("IvfBmp2ModuleDamage", 10)) {
            CompoundTag wear = tag.getCompound("IvfBmp2ModuleDamage");

            for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
               double v = wear.getDouble(m.name());
               this.moduleDamage[m.ordinal()] = Double.isFinite(v) ? Math.max(0.0, v) : 0.0;
            }
         }

         if (tag.contains("IvfBmp2Hatches", 3)) {
            this.crew.restore(tag.getInt("IvfBmp2Hatches") & this.crew.fullMask(), this.crew.times());
         }

         if (tag.contains("IvfBmp2Hull", 5)) {
            this.hullHealth = this.hull(tag.getFloat("IvfBmp2Hull"));
         }

         if (tag.contains("IvfPaint", 8)) {
            this.setPaint(VehicleCustomization.paintOf(this.paintFamily(), tag));
         }

         if (tag.contains("IvfKits", 9)) {
            this.setKits(VehicleCustomization.kitsOf(this.kitKey(), tag));
         }

         if (tag.contains("IvfBmp2Fuel", 6)) {
            double litres = tag.getDouble("IvfBmp2Fuel");
            if (Double.isFinite(litres)) {
               this.fuelTank().set(litres);
               this.syncFuel(true);
            }
         }

         if (tag.contains("IvfHitMarks", 9)) {
            this.hitMarks.load(tag);
            HitMarks.loaded(this);
         }

         if (tag.contains("IvfMarkings", 10)) {
            this.markings.load(tag);
            VehicleMarkings.changed(this);
         }

         if (tag.contains("IvfCages", 10)) {
            this.cages.load(tag);
            VehicleCages.changed(this);
         }
      }
   }

   public boolean overturned() {
      BodyState root = this.level().isClientSide
         ? this.assembly().binding().renderFrame(1.0).snapshot().bodies().get(this.rig().hull().id())
         : this.assembly().owner().physics().state(this.rig().hull());
      return root.rotation().rotate(Vec3.Y).y() < 0.5;
   }

   public boolean canRiderInteract() {
      return true;
   }

   public Vec3 eye(Entity rider) {
      int index = Math.max(0, this.seat(rider));
      PhysicsWorld world = this.assembly().owner().physics();
      BodyState parent = world.state(this.turretSeat(index) ? this.rig().turret() : this.rig().hull());
      Vec3 anchor = parent.worldPoint(this.seatLocal(index, this.seatAnchor(index)));
      return anchor.add(parent.rotation().rotate(new Vec3(0.0, 0.6960000000000003, 0.0)));
   }

   public boolean shouldRiderSit() {
      return true;
   }

   private void dropGhostSeats() {
      Iterator<Entry<UUID, Integer>> it = this.seats.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, Integer> seat = it.next();
         boolean aboard = false;

         for (Entity p : this.getPassengers()) {
            if (p.getUUID().equals(seat.getKey())) {
               aboard = true;
            }
         }

         if (!aboard) {
            it.remove();
            this.sequences.remove(seat.getKey());
            int old = seat.getValue();
            if (old == 0) {
               this.throttle = this.steer = 0.0F;
               this.brake = true;
            }

            if (old == this.gunnerSeat()) {
               this.trigger = false;
            }

            for (int k = 0; k < this.roofTrigger.length; k++) {
               if (this.spec.roofGuns().get(k).seat() == old) {
                  this.roofTrigger[k] = false;
               }
            }
         }
      }
   }

   protected void addPassenger(Entity passenger) {
      super.addPassenger(passenger);
      RiderSync.boarded(this, passenger);
   }

   protected void removePassenger(Entity passenger) {
      int old = this.seat(passenger);
      super.removePassenger(passenger);
      if (!this.level().isClientSide) {
         this.seats.remove(passenger.getUUID());
         SeatBelts.release(passenger);
         RiderKnockdown.bailedOut(this, passenger);
         this.sequences.remove(passenger.getUUID());
         if (old == 0) {
            this.throttle = this.steer = 0.0F;
            this.brake = true;
            this.botReverse = false;
         }

         if (old == this.gunnerSeat()) {
            this.trigger = false;
            this.gunTarget = null;
            this.stabiliser.reset();
         }

         for (int k = 0; k < this.roofTrigger.length; k++) {
            if (this.spec.roofGuns().get(k).seat() == old) {
               this.roofTrigger[k] = false;
               this.roofTarget[k] = null;
            }
         }
      }
   }

   public void positionPassengers() {
      for (Entity p : this.getPassengers()) {
         this.positionRider(p);
      }
   }

   public Vec3 seatAnchor(int seat) {
      return this.seatAnchor(seat, this.assembly().owner().physics().snapshot());
   }

   public Vec3 seatAnchor(int seat, WorldSnapshot frame) {
      return this.level().isClientSide ? this.crewHistory.seat(seat, frame.time()) : this.crew.seat(seat, 1.0);
   }

   public double seatLift(int seat, WorldSnapshot frame) {
      return this.level().isClientSide ? this.crewHistory.lift(seat, frame.time()) : this.crew.lift(seat, 1.0);
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      int index = this.seat(passenger);
      if (index >= 0) {
         BodyState parent = this.assembly().owner().physics().state(this.turretSeat(index) ? this.rig().turret() : this.rig().hull());
         Vec3 anchor = parent.worldPoint(this.seatLocal(index, this.seatAnchor(index)));
         Vec3 foot = anchor.add(parent.rotation().rotate(new Vec3(0.0, -0.6000000000000001, 0.0)));
         move.accept(passenger, foot.x(), foot.y(), foot.z());
         passenger.fallDistance = 0.0F;
         passenger.setBoundingBox(CrewProtection.seatedBox(parent, this.seatLocal(index, this.seatAnchor(index)), 0.8));
      }
   }

   public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      TrackedSpec.Gear gear = this.spec.gear();
      double out = gear.trackX() + gear.shoeHalfWidth() + 0.83;
      double rear = gear.rollers().get(gear.rearEnd()).center().z() - 1.4;
      double front = gear.rollers().get(gear.frontEnd()).center().z() - 0.63;
      BodyState root = this.assembly().owner().physics().state(this.rig().hull());

      for (int side : new int[]{1, -1}) {
         for (double z : new double[]{rear, 0.0, front}) {
            Vec3 p = root.worldPoint(new Vec3(side * out, 0.5, z));
            AABB box = passenger.getBoundingBox().move(p.x() - passenger.getX(), p.y() - passenger.getY(), p.z() - passenger.getZ());
            if (this.level().noCollision(passenger, box) && VehicleWorld.get(this.level()).clear(box)) {
               return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
            }
         }
      }

      return new net.minecraft.world.phys.Vec3(this.getX(), this.getY() + 4.0, this.getZ());
   }

   @Override
   public void ivfCullingBox(AABB box) {
      this.culling = box;
   }

   public AABB getBoundingBoxForCulling() {
      AABB box = this.culling == null ? super.getBoundingBoxForCulling() : this.culling;
      return this.looseTracks == null ? box : box.minmax(this.looseTracks);
   }

   public void looseTracks(AABB box) {
      this.looseTracks = box;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf b) {
      TrackedNetwork.encodeState(this.assembly().packet(List.of()), b);
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.assembly().receive(TrackedNetwork.decodeState(b));
   }

   public void remember(Map<String, BodyState> poses) {
      this.saved = Map.copyOf(poses);
      BodyState root = this.saved.get(this.physicsId() + "/hull");
      if (root != null) {
         this.savedRotation = root.rotation();
      }
   }

   public void restorePhysics(PhysicsWorld world, List<BodyHandle> bodies) {
      if (this.saved.isEmpty() && !this.savedTag.isEmpty()) {
         LinkedHashMap<String, BodyState> map = new LinkedHashMap<>();

         for (BodyHandle b : bodies) {
            String key = b.id().substring(this.physicsId().length());
            if (this.savedTag.contains(key, 10)) {
               CompoundTag t = this.savedTag.getCompound(key);
               Vec3 p = vec(t, "p");
               Quat q = quat(t);
               Vec3 center = p.add(q.rotate(world.definition(b).mass().center()));
               map.put(b.id(), new BodyState(p, q, center, vec(t, "v"), vec(t, "w"), t.getBoolean("active")));
            }
         }

         this.saved = Map.copyOf(map);
      }

      if (this.saved.size() == bodies.size() && bodies.stream().allMatch(bx -> this.saved.containsKey(bx.id()))) {
         for (BodyHandle bx : bodies) {
            world.restoreLoosePose(bx, this.saved.get(bx.id()));
         }
      } else {
         BodyState old = this.saved.get(this.physicsId() + "/hull");
         if (old == null && this.savedTag.contains("/hull")) {
            CompoundTag t = this.savedTag.getCompound("/hull");
            Vec3 p = vec(t, "p");
            Quat q = quat(t);
            old = new BodyState(p, q, p, vec(t, "v"), vec(t, "w"), true);
         }

         if (old != null) {
            BodyState base = world.state(bodies.get(0));
            Quat rotation = old.rotation().multiply(base.rotation().conjugate());
            boolean hasLinks = this.savedTag.contains("/link/0/0") || this.saved.containsKey(this.physicsId() + "/link/0/0");
            boolean hasBarrel = this.savedTag.contains("/barrel") || this.saved.containsKey(this.physicsId() + "/barrel");
            boolean legacy = !this.savedTag.contains("/link/0/53") && !this.saved.containsKey(this.physicsId() + "/link/0/53") && (hasLinks || !hasBarrel);
            Vec3 origin = old.position().add(Vec3.Y.multiply(legacy ? 0.16 : 0.0));

            for (BodyHandle bx : bodies) {
               BodyState s = world.state(bx);
               Vec3 p = origin.add(rotation.rotate(s.position().subtract(base.position())));
               Quat q = rotation.multiply(s.rotation());
               Vec3 center = p.add(q.rotate(world.definition(bx).mass().center()));
               Vec3 v = old.linearVelocity().add(old.angularVelocity().cross(center.subtract(old.centerOfMass())));
               world.restoreLoosePose(bx, new BodyState(p, q, center, v, old.angularVelocity(), true));
            }
         }
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putString("Paint", this.livery().id());
      tag.putInt("Hatches", this.crew.mask());
      ListTag hatchTimes = new ListTag();

      for (float t : this.crew.times()) {
         hatchTimes.add(FloatTag.valueOf(t));
      }

      tag.put("HatchTimes", hatchTimes);
      if (this.assembly != null) {
         Map<String, BodyState> poses = this.assembly.owner().posesToSave(this, this.assembly.bodies());
         if (poses != null) {
            this.remember(poses);
         }
      }

      if (this.displayMode) {
         tag.putBoolean("IvfDisplay", true);
      }

      if (this.exhibit) {
         tag.putBoolean("IvfExhibit", true);
      }

      if (this.kitMask() != 0) {
         VehicleCustomization.writeKits(tag, this.kits());
      }

      if (this.lastAttacker != null) {
         tag.putUUID("IvfLastAttacker", this.lastAttacker);
         tag.putLong("IvfLastAttackTick", this.lastAttackTick);
      }

      CompoundTag poses = this.saved.isEmpty() ? this.savedTag.copy() : new CompoundTag();

      for (Entry<String, BodyState> e : this.saved.entrySet()) {
         BodyState s = e.getValue();
         CompoundTag p = new CompoundTag();
         put(p, "p", s.position());
         put(p, "v", s.linearVelocity());
         put(p, "w", s.angularVelocity());
         p.putDouble("qx", s.rotation().x());
         p.putDouble("qy", s.rotation().y());
         p.putDouble("qz", s.rotation().z());
         p.putDouble("qw", s.rotation().w());
         p.putBoolean("active", s.active());
         poses.put(e.getKey().substring(this.physicsId().length()), p);
      }

      tag.put("Physics", poses);
      tag.putBoolean("Running", this.running);
      tag.put("Weapons", this.weapons.save());
      tag.putDouble("AimYaw", this.aimYaw);
      tag.putDouble("AimElevation", this.aimElevation);
      tag.putInt("DamageMask", this.damageMask);
      if (this.cookOffTicks > 0) {
         tag.putInt("IvfCookOff", this.cookOffTicks);
      }

      if (this.fireTicks > 0) {
         tag.putInt("IvfFire", this.fireTicks);
      }

      tag.putDouble("Fuel", this.fuelTank().litres());
      CompoundTag wear = new CompoundTag();

      for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
         wear.putDouble(m.name(), this.moduleDamage[m.ordinal()]);
      }

      tag.put("ModuleDamage", wear);
      tag.putFloat("Hull", this.hullHealth);
      ListTag passengers = new ListTag();
      this.seats.forEach((id, index) -> {
         CompoundTag t = new CompoundTag();
         t.putUUID("uuid", id);
         t.putInt("seat", index);
         passengers.add(t);
      });
      tag.put("Seats", passengers);
      this.hitMarks.save(tag);
      this.markings.save(tag);
      this.cages.save(tag);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.displayMode = tag.getBoolean("IvfDisplay");
      this.exhibit = tag.getBoolean("IvfExhibit");
      this.entityData.set(KITS, VehicleKit.mask(VehicleCustomization.kitsOf(this.kitKey(), tag)));
      this.displaySince = this.level().getGameTime();
      if (tag.hasUUID("IvfLastAttacker")) {
         this.lastAttacker = tag.getUUID("IvfLastAttacker");
         this.lastAttackTick = tag.getLong("IvfLastAttackTick");
      }

      this.setPaint(VehiclePaints.paint(this.paintFamily(), tag.getString("Paint")).map(VehiclePaints.Paint::slot).orElse(HumveeLivery.GREEN));
      ArrayList<Float> hatchTimes = new ArrayList<>();
      ListTag stored = tag.getList("HatchTimes", 5);

      for (int i = 0; i < this.spec.hatches().size(); i++) {
         float t = i < stored.size() ? stored.getFloat(i) : 0.0F;
         hatchTimes.add(Float.isFinite(t) ? Math.max(0.0F, Math.min(120.0F, t)) : 0.0F);
      }

      this.crew.restore(tag.getInt("Hatches") & this.crew.fullMask(), hatchTimes);
      this.savedTag = tag.getCompound("Physics");
      if (this.savedTag.contains("/hull")) {
         this.savedRotation = quat(this.savedTag.getCompound("/hull"));
      }

      this.running = tag.getBoolean("Running");
      if (tag.contains("Weapons", 10)) {
         this.weapons.load(tag.getCompound("Weapons"));
      } else if (tag.contains("Ammunition", 3)) {
         this.weapons.loadLegacy(tag.getInt("Ammunition"));
      }

      this.aimYaw = Double.isFinite(tag.getDouble("AimYaw")) ? Mth.wrapDegrees(tag.getDouble("AimYaw")) : 0.0;
      this.aimElevation = Double.isFinite(tag.getDouble("AimElevation"))
         ? Math.max(this.spec.turret().depression(), Math.min(this.spec.turret().elevation(), tag.getDouble("AimElevation")))
         : 0.0;
      this.damageMask = tag.getInt("DamageMask") & 63;
      this.cookOffTicks = Math.max(0, Math.min(80, tag.getInt("IvfCookOff")));
      this.fireTicks = Math.max(0, Math.min(100, tag.getInt("IvfFire")));
      CompoundTag wear = tag.getCompound("ModuleDamage");

      for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
         double v = wear.getDouble(m.name());
         this.moduleDamage[m.ordinal()] = Double.isFinite(v) ? Math.max(0.0, v) : 0.0;
      }

      this.hullHealth = tag.contains("Hull", 5) ? this.hull(tag.getFloat("Hull")) : this.maxHull();
      this.seats.clear();

      for (Tag value : tag.getList("Seats", 10)) {
         CompoundTag t = (CompoundTag)value;
         if (t.hasUUID("uuid")
            && t.getInt("seat") >= 0
            && t.getInt("seat") < this.spec.seats().size()
            && !this.seats.containsValue(t.getInt("seat"))) {
            this.seats.put(t.getUUID("uuid"), t.getInt("seat"));
         }
      }

      this.throttle = this.steer = 0.0F;
      this.brake = true;
      this.trigger = false;
      double litres = tag.contains("Fuel", 6) ? tag.getDouble("Fuel") : this.spec.drive().fuel().capacity();
      this.fuelTank().set(Double.isFinite(litres) ? litres : 0.0);
      this.entityData.set(FUEL, (float)this.fuelTank().litres());
      this.hitMarks.load(tag);
      this.markings.load(tag);
      this.cages.load(tag);
   }

   private float hull(float saved) {
      return Float.isFinite(saved) ? Math.max(1.0F, Math.min(this.maxHull(), saved)) : this.maxHull();
   }

   private static void put(CompoundTag tag, String key, Vec3 v) {
      tag.putDouble(key + "x", v.x());
      tag.putDouble(key + "y", v.y());
      tag.putDouble(key + "z", v.z());
   }

   private static Vec3 vec(CompoundTag tag, String key) {
      return new Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
   }

   private static Quat quat(CompoundTag t) {
      return new Quat(t.getDouble("qx"), t.getDouble("qy"), t.getDouble("qz"), t.getDouble("qw"));
   }

   public void remove(RemovalReason reason) {
      VehicleWorld owner = VehicleWorld.find(this.level());
      if (owner != null) {
         if (!this.level().isClientSide && !owner.physics().faulted() && owner.hasAuxiliary(this)) {
            VehicleAudioNetwork.trackedEngine(this, false);
         }

         owner.detachAuxiliary(this);
      }

      super.remove(reason);
   }

   public void onRemovedFromWorld() {
      super.onRemovedFromWorld();
      this.detachPhysics();
   }

   public void onClientRemoval() {
      super.onClientRemoval();
      this.detachPhysics();
   }

   private void detachPhysics() {
      VehicleWorld owner = VehicleWorld.find(this.level());
      if (owner != null) {
         owner.detachAuxiliary(this);
      }
   }

   public record PredictInput(float throttle, float steer, boolean brake) {
   }
}
