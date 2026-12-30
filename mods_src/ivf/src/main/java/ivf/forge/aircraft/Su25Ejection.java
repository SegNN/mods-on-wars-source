package ivf.forge.aircraft;

import ivf.aircraft.Su25Points;
import ivf.aircraft.escape.AcesIIEjection;
import ivf.aircraft.escape.K36Ejection;
import ivf.aircraft.escape.SeatFlight;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Locale;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Su25Ejection extends Su25FreeBody {
   private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Float> DEPLOY = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Quaternionf> ATTITUDE = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.QUATERNION);
   private static final EntityDataAccessor<Vector3f> AXIS = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Vector3f> TRIM = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.VECTOR3);
   private static final EntityDataAccessor<Float> LOAD = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.FLOAT);
   public static final double HIPS = 0.7;
   public static final double SAFE_SPEED = 7.0;
   public static final double WATER_SPEED = 15.0;
   public static final double DAMAGE_PER_SPEED = 2.5;
   private static final DoubleUnaryOperator AIR = K36Ejection.air(63.0);
   private SeatFlight flight;
   private UUID pilot;
   private static final EntityDataAccessor<Byte> SEAT = SynchedEntityData.defineId(Su25Ejection.class, EntityDataSerializers.BYTE);
   public static final int K36 = 0;
   public static final int ACES_II = 1;
   private boolean releasing;
   private Vec3 touchdown;
   private Su25Escape.Risers hands;
   private long handsTick;
   private static final int RISERS_HELD = 10;

   public int seat() {
      return (Byte)this.entityData.get(SEAT);
   }

   public Su25Ejection(EntityType<? extends Su25Ejection> type, Level level) {
      super(type, level);
   }

   static Su25Ejection start(Su25Entity aircraft, Entity pilot) {
      Su25Ejection e = (Su25Ejection)((EntityType)Su25Escape.EJECTION.get()).create(aircraft.level());
      if (e == null) {
         return null;
      } else {
         BodyState root = aircraft.assembly().owner().physics().state(aircraft.assembly().fuselage());
         Vec3 seat = root.worldPoint(Su25Points.SEAT);
         e.aircraftId = aircraft.getId();
         e.pilot = pilot.getUUID();
         e.flight = new K36Ejection(seat, root.rotation());
         e.publish(seat, root.linearVelocity());
         e.setYRot(aircraft.getYRot());
         e.sync();
         aircraft.level().addFreshEntity(e);
         return e;
      }
   }

   public static Su25Ejection launched(Entity pilot, Vec3 seat, Vec3 velocity, Quat attitude) {
      Su25Ejection e = (Su25Ejection)((EntityType)Su25Escape.EJECTION.get()).create(pilot.level());
      if (e == null) {
         return null;
      } else {
         e.aircraftId = -1;
         e.pilot = pilot.getUUID();
         e.flight = new K36Ejection(K36Ejection.Phase.SEAT, 0.4928571428571428, seat, velocity, attitude, attitude.rotate(Vec3.Y), 0.0, 0.0);
         return e.board(pilot);
      }
   }

   public static Su25Ejection launchedAcesII(Entity pilot, Entity aircraft, AcesIIEjection flight) {
      Su25Ejection e = (Su25Ejection)((EntityType)Su25Escape.EJECTION.get()).create(pilot.level());
      if (e == null) {
         return null;
      } else {
         e.aircraftId = aircraft == null ? -1 : aircraft.getId();
         e.pilot = pilot.getUUID();
         e.flight = flight;
         e.entityData.set(SEAT, (byte)1);
         return e.board(pilot);
      }
   }

   private Su25Ejection board(Entity pilot) {
      this.publish(this.flight.position(), this.flight.velocity());
      Vec3 forward = this.flight.attitude().rotate(Vec3.Z);
      this.setYRot((float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z()))));
      this.sync();
      pilot.level().addFreshEntity(this);
      pilot.stopRiding();
      if (!pilot.startRiding(this, true)) {
         this.discard();
         return null;
      } else {
         return this;
      }
   }

   public SeatFlight seatFlight() {
      return this.flight;
   }

   @Override
   protected void define() {
      this.entityData.define(SEAT, (byte)0);
      this.entityData.define(PHASE, (byte)0);
      this.entityData.define(DEPLOY, 0.0F);
      this.entityData.define(ATTITUDE, new Quaternionf());
      this.entityData.define(AXIS, new Vector3f(0.0F, 1.0F, 0.0F));
      this.entityData.define(TRIM, new Vector3f());
      this.entityData.define(LOAD, 0.0F);
   }

   public K36Ejection.Phase phase() {
      return K36Ejection.Phase.values()[Math.max(0, Math.min(K36Ejection.Phase.values().length - 1, (Byte)this.entityData.get(PHASE)))];
   }

   @Override
   protected Quat shownRotation() {
      return quat((Quaternionf)this.entityData.get(ATTITUDE));
   }

   @Override
   protected float shownDeploy() {
      return (Float)this.entityData.get(DEPLOY);
   }

   @Override
   protected Vec3 shownAxis() {
      Vector3f a = (Vector3f)this.entityData.get(AXIS);
      return new Vec3(a.x(), a.y(), a.z());
   }

   @Override
   protected int shownPhase() {
      return (Byte)this.entityData.get(PHASE);
   }

   @Override
   protected double reach() {
      return 14.0;
   }

   public K36Ejection flight() {
      return this.flight instanceof K36Ejection k ? k : null;
   }

   public UUID pilotId() {
      return this.pilot;
   }

   public Vec3 trim() {
      Vector3f t = (Vector3f)this.entityData.get(TRIM);
      return new Vec3(t.x(), 0.0, t.z());
   }

   public float turn() {
      return ((Vector3f)this.entityData.get(TRIM)).y();
   }

   public float load() {
      return (Float)this.entityData.get(LOAD);
   }

   void risers(Player person, Su25Escape.Risers input) {
      if (person.getVehicle() == this
         && this.holds(person)
         && (this.hands == null || input.sequence() > this.hands.sequence())
         && Float.isFinite(input.fore() + input.right() + input.yaw())) {
         this.hands = input;
         this.handsTick = this.level().getGameTime();
      }
   }

   private void sync() {
      this.entityData.set(PHASE, (byte)this.flight.phase().ordinal());
      this.entityData
         .set(
            DEPLOY,
            (float)(
               this.flight.phase() != K36Ejection.Phase.CANOPY && this.flight.phase() != K36Ejection.Phase.LANDED
                  ? this.flight.stretch()
                  : 1.0 + this.flight.inflation()
            )
         );
      this.entityData.set(ATTITUDE, joml(this.flight.attitude()));
      Vec3 a = this.flight.axis().multiply(this.flight.phase() == K36Ejection.Phase.CANOPY ? Math.max(0.1, Math.min(1.0, this.flight.reach())) : 1.0);
      this.entityData.set(AXIS, new Vector3f((float)a.x(), (float)a.y(), (float)a.z()));
      Vec3 trim = this.flight.trim();
      this.entityData.set(TRIM, new Vector3f((float)trim.x(), (float)Math.toDegrees(this.flight.turnRate() * 0.05), (float)trim.z()));
      this.entityData
         .set(
            LOAD,
            (float)(
               this.flight.phase() == K36Ejection.Phase.ARMED
                  ? 0.0
                  : (this.flight.phase() == K36Ejection.Phase.RAILS ? 10.993218887183698 : this.flight.load())
            )
         );
      this.entityData.set(SEAT, (byte)(this.flight instanceof AcesIIEjection ? 1 : 0));
   }

   @Override
   protected void afterClientTick() {
      Su25FreeBody.Sample s = this.sample(this.shownTick(1.0));
      if (s != null && s.phase() == K36Ejection.Phase.ARMED.ordinal() && this.level().getEntity(this.aircraftId) instanceof Su25Entity a && !a.isRemoved()) {
         BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
         if (root != null) {
            Vec3 v = root.linearVelocity();
            double speed = v.length();
            if (!(speed < 5.0)) {
               double ahead = s.position().subtract(root.worldPoint(Su25Points.SEAT)).dot(v) / speed;
               this.calibrate(this.calibration() + 0.7 * ahead / speed);
            }
         }
      }
   }

   private Entity rider() {
      for (Entity p : this.getPassengers()) {
         if (p.getUUID().equals(this.pilot)) {
            return p;
         }
      }

      return null;
   }

   @Override
   protected void serverTick() {
      if (this.flight == null) {
         this.discard();
      } else {
         if (this.flight.phase().ordinal() <= K36Ejection.Phase.RAILS.ordinal()) {
            if (!(this.flight instanceof K36Ejection) || !this.attachedTick()) {
               return;
            }
         } else if (!this.freeTick()) {
            return;
         }

         this.publish(this.flight.position(), this.flight.velocity());
         this.sync();
         Vec3 forward = this.flight.attitude().rotate(Vec3.Z);
         this.setYRot((float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z()))));
      }
   }

   private boolean attachedTick() {
      K36Ejection flight = (K36Ejection)this.flight;
      Su25Entity aircraft = this.level().getEntity(this.aircraftId) instanceof Su25Entity a && !a.isRemoved() ? a : null;
      if (aircraft == null) {
         if (flight.phase() == K36Ejection.Phase.ARMED) {
            this.discard();
            return false;
         } else {
            flight.leaveRails(flight.position(), flight.velocity(), flight.attitude());
            return true;
         }
      } else {
         BodyState root = aircraft.assembly().owner().physics().state(aircraft.assembly().fuselage());
         Vec3 seat = root.worldPoint(Su25Points.SEAT);
         Vec3 v = root.linearVelocity().add(root.angularVelocity().cross(seat.subtract(root.centerOfMass())));
         Vec3 at = seat.add(v.multiply(0.05));
         Vec3 rails = root.rotation().rotate(K36Ejection.railAxis());
         double since = flight.time() + 0.05 - 0.35;
         K36Ejection.Phase was = flight.phase();
         if (flight.attached(0.05, at.add(rails.multiply(K36Ejection.railTravel(since))), v.add(rails.multiply(K36Ejection.railSpeed(since))), root.rotation())
            )
          {
            aircraft.ejection(1);
            aircraft.jettison("kabina");
            Su25Debris.canopy(aircraft, root);
         }

         if (was == K36Ejection.Phase.ARMED && flight.phase() == K36Ejection.Phase.RAILS) {
            Player person = this.level().getPlayerByUUID(this.pilot);
            if (person == null || person.getVehicle() != aircraft) {
               this.discard();
               return false;
            }

            aircraft.ejection(2);
            person.stopRiding();
            if (!person.startRiding(this, true)) {
               this.discard();
               return false;
            }

            Su25Escape.LOG
               .info(
                  "SU25 {} ejection: seat fired at ({}, {}, {}) {} m/s",
                  new Object[]{aircraft.physicsId(), Math.round(at.x()), Math.round(at.y()), Math.round(at.z()), Math.round(v.length())}
               );
         }

         if (flight.strokeDone()) {
            flight.leaveRails(flight.position(), flight.velocity(), root.rotation());
         }

         return true;
      }
   }

   private boolean freeTick() {
      K36Ejection.Phase before = this.flight.phase();
      Vec3 from = this.flight.position();
      if (this.hands != null && this.level().getGameTime() - this.handsTick <= 10L) {
         double yaw = Math.toRadians(this.hands.yaw());
         this.flight.risers(this.hands.fore(), this.hands.right(), new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw)));
      } else {
         this.flight.risers(0.0, 0.0, null);
      }

      this.flight.step(0.05, AIR);
      if (before == K36Ejection.Phase.SEAT
         && (this.flight.phase() == K36Ejection.Phase.MAN || this.flight instanceof AcesIIEjection && this.flight.phase() == K36Ejection.Phase.CANOPY)) {
         Su25Debris.seat(this, this.flight);
         Su25Escape.LOG
            .info(
               "SU25 ejection: pilot separated at {} m/s, {} s",
               Math.round(this.flight.velocity().length()),
               String.format(Locale.ROOT, "%.2f", this.flight.time())
            );
      }

      if (this.flight.phase() == K36Ejection.Phase.LANDED) {
         if (this.flight.collapsed()) {
            this.discard();
            return false;
         } else {
            return true;
         }
      } else {
         Entity person = this.rider();
         if (person == null) {
            this.discard();
            return false;
         } else {
            this.contact(person, from, this.flight.position());
            return true;
         }
      }
   }

   private void contact(Entity person, Vec3 from, Vec3 to) {
      Vec3 feet = new Vec3(0.0, -0.7, 0.0);
      Vec3 a = from.add(feet);
      Vec3 b = to.add(feet);
      BlockHitResult hit = this.level()
         .clip(
            new ClipContext(
               new net.minecraft.world.phys.Vec3(a.x(), a.y(), a.z()), new net.minecraft.world.phys.Vec3(b.x(), b.y(), b.z()), Block.COLLIDER, Fluid.ANY, this
            )
         );
      if (hit.getType() == Type.BLOCK) {
         Vec3i n = hit.getDirection().getNormal();
         Vec3 normal = new Vec3(n.getX(), n.getY(), n.getZ());
         Vec3 v = this.flight.velocity();
         double into = Math.max(0.0, -v.dot(normal));
         Vec3 at = new Vec3(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z).add(normal.multiply(0.01));
         boolean water = !this.level().getFluidState(hit.getBlockPos()).isEmpty();
         if (normal.y() < 0.7 && !water && this.flight.phase() == K36Ejection.Phase.CANOPY && this.flight.inflation() > 0.5) {
            this.hurt(person, into, false, true);
            this.flight.slide(at.subtract(feet).add(normal.multiply(0.3)), v.add(normal.multiply(into)));
         } else {
            Su25Escape.LOG
               .info(
                  "SU25 ejection: {} at {} m/s into the {} ({} phase, canopy {})",
                  new Object[]{
                     water ? "splashdown" : "touchdown",
                     String.format(Locale.ROOT, "%.1f", into),
                     hit.getDirection(),
                     this.flight.phase(),
                     String.format(Locale.ROOT, "%.2f", this.flight.inflation())
                  }
               );
            if (this.flight.phase() == K36Ejection.Phase.SEAT) {
               Su25Debris.seat(this, this.flight);
            }

            this.touchdown = at;
            this.flight.land(at.subtract(feet));
            this.releasing = true;

            try {
               person.stopRiding();
            } finally {
               this.releasing = false;
            }

            person.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            person.fallDistance = 0.0F;
            person.hurtMarked = true;
            this.hurt(person, into, water, normal.y() < 0.7);
         }
      }
   }

   private void hurt(Entity person, double speed, boolean water, boolean wall) {
      double over = speed - (water ? 15.0 : 7.0);
      if (!(over <= 0.0)) {
         DamageSources sources = this.level().damageSources();
         person.hurt(wall ? sources.flyIntoWall() : sources.fall(), (float)(over * 2.5));
      }
   }

   boolean releasing() {
      return this.releasing;
   }

   boolean holds(Entity person) {
      return person.getUUID().equals(this.pilot) && (this.flight == null || this.flight.phase() != K36Ejection.Phase.LANDED);
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().isEmpty();
   }

   public boolean shouldRiderSit() {
      return this.shown(0.0).phase() <= K36Ejection.Phase.SEAT.ordinal();
   }

   public static Vec3 feet(Su25FreeBody.Sample s) {
      return s.position().add(s.rotation().rotate(new Vec3(0.0, s.phase() <= K36Ejection.Phase.SEAT.ordinal() ? -0.67 : -0.7, 0.0)));
   }

   public Su25FreeBody.Sample shown(double partial) {
      if (!this.level().isClientSide) {
         return this.flight == null
            ? new Su25FreeBody.Sample(this.tickCount, this.point(), Quat.IDENTITY, 0.0F, Vec3.Y, 0)
            : new Su25FreeBody.Sample(this.tickCount, this.flight.position(), this.flight.attitude(), 0.0F, this.flight.axis(), this.flight.phase().ordinal());
      } else {
         Su25FreeBody.Sample s = this.sample(this.shownTick(partial));
         return s != null
            ? s
            : new Su25FreeBody.Sample(this.tickCount, this.point(), this.shownRotation(), this.shownDeploy(), this.shownAxis(), this.shownPhase());
      }
   }

   protected void positionRider(Entity passenger, MoveFunction move) {
      Vec3 feet = feet(this.shown(1.0));
      move.accept(passenger, feet.x(), feet.y(), feet.z());
      passenger.fallDistance = 0.0F;
      float turn = this.turn();
      if (this.level().isClientSide && turn != 0.0F && passenger instanceof Player p && p.isLocalPlayer()) {
         p.setYRot(p.getYRot() - turn);
         p.setYHeadRot(p.getYHeadRot() - turn);
      }
   }

   public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      if (this.touchdown != null) {
         AABB box = passenger.getBoundingBox()
            .move(this.touchdown.x() - passenger.getX(), this.touchdown.y() - passenger.getY(), this.touchdown.z() - passenger.getZ());
         if (this.level().noCollision(passenger, box)) {
            return new net.minecraft.world.phys.Vec3(this.touchdown.x(), this.touchdown.y(), this.touchdown.z());
         }
      }

      return super.getDismountLocationForPassenger(passenger);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.flight != null && this.flight.phase().ordinal() >= K36Ejection.Phase.SEAT.ordinal()) {
         tag.putInt("Phase", this.flight.phase().ordinal());
         tag.putDouble("Time", this.flight.time());
         put(tag, "P", this.flight.position());
         put(tag, "V", this.flight.velocity());
         put(tag, "Q", this.flight.attitude());
         put(tag, "A", this.flight.axis());
         tag.putDouble("Stretch", this.flight.stretch());
         tag.putDouble("Inflation", this.flight.inflation());
         if (this.pilot != null) {
            tag.putUUID("Pilot", this.pilot);
         }

         tag.putByte("Seat", (byte)(this.flight instanceof AcesIIEjection ? 1 : 0));
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("Phase")) {
         int phase = tag.getInt("Phase");
         if (phase >= K36Ejection.Phase.SEAT.ordinal() && phase < K36Ejection.Phase.values().length) {
            this.flight = (SeatFlight)(tag.getByte("Seat") == 1
               ? new AcesIIEjection(
                  K36Ejection.Phase.values()[phase],
                  tag.getDouble("Time"),
                  vec(tag, "P"),
                  vec(tag, "V"),
                  quat(tag, "Q"),
                  vec(tag, "A"),
                  tag.getDouble("Stretch"),
                  tag.getDouble("Inflation")
               )
               : new K36Ejection(
                  K36Ejection.Phase.values()[phase],
                  tag.getDouble("Time"),
                  vec(tag, "P"),
                  vec(tag, "V"),
                  quat(tag, "Q"),
                  vec(tag, "A"),
                  tag.getDouble("Stretch"),
                  tag.getDouble("Inflation")
               ));
            this.entityData.set(SEAT, (byte)(this.flight instanceof AcesIIEjection ? 1 : 0));
            if (tag.hasUUID("Pilot")) {
               this.pilot = tag.getUUID("Pilot");
            }
         }
      }
   }
}
