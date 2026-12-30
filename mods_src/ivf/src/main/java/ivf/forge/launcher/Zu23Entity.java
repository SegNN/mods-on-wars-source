package ivf.forge.launcher;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.GunTow;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleReconnect;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSafeZones;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Quat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.Entity.MovementEmission;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

public class Zu23Entity extends Entity {
   private static final EntityDataAccessor<Float> TURRET = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SHOTS = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> RELOAD = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TOW = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Quaternionf> LEAN = SynchedEntityData.defineId(Zu23Entity.class, EntityDataSerializers.QUATERNION);
   public static final int CAPACITY = 100;
   public static final int BOX = 50;
   public static final float MAX_HEALTH = 160.0F;
   public static final int FIRE_DELAY = 1;
   public static final double SPREAD = 0.0015;
   public static final float RECOIL = 0.09F;
   public static final float RECOIL_TICKS = 2.5F;
   public static final int RELOAD_TICKS = 60;
   public static final float SLEW = 5.0F;
   public static final float HEAVE = 1.6F;
   public static final float MIN_PITCH = -5.0F;
   public static final float MAX_PITCH = 85.0F;
   public static final Vec3 TURRET_ON_BASE = new Vec3(0.01994, 0.2542, 0.0);
   public static final Vec3 TRUNNION = new Vec3(-0.01645, 0.60063, 0.04139);
   public static final Vec3 GUNNER = new Vec3(0.42921, 0.24397, -0.61574);
   public static final Vec3 SIGHT = new Vec3(0.406, 1.19148, -0.04721);
   public static final Vec3[] MUZZLES = new Vec3[]{new Vec3(-0.13198, 0.60763, 3.11544), new Vec3(0.10967, 0.60763, 3.11544)};
   public static final double RAISE = 0.22;
   public static final double TRACK = 1.15;
   public static final double WHEEL = 0.425;
   private static final int STOW_TICKS = 14;
   public static final double LIES = Math.toRadians(40.0);
   private static final int WRECK_TICKS = 1200;
   private final GunTow tow = new GunTow(this);
   private final GunBody body = new GunBody();
   private final BlockGround ground = new BlockGround();
   private final List<Entity> near = new ArrayList<>();
   private boolean bodied;
   private int supports;
   private int wreck;
   private long thrownAt = -1L;
   private long blastTick = -1L;
   private ivf.physics.math.Vec3 blastFrom = ivf.physics.math.Vec3.ZERO;
   private double blastPower;
   private int faulted;
   private Quat lean = Quat.IDENTITY;
   private Quat leanO = Quat.IDENTITY;
   private Vec3 before = Vec3.ZERO;
   private float yawRate;
   private float pitchRate;
   private float stow;
   private float stowO;
   private float rolled;
   private float rolledO;
   private float dip;
   private float dipO;
   private float rock;
   private float rockO;
   private float rockRate;
   private boolean trigger;
   private int cooldown;
   private int barrel;
   private boolean wasFiring;
   private int seenShots = -1;
   private final float[] kicked = new float[]{-100.0F, -100.0F};
   public float turretO;
   public float pitchO;

   public Zu23Entity(EntityType<? extends Zu23Entity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
   }

   public boolean shouldBeSaved() {
      return !this.wrecked() && VehicleReconnect.shouldSave(this);
   }

   protected void defineSynchedData() {
      this.entityData.define(TURRET, 0.0F);
      this.entityData.define(PITCH, 0.0F);
      this.entityData.define(AMMO, 0);
      this.entityData.define(SHOTS, 0);
      this.entityData.define(HEALTH, 160.0F);
      this.entityData.define(RELOAD, 0);
      this.entityData.define(TOW, 0);
      this.entityData.define(LEAN, new Quaternionf());
   }

   public Quat leanAt(float partial) {
      if (this.lean == null) {
         return Quat.IDENTITY;
      } else {
         return !(partial >= 1.0F) && !this.leanO.equals(this.lean) ? this.leanO.slerp(this.lean, Mth.clamp(partial, 0.0F, 1.0F)) : this.lean;
      }
   }

