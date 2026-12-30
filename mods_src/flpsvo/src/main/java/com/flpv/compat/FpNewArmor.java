package com.flpv.compat;

import com.raiiiden.warborn.common.item.Materials;
import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class FpNewArmor {
   public static final String NS = "fracturepoint";
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "fracturepoint");

   private FpNewArmor() {
   }

   public static void register(IEventBus var0) {
      ITEMS.register(var0);
   }

   static {
      ITEMS.register("ghillie_white_helmet", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.HELMET, new Properties(), "ghillie_white"));
      ITEMS.register("ghillie_white_chestplate", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.CHESTPLATE, new Properties(), "ghillie_white"));
      ITEMS.register("ghillie_white_leggings", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.LEGGINGS, new Properties(), "ghillie_white"));
      ITEMS.register("ghillie_snow_helmet", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.HELMET, new Properties(), "ghillie_snow"));
      ITEMS.register("ghillie_snow_chestplate", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.CHESTPLATE, new Properties(), "ghillie_snow"));
      ITEMS.register("ghillie_snow_leggings", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.LEGGINGS, new Properties(), "ghillie_snow"));
      ITEMS.register("ghillie_alpine_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "ghillie_alpine"));
      ITEMS.register("ghillie_alpine_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "ghillie_alpine"));
      ITEMS.register("ghillie_alpine_leggings", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.LEGGINGS, new Properties(), "ghillie_alpine"));
      ITEMS.register("armor_s32_carrier_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "armor_s32_carrier"));
      ITEMS.register("thermal_helmet_nato", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_sqad_leader_woodland"));
      ITEMS.register("thermal_helmet_ru", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "shturmovik_ru_pnv"));
      ITEMS.register("ru_helmet_pnv", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "shturmovik_ru_pnv"));
      ITEMS.register("armor_s32_carrier_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "armor_s32_carrier"));
      ITEMS.register("plate_carrier_sso_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "armor_s32_carrier"));
      ITEMS.register("plate_carrier_sso_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "armor_s32_carrier"));
   }
}
