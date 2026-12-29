package com.irondrone.registry;

import com.irondrone.menu.StoreMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(Registries.MENU, "irondrone");
    public static final DeferredHolder<MenuType<?>, MenuType<StoreMenu>> STORE = REGISTRY.register(
        "store", () -> new MenuType(StoreMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );

    private ModMenus() {
    }
}
