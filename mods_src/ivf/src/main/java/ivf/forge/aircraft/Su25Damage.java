package ivf.forge.aircraft;

import ivf.aircraft.Su25Aircraft;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.CockpitArmour;
import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.stores.Loadout;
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
import ivf.physics.math.Vec3;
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

public final class Su25Damage {
   public static final int ENGINE_FIRE = 1200;
   public static final int ENGINE_SMOKE = 1200;
   public static final int FIRE_BITS = 22;
   public static final int SMOKE_BITS = 24;
   public static final double BACK = 4.0;
   public static final double AHEAD = 8.0;
   public static final double SHADED = 0.3;
   private static final double NOTHING = 0.25;
   public static final Vec3 COCKPIT_MIN = new Vec3(-0.75, 0.55, 2.5);
   public static final Vec3 COCKPIT_MAX = new Vec3(0.75, 2.5, 5.3);
   private final Su25Entity entity;
   private final Su25DamageModel model = new Su25DamageModel();
   private final int[] fire = new int[2];
   private final double[] jammedAt = new double[Su25Geometry.CONTROLS.size()];
   private int lastBullet;
   private long lastBulletTick;

   Su25Damage(Su25Entity entity) {
      Arrays.fill(this.jammedAt, Double.NaN);
      this.lastBullet = -1;
      this.entity = entity;
   }

   public Su25DamageModel model() {
      return this.model;
   }

