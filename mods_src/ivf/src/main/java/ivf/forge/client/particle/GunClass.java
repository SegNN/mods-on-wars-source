package ivf.forge.client.particle;

import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class GunClass {
   static final double MAIN_GUN_REACH = 3.5;
   private static final Map<UUID, Entity> SEEN = new HashMap<>();
   private static ClientLevel level;

   private GunClass() {
   }

   public static GunClass.Kind of(MountedWeapons.Effect effect) {
      if (!effect.impact() && !effect.flight()) {
         Entity entity = shooter(effect.vehicle());
         if (entity instanceof Zu23Entity) {
            return GunClass.Kind.ZU23;
         } else if (entity instanceof Bmp2Entity tracked) {
            HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(effect.weapon());
            if (weapon != HumveeWeaponSystem.Weapon.DSHK && weapon != HumveeWeaponSystem.Weapon.MK19) {
               return GunClass.Kind.OTHER;
            } else if (!tracked.spec().role().equals("MBT")) {
               return GunClass.Kind.AUTOCANNON;
            } else {
               Vec3 muzzle = effect.muzzle();
               double dx = muzzle.x() - tracked.getX();
               double dz = muzzle.z() - tracked.getZ();
               return dx * dx + dz * dz > 12.25 ? GunClass.Kind.TANK_GUN : GunClass.Kind.OTHER;
            }
         } else {
            return GunClass.Kind.OTHER;
         }
      } else {
         return GunClass.Kind.OTHER;
      }
   }

   public static Entity shooter(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && id != null) {
         if (level != mc.level) {
            level = mc.level;
            SEEN.clear();
         }

         Entity entity = SEEN.get(id);
         if (entity != null && !entity.isRemoved()) {
            return entity;
         } else {
            SEEN.remove(id);

            for (Entity e : mc.level.entitiesForRendering()) {
               if (e.getUUID().equals(id)) {
                  if (SEEN.size() >= 256) {
                     SEEN.clear();
                  }

                  SEEN.put(id, e);
                  return e;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static enum Kind {
      OTHER,
      ZU23,
      TANK_GUN,
      AUTOCANNON;
   }
}