   private void lean(Quat to) {
      this.lean = to;
      Quaternionf was = (Quaternionf)this.entityData.get(LEAN);
      if (Math.abs(was.x - to.x()) + Math.abs(was.y - to.y()) + Math.abs(was.z - to.z()) > 0.002) {
         this.entityData.set(LEAN, new Quaternionf((float)to.x(), (float)to.y(), (float)to.z(), (float)to.w()));
      }
   }

   public boolean lies() {
      return GunBody.lean(this.lean) > LIES;
   }

   public boolean wrecked() {
      return this.health() <= 0.0F;
   }

   public float stowAt(float partial) {
      return Mth.lerp(partial, this.stowO, this.stow);
   }

   public float rolledAt(float partial) {
      return Mth.lerp(partial, this.rolledO, this.rolled);
   }

   public float dipAt(float partial) {
      return Mth.lerp(partial, this.dipO, this.dip);
   }

   public float rockAt(float partial) {
      return Mth.lerp(partial, this.rockO, this.rock);
   }

   private static Vec3 turned(Quat q, double x, double y, double z) {
      ivf.physics.math.Vec3 v = q.rotate(new ivf.physics.math.Vec3(x, y, z));
      return new Vec3(v.x(), v.y(), v.z());
   }

   private void onItsOwn() {
      if (!this.level().isClientSide) {
         Vec3 way = this.position().subtract(this.before).scale(20.0);
         if (way.length() > 14.0) {
            way = way.normalize().scale(14.0);
         }

         this.settle();
         this.body.move(new ivf.physics.math.Vec3(way.x, Math.min(0.0, way.y), way.z), ivf.physics.math.Vec3.ZERO);
      }
   }

   private void settle() {
      this.body.place(new ivf.physics.math.Vec3(this.getX(), this.getY(), this.getZ()), this.lean.multiply(GunBody.heading(this.getYRot())));
      this.bodied = true;
   }

   private void physics(ServerLevel level) {
      if (!this.isNoGravity()) {
         ivf.physics.math.Vec3 stood = this.body.position();
         if (!this.bodied || Math.abs(stood.x() - this.getX()) + Math.abs(stood.y() - this.getY()) + Math.abs(stood.z() - this.getZ()) > 0.01) {
            this.settle();
         }

         List<GunBody.Obstacle> hulls = GunTow.hulls(this, this.near);
         boolean check = (this.tickCount + this.getId()) % 10 == 0;
         if (this.body.asleep()) {
            if (hulls.isEmpty() && !check || !this.body.touched(hulls) && (!check || this.supports == this.body.supports(this.ground.at(level)))) {
               return;
            }

            this.body.wake();
         }

         if (this.ground.ready(level, this.getX(), this.getZ())) {
            this.body.tick(this.ground.at(level), hulls);
            if (this.body.asleep()) {
               this.supports = this.body.supports(this.ground);
            }

            ivf.physics.math.Vec3 p = this.body.position();
            this.setPos(p.x(), p.y(), p.z());
            this.setYRot(GunBody.yaw(this.body.turn()));
            this.lean(GunBody.tilt(this.body.turn()));
            this.setOnGround(this.body.stands());
            if (this.lies() && !this.getPassengers().isEmpty()) {
               this.ejectPassengers();
            }

            double hit = Math.max(this.body.fell(), this.body.rammed());
            if (hit > 2.0) {
               level.playSound(
                  null,
                  this.getX(),
                  this.getY() + 0.5,
                  this.getZ(),
                  SoundEvents.ANVIL_LAND,
                  SoundSource.BLOCKS,
                  (float)Math.min(1.2, hit * 0.12),
                  0.55F + this.random.nextFloat() * 0.1F
               );
            }

            if (!this.wrecked()) {
               if (this.body.rammed() > 4.0) {
                  Entity by = this.nearest();
                  if (by != null) {
                     this.hurt(GunTow.blow(level, by), (float)(this.body.rammed() - 4.0) * 14.0F);
                  }
               } else if (this.body.fell() > 8.0) {
                  this.hurt(level.damageSources().fall(), (float)(this.body.fell() - 8.0) * 16.0F);
               }
            }
         }
      }
   }

   private Entity nearest() {
      Entity best = null;

      for (Entity e : this.near) {
         if (best == null || e.distanceToSqr(this) < best.distanceToSqr(this)) {
            best = e;
         }
      }

      return best;
   }

