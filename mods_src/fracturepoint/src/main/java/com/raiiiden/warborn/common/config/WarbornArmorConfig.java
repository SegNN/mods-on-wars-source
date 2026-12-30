package com.raiiiden.warborn.common.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import org.apache.commons.lang3.tuple.Pair;

public class WarbornArmorConfig {
   public static final ForgeConfigSpec SPEC;
   public static final WarbornArmorConfig.Config CONFIG;

   static {
      Pair<WarbornArmorConfig.Config, ForgeConfigSpec> pair = new Builder().configure(WarbornArmorConfig.Config::new);
      SPEC = (ForgeConfigSpec)pair.getRight();
      CONFIG = (WarbornArmorConfig.Config)pair.getLeft();
   }

   public static class Config {
      public final IntValue helmetArmor;
      public final IntValue chestplateArmor;
      public final IntValue leggingsArmor;
      public final IntValue shoulderpadArmor;
      public final IntValue backpackArmor;

      public Config(Builder builder) {
         builder.push("armor_values");
         this.helmetArmor = builder.comment("Base armor value for helmets").defineInRange("helmet", 3, 0, 100);
         this.chestplateArmor = builder.comment("Base armor value for chestplates").defineInRange("chestplate", 8, 0, 100);
         this.leggingsArmor = builder.comment("Base armor value for leggings").defineInRange("leggings", 6, 0, 100);
         this.shoulderpadArmor = builder.comment("Armor value for shoulderpads").defineInRange("shoulderpads", 2, 0, 100);
         this.backpackArmor = builder.comment("Armor value for backpacks").defineInRange("backpacks", 1, 0, 100);
         builder.pop();
      }
   }
}
