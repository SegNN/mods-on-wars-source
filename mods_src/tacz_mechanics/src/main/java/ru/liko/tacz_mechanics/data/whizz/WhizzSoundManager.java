package ru.liko.tacz_mechanics.data.whizz;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

public class WhizzSoundManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    public static final WhizzSoundManager INSTANCE = new WhizzSoundManager();
    private final Map<ResourceLocation, WhizzSound> configs = new HashMap<>();
    private WhizzSound defaultConfig = WhizzSound.DEFAULT;

    private WhizzSoundManager() {
        super(GSON, "whizz");
    }

    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        this.configs.clear();

        for (Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();

            try {
                JsonObject json = entry.getValue().getAsJsonObject();
                WhizzSound config = WhizzSound.fromJson(json);
                String configId = id.getPath();
                if (configId.contains("/")) {
                    configId = configId.substring(configId.lastIndexOf(47) + 1);
                }

                ResourceLocation configKey = new ResourceLocation(id.getNamespace(), configId);
                this.configs.put(configKey, config);
                if (configId.equals("default")) {
                    this.defaultConfig = config;
                }

                LOGGER.debug("[WhizzSound] Loaded config: {} with {} sounds", configKey, config.sounds().size());
            } catch (Exception var11) {
                LOGGER.error("[WhizzSound] Failed to load config: {}", id, var11);
            }
        }

        LOGGER.debug("[WhizzSound] Loaded {} whizz sound configs", this.configs.size());
    }

    public WhizzSound getConfig(ResourceLocation id) {
        return this.configs.getOrDefault(id, this.defaultConfig);
    }

    public WhizzSound getDefaultConfig() {
        return this.defaultConfig;
    }
}
