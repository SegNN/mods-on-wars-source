package com.irondrone.client;


import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class TracerRenderer {
    private static final double LENGTH = 4.5;
    private static final double WIDTH = 0.045;
    private static final double FAR_LENGTH = 30.0;
    private static final double RANGE = 260.0;
    private static final List<TracerRenderer.Tracer> live = new ArrayList<>();

    private TracerRenderer() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_PARTICLES) {
                render(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        WorldLeft.then(live::clear);
    }

    public static void add(Level level, Vec3 from, Vec3 dir, double speed) {
        add(level, from, dir, speed, 260.0);
    }

    public static void add(Level level, Vec3 from, Vec3 dir, double speed, double range) {
        Vec3 end = from.add(dir.normalize().scale(range));
        HitResult hit = level.clip(new ClipContext(from, end, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
        double reach = hit.getType() == Type.MISS ? range : hit.getLocation().distanceTo(from);
        live.add(new TracerRenderer.Tracer(from, dir.normalize(), speed, reach, level.getGameTime()));
    }

    private static void render(Camera camera, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !live.isEmpty()) {
            long now = mc.level.getGameTime();
            live.removeIf(tx -> (now - tx.born()) * tx.speed() - 30.0 > tx.reach() || now < tx.born());
            Vec3 cam = camera.getPosition();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = new Matrix4f();

            for (TracerRenderer.Tracer t : live) {
                double head = ((float)(now - t.born()) + partialTick) * t.speed();
                double tip = Math.min(head, t.reach());
                Vec3 b = t.from().add(t.dir().scale(tip)).subtract(cam);
                double d = b.length();
                double tail = Math.max(0.0, head - Math.min(30.0, Math.max(4.5, d * 0.025)));
                if (!(tail >= tip)) {
                    Vec3 a = t.from().add(t.dir().scale(tail)).subtract(cam);
                    Vec3 side = t.dir().cross(b);
                    if (!(side.lengthSqr() < 1.0E-8)) {
                        side = side.normalize().scale(Math.max(0.045 * (1.0 + d * 0.012), d * 0.0019));

                        for (int w = 0; w < 2; w++) {
                            double s = w == 0 ? 1.0 : -1.0;
                            vertex(vc, m, a.add(side.scale(s)), 255, 120, 30, 0);
                            vertex(vc, m, a.subtract(side.scale(s)), 255, 120, 30, 0);
                            vertex(vc, m, b.subtract(side.scale(s)), 255, 236, 170, 255);
                            vertex(vc, m, b.add(side.scale(s)), 255, 236, 170, 255);
                        }
                    }
                }
            }

            buffers.endBatch(RenderType.lightning());
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.addVertex(m, (float)p.x, (float)p.y, (float)p.z).setColor(r, g, b, a);
    }

    private record Tracer(Vec3 from, Vec3 dir, double speed, double reach, long born) {
    }
}
