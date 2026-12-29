package dev.mcsrts.block;

import dev.mcsrts.McsRts;
import dev.mcsrts.TeamColor;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, McsRts.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, McsRts.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, McsRts.MOD_ID);

    public static final RegistryObject<Block> SANDBAGS = BLOCKS.register(
            "sandbags",
            () -> new SandbagsBlock(Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.SAND)
                    .noOcclusion()));

    public static final RegistryObject<Block> BARBED_WIRE = BLOCKS.register(
            "barbed_wire",
            () -> new BarbedWireBlock(Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.0F)
                    .sound(SoundType.CHAIN)
                    .noOcclusion()
                    .noCollission()));

    public static final RegistryObject<Block> MEDPOST = BLOCKS.register(
            "medpost",
            () -> new MedpostBlock(Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> AMMO_CRATE = BLOCKS.register(
            "ammo_crate",
            () -> new AmmoCrateBlock(Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<BlockEntityType<MedpostBlockEntity>> MEDPOST_BE = BLOCK_ENTITIES.register(
            "medpost",
            () -> BlockEntityType.Builder.of(MedpostBlockEntity::new, MEDPOST.get()).build(null));

    public static final RegistryObject<Block> CAPTURE_POINT = BLOCKS.register(
            "capture_point",
            () -> new CapturePointBlock(Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F, 1200.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noCollission()));

    public static final RegistryObject<Block> SPAWN_BLUE = BLOCKS.register(
            "spawn_blue",
            () -> new SpawnPadBlock(
                    TeamColor.BLUE,
                    Properties.of()
                            .mapColor(MapColor.COLOR_BLUE)
                            .strength(1.5F, 1200.0F)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .noCollission()));

    public static final RegistryObject<Block> SPAWN_RED = BLOCKS.register(
            "spawn_red",
            () -> new SpawnPadBlock(
                    TeamColor.RED,
                    Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(1.5F, 1200.0F)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .noCollission()));

    private static final List<RegistryObject<Item>> CREATIVE_ITEMS =
            List.of(blockItem(CAPTURE_POINT), blockItem(SPAWN_BLUE), blockItem(SPAWN_RED));

    private ModBlocks() {
    }

    private static RegistryObject<Item> blockItem(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                CREATIVE_ITEMS.forEach(event::accept);
            }
        });
    }
}
