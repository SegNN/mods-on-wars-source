package store.frontpolemc.servers;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("fpservers")
public final class FpServers {
    public static final String MOD_ID = "fpservers";

    public FpServers() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientHooks::onLoadComplete);
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onScreenOpening);
            if (ClientHooks.SELFTEST) {
                MinecraftForge.EVENT_BUS.addListener(ClientHooks::onScreenInit);
                MinecraftForge.EVENT_BUS.addListener(ClientHooks::onClientTick);
            }
        }
    }
}
