package dev.fieldlens;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClassicSettingsScreen extends Screen {
    private final Screen parent;
    private int page;
    private int left;
    private int column;
    private int stride;
    private int rowsTop;
    private final Map<Button, Runnable> reverseCycles = new LinkedHashMap<>();
    private final Map<AbstractSliderButton, Runnable> preciseValues = new LinkedHashMap<>();

    public ClassicSettingsScreen(Screen parent) {
        super(Component.translatable("fieldlens.settings"));
        this.parent = parent;
    }

    public ClassicSettingsScreen(Screen parent, int page) {
        this(parent);
        this.page = page;
    }

    public Screen parentScreen() {
        return this.parent;
    }

    protected void init() {
        this.reverseCycles.clear();
        this.preciseValues.clear();
        int panel = Math.min(460, this.width - 24);
        this.left = (this.width - panel) / 2;
        this.column = (panel - 8) / 2;
        int top = SettingsLayout.top(this.height);
        this.rowsTop = top + 42;
        this.stride = Compat.clamp((this.height - this.rowsTop - 48) / this.rowCount(), 20, 32);
        this.rowsTop = SettingsTabs.add(this, "base:" + this.page, this.left, top + 16, panel, x$0 -> {
            AbstractWidget var10000 = (AbstractWidget)this.addRenderableWidget(x$0);
        });
        this.stride = Compat.clamp((this.height - this.rowsTop - 48) / this.rowCount(), 20, 32);
        final LensConfig.ProfileSettings s = FieldLens.settings();
        if (this.page == 0) {
            this.slider(0, 0, "fieldlens.motion", () -> s.motion, v -> s.motion = v, 5.0);
            this.slider(1, 0, "fieldlens.inertia", () -> s.inertia, v -> s.inertia = v, 5.0);
            this.slider(0, 1, "fieldlens.breathing", () -> s.breathing, v -> s.breathing = v, 5.0);
            this.slider(1, 1, "fieldlens.impacts", () -> s.impacts, v -> s.impacts = v, 5.0);
            this.slider(0, 2, "fieldlens.direction_lean", () -> s.directionLean, v -> s.directionLean = v, 5.0);
            this.slider(1, 2, "fieldlens.loose_strength", () -> s.looseMount ? s.looseMountStrength : 0.0, v -> {
                s.looseMount = v > 0.0;
                s.looseMountStrength = v;
            }, 5.0);
            this.speed(0, 3, "fieldlens.stabilization_speed", () -> s.stabilizationSpeed, v -> s.stabilizationSpeed = v);
            this.speed(1, 3, "fieldlens.mount_return_speed", () -> s.looseMountReturnSpeed, v -> s.looseMountReturnSpeed = v);
            this.slider(0, 4, "fieldlens.height", () -> s.height, v -> s.height = v);
            var delay = new AbstractSliderButton(this.x(1), this.y(4), this.column, 20, Component.empty(), s.followDelay / 0.5) {
                {
                    this.updateMessage();
                }

                protected void updateMessage() {
                    this.setMessage(Component.translatable("fieldlens.follow_delay", new Object[]{Math.round(this.value * 50.0) * 10L}));
                }

                protected void applyValue() {
                    s.followDelay = Math.round(this.value * 50.0) * 0.01;
                }
            };
            this.addRenderableWidget(delay);
            this.precise(delay, "fieldlens.follow.label", () -> s.followDelay, v -> s.followDelay = v, 0.5, 1000.0, "fieldlens.unit.ms");
            this.toggle(0, 5, "fieldlens.enabled", () -> FieldLens.config.enabled, v -> FieldLens.config.enabled = v);
            this.toggle(1, 5, "fieldlens.stablefov", () -> s.stableFov, v -> s.stableFov = v);
        } else if (this.page == 1) {
            this.slider(0, 0, "fieldlens.optics", () -> s.optics, v -> s.optics = v, 5.0);
            this.slider(1, 0, "fieldlens.frame_roundness", () -> s.frameRoundness, v -> s.frameRoundness = v, 5.0);
            this.slider(0, 1, "fieldlens.darkening", () -> s.darkening, v -> s.darkening = v);
            this.slider(1, 1, "fieldlens.fov", () -> s.wideAngle, v -> s.wideAngle = v);
            this.cycle(0, 2, this::quality, step -> {
                double[] choices = new double[]{1.0, 1.25, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0};
                int i = 0;

                while (i < choices.length - 1 && choices[i] < s.renderScale - 0.01) {
                    i++;
                }

                s.renderScale = choices[Math.floorMod(i + step, choices.length)];
            }, "fieldlens.quality.hint");
            this.toggle(1, 2, "fieldlens.aa", () -> s.antiAliasing, v -> s.antiAliasing = v);
            this.toggle(0, 3, "fieldlens.post", () -> s.postProcessing, v -> s.postProcessing = v);
            this.toggle(1, 3, "fieldlens.color", () -> s.colorGrade, v -> s.colorGrade = v);
        } else if (this.page == 2) {
            this.toggle(0, 0, "fieldlens.exposure", () -> s.automaticExposure, v -> s.automaticExposure = v);
            this.toggle(1, 0, "fieldlens.whitebalance", () -> s.automaticWhiteBalance, v -> s.automaticWhiteBalance = v);
            this.toggle(0, 1, "fieldlens.lowlight", () -> s.lowLightSensor, v -> s.lowLightSensor = v);
            this.toggle(1, 1, "fieldlens.waterdrops", () -> s.waterDrops, v -> s.waterDrops = v);
            this.slider(0, 2, "fieldlens.grain", () -> s.grain, v -> s.grain = v, 5.0);
            if (PresentationFeatures.EXPERIMENTAL) {
                this.slider(1, 2, "fieldlens.interference", () -> FieldLens.config.interferenceEnabled ? s.interference : 0.0, v -> {
                    s.interference = v;
                    FieldLens.config.interferenceEnabled = v > 0.0;
                }, 5.0);
            }

            this.slider(0, 3, "fieldlens.condensation", () -> s.condensation, v -> s.condensation = v, 5.0);
        } else {
            this.toggle(0, 0, "fieldlens.overlay", () -> s.recordingOverlay, v -> s.recordingOverlay = v);
            this.cycle(
                1,
                0,
                () -> Component.translatable("fieldlens.overlay_position")
                    .append(": ")
                    .append(Component.translatable(s.overlayLeft ? "fieldlens.left" : "fieldlens.right")),
                step -> s.overlayLeft = !s.overlayLeft,
                "fieldlens.cycle_hint"
            );
            this.toggle(0, 1, "fieldlens.overlay_rec", () -> s.overlayRec, v -> s.overlayRec = v);
            this.toggle(1, 1, "fieldlens.overlay_date", () -> s.overlayDate, v -> s.overlayDate = v);
            this.toggle(0, 2, "fieldlens.overlay_timer", () -> s.overlayTimer, v -> s.overlayTimer = v);
            this.toggle(1, 2, "fieldlens.crosshair", () -> s.showCrosshair, v -> s.showCrosshair = v);
            this.toggle(0, 3, "fieldlens.signal_screen", () -> s.signalScreen, v -> s.signalScreen = v);
            if (PresentationFeatures.EXPERIMENTAL) {
                this.slider(1, 3, "fieldlens.signal_glitch", () -> s.signalGlitch, v -> s.signalGlitch = v, 2.0);
            }
        }

        int bottom = SettingsLayout.settingsFooter(this.height, this.rowsTop);
        int footerLeft = this.left;
        int[] widths = SettingsLayout.footerWidths(
            panel,
            this.font.width(Component.translatable("fieldlens.reset")),
            this.font.width(Component.translatable("fieldlens.help")),
            this.font.width(Component.translatable("gui.done"))
        );
        int footerWidth = widths[0];
        int helpWidth = widths[1];
        int doneWidth = widths[2];
        this.addRenderableWidget(Button.builder(Component.translatable("fieldlens.reset"), b -> {
            if (FieldLens.profile() == CameraProfile.FIELDTAPE) {
                FieldLens.config.fieldtape = LensConfig.defaults(CameraProfile.FIELDTAPE);
            } else {
                FieldLens.config.trailcam = LensConfig.defaults(CameraProfile.TRAILCAM);
            }

            FieldLens.config.interferenceEnabled = false;
            FieldLens.RIG.reset();
            this.rebuildWidgets();
        }).bounds(footerLeft, bottom, footerWidth, 20).build());
        this.addRenderableWidget(HelpScreen.button(this, this.page + 1, footerLeft + footerWidth + 4, bottom, helpWidth));
        this.addRenderableWidget(
            Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(footerLeft + panel - doneWidth, bottom, doneWidth, 20).build()
        );
    }

    private Component quality() {
        return Component.translatable("fieldlens.quality").append(": " + FieldLens.settings().renderScale + "×");
    }

    private int rowCount() {
        return 6;
    }

    private void addTabs(int panel, int top) {
        for (int i = 0; i < 4; i++) {
            int selected = i;
            Button tab = Button.builder(Component.translatable("fieldlens.tab." + i), b -> {
                this.page = selected;
                this.rebuildWidgets();
            }).bounds(this.left + i * (panel + 4) / 4, top + 16, (panel - 12) / 4, 20).build();
            tab.active = i != this.page;
            this.addRenderableWidget(tab);
        }
    }

    private void cycle(int col, int row, Supplier<Component> label, IntConsumer change, String hint) {
        Button button = Button.builder(label.get(), b -> {
            change.accept(1);
            b.setMessage(label.get());
        }).bounds(this.x(col), this.y(row), this.column, 20).tooltip(Tooltip.create(Component.translatable(hint))).build();
        this.reverseCycles.put(button, () -> {
            change.accept(-1);
            button.setMessage(label.get());
        });
        this.addRenderableWidget(button);
    }

    public boolean mouseClicked(double mx, double my, int mouseButton) {
        if (mouseButton == 1) {
            for (Entry<AbstractSliderButton, Runnable> entry : this.preciseValues.entrySet()) {
                if (entry.getKey().isMouseOver(mx, my)) {
                    entry.getValue().run();
                    return true;
                }
            }
        }

        if (mouseButton == 1) {
            for (Entry<Button, Runnable> entryx : this.reverseCycles.entrySet()) {
                if (entryx.getKey().isMouseOver(mx, my)) {
                    entryx.getValue().run();
                    return true;
                }
            }
        }

        return super.mouseClicked(mx, my, mouseButton);
    }

    private int x(int col) {
        return this.left + col * (this.column + 8);
    }

    private int y(int row) {
        return this.rowsTop + row * this.stride;
    }

    private void toggle(int col, int row, String key, BooleanSupplier get, Consumer<Boolean> set) {
        Button button = Button.builder(toggleLabel(key, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(toggleLabel(key, get.getAsBoolean()));
        }).bounds(this.x(col), this.y(row), this.column, 20).build();
        if (key.equals("fieldlens.exposure")) {
            button.setTooltip(Tooltip.create(Component.translatable("fieldlens.exposure.hint")));
        }

        if (key.equals("fieldlens.lowlight")) {
            button.setTooltip(Tooltip.create(Component.translatable("fieldlens.lowlight.hint")));
        }

        this.addRenderableWidget(button);
    }

    private static Component toggleLabel(String key, boolean value) {
        return Component.translatable(key).append(": ").append(Component.translatable(value ? "options.on" : "options.off"));
    }

    private void slider(int col, int row, String key, DoubleSupplier get, DoubleConsumer set) {
        this.slider(col, row, key, get, set, 2.0);
    }

    private void slider(int col, int row, final String key, DoubleSupplier get, final DoubleConsumer set, final double maximum) {
        var slider = new AbstractSliderButton(this.x(col), this.y(row), this.column, 20, Component.empty(), get.getAsDouble() / maximum) {
            {
                this.updateMessage();
                this.setTooltip(Tooltip.create(Component.translatable(key.equals("fieldlens.grain") ? "fieldlens.grain.hint" : "fieldlens.strength.hint")));
            }

            protected void updateMessage() {
                this.setMessage(
                    Component.translatable(key).append(this.value == 0.0 ? ": " : String.format(Locale.ROOT, ": %.0f%%", this.value * maximum * 100.0))
                );
                if (this.value == 0.0) {
                    this.setMessage(this.getMessage().copy().append(Component.translatable("options.off")));
                }
            }

            protected void applyValue() {
                set.accept(this.value * maximum);
            }
        };
        this.addRenderableWidget(slider);
        this.precise(slider, key, get, set, maximum, 100.0, "fieldlens.unit.percent");
    }

    private void speed(int col, int row, final String key, DoubleSupplier get, final DoubleConsumer set) {
        var control = new AbstractSliderButton(this.x(col), this.y(row), this.column, 20, Component.empty(), (get.getAsDouble() - 0.1) / 4.9) {
            {
                this.updateMessage();
            }

            protected void updateMessage() {
                this.setMessage(Component.translatable(key).append(": " + Math.round((0.1 + this.value * 4.9) * 100.0) + "%"));
            }

            protected void applyValue() {
                set.accept(0.1 + this.value * 4.9);
            }
        };
        this.addRenderableWidget(control);
        this.preciseValues
            .put(
                control,
                () -> this.minecraft.setScreen(new NumericValueScreen(this, Component.translatable(key), get, set, 0.1, 5.0, 100.0, "fieldlens.unit.percent"))
            );
        control.setTooltip(Tooltip.create(Component.translatable(key + ".hint").append("\n").append(Component.translatable("fieldlens.speed.hint"))));
    }

    private void precise(AbstractSliderButton slider, String key, DoubleSupplier get, DoubleConsumer set, double maximum, double scale, String unit) {
        this.preciseValues
            .put(slider, () -> this.minecraft.setScreen(new NumericValueScreen(this, Component.translatable(key), get, set, 0.0, maximum, scale, unit)));
        slider.setTooltip(Tooltip.create(Component.translatable(unit.equals("fieldlens.unit.ms") ? "fieldlens.follow.hint" : hint(key))));
    }

    private static String hint(String key) {
        return switch (key) {
            case "fieldlens.motion", "fieldlens.inertia", "fieldlens.breathing", "fieldlens.impacts", "fieldlens.direction_lean", "fieldlens.loose_strength", "fieldlens.height", "fieldlens.grain" -> key
                + ".hint";
            default -> "fieldlens.strength.hint";
        };
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.drawCenteredString(this.font, this.title, this.width / 2, SettingsLayout.top(this.height), -1);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (FieldLens.OPEN.matches(key, scan)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(key, scan, modifiers);
        }
    }

    public void removed() {
        FieldLens.save();
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
