package com.frontlinemc.content;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;
import org.slf4j.Logger;

/**
 * Forge ModLauncher locator that discovers encrypted {@code .fpm} mods in
 * {@code <gamedir>/fpmods}, decrypts them with keys supplied by the launcher
 * over stdin and exposes each as a virtual jar to Forge.
 */
public final class ContentLocator extends AbstractJarFileModLocator {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final String FOLDER = "fpmods";
    static final String SUFFIX = ".fpm";

    @Override
    public String name() {
        return "frontpole content";
    }

    @Override
    public void initArguments(Map<String, ?> arguments) {
    }

    @Override
    public Stream<Path> scanCandidates() {
        try {
            List<Path> mods = load(FMLPaths.GAMEDIR.get().resolve(FOLDER));
            for (Path mod : mods) {
                MixinManifests.register(mod, LOGGER);
            }
            return mods.stream();
        } catch (IOException e) {
            LOGGER.error("[FrontPole] {}", e.getMessage());
            throw new IllegalStateException("[FrontPole] " + e.getMessage());
        }
    }

    static List<Path> load(Path folder) throws IOException {
        if (!Files.isDirectory(folder, new LinkOption[0])) {
            return List.of();
        }

        List<Path> files;
        try (Stream<Path> stream = Files.list(folder)) {
            files = stream
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(SUFFIX))
                    .sorted()
                    .toList();
        }
        if (files.isEmpty()) {
            return List.of();
        }

        long startedAt = System.nanoTime();
        Map<String, SecretKey> keys = ContentKeys.receive();
        int verifyThreads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        List<Path> results = new ArrayList<>();
        for (Path file : files) {
            String fileName = file.getFileName().toString();
            try {
                FpmHeader header = FpmFile.readHeader(file);
                SecretKey key = keys.get(header.keyId);
                if (key == null) {
                    throw new ContentException("нет ключа " + header.keyId);
                }
                FpmFile fpm = FpmFile.open(file, header, key);
                fpm.verify(verifyThreads);
                results.add(FpmFileSystem.pathOf(fpm));
                LOGGER.info("[FrontPole] {} {}: ключ {}, {} байт",
                        header.modId, header.version, header.keyId, header.plainSize);
            } catch (IOException e) {
                throw new ContentException("Мод " + fileName + " не загружен: " + e.getMessage()
                        + ". Открой в лаунчере настройки сборки и нажми «Проверить файлы сборки».");
            }
        }
        LOGGER.info("[FrontPole] модов из fpmods: {}, проверка {} мс",
                results.size(), (System.nanoTime() - startedAt) / 1_000_000L);
        return results;
    }
}
