package ivf.forge.aircraft.frame;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AircraftGroundStrike {
   public static final AircraftGroundStrike.Limits PLANE = new AircraftGroundStrike.Limits(6.0, 9.0, 0.4, 12.0, 5.0, 22.0);
   public static final AircraftGroundStrike.Limits HELICOPTER = new AircraftGroundStrike.Limits(9.0, 14.0, 0.5, 12.0, 7.5, 18.0);
   private static final double SKIN = 0.15;
   private static final double NEAR_GROUND = 30.0;
   private static final double AHEAD = 0.45;
   private final AircraftEntity entity;
   private final AircraftGroundStrike.Limits limits;
   private final List<AircraftGroundStrike.Part> parts;
   private final AircraftGroundStrike.Crash crash;
   private final Vec3[] last;
   private final Vec3[] speed;
   private final List<List<Vec3>> hulls;
   private final double[] before = new double[4];
   private double plough;
   private int furrow;
   private int touching;
   private long lastTick = Long.MIN_VALUE;

   public AircraftGroundStrike(
      AircraftEntity entity, AircraftGroundStrike.Limits limits, List<AircraftGroundStrike.Part> parts, AircraftGroundStrike.Crash crash
   ) {
      this.entity = entity;
      this.limits = limits;
      this.parts = List.copyOf(parts);
      this.crash = crash;
      this.last = new Vec3[parts.size()];
      this.speed = new Vec3[parts.size()];
      this.hulls = new ArrayList<>();

      for (AircraftGroundStrike.Part p : parts) {
         this.hulls.add(null);
      }
   }

   public void tick(PhysicsWorld world, double surface, boolean wrecked) {
      if (this.entity.level() instanceof ServerLevel level) {
         long now = level.getGameTime();
         double dt = (now - this.lastTick) / 20.0;
         this.lastTick = now;
         if (!(dt <= 0.0) && !(dt > 1.0) && !wrecked) {
            BodyState root = world.state(this.parts.get(0).body());
            if (Double.isFinite(surface)
               && !(root.position().y() - surface > 30.0)
               && (!(root.linearVelocity().length() < 1.0) || this.speed[0] == null || !(this.speed[0].length() < 1.0))) {
               boolean belly = false;

               for (int i = 0; i < this.last.length; i++) {
                  AircraftGroundStrike.Part part = this.parts.get(i);
                  BodyHandle h = part.body();
                  if ((i <= 0 || !part.broken().getAsBoolean()) && world.containsBody(h.id())) {
                     BodyState s = world.state(h);
                     Vec3 old = this.last[i];
                     this.last[i] = s.centerOfMass();
                     if (old != null) {
                        Vec3 raw = this.last[i].subtract(old).multiply(1.0 / dt);
                        if (raw.length() > 150.0) {
                           this.speed[i] = null;
                        } else {
                           Vec3 v = this.speed[i] == null ? raw : this.speed[i].add(raw.subtract(this.speed[i]).multiply(0.4));
                           this.speed[i] = v;
                           if (i == 0) {
                              System.arraycopy(this.before, 0, this.before, 1, this.before.length - 1);
                              this.before[0] = v.length();
                           }

                           if ((!(v.length() < 3.0) || i <= 0) && (i != 0 || !(this.before[this.before.length - 1] < 3.0))) {
                              BlockPos hit = this.touch(level, world, i, s, v);
                              if (hit != null) {
                                 if (i == 0) {
                                    belly = true;
                                    this.touching++;
                                    double down = Math.max(0.0, -v.y());
                                    double along = Math.hypot(v.x(), v.z());
                                    double lost = this.before[this.before.length - 1] - this.before[0];
                                    if (this.touching >= 2 && down >= this.limits.impact()) {
                                       this.crash.crash(String.format(Locale.ROOT, "flown into the ground, %.1f m/s down", down));
                                       this.forget();
                                       return;
                                    }

                                    if (this.touching >= 2 && lost >= this.limits.stop()) {
                                       this.crash.crash(String.format(Locale.ROOT, "stopped dead, %.1f m/s lost", lost));
                                       this.forget();
                                       return;
                                    }

                                    if (along >= this.limits.slide()) {
                                       this.plough += dt;
                                       this.dig(level, hit);
                                       if (this.plough >= this.limits.slideTime()) {
                                          this.crash.crash(String.format(Locale.ROOT, "ploughed into the ground at %.1f m/s", along));
                                          this.forget();
                                          return;
                                       }
                                    }
                                 } else if (-v.y() >= this.limits.down() * part.strength() || v.length() >= this.limits.speed() * part.strength()) {
                                    AircraftCrew.LOG
                                       .info(
                                          "{} {} struck the ground at {} m/s ({} down)",
                                          new Object[]{
                                             this.entity.physicsId(),
                                             part.name(),
                                             String.format(Locale.ROOT, "%.1f", v.length()),
                                             String.format(Locale.ROOT, "%.1f", -v.y())
                                          }
                                       );
                                    part.tear().run();
                                    this.dig(level, hit);
                                 }
                              }
                           }
                        }
                     }
                  } else {
                     this.last[i] = null;
                     this.speed[i] = null;
                  }
               }

               if (!belly) {
                  this.plough = Math.max(0.0, this.plough - dt);
                  this.touching = 0;
               }
            } else {
               this.forget();
            }
         } else {
            this.forget();
         }
      }
   }

   private void forget() {
      Arrays.fill(this.last, null);
      Arrays.fill(this.speed, null);
      Arrays.fill(this.before, 0.0);
      this.plough = 0.0;
      this.touching = 0;
   }

   private BlockPos touch(ServerLevel level, PhysicsWorld world, int part, BodyState s, Vec3 v) {
      Vec3 way = v.length() > 1.0 ? v.multiply(0.45 / v.length()) : Vec3.ZERO;

      for (Vec3 local : this.hull(world, part)) {
         Vec3 p = s.worldPoint(local);
         BlockPos under = solid(level, p.x(), p.y() - 0.15, p.z());
         if (under != null) {
            return under;
         }

         BlockPos ahead = solid(level, p.x() + way.x(), p.y() + way.y(), p.z() + way.z());
         if (ahead != null) {
            return ahead;
         }
      }

      return null;
   }

   private static BlockPos solid(ServerLevel level, double x, double y, double z) {
      BlockPos pos = BlockPos.containing(x, y, z);
      LevelChunk chunk = Surface.chunk(level, pos.getX(), pos.getZ());
      if (chunk == null) {
         return null;
      } else {
         BlockState state = chunk.getBlockState(pos);
         if (state.isAir()) {
            return null;
         } else {
            VoxelShape shape = state.getCollisionShape(level, pos);
            return !shape.isEmpty() && !(y - pos.getY() > shape.max(Axis.Y)) ? pos : null;
         }
      }
   }

   private List<Vec3> hull(PhysicsWorld world, int part) {
      List<Vec3> have = this.hulls.get(part);
      if (have != null) {
         return have;
      } else {
         ArrayList<Vec3> out = new ArrayList<>();

         for (ShapeChild child : world.definition(this.parts.get(part).body()).shapes()) {
            ArrayList<Vec3> corners = new ArrayList<>();
            if (child.shape() instanceof ConvexPolyhedron hull) {
               corners.addAll(hull.vertices());
            } else if (child.shape() instanceof ShapeSpec.Box box) {
               Vec3 e = box.halfExtents();

               for (int i = 0; i < 8; i++) {
                  corners.add(new Vec3((i & 1) == 0 ? -e.x() : e.x(), (i & 2) == 0 ? -e.y() : e.y(), (i & 4) == 0 ? -e.z() : e.z()));
               }
            } else {
               corners.add(new Vec3(0.0, -child.shape().radiusBound(), 0.0));
            }

            for (Vec3 c : corners) {
               out.add(child.position().add(child.rotation().rotate(c)));
            }
         }

         List<Vec3> few = out;
         if (out.size() > 48) {
            few = new ArrayList<>();
            int step = (out.size() + 47) / 48;

            for (int i = 0; i < out.size(); i += step) {
               few.add(out.get(i));
            }
         }

         this.hulls.set(part, few);
         return few;
      }
   }

   private void dig(ServerLevel level, BlockPos pos) {
      if (this.furrow++ % 3 == 0) {
         BlockState state = level.getBlockState(pos);
         level.sendParticles(
            new BlockParticleOption(ParticleTypes.BLOCK, state),
            pos.getX() + 0.5,
            pos.getY() + 1.1,
            pos.getZ() + 0.5,
            24,
            0.8,
            0.3,
            0.8,
            0.25
         );
         level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 2, 0.6, 0.2, 0.6, 0.02);
         level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 2.0F, 0.6F);
      }
   }

   public interface Crash {
      void crash(String var1);
   }

   public record Limits(double impact, double slide, double slideTime, double stop, double down, double speed) {
   }

   public record Part(String name, BodyHandle body, BooleanSupplier broken, Runnable tear, double strength) {
   }
}
