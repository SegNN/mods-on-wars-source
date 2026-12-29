package dev.fieldlens.weapon;

import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.HelpScreen;
import dev.fieldlens.NumericValueScreen;
import dev.fieldlens.SettingsLayout;
import dev.fieldlens.SettingsTabs;
import dev.fieldlens.SettingsTabs.Parent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ExperimentalSettingsScreen extends Screen implements Parent {
    private final Screen parent;
    private Button powerCycle;
    private int expanded = -1;
    private int left;
    private int rowY;
    private int rowStep;
    private int headerStep;
    private int controlHeight;
    private int panel;
    private int half;
    private int gap;
    private int groupsTop;
    private int groupIndex;
    private static final int GROUPS = 6;
    private boolean compact;
    private final List<ExperimentalSettingsScreen.ShaderControl> shaderControls = new ArrayList<>();
    private boolean shaderControlsBlocked;
    private final Map<AbstractSliderButton, Runnable> preciseValues = new LinkedHashMap<>();

    public ExperimentalSettingsScreen(Screen parent) {
        super(Component.translatable("fieldlens.settings"));
        this.parent = parent;
    }

    public Screen parentScreen() {
        return this.parent;
    }

    protected void init() {
        this.preciseValues.clear();
        this.shaderControls.clear();
        this.powerCycle = null;
        this.panel = Math.min(460, this.width - 24);
        this.left = (this.width - this.panel) / 2;
        this.gap = this.width >= 360 ? 10 : 6;
        this.half = (this.panel - this.gap) / 2;
        int top = SettingsLayout.top(this.height);
        this.rowY = SettingsTabs.add(this, "weapons", this.left, top + 16, this.panel, x$0 -> {
            AbstractWidget var10000 = (AbstractWidget)this.addRenderableWidget(x$0);
        });
        IndependentSettingsLayout.Metrics layout = IndependentSettingsLayout.plan(this.height, this.rowY, 6);
        this.rowStep = layout.rowStep();
        this.headerStep = layout.headerStep();
        this.compact = layout.compact();
        this.controlHeight = Math.min(22, this.rowStep - 2);
        this.groupsTop = this.rowY;
        this.groupIndex = 0;
        if (this.compact) {
            this.rowY = this.rowY + 3 * this.headerStep + 2;
        }

        ExperimentalConfig c = ExperimentalAim.config;
        this.group(0, "bodycam.group.handling");
        if (this.expanded == 0) {
            this.toggle(0, "bodycam.freeaim", () -> c.freeAim, v -> {
                c.freeAim = v;
                FieldLens.RIG.reset();
            });
            this.toggle(1, "bodycam.aim_dot", () -> c.showAimDot, v -> c.showAimDot = v);
            this.nextRow();
            this.slider(0, "bodycam.precise.radius", () -> c.screenReach, v -> c.screenReach = v, 0.15, 0.95);
            this.toggle(1, "bodycam.recenter", () -> c.recenter, v -> c.recenter = v);
            this.nextRow();
            this.slider(0, "bodycam.camera_follow_speed", () -> c.cameraFollowSpeed, v -> c.cameraFollowSpeed = v, 0.1, 5.0);
            this.slider(1, "bodycam.camera_return_speed", () -> c.cameraReturnSpeed, v -> c.cameraReturnSpeed = v, 0.1, 5.0);
            this.nextRow();
            this.addRenderableWidget(
                Button.builder(Component.translatable("bodycam.truecam.advanced"), b -> this.minecraft.setScreen(new TrueCamSettingsScreen(this)))
                    .bounds(this.left, this.rowY, this.panel, this.controlHeight)
                    .build()
            );
            this.nextRow();
        }

        this.group(4, "bodycam.group.placement");
        if (this.expanded == 4) {
            this.slider(0, "bodycam.position.x", () -> c.weaponPositionX, v -> c.weaponPositionX = v, 0.0, 2.0);
            this.slider(1, "bodycam.position.y", () -> c.weaponPositionY, v -> c.weaponPositionY = v, 0.0, 2.0);
            this.nextRow();
            this.slider(0, "bodycam.position.z", () -> c.weaponPositionZ, v -> c.weaponPositionZ = v, 0.0, 2.0);
            this.nextRow();
            this.addRenderableWidget(Button.builder(Component.translatable("bodycam.position.reset"), b -> {
                c.weaponPositionX = c.weaponPositionY = c.weaponPositionZ = 1.0;
                this.rebuildWidgets();
            }).bounds(this.left, this.rowY, this.panel, this.controlHeight).build());
            this.nextRow();
        }

        this.group(1, "bodycam.group.sight_motion");
        if (this.expanded == 1) {
            this.slider(0, "bodycam.breathing.hip", () -> FieldLens.settings().breathing, v -> FieldLens.settings().breathing = v, 0.0, 5.0);
            this.slider(1, "bodycam.breathing.ads", () -> c.adsBreathing, v -> c.adsBreathing = v, 0.0, 5.0);
            this.nextRow();
            this.slider(0, "bodycam.sway.ads", () -> c.adsSway, v -> c.adsSway = v, 0.0, 5.0);
            this.slider(1, "bodycam.recoil.ads", () -> c.adsRecoil, v -> c.adsRecoil = v, 0.0, 5.0);
            this.nextRow();
            this.slider(0, "bodycam.settling", () -> c.settling, v -> c.settling = v, 0.0, 5.0);
            this.slider(1, "bodycam.grip_adjust", () -> c.gripAdjust, v -> c.gripAdjust = v, 0.0, 5.0);
            this.nextRow();
            this.slider(0, "bodycam.weapon_return_speed", () -> c.weaponReturnSpeed, v -> c.weaponReturnSpeed = v, 0.1, 5.0);
            this.slider(1, "bodycam.ads_return_speed", () -> c.adsReturnSpeed, v -> c.adsReturnSpeed = v, 0.1, 5.0);
            this.nextRow();
        }

        this.group(2, "bodycam.group.lighting");
        if (this.expanded == 2) {
            this.powerCycle = Button.builder(FlashlightControl.modeLabel(), b -> {
                    FlashlightControl.cycleMode();
                    b.setMessage(FlashlightControl.modeLabel());
                })
                .bounds(this.left, this.rowY, this.half, this.controlHeight)
                .tooltip(Tooltip.create(Component.translatable("bodycam.light_help", new Object[]{GunCompatibility.flashlightKey()})))
                .build();
            this.addRenderableWidget(this.powerCycle);
            this.shaderToggle(1, "bodycam.muzzle_light", () -> c.muzzleLight, v -> {
                c.muzzleLight = v;
                if (!v) {
                    MuzzleLight.clear();
                }
            });
            this.nextRow();
            this.toggle(0, "bodycam.fringe", () -> c.flashlightFringe, v -> c.flashlightFringe = v);
            this.slider(1, "bodycam.precise.fringe", () -> c.fringeStrength, v -> c.fringeStrength = v, 0.0, 1.0);
            this.nextRow();
            this.slider(0, "bodycam.beam_adaptation", () -> c.beamAdaptation, v -> c.beamAdaptation = v, 0.0, 5.0);
            this.toggle(1, "bodycam.builtin_weapon_light", () -> c.builtInWeaponLight, v -> c.builtInWeaponLight = v);
            this.nextRow();
        }

        this.group(3, "bodycam.group.particles");
        if (this.expanded == 3) {
            this.shaderToggle(0, "bodycam.muzzle_flash_enabled", () -> c.muzzleFlashEnabled, v -> {
                c.muzzleFlashEnabled = v;
                if (v && c.muzzleFlash <= 0.0) {
                    c.muzzleFlash = 1.0;
                }

                this.rebuildWidgets();
            });
            this.shaderSlider(this.slider(1, "bodycam.muzzle_flash", () -> c.muzzleFlash, v -> c.muzzleFlash = v, 0.0, 5.0));
            this.nextRow();
            this.slider(0, "bodycam.impact_particles", () -> c.impactParticles, v -> c.impactParticles = v, 0.0, 5.0);
            this.slider(1, "bodycam.muzzle_smoke", () -> c.muzzleSmoke, v -> c.muzzleSmoke = v, 0.0, 5.0);
            this.nextRow();
            this.shaderToggle(0, "bodycam.enhanced_marks", () -> c.enhancedBulletMarks, v -> c.enhancedBulletMarks = v);
            this.shaderSlider(this.slider(1, "bodycam.bullet_marks", () -> c.bulletMarks, v -> c.bulletMarks = v, 0.0, 5.0));
            this.nextRow();
            this.shaderSlider(
                this.quantity(0, "bodycam.mark_distance", () -> c.bulletMarkDistance, v -> c.bulletMarkDistance = v, 8.0, 128.0, "bodycam.unit.m")
            );
            this.shaderSlider(
                this.quantity(1, "bodycam.mark_lifetime", () -> c.bulletMarkLifetime, v -> c.bulletMarkLifetime = v, 10.0, 180.0, "bodycam.unit.s")
            );
            this.nextRow();
        }

        this.group(5, "bodycam.group.projectiles");
        if (this.expanded == 5) {
            this.toggle(0, "bodycam.bullet_tracers", () -> c.bulletTracers, v -> c.bulletTracers = v);
            this.toggle(1, "bodycam.water_shot_effects", () -> c.waterShotEffects, v -> {
                c.waterShotEffects = v;
                if (!v) {
                    WeaponWaterEffects.clear();
                }
            });
            this.nextRow();
        }

        this.shaderControlsBlocked = !WeaponShaderPolicy.blocked();
        this.refreshShaderControls();
        int bottom = layout.footer();
        int[] widths = SettingsLayout.footerWidths(
            this.panel,
            this.font.width(Component.translatable("fieldlens.reset")),
            this.font.width(Component.translatable("fieldlens.help")),
            this.font.width(Component.translatable("gui.done"))
        );
        this.addRenderableWidget(Button.builder(Component.translatable("fieldlens.reset"), b -> {
            ExperimentalAim.config = new ExperimentalConfig();
            FieldLens.RIG.reset();
            MuzzleLight.clear();
            this.rebuildWidgets();
        }).bounds(this.left, bottom, widths[0], 20).build());
        this.addRenderableWidget(
            Button.builder(Component.translatable("fieldlens.help"), b -> this.minecraft.setScreen(new HelpScreen(this, 5, "bodycam.help.weapons", 9)))
                .bounds(this.left + widths[0] + 4, bottom, widths[1], 20)
                .build()
        );
        this.addRenderableWidget(
            Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(this.left + this.panel - widths[2], bottom, widths[2], 20)
                .build()
        );
    }

    private void group(int id, String key) {
        boolean open = this.expanded == id;
        MutableComponent message = Component.literal(open ? "[-] " : "[+] ").append(Component.translatable(key));
        int index = this.groupIndex++;
        int col = index % 2;
        int x = this.compact ? this.left + col * (this.half + this.gap) : this.left;
        int y = this.compact ? this.groupsTop + index / 2 * this.headerStep : this.rowY;
        int w = this.compact ? (col == 0 ? this.half : this.panel - this.half - this.gap) : this.panel;
        Button button = Button.builder(message, b -> {
                this.expanded = this.expanded == id ? -1 : id;
                this.rebuildWidgets();
            })
            .bounds(x, y, w, Math.min(22, this.headerStep - 2))
            .tooltip(Tooltip.create(Component.translatable(open ? "bodycam.group.collapse" : "bodycam.group.expand")))
            .build();
        this.addRenderableWidget(button);
        if (!this.compact) {
            this.rowY = this.rowY + this.headerStep;
        }
    }

    private void nextRow() {
        this.rowY = this.rowY + this.rowStep;
    }

    private Button toggle(int col, String key, BooleanSupplier get, Consumer<Boolean> set) {
        return (Button)this.addRenderableWidget(
            Button.builder(label(key, get.getAsBoolean()), b -> {
                    set.accept(!get.getAsBoolean());
                    b.setMessage(label(key, get.getAsBoolean()));
                })
                .bounds(this.left + col * (this.half + this.gap), this.rowY, col == 0 ? this.half : this.panel - this.half - this.gap, this.controlHeight)
                .build()
        );
    }

    private void shaderToggle(int col, String key, BooleanSupplier get, Consumer<Boolean> set) {
        this.shaderControls.add(new ExperimentalSettingsScreen.ShaderControl(this.toggle(col, key, get, set), key, get));
    }

    private void shaderSlider(AbstractSliderButton slider) {
        this.shaderControls.add(new ExperimentalSettingsScreen.ShaderControl(slider, null, null));
    }

    private void refreshShaderControls() {
        if (!this.shaderControls.isEmpty()) {
            boolean blocked = WeaponShaderPolicy.blocked();
            if (this.shaderControlsBlocked != blocked) {
                this.shaderControlsBlocked = blocked;

                for (ExperimentalSettingsScreen.ShaderControl control : this.shaderControls) {
                    control.widget.active = !blocked;
                    if (control.key != null) {
                        control.widget.setMessage(label(control.key, !blocked && control.enabled.getAsBoolean()));
                        control.widget.setTooltip(blocked ? Tooltip.create(Component.translatable("bodycam.shader_effect_disabled")) : null);
                    }
                }
            }
        }
    }

    private AbstractSliderButton slider(int col, final String key, DoubleSupplier get, final DoubleConsumer set, final double min, final double max) {
        var slider = new AbstractSliderButton(
            this.left + col * (this.half + this.gap),
            this.rowY,
            col == 0 ? this.half : this.panel - this.half - this.gap,
            this.controlHeight,
            Component.empty(),
            (get.getAsDouble() - min) / (max - min)
        ) {
            {
                this.updateMessage();
            }

            protected void updateMessage() {
                double amount = min + this.value * (max - min);
                this.setMessage(
                    Component.translatable(key)
                        .append(": ")
                        .append(
                            amount == 0.0 && !key.startsWith("bodycam.position.")
                                ? Component.translatable("options.off")
                                : Component.literal(Math.round(amount * 100.0) + "%")
                        )
                );
            }

            protected void applyValue() {
                set.accept(min + this.value * (max - min));
            }
        };
        this.addRenderableWidget(slider);
        this.precise(slider, key, get, set, min, max);
        slider.setTooltip(
            Tooltip.create(
                Component.translatable(
                    key.endsWith("_speed")
                        ? "fieldlens.speed.hint"
                        : (
                            key.startsWith("bodycam.precise")
                                ? key + ".help"
                                : (!key.endsWith(".ads") && !key.startsWith("bodycam.breathing") ? "bodycam.visual_effects.help" : "bodycam.sight_motion.help")
                        )
                )
            )
        );
        if (key.endsWith("_speed")) {
            slider.setTooltip(Tooltip.create(Component.translatable(key + ".hint").append("\n").append(Component.translatable("fieldlens.speed.hint"))));
        }

        if (key.startsWith("bodycam.position.")) {
            slider.setTooltip(Tooltip.create(Component.translatable("bodycam.position.hint")));
        }

        return slider;
    }

    private AbstractSliderButton quantity(
        int col, final String key, DoubleSupplier get, final DoubleConsumer set, final double min, final double max, final String unit
    ) {
        var slider = new AbstractSliderButton(
            this.left + col * (this.half + this.gap),
            this.rowY,
            col == 0 ? this.half : this.panel - this.half - this.gap,
            this.controlHeight,
            Component.empty(),
            (get.getAsDouble() - min) / (max - min)
        ) {
            {
                this.updateMessage();
            }

            protected void updateMessage() {
                this.setMessage(
                    Component.translatable(key).append(": ").append(Math.round(min + this.value * (max - min)) + " ").append(Component.translatable(unit))
                );
            }

            protected void applyValue() {
                set.accept(Math.round(min + this.value * (max - min)));
            }
        };
        slider.setTooltip(Tooltip.create(Component.translatable(key + ".help")));
        this.addRenderableWidget(slider);
        this.preciseValues.put(slider, () -> this.minecraft.setScreen(new NumericValueScreen(this, Component.translatable(key), get, set, min, max, 1.0, unit)));
        return slider;
    }

    private void precise(AbstractSliderButton slider, String key, DoubleSupplier get, DoubleConsumer set, double min, double max) {
        this.preciseValues
            .put(
                slider,
                () -> this.minecraft.setScreen(new NumericValueScreen(this, Component.translatable(key), get, set, min, max, 100.0, "fieldlens.unit.percent"))
            );
    }

    private static Component label(String key, boolean enabled) {
        return Component.translatable(key).append(": ").append(Component.translatable(enabled ? "options.on" : "options.off"));
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (button == 1) {
            for (Entry<AbstractSliderButton, Runnable> entry : this.preciseValues.entrySet()) {
                if (entry.getKey().active && entry.getKey().isMouseOver(x, y)) {
                    entry.getValue().run();
                    return true;
                }
            }
        }

        if (button == 1 && this.powerCycle != null && this.powerCycle.isMouseOver(x, y)) {
            FlashlightControl.cycleMode(-1);
            this.powerCycle.setMessage(FlashlightControl.modeLabel());
            return true;
        } else {
            return super.mouseClicked(x, y, button);
        }
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        this.refreshShaderControls();
        super.render(g, mx, my, partial);
        g.drawCenteredString(this.font, this.title, this.width / 2, SettingsLayout.top(this.height), 16777215);
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (FieldLens.OPEN.matches(key, scan)) {
            this.minecraft.setScreen(null);
            return true;
        } else {
            return super.keyPressed(key, scan, mods);
        }
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    public void removed() {
        ExperimentalAim.config.save();
        FieldLens.save();
    }

    private record ShaderControl(AbstractWidget widget, String key, BooleanSupplier enabled) {
    }
}
