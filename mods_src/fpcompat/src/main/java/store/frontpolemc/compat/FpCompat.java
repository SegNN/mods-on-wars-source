package store.frontpolemc.compat;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("fpcompat")
public final class FpCompat {
    public FpCompat() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            KeybindCompat.init();
        }
    }
}
