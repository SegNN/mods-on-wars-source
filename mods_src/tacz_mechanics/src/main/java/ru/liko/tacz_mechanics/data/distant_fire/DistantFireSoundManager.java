package ru.liko.tacz_mechanics.data.distant_fire;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import ru.liko.tacz_mechanics.Config;

public class DistantFireSoundManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final DistantFireSoundManager INSTANCE = new DistantFireSoundManager();
    private final Map<String, DistantFireSound> calibers = new HashMap<>();
    private DistantFireSound defaultConfig;

    public DistantFireSoundManager() {
        super(GSON, "distant_fire");
        this.createDefaultConfig();
    }

    private void createDefaultConfig() {
        this.defaultConfig = new DistantFireSound(
            "default",
            new ResourceLocation("taczmechanics:distant/close_distance"),
            new ResourceLocation("taczmechanics:distant/medium_distance"),
            new ResourceLocation("taczmechanics:distant/far_distance"),
            Optional.of(new ResourceLocation("taczmechanics:distant/very_far_distance")),
            120,
            250,
            450,
            0.9F,
            0.7F,
            0.5F,
            0.3F,
            20
        );
    }

    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        this.calibers.clear();

        for (Entry<ResourceLocation, JsonElement> entry : resources.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement json = entry.getValue();

            try {
                DistantFireSound config = (DistantFireSound)DistantFireSound.CODEC
                    .parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> LOGGER.error("Failed to parse distant fire config {}: {}", id, error))
                    .orElse(null);
                if (config != null) {
                    this.calibers.put(config.caliberId(), config);
                    String path = id.getPath();
                    if (!path.equals(config.caliberId())) {
                        this.calibers.putIfAbsent(path, config);
                    }

                    if (Config.debug) {
                        LOGGER.debug("[DistantFire] Loaded config for caliber: {}", config.caliberId());
                    }

                    if ("default".equals(config.caliberId())) {
                        this.defaultConfig = config;
                        if (Config.debug) {
                            LOGGER.debug("[DistantFire] Set default config from JSON");
                        }
                    }
                }
            } catch (Exception var10) {
                LOGGER.error("[DistantFire] Error loading distant fire config {}: {}", id, var10.getMessage());
            }
        }

        if (Config.debug) {
            LOGGER.debug("[DistantFire] Loaded {} caliber configurations", this.calibers.size());
        }
    }

    public DistantFireSound getConfigForCaliber(String caliberId) {
        if (this.calibers.containsKey(caliberId)) {
            return this.calibers.get(caliberId);
        } else {
            int slash = caliberId.lastIndexOf(47);
            String path = slash >= 0 ? caliberId.substring(slash + 1) : caliberId;
            if (this.calibers.containsKey(path)) {
                return this.calibers.get(path);
            } else {
                String pathWithHyphen = path.replace('_', '-');
                if (this.calibers.containsKey(pathWithHyphen)) {
                    return this.calibers.get(pathWithHyphen);
                } else {
                    int colon = caliberId.indexOf(58);
                    String nsPath = colon >= 0 ? caliberId.substring(0, colon + 1) + pathWithHyphen : pathWithHyphen;
                    return this.calibers.containsKey(nsPath) ? this.calibers.get(nsPath) : this.defaultConfig;
                }
            }
        }
    }

    public DistantFireSound getConfigForAmmo(ResourceLocation ammoId) {
        if (ammoId == null) {
            return this.defaultConfig;
        } else {
            String fullId = ammoId.toString();
            if (this.calibers.containsKey(fullId)) {
                return this.calibers.get(fullId);
            } else {
                String path = ammoId.getPath();
                return this.calibers.containsKey(path) ? this.calibers.get(path) : this.defaultConfig;
            }
        }
    }

    public boolean hasConfigForCaliber(String caliberId) {
        return this.calibers.containsKey(caliberId);
    }

    public DistantFireSound getDefaultConfig() {
        return this.defaultConfig;
    }

    public Map<String, DistantFireSound> getAllConfigs() {
        return Map.copyOf(this.calibers);
    }
}
