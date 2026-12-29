package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.entity.TechnicalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class M2Brass {
    private static final double U = 0.017578125;
    private static final double G = 11.03625;
    private static final double PIVOT_Y = -5.0;
    private static final double PIVOT_Z = 21.5;
    private static final double BED_SIDE = 0.6900000000000001;
    private static final double BED_FRONT = -0.945;
    private static final double BED_BACK = -2.69;
    private static final double FLOOR = 0.825;
    private static final double WALL = 1.3;
    private static final double BASE_R = 0.0087890625;
    private static final double NECK_R = 0.0063281249999999995;
    private static final double BOUNCE_FROM = 0.45;
    private static final double ROLL_CASE = 1.4;
    private static final double ROLL_LINK = 5.0;
    private static final double AIR = 0.2;
    private static final double SLOW = 0.06;
    private static final double SLOW_SPIN = 0.8;
    private static final double CALM = 0.25;
    private static final double STEP = 0.004166666666666667;
    private static final float LIE = 2.0F;
    private static final float SINK = 0.5F;
    private static final float GONE = 4.0F;
    private static final int MOST = 260;
    private static final int SEEN = 64;
    private static final int BRASS = -1720484;
    private static final int LINK = -14013906;
    private static final List<M2Brass.Piece> PIECES = new ArrayList<>();
    private static final Map<TechnicalEntity, Integer> HEARD = new WeakHashMap<>();
    private static final Map<TechnicalEntity, M2Brass.Frame> FRAMES = new IdentityHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static long lastNanos;
    private static final float[][] FACES = new float[][]{
        {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}
    };

    private M2Brass() {
    }

    private static Vector3d vec(Vec3 v) {
        return new Vector3d(v.x, v.y, v.z);
    }

    private static M2Brass.Frame frame(TechnicalEntity t) {
        return FRAMES.computeIfAbsent(t, M2Brass.Frame::new);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                draw(event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        WorldLeft.then(() -> {
            PIECES.clear();
            HEARD.clear();
            FRAMES.clear();
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !mc.isPaused()) {
            FRAMES.clear();

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof TechnicalEntity t && !t.isWreck()) {
                    int heard = t.shotsHeard();
                    int was = HEARD.getOrDefault(t, heard);
                    HEARD.put(t, heard);
                    if (mc.player != null && t.distanceToSqr(mc.player) < 4096.0) {
                        for (int i = 0; i < Math.min(4, heard - was); i++) {
                            throwOut(t);
                        }
                    }
                }
            }
        }
    }

    private static void throwOut(TechnicalEntity t) {
        Vec3 f = t.gunDirection();
        Vec3 up = Vec3.directionFromRotation(-t.gunPitch() - 90.0F, t.bearing());
        Vec3 right = f.cross(up);
        Vec3 pivot = t.trunnion();
        Vec3 drift = t.getDeltaMovement().scale(20.0);
        float sign = RANDOM.nextBoolean() ? 1.0F : -1.0F;
        launch(
            t,
            false,
            pivot,
            f,
            up,
            right,
            drift,
            0.0,
            -4.0,
            10.0,
            uniform(-14.0, 14.0),
            -uniform(85.0, 125.0),
            uniform(-18.0, 26.0),
            new Vector3d(sign * Math.toRadians(uniform(380.0, 900.0)), 0.0, 0.0)
        );
        launch(
            t,
            true,
            pivot,
            f,
            up,
            right,
            drift,
            4.0,
            1.05,
            15.0,
            uniform(105.0, 170.0),
            uniform(15.0, 55.0),
            uniform(-30.0, 30.0),
            new Vector3d(0.0, 0.0, -Math.toRadians(uniform(500.0, 1300.0)))
        );

        while (PIECES.size() > 260) {
            PIECES.remove(0);
        }
    }

    private static double uniform(double a, double b) {
        return a + RANDOM.nextDouble() * (b - a);
    }

    private static void launch(
        TechnicalEntity t,
        boolean link,
        Vec3 pivot,
        Vec3 f,
        Vec3 up,
        Vec3 right,
        Vec3 drift,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz,
        Vector3d spin
    ) {
        Vec3 at = pivot.add(right.scale(x * 0.017578125)).add(up.scale((y - -5.0) * 0.017578125)).subtract(f.scale((z - 21.5) * 0.017578125));
        Vec3 v = right.scale(vx * 0.017578125).add(up.scale(vy * 0.017578125)).subtract(f.scale(vz * 0.017578125));
        M2Brass.Piece p = new M2Brass.Piece(link);
        p.rot.lookAlong(vec(f), vec(up)).conjugate();
        p.spin.set(p.rot.transform(spin));
        M2Brass.Frame bed = frame(t);
        Vector3d h = bed.toBed(vec(at.subtract(bed.o)));
        if (Math.abs(h.x) < 0.6900000000000001 && h.z < -0.945 && h.z > -2.69) {
            p.truck = t;
            p.pos.set(h);
            p.vel.set(bed.toBed(vec(v)));
            p.spin.set(bed.toBed(p.spin));
            p.rot.premul(new Quaterniond(bed.q).conjugate());
        } else {
            p.pos.set(at.x, at.y, at.z);
            p.vel.set(v.x + drift.x, v.y + drift.y, v.z + drift.z);
        }

        PIECES.add(p);
    }

    private static void step(ClientLevel level, double dt) {
        Iterator<M2Brass.Piece> it = PIECES.iterator();

        while (it.hasNext()) {
            M2Brass.Piece p = it.next();
            if (p.truck != null && (p.truck.isRemoved() || p.truck.level() != level)) {
                it.remove();
            } else {
                p.age += (float)dt;
                if (p.age > 4.0F) {
                    it.remove();
                } else if (p.resting) {
                    p.still += (float)dt;
                    if (p.still > 2.0F) {
                        it.remove();
                    }
                } else {
                    M2Brass.Frame bed = p.truck == null ? null : frame(p.truck);
                    if (bed != null) {
                        p.vel.add(bed.toBed(new Vector3d(0.0, -11.03625 * dt, 0.0)));
                    } else {
                        p.vel.y -= 11.03625 * dt;
                    }

                    p.vel.mul(1.0 - 0.2 * dt);
                    p.pos.fma(dt, p.vel);
                    double a = p.spin.length();
                    if (a > 1.0E-6) {
                        p.rot.premul(new Quaterniond().fromAxisAngleRad(p.spin.x / a, p.spin.y / a, p.spin.z / a, a * dt)).normalize();
                    }

                    if (bed != null && leavesBed(p, bed)) {
                        bed = null;
                    }

                    p.touched = false;
                    if (p.link) {
                        for (int i = 0; i < 8; i++) {
                            touch(level, bed, p, (i & 1) == 0 ? -p.hx : p.hx, (i & 2) == 0 ? -p.hy : p.hy, (i & 4) == 0 ? -p.hz : p.hz, 0.0);
                        }
                    } else {
                        touch(level, bed, p, 0.0, 0.0, p.hz, 0.0087890625);
                        touch(level, bed, p, 0.0, 0.0, -p.hz, 0.0063281249999999995);
                    }

                    if (p.touched) {
                        p.spin.mul(Math.max(0.0, 1.0 - p.roll * dt));
                        boolean slow = p.vel.length() < 0.06 && p.spin.length() < 0.8;
                        p.calm = slow ? p.calm + dt : 0.0;
                        if (p.calm > 0.25) {
                            p.resting = true;
                            p.vel.zero();
                            p.spin.zero();
                        }
                    } else {
                        p.calm = 0.0;
                    }

                    if (bed == null && p.pos.y < level.getMinBuildHeight() - 8) {
                        it.remove();
                    }
                }
            }
        }
    }

    private static boolean leavesBed(M2Brass.Piece p, M2Brass.Frame bed) {
        boolean out = Math.abs(p.pos.x) > 0.6900000000000001 || p.pos.z < -2.69;
        boolean far = Math.abs(p.pos.x) > 0.79 || p.pos.z < -2.79;
        if ((!out || !(p.pos.y > 1.3)) && !far) {
            return false;
        } else {
            TechnicalEntity t = p.truck;
            Vector3d at = bed.toWorld(p.pos).add(bed.o.x, bed.o.y, bed.o.z);
            Vec3 drift = t.getDeltaMovement().scale(20.0);
            p.vel.set(bed.toWorld(p.vel)).add(drift.x, drift.y, drift.z);
            p.spin.set(bed.toWorld(p.spin));
            p.rot.premul(bed.q);
            p.pos.set(at);
            p.truck = null;
            return true;
        }
    }

    private static void touch(ClientLevel level, M2Brass.Frame bed, M2Brass.Piece p, double x, double y, double z, double r) {
        if (bed != null) {
            Vector3d c = p.point(x, y, z);
            if (c.y - r < 0.825) {
                hit(p, new Vector3d(c.x, c.y - r, c.z), 0.0, 1.0, 0.0, 0.825 - (c.y - r));
            }

            c = p.point(x, y, z);
            if (c.y < 1.3 && c.x + r > 0.6900000000000001) {
                hit(p, new Vector3d(c.x + r, c.y, c.z), -1.0, 0.0, 0.0, c.x + r - 0.6900000000000001);
            }

            c = p.point(x, y, z);
            if (c.y < 1.3 && c.x - r < -0.6900000000000001) {
                hit(p, new Vector3d(c.x - r, c.y, c.z), 1.0, 0.0, 0.0, -0.6900000000000001 - (c.x - r));
            }

            c = p.point(x, y, z);
            if (c.y < 1.3 && c.z - r < -2.69) {
                hit(p, new Vector3d(c.x, c.y, c.z - r), 0.0, 0.0, 1.0, -2.69 - (c.z - r));
            }

            c = p.point(x, y, z);
            if (c.z + r > -0.945) {
                hit(p, new Vector3d(c.x, c.y, c.z + r), 0.0, 0.0, -1.0, c.z + r - -0.945);
            }
        } else {
            Vector3d cx = p.point(x, y, z);
            double qx = cx.x;
            double qy = cx.y - r;
            double qz = cx.z;
            BlockPos at = BlockPos.containing(qx, qy, qz);
            BlockState state = level.getBlockState(at);
            if (!state.isAir()) {
                VoxelShape shape = state.getCollisionShape(level, at);
                if (!shape.isEmpty()) {
                    for (AABB b : shape.toAabbs()) {
                        double x0 = at.getX() + b.minX;
                        double x1 = at.getX() + b.maxX;
                        double y0 = at.getY() + b.minY;
                        double y1 = at.getY() + b.maxY;
                        double z0 = at.getZ() + b.minZ;
                        double z1 = at.getZ() + b.maxZ;
                        if (!(qx <= x0) && !(qx >= x1) && !(qy <= y0) && !(qy >= y1) && !(qz <= z0) && !(qz >= z1)) {
                            double depth = solid(level, qx, y1 + 0.001, qz) ? Double.MAX_VALUE : y1 - qy;
                            int nx = 0;
                            int ny = 1;
                            int nz = 0;
                            if (x1 - qx < depth && !solid(level, x1 + 0.001, qy, qz)) {
                                depth = x1 - qx;
                                nx = 1;
                                ny = 0;
                            }

                            if (qx - x0 < depth && !solid(level, x0 - 0.001, qy, qz)) {
                                depth = qx - x0;
                                nx = -1;
                                ny = 0;
                            }

                            if (z1 - qz < depth && !solid(level, qx, qy, z1 + 0.001)) {
                                depth = z1 - qz;
                                nx = 0;
                                ny = 0;
                                nz = 1;
                            }

                            if (qz - z0 < depth && !solid(level, qx, qy, z0 - 0.001)) {
                                depth = qz - z0;
                                nx = 0;
                                ny = 0;
                                nz = -1;
                            }

                            if (depth == Double.MAX_VALUE) {
                                depth = y1 - qy;
                            }

                            hit(p, new Vector3d(qx, qy, qz), nx, ny, nz, depth);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static boolean solid(ClientLevel level, double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        BlockState state = level.getBlockState(at);
        if (state.isAir()) {
            return false;
        } else {
            for (AABB b : state.getCollisionShape(level, at).toAabbs()) {
                if (b.contains(x - at.getX(), y - at.getY(), z - at.getZ())) {
                    return true;
                }
            }

            return false;
        }
    }

    private static void hit(M2Brass.Piece p, Vector3d q, double nx, double ny, double nz, double depth) {
        Vector3d n = new Vector3d(nx, ny, nz);
        Vector3d r = new Vector3d(q).sub(p.pos);
        p.pos.fma(depth, n);
        p.touched = true;
        Vector3d vc = new Vector3d(p.spin).cross(r).add(p.vel);
        double vn = vc.dot(n);
        if (!(vn >= 0.0)) {
            double e = -vn > 0.45 ? p.bounce : 0.0;
            double kn = 1.0 + n.dot(p.invInertia(new Vector3d(r).cross(n)).cross(r));
            double jn = -(1.0 + e) * vn / kn;
            push(p, r, new Vector3d(n).mul(jn));
            vc = new Vector3d(p.spin).cross(r).add(p.vel);
            Vector3d slide = new Vector3d(vc).fma(-vc.dot(n), n);
            double s = slide.length();
            if (s > 1.0E-9) {
                Vector3d t = slide.div(s);
                double kt = 1.0 + t.dot(p.invInertia(new Vector3d(r).cross(t)).cross(r));
                double jt = Math.min(s / kt, p.grip * jn);
                push(p, r, t.mul(-jt));
            }
        }
    }

    private static void push(M2Brass.Piece p, Vector3d r, Vector3d j) {
        p.vel.add(j);
        p.spin.add(p.invInertia(new Vector3d(r).cross(j)));
    }

    private static void draw(Vec3 cam, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        long now = Util.getNanos();
        double dt = lastNanos == 0L ? 0.0 : Math.min(0.1, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        if (level != null && !PIECES.isEmpty()) {
            if (!mc.isPaused()) {
                for (double left = dt; left > 1.0E-5; left -= 0.004166666666666667) {
                    step(level, Math.min(left, 0.004166666666666667));
                }
            }

            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(ThermalSight.BLANK));
            PoseStack pose = new PoseStack();
            Vector4f v = new Vector4f();
            Vector3f n = new Vector3f();

            for (M2Brass.Piece p : PIECES) {
                Quaterniond rot = new Quaterniond(p.rot);
                Vec3 at;
                if (p.truck != null) {
                    TechnicalEntity t = p.truck;
                    M2Brass.Frame bed = frame(t);
                    Quaterniond turn = new Quaterniond()
                        .rotateY(-Mth.wrapDegrees(Mth.rotLerp(partialTick, t.yRotO, t.getYRot()) - t.getYRot()) * (float) (Math.PI / 180.0));
                    Vector3d w = bed.toWorld(p.pos).add(bed.o.x - t.getX(), bed.o.y - t.getY(), bed.o.z - t.getZ());
                    turn.transform(w);
                    at = t.getPosition(partialTick).add(w.x, w.y, w.z);
                    rot.premul(bed.q).premul(turn);
                } else {
                    at = new Vec3(p.pos.x, p.pos.y, p.pos.z);
                }

                if (!(at.distanceToSqr(cam) > 4096.0)) {
                    float shrink = Math.min(p.still > 1.5F ? 1.0F - (p.still - 1.5F) / 0.5F : 1.0F, p.age > 3.5F ? 1.0F - (p.age - 3.5F) / 0.5F : 1.0F);
                    pose.pushPose();
                    pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
                    pose.mulPose(new Quaternionf((float)rot.x, (float)rot.y, (float)rot.z, (float)rot.w));
                    pose.scale(shrink, shrink, shrink);
                    box(
                        buffer,
                        pose.last().pose(),
                        pose.last().normal(),
                        p.hx,
                        p.hy,
                        p.hz,
                        p.link ? -14013906 : -1720484,
                        LevelRenderer.getLightColor(level, BlockPos.containing(at)),
                        v,
                        n
                    );
                    pose.popPose();
                }
            }

            buffers.endBatch(RenderType.entityCutoutNoCull(ThermalSight.BLANK));
        }
    }

    private static void box(VertexConsumer buffer, Matrix4f m4, Matrix3f m3, float hx, float hy, float hz, int colour, int light, Vector4f v, Vector3f n) {
        for (float[] f : FACES) {
            float[] a = f[0] != 0.0F ? new float[]{0.0F, 1.0F, 0.0F} : new float[]{1.0F, 0.0F, 0.0F};
            float[] b = new float[]{f[1] * a[2] - f[2] * a[1], f[2] * a[0] - f[0] * a[2], f[0] * a[1] - f[1] * a[0]};
            float shade = f[1] > 0.0F ? 1.0F : (f[1] < 0.0F ? 0.55F : (f[0] != 0.0F ? 0.8F : 0.7F));
            int c = 0xFF000000 | (int)((colour >> 16 & 0xFF) * shade) << 16 | (int)((colour >> 8 & 0xFF) * shade) << 8 | (int)((colour & 0xFF) * shade);
            m3.transform(n.set(f[0], f[1], f[2]));
            float[][] corners = new float[][]{{-1.0F, -1.0F}, {1.0F, -1.0F}, {1.0F, 1.0F}, {-1.0F, 1.0F}};

            for (float[] k : corners) {
                float x = (f[0] + a[0] * k[0] + b[0] * k[1]) * hx;
                float y = (f[1] + a[1] * k[0] + b[1] * k[1]) * hy;
                float z = (f[2] + a[2] * k[0] + b[2] * k[1]) * hz;
                m4.transform(v.set(x, y, z, 1.0F));
                buffer.addVertex(v.x(), v.y(), v.z(), c, 0.5F, 0.5F, OverlayTexture.NO_OVERLAY, light, n.x(), n.y(), n.z());
            }
        }
    }

    private static final class Frame {
        final Vec3 o;
        final Vector3d x;
        final Vector3d y;
        final Vector3d z;
        final Quaterniond q;

        Frame(TechnicalEntity t) {
            Vec3 c = t.onHull(0.0, 0.0, 0.0);
            this.o = t.position().add(c);
            this.x = M2Brass.vec(t.onHull(-1.0, 0.0, 0.0).subtract(c));
            this.y = M2Brass.vec(t.onHull(0.0, 1.0, 0.0).subtract(c));
            this.z = M2Brass.vec(t.onHull(0.0, 0.0, 1.0).subtract(c));
            this.q = new Matrix3d(this.x, this.y, this.z).getNormalizedRotation(new Quaterniond());
        }

        Vector3d toWorld(Vector3d v) {
            return new Vector3d(this.x).mul(v.x).add(new Vector3d(this.y).mul(v.y)).add(new Vector3d(this.z).mul(v.z));
        }

        Vector3d toBed(Vector3d w) {
            return new Vector3d(this.x.dot(w), this.y.dot(w), this.z.dot(w));
        }
    }

    private static final class Piece {
        final boolean link;
        final float hx;
        final float hy;
        final float hz;
        final Vector3d invI;
        final double bounce;
        final double grip;
        final double roll;
        TechnicalEntity truck;
        final Vector3d pos = new Vector3d();
        final Vector3d vel = new Vector3d();
        final Vector3d spin = new Vector3d();
        final Quaterniond rot = new Quaterniond();
        float still;
        float age;
        double calm;
        boolean resting;
        boolean touched;

        Piece(boolean link) {
            this.link = link;
            this.hx = (float)(link ? 0.017578125 : 0.0087890625);
            this.hy = 0.0087890625F;
            this.hz = (float)(link ? 0.017578125 : 0.052734375);
            if (link) {
                double a = 4.0F * this.hx * this.hx;
                double b = 4.0F * this.hy * this.hy;
                double c = 4.0F * this.hz * this.hz;
                this.invI = new Vector3d(12.0 / (b + c), 12.0 / (a + c), 12.0 / (a + b));
            } else {
                double r2 = 7.724762E-5F;
                double l2 = 4.0 * this.hz * this.hz;
                double across = (3.0 * r2 + l2) / 12.0;
                this.invI = new Vector3d(1.0 / across, 1.0 / across, 2.0 / r2);
            }

            this.bounce = link ? M2Brass.uniform(0.15, 0.25) : M2Brass.uniform(0.25, 0.4);
            this.grip = link ? 0.65 : 0.45;
            this.roll = link ? 5.0 : 1.4;
        }

        Vector3d invInertia(Vector3d w) {
            Vector3d b = new Quaterniond(this.rot).conjugate().transform(new Vector3d(w));
            b.mul(this.invI);
            return this.rot.transform(b);
        }

        Vector3d point(double x, double y, double z) {
            return this.rot.transform(new Vector3d(x, y, z)).add(this.pos);
        }
    }
}
