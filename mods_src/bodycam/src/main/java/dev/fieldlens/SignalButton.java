package dev.fieldlens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

public final class SignalButton extends Button {
    private final boolean primary;

    public SignalButton(int x, int y, int w, int h, Component message, OnPress press, boolean primary) {
        super(x, y, w, h, message, press, DEFAULT_NARRATION);
        this.primary = primary;
    }

    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        boolean focus = this.isMouseOver(mx, my) || this.isFocused();
        double opacity = this.active ? (focus ? 1.0 : 0.78) : 0.27;
        float scale = this.primary ? CameraSignal.scale(g, this.getMessage()) : Math.max(0.75F, g.guiHeight() / 400.0F);
        CameraSignal.line(
            g, this.getMessage(), this.getX() + this.getWidth() / 2, this.getY() + (this.getHeight() - Math.round(9.0F * scale)) / 2, scale, opacity, 0L
        );
        if (this.active && focus) {
            int half = Math.min(this.getWidth() / 2 - 8, Math.round(Minecraft.getInstance().font.width(this.getMessage()) * scale / 2.0F));
            g.fill(
                this.getX() + this.getWidth() / 2 - half,
                this.getY() + this.getHeight() - 3,
                this.getX() + this.getWidth() / 2 + half,
                this.getY() + this.getHeight() - 2,
                -1057950989
            );
        }
    }
}
