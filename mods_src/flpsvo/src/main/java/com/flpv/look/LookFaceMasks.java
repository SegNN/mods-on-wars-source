package com.flpv.look;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LookFaceMasks {
   public static final String PREFIX = "mask_";
   private static final Map<String, LookFaceMasks.Mask> BY_ID = new LinkedHashMap<>();

   private LookFaceMasks() {
   }

   private static void add(String var0, String var1, LookFaceMasks.Rarity var2) {
      BY_ID.put(var0, new LookFaceMasks.Mask(var0, var1, var2));
   }

   public static LookFaceMasks.Mask byId(String var0) {
      return var0 == null ? null : BY_ID.get(var0);
   }

   public static LookFaceMasks.Mask ofAccessory(String var0) {
      return var0 != null && var0.startsWith("mask_") ? BY_ID.get(var0.substring("mask_".length())) : null;
   }

   public static List<LookFaceMasks.Mask> all() {
      return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
   }

   static {
      add("bfm_aoki", "Аоки", LookFaceMasks.Rarity.EXCLUSIVE);
      add("phoenix_bal_mask", "Феникс", LookFaceMasks.Rarity.EXCLUSIVE);
      add("bfm_muertos", "День мёртвых", LookFaceMasks.Rarity.EXCLUSIVE);
      add("tehuqmask", "Клоун", LookFaceMasks.Rarity.EXCLUSIVE);
      add("lightsmile", "Шулер", LookFaceMasks.Rarity.EXCLUSIVE);
      add("sunsetmask", "Закат", LookFaceMasks.Rarity.EXCLUSIVE);
      add("bfm_whitedeath", "Белая смерть", LookFaceMasks.Rarity.EPIC);
      add("bfm_amoni", "Амони", LookFaceMasks.Rarity.EPIC);
      add("flamesmask", "Пламя", LookFaceMasks.Rarity.EPIC);
      add("sniperfacemask", "Снайпер", LookFaceMasks.Rarity.EPIC);
      add("shedowmask", "Тень", LookFaceMasks.Rarity.EPIC);
      add("mask", "Туз", LookFaceMasks.Rarity.EPIC);
      add("payday_2_wolf_mask", "Волк", LookFaceMasks.Rarity.EPIC);
      add("fractpurplemask", "Фрактал", LookFaceMasks.Rarity.EPIC);
      add("bm_monarchseye", "Глаз монарха", LookFaceMasks.Rarity.EPIC);
      add("anon4ikma", "Аноним", LookFaceMasks.Rarity.RARE);
      add("bfm_creeper", "Крипер", LookFaceMasks.Rarity.RARE);
      add("bfm_ego", "Эго", LookFaceMasks.Rarity.RARE);
      add("bfm_erebusik", "Эребус", LookFaceMasks.Rarity.RARE);
      add("bfm_smiles", "Улыбки", LookFaceMasks.Rarity.RARE);
      add("bfm_tatteredstripes", "Рваные полосы", LookFaceMasks.Rarity.RARE);
      add("crossmask", "Крест", LookFaceMasks.Rarity.RARE);
      add("bskul4m", "Череп", LookFaceMasks.Rarity.RARE);
      add("nomouthwhitemaskcracked", "Трещина", LookFaceMasks.Rarity.RARE);
      add("bfm_daynight", "День и ночь", LookFaceMasks.Rarity.RARE);
      add("bfm_weep", "Плач", LookFaceMasks.Rarity.RARE);
      add("adidasbal", "Три полосы", LookFaceMasks.Rarity.UNCOMMON);
      add("bfm_anarchy", "Анархия", LookFaceMasks.Rarity.UNCOMMON);
      add("bfm_aoki2", "Аоки II", LookFaceMasks.Rarity.UNCOMMON);
      add("bfm_blackcat", "Чёрный кот", LookFaceMasks.Rarity.UNCOMMON);
      add("bfm_kagenooimonarch", "Кагэ", LookFaceMasks.Rarity.UNCOMMON);
      add("bfm_shatteredview", "Осколки", LookFaceMasks.Rarity.UNCOMMON);
      add("bm_blackskull", "Чёрный череп", LookFaceMasks.Rarity.UNCOMMON);
      add("nomouthwhitemask", "Без рта", LookFaceMasks.Rarity.UNCOMMON);
   }

   public record Mask(String id, String name, LookFaceMasks.Rarity rarity) {
      public String accessoryId() {
         return "mask_" + this.id;
      }

      public int coins() {
         return this.rarity.coins;
      }

      public String texture() {
         return "flpv:textures/item/look/mask/" + this.id + ".png";
      }
   }

   public static enum Rarity {
      UNCOMMON("НЕОБЫЧНАЯ", -10504097, 60),
      RARE("РЕДКАЯ", -11890720, 120),
      EPIC("ЭПИЧЕСКАЯ", -6071072, 220),
      EXCLUSIVE("ЭКСКЛЮЗИВНАЯ", -1657822, 400),
      LEGENDARY("ЛЕГЕНДАРНАЯ", -1552326, 900);

      public final String label;
      public final int color;
      public final int coins;

      private Rarity(String var3, int var4, int var5) {
         this.label = var3;
         this.color = var4;
         this.coins = var5;
      }

      public String skin() {
         return switch (this) {
            case UNCOMMON -> "НЕОБЫЧНЫЙ";
            case RARE -> "РЕДКИЙ";
            case EPIC -> "ЭПИЧЕСКИЙ";
            case EXCLUSIVE -> "ЭКСКЛЮЗИВНЫЙ";
            case LEGENDARY -> "ЛЕГЕНДАРНЫЙ";
         };
      }
   }
}
