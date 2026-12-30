package ivf.forge.aircraft.f16;

import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16DamageModel;
import ivf.aircraft.f16.F16Geometry;
import ivf.aircraft.f16.F16Part;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.HitboxSpec;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.MtsWeaponHit;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class F16Damage {
   public static final int ENGINE_FIRE = 1200;
   public static final int ENGINE_SMOKE = 1200;
   public static final int FIRE_BIT = 22;
   public static final int SMOKE_BIT = 23;
   public static final double BACK = 4.0;
   public static final double AHEAD = 8.0;
   public static final double SHADED = 0.3;
   private static final double NOTHING = 0.25;
   private final F16Entity entity;
   private final F16DamageModel model = new F16DamageModel();
   private int fire;
   private final double[] jammedAt = new double[F16Geometry.CONTROLS.size()];
   private int lastBullet;
   private long lastBulletTick;

   F16Damage(F16Entity entity) {
      Arrays.fill(this.jammedAt, Double.NaN);
      this.lastBullet = -1;
      this.entity = entity;
   }

   public F16DamageModel model() {
      return this.model;
   }

   public int fireTicks() {
      return this.fire;
   }

   public double jammedAt(int control) {
      return this.jammedAt[control];
   }

   boolean hurt(DamageSource source, float amount) {
      if (amount > 0.0F && Float.isFinite(amount)) {
         MtsWeaponHit.Hit mts = MtsWeaponHit.read(source);
         if (mts != null) {
            if (mts.explosion()) {
               this.blast(mts.point(), amount, 0.0, source);
               return this.entity.wreck().hit(amount, source.getMsgId());
            } else if (mts.velocity() != null) {
               this.round(mts.point(), mts.velocity(), null, amount, source);
               return true;
            } else {
               Vec3 origin = source.getSourcePosition();
               ivf.physics.math.Vec3 axis = origin == null ? ivf.physics.math.Vec3.Z : mts.point().subtract(ForgeGeometry.physics(origin)).normalized();
               this.shot(mts.point().subtract(axis.multiply(4.0)), mts.point().add(axis.multiply(8.0)), amount, null, 700.0, source);
               return this.entity.wreck().hit(amount, source.getMsgId());
            }
         } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            ivf.physics.math.Vec3 origin = CrewProtection.detonation(source);
            if (origin != null) {
               this.blast(origin, amount, 0.0, source);
            }

            return this.entity.wreck().hit(amount, source.getMsgId());
         } else {
            Entity direct = source.getDirectEntity();
            boolean bullet = BallisticDamage.gunBullet(source);
            if (direct != null && direct != source.getEntity() && (direct instanceof Projectile || bullet)) {
               if (bullet) {
                  long now = this.entity.level().getGameTime();
                  if (direct.getId() == this.lastBullet && now - this.lastBulletTick <= 2L) {
                     return true;
                  }

                  this.lastBullet = direct.getId();
                  this.lastBulletTick = now;
                  amount = (float)MountedWeapons.fullDamage(direct, amount);
               }

               ivf.physics.math.Vec3 motion = ForgeGeometry.physics(direct.getDeltaMovement());
               if (motion.lengthSquared() > 1.0E-8) {
                  ivf.physics.math.Vec3 line = motion.normalized();
                  ivf.physics.math.Vec3 at = ForgeGeometry.physics(direct.position());
                  this.shot(
                     at.subtract(line.multiply(4.0)),
                     at.add(line.multiply(8.0 + motion.length())),
                     amount,
                     CrewProtection.profile(source, amount),
                     CrewProtection.speed(source),
                     source
                  );
               }
            }

            return this.entity.wreck().hit(amount, source.getMsgId());
         }
      } else {
         return false;
      }
   }

   public void round(ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      if (!this.entity.level().isClientSide && points > 0.0F) {
         double speed = velocity.length();
         ivf.physics.math.Vec3 line = speed > 1.0E-6 ? velocity.multiply(1.0 / speed) : ivf.physics.math.Vec3.Y.multiply(-1.0);
         this.shot(point.subtract(line.multiply(0.5)), point.add(line.multiply(1.5)), points, profile, speed, source);
         this.entity.wreck().hit(points, source.getMsgId());
      }
   }

   public void explosion(ivf.physics.math.Vec3 origin, float points, double radius, DamageSource source) {
      if (!this.entity.level().isClientSide && points > 0.0F && radius > 0.0) {
         double share = this.blast(origin, points, radius, source);
         if (points * share >= 0.25) {
            this.entity.wreck().hit((float)(points * share), source.getMsgId());
         }
      }
   }

   public boolean shot(
      ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 end, double points, ArmorBallistics.Projectile projectile, double speed, DamageSource source
   ) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         AircraftHitboxes.Hit hit = this.entity.hitboxCast(start, end);
         if (hit == null) {
            return false;
         } else {
            AircraftHitboxes.Region region = hit.region();
            ivf.physics.math.Vec3 local = this.local(hit.point());
            boolean cockpit = region.kind() == HitboxSpec.Kind.CANOPY || region.id().equals("fuselage") && local != null && F16DamageModel.inCockpit(local);
            double pilotPoints = points;
            if (source instanceof WeaponDamage.Source && projectile != null) {
               pilotPoints = projectile.kind() == ArmorBallistics.Kind.HEAT
                  ? points * WeaponBalance.body(projectile) / WeaponBalance.aircraft(projectile, projectile.referenceSpeed())
                  : WeaponBalance.body(projectile, speed);
            }

            if (cockpit) {
               this.wound(pilotPoints, projectile, source);
            }

            String id = F16DamageModel.route(region.id(), local);
            double calibre = projectile == null ? Double.NaN : projectile.diameterMm();
            List<F16DamageModel.Effect> effects = this.model.hit(id, points, calibre);
            if (id.equals("engine") && region.id().equals("tail")) {
               effects.addAll(this.model.hit("tail", points, calibre));
            }

            if (F16Assembly.LOG.isDebugEnabled()) {
               F16Assembly.LOG
                  .debug(
                     "F16 {} hit on {} as {} ({} points, now {})",
                     new Object[]{this.entity.physicsId(), region.id(), id, Math.round(points), Math.round(this.model.damage(id))}
                  );
            }

            this.apply(effects, source.getMsgId());
            return true;
         }
      } else {
         return false;
      }
   }

   public void engineHit(DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         this.apply(this.model.blast("engine", 45.0), source.getMsgId());
      }
   }

   public void strike(String id, double points, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved() && points > 0.0) {
         this.apply(this.model.blast(id, points), source.getMsgId());
         this.entity.wreck().hit((float)points, source.getMsgId());
      }
   }

   private ivf.physics.math.Vec3 local(ivf.physics.math.Vec3 point) {
      PhysicsWorld world = VehicleWorld.get(this.entity.level()).physics();
      if (!world.containsBody(this.entity.assembly().fuselage().id())) {
         return null;
      } else {
         BodyState root = world.state(this.entity.assembly().fuselage());
         return root.rotation().conjugate().rotate(point.subtract(root.position()));
      }
   }

   private boolean exposed() {
      AnimationState a = this.entity.animations();
      int i = a.index("canopy");
      return i < 0 || a.gone(i) || a.amount(i, 1.0) > 0.5;
   }

   public double pilotShare(ArmorBallistics.Projectile projectile, double speed) {
      return 1.0;
   }

   public double pilotBlastShare() {
      return this.exposed() ? 1.0 : F16DamageModel.PILOT_BLAST;
   }

   private void wound(double points, ArmorBallistics.Projectile projectile, DamageSource source) {
      LivingEntity pilot = this.entity.getControllingPassenger();
      if (pilot != null && pilot.isAlive() && source.getEntity() != pilot) {
         F16Assembly.LOG.info(String.format(Locale.ROOT, "F16 %s cockpit hit: %.0f points", this.entity.physicsId(), points));
         if (!(points < 0.05) && CrewProtection.carried(pilot, source)) {
            CrewProtection.hurtResolved(pilot, source, (float)points);
         }
      }
   }

   public double blast(ivf.physics.math.Vec3 origin, double points, double radius, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         Map<String, BodyState> poses = VehicleWorld.get(this.entity.level()).physics().snapshot().bodies();
         BodyState root = poses.get(this.entity.assembly().fuselage().id());
         if (root == null) {
            return 0.0;
         } else {
            double centre = origin.subtract(root.position()).length();
            HashMap<String, Double> shares = new HashMap<>();

            for (AircraftHitboxes.Region region : AircraftHitboxes.regions(this.entity)) {
               if (region.kind() != HitboxSpec.Kind.SEAT && region.kind() != HitboxSpec.Kind.CANOPY && AircraftHitboxes.live(this.entity, region, 1.0)) {
                  BodyState pose = AircraftHitboxes.place(this.entity, region, poses.get(region.body().id()), 1.0);
                  if (pose != null) {
                     double nearest = Double.MAX_VALUE;
                     ivf.physics.math.Vec3 aim = null;

                     for (ShapeChild solid : region.spec().shapes()) {
                        ivf.physics.math.Vec3 local = solid.position()
                           .add(solid.rotation().rotate(solid.shape() instanceof ConvexPolyhedron hull ? hull.center() : ivf.physics.math.Vec3.ZERO));
                        ivf.physics.math.Vec3 p = pose.worldPoint(local);
                        double d = Math.max(0.0, p.subtract(origin).length() - 0.5 * solid.shape().radiusBound());
                        if (d < nearest) {
                           nearest = d;
                           aim = p;
                        }
                     }

                     if (aim != null) {
                        ivf.physics.math.Vec3 at = this.local(aim);
                        String id = F16DamageModel.route(region.id(), at);
                        if (F16DamageModel.component(id) != null) {
                           double share = radius > 0.0 ? Math.max(0.0, 1.0 - nearest / radius) : Su25DamageModel.blastShare(centre, nearest);
                           if (share > 0.0) {
                              AircraftHitboxes.Hit first = AircraftHitboxes.cast(this.entity, poses, 1.0, origin, aim, r -> r.kind() != HitboxSpec.Kind.SEAT);
                              if (first != null
                                 && first.region() != region
                                 && !first.region().id().equals(region.id())
                                 && !first.region().body().equals(region.body())) {
                                 share *= 0.3;
                              }

                              shares.merge(id, share, Math::max);
                           }
                        }
                     }
                  }
               }
            }

            double most = 0.0;

            for (Entry<String, Double> e : shares.entrySet()) {
               double p = points * e.getValue();
               most = Math.max(most, e.getValue());
               if (p >= 0.25) {
                  this.apply(this.model.blast(e.getKey(), p), source.getMsgId());
               }
            }

            return most;
         }
      } else {
         return 0.0;
      }
   }

   private void apply(List<F16DamageModel.Effect> effects, String why) {
      F16Aircraft a = this.entity.assembly().aircraft();

      for (F16DamageModel.Effect e : effects) {
         String what = switch (e.type()) {
            case TORN_OFF -> {
               a.airframe().tearOff(e.part());
               if (e.part() == F16Part.WING_LEFT || e.part() == F16Part.WING_RIGHT) {
                  a.setFuel(a.fuel() - 444.50000000000006);
               }

               yield F16DamageModel.id(e.part()) + " shot off";
            }
            case ENGINE_DESTROYED -> {
               a.airframe().engine().destroy();
               this.entity.engineDead();
               if (this.fire == 0) {
                  this.fire = 1;
               }

               yield "engine destroyed, burning";
            }
            case GEAR_JAMMED -> {
               a.gear().jam(a.gear().legs().get(e.index()));
               yield "gear leg " + e.component().id() + " jammed";
            }
            case GEAR_COLLAPSED -> {
               a.gear().collapse(a.gear().legs().get(e.index()));
               yield "gear leg " + e.component().id() + " shot away";
            }
            case SURFACE_JAMMED -> {
               String object = F16Geometry.CONTROLS.get(e.index()).object();
               a.airframe().actuators().jam(e.index());
               this.jammedAt[e.index()] = a.airframe().deflection(object);
               yield "control surface " + object + " jammed at " + String.format(Locale.ROOT, "%.1f", Math.toDegrees(this.jammedAt[e.index()])) + " deg";
            }
         };
         F16Assembly.LOG.info("F16 {} {} (by {})", new Object[]{this.entity.physicsId(), what, why});
      }

      this.strengths(a);
      this.sync();
   }

   private void strengths(F16Aircraft a) {
      for (F16Part part : F16Part.values()) {
         if (part != F16Part.FUSELAGE && !this.model.tornOff(part)) {
            a.airframe().strength(part, this.model.strength(part));
         }
      }
   }

   void restore(F16Aircraft a) {
      for (F16DamageModel.Effect e : this.model.standing()) {
         switch (e.type()) {
            case TORN_OFF:
               a.airframe().tearOff(e.part());
               break;
            case ENGINE_DESTROYED:
               a.airframe().engine().destroy();
               break;
            case GEAR_JAMMED:
               a.gear().jam(a.gear().legs().get(e.index()));
               break;
            case GEAR_COLLAPSED:
               a.gear().collapse(a.gear().legs().get(e.index()));
               break;
            case SURFACE_JAMMED:
               a.airframe().actuators().jam(e.index(), this.jammedAt[e.index()]);
         }
      }

      this.strengths(a);
   }

   void groundStrike(F16Part part) {
      if (part != F16Part.FUSELAGE && !this.model.tornOff(part)) {
         F16DamageModel.Component c = F16DamageModel.component(F16DamageModel.id(part));
         if (c != null) {
            this.apply(this.model.hit(c.id(), c.failure() * 1.05), "a ground strike");
         }
      }
   }

   void foldGear(int leg) {
      this.apply(this.model.hit("gear/" + F16DamageModel.LEGS.get(leg), 52.5), "the break-up");
   }

   public boolean wounded(F16Part part) {
      return this.model.damage(F16DamageModel.id(part)) > 0.0;
   }

   void tick() {
      if (this.fire > 0 && this.fire <= 2400) {
         this.fire++;
         if (this.fire == 1201 || this.fire == 2401) {
            this.sync();
         }
      }
   }

   public int flags() {
      int f = this.model.flags();
      if (this.fire > 0 && this.fire <= 1200) {
         f |= 4194304;
      } else if (this.fire > 1200 && this.fire <= 2400) {
         f |= 8388608;
      }

      return f;
   }

   private void sync() {
      this.entity.damageFlags(this.flags());
   }

   void save(CompoundTag tag) {
      CompoundTag parts = new CompoundTag();

      for (Entry<String, Double> e : this.model.save().entrySet()) {
         parts.putDouble(e.getKey(), e.getValue());
      }

      CompoundTag t = new CompoundTag();
      t.put("Parts", parts);
      t.putInt("Fire", this.fire);
      CompoundTag surfaces = new CompoundTag();

      for (int k = 0; k < this.jammedAt.length; k++) {
         if (Double.isFinite(this.jammedAt[k])) {
            surfaces.putDouble(F16Geometry.CONTROLS.get(k).object(), this.jammedAt[k]);
         }
      }

      t.put("Surfaces", surfaces);
      tag.put("Damage", t);
   }

   void load(CompoundTag tag) {
      if (tag.contains("Damage", 10)) {
         CompoundTag t = tag.getCompound("Damage");
         CompoundTag parts = t.getCompound("Parts");
         HashMap<String, Double> map = new HashMap<>();

         for (String key : parts.getAllKeys()) {
            map.put(key, parts.getDouble(key));
         }

         this.model.load(map);
         this.fire = Math.max(0, t.getInt("Fire"));
         CompoundTag surfaces = t.getCompound("Surfaces");

         for (int k = 0; k < this.jammedAt.length; k++) {
            String key = F16Geometry.CONTROLS.get(k).object();
            double v = surfaces.contains(key, 6) ? surfaces.getDouble(key) : Double.NaN;
            this.jammedAt[k] = Double.isFinite(v) && Math.abs(v) < 1.0 ? v : Double.NaN;
         }

         this.sync();
      }
   }
}