   private void leanOnTheRoad() {
      double yaw = Math.toRadians(-this.getYRot());
      double ax = Math.cos(yaw);
      double az = -Math.sin(yaw);
      double left = this.ground.at(this.level()).top(this.getX() + ax * 1.15, this.getZ() + az * 1.15, this.getY());
      double right = this.ground.top(this.getX() - ax * 1.15, this.getZ() - az * 1.15, this.getY());
      double middle = (left + right) / 2.0;
      double eye = 0.78;
      double nose = Double.isNaN(this.tow.height()) ? 0.0 : Math.asin(Mth.clamp((this.tow.height() - middle - eye) / 2.3, -0.4, 0.4));
      double side = Math.atan(Mth.clamp((left - right) / 2.3, -0.5, 0.5));
      Quat heading = GunBody.heading(this.getYRot());
      Quat local = Quat.axisAngle(ivf.physics.math.Vec3.Z, side).multiply(Quat.axisAngle(ivf.physics.math.Vec3.X, nose));
      this.lean(this.lean.slerp(heading.multiply(local).multiply(heading.conjugate()), 0.35));
      this.dip = this.dip + ((float)Mth.clamp(middle - this.getY(), -0.6, 0.3) - this.dip) * 0.35F;
   }

   private void lively() {
      this.stowO = this.stow;
      this.rolledO = this.rolled;
      this.rockO = this.rock;
      this.dipO = this.dip;
      this.leanO = this.lean;
      if (this.hitched() && this.tow.driven()) {
         this.leanOnTheRoad();
      } else {
         Quaternionf q = (Quaternionf)this.entityData.get(LEAN);
         Quat to = new Quat(q.x, q.y, q.z, q.w);
         this.lean = Math.abs(this.lean.x() - to.x()) + Math.abs(this.lean.y() - to.y()) + Math.abs(this.lean.z() - to.z()) < 0.002
            ? to
            : this.lean.slerp(to, 0.6);
         this.dip *= 0.6F;
      }

      this.stow = Mth.clamp(this.stow + (this.hitched() ? 1.0F : -1.0F) / 14.0F, 0.0F, 1.0F);
      double yaw = Math.toRadians(this.getYRot());
      if (this.hitched()) {
         this.rolled = this.rolled + (float)(((this.getX() - this.xo) * -Math.sin(yaw) + (this.getZ() - this.zo) * Math.cos(yaw)) / 0.425);
      }

      this.rockRate = this.rockRate + (-this.rock * 0.45F - this.rockRate * 0.35F);
      this.rock = Mth.clamp(this.rock + this.rockRate, -0.03F, 0.03F);
      if (this.wrecked() && this.tickCount % 3 == 0) {
         Vec3 top = this.turretPoint(new Vec3(0.0, 0.6, 0.0), false, 1.0F);
         this.level()
            .addAlwaysVisibleParticle(
               ParticleTypes.CAMPFIRE_COSY_SMOKE,
               true,
               top.x + this.random.nextGaussian() * 0.3,
               top.y,
               top.z + this.random.nextGaussian() * 0.3,
               0.0,
               0.05,
               0.0
            );
         if (this.random.nextInt(3) == 0) {
            this.level()
               .addParticle(
                  ParticleTypes.FLAME,
                  top.x + this.random.nextGaussian() * 0.5,
                  top.y - 0.2,
                  top.z + this.random.nextGaussian() * 0.5,
                  0.0,
                  0.02,
                  0.0
               );
         }
      }
   }

   protected AABB makeBoundingBox() {
      AABB box = super.makeBoundingBox();
      if (this.lean != null && !this.hitched() && !(GunBody.lean(this.lean) < 0.35)) {
         double x0 = 9.0;
         double y0 = 9.0;
         double z0 = 9.0;
         double x1 = -9.0;
         double y1 = -9.0;
         double z1 = -9.0;

         for (int i = 0; i < 8; i++) {
            Vec3 p = turned(this.lean, (i & 1) == 0 ? -1.0 : 1.0, (i & 2) == 0 ? 0.0 : 1.4, (i & 4) == 0 ? -1.0 : 1.0);
            x0 = Math.min(x0, p.x);
            y0 = Math.min(y0, p.y);
            z0 = Math.min(z0, p.z);
            x1 = Math.max(x1, p.x);
            y1 = Math.max(y1, p.y);
            z1 = Math.max(z1, p.z);
         }

         return new AABB(this.getX() + x0, this.getY() + y0, this.getZ() + z0, this.getX() + x1, this.getY() + y1, this.getZ() + z1);
      } else {
         return box;
      }
   }

