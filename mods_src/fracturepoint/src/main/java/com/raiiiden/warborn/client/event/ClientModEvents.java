package com.raiiiden.warborn.client.event;

import com.raiiiden.warborn.client.patch.ArmorStandPatchRenderLayer;
import com.raiiiden.warborn.client.patch.PatchRenderLayer;
import com.raiiiden.warborn.client.renderer.layer.WarbornCuriosLayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ClientModEvents {
   @SubscribeEvent
   public static void registerEntityLayers(AddLayers event) {
      if (event != null) {
         for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
               playerRenderer.addLayer(new WarbornCuriosLayer(playerRenderer));
               playerRenderer.addLayer(new PatchRenderLayer(playerRenderer));
            }
         }

         if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer armorStandRenderer) {
            armorStandRenderer.addLayer(new ArmorStandPatchRenderLayer(armorStandRenderer));
         }
      }
   }
}
