package com.raiiiden.warborn.common.config;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;

public class WarbornCommonConfig {
   public static final ForgeConfigSpec SPEC;
   public static final ConfigValue<List<? extends String>> HELMETS_WITH_NVG;
   public static final BooleanValue ENABLE_FACEPLATE_OVERLAY;

   static {
      Builder builder = new Builder();
      HELMETS_WITH_NVG = builder.comment("Accepted item IDs for NVG helmets (format: modid:item_name)")
         .defineListAllowEmpty(
            "nvg_helmets",
            List.of(
               "warborn:nato_sqad_leader_helmet",
               "warborn:nato_ukr_helmet",
               "warborn:nato_sqad_leader_helmet_woodland",
               "warborn:nato_ukr_helmet_woodland",
               "warborn:beta7_nvg_helmet",
               "warborn:beta7_nvg_helmet_slate",
               "warborn:beta7_nvg_helmet_ash"
            ),
            obj -> obj instanceof String
         );
      ENABLE_FACEPLATE_OVERLAY = builder.comment("Enable faceplate overlay cutout for helmets with the faceplate tag")
         .define("enable_faceplate_overlay", false);
      SPEC = builder.build();
   }
}
