package com.frontlinemc.content;

import cpw.mods.modlauncher.Launcher;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import org.slf4j.Logger;

/**
 * Makes Mixin discover the {@code MixinConfigs}/{@code MixinConnector} entries
 * of a decrypted {@code .fpm} mod. Because the mod comes from a custom
 * {@link FileSystem}, Mixin's normal jar scanning cannot see it, so the
 * manifest attributes are injected directly into Mixin's
 * {@code MainAttributes} registry.
 */
final class MixinManifests {
    private static final String MAIN_ATTRIBUTES_CLASS = "org.spongepowered.asm.launch.platform.MainAttributes";

    private MixinManifests() {
    }

    static Attributes read(Path path) throws IOException {
        try (FileSystem jar = FileSystems.newFileSystem(path)) {
            Path manifestPath = jar.getPath("META-INF", "MANIFEST.MF");
            if (!Files.isRegularFile(manifestPath, new LinkOption[0])) {
                return new Attributes();
            }
            try (InputStream input = Files.newInputStream(manifestPath)) {
                return new Manifest(input).getMainAttributes();
            }
        }
    }

    static void register(Path path, Logger logger) throws IOException {
        Attributes attributes = read(path);
        String mixinConfigs = attributes.getValue("MixinConfigs");
        if (mixinConfigs == null && attributes.getValue("MixinConnector") == null) {
            return;
        }
        try {
            Object mixinPlugin = Launcher.INSTANCE.environment()
                    .findLaunchPlugin("mixin")
                    .orElseThrow();
            Class<?> mainAttributes = Class.forName(MAIN_ATTRIBUTES_CLASS, true,
                    mixinPlugin.getClass().getClassLoader());
            put(mainAttributes, path.toUri(), attributes);
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.error("[FrontPole] Mixin не принял манифест {}", path.getFileName(), e);
            throw new ContentException("загрузчик не подходит к этой версии Mixin");
        }
        logger.info("[FrontPole] {}: миксины {}", path.getFileName(), mixinConfigs);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void put(Class<?> mainAttributesClass, URI uri, Attributes attributes)
            throws ReflectiveOperationException {
        Field instancesField = mainAttributesClass.getDeclaredField("instances");
        Field attributesField = mainAttributesClass.getDeclaredField("attributes");
        Constructor<?> constructor = mainAttributesClass.getDeclaredConstructor();
        instancesField.setAccessible(true);
        attributesField.setAccessible(true);
        constructor.setAccessible(true);

        Object instance = constructor.newInstance();
        ((Attributes) attributesField.get(instance)).putAll(attributes);
        ((Map) instancesField.get(null)).put(uri, instance);

        Object lookedUp = mainAttributesClass.getDeclaredMethod("of", URI.class).invoke(null, uri);
        if (lookedUp != instance) {
            throw new NoSuchFieldException("instances");
        }
    }
}
