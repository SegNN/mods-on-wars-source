package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.forge.launcher.Zu23Entity;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeVariant;
import ivf.humvee.ModuleRules;
import ivf.humvee.VehicleArmor;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleExplosions {
   private static final Logger LOG = LoggerFactory.getLogger(VehicleExplosions.class);
   private static final Consumer<String> NOTHING = line -> {};
   public static Consumer<String> applied = NOTHING;
   public static Consumer<String> detonations = NOTHING;
   static final double MIN_POWER = 0.3;
   static final double MAX_POWER = 20.0;
   public static final double HAND_GRENADE_POWER = 1.3;
   private static Field radius;
   private static boolean radiusResolved;
   public static final Map<String, Double> CHARGES = new ConcurrentHashMap<>(Map.of("com.flpv.explosives.entity.GrenadeEntity", 1.3));
   public static final double DRONE_HULL_SHARE = 0.25;
   public static final Set<String> DRONE_CLASSES = ConcurrentHashMap.newKeySet();
   public static final double FPV_WHEELED_HULL_SHARE = 3.5;
   public static final float FPV_FULL_BLAST = 60.0F;
   public static final double FPV_LETHAL_RADIUS = 2.0;
   private static final Map<Entity, double[]> FPV_HITS = new WeakHashMap<>();
   public static final double FPV_KILLS_WHEELED = 1.5;
   public static final double SHAHED_FULL_BLAST = 300.0;
   public static final double SHAHED_HULL_SHARE = 1.5;
   private static final List<Vec3> DIRECTIONS;
   private static final double PROBE = 1.2;
   private static final double INSIDE_PROBE = 4.0;
   static final double BREACH_SHARE = 0.8;

   private VehicleExplosions() {
   }

   private static boolean listened() {
      return detonations != null && detonations != NOTHING;
   }

   public static double power(Explosion explosion) {
      double value = Double.NaN;

      for (Class<?> type = explosion.getClass(); type != null && type != Explosion.class; type = type.getSuperclass()) {
         String name = type.getName();
         if (name.equals("me.xjqsh.lrtactical.util.CustomExplosion")) {
            value = (number(explosion, type, "damage") - 1.0) / 14.0;
            break;
         }

         if (name.equals("com.tacz.guns.util.block.ProjectileExplosion")) {
            value = (number(explosion, type, "power") - 1.0) / 14.0;
            break;
         }
      }

      if (!(value > 0.0)) {
         value = radius(explosion);
      }

      if (!(value > 0.0)) {
         value = 4.0;
      }

      return Math.max(0.3, Math.min(20.0, value));
   }

   private static double number(Object owner, Class<?> type, String field) {
      try {
         Field f = type.getDeclaredField(field);
         f.setAccessible(true);
         return f.get(owner) instanceof Number n ? n.doubleValue() : Double.NaN;
      } catch (RuntimeException | ReflectiveOperationException var6) {
         return Double.NaN;
      }
   }

   static double radius(Explosion explosion) {
      if (!radiusResolved) {
         radiusResolved = true;

         try {
            radius = ObfuscationReflectionHelper.findField(Explosion.class, "f_46017_");
         } catch (RuntimeException var3) {
            LOG.warn("IVF cannot read an explosion's radius: {}", var3.toString());
            radius = null;
         }
      }

      try {
         return radius == null ? Double.NaN : radius.getFloat(explosion);
      } catch (RuntimeException | IllegalAccessException var2) {
         return Double.NaN;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void detonate(Detonate event) {
      if (!event.getLevel().isClientSide()) {
         Explosion explosion = event.getExplosion();
         net.minecraft.world.phys.Vec3 at = explosion.getPosition();
         Vec3 centre = new Vec3(at.x, at.y, at.z);
         if (listened()) {
            detonations.accept(
               "explosion at "
                  + centre
                  + " power "
                  + fmt(power(explosion))
                  + " of "
                  + event.getAffectedEntities().size()
                  + " entities: "
                  + event.getAffectedEntities().stream().map(ex -> ex.getType().toShortString()).toList()
            );
         }

         double mine = MineBlast.charge(explosion);
         if (mine > 0.0) {
            MineBlast.detonate(event, centre, mine);
         } else {
            for (Entity e : event.getAffectedEntities()) {
               if (e instanceof Zu23Entity gun && !gun.isRemoved()) {
                  gun.feels(centre, power(explosion));
               }
            }

            ArrayList<Entity> vehicles = new ArrayList<>();
            Iterator<Entity> it = event.getAffectedEntities().iterator();

            while (it.hasNext()) {
               Entity ex = it.next();
               if ((ex instanceof HumveeEntity || ex instanceof Bmp2Entity) && !ex.isRemoved()) {
                  it.remove();
                  vehicles.add(ex);
               }
            }

            if (!vehicles.isEmpty()) {
               double power = power(explosion);
               DamageSource source = explosion.getDamageSource();

               for (Entity vehicle : vehicles) {
                  if (!vehicle.isRemoved()) {
                     blast(vehicle, centre, power, source);
                  }
               }
            }
         }
      }
   }

   public static double customCharge(DamageSource source) {
      Entity direct = source.getDirectEntity();
      if (direct == null) {
         return 0.0;
      } else {
         Double power = CHARGES.get(direct.getClass().getName());
         return power == null ? 0.0 : power;
      }
   }

   public static boolean droneBlast(DamageSource source) {
      Entity direct = source.getDirectEntity();
      if (direct == null) {
         return false;
      } else {
         String name = direct.getClass().getName();
         return name.startsWith("com.fullfud.") || DRONE_CLASSES.contains(name);
      }
   }

   public static double droneHullPointsWheeled(DamageSource source, float amount) {
      Entity direct = source.getDirectEntity();
      return direct != null && "FpvDroneEntity".equals(direct.getClass().getSimpleName()) && droneBlast(source) && amount > 0.0F && Float.isFinite(amount)
         ? amount * 3.5
         : droneHullPoints(source, amount);
   }

   public static double fpvTargetPoints(
      Entity vehicle, DamageSource source, float amount, String modelId, double maxHull, double hullScale, double defaultKills
   ) {
      if (modelId != null && amount > 0.0F && Float.isFinite(amount) && hullScale > 0.0 && droneBlast(source)) {
         Entity direct = source.getDirectEntity();
         if (direct != null && DroneBlastWave.wave(source) == DroneBlastWave.FPV) {
            double kills = vehicle != null ? DroneBlastWave.fpvKills(vehicle) : fpvKills(modelId);
            if (kills <= 0.0) {
               kills = defaultKills;
            }

            if (kills <= 0.0) {
               return -1.0;
            } else {
               double share = Math.min(1.0, (double)(amount / 60.0F));
               if (vehicle != null) {
                  share = Math.max(share, skinShare(vehicle.getBoundingBox(), direct.position(), amount));
               }

               if (vehicle != null) {
                  long now = vehicle.level().getGameTime();
                  synchronized (FPV_HITS) {
                     double[] last = FPV_HITS.get(vehicle);
                     if (last != null && last[0] == direct.getId() && now - (long)last[1] <= 40L) {
                        double extra = share - last[2];
                        if (extra <= 0.0) {
                           return 0.0;
                        }

                        last[2] = share;
                        last[1] = now;
                        return extra * maxHull / kills / hullScale * KitGuard.drone(vehicle, source);
                     }

                     FPV_HITS.put(vehicle, new double[]{direct.getId(), now, share});
                  }
               }

               return share * maxHull / kills / hullScale * (vehicle == null ? 1.0 : KitGuard.drone(vehicle, source));
            }
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   public static double skinShare(AABB box, net.minecraft.world.phys.Vec3 p, float amount) {
      double dx = Math.max(Math.max(box.minX - p.x, 0.0), p.x - box.maxX);
      double dy = Math.max(Math.max(box.minY - p.y, 0.0), p.y - box.maxY);
      double dz = Math.max(Math.max(box.minZ - p.z, 0.0), p.z - box.maxZ);
      double gap = Math.sqrt(dx * dx + dy * dy + dz * dz);
      double geometric = gap <= 2.0 ? 1.0 : 2.0 / gap * (2.0 / gap);
      double middle = Math.max(0.001, box.getCenter().distanceTo(p));
      double open = 60.0 * Math.min(1.0, 2.0 / middle * (2.0 / middle));
      double kept = open > 1.0E-6 ? Math.min(1.0, amount / open) : 1.0;
      return geometric * kept;
   }

   public static double fpvKills(String modelId) {
      String m = modelId.toLowerCase(Locale.ROOT);
      if (m.startsWith("t72:") || m.startsWith("abrams:")) {
         return 5.5;
      } else {
         return !m.startsWith("brdm2:") && !m.startsWith("btr80:") && !m.startsWith("bmp2:") && !m.startsWith("bradley:") ? 0.0 : 3.5;
      }
   }

   public static double droneHullPoints(DamageSource source, float amount) {
      if (!droneBlast(source) || !(amount > 0.0F) || !Float.isFinite(amount)) {
         return 0.0;
      } else if (amount >= 100.0F) {
         double near = Math.min(1.0, amount / 300.0);
         return Math.max(amount * 0.25, amount * 1.5 * near * near);
      } else {
         return amount * 0.25;
      }
   }

   public static Vec3 struck(HumveeEntity vehicle, Vec3 centre, DamageSource source) {
      Entity direct = source.getDirectEntity();
      if (direct != null && centre != null) {
         AABB box = vehicle.getBoundingBox();
         double reach = Math.sqrt(box.getXsize() * box.getXsize() + box.getYsize() * box.getYsize() + box.getZsize() * box.getZsize());
         ArrayList<Vec3> lines = new ArrayList<>(2);
         Vec3 motion = KitGuard.flight(direct);
         if (motion != null) {
            lines.add(motion);
         }

         Vec3 middle = ForgeGeometry.physics(box.getCenter()).subtract(centre);
         if (middle.lengthSquared() > 1.0E-6) {
            lines.add(middle.normalized());
         }

         VehicleWorld manager = VehicleWorld.get(vehicle.level());

         for (Vec3 d : lines) {
            ArrayList<HumveePicker.BallisticHit> hits = new ArrayList<>(manager.ballistic(vehicle, centre, centre.add(d.multiply(reach))));
            hits.sort(Comparator.comparingDouble(HumveePicker.BallisticHit::fraction));

            for (HumveePicker.BallisticHit hit : hits) {
               if (hit.startedInside()) {
                  return centre;
               }

               if (!hit.internal()) {
                  return hit.point().subtract(d.multiply(0.05));
               }
            }
         }

         return centre;
      } else {
         return centre;
      }
   }

   public static void blast(Entity vehicle, Vec3 centre, double power, DamageSource source) {
      applyBlast(vehicle,centre,power,source,true);
   }

   public static void damageOnly(Entity vehicle, Vec3 centre, double power, DamageSource source) {
      applyBlast(vehicle,centre,power,source,false);
   }

   private static void applyBlast(Entity vehicle,Vec3 centre,double power,DamageSource source,boolean shove) {
      if (!(vehicle instanceof HumveeEntity h && h.doomed()) && !(vehicle instanceof Bmp2Entity t && t.doomed())) {
         double kits = KitGuard.kind(source) != 0 ? KitGuard.drone(vehicle, source) : (droneBlast(source) ? 1.0 : KitEffects.blastFactor(vehicle, centre));
         if (!droneBlast(source)) {
            double cages = VehicleCages.blastFactor(vehicle, centre);
            if (cages < 1.0) {
               kits = Math.max(0.3 * VehicleCages.Kind.NET.left, kits * cages);
            }
         }

         if (kits < 1.0 && applied != NOTHING) {
            applied.accept("kits x" + String.format(Locale.ROOT, "%.2f", kits));
         }

         power = Math.max(0.3 * kits, power * kits);
         if(shove){
            var droneWave=DroneBlastWave.wave(source);
            if(droneWave!=null)DroneBlastWave.fromExplosion(vehicle,centre,droneWave,source);
            else ru.front.field.Fleet.wave(vehicle,centre,power,-1,false,source);
         }
         if (vehicle instanceof HumveeEntity wheeled) {
            wheeled(wheeled, centre, power, source);
         } else if (vehicle instanceof Bmp2Entity tracked) {
            tracked(tracked, centre, power, source);
         }
      }
   }

   private static boolean inside(Entity vehicle, Vec3 centre, DamageSource source, BiFunction<Vec3, Vec3, Boolean> wall) {
      Entity direct = source.getDirectEntity();
      Entity owner = source.getEntity();
      if ((direct == null || direct.getRootVehicle() != vehicle || direct == vehicle)
         && (direct != null || owner == null || owner.getRootVehicle() != vehicle || owner == vehicle)) {
         ArrayList<String> walled = new ArrayList<>();

         for (Vec3 axis : List.of(Vec3.X, Vec3.Y, Vec3.Z, Vec3.X.multiply(-1.0), Vec3.Y.multiply(-1.0), Vec3.Z.multiply(-1.0))) {
            if (!wall.apply(centre, centre.add(axis.multiply(4.0)))) {
               return false;
            }

            walled.add(axis.toString());
         }

         if (listened()) {
            detonations.accept("inside by walls " + walled);
         }

         return true;
      } else {
         return true;
      }
   }

   private static void wheeled(HumveeEntity vehicle, Vec3 centre, double power, DamageSource source) {
      if (!vehicle.displayMode()) {
         VehicleWorld manager = VehicleWorld.get(vehicle.level());
         boolean inside = inside(
            vehicle,
            centre,
            source,
            (a, b) -> manager.ballistic(vehicle, a, b).stream().anyMatch(h -> !h.startedInside() && !h.internal() && (h.part() == null || !h.part().wheel()))
         );
         VehicleExplosions.Contact contact = null;
         if (!inside) {
            for (Vec3 d : DIRECTIONS) {
               double fittings = 0.0;

               for (HumveePicker.BallisticHit hit : manager.ballistic(vehicle, centre, centre.add(d.multiply(1.2)))) {
                  if (hit.kit()) {
                     if (!hit.startedInside()) {
                        fittings += CrewProtection.steel(hit.material(), hit.thicknessMm());
                     }
                  } else if (!hit.startedInside() && !hit.internal()) {
                     boolean envelope = hit.part() == null || hit.part().panel() || hit.material() == ArmorBallistics.Material.GLASS;
                     if (envelope) {
                        double standoff = hit.fraction() * 1.2;
                        if (contact == null || standoff < contact.standoff()) {
                           contact = new VehicleExplosions.Contact(
                              standoff, CrewProtection.steel(hit.material(), hit.thicknessMm()) + fittings, hit.point(), hit.normal(), hit.part(), null, true
                           );
                        }
                        break;
                     }
                  }
               }
            }
         }

         double reach = ModuleRules.blastReach(power);
         BallisticDamage.blast(vehicle, centre, ModuleRules.blastCentreJoules(power), source, reach);
         if (!vehicle.isRemoved()) {
            windows(vehicle, centre, power, inside, contact);
            double points = inside
               ? ModuleRules.insideHullPoints(power)
               : (contact != null && contact.envelope() ? ModuleRules.blastHullPoints(power, contact.standoff(), contact.plateMm()) : 0.0);
            if (applied != NOTHING) {
               applied.accept(
                  "wheeled "
                     + vehicle.variant().name()
                     + " power "
                     + fmt(power)
                     + (
                        inside
                           ? " inside"
                           : (
                              contact == null
                                 ? " off"
                                 : " standoff "
                                    + fmt(contact.standoff())
                                    + " plate "
                                    + fmt(contact.plateMm())
                                    + " part "
                                    + (contact.part() == null ? "hull" : contact.part().id)
                           )
                     )
                     + " hull -"
                     + fmt(points * VehicleArmor.hullScale(vehicle.variant()))
               );
            }

            float taken = (float)(points * VehicleArmor.hullScale(vehicle.variant()));
            if (taken >= vehicle.hullHealth() && !vehicle.variant().light() && DroneBlastWave.wave(source) != null) {
               vehicle.doom(source);
            } else {
               if (points > 0.0) {
                  vehicle.applyWeaponDamage(taken, source);
               }

               if (!vehicle.isRemoved()
                  && !inside
                  && contact != null
                  && contact.envelope()
                  && contact.standoff() <= 0.6
                  && ModuleRules.breaches(power, contact.plateMm())) {
                  CrewHits.insideBlast(vehicle, contact.point().subtract(contact.normal().multiply(0.3)), power * 0.8, source);
               }
            }
         }
      }
   }

   private static void windows(HumveeEntity vehicle, Vec3 centre, double power, boolean inside, VehicleExplosions.Contact contact) {
      if (!GlassWindows.of(vehicle.variant()).isEmpty()) {
         VehicleGlass.blast(vehicle, centre, power, inside);
      } else {
         BodyState root = VehicleWorld.get(vehicle.level()).root(vehicle);
         Vec3 local = root.rotation().conjugate().rotate(centre.subtract(root.position()));
         HumveeVariant variant = vehicle.variant();
         Vec3 lo = variant.bodyMin();
         Vec3 hi = variant.bodyMax();
         double dx = Math.max(lo.x() - local.x(), Math.max(0.0, local.x() - hi.x()));
         double dy = Math.max(lo.y() - local.y(), Math.max(0.0, local.y() - hi.y()));
         double dz = Math.max(lo.z() - local.z(), Math.max(0.0, local.z() - hi.z()));
         double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
         double glass = VehicleArmor.glassMm(variant);
         boolean armoured = glass > 20.0;
         boolean broke = false;
         HumveeDamage damage = vehicle.damageState();

         for (int pane = 0; pane < 4; pane++) {
            if (!damage.glassBroken(pane)) {
               Vec3 axis = switch (pane) {
                  case 0 -> Vec3.X;
                  case 1 -> Vec3.X.multiply(-1.0);
                  case 2 -> Vec3.Z;
                  default -> Vec3.Z.multiply(-1.0);
               };
               Vec3 centreOfBody = lo.add(hi).multiply(0.5);
               Vec3 toward = local.subtract(centreOfBody);
               boolean facing = inside || toward.lengthSquared() > 1.0E-9 && toward.normalized().dot(axis) > 0.35;
               if (facing) {
                  boolean breaks = !armoured
                     ? inside || distance < ModuleRules.blastReach(power) * 0.6
                     : inside || contact != null && contact.standoff() <= 0.6 && power >= 2.0;
                  if (breaks) {
                     broke |= damage.glassHit(pane, armoured ? 300 : 24, armoured ? 300 : 24);
                  }
               }
            }
         }

         if (broke) {
            VehicleWorld.get(vehicle.level()).syncDamage(vehicle);
            if (vehicle.level() instanceof ServerLevel level) {
               level.levelEvent(
                  2001, BlockPos.containing(ForgeGeometry.minecraft(root.worldPoint(lo.add(hi).multiply(0.5)))), Block.getId(Blocks.GLASS.defaultBlockState())
               );
            }
         }
      }
   }

   static void mineWindows(HumveeEntity vehicle, Vec3 centre, double power) {
      windows(vehicle, centre, power, false, null);
   }

   private static void tracked(Bmp2Entity vehicle, Vec3 centre, double power, DamageSource source) {
      if (!vehicle.displayMode()) {
         TrackedBallistics ballistics = vehicle.assembly().ballistics();
         boolean inside = inside(vehicle, centre, source, (a, b) -> ballistics.cast(a, b).stream().anyMatch(h -> h.envelope() && !h.startedInside()));
         VehicleExplosions.Contact contact = null;
         if (!inside) {
            for (Vec3 d : DIRECTIONS) {
               double fittings = 0.0;

               for (TrackedBallistics.Hit hit : ballistics.cast(centre, centre.add(d.multiply(1.2)))) {
                  if (!hit.startedInside() && hit.module() != TrackedBallistics.Module.AMMO) {
                     if (hit.envelope()) {
                        double standoff = hit.fraction() * 1.2;
                        if (contact == null || standoff < contact.standoff()) {
                           contact = new VehicleExplosions.Contact(standoff, hit.thicknessMm() + fittings, hit.point(), hit.normal(), null, hit.module(), true);
                        }
                        break;
                     }

                     if (hit.fitting()) {
                        fittings += CrewProtection.steel(hit.material(), hit.thicknessMm());
                     }
                  }
               }
            }
         }

         TrackedBallistics.blast(vehicle, centre, ModuleRules.blastCentreJoules(power), source);
         if (!vehicle.isRemoved()) {
            double points = inside
               ? ModuleRules.insideHullPoints(power)
               : (contact != null && contact.envelope() ? ModuleRules.blastHullPoints(power, contact.standoff(), contact.plateMm()) : 0.0);
            if (applied != NOTHING) {
               applied.accept(
                  "tracked "
                     + vehicle.spec().entityId()
                     + " power "
                     + fmt(power)
                     + (
                        inside
                           ? " inside"
                           : (
                              contact == null
                                 ? " off"
                                 : " standoff " + fmt(contact.standoff()) + " plate " + fmt(contact.plateMm()) + " module " + contact.module()
                           )
                     )
                     + " hull -"
                     + fmt(points * vehicle.hullScale())
               );
            }

            float taken = (float)(points * vehicle.hullScale());
            if (taken >= vehicle.hullHealth() && DroneBlastWave.wave(source) != null) {
               vehicle.doom(source, 1.0);
            } else {
               if (points > 0.0) {
                  vehicle.applyHullDamage(taken, source);
               }

               if (!vehicle.isRemoved()
                  && !inside
                  && contact != null
                  && contact.envelope()
                  && contact.standoff() <= 0.6
                  && ModuleRules.breaches(power, contact.plateMm())) {
                  Vec3 through = contact.point().subtract(contact.normal().multiply(0.3));
                  CrewHits.insideBlast(vehicle, through, power * 0.8, source);
                  TrackedBallistics.blast(vehicle, through, ModuleRules.blastCentreJoules(power) * 0.5, source);
                  if (!vehicle.isRemoved()) {
                     vehicle.ignite(100);
                  }
               }
            }
         }
      }
   }

   private static String fmt(double v) {
      return String.format(Locale.ROOT, "%.1f", v);
   }

   static {
      ArrayList<Vec3> list = new ArrayList<>();

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               int n = Math.abs(x) + Math.abs(y) + Math.abs(z);
               if (n == 1 || n == 3) {
                  list.add(new Vec3(x, y, z).normalized());
               }
            }
         }
      }

      DIRECTIONS = List.copyOf(list);
   }

   record Contact(double standoff, double plateMm, Vec3 point, Vec3 normal, HumveeDamage.Part part, TrackedBallistics.Module module, boolean envelope) {
   }
}
