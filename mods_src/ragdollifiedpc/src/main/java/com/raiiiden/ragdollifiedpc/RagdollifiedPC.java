package com.raiiiden.ragdollifiedpc;

import com.mojang.logging.LogUtils;
import com.raiiiden.ragdollifiedpc.command.RetrieveCorpseCommand;
import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import com.raiiiden.ragdollifiedpc.entity.ModEntities;
import com.raiiiden.ragdollifiedpc.item.ModItems;
import com.raiiiden.ragdollifiedpc.menu.ModMenus;
import com.raiiiden.ragdollifiedpc.network.CorpseConfigPacket;
import com.raiiiden.ragdollifiedpc.network.CorpseNetwork;
import com.raiiiden.ragdollifiedpc.server.CorpseImpulseTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent.Loading;
import net.minecraftforge.fml.event.config.ModConfigEvent.Reloading;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

@Mod("ragdollifiedpc")
public final class RagdollifiedPC {
    public static final String MODID = "ragdollifiedpc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RagdollifiedPC() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        MinecraftForge.EVENT_BUS.register(this);
        ModEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        CorpseConfig.register();
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onConfigLoad);
        modEventBus.addListener(this::onConfigReload);
    }

    private void onConfigLoad(Loading event) {
        if (event.getConfig().getSpec() == CorpseConfig.SPEC) {
            CorpseConfig.onLocalReload();
        }
    }

    private void onConfigReload(Reloading event) {
        if (event.getConfig().getSpec() == CorpseConfig.SPEC) {
            CorpseConfig.onLocalReload();
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(() -> CorpseConfigPacket.broadcast(server));
            }
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CorpseNetwork.register();
            CorpseImpulseTracker.register();
        });
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CorpseConfigPacket.sendTo(player);
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        RetrieveCorpseCommand.register(event.getDispatcher());
    }
}
