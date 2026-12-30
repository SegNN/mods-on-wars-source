package ivf.forge.vehicle;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.IvfServerConfig;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.BulletRules;
import ivf.humvee.EngineIntake;
import ivf.humvee.EngineWarmup;
import ivf.humvee.EngineWater;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveePowertrain;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.ModuleRules;
import ivf.humvee.RiderCrash;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.humvee.VehiclePoseBuffer;
import ivf.humvee.VehicleRighting;
import ivf.humvee.VehicleTrunks;
import ivf.humvee.bike.BikeDynamics;
import ivf.humvee.light.LightMode;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.FuelSpec;
import ivf.physics.vehicle.FuelTank;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

public final class HumveeEntity
   extends Entity
   implements ForgeAssemblyBinding.CullingTarget,
   IEntityAdditionalSpawnData,
   Paintable,
   Kitted,
   VehicleMarkings.Carrier,
   VehicleCages.Carrier {
   private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LIVERY = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> KITS = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> HULL_HEALTH = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Byte> LIGHTS = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> REB = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Vector3f> REB_AT = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> ALARM_END = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> FX = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Byte> ENGINE_WATER = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Byte> FLOOD = SynchedEntityData.defineId(HumveeEntity.class, EntityDataSerializers.BYTE);
   public static final int FX_SMOKE = 3;
   public static final int FX_FIRE = 4;
   public static final int FX_COOK_OFF = 8;
   public static final int FX_HYDROLOCK = 16;
   private boolean hydrolocked;
   private int cookOffTicks;
   private DamageSource cookOffSource;
   private boolean cookedOff;
   private final Map<UUID, Integer> seats = new LinkedHashMap<>();
   private RebMount reb;
   private VehicleTrunk trunk;
   private Quat savedRotation;
   private final Set<String> savedOpen = new HashSet<>();
   private final Map<String, Double> savedHolds = new HashMap<>();
   public final VehiclePoseBuffer poseBuffer = new VehiclePoseBuffer();
   private AABB cullingBox;
   public VehicleNetwork.State telemetry;
   private long lastSequence = -1L;
   private long lastInputTick;
   private long driveSequence = -1L;
   private VehicleNetwork.Drive predictedCrash;
   private HumveeWeaponSystem weapons;
   private HumveeVariant weaponsVariant;
   private HumveeWeaponSystem.Snapshot clientWeapons;
   private final HumveeDamage damage = new HumveeDamage();
   private CompoundTag savedDebris = new CompoundTag();
   private int burningTicks;
   private boolean audibleEngine;
   private boolean displayMode;
   private long displaySince;
   private boolean exhibit;
   public static final long ATTACK_MEMORY_TICKS = 6000L;
   private UUID lastAttacker;
   private long lastAttackTick;
   private FuelTank fuel;
   private Vec3[] hubs;
   private double[] wheelDepths;
   private boolean wasWet;
   private boolean floodShown;
   private VehiclePush push;
   private VehicleRam ram;
   private WinterGround.Footprint winter;
   private final EngineWarmup warmup = new EngineWarmup();
   private double coldStart = -1.0;
   private double pendingFlood = -1.0;
   private int doomTicks;
   private DamageSource doomSource;
   private int lastBulletId = -1;
   private long lastBulletTick = -1000000L;
   private int lastGlassBullet = -1;
   private long lastGlassTick = -1000000L;
   private long botSequence;
   public static final double BOT_AIM_TOLERANCE = 3.0;
   private static final HumveeVariant[] VARIANTS = HumveeVariant.values();
   public static final float MAX_HULL = 400.0F;
   private final HitMarks hitMarks = new HitMarks();
   private final VehicleGlass glass = new VehicleGlass();
   private final VehicleMarkings markings = new VehicleMarkings();
   private final VehicleCages cages = new VehicleCages();
   private Object markRig;
   private String[] markPanels;
   private boolean botDoors;
   public static volatile Entity renderingRider;
   public static volatile Entity renderingStanding;
   public static final int BOT_HOLD = 12;
   private long lastDoorTick = -100L;
   private long steppedTick = Long.MIN_VALUE;
   public static final double KNOCKDOWN_SPEED = 3.0;

   private void noteAttacker(DamageSource source) {
      if (source != null && !this.level().isClientSide && source.getEntity() instanceof Player player && player.getVehicle() != this && !player.isSpectator()) {
         this.lastAttacker = player.getUUID();
         this.lastAttackTick = this.level().getGameTime();
      }
   }

   public UUID lastAttacker() {
      return this.lastAttacker != null && this.level().getGameTime() - this.lastAttackTick <= 6000L ? this.lastAttacker : null;
   }

   public FuelTank fuelTank() {
      FuelSpec spec = this.variant().fuel();
      if (this.fuel == null || this.fuel.spec() != spec) {
         this.fuel = new FuelTank(spec, this.fuel != null ? this.fuel.litres() : spec.capacity() * IvfServerConfig.get(IvfServerConfig.FUEL_START_FRACTION));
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

   public Vec3[] wheelHubs() {
      if (this.hubs == null) {
         this.hubs = this.rig().car().wheels().stream().map(w -> w.definition().hub()).toArray(Vec3[]::new);
      }

      return this.hubs;
   }

   private void waterTick() {
      HumveeRig rig = this.rig();
      BodyState hull = VehicleWorld.get(this.level()).root(this);
      boolean moving = hull.linearVelocity().lengthSquared() > 0.04;
      if (!moving && !this.wasWet ? this.tickCount % 20 == 0 : this.tickCount % 2 == 0) {
         Vec3[] hubs = this.wheelHubs();
         if (this.wheelDepths == null || this.wheelDepths.length != hubs.length) {
            this.wheelDepths = new double[hubs.length];
         }

         VehicleWater.Wade wade = VehicleWater.sample(this.level(), hull, hubs, this.variant().profile().wheelRadius(), this.wheelDepths);
         rig.setWade(wade.front(), wade.rear(), wade.max());
         this.wasWet = wade.wet();
         if (rig.flooded() != this.floodShown) {
            this.floodShown = rig.flooded();
            if (this.floodShown) {
               this.audio(VehicleAcoustics.Kind.STOP);
               if (this.getControllingPassenger() instanceof Player driver) {
                  driver.displayClientMessage(Component.translatable("message.ivf.engine_flooded"), true);
               }
            }
         }
      }
   }

   private void burnFuel() {
      HumveePowertrain.Burn burn = this.rig().engine().takeBurn();
      boolean left = this.fuelTank().burn(this.variant().fuel().litres(burn.joules(), burn.radians()));
      if (!left && this.rig().engine().running()) {
         this.rig().engine().stop();
         this.audio(VehicleAcoustics.Kind.STOP);
         if (this.getControllingPassenger() instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("message.ivf.fuel_empty"), true);
         }
      }

      this.syncFuel(false);
   }

   private void startEngine(Entity driver) {
      if (!this.rig().engine().running()) {
         if (this.hydrolocked) {
            if (driver instanceof Player p) {
               p.displayClientMessage(Component.translatable("message.ivf.hydrolock_no_start"), true);
            }
         } else if (this.fuelTank().dry()) {
            if (driver instanceof Player p) {
               p.displayClientMessage(Component.translatable("message.ivf.fuel_no_start"), true);
            }
         } else if (this.rig().flooded()) {
            if (driver instanceof Player p) {
               p.displayClientMessage(Component.translatable("message.ivf.engine_flooded_start"), true);
            }
         } else {
            this.engineHeard(false);
            this.rig().engine().start();
            this.engineHeard(true);
            this.audio(VehicleAcoustics.Kind.START);
         }
      }
   }

   static double cold(double seconds) {
      return Boolean.getBoolean("forge.gameTestServer") ? 0.0 : seconds;
   }

   void engineHeard(boolean running) {
      if (this.coldStart < 0.0) {
         this.coldStart = cold(EngineWarmup.seconds(this.variant()));
      }

      this.warmup.heard(running, this.tickCount, this.coldStart);
   }

   public double engineWarmth() {
      return this.warmup.progress(this.tickCount);
   }

   private HumveeRig.Input warmed(HumveeRig.Input input) {
      return !(input.throttle() <= 0.0) && this.warmup.warming(this.tickCount)
         ? new HumveeRig.Input(input.throttle() * this.warmup.pedal(this.tickCount), input.brake(), input.steering(), input.parking(), input.stunt())
         : input;
   }

   public boolean hydrolocked() {
      return this.level().isClientSide ? (this.fx() & 16) != 0 : this.hydrolocked;
   }

   public double intakeDepth() {
      Vec3 p = VehicleWorld.get(this.level()).root(this).worldPoint(EngineIntake.point(this.variant()));
      BlockPos pos = BlockPos.containing(p.x(), p.y(), p.z());
      FluidState at = this.level().getFluidState(pos);
      if (!at.is(FluidTags.WATER)) {
         FluidState below = this.level().getFluidState(pos.below());
         return below.is(FluidTags.WATER) ? pos.getY() - 1 + below.getHeight(this.level(), pos.below()) - p.y() : -1.0;
      } else {
         double surface = pos.getY() + at.getHeight(this.level(), pos);
         BlockPos up = pos.above();

         for (int i = 0; i < 16; up = up.above()) {
            FluidState f = this.level().getFluidState(up);
            if (!f.is(FluidTags.WATER)) {
               break;
            }

            surface = up.getY() + f.getHeight(this.level(), up);
            i++;
         }

         return surface - p.y();
      }
   }

   public double engineWater() {
      return ((Byte)this.entityData.get(ENGINE_WATER) & 255) / 255.0;
   }

   public double flooded() {
      return ((Byte)this.entityData.get(FLOOD) & 255) / 255.0;
   }

   private void checkIntake() {
      HumveeRig rig = this.rig();
      if (this.pendingFlood >= 0.0) {
         rig.water().flood(this.pendingFlood);
         this.pendingFlood = -1.0;
      }

      if (this.hydrolocked && !this.damage.broken(HumveeDamage.Part.ENGINE)) {
         this.hydrolocked = false;
         rig.clearEngineWater();
      }

      rig.water().leak(1.0F + 4.0F * Math.max(0.0F, 1.0F - this.hullHealth() / 400.0F));
      if (rig.takeEngineLock() && !this.displayMode) {
         this.hydrolock();
      }

      int water = (int)Math.round(Math.max(0.0, Math.min(1.0, rig.engineWater().misfire())) * 255.0);
      int flood = (int)Math.round(rig.water().flooded() * 255.0);
      if (water != ((Byte)this.entityData.get(ENGINE_WATER) & 255)) {
         this.entityData.set(ENGINE_WATER, (byte)water);
      }

      if (flood != ((Byte)this.entityData.get(FLOOD) & 255)) {
         this.entityData.set(FLOOD, (byte)flood);
      }
   }

   public void hydrolock() {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !this.hydrolocked) {
         this.hydrolocked = true;
         EngineWater water = this.rig().engineWater();
         if (!water.locked()) {
            water.set(water.boxCapacity(), water.lockLitres(), true);
         }

         if (!this.damage.broken(HumveeDamage.Part.ENGINE)) {
            this.damage.absorb(HumveeDamage.Part.ENGINE, HumveeDamage.Part.ENGINE.failureJoules);
         }

         VehicleWorld.get(this.level()).syncDamage(this);
         if (this.rig().engine().running()) {
            this.rig().engine().stop();
            this.audio(VehicleAcoustics.Kind.STOP);
         }

         if (this.getControllingPassenger() instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("message.ivf.hydrolock"), true);
         }

         this.updateFx();
      }
   }

   public HumveeDamage damageState() {
      return this.damage;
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
      String gun = this.variant().defaultWeapon();
      if (gun.equals("2a45m")) {
         return ModuleRules.cookOffFireball(true, false, true, false);
      } else {
         return !gun.equals("grad") && !gun.equals("turntable")
            ? ModuleRules.cookOffFireball(false, false, gun.equals("2a72") || gun.equals("s60"), false)
            : ModuleRules.cookOffFireball(true, false, false, false);
      }
   }

   public Vec3 stowagePoint() {
      Vec3 stowage = HumveeInspectionLayout.anchor(this.variant(), HumveeDamage.Part.AMMO);
      return VehicleWorld.get(this.level()).root(this).worldPoint(stowage != null ? stowage : this.variant().enginePoint());
   }

   public void startCookOff(DamageSource source) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && this.cookOffTicks <= 0) {
         this.noteAttacker(source);
         this.cookOffTicks = 80;
         this.cookOffSource = source;
         if (!this.damage.broken(HumveeDamage.Part.AMMO)) {
            this.damage.absorb(HumveeDamage.Part.AMMO, HumveeDamage.Part.AMMO.failureJoules);
            VehicleWorld.get(this.level()).syncDamage(this);
         }

         this.weaponSystem().resetInput();
         this.updateFx();
      }
   }

   public void ignite(int ticks) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && ticks > 0) {
         this.burningTicks = Math.max(this.burningTicks, Math.min(100, ticks));
         this.updateFx();
      }
   }

   private void updateFx() {
      if (!this.level().isClientSide) {
         int fx = this.hydrolocked
            ? 16
            : ModuleRules.engineSmoke(this.damage.integrity(HumveeDamage.Part.ENGINE), this.damage.broken(HumveeDamage.Part.ENGINE));
         if (this.burningTicks > 0 || this.doomTicks > 0) {
            fx |= 4;
         }

         if (this.cookOffTicks > 0) {
            fx |= 12;
         }

         this.entityData.set(FX, (byte)fx);
      }
   }

   public boolean doomed() {
      return this.doomTicks > 0;
   }

   void doom(DamageSource source) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && this.doomTicks <= 0) {
         this.noteAttacker(source);
         this.doomTicks = 45;
         this.doomSource = source;
         this.entityData.set(HULL_HEALTH, 1.0F);
         this.weaponSystem().resetInput();
         this.updateFx();
      }
   }

   private void tickCookOff() {
      int elapsed = 80 - this.cookOffTicks;
      int every = 16;
      if (elapsed > 0 && elapsed % every == 0 && elapsed / every <= 4) {
         MountedWeapons.cookOffBurst(this, this.stowagePoint(), this.cookOffFireball());
         float hurt = ModuleRules.cookOffBurstDamage(false);

         for (LivingEntity rider : CrewHits.crew(this)) {
            CrewProtection.hurtResolved(rider, this.cookOffSource != null ? this.cookOffSource : this.level().damageSources().explosion(this, null), hurt);
         }
      }

      if (--this.cookOffTicks == 0) {
         this.cookedOff = true;
         this.applyWeaponDamage(this.hullHealth() + 1.0F, this.cookOffSource != null ? this.cookOffSource : this.level().damageSources().explosion(this, null));
      }
   }

   public CompoundTag savedDebris() {
      return this.savedDebris;
   }

   public int wheelsLost() {
      int n = 0;

      for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
         if (part.wheel() && (this.damage.broken(part) || (this.damage.puncturedMask() & part.bit()) != 0)) {
            n++;
         }
      }

      return n;
   }

   public boolean driveLost() {
      return this.damage.broken(HumveeDamage.Part.ENGINE) || this.damage.broken(HumveeDamage.Part.TRANSMISSION);
   }

   public boolean mainWeaponOperational() {
      return !this.damage.broken(HumveeDamage.Part.GUN) && !this.damage.broken(HumveeDamage.Part.TURRET) && !this.damage.broken(HumveeDamage.Part.AMMO);
   }

   public void receiveDamage(int broken, int punctured) {
      this.damage.masks(broken, punctured);
   }

   public boolean damagePart(HumveeDamage.Part part, double joules, DamageSource source) {
      return this.damagePart(part, joules, source, null);
   }

   public boolean damagePart(HumveeDamage.Part part, double joules, DamageSource source, BallisticDamage.Separation impact) {
      return this.damagePart(part, joules, source, impact, null);
   }

   public boolean damagePart(HumveeDamage.Part part, double joules, DamageSource source, BallisticDamage.Separation impact, ArmorBallistics.Kind cause) {
      if (!this.level().isClientSide
         && !this.isRemoved()
         && !this.displayMode
         && !VehicleSafeZones.safe(this)
         && part != null
         && Double.isFinite(joules)
         && !(joules <= 0.0)) {
         this.noteAttacker(source);
         int before = this.damage.brokenMask();
         boolean failed = this.damage.absorb(part, joules);
         if (failed && part == HumveeDamage.Part.TURRET) {
            this.damage.absorb(HumveeDamage.Part.GUN, HumveeDamage.Part.GUN.failureJoules);
         }

         if (failed && part == HumveeDamage.Part.FUEL) {
            this.fuelTankFailed(cause);
         }

         if (failed && part == HumveeDamage.Part.ENGINE) {
            ModuleHits.engineFailed(this);
         }

         if (failed && part == HumveeDamage.Part.AMMO) {
            this.startCookOff(source);
         }

         if (!this.mainWeaponOperational()) {
            this.weaponSystem().resetInput();
         }

         VehicleWorld.get(this.level()).syncDamage(this);
         BallisticDamage.detached(this, this.damage.brokenMask() & ~before, joules, impact);
         return failed;
      } else {
         return false;
      }
   }

   private void fuelTankFailed(ArmorBallistics.Kind cause) {
      boolean fire = cause == null
         || cause == ArmorBallistics.Kind.HEAT
         || cause == ArmorBallistics.Kind.EXPLOSIVE && ModuleHits.roll(this) < ModuleRules.fuelFireChance(cause, ModuleRules.petrol(this.variant()));
      if (fire) {
         this.burningTicks = Math.max(this.burningTicks, 100);
      } else {
         this.fuelTank().set(0.0);
         this.syncFuel(false);
      }
   }

   public boolean countGlassBullet(int bulletId) {
      long now = this.level().getGameTime();
      if (bulletId == this.lastGlassBullet && now - this.lastGlassTick <= 1L) {
         return false;
      } else {
         this.lastGlassBullet = bulletId;
         this.lastGlassTick = now;
         return true;
      }
   }

   public boolean countBullet(int bulletId) {
      long now = this.level().getGameTime();
      if (bulletId == this.lastBulletId && now - this.lastBulletTick <= 1L) {
         return false;
      } else {
         this.lastBulletId = bulletId;
         this.lastBulletTick = now;
         return true;
      }
   }

   public BulletRules.Effect bulletHit(HumveeDamage.Part part, double amount, DamageSource source, BallisticDamage.Separation impact) {
      return this.bulletPoints(part, part == null ? 0 : BulletRules.count(part, amount, this.variant().armored()), source, impact);
   }

   public BulletRules.Effect bulletPoints(HumveeDamage.Part part, int points, DamageSource source, BallisticDamage.Separation impact) {
      if (!this.level().isClientSide && !this.isRemoved() && part != null) {
         if (points > 0 && !this.displayMode) {
            this.noteAttacker(source);
         }

         if (part == HumveeDamage.Part.TURRET && points > 0 && ModuleRules.enclosedTurret(this.variant())) {
            points = Math.max(1, points / 20);
         }

         int before = this.damage.brokenMask();
         BulletRules.Effect effect = this.damage.bullet(part, points);
         if (effect == BulletRules.Effect.NONE) {
            return effect;
         } else {
            if (effect == BulletRules.Effect.BROKEN) {
               if (part == HumveeDamage.Part.TURRET) {
                  this.damage.absorb(HumveeDamage.Part.GUN, HumveeDamage.Part.GUN.failureJoules);
               }

               if (part == HumveeDamage.Part.FUEL) {
                  this.fuelTankFailed(ArmorBallistics.Kind.KINETIC);
               }

               if (part == HumveeDamage.Part.ENGINE) {
                  ModuleHits.engineFailed(this);
               }

               if (part == HumveeDamage.Part.AMMO) {
                  this.startCookOff(source);
               }

               if (!this.mainWeaponOperational()) {
                  this.weaponSystem().resetInput();
               }
            }

            VehicleWorld.get(this.level()).syncDamage(this);
            if (effect == BulletRules.Effect.BROKEN) {
               BallisticDamage.detached(this, this.damage.brokenMask() & ~before, impact == null ? 600.0 : impact.joules(), impact);
            }

            return effect;
         }
      } else {
         return BulletRules.Effect.NONE;
      }
   }

   public HumveeWeaponSystem weaponSystem() {
      if (this.weapons == null || this.weaponsVariant != this.variant()) {
         this.weaponsVariant = this.variant();
         this.weapons = HumveeWeaponSystem.forVariant(this.variant());
      }

      return this.weapons;
   }

   public HumveeWeaponSystem.Snapshot weaponSnapshot() {
      return this.level().isClientSide && this.clientWeapons != null ? this.clientWeapons : this.weaponSystem().snapshot();
   }

   public void receiveWeapons(HumveeWeaponSystem.Snapshot snapshot) {
      this.clientWeapons = snapshot;
   }

   private void resetWeaponInput() {
      this.weaponSystem().resetInput();
   }

   public LivingEntity combatOperator() {
      LivingEntity gunner = this.getPassengers()
         .stream()
         .filter(this::isGunner)
         .filter(LivingEntity.class::isInstance)
         .map(LivingEntity.class::cast)
         .findFirst()
         .orElse(null);
      return gunner != null
         ? gunner
         : (this.variant().armored() && this.weaponSystem().snapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE ? this.getControllingPassenger() : null);
   }

   public boolean botFire(LivingEntity bot, double x, double y, double z, boolean trigger) {
      return this.botFire(bot, x, y, z, 0, trigger);
   }

   public boolean botFire(LivingEntity bot, double x, double y, double z, int kind, boolean trigger) {
      if (!this.level().isClientSide
         && !this.isRemoved()
         && bot != null
         && !(bot instanceof Player)
         && bot.getVehicle() == this
         && this.isGunner(bot)
         && this.mainWeaponOperational()) {
         HumveeWeaponSystem system = this.weaponSystem();
         HumveeWeaponSystem.Weapon weapon = system.snapshot().selected();
         if (weapon == HumveeWeaponSystem.Weapon.NONE || weapon == HumveeWeaponSystem.Weapon.SMOKE) {
            weapon = system.installed();
         }

         List<HumveeWeaponSystem.Weapon> available = system.available();
         if (kind == 1 && available.contains(HumveeWeaponSystem.Weapon.PKT)) {
            weapon = HumveeWeaponSystem.Weapon.PKT;
         } else if (kind == 2 && system.installed() == HumveeWeaponSystem.Weapon.S60_HE && available.contains(HumveeWeaponSystem.Weapon.S60_AP)) {
            weapon = HumveeWeaponSystem.Weapon.S60_AP;
         } else if (kind == 2 && weapon == HumveeWeaponSystem.Weapon.PKT) {
            weapon = system.installed();
         }

         HumveeWeaponSystem.Spec spec = system.spec(weapon);
         if (system.snapshot().reserve() < spec.capacity()) {
            system.replenish(weapon, spec.capacity());
         }

         Vec3 point = new Vec3(x, y, z);
         boolean aimed = !trigger || this.botBoreError(spec, point) <= 3.0;
         if (!system.input(++this.botSequence, this.level().getGameTime(), weapon, trigger && aimed, false)) {
            return false;
         } else {
            system.target(point);
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean weaponReloading() {
      if (!this.variant().armed()) {
         return false;
      } else {
         HumveeWeaponSystem.Snapshot pose = this.weaponSystem().snapshot();
         return pose.reloadTicks() > 0 || pose.ammo() <= 0;
      }
   }

   private double botBoreError(HumveeWeaponSystem.Spec spec, Vec3 point) {
      HumveeWeaponSystem.Snapshot pose = this.weaponSystem().snapshot();
      BodyState root = VehicleWorld.get(this.level()).root(this);
      Vec3 origin = root.worldPoint(HumveeWeaponSystem.muzzle(this.variant().weaponMount(), spec, pose.yaw(), pose.elevation()));
      Vec3 bore = root.rotation().rotate(HumveeWeaponSystem.direction(pose.yaw(), pose.elevation()));
      Vec3 line = point.subtract(origin);
      double length = line.length();
      if (!(length > 1.0E-6)) {
         return 0.0;
      } else {
         double cos = Math.max(-1.0, Math.min(1.0, bore.dot(line) / (bore.length() * length)));
         return Math.toDegrees(Math.acos(cos));
      }
   }

   public void weaponControl(Player player, WeaponNetwork.Controls controls) {
      if (controls.selected() == HumveeWeaponSystem.Weapon.SMOKE || this.mainWeaponOperational()) {
         if (player.getVehicle() == this
            && (
               this.isGunner(player)
                  || this.seat(player) == 0
                     && this.variant().armored()
                     && controls.selected() == HumveeWeaponSystem.Weapon.SMOKE
                     && this.getPassengers().stream().noneMatch(this::isGunner)
            )) {
            HumveeWeaponSystem system = this.weaponSystem();
            Vec3 target = controls.target();
            if (target == null || !this.isGunner(player)) {
               if (system.controlContinuous(
                  controls.sequence(),
                  this.level().getGameTime(),
                  controls.selected(),
                  controls.yaw(),
                  controls.elevation(),
                  controls.trigger(),
                  controls.reload()
               )) {
                  system.target(null);
               }
            } else if (!(target.subtract(new Vec3(this.getX(), this.getY(), this.getZ())).lengthSquared() > 1.6E7)) {
               if (system.input(controls.sequence(), this.level().getGameTime(), controls.selected(), controls.trigger(), controls.reload())) {
                  system.target(target);
                  if (!Double.isNaN(controls.laidYaw())) {
                     system.lay(controls.laidYaw(), controls.laidElevation(), this.level().getGameTime());
                  }
               }
            }
         }
      }
   }

   public HumveeEntity(EntityType<? extends HumveeEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public static HumveeEntity spawn(Level level, double x, double y, double z, float yaw) {
      return spawn(level, x, y, z, yaw, HumveeVariant.M1167, HumveeLivery.GREEN);
   }

   public static HumveeEntity spawn(Level level, double x, double y, double z, float yaw, HumveeVariant variant, HumveeLivery livery) {
      return spawn(level, x, y, z, yaw, variant, livery, null);
   }

   public static HumveeEntity spawn(Level level, double x, double y, double z, float yaw, HumveeVariant variant, HumveeLivery livery, Quat rotation) {
      return spawn(level, x, y, z, yaw, variant, livery, rotation, false);
   }

   public static HumveeEntity spawn(
      Level level, double x, double y, double z, float yaw, HumveeVariant variant, HumveeLivery livery, Quat rotation, boolean exhibit
   ) {
      HumveeEntity e = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
      e.setPos(x, y, z);
      e.setYRot(yaw);
      if (rotation != null) {
         e.rememberRotation(rotation);
      }

      e.entityData.set(VARIANT, variant.ordinal());
      e.entityData.set(LIVERY, VehiclePaints.resolve(variant.family(), livery).ordinal());
      AABB clearance = e.getBoundingBox();
      if (variant.custom()) {
         double radians = -Math.toRadians(yaw);
         double c = Math.cos(radians);
         double s = Math.sin(radians);
         Vec3 lo = variant.bodyMin();
         Vec3 hi = variant.bodyMax();
         double minX = 1.0E9;
         double maxX = -1.0E9;
         double minZ = 1.0E9;
         double maxZ = -1.0E9;

         for (double px : new double[]{lo.x(), hi.x()}) {
            for (double pz : new double[]{lo.z(), hi.z()}) {
               double wx = c * px + s * pz;
               double wz = -s * px + c * pz;
               minX = Math.min(minX, wx);
               maxX = Math.max(maxX, wx);
               minZ = Math.min(minZ, wz);
               maxZ = Math.max(maxZ, wz);
            }
         }

         clearance = new AABB(x + minX, y + 0.3, z + minZ, x + maxX, y + Math.max(0.6, hi.y() + 0.1), z + maxZ);
      }

      if (exhibit ? VehicleWorld.exhibitClear(level, e, clearance) : level.noCollision(e, clearance)) {
         e.exhibit = exhibit;
         e.syncFuel(true);
         level.addFreshEntity(e);
         VehicleWorld.get(level).ensure(e);
         return e;
      } else {
         return null;
      }
   }

   public String physicsId() {
      return "humvee/" + this.getUUID();
   }

   public Quat initialRotation() {
      return this.savedRotation != null ? this.savedRotation : Quat.axisAngle(Vec3.Y, -Math.toRadians(this.getYRot()));
   }

   public void rememberRotation(Quat rotation) {
      this.savedRotation = rotation;
   }

   @Override
   public void ivfCullingBox(AABB box) {
      this.cullingBox = this.variant().armed() ? box.inflate(1.4) : box;
   }

   public AABB getBoundingBoxForCulling() {
      return this.cullingBox != null ? this.cullingBox : super.getBoundingBoxForCulling();
   }

   public Set<String> initialDoors() {
      return Set.copyOf(this.savedOpen);
   }

   public Map<String, Double> initialDoorHolds() {
      return Map.copyOf(this.savedHolds);
   }

   protected void defineSynchedData() {
      this.entityData.define(VARIANT, 0);
      this.entityData.define(LIVERY, 0);
      this.entityData.define(KITS, 0);
      this.entityData.define(HULL_HEALTH, 400.0F);
      this.entityData.define(LIGHTS, (byte)0);
      this.entityData.define(REB, -1);
      this.entityData.define(REB_AT, new Vector3f());
      this.entityData.define(FUEL, 0.0F);
      this.entityData.define(CARGO, 0);
      this.entityData.define(ALARM_END, 0);
      this.entityData.define(FX, (byte)0);
      this.entityData.define(ENGINE_WATER, (byte)0);
      this.entityData.define(FLOOD, (byte)0);
   }

   public int cargo() {
      return (Integer)this.entityData.get(CARGO);
   }

   public boolean seatBlocked(int seat) {
      return this.cargo() > 0 && this.variant().cargoBlocksSeat(seat);
   }

   public void setCargo(int crates) {
      if (!this.level().isClientSide) {
         this.entityData.set(CARGO, Math.max(0, crates));
         if (crates > 0) {
            for (Entity passenger : new ArrayList<>(this.getPassengers())) {
               if (this.seatBlocked(this.seat(passenger))) {
                  passenger.stopRiding();
               }
            }
         }
      }
   }

   public RebMount rebMount() {
      return this.reb;
   }

   void attachReb(RebMount mount) {
      this.reb = mount;
      Vec3 at = mount.local();
      this.entityData.set(REB_AT, new Vector3f((float)at.x(), (float)at.y(), (float)at.z()));
      this.entityData.set(REB, -1);
   }

   void syncReb(int entityId) {
      this.entityData.set(REB, entityId);
   }

   void clearReb() {
      this.reb = null;
      this.entityData.set(REB, -1);
   }

   public int rebEntityId() {
      return (Integer)this.entityData.get(REB);
   }

   public Vec3 rebLocal() {
      Vector3f at = (Vector3f)this.entityData.get(REB_AT);
      return new Vec3(at.x(), at.y(), at.z());
   }

   public LightMode lightMode() {
      return LightMode.of((Byte)this.entityData.get(LIGHTS));
   }

   public void setLightMode(LightMode mode) {
      if (!this.level().isClientSide) {
         this.entityData.set(LIGHTS, mode.id());
      }
   }

   public HumveeVariant variant() {
      return VARIANTS[this.entityData.get(VARIANT)];
   }

   @Override
   public HumveeLivery livery() {
      return HumveeLivery.values()[this.entityData.get(LIVERY)];
   }

   @Override
   public String paintFamily() {
      return this.variant().family();
   }

   @Override
   public int kitMask() {
      return (Integer)this.entityData.get(KITS);
   }

   @Override
   public List<VehicleKit> kits() {
      return VehicleKit.fromMask(this.kitMask());
   }

   @Override
   public String kitKey() {
      return this.variant().family();
   }

   @Override
   public void setPaint(HumveeLivery paint) {
      this.entityData.set(LIVERY, VehiclePaints.resolve(this.variant().family(), paint).ordinal());
   }

   @Override
   public void setKits(Collection<VehicleKit> kits) {
      this.entityData.set(KITS, Kitted.fittingMask(this.kitKey(), kits));
   }

   public CompoundTag storedState() {
      CompoundTag tag = new CompoundTag();
      tag.put("IvfStoredWeapons", WeaponPersistence.save(this.weaponSystem()));
      tag.putFloat("IvfStoredHealth", this.hullHealth());
      tag.put("IvfStoredDamage", DamagePersistence.save(this.damage));
      tag.putInt("IvfStoredBurning", this.burningTicks);
      tag.putDouble("IvfStoredFuel", this.fuelTank().litres());
      if (this.hydrolocked) {
         tag.putBoolean("IvfStoredHydrolock", true);
      }

      VehicleCustomization.write(tag, this.livery(), this.kits());
      if (this.reb != null) {
         tag.put("IvfReb", this.reb.save());
      }

      ListTag boot = this.trunk == null ? null : this.trunk.save();
      if (boot != null) {
         tag.put("IvfTrunk", boot);
      }

      this.hitMarks.save(tag);
      this.markings.save(tag);
      this.cages.save(tag);
      return tag;
   }

   public void setDisplayMode(boolean on) {
      if (!this.level().isClientSide && this.displayMode != on) {
         this.displayMode = on;
         this.displaySince = this.level().getGameTime();
         if (on) {
            this.ejectPassengers();
            if (this.rig().engine().running()) {
               this.rig().engine().stop();
            }
         }
      }
   }

   public boolean displayMode() {
      return this.displayMode;
   }

   public VehicleTrunk trunk() {
      if (this.trunk == null && !this.level().isClientSide && VehicleTrunks.has(this.variant())) {
         this.trunk = new VehicleTrunk(this);
      }

      return this.trunk;
   }

   public boolean exhibit() {
      return this.exhibit;
   }

   public boolean displayFrozen() {
      return this.displayMode && this.level().getGameTime() - this.displaySince >= 60L;
   }

   public void resupply() {
      this.weapons = HumveeWeaponSystem.forVariant(this.variant());
      this.weaponsVariant = this.variant();
      this.fuelTank().set(this.fuelTank().capacity());
      this.syncFuel(true);
   }

   public Vec3 sitAnchor(int index) {
      return this.seatAnchor(index).add(this.variant().seatShift(index));
   }

   public Vec3 seatAnchor(int index) {
      return this.variant().seatOnGun(index) ? this.variant().seatAt(index, this.weaponSnapshot().yaw()) : this.variant().seats().get(index);
   }

   public boolean isGunner(Entity passenger) {
      int first = this.variant().gunnerSeat();
      if (first < 0) {
         return false;
      } else {
         int seat = this.seat(passenger);
         return seat == first || seat >= 0 && seat == this.variant().secondGunnerSeat() && !this.seats.containsValue(first);
      }
   }

   public boolean cycleSeat(Player player) {
      if (!this.level().isClientSide && player.getVehicle() == this && !(Math.abs(this.rig().speed()) > IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED))) {
         int previous = this.seat(player);
         int count = this.variant().seats().size();

         for (int offset = 1; offset < count; offset++) {
            int next = (previous + offset) % count;
            if (!this.seats.containsValue(next)) {
               this.occupy(player, next);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public String seatRefusal(Player player, int target) {
      if (player.getVehicle() != this) {
         return "message.ivf.seat_not_inside";
      } else if (Math.abs(this.rig().speed()) > IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED)) {
         return "message.ivf.seat_moving";
      } else if (target < 0 || target < this.variant().seats().size() && !this.seats.containsValue(target)) {
         return target < 0 && this.seats.size() >= this.variant().seats().size() ? "message.ivf.seat_none_free" : null;
      } else {
         return target == this.seat(player) ? "message.ivf.seat_already" : "message.ivf.seat_taken";
      }
   }

   public boolean moveToSeat(Player player, int target) {
      if (!this.level().isClientSide && this.seatRefusal(player, target) == null && target >= 0) {
         this.occupy(player, target);
         return true;
      } else {
         return false;
      }
   }

   private void occupy(Player player, int next) {
      int previous = this.seat(player);
      SeatBelts.release(player);
      if (previous == 0) {
         this.rig().releaseDriver();
      }

      this.seats.put(player.getUUID(), next);
      if (next == 0) {
         this.startEngine(player);
      }

      this.openDoorOf(next);
      if (previous == 0 || next == 0) {
         this.lastSequence = -1L;
         this.driveSequence = -1L;
         this.lastInputTick = this.level().getGameTime();
      }

      this.resetWeaponInput();
      this.positionRider(player);
   }

   public float hullHealth() {
      return (Float)this.entityData.get(HULL_HEALTH);
   }

   public void mendHull(float points) {
      if (!this.level().isClientSide && !this.isRemoved() && Float.isFinite(points) && points > 0.0F) {
         this.entityData.set(HULL_HEALTH, Math.min(400.0F, this.hullHealth() + points));
      }
   }

   @Override
   public HitMarks hitMarks() {
      return this.hitMarks;
   }

   VehicleGlass glass() {
      return this.glass;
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
      HumveeRig rig = this.rig();
      if (body < 2) {
         return rig.car().chassis().id();
      } else {
         if (this.markRig != rig) {
            this.markRig = rig;
            this.markPanels = rig.doors().stream().map(d -> d.body().id()).toArray(String[]::new);
         }

         return body - 2 < this.markPanels.length ? this.markPanels[body - 2] : null;
      }
   }

   public CompoundTag takeAway() {
      CompoundTag tag = this.storedState();
      if (this.reb != null) {
         this.reb.dispose();
         this.reb = null;
      }

      this.ejectPassengers();
      this.discard();
      return tag;
   }

   public void restoreStoredEquipment(ItemStack stack) {
      this.restoreStored(stack.getTag());
   }

   public void restoreStored(CompoundTag tag) {
      if (tag != null) {
         if (tag.contains("IvfPaint", 8)) {
            this.setPaint(VehicleCustomization.paintOf(this.variant().family(), tag));
         }

         if (tag.contains("IvfKits", 9)) {
            this.setKits(VehicleCustomization.kitsOf(this.variant().family(), tag));
         }

         if (tag.contains("IvfStoredWeapons", 10)) {
            WeaponPersistence.load(this.weaponSystem(), tag.getCompound("IvfStoredWeapons"));
         }

         if (tag.contains("IvfStoredDamage", 10)) {
            DamagePersistence.load(this.damage, tag.getCompound("IvfStoredDamage"));
            VehicleWorld.get(this.level()).syncDamage(this);
         }

         this.burningTicks = Math.max(0, Math.min(100, tag.getInt("IvfStoredBurning")));
         this.hydrolocked = tag.getBoolean("IvfStoredHydrolock") && this.damage.broken(HumveeDamage.Part.ENGINE);
         this.updateFx();
         if (tag.contains("IvfStoredFuel", 6)) {
            double litres = tag.getDouble("IvfStoredFuel");
            if (Double.isFinite(litres)) {
               this.fuelTank().set(litres);
               this.syncFuel(true);
            }
         }

         if (this.reb == null && tag.contains("IvfReb", 10)) {
            RebMount mount = RebMount.load(tag.getCompound("IvfReb"));
            if (mount != null) {
               this.attachReb(mount);
            }
         }

         if (tag.contains("IvfStoredHealth", 5)) {
            float health = tag.getFloat("IvfStoredHealth");
            if (Float.isFinite(health)) {
               this.entityData.set(HULL_HEALTH, Math.max(1.0F, Math.min(400.0F, health)));
            }
         }

         if (VehicleTrunk.saved(tag) && this.trunk() != null) {
            this.trunk.load(tag.getList("IvfTrunk", 10));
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

   public boolean applyWeaponDamage(float amount, DamageSource source) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !VehicleSafeZones.safe(this) && Float.isFinite(amount) && !(amount <= 0.0F)) {
         this.noteAttacker(source);
         if (this.doomTicks > 0) {
            return true;
         } else {
            float remaining = Math.max(0.0F, this.hullHealth() - amount);
            this.entityData.set(HULL_HEALTH, remaining);
            if (remaining == 0.0F) {
               MountedWeapons.destroyed(this);
               List<Entity> occupants = List.copyOf(this.getPassengers());
               this.ejectPassengers();
               WeaponDamage.wreckCrew(this, source, occupants, ModuleRules.destroyedCrewDamage(this.cookedOff, false));
               if (this.reb != null) {
                  RebMount mount = this.reb;
                  this.reb = null;
                  mount.destroyed(this);
               }

               this.level()
                  .explode(this, this.getX(), this.getY() + 1.0, this.getZ(), this.variant().light() ? 1.2F : 2.5F, ExplosionInteraction.NONE);
               if (this.trunk != null) {
                  this.trunk.spill();
               }

               VehicleWrecks.leave(this);
               this.discard();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public void writeSpawnData(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.variant().ordinal());
      buffer.writeVarInt(this.livery().ordinal());
      VehicleNetwork.encodeState(VehicleWorld.get(this.level()).initialState(this), buffer);
   }

   public void readSpawnData(FriendlyByteBuf buffer) {
      int variant = buffer.readVarInt();
      int livery = buffer.readVarInt();
      if (variant >= 0 && variant < HumveeVariant.values().length && livery >= 0 && livery < HumveeLivery.values().length) {
         this.entityData.set(VARIANT, variant);
         this.entityData.set(LIVERY, livery);
         VehicleWorld.get(this.level()).receive(this, VehicleNetwork.decodeState(buffer));
      } else {
         throw new IllegalArgumentException("Humvee appearance");
      }
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return true;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return this.isVehicle() || distance < 36864.0;
   }

   public boolean isControlledByLocalInstance() {
      return false;
   }

   protected boolean updateInWaterStateAndDoFluidPushing() {
      return false;
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
   }

   public void tick() {
      super.tick();
      if (!this.isRemoved()) {
         VehicleWorld.get(this.level()).ensure(this);
         if (!this.level().isClientSide) {
            this.dropGhostSeats();
            HitMarks.flush(this);
            this.glass.flush(this);
            if (this.displayMode && this.rig().engine().running()) {
               this.rig().engine().stop();
            }

            this.engineHeard(this.rig().engine().running());
            KitEffects.applyMass(this);
            if (this.rig().bike() != null) {
               this.rig().bike().display(this.displayMode);
            }

            this.burnFuel();
            this.waterTick();
            if (!this.displayMode && !this.exhibit && WinterGround.due(this)) {
               if (this.winter == null) {
                  this.winter = WinterGround.footprint(this);
               }

               WinterGround.tick(this, this.winter, VehicleWorld.get(this.level()).root(this), null, this.variant().curbMass());
            }

            this.checkIntake();
            if (this.push != null && !this.displayMode && !this.exhibit) {
               this.push.tick(this);
            }

            if (!this.displayMode && !this.exhibit) {
               this.ram = VehicleRam.tick(this, this.ram, VehicleWorld.get(this.level()).root(this), this.variant().curbMass());
            }

            if (this.burningTicks > 0) {
               this.burningTicks--;
               this.applyWeaponDamage(4.0F, this.level().damageSources().onFire());
               if (this.isRemoved()) {
                  return;
               }
            }

            if (this.cookOffTicks > 0) {
               this.tickCookOff();
               if (this.isRemoved()) {
                  return;
               }
            }

            if (this.doomTicks > 0 && --this.doomTicks == 0) {
               if (this.variant().armed()) {
                  this.cookedOff = true;
               }

               this.applyWeaponDamage(this.hullHealth() + 1.0F, this.doomSource != null ? this.doomSource : this.level().damageSources().explosion(this, null));
               if (this.isRemoved()) {
                  return;
               }
            }

            this.updateFx();
            MountedWeapons.serverTick(this, this.weaponSystem(), this.combatOperator());
            boolean running = this.rig().engine().running();
            if (running != this.audibleEngine || running && this.tickCount % 5 == 0) {
               VehicleAudioNetwork.engine(this);
               this.audibleEngine = running;
            }

            if (!this.isRemoved() && (this.variant().armed() || this.variant().armored())) {
               WeaponNetwork.publish(this);
            }

            if (!this.isRemoved()) {
               VehicleLights.serverTick(this);
            }

            if (!this.isRemoved() && this.reb != null) {
               this.reb.tick(this);
            }

            if (!this.isRemoved() && this.alarmOn() && this.level().getGameTime() % 10L == 0L) {
               this.level()
                  .playSound(
                     null,
                     this.getX(),
                     this.getY() + 1.0,
                     this.getZ(),
                     (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(),
                     SoundSource.NEUTRAL,
                     2.5F,
                     1.6F
                  );
            }
         }
      }
   }

   public void alarm(int ticks) {
      if (!this.level().isClientSide && !this.isRemoved() && ticks > 0) {
         this.entityData.set(ALARM_END, (int)Math.min(2147483647L, this.level().getGameTime() + ticks));
      }
   }

   public boolean alarmOn() {
      int end = (Integer)this.entityData.get(ALARM_END);
      return end > 0 && this.level().getGameTime() < end;
   }

   public boolean hazardLit() {
      return this.alarmOn() && this.level().getGameTime() / 5L % 2L == 0L;
   }

   public void setFuelFraction(double fraction) {
      if (!this.level().isClientSide && Double.isFinite(fraction)) {
         FuelTank tank = this.fuelTank();
         tank.set(tank.capacity() * Math.max(0.0, Math.min(1.0, fraction)));
         this.syncFuel(true);
      }
   }

   public HumveeRig rig() {
      return VehicleWorld.get(this.level()).ensure(this).rig();
   }

   public void pushedBy(ServerPlayer player, float dx, float dz) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !this.exhibit && VehiclePush.pushable(this)) {
         if (this.push == null) {
            this.push = new VehiclePush();
         }

         this.push.lean(this, player, dx, dz);
      }
   }

   public void shovedBy(ServerPlayer player, float dx, float dz) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.displayMode && !this.exhibit && VehiclePush.shovable(this)) {
         if (this.push == null) {
            this.push = new VehiclePush();
         }

         this.push.shove(this, player, dx, dz);
      }
   }

   public boolean isOverturned() {
      return VehicleRighting.overturned(this.variant(), VehicleWorld.get(this.level()).root(this).rotation());
   }

   public LivingEntity getControllingPassenger() {
      return this.getPassengers()
         .stream()
         .filter(p -> this.seats.getOrDefault(p.getUUID(), -1) == 0 && p instanceof LivingEntity)
         .map(p -> (LivingEntity)p)
         .findFirst()
         .orElse(null);
   }

   public int seat(Entity passenger) {
      return this.seats.getOrDefault(passenger.getUUID(), -1);
   }

   public Map<UUID, Integer> seatMap() {
      return Map.copyOf(this.seats);
   }

   public Collection<Integer> takenSeats() {
      return this.seats.values();
   }

   public void receiveSeats(Map<UUID, Integer> value) {
      this.seats.clear();
      this.seats.putAll(value);
   }

   protected boolean canAddPassenger(Entity p) {
      return this.getPassengers().size() < this.variant().seats().size() && !this.isRemoved() && !this.displayMode;
   }

   public boolean shouldBeSaved() {
      return VehicleReconnect.shouldSave(this);
   }

   public boolean mount(Player player, int index) {
      return this.mount(player, index, false, false);
   }

   public boolean restoreRider(Player player, int index) {
      return this.mount(player, index, true, false);
   }

   public boolean mountBot(LivingEntity bot, int index) {
      if (!this.level().isClientSide && !this.isRemoved() && bot != null && !(bot instanceof Player) && bot.isAlive()) {
         if (bot.getVehicle() == this) {
            if (this.seat(bot) == index) {
               return true;
            }

            bot.stopRiding();
         }

         if (index == 0 && this.fuelTank().dry()) {
            return false;
         } else if (!this.mount(bot, index, false, true)) {
            return false;
         } else if (bot.getVehicle() == this && this.seat(bot) == index) {
            this.botDoors = true;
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

   private boolean mount(Entity rider, int index, boolean returning, boolean bot) {
      if (returning && !this.level().isClientSide) {
         this.dropGhostSeats();
      }

      if (!this.level().isClientSide
         && !this.displayMode
         && index >= 0
         && index < this.variant().seats().size()
         && !this.seats.containsValue(index)
         && !this.seatBlocked(index)
         && this.canAddPassenger(rider)) {
         if ((returning || bot || !(Math.abs(this.rig().speed()) > IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED)))
            && (this.rig().bike() == null || this.rig().bike().acceptsRider())) {
            this.seats.put(rider.getUUID(), index);
            if (!rider.startRiding(this, returning || bot)) {
               this.seats.remove(rider.getUUID());
               return false;
            } else {
               if (this.isGunner(rider)) {
                  this.resetWeaponInput();
               }

               if (!returning) {
                  String panel = this.variant().seatPanel(index);
                  if (rider instanceof Player person && panel != null && !this.rig().open(panel)) {
                     this.handTo(person, panel, null);
                  }

                  this.openDoorOf(index);
               }

               if (index == 0) {
                  if (!returning) {
                     this.startEngine(rider);
                  }

                  this.rig().input(new HumveeRig.Input(0.0, 0.0, 0.0, false));
                  this.lastInputTick = this.level().getGameTime();
                  this.lastSequence = -1L;
                  this.driveSequence = -1L;
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   protected void addPassenger(Entity p) {
      super.addPassenger(p);
      RiderSync.boarded(this, p);
   }

   protected void removePassenger(Entity p) {
      boolean driver = this.seat(p) == 0;
      boolean gunner = this.isGunner(p);
      int left = this.seat(p);
      super.removePassenger(p);
      if (!this.level().isClientSide) {
         if (left >= 0 && !this.isRemoved() && Math.abs(this.rig().speed()) < IvfServerConfig.get(IvfServerConfig.SEAT_CHANGE_SPEED)) {
            this.openDoorOf(left);
         }

         this.seats.remove(p.getUUID());
         SeatBelts.release(p);
         if (driver && !this.isRemoved()) {
            this.rig().releaseDriver();
         }

         if (gunner) {
            this.resetWeaponInput();
         }

         if (driver) {
            this.resetWeaponInput();
         }
      }
   }

   private void dropGhostSeats() {
      Iterator<Entry<UUID, Integer>> it = this.seats.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, Integer> seat = it.next();
         if (!this.aboard(seat.getKey())) {
            it.remove();
            if (seat.getValue() == 0) {
               this.rig().releaseDriver();
               this.resetWeaponInput();
            }
         }
      }
   }

   private boolean aboard(UUID id) {
      for (Entity p : this.getPassengers()) {
         if (p.getUUID().equals(id)) {
            return true;
         }
      }

      return false;
   }

   private void handTo(Player player, String mesh, Vec3 at) {
      List<HumveeRig.Door> doors = this.rig().doors();

      for (int i = 0; i < doors.size(); i++) {
         if (doors.get(i).spec().mesh().equals(mesh)) {
            if (mesh.equals("stand")) {
               return;
            }

            Vec3 point = null;
            if (at != null) {
               BodyState door = VehicleWorld.get(this.level()).physics().state(doors.get(i).body());
               point = door.rotation().conjugate().rotate(at.subtract(door.position()));
            }

            HandNetwork.door(player, this, i, point);
            return;
         }
      }
   }

   private void openDoorOf(int seat) {
      String panel = this.variant().seatPanel(seat);
      if (panel != null) {
         this.rig().setDoor(panel, true);
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      return this.preciseInteract(player, hand, null);
   }

   public InteractionResult interactAt(Player p, net.minecraft.world.phys.Vec3 hit, InteractionHand hand) {
      return this.preciseInteract(p, hand, hit);
   }

   private InteractionResult preciseInteract(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 claimed) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (player.getMainHandItem().getItem() instanceof Jerrycan && !this.displayMode) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (this.displayMode) {
         return InteractionResult.CONSUME;
      } else {
         ItemStack held = player.getMainHandItem();
         if (VehicleCustomization.isPaintGun(held)) {
            VehicleCustomization.paintGun(this, player);
            return InteractionResult.CONSUME;
         } else {
            Optional<VehicleKit> kitItem = VehicleCustomization.kitOf(held);
            if (kitItem.isPresent()) {
               VehicleCustomization.applyKit(this, player, held, kitItem.get());
               return InteractionResult.CONSUME;
            } else if (VehicleRegistry.isWrench(player.getMainHandItem())) {
               return InteractionResult.CONSUME;
            } else if (this.isOverturned() || this.rig().righting().active()) {
               player.displayClientMessage(
                  Component.translatable("message.ivf.flip_no_boarding", new Object[]{Integer.toString((int)Math.round(VehicleRighting.seconds(this.variant())))}),
                  true
               );
               return InteractionResult.CONSUME;
            } else if (this.rig().bike() != null && !this.rig().bike().acceptsRider()) {
               player.displayClientMessage(Component.translatable("message.ivf.bike_fallen"), true);
               return InteractionResult.CONSUME;
            } else {
               if (player.isShiftKeyDown() && player instanceof ServerPlayer user) {
                  InteractionResult boot = VehicleTrunk.use(this, user, false);
                  if (boot != null) {
                     return boot;
                  }
               }

               boolean seatsWanted = !VehicleRegistry.isWrench(player.getMainHandItem());
               net.minecraft.world.phys.Vec3 claimedWorld = null;
               if (claimed != null) {
                  if (!Double.isFinite(claimed.x) || !Double.isFinite(claimed.y) || !Double.isFinite(claimed.z)) {
                     return InteractionResult.FAIL;
                  }

                  claimedWorld = new net.minecraft.world.phys.Vec3(
                     this.getX() + claimed.x, this.getY() + claimed.y, this.getZ() + claimed.z
                  );
               }

               HumveePicker.Hit hit = VehicleInteraction.target(this, player, seatsWanted, claimedWorld);
               if (claimedWorld != null && (hit == null || gap(hit.point(), claimedWorld) > 0.5)) {
                  hit = VehicleInteraction.target(this, player, seatsWanted);
               }

               if (hit == null) {
                  return InteractionResult.FAIL;
               } else if (claimedWorld != null && gap(hit.point(), claimedWorld) > 0.5) {
                  return InteractionResult.FAIL;
               } else if (RebMount.isEmitterItem(held)) {
                  return RebMount.place(this, player, held);
               } else if (hit.kind() == HumveePicker.Kind.PANEL) {
                  this.rig().setDoor(hit.part(), !this.rig().open(hit.part()));
                  this.handTo(player, hit.part(), hit.point());
                  if (this.rig().open(hit.part())) {
                     VehicleAudioNetwork.emit((ServerLevel)this.level(), VehicleAcoustics.Kind.DOOR_OPEN, hit.point(), 1.0F);
                  }

                  return InteractionResult.CONSUME;
               } else if (hit.kind() != HumveePicker.Kind.SEAT) {
                  if (this.variant().custom() && player.getVehicle() != this && !VehicleRegistry.isWrench(player.getMainHandItem())) {
                     BodyState root = VehicleWorld.get(this.level()).root(this);
                     Vec3 local = root.rotation().conjugate().rotate(hit.point().subtract(root.position()));
                     if (!this.variant().boardingSeats(local).isEmpty()) {
                        int best = this.variant().hullBoardingSeat(local, i -> !this.seats.containsValue(i) && !this.seatBlocked(i));
                        if (best < 0) {
                           player.displayClientMessage(Component.translatable("message.ivf.seat_occupied"), true);
                           return InteractionResult.FAIL;
                        }

                        return this.mount(player, best) ? InteractionResult.CONSUME : InteractionResult.FAIL;
                     }
                  }

                  if (player instanceof ServerPlayer userx) {
                     InteractionResult boot = VehicleTrunk.use(this, userx, true);
                     if (boot != null) {
                        return boot;
                     }
                  }

                  return InteractionResult.CONSUME;
               } else {
                  int seat = player.getVehicle() == this && this.seats.containsValue(hit.seat())
                     ? -1
                     : this.variant().freeSeatFor(hit.seat(), this.seats.values());
                  if (seat < 0) {
                     player.displayClientMessage(Component.translatable("message.ivf.seat_occupied"), true);
                     return InteractionResult.FAIL;
                  } else {
                     return this.mount(player, seat) ? InteractionResult.CONSUME : InteractionResult.FAIL;
                  }
               }
            }
         }
      }
   }

   public InteractionResult clickPastRider(Player player) {
      return this.preciseInteract(player, InteractionHand.MAIN_HAND, null);
   }

   private static double gap(Vec3 a, net.minecraft.world.phys.Vec3 b) {
      return Math.sqrt((a.x() - b.x) * (a.x() - b.x) + (a.y() - b.y) * (a.y() - b.y) + (a.z() - b.z) * (a.z() - b.z));
   }

   public boolean shouldRiderSit() {
      Entity rider = renderingRider;
      if (rider != null && rider.getVehicle() == this) {
         int seat = this.seat(rider);
         return seat < 0 || !this.variant().standingSeat(seat);
      } else {
         return true;
      }
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      int index = this.seat(passenger);
      if (index >= 0 && index < this.variant().seats().size()) {
         BodyState root = VehicleWorld.get(this.level()).root(this);
         Vec3 position = root.worldPoint(this.seatAnchor(index).add(this.variant().riderOffset(index)));
         move.accept(passenger, position.x(), position.y(), position.z());
         if (this.seatedBox(index)) {
            passenger.setBoundingBox(CrewProtection.seatedBox(root, this.sitAnchor(index), 1.0));
         }
      }
   }

   public boolean seatedBox(int index) {
      return !this.variant().bike()
         && (index != this.variant().gunnerSeat() || this.variant().enclosedSeat(index) || this.variant().seatOnGun(index) || this.variant().seatedGunner())
         && !this.variant().standingSeat(index);
   }

   public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(LivingEntity p) {
      BodyState root = VehicleWorld.get(this.level()).root(this);
      int index = this.seat(p);
      if (index < 0) {
         double nearest = Double.POSITIVE_INFINITY;
         Vec3 position = new Vec3(p.getX(), p.getY(), p.getZ());

         for (int i = 0; i < this.variant().seats().size(); i++) {
            double distance = root.worldPoint(this.seatAnchor(i).add(this.variant().riderOffset(i))).subtract(position).lengthSquared();
            if (distance < nearest) {
               nearest = distance;
               index = i;
            }
         }
      }

      double side = this.variant().dismountSide(index);
      double z = this.variant().dismountZ(index);
      if (root.rotation().rotate(Vec3.Y).y() < 0.75) {
         net.minecraft.world.phys.Vec3 out = this.stepOutTilted(p, root, side, z);
         if (out != null) {
            return out;
         }
      }

      for (double distance : new double[]{1.7, 2.1, 2.6}) {
         for (double y : new double[]{0.3, 0.8, 1.4}) {
            Vec3 v = root.worldPoint(new Vec3(side * distance, y, z));
            AABB box = p.getDimensions(p.getPose()).makeBoundingBox(v.x(), v.y(), v.z());
            if (this.level().noCollision(p, box) && VehicleWorld.get(this.level()).clear(box)) {
               return new net.minecraft.world.phys.Vec3(v.x(), v.y(), v.z());
            }
         }
      }

      net.minecraft.world.phys.Vec3 out = this.stepOutTilted(p, root, side, z);
      if (out != null) {
         return out;
      } else {
         Vec3 v = root.worldPoint(new Vec3(0.0, 2.5, 0.0));
         return new net.minecraft.world.phys.Vec3(v.x(), Math.max(v.y(), root.position().y() + 1.0), v.z());
      }
   }

   private net.minecraft.world.phys.Vec3 stepOutTilted(LivingEntity p, BodyState root, double side, double z) {
      Vec3 seat = root.worldPoint(new Vec3(0.0, 0.6, z));
      Vec3 ahead = root.rotation().rotate(Vec3.Z);
      if (Math.hypot(ahead.x(), ahead.z()) < 0.2) {
         ahead = root.rotation().rotate(Vec3.Y);
      }

      double nose = Math.atan2(ahead.x(), ahead.z());
      EntityDimensions size = p.getDimensions(Pose.STANDING);
      net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(seat.x(), seat.y() + 0.4, seat.z());
      net.minecraft.world.phys.Vec3 hidden = null;

      for (double distance : new double[]{1.4, 1.9, 2.4, 3.0, 3.7, 4.5}) {
         for (int turn : new int[]{90, 45, 135, -90, -45, -135, 0, 180}) {
            double a = nose + side * Math.toRadians(turn);
            double x = seat.x() + Math.sin(a) * distance;
            double gz = seat.z() + Math.cos(a) * distance;
            double stand = Double.NaN;

            for (double y = seat.y() + 1.5; y >= seat.y() - 3.0; y -= 0.25) {
               if (this.level().noCollision(p, size.makeBoundingBox(x, y, gz))) {
                  stand = y;
               } else if (!Double.isNaN(stand)) {
                  break;
               }
            }

            if (!Double.isNaN(stand)) {
               AABB box = size.makeBoundingBox(x, stand, gz);
               if (VehicleWorld.get(this.level()).clear(box)) {
                  net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(x, stand, gz);
                  BlockHitResult wall = this.level().clip(new ClipContext(eye, at.add(0.0, 1.0, 0.0), Block.COLLIDER, Fluid.NONE, p));
                  if (wall.getType() == Type.MISS) {
                     return at;
                  }

                  if (hidden == null) {
                     hidden = at;
                  }
               }
            }
         }
      }

      return hidden;
   }

   public void control(Player player, VehicleNetwork.Controls control) {
      if (player.getVehicle() == this && this.seat(player) == 0 && control.sequence() > this.lastSequence) {
         this.lastSequence = control.sequence();
         this.lastInputTick = this.level().getGameTime();
         HumveeRig rig = this.rig();
         if (control.engineToggle()) {
            if (rig.engine().running()) {
               rig.engine().stop();
               this.audio(VehicleAcoustics.Kind.STOP);
            } else {
               this.startEngine(player);
            }
         }

         if (control.gearbox() != 0) {
            HumveePowertrain engine = rig.engine();
            boolean back = (control.gearbox() & 2) != 0;
            boolean low = (control.gearbox() & 4) != 0;
            if (VehicleWorld.get(this.level()).clientDriven(this) || Math.abs(rig.speed()) < 0.5) {
               if (engine.reverse() != back) {
                  engine.direction(back, 0.0);
               }

               if (engine.lowRange() != low) {
                  engine.range(low, 0.0);
               }
            }
         } else {
            if (control.reverseToggle() && Math.abs(rig.speed()) < 0.5) {
               rig.engine().direction(!rig.engine().reverse(), rig.speed());
            }

            if (control.rangeToggle() && Math.abs(rig.speed()) < 0.5) {
               rig.engine().range(!rig.engine().lowRange(), rig.speed());
            }
         }

         rig.input(this.warmed(new HumveeRig.Input(control.throttle(), control.brake(), control.steering(), control.parking(), control.stunt())));
      }
   }

   public void driveBot(double throttle, double steering, double brake, boolean parking) {
      if (!this.level().isClientSide && !this.isRemoved() && this.botAtWheel()) {
         if (this.botDoors && throttle > 0.0) {
            this.botDoors = false;
            this.shutAllPanels();
         }

         this.rig().input(new HumveeRig.Input(throttle, brake, steering, parking));
         this.lastInputTick = this.level().getGameTime() + 12L - 8L;
      }
   }

   public boolean driveBotReverse(boolean reverse) {
      if (!this.level().isClientSide && !this.isRemoved() && this.botAtWheel()) {
         HumveePowertrain engine = this.rig().engine();
         if (engine.reverse() == reverse) {
            return true;
         } else {
            double speed = this.rig().speed();
            if (Math.abs(speed) >= 0.5) {
               return false;
            } else {
               engine.direction(reverse, speed);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public void drive(Player player, VehicleNetwork.Drive drive) {
      if (!this.level().isClientSide
         && player.getVehicle() == this
         && this.seat(player) == 0
         && drive.uuid().equals(this.getUUID())
         && drive.variant() == this.variant()
         && drive.sequence() > this.driveSequence) {
         this.driveSequence = drive.sequence();
         if (VehicleWorld.get(this.level()).acceptDrive(this, player, drive) && drive.crash() >= 0) {
            if (drive.crash() == VehicleNetwork.Drive.BIKE_CRASH) {
               this.rig().engine().stop();
               this.throwRiders(drive.crashSpeed());
            } else {
               this.riderCrash(new RiderCrash(RiderCrash.Kind.values()[drive.crash()], drive.crashSpeed(), drive.crashDeltaV(), drive.crashVelocity()));
            }
         }
      }
   }

   public void predictStep(HumveeRig.Input input) {
      HumveeRig rig = this.rig();
      if (input == null) {
         rig.releaseDriver();
      } else {
         rig.input(this.warmed(input));
      }

      boolean[] occupied = new boolean[this.variant().seats().size()];

      for (Entry<UUID, Integer> seat : this.seats.entrySet()) {
         if (seat.getValue() >= 0 && seat.getValue() < occupied.length) {
            occupied[seat.getValue()] = true;
         }
      }

      rig.setOccupied(occupied);
      VehicleNetwork.State t = this.telemetry;
      HumveePowertrain engine = rig.engine();
      if (t != null) {
         if (t.running() != engine.running()) {
            if (t.running()) {
               engine.start();
            } else {
               engine.stop();
            }
         }

         List<HumveeSpec.Panel> panels = this.variant().panels();

         for (int i = 0; i < panels.size(); i++) {
            String mesh = panels.get(i).mesh();
            boolean open = (t.doors() & 1 << i) != 0;
            if (rig.open(mesh) != open && !rig.detached(mesh)) {
               rig.setDoor(mesh, open);
            }
         }
      }

      rig.water().flood(this.flooded());
      EngineWater water = rig.engineWater();
      water.set(0.0, this.engineWater() * water.lockLitres(), this.hydrolocked());
      rig.beforeStep();
      rig.takeSlams();
      VehicleImpacts.drain(this, rig);
      if (this.predictedCrash != null) {
         rig.takeRiderCrash();
         if (rig.bike() != null) {
            rig.bike().takeCrash();
         }
      } else {
         BikeDynamics.Crash fall = rig.bike() == null ? null : rig.bike().takeCrash();
         if (fall != null) {
            this.predictedCrash = this.crashOf(VehicleNetwork.Drive.BIKE_CRASH, fall.speed(), 0.0, Vec3.ZERO);
         } else {
            RiderCrash crash = rig.takeRiderCrash();
            if (crash != null) {
               this.predictedCrash = this.crashOf(crash.kind().ordinal(), crash.speed(), crash.deltaV(), crash.velocityBefore());
            }
         }
      }
   }

   private VehicleNetwork.Drive crashOf(int kind, double speed, double deltaV, Vec3 before) {
      return new VehicleNetwork.Drive(
         this.getId(),
         this.getUUID(),
         this.variant(),
         0L,
         Map.of(this.physicsId() + "/chassis", VehicleWorld.get(this.level()).root(this)),
         kind,
         (float)speed,
         (float)deltaV,
         before
      );
   }

   public VehicleNetwork.Drive takePredictedCrash() {
      VehicleNetwork.Drive c = this.predictedCrash;
      this.predictedCrash = null;
      return c;
   }

   public void predictToggles(boolean reverse, boolean range) {
      if (this.level().isClientSide && VehicleWorld.get(this.level()).predicting(this)) {
         HumveeRig rig = this.rig();
         double speed = rig.speed();
         if (reverse && Math.abs(speed) < 0.5) {
            rig.engine().direction(!rig.engine().reverse(), speed);
         }

         if (range && Math.abs(speed) < 0.5) {
            rig.engine().range(!rig.engine().lowRange(), speed);
         }
      }
   }

   void startGearbox() {
      VehicleNetwork.State t = this.telemetry;
      if (t != null) {
         HumveePowertrain engine = this.rig().engine();
         if (engine.reverse() != t.reverse()) {
            engine.direction(t.reverse(), 0.0);
         }

         if (engine.lowRange() != t.lowRange()) {
            engine.range(t.lowRange(), 0.0);
         }
      }
   }

   public boolean ownGearbox() {
      return this.level().isClientSide && VehicleWorld.get(this.level()).predicting(this);
   }

   public int gearbox() {
      if (!this.ownGearbox()) {
         return 0;
      } else {
         HumveePowertrain engine = this.rig().engine();
         return 1 | (engine.reverse() ? 2 : 0) | (engine.lowRange() ? 4 : 0);
      }
   }

   public void shutAllPanels() {
      if (!this.isRemoved() && !this.level().isClientSide) {
         this.savedOpen.clear();
         this.savedHolds.clear();
         HumveeRig rig = this.rig();

         for (HumveeRig.Door door : rig.doors()) {
            String mesh = door.spec().mesh();
            if (!mesh.equals("stand") && !rig.detached(mesh) && rig.open(mesh)) {
               rig.setDoor(mesh, false);
            }
         }
      }
   }

   public void toggleDoors(Player player) {
      if (player.getVehicle() == this && this.seat(player) >= 0 && !this.isRemoved() && !this.level().isClientSide) {
         long now = this.level().getGameTime();
         if (now - this.lastDoorTick >= 6L) {
            this.lastDoorTick = now;
            HumveeRig rig = this.rig();
            ArrayList<String> doors = new ArrayList<>();

            for (HumveeRig.Door door : rig.doors()) {
               String mesh = door.spec().mesh();
               if (!mesh.equals("stand") && !mesh.startsWith("luk") && !rig.detached(mesh)) {
                  doors.add(mesh);
               }
            }

            if (!doors.isEmpty()) {
               BodyState root = VehicleWorld.get(this.level()).root(this);
               String near = this.variant().seatPanel(this.seat(player));
               if (near != null && doors.contains(near) && (rig.open(near) || doors.stream().noneMatch(rig::open))) {
                  this.handTo(player, near, null);
               }

               if (doors.stream().anyMatch(rig::open)) {
                  for (String mesh : doors) {
                     if (rig.open(mesh)) {
                        rig.setDoor(mesh, false);
                     }
                  }
               } else {
                  String own = this.variant().seatPanel(this.seat(player));
                  if (own != null && doors.contains(own)) {
                     rig.setDoor(own, true);
                     VehicleAudioNetwork.emit((ServerLevel)this.level(), VehicleAcoustics.Kind.DOOR_OPEN, root.worldPoint(Vec3.ZERO), 1.0F);
                  }
               }
            }
         }
      }
   }

   public void beforePhysicsStep() {
      this.beforePhysicsStep(this.rig());
   }

   void beforePhysicsStep(HumveeRig rig) {
      long tick = this.level().getGameTime();
      if (tick != this.steppedTick || !rig.idleStep()) {
         this.steppedTick = tick;
         if (this.getControllingPassenger() == null || this.level().getGameTime() - this.lastInputTick > 8L) {
            rig.releaseDriver();
         }

         boolean[] occupied = new boolean[rig.seatCount()];

         for (Entry<UUID, Integer> seat : this.seats.entrySet()) {
            if (seat.getValue() >= 0 && seat.getValue() < occupied.length) {
               occupied[seat.getValue()] = true;
            }
         }

         rig.setOccupied(occupied);
         rig.beforeStep();
         List<String> slams = rig.takeSlams();
         if (!slams.isEmpty() && this.level() instanceof ServerLevel server) {
            BodyState root = VehicleWorld.get(this.level()).root(this);

            for (HumveeRig.Door door : rig.doors()) {
               if (slams.contains(door.spec().mesh())) {
                  VehicleAudioNetwork.emit(server, VehicleAcoustics.Kind.DOOR_CLOSE, root.worldPoint(door.spec().pivot()), 1.0F);
               }
            }
         }

         if (VehicleWorld.get(this.level()).clientDriven(this)) {
            if (rig.bike() != null) {
               rig.bike().takeCrash();
            }

            rig.takeRiderCrash();
            rig.takeImpact();
         } else {
            if (rig.bike() != null) {
               BikeDynamics.Crash crash = rig.bike().takeCrash();
               if (crash != null) {
                  this.throwRiders(crash);
               }
            }

            VehicleImpacts.drain(this, rig);
            RiderCrash riderCrash = rig.takeRiderCrash();
            if (riderCrash != null) {
               this.riderCrash(riderCrash);
            }
         }
      }
   }

   private void riderCrash(RiderCrash crash) {
      if (crash.kind() == RiderCrash.Kind.CAR_FRONTAL) {
         this.throughWindscreen(crash);
      } else {
         this.throwRiders(crash.speed());
      }
   }

   private void throughWindscreen(RiderCrash crash) {
      if (this.level() instanceof ServerLevel server) {
         BodyState var14 = VehicleWorld.get(this.level()).root(this);
         Vec3 before = crash.velocityBefore();
         net.minecraft.world.phys.Vec3 fly = new net.minecraft.world.phys.Vec3(before.x() * 0.6, before.y() * 0.6 + 3.0, before.z() * 0.6);
         boolean thrown = false;

         for (Entity passenger : List.copyOf(this.getPassengers())) {
            int seat = this.seat(passenger);
            if (seat >= 0 && seat <= 1 && !this.variant().standingSeat(seat) && !this.isGunner(passenger) && !this.variant().enclosedSeat(seat)) {
               if (SeatBelts.belted(passenger)) {
                  if (passenger instanceof LivingEntity living) {
                     living.hurt(this.level().damageSources().flyIntoWall(), SeatBelts.damage(crash.speed()));
                  }
               } else {
                  Vec3 anchor = this.seatAnchor(seat);
                  Vec3 out = var14.worldPoint(new Vec3(anchor.x(), anchor.y() + 0.5, Math.max(this.variant().bodyMax().z(), anchor.z() + 1.8) + 0.6));
                  passenger.stopRiding();
                  AABB box = passenger.getBoundingBox().move(out.x() - passenger.getX(), out.y() - passenger.getY(), out.z() - passenger.getZ());
                  if (this.level().noCollision(passenger, box)) {
                     passenger.teleportTo(out.x(), out.y(), out.z());
                  }

                  thrown = true;
                  VehicleGlass.nearest(this, 2, anchor);
                  if (!(passenger instanceof ServerPlayer player && RiderKnockdown.knock(player, fly, crash.speed()))) {
                     passenger.setDeltaMovement(fly.scale(0.05));
                     passenger.hurtMarked = true;
                     if (passenger instanceof LivingEntity living) {
                        living.hurt(this.level().damageSources().flyIntoWall(), RiderKnockdown.damage(crash.speed()));
                     }
                  }
               }
            }
         }

         if (thrown && GlassWindows.of(this.variant()).isEmpty() && !this.damageState().glassBroken(2)) {
            this.damageState().glassHit(2, 1200, 1200);
            VehicleWorld.get(this.level()).syncDamage(this);
            Vec3 glass = var14.worldPoint(new Vec3(0.0, this.variant().bodyMax().y() * 0.75, Math.max(0.0, this.variant().bodyMax().z() - 0.8)));
            server.levelEvent(
               2001, BlockPos.containing(glass.x(), glass.y(), glass.z()), net.minecraft.world.level.block.Block.getId(Blocks.GLASS.defaultBlockState())
            );
         }
      }
   }

   private void throwRiders(BikeDynamics.Crash crash) {
      this.throwRiders(crash.speed());
   }

   private void throwRiders(double speed) {
      BodyState root = VehicleWorld.get(this.level()).root(this);
      Vec3 velocity = root.linearVelocity();
      net.minecraft.world.phys.Vec3 throwVelocity = new net.minecraft.world.phys.Vec3(velocity.x() * 0.8, velocity.y() * 0.8 + 2.5, velocity.z() * 0.8);

      for (Entity passenger : List.copyOf(this.getPassengers())) {
         if (!(speed >= 3.0 && passenger instanceof ServerPlayer player) || !RiderKnockdown.knock(player, throwVelocity, speed)) {
            passenger.stopRiding();
            passenger.setDeltaMovement(velocity.x() / 20.0 * 0.9, velocity.y() / 20.0 * 0.9 + 0.25, velocity.z() / 20.0 * 0.9);
            passenger.hurtMarked = true;
            if (speed >= 3.0 && passenger instanceof LivingEntity living) {
               living.hurt(this.level().damageSources().flyIntoWall(), RiderKnockdown.damage(speed));
            }
         }
      }

      VehicleAudioNetwork.emit((ServerLevel)this.level(), VehicleAcoustics.Kind.DOOR_CLOSE, root.worldPoint(Vec3.ZERO), 1.0F);
   }

   private void audio(VehicleAcoustics.Kind kind) {
      if (this.variant().bike()) {
         kind = kind.forBike();
      }

      if (this.level() instanceof ServerLevel server) {
         VehicleAudioNetwork.emit(server, kind, VehicleWorld.get(server).root(this).worldPoint(this.variant().enginePoint()), 1.0F);
      }
   }

   protected void readAdditionalSaveData(CompoundTag nbt) {
      this.savedOpen.clear();
      this.savedHolds.clear();
      this.seats.clear();
      this.entityData.set(VARIANT, HumveeVariant.parse(nbt.getString("IvfVariant")).orElse(HumveeVariant.M1167).ordinal());
      this.entityData
         .set(
            LIVERY,
            VehiclePaints.resolve(
                  this.variant().family(), HumveeLivery.parse(nbt.getString("IvfLivery")).orElse(VehiclePaints.of(this.variant().family()).get(0).slot())
               )
               .ordinal()
         );
      this.entityData.set(KITS, VehicleKit.mask(VehicleCustomization.kitsOf(this.variant().family(), nbt)));
      if (nbt.contains("IvfHullHealth")) {
         float health = nbt.getFloat("IvfHullHealth");
         if (Float.isFinite(health)) {
            this.entityData.set(HULL_HEALTH, Math.max(1.0F, Math.min(400.0F, health)));
         }
      }

      if (nbt.contains("IvfRotation")) {
         ListTag q = nbt.getList("IvfRotation", 6);
         if (q.size() == 4) {
            this.savedRotation = new Quat(q.getDouble(0), q.getDouble(1), q.getDouble(2), q.getDouble(3));
         }
      }

      ListTag doors = nbt.getList("IvfOpenPanels", 8);

      for (int i = 0; i < doors.size(); i++) {
         this.savedOpen.add(doors.getString(i));
      }

      CompoundTag holds = nbt.getCompound("IvfPanelHolds");

      for (String mesh : holds.getAllKeys()) {
         double angle = holds.getDouble(mesh);
         if (this.savedOpen.contains(mesh) && Double.isFinite(angle)) {
            this.savedHolds.put(mesh, angle);
         }
      }

      ListTag crew = nbt.getList("IvfSeats", 10);

      for (int i = 0; i < crew.size(); i++) {
         CompoundTag t = crew.getCompound(i);
         int seat = t.getInt("Seat");
         if (seat >= 0 && seat < this.variant().seats().size() && !this.seats.containsValue(seat) && t.hasUUID("Passenger")) {
            this.seats.put(t.getUUID("Passenger"), seat);
         }
      }

      if (nbt.contains("IvfWeapons", 10)) {
         WeaponPersistence.load(this.weaponSystem(), nbt.getCompound("IvfWeapons"));
      }

      if (nbt.contains("IvfDamage", 10)) {
         DamagePersistence.load(this.damage, nbt.getCompound("IvfDamage"));
      }

      this.displayMode = nbt.getBoolean("IvfDisplay");
      this.exhibit = nbt.getBoolean("IvfExhibit");
      this.displaySince = this.level().getGameTime();
      this.savedDebris = nbt.getCompound("IvfDebris").copy();
      this.burningTicks = Math.max(0, Math.min(100, nbt.getInt("IvfBurningTicks")));
      this.cookOffTicks = Math.max(0, Math.min(80, nbt.getInt("IvfCookOff")));
      this.hydrolocked = nbt.getBoolean("IvfHydrolock") && this.damage.broken(HumveeDamage.Part.ENGINE);
      if (nbt.contains("IvfFlood")) {
         float f = nbt.getFloat("IvfFlood");
         if (Float.isFinite(f)) {
            this.pendingFlood = Math.max(0.0F, Math.min(1.0F, f));
            this.entityData.set(FLOOD, (byte)Math.round(this.pendingFlood * 255.0));
         }
      }

      this.entityData.set(LIGHTS, VehicleLights.load(nbt).id());
      if (nbt.contains("IvfReb", 10)) {
         RebMount mount = RebMount.load(nbt.getCompound("IvfReb"));
         if (mount != null) {
            this.attachReb(mount);
         }
      }

      if (nbt.hasUUID("IvfLastAttacker")) {
         this.lastAttacker = nbt.getUUID("IvfLastAttacker");
         this.lastAttackTick = nbt.getLong("IvfLastAttackTick");
      }

      double litres = nbt.contains("IvfFuel", 6) ? nbt.getDouble("IvfFuel") : this.variant().fuel().capacity();
      this.fuel = null;
      this.fuelTank().set(Double.isFinite(litres) ? litres : 0.0);
      this.entityData.set(FUEL, (float)this.fuelTank().litres());
      if (this.trunk != null) {
         this.trunk.clearContent();
      }

      if (VehicleTrunk.saved(nbt) && this.trunk() != null) {
         this.trunk.load(nbt.getList("IvfTrunk", 10));
      }

      this.hitMarks.load(nbt);
      this.markings.load(nbt);
      this.cages.load(nbt);
   }

   void rememberPhysics(BodyState root, Set<String> open, CompoundTag debris) {
      this.rememberPhysics(root, open, Map.of(), debris);
   }

   void rememberPhysics(BodyState root, Set<String> open, Map<String, Double> holds, CompoundTag debris) {
      this.savedRotation = root.rotation();
      this.savedOpen.clear();
      this.savedOpen.addAll(open);
      this.savedHolds.clear();
      this.savedHolds.putAll(holds);
      this.savedDebris = debris.copy();
   }

   protected void addAdditionalSaveData(CompoundTag nbt) {
      nbt.putString("IvfVariant", this.variant().id());
      nbt.putString("IvfLivery", this.livery().id());
      ListTag kitList = new ListTag();

      for (VehicleKit kit : this.kits()) {
         kitList.add(StringTag.valueOf(kit.id()));
      }

      nbt.put("IvfKits", kitList);
      if (this.displayMode) {
         nbt.putBoolean("IvfDisplay", true);
      }

      if (this.exhibit) {
         nbt.putBoolean("IvfExhibit", true);
      }

      nbt.putFloat("IvfHullHealth", this.hullHealth());
      VehicleLights.save(nbt, this.lightMode());
      nbt.put("IvfDamage", DamagePersistence.save(this.damage));
      nbt.putInt("IvfBurningTicks", this.burningTicks);
      nbt.putDouble("IvfFuel", this.fuelTank().litres());
      ListTag boot = this.trunk == null ? null : this.trunk.save();
      if (boot != null) {
         nbt.put("IvfTrunk", boot);
      }

      this.hitMarks.save(nbt);
      this.markings.save(nbt);
      this.cages.save(nbt);
      if (this.cookOffTicks > 0) {
         nbt.putInt("IvfCookOff", this.cookOffTicks);
      }

      if (this.hydrolocked) {
         nbt.putBoolean("IvfHydrolock", true);
      }

      if (this.flooded() > 0.0) {
         nbt.putFloat("IvfFlood", (float)this.flooded());
      }

      VehicleWorld manager = VehicleWorld.find(this.level());
      BodyState state = manager == null ? null : manager.rootIfPresent(this);
      Quat q = state != null ? state.rotation() : this.initialRotation();
      ListTag rotation = new ListTag();

      for (double v : new double[]{q.x(), q.y(), q.z(), q.w()}) {
         rotation.add(DoubleTag.valueOf(v));
      }

      nbt.put("IvfRotation", rotation);
      ListTag panels = new ListTag();

      for (HumveeSpec.Panel p : this.variant().panels()) {
         if (state != null ? this.rig().open(p.mesh()) : this.savedOpen.contains(p.mesh())) {
            panels.add(StringTag.valueOf(p.mesh()));
         }
      }

      nbt.put("IvfOpenPanels", panels);
      CompoundTag holds = new CompoundTag();
      (state != null ? this.rig().doorHolds() : this.savedHolds).forEach(holds::putDouble);
      if (!holds.isEmpty()) {
         nbt.put("IvfPanelHolds", holds);
      }

      ListTag crew = new ListTag();
      this.seats.forEach((id, seat) -> {
         CompoundTag t = new CompoundTag();
         t.putUUID("Passenger", id);
         t.putInt("Seat", seat);
         crew.add(t);
      });
      nbt.put("IvfSeats", crew);
      nbt.put("IvfWeapons", WeaponPersistence.save(this.weaponSystem()));
      nbt.put("IvfDebris", state == null ? this.savedDebris.copy() : DamagePersistence.saveDebris(this));
      if (this.reb != null) {
         nbt.put("IvfReb", this.reb.save());
      }

      if (this.lastAttacker != null) {
         nbt.putUUID("IvfLastAttacker", this.lastAttacker);
         nbt.putLong("IvfLastAttackTick", this.lastAttackTick);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return (Packet<ClientGamePacketListener>)(this.isRemoved()
         ? new ClientboundRemoveEntitiesPacket(new int[]{this.getId()})
         : NetworkHooks.getEntitySpawningPacket(this));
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
         } else if (!(
            source.getEntity() instanceof Player player
               && source.getDirectEntity() == player
               && source.is(DamageTypes.PLAYER_ATTACK)
               && player.isShiftKeyDown()
               && VehicleRegistry.isWrench(player.getMainHandItem())
               && VehicleInteraction.target(this, player, false) != null
         )) {
            return MountedWeapons.externalDamage(this, source, amount);
         } else if (!this.getPassengers().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ivf.pickup_occupied"), true);
            return false;
         } else if (this.trunk != null && !this.trunk.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ivf.pickup_trunk"), true);
            return false;
         } else {
            ItemStack item = new ItemStack(VehicleRegistry.vehicleItem(this.variant(), this.livery()));
            item.getOrCreateTag().put("IvfStoredWeapons", WeaponPersistence.save(this.weaponSystem()));
            item.getOrCreateTag().putFloat("IvfStoredHealth", this.hullHealth());
            item.getOrCreateTag().put("IvfStoredDamage", DamagePersistence.save(this.damage));
            item.getOrCreateTag().putInt("IvfStoredBurning", this.burningTicks);
            item.getOrCreateTag().putDouble("IvfStoredFuel", this.fuelTank().litres());
            VehicleCustomization.write(item.getOrCreateTag(), this.livery(), this.kits());
            if (this.reb != null) {
               item.getOrCreateTag().put("IvfReb", this.reb.save());
               this.reb.dispose();
               this.reb = null;
            }

            this.discard();
            if (!player.getInventory().add(item)) {
               player.drop(item, false);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.audibleEngine) {
         VehicleAudioNetwork.engine(this, false);
         this.audibleEngine = false;
      }

      if (!this.level().isClientSide && this.reb != null) {
         this.reb.dispose();
      }

      if (this.trunk != null) {
         this.trunk.closeViewer();
      }

      super.remove(reason);
      VehicleWorld.detach(this);
   }

   public void onRemovedFromWorld() {
      if (this.level() instanceof ServerLevel server && this.reb != null) {
         this.reb.disposeLater(server);
      }

      if (this.trunk != null) {
         this.trunk.closeViewer();
      }

      super.onRemovedFromWorld();
      VehicleWorld.detach(this);
   }

   public void onClientRemoval() {
      super.onClientRemoval();
      VehicleWorld.detach(this);
   }

   protected Component getTypeName() {
      return Component.translatable("entity.ivf." + this.variant().id());
   }
}
