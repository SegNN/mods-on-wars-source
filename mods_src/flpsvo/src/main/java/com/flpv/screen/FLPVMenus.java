package com.flpv.screen;

import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVMenus {
   public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "flpv");
   public static final RegistryObject<MenuType<SpeakerScreenHandler>> SPEAKER = MENU_TYPES.register(
      "speaker", () -> IForgeMenuType.create((var0, var1, var2) -> new SpeakerScreenHandler(var0, var1))
   );
   public static final RegistryObject<MenuType<ReforgerInventoryMenu>> REFORGER_INVENTORY = MENU_TYPES.register(
      "reforger_inventory", () -> IForgeMenuType.create(ReforgerInventoryMenu::new)
   );

   public static void register(IEventBus var0) {
      MENU_TYPES.register(var0);
   }
}
