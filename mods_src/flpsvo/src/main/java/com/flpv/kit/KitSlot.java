package com.flpv.kit;

import net.minecraft.world.entity.EquipmentSlot;

public enum KitSlot {
   HEADGEAR("Шлем", KitSlot.Kind.ARMOR, EquipmentSlot.HEAD, null),
   NVG("ПНВ", KitSlot.Kind.HELMET_PART, null, null),
   HEADSET("Наушники", KitSlot.Kind.HELMET_PART, null, null),
   HGOGGLES("Очки на шлем", KitSlot.Kind.HELMET_PART, null, null),
   HBAND("Повязка", KitSlot.Kind.HELMET_PART, null, null),
   HLIGHT_R("Фонарь справа", KitSlot.Kind.HELMET_PART, null, null),
   HLIGHT_L("Фонарь слева", KitSlot.Kind.HELMET_PART, null, null),
   HREAR("Противовес", KitSlot.Kind.HELMET_PART, null, null),
   HSTROBE("Стробоскоп", KitSlot.Kind.HELMET_PART, null, null),
   HGHILLIE("Гили на шлем", KitSlot.Kind.HELMET_PART, null, null),
   EYES("Очки", KitSlot.Kind.CURIO, null, "flpv_eyes"),
   FACE("Маска / лицо", KitSlot.Kind.CURIO, null, "flpv_face"),
   UNIFORM("Форма", KitSlot.Kind.CURIO, null, "uniform"),
   JACKET("Куртка", KitSlot.Kind.CURIO, null, "flpv_jacket"),
   VEST("Бронежилет", KitSlot.Kind.ARMOR, EquipmentSlot.CHEST, null),
   POUCHES("Навеска жилета", KitSlot.Kind.VEST_PART, null, null),
   PATCHES("Патчи", KitSlot.Kind.VEST_PART, null, null),
   VGHILLIE("Гили на бронежилет", KitSlot.Kind.HELMET_PART, null, null),
   SHOULDERS("Наплечники", KitSlot.Kind.CURIO, null, "shoulderpads"),
   BACKPACK("Рюкзак", KitSlot.Kind.CURIO, null, "backpack"),
   GLOVES("Перчатки", KitSlot.Kind.CURIO, null, "flpv_gloves"),
   WATCH("Часы", KitSlot.Kind.CURIO, null, "flpv_watch"),
   PANTS("Штаны", KitSlot.Kind.ARMOR, EquipmentSlot.LEGS, null),
   LGHILLIE("Гили на штаны", KitSlot.Kind.HELMET_PART, null, null),
   BOOTS("Ботинки", KitSlot.Kind.ARMOR, EquipmentSlot.FEET, null),
   BELT("Пояс", KitSlot.Kind.CURIO, null, "flpv_belt"),
   HCOVER("Облик шлема", KitSlot.Kind.HELMET_PART, null, null),
   NECK("Шея", KitSlot.Kind.HELMET_PART, null, null),
   ROLL("Через плечо", KitSlot.Kind.HELMET_PART, null, null),
   THIGH("Бедро", KitSlot.Kind.HELMET_PART, null, null),
   KNEES("Колени", KitSlot.Kind.HELMET_PART, null, null);

   public final String title;
   public final KitSlot.Kind kind;
   public final EquipmentSlot armor;
   public final String curio;

   public KitAnchor helmetAnchor() {
      return switch (this) {
         case NVG -> KitAnchor.NVG;
         case HEADSET -> KitAnchor.EARS;
         case HGOGGLES -> KitAnchor.HTOP;
         case HBAND -> KitAnchor.BAND;
         case HLIGHT_R -> KitAnchor.RAIL_R;
         case HLIGHT_L -> KitAnchor.RAIL_L;
         case HREAR -> KitAnchor.HREAR;
         case HSTROBE -> KitAnchor.HSTROBE;
         case HGHILLIE -> KitAnchor.HGHILLIE;
         case VGHILLIE -> KitAnchor.VGHILLIE;
         case LGHILLIE -> KitAnchor.LGHILLIE;
         case HCOVER -> KitAnchor.HCOVER;
         case NECK -> KitAnchor.NECK;
         case ROLL -> KitAnchor.ROLL;
         case THIGH -> KitAnchor.THIGH;
         case KNEES -> KitAnchor.KNEES;
         default -> null;
      };
   }

   public EquipmentSlot carrier() {
      KitAnchor var1 = this.helmetAnchor();
      return var1 == null ? this.armor : var1.carrier();
   }

   private KitSlot(String var3, KitSlot.Kind var4, EquipmentSlot var5, String var6) {
      this.title = var3;
      this.kind = var4;
      this.armor = var5;
      this.curio = var6;
   }

   public KitAnchor[] anchors() {
      return this == POUCHES ? KitAnchor.VEST : (this == PATCHES ? KitAnchor.PATCHES : new KitAnchor[0]);
   }

   public static KitSlot byName(String var0) {
      if (var0 != null) {
         for (KitSlot var4 : values()) {
            if (var4.name().equals(var0)) {
               return var4;
            }
         }
      }

      return null;
   }

   public static enum Kind {
      ARMOR,
      CURIO,
      HELMET_PART,
      VEST_PART;
   }
}
