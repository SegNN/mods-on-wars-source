package ivf.forge.aircraft;

import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public abstract class Su25FreeBody extends Entity implements IEntityAdditionalSpawnData {
   public static final double DT = 0.05;
   private static final double CORRECTION = 0.35;
   private static final double SNAP = 6.0;
   static final double TRAIL = 0.05;
   private static final int TRACK = 40;
   protected int aircraftId = -1;
   private final ArrayDeque<Su25FreeBody.Sample> track = new ArrayDeque<>();
   private Vec3 target;
   private int targetTick;
   private double delay = Double.NaN;
   private AABB culling;
   private static final EntityDataAccessor<Vector3f> VELOCITY = SynchedEntityData.defineId(Su25FreeBody.class, EntityDataSerializers.VECTOR3);
   private double calibration = Double.NaN;
   private static final Map<Integer, Double> CALIBRATIONS = new LinkedHashMap<>();

   protected Su25FreeBody(EntityType<?> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   protected final void defineSynchedData() {
      this.entityData.define(VELOCITY, new Vector3f());
      this.define();
   }

   protected abstract void define();

   public Vec3 velocity() {
      Vector3f v = (Vector3f)this.entityData.get(VELOCITY);
      return new Vec3(v.x(), v.y(), v.z());
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.clientTick();
      } else {
         this.serverTick();
      }
   }

   protected abstract void serverTick();

   protected abstract Quat shownRotation();

   protected float shownDeploy() {
      return 0.0F;
   }

   protected Vec3 shownAxis() {
      return Vec3.Y;
   }

   protected int shownPhase() {
      return 0;
   }

   protected double reach() {
      return 3.0;
   }

   protected void publish(Vec3 position, Vec3 velocity) {
      this.setPos(position.x(), position.y(), position.z());
      this.setDeltaMovement(velocity.x() * 0.05, velocity.y() * 0.05, velocity.z() * 0.05);
      this.entityData.set(VELOCITY, new Vector3f((float)velocity.x(), (float)velocity.y(), (float)velocity.z()));
   }

   public Vec3 point() {
      return new Vec3(this.getX(), this.getY(), this.getZ());
   }

   private void clientTick() {
      Vec3 v = this.velocity().multiply(0.05);
      Vec3 now = this.point().add(v);
      if (this.target != null) {
         Vec3 aim = this.target.add(v.multiply(Math.max(0, this.tickCount - this.targetTick - 1)));
         Vec3 gap = aim.subtract(now);
         now = gap.length() > 6.0 ? aim : now.add(gap.multiply(0.35));
      }

      this.setPos(now.x(), now.y(), now.z());
      this.track.addLast(new Su25FreeBody.Sample(this.tickCount, now, this.shownRotation(), this.shownDeploy(), this.shownAxis(), this.shownPhase()));

      while (this.track.size() > 40) {
         this.track.removeFirst();
      }

      VehiclePoseBuffer timeline = this.timeline();
      if (timeline != null && timeline.ready()) {
         this.delay = Math.max(0.0, timeline.delay() - 0.05);
      } else if (Double.isNaN(this.delay)) {
         this.delay = 0.0;
      }

      double r = this.reach();
      this.culling = new AABB(now.x() - r, now.y() - r, now.z() - r, now.x() + r, now.y() + r, now.z() + r);
      this.afterClientTick();
   }

   protected VehiclePoseBuffer timeline() {
      return this.level().getEntity(this.aircraftId) instanceof Su25Entity a && !a.isRemoved() ? a.assembly().timeline() : null;
   }

   protected void afterClientTick() {
   }

   protected double calibration() {
      return Double.isNaN(this.calibration) ? CALIBRATIONS.getOrDefault(this.aircraftId, 0.0) : this.calibration;
   }

   protected void calibrate(double seconds) {
      this.calibration = Math.max(-0.3, Math.min(0.3, seconds));
      CALIBRATIONS.put(this.aircraftId, this.calibration);

      while (CALIBRATIONS.size() > 16) {
         CALIBRATIONS.remove(CALIBRATIONS.keySet().iterator().next());
      }
   }

   public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
      this.target = new Vec3(x, y, z);
      this.targetTick = this.tickCount;
   }

   public double delay() {
      return (Double.isNaN(this.delay) ? 0.0 : this.delay) + this.calibration();
   }

   public double shownTick(double partial) {
      return this.tickCount - 1 + partial - this.delay() / 0.05;
   }

   public Su25FreeBody.Sample sample(double tick) {
      if (this.track.isEmpty()) {
         return null;
      } else {
         Su25FreeBody.Sample first = this.track.peekFirst();
         if (tick <= first.tick()) {
            double back = tick - first.tick();
            Vec3 v = this.track.size() > 1 ? this.nextAfter(first).position().subtract(first.position()) : this.velocity().multiply(0.05);
            return new Su25FreeBody.Sample(tick, first.position().add(v.multiply(back)), first.rotation(), first.deploy(), first.axis(), first.phase());
         } else {
            Su25FreeBody.Sample a = first;
            Su25FreeBody.Sample b = null;

            for (Su25FreeBody.Sample s : this.track) {
               if (!(s.tick() <= tick)) {
                  b = s;
                  break;
               }

               a = s;
            }

            if (b == null) {
               return tick <= a.tick()
                  ? a
                  : new Su25FreeBody.Sample(
                     tick, a.position().add(this.velocity().multiply(0.05 * Math.min(5.0, tick - a.tick()))), a.rotation(), a.deploy(), a.axis(), a.phase()
                  );
            } else {
               double t = (tick - a.tick()) / (b.tick() - a.tick());
               Vec3 axis = a.axis().lerp(b.axis(), t);
               return new Su25FreeBody.Sample(
                  tick,
                  a.position().lerp(b.position(), t),
                  a.rotation().slerp(b.rotation(), t),
                  (float)(a.deploy() + (b.deploy() - a.deploy()) * t),
                  axis.length() > 1.0E-6 ? axis : b.axis(),
                  t < 0.5 ? a.phase() : b.phase()
               );
            }
         }
      }
   }

   private Su25FreeBody.Sample nextAfter(Su25FreeBody.Sample first) {
      Iterator<Su25FreeBody.Sample> it = this.track.iterator();
      it.next();
      return it.next();
   }

   public AABB getBoundingBoxForCulling() {
      return this.culling == null ? super.getBoundingBoxForCulling().inflate(this.reach()) : this.culling;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      double d = 256.0;
      return distance < d * d;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isControlledByLocalInstance() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf b) {
      b.writeVarInt(this.aircraftId);
      net.minecraft.world.phys.Vec3 m = this.getDeltaMovement();
      b.writeDouble(m.x);
      b.writeDouble(m.y);
      b.writeDouble(m.z);
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.aircraftId = b.readVarInt();
      this.setDeltaMovement(b.readDouble(), b.readDouble(), b.readDouble());
   }

   protected static void put(CompoundTag tag, String key, Vec3 v) {
      tag.putDouble(key + "x", v.x());
      tag.putDouble(key + "y", v.y());
      tag.putDouble(key + "z", v.z());
   }

   protected static Vec3 vec(CompoundTag tag, String key) {
      return new Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
   }

   protected static void put(CompoundTag tag, String key, Quat q) {
      tag.putDouble(key + "x", q.x());
      tag.putDouble(key + "y", q.y());
      tag.putDouble(key + "z", q.z());
      tag.putDouble(key + "w", q.w());
   }

   protected static Quat quat(CompoundTag tag, String key) {
      return tag.contains(key + "w")
         ? new Quat(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"), tag.getDouble(key + "w"))
         : Quat.IDENTITY;
   }

   protected static Quaternionf joml(Quat q) {
      return new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
   }

   protected static Quat quat(Quaternionf q) {
      return new Quat(q.x(), q.y(), q.z(), q.w());
   }

   public record Sample(double tick, Vec3 position, Quat rotation, float deploy, Vec3 axis, int phase) {
   }
}
