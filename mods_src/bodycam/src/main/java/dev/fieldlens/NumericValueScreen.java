package dev.fieldlens;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class NumericValueScreen extends Screen {
    private final Screen parent;
    private final Component label;
    private final DoubleSupplier get;
    private final DoubleConsumer set;
    private final double minimum;
    private final double maximum;
    private final double scale;
    private final String unit;
    private EditBox input;
    private Button apply;
    private int top;
    private Double parsed;
    private boolean clamped;

    public NumericValueScreen(Screen parent, Component label, DoubleSupplier get, DoubleConsumer set, double minimum, double maximum, double scale, String unit) {
        super(Component.translatable("fieldlens.precise.title"));
        this.parent = parent;
        this.label = label;
        this.get = get;
        this.set = set;
        this.minimum = minimum;
        this.maximum = maximum;
        this.scale = scale;
        this.unit = unit;
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    protected void init() {
        int panel = Math.min(240, this.width - 32);
        int left = (this.width - panel) / 2;
        this.top = Math.max(12, (this.height - 124) / 2);
        int fieldWidth = Math.min(132, panel);
        String previous = this.input == null ? number(this.get.getAsDouble() * this.scale) : this.input.getValue();
        this.input = new EditBox(this.font, (this.width - fieldWidth) / 2, this.top + 42, fieldWidth, 20, this.label);
        this.input.setMaxLength(12);
        this.input.setFilter(s -> s.matches("[0-9]*([.,][0-9]{0,3})?"));
        this.input.setValue(previous);
        this.addRenderableWidget(this.input);
        this.apply = (Button)this.addRenderableWidget(
            Button.builder(Component.translatable("gui.done"), b -> this.commit())
                .bounds(left + panel / 2 + 4, this.top + 104, panel / 2 - 4, 20)
                .build()
        );
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> this.onClose()).bounds(left, this.top + 104, panel / 2 - 4, 20).build());
        this.input.setResponder(s -> this.validate());
        this.validate();
        this.setInitialFocus(this.input);
        this.input.setHighlightPos(0);
    }

    private void validate() {
        this.parsed = null;
        this.clamped = false;

        try {
            double value = Double.parseDouble(this.input.getValue().replace(',', '.')) / this.scale;
            if (Double.isFinite(value)) {
                this.parsed = Math.max(this.minimum, Math.min(this.maximum, value));
                this.clamped = this.parsed != value;
            }
        } catch (NumberFormatException var3) {
        }

        this.apply.active = this.parsed != null;
    }

    private void commit() {
        if (this.parsed != null) {
            double value = this.parsed;
            this.input.setValue(number(value * this.scale));
            this.set.accept(value);
            FieldLens.save();
            this.onClose();
        }
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.pose().pushPose();

        try {
            g.pose().translate(0.0F, 0.0F, 500.0F);
            g.fill(0, 0, this.width, this.height, -267381992);
            super.render(g, mx, my, partial);
            g.drawCenteredString(this.font, this.title, this.width / 2, this.top, -1);
            g.drawCenteredString(this.font, this.label, this.width / 2, this.top + 22, -2038809);
            g.drawCenteredString(
                this.font,
                Component.translatable(
                    "fieldlens.precise.range",
                    new Object[]{number(this.minimum * this.scale), number(this.maximum * this.scale), Component.translatable(this.unit)}
                ),
                this.width / 2,
                this.top + 70,
                -4734773
            );
            if (this.parsed == null) {
                g.drawCenteredString(this.font, Component.translatable("fieldlens.precise.invalid"), this.width / 2, this.top + 86, -25187);
            } else if (this.clamped) {
                g.drawCenteredString(
                    this.font,
                    Component.translatable("fieldlens.precise.clamped", new Object[]{number(this.parsed * this.scale), Component.translatable(this.unit)}),
                    this.width / 2,
                    this.top + 86,
                    -1783418
                );
            }
        } finally {
            g.pose().popPose();
        }
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 || key == 335) {
            this.commit();
            return true;
        } else if (FieldLens.OPEN.matches(key, scan)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(key, scan, modifiers);
        }
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
