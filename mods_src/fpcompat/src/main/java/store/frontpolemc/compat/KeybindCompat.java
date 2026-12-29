package store.frontpolemc.compat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

public final class KeybindCompat {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<String, String> KEY_OVERRIDES = Map.ofEntries(
        Map.entry("iris.keybind.reload", "key.keyboard.unknown"),
        Map.entry("axiom.keybind.toggle_replace_mode_cap", "key.keyboard.unknown"),
        Map.entry("key.parcool.dodge", "key.keyboard.left.alt"),
        Map.entry("key.parcool.breakfall", "key.keyboard.left.alt"),
        Map.entry("key.parcool.horizontal_wall_run", "key.keyboard.left.alt"),
        Map.entry("key.parcool.hang", "key.keyboard.left.alt"),
        Map.entry("key.parcool.slide_down", "key.keyboard.left.alt"),
        Map.entry("key.parcool.crawl", "key.keyboard.unknown"),
        Map.entry("key.parcool.hide_in_block", "key.keyboard.unknown"),
        Map.entry("iris.keybind.toggleShaders", "key.keyboard.unknown"),
        Map.entry("iris.keybind.shaderPackSelection", "key.keyboard.unknown"),
        Map.entry("key.tacz_mechanics.lean_left", "key.keyboard.unknown"),
        Map.entry("key.tacz_mechanics.lean_right", "key.keyboard.unknown"),
        Map.entry("key.ivf_helicopter.cyclic_forward", "key.keyboard.up"),
        Map.entry("key.ivf_helicopter.cyclic_aft", "key.keyboard.down"),
        Map.entry("key.ivf_helicopter.cyclic_left", "key.keyboard.left"),
        Map.entry("key.ivf_helicopter.cyclic_right", "key.keyboard.right"),
        Map.entry("key.emotecraft.fastchoose", "key.keyboard.unknown")
    );
    private static boolean applied;

    private KeybindCompat() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(KeybindCompat::onClientTick);
    }

    private static void onClientTick(ClientTickEvent event) {
        if (applied || event.phase != Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null) {
            return;
        }
        if (!(mc.screen instanceof TitleScreen) && mc.level == null) {
            return;
        }

        applied = true;
        Path marker = FMLPaths.CONFIGDIR.get().resolve("fpcompat-keys.txt");
        try {
            if (Files.exists(marker) && Files.readAllLines(marker, StandardCharsets.UTF_8).contains("layout=1")) {
                return;
            }
        } catch (IOException e) {
            LOG.warn("[fpcompat] cannot read {}: {}", marker, e.toString());
            return;
        }

        Options options = mc.options;
        List<String> moved = new ArrayList<>();
        for (KeyMapping mapping : options.keyMappings) {
            String replacementKey = KEY_OVERRIDES.get(mapping.getName());
            if (replacementKey != null && mapping.isDefault()) {
                mapping.setKey(InputConstants.getKey(replacementKey));
                moved.add(mapping.getName() + " -> " + replacementKey);
            }
        }

        KeyMapping.resetMapping();
        options.save();
        List<String> lines = new ArrayList<>();
        lines.add("# fpcompat: клавиши модов, разведённые с общих кнопок. Удалите файл, чтобы проверить ещё раз.");
        lines.add("layout=1");
        lines.addAll(moved);

        try {
            Files.write(marker, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("[fpcompat] cannot write {}: {}", marker, e.toString());
        }

        LOG.info("[fpcompat] key layout {}: {} keys known, moved {} default keys {}", "1", options.keyMappings.length, moved.size(), moved);
    }
}
