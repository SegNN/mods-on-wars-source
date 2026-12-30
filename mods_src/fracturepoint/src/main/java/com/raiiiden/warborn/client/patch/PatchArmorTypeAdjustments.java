package com.raiiiden.warborn.client.patch;

import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;

public final class PatchArmorTypeAdjustments {
   private static final PatchArmorTypeAdjustments.Offset FRONTLINE_CHEST = new PatchArmorTypeAdjustments.Offset(0.0F, 0.02F, 0.03F, -0.03F);
   private static final Map<String, PatchArmorTypeAdjustments.Offset> CHEST = Map.ofEntries(
      Map.entry("frontline_russian_armor", FRONTLINE_CHEST),
      Map.entry("frontline_russian_armor_2", FRONTLINE_CHEST),
      Map.entry("elite_frontline_russian_armor", FRONTLINE_CHEST),
      Map.entry("frontline_nato_armor", FRONTLINE_CHEST),
      Map.entry("frontline_nato_armor_2", FRONTLINE_CHEST),
      Map.entry("elite_frontline_nato_armor", FRONTLINE_CHEST)
   );
   private static final PatchArmorTypeAdjustments.Offset FRONTLINE_HEAD = new PatchArmorTypeAdjustments.Offset(0.0F, 0.02F, 0.03F, -0.03F);
   private static final Map<String, PatchArmorTypeAdjustments.Offset> HEAD = Map.ofEntries(
      Map.entry("frontline_russian_armor", FRONTLINE_HEAD),
      Map.entry("frontline_russian_armor_2", FRONTLINE_HEAD),
      Map.entry("elite_frontline_russian_armor", FRONTLINE_HEAD),
      Map.entry("frontline_nato_armor", FRONTLINE_HEAD),
      Map.entry("frontline_nato_armor_2", FRONTLINE_HEAD),
      Map.entry("elite_frontline_nato_armor", FRONTLINE_HEAD),
      Map.entry("tankist", FRONTLINE_HEAD)
   );

   private PatchArmorTypeAdjustments() {
   }

   public static PatchArmorTypeAdjustments.Offset get(String armorType, EquipmentSlot slot) {
      if (armorType != null && !armorType.isEmpty()) {
         Map<String, PatchArmorTypeAdjustments.Offset> map = slot == EquipmentSlot.HEAD ? HEAD : CHEST;
         return map.getOrDefault(armorType, PatchArmorTypeAdjustments.Offset.ZERO);
      } else {
         return PatchArmorTypeAdjustments.Offset.ZERO;
      }
   }

   public record Offset(float x, float y, float z, float scale) {
      public static final PatchArmorTypeAdjustments.Offset ZERO = new PatchArmorTypeAdjustments.Offset(0.0F, 0.0F, 0.0F, 0.0F);
   }
}
