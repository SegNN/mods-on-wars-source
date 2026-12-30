package ivf.forge.vehicle;

import ivf.humvee.HumveeVariant;
import java.lang.reflect.Method;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;

public final class BulletArmour {
   private static final String DECIDED_BY = "IvfArmourVehicle";
   private static final String DECIDED = "IvfArmourStops";
   private static Method hurtEntity;
   private static Method bulletOf;
   private static Method attacker;
   private static Method baseAmount;
   private static Method setBaseAmount;

   private BulletArmour() {
   }

   public static BulletArmour.Protection of(Entity vehicle) {
      if (vehicle instanceof HumveeEntity wheeled) {
         return wheeled(wheeled.variant());
      } else if (!(vehicle instanceof Bmp2Entity tracked)) {
         return BulletArmour.Protection.NONE;
      } else {
         String role = tracked.spec().role();
         return !"MBT".equals(role) && !"MLRS".equals(role) ? BulletArmour.Protection.MEDIUM : BulletArmour.Protection.HEAVY;
      }
   }

   public static BulletArmour.Protection wheeled(HumveeVariant variant) {
      return switch (variant) {
         case M1167, M1167_M2, M1167_DSHK, M1167_MK19, M1167_CROWS, M1036_TOW, M1114, M1114_M2, M1114_DSHK, M1114_MK19, M1114_CROWS, M1046_TOW, TIGR_M, TIGR_M1, MAXXPRO, MAXXPRO_M2, MAXXPRO_DSHK, MAXXPRO_MK19, BRDM2, SCORPION_AGS, SCORPION_KORD -> BulletArmour.Protection.LIGHT;
         case BTR80UP, BTR80A, VARTA, VARTA_DSHK, VARTA_M2, VARTA_MK19 -> BulletArmour.Protection.MEDIUM;
         default -> BulletArmour.Protection.NONE;
      };
   }

   public static boolean stops(Entity vehicle, Entity bullet, double damage) {
      BulletArmour.Protection protection = of(vehicle);
      if (protection == BulletArmour.Protection.NONE) {
         return false;
      } else {
         String ammo = bullet == null ? null : MountedWeapons.ammoOf.apply(bullet);
         if (ammo != null && MountedWeapons.TACZ_WARHEADS.containsKey(ammo)) {
            return false;
         } else {
            boolean stops = BulletCalibre.armour(ammo, damage) < protection.pierceMm;
            if (bullet != null) {
               CompoundTag tag = bullet.getPersistentData();
               tag.putInt("IvfArmourVehicle", vehicle.getId());
               tag.putBoolean("IvfArmourStops", stops);
            }

            return stops;
         }
      }
   }

   public static boolean exposed(Entity vehicle, Entity rider) {
      if (vehicle instanceof HumveeEntity wheeled) {
         int seat = wheeled.seat(rider);
         return seat < 0 || !wheeled.seatedBox(seat);
      } else if (!(vehicle instanceof Bmp2Entity tracked)) {
         return true;
      } else {
         int seat = tracked.seat(rider);
         return seat < 0 || !tracked.level().isClientSide && tracked.seatLift(seat, null) > 0.5;
      }
   }

   static boolean shields(Entity rider, DamageSource source, float amount) {
      if (!BallisticDamage.gunBullet(source)) {
         return false;
      } else {
         Entity bullet = source.getDirectEntity();
         Entity vehicle = CrewProtection.vehicleOf(rider);
         if (bullet != null && vehicle != null) {
            if (source.getEntity() != null && source.getEntity().getRootVehicle() == vehicle) {
               return false;
            } else if (exposed(vehicle, rider)) {
               return false;
            } else {
               CompoundTag tag = bullet.getPersistentData();
               return tag.contains("IvfArmourStops") && tag.getInt("IvfArmourVehicle") == vehicle.getId()
                  ? tag.getBoolean("IvfArmourStops")
                  : stops(vehicle, bullet, MountedWeapons.fullDamage(bullet, amount));
            }
         } else {
            return false;
         }
      }
   }

   public static void register() {
      try {
         if (!ModList.get().isLoaded("tacz")) {
            return;
         }

         Class<?> type = Class.forName("com.tacz.guns.api.event.common.EntityHurtByGunEvent$Pre");
         Class<?> base = type.getSuperclass();
         hurtEntity = base.getMethod("getHurtEntity");
         bulletOf = base.getMethod("getBullet");
         attacker = base.getMethod("getAttacker");
         baseAmount = base.getMethod("getBaseAmount");
         setBaseAmount = type.getMethod("setBaseAmount", float.class);
         MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, type.asSubclass(Event.class), BulletArmour::gunHit);
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var2) {
         hurtEntity = null;
         LogManager.getLogger("ivf").warn("IVF: no TACZ hit hook, armoured vehicles let TACZ bullets to the crew as before ({})", var2.toString());
      }
   }

   private static void gunHit(Event event) {
      if (hurtEntity != null && !event.isCanceled()) {
         try {
            if (!(hurtEntity.invoke(event) instanceof Entity rider && !rider.level().isClientSide)) {
               return;
            }

            Entity vehicle = CrewProtection.vehicleOf(rider);
            if (vehicle == null || of(vehicle) == BulletArmour.Protection.NONE || exposed(vehicle, rider)) {
               return;
            }

            if (!(bulletOf.invoke(event) instanceof Entity bullet)) {
               return;
            }

            Entity shooter = attacker.invoke(event) instanceof Entity e ? e : null;
            if (shooter != null && shooter.getRootVehicle() == vehicle) {
               return;
            }

            String ammo = MountedWeapons.ammoOf.apply(bullet);
            if (ammo != null && MountedWeapons.TACZ_WARHEADS.containsKey(ammo)) {
               return;
            }

            float amount = (Float)baseAmount.invoke(event);
            double damage = MountedWeapons.fullDamage(bullet, amount);
            if (stops(vehicle, bullet, damage)) {
               event.setCanceled(true);
               return;
            }

            double share = CrewProtection.bulletShare(rider, vehicle, bullet, shooter, damage);
            if (share <= 0.001) {
               event.setCanceled(true);
               return;
            }

            CrewProtection.scaled(rider, bullet);
            if (share < 1.0) {
               setBaseAmount.invoke(event, (float)(amount * share));
            }
         } catch (RuntimeException | ReflectiveOperationException var11) {
         }
      }
   }

   public static enum Protection {
      NONE(0.0),
      LIGHT(12.7),
      MEDIUM(14.5),
      HEAVY(Double.POSITIVE_INFINITY);

      public final double pierceMm;

      private Protection(double pierceMm) {
         this.pierceMm = pierceMm;
      }
   }
}
