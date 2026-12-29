package ru.liko.tacz_mechanics;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import org.slf4j.Logger;
import ru.liko.tacz_mechanics.network.ModNetworking;

@Mod("tacz_mechanics")
public class TaczMechanics {
    public static final String MODID = "tacz_mechanics";
    private static final Logger LOGGER = LogUtils.getLogger();

    public TaczMechanics() {
        ModLoadingContext.get().registerConfig(Type.CLIENT, Config.CLIENT_SPEC);
        ModLoadingContext.get().registerConfig(Type.SERVER, Config.SERVER_SPEC);
        ModNetworking.init();
        LOGGER.info("TaCZ Mechanics initialized");
    }
}
