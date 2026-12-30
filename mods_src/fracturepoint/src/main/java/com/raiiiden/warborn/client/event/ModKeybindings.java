package com.raiiiden.warborn.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ModKeybindings {
   public static final KeyMapping TOGGLE_HELMET_TOP = new KeyMapping("key.warborn.toggle_helmet_top", 72, "key.categories.warborn");
   public static final KeyMapping OPEN_BACKPACK = new KeyMapping("key.warborn.open_backpack", 66, "key.categories.warborn");
   public static final KeyMapping TOGGLE_SPECIAL_VISION = new KeyMapping("key.warborn.toggle_special_vision", 78, "key.categories.warborn");
   public static final KeyMapping REMOVE_PLATE_MENU = new KeyMapping("key.warborn.remove_plate_menu", 85, "key.categories.warborn");

   @SubscribeEvent
   public static void register(RegisterKeyMappingsEvent event) {
      event.register(OPEN_BACKPACK);
      event.register(TOGGLE_SPECIAL_VISION);
      event.register(TOGGLE_HELMET_TOP);
   }
}
