package com.raiiiden.ragdollifiedpr.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.raiiiden.ragdollifiedpr.RagdollifiedPR;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

final class DownedDesaturation {
    private static final String CONVOLVE = "color_convolve";
    private static final String PRESENT = "blit";
    private static final float IDLE = 0.995F;
    private static RenderTarget scratch;
    private static PostPass convolve;
    private static PostPass present;
    private static boolean unavailable;

    private DownedDesaturation() {
    }

    static void render(Minecraft mc, float saturation, float partialTick) {
        if (!unavailable && !(saturation >= 0.995F)) {
            RenderTarget main = mc.getMainRenderTarget();
            if (prepare(mc, main)) {
                RenderSystem.disableBlend();
                RenderSystem.disableDepthTest();
                RenderSystem.resetTextureMatrix();
                convolve.getEffect().safeGetUniform("Saturation").set(Mth.clamp(saturation, 0.0F, 1.0F));
                convolve.process(partialTick);
                present.process(partialTick);
                main.bindWrite(true);
                RenderSystem.clear(256, Minecraft.ON_OSX);
                RenderSystem.enableDepthTest();
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            }
        }
    }

    private static boolean prepare(Minecraft mc, RenderTarget main) {
        if (scratch != null && scratch.width == main.width && scratch.height == main.height) {
            return true;
        } else {
            if (scratch != null) {
                scratch.resize(main.width, main.height, Minecraft.ON_OSX);
            } else {
                try {
                    scratch = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                    scratch.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                    if (main.isStencilEnabled()) {
                        scratch.enableStencil();
                    }

                    convolve = new PostPass(mc.getResourceManager(), "color_convolve", main, scratch);
                    present = new PostPass(mc.getResourceManager(), "blit", scratch, main);
                } catch (Exception var3) {
                    RagdollifiedPR.LOGGER.error("Failed to set up the downed desaturation pass", var3);
                    unavailable = true;
                    release();
                    return false;
                }
            }

            Matrix4f ortho = new Matrix4f().setOrtho(0.0F, main.width, 0.0F, main.height, 0.1F, 1000.0F);
            convolve.setOrthoMatrix(ortho);
            present.setOrthoMatrix(ortho);
            return true;
        }
    }

    static void release() {
        if (convolve != null) {
            convolve.close();
            convolve = null;
        }

        if (present != null) {
            present.close();
            present = null;
        }

        if (scratch != null) {
            scratch.destroyBuffers();
            scratch = null;
        }
    }
}
