package store.frontpolemc.farsight;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class FarSightConfig {
    static final Logger LOG = LoggerFactory.getLogger("fpfarsight");

    private FarSightConfig() {
    }

    static Properties load(String fileName, String defaultContent) {
        Path path = FMLPaths.CONFIGDIR.get().resolve(fileName);
        Properties props = new Properties();
        try {
            if (!Files.exists(path)) {
                Files.writeString(path, defaultContent, StandardCharsets.UTF_8);
            }
            try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        } catch (IOException e) {
            LOG.warn("[fpfarsight] {} не прочитан, беру значения по умолчанию: {}", path, e.toString());
        }
        return props;
    }

    static boolean readBoolean(Properties props, String key) {
        return !"false".equalsIgnoreCase(props.getProperty(key, "true").trim());
    }

    static int readInt(Properties props, String key, int min, int max, int fallback) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(props.getProperty(key, String.valueOf(fallback)).trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
