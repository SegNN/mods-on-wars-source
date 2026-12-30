package ivf.forge.aircraft;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airframe.Su25Part;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Su25GroundStrike {
   static final double BELLY_IMPACT = 6.0;
   static final double BELLY_SLIDE = 9.0;
   static final double BELLY_TIME = 0.4;
   static final double SKIN = 0.15;
   static final double NEAR_GROUND = 25.0;
   static final double MEMBER_DOWN = 5.0;
   static final double MEMBER_SPEED = 22.0;
   static final double TAIL_SPEED = 26.0;
   private final Su25Entity entity;
   private final EnumMap<Su25Part, Vec3> last = new EnumMap<>(Su25Part.class);
   private final EnumMap<Su25Part, Vec3> speed = new EnumMap<>(Su25Part.class);
   private int bellyTicks;
   private final EnumMap<Su25Part, List<Vec3>> hulls = new EnumMap<>(Su25Part.class);
   private double plough;
   private int furrow;
   private long lastTick = Long.MIN_VALUE;

   Su25GroundStrike(Su25Entity entity) {
      this.entity = entity;
   }

   void tick(PhysicsWorld world, Su25Airframe a, double groundY) {
      if (this.entity.level() instanceof ServerLevel level) {
         long now = level.getGameTime();
         double dt = (now - this.lastTick) / 20.0;
         this.lastTick = now;
         if (!(dt <= 0.0) && !(dt > 1.0)) {
            Su25Wreck.Stage stage = this.entity.wreckStage();
            if (stage != Su25Wreck.Stage.BLAZING && stage != Su25Wreck.Stage.SMOULDERING && stage != Su25Wreck.Stage.COLD) {
               Vec3 root = world.state(a.body(Su25Part.FUSELAGE)).position();
               if (Double.isFinite(groundY) && !(root.y() - groundY > 25.0)) {
                  boolean belly = false;

                  for (Su25Part part : Su25Part.values()) {
                     BodyHandle h = a.body(part);
                     if (!a.broken(part) && h != null && world.containsBody(h.id())) {
                        BodyState s = world.state(h);
                        Vec3 prev = this.last.put(part, s.position());
                        if (prev != null) {
                           Vec3 raw = s.position().subtract(prev).multiply(1.0 / dt);
                           if (raw.length() > 150.0) {
                              this.speed.remove(part);
                           } else {
                              Vec3 old = this.speed.get(part);
                              Vec3 v = old == null ? raw : old.add(raw.subtract(old).multiply(0.4));
                              this.speed.put(part, v);
                              BlockPos hit = this.touch(level, world, part, s);
                              if (hit != null) {
                                 if (part == Su25Part.FUSELAGE) {
                                    belly = true;
                                    this.bellyTicks++;
                                    double down = Math.max(0.0, -v.y());
                                    double along = v.length();
                                    if (this.bellyTicks >= 2 && down >= 6.0) {
                                       this.entity.wreck().destroy(String.format(Locale.ROOT, "flown into the ground, %.1f m/s down", down), true);
                                       return;
                                    }

                                    if (along >= 9.0) {
                                       this.plough += dt;
                                       this.dig(level, hit, v);
                                       if (this.plough >= 0.4) {
                                          this.entity.wreck().destroy(String.format(Locale.ROOT, "ploughed into the ground at %.1f m/s", along), true);
                                          return;
                                       }
                                    }
                                 } else if (-v.y() >= 5.0 || v.length() >= (part == Su25Part.TAIL ? 26.0 : 22.0)) {
                                    Su25Assembly.LOG
                                       .info(
                                          "SU25 {} {} struck the ground at {} m/s ({} down)",
                                          new Object[]{
                                             this.entity.physicsId(),
                                             part.name().toLowerCase(Locale.ROOT),
                                             String.format(Locale.ROOT, "%.1f", v.length()),
                                             String.format(Locale.ROOT, "%.1f", -v.y())
                                          }
                                       );
                                    this.entity.damage().groundStrike(part);
                                    this.dig(level, hit, v);
                                 }
                              }
                           }
                        }
                     } else {
                        this.last.remove(part);
                        this.speed.remove(part);
                     }
                  }

                  if (!belly) {
                     this.plough = Math.max(0.0, this.plough - dt);
                     this.bellyTicks = 0;
                  }
               } else {
                  this.last.clear();
                  this.speed.clear();
                  this.plough = 0.0;
                  this.bellyTicks = 0;
               }
            } else {
               this.last.clear();
            }
         } else {
            this.last.clear();
            this.speed.clear();
         }
      }
   }

   private BlockPos touch(ServerLevel level, PhysicsWorld world, Su25Part part, BodyState s) {
      BlockPos best = null;
      double lowest = Double.MAX_VALUE;

      for (Vec3 local : this.hull(world, part)) {
         Vec3 p = s.worldPoint(local);
         double y = p.y() - 0.15;
         BlockPos pos = BlockPos.containing(p.x(), y, p.z());
         if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
               VoxelShape shape = state.getCollisionShape(level, pos);
               if (!shape.isEmpty() && y - pos.getY() <= shape.max(Axis.Y) && p.y() < lowest) {
                  lowest = p.y();
                  best = pos;
               }
            }
         }
      }

      return best;
   }

   private List<Vec3> hull(PhysicsWorld world, Su25Part part) {
      return this.hulls.computeIfAbsent(part, p -> {
         ArrayList<Vec3> out = new ArrayList<>();

         for (ShapeChild child : world.definition(this.entity.assembly().aircraft().airframe().body(p)).shapes()) {
            ArrayList<Vec3> corners = new ArrayList<>();
            if (child.shape() instanceof ConvexPolyhedron hull) {
               corners.addAll(hull.vertices());
            } else if (child.shape() instanceof ShapeSpec.Box box) {
               Vec3 e = box.halfExtents();

               for (int i = 0; i < 8; i++) {
                  corners.add(new Vec3((i & 1) == 0 ? -e.x() : e.x(), (i & 2) == 0 ? -e.y() : e.y(), (i & 4) == 0 ? -e.z() : e.z()));
               }
            } else {
               double r = child.shape().radiusBound();
               corners.add(new Vec3(0.0, -r, 0.0));
            }

            for (Vec3 c : corners) {
               out.add(child.position().add(child.rotation().rotate(c)));
            }
         }

         if (out.size() <= 48) {
            return out;
         } else {
            ArrayList<Vec3> few = new ArrayList<>();
            int step = (out.size() + 47) / 48;

            for (int i = 0; i < out.size(); i += step) {
               few.add(out.get(i));
            }

            return few;
         }
      });
   }

   private void dig(ServerLevel level, BlockPos pos, Vec3 v) {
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
}
