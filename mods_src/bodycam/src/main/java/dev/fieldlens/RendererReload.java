package dev.fieldlens;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferUploader;
import dev.fieldlens.mixin.ShaderCacheAccessor;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL33C;

public final class RendererReload {
    public static int completed;

    public static void finish() {
        LensRenderer.close();
        FieldLens.RIG.reset();
        completed++;
        if (!ShaderCompatibility.shaderPackActive()) {
            BufferUploader.invalidate();
            GL33C.glBindVertexArray(0);
            GL33C.glUseProgram(0);
            ShaderCacheAccessor.bodycam$program(-1);
            ShaderCacheAccessor.bodycam$shader(null);
            GL33C.glActiveTexture(33984);

            for (int i = 0; i < 12; i++) {
                GlStateManager._activeTexture(33984 + i);
                GL33C.glBindTexture(3553, 0);
                GlStateManager._bindTexture(0);
            }

            GlStateManager._activeTexture(33984);
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }
}
