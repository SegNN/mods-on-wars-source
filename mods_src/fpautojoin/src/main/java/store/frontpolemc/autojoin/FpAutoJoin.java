package store.frontpolemc.autojoin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod("fpautojoin")
public final class FpAutoJoin {
    static final Logger LOG = LoggerFactory.getLogger("fpautojoin");
    static final int STABLE_TICKS = 100;
    private final String address = System.getProperty("frontpole.autojoin", "").trim();
    private int stableTicks;
    private boolean done;

    public FpAutoJoin() {
        if (FMLEnvironment.dist == Dist.CLIENT && !this.address.isEmpty()) {
            if (!ServerAddress.isValidAddress(this.address)) {
                LOG.warn("frontpole.autojoin: invalid address, auto-join disabled");
            } else {
                MinecraftForge.EVENT_BUS.addListener(this::onClientTick);
                LOG.info("will join {} once the game has finished loading", this.address);
            }
        }
    }

    private void onClientTick(ClientTickEvent event) {
        if (!this.done && event.phase == Phase.END) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null) {
                this.done = true;
            } else {
                boolean onTitleScreen = minecraft.getOverlay() == null && minecraft.screen instanceof TitleScreen;
                this.stableTicks = onTitleScreen ? this.stableTicks + 1 : 0;
                if (this.stableTicks >= STABLE_TICKS) {
                    this.done = true;
                    LOG.info("loading finished, joining {}", this.address);
                    ConnectScreen.startConnecting(
                        minecraft.screen,
                        minecraft,
                        ServerAddress.parseString(this.address),
                        new ServerData("FrontPole", this.address, false),
                        false
                    );
                }
            }
        }
    }
}
