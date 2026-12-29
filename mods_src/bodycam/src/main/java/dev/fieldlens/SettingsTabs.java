package dev.fieldlens;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsTabs {
    public static int add(Screen owner, String active, int left, int top, int panel, Consumer<AbstractWidget> add) {
        List<CameraAddons.Page> pages = CameraAddons.pages();
        int count = 4 + pages.size();
        Screen parent = owner instanceof ClassicSettingsScreen core
            ? core.parentScreen()
            : (owner instanceof SettingsTabs.Parent tab ? tab.parentScreen() : null);
        int columns = Math.min(count, Math.max(3, panel / 86));
        int rows = (count + columns - 1) / columns;

        for (int i = 0; i < count; i++) {
            int index = i;
            String id = i < 4 ? "base:" + i : pages.get(i - 4).id();
            Component label = (Component)(i < 4 ? Component.translatable("fieldlens.tab." + i) : pages.get(i - 4).label());
            int col = i % columns;
            int row = i / columns;
            int available = panel - 4 * (columns - 1);
            int start = col * available / columns;
            int end = (col + 1) * available / columns;
            int w = end - start;
            Button button = Button.builder(label, b -> {
                Screen screen = (Screen)(index < 4 ? new ClassicSettingsScreen(parent, index) : pages.get(index - 4).screen().apply(parent));
                Minecraft.getInstance().setScreen(screen);
            }).bounds(left + start + col * 4, top + row * 24, w, 20).build();
            button.active = !id.equals(active);
            add.accept(button);
        }

        return top + rows * 24 + 4;
    }

    public interface Parent {
        Screen parentScreen();
    }
}
