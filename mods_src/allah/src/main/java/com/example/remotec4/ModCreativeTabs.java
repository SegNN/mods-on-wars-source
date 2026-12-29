package com.example.remotec4;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "allah");
    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register(
        "main",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("creativetab.allah.main"))
            .icon(() -> ((Item)AllahMod.TAB_ICON.get()).getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept((ItemLike)AllahMod.C4_ITEM.get());
                output.accept((ItemLike)AllahMod.NOKIA_DETONATOR.get());
                output.accept((ItemLike)AllahMod.ARMOR_SMERTNIKA.get());
            })
            .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
