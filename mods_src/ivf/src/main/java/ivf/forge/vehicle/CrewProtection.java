package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.MtsWeaponHit;
import ivf.humvee.BulletRules;
import ivf.humvee.HumveePicker;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class CrewProtection {
   public static final double FRAGMENT_MM = 2.0;
   public static final double PLAIN_GLASS_MM = 20.0;
   public static final double ARMOURED_GLASS_STEEL = 0.32;
   private static final double NOTHING = 0.001;
   private static final double TRACE_BACK = 4.0;
   public static final double SEATED_BELOW_HIP = 0.15;
   public static final double SEATED_ABOVE_HIP = 0.9;
   public static final double SEATED_HALF_WIDTH = 0.25;
   private static int resolving;
   private static final Map<CrewProtection.BulletKey, Long> CARRIED = new HashMap<>();
   private static final Map<CrewProtection.BulletKey, Long> DIRECT = new HashMap<>();
   private static final Map<CrewProtection.BulletKey, Long> SCALED = new HashMap<>();
   private static final Map<Object, Set<UUID>> MTS_HITS = new IdentityHashMap<>();
   private static final Map<DamageSource, ivf.physics.math.Vec3> DETONATIONS = new IdentityHashMap<>();
   private static final Map<Entity, CrewProtection.Pending> PENDING = new IdentityHashMap<>();

   private CrewProtection() {
   }

   public static Entity vehicleOf(Entity rider) {
      if (rider == null) {
         return null;
      } else {
         Entity root = rider.getRootVehicle();
         return root == rider || !(root instanceof HumveeEntity) && !(root instanceof Bmp2Entity) ? null : root;
      }
   }

   public static double steel(ArmorBallistics.Material material, double thicknessMm) {
      return material == ArmorBallistics.Material.GLASS ? (thicknessMm <= 20.0 ? 0.0 : thicknessMm * 0.32) : thicknessMm * material.resistance;
   }

   public static double fragmentShare(ArmorBallistics.Material material, double thicknessMm) {
      return Math.exp(-steel(material, thicknessMm) / 2.0);
   }

   public static List<CrewProtection.Wall> walls(Entity vehicle, ivf.physics.math.Vec3 from, ivf.physics.math.Vec3 to) {
      record Leaf(
         double enter,
         double exit,
         ivf.physics.math.Vec3 point,
         ivf.physics.math.Vec3 normal,
         ivf.physics.math.Vec3 velocity,
         ArmorBallistics.Material material,
         double thickness,
         double fragments
      ) {
      }

      ArrayList<Leaf> leaves = new ArrayList<>();
      if (vehicle instanceof HumveeEntity humvee && !humvee.isRemoved()) {
         for (HumveePicker.BallisticHit hit : VehicleWorld.get(humvee.level()).ballistic(humvee, from, to)) {
            leaves.add(
               new Leaf(
                  hit.fraction(),
                  hit.exit(),
                  hit.point(),
                  hit.normal(),
                  hit.surfaceVelocity(),
                  hit.material(),
                  hit.thicknessMm(),
                  fragments(vehicle, hit.layer(), hit.material(), hit.thicknessMm())
               )
            );
         }
      } else if (vehicle instanceof Bmp2Entity tracked && !tracked.isRemoved()) {
         for (TrackedBallistics.Hit hit : tracked.assembly().ballistics().cast(from, to)) {
            leaves.add(
               new Leaf(
                  hit.fraction(),
                  hit.exit(),
                  hit.point(),
                  hit.normal(),
                  hit.velocity(),
                  hit.material(),
                  hit.thicknessMm(),
                  fragments(vehicle, hit.layer(), hit.material(), hit.thicknessMm())
               )
            );
         }
      }

      leaves.removeIf(l -> l.enter() >= 1.0 || l.thickness() <= 0.0);
      leaves.sort(Comparator.comparingDouble(Leaf::enter));
      ArrayList<CrewProtection.Wall> walls = new ArrayList<>();
      double exit = -1.0;
      Leaf first = null;
      double thickness = 0.0;
      double fragments = 1.0;
      ArmorBallistics.Material material = null;

      for (Leaf leaf : leaves) {
         if (first != null && leaf.enter() <= exit + 1.0E-6) {
            exit = Math.max(exit, leaf.exit());
            if (leaf.thickness() * leaf.material().resistance > thickness * material.resistance) {
               thickness = leaf.thickness();
               material = leaf.material();
            }

            fragments = Math.min(fragments, leaf.fragments());
         } else {
            if (first != null) {
               walls.add(new CrewProtection.Wall(first.enter(), first.point(), first.normal(), first.velocity(), material, thickness, fragments));
            }

            first = leaf;
            exit = leaf.exit();
            thickness = leaf.thickness();
            material = leaf.material();
            fragments = leaf.fragments();
         }
      }

      if (first != null) {
         walls.add(new CrewProtection.Wall(first.enter(), first.point(), first.normal(), first.velocity(), material, thickness, fragments));
      }

      return walls;
   }

   private static double fragments(Entity vehicle, String layer, ArmorBallistics.Material material, double thicknessMm) {
      String cover = KitGuard.cover(layer);
      return cover == null ? fragmentShare(material, thicknessMm) : KitGuard.fragments(vehicle, cover);
   }

   public static double blastTransmission(Entity vehicle, ivf.physics.math.Vec3 from, ivf.physics.math.Vec3 to) {
      double share = 1.0;

      for (CrewProtection.Wall wall : walls(vehicle, from, to)) {
         share *= wall.fragments();
      }

      return share;
   }

   public static double largeBlastHullShare(Entity vehicle, ivf.physics.math.Vec3 from, double partJoules) {
      ivf.physics.math.Vec3 to = ForgeGeometry.physics(vehicle.getBoundingBox().getCenter());
      ivf.physics.math.Vec3 direction = to.subtract(from).normalized();
      double breach = WeaponBalance.blastBreach(partJoules);
      double share = 1.0;
      if (!(breach > 0.0)) {
         return 0.0;
      } else {
         for (CrewProtection.Wall wall : walls(vehicle, from, to)) {
            double effective = wall.steelMm() / Math.max(0.025, Math.abs(direction.dot(wall.normal())));
            if (effective >= breach) {
               return 0.0;
            }

            share *= 1.0 - effective / breach;
         }

         return share;
      }
   }

   public static double blastShare(Entity rider, ivf.physics.math.Vec3 origin) {
      Entity vehicle = vehicleOf(rider);
      if (vehicle != null && origin != null) {
         AABB box = rider.getBoundingBox();
         double share = 0.0;

         for (double h : new double[]{0.25, 0.55, 0.85}) {
            share += blastTransmission(
               vehicle,
               origin,
               new ivf.physics.math.Vec3((box.minX + box.maxX) / 2.0, box.minY + box.getYsize() * h, (box.minZ + box.maxZ) / 2.0)
            );
         }

         return share / 3.0;
      } else {
         return 1.0;
      }
   }

   public static double projectileTransmission(
      Entity vehicle, ivf.physics.math.Vec3 from, ivf.physics.math.Vec3 to, ArmorBallistics.Projectile projectile, double speed, int solidLimit
   ) {
      ivf.physics.math.Vec3 direction = to.subtract(from);
      if (direction.lengthSquared() < 1.0E-12) {
         return 1.0;
      } else {
         direction = direction.normalized();
         ivf.physics.math.Vec3 velocity = direction.multiply(speed);
         boolean glass = false;
         int solid = 0;
         boolean soft = vehicle instanceof HumveeEntity h && !h.isRemoved() && h.variant().soft();
         double kit = 1.0;
         if (soft) {
            if (solidLimit < Integer.MAX_VALUE) {
               solidLimit += 3;
            }

            for (HumveePicker.BallisticHit hit : VehicleWorld.get(vehicle.level()).ballistic((HumveeEntity)vehicle, from, to)) {
               if (hit.kit()) {
                  kit = BulletRules.kitShare(hit.material(), hit.thicknessMm() * hit.material().resistance);
                  break;
               }
            }
         }

         for (CrewProtection.Wall wall : walls(vehicle, from, to)) {
            if (!soft || wall.material() != ArmorBallistics.Material.WOOD) {
               if (wall.material() != ArmorBallistics.Material.GLASS || !wall.plainGlass() && !(wall.thicknessMm() <= 0.0)) {
                  if (++solid > solidLimit) {
                     return 0.0;
                  }

                  ivf.physics.math.Vec3 normal = wall.normal().lengthSquared() > 1.0E-12 ? wall.normal() : direction.multiply(-1.0);
                  ArmorBallistics.Result result = ArmorBallistics.hit(
                     projectile,
                     velocity,
                     wall.surfaceVelocity(),
                     normal,
                     wall.material(),
                     wall.thicknessMm() * (soft && wall.material() != ArmorBallistics.Material.GLASS ? 0.4 : 1.0),
                     0.0
                  );
                  if (result.outcome() != ArmorBallistics.Outcome.PENETRATE) {
                     return 0.0;
                  }

                  if (wall.material() == ArmorBallistics.Material.GLASS) {
                     glass = true;
                  }

                  velocity = result.velocity();
               } else {
                  glass = true;
               }
            }
         }

         double kept = kit * Math.min(1.0, projectile.energy(velocity.length()) / projectile.energy(speed));
         return glass ? kept * 0.85 : kept;
      }
   }

   public static AABB seatedBox(BodyState parent, ivf.physics.math.Vec3 hip, double scale) {
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double minZ = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;
      double maxZ = -Double.MAX_VALUE;
      double w = 0.25 * scale;

      for (double x : new double[]{-w, w}) {
         for (double y : new double[]{-0.15 * scale, 0.9 * scale}) {
            for (double z : new double[]{-w, w}) {
               ivf.physics.math.Vec3 p = parent.worldPoint(hip.add(new ivf.physics.math.Vec3(x, y, z)));
               minX = Math.min(minX, p.x());
               minY = Math.min(minY, p.y());
               minZ = Math.min(minZ, p.z());
               maxX = Math.max(maxX, p.x());
               maxY = Math.max(maxY, p.y());
               maxZ = Math.max(maxZ, p.z());
            }
         }
      }

      return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
   }

   public static boolean hurtResolved(Entity target, DamageSource source, float amount) {
      if (!(amount > 0.0F)) {
         return false;
      } else if (BulletArmour.shields(target, source, amount)) {
         return false;
      } else {
         Boolean collected = WeaponDamage.collect(target, source, amount);
         if (collected != null) {
            return collected;
         } else {
            resolving++;

            boolean var4;
            try {
               var4 = target.hurt(source, amount);
            } finally {
               resolving--;
            }

            return var4;
         }
      }
   }

   private static boolean mtsClaim(Entity rider, MtsWeaponHit.Hit hit) {
      return MTS_HITS.computeIfAbsent(hit.attack(), key -> new HashSet<>()).add(rider.getUUID());
   }

   private static boolean seen(Map<CrewProtection.BulletKey, Long> map, Entity rider, Entity bullet) {
      Long tick = map.get(new CrewProtection.BulletKey(rider.getUUID(), bullet.getId()));
      return tick != null && rider.level().getGameTime() - tick <= 40L;
   }

   private static void remember(Map<CrewProtection.BulletKey, Long> map, Entity rider, Entity bullet) {
      map.put(new CrewProtection.BulletKey(rider.getUUID(), bullet.getId()), rider.level().getGameTime());
   }

   static boolean projectile(DamageSource source) {
      Entity direct = source.getDirectEntity();
      return direct != null
         && direct != source.getEntity()
         && !(direct instanceof HumveeEntity)
         && !(direct instanceof Bmp2Entity)
         && (direct instanceof Projectile || BallisticDamage.gunBullet(source));
   }

   private static ivf.physics.math.Vec3 flight(DamageSource source, ivf.physics.math.Vec3 target) {
      Entity direct = source.getDirectEntity();
      ivf.physics.math.Vec3 motion = ForgeGeometry.physics(direct.getDeltaMovement());
      if (motion.lengthSquared() > 1.0E-8) {
         return motion.normalized();
      } else {
         if (source.getEntity() != null) {
            ivf.physics.math.Vec3 line = target.subtract(ForgeGeometry.physics(source.getEntity().getEyePosition()));
            if (line.lengthSquared() > 1.0E-6) {
               return line.normalized();
            }
         }

         ivf.physics.math.Vec3 line = target.subtract(ForgeGeometry.physics(direct.position()));
         return line.lengthSquared() > 1.0E-6 ? line.normalized() : ivf.physics.math.Vec3.Y.multiply(-1.0);
      }
   }

   public static ArmorBallistics.Projectile profile(DamageSource source, float amount) {
      return BallisticDamage.gunBullet(source)
         ? BulletRules.projectile(MountedWeapons.fullDamage(source.getDirectEntity(), amount))
         : new ArmorBallistics.Projectile(0.08, 8.0, 60.0, Math.max(0.1, amount * 0.12), ArmorBallistics.Kind.KINETIC);
   }

   public static double speed(DamageSource source) {
      return BallisticDamage.gunBullet(source) ? 800.0 : Math.max(10.0, source.getDirectEntity().getDeltaMovement().length() * 20.0);
   }

   private static int solidLimit(DamageSource source, float amount) {
      return BallisticDamage.gunBullet(source) ? BulletRules.Tier.of(MountedWeapons.fullDamage(source.getDirectEntity(), amount)).layers() : Integer.MAX_VALUE;
   }

   private static ivf.physics.math.Vec3 entry(AABB box, ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 direction) {
      Optional<Vec3> clip = box.inflate(0.05).clip(ForgeGeometry.minecraft(start), ForgeGeometry.minecraft(start.add(direction.multiply(16.0))));
      return clip.<ivf.physics.math.Vec3>map(p -> ForgeGeometry.physics(p).add(direction.multiply(0.05))).orElse(ForgeGeometry.physics(box.getCenter()));
   }

   static double projectileShare(Entity rider, Entity vehicle, DamageSource source, float amount) {
      Entity direct = source.getDirectEntity();
      ivf.physics.math.Vec3 centre = ForgeGeometry.physics(rider.getBoundingBox().getCenter());
      ivf.physics.math.Vec3 direction = flight(source, centre);
      double back = 4.0;
      Entity shooter = source.getEntity();
      if (shooter != null) {
         back = Math.min(back, shooter.getEyePosition().distanceTo(direct.position()));
      }

      ivf.physics.math.Vec3 start = ForgeGeometry.physics(direct.position()).subtract(direction.multiply(Math.max(0.5, back)));
      return projectileTransmission(
         vehicle, start, entry(rider.getBoundingBox(), start, direction), profile(source, amount), speed(source), solidLimit(source, amount)
      );
   }

   static double bulletShare(Entity rider, Entity vehicle, Entity bullet, Entity shooter, double damage) {
      ivf.physics.math.Vec3 centre = ForgeGeometry.physics(rider.getBoundingBox().getCenter());
      ivf.physics.math.Vec3 motion = ForgeGeometry.physics(bullet.getDeltaMovement());
      ivf.physics.math.Vec3 direction;
      if (motion.lengthSquared() > 1.0E-8) {
         direction = motion.normalized();
      } else {
         ivf.physics.math.Vec3 line = shooter == null ? ivf.physics.math.Vec3.ZERO : centre.subtract(ForgeGeometry.physics(shooter.getEyePosition()));
         direction = line.lengthSquared() > 1.0E-6 ? line.normalized() : ivf.physics.math.Vec3.Y.multiply(-1.0);
      }

      double back = shooter == null ? 4.0 : Math.min(4.0, shooter.getEyePosition().distanceTo(bullet.position()));
      ivf.physics.math.Vec3 start = ForgeGeometry.physics(bullet.position()).subtract(direction.multiply(Math.max(0.5, back)));
      return projectileTransmission(
         vehicle, start, entry(rider.getBoundingBox(), start, direction), BulletRules.projectile(damage), 800.0, BulletRules.Tier.of(damage).layers()
      );
   }

   static void scaled(Entity rider, Entity bullet) {
      remember(SCALED, rider, bullet);
   }

   public static boolean carry(Entity vehicle, DamageSource source, float amount) {
      if (vehicle.level() instanceof ServerLevel && projectile(source)) {
         Entity direct = source.getDirectEntity();
         ivf.physics.math.Vec3 root = ForgeGeometry.physics(vehicle.position());
         ivf.physics.math.Vec3 direction = flight(source, root);
         ivf.physics.math.Vec3 start = ForgeGeometry.physics(direct.position()).subtract(direction);
         Entity victim = null;
         double best = Double.MAX_VALUE;

         for (Entity passenger : vehicle.getPassengers()) {
            if (passenger != source.getEntity() && passenger.isAlive()) {
               Optional<Vec3> clip = passenger.getBoundingBox()
                  .inflate(0.05)
                  .clip(ForgeGeometry.minecraft(start), ForgeGeometry.minecraft(start.add(direction.multiply(12.0))));
               if (clip.isPresent()) {
                  double d = clip.get().distanceToSqr(ForgeGeometry.minecraft(start));
                  if (d < best) {
                     best = d;
                     victim = passenger;
                  }
               }
            }
         }

         if (victim != null && !seen(DIRECT, victim, direct) && !seen(CARRIED, victim, direct)) {
            double share = projectileTransmission(
               vehicle, start, entry(victim.getBoundingBox(), start, direction), profile(source, amount), speed(source), solidLimit(source, amount)
            );
            if (share <= 0.001) {
               return false;
            } else {
               remember(CARRIED, victim, direct);
               float damage = (float)((BallisticDamage.gunBullet(source) ? MountedWeapons.fullDamage(direct, amount) : amount) * share);
               return hurtResolved(victim, source, damage);
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean carried(Entity rider, DamageSource source) {
      if (source instanceof WeaponDamage.Source) {
         return true;
      } else {
         MtsWeaponHit.Hit mts = MtsWeaponHit.read(source);
         if (mts != null) {
            return mtsClaim(rider, mts);
         } else {
            Entity direct = source.getDirectEntity();
            if (direct == null) {
               return true;
            } else if (seen(DIRECT, rider, direct)) {
               return false;
            } else {
               remember(CARRIED, rider, direct);
               return true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void detonated(Detonate event) {
      if (!event.getLevel().isClientSide()) {
         Vec3 position = event.getExplosion().getPosition();
         DETONATIONS.put(event.getExplosion().getDamageSource(), new ivf.physics.math.Vec3(position.x, position.y, position.z));
      }
   }

   public static ivf.physics.math.Vec3 detonation(DamageSource source) {
      ivf.physics.math.Vec3 origin = DETONATIONS.get(source);
      return origin != null ? origin : (source.getSourcePosition() != null ? ForgeGeometry.physics(source.getSourcePosition()) : null);
   }

   static double share(LivingEntity rider, DamageSource source, float amount) {
      Entity vehicle = vehicleOf(rider);
      if (vehicle == null) {
         AircraftEntity aircraft = airframeOf(rider);
         return aircraft == null ? 1.0 : aircraftShare(rider, aircraft, source, amount);
      } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
         ivf.physics.math.Vec3 origin = detonation(source);
         return (origin == null ? 1.0 : blastShare(rider, origin)) * KitGuard.drone(vehicle, source);
      } else if (!projectile(source)) {
         return 1.0;
      } else if (source.getEntity() != null && source.getEntity().getRootVehicle() == vehicle) {
         return 1.0;
      } else {
         Entity direct = source.getDirectEntity();
         if (seen(CARRIED, rider, direct)) {
            return 0.0;
         } else {
            remember(DIRECT, rider, direct);
            return seen(SCALED, rider, direct) ? 1.0 : projectileShare(rider, vehicle, source, amount);
         }
      }
   }

   public static Su25Entity aircraftOf(Entity rider) {
      if (rider == null) {
         return null;
      } else {
         Entity root = rider.getRootVehicle();
         return root != rider && root instanceof Su25Entity aircraft ? aircraft : null;
      }
   }

   public static AircraftEntity airframeOf(Entity rider) {
      if (rider == null) {
         return null;
      } else {
         Entity root = rider.getRootVehicle();
         return root != rider && root instanceof AircraftEntity a ? a : null;
      }
   }

   private static double aircraftShare(LivingEntity rider, AircraftEntity aircraft, DamageSource source, float amount) {
      MtsWeaponHit.Hit mts = MtsWeaponHit.read(source);
      if (mts != null) {
         if (!mtsClaim(rider, mts)) {
            return 0.0;
         } else {
            return mts.explosion() ? aircraft.crewBlastShare(rider) : aircraft.crewProjectileShare(rider, profile(source, amount), 700.0);
         }
      } else if (source.is(DamageTypeTags.IS_EXPLOSION)) {
         return aircraft.crewBlastShare(rider);
      } else if (!projectile(source)) {
         return 1.0;
      } else if (source.getEntity() != null && source.getEntity().getRootVehicle() == aircraft) {
         return 1.0;
      } else {
         Entity direct = source.getDirectEntity();
         if (seen(CARRIED, rider, direct)) {
            return 0.0;
         } else {
            remember(DIRECT, rider, direct);
            return aircraft.crewProjectileShare(rider, profile(source, amount), speed(source));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void attacked(LivingAttackEvent event) {
      LivingEntity rider = event.getEntity();
      if (!rider.level().isClientSide && resolving <= 0) {
         double share = share(rider, event.getSource(), event.getAmount());
         if (!(share >= 1.0)) {
            if (share <= 0.001) {
               event.setCanceled(true);
            } else {
               PENDING.put(rider, new CrewProtection.Pending(event.getSource(), share));
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hurt(LivingHurtEvent event) {
      CrewProtection.Pending pending = PENDING.remove(event.getEntity());
      if (pending != null && pending.source() == event.getSource()) {
         event.setAmount((float)(event.getAmount() * pending.share()));
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         DETONATIONS.clear();
         PENDING.clear();
         MTS_HITS.clear();
         if (!CARRIED.isEmpty() || !DIRECT.isEmpty() || !SCALED.isEmpty()) {
            long now = event.getServer().overworld().getGameTime();
            CARRIED.values().removeIf(t -> Math.abs(now - t) > 40L);
            DIRECT.values().removeIf(t -> Math.abs(now - t) > 40L);
            SCALED.values().removeIf(t -> Math.abs(now - t) > 40L);
         }
      }
   }

   private record BulletKey(UUID rider, int bullet) {
   }

   private record Pending(DamageSource source, double share) {
   }

   public record Wall(
      double fraction,
      ivf.physics.math.Vec3 point,
      ivf.physics.math.Vec3 normal,
      ivf.physics.math.Vec3 surfaceVelocity,
      ArmorBallistics.Material material,
      double thicknessMm,
      double fragments
   ) {
      boolean plainGlass() {
         return this.material == ArmorBallistics.Material.GLASS && this.thicknessMm <= 20.0;
      }

      double steelMm() {
         return CrewProtection.steel(this.material, this.thicknessMm);
      }
   }
}
