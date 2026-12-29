package dev.mcsrts;

import dev.mcsrts.block.ModBlocks;
import dev.mcsrts.net.RtsNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(McsRts.MOD_ID)
public final class McsRts {
    public static final String MOD_ID = "mcsrts";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public McsRts() {
        RtsNetwork.register();
        ModBlocks.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
