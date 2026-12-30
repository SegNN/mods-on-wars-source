package ivf.forge.launcher;

import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.HeBlockBlast;
import ivf.forge.vehicle.MountedWeapons;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import org.slf4j.LoggerFactory;

public class RocketEntity extends Entity {
   private static final EntityDataAccessor<Byte> SPEC = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Byte> AMMO = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> MOTOR = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BYTE);
   public static final int MODE_TOP = 0;
   public static final int MODE_DIRECT = 1;
   public static final double ZERO_RANGE = 100.0;
   public static final double MUZZLE_RIGHT = 0.2;
   public static final double MUZZLE_UP = -0.12;
   public static final double MUZZLE_AHEAD = 1.0;
   public static final double PROXIMITY = 3.5;
   public static final int EJECT_TICKS = 5;
   public static final double GRAVITY = 0.024525;
   public static final double AIR_TURN = 0.6;
   public static final double TOP_ATTACK_TURN = 0.5;
   public static Consumer<String> trace = m -> {};
   private UUID shooterId;
   private LivingEntity shooter;
   private double travelled;
   private int age;
   private Vec3 lastTarget;
   private boolean decoyed;
   private long flareRoll = -100L;
   public static final float FLARE_TAKES = 0.65F;
   private Vec3 firstSeen;
   private Vec3 serverAt;
   private boolean stopped;
   private static final Map<ServerLevel, List<RocketEntity>> FLYING = new WeakHashMap<>();
   private long stepped = Long.MIN_VALUE;
   private Vec3 stopDir = Vec3.ZERO;
   public static Consumer<RocketEntity> clientFlight = r -> {};

   public RocketEntity(EntityType<? extends RocketEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static RocketEntity launch(Level level, LivingEntity shooter, LauncherSpec spec, LauncherSpec.Ammo ammo, Vec3 position, Vec3 velocity, Entity target) {
      return launch(level, shooter, spec, ammo, position, velocity, target, 0);
   }

   public static RocketEntity launch(
      Level level, LivingEntity shooter, LauncherSpec spec, LauncherSpec.Ammo ammo, Vec3 position, Vec3 velocity, Entity target, int mode
   ) {
      RocketEntity r = new RocketEntity((EntityType<? extends RocketEntity>)LauncherRegistry.ROCKET.get(), level);
      r.entityData.set(MODE, (byte)(mode == 1 ? 1 : 0));
      r.setPos(position.x, position.y, position.z);
      r.setDeltaMovement(velocity);
      r.entityData.set(SPEC, (byte)spec.ordinal());
      r.entityData.set(AMMO, (byte)(ammo == null ? -1 : ammo.ordinal()));
      r.entityData.set(TARGET, target == null ? -1 : target.getId());
      r.entityData.set(MOTOR, spec.guidance == LauncherSpec.Guidance.NONE);
      r.shooter = shooter;
      r.shooterId = shooter == null ? null : shooter.getUUID();
      r.face(velocity);
      r.xRotO = r.getXRot();
      r.yRotO = r.getYRot();
      return r;
   }

   protected void defineSynchedData() {
      this.entityData.define(SPEC, (byte)0);
      this.entityData.define(AMMO, (byte)-1);
      this.entityData.define(TARGET, -1);
      this.entityData.define(MOTOR, true);
      this.entityData.define(MODE, (byte)0);
   }

   public int mode() {
      return (Byte)this.entityData.get(MODE);
   }

   public LauncherSpec spec() {
      int i = (Byte)this.entityData.get(SPEC);
      return LauncherSpec.values()[Mth.clamp(i, 0, LauncherSpec.values().length - 1)];
   }

   public LauncherSpec.Ammo ammo() {
      int i = (Byte)this.entityData.get(AMMO);
      return i >= 0 && i < LauncherSpec.Ammo.values().length ? LauncherSpec.Ammo.values()[i] : null;
   }

   public boolean motor() {
      return (Boolean)this.entityData.get(MOTOR);
   }

   public Entity target() {
      int id = (Integer)this.entityData.get(TARGET);
      return id < 0 ? null : this.level().getEntity(id);
   }

   public LivingEntity shooter() {
      if (this.shooter == null && this.shooterId != null && this.level() instanceof ServerLevel s && s.getEntity(this.shooterId) instanceof LivingEntity l) {
         this.shooter = l;
      }

      return this.shooter;
   }

   private void face(Vec3 v) {
      if (!(v.lengthSqr() < 1.0E-8)) {
         double h = Math.sqrt(v.x * v.x + v.z * v.z);
         this.setYRot((float)(Mth.atan2(v.x, v.z) * 180.0F / (float)Math.PI));
         this.setXRot((float)(Mth.atan2(v.y, h) * 180.0F / (float)Math.PI));
      }
   }

   public void tick() {
      this.xRotO = this.getXRot();
      this.yRotO = this.getYRot();
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      super.tick();
      if (this.level().isClientSide) {
         clientFlight.accept(this);
         this.trail();
         this.clientFly();
      } else {
         this.step((ServerLevel)this.level());
      }
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (this.stepped == Long.MIN_VALUE) {
         this.stepped = this.level().getGameTime();
      }

      if (this.level() instanceof ServerLevel s && !FLYING.computeIfAbsent(s, l -> new ArrayList<>()).contains(this)) {
         FLYING.get(s).add(this);
      }
   }

   public static void flights(ServerLevel level) {
      List<RocketEntity> list = FLYING.get(level);
      if (list != null) {
         long now = level.getGameTime();
         list.removeIf(Entity::isRemoved);

         for (RocketEntity r : List.copyOf(list)) {
            if (r.stepped < now) {
               try {
                  r.step(level);
               } catch (RuntimeException var7) {
                  LoggerFactory.getLogger(RocketEntity.class).warn("IVF rocket {} failed in flight and is taken away", r.getUUID(), var7);
                  r.discard();
               }
            }
         }

         if (list.isEmpty()) {
            FLYING.remove(level);
         }
      }
   }

   private static boolean loaded(ServerLevel level, Vec3 a, Vec3 b) {
      int x0 = Mth.floor(Math.min(a.x, b.x) - 2.0) >> 4;
      int x1 = Mth.floor(Math.max(a.x, b.x) + 2.0) >> 4;
      int z0 = Mth.floor(Math.min(a.z, b.z) - 2.0) >> 4;
      int z1 = Mth.floor(Math.max(a.z, b.z) + 2.0) >> 4;

      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            if (level.getChunkSource().getChunkNow(x, z) == null) {
               return false;
            }
         }
      }

      return true;
   }

   private void step(ServerLevel world) {
      this.stepped = world.getGameTime();
      LauncherSpec spec = this.spec();
      if (++this.age > spec.lifeTicks) {
         trace.accept("self-destruct at " + this.position());
         this.burst(this.position(), null);
      } else {
         if (spec.guidance == LauncherSpec.Guidance.AIR) {
            this.flares(world);
         }

         Vec3 v = this.steer(spec, this.getDeltaMovement(), this.age);
         this.setDeltaMovement(v);
         Vec3 start = this.position();
         Vec3 end = start.add(v);
         Entity target = this.target();
         if (this.decoyed && this.lastTarget != null && end.distanceTo(this.lastTarget) <= 3.5) {
            trace.accept("decoyed burst at " + end);
            this.burst(end, null);
         } else {
            if (spec.guidance == LauncherSpec.Guidance.AIR && target != null && target.isAlive()) {
               Vec3 c = target.getBoundingBox().getCenter();
               Vec3 d = end.subtract(start);
               double t = d.lengthSqr() < 1.0E-9 ? 0.0 : Mth.clamp(c.subtract(start).dot(d) / d.lengthSqr(), 0.0, 1.0);
               Vec3 p = start.add(d.scale(t));
               if (p.distanceTo(c) <= 3.5 + target.getBbWidth() / 2.0F) {
                  trace.accept("proximity " + p.distanceTo(c) + " at " + p);
                  this.burst(p, target);
                  return;
               }
            }

            double length = v.length();
            boolean land = loaded(world, start, end);
            double toArm = spec.armMetres - this.travelled;
            Vec3 armedFrom = start;
            if (toArm > 0.0 && land) {
               armedFrom = toArm >= length ? end : start.add(v.scale(toArm / length));
               if (this.dud(start, armedFrom)) {
                  return;
               }
            }

            if (toArm < length && land) {
               ivf.physics.math.Vec3 hit = MountedWeapons.handheldWarhead(
                  (ServerLevel)this.level(),
                  this,
                  this.shooter(),
                  ForgeGeometry.physics(armedFrom),
                  ForgeGeometry.physics(end),
                  ForgeGeometry.physics(v.scale(20.0)),
                  spec.projectile(this.ammo()),
                  spec.directDamage,
                  this.travelled
               );
               if (hit != null) {
                  trace.accept("warhead at " + ForgeGeometry.minecraft(hit) + " after " + (this.travelled + armedFrom.distanceTo(start)) + " m");
                  this.burst(ForgeGeometry.minecraft(hit), null);
                  return;
               }
            }

            this.travelled += length;
            this.setPos(end.x, end.y, end.z);
            this.face(v);
            if (!this.motor() && this.age > spec.ejectTicks()) {
               this.entityData.set(MOTOR, true);
            }
         }
      }
   }

   private void flares(ServerLevel level) {
      if (this.decoyed) {
         List<Vec3> near = this.lastTarget == null ? List.of() : LaunchedWeapons.freshFlares(level, this.lastTarget, 12.0, LaunchedWeapons.FLARE_LIFE);
         Vec3 best = null;

         for (Vec3 p : near) {
            if (best == null || p.distanceToSqr(this.lastTarget) < best.distanceToSqr(this.lastTarget)) {
               best = p;
            }
         }

         if (best != null) {
            this.lastTarget = best;
         }
      } else {
         Entity target = this.target();
         if (target != null && target.isAlive() && level.getGameTime() - this.flareRoll >= 10L) {
            Vec3 at = target.getBoundingBox().getCenter();
            Vec3 dir = this.getDeltaMovement().lengthSqr() < 1.0E-8 ? at.subtract(this.position()).normalize() : this.getDeltaMovement().normalize();
            Vec3 seen = null;

            for (Vec3 px : LaunchedWeapons.freshFlares(level, at, 30.0, 8)) {
               if (px.subtract(this.position()).normalize().dot(dir) > 0.5) {
                  seen = px;
                  break;
               }
            }

            if (seen != null) {
               this.flareRoll = level.getGameTime();
               if (!(this.random.nextFloat() >= 0.65F)) {
                  this.decoyed = true;
                  this.lastTarget = seen;
                  this.entityData.set(TARGET, -1);
                  trace.accept("decoyed by a flare at " + seen);
               }
            }
         }
      }
   }

   private void clientFly() {
      if (this.stopped && this.serverAt != null && this.serverAt.subtract(this.position()).dot(this.stopDir) > 1.5) {
         this.stopped = false;
         this.setPos(this.serverAt.x, this.serverAt.y, this.serverAt.z);
         this.serverAt = null;
      }

      Vec3 v = this.stopped ? Vec3.ZERO : this.steer(this.spec(), this.getDeltaMovement(), this.tickCount);
      Vec3 start = this.position();
      Vec3 end = start.add(v);
      if (!this.stopped && v.lengthSqr() > 1.0E-8) {
         HitResult hit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
         if (hit.getType() != Type.MISS) {
            end = hit.getLocation();
            this.stopped = true;
            this.stopDir = v.normalize();
         }
      }

      if (!this.stopped) {
         this.setDeltaMovement(v);
      }

      if (this.serverAt != null && !this.stopped) {
         Vec3 error = this.serverAt.subtract(end);
         end = error.lengthSqr() > 64.0 ? this.serverAt : end.add(error.scale(0.35));
         this.serverAt = null;
      }

      this.setPos(end.x, end.y, end.z);
      if (!this.stopped) {
         this.face(v);
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.serverAt = new Vec3(x, y, z);
   }

   public static double dropAt(LauncherSpec spec, double range) {
      double speed = spec.speed / 20.0;
      double dx = 99.0;
      double dy = 0.12;
      double n = Math.sqrt(dx * dx + dy * dy);
      double vx = speed * dx / n;
      double vy = speed * dy / n;
      double x = 1.0;
      double y = -0.12;

      for (int t = 0; t <= spec.lifeTicks; t++) {
         vy -= 0.024525;
         double nx = x + vx;
         double ny = y + vy;
         if (nx >= range) {
            double f = (range - x) / Math.max(1.0E-6, nx - x);
            return Math.atan2(-(y + (ny - y) * f), range);
         }

         x = nx;
         y = ny;
      }

      return Double.NaN;
   }

   private Vec3 steer(LauncherSpec spec, Vec3 v, int t) {
      if (spec.guidance == LauncherSpec.Guidance.NONE) {
         return v.add(0.0, -0.024525, 0.0).add(LauncherWind.push(this.level().getGameTime(), v, t));
      } else {
         double max = spec.speed / 20.0;
         double speed = v.length();
         if (t <= spec.ejectTicks()) {
            return v.add(0.0, spec == LauncherSpec.JAVELIN ? -0.045 : -0.02, 0.0).scale(0.97);
         } else {
            speed = Math.min(max, speed + max / (spec.guidance == LauncherSpec.Guidance.AIR ? 10.0 : 16.0));
            Entity target = this.target();
            if (target != null && target.isAlive()) {
               this.lastTarget = target.getBoundingBox().getCenter();
            }

            if (this.lastTarget == null) {
               return v.normalize().scale(speed);
            } else {
               Vec3 aim;
               if (spec.guidance == LauncherSpec.Guidance.TOP_ATTACK) {
                  Vec3 to = this.lastTarget.subtract(this.position());
                  double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
                  double climb = this.mode() == 1 ? Mth.clamp(horizontal * 0.06, 2.0, 12.0) : Mth.clamp(horizontal * 0.45, 60.0, 150.0);
                  double height = this.position().y - this.lastTarget.y;
                  double radius = speed / 0.5;
                  aim = horizontal > Math.max(10.0, height + radius)
                     ? new Vec3(this.lastTarget.x, this.lastTarget.y + climb, this.lastTarget.z)
                     : this.lastTarget;
               } else {
                  Vec3 tv = target == null
                     ? Vec3.ZERO
                     : (
                        this.level().isClientSide
                           ? target.getDeltaMovement()
                           : new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo)
                     );
                  double tgo = this.lastTarget.distanceTo(this.position()) / Math.max(1.0, speed);
                  aim = this.lastTarget.add(tv.scale(Math.min(tgo, 40.0)));
               }

               Vec3 want = aim.subtract(this.position());
               if (want.lengthSqr() < 1.0E-6) {
                  return v.normalize().scale(speed);
               } else {
                  double close = this.lastTarget.distanceTo(this.position());
                  double turn = (spec.guidance == LauncherSpec.Guidance.AIR ? 0.6 : 0.5) * (close < 20.0 ? 1.5 : 1.0);
                  return rotateToward(v.normalize(), want.normalize(), turn).scale(speed);
               }
            }
         }
      }
   }

   public static Vec3 rotateToward(Vec3 from, Vec3 to, double max) {
      double cos = Mth.clamp(from.dot(to), -1.0, 1.0);
      double angle = Math.acos(cos);
      if (!(angle <= max) && !(angle < 1.0E-6)) {
         Vec3 axis = from.cross(to);
         if (axis.lengthSqr() < 1.0E-12) {
            axis = Math.abs(from.y) < 0.9 ? from.cross(new Vec3(0.0, 1.0, 0.0)) : from.cross(new Vec3(1.0, 0.0, 0.0));
         }

         axis = axis.normalize();
         double s = Math.sin(max);
         double c = Math.cos(max);
         return from.scale(c).add(axis.cross(from).scale(s)).add(axis.scale(axis.dot(from) * (1.0 - c))).normalize();
      } else {
         return to;
      }
   }

   private boolean dud(Vec3 start, Vec3 end) {
      HitResult block = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
      Vec3 stop = block.getType() == Type.MISS ? end : block.getLocation();
      EntityHitResult entity = ProjectileUtil.getEntityHitResult(
         this.level(), this, start, stop, new AABB(start, stop).inflate(0.5), e -> e != this.shooter() && e.isPickable() && !e.isSpectator()
      );
      if (entity == null && block.getType() == Type.MISS) {
         return false;
      } else {
         if (entity != null) {
            entity.getEntity().hurt(this.damageSource(), 6.0F);
         }

         Vec3 p = entity != null ? entity.getLocation() : stop;
         trace.accept("dud on " + (entity != null ? entity.getEntity() : this.level().getBlockState(((BlockHitResult)block).getBlockPos())) + " at " + p);
         ((ServerLevel)this.level()).sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 8, 0.2, 0.2, 0.2, 0.02);
         this.level().playSound(null, p.x, p.y, p.z, (SoundEvent)LauncherRegistry.CLICK.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
         this.discard();
         return true;
      }
   }

   private DamageSource damageSource() {
      return this.level().damageSources().explosion(this, this.shooter());
   }

   private void burst(Vec3 p, Entity struck) {
      LauncherSpec spec = this.spec();
      float power = spec.blast(this.ammo());
      if (struck != null) {
         struck.invulnerableTime = 0;
         struck.hurt(this.damageSource(), spec.directDamage);
      }

      this.discard();
      ServerLevel world = (ServerLevel)this.level();
      boolean land = loaded(world, p, p);
      if (land) {
         HeBlockBlast.quiet(world, this, this.damageSource(), p.x, p.y, p.z, power, ExplosionInteraction.TNT);
      }

      Vec3 dir = this.getDeltaMovement().lengthSqr() < 1.0E-8 ? new Vec3(0.0, -1.0, 0.0) : this.getDeltaMovement().normalize();
      BlockState state = land ? world.getBlockState(BlockPos.containing(p.add(dir.scale(0.3)))) : Blocks.AIR.defaultBlockState();
      int hit = !state.isAir() ? 0 : (struck != null ? 1 : 3);
      LauncherNetwork.Burst seen = new LauncherNetwork.Burst(
         "launcher_ammo_" + spec.qmpRound(this.ammo()),
         p.x,
         p.y,
         p.z,
         (float)dir.x,
         (float)dir.y,
         (float)dir.z,
         net.minecraft.world.level.block.Block.getId(state),
         hit,
         spec.guidance == LauncherSpec.Guidance.TOP_ATTACK
      );
      LauncherNetwork.CHANNEL
         .send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x, p.y, p.z, 320.0, this.level().dimension())), seen);
      if (this.shooter() instanceof ServerPlayer gunner && gunner.level() == world && gunner.position().distanceToSqr(p) > 102400.0) {
         LauncherNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> gunner), seen);
      }

      this.level()
         .playSound(
            null,
            p.x,
            p.y,
            p.z,
            (SoundEvent)LauncherRegistry.BOOM.get(),
            SoundSource.BLOCKS,
            4.0F,
            0.9F + this.random.nextFloat() * 0.2F
         );
      this.level()
         .playSound(
            null,
            p.x,
            p.y,
            p.z,
            (SoundEvent)LauncherRegistry.BOOM_FAR.get(),
            SoundSource.BLOCKS,
            16.0F,
            0.9F + this.random.nextFloat() * 0.2F
         );
   }

   private void trail() {
      Vec3 v = this.getDeltaMovement();
      double length = v.length();
      if (!(length < 1.0E-4)) {
         if (this.firstSeen == null) {
            this.firstSeen = new Vec3(this.xo, this.yo, this.zo);
         }

         Vec3 back = v.normalize().scale(-0.6);
         int n = Mth.clamp((int)(length * 1.5), 1, 24);
         boolean motor = this.motor();

         for (int i = 0; i < n; i++) {
            double f = (double)i / n;
            double x = Mth.lerp(f, this.xo, this.getX()) + back.x;
            double y = Mth.lerp(f, this.yo, this.getY()) + back.y;
            double z = Mth.lerp(f, this.zo, this.getZ()) + back.z;
            if (!(this.firstSeen.distanceToSqr(x, y, z) < 16.0)) {
               if (motor) {
                  if (i == 0) {
                     this.level().addParticle(ParticleTypes.FLAME, x - back.x * 0.4, y - back.y * 0.4, z - back.z * 0.4, 0.0, 0.0, 0.0);
                  }
               } else if (i == 0) {
                  this.level().addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
               }
            }
         }
      }
   }

   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 262144.0;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
