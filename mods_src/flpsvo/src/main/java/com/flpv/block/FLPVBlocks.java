package com.flpv.block;

import com.flpv.siren.SirenBlock;
import com.flpv.siren.SirenPanelBlock;
import com.flpv.weed.WeedPotBlock;
import com.flpv.weed.WeedTableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVBlocks {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "flpv");
   public static final RegistryObject<Block> SHORT_DRY_GRASS = BLOCKS.register("short_dry_grass", () -> new DryGrassBlock(false, dryGrass()));
   public static final RegistryObject<Block> TALL_DRY_GRASS = BLOCKS.register("tall_dry_grass", () -> new DryGrassBlock(true, dryGrass()));
   public static final RegistryObject<Block> SPEAKER = BLOCKS.register(
      "speaker", () -> new SpeakerBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(0.8F))
   );
   public static final RegistryObject<Block> MAIN_TENT = BLOCKS.register(
      "main_tent",
      () -> new MainTentBlock(Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.WOOL).noOcclusion().strength(-1.0F, 3600000.0F))
   );
   public static final RegistryObject<Block> GARAGE_TERMINAL = BLOCKS.register(
      "garageterminal",
      () -> new GarageTerminalBlock(Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).noOcclusion().strength(-1.0F, 3600000.0F))
   );
   public static final RegistryObject<Block> TRENCH_DIRT = BLOCKS.register(
      "trench_dirt", () -> new TrenchDirtBlock(Properties.of().mapColor(MapColor.DIRT).sound(SoundType.GRAVEL).strength(0.5F))
   );
   public static final RegistryObject<Block> BUILD_COLLISION = BLOCKS.register(
      "build_collision", () -> new StructureCollisionBlock(Properties.of().mapColor(MapColor.NONE).noOcclusion().strength(-1.0F, 3600000.0F))
   );
   public static final RegistryObject<Block> WEED_POT = BLOCKS.register(
      "weed_pot", () -> new WeedPotBlock(Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.DECORATED_POT).noOcclusion().strength(0.5F))
   );
   public static final RegistryObject<Block> WEED_TABLE = BLOCKS.register(
      "weed_table", () -> new WeedTableBlock(Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).noOcclusion().strength(1.5F))
   );
   public static final RegistryObject<SirenBlock> S40_SIREN = BLOCKS.register(
      "s40_siren",
      () -> new SirenBlock(Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion())
   );
   public static final RegistryObject<SirenPanelBlock> SIREN_PANEL = BLOCKS.register(
      "siren_panel",
      () -> new SirenPanelBlock(Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops())
   );
   public static final RegistryObject<WardrobeBlock> WARDROBE = BLOCKS.register(
      "wardrobe",
      () -> new WardrobeBlock(Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL).noOcclusion().strength(-1.0F, 3600000.0F))
   );
   public static final RegistryObject<LatheBlock> FACTORY_LATHE = BLOCKS.register(
      "factory_lathe",
      () -> new LatheBlock(
         Properties.of()
            .mapColor(MapColor.METAL)
            .sound(SoundType.METAL)
            .noOcclusion()
            .lightLevel(var0 -> var0.getValue(LatheBlock.PART) == 1 && var0.getValue(LatheBlock.WORK) != 0 ? 7 : 0)
            .isSuffocating((var0, var1, var2) -> false)
            .isViewBlocking((var0, var1, var2) -> false)
            .isValidSpawn((var0, var1, var2, var3) -> false)
            .pushReaction(PushReaction.BLOCK)
            .strength(-1.0F, 3600000.0F)
      )
   );
   public static final RegistryObject<SawBlock> SAWMILL_SAW = BLOCKS.register(
      "sawmill_saw",
      () -> new SawBlock(
         Properties.of()
            .mapColor(MapColor.METAL)
            .sound(SoundType.METAL)
            .noOcclusion()
            .isSuffocating((var0, var1, var2) -> false)
            .isViewBlocking((var0, var1, var2) -> false)
            .isValidSpawn((var0, var1, var2, var3) -> false)
            .pushReaction(PushReaction.BLOCK)
            .strength(-1.0F, 3600000.0F)
      )
   );

   private static Properties dryGrass() {
      return Properties.of()
         .mapColor(MapColor.SAND)
         .replaceable()
         .noCollission()
         .instabreak()
         .sound(SoundType.GRASS)
         .offsetType(OffsetType.XYZ)
         .ignitedByLava()
         .pushReaction(PushReaction.DESTROY);
   }

   public static void register(IEventBus var0) {
      BLOCKS.register(var0);
   }
}
