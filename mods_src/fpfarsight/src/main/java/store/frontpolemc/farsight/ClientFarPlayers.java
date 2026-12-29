package store.frontpolemc.farsight;

import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;

public final class ClientFarPlayers {
    private static volatile boolean enabled = true;
    private static volatile int renderRange = 384;
    private static long drawnCount;
    private static long movedCount;
    private static long lastLogAt;

    private ClientFarPlayers() {
    }

    static void init() {
        Properties props = FarSightConfig.load(
            "fpfarsight-client.properties",
            "# fpfarsight (клиент): других игроков рисовать и двигать и там, где чанки не загружены,\n# и не ближе этой дальности (в блоках), даже если «Дальность прорисовки сущностей» меньше.\nenabled=true\nrender=384\n"
        );
        enabled = FarSightConfig.readBoolean(props, "enabled");
        renderRange = FarSightConfig.readInt(props, "render", 0, 1024, 384);
        FarSightConfig.LOG.info("[fpfarsight] клиент: {} — другие игроки видны до {} блоков", enabled ? "вкл" : "выкл", renderRange);
        MinecraftForge.EVENT_BUS.addListener(ClientFarPlayers::onClientTick);
    }

    public static boolean isFarRemotePlayer(Entity entity) {
        if (!enabled || !(entity instanceof RemotePlayer)) {
            return false;
        }
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && !level.getChunkSource().hasChunk(
            SectionPos.blockToSectionCoord(entity.getBlockX()),
            SectionPos.blockToSectionCoord(entity.getBlockZ())
        );
    }

    public static double farRenderDistanceSqr(Entity entity) {
        if (!enabled || !(entity instanceof RemotePlayer)) {
            return 0.0;
        }
        double dist = renderRange;
        return dist * dist;
    }

    public static boolean recordDraw() {
        drawnCount++;
        return true;
    }

    private static void onClientTick(ClientTickEvent event) {
        if (event.phase != Phase.END || !enabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) {
            return;
        }

        int nearbyPlayers = 0;
        int beyondChunks = 0;
        for (AbstractClientPlayer player : level.players()) {
            if (player instanceof RemotePlayer) {
                nearbyPlayers++;
                if (!player.isPassenger() && isFarRemotePlayer(player)) {
                    level.tickNonPassenger(player);
                    movedCount++;
                    beyondChunks++;
                }
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastLogAt >= 60000L) {
            if (nearbyPlayers > 0) {
                FarSightConfig.LOG.info(
                    "[fpfarsight] других игроков рядом {}, из них за загруженными чанками {}; за минуту подвинуто {} раз, нарисовано {} раз",
                    nearbyPlayers,
                    beyondChunks,
                    movedCount,
                    drawnCount
                );
            }
            drawnCount = 0L;
            movedCount = 0L;
            lastLogAt = now;
        }
    }
}
