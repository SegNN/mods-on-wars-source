package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.irondrone.entity.Nettable;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class NetCloth {
    private static final String[] BONES = new String[]{"camo_net", "camo_net_rear"};
    private static final float LIVELY = 64.0F;
    private static final float WHOLE = 30.0F;
    private static final float BODIES = 24.0F;
    private static final double SOUND = 17.0;
    private static final int MAX_BODIES = 8;
    private static final float LAP = 0.03125F;
    private static final float GIVE = 0.3F;
    private static final float LEVEL = 0.9F;
    private static final float INSIDE = 1.1F;
    private static final String TRAILER = "trailer";
    private static final float NOSE = 1.1F;
    private static final float BEND_STEP = 0.012F;
    private static final int BEND_TICKS = 10;
    private static final int LONG_AGO = -1000000;
    private static final Map<GeoBone, Optional<NetSim.Shape>> SHAPES = new WeakHashMap<>();
    private static final Map<NetSim.Shape, NetCloth.Tufts> TUFTS = new WeakHashMap<>();
    private static final Map<Entity, NetCloth.Track> TRACKS = new WeakHashMap<>();
    private static final Set<NetSim.Shape> JOINED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<NetCloth.Net> LIVE = new ArrayList<>();
    @Nullable
    private static Level world;
    private static int clock;
    private static float wind;
    private static float windX = 1.0F;
    private static float windZ;
    private static final float[] UNDER = new float[3];
    private static final Vector3f P = new Vector3f();
    private static final Vector3f N = new Vector3f();
    private static final float[] C = new float[12];

    private NetCloth() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity().level().isClientSide) {
                hold(event.getEntity());
            }
        });
    }

    public static void clear() {
        for (NetCloth.Net net : LIVE) {
            net.track.nets[net.slot] = null;
        }

        LIVE.clear();
        SHAPES.clear();
        TUFTS.clear();
        JOINED.clear();
    }

    public static void pose(GeoModel<?> model, Nettable vehicle) {
        boolean on = vehicle.covered();
        boolean shown = on;
        NetCloth.Track track = null;
        if (vehicle instanceof Entity entity) {
            track = TRACKS.get(entity);
            if (track == null) {
                track = new NetCloth.Track();
                track.on = on;
                TRACKS.put(entity, track);
            } else if (track.on != on) {
                track.on = on;
                if (clock - track.seen <= 5) {
                    track.changed = clock;
                }
            }

            track.seen = clock;
            shown = on || clock - track.changed <= 20;
        }

        NetSim.Shape[] halves = new NetSim.Shape[BONES.length];
        boolean split = true;

        for (int i = 0; i < BONES.length; i++) {
            GeoBone bone = (GeoBone)model.getBone(BONES[i]).orElse(null);
            if (bone == null) {
                split = false;
            } else {
                bone.setHidden(!shown);
                if (shown && (halves[i] = shape(bone)) != null) {
                    bone.setScaleX(1.0F);
                    bone.setScaleY(1.0F);
                    bone.setScaleZ(1.0F);
                }
            }
        }

        if (halves[0] != null && halves[1] != null && JOINED.add(halves[0])) {
            NetSim.Shape.join(halves[0], halves[1]);
        }

        if (track != null) {
            track.split = split;
            if (track.halves[0] != halves[0] || track.halves[1] != halves[1]) {
                track.bent = null;
            }

            System.arraycopy(halves, 0, track.halves, 0, halves.length);
            track.trailer = halves[0] == null ? null : (GeoBone)model.getBone("trailer").orElse(null);
        }
    }

    private static NetSim.Shape lying(NetCloth.Track track, int slot, NetSim.Shape built) {
        GeoBone trailer = track.trailer;
        if (trailer != null && track.halves[slot] == built && track.halves[0] != null) {
            float turn = trailer.getRotY();
            float tip = trailer.getRotX();
            boolean stale = track.bent == null || Math.abs(turn - track.turn) > 0.012F || Math.abs(tip - track.tip) > 0.012F;
            if (stale && (track.bent == null || clock - track.bentAt >= 10)) {
                track.turn = turn;
                track.tip = tip;
                track.bentAt = clock;
                NetSim.Shape front = track.halves[0];
                NetSim.Shape rear = track.halves[1] == null ? front : track.halves[1];
                track.bent = Math.abs(turn) < 0.012F && Math.abs(tip) < 0.012F
                    ? new NetSim.Shape[]{front, rear}
                    : NetSim.Shape.bent(front, rear, trailer.getPivotY() / 16.0F, trailer.getPivotZ() / 16.0F, front == rear ? 1.1F : 0.0F, turn, tip);
            }

            return track.bent[slot];
        } else {
            return built;
        }
    }

    public static boolean draw(GeoRenderer<?> renderer, GeoBone bone, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int colour) {
        if (bone.isHidden()) {
            return false;
        } else {
            int slot = slot(bone.getName());
            if (slot >= 0 && renderer.getAnimatable() instanceof Entity owner && owner instanceof Nettable) {
                NetSim.Shape built = shape(bone);
                Matrix4f pose = poseStack.last().pose();
                float far2 = pose.m30() * pose.m30() + pose.m31() * pose.m31() + pose.m32() * pose.m32();
                Minecraft mc = Minecraft.getInstance();
                if (built != null && mc.level != null && owner.level() == mc.level) {
                    NetCloth.Track track = TRACKS.get(owner);
                    if (track == null) {
                        track = new NetCloth.Track();
                        track.on = ((Nettable)owner).covered();
                        TRACKS.put(owner, track);
                    }

                    NetSim.Shape shape = lying(track, slot, built);
                    if (!(far2 > 4096.0F)) {
                        NetCloth.Net net = track.nets[slot];
                        if (net == null || net.sim.shape != shape) {
                            if (net != null) {
                                LIVE.remove(net);
                            }

                            net = new NetCloth.Net(owner, track, slot, new NetSim(shape));
                            track.nets[slot] = net;
                            LIVE.add(net);
                        }

                        net.toWorld.set(pose);
                        net.toWorld.invert(net.toBone);
                        net.camera = mc.gameRenderer.getMainCamera().getPosition();
                        net.drawn = clock;
                        if (net.taken != track.changed) {
                            net.taken = track.changed;
                            if (clock - track.changed <= 3) {
                                handle(net, track.on ? 1 : 2);
                            }
                        }

                        VertexConsumer out = shadowed(shape, pose, buffer);
                        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
                        boolean whole = far2 < 900.0F;
                        sheet(net.sim, partial, whole, pose, poseStack.last().normal(), out, light, overlay, colour);
                        if (whole && net.sim.mode() != 2) {
                            NetCloth.Tufts tufts = TUFTS.get(shape.base);
                            if (tufts == null) {
                                tufts = NetCloth.Tufts.of(shape.base, NetCloth.Picture.of(renderer));
                                TUFTS.put(shape.base, tufts);
                            }

                            tufts(net, tufts, partial, pose, poseStack.last().normal(), out, light, overlay, colour);
                        }

                        return true;
                    } else if (shape == built) {
                        return false;
                    } else {
                        still(shape, pose, poseStack.last().normal(), shadowed(shape, pose, buffer), light, overlay, colour);
                        return true;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    public static void blast(Vec3 at, float power) {
        double reach = 14.0 + 9.0 * Math.sqrt(Math.max(0.0F, power));

        for (NetCloth.Net net : LIVE) {
            double off = Math.sqrt(net.owner.distanceToSqr(at));
            if (off < reach) {
                net.blasts.add(new float[]{clock + (float)(off / 17.0), (float)at.x, (float)at.y, (float)at.z, power});
            }
        }
    }

    private static int slot(String bone) {
        for (int i = 0; i < BONES.length; i++) {
            if (BONES[i].equals(bone)) {
                return i;
            }
        }

        return -1;
    }

    @Nullable
    private static NetSim.Shape shape(GeoBone bone) {
        return SHAPES.computeIfAbsent(bone, b -> Optional.ofNullable(build(b))).orElse(null);
    }

    @Nullable
    private static NetSim.Shape build(GeoBone bone) {
        List<GeoCube> cubes = bone.getCubes();
        float[] quads = new float[cubes.size() * 12];
        float[] uv = new float[cubes.size() * 8];
        int count = 0;
        Vector4f v = new Vector4f();
        float[] face = new float[12];

        for (GeoCube cube : cubes) {
            Vec3 pivot = cube.pivot();
            Vec3 rot = cube.rotation();
            Matrix4f turn = new Matrix4f()
                .translate((float)pivot.x / 16.0F, (float)pivot.y / 16.0F, (float)pivot.z / 16.0F)
                .rotateZ((float)rot.z)
                .rotateY((float)rot.y)
                .rotateX((float)rot.x)
                .translate((float)(-pivot.x) / 16.0F, (float)(-pivot.y) / 16.0F, (float)(-pivot.z) / 16.0F);
            float widest = 0.0F;

            for (GeoQuad quad : cube.quads()) {
                if (quad != null && quad.vertices().length == 4) {
                    GeoVertex[] vs = quad.vertices();

                    for (int i = 0; i < 4; i++) {
                        Vector3f p = vs[i].position();
                        turn.transform(v.set(p.x(), p.y(), p.z(), 1.0F));
                        face[i * 3] = v.x;
                        face[i * 3 + 1] = v.y;
                        face[i * 3 + 2] = v.z;
                    }

                    float ux = face[6] - face[0];
                    float uy = face[7] - face[1];
                    float uz = face[8] - face[2];
                    float wx = face[9] - face[3];
                    float wy = face[10] - face[4];
                    float wz = face[11] - face[5];
                    float nx = uy * wz - uz * wy;
                    float ny = uz * wx - ux * wz;
                    float nz = ux * wy - uy * wx;
                    float area = nx * nx + ny * ny + nz * nz;
                    boolean textured = Math.abs(vs[0].texU() - vs[2].texU()) > 1.0E-6F && Math.abs(vs[0].texV() - vs[2].texV()) > 1.0E-6F;
                    if (textured && !(area <= widest)) {
                        widest = area;
                        System.arraycopy(face, 0, quads, count * 12, 12);
                        float a = 0.03125F / dist(face, 0, 3);
                        float b = 0.03125F / dist(face, 0, 9);

                        for (int i = 0; i < 4; i++) {
                            float s = i != 1 && i != 2 ? a : 1.0F - a;
                            float t = i >= 2 ? 1.0F - b : b;
                            uv[count * 8 + i * 2] = (1.0F - s) * (1.0F - t) * vs[0].texU()
                                + s * (1.0F - t) * vs[1].texU()
                                + s * t * vs[2].texU()
                                + (1.0F - s) * t * vs[3].texU();
                            uv[count * 8 + i * 2 + 1] = (1.0F - s) * (1.0F - t) * vs[0].texV()
                                + s * (1.0F - t) * vs[1].texV()
                                + s * t * vs[2].texV()
                                + (1.0F - s) * t * vs[3].texV();
                        }
                    }
                }
            }

            if (widest > 0.0F) {
                count++;
            }
        }

        return NetSim.Shape.build(Arrays.copyOf(quads, count * 12), Arrays.copyOf(uv, count * 8));
    }

    private static float dist(float[] at, int a, int b) {
        float dx = at[b] - at[a];
        float dy = at[b + 1] - at[a + 1];
        float dz = at[b + 2] - at[a + 2];
        return Math.max(0.001F, (float)Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    private static void hold(Player me) {
        if (me == Minecraft.getInstance().player && !me.isPassenger() && !me.isSpectator() && !me.noPhysics && !LIVE.isEmpty()) {
            Vector3f at = new Vector3f();
            Vector3f way = new Vector3f();

            for (NetCloth.Net net : LIVE) {
                if (clock - net.drawn <= 3 && net.track.on && net.sim.lies() && !net.owner.isRemoved()) {
                    toBone(net, (float)me.getX(), (float)me.getY(), (float)me.getZ(), at);
                    NetSim.Shape s = net.sim.shape;
                    if (!(at.y < -me.getBbHeight()) && !(at.y > s.top) && s.under(at.x, at.z, UNDER)) {
                        float deep = UNDER[0] - at.y;
                        float slope = (float)Math.sqrt(UNDER[1] * UNDER[1] + UNDER[2] * UNDER[2]);
                        if (!(deep <= 0.0F)) {
                            Vec3 v = me.getDeltaMovement();
                            if (slope < 0.9F) {
                                if (deep < 0.8F && v.y <= 0.0 && me.level().noCollision(me, me.getBoundingBox().move(0.0, deep, 0.0))) {
                                    me.setPos(me.getX(), me.getY() + deep, me.getZ());
                                    me.setDeltaMovement(v.x, 0.0, v.z);
                                    me.setOnGround(true);
                                    me.fallDistance = 0.0F;
                                }
                            } else {
                                net.toWorld.transformDirection(way.set(-UNDER[1] / slope, 0.0F, -UNDER[2] / slope));
                                float flat = (float)Math.sqrt(way.x * way.x + way.z * way.z);
                                float over = deep / slope - 0.3F;
                                if (!(over <= 0.0F) && !(flat < 0.001F)) {
                                    double ox = way.x / flat;
                                    double oz = way.z / flat;
                                    double out = Math.min(0.32, 0.07 + 0.35 * over);
                                    double in = -(v.x * ox + v.z * oz);
                                    if (in > 0.0) {
                                        me.setDeltaMovement(v.x + ox * in, v.y, v.z + oz * in);
                                    }

                                    out = Math.min(out, (double)over);
                                    if (me.level().noCollision(me, me.getBoundingBox().move(ox * out, 0.0, oz * out))) {
                                        me.setPos(me.getX() + ox * out, me.getY(), me.getZ() + oz * out);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            clear();
            TRACKS.clear();
        }

        if (mc.level != null && !mc.isPaused()) {
            clock++;
            Level level = mc.level;
            double blows = Math.hypot(Wind.x, Wind.z);
            if (blows > 1.0E-9) {
                windX = (float)(Wind.x / blows);
                windZ = (float)(Wind.z / blows);
            }

            float gusts = 0.6F + 0.4F * (float)(Math.sin(clock * 0.013) * Math.sin(clock * 0.0071 + 1.3));
            wind = (float)Math.min(1.0, blows / 0.003) * gusts * (1.0F + 0.8F * level.getRainLevel(1.0F) + 1.0F * level.getThunderLevel(1.0F));
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            Vector3f tmp = new Vector3f();
            Iterator<NetCloth.Net> it = LIVE.iterator();

            while (it.hasNext()) {
                NetCloth.Net net = it.next();
                int unseen = clock - net.drawn;
                if (unseen > 100 || net.owner.isRemoved()) {
                    net.track.nets[net.slot] = null;
                    it.remove();
                } else if (unseen > 3) {
                    if (net.sim.mode() != 0 || unseen == 4) {
                        net.sim.settle();
                    }

                    net.blasts.clear();
                } else {
                    NetSim sim = net.sim;
                    Iterator<float[]> b = net.blasts.iterator();

                    while (b.hasNext()) {
                        float[] blast = b.next();
                        if (blast[0] <= clock) {
                            b.remove();
                            toBone(net, blast[1], blast[2], blast[3], tmp);
                            float power = Math.max(0.2F, blast[4]);
                            sim.kick(tmp.x, tmp.y, tmp.z, Math.min(1.2F, 0.34F * (float)Math.sqrt(power)), 3.5F + 2.2F * (float)Math.sqrt(power));
                        }
                    }

                    if ((clock + net.owner.getId()) % 20 == 0) {
                        net.shelter = level.canSeeSky(net.owner.blockPosition().above(Mth.ceil(sim.shape.top) + 1)) ? 1.0F : 0.2F;
                    }

                    int count = 0;
                    if (net.owner.distanceToSqr(eye) < 576.0 && sim.mode() == 0) {
                        float reach = Math.max(sim.shape.maxX - sim.shape.minX, sim.shape.maxZ - sim.shape.minZ) / 2.0F + 1.0F;

                        for (Entity body : level.getEntities(
                            net.owner,
                            net.owner.getBoundingBox().inflate(reach, 1.0, reach),
                            e -> e instanceof LivingEntity && !e.isSpectator() && e.getRootVehicle() != net.owner
                        )) {
                            if (count == 8) {
                                break;
                            }

                            toBone(net, (float)body.getX(), (float)body.getY(), (float)body.getZ(), tmp);
                            int bx = count * 6;
                            net.bodies[bx] = tmp.x;
                            net.bodies[bx + 1] = tmp.y;
                            net.bodies[bx + 2] = tmp.z;
                            net.bodies[bx + 3] = Math.max(0.3F, body.getBbWidth() / 2.0F) + 0.3F;
                            net.bodies[bx + 4] = body.getBbHeight();
                            float slope = !sim.shape.under(tmp.x, tmp.z, UNDER) ? 0.0F : (float)Math.sqrt(UNDER[1] * UNDER[1] + UNDER[2] * UNDER[2]);
                            net.bodies[bx + 5] = slope > 0.9F && (UNDER[0] - tmp.y) / slope > 1.1F ? -1.0F : 1.0F;
                            count++;
                        }
                    }

                    sim.pushers(net.bodies, count);
                    net.toBone.transformDirection(tmp.set(windX, 0.0F, windZ));
                    float flat = (float)Math.sqrt(tmp.x * tmp.x + tmp.z * tmp.z);
                    sim.tick(clock, flat < 1.0E-4F ? 1.0F : tmp.x / flat, flat < 1.0E-4F ? 0.0F : tmp.z / flat, wind * net.shelter);
                }
            }
        }
    }

    private static void toBone(NetCloth.Net net, float x, float y, float z, Vector3f out) {
        net.toBone.transformPosition(out.set((float)(x - net.camera.x), (float)(y - net.camera.y), (float)(z - net.camera.z)));
    }

    private static void handle(NetCloth.Net net, int mode) {
        NetSim.Shape s = net.sim.shape;
        float dx = 1.0F;
        float dz = 0.0F;
        Player hand = net.owner.level().getNearestPlayer(net.owner, 16.0);
        if (hand != null) {
            Vector3f at = new Vector3f();
            toBone(net, (float)hand.getX(), (float)hand.getY(), (float)hand.getZ(), at);
            float mx = at.x - (s.minX + s.maxX) / 2.0F;
            float mz = at.z - (s.minZ + s.maxZ) / 2.0F;
            if (!net.track.split && !(Math.abs(mx) / Math.max(0.1F, s.maxX - s.minX) >= Math.abs(mz) / Math.max(0.1F, s.maxZ - s.minZ))) {
                dx = 0.0F;
                dz = mz > 0.0F ? -1.0F : 1.0F;
            } else {
                dx = mx > 0.0F ? -1.0F : 1.0F;
            }
        }

        net.sim.start(mode, dx, dz);
    }

    private static void sheet(
        NetSim sim, float partial, boolean whole, Matrix4f pose, Matrix3f normalMat, VertexConsumer out, int light, int overlay, int colour
    ) {
        NetSim.Shape s = sim.shape;
        int[] cells = s.cells;
        float[] uvs = s.uvs;
        if (whole) {
            for (int cell = 0; cell < cells.length / 4; cell++) {
                for (int c = 0; c < 4; c++) {
                    corner(sim, cells[cell * 4 + c], partial, c);
                }

                quad(pose, normalMat, out, light, overlay, colour, uvs, cell * 8, cell * 8 + 2, cell * 8 + 4, cell * 8 + 6);
            }
        } else {
            for (int plate = 0; plate < cells.length / 16; plate++) {
                int b = plate * 4;
                corner(sim, cells[b * 4], partial, 0);
                corner(sim, cells[(b + 1) * 4 + 1], partial, 1);
                corner(sim, cells[(b + 3) * 4 + 2], partial, 2);
                corner(sim, cells[(b + 2) * 4 + 3], partial, 3);
                quad(pose, normalMat, out, light, overlay, colour, uvs, b * 8, (b + 1) * 8 + 2, (b + 3) * 8 + 4, (b + 2) * 8 + 6);
            }
        }
    }

    private static void still(NetSim.Shape s, Matrix4f pose, Matrix3f normalMat, VertexConsumer out, int light, int overlay, int colour) {
        for (int plate = 0; plate < s.plates.length / 12; plate++) {
            System.arraycopy(s.plates, plate * 12, C, 0, 12);
            int b = plate * 4;
            quad(pose, normalMat, out, light, overlay, colour, s.uvs, b * 8, (b + 1) * 8 + 2, (b + 3) * 8 + 4, (b + 2) * 8 + 6);
        }
    }

    private static VertexConsumer shadowed(NetSim.Shape shape, Matrix4f pose, VertexConsumer buffer) {
        if (!ModelShadows.capturing()) {
            return buffer;
        } else {
            ModelShadows.addBaked(shape.plates, pose);
            return ModelShadows.direct(buffer);
        }
    }

    private static void corner(NetSim sim, int point, float partial, int c) {
        float[] was = sim.was;
        float[] now = sim.p;
        int a = point * 3;
        C[c * 3] = was[a] + (now[a] - was[a]) * partial;
        C[c * 3 + 1] = was[a + 1] + (now[a + 1] - was[a + 1]) * partial;
        C[c * 3 + 2] = was[a + 2] + (now[a + 2] - was[a + 2]) * partial;
    }

    private static void quad(
        Matrix4f pose, Matrix3f normalMat, VertexConsumer out, int light, int overlay, int colour, float[] uvs, int uv0, int uv1, int uv2, int uv3
    ) {
        float ux = C[6] - C[0];
        float uy = C[7] - C[1];
        float uz = C[8] - C[2];
        float vx = C[9] - C[3];
        float vy = C[10] - C[4];
        float vz = C[11] - C[5];
        float nx = vy * uz - vz * uy;
        float ny = vz * ux - vx * uz;
        float nz = vx * uy - vy * ux;
        float len = nx * nx + ny * ny + nz * nz;
        if (!(len < 1.0E-10F)) {
            normalMat.transform(N.set(nx, ny, nz)).normalize();
            vertex(pose, out, C[0], C[1], C[2], uvs[uv0], uvs[uv0 + 1], light, overlay, colour);
            vertex(pose, out, C[3], C[4], C[5], uvs[uv1], uvs[uv1 + 1], light, overlay, colour);
            vertex(pose, out, C[6], C[7], C[8], uvs[uv2], uvs[uv2 + 1], light, overlay, colour);
            vertex(pose, out, C[9], C[10], C[11], uvs[uv3], uvs[uv3 + 1], light, overlay, colour);
        }
    }

    private static void vertex(Matrix4f pose, VertexConsumer out, float x, float y, float z, float u, float v, int light, int overlay, int colour) {
        pose.transformPosition(x, y, z, P);
        out.addVertex(P.x, P.y, P.z, colour, u, v, overlay, light, N.x, N.y, N.z);
    }

    private static void tufts(
        NetCloth.Net net, NetCloth.Tufts tufts, float partial, Matrix4f pose, Matrix3f normalMat, VertexConsumer out, int light, int overlay, int colour
    ) {
        NetSim sim = net.sim;
        NetSim.Shape s = sim.shape;
        float time = clock + partial;
        float blow = Math.min(2.5F, wind * net.shelter);
        int[] cells = s.cells;
        float[] place = tufts.place();
        float[] uv = tufts.uv();

        for (int k = 0; k < tufts.cell().length; k++) {
            int cell = tufts.cell()[k];
            int b = k * 6;

            for (int c = 0; c < 4; c++) {
                corner(sim, cells[cell * 4 + c], partial, c);
            }

            float ex = (C[3] - C[0] + C[6] - C[9]) / 2.0F;
            float ey = (C[4] - C[1] + C[7] - C[10]) / 2.0F;
            float ez = (C[5] - C[2] + C[8] - C[11]) / 2.0F;
            float fx = (C[9] - C[0] + C[6] - C[3]) / 2.0F;
            float fy = (C[10] - C[1] + C[7] - C[4]) / 2.0F;
            float fz = (C[11] - C[2] + C[8] - C[5]) / 2.0F;
            float nx = fy * ez - fz * ey;
            float ny = fz * ex - fx * ez;
            float nz = fx * ey - fy * ex;
            float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (!(len < 1.0E-5F)) {
                nx /= len;
                ny /= len;
                nz /= len;
                float s0 = place[b];
                float t0 = place[b + 1];
                float ox = C[0] + ex * s0 + fx * t0;
                float oy = C[1] + ey * s0 + fy * t0;
                float oz = C[2] + ez * s0 + fz * t0;
                float bx = (ex * place[b + 2] + fx * place[b + 3]) * 0.45F;
                float by = (ey * place[b + 2] + fy * place[b + 3]) * 0.45F;
                float bz = (ez * place[b + 2] + fz * place[b + 3]) * 0.45F;
                float foot = (float)Math.sqrt(bx * bx + by * by + bz * bz);
                if (!(foot < 1.0E-4F)) {
                    float cx = (ny * bz - nz * by) / foot;
                    float cy = (nz * bx - nx * bz) / foot;
                    float cz = (nx * by - ny * bx) / foot;
                    int a = cells[cell * 4] * 3;
                    float rise = (sim.p[a] - sim.was[a]) * nx + (sim.p[a + 1] - sim.was[a + 1]) * ny + (sim.p[a + 2] - sim.was[a + 2]) * nz;
                    float lean = place[b + 4]
                        + blow * (0.22F * Mth.sin(time * 0.31F + place[b + 5]) + 0.09F * Mth.sin(time * 0.83F + place[b + 5] * 2.7F))
                        + Mth.clamp(rise * 7.0F, -0.5F, 0.6F);
                    lean = Mth.clamp(lean, 0.2F, 1.45F);
                    float tall = foot / 0.45F * 0.7F;
                    float up = Mth.cos(lean) * tall;
                    float side = Mth.sin(lean) * tall;
                    float tx = nx * up + cx * side;
                    float ty = ny * up + cy * side;
                    float tz = nz * up + cz * side;
                    float lx = by * tz - bz * ty;
                    float ly = bz * tx - bx * tz;
                    float lz = bx * ty - by * tx;
                    if (lx * nx + ly * ny + lz * nz < 0.0F) {
                        lx = -lx;
                        ly = -ly;
                        lz = -lz;
                    }

                    normalMat.transform(N.set(lx + nx * foot * tall * 0.6F, ly + ny * foot * tall * 0.6F, lz + nz * foot * tall * 0.6F)).normalize();
                    int u = k * 8;
                    vertex(pose, out, ox - bx, oy - by, oz - bz, uv[u], uv[u + 1], light, overlay, colour);
                    vertex(pose, out, ox + bx, oy + by, oz + bz, uv[u + 2], uv[u + 3], light, overlay, colour);
                    vertex(pose, out, ox + bx + tx, oy + by + ty, oz + bz + tz, uv[u + 4], uv[u + 5], light, overlay, colour);
                    vertex(pose, out, ox - bx + tx, oy - by + ty, oz - bz + tz, uv[u + 6], uv[u + 7], light, overlay, colour);
                }
            }
        }
    }

    private static final class Net {
        final Entity owner;
        final NetCloth.Track track;
        final int slot;
        final NetSim sim;
        final Matrix4f toWorld = new Matrix4f();
        final Matrix4f toBone = new Matrix4f();
        Vec3 camera = Vec3.ZERO;
        int drawn;
        int taken = -1000000;
        float shelter = 1.0F;
        final float[] bodies = new float[48];
        final List<float[]> blasts = new ArrayList<>();

        Net(Entity owner, NetCloth.Track track, int slot, NetSim sim) {
            this.owner = owner;
            this.track = track;
            this.slot = slot;
            this.sim = sim;
        }
    }

    private record Picture(int width, int height, BitSet painted) {
        @Nullable
        static NetCloth.Picture of(GeoRenderer<?> renderer) {
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                ResourceLocation sheet = ((GeoRenderer)renderer).getTextureLocation(renderer.getAnimatable());
                Optional<Resource> file = Minecraft.getInstance().getResourceManager().getResource(sheet);
                if (file.isEmpty()) {
                    return null;
                } else {
                    NetCloth.Picture var15;
                    try (InputStream in = file.get().open()) {
                        NativeImage image = NativeImage.read(in);

                        try {
                            int w = image.getWidth();
                            int h = image.getHeight();
                            BitSet painted = new BitSet(w * h);

                            for (int y = 0; y < h; y++) {
                                for (int x = 0; x < w; x++) {
                                    if (image.getPixelRGBA(x, y) >>> 24 > 25) {
                                        painted.set(y * w + x);
                                    }
                                }
                            }

                            var15 = new NetCloth.Picture(w, h, painted);
                        } catch (Throwable var12) {
                            if (image != null) {
                                try {
                                    image.close();
                                } catch (Throwable var11) {
                                    var12.addSuppressed(var11);
                                }
                            }

                            throw var12;
                        }

                        if (image != null) {
                            image.close();
                        }
                    }

                    return var15;
                }
            } catch (RuntimeException | IOException var14) {
                return null;
            }
        }

        boolean at(float u, float v) {
            int x = Mth.clamp((int)(u * this.width), 0, this.width - 1);
            int y = Mth.clamp((int)(v * this.height), 0, this.height - 1);
            return this.painted.get(y * this.width + x);
        }
    }

    private static final class Track {
        boolean on;
        int changed = -1000000;
        int seen = -1000000;
        boolean split;
        final NetSim.Shape[] halves = new NetSim.Shape[NetCloth.BONES.length];
        @Nullable
        GeoBone trailer;
        @Nullable
        NetSim.Shape[] bent;
        float turn;
        float tip;
        int bentAt = -1000000;
        final NetCloth.Net[] nets = new NetCloth.Net[NetCloth.BONES.length];
    }

    private record Tufts(int[] cell, float[] place, float[] uv) {
        static final int EVERY = 7;
        static final int OF = 13;
        static final int ACROSS = 6;
        static final int DOWN = 5;
        static final int WHOLE_CLOTH = 27;

        static NetCloth.Tufts of(NetSim.Shape s, @Nullable NetCloth.Picture picture) {
            int cells = s.cells.length / 4;
            int count = 0;
            int[] cell = new int[cells];
            float[] place = new float[cells * 6];
            float[] uv = new float[cells * 8];
            float[] spot = new float[2];

            for (int k = 0; k < cells; k++) {
                int h = hash(k * 7919 + 13);
                if (Math.floorMod(h, 13) < 7) {
                    float t0 = 0.3F * unit(h >> 25);
                    if (picture != null) {
                        int best = -1;

                        for (int shift = 0; shift < 3; shift++) {
                            int whole = 0;

                            for (int r = 0; r < 5; r++) {
                                for (int c = 0; c < 6; c++) {
                                    at(s.uvs, k, 0.05F + 0.9F * (c + 0.5F) / 6.0F, shift * 0.15F + 0.7F * (r + 0.5F) / 5.0F, spot, 0);
                                    if (picture.at(spot[0], spot[1])) {
                                        whole++;
                                    }
                                }
                            }

                            if (whole > best) {
                                best = whole;
                                t0 = shift * 0.15F;
                            }
                        }

                        if (best < 27) {
                            continue;
                        }
                    }

                    float t1 = t0 + 0.7F;
                    float turn = unit(h >> 4) * (float) (Math.PI * 2);
                    cell[count] = k;
                    place[count * 6] = 0.3F + 0.4F * unit(h >> 9);
                    place[count * 6 + 1] = 0.3F + 0.4F * unit(h >> 13);
                    place[count * 6 + 2] = Mth.cos(turn);
                    place[count * 6 + 3] = Mth.sin(turn);
                    place[count * 6 + 4] = 0.55F + 0.5F * unit(h >> 17);
                    place[count * 6 + 5] = unit(h >> 21) * (float) (Math.PI * 2);
                    at(s.uvs, k, 0.05F, t1, uv, count * 8);
                    at(s.uvs, k, 0.95F, t1, uv, count * 8 + 2);
                    at(s.uvs, k, 0.95F, t0, uv, count * 8 + 4);
                    at(s.uvs, k, 0.05F, t0, uv, count * 8 + 6);
                    count++;
                }
            }

            return new NetCloth.Tufts(Arrays.copyOf(cell, count), Arrays.copyOf(place, count * 6), Arrays.copyOf(uv, count * 8));
        }

        private static void at(float[] uvs, int cell, float s, float t, float[] out, int o) {
            int b = cell * 8;

            for (int q = 0; q < 2; q++) {
                out[o + q] = (1.0F - s) * (1.0F - t) * uvs[b + q] + s * (1.0F - t) * uvs[b + 2 + q] + s * t * uvs[b + 4 + q] + (1.0F - s) * t * uvs[b + 6 + q];
            }
        }

        private static int hash(int k) {
            k ^= k >>> 16;
            k *= 2146121005;
            k ^= k >>> 15;
            k *= -2073254261;
            k ^= k >>> 16;
            return k & 2147483647;
        }

        private static float unit(int bits) {
            return (bits & 15) / 15.0F;
        }
    }
}
