package dev.fieldlens.weapon;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.fieldlens.FieldLens;
import dev.fieldlens.ShaderCompatibility;
import dev.fieldlens.weapon.mixin.ParticleSprites;
import java.io.IOException;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

public final class DecalBatch {
    private static ShaderInstance shader;
    private static final ResourceLocation WHITE_SAMPLE = new ResourceLocation("minecraft", "crit");
    static float textureU;
    static float textureV;
    private static boolean previousOffset;
    private static float previousOffsetFactor;
    private static float previousOffsetUnits;
    public static final ParticleRenderType TYPE = new ParticleRenderType() {
        public void begin(BufferBuilder buffer, TextureManager textures) {
            RenderSystem.depthMask(false);
            DecalBatch.enableDepthBias();
            DecalBatch.prepareShader();
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
            buffer.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        public void end(Tesselator tess) {
            tess.end();
            DecalBatch.restoreDepthBias();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }

        @Override
        public String toString() {
            return "BODYCAM_IMPACT_MARKS";
        }
    };

    private DecalBatch() {
    }

    private static void enableDepthBias() {
        previousOffset = GL11.glIsEnabled(32823);
        MemoryStack stack = MemoryStack.stackPush();

        try {
            FloatBuffer value = stack.mallocFloat(1);
            GL11.glGetFloatv(32824, value);
            previousOffsetFactor = value.get(0);
            value.clear();
            GL11.glGetFloatv(10752, value);
            previousOffsetUnits = value.get(0);
        } catch (Throwable var4) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var3) {
                    var4.addSuppressed(var3);
                }
            }

            throw var4;
        }

        if (stack != null) {
            stack.close();
        }

        RenderSystem.polygonOffset(-2.0F, -8.0F);
        RenderSystem.enablePolygonOffset();
    }

    private static void restoreDepthBias() {
        RenderSystem.polygonOffset(previousOffsetFactor, previousOffsetUnits);
        if (previousOffset) {
            RenderSystem.enablePolygonOffset();
        } else {
            RenderSystem.disablePolygonOffset();
        }
    }

    public static boolean shaderReady() {
        return shader != null;
    }

    private static void prepareShader() {
        if (shader != null && !ShaderCompatibility.shaderPackActive()) {
            RenderSystem.setShader(() -> shader);
        } else {
            SpriteSet sprites = ((ParticleSprites)Minecraft.getInstance().particleEngine).bodycam$sprites().get(WHITE_SAMPLE);
            TextureAtlasSprite sprite = sprites == null ? null : sprites.get(0, 1);
            if (sprite != null) {
                textureU = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * 0.5625F;
                textureV = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * 0.5625F;
            } else {
                textureV = 0.0F;
                textureU = 0.0F;
            }
        }
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(
                new ShaderInstance(event.getResourceProvider(), new ResourceLocation("bodycam_weapon_dynamics", "impact_decal"), DefaultVertexFormat.PARTICLE),
                value -> shader = value
            );
        } catch (IOException var2) {
            shader = null;
            FieldLens.LOG.warn("Cannot load the soft impact shader; using the native particle shader", var2);
        }
    }
}
