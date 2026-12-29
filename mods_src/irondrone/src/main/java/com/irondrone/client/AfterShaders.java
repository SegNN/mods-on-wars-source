package com.irondrone.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

public final class AfterShaders {
    private static final List<AfterShaders.Batch> BATCHES = new ArrayList<>();
    private static Object api;
    private static Method inUse;
    private static Method shadowPass;
    private static boolean looked;
    private static final VertexConsumer NOWHERE = new VertexConsumer() {
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };

    private AfterShaders() {
    }

    private static void look() {
        if (!looked) {
            looked = true;

            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
                shadowPass = c.getMethod("isRenderingShadowPass");
            } catch (LinkageError | ReflectiveOperationException var1) {
                api = null;
            }
        }
    }

    public static boolean deferring() {
        look();
        if (api == null) {
            return false;
        } else {
            try {
                return (Boolean)inUse.invoke(api);
            } catch (ReflectiveOperationException var1) {
                return false;
            }
        }
    }

    private static boolean inShadowPass() {
        try {
            return api != null && (Boolean)shadowPass.invoke(api);
        } catch (ReflectiveOperationException var1) {
            return false;
        }
    }

    public static VertexConsumer buffer(MultiBufferSource buffers, RenderType type) {
        return deferring() ? defer(type) : buffers.getBuffer(type);
    }

    public static void endBatch(BufferSource buffers, RenderType type) {
        if (!deferring()) {
            buffers.endBatch(type);
        }
    }

    public static VertexConsumer defer(RenderType type) {
        if (inShadowPass()) {
            return NOWHERE;
        } else {
            Matrix4f modelView = RenderSystem.getModelViewMatrix();
            Matrix4f projection = RenderSystem.getProjectionMatrix();

            for (AfterShaders.Batch b : BATCHES) {
                if (b.type() == type && b.modelView().equals(modelView) && b.projection().equals(projection)) {
                    return b.builder();
                }
            }

            ByteBufferBuilder bytes = new ByteBufferBuilder(type.bufferSize());
            AfterShaders.Batch batch = new AfterShaders.Batch(
                type,
                bytes,
                new BufferBuilder(bytes, type.mode(), type.format()),
                new Matrix4f(modelView),
                new Matrix4f(projection),
                RenderSystem.getShaderFogStart(),
                RenderSystem.getShaderFogEnd(),
                (float[])RenderSystem.getShaderFogColor().clone(),
                RenderSystem.getShaderFogShape()
            );
            BATCHES.add(batch);
            return batch.builder();
        }
    }

    public static void flush() {
        if (!BATCHES.isEmpty()) {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
            Matrix4f projectionWas = new Matrix4f(RenderSystem.getProjectionMatrix());
            VertexSorting sortingWas = RenderSystem.getVertexSorting();
            Matrix4fStack modelView = RenderSystem.getModelViewStack();
            modelView.pushMatrix();
            float fogStartWas = RenderSystem.getShaderFogStart();
            float fogEndWas = RenderSystem.getShaderFogEnd();
            float[] fogColourWas = (float[])RenderSystem.getShaderFogColor().clone();
            FogShape fogShapeWas = RenderSystem.getShaderFogShape();

            for (AfterShaders.Batch b : BATCHES) {
                MeshData mesh = b.builder().build();
                if (mesh != null) {
                    RenderSystem.setShaderFogStart(b.fogStart());
                    RenderSystem.setShaderFogEnd(b.fogEnd());
                    RenderSystem.setShaderFogColor(b.fogColour()[0], b.fogColour()[1], b.fogColour()[2], b.fogColour()[3]);
                    RenderSystem.setShaderFogShape(b.fogShape());
                    RenderSystem.setProjectionMatrix(b.projection(), VertexSorting.DISTANCE_TO_ORIGIN);
                    modelView.set(b.modelView());
                    RenderSystem.applyModelViewMatrix();
                    if (b.type() == Glows.SOFT && Glows.shader() != null) {
                        int was = RenderSystem.getShaderTexture(0);
                        RenderSystem.setShaderTexture(0, Minecraft.getInstance().getMainRenderTarget().getDepthTextureId());
                        Glows.shader().safeGetUniform("Soft").set(1.2F);
                        b.type().draw(mesh);
                        Glows.shader().safeGetUniform("Soft").set(0.0F);
                        RenderSystem.setShaderTexture(0, was);
                    } else {
                        b.type().draw(mesh);
                    }
                }

                b.bytes().close();
            }

            BATCHES.clear();
            RenderSystem.setShaderFogStart(fogStartWas);
            RenderSystem.setShaderFogEnd(fogEndWas);
            RenderSystem.setShaderFogColor(fogColourWas[0], fogColourWas[1], fogColourWas[2], fogColourWas[3]);
            RenderSystem.setShaderFogShape(fogShapeWas);
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projectionWas, sortingWas);
        }
    }

    private record Batch(
        RenderType type,
        ByteBufferBuilder bytes,
        BufferBuilder builder,
        Matrix4f modelView,
        Matrix4f projection,
        float fogStart,
        float fogEnd,
        float[] fogColour,
        FogShape fogShape
    ) {
    }
}
