package ivf.forge.aircraft;

import ivf.aircraft.Su25Points;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.damage.Breakup;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.damage.Tumble;
import ivf.aircraft.escape.AcesIIEjection;
import ivf.aircraft.escape.K36Ejection;
import ivf.aircraft.escape.SeatFlight;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Quaternionf;

public final class Su25Debris extends Su25FreeBody {
   private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Su25Debris.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Quaternionf> ROTATION = SynchedEntityData.defineId(Su25Debris.class, EntityDataSerializers.QUATERNION);
   private static final EntityDataAccessor<Byte> SOOT = SynchedEntityData.defineId(Su25Debris.class, EntityDataSerializers.BYTE);
   private static final Vec3 JETTISON = new Vec3(0.0, 7.0, -1.0);
   private static final Vec3 CANOPY_SPIN = new Vec3(-2.5, 0.4, 0.0);
   public static final int FLYING = 1200;
   public static final int RESTING = 12000;
   public static final int WRECKAGE = 6000;
   public static final int MOST = 64;
   private static final Map<Level, ArrayDeque<Su25Debris>> LYING = new WeakHashMap<>();
   private Vec3 velocity = Vec3.ZERO;
   private Vec3 spin = Vec3.ZERO;
   private Quat rotation = Quat.IDENTITY;
   private int age;
   private int rest = -1;
   private Tumble tumble;
   private boolean wreckage;
   private double soot;
   private Su25Debris.Blocks blocks;

   public Su25Debris(EntityType<? extends Su25Debris> type, Level level) {
      super(type, level);
   }

   static void canopy(Su25Entity aircraft, BodyState root) {
      Vec3 c = root.worldPoint(Su25Debris.Kind.CANOPY.center);
      Vec3 v = root.linearVelocity().add(root.angularVelocity().cross(c.subtract(root.centerOfMass())));
      spawn(
         aircraft,
         Su25Debris.Kind.CANOPY,
         c.add(v.multiply(0.05)),
         v.add(root.rotation().rotate(JETTISON)),
         root.rotation(),
         root.rotation().rotate(CANOPY_SPIN)
      );
   }

   static void seat(Su25Ejection ejection, SeatFlight flight) {
      boolean aces = flight instanceof AcesIIEjection;
      Su25Debris.Kind kind = aces ? Su25Debris.Kind.F16_SEAT : Su25Debris.Kind.SEAT;
      Quat q = flight.attitude();
      Vec3 c = flight.position().add(q.rotate(kind.center.subtract(aces ? F16Points.SEAT : Su25Points.SEAT)));
      Vec3 v = flight.phase() == K36Ejection.Phase.LANDED ? Vec3.ZERO : flight.velocity().add(q.rotate(new Vec3(0.0, -1.5, -1.5)));
      if (aces) {
         spawn(ejection.level(), ejection.aircraftId, kind, c, v, q, q.rotate(new Vec3(1.2, 0.0, 0.4)));
      } else {
         spawn(ejection.level().getEntity(ejection.aircraftId) instanceof Su25Entity a ? a : null, kind, c, v, q, q.rotate(new Vec3(1.2, 0.0, 0.4)));
      }
   }

   public static void f16Canopy(Entity aircraft, BodyState root) {
      Su25Debris.Kind kind = Su25Debris.Kind.F16_CANOPY;
      Vec3 c = root.worldPoint(kind.center);
      Vec3 v = root.linearVelocity().add(root.angularVelocity().cross(c.subtract(root.centerOfMass())));
      spawn(
         aircraft.level(),
         aircraft.getId(),
         kind,
         c.add(v.multiply(0.05)),
         v.add(root.rotation().rotate(new Vec3(0.0, 12.0, -3.0))),
         root.rotation(),
         root.rotation().rotate(new Vec3(-3.0, 0.3, 0.0))
      );
   }

   private static void spawn(Su25Entity aircraft, Su25Debris.Kind kind, Vec3 at, Vec3 velocity, Quat rotation, Vec3 spin) {
      if (aircraft != null) {
         spawn(aircraft.level(), aircraft.getId(), kind, at, velocity, rotation, spin);
      }
   }

   private static void spawn(Level level, int aircraftId, Su25Debris.Kind kind, Vec3 at, Vec3 velocity, Quat rotation, Vec3 spin) {
      spawn(level, aircraftId, kind, at, velocity, rotation, spin, false, 0.0);
   }

