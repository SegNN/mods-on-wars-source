package com.raiiiden.warborn.common.event;

import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "fracturepoint"
)
public class ArmorPlateCapabilityHandler {
   @SubscribeEvent
   public static void attachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
      ItemStack stack = (ItemStack)event.getObject();
      if (stack.getItem() instanceof ArmorItem armor && armor.getType() == Type.CHESTPLATE) {
         event.addCapability(new ResourceLocation("fracturepoint", "plate_holder"), new PlateHolderProvider(stack));
      }
   }
}
