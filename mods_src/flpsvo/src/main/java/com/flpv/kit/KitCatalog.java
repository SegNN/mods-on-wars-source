package com.flpv.kit;

import com.flpv.economy.FLPVFractureArmor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitCatalog {
   private static Map<KitSlot, List<KitCatalog.Entry>> lines;
   private static Map<ResourceLocation, FLPVFractureArmor.Item> fpLines;
   private static Set<ResourceLocation> countedIds;
   public static final Set<String> BERETS = Set.of("red_beret", "beret_blue", "beret_vp");
   public static final Set<KitSlot> COUNTED_SLOTS = Collections.unmodifiableSet(
      EnumSet.of(KitSlot.HEADGEAR, KitSlot.VEST, KitSlot.VGHILLIE, KitSlot.GLOVES, KitSlot.WATCH, KitSlot.FACE, KitSlot.PANTS, KitSlot.NVG)
   );
   private static final Set<String> PMC_ONLY = Set.of("kit_helmet_pilot_pmc");
   private static final Set<String> SNOW_SUIT = Set.of("kit_jacket_snow", "kit_pants_snow");

   private KitCatalog() {
   }

   public static synchronized List<KitCatalog.Entry> of(KitSlot var0) {
      ensure();
      return lines.getOrDefault(var0, List.of());
   }

   private static void ensure() {
      if (lines == null) {
         HashMap<ResourceLocation, FLPVFractureArmor.Item> var0 = new HashMap<>();
         Map<KitSlot, List<KitCatalog.Entry>> var1 = build(var0);
         HashSet<ResourceLocation> var2 = new HashSet<>();

         for (Map.Entry<KitSlot, List<KitCatalog.Entry>> var4 : var1.entrySet()) {
            for (KitCatalog.Entry var6 : var4.getValue()) {
               if (COUNTED_SLOTS.contains(var4.getKey()) && KitDonate.thing(var6.id().getPath()) == null || var0.containsKey(var6.id())) {
                  var2.add(var6.id());
               }
            }
         }

         fpLines = Collections.unmodifiableMap(var0);
         countedIds = Collections.unmodifiableSet(var2);
         lines = var1;
      }
   }

   public static synchronized FLPVFractureArmor.Item fp(ResourceLocation var0) {
      ensure();
      return var0 == null ? null : fpLines.get(var0);
   }

   public static synchronized boolean counted(ResourceLocation var0) {
      ensure();
      return var0 != null && countedIds.contains(var0);
   }

   public static boolean counted(Item var0) {
      return var0 != null && counted(ForgeRegistries.ITEMS.getKey(var0));
   }

   public static boolean counted(KitCatalog.Entry var0) {
      return var0 != null && counted(var0.id());
   }

   public static boolean restricted(KitCatalog.Entry var0) {
      FLPVFractureArmor.Item var1 = var0 == null ? null : fp(var0.id());
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.side() == null ? "" : var1.side();
         return "pmc".equalsIgnoreCase(var2) || "sso".equalsIgnoreCase(var2) || var1.post() != null && !var1.post().isBlank();
      }
   }

   public static List<KitCatalog.Entry> countedLines() {
      ArrayList var0 = new ArrayList();
      HashSet var1 = new HashSet();

      for (KitSlot var5 : KitSlot.values()) {
         for (KitCatalog.Entry var7 : of(var5)) {
            if (counted(var7) && var1.add(var7.id())) {
               var0.add(var7);
            }
         }
      }

      return var0;
   }

   public static KitCatalog.Entry findCounted(ResourceLocation var0) {
      if (!counted(var0)) {
         return null;
      } else {
         for (KitCatalog.Entry var2 : countedLines()) {
            if (var2.id().equals(var0)) {
               return var2;
            }
         }

         return null;
      }
   }

   public static boolean uniform(KitSlot var0) {
      return var0 == KitSlot.JACKET || var0 == KitSlot.PANTS;
   }

   private static boolean uniformCamo(KitCamo var0, KitFaction var1) {
      return var1 == KitFaction.ANY ? true : var0.faction == var1 && var0 != KitCamo.SNOW && var0 != KitCamo.ALPINE;
   }

   public static boolean openTo(KitCatalog.Entry var0, KitFaction var1, boolean var2) {
      if (var2) {
         return true;
      } else if (PMC_ONLY.contains(var0.id().getPath())) {
         return var1 == KitFaction.ANY;
      } else if (!uniform(var0.slot())) {
         return var0.faction().openTo(var1);
      } else {
         boolean var3 = var0.piece() == null || var0.piece().camos().isEmpty();
         boolean var4 = SNOW_SUIT.contains(var0.id().getPath());
         return var1 == KitFaction.ANY ? true : var0.faction().openTo(var1) && !var4 && (var3 || !camos(var0, var1, false).isEmpty());
      }
   }

   public static List<KitCamo> camos(KitCatalog.Entry var0, KitFaction var1, boolean var2) {
      if (var0 == null || var0.piece() == null) {
         return List.of();
      } else if (var2) {
         return var0.piece().camos();
      } else {
         return !uniform(var0.slot()) ? camos(var0.piece(), var1) : var0.piece().camos().stream().filter(var1x -> uniformCamo(var1x, var1)).toList();
      }
   }

   private static List<KitCamo> camos(KitPiece var0, KitFaction var1) {
      if (var0 != null && !var0.camos().isEmpty()) {
         LinkedHashSet var2 = new LinkedHashSet();

         for (KitCamo var4 : var0.camos()) {
            if (var4.faction.openTo(var1)) {
               var2.add(var4);
            }
         }

         return (List<KitCamo>)(var2.isEmpty() ? var0.camos() : new ArrayList<>(var2));
      } else {
         return List.of();
      }
   }

   public static KitCatalog.Entry find(KitSlot var0, ResourceLocation var1) {
      for (KitCatalog.Entry var3 : of(var0)) {
         if (var3.id().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   private static Map<KitSlot, List<KitCatalog.Entry>> build(Map<ResourceLocation, FLPVFractureArmor.Item> var0) {
      EnumMap<KitSlot, List<KitCatalog.Entry>> var1 = new EnumMap<>(KitSlot.class);
      flpv(var1, KitSlot.HEADGEAR, KitFaction.ANY, "kit_helmet_fast", "kit_helmet_fast_bare", "kit_helmet_fast_cover");
      flpv(var1, KitSlot.HEADGEAR, KitFaction.NATO, "kit_helmet_mich", "kit_helmet_airframe");
      flpv(var1, KitSlot.HEADGEAR, KitFaction.RF, "kit_helmet_6b47", "kit_helmet_6b7", "kit_helmet_ssh68");
      flpv(var1, KitSlot.HEADGEAR, KitFaction.RF, "kit_helmet_zsh7");
      flpv(var1, KitSlot.HEADGEAR, KitFaction.NATO, "kit_helmet_hgu55");
      flpv(var1, KitSlot.HEADGEAR, KitFaction.ANY, "kit_helmet_pilot_pmc");
      flpv(var1, KitSlot.NVG, KitFaction.ANY, "kit_nvg_pvs14", "kit_nvg_pvs31", "kit_nvg_gpnvg");
      flpv(var1, KitSlot.HEADSET, KitFaction.ANY, "kit_headset_black");
      flpv(var1, KitSlot.HEADSET, KitFaction.NATO, "kit_headset_comtac");
      flpv(var1, KitSlot.HEADSET, KitFaction.RF, "kit_headset_gssh");
      flpv(var1, KitSlot.HGOGGLES, KitFaction.ANY, "kit_goggles_top");
      flpv(var1, KitSlot.HBAND, KitFaction.RF, "kit_band_red", "kit_band_white");
      flpv(var1, KitSlot.HBAND, KitFaction.NATO, "kit_band_yellow", "kit_band_blue", "kit_band_green");
      flpv(var1, KitSlot.HLIGHT_R, KitFaction.ANY, "kit_light_rail", "kit_light_rail_tan");
      flpv(var1, KitSlot.HLIGHT_L, KitFaction.ANY, "kit_light_rail", "kit_light_rail_tan");
      flpv(var1, KitSlot.HREAR, KitFaction.ANY, "kit_cw_battery");
      flpv(var1, KitSlot.HREAR, KitFaction.RF, "kit_cw_pouch_ru");
      flpv(var1, KitSlot.HREAR, KitFaction.NATO, "kit_cw_pouch_us");
      flpv(var1, KitSlot.HSTROBE, KitFaction.ANY, "kit_strobe_round", "kit_strobe_box");
      flpv(var1, KitSlot.HGHILLIE, KitFaction.ANY, "kit_ghillie_helmet_leaf", "kit_ghillie_helmet_small", "kit_ghillie_helmet_oak");
      flpv(var1, KitSlot.VGHILLIE, KitFaction.ANY, "kit_cloak", "kit_ghillie_vest_leaf", "kit_ghillie_vest_small", "kit_ghillie_vest_oak");
      flpv(var1, KitSlot.LGHILLIE, KitFaction.ANY, "kit_ghillie_legs_leaf", "kit_ghillie_legs_small", "kit_ghillie_legs_oak");
      flpv(var1, KitSlot.VEST, KitFaction.ANY, "kit_vest_carrier");
      flpv(var1, KitSlot.VEST, KitFaction.NATO, "kit_vest_jpc", "kit_vest_avs", "kit_vest_iotv");
      flpv(var1, KitSlot.VEST, KitFaction.RF, "kit_vest_6b45", "kit_vest_6b23", "kit_vest_korsar");
      flpv(
         var1,
         KitSlot.POUCHES,
         KitFaction.ANY,
         "kit_pouch_mag3",
         "kit_pouch_mag2",
         "kit_pouch_admin",
         "kit_pouch_dump",
         "kit_pouch_side",
         "kit_pouch_mag1",
         "kit_pouch_grenade",
         "kit_pouch_tq",
         "kit_pouch_ifak",
         "kit_pouch_radio",
         "kit_pouch_rear",
         "kit_pouch_nvg",
         "kit_pouch_hydro",
         "kit_pouch_flap3",
         "kit_pouch_mag3_bungee",
         "kit_pouch_mag4",
         "kit_pouch_slick",
         "kit_pouch_dangler"
      );
      flpv(var1, KitSlot.POUCHES, KitFaction.RF, "kit_pouch_mag3_flap", "kit_radio_azart");
      flpv(var1, KitSlot.POUCHES, KitFaction.NATO, "kit_radio_prc152");
      flpv(
         var1,
         KitSlot.POUCHES,
         KitFaction.ANY,
         "kit_chem_red",
         "kit_chem_green",
         "kit_chem_pink",
         "kit_tape_roll",
         "kit_gloves_hang",
         "kit_pouch_dangler_bag",
         "kit_panel_laser",
         "kit_panel_assault",
         "kit_panel_med",
         "kit_panel_flares"
      );
      flpv(var1, KitSlot.PATCHES, KitFaction.RF, "kit_patch_flag_ru");
      flpv(var1, KitSlot.PATCHES, KitFaction.NATO, "kit_patch_flag_ua", "kit_patch_flag_us");
      flpv(var1, KitSlot.PATCHES, KitFaction.ANY, "kit_patch_ir", "kit_patch_phone");
      flpv(
         var1,
         KitSlot.EYES,
         KitFaction.ANY,
         "kit_glasses_ballistic",
         "kit_glasses_amber",
         "kit_glasses_clear",
         "kit_glasses_mirror",
         "kit_glasses_sport",
         "kit_goggles"
      );
      flpv(var1, KitSlot.FACE, KitFaction.ANY, "kit_balaclava", "kit_gaiter", "kit_gaiter_skull", "kit_shemagh", "kit_gaiter_knit");
      flpv(var1, KitSlot.JACKET, KitFaction.RF, "kit_jacket_gorka", "kit_jacket_vkpo", "kit_jacket_telnyashka");
      flpv(var1, KitSlot.JACKET, KitFaction.ANY, "kit_jacket_field", "kit_jacket_tshirt", "kit_jacket_softshell", "kit_jacket_snow");
      flpv(var1, KitSlot.JACKET, KitFaction.NATO, "kit_jacket_ubacs", "kit_jacket_m65");
      flpv(var1, KitSlot.JACKET, KitFaction.RF, "kit_jacket_tank_tel");
      flpv(var1, KitSlot.JACKET, KitFaction.ANY, "kit_jacket_tank", "kit_jacket_hoodie", "kit_jacket_fleece", "kit_jacket_rolled");
      flpv(var1, KitSlot.GLOVES, KitFaction.ANY, "kit_gloves", "kit_gloves_thin", "kit_gloves_fingerless", "kit_gloves_assault");
      flpv(var1, KitSlot.WATCH, KitFaction.ANY, "kit_watch_g", "kit_watch_compass");
      flpv(var1, KitSlot.WATCH, KitFaction.RF, "kit_watch_komandirskie", "kit_watch_amphibia");
      flpv(var1, KitSlot.WATCH, KitFaction.NATO, "kit_watch_field");
      flpv(var1, KitSlot.BACKPACK, KitFaction.RF, "kit_pack_rd54", "kit_pack_6sh118", "kit_pack_sidor");
      flpv(var1, KitSlot.BACKPACK, KitFaction.NATO, "kit_pack_assault", "kit_pack_ruck");
      flpv(var1, KitSlot.PANTS, KitFaction.RF, "kit_pants_gorka", "kit_pants_field");
      flpv(var1, KitSlot.PANTS, KitFaction.NATO, "kit_pants_g3");
      flpv(var1, KitSlot.PANTS, KitFaction.ANY, "kit_pants_cargo", "kit_pants_snow", "kit_pants_shorts", "kit_pants_tracks", "kit_pants_jeans");
      flpv(var1, KitSlot.PANTS, KitFaction.NATO, "kit_pants_acu");
      flpv(var1, KitSlot.PANTS, KitFaction.RF, "kit_pants_vkpo");
      flpv(var1, KitSlot.BOOTS, KitFaction.ANY, "kit_boots_combat", "kit_boots_low", "kit_boots_trail");
      flpv(var1, KitSlot.BOOTS, KitFaction.RF, "kit_boots_kirza");
      flpv(var1, KitSlot.BELT, KitFaction.NATO, "kit_belt_battle");
      flpv(var1, KitSlot.BELT, KitFaction.ANY, "kit_belt_harness", "kit_belt_light");
      flpv(var1, KitSlot.BELT, KitFaction.RF, "kit_belt_rf");

      for (KitDonate.Thing var3 : KitDonate.things()) {
         flpv(var1, var3.slot(), var3.side(), var3.id());
      }

      for (FLPVFractureArmor.Item var9 : FLPVFractureArmor.ITEMS) {
         if (BERETS.contains(var9.id()) || KitFpSets.ids().contains(var9.id())) {
            KitSlot var4 = fpSlot(var9.kind());
            if (var4 != null && !FLPVFractureArmor.ISIS_GEAR.contains(var9.itemId())) {
               ResourceLocation var5 = ResourceLocation.tryParse(var9.itemId());
               if (var5 != null && !var0.containsKey(var5)) {
                  KitFaction var6 = "red".equalsIgnoreCase(var9.side())
                     ? KitFaction.RF
                     : ("blue".equalsIgnoreCase(var9.side()) ? KitFaction.NATO : KitFaction.ANY);
                  KitCatalog.Entry var7 = new KitCatalog.Entry(var4, var5, var6);
                  if (var7.item() != null) {
                     var1.computeIfAbsent(var4, var0x -> new ArrayList<>()).add(var7);
                     var0.put(var5, var9);
                  }
               }
            }
         }
      }

      var1.replaceAll((var0x, var1x) -> Collections.unmodifiableList(var1x));
      return var1;
   }

   private static KitSlot fpSlot(String var0) {
      if (var0 == null) {
         return null;
      } else {
         return switch (var0) {
            case "helmet" -> KitSlot.HEADGEAR;
            case "vest" -> KitSlot.VEST;
            case "backpack" -> KitSlot.BACKPACK;
            case "shoulder" -> KitSlot.SHOULDERS;
            case "legs" -> KitSlot.PANTS;
            case "uniform" -> KitSlot.UNIFORM;
            default -> null;
         };
      }
   }

   private static void flpv(Map<KitSlot, List<KitCatalog.Entry>> var0, KitSlot var1, KitFaction var2, String... var3) {
      add(var0, var1, var2, "flpv", var3);
   }

   private static void add(Map<KitSlot, List<KitCatalog.Entry>> var0, KitSlot var1, KitFaction var2, String var3, String... var4) {
      List var5 = var0.computeIfAbsent(var1, var0x -> new ArrayList());

      for (String var9 : var4) {
         KitCatalog.Entry var10 = new KitCatalog.Entry(var1, new ResourceLocation(var3, var9), var2);
         if (var10.item() != null) {
            var5.add(var10);
         }
      }
   }

   public record Entry(KitSlot slot, ResourceLocation id, KitFaction faction) {
      public Item item() {
         Item var1 = (Item)ForgeRegistries.ITEMS.getValue(this.id);
         return var1 != null && var1 != Items.AIR ? var1 : null;
      }

      public KitPiece piece() {
         return this.item() instanceof KitModelItem var1 ? var1.piece() : null;
      }
   }
}
