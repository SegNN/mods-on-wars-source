package com.raiiiden.ragdollifiedpc.client;

import com.raiiiden.ragdollifiedpc.client.screen.CorpseScreen;
import com.raiiiden.ragdollifiedpc.entity.ModEntities;
import com.raiiiden.ragdollifiedpc.item.ModItems;
import com.raiiiden.ragdollifiedpc.menu.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
    modid = "ragdollifiedpc",
    bus = Bus.MOD,
    value = {Dist.CLIENT}
)
public final class CorpseClientModEvents {
    private CorpseClientModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterRenderers event) {
        event.registerEntityRenderer((EntityType)ModEntities.CORPSE.get(), CorpseRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register((MenuType)ModMenus.CORPSE.get(), CorpseScreen::new);
            ItemProperties.register((Item)ModItems.CORPSE_COMPASS.get(), new ResourceLocation("angle"), new CorpseCompassAngle());
            CorpseClientBridge.register();
        });
    }
}
