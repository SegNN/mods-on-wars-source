package dev.fieldlens;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("bodycam_experimental")
public class BodycamExperimental {
    public BodycamExperimental() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> BodycamExperimental.Client::init);
    }

    private static class Client {
        static void init() {
            FieldLens.initialize();
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ComputeFovModifierEvent e) -> {
                if (FieldLens.active() && e.getPlayer() == Minecraft.getInstance().player) {
                    e.setNewFovModifier(1.0F);
                }
            });
            FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterKeyMappingsEvent e) -> e.register(FieldLens.openKey()));
            FMLJavaModLoadingContext.get()
                .getModEventBus()
                .addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener)manager -> RendererReload.finish()));
        }
    }
}
