package ivf.forge.vehicle;

import ivf.humvee.HumveeDamage;
import ivf.humvee.ModuleRules;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedStowage;
import ivf.physics.vehicle.FuelTank;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

public final class ModuleHits {
   public static DoubleSupplier rolls = null;
   public static DoubleConsumer chances = chance -> {};
   static final double BULLET_JOULES = 40000.0;

   private ModuleHits() {
   }

   static double roll(Entity vehicle) {
      DoubleSupplier fixed = rolls;
      return fixed != null ? fixed.getAsDouble() : vehicle.level().random.nextDouble();
   }

   private static double cookOffChance(ArmorBallistics.Kind kind, double joules, double remainingMm) {
      double chance = ModuleRules.cookOffChance(kind, joules, remainingMm);
      chances.accept(chance);
      return chance;
   }

   public static void struck(
      HumveeEntity vehicle,
      HumveeDamage.Part part,
      Vec3 point,
      Vec3 normal,
      Vec3 direction,
      ArmorBallistics.Kind kind,
      double joules,
      double remainingMm,
      boolean penetrated,
      DamageSource source
   ) {
      if (part != null && !vehicle.isRemoved() && !vehicle.displayMode() && part.internal()) {
         MountedWeapons.sparks(vehicle, point, normal, direction, bullet(kind, joules, penetrated));
         if (penetrated) {
            if (part == HumveeDamage.Part.AMMO && roll(vehicle) < cookOffChance(kind, joules, remainingMm)) {
               vehicle.startCookOff(source);
            }

            if (part == HumveeDamage.Part.FUEL) {
               FuelTank tank = vehicle.fuelTank();
               tank.set(Math.max(0.0, tank.litres() - tank.capacity() * 0.08));
               vehicle.syncFuel(false);
               if (roll(vehicle) < ModuleRules.fuelFireChance(kind, ModuleRules.petrol(vehicle.variant()))) {
                  vehicle.ignite(70);
               }
            }
         }
      }
   }

   public static void struck(
      Bmp2Entity vehicle,
      TrackedBallistics.Module module,
      Vec3 point,
      Vec3 normal,
      Vec3 direction,
      ArmorBallistics.Kind kind,
      double joules,
      double remainingMm,
      boolean penetrated,
      DamageSource source,
      boolean turretBox
   ) {
      if (module != null
         && !vehicle.isRemoved()
         && !vehicle.displayMode()
         && (module == TrackedBallistics.Module.AMMO || module == TrackedBallistics.Module.ENGINE)) {
         MountedWeapons.sparks(vehicle, point, normal, direction, bullet(kind, joules, penetrated));
         if (penetrated && module == TrackedBallistics.Module.AMMO && roll(vehicle) < cookOffChance(kind, joules, remainingMm)) {
            vehicle.startCookOff(source, ModuleRules.turretTossChance(kind, joules, remainingMm) * TrackedStowage.tossShare(vehicle.spec(), turretBox));
         }
      }
   }

   private static int bullet(ArmorBallistics.Kind kind, double joules, boolean penetrated) {
      return kind == ArmorBallistics.Kind.KINETIC && joules < 40000.0 ? (penetrated ? 3 : 4) : 0;
   }

   static void engineFailed(HumveeEntity vehicle) {
      if (roll(vehicle) < (ModuleRules.petrol(vehicle.variant()) ? 0.45 : 0.2)) {
         vehicle.ignite(60);
      }
   }

   static void engineFailed(Bmp2Entity vehicle) {
      if (roll(vehicle) < 0.2) {
         vehicle.ignite(60);
      }
   }
}
