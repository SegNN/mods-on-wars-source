package com.flpv.kit;

import com.flpv.FLPV;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class KitFpSets {
   private static final String NS = "fracturepoint";
   private static final Map<String, KitFpSets.Line> LINES = new LinkedHashMap<>();
   private static final KitFpSets.Piece NONE = new KitFpSets.Piece(false, false, Map.of(), Map.of());
   private static volatile Map<Item, KitFpSets.Piece> pieces;
   private static final ResourceLocation BETA_LEGS = new ResourceLocation("fracturepoint", "beta7_leggings");

   public static KitCamo camo(Item var0) {
      ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0);
      KitFpSets.Line var2 = var1 != null && "fracturepoint".equals(var1.getNamespace()) ? LINES.get(var1.getPath()) : null;
      return var2 == null ? null : var2.camo;
   }

   private KitFpSets() {
   }

   private static void vest(String var0, int var1, KitCamo var2, String... var3) {
      LINES.put(var0, new KitFpSets.Line(var1, true, false, var2, var3));
   }

   private static void helmet(String var0, int var1, boolean var2, KitCamo var3, String... var4) {
      LINES.put(var0, new KitFpSets.Line(var1, false, var2, var3, var4));
   }

   public static Set<String> ids() {
      return Collections.unmodifiableSet(LINES.keySet());
   }

   public static boolean has(ResourceLocation var0) {
      return var0 != null && "fracturepoint".equals(var0.getNamespace()) && LINES.containsKey(var0.getPath());
   }

   static Map<String, Integer> prices() {
      LinkedHashMap var0 = new LinkedHashMap();
      LINES.forEach((var1, var2) -> var0.put("fracturepoint:" + var1, var2.price()));
      return var0;
   }

   public static boolean vision(ResourceLocation var0) {
      return has(var0) && LINES.get(var0.getPath()).vision();
   }

   public static boolean vision(ItemStack var0) {
      return of(var0.getItem()).vision();
   }

   static boolean takesPouches(Item var0) {
      return of(var0).vest();
   }

   static Map<KitAnchor, KitData.Part> pouches(Item var0) {
      return of(var0).pouches();
   }

   static Map<KitAnchor, KitData.Part> parts(Item var0) {
      return of(var0).parts();
   }

   private static KitFpSets.Piece of(Item var0) {
      Map<Item, KitFpSets.Piece> var1 = pieces;
      if (var1 == null) {
         pieces = var1 = build();
      }

      return var1.getOrDefault(var0, NONE);
   }

   private static Map<Item, KitFpSets.Piece> build() {
      IdentityHashMap var0 = new IdentityHashMap();
      LINES.forEach((var1, var2) -> {
         Item var3 = item("fracturepoint", var1);
         if (var3 != null) {
            EnumMap var4 = new EnumMap<>(KitAnchor.class);
            EnumMap var5 = new EnumMap<>(KitAnchor.class);

            for (String var9 : var2.parts()) {
               int var10 = var9.indexOf(61);
               KitAnchor var11 = KitAnchor.byName(var9.substring(0, var10));
               if (var11 != null && item("flpv", var9.substring(var10 + 1)) instanceof KitPartItem var12) {
                  (var11.carrier() == null ? var4 : var5).put(var11, new KitData.Part(var12, var12.piece().camoOr(var2.camo())));
               } else {
                  FLPV.LOGGER.warn("[kit] {}: no part {}", var1, var9);
               }
            }

            var0.put(var3, new KitFpSets.Piece(var2.vest(), var2.vision(), Collections.unmodifiableMap(var4), Collections.unmodifiableMap(var5)));
         }
      });
      return var0;
   }

   private static Item item(String var0, String var1) {
      Item var2 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var0, var1));
      return var2 != null && var2 != Items.AIR ? var2 : null;
   }

   static void attributes(ItemAttributeModifierEvent var0) {
      if (BETA_LEGS.equals(ForgeRegistries.ITEMS.getKey(var0.getItemStack().getItem()))) {
         var0.clearModifiers();
      }
   }

   static {
      KitCamo var0 = KitCamo.MULTICAM;
      KitCamo var1 = KitCamo.EMR;
      KitCamo var2 = KitCamo.BLACK;
      KitCamo var3 = KitCamo.WHITE;
      String[] var4 = new String[]{
         "PLACARD=kit_pouch_mag3_flap",
         "BELLY=kit_pouch_dangler_bag",
         "R_FRONT=kit_pouch_mag1",
         "L_FRONT=kit_pouch_mag1",
         "R_REAR=kit_pouch_ifak",
         "L_REAR=kit_pouch_nvg"
      };
      vest("beta7_chestplate", 650, var2, var4);
      helmet("beta7_helmet", 380, false, var2, "EARS=kit_headset_black", "HREAR=kit_cw_battery");
      helmet("beta7_nvg_helmet", 350, true, var2, "EARS=kit_headset_black", "HREAR=kit_cw_battery");
      LINES.put("beta7_leggings", new KitFpSets.Line(60, false, false, var2));
      vest("frontline_nato_armor_chestplate", 500, var0, "PLACARD=kit_pouch_mag3_bungee", "BELLY=kit_pouch_dangler", "L_REAR=kit_pouch_radio");
      helmet("frontline_nato_armor_helmet", 300, false, var0, "BAND=kit_band_blue");
      vest(
         "frontline_nato_armor_2_chestplate",
         550,
         var0,
         "PLACARD=kit_pouch_mag3_flap",
         "BELLY=kit_pouch_dangler_bag",
         "R_FRONT=kit_pouch_side",
         "L_FRONT=kit_pouch_side",
         "R_REAR=kit_pouch_ifak"
      );
      helmet("frontline_nato_armor_2_helmet", 320, false, var0, "HTOP=kit_goggles_top", "EARS=kit_headset_black");
      vest(
         "elite_frontline_nato_armor_chestplate",
         650,
         var0,
         "PLACARD=kit_pouch_mag3_bungee",
         "BELLY=kit_pouch_dangler",
         "R_REAR=kit_pouch_ifak",
         "L_REAR=kit_pouch_radio"
      );
      helmet("elite_frontline_nato_armor_helmet", 380, false, var0, "EARS=kit_headset_comtac", "HSTROBE=kit_strobe_round", "HREAR=kit_cw_pouch_us");
      vest("frontline_russian_armor_chestplate", 500, var1, "PLACARD=kit_pouch_mag4", "BELLY=kit_pouch_dangler", "L_REAR=kit_pouch_radio");
      helmet("frontline_russian_armor_helmet", 300, false, var1, "HTOP=kit_goggles_top");
      vest(
         "frontline_russian_armor_2_chestplate",
         550,
         var1,
         "PLACARD=kit_pouch_mag3_flap",
         "BELLY=kit_pouch_dangler_bag",
         "R_FRONT=kit_pouch_grenade",
         "L_FRONT=kit_pouch_grenade",
         "R_REAR=kit_pouch_ifak"
      );
      helmet("frontline_russian_armor_2_helmet", 320, false, var1, "BAND=kit_band_red");
      vest(
         "elite_frontline_russian_armor_chestplate",
         650,
         var1,
         "PLACARD=kit_pouch_mag3_bungee",
         "BELLY=kit_pouch_dangler",
         "R_REAR=kit_pouch_ifak",
         "L_REAR=kit_pouch_radio",
         "BACK=kit_pouch_hydro"
      );
      helmet("elite_frontline_russian_armor_helmet", 380, false, var1, "EARS=kit_headset_gssh", "HSTROBE=kit_strobe_box", "HREAR=kit_cw_pouch_ru");
      vest("frontline_nato_armor_2_chestplate_maskalat", 600, var3, "PLACARD=kit_pouch_mag3_flap", "BELLY=kit_pouch_dangler_bag", "R_REAR=kit_pouch_ifak");
      helmet("frontline_nato_armor_2_helmet_maskalat", 320, false, var3);
      vest("frontline_russian_armor_2_chestplate_maskalat", 600, var3, "PLACARD=kit_pouch_mag3_bungee", "BELLY=kit_pouch_dangler", "R_REAR=kit_pouch_ifak");
      helmet("frontline_russian_armor_2_helmet_maskalat", 320, false, var3);
      helmet("ghillie_white_helmet", 220, true, var3);
      LINES.put("ghillie_white_chestplate", new KitFpSets.Line(200, false, false, var3));
      LINES.put("ghillie_white_leggings", new KitFpSets.Line(60, false, false, var3));
      helmet("ghillie_snow_helmet", 120, false, var3);
      LINES.put("ghillie_snow_chestplate", new KitFpSets.Line(200, false, false, var3));
      LINES.put("ghillie_snow_leggings", new KitFpSets.Line(60, false, false, var3));
   }

   private record Line(int price, boolean vest, boolean vision, KitCamo camo, String... parts) {
   }

   private record Piece(boolean vest, boolean vision, Map<KitAnchor, KitData.Part> pouches, Map<KitAnchor, KitData.Part> parts) {
   }
}
