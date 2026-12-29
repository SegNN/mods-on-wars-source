package dev.fieldlens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL14;

public final class SignalGui {
    private SignalGui() {
    }

    public static void noise(GuiGraphics g, ResourceLocation texture, int w, int h, int tile, double amount) {
        g.flush();
        boolean blend = GL14.glIsEnabled(3042);
        int src = GL14.glGetInteger(32969);
        int dst = GL14.glGetInteger(32968);
        int srcA = GL14.glGetInteger(32971);
        int dstA = GL14.glGetInteger(32970);
        float[] color = (float[])RenderSystem.getShaderColor().clone();

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)amount);
            g.blit(texture, 0, 0, w, h, 0.0F, tile * 512.0F, 1024, 512, 1024, 2048);
            g.flush();
        } finally {
            RenderSystem.blendFuncSeparate(src, dst, srcA, dstA);
            if (!blend) {
                RenderSystem.disableBlend();
            }

            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        }
    }
}
