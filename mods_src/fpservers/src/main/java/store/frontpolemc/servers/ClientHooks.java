package store.frontpolemc.servers;

import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerData.ServerPackStatus;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ScreenEvent.Init.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.slf4j.Logger;

final class ClientHooks {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<String[]> SERVERS = List.<String[]>of(new String[]{"FrontPole (Москва)", "playru.frontpole.ru"});
    static final boolean SELFTEST = Boolean.getBoolean("fpservers.selftest");
    private static boolean selftestStarted;
    private static JoinMultiplayerScreen selftestScreen;
    private static long selftestDeadline;

    private ClientHooks() {
    }

    static void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> rewrite("start"));
    }

    static void onScreenOpening(Opening event) {
        if (event.getNewScreen() instanceof JoinMultiplayerScreen) {
            rewrite("multiplayer screen");
        } else if (SELFTEST && !selftestStarted && event.getNewScreen() instanceof TitleScreen) {
            selftestStarted = true;
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> {
                ServerList junk = new ServerList(mc);
                junk.add(new ServerData("Selftest junk", "junk.example.net", false), false);
                junk.save();
                mc.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
            });
        }
    }

    static void onScreenInit(Post event) {
        if (SELFTEST && event.getScreen() instanceof JoinMultiplayerScreen) {
            Minecraft mc = Minecraft.getInstance();
            ServerList now = new ServerList(mc);
            now.load();
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < now.size(); i++) {
                sb.append(i == 0 ? "" : ", ").append(now.get(i).ip);
            }

            boolean ok = now.size() == SERVERS.size();

            for (int i = 0; ok && i < now.size(); i++) {
                ok = now.get(i).name.equals(SERVERS.get(i)[0]) && now.get(i).ip.equals(SERVERS.get(i)[1]);
            }

            LOG.info("[FpServers] selftest {}: multiplayer screen list = [{}]", ok ? "OK" : "FAILED", sb);
            selftestScreen = (JoinMultiplayerScreen)event.getScreen();
            selftestDeadline = System.currentTimeMillis() + 25000L;
        }
    }

    static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END && selftestScreen != null) {
            Minecraft mc = Minecraft.getInstance();
            ServerList list = selftestScreen.getServers();
            boolean done = true;

            for (int i = 0; i < list.size(); i++) {
                if (!list.get(i).pinged || list.get(i).ping < 0L) {
                    done = false;
                }
            }

            if (done || System.currentTimeMillis() >= selftestDeadline) {
                for (int ix = 0; ix < list.size(); ix++) {
                    ServerData d = list.get(ix);
                    LOG.info(
                        "[FpServers] selftest ping {}: ping={} ms, version={}, players={}, motd={}",
                        new Object[]{
                            d.ip,
                            d.ping,
                            d.version == null ? null : d.version.getString(),
                            d.status == null ? null : d.status.getString(),
                            d.motd == null ? null : d.motd.getString().replace('\n', ' ')
                        }
                    );
                }

                selftestScreen = null;
                mc.tell(mc::stop);
            }
        }
    }

    private static void rewrite(String when) {
        Minecraft mc = Minecraft.getInstance();

        try {
            Map<String, ServerPackStatus> packs = new HashMap<>();
            ServerList old = new ServerList(mc);
            old.load();
            boolean same = old.size() == SERVERS.size();

            for (int i = 0; i < old.size(); i++) {
                ServerData d = old.get(i);
                packs.put(key(d.ip), d.getResourcePackStatus());
                if (same && (!d.name.equals(SERVERS.get(i)[0]) || !d.ip.equals(SERVERS.get(i)[1]))) {
                    same = false;
                }
            }

            if (same) {
                return;
            }

            ServerList list = new ServerList(mc);

            for (String[] s : SERVERS) {
                ServerData d = new ServerData(s[0], s[1], false);
                ServerPackStatus pack = packs.get(key(s[1]));
                if (pack != null) {
                    d.setResourcePackStatus(pack);
                }

                list.add(d, false);
            }

            list.save();
            LOG.info("[FpServers] server list reset to {} FrontPole servers ({}; had {})", new Object[]{SERVERS.size(), when, old.size()});
        } catch (RuntimeException var10) {
            LOG.warn("[FpServers] could not rewrite servers.dat ({})", when, var10);
        }
    }

    private static String key(String ip) {
        return ip == null ? "" : ip.trim().toLowerCase(Locale.ROOT);
    }
}
