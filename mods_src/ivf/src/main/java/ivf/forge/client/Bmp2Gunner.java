package ivf.forge.client;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.tracks.TrackedSpec;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

final class Bmp2Gunner implements WeaponClient.Station {
   private static final Bmp2Gunner INSTANCE = new Bmp2Gunner();
   private static Bmp2Weapons.Ammo chosen;
   private static Bmp2Entity vehicle;
   private static boolean reload;
   private static int roof = -1;

   private Bmp2Gunner() {
   }

   static int seats() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e ? e.spec().seats().size() : Bmp2Spec.SEATS.size();
   }

   static WeaponClient.Station station() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e) {
         int var4 = e.seat(mc.player);
         TrackedSpec.RoofGun gun = e.spec().roofGun(var4);
         if (var4 != e.gunnerSeat() && gun == null) {
            vehicle = null;
            chosen = null;
            return null;
         } else {
            if (e != vehicle) {
               vehicle = e;
               chosen = null;
            }

            roof = gun == null ? -1 : e.spec().roofGuns().indexOf(gun);
            return INSTANCE;
         }
      } else {
         vehicle = null;
         chosen = null;
         return null;
      }
   }

   static int request() {
      return station() != null && roof < 0 && chosen != null ? chosen.ordinal() : -1;
   }

   static void reload() {
      if (station() != null) {
         reload = true;
      }
   }

   static boolean takeReload() {
      boolean asked = reload && station() != null;
      reload = false;
      return asked;
   }

   private static Bmp2Weapons.Ammo current() {
      return chosen != null ? chosen : vehicle.weapons().selected();
   }

   @Override
   public Entity vehicle() {
      return vehicle;
   }

   @Override
   public int size() {
      return roof >= 0 ? 1 : vehicle.weapons().carried().size();
   }

   @Override
   public int selected() {
      return roof >= 0 ? 0 : Math.max(0, vehicle.weapons().carried().indexOf(current()));
   }

   @Override
   public void choose(int index) {
      if (roof < 0 && index >= 0 && index < this.size()) {
         chosen = vehicle.weapons().carried().get(index);
      }
   }

   @Override
   public Component keys() {
      Minecraft mc = Minecraft.getInstance();
      return Component.translatable(
         "hud.ivf.bmp2.weapon_keys",
         new Object[]{
            WeaponClient.SELECT.getTranslatedKeyMessage(),
            WeaponClient.RELOAD.getTranslatedKeyMessage(),
            mc.options.keyAttack.getTranslatedKeyMessage(),
            Bmp2Client.OPTICS_KEY.getTranslatedKeyMessage(),
            WeaponClient.SEAT.getTranslatedKeyMessage()
         }
      );
   }

   @Override
   public WeaponClient.Cell cell(int index) {
      Bmp2Weapons weapons = vehicle.weapons();
      Bmp2Weapons.Ammo a = roof >= 0 ? weapons.roof().get(roof) : weapons.carried().get(index);
      int rounds = weapons.rounds(a);
      int reloadTicks = weapons.reloadTicks(a);
      boolean broken = a.group != Bmp2Weapons.Group.SMOKE && roof < 0 && (vehicle.damageMask() & 24) != 0;
      String status = Component.translatable(a.translationKey() + ".round").getString();
      int color = -1;
      if (broken) {
         status = Component.translatable("hud.ivf.mount_broken").getString();
         color = -43691;
      } else if (reloadTicks > 0) {
         status = Component.translatable("hud.ivf.reloading").getString()
            + " "
            + Component.translatable("hud.ivf.seconds", new Object[]{String.format(Locale.ROOT, "%.1f", reloadTicks / 20.0F)}).getString();
         color = -171;
      } else if (weapons.jamTicks(a) > 0) {
         status = Component.translatable("hud.ivf.overheated").getString()
            + " "
            + Component.translatable("hud.ivf.seconds", new Object[]{String.format(Locale.ROOT, "%.1f", weapons.jamTicks(a) / 20.0F)}).getString();
         color = -43691;
      } else if (rounds == 0) {
         status = Component.translatable("hud.ivf.empty").getString();
         color = -43691;
      }

      float bar = reloadTicks > 0 ? 1.0F - (float)reloadTicks / a.reloadTicks : (weapons.jamTicks(a) > 0 ? 1.0F - weapons.jamTicks(a) / 120.0F : 0.0F);
      return new WeaponClient.Cell(
         Component.translatable(a.translationKey()).getString(), status, color, rounds + "/" + weapons.capacity(a), bar, -1, GunScope.label(a), GunScope.round(a)
      );
   }
}
