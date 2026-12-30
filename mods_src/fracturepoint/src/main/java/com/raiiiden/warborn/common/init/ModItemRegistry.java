package com.raiiiden.warborn.common.init;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.item.BackpackItem;
import com.raiiiden.warborn.common.item.Materials;
import com.raiiiden.warborn.common.item.PatchItem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.item.WeaponItem;
import com.raiiiden.warborn.common.object.plate.MaterialType;
import com.raiiiden.warborn.common.object.plate.ProtectionTier;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItemRegistry {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "fracturepoint");
   public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "fracturepoint");
   public static final RegistryObject<WBArmorItem> RU_HELMET = ITEMS.register(
      "ru_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "shturmovik_ru")
   );
   public static final RegistryObject<WBArmorItem> SHTURMOVIK_RU_CHESTPLATE = ITEMS.register(
      "shturmovik_ru_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "shturmovik_ru")
   );
   public static final RegistryObject<WBArmorItem> SHTURMOVIKV2_CHESTPLATE = ITEMS.register(
      "shturmovikv2_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "shturmovikv2")
   );
   public static final RegistryObject<WBArmorItem> RAZVETCHIK_CHESTPLATE = ITEMS.register(
      "razvetchik_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "razvetchik")
   );
   public static final RegistryObject<WBArmorItem> MASHINEGUNNER_RU_CHESTPLATE = ITEMS.register(
      "mashinegunner_ru_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "mashinegunner_ru")
   );
   public static final RegistryObject<WBArmorItem> RU_SHOULDERPADS = ITEMS.register(
      "ru_shoulderpads", () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "mashinegunner_ru_shoulderpads")
   );
   public static final RegistryObject<WBArmorItem> SQUAD_LIDER_RU_CHESTPLATE = ITEMS.register(
      "squad_lider_ru_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "squad_lider_ru")
   );
   public static final RegistryObject<BackpackItem> SQUAD_LIDER_RU_BACKPACK = ITEMS.register(
      "squad_lider_ru_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "squad_lider_ru_backpack")
   );
   public static final RegistryObject<BackpackItem> SHTURMOVIK_RU_BACKPACK = ITEMS.register(
      "shturmovik_ru_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "shturmovik_ru_backpack")
   );
   public static final RegistryObject<WBArmorItem> NATO_SQAD_LEADER_HELMET = ITEMS.register(
      "nato_sqad_leader_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_sqad_leader")
   );
   public static final RegistryObject<WBArmorItem> NATO_SQAD_LEADER_CHESTPLATE = ITEMS.register(
      "nato_sqad_leader_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_sqad_leader")
   );
   public static final RegistryObject<BackpackItem> NATO_SQAD_LEADER_BACKPACK = ITEMS.register(
      "nato_sqad_leader_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "nato_sqad_leader_backpack")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHOULDERPADS = ITEMS.register(
      "nato_shoulderpads",
      () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "nato_sqad_leader_shoulderpads")
   );
   public static final RegistryObject<WBArmorItem> NATO_UKR_HELMET = ITEMS.register(
      "nato_ukr_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_ukr")
   );
   public static final RegistryObject<WBArmorItem> NATO_UKR_CHESTPLATE = ITEMS.register(
      "nato_ukr_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_ukr")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHTURMOVIK2_CHESTPLATE = ITEMS.register(
      "nato_shturmovik2_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_shturmovik2")
   );
   public static final RegistryObject<WBArmorItem> NATO_HELMET = ITEMS.register(
      "nato_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_shturmovik")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHTURMOVIK_CHESTPLATE = ITEMS.register(
      "nato_shturmovik_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_shturmovik")
   );
   public static final RegistryObject<WBArmorItem> NATO_MG_CHESTPLATE = ITEMS.register(
      "nato_mg_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_mg")
   );
   public static final RegistryObject<WBArmorItem> NATO_SQAD_LEADER_HELMET_WOODLAND = ITEMS.register(
      "nato_sqad_leader_helmet_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_sqad_leader_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_SQAD_LEADER_CHESTPLATE_WOODLAND = ITEMS.register(
      "nato_sqad_leader_chestplate_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_sqad_leader_woodland")
   );
   public static final RegistryObject<BackpackItem> NATO_SQAD_LEADER_BACKPACK_WOODLAND = ITEMS.register(
      "nato_sqad_leader_backpack_woodland",
      () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "nato_sqad_leader_backpack_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHOULDERPADS_WOODLAND = ITEMS.register(
      "nato_shoulderpads_woodland",
      () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "nato_sqad_leader_shoulderpads_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_UKR_HELMET_WOODLAND = ITEMS.register(
      "nato_ukr_helmet_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_ukr_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_UKR_CHESTPLATE_WOODLAND = ITEMS.register(
      "nato_ukr_chestplate_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_ukr_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHTURMOVIK2_CHESTPLATE_WOODLAND = ITEMS.register(
      "nato_shturmovik2_chestplate_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_shturmovik2_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_HELMET_WOODLAND = ITEMS.register(
      "nato_helmet_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "nato_shturmovik_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_SHTURMOVIK_CHESTPLATE_WOODLAND = ITEMS.register(
      "nato_shturmovik_chestplate_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_shturmovik_woodland")
   );
   public static final RegistryObject<WBArmorItem> NATO_MG_CHESTPLATE_WOODLAND = ITEMS.register(
      "nato_mg_chestplate_woodland", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "nato_mg_woodland")
   );
   public static final RegistryObject<WBArmorItem> BETA7_NVG_HELMET = ITEMS.register(
      "beta7_nvg_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7_nvg")
   );
   public static final RegistryObject<WBArmorItem> BETA7_HELMET = ITEMS.register(
      "beta7_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7")
   );
   public static final RegistryObject<WBArmorItem> BETA7_CHESTPLATE = ITEMS.register(
      "beta7_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "beta7")
   );
   public static final RegistryObject<WBArmorItem> BETA7_LEGGINGS = ITEMS.register(
      "beta7_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "beta7")
   );
   public static final RegistryObject<WBArmorItem> BETA7_SHOULDERPADS = ITEMS.register(
      "beta7_shoulderpads", () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "beta7_shoulderpads")
   );
   public static final RegistryObject<WBArmorItem> BETA7_NVG_HELMET_SLATE = ITEMS.register(
      "beta7_nvg_helmet_slate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7_nvg_slate")
   );
   public static final RegistryObject<WBArmorItem> BETA7_HELMET_SLATE = ITEMS.register(
      "beta7_helmet_slate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7_slate")
   );
   public static final RegistryObject<WBArmorItem> BETA7_CHESTPLATE_SLATE = ITEMS.register(
      "beta7_chestplate_slate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "beta7_slate")
   );
   public static final RegistryObject<WBArmorItem> BETA7_LEGGINGS_SLATE = ITEMS.register(
      "beta7_leggings_slate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "beta7_slate")
   );
   public static final RegistryObject<WBArmorItem> BETA7_SHOULDERPADS_SLATE = ITEMS.register(
      "beta7_shoulderpads_slate",
      () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "beta7_shoulderpads_slate")
   );
   public static final RegistryObject<WBArmorItem> BETA7_NVG_HELMET_ASH = ITEMS.register(
      "beta7_nvg_helmet_ash", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7_nvg_ash")
   );
   public static final RegistryObject<WBArmorItem> BETA7_HELMET_ASH = ITEMS.register(
      "beta7_helmet_ash", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "beta7_ash")
   );
   public static final RegistryObject<WBArmorItem> BETA7_CHESTPLATE_ASH = ITEMS.register(
      "beta7_chestplate_ash", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "beta7_ash")
   );
   public static final RegistryObject<WBArmorItem> BETA7_LEGGINGS_ASH = ITEMS.register(
      "beta7_leggings_ash", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "beta7_ash")
   );
   public static final RegistryObject<WBArmorItem> BETA7_SHOULDERPADS_ASH = ITEMS.register(
      "beta7_shoulderpads_ash", () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "beta7_shoulderpads_ash")
   );
   public static final RegistryObject<Item> KILLA_HELMET = ITEMS.register(
      "killa_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "killa")
   );
   public static final RegistryObject<Item> KILLA_CHESTPLATE = ITEMS.register(
      "killa_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "killa")
   );
   public static final RegistryObject<Item> TAGILLA_HELMET = ITEMS.register(
      "tagilla_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "tagilla")
   );
   public static final RegistryObject<Item> TAGILLA_CHESTPLATE = ITEMS.register(
      "tagilla_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "tagilla")
   );
   public static final RegistryObject<Item> TAGILLA_LEGGINGS = ITEMS.register(
      "tagilla_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "tagilla")
   );
   public static final RegistryObject<Item> INSURGENCY_COMMANDER_HELMET = ITEMS.register(
      "insurgency_commander_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "insurgency_commander")
   );
   public static final RegistryObject<Item> INSURGENCY_COMMANDER_CHESTPLATE = ITEMS.register(
      "insurgency_commander_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "insurgency_commander")
   );
   public static final RegistryObject<Item> INSURGENCY_COMMANDER_SHOULDERPADS = ITEMS.register(
      "insurgency_commander_shoulderpads",
      () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "insurgency_commander_shoulderpads")
   );
   public static final RegistryObject<Item> INSURGENCY_COMMANDER_LEGGINGS = ITEMS.register(
      "insurgency_commander_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "insurgency_commander")
   );
   public static final RegistryObject<Item> INSURGENCY_SHTURMOVIK_HELMET = ITEMS.register(
      "insurgency_shturmovik_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "insurgency_shturmovik")
   );
   public static final RegistryObject<Item> INSURGENCY_SHTURMOVIK_CHESTPLATE = ITEMS.register(
      "insurgency_shturmovik_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "insurgency_shturmovik")
   );
   public static final RegistryObject<BackpackItem> INSURGENCY_SHTURMOVIK_BACKPACK = ITEMS.register(
      "insurgency_shturmovik_backpack",
      () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "insurgency_shturmovik_backpack")
   );
   public static final RegistryObject<Item> SOVIET_SOLDIER_HELMET = ITEMS.register(
      "soviet_soldier_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "soviet_soldier")
   );
   public static final RegistryObject<Item> SOVIET_UNIFORM = ITEMS.register(
      "soviet_uniform", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "soviet_uniform")
   );
   public static final RegistryObject<Item> SOVIET_SOLDIER_CHESTPLATE = ITEMS.register(
      "soviet_soldier_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "soviet_soldier")
   );
   public static final RegistryObject<Item> SOVIET_LEGGINGS = ITEMS.register(
      "soviet_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "soviet_soldier")
   );
   public static final RegistryObject<BackpackItem> SOVIET_SOLDIER_BACKPACK = ITEMS.register(
      "soviet_soldier_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "soviet_soldier_backpack")
   );
   public static final RegistryObject<Item> SOVIET_OFFICER_HELMET = ITEMS.register(
      "soviet_officer_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "soviet_officer")
   );
   public static final RegistryObject<Item> SOVIET_OFFICER_CHESTPLATE = ITEMS.register(
      "soviet_officer_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "soviet_officer")
   );
   public static final RegistryObject<Item> SSO_SQUAD_LEADER_HELMET = ITEMS.register(
      "sso_squad_leader_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "sso_squad_leader")
   );
   public static final RegistryObject<Item> SSO_SQUAD_LEADER_CHESTPLATE = ITEMS.register(
      "sso_squad_leader_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "sso_squad_leader")
   );
   public static final RegistryObject<Item> SSO_SQUAD_LEADER_LEGGINGS = ITEMS.register(
      "sso_squad_leader_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "sso_squad_leader")
   );
   public static final RegistryObject<Item> SSO_SOLDIER_HELMET = ITEMS.register(
      "sso_soldier_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "sso_soldier")
   );
   public static final RegistryObject<Item> SSO_SOLDIER_CHESTPLATE = ITEMS.register(
      "sso_soldier_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "sso_soldier")
   );
   public static final RegistryObject<Item> SSO_SOLDIER_LEGGINGS = ITEMS.register(
      "sso_soldier_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "sso_soldier")
   );
   public static final RegistryObject<BackpackItem> SSO_SOLDIER_BACKPACK = ITEMS.register(
      "sso_soldier_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "sso_soldier_backpack")
   );
   public static final RegistryObject<Item> SSO_MACHINE_GUNNER_HELMET = ITEMS.register(
      "sso_machine_gunner_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "sso_machine_gunner")
   );
   public static final RegistryObject<Item> SSO_MACHINE_GUNNER_CHESTPLATE = ITEMS.register(
      "sso_machine_gunner_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "sso_machine_gunner")
   );
   public static final RegistryObject<Item> SSO_MACHINE_GUNNER_LEGGINGS = ITEMS.register(
      "sso_machine_gunner_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "sso_machine_gunner")
   );
   public static final RegistryObject<BackpackItem> SSO_MACHINE_GUNNER_BACKPACK = ITEMS.register(
      "sso_machine_gunner_backpack",
      () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "sso_machine_gunner_backpack")
   );
   public static final RegistryObject<Item> SSO_SHOULDERPADS = ITEMS.register(
      "sso_shoulderpads", () -> new WBArmorItem(Materials.WARBORN_SHOULDERPADS, Type.CHESTPLATE, new Properties().stacksTo(1), "sso_shoulderpads")
   );
   public static final RegistryObject<Item> FSB_SOLDIER_HELMET = ITEMS.register(
      "fsb_soldier_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "fsb_soldier")
   );
   public static final RegistryObject<Item> FSB_UNIFORM = ITEMS.register(
      "fsb_uniform", () -> new WBArmorItem(Materials.WARBORN_UNIFORM, Type.CHESTPLATE, new Properties(), "fsb_uniform")
   );
   public static final RegistryObject<Item> FSB_SOLDIER_CHESTPLATE = ITEMS.register(
      "fsb_soldier_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "fsb_soldier")
   );
   public static final RegistryObject<Item> FSB_LEGGINGS = ITEMS.register(
      "fsb_leggings", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.LEGGINGS, new Properties(), "fsb_soldier")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_HELMET = ITEMS.register(
      "frontline_russian_armor_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_russian_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_CHESTPLATE = ITEMS.register(
      "frontline_russian_armor_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_russian_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_2_HELMET = ITEMS.register(
      "frontline_russian_armor_2_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_russian_armor_2")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_2_CHESTPLATE = ITEMS.register(
      "frontline_russian_armor_2_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_russian_armor_2")
   );
   public static final RegistryObject<Item> ELITE_FRONTLINE_RUSSIAN_ARMOR_HELMET = ITEMS.register(
      "elite_frontline_russian_armor_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "elite_frontline_russian_armor")
   );
   public static final RegistryObject<Item> ELITE_FRONTLINE_RUSSIAN_ARMOR_CHESTPLATE = ITEMS.register(
      "elite_frontline_russian_armor_chestplate",
      () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "elite_frontline_russian_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_HELMET = ITEMS.register(
      "frontline_nato_armor_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_nato_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_CHESTPLATE = ITEMS.register(
      "frontline_nato_armor_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_nato_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_2_HELMET = ITEMS.register(
      "frontline_nato_armor_2_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_nato_armor_2")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_2_CHESTPLATE = ITEMS.register(
      "frontline_nato_armor_2_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_nato_armor_2")
   );
   public static final RegistryObject<Item> ELITE_FRONTLINE_NATO_ARMOR_HELMET = ITEMS.register(
      "elite_frontline_nato_armor_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "elite_frontline_nato_armor")
   );
   public static final RegistryObject<Item> ELITE_FRONTLINE_NATO_ARMOR_CHESTPLATE = ITEMS.register(
      "elite_frontline_nato_armor_chestplate", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "elite_frontline_nato_armor")
   );
   public static final RegistryObject<Item> FRONTLINE_TANKIST_HELMET = ITEMS.register(
      "frontline_tankist_helmet", () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "tankist")
   );
   public static final RegistryObject<BackpackItem> FRONTLINE_RUSSIAN_BACKPACK = ITEMS.register(
      "frontline_russian_backpack",
      () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "frontline_russian_backpack")
   );
   public static final RegistryObject<BackpackItem> FRONTLINE_NATO_BACKPACK = ITEMS.register(
      "frontline_nato_backpack", () -> new BackpackItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties().stacksTo(1), "frontline_nato_backpack")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_2_HELMET_MASKALAT = ITEMS.register(
      "frontline_nato_armor_2_helmet_maskalat",
      () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_nato_armor_2_maskalat")
   );
   public static final RegistryObject<Item> FRONTLINE_NATO_ARMOR_2_CHESTPLATE_MASKALAT = ITEMS.register(
      "frontline_nato_armor_2_chestplate_maskalat",
      () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_nato_armor_2_maskalat")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_2_HELMET_MASKALAT = ITEMS.register(
      "frontline_russian_armor_2_helmet_maskalat",
      () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.HELMET, new Properties(), "frontline_russian_armor_2_maskalat")
   );
   public static final RegistryObject<Item> FRONTLINE_RUSSIAN_ARMOR_2_CHESTPLATE_MASKALAT = ITEMS.register(
      "frontline_russian_armor_2_chestplate_maskalat",
      () -> new WBArmorItem(Materials.WARBORN_ARMOR, Type.CHESTPLATE, new Properties(), "frontline_russian_armor_2_maskalat")
   );
   public static final RegistryObject<Item> TAGILLA_MOLOT = ITEMS.register("tagilla_molot", () -> new WeaponItem(new Properties().stacksTo(1).durability(500)));
   public static final RegistryObject<ArmorPlateItem> STEEL_PLATE_LEVEL_III = ITEMS.register(
      "steel_plate_level_iii", () -> new ArmorPlateItem(ProtectionTier.LEVEL_III, MaterialType.STEEL, new Properties())
   );
   public static final RegistryObject<ArmorPlateItem> CERAMIC_PLATE_LEVEL_IV = ITEMS.register(
      "ceramic_plate_level_iv", () -> new ArmorPlateItem(ProtectionTier.LEVEL_IV, MaterialType.CERAMIC, new Properties())
   );
   public static final RegistryObject<ArmorPlateItem> KEVLAR_PLATE_LEVEL_IIIA = ITEMS.register(
      "kevlar_plate_level_iiia", () -> new ArmorPlateItem(ProtectionTier.LEVEL_IIIA, MaterialType.SOFT_KEVLAR, new Properties())
   );
   public static final RegistryObject<ArmorPlateItem> COMPOSITE_PLATE_LEVEL_IV = ITEMS.register(
      "composite_plate_level_iv", () -> new ArmorPlateItem(ProtectionTier.LEVEL_IV, MaterialType.COMPOSITE, new Properties())
   );
   public static final RegistryObject<ArmorPlateItem> POLYETHYLENE_PLATE_LEVEL_III = ITEMS.register(
      "polyethylene_plate_level_iii", () -> new ArmorPlateItem(ProtectionTier.LEVEL_III, MaterialType.POLYETHYLENE, new Properties())
   );
   public static final RegistryObject<Item> PATCH = ITEMS.register("patch", () -> new PatchItem(new Properties().stacksTo(16)));
   public static final RegistryObject<CreativeModeTab> WARBORN_TAB = CREATIVE_MODE_TABS.register(
      "warborn_tab",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.warborn_tab"))
         .icon(() -> new ItemStack((ItemLike)RU_HELMET.get()))
         .displayItems((enabledFeatures, entries) -> {
            entries.accept((ItemLike)RU_HELMET.get());
            entries.accept((ItemLike)SHTURMOVIK_RU_CHESTPLATE.get());
            entries.accept((ItemLike)SHTURMOVIK_RU_BACKPACK.get());
            entries.accept((ItemLike)RU_SHOULDERPADS.get());
            entries.accept((ItemLike)SHTURMOVIKV2_CHESTPLATE.get());
            entries.accept((ItemLike)RAZVETCHIK_CHESTPLATE.get());
            entries.accept((ItemLike)MASHINEGUNNER_RU_CHESTPLATE.get());
            entries.accept((ItemLike)SQUAD_LIDER_RU_CHESTPLATE.get());
            entries.accept((ItemLike)SQUAD_LIDER_RU_BACKPACK.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_HELMET.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_CHESTPLATE.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_BACKPACK.get());
            entries.accept((ItemLike)NATO_SHOULDERPADS.get());
            entries.accept((ItemLike)NATO_UKR_HELMET.get());
            entries.accept((ItemLike)NATO_UKR_CHESTPLATE.get());
            entries.accept((ItemLike)NATO_SHTURMOVIK2_CHESTPLATE.get());
            entries.accept((ItemLike)NATO_HELMET.get());
            entries.accept((ItemLike)NATO_SHTURMOVIK_CHESTPLATE.get());
            entries.accept((ItemLike)NATO_MG_CHESTPLATE.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_HELMET_WOODLAND.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_CHESTPLATE_WOODLAND.get());
            entries.accept((ItemLike)NATO_SQAD_LEADER_BACKPACK_WOODLAND.get());
            entries.accept((ItemLike)NATO_SHOULDERPADS_WOODLAND.get());
            entries.accept((ItemLike)NATO_UKR_HELMET_WOODLAND.get());
            entries.accept((ItemLike)NATO_UKR_CHESTPLATE_WOODLAND.get());
            entries.accept((ItemLike)NATO_SHTURMOVIK2_CHESTPLATE_WOODLAND.get());
            entries.accept((ItemLike)NATO_HELMET_WOODLAND.get());
            entries.accept((ItemLike)NATO_SHTURMOVIK_CHESTPLATE_WOODLAND.get());
            entries.accept((ItemLike)NATO_MG_CHESTPLATE_WOODLAND.get());
            entries.accept((ItemLike)BETA7_NVG_HELMET.get());
            entries.accept((ItemLike)BETA7_HELMET.get());
            entries.accept((ItemLike)BETA7_CHESTPLATE.get());
            entries.accept((ItemLike)BETA7_LEGGINGS.get());
            entries.accept((ItemLike)BETA7_SHOULDERPADS.get());
            entries.accept((ItemLike)BETA7_NVG_HELMET_SLATE.get());
            entries.accept((ItemLike)BETA7_HELMET_SLATE.get());
            entries.accept((ItemLike)BETA7_CHESTPLATE_SLATE.get());
            entries.accept((ItemLike)BETA7_LEGGINGS_SLATE.get());
            entries.accept((ItemLike)BETA7_SHOULDERPADS_SLATE.get());
            entries.accept((ItemLike)BETA7_NVG_HELMET_ASH.get());
            entries.accept((ItemLike)BETA7_HELMET_ASH.get());
            entries.accept((ItemLike)BETA7_CHESTPLATE_ASH.get());
            entries.accept((ItemLike)BETA7_LEGGINGS_ASH.get());
            entries.accept((ItemLike)BETA7_SHOULDERPADS_ASH.get());
            entries.accept((ItemLike)KILLA_HELMET.get());
            entries.accept((ItemLike)KILLA_CHESTPLATE.get());
            entries.accept((ItemLike)TAGILLA_HELMET.get());
            entries.accept((ItemLike)TAGILLA_CHESTPLATE.get());
            entries.accept((ItemLike)TAGILLA_LEGGINGS.get());
            entries.accept((ItemLike)INSURGENCY_COMMANDER_HELMET.get());
            entries.accept((ItemLike)INSURGENCY_COMMANDER_CHESTPLATE.get());
            entries.accept((ItemLike)INSURGENCY_COMMANDER_SHOULDERPADS.get());
            entries.accept((ItemLike)INSURGENCY_COMMANDER_LEGGINGS.get());
            entries.accept((ItemLike)INSURGENCY_SHTURMOVIK_HELMET.get());
            entries.accept((ItemLike)INSURGENCY_SHTURMOVIK_CHESTPLATE.get());
            entries.accept((ItemLike)INSURGENCY_SHTURMOVIK_BACKPACK.get());
            entries.accept((ItemLike)SOVIET_SOLDIER_HELMET.get());
            entries.accept((ItemLike)SOVIET_UNIFORM.get());
            entries.accept((ItemLike)SOVIET_SOLDIER_CHESTPLATE.get());
            entries.accept((ItemLike)SOVIET_LEGGINGS.get());
            entries.accept((ItemLike)SOVIET_SOLDIER_BACKPACK.get());
            entries.accept((ItemLike)SOVIET_OFFICER_HELMET.get());
            entries.accept((ItemLike)SOVIET_OFFICER_CHESTPLATE.get());
            entries.accept((ItemLike)SSO_SQUAD_LEADER_HELMET.get());
            entries.accept((ItemLike)SSO_SQUAD_LEADER_CHESTPLATE.get());
            entries.accept((ItemLike)SSO_SQUAD_LEADER_LEGGINGS.get());
            entries.accept((ItemLike)SSO_SOLDIER_HELMET.get());
            entries.accept((ItemLike)SSO_SOLDIER_CHESTPLATE.get());
            entries.accept((ItemLike)SSO_SOLDIER_LEGGINGS.get());
            entries.accept((ItemLike)SSO_SOLDIER_BACKPACK.get());
            entries.accept((ItemLike)SSO_MACHINE_GUNNER_HELMET.get());
            entries.accept((ItemLike)SSO_MACHINE_GUNNER_CHESTPLATE.get());
            entries.accept((ItemLike)SSO_MACHINE_GUNNER_LEGGINGS.get());
            entries.accept((ItemLike)SSO_SHOULDERPADS.get());
            entries.accept((ItemLike)SSO_MACHINE_GUNNER_BACKPACK.get());
            entries.accept((ItemLike)FSB_SOLDIER_HELMET.get());
            entries.accept((ItemLike)FSB_UNIFORM.get());
            entries.accept((ItemLike)FSB_SOLDIER_CHESTPLATE.get());
            entries.accept((ItemLike)FSB_LEGGINGS.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_HELMET.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_CHESTPLATE.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_HELMET.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_CHESTPLATE.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_2_HELMET.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_2_CHESTPLATE.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_2_HELMET_MASKALAT.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_ARMOR_2_CHESTPLATE_MASKALAT.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_2_HELMET.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_2_CHESTPLATE.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_2_HELMET_MASKALAT.get());
            entries.accept((ItemLike)FRONTLINE_NATO_ARMOR_2_CHESTPLATE_MASKALAT.get());
            entries.accept((ItemLike)ELITE_FRONTLINE_RUSSIAN_ARMOR_HELMET.get());
            entries.accept((ItemLike)ELITE_FRONTLINE_RUSSIAN_ARMOR_CHESTPLATE.get());
            entries.accept((ItemLike)ELITE_FRONTLINE_NATO_ARMOR_HELMET.get());
            entries.accept((ItemLike)ELITE_FRONTLINE_NATO_ARMOR_CHESTPLATE.get());
            entries.accept((ItemLike)FRONTLINE_TANKIST_HELMET.get());
            entries.accept((ItemLike)FRONTLINE_RUSSIAN_BACKPACK.get());
            entries.accept((ItemLike)FRONTLINE_NATO_BACKPACK.get());
            entries.accept((ItemLike)TAGILLA_MOLOT.get());
            entries.accept((ItemLike)STEEL_PLATE_LEVEL_III.get());
            entries.accept((ItemLike)CERAMIC_PLATE_LEVEL_IV.get());
            entries.accept((ItemLike)KEVLAR_PLATE_LEVEL_IIIA.get());
            entries.accept((ItemLike)COMPOSITE_PLATE_LEVEL_IV.get());
            entries.accept((ItemLike)POLYETHYLENE_PLATE_LEVEL_III.get());
            entries.accept((ItemLike)PATCH.get());
         })
         .build()
   );
   private static final Map<String, RegistryObject<ArmorPlateItem>> PLATE_REGISTRY = new HashMap<>();

   public static Item getPlateItem(ProtectionTier tier, MaterialType material) {
      if (PLATE_REGISTRY.isEmpty()) {
         PLATE_REGISTRY.put(ProtectionTier.LEVEL_III.name() + "_" + MaterialType.STEEL.name(), STEEL_PLATE_LEVEL_III);
         PLATE_REGISTRY.put(ProtectionTier.LEVEL_IV.name() + "_" + MaterialType.CERAMIC.name(), CERAMIC_PLATE_LEVEL_IV);
         PLATE_REGISTRY.put(ProtectionTier.LEVEL_IIIA.name() + "_" + MaterialType.SOFT_KEVLAR.name(), KEVLAR_PLATE_LEVEL_IIIA);
         PLATE_REGISTRY.put(ProtectionTier.LEVEL_IV.name() + "_" + MaterialType.COMPOSITE.name(), COMPOSITE_PLATE_LEVEL_IV);
         PLATE_REGISTRY.put(ProtectionTier.LEVEL_III.name() + "_" + MaterialType.POLYETHYLENE.name(), POLYETHYLENE_PLATE_LEVEL_III);
      }

      String key = tier.name() + "_" + material.name();
      return PLATE_REGISTRY.containsKey(key) ? (Item)PLATE_REGISTRY.get(key).get() : (Item)STEEL_PLATE_LEVEL_III.get();
   }
}
