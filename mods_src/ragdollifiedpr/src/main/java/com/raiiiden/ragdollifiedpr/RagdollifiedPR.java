package com.raiiiden.ragdollifiedpr;

import com.mojang.logging.LogUtils;
import com.raiiiden.ragdollifiedpr.compat.TaczClientCompat;
import com.raiiiden.ragdollifiedpr.compat.TaczCompat;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import com.raiiiden.ragdollifiedpr.sound.ModSounds;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("ragdollifiedpr")
public final class RagdollifiedPR {
    public static final String MODID = "ragdollifiedpr";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final String TACZ_MODID = "tacz";

    public RagdollifiedPR() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        MinecraftForge.EVENT_BUS.register(DownedManager.class);
        ReviveConfig.register();
        ModSounds.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(DownedNetwork::register);
        registerTaczCompat();
    }

    private static void registerTaczCompat() {
        if (ModList.get().isLoaded("tacz")) {
            TaczCompat.register();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> TaczClientCompat::register);
            LOGGER.info("TaCZ detected: gun actions will respect the downed state.");
        }
    }
}
