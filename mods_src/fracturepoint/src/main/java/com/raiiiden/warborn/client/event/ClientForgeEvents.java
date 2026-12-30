package com.raiiiden.warborn.client.event;

import com.raiiiden.warborn.client.patch.PatchClientData;
import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.patch.PatchAttachment;
import com.raiiiden.warborn.common.util.PlateTooltip;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class ClientForgeEvents {
   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent e) {
      if (ArmorPlateItem.isPlateCompatible(e.getItemStack())) {
         PlateTooltip.addChestplate(e.getToolTip(), e.getItemStack());
      }

      if (e.getItemStack().getItem() instanceof WBArmorItem) {
         PatchAttachment.addTooltip(e.getItemStack(), e.getToolTip());
      }
   }

   @SubscribeEvent
   public static void onClientLogout(LoggingOut event) {
      PatchClientData.clear();
   }
}