   private static void spawn(Level level, int aircraftId, Su25Debris.Kind kind, Vec3 at, Vec3 velocity, Quat rotation, Vec3 spin, boolean wreckage, double soot) {
      if (level != null) {
         Su25Debris e = (Su25Debris)((EntityType)Su25Escape.DEBRIS.get()).create(level);
         if (e != null) {
            e.aircraftId = aircraftId;
            e.entityData.set(KIND, (byte)kind.ordinal());
            e.refreshDimensions();
            e.velocity = velocity;
            e.rotation = rotation;
            e.spin = spin;
            e.wreckage = wreckage;
            e.soot = soot;
            e.entityData.set(SOOT, (byte)Charring.level(soot));
            e.publish(at, velocity);
            e.entityData.set(ROTATION, joml(rotation));
            level.addFreshEntity(e);
         }
      }
   }

   public static void wreckage(AircraftEntity aircraft, Su25Debris.Kind kind, Vec3 at, Quat rotation, Breakup.Motion motion, double soot) {
      spawn(aircraft.level(), aircraft.getId(), kind, at, motion.velocity(), rotation, motion.spin(), true, Math.max(0.01, soot));
   }

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (this.wreckage && this.level() instanceof ServerLevel server) {
         ArrayDeque<Su25Debris> lying = LYING.computeIfAbsent(server, k -> new ArrayDeque<>());
         lying.removeIf(Entity::isRemoved);
         lying.addLast(this);

         while (lying.size() > 64) {
            Su25Debris old = lying.pollFirst();
            server.getServer().tell(new TickTask(server.getServer().getTickCount(), () -> {
               if (!old.isRemoved()) {
                  old.discard();
               }
            }));
         }
      }
   }

   @Override
   protected void define() {
      this.entityData.define(KIND, (byte)0);
      this.entityData.define(ROTATION, new Quaternionf());
      this.entityData.define(SOOT, (byte)0);
   }

   public int soot() {
      return (Byte)this.entityData.get(SOOT);
   }

   @Override
   protected VehiclePoseBuffer timeline() {
      return this.soot() > 0 && this.level().getEntity(this.aircraftId) instanceof AircraftEntity a && !a.isRemoved() ? a.timeline() : super.timeline();
   }

   @Override
   protected double reach() {
      Vec3 h = this.kind().half;
      return Math.max(3.0, h.length() + 0.5);
   }

   public Su25Debris.Kind kind() {
      return Su25Debris.Kind.values()[Math.max(0, Math.min(Su25Debris.Kind.values().length - 1, (Byte)this.entityData.get(KIND)))];
   }

   @Override
   protected Quat shownRotation() {
      return quat((Quaternionf)this.entityData.get(ROTATION));
   }

   public int resting() {
      return this.rest;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return this.kind() == Su25Debris.Kind.CANOPY
         ? EntityDimensions.fixed(1.4F, 0.9F)
         : (
            this.kind() == Su25Debris.Kind.F16_CANOPY
               ? EntityDimensions.fixed(1.3F, 1.0F)
               : (
                  this.kind().broken()
                     ? EntityDimensions.fixed(
                        (float)Math.min(2.4, 2.0 * Math.max(this.kind().half.x(), this.kind().half.z())),
                        (float)Math.min(1.6, Math.max(0.4, 2.0 * this.kind().half.y()))
                     )
                     : EntityDimensions.fixed(0.9F, 1.3F)
               )
         );
   }

   protected AABB makeBoundingBox() {
      EntityDimensions d = this.getDimensions(this.getPose());
      return d.makeBoundingBox(this.position()).move(0.0, -d.height / 2.0F, 0.0);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (KIND.equals(key)) {
         this.refreshDimensions();
      }
   }

   @Override
   public boolean isPickable() {
      return !this.isRemoved();
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (this.level().isClientSide || this.isRemoved() || !(source.getEntity() instanceof Player player && source.getDirectEntity() == player)) {
         return false;
      } else if (player.isShiftKeyDown() && VehicleRegistry.isWrench(player.getMainHandItem())) {
         Su25Escape.LOG
            .info(
               "SU25 {} cleared away by {} after {} s on the ground",
               new Object[]{this.kind(), player.getGameProfile().getName(), this.rest < 0 ? 0 : this.rest / 20}
            );
         this.discard();
         return true;
      } else {
         player.displayClientMessage(Component.translatable("message.ivf_su25.debris"), true);
         return false;
      }
   }

   @Override
   protected void serverTick() {
      this.age++;
      if (this.wreckage && this.soot < 1.0) {
         this.soot = Charring.step(this.soot, Charring.Heat.BLAZE, 0.05);
         byte level = (byte)Charring.level(this.soot);
         if ((Byte)this.entityData.get(SOOT) != level) {
            this.entityData.set(SOOT, level);
         }
      }

      if (this.rest >= 0) {
         if (++this.rest > (this.wreckage ? 6000 : 12000)) {
            this.discard();
            return;
         }

         if ((this.rest + this.getId()) % 20 != 0
            || Surface.chunk(this.level(), this.getBlockX(), this.getBlockZ()) == null
            || this.tumble().supported(this.blocks, 0.3)) {
            return;
         }

         this.rest = -1;
         this.age = 0;
         this.tumble.wake();
      }

      if (this.age <= 1200 && !(this.getY() < this.level().getMinBuildHeight() - 32)) {
         Tumble t = this.tumble();
         if (!this.level().getFluidState(this.blockPosition()).isEmpty()) {
            t.slow(0.12);
         }

         t.tick(0.05, this.blocks);
         this.velocity = t.velocity();
         this.rotation = t.rotation();
         this.spin = t.spin();
         if (t.asleep()) {
            this.rest = 0;
            Su25Escape.LOG.info("SU25 {} came to rest after {} s", this.kind(), this.age / 20);
         }

         this.publish(t.position(), this.velocity);
         this.entityData.set(ROTATION, joml(this.rotation));
      } else {
         this.discard();
      }
   }

   private Tumble tumble() {
      if (this.tumble == null) {
         Su25Debris.Kind k = this.kind();
         this.tumble = new Tumble(k.mass, k.half, k.drag);
         this.tumble.place(this.point(), this.rotation, this.velocity, this.spin);
         if (this.rest >= 0) {
            this.tumble.sleep();
         }

         this.blocks = new Su25Debris.Blocks(this.level());
      }

      return this.tumble;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putByte("Kind", (Byte)this.entityData.get(KIND));
      put(tag, "V", this.velocity);
      put(tag, "W", this.spin);
      put(tag, "Q", this.rotation);
      tag.putInt("Rest", this.rest);
      tag.putInt("Age", this.age);
      if (this.wreckage) {
         tag.putBoolean("Wreckage", true);
         tag.putDouble("Soot", this.soot);
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(KIND, tag.getByte("Kind"));
      this.velocity = vec(tag, "V");
      this.spin = vec(tag, "W");
      this.rotation = quat(tag, "Q");
      this.rest = tag.getInt("Rest");
      this.age = tag.getInt("Age");
      this.entityData.set(ROTATION, joml(this.rotation));
      this.refreshDimensions();
      this.wreckage = tag.getBoolean("Wreckage");
      this.soot = Math.max(0.0, Math.min(1.0, tag.getDouble("Soot")));
      this.entityData.set(SOOT, (byte)Charring.level(this.soot));
   }

   private record Blocks(Level level) implements Tumble.Ground {
      private BlockHitResult clip(double x, double y, double z, double tx, double ty, double tz) {
         return this.level
            .clip(
               new ClipContext(new net.minecraft.world.phys.Vec3(x, y, z), new net.minecraft.world.phys.Vec3(tx, ty, tz), Block.COLLIDER, Fluid.NONE, null)
            );
      }

      private boolean loaded(double x, double z) {
         return Surface.chunk(this.level, (int)Math.floor(x), (int)Math.floor(z)) != null;
      }

      @Override
      public double top(double x, double z, double from, double to) {
         if (from > to && this.loaded(x, z)) {
            BlockHitResult hit = this.clip(x, from, z, x, to, z);
            return hit.getType() != Type.BLOCK ? Double.NaN : (hit.isInside() ? Double.POSITIVE_INFINITY : hit.getLocation().y);
         } else {
            return Double.NaN;
         }
      }

      @Override
      public Tumble.Wall wall(double x, double y, double z, double dx, double dz) {
         if (this.loaded(x, z) && this.loaded(x + dx, z + dz)) {
            BlockHitResult hit = this.clip(x, y, z, x + dx, y, z + dz);
            Direction face = hit.getDirection();
            if (hit.getType() == Type.BLOCK && !hit.isInside() && !face.getAxis().isVertical()) {
               double length = Math.hypot(dx, dz);
               return new Tumble.Wall(
                  length < 1.0E-9 ? 0.0 : Math.hypot(hit.getLocation().x - x, hit.getLocation().z - z) / length, face.getStepX(), face.getStepZ()
               );
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public static enum Kind {
      CANOPY(new Vec3(0.0, 1.93, 3.83), new Vec3(0.6, 0.42, 0.82), 60.0, 1.2),
      SEAT(new Vec3(0.0, 1.45, 3.55), new Vec3(0.3, 0.6, 0.35), 100.0, 0.6),
      F16_CANOPY(new Vec3(0.0, 3.287, 6.372), new Vec3(0.58, 0.4, 1.5), 110.0, 1.8),
      F16_SEAT(new Vec3(0.0, 2.905, 6.266), new Vec3(0.3, 0.65, 0.42), 67.5, 0.6),
      SU25_NOSE(new Vec3(0.0, 0.67, 7.67), new Vec3(0.5, 0.6, 1.6), 320.0, 0.9),
      SU25_ENGINE_LEFT(new Vec3(1.0, 1.25, -3.85), new Vec3(0.5, 0.6, 1.5), 990.0, 1.0),
      SU25_ENGINE_RIGHT(new Vec3(-1.0, 1.25, -3.85), new Vec3(0.5, 0.6, 1.5), 990.0, 1.0),
      F16_NOSE(new Vec3(0.0, 2.45, 9.5), new Vec3(0.5, 0.42, 1.6), 280.0, 0.8),
      F16_NOZZLE(new Vec3(0.0, 2.43, -5.71), new Vec3(0.62, 0.62, 0.5), 350.0, 1.0),
      MI8_BLADE(Vec3.ZERO, new Vec3(0.26, 0.06, 3.4), 75.0, 1.7),
      MI8_TAIL_ROTOR(new Vec3(0.71, 5.06, -16.72), new Vec3(0.22, 1.8, 1.8), 110.0, 1.4),
      MI8_DOOR_LEFT(new Vec3(0.81, 1.53, -4.9), new Vec3(0.5, 1.0, 1.4), 70.0, 1.9),
      MI8_DOOR_RIGHT(new Vec3(-0.81, 1.53, -4.9), new Vec3(0.5, 1.0, 1.4), 70.0, 1.9),
      MI8_TANK_LEFT(new Vec3(1.9, 1.23, -1.2), new Vec3(0.38, 0.53, 2.26), 90.0, 1.5),
      MI8_TANK_RIGHT(new Vec3(-1.86, 1.28, -0.45), new Vec3(0.42, 0.56, 2.9), 110.0, 1.8),
      AH1Z_BLADE(Vec3.ZERO, new Vec3(0.32, 0.06, 2.9), 60.0, 1.6),
      AH1Z_TAIL_ROTOR(new Vec3(0.59, 3.96, -12.07), new Vec3(0.2, 1.8, 1.8), 55.0, 1.1),
      AH1Z_DOOR_FRONT(new Vec3(0.46, 2.75, 4.05), new Vec3(0.14, 0.58, 0.76), 30.0, 0.9),
      AH1Z_DOOR_REAR(new Vec3(-0.45, 2.95, 2.42), new Vec3(0.14, 0.54, 1.0), 30.0, 0.9),
      AH1Z_GUN(Ah1zPoints.TURRET.add(new Vec3(0.0, 0.05, 0.6)), new Vec3(0.3, 0.25, 1.0), 130.0, 0.5);

      public final Vec3 center;
      public final Vec3 half;
      public final double mass;
      public final double drag;

      private Kind(Vec3 center, Vec3 half, double mass, double drag) {
         this.center = center;
         this.half = half;
         this.mass = mass;
         this.drag = drag;
      }

      public boolean broken() {
         return this.ordinal() > F16_SEAT.ordinal();
      }

      public int bit() {
         return this.broken() ? 1 << this.ordinal() - 4 : 0;
      }

      public double area() {
         return this.drag / 1.1;
      }

      public boolean f16() {
         return this == F16_CANOPY || this == F16_SEAT;
      }

      public String object() {
         return this != CANOPY && this != F16_CANOPY ? "seat" : "canopy";
      }
   }
}
