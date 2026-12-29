package com.irondrone.client;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class TabletWidgets {
    static final int TEXT = -1;
    static final int MUTED = -6381922;
    static final int HEADER = -10921639;
    static final int ACCENT = -1;
    static final int SUCCESS = -1;
    static final int DANGER = -1;
    static final int WARN = -2500135;

    private TabletWidgets() {
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static class Button extends AbstractButton {
        private final Runnable action;
        private BooleanSupplier selected = () -> false;
        @Nullable
        private ResourceLocation icon;
        private boolean danger;
        private boolean red;
        private boolean slides;
        private long wentAt;

        Button(int x, int y, int w, int h, Component label, Runnable action) {
            super(x, y, w, h, label);
            this.action = action;
        }

        TabletWidgets.Button icon(String name) {
            this.icon = Ui.icon(name);
            return this;
        }

        TabletWidgets.Button red() {
            this.red = true;
            return this;
        }

        TabletWidgets.Button selected(BooleanSupplier selected) {
            this.selected = selected;
            return this;
        }

        TabletWidgets.Button danger() {
            this.danger = true;
            return this;
        }

        TabletWidgets.Button slides() {
            this.slides = true;
            return this;
        }

        public void onPress() {
            this.action.run();
        }

        public void onClick(double mouseX, double mouseY) {
            if (this.danger) {
                this.wentAt = Util.getMillis();
            }

            super.onClick(mouseX, mouseY);
        }

        public void playDownSound(SoundManager sounds) {
            if (!this.danger) {
                super.playDownSound(sounds);
            }
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean sel = this.selected.getAsBoolean();
            if (this.danger) {
                this.actionButton(g);
            } else if (this.slides && sel && this.icon != null) {
                Ui.drawIcon(g, this.icon, this.getX() + (this.width - 16) / 2, this.getY() + (this.height - 16) / 2, -16777216);
            } else if (this.red) {
                Ui.alertButton(
                    g, TabletWidgets.font(), this.getX(), this.getY(), this.width, this.height, this.getMessage(), this.isHoveredOrFocused(), this.active
                );
            } else if (this.icon != null) {
                Ui.toolButton(g, this.icon, this.getX(), this.getY(), this.width, this.height, this.isHoveredOrFocused(), sel, this.active);
            } else {
                Ui.button(
                    g,
                    TabletWidgets.font(),
                    this.getX(),
                    this.getY(),
                    this.width,
                    this.height,
                    this.getMessage(),
                    this.isHoveredOrFocused(),
                    sel,
                    this.active,
                    this
                );
            }
        }

        private void actionButton(GuiGraphics g) {
            Font font = TabletWidgets.font();
            int x = this.getX();
            int y = this.getY();
            float flash = this.wentAt == 0L ? 0.0F : 1.0F - Anim.out((float)(Util.getMillis() - this.wentAt) / 450.0F);
            Ui.primary(g, font, x, y, this.width, this.height, this.getMessage(), this.isHoveredOrFocused(), this.active);
            if (this.active && flash > 0.003F) {
                Ui.rect(g, x, y, x + this.width, y + this.height, Ui.alpha(-16777216, flash), -1);
                Component up = Component.literal(this.getMessage().getString().toUpperCase(Locale.ROOT));
                g.drawString(font, up, x + (this.width - font.width(up)) / 2, y + (this.height - 8) / 2 + 1, Ui.alpha(-1, flash), false);
            }
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    static class Picked extends AbstractButton {
        private final Supplier<ItemStack> icon;
        private final Supplier<Component> name;
        private final Supplier<Component> detail;
        private final BooleanSupplier open;
        private final Runnable action;
        static final int AIM_W = 15;
        private BooleanSupplier aimShown = () -> false;
        private BooleanSupplier aimSet = () -> false;
        private BooleanSupplier aimPicking = () -> false;
        private Runnable aimPress = () -> {};
        private Runnable aimClear = () -> {};

        TabletWidgets.Picked aim(BooleanSupplier shown, BooleanSupplier set, BooleanSupplier picking, Runnable press, Runnable clear) {
            this.aimShown = shown;
            this.aimSet = set;
            this.aimPicking = picking;
            this.aimPress = press;
            this.aimClear = clear;
            return this;
        }

        boolean overAim(double mouseX, double mouseY) {
            int x0 = this.getX() + this.width - 11 - 15;
            return this.aimShown.getAsBoolean() && mouseX >= x0 && mouseX < x0 + 15 && mouseY >= this.getY() + 2 && mouseY < this.getY() + this.height - 2;
        }

        public void onClick(double mouseX, double mouseY) {
            if (this.overAim(mouseX, mouseY)) {
                this.aimPress.run();
            } else {
                super.onClick(mouseX, mouseY);
            }
        }

        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 1 && this.active && this.visible && this.overAim(mouseX, mouseY)) {
                if (this.aimSet.getAsBoolean()) {
                    this.playDownSound(Minecraft.getInstance().getSoundManager());
                    this.aimClear.run();
                }

                return true;
            } else {
                return super.mouseClicked(mouseX, mouseY, button);
            }
        }

        Picked(
            int x, int y, int w, int h, Supplier<ItemStack> icon, Supplier<Component> name, Supplier<Component> detail, BooleanSupplier open, Runnable action
        ) {
            super(x, y, w, h, Component.empty());
            this.icon = icon;
            this.name = name;
            this.detail = detail;
            this.open = open;
            this.action = action;
        }

        public void onPress() {
            this.action.run();
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = TabletWidgets.font();
            boolean open = this.open.getAsBoolean();
            boolean hover = this.isHovered();
            int x = this.getX();
            int y = this.getY();
            float lit = Anim.toward(this, !hover && !open ? 0.0F : 1.0F, 16.0F);
            Ui.rect(g, x, y, x + this.width, y + this.height, -16777216, open ? -1 : Anim.mix(-11579569, -7566196, lit));
            int s = this.height - 4;
            ItemStack item = this.icon.get();
            if (!item.isEmpty()) {
                float k = Math.min(1.0F, s / 16.0F);
                g.pose().pushPose();
                g.pose().translate(x + 2 + (s - 16.0F * k) / 2.0F, y + 2 + (s - 16.0F * k) / 2.0F, 0.0F);
                g.pose().scale(k, k, 1.0F);
                g.renderItem(item, 0, 0);
                g.pose().popPose();
            } else {
                Ui.glyphAt(g, x + 2 + s / 2, y + 2 + s / 2, Ui.MINUS, -10921639);
            }

            g.fill(x + 2 + s + 1, y + 3, x + 2 + s + 2, y + this.height - 3, -13750738);
            int ax = x + this.width - 9;
            Ui.caret(g, ax + 2, y + this.height / 2.0F, 5.0F, open, Anim.mix(-6381922, -1, lit));
            boolean aim = this.aimShown.getAsBoolean();
            if (aim) {
                int bx = ax - 2 - 15;
                boolean set = this.aimSet.getAsBoolean();
                boolean picking = this.aimPicking.getAsBoolean();
                boolean over = this.overAim(mouseX, mouseY);
                Ui.rect(g, bx, y + 2, bx + 15, y + this.height - 2, picking ? -1 : -16777216, !picking && !over ? (set ? -7566196 : -11579569) : -1);
                Ui.glyphAt(g, bx + 7, y + this.height / 2, Ui.FLAG, picking ? -16777216 : (!set && !over ? -10921639 : -1));
            }

            int tx = x + 2 + s + 6;
            int room = (aim ? ax - 2 - 15 : ax) - 4 - tx;
            Component n = this.name.get();
            if (font.width(n) > room) {
                n = Component.literal(font.plainSubstrByWidth(n.getString(), room - font.width("…")) + "…").withStyle(n.getStyle());
            }

            boolean two = this.height >= 20;
            g.drawString(font, n, tx, two ? y + 2 : y + (this.height - 8) / 2, -1, false);
            if (two) {
                Component d = this.detail.get();
                if (font.width(d) > room) {
                    d = Component.literal(font.plainSubstrByWidth(d.getString(), room - font.width("…")) + "…");
                }

                g.drawString(font, d, tx, y + 11, -6381922, false);
            }
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    static class Slider extends AbstractSliderButton {
        private final Component label;
        private final DoubleFunction<Component> valueText;
        private final DoubleConsumer onChange;
        private final Runnable onRelease;

        Slider(int x, int y, int w, int h, Component label, double value, DoubleFunction<Component> valueText, DoubleConsumer onChange, Runnable onRelease) {
            super(x, y, w, h, label, value);
            this.label = label;
            this.valueText = valueText;
            this.onChange = onChange;
            this.onRelease = onRelease;
        }

        protected void updateMessage() {
        }

        double value01() {
            return this.value;
        }

        void set01(double v) {
            this.value = Mth.clamp(v, 0.0, 1.0);
        }

        protected void applyValue() {
            this.onChange.accept(this.value);
        }

        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            this.onRelease.run();
        }

        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = TabletWidgets.font();
            int x0 = this.getX();
            int y0 = this.getY();
            Component v = this.valueText.apply(this.value);
            Ui.small(g, font, Component.literal(this.label.getString().toUpperCase(Locale.ROOT)), x0, y0 + 1, -6381922);
            g.drawString(font, v, x0 + this.width - font.width(v), y0, -1, false);
            float lit = Anim.toward(this, this.isHoveredOrFocused() ? 1.0F : 0.0F, 16.0F);
            int ty = y0 + this.height - 5;
            int kx = Math.round(x0 + 2 + (float)this.value * (this.width - 4));
            g.fill(x0 + 2, ty, x0 + this.width - 2, ty + 1, -11579569);
            g.fill(x0 + 2, ty, kx, ty + 1, -1);
            int half = lit > 0.5F ? 2 : 1;
            g.fill(kx - half, ty - 3, kx + half + 1, ty + 4, -1);
        }
    }

    static class Stepper extends AbstractWidget {
        private static final int BTN = 14;
        private static final int VALUE_W = 40;
        private final IntSupplier get;
        private final IntConsumer set;
        private final IntSupplier max;
        private final int min;
        private final int step;
        private final IntFunction<Component> format;
        private int lastValue = Integer.MIN_VALUE;
        private int previous = Integer.MIN_VALUE;
        private long changedAt;

        Stepper(
            int x, int y, int w, int h, Component label, IntSupplier get, IntConsumer set, int min, IntSupplier max, int step, IntFunction<Component> format
        ) {
            super(x, y, w, h, label);
            this.get = get;
            this.set = set;
            this.min = min;
            this.max = max;
            this.step = step;
            this.format = format;
        }

        private int minusX() {
            return this.getX() + this.width - 28 - 40;
        }

        private int plusX() {
            return this.getX() + this.width - 14;
        }

        private void change(int delta) {
            this.set.accept(Mth.clamp(this.get.getAsInt() + delta, this.min, Math.max(this.min, this.max.getAsInt())));
        }

        public void onClick(double mouseX, double mouseY) {
            int s = Screen.hasShiftDown() ? 1 : this.step;
            if (mouseX >= this.minusX() && mouseX < this.minusX() + 14) {
                this.change(-s);
            } else if (mouseX >= this.plusX()) {
                this.change(s);
            }
        }

        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (this.isMouseOver(mouseX, mouseY) && scrollY != 0.0) {
                this.change((int)Math.signum(scrollY) * (Screen.hasShiftDown() ? 1 : this.step));
                return true;
            } else {
                return false;
            }
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = TabletWidgets.font();
            int y = this.getY();
            int cy = y + (this.height - 8) / 2;
            g.drawString(font, this.getMessage(), this.getX(), cy + 1, -6381922, false);
            int value = this.get.getAsInt();
            boolean hoverMinus = this.isHovered && mouseX >= this.minusX() && mouseX < this.minusX() + 14;
            boolean hoverPlus = this.isHovered && mouseX >= this.plusX();
            boolean canTake = value > this.min;
            boolean canAdd = value < this.max.getAsInt();
            int mx = this.minusX();
            int px = this.plusX();
            int k = Math.min(11, this.height - 1);
            int ky = y + (this.height - k) / 2;
            float lm = Anim.toward(new TabletWidgets.Stepper.Key(this, false), hoverMinus && canTake ? 1.0F : 0.0F, 18.0F);
            float lp = Anim.toward(new TabletWidgets.Stepper.Key(this, true), hoverPlus && canAdd ? 1.0F : 0.0F, 18.0F);
            key(g, mx + (14 - k) / 2, ky, k, lm, canTake, false);
            key(g, px + (14 - k) / 2, ky, k, lp, canAdd, true);
            g.fill(mx + 14 + 4, y + this.height - 1, mx + 14 + 40 - 4, y + this.height, -11579569);
            long now = Util.getMillis();
            if (value != this.lastValue) {
                this.changedAt = this.lastValue == Integer.MIN_VALUE ? 0L : now;
                this.previous = this.lastValue;
                this.lastValue = value;
            }

            float t = Anim.out((float)(now - this.changedAt) / 120.0F);
            this.drawValue(g, font, value, mx, cy + 1, t);
            if (t < 1.0F && this.previous != Integer.MIN_VALUE) {
                this.drawValue(g, font, this.previous, mx, cy + 1, 1.0F - t);
            }
        }

        private void drawValue(GuiGraphics g, Font font, int value, int mx, float y, float alpha) {
            if (!(alpha < 0.04F)) {
                String words = this.format.apply(value).getString();
                String digits = Integer.toString(value);
                int at = words.indexOf(digits);
                String before = at < 0 ? "" : words.substring(0, at);
                String after = at < 0 ? words : words.substring(at + digits.length());
                String figure = at < 0 ? "" : digits;
                float bw = font.width(before);
                float fw = font.width(figure);
                float total = bw + fw + font.width(after);
                float vx = mx + 14 + 20.0F - total / 2.0F;
                g.pose().pushPose();
                g.pose().translate(vx, y, 0.0F);
                g.drawString(font, before, 0, 0, Ui.alpha(-6381922, alpha), false);
                g.drawString(font, figure, Math.round(bw), 0, Ui.alpha(-1, alpha), false);
                g.drawString(font, after, Math.round(bw + fw), 0, Ui.alpha(-6381922, alpha), false);
                g.pose().popPose();
            }
        }

        private static void key(GuiGraphics g, int x, int y, int k, float lit, boolean can, boolean plus) {
            Ui.rect(g, x, y, x + k, y + k, can ? Ui.alpha(-1, lit) : 0, can ? Anim.mix(-11579569, -1, lit) : -13750738);
            int c = can ? Anim.mix(-1, -16777216, lit) : -10921639;
            float cx = x + k / 2.0F;
            float cy = y + k / 2.0F;
            Geom.line(g, cx - 2.0F, cy, cx + 2.0F, cy, 1.0F, c, c);
            if (plus) {
                Geom.line(g, cx, cy - 2.0F, cx, cy + 2.0F, 1.0F, c, c);
            }
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }

        private record Key(TabletWidgets.Stepper stepper, @Nullable Boolean plus) {
        }
    }
}
