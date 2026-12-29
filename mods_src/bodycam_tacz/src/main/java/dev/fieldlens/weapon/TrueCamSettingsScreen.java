package dev.fieldlens.weapon;

import dev.fieldlens.NumericValueScreen;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TrueCamSettingsScreen extends Screen {
    private final Screen parent;
    private int page;
    private int left;
    private int panel;
    private int row;
    private final Map<AbstractSliderButton, Runnable> precise = new LinkedHashMap<>();

    public TrueCamSettingsScreen(Screen parent) {
        super(Component.translatable("bodycam.truecam.title"));
        this.parent = parent;
    }

    protected void init() {
        this.precise.clear();
        this.panel = Math.min(460, this.width - 24);
        this.left = (this.width - this.panel) / 2;
        int top = Math.max(4, (this.height - 220) / 2);
        int w = (this.panel - 12) / 4;
        String[] pages = new String[]{"basic", "range", "zones", "ads"};

        for (int i = 0; i < 4; i++) {
            int target = i;
            Button b = Button.builder(Component.translatable("bodycam.truecam.page." + pages[i]), button -> {
                this.page = target;
                this.rebuildWidgets();
            }).bounds(this.left + i * (w + 4), top + 22, w, 20).build();
            b.active = i != this.page;
            this.addRenderableWidget(b);
        }

        this.row = top + 50;
        ExperimentalConfig c = ExperimentalAim.config;
        TrueCamSettings t = c.trueCam;
        if (this.page == 0) {
            this.value(0, "strength", () -> t.strength, v -> t.strength = v, 0.0, 1.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "freedom", () -> t.freeAimStrength, v -> t.freeAimStrength = v, 0.1, 1.1, 100.0, "fieldlens.unit.percent");
            this.next();
            this.value(0, "follow", () -> c.cameraFollowSpeed, v -> c.cameraFollowSpeed = v, 0.1, 5.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "centering", () -> c.cameraReturnSpeed, v -> c.cameraReturnSpeed = v, 0.1, 5.0, 100.0, "fieldlens.unit.percent");
            this.next();
            this.value(0, "vertical", () -> t.verticalFollow, v -> t.verticalFollow = v, 0.1, 3.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "curve", () -> t.curveShape, v -> t.curveShape = v, 0.5, 3.0, 100.0, "fieldlens.unit.percent");
            this.next();
            this.addRenderableWidget(
                Button.builder(
                        Component.translatable("bodycam.follow_zones")
                            .append(": ")
                            .append(Component.translatable(c.showFollowZones ? "options.on" : "options.off")),
                        b -> {
                            c.showFollowZones = !c.showFollowZones;
                            this.rebuildWidgets();
                        }
                    )
                    .bounds(this.left, this.row, this.panel, 20)
                    .build()
            );
        } else if (this.page == 1) {
            this.value(0, "hip_yaw", () -> t.hipYaw / 12.0, v -> t.hipYaw = v * 12.0, 0.16666666666666666, 5.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "hip_pitch", () -> t.hipPitch / 8.0, v -> t.hipPitch = v * 8.0, 0.25, 5.625, 100.0, "fieldlens.unit.percent");
            this.next();
            this.value(0, "ads_yaw", () -> t.adsYaw, v -> t.adsYaw = v, 0.1, 12.0, 1.0, "bodycam.truecam.unit.deg");
            this.value(1, "ads_pitch", () -> t.adsPitch, v -> t.adsPitch = v, 0.1, 8.0, 1.0, "bodycam.truecam.unit.deg");
        } else if (this.page == 2) {
            this.value(0, "green", () -> t.green, v -> t.green = v, 0.05, 0.8, 100.0, "fieldlens.unit.percent");
            this.value(1, "yellow", () -> t.yellow, v -> t.yellow = v, 0.09, 0.9, 100.0, "fieldlens.unit.percent");
            this.next();
            this.value(0, "orange", () -> t.orange, v -> t.orange = v, 0.13, 0.97, 100.0, "fieldlens.unit.percent");
            this.value(1, "red_rate", () -> t.redRate, v -> t.redRate = v, 14.0, 60.0, 1.0, "bodycam.truecam.unit.rate");
        } else {
            this.value(0, "ads_strength", () -> t.adsStrength, v -> t.adsStrength = v, 0.0, 1.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "ads_follow", () -> t.adsFollow, v -> t.adsFollow = v, 0.1, 5.0, 100.0, "fieldlens.unit.percent");
            this.next();
            this.value(0, "ads_range", () -> t.adsRange, v -> t.adsRange = v, 0.1, 2.0, 100.0, "fieldlens.unit.percent");
            this.value(1, "ads_transition", () -> t.adsTransition, v -> t.adsTransition = v, 0.01, 0.3, 1000.0, "bodycam.truecam.unit.ms");
            this.next();
            this.value(0, "breathing", () -> c.adsBreathing, v -> c.adsBreathing = v, 0.0, 5.0, 100.0, "fieldlens.unit.percent");
        }

        int bottom = Math.min(this.height - 26, top + 188);
        int half = (this.panel - 6) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("bodycam.truecam.reset"), b -> {
            c.trueCam = new TrueCamSettings();
            c.cameraFollowSpeed = c.cameraReturnSpeed = 1.0;
            c.screenReach = 0.86;
            c.recenter = true;
            this.rebuildWidgets();
        }).bounds(this.left, bottom, half, 20).build());
        this.addRenderableWidget(
            Button.builder(Component.translatable("gui.back"), b -> this.onClose())
                .bounds(this.left + half + 6, bottom, this.panel - half - 6, 20)
                .build()
        );
    }

    private void next() {
        this.row += 25;
    }

    private void value(
        int col, String name, DoubleSupplier get, final DoubleConsumer set, final double min, final double max, final double factor, final String unit
    ) {
        int half = (this.panel - 6) / 2;
        final String key = "bodycam.truecam." + name;
        var b = new AbstractSliderButton(
            this.left + col * (half + 6), this.row, col == 0 ? half : this.panel - half - 6, 20, Component.empty(), (get.getAsDouble() - min) / (max - min)
        ) {
            {
                this.updateMessage();
            }

            protected void updateMessage() {
                this.setMessage(
                    Component.translatable(key)
                        .append(": ")
                        .append(Component.literal(String.format(Locale.ROOT, factor == 1.0 ? "%.1f" : "%.0f", (min + this.value * (max - min)) * factor)))
                        .append(" ")
                        .append(Component.translatable(unit))
                );
            }

            protected void applyValue() {
                set.accept(min + this.value * (max - min));
                ExperimentalAim.config.sanitizeHandling();
            }
        };
        b.setTooltip(Tooltip.create(Component.translatable(name.equals("freedom") ? "bodycam.truecam.radius_hint" : "bodycam.truecam.hint")));
        this.addRenderableWidget(b);
        this.precise.put(b, () -> this.minecraft.setScreen(new NumericValueScreen(this, Component.translatable(key), get, v -> {
            set.accept(v);
            ExperimentalAim.config.sanitizeHandling();
        }, min, max, factor, unit)));
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (button == 1) {
            for (Entry<AbstractSliderButton, Runnable> e : this.precise.entrySet()) {
                if (e.getKey().isMouseOver(x, y)) {
                    e.getValue().run();
                    return true;
                }
            }
        }

        return super.mouseClicked(x, y, button);
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.drawCenteredString(this.font, this.title, this.width / 2, Math.max(4, (this.height - 220) / 2) + 5, 16777215);
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    public void removed() {
        ExperimentalAim.config.save();
    }
}
