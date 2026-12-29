package store.frontpolemc.farsight;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("fpfarsight")
public final class FpFarSight {
    public FpFarSight() {
        ServerFarSight.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init();
        }
    }

    private static final class ClientInit {
        static void init() {
            ClientFarPlayers.init();
        }
    }
}
