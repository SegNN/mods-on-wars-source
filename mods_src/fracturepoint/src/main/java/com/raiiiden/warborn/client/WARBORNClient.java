package com.raiiiden.warborn.client;

import com.raiiiden.warborn.client.screen.BackpackScreen;
import com.raiiiden.warborn.common.init.MenuTypeInit;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class WARBORNClient {
   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         if (MenuTypeInit.BACKPACK_MENU.isPresent()) {
            MenuScreens.register((MenuType)MenuTypeInit.BACKPACK_MENU.get(), BackpackScreen::new);
         }
      });
   }
}