   public AABB getBoundingBoxForCulling() {
      return this.getBoundingBox().inflate(3.0);
   }

   public GunTow tow() {
      return this.tow;
   }

   public boolean hitched() {
      return (Integer)this.entityData.get(TOW) != 0;
   }

   public int hitchedTo() {
      return (Integer)this.entityData.get(TOW);
   }

   public void hitched(int to) {
      boolean off = to == 0 && this.hitched();
      if (off) {
         this.entityData.set(TURRET, this.getYRot());
      }

      this.entityData.set(TOW, to);
      if (!off) {
         this.before = this.position();
      }

      if (off) {
         this.onItsOwn();
      }
   }

   public void lower() {
      this.trigger = false;
      this.entityData.set(PITCH, 5.0F);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return this.hitched() ? EntityDimensions.scalable(1.4F, 1.5F) : super.getDimensions(pose);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (TOW.equals(key)) {
         this.refreshDimensions();
      }
   }

   public float maxUpStep() {
      return this.hitched() ? 1.05F : super.maxUpStep();
   }

   protected MovementEmission getMovementEmission() {
      return MovementEmission.NONE;
   }

   public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
      if (!this.tow.told(x, y, z)) {
         super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
      }
   }

   public float turretYaw() {
      return this.hitched() ? this.getYRot() : (Float)this.entityData.get(TURRET);
   }

   public float pitch() {
      return (Float)this.entityData.get(PITCH);
   }

   public int ammo() {
      return (Integer)this.entityData.get(AMMO);
   }

   public int shots() {
      return (Integer)this.entityData.get(SHOTS);
   }

   public float health() {
      return (Float)this.entityData.get(HEALTH);
   }

   public void mend(float points) {
      if (!this.level().isClientSide && !this.isRemoved() && !this.wrecked() && Float.isFinite(points) && points > 0.0F) {
         this.entityData.set(HEALTH, Math.min(160.0F, this.health() + points));
      }
   }

   public int reloadTicks() {
      return (Integer)this.entityData.get(RELOAD);
   }

   public void setAmmo(int n) {
      this.entityData.set(AMMO, Mth.clamp(n, 0, 100));
   }

   public void setTrigger(boolean down) {
      this.trigger = down;
   }

   public Vec3 turretPoint(Vec3 local, boolean onGun, float partial) {
      Vec3 p = local;
      if (onGun) {
         Vec3 d = local.subtract(TRUNNION);
         double a = Math.toRadians(-this.pitchAt(partial));
         double y = d.y * Math.cos(a) - d.z * Math.sin(a);
         double z = d.y * Math.sin(a) + d.z * Math.cos(a);
         p = TRUNNION.add(d.x, y, z);
      }

      p = p.add(TURRET_ON_BASE);
      double yaw = Math.toRadians(-this.turretYawAt(partial));
      double x = p.x * Math.cos(yaw) + p.z * Math.sin(yaw);
      double z = -p.x * Math.sin(yaw) + p.z * Math.cos(yaw);
      Vec3 at = turned(this.leanAt(partial), x, p.y, z);
      return new Vec3(this.getX() + at.x, this.getY() + at.y, this.getZ() + at.z);
   }

   public float turretYawAt(float partial) {
      return partial >= 1.0F ? this.turretYaw() : Mth.rotLerp(partial, this.turretO, this.turretYaw());
   }

   public float pitchAt(float partial) {
      return partial >= 1.0F ? this.pitch() : Mth.lerp(partial, this.pitchO, this.pitch());
   }

   public Vec3 bore() {
      double yaw = Math.toRadians(this.turretYaw());
      double p = Math.toRadians(this.pitch());
      return turned(this.leanAt(1.0F), -Math.sin(yaw) * Math.cos(p), Math.sin(p), Math.cos(yaw) * Math.cos(p));
   }

   public void tick() {
      this.turretO = this.turretYaw();
      this.pitchO = this.pitch();
      super.tick();
      Vec3 was = this.position();
      if (this.tow.tick()) {
         this.before = was;
         if (!this.level().isClientSide) {
            this.leanOnTheRoad();
         }
      } else {
         this.setDeltaMovement(Vec3.ZERO);
         if (this.level() instanceof ServerLevel server && this.faulted < 5) {
            try {
               this.physics(server);
            } catch (RuntimeException var8) {
               this.body.sleep();
               this.bodied = false;
               if (this.faulted++ == 0) {
                  LoggerFactory.getLogger(Zu23Entity.class).warn("IVF: the body of the ZU-23 {} failed", this.getUUID(), var8);
               }
            }
         }
      }

      if (this.level().isClientSide) {
         int shots = this.shots();
         if (this.seenShots >= 0 && shots != this.seenShots) {
            for (int n = this.seenShots; n < shots && n < this.seenShots + 2; n++) {
               this.kicked[n % 2] = (float)this.level().getGameTime();
            }

            this.rockRate = this.rockRate + 0.006F * Mth.cos((float)Math.toRadians(this.pitch()));
         }

         this.seenShots = shots;
         this.lively();
      } else if (this.wrecked() && ++this.wreck > 1200) {
         this.discard();
      } else {
         Entity rider = this.getFirstPassenger();
         if (rider instanceof LivingEntity gunner) {
            Vec3 look = Vec3.directionFromRotation(gunner.getXRot(), gunner.getYRot());
            Vec3 way = turned(this.lean.conjugate(), look.x, look.y, look.z);
            float want = Math.abs(way.x) + Math.abs(way.z) < 1.0E-4
               ? this.turretYaw()
               : (float)Math.toDegrees(Math.atan2(-way.x, way.z));
            float pitchWant = Mth.clamp((float)Math.toDegrees(Math.asin(Mth.clamp(way.y, -1.0, 1.0))), -5.0F, 85.0F);
            this.yawRate = heave(this.yawRate, Mth.wrapDegrees(want - this.turretYaw()));
            this.pitchRate = heave(this.pitchRate, pitchWant - this.pitch());
            this.entityData.set(TURRET, Mth.wrapDegrees(this.turretYaw() + this.yawRate));
            this.entityData.set(PITCH, Mth.clamp(this.pitch() + this.pitchRate, -5.0F, 85.0F));
         } else {
            this.trigger = false;
            this.yawRate = this.pitchRate = 0.0F;
         }

         int reload = this.reloadTicks();
         if (reload > 0) {
            this.entityData.set(RELOAD, reload - 1);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         }

         boolean firing = this.trigger && rider instanceof LivingEntity && reload == 0 && this.ammo() > 0;
         if (firing && this.cooldown == 0) {
            this.shoot((LivingEntity)rider);
         }

         if (this.wasFiring && !firing && rider != null) {
            this.sound((SoundEvent)LauncherRegistry.ZU23_LAST.get(), 2.5F);
         }

         this.wasFiring = firing;
      }
   }

   static float heave(float rate, float left) {
      float way = Math.abs(left);
      float most = Math.min(5.0F, Math.min(way, 0.4F + (float)Math.sqrt(3.2F * way) * 0.8F));
      float to = Math.signum(left) * most;
      float next = rate + Mth.clamp(to - rate, -1.6F, 1.6F);
      return Math.abs(next) > way && Math.signum(next) == Math.signum(left) ? left : next;
   }

   private void shoot(LivingEntity gunner) {
      Vec3 muzzle = this.turretPoint(MUZZLES[this.barrel], true, 1.0F);
      Vec3 dir = this.bore();
      int n = this.shots();
      long fired = MountedWeapons.fireZu23(
         this, gunner, n % 2 == 0, ForgeGeometry.physics(muzzle), ForgeGeometry.physics(dir), 0.0015, 0.95F + this.random.nextFloat() * 0.1F
      );
      if (fired >= 0L) {
         this.entityData.set(SHOTS, n + 1);
         this.setAmmo(this.ammo() - 1);
         this.barrel ^= 1;
         this.cooldown = 1;
      }
   }

   public float kick(int index, float partial) {
      float age = (float)this.level().getGameTime() + partial - this.kicked[index & 1];
      if (!(age < 0.0F) && !(age > 2.5F)) {
         return age < 0.5F ? age / 0.5F : 1.0F - (age - 0.5F) / 2.0F;
      } else {
         return 0.0F;
      }
   }

   private void sound(SoundEvent sound, float volume) {
      this.level()
         .playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), sound, SoundSource.PLAYERS, volume, 0.95F + this.random.nextFloat() * 0.1F);
   }

   public void reload(ServerPlayer gunner) {
      if (this.getFirstPassenger() == gunner && this.reloadTicks() <= 0) {
         int room = (100 - this.ammo()) / 50;
         if (room <= 0) {
            gunner.displayClientMessage(Component.literal("§7Магазины полны"), true);
         } else {
            int taken = 0;
            Inventory inv = gunner.getInventory();

            for (int i = 0; i < inv.getContainerSize() && taken < room; i++) {
               ItemStack s = inv.getItem(i);
               if (s.is((Item)LauncherRegistry.ZU23_BOX.get())) {
                  int take = Math.min(room - taken, s.getCount());
                  if (!gunner.getAbilities().instabuild) {
                     s.shrink(take);
                  }

                  taken += take;
               }
            }

            if (gunner.getAbilities().instabuild && taken == 0) {
               taken = room;
            }

            if (taken == 0) {
               gunner.displayClientMessage(Component.literal("§cНет короба 23 мм в инвентаре"), true);
            } else {
               inv.setChanged();
               this.setAmmo(this.ammo() + taken * 50);
               this.entityData.set(RELOAD, 60);
               this.level()
                  .playSound(
                     null, this.getX(), this.getY() + 1.0, this.getZ(), (SoundEvent)LauncherRegistry.RELOAD.get(), SoundSource.PLAYERS, 1.0F, 0.8F
                  );
               gunner.displayClientMessage(Component.literal("§eЗаряжание: " + taken * 50 + " выстрелов"), true);
            }
         }
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      if (this.wrecked()) {
         return InteractionResult.PASS;
      } else if (this.lies() && !this.tow.held() && !player.isSecondaryUseActive()) {
         if (!this.level().isClientSide && this.body.lean() > LIES && this.body.velocity().length() < 1.0) {
            this.body.right();
            this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5F, 0.6F);
            player.displayClientMessage(Component.literal("§eВы ставите пушку на упоры"), true);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         boolean rope = hand == InteractionHand.MAIN_HAND && VehicleRegistry.isTowRope(player.getItemInHand(hand));
         if (!rope && !this.tow.held()) {
            if (player.isSecondaryUseActive()) {
               if (this.getPassengers().isEmpty() && player.getItemInHand(hand).isEmpty()) {
                  if (!this.level().isClientSide) {
                     ItemStack item = new ItemStack((ItemLike)LauncherRegistry.ZU23.get());
                     item.getOrCreateTag().putInt("Ammo", this.ammo());
                     item.getOrCreateTag().putFloat("Health", this.health());
                     if (!player.addItem(item)) {
                        this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), item));
                     }

                     this.discard();
                  }

                  return InteractionResult.sidedSuccess(this.level().isClientSide);
               } else {
                  return InteractionResult.PASS;
               }
            } else if (this.getPassengers().isEmpty() && !player.isPassenger()) {
               if (!this.level().isClientSide) {
                  player.startRiding(this);
               }

               return InteractionResult.sidedSuccess(this.level().isClientSide);
            } else {
               return InteractionResult.PASS;
            }
         } else {
            if (player instanceof ServerPlayer p) {
               if (!rope && (!p.isSecondaryUseActive() || !p.getItemInHand(hand).isEmpty())) {
                  p.displayClientMessage(Component.literal("§eПушка на тросе: сначала отцепите (Shift+ПКМ пустой рукой)"), true);
               } else {
                  this.tow.click(p);
               }
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      }
   }

   protected void positionRider(Entity rider, MoveFunction move) {
      if (this.hasPassenger(rider)) {
         Vec3 eye = this.turretPoint(SIGHT.add(0.0, 0.1, -0.45), true, 1.0F);
         Vec3 seat = this.turretPoint(GUNNER, false, 1.0F);
         double y = eye.y - rider.getEyeHeight();
         move.accept(rider, seat.x + (eye.x - seat.x) * 0.8, y, seat.z + (eye.z - seat.z) * 0.8);
      }
   }

   public double getPassengersRidingOffset() {
      return 0.3;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().isEmpty() && !this.tow.held() && !this.wrecked() && !this.lies();
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      Vec3 back = this.turretPoint(GUNNER.add(0.9, 0.0, -0.6), false, 1.0F);
      return new Vec3(back.x, this.getY() + 0.1, back.z);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.isInvulnerableTo(source) && !this.level().isClientSide && !this.isRemoved()) {
         if (source instanceof WeaponDamage.Source && source.is(DamageTypeTags.IS_EXPLOSION) && source.getSourcePosition() != null) {
            this.thrown(ForgeGeometry.physics(source.getSourcePosition()), amount * 0.09);
         } else if (this.blastTick == this.level().getGameTime() && source.is(DamageTypeTags.IS_EXPLOSION)) {
            this.blast(this.blastFrom, this.blastPower);
         }

         if (this.wrecked()) {
            return false;
         } else {
            float scale = source.is(DamageTypeTags.IS_EXPLOSION) ? 1.5F : (source.getDirectEntity() instanceof Player ? 0.05F : 0.5F);
            float left = this.health() - amount * scale;
            this.entityData.set(HEALTH, Math.max(0.0F, left));
            if (left <= 0.0F) {
               this.ejectPassengers();
               this.tow.drop();
               this.entityData.set(RELOAD, 0);
               VehicleAudioNetwork.emit(
                  (ServerLevel)this.level(),
                  VehicleAcoustics.Kind.EXPLOSION,
                  new ivf.physics.math.Vec3(this.getX(), this.getY() + 0.6, this.getZ()),
                  1.0F
               );
               this.level()
                  .explode(this, this.getX(), this.getY() + 0.6, this.getZ(), this.ammo() > 0 ? 2.0F : 1.0F, ExplosionInteraction.NONE);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public void feels(ivf.physics.math.Vec3 centre, double power) {
      this.blastFrom = centre;
      this.blastPower = power;
      this.blastTick = this.level().getGameTime();
   }

   public void blast(ivf.physics.math.Vec3 centre, double power) {
      double d = centre.subtract(new ivf.physics.math.Vec3(this.getX(), this.getY() + 0.7, this.getZ())).length();
      this.thrown(centre, power * 1.9 * (1.0 - d / (power * 2.2 + 2.0)));
   }

   private void thrown(ivf.physics.math.Vec3 from, double speed) {
      if (!this.tow.held() && speed > 0.3 && this.thrownAt != this.level().getGameTime() && !VehicleSafeZones.safe(this)) {
         this.thrownAt = this.level().getGameTime();
         if (!this.bodied) {
            this.settle();
         }

         this.body.blast(from, Math.min(9.0, speed));
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return !this.hitched() && !this.wrecked();
   }

   public boolean isPushable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(TURRET, tag.getFloat("Turret"));
      this.entityData.set(PITCH, tag.getFloat("Pitch"));
      this.setAmmo(tag.getInt("Ammo"));
      if (tag.contains("Health")) {
         this.entityData.set(HEALTH, tag.getFloat("Health"));
      }

      if (tag.contains("LeanW")) {
         this.lean(new Quat(tag.getFloat("LeanX"), tag.getFloat("LeanY"), tag.getFloat("LeanZ"), tag.getFloat("LeanW")));
      }

      this.tow.load(tag);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("Turret", this.turretYaw());
      tag.putFloat("Pitch", this.pitch());
      tag.putInt("Ammo", this.ammo());
      tag.putFloat("Health", this.health());
      if (GunBody.lean(this.lean) > 0.002) {
         tag.putFloat("LeanX", (float)this.lean.x());
         tag.putFloat("LeanY", (float)this.lean.y());
         tag.putFloat("LeanZ", (float)this.lean.z());
         tag.putFloat("LeanW", (float)this.lean.w());
      }

      this.tow.save(tag);
   }

   public void place(float yaw, ItemStack item) {
      this.setYRot(yaw);
      this.entityData.set(TURRET, yaw);
      if (item.hasTag()) {
         this.setAmmo(item.getTag().getInt("Ammo"));
         if (item.getTag().contains("Health")) {
            this.entityData.set(HEALTH, Math.max(1.0F, item.getTag().getFloat("Health")));
         }
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
