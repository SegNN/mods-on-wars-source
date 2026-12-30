package com.flpv.kit;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.object.capability.PlateHolderCapability;
import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.Plate;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitFp {
   public static final String MOD_ID = "fracturepoint";
   private static Boolean loaded;
   public static final Set<String> PACKED = Set.of("mashinegunner_ru", "razvetchik", "shturmovikv2");
   public static final String PACK_BONE = "rukzak2";

   private KitFp() {
   }

   public static boolean loaded() {
      if (loaded == null) {
         loaded = ModList.get() != null && ModList.get().isLoaded("fracturepoint");
      }

      return loaded;
   }

   public static boolean carriesPack(Item var0) {
      String var1 = geoOf(var0);
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.substring(var1.lastIndexOf(47) + 1, var1.length() - ".geo.json".length());
         return PACKED.contains(var2);
      }
   }

   public static String geoOf(Item var0) {
      return loaded() ? KitFp.Impl.geoOf(var0) : null;
   }

   public static void movePlates(ItemStack var0, ItemStack var1, boolean var2, Consumer<ItemStack> var3) {
      if (loaded() && !var0.isEmpty()) {
         KitFp.Impl.movePlates(var0, var1, var2, var3);
      }
   }

   public static boolean[] plates(ItemStack var0) {
      return loaded() && !var0.isEmpty() ? KitFp.Impl.plates(var0) : null;
   }

   static void fillPlates(ItemStack var0) {
      if (loaded() && !var0.isEmpty()) {
         KitFp.Impl.fillPlates(var0);
      }
   }

   private static final class Impl {
      static void fillPlates(ItemStack var0) {
         Item var1 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("fracturepoint", "kevlar_plate_level_iiia"));
         if (var1 instanceof ArmorPlateItem var2 && ArmorPlateItem.isPlateCompatible(var0)) {
            var0.getCapability(PlateHolderProvider.CAP).ifPresent(var1x -> {
               if (!var1x.hasFrontPlate()) {
                  var1x.insertFrontPlate(new Plate(var2.getTier(), var2.getMaterial()));
               }

               if (!var1x.hasBackPlate()) {
                  var1x.insertBackPlate(new Plate(var2.getTier(), var2.getMaterial()));
               }
            });
         }
      }

      static boolean[] plates(ItemStack var0) {
         if (!ArmorPlateItem.isPlateCompatible(var0)) {
            return null;
         } else {
            PlateHolderCapability var1 = (PlateHolderCapability)var0.getCapability(PlateHolderProvider.CAP).resolve().orElse(null);
            return var1 == null ? null : new boolean[]{var1.hasFrontPlate(), var1.hasBackPlate()};
         }
      }

      static String geoOf(Item var0) {
         return var0 instanceof WBArmorItem var1 ? "fracturepoint:geo/item/armor/" + var1.getArmorType() + ".geo.json" : null;
      }

      static void movePlates(ItemStack var0, ItemStack var1, boolean var2, Consumer<ItemStack> var3) {
         PlateHolderCapability var4 = (PlateHolderCapability)var0.getCapability(PlateHolderProvider.CAP).resolve().orElse(null);
         if (var4 != null) {
            PlateHolderCapability var5 = !var1.isEmpty() && ArmorPlateItem.isPlateCompatible(var1)
               ? (PlateHolderCapability)var1.getCapability(PlateHolderProvider.CAP).resolve().orElse(null)
               : null;
            if (var4.hasFrontPlate()) {
               Plate var6 = var4.getFrontPlate();
               if (var5 != null && !var5.hasFrontPlate()) {
                  var5.insertFrontPlate(var6);
                  var4.removeFrontPlate();
               } else if (var2) {
                  var3.accept(item(var6));
                  var4.removeFrontPlate();
               }
            }

            if (var4.hasBackPlate()) {
               Plate var7 = var4.getBackPlate();
               if (var5 != null && !var5.hasBackPlate()) {
                  var5.insertBackPlate(var7);
                  var4.removeBackPlate();
               } else if (var2) {
                  var3.accept(item(var7));
                  var4.removeBackPlate();
               }
            }
         }
      }

      static ItemStack item(Plate var0) {
         return ArmorPlateItem.createPlateWithHitsRemaining(var0.getTier(), var0.getMaterial(), Math.round(var0.getCurrentDurability()));
      }
   }
}
