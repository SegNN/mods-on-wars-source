package com.irondrone;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public final class MapFiles {
    private static final int FROM = 200;
    private static final int THREADS = 6;
    private static volatile int run;

    private MapFiles() {
    }

    public static void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();

        Path data;
        try {
            data = server.getWorldPath(LevelResource.ROOT).resolve("data");
        } catch (RuntimeException var5) {
            return;
        }

        int mine = ++run;
        Thread lister = new Thread(() -> {
            List<Path> maps = new ArrayList<>();

            try (DirectoryStream<Path> files = Files.newDirectoryStream(data, "map_*.dat")) {
                for (Path file : files) {
                    maps.add(file);
                }
            } catch (RuntimeException | IOException var8) {
                return;
            }

            if (maps.size() >= 200) {
                AtomicInteger next = new AtomicInteger();

                for (int i = 0; i < 6; i++) {
                    Thread reader = new Thread(() -> {
                        byte[] buffer = new byte[8192];

                        for (int k = next.getAndIncrement(); k < maps.size() && run == mine; k = next.getAndIncrement()) {
                            try (InputStream in = Files.newInputStream(maps.get(k))) {
                                while (in.read(buffer) >= 0) {
                                }
                            } catch (RuntimeException | IOException var10x) {
                            }
                        }
                    }, "Iron Drone map files " + i);
                    reader.setDaemon(true);
                    reader.setPriority(1);
                    reader.start();
                }
            }
        }, "Iron Drone map files");
        lister.setDaemon(true);
        lister.setPriority(1);
        lister.start();
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        run++;
    }
}
