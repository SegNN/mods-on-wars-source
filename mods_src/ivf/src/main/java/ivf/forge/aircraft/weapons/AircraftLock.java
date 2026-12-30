package ivf.forge.aircraft.weapons;

import ivf.aircraft.weapons.HeatSource;
import ivf.aircraft.weapons.Homing;
import ivf.aircraft.weapons.IrSeeker;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

public final class AircraftLock {
   public static final double GROUND_SLACK = 1.5;
   public static final double HOLD_SIGNAL = 0.5;

   private AircraftLock() {
   }

   public static AircraftLock.Lock ground(ServerLevel level, Entity self, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 direction, double range) {
      Vec3 from = mc(eye);
      Vec3 to = mc(eye.add(direction.multiply(range)));
      BlockHitResult hit = new AircraftLock.Loaded(level).clip(new ClipContext(from, to, Block.COLLIDER, Fluid.ANY, self));
      double length = hit.getType() == Type.MISS ? range : hit.getLocation().distanceTo(from);
      Vec3 end = mc(eye.add(direction.multiply(length)));
      Entity best = null;
      double bestAlong = Double.MAX_VALUE;
      AABB box = new AABB(from, end).inflate(3.5);
      if (box.getXsize() * box.getZsize() < 4000000.0) {
         for (Entity e : level.getEntities(
            self,
            box,
            ex -> ex.isAlive()
               && !(ex instanceof AircraftEntity)
               && ex.getRootVehicle() != self
               && (ex instanceof HumveeEntity || ex instanceof Bmp2Entity || ex instanceof LivingEntity && !(ex instanceof Player p && p.isSpectator()))
         )) {
            Entity target = e.getRootVehicle() == e ? e : e.getRootVehicle();
            if (!(target instanceof AircraftEntity)) {
               Optional<Vec3> clip = target.getBoundingBox().inflate(1.5).clip(from, end);
               if (!clip.isEmpty()) {
                  double along = clip.get().distanceTo(from);
                  if (along < bestAlong) {
                     bestAlong = along;
                     best = target;
                  }
               }
            }
         }
      }

      if (best != null) {
         return AircraftLock.Lock.of(best, false);
      } else if (hit.getType() == Type.MISS) {
         return null;
      } else {
         Vec3 p = hit.getLocation();
         return AircraftLock.Lock.point(new ivf.physics.math.Vec3(p.x, p.y, p.z));
      }
   }

   public static AircraftLock.Lock air(ServerLevel level, Entity self, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 axis, double cone, double range) {
      return air(level, self, eye, axis, cone, range, null);
   }

   public static AircraftLock.Lock air(
      ServerLevel level, Entity self, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 axis, double cone, double range, IrSeeker seeker
   ) {
      AircraftEntity best = null;
      double bestAngle = Double.MAX_VALUE;
      AABB box = new AABB(eye.x() - range, eye.y() - range, eye.z() - range, eye.x() + range, eye.y() + range, eye.z() + range);

      for (AircraftEntity a : level.getEntitiesOfClass(AircraftEntity.class, box, e -> e != self && e.isAlive())) {
         ivf.physics.math.Vec3 p = a.trackPoint();
         if (Homing.inCone(eye, axis, p, cone, range) && (seeker == null || !(signal(a, eye) < seeker.sensitivity()))) {
            double angle = Homing.offAngle(axis, p.subtract(eye));
            if (angle < bestAngle) {
               bestAngle = angle;
               best = a;
            }
         }
      }

      return best == null ? null : AircraftLock.Lock.of(best, true);
   }

   public static Entity entity(ServerLevel level, AircraftLock.Lock lock) {
      if (lock != null && lock.entity() != null) {
         Entity e = level.getEntity(lock.entity());
         return e != null && e.isAlive() && !e.isRemoved() ? e : null;
      } else {
         return null;
      }
   }

   public static ivf.physics.math.Vec3 position(ServerLevel level, AircraftLock.Lock lock) {
      if (lock == null) {
         return null;
      } else if (lock.entity() == null) {
         return lock.point();
      } else {
         Entity e = entity(level, lock);
         return e == null ? null : centre(e);
      }
   }

   public static ivf.physics.math.Vec3 velocity(ServerLevel level, AircraftLock.Lock lock) {
      Entity e = entity(level, lock);
      if (e == null) {
         return ivf.physics.math.Vec3.ZERO;
      } else if (e instanceof AircraftEntity a) {
         return a.trackVelocity();
      } else {
         Vec3 v = e.getDeltaMovement();
         return new ivf.physics.math.Vec3(v.x * 20.0, v.y * 20.0, v.z * 20.0);
      }
   }

   public static double signal(AircraftEntity a, ivf.physics.math.Vec3 eye) {
      ArrayList<HeatSource> heat = new ArrayList<>();
      a.heat(heat);
      return HeatSource.signal(heat, eye);
   }

   public static boolean seen(ServerLevel level, AircraftLock.Lock lock, ivf.physics.math.Vec3 eye, IrSeeker seeker) {
      return seeker == null || !lock.air() || entity(level, lock) instanceof AircraftEntity a && signal(a, eye) >= 0.5 * seeker.sensitivity();
   }

   public static boolean holds(ServerLevel level, AircraftLock.Lock lock, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 axis, double cone, double range) {
      ivf.physics.math.Vec3 p = position(level, lock);
      return p == null ? false : !lock.air() || Homing.inCone(eye, axis, p, cone, range);
   }

   public static ivf.physics.math.Vec3 centre(Entity e) {
      if (e instanceof AircraftEntity a) {
         return a.trackPoint();
      } else {
         Vec3 c = e.getBoundingBox().getCenter();
         return new ivf.physics.math.Vec3(c.x, c.y, c.z);
      }
   }

   private static Vec3 mc(ivf.physics.math.Vec3 v) {
      return new Vec3(v.x(), v.y(), v.z());
   }

   public record Loaded(ServerLevel level) implements BlockGetter {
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

   public record Lock(int kind, ivf.physics.math.Vec3 point, UUID entity, int entityId) {
      public static AircraftLock.Lock point(ivf.physics.math.Vec3 p) {
         return new AircraftLock.Lock(1, p, null, -1);
      }

      public static AircraftLock.Lock of(Entity e, boolean air) {
         return new AircraftLock.Lock(air ? 3 : 2, AircraftLock.centre(e), e.getUUID(), e.getId());
      }

      public boolean air() {
         return this.kind == 3;
      }

      public boolean followsEntity() {
         return this.entity != null;
      }
   }
}
