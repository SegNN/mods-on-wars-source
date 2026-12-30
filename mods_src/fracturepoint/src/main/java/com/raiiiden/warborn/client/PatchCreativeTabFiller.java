package com.raiiiden.warborn.client;

import com.raiiiden.warborn.client.patch.PatchClientData;
import com.raiiiden.warborn.common.init.ModItemRegistry;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.patch.PatchItemHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class PatchCreativeTabFiller {
   private PatchCreativeTabFiller() {
   }

   @SubscribeEvent
   public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey().equals(ModItemRegistry.WARBORN_TAB.getId())) {
         if (PatchClientData.isCatalogReady()) {
            for (PatchCatalogPacket.PatchEntry entry : PatchClientData.getAllPatches()) {
               ItemStack stack = PatchItemHelper.createPatchStack(entry.id());
               event.accept(stack);
            }
         }
      }
   }
}
