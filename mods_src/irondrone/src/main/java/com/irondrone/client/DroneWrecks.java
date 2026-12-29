package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.registry.ModParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public final class DroneWrecks {
    private static final int LIE = 6000;
    private static final int SINK = 40;
    private static final int FLY_MOST = 1200;
    private static final int MOST = 600;
    private static final double SEEN = 160.0;
    private static final double SMOKE_SEEN = 128.0;
    private static final double GRAVITY = 0.06;
    private static final float LONG = 1.2F;
    private static final float LENGTH = 0.8F;
    private static final int LENGTHS = 6;
    private static final float CHAR_R = 0.24F;
    private static final float CHAR_G = 0.21F;
    private static final float CHAR_B = 0.19F;
    private static final float KEPT_AIR = 0.7F;
    private static final float KEPT_GROUND = 0.55F;
    private static final Map<String, DroneWrecks.Kit> KITS = new HashMap<>();
    private static final List<DroneWrecks.Piece> PIECES = new ArrayList<>();
    private static final Map<GuidedMunition, DroneWrecks.Wreck> WRECKS = new WeakHashMap<>();
    @Nullable
    private static ClientLevel seenLevel;
    private static Vec3 eye = Vec3.ZERO;
    private static final float MIN_HALF = 0.03F;
    private static final int SUBSTEPS = 4;
    private static final int PASSES = 4;
    private static final double RESTITUTION = 0.35;
    private static final double BOUNCE_FROM = 0.08;
    private static final double FRICTION = 0.6;
    private static final float AIR_SPIN = 0.99F;
    private static final float GROUND_SPIN = 0.9F;
    private static final float MAX_SPIN = 1.2F;
    private static final double CALM_WAY = 0.01;
    private static final double CALM_SPIN = 0.025;
    private static final int CALM_TICKS = 10;
    private static final double KICK_SEEN = 96.0;
    private static final float WELD = 9.765625E-4F;

    private DroneWrecks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                draw(event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false), event.getFrustum());
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            PIECES.clear();
            WRECKS.clear();
        });
    }

    static void clear() {
        KITS.clear();
    }

    static void tick(GuidedMunition m) {
        DroneWrecks.Wreck w = WRECKS.get(m);
        if (m.getState() == GuidedMunition.State.FALLING
            && m.wing(GuidedMunition.PartKind.WING_RIGHT) == GuidedMunition.WingState.OFF
            && m.wing(GuidedMunition.PartKind.WING_LEFT) == GuidedMunition.WingState.OFF) {
            if (w == null) {
                WRECKS.put(m, w = new DroneWrecks.Wreck());
            }

            if (!w.tumbling) {
                w.tumbling = true;
                RandomSource r = RandomSource.create(m.getId() * 31L + 7L);
                DroneWrecks.Kit kit = kit(m);
                float length = kit != null ? kit.length : 2.0F;
                w.most = Mth.clamp(0.9F / length, 0.1F, 0.45F);
                if (length > 6.0F) {
                    w.axis.set((float)r.nextGaussian() * 0.25F, 1.0F, (float)r.nextGaussian() * 0.3F);
                } else {
                    w.axis.set(r.nextBoolean() ? 1.0F : -1.0F, (float)r.nextGaussian() * 0.4F, (float)r.nextGaussian() * 0.4F);
                }

                w.axis.normalize();
            }

            w.angleO = w.angle;
            w.rate = Math.min(w.most, w.rate + w.most / 12.0F);
            w.angle = w.angle + w.rate;
        } else {
            if (w != null) {
                w.angleO = w.angle;
            }
        }
    }

    @Nullable
    public static Quaternionf tumble(GuidedMunition m, float partialTick) {
        DroneWrecks.Wreck w = WRECKS.get(m);
        return w != null && w.tumbling ? new Quaternionf().rotationAxis(Mth.lerp(partialTick, w.angleO, w.angle), w.axis) : null;
    }

    public static boolean broken(GuidedMunition m) {
        DroneWrecks.Wreck w = WRECKS.get(m);
        return w != null && w.broken;
    }

    public static boolean wingGone(GuidedMunition m, GuidedMunition.PartKind side) {
        if (m.wing(side) == GuidedMunition.WingState.OFF) {
            return true;
        } else {
            DroneWrecks.Wreck w = WRECKS.get(m);
            return w != null && (side == GuidedMunition.PartKind.WING_RIGHT ? w.rightGone : w.leftGone);
        }
    }

    private static DroneWrecks.Wreck wreck(GuidedMunition m) {
        return WRECKS.computeIfAbsent(m, k -> new DroneWrecks.Wreck());
    }

    static void wingOff(GuidedMunition m, GuidedMunition.PartKind side) {
        DroneWrecks.Wreck w = wreck(m);
        if (side == GuidedMunition.PartKind.WING_RIGHT ? !w.rightGone : !w.leftGone) {
            DroneWrecks.Kit kit = kit(m);
            DroneWrecks.Shape shape = kit == null ? null : kit.wings.get(side == GuidedMunition.PartKind.WING_RIGHT ? "wing_right" : "wing_left");
            if (shape != null) {
                RandomSource r = m.level().random;
                Quaternionf pose = pose(m);
                Vec3 base = base(m);
                Vec3 v = m.seenVelocity();
                DroneWrecks.Piece p = place(m, kit, shape, pose, base);
                Vec3 out = new Vec3(p.x - base.x, 0.0, p.z - base.z);
                out = out.lengthSqr() < 1.0E-4 ? Vec3.ZERO : out.normalize();
                Vec3 pv = v.scale(0.75).add(out.scale(0.12 + r.nextDouble() * 0.1)).add(0.0, 0.05 + r.nextDouble() * 0.06, 0.0);
                p.vx = pv.x;
                p.vy = pv.y;
                p.vz = pv.z;
                spin(p, r, 0.25F + r.nextFloat() * 0.25F);
                p.burn = 50 + r.nextInt(90);
                p.shade = 0.8F + r.nextFloat() * 0.15F;
                add(p);
            }

            if (side == GuidedMunition.PartKind.WING_RIGHT) {
                w.rightGone = true;
            } else {
                w.leftGone = true;
            }
        }
    }

    static void burst(GuidedMunition m, boolean ground) {
        DroneWrecks.Wreck w = wreck(m);
        DroneWrecks.Kit kit = kit(m);
        if (!w.broken && kit != null) {
            w.broken = true;
            RandomSource r = m.level().random;
            Quaternionf pose = pose(m);
            Vec3 base = base(m);
            Vec3 v = m.seenVelocity();
            float kept = ground ? 0.55F : 0.7F;

            for (DroneWrecks.Shape s : kit.pieces) {
                if (on(m, s) && !(r.nextFloat() > kept)) {
                    DroneWrecks.Piece p = place(m, kit, s, pose, base);
                    Vec3 out = new Vec3(p.x - base.x, p.y - base.y, p.z - base.z);
                    out = (out.lengthSqr() < 1.0E-4 ? unit(r) : out.normalize()).add(unit(r).scale(0.6)).normalize();
                    if (ground) {
                        out = new Vec3(out.x, Math.abs(out.y) * 0.8 + 0.45, out.z).normalize();
                    }

                    Vec3 pv = v.scale(ground ? 0.15 : 0.6).add(out.scale((0.22 + r.nextDouble() * 0.4) * flung(s))).add(0.0, 0.06, 0.0);
                    p.vx = pv.x;
                    p.vy = pv.y;
                    p.vz = pv.z;
                    spin(p, r, (0.2F + r.nextFloat() * 0.5F) * spun(s));
                    p.burn = r.nextFloat() < 0.4F ? 40 + r.nextInt(100) : 0;
                    p.shade = (0.5F + r.nextFloat() * 0.35F) * (p.burn > 0 ? 0.8F : 1.0F);
                    add(p);
                }
            }
        } else {
            w.broken = true;
        }
    }

    static void crash(GuidedMunition m) {
        DroneWrecks.Wreck w = wreck(m);
        DroneWrecks.Kit kit = kit(m);
        if (!w.broken && kit != null) {
            w.broken = true;
            RandomSource r = m.level().random;
            Quaternionf pose = pose(m);
            Vec3 base = base(m);
            Vec3 v = m.seenVelocity();
            Vec3 along = new Vec3(v.x, 0.0, v.z);
            double fall = Math.min(1.0, Math.abs(v.y) + 0.3);

            for (DroneWrecks.Shape s : kit.pieces) {
                if (on(m, s)) {
                    DroneWrecks.Piece p = place(m, kit, s, pose, base);
                    Vec3 out = new Vec3(p.x - base.x, 0.0, p.z - base.z);
                    out = out.lengthSqr() < 1.0E-4 ? new Vec3(r.nextGaussian(), 0.0, r.nextGaussian()).normalize() : out.normalize();
                    double k = flung(s);
                    Vec3 pv = along.scale(0.25 + r.nextDouble() * 0.4)
                        .add(out.scale((0.05 + r.nextDouble() * 0.15) * k))
                        .add(0.0, (0.12 + r.nextDouble() * 0.25) * k * fall, 0.0);
                    p.vx = pv.x;
                    p.vy = pv.y;
                    p.vz = pv.z;
                    spin(p, r, (0.15F + r.nextFloat() * 0.35F) * spun(s));
                    boolean body = s.size > 0.35F && Arrays.asList(s.bones).contains("body");
                    p.burn = body ? 200 + r.nextInt(400) : (r.nextFloat() < 0.25F ? 40 + r.nextInt(100) : 0);
                    p.shade = (0.6F + r.nextFloat() * 0.3F) * (p.burn > 0 ? 0.85F : 1.0F);
                    add(p);
                }
            }
        } else {
            w.broken = true;
        }
    }

    private static boolean on(GuidedMunition m, DroneWrecks.Shape s) {
        for (String bone : s.bones) {
            if (bone.equals("wing_right") && wingGone(m, GuidedMunition.PartKind.WING_RIGHT)
                || bone.equals("wing_left") && wingGone(m, GuidedMunition.PartKind.WING_LEFT)
                || bone.equals("booster") && m.getState() != GuidedMunition.State.LAUNCH) {
                return false;
            }
        }

        return true;
    }

    private static Quaternionf pose(GuidedMunition m) {
        Quaternionf q = new Quaternionf()
            .rotationY((180.0F - m.getYRot()) * (float) (Math.PI / 180.0))
            .rotateX(-m.drawnPitch(1.0F) * (float) (Math.PI / 180.0))
            .rotateZ(-m.getRoll(1.0F) * (float) (Math.PI / 180.0));
        Quaternionf t = tumble(m, 1.0F);
        return t == null ? q : q.mul(t);
    }

    private static Vec3 base(GuidedMunition m) {
        return m.position().add(m.drawnOffset(1.0F)).add(0.0, m.spec().centerY(), 0.0);
    }

    private static DroneWrecks.Piece place(GuidedMunition m, DroneWrecks.Kit kit, DroneWrecks.Shape shape, Quaternionf pose, Vec3 base) {
        Vector3f c = pose.transform(new Vector3f(shape.centre).sub(0.0F, (float)m.spec().centerY(), 0.0F));
        DroneWrecks.Piece p = new DroneWrecks.Piece(shape, kit.texture, m.level().random.nextInt(20));
        p.x = base.x + c.x;
        p.y = base.y + c.y;
        p.z = base.z + c.z;
        p.rot.set(pose);

        for (int i = 0; i < 12 && !m.level().noCollision(p.box()); i++) {
            p.y += 0.2;
        }

        p.xo = p.x;
        p.yo = p.y;
        p.zo = p.z;
        p.rotO.set(p.rot);
        return p;
    }

    private static double flung(DroneWrecks.Shape s) {
        return Mth.clamp(0.45 / (s.size + 0.15), 0.5, 1.8);
    }

    private static float spun(DroneWrecks.Shape s) {
        return Mth.clamp(0.3F / (s.size + 0.1F), 0.3F, 2.0F);
    }

    private static void spin(DroneWrecks.Piece p, RandomSource r, float rate) {
        p.spin.set((float)r.nextGaussian(), (float)r.nextGaussian(), (float)r.nextGaussian());
        if (p.spin.lengthSquared() < 1.0E-6F) {
            p.spin.set(1.0F, 0.0F, 0.0F);
        }

        p.spin.normalize().mul(rate);
    }

    private static Vec3 unit(RandomSource r) {
        Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
        return v.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : v.normalize();
    }

    private static void add(DroneWrecks.Piece p) {
        if (PIECES.size() >= 600) {
            PIECES.remove(0);
        }

        PIECES.add(p);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != seenLevel) {
            PIECES.clear();
            WRECKS.clear();
            seenLevel = level;
        }

        if (level != null && !mc.isPaused() && !PIECES.isEmpty()) {
            eye = mc.gameRenderer.getMainCamera().getPosition();
            List<Entity> movers = new ArrayList<>();

            for (Entity e : level.entitiesForRendering()) {
                if ((e instanceof LivingEntity || e instanceof GroundVehicle) && !e.isSpectator() && e.distanceToSqr(eye) < 9216.0) {
                    double mx = e.getX() - e.xo;
                    double my = e.getY() - e.yo;
                    double mz = e.getZ() - e.zo;
                    if (mx * mx + my * my + mz * mz > 9.0E-4 && mx * mx + my * my + mz * mz < 16.0) {
                        movers.add(e);
                    }
                }
            }

            if (!movers.isEmpty()) {
                for (DroneWrecks.Piece p : PIECES) {
                    for (Entity ex : movers) {
                        kicked(level, p, ex);
                    }
                }
            }

            PIECES.removeIf(px -> !step(level, px));
        }
    }

    private static boolean step(ClientLevel level, DroneWrecks.Piece p) {
        p.xo = p.x;
        p.yo = p.y;
        p.zo = p.z;
        p.rotO.set(p.rot);
        p.age++;
        if (!(p.y < level.getMinBuildHeight() - 32) && (p.still < 0 || ++p.still <= 6000)) {
            if (p.still < 0) {
                fly(level, p);
                if (p.still < 0 && p.age > 1200) {
                    rest(p);
                }
            } else {
                lie(level, p);
            }

            if (p.burn > 0) {
                burn(level, p);
            }

            return true;
        } else {
            return false;
        }
    }

    private static void fly(ClientLevel level, DroneWrecks.Piece p) {
        boolean wet = !level.getFluidState(BlockPos.containing(p.x, p.y, p.z)).isEmpty();
        if (wet) {
            p.burn = 0;
        }

        DroneWrecks.Shape s = p.shape;
        Vector3f face = p.rot.transform(new Vector3f(s.flat == 0 ? 1.0F : 0.0F, s.flat == 1 ? 1.0F : 0.0F, s.flat == 2 ? 1.0F : 0.0F));
        double vn = p.vx * face.x + p.vy * face.y + p.vz * face.z;
        double along = wet ? 0.8 : (s.plate ? 0.99 : s.drag);
        double across = wet ? 0.7 : (s.plate ? 0.8 : s.drag);
        p.vx = (p.vx - vn * face.x) * along + vn * face.x * across;
        p.vy = (p.vy - vn * face.y) * along + vn * face.y * across;
        p.vz = (p.vz - vn * face.z) * along + vn * face.z * across;
        p.spin.mul(wet ? 0.85F : 0.99F);
        double dt = 0.25;
        double fall = (wet ? 0.015 : 0.06) * dt;
        double hardest = 0.0;
        boolean touched = false;
        MutableBlockPos pos = new MutableBlockPos();
        Quaternionf was = new Quaternionf();
        Vector3f c = new Vector3f();
        Vector3f c0 = new Vector3f();
        double[][] contacts = new double[8][];

        for (int step = 0; step < 4; step++) {
            p.vy -= fall;
            double x0 = p.x;
            double y0 = p.y;
            double z0 = p.z;
            was.set(p.rot);
            p.x = p.x + p.vx * dt;
            p.y = p.y + p.vy * dt;
            p.z = p.z + p.vz * dt;
            float w = p.spin.length();
            if (w > 1.0E-6F) {
                p.rot.premul(new Quaternionf().rotationAxis(w * (float)dt, p.spin.x / w, p.spin.y / w, p.spin.z / w)).normalize();
            }

            p.inv.set(p.rot).conjugate();
            int n = 0;
            double upX = 0.0;
            double upY = 0.0;
            double upZ = 0.0;
            double downX = 0.0;
            double downY = 0.0;
            double downZ = 0.0;
            double ground = -Double.MAX_VALUE;

            for (int i = 0; i < 8; i++) {
                corner(p.rot, p, i, c);
                corner(was, p, i, c0);
                double[] in = into(level, pos, p.x + c.x, p.y + c.y, p.z + c.z, x0 + c0.x, y0 + c0.y, z0 + c0.z);
                if (in != null) {
                    if (in[2] > 0.7 && p.vy <= 0.02) {
                        ground = Math.max(ground, p.y + c.y + in[0]);
                    }

                    double ox = in[1] * in[0];
                    double oy = in[2] * in[0];
                    double oz = in[3] * in[0];
                    upX = Math.max(upX, ox);
                    upY = Math.max(upY, oy);
                    upZ = Math.max(upZ, oz);
                    downX = Math.min(downX, ox);
                    downY = Math.min(downY, oy);
                    downZ = Math.min(downZ, oz);
                    contacts[n++] = new double[]{c.x, c.y, c.z, in[1], in[2], in[3], 0.0, 0.0};
                }
            }

            if (ground > -Double.MAX_VALUE) {
                landOn(level, p, ground, Math.max(hardest, -p.vy));
                return;
            }

            if (n != 0) {
                touched = true;
                p.x += (upX + downX) * 0.8;
                p.y += (upY + downY) * 0.8;
                p.z += (upZ + downZ) * 0.8;

                for (int ix = 0; ix < n; ix++) {
                    double[] k = contacts[ix];
                    double into = dot(atCorner(p, k[0], k[1], k[2]), k[3], k[4], k[5]);
                    hardest = Math.max(hardest, -into);
                    k[7] = into < -0.08 ? -0.35 * into : 0.0;
                }

                for (int pass = 0; pass < 4; pass++) {
                    for (int ix = 0; ix < n; ix++) {
                        press(p, contacts[ix]);
                    }
                }

                for (int ix = 0; ix < n; ix++) {
                    grip(p, contacts[ix]);
                }

                for (int ix = 0; ix < n; ix++) {
                    press(p, contacts[ix]);
                }

                if (p.spin.lengthSquared() > 1.44F) {
                    p.spin.normalize(1.2F);
                }
            }
        }

        if (touched) {
            p.spin.mul(0.9F);
        }

        if (hardest > 0.35) {
            knock(level, p, hardest);
        }

        if (!touched || !(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz < 1.0E-4) || !(p.spin.lengthSquared() < 6.250000000000001E-4)) {
            p.calm = 0;
        } else if (++p.calm >= 10) {
            rest(p);
        }
    }

    private static void corner(Quaternionf q, DroneWrecks.Piece p, int i, Vector3f out) {
        q.transform(out.set((i & 1) == 0 ? -p.ex : p.ex, (i & 2) == 0 ? -p.ey : p.ey, (i & 4) == 0 ? -p.ez : p.ez));
    }

    private static double[] atCorner(DroneWrecks.Piece p, double rx, double ry, double rz) {
        Vector3f w = p.spin;
        return new double[]{p.vx + w.y * rz - w.z * ry, p.vy + w.z * rx - w.x * rz, p.vz + w.x * ry - w.y * rx};
    }

    private static double dot(double[] a, double x, double y, double z) {
        return a[0] * x + a[1] * y + a[2] * z;
    }

    private static Vector3f eased(DroneWrecks.Piece p, Vector3f v) {
        p.inv.transform(v);
        v.mul(p.ix, p.iy, p.iz);
        return p.rot.transform(v);
    }

    private static double give(DroneWrecks.Piece p, double rx, double ry, double rz, double dx, double dy, double dz) {
        Vector3f a = new Vector3f((float)(ry * dz - rz * dy), (float)(rz * dx - rx * dz), (float)(rx * dy - ry * dx));
        return 1.0F + a.dot(eased(p, new Vector3f(a)));
    }

    private static void push(DroneWrecks.Piece p, double rx, double ry, double rz, double jx, double jy, double jz) {
        p.vx += jx;
        p.vy += jy;
        p.vz += jz;
        p.spin.add(eased(p, new Vector3f((float)(ry * jz - rz * jy), (float)(rz * jx - rx * jz), (float)(rx * jy - ry * jx))));
    }

    private static void press(DroneWrecks.Piece p, double[] k) {
        double into = dot(atCorner(p, k[0], k[1], k[2]), k[3], k[4], k[5]);
        double total = Math.max(0.0, k[6] + (k[7] - into) / give(p, k[0], k[1], k[2], k[3], k[4], k[5]));
        double j = total - k[6];
        k[6] = total;
        push(p, k[0], k[1], k[2], k[3] * j, k[4] * j, k[5] * j);
    }

    private static void grip(DroneWrecks.Piece p, double[] k) {
        if (!(k[6] <= 0.0)) {
            double[] v = atCorner(p, k[0], k[1], k[2]);
            double into = dot(v, k[3], k[4], k[5]);
            double tx = v[0] - into * k[3];
            double ty = v[1] - into * k[4];
            double tz = v[2] - into * k[5];
            double slide = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (!(slide < 1.0E-6)) {
                tx /= slide;
                ty /= slide;
                tz /= slide;
                double j = Math.min(slide / give(p, k[0], k[1], k[2], tx, ty, tz), 0.6 * k[6]);
                push(p, k[0], k[1], k[2], -tx * j, -ty * j, -tz * j);
            }
        }
    }

    @Nullable
    private static double[] into(ClientLevel level, MutableBlockPos pos, double x, double y, double z, double x0, double y0, double z0) {
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        BlockState state = level.getBlockState(pos.set(bx, by, bz));
        if (state.isAir()) {
            return null;
        } else {
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                return null;
            } else {
                double[] at = new double[]{x - bx, y - by, z - bz};
                double[] was = new double[]{x0 - bx, y0 - by, z0 - bz};

                for (AABB b : shape.toAabbs()) {
                    double[] lo = new double[]{b.minX, b.minY, b.minZ};
                    double[] hi = new double[]{b.maxX, b.maxY, b.maxZ};
                    boolean inside = true;

                    for (int a = 0; a < 3; a++) {
                        inside &= at[a] > lo[a] && at[a] < hi[a];
                    }

                    if (inside) {
                        double[] entered = null;
                        double[] nearest = null;
                        double latest = -1.0;
                        double least = Double.MAX_VALUE;

                        for (int f = 0; f < 6; f++) {
                            int a = f >> 1;
                            boolean out = (f & 1) == 1;
                            double edge = out ? hi[a] : lo[a];
                            if (out ? edge >= 1.0 : edge <= 0.0) {
                                pos.set(bx + (a == 0 ? (out ? 1 : -1) : 0), by + (a == 1 ? (out ? 1 : -1) : 0), bz + (a == 2 ? (out ? 1 : -1) : 0));
                                if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
                                    continue;
                                }
                            }

                            double depth = out ? edge - at[a] : at[a] - edge;
                            double[] way = new double[]{depth, a == 0 ? (out ? 1 : -1) : 0.0, a == 1 ? (out ? 1 : -1) : 0.0, a == 2 ? (out ? 1 : -1) : 0.0};
                            if (out ? !(was[a] >= edge) : !(was[a] <= edge)) {
                                double cost = depth - (a == 1 && out ? 0.2 : 0.0);
                                if (cost < least) {
                                    least = cost;
                                    nearest = way;
                                }
                            } else {
                                double t = (was[a] - edge) / (was[a] - at[a]);
                                if (t > latest) {
                                    latest = t;
                                    entered = way;
                                }
                            }
                        }

                        if (entered != null) {
                            return entered;
                        }

                        return nearest != null ? nearest : new double[]{hi[1] - at[1], 0.0, 1.0, 0.0};
                    }
                }

                return null;
            }
        }
    }

    private static void landOn(ClientLevel level, DroneWrecks.Piece p, double top, double speed) {
        if (speed > 0.35) {
            knock(level, p, speed);
        }

        rest(p);
        DroneWrecks.Shape s = p.shape;
        p.settle = flat(p.rot, s);
        p.y = top + (s.flat == 0 ? p.ex : (s.flat == 1 ? p.ey : p.ez)) + 0.002;
    }

    private static Quaternionf flat(Quaternionf rot, DroneWrecks.Shape s) {
        Vector3f now = rot.transform(new Vector3f(s.flat == 0 ? 1.0F : 0.0F, s.flat == 1 ? 1.0F : 0.0F, s.flat == 2 ? 1.0F : 0.0F));
        return new Quaternionf().rotationTo(now, new Vector3f(0.0F, now.y >= 0.0F ? 1.0F : -1.0F, 0.0F)).mul(rot);
    }

    private static void rest(DroneWrecks.Piece p) {
        p.still = 0;
        p.calm = 0;
        p.vx = p.vy = p.vz = 0.0;
        p.spin.zero();
    }

    private static void wake(DroneWrecks.Piece p) {
        p.settle = null;
        if (p.still >= 0) {
            p.still = -1;
            p.age = 0;
        }

        p.calm = 0;
    }

    private static void lie(ClientLevel level, DroneWrecks.Piece p) {
        if (p.settle != null) {
            p.rot.slerp(p.settle, 0.35F);
            if (p.still > 12) {
                p.rot.set(p.settle);
                p.settle = null;
            }
        } else if ((p.still + p.seed) % 20 == 0) {
            MutableBlockPos pos = new MutableBlockPos();
            Vector3f c = new Vector3f();

            for (int i = 0; i < 8; i++) {
                corner(p.rot, p, i, c);
                double x = p.x + c.x;
                double y = p.y + c.y;
                double z = p.z + c.z;
                if (into(level, pos, x, y - 0.06, z, x, y + 0.5, z) != null) {
                    return;
                }
            }

            wake(p);
        }
    }

    static void blast(Vec3 c, float power) {
        if (!PIECES.isEmpty() && seenLevel != null) {
            RandomSource r = seenLevel.random;
            double reach = 2.0 + power * 1.6;

            for (DroneWrecks.Piece p : PIECES) {
                double dx = p.x - c.x;
                double dy = p.y - c.y;
                double dz = p.z - c.z;
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (!(d > reach) && p.still < 0) {
                    double hard = (1.0 - d / reach) * power * 0.09 * flung(p.shape);
                    Vec3 out = new Vec3(dx, Math.max(dy, 0.0) + d * 0.5 + 0.3, dz).normalize().scale(hard);
                    p.vx = p.vx + out.x;
                    p.vy = p.vy + out.y;
                    p.vz = p.vz + out.z;
                    p.spin.add((float)(r.nextGaussian() * hard * 1.5), (float)(r.nextGaussian() * hard * 1.5), (float)(r.nextGaussian() * hard * 1.5));
                    wake(p);
                }
            }
        }
    }

    private static void kicked(ClientLevel level, DroneWrecks.Piece p, Entity e) {
        if (p.still < 0) {
            double mx = e.getX() - e.xo;
            double my = e.getY() - e.yo;
            double mz = e.getZ() - e.zo;
            double ox = p.x - e.getX();
            double oz = p.z - e.getZ();
            RandomSource r = level.random;
            double vx;
            double vy;
            double vz;
            double spin;
            if (e instanceof GroundVehicle v) {
                Vec3 f = Vec3.directionFromRotation(0.0F, v.getYRot());
                double along = ox * f.x + oz * f.z;
                double across = -ox * f.z + oz * f.x;
                if (along > v.body.front() + 0.2
                    || along < -v.body.rear() - 0.2
                    || Math.abs(across) > v.body.halfWidth() + 0.2
                    || p.y < v.getY() - 0.5
                    || p.y > v.getY() + v.body.roof()) {
                    return;
                }

                double side = across >= 0.0 ? 1.0 : -1.0;
                double speed = Math.sqrt(mx * mx + mz * mz);
                double aside = 0.08 + speed * 0.4;
                vx = mx * 1.1 - f.z * side * aside;
                vy = 0.1 + speed * 0.5;
                vz = mz * 1.1 + f.x * side * aside;
                spin = 0.3 + speed * 1.5;
            } else {
                AABB b = e.getBoundingBox().inflate(0.1);
                if (!b.intersects(p.box())) {
                    return;
                }

                double d = Math.max(0.05, Math.sqrt(ox * ox + oz * oz));
                vx = mx * 0.9 + ox / d * 0.05;
                vy = 0.05 + Math.abs(my) * 0.3;
                vz = mz * 0.9 + oz / d * 0.05;
                spin = 0.25;
            }

            p.vx = vx;
            p.vy = Math.max(p.vy, vy);
            p.vz = vz;
            p.spin.add((float)(r.nextGaussian() * spin), (float)(r.nextGaussian() * spin), (float)(r.nextGaussian() * spin));
            wake(p);
        }
    }

    private static void knock(ClientLevel level, DroneWrecks.Piece p, double speed) {
        if (!(eye.distanceToSqr(p.x, p.y, p.z) > 16384.0)) {
            RandomSource r = level.random;
            BlockState under = level.getBlockState(BlockPos.containing(p.x, p.y - p.shape.thin - 0.1, p.z));
            if (!under.isAir()) {
                BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, under);

                for (int i = 2 + r.nextInt(4); i > 0; i--) {
                    level.addParticle(dust, p.x, p.y, p.z, r.nextGaussian() * 0.08, 0.08 + r.nextDouble() * 0.12, r.nextGaussian() * 0.08);
                }
            }

            if (speed > 0.7) {
                for (int i = 1 + r.nextInt(2); i > 0; i--) {
                    level.addParticle(
                        (ParticleOptions)ModParticles.SPARK.get(), p.x, p.y, p.z, r.nextGaussian() * 0.12, 0.1 + r.nextDouble() * 0.1, r.nextGaussian() * 0.12
                    );
                }
            }
        }
    }

    private static void burn(ClientLevel level, DroneWrecks.Piece p) {
        p.burn--;
        if (!(eye.distanceToSqr(p.x, p.y, p.z) > 16384.0)) {
            RandomSource r = level.random;
            boolean down = p.still >= 0;
            if (down && p.age % 4 == 0) {
                PixelBlasts.smoke(new Vec3(p.x, p.y + 0.1, p.z), 0.55, 0.22F + r.nextFloat() * 0.08F, 2.2, 0.8);
            }

            if (r.nextFloat() < (down ? 0.12F : 0.3F)) {
                PixelBlasts.flame(new Vec3(p.x, p.y + 0.05, p.z), down ? 0.5 : 0.7, 0.3);
            }
        }
    }

    private static void draw(Vec3 cam, float partialTick, Frustum frustum) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!PIECES.isEmpty() && level != null) {
            Map<ResourceLocation, List<DroneWrecks.Piece>> seen = new LinkedHashMap<>();

            for (DroneWrecks.Piece p : PIECES) {
                double r = p.shape.size + 0.1;
                if (cam.distanceToSqr(p.x, p.y, p.z) < 25600.0 && frustum.isVisible(new AABB(p.x - r, p.y - r, p.z - r, p.x + r, p.y + r, p.z + r))) {
                    seen.computeIfAbsent(p.texture, k -> new ArrayList<>()).add(p);
                }
            }

            if (!seen.isEmpty()) {
                BufferSource buffers = mc.renderBuffers().bufferSource();
                PoseStack pose = new PoseStack();
                Quaternionf q = new Quaternionf();
                Vector4f v = new Vector4f();
                Vector3f n = new Vector3f();

                for (Entry<ResourceLocation, List<DroneWrecks.Piece>> e : seen.entrySet()) {
                    VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(e.getKey()));

                    for (DroneWrecks.Piece px : e.getValue()) {
                        double sink = px.still > 5960 ? (px.still - 5960 + partialTick) / 40.0F * (px.shape.thin * 2.0F + 0.1) : 0.0;
                        pose.pushPose();
                        pose.translate(
                            Mth.lerp(partialTick, px.xo, px.x) - cam.x,
                            Mth.lerp(partialTick, px.yo, px.y) - cam.y - sink,
                            Mth.lerp(partialTick, px.zo, px.z) - cam.z
                        );
                        pose.mulPose(px.rotO.slerp(px.rot, partialTick, q));
                        Matrix4f m4 = pose.last().pose();
                        Matrix3f m3 = pose.last().normal();
                        int light = LevelRenderer.getLightColor(level, BlockPos.containing(px.x, px.y + 0.2, px.z));

                        for (int part = 0; part < 2; part++) {
                            float[] c = part == 0 ? px.shape.corners : px.shape.caps;
                            float cr = part == 0 ? px.shade : px.shade * 0.24F;
                            float cg = part == 0 ? px.shade : px.shade * 0.21F;
                            float cb = part == 0 ? px.shade : px.shade * 0.19F;
                            int colour = 0xFF000000 | (int)(cr * 255.0F) << 16 | (int)(cg * 255.0F) << 8 | (int)(cb * 255.0F);

                            for (int i = 0; i < c.length; i += 8) {
                                m4.transform(v.set(c[i], c[i + 1], c[i + 2], 1.0F));
                                m3.transform(n.set(c[i + 5], c[i + 6], c[i + 7]));
                                buffer.addVertex(v.x(), v.y(), v.z(), colour, c[i + 3], c[i + 4], OverlayTexture.NO_OVERLAY, light, n.x(), n.y(), n.z());
                            }
                        }

                        pose.popPose();
                    }
                }

                buffers.endBatch();
            }
        }
    }

    @Nullable
    private static DroneWrecks.Kit kit(GuidedMunition m) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(m) instanceof MunitionRenderer<?> renderer) {
            DroneWrecks.Kit kit = KITS.computeIfAbsent(renderer.model(), DroneWrecks::build);
            return kit.pieces.isEmpty() ? null : kit;
        } else {
            return null;
        }
    }

    private static DroneWrecks.Kit build(String model) {
        DroneWrecks.Kit kit = new DroneWrecks.Kit(IronDrone.id("textures/entity/" + model + ".png"));
        BakedGeoModel geo = (BakedGeoModel)GeckoLibCache.getBakedModels().get(IronDrone.id("geo/entity/" + model + ".geo.json"));
        if (geo == null) {
            return kit;
        } else {
            Map<String, List<MeshLayer.Mesh>> meshes = MeshLayer.byBone(model);
            RandomSource r = RandomSource.create(model.hashCode());

            for (GeoBone bone : geo.topLevelBones()) {
                walk(kit, bone, new String[0], meshes, r);
            }

            for (Entry<String, DroneWrecks.Corners> e : kit.wingParts.entrySet()) {
                if (!e.getValue().empty()) {
                    kit.wings.put(e.getKey(), new DroneWrecks.Shape(e.getValue(), new String[]{e.getKey()}));
                }
            }

            float[] lo = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
            float[] hi = new float[]{-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

            for (DroneWrecks.Shape s : kit.pieces) {
                float[] c = new float[]{s.centre.x, s.centre.y, s.centre.z};
                float[] h = new float[]{s.hx, s.hy, s.hz};

                for (int k = 0; k < 3; k++) {
                    lo[k] = Math.min(lo[k], c[k] - h[k]);
                    hi[k] = Math.max(hi[k], c[k] + h[k]);
                }
            }

            if (!kit.pieces.isEmpty()) {
                kit.length = Math.max(0.5F, Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2])));
            }

            return kit;
        }
    }

    private static void walk(DroneWrecks.Kit kit, GeoBone bone, String[] over, Map<String, List<MeshLayer.Mesh>> meshes, RandomSource r) {
        String[] bones = Arrays.copyOf(over, over.length + 1);
        bones[over.length] = bone.getName();
        String wing = null;

        for (String b : bones) {
            if (b.equals("wing_right") || b.equals("wing_left")) {
                wing = b;
            }
        }

        List<DroneWrecks.Corners> boxes = new ArrayList<>();

        for (GeoCube cube : bone.getCubes()) {
            boxes.add(box(cube));
        }

        List<DroneWrecks.Corners> parts = touching(boxes);

        for (MeshLayer.Mesh mesh : meshes.getOrDefault(bone.getName(), List.of())) {
            parts.add(mesh(mesh));
        }

        for (DroneWrecks.Corners part : parts) {
            if (wing != null) {
                kit.wingParts.computeIfAbsent(wing, k -> new DroneWrecks.Corners()).addAll(part);
            }

            cut(kit, part, bones, r);
        }

        for (GeoBone child : bone.getChildBones()) {
            walk(kit, child, bones, meshes, r);
        }
    }

    private static DroneWrecks.Corners box(GeoCube cube) {
        Vec3 p = cube.pivot();
        Vec3 rot = cube.rotation();
        Quaternionf q = new Quaternionf().rotationZ((float)rot.z).rotateY((float)rot.y).rotateX((float)rot.x);
        Vector3f pivot = new Vector3f((float)p.x / 16.0F, (float)p.y / 16.0F, (float)p.z / 16.0F);
        DroneWrecks.Corners c = new DroneWrecks.Corners();
        Vector3f v = new Vector3f();
        Vector3f n = new Vector3f();

        for (GeoQuad quad : cube.quads()) {
            if (quad != null) {
                q.transform(n.set(quad.normal()));

                for (GeoVertex vertex : quad.vertices()) {
                    q.transform(v.set(vertex.position()).sub(pivot)).add(pivot);
                    c.add(v.x, v.y, v.z, vertex.texU(), vertex.texV(), n.x, n.y, n.z);
                }
            }
        }

        return c;
    }

    private static DroneWrecks.Corners mesh(MeshLayer.Mesh mesh) {
        float[] pos = mesh.positions();
        float[] normal = mesh.normals();
        float[] uv = mesh.uvs();
        DroneWrecks.Corners c = new DroneWrecks.Corners();

        for (int i : mesh.quads()) {
            c.add(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2], uv[i * 2], uv[i * 2 + 1], normal[i * 3], normal[i * 3 + 1], normal[i * 3 + 2]);
        }

        return c;
    }

    private static List<DroneWrecks.Corners> touching(List<DroneWrecks.Corners> boxes) {
        int k = boxes.size();
        int[] group = new int[k];
        float[][] lo = new float[k][];
        float[][] hi = new float[k][];

        for (int i = 0; i < k; i++) {
            group[i] = i;
            lo[i] = boxes.get(i).lo();
            hi[i] = boxes.get(i).hi();
        }

        for (int i = 0; i < k; i++) {
            for (int j = 0; j < i; j++) {
                if (!boxes.get(i).empty() && !boxes.get(j).empty()) {
                    boolean meet = true;

                    for (int a = 0; a < 3; a++) {
                        meet &= lo[i][a] <= hi[j][a] + 0.02F && lo[j][a] <= hi[i][a] + 0.02F;
                    }

                    if (meet) {
                        group[root(group, i)] = root(group, j);
                    }
                }
            }
        }

        Map<Integer, DroneWrecks.Corners> out = new LinkedHashMap<>();

        for (int i = 0; i < k; i++) {
            if (!boxes.get(i).empty()) {
                out.computeIfAbsent(root(group, i), g -> new DroneWrecks.Corners()).addAll(boxes.get(i));
            }
        }

        return new ArrayList<>(out.values());
    }

    private static int root(int[] group, int i) {
        while (group[i] != i) {
            i = group[i] = group[group[i]];
        }

        return i;
    }

    private static void cut(DroneWrecks.Kit kit, DroneWrecks.Corners part, String[] bones, RandomSource r) {
        if (!part.empty()) {
            float[] lo = part.lo();
            float[] hi = part.hi();
            int axis = 0;

            for (int k = 1; k < 3; k++) {
                if (hi[k] - lo[k] > hi[axis] - lo[axis]) {
                    axis = k;
                }
            }

            float length = hi[axis] - lo[axis];
            int n = length > 1.2F ? Math.min(6, Math.max(2, Math.round(length / 0.8F))) : 1;
            if (n == 1) {
                kit.pieces.add(new DroneWrecks.Shape(part, bones));
            } else {
                Vector3f[] normal = new Vector3f[n + 1];
                float[] at = new float[n + 1];

                for (int i = 1; i < n; i++) {
                    Vector3f across = new Vector3f();
                    across.setComponent(axis, 1.0F);
                    across.setComponent((axis + 1) % 3, (float)r.nextGaussian() * 0.15F);
                    across.setComponent((axis + 2) % 3, (float)r.nextGaussian() * 0.15F);
                    across.normalize();
                    Vector3f point = new Vector3f((lo[0] + hi[0]) / 2.0F, (lo[1] + hi[1]) / 2.0F, (lo[2] + hi[2]) / 2.0F);
                    point.setComponent(axis, lo[axis] + length * (i + (r.nextFloat() - 0.5F) * 0.3F) / n);
                    normal[i] = across;
                    at[i] = across.dot(point);
                }

                for (int i = 0; i < n; i++) {
                    DroneWrecks.Corners piece = clip(part, normal[i], at[i], normal[i + 1], at[i + 1]);
                    if (!piece.empty()) {
                        kit.pieces.add(new DroneWrecks.Shape(piece, bones));
                    }
                }
            }
        }
    }

    private static DroneWrecks.Corners clip(DroneWrecks.Corners c, @Nullable Vector3f low, float lowAt, @Nullable Vector3f high, float highAt) {
        DroneWrecks.Corners out = new DroneWrecks.Corners();
        float[] poly = new float[64];
        float[] next = new float[64];

        for (int q = 0; q + 32 <= c.n; q += 32) {
            System.arraycopy(c.d, q, poly, 0, 32);
            int count = 4;
            if (low != null) {
                count = clipPlane(poly, count, next, low, lowAt, 1.0F);
                float[] t = poly;
                poly = next;
                next = t;
            }

            if (high != null && count > 0) {
                count = clipPlane(poly, count, next, high, highAt, -1.0F);
                float[] t = poly;
                poly = next;
                next = t;
            }

            for (int i = 1; i + 1 < count; i += 2) {
                out.add(poly, 0);
                out.add(poly, i * 8);
                out.add(poly, (i + 1) * 8);
                out.add(poly, Math.min(i + 2, count - 1) * 8);
            }
        }

        return out;
    }

    private static int clipPlane(float[] in, int count, float[] out, Vector3f n, float at, float side) {
        int m = 0;

        for (int i = 0; i < count; i++) {
            int a = i * 8;
            int b = (i + 1) % count * 8;
            float da = side * (n.x * in[a] + n.y * in[a + 1] + n.z * in[a + 2] - at);
            float db = side * (n.x * in[b] + n.y * in[b + 1] + n.z * in[b + 2] - at);
            if (da >= 0.0F) {
                System.arraycopy(in, a, out, m * 8, 8);
                m++;
            }

            if (da >= 0.0F != db >= 0.0F) {
                float t = da / (da - db);

                for (int k = 0; k < 8; k++) {
                    out[m * 8 + k] = in[a + k] + (in[b + k] - in[a + k]) * t;
                }

                m++;
            }
        }

        return m;
    }

    private static float[] caps(float[] q) {
        int n = q.length / 8;
        int[] id = new int[n];
        Map<Long, Integer> weld = new HashMap<>();
        List<float[]> at = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            long key = (Math.round(q[i * 8] / 9.765625E-4F) & 2097151L) << 42
                | (Math.round(q[i * 8 + 1] / 9.765625E-4F) & 2097151L) << 21
                | Math.round(q[i * 8 + 2] / 9.765625E-4F) & 2097151L;
            Integer k = weld.get(key);
            if (k == null) {
                weld.put(key, k = at.size());
                at.add(new float[]{q[i * 8], q[i * 8 + 1], q[i * 8 + 2]});
            }

            id[i] = k;
        }

        Map<Long, int[]> edges = new HashMap<>();

        for (int f = 0; f + 4 <= n; f += 4) {
            for (int e = 0; e < 4; e++) {
                int a = id[f + e];
                int b = id[f + (e + 1) % 4];
                if (a != b) {
                    int[] seen = edges.computeIfAbsent(edge(a, b), k -> new int[2]);
                    seen[0]++;
                    seen[1] = f;
                }
            }
        }

        Map<Integer, List<Integer>> rim = new TreeMap<>();

        for (Entry<Long, int[]> ex : edges.entrySet()) {
            if (ex.getValue()[0] == 1) {
                int a = (int)(ex.getKey() >>> 32);
                int b = (int)(ex.getKey() & 4294967295L);
                rim.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
                rim.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
            }
        }

        DroneWrecks.Corners out = new DroneWrecks.Corners();
        if (rim.isEmpty()) {
            return new float[0];
        } else {
            Set<Long> used = new HashSet<>();

            for (Entry<Integer, List<Integer>> exx : rim.entrySet()) {
                int start = exx.getKey();

                for (int first : exx.getValue()) {
                    if (used.add(edge(start, first))) {
                        List<Integer> loop = new ArrayList<>();
                        loop.add(start);
                        int cur = first;
                        boolean closed = false;

                        while (loop.size() <= at.size()) {
                            if (cur == start) {
                                closed = true;
                                break;
                            }

                            loop.add(cur);
                            int next = -1;

                            for (int o : rim.get(cur)) {
                                if (used.add(edge(cur, o))) {
                                    next = o;
                                    break;
                                }
                            }

                            if (next < 0) {
                                break;
                            }

                            cur = next;
                        }

                        if (closed && loop.size() >= 3) {
                            fill(out, at, loop, q, edges.get(edge(loop.get(0), loop.get(1)))[1]);
                        }
                    }
                }
            }

            return Arrays.copyOf(out.d, out.n);
        }
    }

    private static long edge(int a, int b) {
        return (long)Math.min(a, b) << 32 | Math.max(a, b);
    }

    private static void fill(DroneWrecks.Corners out, List<float[]> at, List<Integer> loop, float[] q, int face) {
        int k = loop.size();
        float cx = 0.0F;
        float cy = 0.0F;
        float cz = 0.0F;
        float nx = 0.0F;
        float ny = 0.0F;
        float nz = 0.0F;

        for (int i = 0; i < k; i++) {
            float[] a = at.get(loop.get(i));
            float[] b = at.get(loop.get((i + 1) % k));
            cx += a[0] / k;
            cy += a[1] / k;
            cz += a[2] / k;
            nx += (a[1] - b[1]) * (a[2] + b[2]);
            ny += (a[2] - b[2]) * (a[0] + b[0]);
            nz += (a[0] - b[0]) * (a[1] + b[1]);
        }

        float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
        float area = len / 2.0F;
        if (!(area < 0.002F)) {
            nx /= len;
            ny /= len;
            nz /= len;
            float lo = Float.MAX_VALUE;
            float hi = -Float.MAX_VALUE;

            for (float[] p : at) {
                float d = p[0] * nx + p[1] * ny + p[2] * nz;
                lo = Math.min(lo, d);
                hi = Math.max(hi, d);
            }

            if (!(hi - lo < 0.03F)) {
                float off = 0.0F;

                for (int i : loop) {
                    float[] p = at.get(i);
                    off = Math.max(off, Math.abs((p[0] - cx) * nx + (p[1] - cy) * ny + (p[2] - cz) * nz));
                }

                if (!(off > 0.5F * (float)Math.sqrt(area))) {
                    if (cx * nx + cy * ny + cz * nz < 0.0F) {
                        nx = -nx;
                        ny = -ny;
                        nz = -nz;
                    }

                    float u = (q[face * 8 + 3] + q[face * 8 + 11] + q[face * 8 + 19] + q[face * 8 + 27]) / 4.0F;
                    float v = (q[face * 8 + 4] + q[face * 8 + 12] + q[face * 8 + 20] + q[face * 8 + 28]) / 4.0F;

                    for (int i = 0; i < k; i++) {
                        float[] a = at.get(loop.get(i));
                        float[] b = at.get(loop.get((i + 1) % k));
                        out.add(cx, cy, cz, u, v, nx, ny, nz);
                        out.add(a[0], a[1], a[2], u, v, nx, ny, nz);
                        out.add(b[0], b[1], b[2], u, v, nx, ny, nz);
                        out.add(b[0], b[1], b[2], u, v, nx, ny, nz);
                    }
                }
            }
        }
    }

    private static final class Corners {
        float[] d = new float[192];
        int n;

        void add(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            if (this.n + 8 > this.d.length) {
                this.d = Arrays.copyOf(this.d, this.d.length * 2);
            }

            this.d[this.n] = x;
            this.d[this.n + 1] = y;
            this.d[this.n + 2] = z;
            this.d[this.n + 3] = u;
            this.d[this.n + 4] = v;
            this.d[this.n + 5] = nx;
            this.d[this.n + 6] = ny;
            this.d[this.n + 7] = nz;
            this.n += 8;
        }

        void add(float[] from, int at) {
            this.add(from[at], from[at + 1], from[at + 2], from[at + 3], from[at + 4], from[at + 5], from[at + 6], from[at + 7]);
        }

        void addAll(DroneWrecks.Corners other) {
            for (int i = 0; i < other.n; i += 8) {
                this.add(other.d, i);
            }
        }

        boolean empty() {
            return this.n == 0;
        }

        float[] lo() {
            float[] lo = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};

            for (int i = 0; i < this.n; i += 8) {
                for (int k = 0; k < 3; k++) {
                    lo[k] = Math.min(lo[k], this.d[i + k]);
                }
            }

            return lo;
        }

        float[] hi() {
            float[] hi = new float[]{-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

            for (int i = 0; i < this.n; i += 8) {
                for (int k = 0; k < 3; k++) {
                    hi[k] = Math.max(hi[k], this.d[i + k]);
                }
            }

            return hi;
        }
    }

    private static final class Kit {
        final ResourceLocation texture;
        final List<DroneWrecks.Shape> pieces = new ArrayList<>();
        final Map<String, DroneWrecks.Corners> wingParts = new HashMap<>();
        final Map<String, DroneWrecks.Shape> wings = new HashMap<>();
        float length = 2.0F;

        Kit(ResourceLocation texture) {
            this.texture = texture;
        }
    }

    private static final class Piece {
        final DroneWrecks.Shape shape;
        final ResourceLocation texture;
        final int seed;
        final float ex;
        final float ey;
        final float ez;
        final float ix;
        final float iy;
        final float iz;
        double x;
        double y;
        double z;
        double xo;
        double yo;
        double zo;
        double vx;
        double vy;
        double vz;
        final Quaternionf rot = new Quaternionf();
        final Quaternionf rotO = new Quaternionf();
        final Quaternionf inv = new Quaternionf();
        final Vector3f spin = new Vector3f();
        @Nullable
        Quaternionf settle;
        int age;
        int still = -1;
        int burn;
        int calm;
        float shade = 1.0F;

        Piece(DroneWrecks.Shape shape, ResourceLocation texture, int seed) {
            this.shape = shape;
            this.texture = texture;
            this.seed = seed;
            this.ex = Math.max(0.03F, shape.hx);
            this.ey = Math.max(0.03F, shape.hy);
            this.ez = Math.max(0.03F, shape.hz);
            this.ix = 3.0F / (this.ey * this.ey + this.ez * this.ez);
            this.iy = 3.0F / (this.ex * this.ex + this.ez * this.ez);
            this.iz = 3.0F / (this.ex * this.ex + this.ey * this.ey);
        }

        AABB box() {
            double h = this.shape.thin;
            return new AABB(this.x - h, this.y - h, this.z - h, this.x + h, this.y + h, this.z + h);
        }
    }

    private static final class Shape {
        final float[] corners;
        final float[] caps;
        final Vector3f centre;
        final float hx;
        final float hy;
        final float hz;
        final float thin;
        final float size;
        final float drag;
        final boolean plate;
        final int flat;
        final String[] bones;

        Shape(DroneWrecks.Corners c, String[] bones) {
            float[] lo = c.lo();
            float[] hi = c.hi();
            this.centre = new Vector3f((lo[0] + hi[0]) / 2.0F, (lo[1] + hi[1]) / 2.0F, (lo[2] + hi[2]) / 2.0F);
            this.hx = (hi[0] - lo[0]) / 2.0F;
            this.hy = (hi[1] - lo[1]) / 2.0F;
            this.hz = (hi[2] - lo[2]) / 2.0F;
            this.corners = Arrays.copyOf(c.d, c.n);

            for (int i = 0; i < this.corners.length; i += 8) {
                this.corners[i] = this.corners[i] - this.centre.x;
                this.corners[i + 1] = this.corners[i + 1] - this.centre.y;
                this.corners[i + 2] = this.corners[i + 2] - this.centre.z;
            }

            this.caps = DroneWrecks.caps(this.corners);
            float least = Math.min(this.hx, Math.min(this.hy, this.hz));
            float most = Math.max(this.hx, Math.max(this.hy, this.hz));
            float mid = this.hx + this.hy + this.hz - least - most;
            this.thin = Math.max(0.03F, least);
            this.size = most;
            this.drag = least < mid * 0.25F ? 0.95F : 0.985F;
            this.plate = least < mid * 0.25F;
            this.flat = this.hx <= this.hy && this.hx <= this.hz ? 0 : (this.hy <= this.hz ? 1 : 2);
            this.bones = bones;
        }
    }

    private static final class Wreck {
        final Vector3f axis = new Vector3f(1.0F, 0.0F, 0.0F);
        float most;
        float rate;
        float angle;
        float angleO;
        boolean tumbling;
        boolean rightGone;
        boolean leftGone;
        boolean broken;
    }
}
