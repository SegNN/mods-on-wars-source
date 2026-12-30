package ivf.forge.vehicle;

import ivf.humvee.HumveeWeaponSystem;
import java.util.EnumMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class WeaponPersistence {
   private WeaponPersistence() {
   }

   public static CompoundTag save(HumveeWeaponSystem system) {
      CompoundTag result = new CompoundTag();
      HumveeWeaponSystem.Saved saved = system.save();
      result.putInt("Selected", saved.selected().ordinal());
      result.putFloat("Yaw", saved.yaw());
      result.putFloat("Elevation", saved.elevation());
      result.putLong("Shots", saved.shots());
      ListTag slots = new ListTag();
      saved.magazines().forEach((weapon, m) -> {
         CompoundTag t = new CompoundTag();
         t.putInt("Weapon", weapon.ordinal());
         t.putInt("Ammo", m.ammo());
         t.putInt("Reserve", m.reserve());
         t.putInt("Reload", m.reloadTicks());
         t.putDouble("Cooldown", m.cooldown());
         t.putFloat("Heat", m.heat());
         t.putBoolean("Overheated", m.overheated());
         slots.add(t);
      });
      result.put("Magazines", slots);
      return result;
   }

   public static void load(HumveeWeaponSystem system, CompoundTag tag) {
      EnumMap<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> magazines = new EnumMap<>(HumveeWeaponSystem.Weapon.class);
      ListTag slots = tag.getList("Magazines", 10);

      for (int i = 0; i < slots.size(); i++) {
         CompoundTag t = slots.getCompound(i);
         int id = t.getInt("Weapon");
         if (id >= 0 && id < HumveeWeaponSystem.Weapon.values().length) {
            magazines.put(
               HumveeWeaponSystem.Weapon.byId(id),
               new HumveeWeaponSystem.Magazine(
                  t.getInt("Ammo"), t.getInt("Reserve"), t.getInt("Reload"), t.getDouble("Cooldown"), t.getFloat("Heat"), t.getBoolean("Overheated")
               )
            );
         }
      }

      int selected = tag.getInt("Selected");
      system.restore(
         new HumveeWeaponSystem.Saved(
            selected >= 0 && selected < HumveeWeaponSystem.Weapon.values().length ? HumveeWeaponSystem.Weapon.byId(selected) : system.installed(),
            magazines,
            tag.getFloat("Yaw"),
            tag.getFloat("Elevation"),
            tag.getLong("Shots")
         )
      );
   }
}
