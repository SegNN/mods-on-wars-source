package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.WarheadBlast;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class Scorches {
    @Nullable
    private static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);
    private static final TransparencyStateShard MULTIPLY = new TransparencyStateShard("irondrone_scorch_multiply", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.DST_COLOR, DestFactor.ZERO);
        RenderSystem.polygonOffset(-1.0F, -10.0F);
        RenderSystem.enablePolygonOffset();
    }, () -> {
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });
    public static final RenderType WORLD = RenderType.create(
        "irondrone_scorch",
        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
        Mode.QUADS,
        65536,
        false,
        false,
        CompositeState.builder()
            .setShaderState(SHADER)
            .setTransparencyState(MULTIPLY)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private static final int MOST = 64;
    private static final int LIFE = 3600;
    private static final int FADE = 1200;
    private static final int LOOK = 12;
    private static final int LOOK_AGAIN = 70;
    private static final double SEEN = 240.0;
    private static final List<Scorches.Scorch> scorches = new ArrayList<>();

    private Scorches() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("scorch"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), s -> shader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the scorch shader", var2);
                }
            }
        );
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> scorches.clear());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
                draw(event.getCamera());
            }
        });
    }

    static void add(Vec3 struck, float power) {
        double radius = WarheadBlast.craterRadius(power) * 1.4 + 1.0;

        for (Scorches.Scorch s : scorches) {
            double dx = s.x - struck.x;
            double dz = s.z - struck.z;
            if (dx * dx + dz * dz < s.radius * s.radius * 0.25 && Math.abs(s.y - struck.y) < 3.0 && s.radius >= radius * 0.8) {
                s.age = Math.min(s.age, 12);
                return;
            }
        }

        if (scorches.size() >= 64) {
            scorches.remove(0);
        }

        scorches.add(new Scorches.Scorch(struck, radius, (float)Math.random()));
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            scorches.clear();
        } else if (!mc.isPaused()) {
            Iterator<Scorches.Scorch> it = scorches.iterator();

            while (it.hasNext()) {
                Scorches.Scorch s = it.next();
                if (++s.age >= 3600) {
                    it.remove();
                } else if (s.age == 12 || s.age == 70) {
                    s.look(level);
                }
            }
        }
    }

    private static void draw(Camera camera) {
        if (shader != null && !scorches.isEmpty() && Minecraft.getInstance().level != null) {
            Vec3 cam = camera.getPosition();
            BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            Matrix4f m = Glows.view(camera);
            VertexConsumer vc = null;

            for (Scorches.Scorch s : scorches) {
                if (s.top.length != 0 && !(cam.distanceToSqr(s.x, s.y, s.z) > 57600.0)) {
                    if (vc == null) {
                        vc = AfterShaders.buffer(buffers, WORLD);
                    }

                    float strength = s.strength();
                    float shape = (float)(s.radius / 32.0);
                    int alpha = Math.round(strength * 255.0F);

                    for (int i = 0; i < s.top.length; i++) {
                        float x0 = (float)(s.bx[i] - cam.x);
                        float z0 = (float)(s.bz[i] - cam.z);
                        float y = (float)(s.top[i] + 0.002 - cam.y);
                        float u0 = (float)(s.bx[i] - s.x);
                        float v0 = (float)(s.bz[i] - s.z);
                        vertex(vc, m, x0, y, z0, u0, v0, alpha, shape, s.seed);
                        vertex(vc, m, x0, y, z0 + 1.0F, u0, v0 + 1.0F, alpha, shape, s.seed);
                        vertex(vc, m, x0 + 1.0F, y, z0 + 1.0F, u0 + 1.0F, v0 + 1.0F, alpha, shape, s.seed);
                        vertex(vc, m, x0 + 1.0F, y, z0, u0 + 1.0F, v0, alpha, shape, s.seed);
                    }
                }
            }

            if (vc != null) {
                AfterShaders.endBatch(buffers, WORLD);
            }
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int alpha, float shape, float seed) {
        vc.addVertex(m, x, y, z).setUv(u, v).setColor(255, 255, 255, alpha).setNormal(shape, seed, 0.0F);
    }

    private static final class Scorch {
        final double x;
        final double y;
        final double z;
        final double radius;
        final float seed;
        int age;
        int[] bx = new int[0];
        int[] bz = new int[0];
        float[] top = new float[0];

        Scorch(Vec3 at, double radius, float seed) {
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.radius = radius;
            this.seed = seed;
        }

        float strength() {
            return Mth.clamp((3600 - this.age) / 1200.0F, 0.0F, 1.0F);
        }

        void look(ClientLevel level) {
            int n = Mth.ceil(this.radius * 1.5) + 1;
            double reach = this.radius * 1.5 + 1.0;
            double rise = this.radius * 0.8 + 2.0;
            List<int[]> found = new ArrayList<>();
            List<Float> tops = new ArrayList<>();
            MutableBlockPos p = new MutableBlockPos();

            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    int cx = Mth.floor(this.x) + dx;
                    int cz = Mth.floor(this.z) + dz;
                    double ox = cx + 0.5 - this.x;
                    double oz = cz + 0.5 - this.z;
                    if (!(ox * ox + oz * oz > reach * reach) && level.hasChunkAt(p.set(cx, (int)this.y, cz))) {
                        int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
                        if (!(Math.abs(h - this.y) > rise)) {
                            p.set(cx, h - 1, cz);
                            BlockState state = level.getBlockState(p);
                            if (!state.isAir() && state.getFluidState().isEmpty()) {
                                VoxelShape shape = state.getShape(level, p);
                                if (!shape.isEmpty()) {
                                    found.add(new int[]{cx, cz});
                                    tops.add((float)(h - 1 + shape.max(Axis.Y)));
                                }
                            }
                        }
                    }
                }
            }

            this.bx = new int[found.size()];
            this.bz = new int[found.size()];
            this.top = new float[found.size()];

            for (int i = 0; i < this.bx.length; i++) {
                this.bx[i] = found.get(i)[0];
                this.bz[i] = found.get(i)[1];
                this.top[i] = tops.get(i);
            }
        }
    }
}
