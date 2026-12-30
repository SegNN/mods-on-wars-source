package com.flpv.inbound.registry;

import com.flpv.inbound.Inbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class ModTags {
   public static final TagKey<Block> PASSABLE = block("passable");
   public static final TagKey<Block> SHATTERS = block("shatters");
   public static final TagKey<Block> NUKE_GROUND = block("nuke_ground");
   public static final TagKey<Block> NUKE_FRAGILE = block("nuke_fragile");
   public static final TagKey<Block> NUKE_PLANTS = block("nuke_plants");
   public static final TagKey<Block> NUKE_LIGHT = block("nuke_light");
   public static final TagKey<Block> NUKE_MASONRY = block("nuke_masonry");
   public static final TagKey<Block> NUKE_CHARS = block("nuke_chars");
   public static final TagKey<Block> NUKE_SOOTS = block("nuke_soots");
   public static final TagKey<Block> PULSE_LEAVES = block("pulse_leaves");
   public static final TagKey<Block> PULSE_PAPER = block("pulse_paper");
   public static final TagKey<Block> PULSE_GRASS = block("pulse_grass");
   public static final TagKey<Block> PULSE_FABRIC = block("pulse_fabric");
   public static final TagKey<Biome> NUKE_KEEPS_BIOME = TagKey.create(Registries.BIOME, Inbound.id("nuke_keeps_biome"));
   public static final TagKey<EntityType<?>> AIM_IGNORE = TagKey.create(Registries.ENTITY_TYPE, Inbound.id("aim_ignore"));

   private ModTags() {
   }

   private static TagKey<Block> block(String var0) {
      return TagKey.create(Registries.BLOCK, Inbound.id(var0));
   }
}
