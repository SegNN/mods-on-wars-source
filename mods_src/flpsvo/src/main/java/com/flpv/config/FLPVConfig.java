package com.flpv.config;

import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class FLPVConfig {
   public static final ForgeConfigSpec SPEC;
   public static final DoubleValue MAP_MIN_X;
   public static final DoubleValue MAP_MIN_Z;
   public static final DoubleValue MAP_MAX_X;
   public static final DoubleValue MAP_MAX_Z;
   public static final IntValue GRID_SIZE;
   public static final BooleanValue SHOW_PLAYER_ROTATION;
   public static final ConfigValue<String> MAP_FILE;
   public static final ConfigValue<List<? extends String>> CAPTURE_POINTS;
   public static final ConfigValue<List<? extends String>> SUPPLY_POINTS;
   public static final ConfigValue<List<? extends String>> BASES;
   public static final IntValue SQUAD_LIMIT;
   public static final IntValue PROTECTION_HEIGHT;
   public static final BooleanValue CRAFTING_BAN;
   public static final IntValue XP_PLAYER_KILL;
   public static final IntValue XP_POINT_CAPTURE;
   public static final IntValue XP_VEHICLE_DESTROY;
   public static final IntValue XP_VEHICLE_TRANSPORT;
   public static final IntValue XP_MINE_KILL;
   public static final IntValue XP_SHOVEL_BUILD;
   public static final BooleanValue PROFILE_API_ENABLED;
   public static final ConfigValue<String> PROFILE_API_BASE;

   private FLPVConfig() {
   }

   static {
      Builder var0 = new Builder();
      XP_PLAYER_KILL = var0.comment("XP awarded for killing an enemy player.").defineInRange("xp_player_kill", 15, 1, 1000);
      XP_POINT_CAPTURE = var0.comment("XP awarded for capturing or neutralizing a point.").defineInRange("xp_point_capture", 35, 1, 1000);
      XP_VEHICLE_DESTROY = var0.comment("XP awarded for destroying an enemy IV vehicle.").defineInRange("xp_vehicle_destroy", 40, 1, 1000);
      XP_VEHICLE_TRANSPORT = var0.comment("XP awarded for transporting teammates in an IV vehicle.").defineInRange("xp_vehicle_transport", 10, 1, 1000);
      XP_MINE_KILL = var0.comment("XP awarded for killing an enemy with a mine.").defineInRange("xp_mine_kill", 20, 1, 1000);
      XP_SHOVEL_BUILD = var0.comment("XP awarded for constructing a structure with a shovel.").defineInRange("xp_shovel_build", 10, 1, 1000);
      PROTECTION_HEIGHT = var0.comment("Vertical protection layer upper Y boundary. Blocks from this Y to 0 and below are protected.")
         .defineInRange("protection_height", 20, -64, 320);
      CRAFTING_BAN = var0.comment(
            "Round 170: no crafting for the players (inventory grid, crafting table, anvil, TaCZ and IV benches...); operators and creative still craft."
         )
         .define("crafting_ban", true);
      MAP_MIN_X = var0.comment("World X coordinate of the lower-left map corner.").defineInRange("map_min_x", 0.0, -3.0E7, 3.0E7);
      MAP_MIN_Z = var0.comment("World Z coordinate of the lower-left map corner.").defineInRange("map_min_z", 0.0, -3.0E7, 3.0E7);
      MAP_MAX_X = var0.comment("World X coordinate of the upper-right map corner.").defineInRange("map_max_x", 2000.0, -3.0E7, 3.0E7);
      MAP_MAX_Z = var0.comment("World Z coordinate of the upper-right map corner.").defineInRange("map_max_z", 2000.0, -3.0E7, 3.0E7);
      GRID_SIZE = var0.comment("Grid cell size in world blocks.").defineInRange("grid_size", 100, 1, 100000);
      SHOW_PLAYER_ROTATION = var0.comment("Render the local player as a directional arrow.").define("show_player_rotation", true);
      MAP_FILE = var0.comment("PNG file name inside config/flpv/. If missing there, flpv/ is also checked.").define("map_file", "map.png");
      CAPTURE_POINTS = var0.comment("Capture points stored as \"LETTER:X:Z:RADIUS:NAME\" strings.")
         .defineListAllowEmpty(
            List.of("capture_points"), ArrayList::new, var0x -> var0x instanceof String var1 && var1.matches("^[A-Za-z]:-?\\d+(\\.\\d+)?:-?\\d+(\\.\\d+)?.*$")
         );
      SUPPLY_POINTS = var0.comment("Supply points stored as \"LETTER:X:Z:RADIUS:NAME\" strings.")
         .defineListAllowEmpty(
            List.of("supply_points"), ArrayList::new, var0x -> var0x instanceof String var1 && var1.matches("^[A-Za-z]:-?\\d+(\\.\\d+)?:-?\\d+(\\.\\d+)?.*$")
         );
      BASES = var0.comment("Bases stored as \"TEAM:X1:Z1:X2:Z2\" strings (e.g. red:0:0:100:100). Team can be red or blue.")
         .defineListAllowEmpty(
            List.of("bases"),
            ArrayList::new,
            var0x -> var0x instanceof String var1 && var1.matches("^(?i)(red|blue):-?\\d+(\\.\\d+)?:-?\\d+(\\.\\d+)?:-?\\d+(\\.\\d+)?:-?\\d+(\\.\\d+)?$")
         );
      SQUAD_LIMIT = var0.comment("Maximum members in a squad.").defineInRange("squad_limit", 9, 1, 99);
      PROFILE_API_ENABLED = var0.comment("Sync player coin balance from the FrontPole launcher API (VPS database).").define("profile_api_enabled", true);
      PROFILE_API_BASE = var0.comment(
            "Base URL (https only) of the game API of the site, e.g. https://frontpole.ru. EMPTY = nothing is sent to the site (round 80: there is no default any more; the old default was the page of the host's anti-bot, which answers 403)"
         )
         .define("profile_api_base", "");
      SPEC = var0.build();
   }
}
