package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Glows {
    @Nullable
    private static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
    public static final RenderType WORLD = type("irondrone_glow_world", RenderStateShard.LEQUAL_DEPTH_TEST);
    public static final RenderType OVERLAY = type("irondrone_glow_overlay", RenderStateShard.NO_DEPTH_TEST);
    public static final RenderType SOFT = type("irondrone_glow_soft", RenderStateShard.LEQUAL_DEPTH_TEST);
    public static final float SOFT_DEPTH = 1.2F;
    @Nullable
    private static ShaderInstance flatShader;
    public static final RenderType FLAT = RenderType.create(
        "irondrone_flame_flat",
        DefaultVertexFormat.POSITION_COLOR,
        Mode.TRIANGLES,
        16384,
        false,
        false,
        CompositeState.builder()
            .setShaderState(new ShaderStateShard(() -> flatShader))
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private static final double DOME_FOOT = 0.3;

    private Glows() {
    }

    private static RenderType type(String name, DepthTestStateShard depth) {
        return RenderType.create(
            name,
            DefaultVertexFormat.POSITION_TEX_COLOR,
            Mode.TRIANGLES,
            16384,
            false,
            false,
            CompositeState.builder()
                .setShaderState(SHADER)
                .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .setDepthTestState(depth)
                .setCullState(RenderStateShard.NO_CULL)
                .createCompositeState(false)
        );
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("glow"), DefaultVertexFormat.POSITION_TEX_COLOR), s -> shader = s
                    );
                } catch (IOException var4) {
                    IronDrone.LOGGER.error("Could not load the glow shader", var4);
                }

                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("flame"), DefaultVertexFormat.POSITION_COLOR), s -> flatShader = s
                    );
                } catch (IOException var3) {
                    IronDrone.LOGGER.error("Could not load the flame shader", var3);
                }

                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("tablet"), DefaultVertexFormat.POSITION_TEX_COLOR),
                        s -> TabletSkin.shader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the tablet shader", var2);
                }
            }
        );
    }

    public static boolean ready() {
        return shader != null;
    }

    public static boolean flatReady() {
        return flatShader != null;
    }

    public static void flat(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setColor(r, g, b, a);
    }

    @Nullable
    public static ShaderInstance shader() {
        return shader;
    }

    public static Matrix4f view(Camera camera) {
        Matrix4f turn = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        return new Matrix4f(RenderSystem.getModelViewMatrix()).invert().mul(turn);
    }

    public static float partial() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    public static void oval(VertexConsumer vc, Matrix4f m, Vec3 centre, Vec3 across, Vec3 up, int r, int g, int b, float a) {
        int alpha = Mth.clamp(Math.round(255.0F * a), 0, 255);
        if (alpha > 0) {
            rect(vc, m, centre, across, up, -1.0, 1.0, r, g, b, alpha, alpha);
        }
    }

    public static void dome(VertexConsumer vc, Matrix4f m, Vec3 foot, Vec3 across, Vec3 up, int r, int g, int b, float a) {
        int alpha = Mth.clamp(Math.round(255.0F * a), 0, 255);
        if (alpha > 0) {
            rect(vc, m, foot, across, up, 0.0, 1.0, r, g, b, alpha, alpha);
            rect(vc, m, foot, across, up, -0.3, 0.0, r, g, b, 0, alpha);
        }
    }

    private static void rect(VertexConsumer vc, Matrix4f m, Vec3 centre, Vec3 across, Vec3 up, double v0, double v1, int r, int g, int b, int a0, int a1) {
        Vec3 low = centre.add(up.scale(v0));
        Vec3 high = centre.add(up.scale(v1));
        Vec3 p00 = low.subtract(across);
        Vec3 p10 = low.add(across);
        Vec3 p11 = high.add(across);
        Vec3 p01 = high.subtract(across);
        vertex(vc, m, p00, -1.0F, (float)v0, r, g, b, a0);
        vertex(vc, m, p10, 1.0F, (float)v0, r, g, b, a0);
        vertex(vc, m, p11, 1.0F, (float)v1, r, g, b, a1);
        vertex(vc, m, p00, -1.0F, (float)v0, r, g, b, a0);
        vertex(vc, m, p11, 1.0F, (float)v1, r, g, b, a1);
        vertex(vc, m, p01, -1.0F, (float)v1, r, g, b, a1);
    }

    public static void plain(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vertex(vc, m, p, 0.0F, 0.0F, r, g, b, a);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, int r, int g, int b, int a) {
        vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setUv(u, v).setColor(r, g, b, a);
    }
}
