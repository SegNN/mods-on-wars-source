package com.flpv.breach;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class BallisticBlockConfig {
   public static final ForgeConfigSpec SPEC;
   public static final DoubleValue WOODEN_DOOR_HP;
   public static final DoubleValue WOODEN_TRAPDOOR_HP;
   public static final DoubleValue IRON_DOOR_HP;
   public static final DoubleValue IRON_TRAPDOOR_HP;
   public static final DoubleValue GLASS_BLOCK_HP;
   public static final DoubleValue GLASS_PANE_HP;
   public static final DoubleValue TINTED_GLASS_HP;
   public static final DoubleValue GLASS_DOOR_HP;
   public static final DoubleValue OTHER_SUPPORTED_BLOCK_HP;
   public static final ConfigValue<List<? extends String>> BLOCK_HP_OVERRIDES;
   public static final DoubleValue DAMAGE_MULTIPLIER;
   public static final ConfigValue<List<? extends String>> GUN_DAMAGE_MULTIPLIERS;
   public static final ConfigValue<List<? extends String>> AMMO_DAMAGE_MULTIPLIERS;
   public static final DoubleValue SHOTGUN_CLOSE_RANGE;
   public static final DoubleValue SHOTGUN_CLOSE_RANGE_MULTIPLIER;
   public static final BooleanValue GLASS_PASSTHROUGH_ENABLED;
   public static final DoubleValue GLASS_PASSTHROUGH_DAMAGE_MULTIPLIER;
   public static final BooleanValue USE_WHITELIST;
   public static final ConfigValue<List<? extends String>> BLOCK_WHITELIST;
   public static final ConfigValue<List<? extends String>> BLOCK_BLACKLIST;
   public static final BooleanValue DROP_ITEMS;
   public static final IntValue DAMAGE_TIMEOUT_TICKS;
   public static final BooleanValue SHOW_CRACK_PROGRESS;
   public static final BooleanValue SHOW_IMPACT_PARTICLES;
   public static final BooleanValue PLAY_IMPACT_SOUND;
   public static final BooleanValue ENABLE_SHELL_CASINGS;
   public static final IntValue CASING_LIFETIME;
   public static final BooleanValue PERSISTENT_SETTLED_CASINGS;
   public static final IntValue MAX_NEARBY_CASINGS;
   public static final BooleanValue ENABLE_CASING_SOUNDS;
   public static final BooleanValue DROP_MAGAZINES;
   public static final BooleanValue ALLOW_DROPPED_MAGAZINE_PICKUP;
   public static final BooleanValue PRESERVE_DROPPED_MAGAZINE_AMMO;
   public static final BooleanValue ENABLE_TACTICAL_RELOAD;
   public static final IntValue DROPPED_MAGAZINE_DESPAWN_SECONDS;
   public static final BooleanValue FORCE_MAGAZINE_RELOADING;
   public static final BooleanValue ALLOW_LOOSE_AMMO_RELOADING;
   public static final BooleanValue ALLOW_MAGAZINE_RELOADING;
   public static final BooleanValue ALLOW_SHOOT_WHILE_SPRINTING;
   public static final BooleanValue ALLOW_RELOAD_WHILE_SPRINTING;
   public static final BooleanValue ALLOW_INSTANT_RELOAD_AFTER_SHOT;
   public static final BooleanValue SPRINTING_ACCURACY_PENALTY;
   public static final DoubleValue SPRINTING_ACCURACY_MULTIPLIER;
   public static final DoubleValue SPRINTING_RECOIL_MULTIPLIER;
   public static final DoubleValue SPRINTING_RELOAD_SPEED_MULTIPLIER;
   public static final BooleanValue ENABLE_IMPACT_SMOKE;
   public static final IntValue IMPACT_SMOKE_AMOUNT;
   public static final DoubleValue IMPACT_SMOKE_SIZE;
   public static final IntValue IMPACT_SMOKE_LIFETIME_TICKS;
   public static final BooleanValue IMPACT_SMOKE_ONLY_ON_HARD_BLOCKS;
   public static final IntValue MAX_IMPACT_PARTICLES_PER_SECOND;
   public static final BooleanValue ENABLE_METAL_SPARKS;
   public static final IntValue METAL_SPARK_AMOUNT;
   public static final IntValue METAL_SPARK_LIFETIME_TICKS;
   public static final BooleanValue ENABLE_METAL_RICOCHET_SOUND;
   public static final BooleanValue ENABLE_WOOD_SPLINTERS;
   public static final IntValue WOOD_SPLINTER_AMOUNT;
   public static final IntValue WOOD_SPLINTER_LIFETIME_TICKS;
   public static final BooleanValue ENABLE_WOOD_IMPACT_SOUND;
   public static final BooleanValue ENABLE_BULLET_DECALS;
   public static final BooleanValue IMPACT_DECALS_ENABLED;
   public static final IntValue MAX_DECALS_PER_CHUNK;
   public static final IntValue MAX_IMPACT_DECALS_PER_CHUNK;
   public static final IntValue MAX_IMPACT_DECALS;
   public static final IntValue BULLET_DECAL_LIFETIME_SECONDS;
   public static final IntValue BULLET_HOLE_LIFETIME_TICKS;
   public static final DoubleValue BULLET_DECAL_SIZE;
   public static final BooleanValue BULLET_HOLE_RANDOM_ROTATION;
   public static final BooleanValue BULLET_HOLE_RANDOM_SCALE;
   public static final BooleanValue ENABLE_MATERIAL_SPECIFIC_DECALS;
   public static final BooleanValue MATERIAL_SPECIFIC_IMPACTS;
   public static final BooleanValue ENABLE_RICOCHET_SOUNDS;
   public static final DoubleValue RICOCHET_SOUND_CHANCE_METAL;
   public static final DoubleValue RICOCHET_SOUND_CHANCE_HARD_BLOCK;
   public static final DoubleValue RICOCHET_VOLUME;
   public static final IntValue RICOCHET_MAX_SOUNDS_PER_SECOND;
   public static final DoubleValue RICOCHET_MAX_DISTANCE;
   public static final BooleanValue ENABLE_MUZZLE_SMOKE;
   public static final IntValue MUZZLE_SMOKE_AMOUNT;
   public static final IntValue MUZZLE_SMOKE_LIFETIME_TICKS;
   public static final DoubleValue MUZZLE_SMOKE_SCALE;
   public static final ConfigValue<String> SMOKE_QUALITY;
   public static final DoubleValue SMOKE_OPACITY;
   public static final DoubleValue SMOKE_EXPANSION;
   public static final DoubleValue SMOKE_TURBULENCE;
   public static final DoubleValue FIRST_PERSON_SMOKE_INTENSITY;
   public static final IntValue MAX_ACTIVE_MUZZLE_SMOKE;
   public static final BooleanValue DYNAMIC_SMOKE_BUILDUP;
   public static final IntValue MAX_SMOKE_PARTICLES_PER_SECOND;
   public static final BooleanValue ENABLE_INDOOR_SMOKE;
   public static final DoubleValue INDOOR_SMOKE_MULTIPLIER;
   public static final DoubleValue SMOKE_DISSIPATION_SPEED_INDOOR;
   public static final DoubleValue SMOKE_DISSIPATION_SPEED_OUTDOOR;
   public static final DoubleValue MAX_INDOOR_SMOKE_DENSITY;
   public static final BooleanValue ENABLE_FLASHLIGHT_SMOKE_INTERACTION;
   public static final BooleanValue ENABLE_LASER_SMOKE_VISIBILITY;
   public static final BooleanValue ENABLE_GLASS_SHARDS;
   public static final IntValue GLASS_SHARD_AMOUNT;
   public static final IntValue GLASS_SHARD_LIFETIME_SECONDS;
   public static final BooleanValue GLASS_SHARD_FADE_OUT;
   public static final IntValue MAX_GLASS_SHARDS_PER_CHUNK;
   public static final BooleanValue ENABLE_SUPPRESSION_SOUNDS;
   public static final DoubleValue SUPPRESSION_RADIUS;
   public static final DoubleValue SUPPRESSION_VOLUME;
   public static final IntValue SUPPRESSION_MAX_SOUNDS_PER_SECOND;
   public static final BooleanValue ENABLE_SHOOTER_SUPPRESSION;
   public static final BooleanValue ENABLE_DYNAMIC_GUN_LIGHTING;
   public static final BooleanValue ENABLE_SPARK_LIGHTING;
   public static final DoubleValue MUZZLE_FLASH_LIGHT_INTENSITY;
   public static final DoubleValue SPARK_LIGHT_INTENSITY;
   public static final IntValue DYNAMIC_LIGHT_RANGE;
   public static final BooleanValue REDUCED_LIGHTING_FOR_SUPPRESSORS;
   public static final BooleanValue ENABLE_SCREEN_DUST;
   public static final DoubleValue SCREEN_DUST_RADIUS;
   public static final DoubleValue SCREEN_DUST_INTENSITY;
   public static final IntValue SCREEN_DUST_DURATION_TICKS;
   public static final IntValue SCREEN_DUST_MAX_TRIGGERS_PER_SECOND;
   public static final DoubleValue SCREEN_DUST_INDOOR_MULTIPLIER;
   public static final BooleanValue ENABLE_WEAPON_HEAT;
   public static final BooleanValue ENABLE_BARREL_SMOKE;
   public static final BooleanValue ENABLE_HEAT_DISTORTION;
   public static final BooleanValue ENABLE_HOT_BARREL_GLOW;
   public static final DoubleValue WEAPON_COOLING_SPEED;
   public static final IntValue MAX_HEAT_LEVEL;
   public static final DoubleValue HEAT_DISTORTION_STRENGTH;
   public static final DoubleValue BARREL_GLOW_INTENSITY;
   public static final BooleanValue ENABLE_MATERIAL_PENETRATION;
   public static final DoubleValue MAX_PENETRATION_DEPTH;
   public static final DoubleValue WOOD_PENETRATION_MULTIPLIER;
   public static final DoubleValue STONE_PENETRATION_MULTIPLIER;
   public static final DoubleValue METAL_PENETRATION_MULTIPLIER;
   public static final DoubleValue REINFORCED_PENETRATION_MULTIPLIER;
   public static final DoubleValue DAMAGE_LOSS_PER_BLOCK;
   public static final DoubleValue VELOCITY_LOSS_PER_BLOCK;
   public static final BooleanValue ENABLE_EXIT_DECALS;
   public static final BooleanValue ENABLE_PENETRATION_PARTICLES;
   public static final BooleanValue ENABLE_CAMERA_SHAKE;
   public static final DoubleValue CAMERA_SHAKE_INTENSITY;
   public static final IntValue CAMERA_SHAKE_MAX_DISTANCE;
   public static final IntValue CAMERA_SHAKE_DURATION_TICKS;
   public static final BooleanValue ENABLE_EXPLOSION_SHAKE;
   public static final BooleanValue ENABLE_SHOTGUN_SHAKE;
   public static final BooleanValue ENABLE_SUPPRESSION_SHAKE;
   public static final BooleanValue ENABLE_BREACHING_SHAKE;
   public static final BooleanValue ENABLE_ARMOR_HIT_EFFECTS;
   public static final BooleanValue ENABLE_ARMOR_RICOCHET;
   public static final BooleanValue ENABLE_ARMOR_SPARKS;
   public static final DoubleValue ARMOR_RICOCHET_CHANCE;
   public static final IntValue ARMOR_SPARK_AMOUNT;
   public static final DoubleValue ARMOR_HIT_VOLUME;
   public static final BooleanValue ENABLE_ARMOR_PLATES;
   public static final BooleanValue ENABLE_PLATE_DURABILITY;
   public static final BooleanValue ENABLE_MOVEMENT_PENALTY;
   public static final BooleanValue ENABLE_GAS_MASKS;
   public static final BooleanValue ENABLE_FILTER_DURABILITY;
   public static final BooleanValue ENABLE_BREATHING_SOUNDS;
   public static final BooleanValue ENABLE_FLASHBANG_PROTECTION;
   public static final BooleanValue ENABLE_SMOKE_PROTECTION;
   public static final BooleanValue GAS_MASK_OVERLAY_ENABLED;
   public static final DoubleValue GAS_MASK_OVERLAY_OPACITY;
   public static final DoubleValue GAS_MASK_FILTER_TEXT_SCALE;
   public static final BooleanValue GAS_MASK_FILTER_TEXT_ENABLED;
   public static final BooleanValue ENABLE_BLOOD_MIST;
   public static final BooleanValue BLOOD_EFFECTS_ENABLED;
   public static final BooleanValue BLOOD_PHYSICS_ENABLED;
   public static final BooleanValue ENABLE_WALL_SPLATTER;
   public static final DoubleValue BLOOD_MIST_INTENSITY;
   public static final DoubleValue BLOOD_DENSITY;
   public static final IntValue BLOOD_LIFETIME_TICKS;
   public static final DoubleValue BLOOD_SPLATTER_CHANCE;
   public static final IntValue BLOOD_DECAL_LIFETIME_SECONDS;
   public static final IntValue MAX_BLOOD_DECALS_PER_CHUNK;
   public static final IntValue MAX_BLOOD_PARTICLES_PER_HIT;
   public static final IntValue MAX_BLOOD_PARTICLES_PER_IMPACT;
   public static final BooleanValue BLOOD_TRAILS_ENABLED;
   public static final BooleanValue SODIUM_SAFE_RENDERING;
   public static final BooleanValue ENABLE_DYNAMIC_IMPACT_SOUNDS;
   public static final BooleanValue ENABLE_INDOOR_REVERB;
   public static final BooleanValue ENABLE_DISTANCE_MUFFLING;
   public static final IntValue IMPACT_SOUND_MAX_DISTANCE;
   public static final DoubleValue IMPACT_SOUND_VOLUME;
   public static final BooleanValue DYNAMIC_IMPACT_VARIATION;
   public static final BooleanValue ENABLE_BULLET_CRACK_ECHO;
   public static final BooleanValue ENABLE_OUTDOOR_ECHO;
   public static final DoubleValue URBAN_ECHO_INTENSITY;
   public static final DoubleValue INDOOR_REVERB_INTENSITY;
   public static final DoubleValue VALLEY_ECHO_INTENSITY;
   public static final DoubleValue FOREST_ECHO_REDUCTION;
   public static final IntValue MAX_ECHO_DISTANCE;
   public static final BooleanValue ENABLE_SUPPRESSION_BLUR;
   public static final BooleanValue ENABLE_SUPPRESSION_RINGING;
   public static final BooleanValue ENABLE_STRESS_EFFECTS;
   public static final DoubleValue SUPPRESSION_BLUR_STRENGTH;
   public static final DoubleValue SUPPRESSION_EFFECT_RADIUS;
   public static final IntValue EAR_RINGING_DURATION_TICKS;
   public static final IntValue MAX_SUPPRESSION_EFFECTS_PER_SECOND;
   public static final BooleanValue ENABLE_PHYSICAL_DEBRIS;
   public static final IntValue DEBRIS_LIFETIME_SECONDS;
   public static final IntValue MAX_DEBRIS_PER_CHUNK;
   public static final IntValue WOOD_DEBRIS_AMOUNT;
   public static final IntValue GLASS_DEBRIS_AMOUNT;
   public static final IntValue METAL_DEBRIS_AMOUNT;
   public static final IntValue CONCRETE_DEBRIS_AMOUNT;
   public static final BooleanValue ENABLE_SHOCKWAVE_DUST;
   public static final BooleanValue ENABLE_INDOOR_PRESSURE_EFFECT;
   public static final BooleanValue ENABLE_DEBRIS_FALLOFF;
   public static final DoubleValue SHOCKWAVE_DUST_INTENSITY;
   public static final DoubleValue PRESSURE_EFFECT_STRENGTH;
   public static final IntValue DUST_LIFETIME_TICKS;
   public static final IntValue MAX_SHOCKWAVE_PARTICLES;
   public static final BooleanValue ENABLE_BURN_MARKS;
   public static final BooleanValue ENABLE_EXPLOSION_SCORCH;
   public static final BooleanValue ENABLE_BREACH_SCORCH;
   public static final BooleanValue ENABLE_HEAT_RESIDUE;
   public static final IntValue BURN_MARK_LIFETIME_SECONDS;
   public static final IntValue MAX_BURN_MARKS_PER_CHUNK;
   public static final DoubleValue BURN_MARK_OPACITY;
   public static final BooleanValue ENABLE_NIGHTSTICK_FLASHLIGHT;
   public static final DoubleValue FLASHLIGHT_INTENSITY;
   public static final IntValue FLASHLIGHT_RANGE;
   public static final BooleanValue ENABLE_NIGHTSTICK_DYNAMIC_LIGHTING;
   public static final BooleanValue RENDER_VISIBLE_FLASHLIGHT_BEAM;
   public static final BooleanValue ENABLE_ADVANCED_FLASHLIGHT;
   public static final ConfigValue<String> FLASHLIGHT_QUALITY;
   public static final DoubleValue FLASHLIGHT_HOTSPOT_INTENSITY;
   public static final DoubleValue FLASHLIGHT_SPILL_INTENSITY;
   public static final DoubleValue FLASHLIGHT_BEAM_SOFTNESS;
   public static final ConfigValue<String> FLASHLIGHT_COLOR_TEMPERATURE;
   public static final DoubleValue FLASHLIGHT_VOLUMETRIC_INTENSITY;
   public static final BooleanValue ENABLE_FRAG_GRENADE;
   public static final IntValue FRAG_GRENADE_COOLDOWN_TICKS;
   public static final DoubleValue FRAG_THROW_POWER;
   public static final IntValue FRAG_FUSE_TIME_TICKS;
   public static final DoubleValue FRAG_EXPLOSION_RADIUS;
   public static final DoubleValue FRAG_DAMAGE;
   public static final IntValue FRAG_COUNT;
   public static final BooleanValue ENABLE_FRAGMENT_LINE_OF_SIGHT;
   public static final BooleanValue ENABLE_FRAG_BLOCK_DAMAGE;
   public static final BooleanValue ENABLE_FRAG_SMOKE;
   public static final BooleanValue ENABLE_FRAG_DEBRIS;
   public static final BooleanValue ENABLE_FRAG_INDOOR_PRESSURE;
   public static final BooleanValue ENABLE_FRAG_CEILING_DUST;
   public static final BooleanValue ENABLE_FRAG_EAR_RINGING;
   public static final IntValue FRAG_EXPLOSION_SOUND_DISTANCE;
   public static final BooleanValue ENABLE_EXPLOSION_ECHO;
   public static final BooleanValue ENABLE_INDOOR_EXPLOSION_REVERB;
   public static final BooleanValue ENABLE_FLASHBANG;
   public static final IntValue FLASHBANG_COOLDOWN_TICKS;
   public static final DoubleValue FLASHBANG_THROW_POWER;
   public static final IntValue FLASHBANG_FUSE_TICKS;
   public static final DoubleValue FLASHBANG_RADIUS;
   public static final IntValue FLASH_DURATION_TICKS;
   public static final IntValue FLASHBANG_TINNITUS_DURATION_TICKS;
   public static final DoubleValue FLASHBANG_BLUR_STRENGTH;
   public static final BooleanValue ENABLE_FLASHBANG_LINE_OF_SIGHT;
   public static final BooleanValue ENABLE_FLASHBANG_INDOOR_REVERB;
   public static final BooleanValue HANDCUFFS_ENABLED;
   public static final BooleanValue ALLOW_HANDCUFF_PLAYERS;
   public static final BooleanValue ALLOW_HANDCUFF_VILLAGERS;
   public static final DoubleValue RESTRAINED_SPEED_MULTIPLIER;
   public static final BooleanValue BLOCK_INVENTORY_INTERACTION;
   public static final BooleanValue BLOCK_CHEST_INTERACTION;
   public static final BooleanValue BLOCK_DOOR_INTERACTION;
   public static final BooleanValue REQUIRE_KEY_TO_UNLOCK;
   public static final BooleanValue OPERATORS_CAN_FORCE_UNLOCK;
   public static final BooleanValue ENABLE_DISTANT_GUNSHOTS;
   public static final IntValue DISTANT_NORMAL_RANGE;
   public static final IntValue MIN_DISTANT_GUNSHOT_DISTANCE;
   public static final IntValue DISTANT_RANGE;
   public static final IntValue DISTANT_FAR_RANGE;
   public static final IntValue DISTANT_EXTREME_RANGE;
   public static final IntValue MAX_DISTANT_GUNSHOT_DISTANCE;
   public static final DoubleValue DISTANT_GUNSHOT_VOLUME;
   public static final BooleanValue ENABLE_SOUND_DELAY;
   public static final DoubleValue SUPPRESSOR_DISTANCE_MULTIPLIER;
   public static final BooleanValue ENABLE_BATTLE_DETECTION;
   public static final IntValue BATTLE_THRESHOLD_SHOTS;
   public static final IntValue BATTLE_WINDOW_SECONDS;
   public static final DoubleValue DISTANT_VOLUME_MULTIPLIER;
   public static final DoubleValue FAR_VOLUME_MULTIPLIER;
   public static final DoubleValue EXTREME_VOLUME_MULTIPLIER;
   public static final BooleanValue ENABLE_RANDOM_ECHOES;
   public static final IntValue MAX_DISTANT_GUNSHOT_SOUNDS_PER_SECOND;
   public static final BooleanValue USE_VANILLA_SOUNDS_FALLBACK;
   public static final BooleanValue DISTANT_GUNSHOT_DEBUG_LOGGING;
   public static final BooleanValue ENABLE_WEAPON_JAMMING;
   public static final BooleanValue ENABLE_WEAPON_CONDITION;
   public static final BooleanValue ENABLE_RAIN_JAMS;
   public static final BooleanValue ENABLE_RAPID_FIRE_JAMS;
   public static final DoubleValue JAM_CLEAR_TIME_SECONDS;
   public static final BooleanValue SHOW_JAM_HUD;
   public static final BooleanValue SHOW_WEAPON_CONDITION_HUD;
   public static final BooleanValue SUPERB_WARFARE_SUPPORT;
   public static final BooleanValue SUPERB_WARFARE_DOORS;
   public static final BooleanValue SUPERB_WARFARE_TRAPDOORS;
   public static final BooleanValue SUPERB_WARFARE_GLASS;
   public static final BooleanValue SUPERB_WARFARE_IMPACTS;
   public static final BooleanValue SUPERB_WARFARE_EXPLOSIVES;
   public static final DoubleValue SUPERB_WARFARE_DAMAGE_MULTIPLIER;

   private static List<String> defaultHpOverrides() {
      return List.of(
         "#minecraft:wooden_doors=24",
         "#minecraft:wooden_trapdoors=16",
         "minecraft:iron_door=140",
         "minecraft:iron_trapdoor=100",
         "minecraft:glass=16",
         "minecraft:glass_pane=8",
         "minecraft:tinted_glass=24"
      );
   }

   private static boolean isString(Object var0) {
      return var0 instanceof String;
   }

   private BallisticBlockConfig() {
   }

   static {
      Builder var0 = new Builder();
      var0.push("hp");
      WOODEN_DOOR_HP = var0.comment("Default HP for wooden doors.").defineInRange("wooden_door_hp", 24.0, 1.0, 100000.0);
      WOODEN_TRAPDOOR_HP = var0.comment("Default HP for wooden trapdoors.").defineInRange("wooden_trapdoor_hp", 16.0, 1.0, 100000.0);
      IRON_DOOR_HP = var0.comment("Default HP for iron doors.").defineInRange("iron_door_hp", 140.0, 1.0, 100000.0);
      IRON_TRAPDOOR_HP = var0.comment("Default HP for iron trapdoors.").defineInRange("iron_trapdoor_hp", 100.0, 1.0, 100000.0);
      GLASS_BLOCK_HP = var0.comment("Default HP for full glass blocks and stained glass blocks.").defineInRange("glass_block_hp", 16.0, 1.0, 100000.0);
      GLASS_PANE_HP = var0.comment("Default HP for glass panes and stained glass panes.").defineInRange("glass_pane_hp", 8.0, 1.0, 100000.0);
      TINTED_GLASS_HP = var0.comment("Default HP for tinted glass.").defineInRange("tinted_glass_hp", 24.0, 1.0, 100000.0);
      GLASS_DOOR_HP = var0.comment("Default HP for modded glass door-like blocks.").defineInRange("glass_door_hp", 18.0, 1.0, 100000.0);
      OTHER_SUPPORTED_BLOCK_HP = var0.comment("Default HP for supported blocks that are not wood, iron, or glass.")
         .defineInRange("other_supported_block_hp", 40.0, 1.0, 100000.0);
      BLOCK_HP_OVERRIDES = var0.comment("Per-block or per-tag HP overrides. Format: 'namespace:block=hp' or '#namespace:tag=hp'. Earlier entries win.")
         .defineListAllowEmpty("block_hp_overrides", defaultHpOverrides(), BallisticBlockConfig::isString);
      var0.pop();
      var0.push("damage");
      DAMAGE_MULTIPLIER = var0.comment("Global multiplier applied after TaCZ bullet damage is calculated.")
         .defineInRange("damage_multiplier", 1.0, 0.0, 1000.0);
      GUN_DAMAGE_MULTIPLIERS = var0.comment("Optional per-TaCZ-gun multipliers. Format: 'namespace:gun_id=multiplier'.")
         .defineListAllowEmpty("gun_damage_multipliers", List.of("tacz:m107=1.45", "tacz:m95=1.45", "tacz:rpg7=4.0"), BallisticBlockConfig::isString);
      AMMO_DAMAGE_MULTIPLIERS = var0.comment("Optional per-TaCZ-ammo/caliber multipliers. Format: 'namespace:ammo_id=multiplier'.")
         .defineListAllowEmpty("ammo_damage_multipliers", List.of("tacz:12g=1.15", "tacz:50bmg=1.5"), BallisticBlockConfig::isString);
      SHOTGUN_CLOSE_RANGE = var0.comment("Distance in blocks where shotguns receive extra block damage.").defineInRange("shotgun_close_range", 7.0, 0.0, 256.0);
      SHOTGUN_CLOSE_RANGE_MULTIPLIER = var0.comment("Extra multiplier for shotgun hits inside shotgun_close_range.")
         .defineInRange("shotgun_close_range_multiplier", 1.35, 0.0, 100.0);
      GLASS_PASSTHROUGH_ENABLED = var0.comment("When true, bullets keep flying after hitting glass targets.").define("glass_passthrough_enabled", true);
      GLASS_PASSTHROUGH_DAMAGE_MULTIPLIER = var0.comment("Cumulative damage multiplier applied to a bullet each time it passes through glass.")
         .defineInRange("glass_passthrough_damage_multiplier", 0.65, 0.0, 1.0);
      var0.pop();
      var0.push("rules");
      USE_WHITELIST = var0.comment("When true, only blocks in block_whitelist can be damaged.").define("use_whitelist", false);
      BLOCK_WHITELIST = var0.comment("Blocks/tags that may be damaged when use_whitelist is true. Format: 'namespace:block' or '#namespace:tag'.")
         .defineListAllowEmpty("block_whitelist", List.of(), BallisticBlockConfig::isString);
      BLOCK_BLACKLIST = var0.comment("Blocks/tags that can never be damaged. Format: 'namespace:block' or '#namespace:tag'.")
         .defineListAllowEmpty("block_blacklist", List.of(), BallisticBlockConfig::isString);
      DROP_ITEMS = var0.comment("Whether blocks broken by bullets drop their normal item drops.").define("drop_items", true);
      DAMAGE_TIMEOUT_TICKS = var0.comment("Ticks after the last hit before stored damage is forgotten.").defineInRange("damage_timeout_ticks", 400, 20, 72000);
      SHOW_CRACK_PROGRESS = var0.comment("Show vanilla crack progress while a block has stored damage.").define("show_crack_progress", true);
      SHOW_IMPACT_PARTICLES = var0.comment("Spawn block particles when a supported block is hit.").define("show_impact_particles", true);
      PLAY_IMPACT_SOUND = var0.comment("Legacy setting. Vanilla block hit sounds are no longer played by this mod.").define("play_impact_sound", false);
      var0.pop();
      var0.push("shell_casings");
      ENABLE_SHELL_CASINGS = var0.comment("Spawn visual shell casings when TaCZ guns fire.").define("enableShellCasings", true);
      CASING_LIFETIME = var0.comment("How long shell casings remain in ticks. 20 ticks = 1 second.").defineInRange("casingLifetime", 160, 20, 2400);
      PERSISTENT_SETTLED_CASINGS = var0.comment(
            "If true, casings that have landed and stopped moving stay on the ground until removed with a command or by unloading rules."
         )
         .define("persistentSettledCasings", true);
      MAX_NEARBY_CASINGS = var0.comment("Maximum casings allowed near a shooter before new casings are skipped.")
         .defineInRange("maxNearbyCasings", 80, 0, 1000);
      ENABLE_CASING_SOUNDS = var0.comment("Legacy setting. Vanilla casing impact sounds are no longer played by this mod.").define("enableCasingSounds", false);
      var0.pop();
      var0.push("dropped_magazines");
      DROP_MAGAZINES = var0.comment("Drop a physical magazine entity when a TaCZ or supported Superb Warfare magazine-fed weapon reloads normally.")
         .define("dropMagazines", true);
      ALLOW_DROPPED_MAGAZINE_PICKUP = var0.comment("Allow players to pick dropped magazines back up.").define("allowPickup", true);
      PRESERVE_DROPPED_MAGAZINE_AMMO = var0.comment("Preserve remaining rounds in dropped magazines and picked-up magazine items.")
         .define("preserveAmmo", true);
      ENABLE_TACTICAL_RELOAD = var0.comment("When true, Shift + Reload stores the old magazine in inventory instead of dropping it.")
         .define("enableTacticalReload", true);
      DROPPED_MAGAZINE_DESPAWN_SECONDS = var0.comment("How long dropped magazines remain in the world, in seconds.")
         .defineInRange("despawnTimeSeconds", 300, 5, 3600);
      FORCE_MAGAZINE_RELOADING = var0.comment(
            "Makes weapons require loaded magazines instead of loose ammo when explicitly enabled. Disabled by default so normal TaCZ ammo boxes/loose ammo can reload weapons."
         )
         .define("forceMagazineReloading", false);
      ALLOW_LOOSE_AMMO_RELOADING = var0.comment("Allows normal TaCZ ammo reloads without requiring the custom loaded magazine system.")
         .define("allowLooseAmmoReloading", true);
      ALLOW_MAGAZINE_RELOADING = var0.comment("Allows the custom loaded magazine system.").define("allowMagazineReloading", true);
      var0.pop();
      var0.push("sprinting_weapons");
      ALLOW_SHOOT_WHILE_SPRINTING = var0.comment(
            "Allow TaCZ firearms to fire while the shooter is sprinting. Ammo, fire-rate, reload, jam, and server validation still apply."
         )
         .define("allowShootWhileSprinting", true);
      ALLOW_RELOAD_WHILE_SPRINTING = var0.comment("Allow TaCZ firearms to start and continue reloading while the player keeps sprinting.")
         .define("allowReloadWhileSprinting", true);
      ALLOW_INSTANT_RELOAD_AFTER_SHOT = var0.comment(
            "Allow a reload input immediately after a valid shot instead of waiting for TaCZ's short post-shot reload delay."
         )
         .define("allowInstantReloadAfterShot", true);
      SPRINTING_ACCURACY_PENALTY = var0.comment(
            "Reserved balance toggle for applying extra spread while sprint-firing when a compatible TaCZ spread hook is available."
         )
         .define("sprintingAccuracyPenalty", true);
      SPRINTING_ACCURACY_MULTIPLIER = var0.comment("Reserved sprint-firing spread multiplier. Values above 1 mean less accurate.")
         .defineInRange("sprintingAccuracyMultiplier", 1.35, 1.0, 10.0);
      SPRINTING_RECOIL_MULTIPLIER = var0.comment("Reserved sprint-firing recoil multiplier. Values above 1 mean more recoil.")
         .defineInRange("sprintingRecoilMultiplier", 1.15, 1.0, 10.0);
      SPRINTING_RELOAD_SPEED_MULTIPLIER = var0.comment("Reserved reload-speed multiplier while sprinting. 1.0 keeps normal TaCZ reload timing.")
         .defineInRange("sprintingReloadSpeedMultiplier", 1.0, 0.1, 10.0);
      var0.pop();
      var0.push("impact_smoke");
      ENABLE_IMPACT_SMOKE = var0.comment("Spawn subtle client-side smoke puffs when TaCZ bullets hit blocks.").define("enableImpactSmoke", true);
      IMPACT_SMOKE_AMOUNT = var0.comment("Base smoke particles per impact.").defineInRange("impactSmokeAmount", 6, 0, 64);
      IMPACT_SMOKE_SIZE = var0.comment("Visual scale for impact smoke particles.").defineInRange("impactSmokeSize", 0.35, 0.05, 2.0);
      IMPACT_SMOKE_LIFETIME_TICKS = var0.comment("Smoke lifetime in client ticks.").defineInRange("impactSmokeLifetimeTicks", 12, 1, 80);
      IMPACT_SMOKE_ONLY_ON_HARD_BLOCKS = var0.comment("When true, smoke only appears on stone/concrete/metal and other hard blocks.")
         .define("impactSmokeOnlyOnHardBlocks", false);
      MAX_IMPACT_PARTICLES_PER_SECOND = var0.comment("Client-side limiter for impact smoke/dust particles.")
         .defineInRange("maxImpactParticlesPerSecond", 180, 0, 2000);
      var0.pop();
      var0.push("metal_impacts");
      ENABLE_METAL_SPARKS = var0.comment("Spawn bright directional sparks when TaCZ bullets hit metal blocks.").define("enableMetalSparks", true);
      METAL_SPARK_AMOUNT = var0.comment("Spark particles per metal impact.").defineInRange("metalSparkAmount", 8, 0, 64);
      METAL_SPARK_LIFETIME_TICKS = var0.comment("Lifetime for metal spark particles in client ticks.").defineInRange("metalSparkLifetimeTicks", 6, 1, 40);
      ENABLE_METAL_RICOCHET_SOUND = var0.comment("Play a small metallic ricochet/ping sound on metal impacts.").define("enableMetalRicochetSound", true);
      var0.pop();
      var0.push("wood_impacts");
      ENABLE_WOOD_SPLINTERS = var0.comment("Spawn directional wood splinters when TaCZ bullets hit wooden blocks.").define("enableWoodSplinters", true);
      WOOD_SPLINTER_AMOUNT = var0.comment("Wood splinter particles per wooden impact. Shotguns and high calibers scale this up.")
         .defineInRange("woodSplinterAmount", 10, 0, 96);
      WOOD_SPLINTER_LIFETIME_TICKS = var0.comment("Lifetime for wood splinter particles in client ticks.")
         .defineInRange("woodSplinterLifetimeTicks", 14, 1, 80);
      ENABLE_WOOD_IMPACT_SOUND = var0.comment("Play a sharp wooden crack/splinter sound on wood impacts.").define("enableWoodImpactSound", true);
      var0.pop();
      var0.push("bullet_decals");
      ENABLE_BULLET_DECALS = var0.comment("Render persistent client-side bullet hole decals at TaCZ impact positions.").define("enableBulletDecals", true);
      IMPACT_DECALS_ENABLED = var0.comment("Master toggle for client-side impact decal rendering. Existing enableBulletDecals must also be true.")
         .define("impactDecalsEnabled", true);
      MAX_DECALS_PER_CHUNK = var0.comment("Maximum client-side bullet decals stored per chunk. Oldest decals are removed first.")
         .defineInRange("maxDecalsPerChunk", 100, 0, 1000);
      MAX_IMPACT_DECALS_PER_CHUNK = var0.comment("Maximum client-side bullet impact decals stored per chunk. Oldest decals are removed first.")
         .defineInRange("maxImpactDecalsPerChunk", 50, 0, 1000);
      MAX_IMPACT_DECALS = var0.comment("Global client-side cap for active impact decals across all chunks. Oldest decals are removed first.")
         .defineInRange("maxImpactDecals", 300, 0, 5000);
      BULLET_DECAL_LIFETIME_SECONDS = var0.comment("How long bullet decals remain visible on clients, in seconds.")
         .defineInRange("bulletDecalLifetimeSeconds", 300, 1, 3600);
      BULLET_HOLE_LIFETIME_TICKS = var0.comment("How long bullet hole decals remain visible on clients, in ticks. 20 ticks = 1 second.")
         .defineInRange("bulletHoleLifetimeTicks", 2400, 20, 72000);
      BULLET_DECAL_SIZE = var0.comment("Base visual size for bullet decals, in blocks.").defineInRange("bulletDecalSize", 0.22, 0.03, 2.0);
      BULLET_HOLE_RANDOM_ROTATION = var0.comment("Randomize bullet hole decal rotation so repeated impacts do not look identical.")
         .define("bulletHoleRandomRotation", true);
      BULLET_HOLE_RANDOM_SCALE = var0.comment("Randomize bullet hole decal size slightly for less repetition.").define("bulletHoleRandomScale", true);
      ENABLE_MATERIAL_SPECIFIC_DECALS = var0.comment("Use material-specific decal colors and crack/chip styles.").define("enableMaterialSpecificDecals", true);
      MATERIAL_SPECIFIC_IMPACTS = var0.comment("Use material-specific particles, sounds, and decal styles for bullet impacts.")
         .define("materialSpecificImpacts", true);
      var0.pop();
      var0.push("ricochet_sounds");
      ENABLE_RICOCHET_SOUNDS = var0.comment("Play client-side bullet ricochet/ping sounds on metal and hard block impacts.")
         .define("enableRicochetSounds", true);
      RICOCHET_SOUND_CHANCE_METAL = var0.comment("Chance that a metal impact plays a ricochet sound.").defineInRange("ricochetSoundChanceMetal", 0.7, 0.0, 1.0);
      RICOCHET_SOUND_CHANCE_HARD_BLOCK = var0.comment("Chance that a hard stone/concrete impact plays a dull ricochet/chip sound.")
         .defineInRange("ricochetSoundChanceHardBlock", 0.25, 0.0, 1.0);
      RICOCHET_VOLUME = var0.comment("Base ricochet sound volume.").defineInRange("ricochetVolume", 0.8, 0.0, 4.0);
      RICOCHET_MAX_SOUNDS_PER_SECOND = var0.comment("Client-side limiter for ricochet sounds to avoid automatic fire spam.")
         .defineInRange("ricochetMaxSoundsPerSecond", 12, 0, 128);
      RICOCHET_MAX_DISTANCE = var0.comment("Maximum distance in blocks at which ricochet sounds can play.")
         .defineInRange("ricochetMaxDistance", 48.0, 1.0, 256.0);
      var0.pop();
      var0.push("muzzle_smoke");
      ENABLE_MUZZLE_SMOKE = var0.comment("Spawn client-side muzzle smoke when TaCZ guns fire.").define("enableMuzzleSmoke", false);
      MUZZLE_SMOKE_AMOUNT = var0.comment("Base muzzle smoke wisps per shot.").defineInRange("muzzleSmokeAmount", 2, 0, 64);
      MUZZLE_SMOKE_LIFETIME_TICKS = var0.comment("Base muzzle smoke lifetime in client ticks.").defineInRange("muzzleSmokeLifetimeTicks", 10, 1, 100);
      MUZZLE_SMOKE_SCALE = var0.comment("Base visual scale for muzzle smoke particles.").defineInRange("muzzleSmokeScale", 0.22, 0.05, 2.0);
      SMOKE_QUALITY = var0.comment("Muzzle smoke quality: LOW, MEDIUM, HIGH, ULTRA.")
         .define(
            "smokeQuality",
            "MEDIUM",
            var0x -> var0x instanceof String var1 && (var1.equals("LOW") || var1.equals("MEDIUM") || var1.equals("HIGH") || var1.equals("ULTRA"))
         );
      SMOKE_OPACITY = var0.defineInRange("smokeOpacity", 0.2, 0.01, 1.0);
      SMOKE_EXPANSION = var0.defineInRange("smokeExpansionSpeed", 1.0, 0.1, 3.0);
      SMOKE_TURBULENCE = var0.defineInRange("smokeTurbulence", 1.0, 0.0, 3.0);
      FIRST_PERSON_SMOKE_INTENSITY = var0.defineInRange("firstPersonSmokeIntensity", 0.55, 0.0, 1.0);
      MAX_ACTIVE_MUZZLE_SMOKE = var0.defineInRange("maxActiveMuzzleSmoke", 96, 0, 512);
      DYNAMIC_SMOKE_BUILDUP = var0.comment("Increase smoke density during sustained automatic fire.").define("dynamicSmokeBuildup", true);
      MAX_SMOKE_PARTICLES_PER_SECOND = var0.comment("Client-side limiter for muzzle smoke particles.").defineInRange("maxSmokeParticlesPerSecond", 45, 0, 2000);
      var0.pop();
      var0.push("indoor_smoke");
      ENABLE_INDOOR_SMOKE = var0.comment("Accumulate longer-lived client-side tactical smoke in enclosed indoor spaces during gunfights.")
         .define("enableIndoorSmoke", false);
      INDOOR_SMOKE_MULTIPLIER = var0.comment("Multiplier for smoke density gained in enclosed indoor spaces.")
         .defineInRange("indoorSmokeMultiplier", 2.5, 0.0, 10.0);
      SMOKE_DISSIPATION_SPEED_INDOOR = var0.comment("Indoor smoke dissipation speed. Lower values linger longer.")
         .defineInRange("smokeDissipationSpeedIndoor", 0.25, 0.01, 5.0);
      SMOKE_DISSIPATION_SPEED_OUTDOOR = var0.comment("Outdoor smoke dissipation speed. Higher values clears smoke faster.")
         .defineInRange("smokeDissipationSpeedOutdoor", 1.0, 0.01, 5.0);
      MAX_INDOOR_SMOKE_DENSITY = var0.comment("Maximum tracked indoor smoke density per local room cell.")
         .defineInRange("maxIndoorSmokeDensity", 1.0, 0.05, 4.0);
      ENABLE_FLASHLIGHT_SMOKE_INTERACTION = var0.comment("Allow tactical light flashes and flashlight-like beams to brighten nearby smoke haze.")
         .define("enableFlashlightSmokeInteraction", true);
      ENABLE_LASER_SMOKE_VISIBILITY = var0.comment("Allow laser/beam-like light hints to become more visible inside smoke haze.")
         .define("enableLaserSmokeVisibility", true);
      var0.pop();
      var0.push("glass_shards");
      ENABLE_GLASS_SHARDS = var0.comment("Spawn temporary client-side glass shard debris when bullets hit or break glass.").define("enableGlassShards", true);
      GLASS_SHARD_AMOUNT = var0.comment("Base glass shard debris count for full glass blocks. Panes spawn fewer shards.")
         .defineInRange("glassShardAmount", 12, 0, 128);
      GLASS_SHARD_LIFETIME_SECONDS = var0.comment("How long glass shard debris remains visible on clients.")
         .defineInRange("glassShardLifetimeSeconds", 20, 1, 300);
      GLASS_SHARD_FADE_OUT = var0.comment("Fade glass shard debris before removing it.").define("glassShardFadeOut", true);
      MAX_GLASS_SHARDS_PER_CHUNK = var0.comment("Maximum client-side glass shard debris stored per chunk. Oldest shards are removed first.")
         .defineInRange("maxGlassShardsPerChunk", 80, 0, 1000);
      var0.pop();
      var0.push("suppression");
      ENABLE_SUPPRESSION_SOUNDS = var0.comment(
            "Deprecated and ignored. Projectile proximity sounds have been removed; distant gunshots are handled by the distant_gunshots section."
         )
         .define("enableSuppressionSounds", false);
      SUPPRESSION_RADIUS = var0.comment("Deprecated and ignored.").defineInRange("suppressionRadius", 3.0, 0.25, 16.0);
      SUPPRESSION_VOLUME = var0.comment("Deprecated and ignored.").defineInRange("suppressionVolume", 1.0, 0.0, 4.0);
      SUPPRESSION_MAX_SOUNDS_PER_SECOND = var0.comment("Deprecated and ignored.").defineInRange("suppressionMaxSoundsPerSecond", 10, 0, 128);
      ENABLE_SHOOTER_SUPPRESSION = var0.comment("Deprecated and ignored.").define("enableShooterSuppression", false);
      var0.pop();
      var0.push("dynamic_lighting");
      ENABLE_DYNAMIC_GUN_LIGHTING = var0.comment("Render short-lived client-side tactical light flashes from gunfire and breaching impacts.")
         .define("enableDynamicGunLighting", false);
      ENABLE_SPARK_LIGHTING = var0.comment("Render tiny short-lived light flashes from metal ricochet sparks.").define("enableSparkLighting", true);
      MUZZLE_FLASH_LIGHT_INTENSITY = var0.comment("Base visual intensity for muzzle flash lighting.").defineInRange("muzzleFlashLightIntensity", 1.0, 0.0, 8.0);
      SPARK_LIGHT_INTENSITY = var0.comment("Base visual intensity for spark light flashes.").defineInRange("sparkLightIntensity", 0.4, 0.0, 8.0);
      DYNAMIC_LIGHT_RANGE = var0.comment("Maximum visual range in blocks for tactical dynamic light flashes.").defineInRange("dynamicLightRange", 7, 1, 32);
      REDUCED_LIGHTING_FOR_SUPPRESSORS = var0.comment("Reduce muzzle flash lighting for suppressed weapons.").define("reducedLightingForSuppressors", true);
      var0.pop();
      var0.push("screen_dust");
      ENABLE_SCREEN_DUST = var0.comment("Show subtle client-side screen edge dust/debris when bullets impact close to the player.")
         .define("enableScreenDust", true);
      SCREEN_DUST_RADIUS = var0.comment("Impact distance in blocks that can trigger screen dust.").defineInRange("screenDustRadius", 5.0, 0.5, 24.0);
      SCREEN_DUST_INTENSITY = var0.comment("Base screen dust opacity/intensity.").defineInRange("screenDustIntensity", 0.45, 0.0, 2.0);
      SCREEN_DUST_DURATION_TICKS = var0.comment("Screen dust overlay duration in client ticks.").defineInRange("screenDustDurationTicks", 18, 1, 100);
      SCREEN_DUST_MAX_TRIGGERS_PER_SECOND = var0.comment("Client-side limiter for nearby screen dust triggers.")
         .defineInRange("screenDustMaxTriggersPerSecond", 4, 0, 64);
      SCREEN_DUST_INDOOR_MULTIPLIER = var0.comment("Multiplier for screen dust intensity indoors/enclosed spaces.")
         .defineInRange("screenDustIndoorMultiplier", 1.5, 0.0, 6.0);
      var0.pop();
      var0.push("weapon_heat");
      ENABLE_WEAPON_HEAT = var0.comment("Track client-side weapon heat from sustained TaCZ fire.").define("enableWeaponHeat", false);
      ENABLE_BARREL_SMOKE = var0.comment("Spawn smoke from hot barrels after sustained fire.").define("enableBarrelSmoke", false);
      ENABLE_HEAT_DISTORTION = var0.comment("Spawn subtle heat shimmer/haze particles above hot barrels.").define("enableHeatDistortion", false);
      ENABLE_HOT_BARREL_GLOW = var0.comment("Spawn subtle orange/red glow particles and light from extremely hot barrels/suppressors.")
         .define("enableHotBarrelGlow", false);
      WEAPON_COOLING_SPEED = var0.comment("Multiplier for weapon heat cooling speed. Higher values cool faster.")
         .defineInRange("weaponCoolingSpeed", 1.0, 0.05, 10.0);
      MAX_HEAT_LEVEL = var0.comment("Maximum tracked weapon heat level.").defineInRange("maxHeatLevel", 100, 10, 1000);
      HEAT_DISTORTION_STRENGTH = var0.comment("Visual strength for heat shimmer particles.").defineInRange("heatDistortionStrength", 0.35, 0.0, 4.0);
      BARREL_GLOW_INTENSITY = var0.comment("Visual intensity for hot barrel/suppressor glow.").defineInRange("barrelGlowIntensity", 0.5, 0.0, 4.0);
      var0.pop();
      var0.push("material_penetration");
      ENABLE_MATERIAL_PENETRATION = var0.comment("Allow TaCZ bullets to penetrate supported materials with damage and velocity loss.")
         .define("enableMaterialPenetration", true);
      MAX_PENETRATION_DEPTH = var0.comment("Maximum block thickness in blocks that the penetration solver checks.")
         .defineInRange("maxPenetrationDepth", 3.0, 0.1, 16.0);
      WOOD_PENETRATION_MULTIPLIER = var0.comment("Penetration capability multiplier for wood-like blocks.")
         .defineInRange("woodPenetrationMultiplier", 1.0, 0.0, 10.0);
      STONE_PENETRATION_MULTIPLIER = var0.comment("Penetration capability multiplier for stone/concrete/brick-like blocks.")
         .defineInRange("stonePenetrationMultiplier", 0.55, 0.0, 10.0);
      METAL_PENETRATION_MULTIPLIER = var0.comment("Penetration capability multiplier for metal blocks.")
         .defineInRange("metalPenetrationMultiplier", 0.25, 0.0, 10.0);
      REINFORCED_PENETRATION_MULTIPLIER = var0.comment("Penetration capability multiplier for reinforced/blast-resistant blocks.")
         .defineInRange("reinforcedPenetrationMultiplier", 0.05, 0.0, 10.0);
      DAMAGE_LOSS_PER_BLOCK = var0.comment("Damage multiplier loss per block penetrated.").defineInRange("damageLossPerBlock", 0.35, 0.0, 1.0);
      VELOCITY_LOSS_PER_BLOCK = var0.comment("Velocity multiplier loss per block penetrated.").defineInRange("velocityLossPerBlock", 0.3, 0.0, 1.0);
      ENABLE_EXIT_DECALS = var0.comment("Spawn client-side exit decals when bullets penetrate blocks.").define("enableExitDecals", true);
      ENABLE_PENETRATION_PARTICLES = var0.comment("Spawn client-side entry/exit particles for bullet penetration.").define("enablePenetrationParticles", true);
      var0.pop();
      var0.push("camera_shake");
      ENABLE_CAMERA_SHAKE = var0.comment("Enable subtle client-side cinematic camera shake. Accessibility: set false to disable all shake.")
         .define("enableCameraShake", true);
      CAMERA_SHAKE_INTENSITY = var0.comment("Global camera shake intensity multiplier.").defineInRange("cameraShakeIntensity", 1.0, 0.0, 4.0);
      CAMERA_SHAKE_MAX_DISTANCE = var0.comment("Maximum distance in blocks for camera shake events.").defineInRange("cameraShakeMaxDistance", 18, 1, 96);
      CAMERA_SHAKE_DURATION_TICKS = var0.comment("Base duration in ticks for camera shake events.").defineInRange("cameraShakeDurationTicks", 8, 1, 80);
      ENABLE_EXPLOSION_SHAKE = var0.comment("Enable stronger rumble shake from nearby explosions.").define("enableExplosionShake", true);
      ENABLE_SHOTGUN_SHAKE = var0.comment("Enable short punchy shake from shotgun/heavy nearby fire.").define("enableShotgunShake", true);
      ENABLE_SUPPRESSION_SHAKE = var0.comment("Enable sharp jolt shake from configured pressure events.").define("enableSuppressionShake", true);
      ENABLE_BREACHING_SHAKE = var0.comment("Enable short impact shake from door/block breaching and destruction.").define("enableBreachingShake", true);
      var0.pop();
      var0.push("armor_hits");
      ENABLE_ARMOR_HIT_EFFECTS = var0.comment("Enable client-side sparks, smoke, metal debris, and sounds when TaCZ bullets hit armor.")
         .define("enableArmorHitEffects", true);
      ENABLE_ARMOR_RICOCHET = var0.comment("Allow weak bullet hits on armor to visually ricochet and reduce damage.").define("enableArmorRicochet", true);
      ENABLE_ARMOR_SPARKS = var0.comment("Spawn bright metal sparks when TaCZ bullets hit armor.").define("enableArmorSparks", true);
      ARMOR_RICOCHET_CHANCE = var0.comment("Base chance for non-AP bullet hits on armor to ricochet or deflect. High caliber and AP rounds reduce this chance.")
         .defineInRange("armorRicochetChance", 0.45, 0.0, 1.0);
      ARMOR_SPARK_AMOUNT = var0.comment("Spark particles per armored entity or vehicle hit.").defineInRange("armorSparkAmount", 8, 0, 64);
      ARMOR_HIT_VOLUME = var0.comment("Base volume for armor hit, thud, and ricochet sounds.").defineInRange("armorHitVolume", 0.9, 0.0, 4.0);
      var0.pop();
      var0.push("armor_plates");
      ENABLE_ARMOR_PLATES = var0.comment("Enable the ballistic armor plate equipment and damage absorption system.").define("enableArmorPlates", true);
      ENABLE_PLATE_DURABILITY = var0.comment("Armor plates lose durability when absorbing TaCZ bullet damage and break at zero.")
         .define("enablePlateDurability", true);
      ENABLE_MOVEMENT_PENALTY = var0.comment("Apply movement penalties for heavy and military grade armor plates.").define("enableMovementPenalty", true);
      var0.pop();
      var0.push("gas_masks");
      ENABLE_GAS_MASKS = var0.comment("Enable gas mask items, filter durability, HUD, and protection hooks.").define("enableGasMasks", true);
      ENABLE_FILTER_DURABILITY = var0.comment("Drain installed gas mask filters over time while worn. Empty filters provide no protection.")
         .define("enableFilterDurability", true);
      ENABLE_BREATHING_SOUNDS = var0.comment("Play subtle client-side breathing sounds while wearing a gas mask with a working filter.")
         .define("enableBreathingSounds", true);
      ENABLE_FLASHBANG_PROTECTION = var0.comment("Reduce flashbang duration and intensity when wearing a gas mask with a working filter.")
         .define("enableFlashbangProtection", true);
      ENABLE_SMOKE_PROTECTION = var0.comment("Reduce smoke visual impairment and smoke-related effects when wearing a gas mask with a working filter.")
         .define("enableSmokeProtection", true);
      GAS_MASK_OVERLAY_ENABLED = var0.comment("Render the first-person gas mask lens/frame HUD overlay while wearing a gas mask.")
         .define("gasMaskOverlayEnabled", true);
      GAS_MASK_OVERLAY_OPACITY = var0.comment("Opacity multiplier for the first-person gas mask overlay.")
         .defineInRange("gasMaskOverlayOpacity", 0.34, 0.0, 1.0);
      GAS_MASK_FILTER_TEXT_SCALE = var0.comment("Scale multiplier for the gas mask filter HUD text.").defineInRange("gasMaskFilterTextScale", 0.6, 0.35, 1.5);
      GAS_MASK_FILTER_TEXT_ENABLED = var0.comment("Show the gas mask filter percentage HUD text while wearing a gas mask.")
         .define("gasMaskFilterTextEnabled", true);
      var0.pop();
      var0.push("blood_effects");
      ENABLE_BLOOD_MIST = var0.comment("Spawn subtle client-side blood mist when TaCZ bullets hit living entities.").define("enableBloodMist", true);
      BLOOD_EFFECTS_ENABLED = var0.comment("Master toggle for all client-side blood mist, droplets, and splatter visuals.").define("bloodEffectsEnabled", true);
      BLOOD_PHYSICS_ENABLED = var0.comment("Enable lightweight client-side Blood Physics 2.0 droplets that fall, collide with blocks, and become decals.")
         .define("bloodPhysicsEnabled", true);
      ENABLE_WALL_SPLATTER = var0.comment("Render small fading client-side blood splatter decals on nearby surfaces behind hit targets.")
         .define("enableWallSplatter", true);
      BLOOD_MIST_INTENSITY = var0.comment("Global intensity multiplier for subtle blood mist. Keep low for restrained tactical visuals.")
         .defineInRange("bloodMistIntensity", 0.35, 0.0, 2.0);
      BLOOD_DENSITY = var0.comment("Density multiplier for client-side blood mist and droplet particles.").defineInRange("bloodDensity", 1.0, 0.0, 5.0);
      BLOOD_LIFETIME_TICKS = var0.comment("Lifetime in client ticks for Blood Physics 2.0 droplets and blood decals. 20 ticks = 1 second.")
         .defineInRange("bloodLifetimeTicks", 1200, 20, 72000);
      BLOOD_SPLATTER_CHANCE = var0.comment("Chance that a living entity bullet hit creates a small wall/floor splatter behind the target.")
         .defineInRange("bloodSplatterChance", 0.25, 0.0, 1.0);
      BLOOD_DECAL_LIFETIME_SECONDS = var0.comment("How long blood splatter decals remain visible on clients, in seconds.")
         .defineInRange("bloodDecalLifetimeSeconds", 180, 1, 1800);
      MAX_BLOOD_DECALS_PER_CHUNK = var0.comment("Maximum client-side blood splatter decals stored per chunk. Oldest decals are removed first.")
         .defineInRange("maxBloodDecalsPerChunk", 60, 0, 500);
      MAX_BLOOD_PARTICLES_PER_HIT = var0.comment("Maximum Blood Physics 2.0 droplets spawned for one hit before global rate limiting.")
         .defineInRange("maxBloodParticlesPerHit", 18, 0, 128);
      MAX_BLOOD_PARTICLES_PER_IMPACT = var0.comment("Maximum blood mist/droplet particles spawned for one impact before global rate limiting.")
         .defineInRange("maxBloodParticlesPerImpact", 48, 0, 256);
      BLOOD_TRAILS_ENABLED = var0.comment(
            "Allow badly injured nearby living entities to occasionally drop tiny client-side blood droplets while moving. Rate-limited and off by default."
         )
         .define("bloodTrailsEnabled", false);
      SODIUM_SAFE_RENDERING = var0.comment(
            "Force conservative depth-tested rendering for custom impact visuals. Helps Sodium, Iris, Embeddium, and shader compatibility."
         )
         .define("sodiumSafeRendering", true);
      var0.pop();
      var0.push("dynamic_impact_sounds");
      ENABLE_DYNAMIC_IMPACT_SOUNDS = var0.comment("Legacy setting. Vanilla material impact sound layers are no longer played by this mod.")
         .define("enableDynamicImpactSounds", false);
      ENABLE_INDOOR_REVERB = var0.comment("Add short local echo/reverb layers for impacts in enclosed indoor spaces.").define("enableIndoorReverb", true);
      ENABLE_DISTANCE_MUFFLING = var0.comment("Lower volume and pitch for distant impacts to simulate muffling.").define("enableDistanceMuffling", true);
      IMPACT_SOUND_MAX_DISTANCE = var0.comment("Maximum distance in blocks for dynamic impact sounds.").defineInRange("impactSoundMaxDistance", 96, 4, 256);
      IMPACT_SOUND_VOLUME = var0.comment("Global dynamic impact sound volume multiplier.").defineInRange("impactSoundVolume", 1.0, 0.0, 4.0);
      DYNAMIC_IMPACT_VARIATION = var0.comment("Randomize impact sound variants, pitch, volume, and rare cinematic ricochet cracks.")
         .define("dynamicImpactVariation", true);
      var0.pop();
      var0.push("gunshot_acoustics");
      ENABLE_BULLET_CRACK_ECHO = var0.comment("Legacy setting. Vanilla gunshot crack and indoor echo layers are no longer played by this mod.")
         .define("enableBulletCrackEcho", false);
      ENABLE_OUTDOOR_ECHO = var0.comment("Allow outdoor echo tails in open, urban, valley, and forest environments.").define("enableOutdoorEcho", true);
      URBAN_ECHO_INTENSITY = var0.comment("Echo intensity multiplier for dense urban/building areas.").defineInRange("urbanEchoIntensity", 1.0, 0.0, 5.0);
      INDOOR_REVERB_INTENSITY = var0.comment("Reverb intensity multiplier for indoor gunshots and sniper cracks.")
         .defineInRange("indoorReverbIntensity", 1.2, 0.0, 5.0);
      VALLEY_ECHO_INTENSITY = var0.comment("Echo intensity multiplier for open valley/mountain-like terrain.")
         .defineInRange("valleyEchoIntensity", 1.4, 0.0, 5.0);
      FOREST_ECHO_REDUCTION = var0.comment("Multiplier applied to outdoor echoes in forests to dampen high-frequency crack tails.")
         .defineInRange("forestEchoReduction", 0.65, 0.0, 1.0);
      MAX_ECHO_DISTANCE = var0.comment("Maximum distance in blocks for client-side environmental gunshot echoes.")
         .defineInRange("maxEchoDistance", 256, 16, 512);
      var0.pop();
      var0.push("suppression_effects");
      ENABLE_SUPPRESSION_BLUR = var0.comment(
            "Render a very subtle edge-only pressure vignette/blur hint for explosions and sustained nearby fire. Accessibility: set false to disable visual blur."
         )
         .define("enableSuppressionBlur", true);
      ENABLE_SUPPRESSION_RINGING = var0.comment("Play short fading tinnitus/ringing after heavy suppression, sniper cracks, or nearby explosions.")
         .define("enableSuppressionRinging", true);
      ENABLE_STRESS_EFFECTS = var0.comment("Enable subtle desaturation tint and pressure feel while under heavy fire.").define("enableStressEffects", true);
      SUPPRESSION_BLUR_STRENGTH = var0.comment("Maximum visual strength for subtle edge suppression blur. Center screen remains clear.")
         .defineInRange("suppressionBlurStrength", 0.18, 0.0, 1.0);
      SUPPRESSION_EFFECT_RADIUS = var0.comment("Radius in blocks for suppression visual/stress effects around the player.")
         .defineInRange("suppressionEffectRadius", 4.0, 0.5, 16.0);
      EAR_RINGING_DURATION_TICKS = var0.comment("Base duration in ticks for ear ringing after heavy suppression events.")
         .defineInRange("earRingingDurationTicks", 40, 1, 200);
      MAX_SUPPRESSION_EFFECTS_PER_SECOND = var0.comment("Client-side limiter for suppression visual/ringing triggers.")
         .defineInRange("maxSuppressionEffectsPerSecond", 6, 0, 64);
      var0.pop();
      var0.push("physical_debris");
      ENABLE_PHYSICAL_DEBRIS = var0.comment("Spawn short-lived client-side physical debris when doors, glass, and destructible blocks are destroyed.")
         .define("enablePhysicalDebris", true);
      DEBRIS_LIFETIME_SECONDS = var0.comment("How long physical debris remains visible before fading/despawning.")
         .defineInRange("debrisLifetimeSeconds", 25, 1, 180);
      MAX_DEBRIS_PER_CHUNK = var0.comment("Maximum physical debris pieces stored per chunk. Oldest debris is removed first.")
         .defineInRange("maxDebrisPerChunk", 120, 0, 1000);
      WOOD_DEBRIS_AMOUNT = var0.comment("Base plank/chunk debris amount for destroyed wooden blocks and doors.").defineInRange("woodDebrisAmount", 14, 0, 160);
      GLASS_DEBRIS_AMOUNT = var0.comment("Base glass chunk debris amount for destroyed glass blocks and panes.").defineInRange("glassDebrisAmount", 18, 0, 160);
      METAL_DEBRIS_AMOUNT = var0.comment("Base bent metal fragment amount for destroyed metallic blocks.").defineInRange("metalDebrisAmount", 10, 0, 160);
      CONCRETE_DEBRIS_AMOUNT = var0.comment("Base rubble fragment amount for destroyed stone/concrete blocks.")
         .defineInRange("concreteDebrisAmount", 16, 0, 160);
      var0.pop();
      var0.push("shockwave_dust");
      ENABLE_SHOCKWAVE_DUST = var0.comment(
            "Spawn client-side shockwave dust, haze, and drifting debris after indoor explosions and heavy breaching detonations."
         )
         .define("enableShockwaveDust", true);
      ENABLE_INDOOR_PRESSURE_EFFECT = var0.comment("Apply brief client-side pressure feedback near indoor explosions.")
         .define("enableIndoorPressureEffect", true);
      ENABLE_DEBRIS_FALLOFF = var0.comment("Spawn short falling dust/debris from ceilings and nearby surfaces after explosions.")
         .define("enableDebrisFalloff", true);
      SHOCKWAVE_DUST_INTENSITY = var0.comment("Global intensity multiplier for explosion shockwave dust.")
         .defineInRange("shockwaveDustIntensity", 1.0, 0.0, 5.0);
      PRESSURE_EFFECT_STRENGTH = var0.comment("Strength multiplier for indoor pressure wave camera/audio visual feedback.")
         .defineInRange("pressureEffectStrength", 0.45, 0.0, 2.0);
      DUST_LIFETIME_TICKS = var0.comment("Lifetime for shockwave dust and falling ceiling dust particles.").defineInRange("dustLifetimeTicks", 80, 4, 300);
      MAX_SHOCKWAVE_PARTICLES = var0.comment("Client-side particle budget per second for shockwave dust and debris falloff.")
         .defineInRange("maxShockwaveParticles", 180, 0, 2000);
      var0.pop();
      var0.push("burn_marks");
      ENABLE_BURN_MARKS = var0.comment("Render client-side burn/scorch decals from explosions, breaching, and heavy heat residue.")
         .define("enableBurnMarks", true);
      ENABLE_EXPLOSION_SCORCH = var0.comment("Create large dark scorch marks after explosions.").define("enableExplosionScorch", true);
      ENABLE_BREACH_SCORCH = var0.comment("Create scorch residue around breached doors, frames, locks, and destroyed blocks.")
         .define("enableBreachScorch", true);
      ENABLE_HEAT_RESIDUE = var0.comment("Allow sustained heavy fire, hot barrels, and muzzle blasts to lightly darken nearby surfaces.")
         .define("enableHeatResidue", true);
      BURN_MARK_LIFETIME_SECONDS = var0.comment("How long burn/scorch decals remain visible on clients, in seconds.")
         .defineInRange("burnMarkLifetimeSeconds", 600, 5, 7200);
      MAX_BURN_MARKS_PER_CHUNK = var0.comment("Maximum client-side burn marks stored per chunk. Oldest scorch marks are removed first.")
         .defineInRange("maxBurnMarksPerChunk", 60, 0, 500);
      BURN_MARK_OPACITY = var0.comment("Global opacity multiplier for scorch decals.").defineInRange("burnMarkOpacity", 0.65, 0.0, 1.0);
      var0.pop();
      var0.push("nightstick_flashlight");
      ENABLE_NIGHTSTICK_FLASHLIGHT = var0.comment(
            "Upgrade the TaCZ Nightstick Compact Laser attachment into a client-side tactical flashlight and laser/light combo."
         )
         .define("enableNightstickFlashlight", true);
      FLASHLIGHT_INTENSITY = var0.comment("Visual intensity multiplier for the Nightstick tactical flashlight beam.")
         .defineInRange("flashlightIntensity", 1.0, 0.0, 5.0);
      FLASHLIGHT_RANGE = var0.comment("Maximum range in blocks for the Nightstick tactical flashlight beam.").defineInRange("flashlightRange", 18, 2, 64);
      ENABLE_NIGHTSTICK_DYNAMIC_LIGHTING = var0.comment(
            "Allow the Nightstick flashlight to feed TaCZ Tactical Breaching's client-side dynamic lighting and smoke illumination."
         )
         .define("enableDynamicLighting", true);
      RENDER_VISIBLE_FLASHLIGHT_BEAM = var0.comment(
            "Render the visible yellow Nightstick flashlight cone/core/hotspot beam. Disable to keep only dynamic/world lighting."
         )
         .define("renderVisibleFlashlightBeam", false);
      ENABLE_ADVANCED_FLASHLIGHT = var0.comment("Project a soft flashlight hotspot and spill onto ray-hit surfaces. The existing world light remains active.")
         .define("enableAdvancedFlashlight", true);
      FLASHLIGHT_QUALITY = var0.comment("Projection ray budget: LOW, MEDIUM, HIGH, or ULTRA.")
         .define(
            "flashlightQuality",
            "MEDIUM",
            var0x -> var0x instanceof String var1 && Set.of("LOW", "MEDIUM", "HIGH", "ULTRA").contains(var1.toUpperCase(Locale.ROOT))
         );
      FLASHLIGHT_HOTSPOT_INTENSITY = var0.comment("Brightness of the center of the projected flashlight spot.")
         .defineInRange("flashlightHotspotIntensity", 0.36, 0.0, 1.0);
      FLASHLIGHT_SPILL_INTENSITY = var0.comment("Brightness of the soft outer flashlight spill.").defineInRange("flashlightSpillIntensity", 0.13, 0.0, 1.0);
      FLASHLIGHT_BEAM_SOFTNESS = var0.comment("Radius and falloff of projected light patches.").defineInRange("flashlightBeamSoftness", 1.0, 0.2, 2.0);
      FLASHLIGHT_COLOR_TEMPERATURE = var0.comment("Flashlight color: COOL, NEUTRAL, or WARM.")
         .define(
            "flashlightColorTemperature",
            "NEUTRAL",
            var0x -> var0x instanceof String var1 && Set.of("COOL", "NEUTRAL", "WARM").contains(var1.toUpperCase(Locale.ROOT))
         );
      FLASHLIGHT_VOLUMETRIC_INTENSITY = var0.comment("Strength of the optional beam visible in smoke; zero disables it.")
         .defineInRange("flashlightVolumetricIntensity", 0.2, 0.0, 1.0);
      var0.pop();
      var0.push("frag_grenade");
      ENABLE_FRAG_GRENADE = var0.comment("Enable the TaCZ Tactical Breaching throwable frag grenade item and entity.").define("enableFragGrenade", true);
      FRAG_GRENADE_COOLDOWN_TICKS = var0.comment("Cooldown after throwing a frag grenade, in ticks. 20 ticks = 1 second.")
         .defineInRange("fragGrenadeCooldownTicks", 40, 0, 1200);
      FRAG_THROW_POWER = var0.comment("Throw velocity for frag grenades. Higher values make grenades fly farther.")
         .defineInRange("fragThrowPower", 1.35, 0.2, 3.0);
      FRAG_FUSE_TIME_TICKS = var0.comment("Fuse time for thrown frag grenades in ticks. 20 ticks = 1 second.").defineInRange("fragFuseTimeTicks", 60, 5, 400);
      FRAG_EXPLOSION_RADIUS = var0.comment(
            "Visual and damage radius for frag grenade explosions, in blocks. Values above 6 are safety-capped for compatibility with explosion overhauls."
         )
         .defineInRange("fragExplosionRadius", 5.0, 1.0, 24.0);
      FRAG_DAMAGE = var0.comment(
            "Frag damage setting before the 1.5x entity-only boost, distance falloff and armor mitigation. Effective damage is capped at 12; explosion power and block damage are unchanged."
         )
         .defineInRange("fragDamage", 6.0, 0.0, 200.0);
      FRAG_COUNT = var0.comment(
            "Number of invisible fragment rays checked when the grenade detonates. Values above 64 are safety-capped for balanced damage and performance."
         )
         .defineInRange("fragCount", 48, 0, 512);
      ENABLE_FRAGMENT_LINE_OF_SIGHT = var0.comment("When true, blocks between fragments and targets block or reduce fragment hits.")
         .define("enableFragmentLineOfSight", true);
      ENABLE_FRAG_BLOCK_DAMAGE = var0.comment(
            "Break up to six nearby soft blocks without a vanilla explosion, including when Explosion Overhaul is installed. Existing config values are preserved."
         )
         .define("enableBlockDamage", true);
      ENABLE_FRAG_SMOKE = var0.comment("Spawn client-side smoke and lingering haze from frag detonations.").define("enableFragSmoke", true);
      ENABLE_FRAG_DEBRIS = var0.comment("Spawn client-side debris, dust, sparks, and fragments from frag detonations.").define("enableFragDebris", true);
      ENABLE_FRAG_INDOOR_PRESSURE = var0.comment("Enable stronger indoor pressure/shockwave feedback for frag detonations.")
         .define("enableIndoorPressure", true);
      ENABLE_FRAG_CEILING_DUST = var0.comment("Allow ceiling dust/falling debris after indoor frag detonations.").define("enableCeilingDust", true);
      ENABLE_FRAG_EAR_RINGING = var0.comment("Enable ear ringing/tinnitus after close frag detonations.").define("enableEarRinging", true);
      FRAG_EXPLOSION_SOUND_DISTANCE = var0.comment("Maximum client distance in blocks for layered frag explosion audio.")
         .defineInRange("fragExplosionSoundDistance", 256, 16, 512);
      ENABLE_EXPLOSION_ECHO = var0.comment("Enable distant rolling boom tails for frag explosions.").define("enableExplosionEcho", true);
      ENABLE_INDOOR_EXPLOSION_REVERB = var0.comment("Enable close indoor reverb layers for frag explosions.").define("enableIndoorExplosionReverb", true);
      var0.pop();
      var0.push("flashbang");
      ENABLE_FLASHBANG = var0.comment("Enable the TaCZ Tactical Breaching throwable tactical flashbang item and entity.").define("enableFlashbang", true);
      FLASHBANG_COOLDOWN_TICKS = var0.comment("Cooldown after throwing a flashbang grenade, in ticks. 20 ticks = 1 second.")
         .defineInRange("flashbangCooldownTicks", 40, 0, 1200);
      FLASHBANG_THROW_POWER = var0.comment("Throw velocity for flashbang grenades. Higher values make flashbangs fly farther.")
         .defineInRange("flashbangThrowPower", 1.3, 0.2, 3.0);
      FLASHBANG_FUSE_TICKS = var0.comment("Fuse time for thrown flashbang grenades in ticks. 20 ticks = 1 second.")
         .defineInRange("flashbangFuseTicks", 40, 5, 400);
      FLASHBANG_RADIUS = var0.comment("Radius in blocks for flash, tinnitus, blur, and pressure effects.").defineInRange("flashbangRadius", 12.0, 1.0, 48.0);
      FLASH_DURATION_TICKS = var0.comment("Duration of the white flash visual effect in ticks.").defineInRange("flashDurationTicks", 60, 1, 240);
      FLASHBANG_TINNITUS_DURATION_TICKS = var0.comment("Duration of close flashbang tinnitus/ringing in ticks.")
         .defineInRange("tinnitusDurationTicks", 100, 1, 400);
      FLASHBANG_BLUR_STRENGTH = var0.comment("Maximum subtle blur/vignette strength caused by flashbangs.").defineInRange("blurStrength", 0.25, 0.0, 1.0);
      ENABLE_FLASHBANG_LINE_OF_SIGHT = var0.comment(
            "When true, solid walls block flashbang blinding effects. Glass reduces the effect instead of fully blocking it."
         )
         .define("enableLineOfSightCheck", true);
      ENABLE_FLASHBANG_INDOOR_REVERB = var0.comment("Enable stronger indoor flashbang detonation reverb and pressure feeling.")
         .define("enableIndoorReverb", true);
      var0.pop();
      var0.push("handcuffs");
      HANDCUFFS_ENABLED = var0.comment("Enable the multiplayer-safe handcuffs restraint system.").define("handcuffsEnabled", true);
      ALLOW_HANDCUFF_PLAYERS = var0.comment("Allow players to restrain other players with handcuffs.").define("allowHandcuffPlayers", true);
      ALLOW_HANDCUFF_VILLAGERS = var0.comment("Allow players to restrain villagers with handcuffs.").define("allowHandcuffVillagers", true);
      RESTRAINED_SPEED_MULTIPLIER = var0.comment("Movement speed multiplier applied to restrained players.")
         .defineInRange("restrainedSpeedMultiplier", 0.2, 0.0, 1.0);
      BLOCK_INVENTORY_INTERACTION = var0.comment("Block restrained players from using inventories and item interactions.")
         .define("blockInventoryInteraction", true);
      BLOCK_CHEST_INTERACTION = var0.comment("Block restrained players from opening chests and container blocks.").define("blockChestInteraction", true);
      BLOCK_DOOR_INTERACTION = var0.comment("Block restrained players from using doors, buttons, levers, trapdoors, gates, and similar controls.")
         .define("blockDoorInteraction", true);
      REQUIRE_KEY_TO_UNLOCK = var0.comment("Require a Handcuff Key item to release restrained players or villagers.").define("requireKeyToUnlock", true);
      OPERATORS_CAN_FORCE_UNLOCK = var0.comment("Allow operators to force unlock restrained entities without a key.").define("operatorsCanForceUnlock", true);
      var0.pop();
      var0.push("distant_gunshots");
      ENABLE_DISTANT_GUNSHOTS = var0.comment("Enable event-driven distant TaCZ gunshot audio beyond normal Minecraft sound range.")
         .define("enableDistantGunshots", true);
      DISTANT_NORMAL_RANGE = var0.comment("Distance in blocks where normal TaCZ gun sounds are used and no extra distant sound packet is sent.")
         .defineInRange("normalRange", 300, 0, 10000);
      MIN_DISTANT_GUNSHOT_DISTANCE = var0.comment(
            "Minimum shooter-to-listener distance in blocks before sending packet-based distant gunshot audio. Keep this equal to normalRange for normal gameplay."
         )
         .defineInRange("minDistantGunshotDistance", 300, 0, 10000);
      DISTANT_RANGE = var0.comment("Distance in blocks for quieter nearby distant gunshot pops.").defineInRange("distantRange", 1000, 32, 12000);
      DISTANT_FAR_RANGE = var0.comment("Distance in blocks for dedicated far pop sounds with small randomized delay.")
         .defineInRange("farRange", 3000, 64, 16000);
      DISTANT_EXTREME_RANGE = var0.comment("Distance in blocks for very distant echo sounds with heavier delay and skip chance.")
         .defineInRange("extremeRange", 7000, 128, 32000);
      MAX_DISTANT_GUNSHOT_DISTANCE = var0.comment("Maximum shooter-to-listener distance in blocks for packet-based distant gunshot audio.")
         .defineInRange("maxDistantGunshotDistance", 7000, 128, 32000);
      DISTANT_GUNSHOT_VOLUME = var0.comment("Global volume multiplier for all distant gunshot sounds.").defineInRange("distantGunshotVolume", 1.0, 0.0, 4.0);
      ENABLE_SOUND_DELAY = var0.comment("Delay distant gunshot playback by distance / 343.0 to simulate speed of sound.").define("enableSoundDelay", true);
      SUPPRESSOR_DISTANCE_MULTIPLIER = var0.comment(
            "Multiplier applied to maximum distant gunshot range and volume for suppressed weapons. 0 disables distant gunshot packets for suppressed weapons."
         )
         .defineInRange("suppressorDistanceMultiplier", 0.0, 0.0, 1.0);
      ENABLE_BATTLE_DETECTION = var0.comment("Track shot bursts per chunk so far players can hear occasional active firefight bursts.")
         .define("enableBattleDetection", true);
      BATTLE_THRESHOLD_SHOTS = var0.comment("Shots in the battle window needed to mark a chunk as an active firefight.")
         .defineInRange("battleThresholdShots", 10, 1, 200);
      BATTLE_WINDOW_SECONDS = var0.comment("Time window in seconds for active firefight detection.").defineInRange("battleWindowSeconds", 5, 1, 60);
      DISTANT_VOLUME_MULTIPLIER = var0.comment("Volume multiplier for 300-1000 block distant gunshots.")
         .defineInRange("distantVolumeMultiplier", 0.5, 0.0, 4.0);
      FAR_VOLUME_MULTIPLIER = var0.comment("Volume multiplier for 1000-3000 block distant gunshots.").defineInRange("farVolumeMultiplier", 0.25, 0.0, 4.0);
      EXTREME_VOLUME_MULTIPLIER = var0.comment("Volume multiplier for 3000-7000 block distant echoes.").defineInRange("extremeVolumeMultiplier", 0.1, 0.0, 4.0);
      ENABLE_RANDOM_ECHOES = var0.comment("Enable randomized delays, occasional skip chance, and battle burst variation.").define("enableRandomEchoes", true);
      MAX_DISTANT_GUNSHOT_SOUNDS_PER_SECOND = var0.comment(
            "Maximum distant gunshot sounds sent/played per player per second. Higher values let automatic fire overlap more naturally at range."
         )
         .defineInRange("maxSoundsPerSecond", 18, 0, 64);
      USE_VANILLA_SOUNDS_FALLBACK = var0.comment("Compatibility flag only. Must remain false: distant gunshots never fall back to Minecraft vanilla sounds.")
         .define("useVanillaSoundsFallback", false);
      DISTANT_GUNSHOT_DEBUG_LOGGING = var0.comment(
            "Log distant gunshot dispatch details for troubleshooting. Can also be toggled with /taczbreach distantgunshots debug."
         )
         .define("debugDistantGunshots", true);
      var0.pop();
      var0.push("weapon_jamming");
      ENABLE_WEAPON_JAMMING = var0.comment("Allow TaCZ firearms to malfunction and jam during combat.").define("enableWeaponJamming", true);
      ENABLE_WEAPON_CONDITION = var0.comment("Track per-weapon condition from 0-100% on the gun item NBT.").define("enableWeaponCondition", true);
      ENABLE_RAIN_JAMS = var0.comment("Increase jam chance and condition wear when firing in rain.").define("enableRainJams", true);
      ENABLE_RAPID_FIRE_JAMS = var0.comment("Increase jam chance and condition wear after heavy rapid fire.").define("enableRapidFireJams", true);
      JAM_CLEAR_TIME_SECONDS = var0.comment("Seconds the clear malfunction key must be held to clear a jam.")
         .defineInRange("jamClearTimeSeconds", 2.0, 0.1, 10.0);
      SHOW_JAM_HUD = var0.comment("Show a small client-side jam/condition HUD hint.").define("showJamHUD", true);
      SHOW_WEAPON_CONDITION_HUD = var0.comment(
            "Show the client-side 'Weapon Condition: x%' HUD text while holding worn weapons. Jam warnings still use showJamHUD."
         )
         .define("showWeaponConditionHud", true);
      var0.pop();
      var0.push("superb_warfare");
      SUPERB_WARFARE_SUPPORT = var0.define("superbWarfareSupport", true);
      SUPERB_WARFARE_DOORS = var0.define("superbWarfareDoorBreaching", true);
      SUPERB_WARFARE_TRAPDOORS = var0.define("superbWarfareTrapdoorBreaching", true);
      SUPERB_WARFARE_GLASS = var0.define("superbWarfareGlassDamage", true);
      SUPERB_WARFARE_IMPACTS = var0.define("superbWarfareImpactEffects", true);
      SUPERB_WARFARE_EXPLOSIVES = var0.define("superbWarfareExplosiveBreaching", true);
      SUPERB_WARFARE_DAMAGE_MULTIPLIER = var0.defineInRange("superbWarfareBreachingDamageMultiplier", 1.0, 0.0, 100.0);
      var0.pop();
      SPEC = var0.build();
   }
}
