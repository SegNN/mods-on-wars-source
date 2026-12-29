package ru.liko.tacz_mechanics.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import ru.liko.tacz_mechanics.client.freeaim.FreeAimHandler;
import ru.liko.tacz_mechanics.client.sound.SoundFilterRegistry;
import ru.liko.tacz_mechanics.client.suppression.SuppressionHandler;

@EventBusSubscriber(
    modid = "tacz_mechanics",
    value = {Dist.CLIENT}
)
public class ClientEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            SoundFilterRegistry.tick();
            FreeAimHandler.getInstance().tick();
            SuppressionHandler.tick();
        }
    }
}
