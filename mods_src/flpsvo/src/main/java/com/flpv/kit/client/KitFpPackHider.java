package com.flpv.kit.client;

import com.flpv.kit.KitFp;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import software.bernie.geckolib.event.GeoRenderEvent.Armor.Pre;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KitFpPackHider {
   private KitFpPackHider() {
   }

   @SubscribeEvent
   public static void armor(Pre var0) {
      if (var0.getItemStack() != null && KitFp.carriesPack(var0.getItemStack().getItem())) {
         var0.getModel().getBone("rukzak2").ifPresent(var0x -> var0x.setHidden(true));
      }
   }
}
