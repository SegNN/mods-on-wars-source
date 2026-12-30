package ivf.forge.aircraft.weapons;

import ivf.aircraft.ah1z.Ah1zArmament;
import ivf.aircraft.weapons.Blast;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.VehicleArmor;
import ivf.physics.math.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class AircraftBlast {
   public static final double COVER = 0.2;
   static final double HELLFIRE_HITS = 1.7;

   private AircraftBlast() {
   }

   public static DamageSource source(ServerLevel level, Entity weapon, LivingEntity shooter, Vec3 centre) {
      return WeaponDamage.explosion(level, weapon, shooter, centre);
   }

   public static AircraftBlast.Result detonate(ServerLevel level, Entity weapon, LivingEntity shooter, Vec3 centre, Blast blast, double depth, boolean ground) {
      return detonate(level, weapon, shooter, centre, blast, depth, ground, WeaponFx.of(blast));
   }

   public static AircraftBlast.Result detonate(
      ServerLevel level, Entity weapon, LivingEntity shooter, Vec3 centre, Blast blast, double depth, boolean ground, WeaponFx.Warhead look
   ) {
      return detonate(level, weapon, shooter, centre, blast, depth, ground, look, WeaponDamage.explosion(level, weapon, shooter, centre));
   }

   public static AircraftBlast.Result detonate(
      ServerLevel level,
      Entity weapon,
      LivingEntity shooter,
      Vec3 centre,
      Blast blast,
      double depth,
      boolean ground,
      WeaponFx.Warhead look,
      WeaponDamage.Source source
   ) {
      WeaponDamage.Batch batch = WeaponDamage.batch();

      AircraftBlast.Result var11;
      try {
         var11 = resolved(level, weapon, shooter, centre, blast, depth, ground, look, source);
      } finally {
         batch.close();
      }

      return var11;
   }

   private static AircraftBlast.Result resolved(
      ServerLevel level,
      Entity weapon,
      LivingEntity shooter,
      Vec3 centre,
      Blast blast,
      double depth,
      boolean ground,
      WeaponFx.Warhead look,
      DamageSource source
   ) {
      double side = Blast.buried(depth);
      Vec3 eye = ground ? centre.add(new Vec3(0.0, 0.6, 0.0)) : centre;
      net.minecraft.world.phys.Vec3 eyeMc = new net.minecraft.world.phys.Vec3(eye.x(), eye.y(), eye.z());
      int living = 0;
      int vehicles = 0;
      int aircraft = 0;
      double reach = blast.reach();
      AABB area = new AABB(centre.x() - reach, centre.y() - reach, centre.z() - reach, centre.x() + reach, centre.y() + reach, centre.z() + reach);

      for (AircraftEntity a : level.getEntitiesOfClass(AircraftEntity.class, area.inflate(15.0), e -> e.isAlive())) {
         a.blast(centre, blast.aircraftPoints() * side, blast.aircraftRadius(), source);
         aircraft++;
      }

      for (Entity e : level.getEntities((Entity)null, area, ex -> ex.isAlive() && !(ex instanceof AircraftEntity))) {
         if (e instanceof HumveeEntity || e instanceof Bmp2Entity) {
            double d = nearest(e.getBoundingBox(), centre);
            double f = Blast.falloff(d, blast.vehicleRadius()) * side;
            if (f > 0.0) {
               f *= covered(level, eyeMc, e) ? 0.2 : 1.0;
               double hullShare = CrewProtection.largeBlastHullShare(e, eye, blast.partJoules() * side);
               boolean hellfire = blast == Ah1zArmament.HELLFIRE_BLAST;
               if (e instanceof Bmp2Entity t) {
                  TrackedBallistics.blast(t, centre, blast.partJoules() * f, source);
                  WeaponDamage.hull(t, source, hellfire ? (float)(t.maxHull() * f / 1.7) : (float)(blast.hullPoints() * f * t.hullScale() * hullShare));
               } else if (e instanceof HumveeEntity h) {
                  BallisticDamage.blast(h, centre, blast.partJoules() * f, source);
                  WeaponDamage.hull(
                     h, source, hellfire ? (float)(400.0 * f / 1.7) : (float)(blast.hullPoints() * f * VehicleArmor.hullScale(h.variant()) * hullShare)
                  );
               }

               vehicles++;
            }
         } else if (e instanceof LivingEntity man && !(man instanceof Player p && (p.isSpectator() || p.isCreative() && p.getAbilities().invulnerable))) {
            net.minecraft.world.phys.Vec3 c = e.getBoundingBox().getCenter();
            double d = new Vec3(c.x, c.y, c.z).subtract(centre).length();
            double f = Blast.falloff(d, blast.entityRadius()) * side;
            if (f > 0.0) {
               double share = CrewProtection.vehicleOf(e) != null
                  ? CrewProtection.blastShare(e, centre)
                  : (CrewProtection.airframeOf(e) != null ? CrewProtection.airframeOf(e).crewBlastShare(e) : (covered(level, eyeMc, e) ? 0.2 : 1.0));
               float amount = (float)(blast.entityPoints() * f * share);
               if (amount > 0.05 && CrewProtection.hurtResolved(e, source, amount)) {
                  living++;
               }

               if (e.getVehicle() == null) {
                  net.minecraft.world.phys.Vec3 away = e.position().subtract(eyeMc);
                  if (away.lengthSqr() > 1.0E-6) {
                     e.setDeltaMovement(e.getDeltaMovement().add(away.normalize().scale(Math.sqrt(f) * 1.2 * Math.min(2.0, blast.visualScale()))));
                  }

                  e.hurtMarked = true;
               }
            }
         }
      }

      float pitch = (float)Math.max(0.5, Math.min(1.2, 1.05 - 0.1 * blast.visualScale())) + level.random.nextFloat() * 0.06F;
      VehicleWorld world = VehicleWorld.find(level);
      long step = weapon != null && world != null ? world.physics().stepIndex() : -1L;
      if (step >= 0L) {
         VehicleAudioNetwork.emit(level, look.sound(ground), centre.add(new Vec3(0.0, 1.0, 0.0)), pitch, weapon.getUUID(), step);
      } else {
         VehicleAudioNetwork.emit(level, look.sound(ground), centre.add(new Vec3(0.0, 1.0, 0.0)), pitch);
      }

      AircraftWeaponNetwork.blast(
         level,
         new AircraftWeaponNetwork.BlastFx(centre, (float)blast.visualScale(), ground, depth > 0.1, look.ordinal(), step < 0L ? null : weapon.getUUID(), step)
      );
      return new AircraftBlast.Result(living, vehicles, aircraft);
   }

   private static boolean covered(ServerLevel level, net.minecraft.world.phys.Vec3 from, Entity target) {
      net.minecraft.world.phys.Vec3 to = target.getBoundingBox().getCenter();
      BlockHitResult hit = new AircraftLock.Loaded(level).clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, target));
      return hit.getType() != Type.MISS && hit.getLocation().distanceTo(to) > 0.3;
   }

   public static double nearest(AABB box, Vec3 p) {
      double x = Math.max(box.minX - p.x(), Math.max(0.0, p.x() - box.maxX));
      double y = Math.max(box.minY - p.y(), Math.max(0.0, p.y() - box.maxY));
      double z = Math.max(box.minZ - p.z(), Math.max(0.0, p.z() - box.maxZ));
      return Math.sqrt(x * x + y * y + z * z);
   }

   public record Result(int living, int vehicles, int aircraft) {
   }
}
