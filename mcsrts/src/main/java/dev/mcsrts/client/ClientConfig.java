package dev.mcsrts.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.mcsrts.ArmorLevel;
import dev.mcsrts.McsRts;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

final class ClientConfig {
    static final int[] SCORE_PRESETS = new int[]{100, 200, 300, 500, 750, 1000, 2000, 5000};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data current;

    private ClientConfig() {
    }

    private static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("mcsrts").resolve("client.json");
    }

    static Data get() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    private static Data load() {
        try {
            if (Files.exists(path())) {
                Data data = GSON.fromJson(Files.readString(path(), StandardCharsets.UTF_8), Data.class);
                if (data != null) {
                    return sanitize(data);
                }
            }
        } catch (Exception e) {
            McsRts.LOGGER.warn("Could not read {}", path(), e);
        }
        return new Data();
    }

    private static Data sanitize(Data data) {
        if (data.particles == null) {
            data.particles = ParticleDensity.MEDIUM;
        }
        if (data.camera == null) {
            data.camera = CameraSpeed.NORMAL;
        }
        data.pveSquads = Math.max(1, Math.min(4, data.pveSquads));
        data.pveScore = Math.max(20, Math.min(5000, data.pveScore));
        if (data.tactic == null) {
            data.tactic = "AUTO";
        }
        if (data.armourAlly == null) {
            data.armourAlly = ArmorLevel.FULL;
        }
        if (data.armourEnemy == null) {
            data.armourEnemy = ArmorLevel.FULL;
        }
        return data;
    }

    static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(get()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            McsRts.LOGGER.warn("Could not write {}", path(), e);
        }
    }

    enum ParticleDensity {
        OFF(0),
        LOW(1),
        MEDIUM(3),
        HIGH(7);

        final int count;

        ParticleDensity(int count) {
            this.count = count;
        }
    }

    enum CameraSpeed {
        SLOW(0.55),
        NORMAL(1.0),
        FAST(1.8);

        final double factor;

        CameraSpeed(double factor) {
            this.factor = factor;
        }
    }

    static final class Data {
        ParticleDensity particles = ParticleDensity.MEDIUM;
        boolean edgeLight = true;
        boolean lamps = true;
        boolean bubbles = true;
        boolean hints = true;
        CameraSpeed camera = CameraSpeed.NORMAL;
        int pveSquads = 2;
        int pveScore = 300;
        boolean pveFortify = true;
        boolean ammoLimit = true;
        ArmorLevel armourAlly = ArmorLevel.FULL;
        ArmorLevel armourEnemy = ArmorLevel.FULL;
        String tactic = "AUTO";
    }
}
