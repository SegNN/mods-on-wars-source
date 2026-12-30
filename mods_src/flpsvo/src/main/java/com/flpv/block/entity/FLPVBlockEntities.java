package com.flpv.block.entity;

import com.flpv.block.FLPVBlocks;
import com.flpv.siren.SirenBlockEntity;
import com.flpv.weed.WeedGeoBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVBlockEntities {
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "flpv");
   public static final RegistryObject<BlockEntityType<SpeakerBlockEntity>> SPEAKER = BLOCK_ENTITIES.register(
      "speaker", () -> Builder.of(SpeakerBlockEntity::new, new Block[]{(Block)FLPVBlocks.SPEAKER.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<MainTentBlockEntity>> MAIN_TENT = BLOCK_ENTITIES.register(
      "main_tent", () -> Builder.of(MainTentBlockEntity::new, new Block[]{(Block)FLPVBlocks.MAIN_TENT.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<GarageTerminalBlockEntity>> GARAGE_TERMINAL = BLOCK_ENTITIES.register(
      "garageterminal", () -> Builder.of(GarageTerminalBlockEntity::new, new Block[]{(Block)FLPVBlocks.GARAGE_TERMINAL.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<WeedGeoBlockEntity>> WEED_GEO = BLOCK_ENTITIES.register(
      "weed_geo",
      () -> Builder.of(WeedGeoBlockEntity::new, new Block[]{(Block)FLPVBlocks.WEED_POT.get(), (Block)FLPVBlocks.WEED_TABLE.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<SirenBlockEntity>> SIREN = BLOCK_ENTITIES.register(
      "s40_siren", () -> Builder.of(SirenBlockEntity::new, new Block[]{(Block)FLPVBlocks.S40_SIREN.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<LatheBlockEntity>> LATHE = BLOCK_ENTITIES.register(
      "factory_lathe", () -> Builder.of(LatheBlockEntity::new, new Block[]{(Block)FLPVBlocks.FACTORY_LATHE.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<SawBlockEntity>> SAW = BLOCK_ENTITIES.register(
      "sawmill_saw", () -> Builder.of(SawBlockEntity::new, new Block[]{(Block)FLPVBlocks.SAWMILL_SAW.get()}).build(null)
   );

   public static void register(IEventBus var0) {
      BLOCK_ENTITIES.register(var0);
   }
}
