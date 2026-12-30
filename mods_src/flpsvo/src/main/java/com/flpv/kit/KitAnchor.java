package com.flpv.kit;

import net.minecraft.world.entity.EquipmentSlot;

public enum KitAnchor {
   PLACARD("Плакард / грудь"),
   BELLY("Напашник"),
   R_FRONT("Справа спереди"),
   L_FRONT("Слева спереди"),
   R_REAR("Справа сзади"),
   L_REAR("Слева сзади"),
   BACK("Спина"),
   PATCH_CHEST("Липучка на груди"),
   PATCH_BACK("Липучка на спине"),
   HANG_R("Подвес справа"),
   HANG_L("Подвес слева"),
   NVG("Крепление ПНВ"),
   EARS("Наушники"),
   HTOP("Очки на шлеме"),
   BAND("Повязка на шлеме"),
   RAIL_R("Рейка справа"),
   RAIL_L("Рейка слева"),
   HREAR("Затылок шлема"),
   HSTROBE("Макушка шлема"),
   HGHILLIE("Гили на шлеме"),
   VGHILLIE("Гили на бронежилете"),
   LGHILLIE("Гили на штанах"),
   STRAP_R("Лямка справа"),
   STRAP_L("Лямка слева"),
   HCOVER("Облик шлема"),
   NECK("Шея"),
   ROLL("Через плечо"),
   THIGH("Бедро"),
   KNEES("Колени");

   public final String title;
   public static final KitAnchor[] VEST = new KitAnchor[]{PLACARD, BELLY, L_FRONT, R_FRONT, L_REAR, R_REAR, BACK, HANG_R, HANG_L};
   public static final KitAnchor[] PATCHES = new KitAnchor[]{PATCH_CHEST, PATCH_BACK, STRAP_R, STRAP_L};
   public static final KitAnchor[] HELMET = new KitAnchor[]{NVG, EARS, HTOP, BAND, RAIL_R, RAIL_L, HREAR, HSTROBE, HGHILLIE, HCOVER};
   public static final KitAnchor[] BODY = new KitAnchor[]{VGHILLIE, LGHILLIE, NECK, ROLL, THIGH, KNEES};

   private KitAnchor(String var3) {
      this.title = var3;
   }

   public boolean right() {
      return this == R_FRONT || this == R_REAR || this == HANG_R;
   }

   public boolean left() {
      return this == L_FRONT || this == L_REAR || this == HANG_L;
   }

   public static KitAnchor byName(String var0) {
      if (var0 != null) {
         for (KitAnchor var4 : values()) {
            if (var4.name().equals(var0)) {
               return var4;
            }
         }
      }

      return null;
   }

   public boolean onHelmet() {
      for (KitAnchor var4 : HELMET) {
         if (var4 == this) {
            return true;
         }
      }

      return false;
   }

   public EquipmentSlot carrier() {
      if (this.onHelmet()) {
         return EquipmentSlot.HEAD;
      } else {
         return switch (this) {
            case VGHILLIE, NECK, ROLL -> EquipmentSlot.CHEST;
            case LGHILLIE, THIGH, KNEES -> EquipmentSlot.LEGS;
            default -> null;
         };
      }
   }

   public String needs() {
      EquipmentSlot var1 = this.carrier();
      return var1 == EquipmentSlot.LEGS ? "Сначала надень штаны" : (var1 == EquipmentSlot.HEAD ? "Сначала надень шлем" : "Сначала надень бронежилет");
   }
}
