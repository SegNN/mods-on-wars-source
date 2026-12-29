package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TexturingStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Smokes {
    @Nullable
    private static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
    public static final RenderType WORLD = RenderType.create(
        "irondrone_smoke",
        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
        Mode.QUADS,
        262144,
        false,
        false,
        CompositeState.builder()
            .setShaderState(SHADER)
            .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
            .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private static float fogStartWas;
    private static float fogEndWas;
    private static final TexturingStateShard NO_FOG = new TexturingStateShard("irondrone_smoke_no_fog", () -> {
        fogStartWas = RenderSystem.getShaderFogStart();
        fogEndWas = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1.0E7F);
        RenderSystem.setShaderFogEnd(2.0E7F);
    }, () -> {
        RenderSystem.setShaderFogStart(fogStartWas);
        RenderSystem.setShaderFogEnd(fogEndWas);
    });
    public static final RenderType CLEAR = RenderType.create(
        "irondrone_smoke_clear",
        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
        Mode.QUADS,
        65536,
        false,
        false,
        CompositeState.builder()
            .setShaderState(SHADER)
            .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
            .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .setTexturingState(NO_FOG)
            .createCompositeState(false)
    );
    @Nullable
    private static ShaderInstance hazeShader;
    private static final ShaderStateShard HAZE_SHADER = new ShaderStateShard(() -> hazeShader);
    public static final RenderType HAZE = RenderType.create(
        "irondrone_haze",
        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
        Mode.QUADS,
        65536,
        false,
        false,
        CompositeState.builder()
            .setShaderState(HAZE_SHADER)
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    public static final float PIXELS = 16.0F;
    public static final float LEAST = 0.003F;
    private static final List<Smokes.Source> SOURCES = new ArrayList<>();
    private static final List<Smokes.HazeSource> HAZES = new ArrayList<>();

    private Smokes() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("smoke"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), s -> shader = s
                    );
                } catch (IOException var3) {
                    IronDrone.LOGGER.error("Could not load the smoke shader", var3);
                }

                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("haze"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
                        s -> hazeShader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the haze shader", var2);
                }
            }
        );
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
                draw(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    public static void add(Smokes.Source source) {
        SOURCES.add(source);
    }

    public static void addHaze(Smokes.HazeSource source) {
        HAZES.add(source);
    }

    public static boolean ready() {
        return shader != null;
    }

    private static void draw(Camera camera, float partialTick) {
        if (shader != null && Minecraft.getInstance().level != null) {
            BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            Matrix4f m = Glows.view(camera);

            for (boolean far : new boolean[]{false, true}) {
                RenderType type = far ? CLEAR : WORLD;
                VertexConsumer vc = AfterShaders.buffer(buffers, type);

                for (Smokes.Source s : SOURCES) {
                    s.smoke(vc, m, camera, partialTick, far);
                }

                AfterShaders.endBatch(buffers, type);
            }

            if (hazeShader != null && !HAZES.isEmpty()) {
                VertexConsumer vc = AfterShaders.buffer(buffers, HAZE);

                for (Smokes.HazeSource s : HAZES) {
                    s.haze(vc, m, camera, partialTick);
                }

                AfterShaders.endBatch(buffers, HAZE);
            }
        }
    }

    public static void puff(VertexConsumer vc, Matrix4f m, Camera camera, Vec3 centre, double radius, float seed, float r, float g, float b, float thick) {
        if (!(thick <= 0.01F) && !(radius <= 0.0)) {
            double distance = centre.length();
            float perBlock = (float)Math.min(16.0, 1.0 / Math.max(distance * 0.003F, 0.001));
            float n = (float)Mth.clamp(radius * perBlock, 1.0, 160.0) / 160.0F;
            Vec3 left = new Vec3(camera.getLeftVector()).scale(radius);
            Vec3 up = new Vec3(camera.getUpVector()).scale(radius);
            float a = Mth.clamp(thick, 0.0F, 1.0F);
            float s = Mth.clamp(seed, 0.0F, 1.0F);
            r = Mth.clamp(r, 0.0F, 1.0F);
            g = Mth.clamp(g, 0.0F, 1.0F);
            b = Mth.clamp(b, 0.0F, 1.0F);
            corner(vc, m, centre.add(left).subtract(up), -1.0F, -1.0F, r, g, b, a, n, s);
            corner(vc, m, centre.subtract(left).subtract(up), 1.0F, -1.0F, r, g, b, a, n, s);
            corner(vc, m, centre.subtract(left).add(up), 1.0F, 1.0F, r, g, b, a, n, s);
            corner(vc, m, centre.add(left).add(up), -1.0F, 1.0F, r, g, b, a, n, s);
        }
    }

    private static void corner(VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, float r, float g, float b, float a, float n, float seed) {
        vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setUv(u, v).setColor(r, g, b, a).setNormal(n, n, seed);
    }

    public static float[] light(ClientLevel level, int packed, float partialTick) {
        DimensionType dimension = level.dimensionType();
        float day = level.getSkyDarken(partialTick) * 0.95F + 0.05F;
        float sky = LightTexture.getBrightness(dimension, LightTexture.sky(packed)) * day;
        float block = LightTexture.getBrightness(dimension, LightTexture.block(packed));
        float r = Math.max(sky, block);
        float g = Math.max(sky, block * 0.86F);
        float b = Math.max(sky, block * 0.72F);
        return new float[]{0.06F + 0.94F * r, 0.06F + 0.94F * g, 0.07F + 0.93F * b};
    }

    public static Smokes.Frame frame(Matrix4f m, Camera camera, ClientLevel level, float partialTick) {
        return new Smokes.Frame(m, camera, level, partialTick);
    }

    public static float hash(long i, long salt) {
        long h = i * -7046029254386353131L + salt * -4417276706812531889L;
        h ^= h >>> 31;
        h *= -4658895280553007687L;
        h ^= h >>> 29;
        return (float)(h >>> 40) / 1.6777216E7F;
    }

    public static final class Frame {
        private final float m00;
        private final float m01;
        private final float m02;
        private final float m10;
        private final float m11;
        private final float m12;
        private final float m20;
        private final float m21;
        private final float m22;
        private final float m30;
        private final float m31;
        private final float m32;
        private final float lx;
        private final float ly;
        private final float lz;
        private final float ux;
        private final float uy;
        private final float uz;
        public final double camX;
        public final double camY;
        public final double camZ;
        public final double lookX;
        public final double lookY;
        public final double lookZ;
        private final double wide;
        private final double cos;
        private final double sin;
        private final float[] sky = new float[16];
        private final float[] block = new float[16];

        private Frame(Matrix4f m, Camera camera, ClientLevel level, float partialTick) {
            this.m00 = m.m00();
            this.m01 = m.m01();
            this.m02 = m.m02();
            this.m10 = m.m10();
            this.m11 = m.m11();
            this.m12 = m.m12();
            this.m20 = m.m20();
            this.m21 = m.m21();
            this.m22 = m.m22();
            this.m30 = m.m30();
            this.m31 = m.m31();
            this.m32 = m.m32();
            Vector3f left = camera.getLeftVector();
            Vector3f up = camera.getUpVector();
            Vector3f look = camera.getLookVector();
            this.lx = this.m00 * left.x() + this.m10 * left.y() + this.m20 * left.z();
            this.ly = this.m01 * left.x() + this.m11 * left.y() + this.m21 * left.z();
            this.lz = this.m02 * left.x() + this.m12 * left.y() + this.m22 * left.z();
            this.ux = this.m00 * up.x() + this.m10 * up.y() + this.m20 * up.z();
            this.uy = this.m01 * up.x() + this.m11 * up.y() + this.m21 * up.z();
            this.uz = this.m02 * up.x() + this.m12 * up.y() + this.m22 * up.z();
            Vec3 cam = camera.getPosition();
            this.camX = cam.x;
            this.camY = cam.y;
            this.camZ = cam.z;
            this.lookX = look.x();
            this.lookY = look.y();
            this.lookZ = look.z();
            this.wide = widest();
            this.cos = 1.0 / Math.sqrt(1.0 + this.wide * this.wide);
            this.sin = this.wide * this.cos;
            DimensionType dimension = level.dimensionType();
            float day = level.getSkyDarken(partialTick) * 0.95F + 0.05F;

            for (int i = 0; i < 16; i++) {
                this.block[i] = LightTexture.getBrightness(dimension, i);
                this.sky[i] = this.block[i] * day;
            }
        }

        private static double widest() {
            Matrix4f projection = RenderSystem.getProjectionMatrix();
            if (Math.abs(projection.m33()) > 0.001F) {
                return 0.0;
            } else {
                Matrix4f back = new Matrix4f(projection).invert();
                Vector3f corner = new Vector3f();
                double most = 0.0;

                for (int i = 0; i < 4; i++) {
                    back.transformProject((i & 1) == 0 ? -1.0F : 1.0F, (i & 2) == 0 ? -1.0F : 1.0F, 0.0F, corner);
                    if (!corner.isFinite() || corner.z() > -1.0E-4F) {
                        return 0.0;
                    }

                    most = Math.max(most, Math.hypot(corner.x(), corner.y()) / -corner.z());
                }

                return most * 1.15 + 0.05;
            }
        }

        public boolean unseen(double x, double y, double z, double radius) {
            return this.outside(x, y, z) > radius * 2.0;
        }

        public double outside(double x, double y, double z) {
            double ahead = x * this.lookX + y * this.lookY + z * this.lookZ;
            if (this.wide <= 0.0) {
                return -ahead;
            } else {
                double aside = Math.sqrt(Math.max(0.0, x * x + y * y + z * z - ahead * ahead));
                double out = aside * this.cos - ahead * this.sin;
                if (out <= 0.0) {
                    return out;
                } else {
                    return ahead * this.cos + aside * this.sin <= 0.0 ? Math.sqrt(ahead * ahead + aside * aside) : out;
                }
            }
        }

        public void light(int packed, float[] out) {
            float s = this.sky[Math.min(15, LightTexture.sky(packed))];
            float b = this.block[Math.min(15, LightTexture.block(packed))];
            out[0] = 0.06F + 0.94F * Math.max(s, b);
            out[1] = 0.06F + 0.94F * Math.max(s, b * 0.86F);
            out[2] = 0.07F + 0.93F * Math.max(s, b * 0.72F);
        }

        public void puff(VertexConsumer vc, double x, double y, double z, double radius, float seed, float r, float g, float b, float thick) {
            if (!(thick <= 0.01F) && !(radius <= 0.0)) {
                double distance = Math.sqrt(x * x + y * y + z * z);
                float perBlock = (float)Math.min(16.0, 1.0 / Math.max(distance * 0.003F, 0.001));
                float n = (float)Mth.clamp(radius * perBlock, 1.0, 160.0) / 160.0F;
                float s = Mth.clamp(seed, 0.0F, 1.0F);
                int red = (int)(Mth.clamp(r, 0.0F, 1.0F) * 255.0F);
                int green = (int)(Mth.clamp(g, 0.0F, 1.0F) * 255.0F);
                int blue = (int)(Mth.clamp(b, 0.0F, 1.0F) * 255.0F);
                int alpha = (int)(Mth.clamp(thick, 0.0F, 1.0F) * 255.0F);
                float fx = (float)x;
                float fy = (float)y;
                float fz = (float)z;
                float size = (float)radius;
                float cx = this.m00 * fx + this.m10 * fy + this.m20 * fz + this.m30;
                float cy = this.m01 * fx + this.m11 * fy + this.m21 * fz + this.m31;
                float cz = this.m02 * fx + this.m12 * fy + this.m22 * fz + this.m32;
                float ax = this.lx * size;
                float ay = this.ly * size;
                float az = this.lz * size;
                float bx = this.ux * size;
                float by = this.uy * size;
                float bz = this.uz * size;
                vc.addVertex(cx + ax - bx, cy + ay - by, cz + az - bz).setUv(-1.0F, -1.0F).setColor(red, green, blue, alpha).setNormal(n, n, s);
                vc.addVertex(cx - ax - bx, cy - ay - by, cz - az - bz).setUv(1.0F, -1.0F).setColor(red, green, blue, alpha).setNormal(n, n, s);
                vc.addVertex(cx - ax + bx, cy - ay + by, cz - az + bz).setUv(1.0F, 1.0F).setColor(red, green, blue, alpha).setNormal(n, n, s);
                vc.addVertex(cx + ax + bx, cy + ay + by, cz + az + bz).setUv(-1.0F, 1.0F).setColor(red, green, blue, alpha).setNormal(n, n, s);
            }
        }
    }

    public interface HazeSource {
        void haze(VertexConsumer var1, Matrix4f var2, Camera var3, float var4);
    }

    public interface Source {
        void smoke(VertexConsumer var1, Matrix4f var2, Camera var3, float var4, boolean var5);
    }
}
