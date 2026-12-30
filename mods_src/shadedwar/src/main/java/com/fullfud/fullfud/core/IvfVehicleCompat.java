package com.fullfud.fullfud.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IvfVehicleCompat {
   private static final String CHARGES_OWNER = "ivf.forge.vehicle.VehicleExplosions";
   private static final Logger LOGGER = LoggerFactory.getLogger("ShadedWar");
   private static final double VEHICLE_REACH = 8.0;
   private static IvfVehicleCompat.Armour armour;
   private static boolean armourLooked;

   private IvfVehicleCompat() {
   }

   public static void registerWarheads() {
      if (ModList.get().isLoaded("ivf")) {
         try {
            Map<String, Double> charges = (Map<String, Double>)Class.forName("ivf.forge.vehicle.VehicleExplosions").getField("CHARGES").get(null);

            for (Entry<Class<? extends Entity>, Float> warhead : DroneExplosionEffects.warheadPowers().entrySet()) {
               charges.put(warhead.getKey().getName(), warhead.getValue().doubleValue());
            }

            LOGGER.info("Registered {} Shaded War warheads with IVF vehicle damage", DroneExplosionEffects.warheadPowers().size());
         } catch (ClassCastException | UnsupportedOperationException | ReflectiveOperationException var3) {
            LOGGER.warn("IVF is installed but its explosive table could not be reached; drone blasts will only strain IVF vehicle parts", var3);
         }
      }
   }

   @Nullable
   private static IvfVehicleCompat.Armour armour() {
      if (!armourLooked) {
         armourLooked = true;
         if (ModList.get().isLoaded("ivf")) {
            try {
               Class<?> point = Class.forName("ivf.physics.math.Vec3");
               Class<?> round = Class.forName("ivf.physics.ballistics.ArmorBallistics$Projectile");
               Class<?> spec = Class.forName("ivf.forge.launcher.LauncherSpec");
               Class<?> ammo = Class.forName("ivf.forge.launcher.LauncherSpec$Ammo");
               Object rpg26 = spec.getField("RPG26").get(null);
               armour = new IvfVehicleCompat.Armour(
                  Class.forName("ivf.forge.vehicle.HumveeEntity"),
                  Class.forName("ivf.forge.vehicle.Bmp2Entity"),
                  Class.forName("ivf.forge.aircraft.frame.AircraftEntity"),
                  Class.forName("ivf.forge.api.IvfFleetApi")
                     .getMethod("hull", Entity.class, double.class, double.class, double.class, double.class, double.class, double.class),
                  Class.forName("ivf.forge.vehicle.MountedWeapons")
                     .getMethod("handheldWarhead", ServerLevel.class, Entity.class, LivingEntity.class, point, point, point, round, float.class, double.class),
                  Class.forName("ivf.forge.vehicle.VehicleExplosions").getMethod("blast", Entity.class, point, double.class, DamageSource.class),
                  point.getConstructor(double.class, double.class, double.class),
                  spec.getMethod("projectile", ammo).invoke(rpg26, null),
                  (Float)spec.getMethod("blast", ammo).invoke(rpg26, null),
                  spec.getField("directDamage").getFloat(rpg26)
               );
               LOGGER.info("The RPG-26 of a drone strikes IVF vehicles as IVF's own RPG-26");
            } catch (LinkageError | RuntimeException | ReflectiveOperationException var5) {
               LOGGER.warn("IVF's armour could not be reached; the RPG-26 of a drone only strains IVF vehicles", var5);
            }
         }
      }

      return armour;
   }

   public static boolean takesRocket(Entity entity) {
      IvfVehicleCompat.Armour ivf = armour();
      return ivf != null && (ivf.wheeled().isInstance(entity) || ivf.tracked().isInstance(entity));
   }

   public static boolean isAircraft(Entity entity) {
      IvfVehicleCompat.Armour ivf = armour();
      return ivf != null && ivf.aircraft().isInstance(entity);
   }

   public static boolean ridesArmour(Entity entity) {
      return entity.isPassenger() && takesRocket(entity.getRootVehicle());
   }

   @Nullable
   public static IvfVehicleCompat.Skin skin(ServerLevel level, Entity rocket, Vec3 from, Vec3 to) {
      IvfVehicleCompat.Armour ivf = armour();
      if (ivf != null && !(from.distanceToSqr(to) < 1.0E-8)) {
         IvfVehicleCompat.Skin nearest = null;
         double fraction = Double.MAX_VALUE;

         try {
            for (Entity vehicle : level.getEntities(rocket, new AABB(from, to).inflate(8.0), IvfVehicleCompat::takesRocket)) {
               double[] hit = (double[])ivf.hull().invoke(null, vehicle, from.x, from.y, from.z, to.x, to.y, to.z);
               if (hit != null && hit[0] < fraction) {
                  fraction = hit[0];
                  nearest = new IvfVehicleCompat.Skin(vehicle, new Vec3(hit[1], hit[2], hit[3]));
               }
            }

            return nearest;
         } catch (RuntimeException | ReflectiveOperationException var11) {
            forget(var11);
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean strike(ServerLevel level, Entity rocket, @Nullable LivingEntity attacker, Vec3 from, Vec3 at, Vec3 motion) {
      IvfVehicleCompat.Armour ivf = armour();
      if (ivf != null && !(motion.lengthSqr() < 1.0E-8)) {
         Vec3 direction = motion.normalize();
         Vec3 start = at.subtract(direction.scale(Math.min(0.3, from.distanceTo(at))));

         try {
            return ivf.warhead()
                  .invoke(
                     null,
                     level,
                     rocket,
                     attacker,
                     point(ivf, start),
                     point(ivf, at.add(direction.scale(8.0))),
                     point(ivf, motion.scale(20.0)),
                     ivf.round(),
                     ivf.bodyDamage(),
                     30.0
                  )
               != null;
         } catch (RuntimeException | ReflectiveOperationException var10) {
            forget(var10);
            return false;
         }
      } else {
         return false;
      }
   }

   public static void burst(ServerLevel level, Entity rocket, DamageSource source, Vec3 at) {
      IvfVehicleCompat.Armour ivf = armour();
      if (ivf != null) {
         try {
            for (Entity vehicle : level.getEntities(rocket, new AABB(at, at).inflate(2.0 * ivf.blastPower()), IvfVehicleCompat::takesRocket)) {
               ivf.blast().invoke(null, vehicle, point(ivf, at), (double)ivf.blastPower(), source);
            }
         } catch (RuntimeException | ReflectiveOperationException var7) {
            forget(var7);
         }
      }
   }

   private static Object point(IvfVehicleCompat.Armour ivf, Vec3 at) throws ReflectiveOperationException {
      return ivf.point().newInstance(at.x, at.y, at.z);
   }

   private static void forget(Exception failure) {
      LOGGER.warn("IVF did not take the RPG-26 of a drone; its rockets only strain IVF vehicles from now on", failure);
      armour = null;
   }

   private record Armour(
      Class<?> wheeled,
      Class<?> tracked,
      Class<?> aircraft,
      Method hull,
      Method warhead,
      Method blast,
      Constructor<?> point,
      Object round,
      float blastPower,
      float bodyDamage
   ) {
   }

   public record Skin(Entity vehicle, Vec3 point) {
   }
}
