package com.raiiiden.taczadditions.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "taczadditions");
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "taczadditions");
    public static final RegistryObject<Item> EXAMPLE_ITEM = ITEMS.register("example_item", () -> new Item(new Properties()));
    public static final RegistryObject<ArmorItem> EXAMPLE_HELMET = ITEMS.register(
        "example_helmet", () -> new ArmorItem(ArmorMaterials.IRON, Type.HELMET, new Properties())
    );
    public static final RegistryObject<ArmorItem> EXAMPLE_CHESTPLATE = ITEMS.register(
        "example_chestplate", () -> new ArmorItem(ArmorMaterials.IRON, Type.CHESTPLATE, new Properties())
    );
    public static final RegistryObject<CreativeModeTab> TACZADDITIONS_TAB = CREATIVE_MODE_TABS.register(
        "taczadditions_tab",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("creativetab.taczadditions_tab"))
            .icon(() -> new ItemStack((ItemLike)EXAMPLE_ITEM.get()))
            .displayItems((enabledFeatures, entries) -> {
                entries.accept((ItemLike)EXAMPLE_ITEM.get());
                entries.accept((ItemLike)EXAMPLE_HELMET.get());
                entries.accept((ItemLike)EXAMPLE_CHESTPLATE.get());
            })
            .build()
    );
}