   public int fireTicks(int engine) {
      return this.fire[engine];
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
               net.minecraft.world.phys.Vec3 origin = source.getSourcePosition();
               Vec3 axis = origin == null ? Vec3.Z : mts.point().subtract(ForgeGeometry.physics(origin)).normalized();
               this.shot(mts.point().subtract(axis.multiply(4.0)), mts.point().add(axis.multiply(8.0)), amount, null, 700.0, source);
               return this.entity.wreck().hit(amount, source.getMsgId());
            }
         } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            Vec3 origin = CrewProtection.detonation(source);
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

               Vec3 motion = ForgeGeometry.physics(direct.getDeltaMovement());
               if (motion.lengthSquared() > 1.0E-8) {
                  Vec3 line = motion.normalized();
                  Vec3 at = ForgeGeometry.physics(direct.position());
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

   public void round(Vec3 point, Vec3 velocity, ArmorBallistics.Projectile profile, float points, DamageSource source) {
      if (!this.entity.level().isClientSide && points > 0.0F) {
         double speed = velocity.length();
         Vec3 line = speed > 1.0E-6 ? velocity.multiply(1.0 / speed) : Vec3.Y.multiply(-1.0);
         this.shot(point.subtract(line.multiply(0.5)), point.add(line.multiply(1.5)), points, profile, speed, source);
         this.entity.wreck().hit(points, source.getMsgId());
      }
   }

   public void explosion(Vec3 origin, float points, double radius, DamageSource source) {
      if (!this.entity.level().isClientSide && points > 0.0F && radius > 0.0) {
         double share = this.blast(origin, points, radius, source);
         if (points * share >= 0.25) {
            this.entity.wreck().hit((float)(points * share), source.getMsgId());
         }
      }
   }

   public boolean shot(Vec3 start, Vec3 end, double points, ArmorBallistics.Projectile projectile, double speed, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         AircraftHitboxes.Hit hit = this.entity.hitboxCast(start, end);
         if (hit == null) {
            return false;
         } else {
            AircraftHitboxes.Region region = hit.region();
            boolean cockpit = region.kind() == HitboxSpec.Kind.CANOPY || region.id().equals("fuselage") && this.inCockpit(hit.point());
            double pilotPoints = points;
            if (source instanceof WeaponDamage.Source && projectile != null) {
               pilotPoints = projectile.kind() == ArmorBallistics.Kind.HEAT
                  ? points * WeaponBalance.body(projectile) / WeaponBalance.aircraft(projectile, projectile.referenceSpeed())
                  : WeaponBalance.body(projectile, speed);
            }

            if (cockpit) {
               this.wound(pilotPoints, projectile, speed, source);
            }

            List<Su25DamageModel.Effect> effects = this.model.hit(region.id(), points, projectile == null ? Double.NaN : projectile.diameterMm());
            if (Su25Assembly.LOG.isDebugEnabled()) {
               Su25Assembly.LOG
                  .debug(
                     "SU25 {} hit on {} ({} points, now {})",
                     new Object[]{this.entity.physicsId(), region.id(), Math.round(points), Math.round(this.model.damage(region.id()))}
                  );
            }

            this.apply(effects, source.getMsgId());
            return true;
         }
      } else {
         return false;
      }
   }

   public void engineHit(int engine, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         this.apply(this.model.hit(engine == 0 ? "nacelle-left" : "nacelle-right", 70.0, true), source.getMsgId());
      }
   }

   public void strike(String id, double points, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved() && points > 0.0) {
         this.apply(this.model.hit(id, points), source.getMsgId());
         this.entity.wreck().hit((float)points, source.getMsgId());
      }
   }

   private boolean inCockpit(Vec3 point) {
      BodyState root = VehicleWorld.get(this.entity.level()).physics().state(this.entity.assembly().fuselage());
      Vec3 p = root.rotation().conjugate().rotate(point.subtract(root.position()));
      return p.x() >= COCKPIT_MIN.x()
         && p.x() <= COCKPIT_MAX.x()
         && p.y() >= COCKPIT_MIN.y()
         && p.y() <= COCKPIT_MAX.y()
         && p.z() >= COCKPIT_MIN.z()
         && p.z() <= COCKPIT_MAX.z();
   }

   private boolean exposed() {
      AnimationState a = this.entity.animations();
      int i = a.index("kabina");
      return i < 0 || a.gone(i) || a.amount(i, 1.0) > 0.5;
   }

   public double pilotShare(ArmorBallistics.Projectile projectile, double speed) {
      return this.exposed() ? 1.0 : CockpitArmour.share(projectile, speed);
   }

   public double pilotBlastShare() {
      return this.exposed() ? 1.0 : CockpitArmour.blastShare();
   }

   private void wound(double points, ArmorBallistics.Projectile projectile, double speed, DamageSource source) {
      LivingEntity pilot = this.entity.getControllingPassenger();
      if (pilot != null && pilot.isAlive() && source.getEntity() != pilot) {
         double share = this.pilotShare(projectile, speed);
         double harm = points * share;
         Su25Assembly.LOG
            .info(
               String.format(
                  Locale.ROOT,
                  "SU25 %s cockpit hit: %.0f points, %.0f mm of penetration at %.0f m/s, %.0f %% through the armour",
                  this.entity.physicsId(),
                  points,
                  projectile == null ? 0.0 : projectile.penetrationMm(),
                  speed,
                  share * 100.0
               )
            );
         if (!(harm < 0.05) && CrewProtection.carried(pilot, source)) {
            CrewProtection.hurtResolved(pilot, source, (float)harm);
         }
      }
   }

   public double blast(Vec3 origin, double points, double radius, DamageSource source) {
      if (!this.entity.level().isClientSide && !this.entity.isRemoved()) {
         Map<String, BodyState> poses = VehicleWorld.get(this.entity.level()).physics().snapshot().bodies();
         BodyState root = poses.get(this.entity.assembly().fuselage().id());
         if (root == null) {
            return 0.0;
         } else {
            double centre = origin.subtract(root.position()).length();
            HashMap<String, Double> shares = new HashMap<>();

            for (AircraftHitboxes.Region region : AircraftHitboxes.regions(this.entity)) {
               if (region.kind() != HitboxSpec.Kind.SEAT
                  && region.kind() != HitboxSpec.Kind.CANOPY
                  && Su25DamageModel.component(region.id()) != null
                  && AircraftHitboxes.live(this.entity, region, 1.0)) {
                  BodyState pose = AircraftHitboxes.place(this.entity, region, poses.get(region.body().id()), 1.0);
                  if (pose != null) {
                     double nearest = Double.MAX_VALUE;
                     Vec3 aim = null;

                     for (ShapeChild solid : region.spec().shapes()) {
                        Vec3 local = solid.position().add(solid.rotation().rotate(solid.shape() instanceof ConvexPolyhedron hull ? hull.center() : Vec3.ZERO));
                        Vec3 p = pose.worldPoint(local);
                        double d = Math.max(0.0, p.subtract(origin).length() - 0.5 * solid.shape().radiusBound());
                        if (d < nearest) {
                           nearest = d;
                           aim = p;
                        }
                     }

                     if (aim != null) {
                        double share = radius > 0.0 ? Math.max(0.0, 1.0 - nearest / radius) : Su25DamageModel.blastShare(centre, nearest);
                        if (share > 0.0) {
                           AircraftHitboxes.Hit first = AircraftHitboxes.cast(this.entity, poses, 1.0, origin, aim, r -> r.kind() != HitboxSpec.Kind.SEAT);
                           if (first != null
                              && first.region() != region
                              && !first.region().id().equals(region.id())
                              && !first.region().body().equals(region.body())) {
                              share *= 0.3;
                           }

                           shares.merge(region.id(), share, Math::max);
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
                  this.apply(this.model.hit(e.getKey(), p, true), source.getMsgId());
               }
            }

            return most;
         }
      } else {
         return 0.0;
      }
   }

   private void apply(List<Su25DamageModel.Effect> effects, String why) {
      Su25Assembly assembly = this.entity.assembly();
      Su25Aircraft a = assembly.aircraft();

      for (Su25DamageModel.Effect e : effects) {
         String what = switch (e.type()) {
            case TORN_OFF -> {
               a.airframe().tearOff(e.part());
               if (e.part() == Su25Part.WING_LEFT) {
                  a.fuel().set(2, 0.0);
               } else if (e.part() == Su25Part.WING_RIGHT) {
                  a.fuel().set(3, 0.0);
               }

               yield e.part().name().toLowerCase(Locale.ROOT) + " shot off";
            }
            case ENGINE_DESTROYED -> {
               a.airframe().engine(e.index()).destroy();
               if (this.fire[e.index()] == 0) {
                  this.fire[e.index()] = 1;
               }

               yield (e.index() == 0 ? "left" : "right") + " engine destroyed, burning";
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
               a.airframe().actuators().jam(e.index());
               this.jammedAt[e.index()] = a.airframe().deflection(e.component().id());
               yield "control surface "
                  + e.component().id()
                  + " jammed at "
                  + String.format(Locale.ROOT, "%.1f", Math.toDegrees(this.jammedAt[e.index()]))
                  + " deg";
            }
            case STORE_DESTROYED -> {
               Loadout.Slot slot = a.rack().loadout().slot(e.index());
               if (!slot.empty()) {
                  a.rack().unload(e.index());
               }

               this.model.storeChanged(e.index());
               yield "store on station " + (e.index() + 1) + " destroyed" + (slot.empty() ? "" : " (" + slot.type().id() + ")");
            }
            case STORE_FALLS -> {
               Loadout.Slot slot = a.rack().loadout().slot(e.index());
               if (!slot.empty() && !assembly.jettison(e.index())) {
                  a.rack().unload(e.index());
               }

               this.model.storeChanged(e.index());
               yield "pylon " + (e.index() + 1) + " shot through" + (slot.empty() ? "" : ", its " + slot.type().id() + " falls");
            }
         };
         Su25Assembly.LOG.info("SU25 {} {} (by {})", new Object[]{this.entity.physicsId(), what, why});
      }

      this.strengths(a);
      this.sync();
   }

   private void strengths(Su25Aircraft a) {
      for (Su25Part part : Su25Part.values()) {
         if (part != Su25Part.FUSELAGE && !this.model.tornOff(part)) {
            a.airframe().strength(part, this.model.strength(part));
         }
      }
   }

   void restore(Su25Aircraft a) {
      for (Su25DamageModel.Effect e : this.model.standing()) {
         switch (e.type()) {
            case TORN_OFF:
               a.airframe().tearOff(e.part());
               break;
            case ENGINE_DESTROYED:
               a.airframe().engine(e.index()).destroy();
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

   public boolean mend(String id, double points) {
      Su25DamageModel.Component c = Su25DamageModel.component(id);
      if (c != null && !this.entity.level().isClientSide && !this.entity.isRemoved() && points > 0.0) {
         List<Su25DamageModel.Effect> before = this.model.standing();
         HashMap<String, Double> parts = new HashMap<>(this.model.save());
         double left = this.model.damage(id) - points;
         if (left > 0.0) {
            parts.put(id, left);
         } else {
            parts.remove(id);
         }

         this.model.load(parts);
         boolean lasting = !this.model.standing().containsAll(before);
         if (c.kind() == HitboxSpec.Kind.ENGINE && !this.model.engineDestroyed(c.index())) {
            this.fire[c.index()] = 0;
         }

         if (c.kind() == HitboxSpec.Kind.CONTROL && !this.model.surfaceJammed(c.index())) {
            this.jammedAt[c.index()] = Double.NaN;
         }

         if (!lasting) {
            this.strengths(this.entity.assembly().aircraft());
         }

         this.sync();
         return lasting;
      } else {
         return false;
      }
   }

   void groundStrike(Su25Part part) {
      if (part != Su25Part.FUSELAGE && !this.model.tornOff(part)) {
         Su25DamageModel.Component c = Su25DamageModel.component(Su25DamageModel.id(part));
         if (c != null) {
            this.apply(this.model.hit(c.id(), c.failure() * 1.05), "a ground strike");
         }
      }
   }

   void foldGear(int leg) {
      this.apply(this.model.hit("gear/" + Su25DamageModel.LEGS.get(leg), 73.5), "the break-up");
   }

   public boolean wounded(Su25Part part) {
      return this.model.damage(Su25DamageModel.id(part)) > 0.0;
   }

   void tick() {
      boolean changed = false;

      for (int i = 0; i < 2; i++) {
         if (this.fire[i] > 0 && this.fire[i] <= 2400) {
            this.fire[i]++;
            if (this.fire[i] == 1201 || this.fire[i] == 2401) {
               changed = true;
            }
         }
      }

      if (changed) {
         this.sync();
      }
   }

   public int flags() {
      int f = this.model.flags();

      for (int i = 0; i < 2; i++) {
         if (this.fire[i] > 0 && this.fire[i] <= 1200) {
            f |= 1 << 22 + i;
         } else if (this.fire[i] > 1200 && this.fire[i] <= 2400) {
            f |= 1 << 24 + i;
         }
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
      t.putIntArray("Fire", (int[])this.fire.clone());
      CompoundTag surfaces = new CompoundTag();

      for (int k = 0; k < this.jammedAt.length; k++) {
         if (Double.isFinite(this.jammedAt[k])) {
            surfaces.putDouble(Su25Geometry.CONTROLS.get(k).object(), this.jammedAt[k]);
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
         int[] f = t.getIntArray("Fire");

         for (int i = 0; i < Math.min(2, f.length); i++) {
            this.fire[i] = Math.max(0, f[i]);
         }

         CompoundTag surfaces = t.getCompound("Surfaces");

         for (int k = 0; k < this.jammedAt.length; k++) {
            String key = Su25Geometry.CONTROLS.get(k).object();
            double v = surfaces.contains(key, 6) ? surfaces.getDouble(key) : Double.NaN;
            this.jammedAt[k] = Double.isFinite(v) && Math.abs(v) < 1.0 ? v : Double.NaN;
         }

         this.sync();
      }
   }
}
