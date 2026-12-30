package com.flpv.kit;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FLPVKit {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "flpv");
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "flpv");
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "flpv");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "flpv");
   private static final List<KitAnchor> SIDES = List.of(KitAnchor.L_FRONT, KitAnchor.R_FRONT, KitAnchor.L_REAR, KitAnchor.R_REAR);
   private static final List<KitAnchor> PATCH = List.of(KitAnchor.PATCH_CHEST, KitAnchor.PATCH_BACK);
   private static final KitCamo[] ALL = KitCamo.values();
   private static final KitCamo[] LEGACY = new KitCamo[]{
      KitCamo.MULTICAM, KitCamo.MM14, KitCamo.WOODLAND, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.BLACK, KitCamo.EMR, KitCamo.MOSS, KitCamo.OLIVE
   };
   private static final KitCamo[] NATO_WEAR = new KitCamo[]{
      KitCamo.MULTICAM, KitCamo.MM14, KitCamo.WOODLAND, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.BLACK, KitCamo.ALPINE, KitCamo.SNOW, KitCamo.WHITE
   };
   private static final KitCamo[] RF_WEAR = new KitCamo[]{
      KitCamo.OLIVE, KitCamo.MOSS, KitCamo.EMR, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.SNOW, KitCamo.ALPINE, KitCamo.WHITE
   };
   private static final KitCamo[] NV = new KitCamo[]{KitCamo.BLACK, KitCamo.WHITE};
   private static final KitCamo[] PLAIN = new KitCamo[]{KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.MULTICAM, KitCamo.MOSS};
   public static final RegistryObject<KitPartItem> POUCH_MAG3 = part(
      "kit_pouch_mag3", KitPiece.part("pouch_mag3", "carrier", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), LEGACY)
   );
   public static final RegistryObject<KitPartItem> POUCH_DUMP = part(
      "kit_pouch_dump", KitPiece.part("pouch_dump", "carrier", KitAnchor.BELLY, List.of(KitAnchor.BELLY), LEGACY)
   );
   public static final RegistryObject<KitPartItem> POUCH_SIDE = part("kit_pouch_side", KitPiece.part("pouch_side", "carrier", KitAnchor.R_FRONT, SIDES, LEGACY));
   public static final RegistryObject<KitPartItem> POUCH_RADIO = part(
      "kit_pouch_radio", KitPiece.part("pouch_radio", "carrier", KitAnchor.R_REAR, SIDES, LEGACY)
   );
   public static final RegistryObject<KitPartItem> POUCH_REAR = part("kit_pouch_rear", KitPiece.part("pouch_rear", "carrier", KitAnchor.L_REAR, SIDES, LEGACY));
   public static final RegistryObject<KitPartItem> NVG_PVS14 = part(
      "kit_nvg_pvs14", KitPiece.part("nvg_pvs14", "hacc", KitAnchor.NVG, List.of(KitAnchor.NVG), NV)
   );
   public static final RegistryObject<KitPartItem> NVG_PVS31 = part(
      "kit_nvg_pvs31", KitPiece.part("nvg_pvs31", "hacc", KitAnchor.NVG, List.of(KitAnchor.NVG), NV)
   );
   public static final RegistryObject<KitPartItem> NVG_GPNVG = part(
      "kit_nvg_gpnvg", KitPiece.part("nvg_gpnvg", "hacc", KitAnchor.NVG, List.of(KitAnchor.NVG), NV)
   );
   public static final RegistryObject<KitPartItem> LIGHT_RAIL = part(
      "kit_light_rail", KitPiece.part("light_rail", "hacc", KitAnchor.RAIL_R, List.of(KitAnchor.RAIL_R, KitAnchor.RAIL_L))
   );
   public static final RegistryObject<KitPartItem> LIGHT_RAIL_TAN = part(
      "kit_light_rail_tan", KitPiece.part("light_rail_tan", "hacc", KitAnchor.RAIL_R, List.of(KitAnchor.RAIL_R, KitAnchor.RAIL_L))
   );
   public static final RegistryObject<KitPartItem> CW_BATTERY = part(
      "kit_cw_battery", KitPiece.part("cw_battery", "hacc", KitAnchor.HREAR, List.of(KitAnchor.HREAR))
   );
   public static final RegistryObject<KitPartItem> CW_POUCH_RU = part(
      "kit_cw_pouch_ru", KitPiece.part("cw_pouch_ru", "hacc", KitAnchor.HREAR, List.of(KitAnchor.HREAR))
   );
   public static final RegistryObject<KitPartItem> CW_POUCH_US = part(
      "kit_cw_pouch_us", KitPiece.part("cw_pouch_us", "hacc", KitAnchor.HREAR, List.of(KitAnchor.HREAR))
   );
   public static final RegistryObject<KitPartItem> STROBE_ROUND = part(
      "kit_strobe_round", KitPiece.part("strobe_round", "hacc", KitAnchor.HSTROBE, List.of(KitAnchor.HSTROBE))
   );
   public static final RegistryObject<KitPartItem> STROBE_BOX = part(
      "kit_strobe_box", KitPiece.part("strobe_box", "hacc", KitAnchor.HSTROBE, List.of(KitAnchor.HSTROBE))
   );
   public static final RegistryObject<KitPartItem> POUCH_MAG2 = part(
      "kit_pouch_mag2", KitPiece.part("pouch_mag2", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_ADMIN = part(
      "kit_pouch_admin", KitPiece.part("pouch_admin", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_IFAK = part("kit_pouch_ifak", KitPiece.part("pouch_ifak", "pouches", KitAnchor.R_REAR, SIDES, ALL));
   public static final RegistryObject<KitPartItem> POUCH_GRENADE = part(
      "kit_pouch_grenade", KitPiece.part("pouch_grenade", "pouches", KitAnchor.R_FRONT, SIDES, ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_MAG1 = part("kit_pouch_mag1", KitPiece.part("pouch_mag1", "pouches", KitAnchor.R_FRONT, SIDES, ALL));
   public static final RegistryObject<KitPartItem> POUCH_TQ = part("kit_pouch_tq", KitPiece.part("pouch_tq", "pouches", KitAnchor.R_FRONT, SIDES, ALL));
   public static final RegistryObject<KitPartItem> POUCH_NVG = part("kit_pouch_nvg", KitPiece.part("pouch_nvg", "pouches", KitAnchor.L_REAR, SIDES, ALL));
   public static final RegistryObject<KitPartItem> POUCH_HYDRO = part(
      "kit_pouch_hydro", KitPiece.part("pouch_hydro", "pouches", KitAnchor.BACK, List.of(KitAnchor.BACK), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_FLAP3 = part(
      "kit_pouch_flap3", KitPiece.part("pouch_flap3", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_MAG3_BUNGEE = part(
      "kit_pouch_mag3_bungee", KitPiece.part("pouch_mag3_bungee", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_MAG4 = part(
      "kit_pouch_mag4", KitPiece.part("pouch_mag4", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_SLICK = part(
      "kit_pouch_slick", KitPiece.part("pouch_slick", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_MAG3_FLAP = part(
      "kit_pouch_mag3_flap", KitPiece.part("pouch_mag3_flap", "pouches", KitAnchor.PLACARD, List.of(KitAnchor.PLACARD), ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_DANGLER = part(
      "kit_pouch_dangler", KitPiece.part("pouch_dangler", "pouches", KitAnchor.BELLY, List.of(KitAnchor.BELLY), ALL)
   );
   private static final List<KitAnchor> HANGS = List.of(KitAnchor.HANG_R, KitAnchor.HANG_L);
   public static final RegistryObject<KitPartItem> CHEM_RED = part("kit_chem_red", KitPiece.part("chem_red", "pouches", KitAnchor.HANG_R, HANGS, KitCamo.BLACK));
   public static final RegistryObject<KitPartItem> CHEM_GREEN = part(
      "kit_chem_green", KitPiece.part("chem_green", "pouches", KitAnchor.HANG_R, HANGS, KitCamo.BLACK)
   );
   public static final RegistryObject<KitPartItem> CHEM_PINK = part(
      "kit_chem_pink", KitPiece.part("chem_pink", "pouches", KitAnchor.HANG_R, HANGS, KitCamo.BLACK)
   );
   public static final RegistryObject<KitPartItem> TAPE_ROLL = part(
      "kit_tape_roll", KitPiece.part("tape_roll", "pouches", KitAnchor.HANG_R, HANGS, KitCamo.BLACK)
   );
   public static final RegistryObject<KitPartItem> GLOVES_HANG = part("kit_gloves_hang", KitPiece.part("gloves_hang", "pouches", KitAnchor.HANG_L, HANGS, ALL));
   public static final RegistryObject<KitPartItem> RADIO_AZART = part("kit_radio_azart", KitPiece.part("radio_azart", "pouches", KitAnchor.L_REAR, SIDES, ALL));
   public static final RegistryObject<KitPartItem> RADIO_PRC152 = part(
      "kit_radio_prc152", KitPiece.part("radio_prc152", "pouches", KitAnchor.L_REAR, SIDES, ALL)
   );
   public static final RegistryObject<KitPartItem> POUCH_DANGLER_BAG = part(
      "kit_pouch_dangler_bag", KitPiece.part("pouch_dangler_bag", "pouches", KitAnchor.BELLY, List.of(KitAnchor.BELLY), ALL)
   );
   public static final RegistryObject<KitPartItem> PANEL_LASER = part(
      "kit_panel_laser", KitPiece.part("panel_laser", "pouches", KitAnchor.BACK, List.of(KitAnchor.BACK), ALL)
   );
   public static final RegistryObject<KitPartItem> PANEL_ASSAULT = part(
      "kit_panel_assault", KitPiece.part("panel_assault", "pouches", KitAnchor.BACK, List.of(KitAnchor.BACK), ALL)
   );
   public static final RegistryObject<KitPartItem> PANEL_MED = part(
      "kit_panel_med", KitPiece.part("panel_med", "pouches", KitAnchor.BACK, List.of(KitAnchor.BACK), ALL)
   );
   public static final RegistryObject<KitPartItem> PANEL_FLARES = part(
      "kit_panel_flares", KitPiece.part("panel_flares", "pouches", KitAnchor.BACK, List.of(KitAnchor.BACK), ALL)
   );
   public static final RegistryObject<KitPartItem> GHILLIE_HELMET_LEAF = part("kit_ghillie_helmet_leaf", ghillie("helmet_leaf", KitAnchor.HGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_HELMET_SMALL = part("kit_ghillie_helmet_small", ghillie("helmet_small", KitAnchor.HGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_HELMET_OAK = part("kit_ghillie_helmet_oak", ghillie("helmet_oak", KitAnchor.HGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_VEST_LEAF = part("kit_ghillie_vest_leaf", ghillie("vest_leaf", KitAnchor.VGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_VEST_SMALL = part("kit_ghillie_vest_small", ghillie("vest_small", KitAnchor.VGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_VEST_OAK = part("kit_ghillie_vest_oak", ghillie("vest_oak", KitAnchor.VGHILLIE));
   public static final RegistryObject<KitPartItem> CLOAK = part(
      "kit_cloak", KitPiece.part("cloak", "cloak", KitAnchor.VGHILLIE, List.of(KitAnchor.VGHILLIE), KitCamo.values())
   );
   public static final RegistryObject<KitPartItem> GHILLIE_LEGS_LEAF = part("kit_ghillie_legs_leaf", ghillie("legs_leaf", KitAnchor.LGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_LEGS_SMALL = part("kit_ghillie_legs_small", ghillie("legs_small", KitAnchor.LGHILLIE));
   public static final RegistryObject<KitPartItem> GHILLIE_LEGS_OAK = part("kit_ghillie_legs_oak", ghillie("legs_oak", KitAnchor.LGHILLIE));
   public static final RegistryObject<KitPartItem> PATCH_PHONE = part(
      "kit_patch_phone", KitPiece.part("patch_phone", "patches", KitAnchor.PATCH_CHEST, List.of(KitAnchor.PATCH_CHEST))
   );
   public static final RegistryObject<KitPartItem> HEADSET_COMTAC = part(
      "kit_headset_comtac", KitPiece.part("headset_comtac", "hacc", KitAnchor.EARS, List.of(KitAnchor.EARS))
   );
   public static final RegistryObject<KitPartItem> HEADSET_GSSH = part(
      "kit_headset_gssh", KitPiece.part("headset_gssh", "hacc", KitAnchor.EARS, List.of(KitAnchor.EARS))
   );
   public static final RegistryObject<KitPartItem> HEADSET_BLACK = part(
      "kit_headset_black", KitPiece.part("headset_black", "hacc", KitAnchor.EARS, List.of(KitAnchor.EARS))
   );
   public static final RegistryObject<KitPartItem> GOGGLES_TOP = part(
      "kit_goggles_top", KitPiece.part("goggles_top", "hacc", KitAnchor.HTOP, List.of(KitAnchor.HTOP))
   );
   public static final RegistryObject<KitPartItem> BAND_RED = part("kit_band_red", KitPiece.part("band_red", "hacc", KitAnchor.BAND, List.of(KitAnchor.BAND)));
   public static final RegistryObject<KitPartItem> BAND_BLUE = part(
      "kit_band_blue", KitPiece.part("band_blue", "hacc", KitAnchor.BAND, List.of(KitAnchor.BAND))
   );
   public static final RegistryObject<KitPartItem> BAND_WHITE = part(
      "kit_band_white", KitPiece.part("band_white", "hacc", KitAnchor.BAND, List.of(KitAnchor.BAND))
   );
   public static final RegistryObject<KitPartItem> BAND_YELLOW = part(
      "kit_band_yellow", KitPiece.part("band_yellow", "hacc", KitAnchor.BAND, List.of(KitAnchor.BAND))
   );
   public static final RegistryObject<KitPartItem> BAND_GREEN = part(
      "kit_band_green", KitPiece.part("band_green", "hacc", KitAnchor.BAND, List.of(KitAnchor.BAND))
   );
   public static final RegistryObject<KitPartItem> PATCH_FLAG_RU = part(
      "kit_patch_flag_ru", KitPiece.part("patch_flag_ru", "patches", KitAnchor.PATCH_CHEST, PATCH)
   );
   public static final RegistryObject<KitPartItem> PATCH_FLAG_UA = part(
      "kit_patch_flag_ua", KitPiece.part("patch_flag_ua", "patches", KitAnchor.PATCH_CHEST, PATCH)
   );
   public static final RegistryObject<KitPartItem> PATCH_FLAG_US = part(
      "kit_patch_flag_us", KitPiece.part("patch_flag_us", "patches", KitAnchor.PATCH_CHEST, PATCH)
   );
   public static final RegistryObject<KitPartItem> PATCH_IR = part("kit_patch_ir", KitPiece.part("patch_ir", "patches", KitAnchor.PATCH_CHEST, PATCH));
   public static final RegistryObject<KitWearItem> GLASSES = wear("kit_glasses_ballistic", KitSlot.EYES, KitPiece.armor("glasses_a", "face"));
   public static final RegistryObject<KitWearItem> GLASSES_AMBER = wear("kit_glasses_amber", KitSlot.EYES, KitPiece.armor("glasses_b", "face"));
   public static final RegistryObject<KitWearItem> BACKPACK_ASSAULT = wear(
      "kit_backpack_assault", KitSlot.BACKPACK, KitPiece.borrowed("fp_assault_pack", "fracturepoint:textures/item/armor/mashinegunner_ru.png", null, List.of())
   );
   public static final RegistryObject<KitWearItem> GLASSES_CLEAR = wear("kit_glasses_clear", KitSlot.EYES, KitPiece.armor("glasses_c", "face"));
   public static final RegistryObject<KitWearItem> GLASSES_MIRROR = wear("kit_glasses_mirror", KitSlot.EYES, KitPiece.armor("glasses_d", "face"));
   public static final RegistryObject<KitWearItem> GLASSES_SPORT = wear("kit_glasses_sport", KitSlot.EYES, KitPiece.armor("glasses_sport", "face"));
   public static final RegistryObject<KitWearItem> GOGGLES = wear("kit_goggles", KitSlot.EYES, KitPiece.armor("goggles", "face"));
   public static final RegistryObject<KitWearItem> BALACLAVA = wear("kit_balaclava", KitSlot.FACE, KitPiece.armor("balaclava", "face", ALL));
   public static final RegistryObject<KitWearItem> GAITER = wear("kit_gaiter", KitSlot.FACE, KitPiece.armor("gaiter", "face", ALL));
   public static final RegistryObject<KitWearItem> GAITER_SKULL = wear("kit_gaiter_skull", KitSlot.FACE, KitPiece.armor("gaiter_skull", "face", KitCamo.BLACK));
   public static final RegistryObject<KitWearItem> SHEMAGH = wear(
      "kit_shemagh", KitSlot.FACE, KitPiece.armor("shemagh", "face", KitCamo.COYOTE, KitCamo.OLIVE, KitCamo.BLACK, KitCamo.MULTICAM)
   );
   public static final RegistryObject<KitWearItem> GAITER_KNIT = wear(
      "kit_gaiter_knit", KitSlot.FACE, KitPiece.armor("gaiter_knit", "face", KitCamo.OLIVE, KitCamo.BLACK, KitCamo.COYOTE)
   );
   public static final RegistryObject<KitWearItem> GLOVES = wear(
      "kit_gloves",
      KitSlot.GLOVES,
      KitPiece.armor("gloves", "hands", KitCamo.COYOTE, KitCamo.BLACK, KitCamo.RANGER_GREEN, KitCamo.OLIVE, KitCamo.MULTICAM, KitCamo.WHITE)
   );
   public static final RegistryObject<KitWearItem> GLOVES_THIN = wear(
      "kit_gloves_thin",
      KitSlot.GLOVES,
      KitPiece.armor("gloves_thin", "hands", KitCamo.BLACK, KitCamo.COYOTE, KitCamo.OLIVE, KitCamo.RANGER_GREEN, KitCamo.MULTICAM)
   );
   public static final RegistryObject<KitWearItem> GLOVES_FINGERLESS = wear(
      "kit_gloves_fingerless", KitSlot.GLOVES, KitPiece.armor("gloves_fingerless", "hands", KitCamo.BLACK, KitCamo.COYOTE, KitCamo.OLIVE)
   );
   public static final RegistryObject<KitWearItem> GLOVES_ASSAULT = wear(
      "kit_gloves_assault", KitSlot.GLOVES, KitPiece.armor("gloves_assault", "hands", KitCamo.COYOTE, KitCamo.BLACK)
   );
   public static final RegistryObject<KitWearItem> WATCH_G = wear("kit_watch_g", KitSlot.WATCH, KitPiece.armor("watch_g", "hands"));
   public static final RegistryObject<KitWearItem> WATCH_KOMANDIRSKIE = wear(
      "kit_watch_komandirskie", KitSlot.WATCH, KitPiece.armor("watch_komandirskie", "hands")
   );
   public static final RegistryObject<KitWearItem> WATCH_AMPHIBIA = wear("kit_watch_amphibia", KitSlot.WATCH, KitPiece.armor("watch_amphibia", "hands"));
   public static final RegistryObject<KitWearItem> WATCH_FIELD = wear("kit_watch_field", KitSlot.WATCH, KitPiece.armor("watch_field", "hands"));
   public static final RegistryObject<KitWearItem> WATCH_COMPASS = wear("kit_watch_compass", KitSlot.WATCH, KitPiece.armor("watch_compass", "hands"));
   public static final RegistryObject<KitWearItem> BELT_BATTLE = wear(
      "kit_belt_battle", KitSlot.BELT, KitPiece.armor("belt_battle", "belts", KitCamo.MULTICAM, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.BLACK)
   );
   public static final RegistryObject<KitWearItem> BELT_HARNESS = wear(
      "kit_belt_harness", KitSlot.BELT, KitPiece.armor("belt_harness", "belts", KitCamo.COYOTE, KitCamo.BLACK, KitCamo.RANGER_GREEN, KitCamo.OLIVE)
   );
   public static final RegistryObject<KitWearItem> BELT_LIGHT = wear(
      "kit_belt_light", KitSlot.BELT, KitPiece.armor("belt_light", "belts", KitCamo.BLACK, KitCamo.COYOTE, KitCamo.OLIVE, KitCamo.RANGER_GREEN)
   );
   public static final RegistryObject<KitWearItem> BELT_RF = wear(
      "kit_belt_rf", KitSlot.BELT, KitPiece.armor("belt_rf", "belts", KitCamo.EMR, KitCamo.MOSS, KitCamo.OLIVE, KitCamo.BLACK)
   );
   public static final RegistryObject<KitWearItem> JACKET_GORKA = wear("kit_jacket_gorka", KitSlot.JACKET, KitPiece.armor("jacket_gorka", "clothes", ALL));
   public static final RegistryObject<KitWearItem> JACKET_UBACS = wear("kit_jacket_ubacs", KitSlot.JACKET, KitPiece.armor("jacket_ubacs", "clothes", NATO_WEAR));
   public static final RegistryObject<KitWearItem> JACKET_VKPO = wear(
      "kit_jacket_vkpo", KitSlot.JACKET, KitPiece.armor("jacket_vkpo", "clothes", KitCamo.EMR, KitCamo.MOSS, KitCamo.OLIVE)
   );
   public static final RegistryObject<KitWearItem> JACKET_TSHIRT = wear(
      "kit_jacket_tshirt", KitSlot.JACKET, KitPiece.armor("jacket_tshirt", "clothes", KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.RANGER_GREEN)
   );
   public static final RegistryObject<KitWearItem> JACKET_TELNYASHKA = wear(
      "kit_jacket_telnyashka", KitSlot.JACKET, KitPiece.armor("jacket_telnyashka", "clothes")
   );
   public static final RegistryObject<KitWearItem> JACKET_FIELD = wear(
      "kit_jacket_field",
      KitSlot.JACKET,
      KitPiece.armor("jacket_field", "clothes", KitCamo.MM14, KitCamo.EMR, KitCamo.MULTICAM, KitCamo.WOODLAND, KitCamo.OLIVE, KitCamo.MOSS, KitCamo.WHITE)
   );
   public static final RegistryObject<KitWearItem> JACKET_SOFTSHELL = wear(
      "kit_jacket_softshell",
      KitSlot.JACKET,
      KitPiece.armor("jacket_softshell", "clothes", KitCamo.BLACK, KitCamo.RANGER_GREEN, KitCamo.COYOTE, KitCamo.OLIVE, KitCamo.WHITE)
   );
   public static final RegistryObject<KitWearItem> JACKET_SNOW = wear("kit_jacket_snow", KitSlot.JACKET, KitPiece.armor("jacket_snow", "clothes"));
   public static final RegistryObject<KitArmorItem> PANTS_GORKA = pants("kit_pants_gorka", KitPiece.armor("pants_gorka", "clothes", ALL));
   public static final RegistryObject<KitArmorItem> PANTS_G3 = pants("kit_pants_g3", KitPiece.armor("pants_g3", "clothes", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> PANTS_FIELD = pants("kit_pants_field", KitPiece.armor("pants_field", "clothes", RF_WEAR));
   public static final RegistryObject<KitArmorItem> PANTS_CARGO = pants("kit_pants_cargo", KitPiece.armor("pants_cargo", "clothes", ALL));
   public static final RegistryObject<KitArmorItem> PANTS_SNOW = pants("kit_pants_snow", KitPiece.armor("pants_snow", "clothes"));
   public static final RegistryObject<KitWearItem> JACKET_TANK = wear(
      "kit_jacket_tank", KitSlot.JACKET, KitPiece.armor("jacket_tank", "clothes", KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.RANGER_GREEN)
   );
   public static final RegistryObject<KitWearItem> JACKET_TANK_TEL = wear("kit_jacket_tank_tel", KitSlot.JACKET, KitPiece.armor("jacket_tank_tel", "clothes"));
   public static final RegistryObject<KitWearItem> JACKET_HOODIE = wear(
      "kit_jacket_hoodie",
      KitSlot.JACKET,
      KitPiece.armor("jacket_hoodie", "clothes", KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.MULTICAM, KitCamo.WHITE)
   );
   public static final RegistryObject<KitWearItem> JACKET_FLEECE = wear(
      "kit_jacket_fleece", KitSlot.JACKET, KitPiece.armor("jacket_fleece", "clothes", KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.OLIVE, KitCamo.BLACK)
   );
   public static final RegistryObject<KitWearItem> JACKET_ROLLED = wear(
      "kit_jacket_rolled",
      KitSlot.JACKET,
      KitPiece.armor("jacket_rolled", "clothes", KitCamo.MM14, KitCamo.EMR, KitCamo.MULTICAM, KitCamo.WOODLAND, KitCamo.OLIVE, KitCamo.MOSS)
   );
   public static final RegistryObject<KitWearItem> JACKET_M65 = wear(
      "kit_jacket_m65", KitSlot.JACKET, KitPiece.armor("jacket_m65", "clothes", KitCamo.OLIVE, KitCamo.WOODLAND, KitCamo.COYOTE, KitCamo.BLACK)
   );
   public static final RegistryObject<KitArmorItem> PANTS_SHORTS = pants("kit_pants_shorts", KitPiece.armor("pants_shorts", "clothes", ALL));
   public static final RegistryObject<KitArmorItem> PANTS_TRACKS = pants(
      "kit_pants_tracks", KitPiece.armor("pants_tracks", "clothes", KitCamo.BLACK, KitCamo.OLIVE, KitCamo.RANGER_GREEN)
   );
   public static final RegistryObject<KitArmorItem> PANTS_JEANS = pants("kit_pants_jeans", KitPiece.armor("pants_jeans", "clothes"));
   public static final RegistryObject<KitArmorItem> PANTS_ACU = pants("kit_pants_acu", KitPiece.armor("pants_acu", "clothes", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> PANTS_VKPO = pants(
      "kit_pants_vkpo", KitPiece.armor("pants_vkpo", "clothes", KitCamo.EMR, KitCamo.MOSS, KitCamo.OLIVE)
   );
   public static final RegistryObject<KitArmorItem> BOOTS_KIRZA = boots("kit_boots_kirza", KitPiece.armor("boots_kirza", "clothes", KitCamo.BLACK));
   public static final RegistryObject<KitArmorItem> BOOTS_TRAIL = boots(
      "kit_boots_trail", KitPiece.armor("boots_trail", "clothes", KitCamo.BLACK, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.WHITE)
   );
   public static final RegistryObject<KitArmorItem> BOOTS_COMBAT = boots(
      "kit_boots_combat", KitPiece.armor("boots_combat", "clothes", KitCamo.BLACK, KitCamo.COYOTE, KitCamo.RANGER_GREEN, KitCamo.WHITE)
   );
   public static final RegistryObject<KitArmorItem> BOOTS_LOW = boots(
      "kit_boots_low", KitPiece.armor("boots_low", "clothes", KitCamo.COYOTE, KitCamo.BLACK, KitCamo.RANGER_GREEN, KitCamo.WHITE)
   );
   public static final RegistryObject<KitArmorItem> VEST_CARRIER = ITEMS.register(
      "kit_vest_carrier",
      () -> new KitArmorItem(
         FLPVKit.Material.KIT,
         Type.CHESTPLATE,
         new Properties().stacksTo(1),
         KitPiece.armor("vest_carrier", "carrier", LEGACY),
         Map.of(
            KitAnchor.PLACARD,
            POUCH_MAG3,
            KitAnchor.BELLY,
            POUCH_DUMP,
            KitAnchor.R_FRONT,
            POUCH_SIDE,
            KitAnchor.L_FRONT,
            POUCH_SIDE,
            KitAnchor.R_REAR,
            POUCH_RADIO,
            KitAnchor.L_REAR,
            POUCH_REAR
         )
      )
   );
   public static final RegistryObject<KitArmorItem> HELMET_FAST = ITEMS.register(
      "kit_helmet_fast",
      () -> new KitArmorItem(FLPVKit.Material.KIT, Type.HELMET, new Properties().stacksTo(1), KitPiece.armor("helmet_fast", "carrier", LEGACY), Map.of())
   );
   public static final RegistryObject<KitArmorItem> HELMET_FAST_BARE = helmet("kit_helmet_fast_bare", KitPiece.armor("helmet_fast_bare", "carrier", LEGACY));
   public static final RegistryObject<KitArmorItem> HELMET_MICH = helmet("kit_helmet_mich", KitPiece.armor("helmet_mich", "helmets", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> HELMET_AIRFRAME = helmet("kit_helmet_airframe", KitPiece.armor("helmet_airframe", "helmets", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> HELMET_6B47 = helmet("kit_helmet_6b47", KitPiece.armor("helmet_6b47", "helmets", RF_WEAR));
   public static final RegistryObject<KitArmorItem> HELMET_6B7 = helmet("kit_helmet_6b7", KitPiece.armor("helmet_6b7", "helmets", RF_WEAR));
   public static final RegistryObject<KitArmorItem> HELMET_FAST_COVER = helmet("kit_helmet_fast_cover", KitPiece.armor("helmet_fast_cover", "helmets", ALL));
   public static final RegistryObject<KitArmorItem> VEST_JPC = vest("kit_vest_jpc", FLPVKit.Material.VEST_JPC, KitPiece.armor("vest_jpc", "vests", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> VEST_AVS = vest("kit_vest_avs", FLPVKit.Material.VEST_AVS, KitPiece.armor("vest_avs", "vests", NATO_WEAR));
   public static final RegistryObject<KitArmorItem> VEST_IOTV = vest(
      "kit_vest_iotv", FLPVKit.Material.VEST_IOTV, KitPiece.armor("vest_iotv", "vests", NATO_WEAR)
   );
   public static final RegistryObject<KitArmorItem> VEST_6B45 = vest("kit_vest_6b45", FLPVKit.Material.VEST_6B45, KitPiece.armor("vest_6b45", "vests", RF_WEAR));
   public static final RegistryObject<KitArmorItem> VEST_6B23 = vest("kit_vest_6b23", FLPVKit.Material.VEST_6B23, KitPiece.armor("vest_6b23", "vests", RF_WEAR));
   public static final RegistryObject<KitArmorItem> VEST_KORSAR = vest(
      "kit_vest_korsar", FLPVKit.Material.VEST_KORSAR, KitPiece.armor("vest_korsar", "vests", RF_WEAR)
   );
   public static final RegistryObject<KitWearItem> PACK_ASSAULT = wear("kit_pack_assault", KitSlot.BACKPACK, KitPiece.armor("pack_assault", "packs", NATO_WEAR));
   public static final RegistryObject<KitWearItem> PACK_RUCK = wear("kit_pack_ruck", KitSlot.BACKPACK, KitPiece.armor("pack_ruck", "packs", NATO_WEAR));
   public static final RegistryObject<KitWearItem> PACK_RD54 = wear("kit_pack_rd54", KitSlot.BACKPACK, KitPiece.armor("pack_rd54", "packs", RF_WEAR));
   public static final RegistryObject<KitWearItem> PACK_6SH118 = wear("kit_pack_6sh118", KitSlot.BACKPACK, KitPiece.armor("pack_6sh118", "packs", RF_WEAR));
   public static final RegistryObject<KitWearItem> PACK_SIDOR = wear("kit_pack_sidor", KitSlot.BACKPACK, KitPiece.armor("pack_sidor", "packs"));
   public static final RegistryObject<KitArmorItem> HELMET_SSH68 = helmet("kit_helmet_ssh68", KitPiece.armor("helmet_ssh68", "helmets"));
   public static final RegistryObject<KitArmorItem> HELMET_ZSH7 = helmet(
      "kit_helmet_zsh7", KitPiece.armor("helmet_zsh7", "zsh7", KitCamo.WHITE, KitCamo.OLIVE, KitCamo.BLACK)
   );
   public static final RegistryObject<KitArmorItem> HELMET_HGU55 = helmet(
      "kit_helmet_hgu55", KitPiece.armor("helmet_hgu55", "hgu55", KitCamo.WHITE, KitCamo.RANGER_GREEN, KitCamo.BLACK)
   );
   public static final RegistryObject<KitArmorItem> HELMET_PILOT_PMC = helmet("kit_helmet_pilot_pmc", KitPiece.armor("helmet_pilot_pmc", "pilotpmc"));
   public static final RegistryObject<Block> LOCKER = BLOCKS.register(
      "kit_locker",
      () -> new KitLockerBlock(
         net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F, 6.0F)
            .noOcclusion()
            .pushReaction(PushReaction.BLOCK)
      )
   );
   public static final RegistryObject<Block> LOCKER_RF = BLOCKS.register(
      "kit_locker_rf",
      () -> new KitLockerBlock(
         net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F, 6.0F)
            .noOcclusion()
            .pushReaction(PushReaction.BLOCK),
         KitFaction.RF
      )
   );
   public static final RegistryObject<Block> LOCKER_NATO = BLOCKS.register(
      "kit_locker_nato",
      () -> new KitLockerBlock(
         net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F, 6.0F)
            .noOcclusion()
            .pushReaction(PushReaction.BLOCK),
         KitFaction.NATO
      )
   );
   public static final RegistryObject<BlockEntityType<KitLockerBlockEntity>> LOCKER_ENTITY = BLOCK_ENTITIES.register(
      "kit_locker",
      () -> Builder.of(KitLockerBlockEntity::new, new Block[]{(Block)LOCKER.get(), (Block)LOCKER_RF.get(), (Block)LOCKER_NATO.get()}).build(null)
   );
   public static final RegistryObject<Item> LOCKER_ITEM = ITEMS.register("kit_locker", () -> new BlockItem((Block)LOCKER.get(), new Properties()));
   public static final RegistryObject<Item> LOCKER_RF_ITEM = ITEMS.register("kit_locker_rf", () -> new BlockItem((Block)LOCKER_RF.get(), new Properties()));
   public static final RegistryObject<Item> LOCKER_NATO_ITEM = ITEMS.register(
      "kit_locker_nato", () -> new BlockItem((Block)LOCKER_NATO.get(), new Properties())
   );
   public static final RegistryObject<CreativeModeTab> TAB = TABS.register(
      "kit",
      () -> CreativeModeTab.builder()
         .title(Component.literal("FrontPole: снаряжение"))
         .icon(() -> new ItemStack((ItemLike)HELMET_FAST.get()))
         .displayItems((var0, var1x) -> {
            var1x.accept((ItemLike)LOCKER_RF_ITEM.get());
            var1x.accept((ItemLike)LOCKER_NATO_ITEM.get());
            var1x.accept((ItemLike)LOCKER_ITEM.get());

            for (RegistryObject var3 : ITEMS.getEntries()) {
               Item var4 = (Item)var3.get();
               if (var4 instanceof KitArmorItem var5) {
                  if (var5.piece().camos().isEmpty()) {
                     var1x.accept(var5.getDefaultInstance());
                  } else {
                     for (KitCamo var13 : var5.piece().camos()) {
                        var1x.accept(var5.create(var13));
                     }
                  }
               } else if (var4 instanceof KitPartItem var6) {
                  if (var6.piece().camos().isEmpty()) {
                     var1x.accept(var6.getDefaultInstance());
                  } else {
                     for (KitCamo var12 : var6.piece().camos()) {
                        var1x.accept(var6.create(var12));
                     }
                  }
               } else if (var4 instanceof KitWearItem var7) {
                  if (var7.piece().camos().isEmpty()) {
                     var1x.accept(var7.getDefaultInstance());
                  } else {
                     for (KitCamo var9 : var7.piece().camos()) {
                        var1x.accept(var7.create(var9));
                     }
                  }
               }
            }
         })
         .build()
   );

   private FLPVKit() {
   }

   private static KitPiece ghillie(String var0, KitAnchor var1) {
      return KitPiece.part(
         "ghillie_" + var0,
         "ghillie",
         var1,
         List.of(var1),
         KitCamo.SNOW,
         KitCamo.ALPINE,
         KitCamo.WHITE,
         KitCamo.MULTICAM,
         KitCamo.MM14,
         KitCamo.WOODLAND,
         KitCamo.COYOTE,
         KitCamo.RANGER_GREEN,
         KitCamo.EMR,
         KitCamo.MOSS,
         KitCamo.OLIVE,
         KitCamo.BLACK
      );
   }

   private static RegistryObject<KitPartItem> part(String var0, KitPiece var1) {
      return ITEMS.register(var0, () -> new KitPartItem(new Properties().stacksTo(4), var1));
   }

   private static RegistryObject<KitWearItem> wear(String var0, KitSlot var1, KitPiece var2) {
      return ITEMS.register(var0, () -> new KitWearItem(new Properties().stacksTo(1), var2, var1));
   }

   private static RegistryObject<KitArmorItem> vest(String var0, FLPVKit.Material var1, KitPiece var2) {
      return ITEMS.register(var0, () -> new KitArmorItem(var1, Type.CHESTPLATE, new Properties().stacksTo(1), var2, Map.of()));
   }

   private static RegistryObject<KitArmorItem> helmet(String var0, KitPiece var1) {
      return ITEMS.register(var0, () -> new KitArmorItem(FLPVKit.Material.KIT, Type.HELMET, new Properties().stacksTo(1), var1, Map.of()));
   }

   private static RegistryObject<KitArmorItem> pants(String var0, KitPiece var1) {
      return ITEMS.register(var0, () -> new KitArmorItem(FLPVKit.Material.KIT, Type.LEGGINGS, new Properties().stacksTo(1), var1, Map.of()));
   }

   private static RegistryObject<KitArmorItem> boots(String var0, KitPiece var1) {
      return ITEMS.register(var0, () -> new KitArmorItem(FLPVKit.Material.KIT, Type.BOOTS, new Properties().stacksTo(1), var1, Map.of()));
   }

   private static KitCamo[] colours(KitDonate.Thing var0) {
      return KitDonate.colours(var0).toArray(new KitCamo[0]);
   }

   public static void init(IEventBus var0) {
      ITEMS.register(var0);
      BLOCKS.register(var0);
      BLOCK_ENTITIES.register(var0);
      MinecraftForge.EVENT_BUS.addListener(KitServer::tick);
      MinecraftForge.EVENT_BUS.addListener(KitFpSets::attributes);
      TABS.register(var0);
      KitNetwork.register();
   }

   public static ResourceLocation id(String var0) {
      return new ResourceLocation("flpv", var0);
   }

   static {
      for (KitDonate.Thing var1 : KitDonate.things()) {
         if (var1.slot() == KitSlot.HEADGEAR) {
            ITEMS.register(
               var1.id(),
               () -> new KitArmorItem(
                  FLPVKit.Material.HAT, Type.HELMET, new Properties().stacksTo(1), KitPiece.armor(var1.geo(), var1.geo(), colours(var1)), Map.of()
               )
            );
         } else if (var1.at() == null) {
            wear(var1.id(), var1.slot(), KitPiece.armor(var1.geo(), var1.geo(), colours(var1)));
         } else {
            part(var1.id(), KitPiece.part(var1.geo(), var1.geo(), var1.at(), HANGS.contains(var1.at()) ? HANGS : List.of(var1.at()), colours(var1)));
         }
      }
   }

   public static enum Material implements ArmorMaterial {
      KIT(5, 1.0F, 480),
      VEST_6B23(4, 0.5F, 380),
      VEST_JPC(5, 1.0F, 420),
      VEST_AVS(7, 1.5F, 540),
      VEST_KORSAR(7, 2.0F, 560),
      VEST_IOTV(8, 2.0F, 600),
      VEST_6B45(8, 2.5F, 640),
      HAT(0, 0.0F, 480);

      private final int chestDefense;
      private final float toughness;
      private final int chestDurability;

      private Material(int var3, float var4, int var5) {
         this.chestDefense = var3;
         this.toughness = var4;
         this.chestDurability = var5;
      }

      public int getDurabilityForType(Type var1) {
         return switch (var1) {
            case HELMET -> 330;
            case CHESTPLATE -> this.chestDurability;
            case LEGGINGS -> 450;
            case BOOTS -> 390;
            default -> throw new IncompatibleClassChangeError();
         };
      }

      public int getDefenseForType(Type var1) {
         return switch (var1) {
            case HELMET -> this == HAT ? 0 : 3;
            case CHESTPLATE -> this.chestDefense;
            case LEGGINGS, BOOTS -> 0;
            default -> throw new IncompatibleClassChangeError();
         };
      }

      public int getEnchantmentValue() {
         return 0;
      }

      public SoundEvent getEquipSound() {
         return SoundEvents.ARMOR_EQUIP_LEATHER;
      }

      public Ingredient getRepairIngredient() {
         return Ingredient.EMPTY;
      }

      public String getName() {
         return "flpv:kit";
      }

      public float getToughness() {
         return this.toughness;
      }

      public float getKnockbackResistance() {
         return 0.0F;
      }
   }
}
