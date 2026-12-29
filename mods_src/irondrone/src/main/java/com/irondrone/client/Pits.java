package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class Pits {
    private static final TransparencyStateShard TWICE = new TransparencyStateShard("irondrone_pits_twice", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.DST_COLOR, DestFactor.SRC_COLOR);
        RenderSystem.polygonOffset(-1.0F, -10.0F);
        RenderSystem.enablePolygonOffset();
    }, () -> {
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });
    private static final RenderType WORLD = RenderType.create(
        "irondrone_pits",
        DefaultVertexFormat.POSITION_COLOR,
        Mode.QUADS,
        65536,
        false,
        false,
        CompositeState.builder()
            .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
            .setTransparencyState(TWICE)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private static final int MOST = 1200;
    private static final int LIFE = 3600;
    private static final int FADE = 1200;
    private static final double SEEN = 96.0;
    private static final float HOLE = 0.13F;
    private static final float HOLE2 = 0.2F;
    private static final float CHIP = 0.65F;
    private static final float CHIP_PALE = 0.42F;
    private static final float SOOT = 0.41F;
    private static final int[][] RING = new int[][]{{-1, 0}, {0, -1}, {1, -1}, {2, 0}, {0, 1}, {1, 1}, {-1, 1}, {2, -1}};
    private static final int[][] SOOTED = new int[][]{{-2, 0}, {0, -2}, {3, 1}};
    private static final float LIFT = 0.002F;
    private static final List<Pits.Pit> pits = new ArrayList<>();

    private Pits() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        WorldLeft.then(pits::clear);
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
                draw(event.getCamera());
            }
        });
    }

    static void add(Level level, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        BlockState state = level.getBlockState(pos);
        if (state.canOcclude() && state.isFaceSturdy(level, pos, face)) {
            Vec3 local = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
            int u = Mth.clamp(Mth.floor(across(face, local) * 16.0), 0, 15);
            int v = Mth.clamp(Mth.floor(up(face, local) * 16.0), 0, 15);

            for (Pits.Pit p : pits) {
                if (p.pos.equals(pos) && p.face == face && p.texels.length > 0 && p.texels[0].u() == u && p.texels[0].v() == v) {
                    p.age = 0;
                    return;
                }
            }

            int colour = state.getMapColor(level, pos).col;
            float pale = (0.3F * (colour >> 16 & 0xFF) + 0.59F * (colour >> 8 & 0xFF) + 0.11F * (colour & 0xFF)) / 255.0F;
            float chip = pale > 0.75F ? 0.42F : 0.65F;
            RandomSource r = RandomSource.create(pos.asLong() * 31L + face.ordinal() * 7L + u * 16L + v);
            List<Pits.Texel> texels = new ArrayList<>();
            put(texels, u, v, 0.13F, r);
            if (r.nextFloat() < 0.5F) {
                put(texels, u + 1, v, 0.2F, r);
            }

            for (int[] o : RING) {
                if (r.nextFloat() < 0.7F) {
                    put(texels, u + o[0], v + o[1], chip, r);
                }
            }

            for (int[] ox : SOOTED) {
                if (r.nextFloat() < 0.4F) {
                    put(texels, u + ox[0], v + ox[1], 0.41F, r);
                }
            }

            if (pits.size() >= 1200) {
                pits.remove(0);
            }

            pits.add(new Pits.Pit(pos.immutable(), face, state, texels.toArray(new Pits.Texel[0])));
        }
    }

    private static void put(List<Pits.Texel> texels, int u, int v, float c, RandomSource r) {
        if (u >= 0 && u <= 15 && v >= 0 && v <= 15) {
            for (Pits.Texel t : texels) {
                if (t.u() == u && t.v() == v) {
                    return;
                }
            }

            texels.add(new Pits.Texel(u, v, c, c <= 0.2F ? 0.02F : 0.1F + 0.85F * r.nextFloat()));
        }
    }

    private static double across(Direction face, Vec3 local) {
        return face.getAxis() == Axis.X ? local.z : local.x;
    }

    private static double up(Direction face, Vec3 local) {
        return face.getAxis() == Axis.Y ? local.z : local.y;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            pits.clear();
        } else if (!mc.isPaused()) {
            Iterator<Pits.Pit> it = pits.iterator();

            while (it.hasNext()) {
                Pits.Pit p = it.next();
                if (++p.age >= 3600 || p.age % 40 == 0 && level.isLoaded(p.pos) && level.getBlockState(p.pos) != p.state) {
                    it.remove();
                }
            }
        }
    }

    private static void draw(Camera camera) {
        if (!pits.isEmpty() && Minecraft.getInstance().level != null) {
            Vec3 cam = camera.getPosition();
            BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            Matrix4f m = Glows.view(camera);
            VertexConsumer vc = null;

            for (Pits.Pit p : pits) {
                if (!(cam.distanceToSqr(p.pos.getX() + 0.5, p.pos.getY() + 0.5, p.pos.getZ() + 0.5) > 9216.0)) {
                    if (vc == null) {
                        vc = AfterShaders.buffer(buffers, WORLD);
                    }

                    float strength = Mth.clamp((3600 - p.age) / 1200.0F, 0.0F, 1.0F);
                    Direction f = p.face;
                    double fx = p.pos.getX() + (f == Direction.EAST ? 1.002F : (f == Direction.WEST ? -0.002F : 0.0F));
                    double fy = p.pos.getY() + (f == Direction.UP ? 1.002F : (f == Direction.DOWN ? -0.002F : 0.0F));
                    double fz = p.pos.getZ() + (f == Direction.SOUTH ? 1.002F : (f == Direction.NORTH ? -0.002F : 0.0F));

                    for (Pits.Texel t : p.texels) {
                        if (!(strength < t.goes())) {
                            int c = Math.round(255.0F * t.c());
                            float a0 = t.u() / 16.0F;
                            float a1 = (t.u() + 1) / 16.0F;
                            float b0 = t.v() / 16.0F;
                            float b1 = (t.v() + 1) / 16.0F;
                            corner(vc, m, cam, f, fx, fy, fz, a0, b0, c);
                            corner(vc, m, cam, f, fx, fy, fz, a1, b0, c);
                            corner(vc, m, cam, f, fx, fy, fz, a1, b1, c);
                            corner(vc, m, cam, f, fx, fy, fz, a0, b1, c);
                        }
                    }
                }
            }

            if (vc != null) {
                AfterShaders.endBatch(buffers, WORLD);
            }
        }
    }

    private static void corner(VertexConsumer vc, Matrix4f m, Vec3 cam, Direction f, double fx, double fy, double fz, float a, float b, int c) {
        double x;
        double y;
        double z;
        switch (f.getAxis()) {
            case X:
                x = fx;
                y = Math.floor(fy) + b;
                z = Math.floor(fz) + a;
                break;
            case Y:
                x = Math.floor(fx) + a;
                y = fy;
                z = Math.floor(fz) + b;
                break;
            default:
                x = Math.floor(fx) + a;
                y = Math.floor(fy) + b;
                z = fz;
        }

        vc.addVertex(m, (float)(x - cam.x), (float)(y - cam.y), (float)(z - cam.z)).setColor(c, c, c, 255);
    }

    private static final class Pit {
        final BlockPos pos;
        final Direction face;
        final BlockState state;
        final Pits.Texel[] texels;
        int age;

        Pit(BlockPos pos, Direction face, BlockState state, Pits.Texel[] texels) {
            this.pos = pos;
            this.face = face;
            this.state = state;
            this.texels = texels;
        }
    }

    private record Texel(int u, int v, float c, float goes) {
    }
}
