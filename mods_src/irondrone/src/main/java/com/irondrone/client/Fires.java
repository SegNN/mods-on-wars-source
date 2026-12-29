package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TexturingStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class Fires {
    public static final int BALL = 0;
    public static final int FLAME = 1;
    public static final int FLASH = 2;
    public static final int EMBER = 3;
    @Nullable
    private static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
    private static final TransparencyStateShard BLEND = new TransparencyStateShard("irondrone_fire_blend", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
    }, () -> {
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });
    private static final TexturingStateShard SCENE = new TexturingStateShard("irondrone_fire_scene", Fires::prepare, Fires::finish);
    public static final RenderType WORLD = RenderType.create(
        "irondrone_fire",
        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
        Mode.QUADS,
        8192,
        false,
        false,
        CompositeState.builder()
            .setShaderState(SHADER)
            .setTransparencyState(BLEND)
            .setTexturingState(SCENE)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private static final float SIZES = 16.0F;
    private static final float PIXELS = 16.0F;
    private static final float LEAST = 0.003F;
    private static final float SOFT = 1.0F;
    private static int textureWas;
    private static final float ALL = 0.0F;
    private static final float SOLID = 1.0F;
    private static final float GLOW = 2.0F;
    @Nullable
    private static ByteBufferBuilder glowBytes;
    @Nullable
    private static BufferBuilder glows;
    private static boolean collecting;

    private Fires() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("fire"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), s -> shader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the fire shader", var2);
                }
            }
        );
    }

    public static boolean ready() {
        return shader != null;
    }

    @Nullable
    public static ShaderInstance shader() {
        return shader;
    }

    public static void prepare() {
        ShaderInstance sh = shader;
        if (sh != null) {
            textureWas = RenderSystem.getShaderTexture(0);
            RenderSystem.setShaderTexture(0, Minecraft.getInstance().getMainRenderTarget().getDepthTextureId());
            uniforms(sh, 0.0F, 1.0F);
        }
    }

    public static void finish() {
        RenderSystem.setShaderTexture(0, textureWas);
    }

    private static void uniforms(ShaderInstance sh, float pass, float soft) {
        sh.safeGetUniform("Pass").set(pass);
        sh.safeGetUniform("Soft").set(soft);
        sh.safeGetUniform("Style").set(ClientConfig.fireStyle() - 1);
        float day = 1.0F - SkyGlow.night(Glows.partial());
        sh.safeGetUniform("Ambient").set(Mth.lerp(day, 0.025F, 0.62F), Mth.lerp(day, 0.03F, 0.64F), Mth.lerp(day, 0.045F, 0.68F));
    }

    public static void drawSolid(Consumer<VertexConsumer> put) {
        ShaderInstance sh = shader;
        if (sh != null) {
            if (glows != null) {
                MeshData left = glows.build();
                if (left != null) {
                    left.close();
                }

                glows = null;
            }

            if (ClientConfig.fireStyle() == 4) {
                if (glowBytes == null) {
                    glowBytes = new ByteBufferBuilder(65536);
                }

                glows = new BufferBuilder(glowBytes, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
            }

            BufferBuilder solid = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
            collecting = glows != null;

            try {
                put.accept(solid);
            } finally {
                collecting = false;
            }

            MeshData mesh = solid.build();
            if (mesh != null) {
                uniforms(sh, 1.0F, 0.0F);
                RenderSystem.setShader(() -> sh);
                RenderSystem.disableBlend();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.disableCull();

                try {
                    BufferUploader.drawWithShader(mesh);
                } finally {
                    RenderSystem.enableCull();
                }
            }
        }
    }

    public static void drawGlows() {
        BufferBuilder b = glows;
        glows = null;
        if (b != null) {
            MeshData mesh = b.build();
            if (mesh != null) {
                ShaderInstance sh = shader;
                if (sh == null) {
                    mesh.close();
                } else {
                    int was = RenderSystem.getShaderTexture(0);
                    RenderSystem.setShaderTexture(0, Minecraft.getInstance().getMainRenderTarget().getDepthTextureId());
                    uniforms(sh, 2.0F, 1.0F);
                    RenderSystem.setShader(() -> sh);
                    RenderSystem.enableBlend();
                    RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
                    RenderSystem.enableDepthTest();
                    RenderSystem.depthMask(false);
                    RenderSystem.disableCull();

                    try {
                        BufferUploader.drawWithShader(mesh);
                    } finally {
                        RenderSystem.setShaderTexture(0, was);
                        RenderSystem.enableCull();
                        RenderSystem.depthMask(true);
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    }
                }
            }
        }
    }

    public static void draw(
        VertexConsumer vc, @Nullable Matrix4f m, Vec3 centre, Vec3 across, Vec3 up, int kind, float seed, float life, float amount, float soot
    ) {
        float wide = (float)across.length();
        float tall = (float)up.length();
        float perBlock = (float)Math.min(16.0, 1.0 / Math.max(centre.length() * 0.003F, 0.001));
        if (kind == 3) {
            float least = 0.5F / perBlock;
            if (wide < least) {
                across = wide > 1.0E-6F ? across.scale(least / wide) : across;
                wide = least;
            }

            if (tall < least) {
                up = tall > 1.0E-6F ? up.scale(least / tall) : up;
                tall = least;
            }
        }

        float r = Mth.clamp(seed - (float)Math.floor(seed), 0.0F, 1.0F);
        float g = (Mth.clamp(kind, 0, 3) + 0.05F + 0.9F * Mth.clamp(soot, 0.0F, 1.0F)) / 4.0F;
        float b = Mth.clamp(life, 0.0F, 1.0F);
        float a = Mth.clamp(amount, 0.0F, 1.0F);
        float nx = Mth.sqrt(Mth.clamp(wide / 16.0F, 0.0F, 1.0F));
        float ny = Mth.sqrt(Mth.clamp(tall / 16.0F, 0.0F, 1.0F));
        float nz = perBlock / 16.0F;
        corner(vc, m, centre.subtract(across).subtract(up), -1.0F, -1.0F, r, g, b, a, nx, ny, nz);
        corner(vc, m, centre.add(across).subtract(up), 1.0F, -1.0F, r, g, b, a, nx, ny, nz);
        corner(vc, m, centre.add(across).add(up), 1.0F, 1.0F, r, g, b, a, nx, ny, nz);
        corner(vc, m, centre.subtract(across).add(up), -1.0F, 1.0F, r, g, b, a, nx, ny, nz);
        BufferBuilder glow = glows;
        if (collecting && glow != null && vc != glow) {
            corner(glow, m, centre.subtract(across).subtract(up), -1.0F, -1.0F, r, g, b, a, nx, ny, nz);
            corner(glow, m, centre.add(across).subtract(up), 1.0F, -1.0F, r, g, b, a, nx, ny, nz);
            corner(glow, m, centre.add(across).add(up), 1.0F, 1.0F, r, g, b, a, nx, ny, nz);
            corner(glow, m, centre.subtract(across).add(up), -1.0F, 1.0F, r, g, b, a, nx, ny, nz);
        }
    }

    public static void quad(
        VertexConsumer vc, @Nullable Matrix4f m, Vec3 centre, Vec3 across, Vec3 up, float age, float seed, boolean flame, float life, float bright
    ) {
        draw(vc, m, centre, across, up, flame ? 1 : 0, seed, life, bright, flame ? 0.3F : 0.6F);
    }

    public static void quad(
        VertexConsumer vc,
        @Nullable Matrix4f m,
        Vec3 centre,
        Vec3 across,
        Vec3 up,
        float age,
        float seed,
        boolean flame,
        float life,
        float bright,
        double distance
    ) {
        quad(vc, m, centre, across, up, age, seed, flame, life, bright);
    }

    public static Vec3 blackbody(double kelvin) {
        double t = Mth.clamp(kelvin, 600.0, 6500.0) / 100.0;
        double g = 0.39008157876 * Math.log(t) - 0.63184144378;
        double b = t <= 19.0 ? 0.0 : 0.54320678911 * Math.log(t - 10.0) - 1.19625408914;
        return new Vec3(1.0, Mth.clamp(g, 0.0, 1.0), Mth.clamp(b, 0.0, 1.0));
    }

    public static float wander(float x, float seed) {
        int i = Mth.floor(x);
        float f = x - i;
        f = f * f * (3.0F - 2.0F * f);
        return Mth.lerp(f, hash(i, seed), hash(i + 1, seed));
    }

    private static float hash(int i, float seed) {
        int h = i * 668265261 ^ Float.floatToIntBits(seed * 131.7F + 7.3F) * 374761393;
        h ^= h >>> 15;
        h *= -2048144789;
        h ^= h >>> 13;
        return (h & 16777215) / 1.6777215E7F;
    }

    private static void corner(
        VertexConsumer vc, @Nullable Matrix4f m, Vec3 p, float u, float v, float r, float g, float b, float a, float nx, float ny, float nz
    ) {
        (m == null ? vc.addVertex((float)p.x, (float)p.y, (float)p.z) : vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z))
            .setUv(u, v)
            .setColor(r, g, b, a)
            .setNormal(nx, ny, nz);
    }
}
