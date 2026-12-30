package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zFlight;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.frame.HitboxSpec;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.MtsWeaponHit;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Ah1zDamage {
   public static final int FIRE_TICKS = 900;
   private final Ah1zEntity entity;
   private final Ah1zDamageModel model = new Ah1zDamageModel();
   private final int[] fire = new int[2];
   private int lastBullet = -1;
   private long lastBulletTick;
   private final LinkedHashMap<Long, double[]> attacks = new LinkedHashMap<>();
   private final Map<ShapeChild, CompoundRaycast> blastShapes = new IdentityHashMap<>();

   public Ah1zDamage(Ah1zEntity entity) {
      this.entity = entity;
   }

   public Ah1zDamageModel model() {
      return this.model;
   }

   public boolean burning(int engine) {
      return this.fire[engine] > 0 && this.fire[engine] <= 900;
   }

   public boolean failed(Ah1zDamageModel.System system) {
      return this.entity.level().isClientSide ? (this.entity.damageFlags() & system.bit()) != 0 : this.model.failed(system);
   }

   public boolean hurt(DamageSource source, float points) {
      if (!this.entity.level().isClientSide && !this.entity.wrecked() && points > 0.0F && Float.isFinite(points)) {
         MtsWeaponHit.Hit mts = MtsWeaponHit.read(source);
         if (mts != null) {
            if (mts.point().subtract(this.entity.trackPoint()).length() > 32.0) {
               return false;
            } else {
               if (mts.explosion()) {
                  this.explosion(mts.point(), points, 0.0, source);
               } else if (mts.velocity() != null) {
                  this.round(mts.point(), mts.velocity(), null, points, source);
               } else {
                  Vec3 shooter = source.getSourcePosition();
                  ivf.physics.math.Vec3 axis = shooter == null ? ivf.physics.math.Vec3.Z : mts.point().subtract(ForgeGeometry.physics(shooter)).normalized();
                  this.shot(mts.point().subtract(axis.multiply(4.0)), mts.point().add(axis.multiply(8.0)), axis.multiply(700.0), null, points, source);
               }

               return true;
            }
         } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            ivf.physics.math.Vec3 origin = CrewProtection.detonation(source);
            if (origin == null) {
               origin = this.entity.trackPoint();
            }

            this.explosion(origin, points, 0.0, source);
            return true;
         } else {
            Entity direct = source.getDirectEntity();
            if (direct != null && direct != source.getEntity()) {
               long tick = this.entity.level().getGameTime();
               if (direct.getId() == this.lastBullet && tick - this.lastBulletTick <= 2L) {
                  return false;
               } else {
                  this.lastBullet = direct.getId();
                  this.lastBulletTick = tick;
                  points = (float)MountedWeapons.fullDamage(direct, points);
                  ivf.physics.math.Vec3 velocity = ForgeGeometry.physics(direct.getDeltaMovement()).multiply(20.0);
                  ivf.physics.math.Vec3 axis = velocity.lengthSquared() > 1.0E-8 ? velocity.normalized() : new ivf.physics.math.Vec3(0.0, -1.0, 0.0);
                  ivf.physics.math.Vec3 at = ForgeGeometry.physics(direct.position());
                  this.shot(at.subtract(axis.multiply(4.0)), at.add(axis.multiply(8.0)), velocity, CrewProtection.profile(source, points), points, source);
                  return true;
               }
            } else if (source.is(DamageTypeTags.IS_PROJECTILE)) {
               this.hull(points, source);
               this.apply();
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public void round(ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.wrecked() && points > 0.0F && Float.isFinite(points)) {
         ivf.physics.math.Vec3 axis = velocity.lengthSquared() > 1.0E-8 ? velocity.normalized() : new ivf.physics.math.Vec3(0.0, -1.0, 0.0);
         this.shot(point.subtract(axis.multiply(0.5)), point.add(axis.multiply(1.5)), velocity, profile, points, source);
      }
   }

   private void shot(
      ivf.physics.math.Vec3 start,
      ivf.physics.math.Vec3 end,
      ivf.physics.math.Vec3 velocity,
      ArmorBallistics.Projectile profile,
      float points,
      DamageSource source
   ) {
      AircraftHitboxes.Hit hit = this.entity.hitboxCast(start, end);
      String id = hit == null ? "" : hit.region().id();
      double calibre = profile == null ? Double.NaN : profile.diameterMm();
      if (hit != null) {
         Ah1zDamageModel.System system = Ah1zDamageModel.component(id);
         this.charge(system, points, calibre, false, source);
         if (system != Ah1zDamageModel.System.FUSELAGE) {
            this.hull(points * 0.35, source);
         }

         if (points >= 185.0) {
            this.entity.wreck().destroy("broken up by a hit of " + Math.round(points) + " at " + id, true);
         }
      }

      int station = id.contains("front") ? 1 : (id.contains("rear") ? 0 : -1);
      if (station >= 0) {
         this.wound(station, profile == null ? points : WeaponBalance.body(profile, velocity.length()), profile, velocity.length(), source);
      } else {
         for (int i = 0; i < 2; i++) {
            LivingEntity man = this.entity.crewMember(i);
            if (man != null) {
               AABB box = man.getBoundingBox();
               Vec3 a = new Vec3(start.x(), start.y(), start.z());
               Vec3 b = new Vec3(end.x(), end.y(), end.z());
               if (box.contains(a) || box.clip(a, b).isPresent()) {
                  this.wound(i, profile == null ? points : WeaponBalance.body(profile, velocity.length()), profile, velocity.length(), source);
               }
            }
         }
      }

      this.apply();
   }

   public void explosion(ivf.physics.math.Vec3 origin, double points, double radius, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.wrecked() && points > 0.0 && Double.isFinite(points) && radius >= 0.0) {
         Ah1zAssembly a = this.entity.assembly();
         Map<String, BodyState> poses = a.owner().physics().snapshot().bodies();
         EnumMap<Ah1zDamageModel.System, Double> shares = new EnumMap<>(Ah1zDamageModel.System.class);
         double most = 0.0;

         for (AircraftHitboxes.Region region : AircraftHitboxes.regions(this.entity)) {
            if (region.kind() != HitboxSpec.Kind.SEAT
               && region.kind() != HitboxSpec.Kind.CANOPY
               && region.kind() != HitboxSpec.Kind.STORE
               && region.kind() != HitboxSpec.Kind.STATION
               && AircraftHitboxes.live(this.entity, region, 1.0)) {
               BodyState pose = AircraftHitboxes.place(this.entity, region, poses.get(region.body().id()), 1.0);
               if (pose != null) {
                  double nearest = Double.POSITIVE_INFINITY;
                  ivf.physics.math.Vec3 aim = null;

                  for (ShapeChild solid : region.spec().shapes()) {
                     ivf.physics.math.Vec3 intrinsic = solid.shape() instanceof ConvexPolyhedron poly ? poly.center() : ivf.physics.math.Vec3.ZERO;
                     ivf.physics.math.Vec3 p = pose.worldPoint(solid.position().add(solid.rotation().rotate(intrinsic)));
                     CompoundRaycast query = this.blastShapes.computeIfAbsent(solid, s -> new CompoundRaycast(List.of(s)));
                     CompoundRaycast.Hit surface = query.cast(pose.position(), pose.rotation(), origin, p);
                     if (surface != null) {
                        p = origin.lerp(p, surface.fraction());
                     }

                     double distance = p.subtract(origin).length();
                     if (distance < nearest) {
                        nearest = distance;
                        aim = p;
                     }
                  }

                  if (aim != null) {
                     double share = radius > 0.0 ? Math.max(0.0, 1.0 - nearest / radius) : 1.0 / (1.0 + nearest * nearest / 9.0);
                     if (share > 0.0) {
                        if (!this.visible(origin, aim)) {
                           share *= 0.15;
                        }

                        AircraftHitboxes.Hit first = AircraftHitboxes.cast(this.entity, poses, 1.0, origin, aim, r -> r.kind() != HitboxSpec.Kind.SEAT);
                        if (first != null && !first.region().id().equals(region.id()) && !first.region().body().equals(region.body())) {
                           share *= 0.3;
                        }

                        shares.merge(Ah1zDamageModel.component(region.id()), share, Math::max);
                        most = Math.max(most, share);
                     }
                  }
               }
            }
         }

         for (Entry<Ah1zDamageModel.System, Double> entry : shares.entrySet()) {
            if (entry.getKey() != Ah1zDamageModel.System.FUSELAGE) {
               this.charge(entry.getKey(), points * entry.getValue(), Double.NaN, true, source);
            }
         }

         this.hull(points * shares.getOrDefault(Ah1zDamageModel.System.FUSELAGE, most), source);
         if (points * most >= 185.0) {
            this.entity.wreck().destroy("broken up by a blast of " + Math.round(points * most), true);
         }

         this.apply();
      }
   }

   private boolean visible(ivf.physics.math.Vec3 from, ivf.physics.math.Vec3 to) {
      if (this.entity.level() instanceof ServerLevel level) {
         return this.entity.weapons().clear(level, from, to);
      } else {
         Level level = this.entity.level();
         BlockHitResult hit = level.clip(
            new ClipContext(new Vec3(from.x(), from.y(), from.z()), new Vec3(to.x(), to.y(), to.z()), Block.COLLIDER, Fluid.NONE, this.entity)
         );
         return hit.getType() == Type.MISS || hit.getLocation().distanceTo(new Vec3(to.x(), to.y(), to.z())) < 0.15;
      }
   }

   private void charge(Ah1zDamageModel.System system, double points, double calibre, boolean blast, DamageSource source) {
      double value = Ah1zDamageModel.scaled(system, points, calibre, blast);
      if (source instanceof WeaponDamage.Source own) {
         double[] seen = this.attacks.computeIfAbsent(own.attack(), id -> new double[Ah1zDamageModel.System.values().length]);
         if (this.attacks.size() > 64) {
            this.attacks.remove(this.attacks.keySet().iterator().next());
         }

         int i = system.ordinal();
         double delta = Math.max(0.0, value - seen[i]);
         seen[i] = Math.max(seen[i], value);
         value = delta;
      }

      this.model.set(system, this.model.damage(system) + value);
   }

   private void hull(double points, DamageSource source) {
      this.charge(Ah1zDamageModel.System.FUSELAGE, points, Double.NaN, true, source);
   }

   public double crewShare(int station, ArmorBallistics.Projectile projectile, double speed) {
      String rule = station == 0 ? "hatch2" : "hatch1";
      int door = this.entity.animations().index(rule);
      boolean open = door >= 0 && (this.entity.animations().gone(door) || this.entity.animations().amount(door, 1.0) > 0.5);
      if (open) {
         return 1.0;
      } else {
         return projectile == null ? 0.4 : Math.max(0.08, Math.min(1.0, projectile.penetrationMm() / 20.0));
      }
   }

   private void wound(int station, double points, ArmorBallistics.Projectile profile, double speed, DamageSource source) {
      LivingEntity man = this.entity.crewMember(station);
      if (man != null && man.isAlive() && CrewProtection.carried(man, source)) {
         CrewProtection.hurtResolved(man, source, (float)(points * this.crewShare(station, profile, speed)));
      }
   }

   public boolean mend(Ah1zDamageModel.System system, double points) {
      if (!this.entity.level().isClientSide && !this.entity.wrecked() && points > 0.0 && Double.isFinite(points)) {
         boolean failed = this.model.failed(system);
         this.model.set(system, this.model.damage(system) - points);
         if (failed && !this.model.failed(system)) {
            if (system == Ah1zDamageModel.System.ENGINE_LEFT) {
               this.fire[0] = 0;
            } else if (system == Ah1zDamageModel.System.ENGINE_RIGHT) {
               this.fire[1] = 0;
            }

            this.entity.damageFlags(this.model.flags() | (this.burning(0) ? 1048576 : 0) | (this.burning(1) ? 2097152 : 0));
            return true;
         } else {
            this.apply();
            return false;
         }
      } else {
         return false;
      }
   }

   void tear(Ah1zPart part) {
      Ah1zDamageModel.System s = switch (part) {
         case TAIL_BOOM -> Ah1zDamageModel.System.TAIL;
         case WING_LEFT -> Ah1zDamageModel.System.WING_LEFT;
         case WING_RIGHT -> Ah1zDamageModel.System.WING_RIGHT;
         case SKID_LEFT -> Ah1zDamageModel.System.SKID_LEFT;
         case SKID_RIGHT -> Ah1zDamageModel.System.SKID_RIGHT;
         case TAIL_SKID -> Ah1zDamageModel.System.TAIL_SKID;
         default -> null;
      };
      if (s != null && !this.model.failed(s)) {
         this.model.set(s, s.reserve);
         this.apply();
      }
   }

   public void engineHit(int engine) {
      Ah1zDamageModel.System s = engine == 0 ? Ah1zDamageModel.System.ENGINE_LEFT : Ah1zDamageModel.System.ENGINE_RIGHT;
      this.model.set(s, s.reserve);
      this.apply();
   }

   public void apply() {
      Ah1zAssembly a = this.entity.assembly();
      Ah1zFlight fm = a.flightModel();
      if (fm != null) {
         for (int i = 0; i < 2; i++) {
            if (this.model.failed(i == 0 ? Ah1zDamageModel.System.ENGINE_LEFT : Ah1zDamageModel.System.ENGINE_RIGHT)) {
               fm.model().failEngine(i);
               if (this.fire[i] == 0) {
                  this.fire[i] = 1;
               }
            }
         }

         if (this.model.failed(Ah1zDamageModel.System.ROTOR)) {
            a.airframe().loseRotor();
         }

         if (this.model.failed(Ah1zDamageModel.System.TAIL_ROTOR)) {
            a.airframe().loseTailRotor();
            fm.model().loseTailRotor();
         }

         for (Ah1zPart part : Ah1zPart.values()) {
            Ah1zDamageModel.System s = switch (part) {
               case TAIL_BOOM -> Ah1zDamageModel.System.TAIL;
               case WING_LEFT -> Ah1zDamageModel.System.WING_LEFT;
               case WING_RIGHT -> Ah1zDamageModel.System.WING_RIGHT;
               case SKID_LEFT -> Ah1zDamageModel.System.SKID_LEFT;
               case SKID_RIGHT -> Ah1zDamageModel.System.SKID_RIGHT;
               case TAIL_SKID -> Ah1zDamageModel.System.TAIL_SKID;
               default -> null;
            };
            if (s != null) {
               a.airframe().strength(part, this.model.strength(s));
               if (this.model.failed(s)) {
                  a.airframe().tearOff(part);
               }
            }
         }

         this.entity.damageFlags(this.model.flags() | (this.burning(0) ? 1048576 : 0) | (this.burning(1) ? 2097152 : 0));
         if (this.model.failed(Ah1zDamageModel.System.FUSELAGE)) {
            this.entity.structureFailed();
         }
      }
   }

   public void tick() {
      for (int i = 0; i < 2; i++) {
         if (this.fire[i] > 0 && this.fire[i] <= 900) {
            this.fire[i]++;
         }
      }

      this.apply();
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();

      for (Ah1zDamageModel.System s : Ah1zDamageModel.System.values()) {
         t.putDouble(s.name(), this.model.damage(s));
      }

      t.putIntArray("Fire", this.fire);
      return t;
   }

   public void load(CompoundTag t) {
      for (Ah1zDamageModel.System s : Ah1zDamageModel.System.values()) {
         this.model.set(s, t.getDouble(s.name()));
      }

      int[] f = t.getIntArray("Fire");

      for (int i = 0; i < 2; i++) {
         this.fire[i] = i < f.length ? Math.max(0, Math.min(901, f[i])) : 0;
      }

      this.entity.damageFlags(this.model.flags() | (this.burning(0) ? 1048576 : 0) | (this.burning(1) ? 2097152 : 0));
   }
}
