package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class BakedModels {
    private static final float DETAIL_SIZE = 0.2F;
    private static final float DETAIL_RANGE = 40.0F;
    private static final Map<String, Map<String, BakedModels.Part>> cache = new HashMap<>();
    @Nullable
    private static ShaderInstance shader;
    public static boolean enabled = true;
    private static final ArrayList<BakedModels.Draw> queue = new ArrayList<>();

    private BakedModels() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("baked_entity"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the baked model shader", var2);
                }
            }
        );
    }

    public static boolean available() {
        return enabled && shader != null && !ShaderPacks.inUse();
    }

    public static void clear() {
        cache.values().forEach(bones -> bones.values().forEach(p -> {
            if (p.main() != null) {
                p.main().close();
            }

            if (p.detail() != null) {
                p.detail().close();
            }
        }));
        cache.clear();
    }

    public static void drawBone(GeoRenderer<?> renderer, String model, GeoBone bone, PoseStack poseStack, ResourceLocation texture, int packedLight) {
        ShaderInstance s = shader;
        if (s != null && !bone.isHidden()) {
            BakedModels.Part part = cache.computeIfAbsent(model, k -> new HashMap<>())
                .computeIfAbsent(bone.getName(), k -> bake(renderer, model, bone, texture));
            if (part.main() != null || part.detail() != null) {
                Matrix4f pose = poseStack.last().pose();
                if (ModelShadows.capturing()) {
                    ModelShadows.addBaked(part.shadow(), pose);
                }

                float distance = (float)Math.sqrt(pose.m30() * pose.m30() + pose.m31() * pose.m31() + pose.m32() * pose.m32());
                queue.add(
                    new BakedModels.Draw(
                        part,
                        new Matrix4f(pose),
                        new Matrix3f(poseStack.last().normal()),
                        packedLight,
                        texture,
                        part.detail() != null && (distance < 40.0F || MarkingViewport.drawing())
                    )
                );
            }
        }
    }

    public static void flush() {
        if (!queue.isEmpty()) {
            ShaderInstance s = shader;
            if (s == null) {
                queue.clear();
            } else {
                Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
                RenderSystem.enableDepthTest();
                RenderSystem.disableBlend();
                RenderSystem.disableCull();
                Matrix4f view = RenderSystem.getModelViewMatrix();
                Matrix4f projection = RenderSystem.getProjectionMatrix();
                Uniform poseMat = s.getUniform("PoseMat");
                Uniform normalMat = s.getUniform("NormalMat");
                Uniform lightCoords = s.getUniform("LightCoords");
                ResourceLocation bound = null;

                for (BakedModels.Draw d : queue) {
                    if (!d.texture().equals(bound)) {
                        if (bound != null) {
                            s.clear();
                        }

                        RenderSystem.setShaderTexture(0, d.texture());
                        s.setDefaultUniforms(Mode.QUADS, view, projection, Minecraft.getInstance().getWindow());
                        s.apply();
                        bound = d.texture();
                    }

                    if (poseMat != null) {
                        poseMat.set(d.pose());
                        poseMat.upload();
                    }

                    if (normalMat != null) {
                        normalMat.set(d.normal());
                        normalMat.upload();
                    }

                    if (lightCoords != null) {
                        lightCoords.set(d.light() & 65535, d.light() >> 16 & 65535);
                        lightCoords.upload();
                    }

                    BakedModels.Part part = d.part();
                    if (part.main() != null) {
                        part.main().bind();
                        part.main().draw();
                    }

                    if (d.detail()) {
                        part.detail().bind();
                        part.detail().draw();
                    }
                }

                s.clear();
                VertexBuffer.unbind();
                RenderSystem.enableCull();
                queue.clear();
            }
        }
    }

    private static BakedModels.Part bake(GeoRenderer renderer, String model, GeoBone bone, ResourceLocation texture) {
        ByteBufferBuilder mainBytes = new ByteBufferBuilder(65536);

        BakedModels.Part var22;
        try {
            ByteBufferBuilder detailBytes = new ByteBufferBuilder(16384);

            try {
                BufferBuilder mainBuffer = new BufferBuilder(mainBytes, Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
                ModelShadows.Recorder main = new ModelShadows.Recorder(mainBuffer);
                BufferBuilder detail = new BufferBuilder(detailBytes, Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
                PoseStack identity = new PoseStack();

                for (GeoCube cube : bone.getCubes()) {
                    double size = Math.max(cube.size().x, Math.max(cube.size().y, cube.size().z)) / 16.0;
                    identity.pushPose();
                    boolean small = size < 0.2F && !LampLayers.lamp(texture, cube);
                    renderer.renderCube(identity, cube, (VertexConsumer)(small ? detail : main), 0, OverlayTexture.NO_OVERLAY, -1);
                    identity.popPose();
                }

                for (MeshLayer.Mesh mesh : MeshLayer.meshes(model)) {
                    if (mesh.bone().equals(bone.getName())) {
                        VertexConsumer into = (VertexConsumer)(mesh.size() < 0.2F ? detail : main);

                        for (int index : mesh.quads()) {
                            into.addVertex(
                                mesh.positions()[index * 3],
                                mesh.positions()[index * 3 + 1],
                                mesh.positions()[index * 3 + 2],
                                -1,
                                mesh.uvs()[index * 2],
                                mesh.uvs()[index * 2 + 1],
                                OverlayTexture.NO_OVERLAY,
                                0,
                                mesh.normals()[index * 3],
                                mesh.normals()[index * 3 + 1],
                                mesh.normals()[index * 3 + 2]
                            );
                        }
                    }
                }

                var22 = new BakedModels.Part(upload(mainBuffer.build()), upload(detail.build()), main.positions());
            } catch (Throwable var19) {
                try {
                    detailBytes.close();
                } catch (Throwable var18) {
                    var19.addSuppressed(var18);
                }

                throw var19;
            }

            detailBytes.close();
        } catch (Throwable var20) {
            try {
                mainBytes.close();
            } catch (Throwable var17) {
                var20.addSuppressed(var17);
            }

            throw var20;
        }

        mainBytes.close();
        return var22;
    }

    @Nullable
    private static VertexBuffer upload(@Nullable MeshData data) {
        if (data == null) {
            return null;
        } else {
            VertexBuffer buffer = new VertexBuffer(Usage.STATIC);
            buffer.bind();
            buffer.upload(data);
            VertexBuffer.unbind();
            return buffer;
        }
    }

    private record Draw(BakedModels.Part part, Matrix4f pose, Matrix3f normal, int light, ResourceLocation texture, boolean detail) {
    }

    private record Part(@Nullable VertexBuffer main, @Nullable VertexBuffer detail, float[] shadow) {
    }
}
