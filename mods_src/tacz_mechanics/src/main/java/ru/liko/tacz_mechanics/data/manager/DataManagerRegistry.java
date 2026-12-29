package ru.liko.tacz_mechanics.data.manager;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;
import ru.liko.tacz_mechanics.data.distant_fire.DistantFireSoundManager;
import ru.liko.tacz_mechanics.data.whizz.WhizzSoundManager;

@EventBusSubscriber(
    modid = "tacz_mechanics"
)
public class DataManagerRegistry {
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(BulletSoundsManager.INSTANCE);
        event.addListener(BulletParticlesManager.INSTANCE);
        event.addListener(BulletInteractionsManager.INSTANCE);
        event.addListener(DistantFireManager.INSTANCE);
        event.addListener(DistantFireSoundManager.INSTANCE);
        event.addListener(WhizzSoundManager.INSTANCE);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                for (ServerLevel level : server.getAllLevels()) {
                    BulletParticlesManager.INSTANCE.onLevelTick(level);
                    DistantFireManager.INSTANCE.onServerTick(level);
                }
            }
        }
    }
}
