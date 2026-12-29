package dev.mcsrts.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class WallCut {
    static final int MIN_OFFSET = 1;
    static final int MAX_OFFSET = 12;
    private static final double PLANE_EPS = 0.012;
    private static final int MAX_SCAN_RADIUS = 96;
    private static final double ROOF_UNIT_RADIUS = 10.0;
    private static final int ROOF_CHECK_HEIGHT = 16;
    private static final int AUTO_HOLD_TICKS = 20;

    static CutMode mode = CutMode.AUTO;
    static int heightOffset = 2;
    static boolean nightVisionEnabled;

    private static boolean active;
    private static int autoHoldTicks;
    private static int floorY;
    private static boolean hasFloorY;
    private static final List<double[]> SOLID_CAPS = new ArrayList<>();
    private static final List<double[]> EDGE_SEGMENTS = new ArrayList<>();
    private static int builtCutY = Integer.MIN_VALUE;
    private static int rebuildCountdown;
    private static final Matrix4f SAVED_PROJECTION = new Matrix4f();
    private static boolean planeApplied;
    private static boolean savedSmartCull = true;
    private static boolean cullingOverridden;
    private static MobEffectInstance nightVisionEffect;

    private WallCut() {
    }

    static void cycleMode() {
        mode = CutMode.values()[(mode.ordinal() + 1) % CutMode.values().length];
        autoHoldTicks = 0;
        refreshState();
    }

    static void adjustHeight(int delta) {
        if (active) {
            heightOffset = Mth.clamp(heightOffset + delta, MIN_OFFSET, MAX_OFFSET);
        } else {
            mode = CutMode.ON;
            refreshState();
        }
    }

    static boolean isActive() {
        return active;
    }

    private static void refreshState() {
        if (mode != CutMode.OFF) {
            sampleFloorY();
        }
        boolean wantActive = mode == CutMode.ON || (mode == CutMode.AUTO && autoHoldTicks > 0);
        if (wantActive != active) {
            builtCutY = Integer.MIN_VALUE;
        }
        active = wantActive && hasFloorY;
        setActive(active);
    }

    static void toggleLight() {
        nightVisionEnabled = !nightVisionEnabled;
        if (cullingOverridden) {
            applyNightVision(Minecraft.getInstance(), nightVisionEnabled);
        }
    }

    static void setActive(boolean enable) {
        Minecraft mc = Minecraft.getInstance();
        if (enable == cullingOverridden) {
            return;
        }
        cullingOverridden = enable;
        if (enable) {
            savedSmartCull = mc.smartCull;
            mc.smartCull = false;
        } else {
            mc.smartCull = savedSmartCull;
        }
        if (mc.levelRenderer != null) {
            mc.levelRenderer.needsUpdate();
        }
        applyNightVision(mc, enable && nightVisionEnabled);
    }

    private static void applyNightVision(Minecraft mc, boolean enable) {
        if (mc.player == null) {
            return;
        }
        if (enable) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                nightVisionEffect = new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false);
                mc.player.addEffect(nightVisionEffect);
            }
        } else if (nightVisionEffect != null) {
            if (mc.player.getEffect(MobEffects.NIGHT_VISION) == nightVisionEffect) {
                mc.player.removeEffect(MobEffects.NIGHT_VISION);
            }
            nightVisionEffect = null;
        }
    }

    static void reset() {
        hasFloorY = false;
        planeApplied = false;
        active = false;
        autoHoldTicks = 0;
        builtCutY = Integer.MIN_VALUE;
    }

    static void clear() {
        planeApplied = false;
        active = false;
        setActive(false);
        SOLID_CAPS.clear();
        EDGE_SEGMENTS.clear();
    }

    static Double cutY() {
        return active ? (double) (floorY + heightOffset) : null;
    }

    static void tick() {
        if (autoHoldTicks > 0) {
            --autoHoldTicks;
        }
        refreshState();
        if (active) {
            int cutLevel = floorY + heightOffset;
            if (cutLevel != builtCutY || ++rebuildCountdown >= 5) {
                builtCutY = cutLevel;
                rebuildCountdown = 0;
                rebuildCutGeometry(cutLevel);
            }
        }
    }

    private static void sampleFloorY() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Vec3 camPos = RtsClient.camera.pos();
        boolean hasSelection = !RtsClient.selectedIds.isEmpty();
        List<Vec3> positions = new ArrayList<>();
        List<Vec3> coveredPositions = new ArrayList<>();

        for (UnitView unit : RtsClient.allUnits()) {
            if (!unit.ally()) {
                continue;
            }
            Vec3 unitPos = RtsClient.interpPos(unit);
            if (hasSelection) {
                if (!RtsClient.selectedIds.contains(unit.entityId())) {
                    continue;
                }
            } else if (Math.hypot(unitPos.x - camPos.x, unitPos.z - camPos.z) > 24.0) {
                continue;
            }
            Entity entity = mc.level.getEntity(unit.entityId());
            if (entity == null || entity.onGround() || unit.incapacitated()) {
                positions.add(unitPos);
                if (hasSelection && hasRoofAbove(mc.level, unitPos)) {
                    coveredPositions.add(unitPos);
                }
            }
        }

        if (!coveredPositions.isEmpty()) {
            autoHoldTicks = AUTO_HOLD_TICKS;
        }
        if (positions.isEmpty()) {
            if (!hasFloorY) {
                floorY = Mth.floor(mc.player.getY() + 0.01);
                hasFloorY = true;
            }
            return;
        }

        double sampledY;
        if (!hasSelection) {
            positions.sort(Comparator.comparingDouble(v -> v.y));
            sampledY = positions.get((positions.size() - 1) / 2).y;
        } else {
            if (coveredPositions.isEmpty() && mode == CutMode.AUTO) {
                return;
            }
            sampledY = -Double.MAX_VALUE;
            for (Vec3 pos : positions) {
                if (coveredPositions.isEmpty() || coveredPositions.stream().anyMatch(
                        cov -> Math.hypot(cov.x - pos.x, cov.z - pos.z) <= ROOF_UNIT_RADIUS)) {
                    sampledY = Math.max(sampledY, pos.y);
                }
            }
        }
        floorY = Mth.floor(sampledY + 0.01);
        hasFloorY = true;
    }

    private static boolean hasRoofAbove(ClientLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(pos.x);
        int bz = Mth.floor(pos.z);
        int by = Mth.floor(pos.y + 0.01);
        for (int dy = 2; dy <= ROOF_CHECK_HEIGHT; ++dy) {
            if (!cutCollisionShape(level, cursor.set(bx, by + dy, bz)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static void applyClipPlane(Matrix4f modelView, Matrix4f projection, Vec3 camPos) {
        planeApplied = false;
        Double yCut = cutY();
        if (yCut == null) {
            return;
        }
        float planeDist = (float) (yCut + PLANE_EPS - camPos.y);
        if (planeDist > -0.5F) {
            return;
        }
        SAVED_PROJECTION.set(projection);
        planeApplied = true;
        Vector4f clipPlane = new Vector4f(0.0F, -1.0F, 0.0F, planeDist)
                .mul(new Matrix4f(modelView).invert().transpose());
        Vector4f q = new Vector4f(
                (Math.signum(clipPlane.x) + projection.m20()) / projection.m00(),
                (Math.signum(clipPlane.y) + projection.m21()) / projection.m11(),
                -1.0F,
                (1.0F + projection.m22()) / projection.m32());
        clipPlane.mul(2.0F / clipPlane.dot(q));
        projection.m02(clipPlane.x);
        projection.m12(clipPlane.y);
        projection.m22(clipPlane.z + 1.0F);
        projection.m32(clipPlane.w);
        RenderSystem.setProjectionMatrix(projection, RenderSystem.getVertexSorting());
    }

    static Matrix4f unclippedProjection(Matrix4f currentProjection) {
        return planeApplied ? SAVED_PROJECTION : currentProjection;
    }

    private static void rebuildCutGeometry(int cutLevel) {
        SOLID_CAPS.clear();
        EDGE_SEGMENTS.clear();
        ClientLevel level = Minecraft.getInstance().level;
        Vec3 camPos = RtsClient.camera.pos();
        Window window = Minecraft.getInstance().getWindow();

        double minX = camPos.x - 32.0;
        double maxX = camPos.x + 32.0;
        double minZ = camPos.z - 32.0;
        double maxZ = camPos.z + 32.0;

        for (int corner = 0; corner < 4; ++corner) {
            Vec3[] ray = RtsClient.camera.screenRay(
                    (corner & 1) * window.getGuiScaledWidth(),
                    (corner >> 1) * window.getGuiScaledHeight());
            if (ray != null && ray[1].y <= -0.05) {
                double t = (cutLevel - ray[0].y) / ray[1].y;
                if (t > 0.0) {
                    Vec3 hit = ray[0].add(ray[1].scale(t));
                    minX = Math.min(minX, hit.x);
                    maxX = Math.max(maxX, hit.x);
                    minZ = Math.min(minZ, hit.z);
                    maxZ = Math.max(maxZ, hit.z);
                }
            }
        }

        int gx0 = Mth.floor(Math.max(minX, camPos.x - MAX_SCAN_RADIUS)) - 1;
        int gx1 = Mth.floor(Math.min(maxX, camPos.x + MAX_SCAN_RADIUS)) + 1;
        int gz0 = Mth.floor(Math.max(minZ, camPos.z - MAX_SCAN_RADIUS)) - 1;
        int gz1 = Mth.floor(Math.min(maxZ, camPos.z + MAX_SCAN_RADIUS)) + 1;
        int spanX = gx1 - gx0 + 1;
        int spanZ = gz1 - gz0 + 1;

        AABB[][] grid = new AABB[spanX + 2][spanZ + 2];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int ix = 0; ix < spanX + 2; ++ix) {
            for (int iz = 0; iz < spanZ + 2; ++iz) {
                grid[ix][iz] = sampleCutBlockBox(level, cursor, gx0 + ix - 1, cutLevel, gz0 + iz - 1);
            }
        }

        for (int iz = 1; iz <= spanZ; ++iz) {
            double[] mergedRowCap = null;
            for (int ix = 1; ix <= spanX; ++ix) {
                AABB box = grid[ix][iz];
                if (box == null) {
                    mergedRowCap = null;
                    continue;
                }
                int bx = gx0 + ix - 1;
                int bz = gz0 + iz - 1;
                boolean fullCell = box.minX <= 0.0 && box.maxX >= 1.0 && box.minZ <= 0.0 && box.maxZ >= 1.0;
                if (fullCell && mergedRowCap != null) {
                    mergedRowCap[2] = bx + 1;
                } else {
                    double[] cap = {bx + box.minX, bz + box.minZ, bx + box.maxX, bz + box.maxZ};
                    SOLID_CAPS.add(cap);
                    mergedRowCap = fullCell ? cap : null;
                }

                double x0 = bx + box.minX;
                double z0 = bz + box.minZ;
                double x1 = bx + box.maxX;
                double z1 = bz + box.maxZ;
                if (box.minZ > 0.0 || grid[ix][iz - 1] == null) {
                    EDGE_SEGMENTS.add(new double[]{x0, z0, x1, z0});
                }
                if (box.maxZ < 1.0 || grid[ix][iz + 1] == null) {
                    EDGE_SEGMENTS.add(new double[]{x0, z1, x1, z1});
                }
                if (box.minX > 0.0 || grid[ix - 1][iz] == null) {
                    EDGE_SEGMENTS.add(new double[]{x0, z0, x0, z1});
                }
                if (box.maxX < 1.0 || grid[ix + 1][iz] == null) {
                    EDGE_SEGMENTS.add(new double[]{x1, z0, x1, z1});
                }
            }
        }
    }

    private static AABB sampleCutBlockBox(
            ClientLevel level, BlockPos.MutableBlockPos cursor, int bx, int cutY, int bz) {
        if (!level.hasChunk(bx >> 4, bz >> 4)) {
            return null;
        }
        VoxelShape upper = cutCollisionShape(level, cursor.set(bx, cutY, bz));
        if (upper.isEmpty() || upper.bounds().minY > 0.01) {
            return null;
        }
        VoxelShape lower = cutCollisionShape(level, cursor.set(bx, cutY - 1, bz));
        if (lower.isEmpty()) {
            return null;
        }
        AABB bounds = lower.bounds();
        return bounds.maxY >= 0.99 ? bounds : null;
    }

    private static VoxelShape cutCollisionShape(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.LEAVES) ? Shapes.empty() : state.getCollisionShape(level, pos);
    }

    static void renderOverlay(Matrix4f pose, Vec3 camPos) {
        if (!planeApplied || SOLID_CAPS.isEmpty() || builtCutY == Integer.MIN_VALUE) {
            return;
        }
        float relY = (float) (builtCutY - camPos.y);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder bb = tess.getBuilder();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (double[] cap : SOLID_CAPS) {
            emitFlatCap(bb, pose, camPos, cap[0], cap[1], cap[2], cap[3], relY + 0.003F, 8, 8, 9, 255);
        }
        tess.end();

        Matrix4f oldProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.setProjectionMatrix(SAVED_PROJECTION, RenderSystem.getVertexSorting());
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);

        double timeSec = (Util.getMillis() % 3600000L) / 1000.0;
        ClientConfig.Data cfg = ClientConfig.get();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        if (cfg.edgeLight) {
            for (double[] seg : EDGE_SEGMENTS) {
                emitEdgeGlow(bb, pose, camPos, seg, relY + 0.01F, timeSec);
            }
        }
        Vector3f camRight = new Vector3f(pose.m00(), pose.m10(), pose.m20()).normalize();
        Vector3f camUp = new Vector3f(pose.m01(), pose.m11(), pose.m21()).normalize();
        for (double[] seg : EDGE_SEGMENTS) {
            emitEdgeParticles(bb, pose, camPos, seg, relY, timeSec, camRight, camUp, cfg.particles.count);
        }
        tess.end();

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.setProjectionMatrix(oldProj, RenderSystem.getVertexSorting());
    }

    private static float pulseAt(double x, double z, double timeSec) {
        return (float) (0.72 + 0.18 * Math.sin(timeSec * 2.6 - (x + z) * 1.7) + 0.1 * Math.sin(timeSec * 5.3 + (x - z) * 2.9));
    }

    private static void emitEdgeGlow(
            BufferBuilder bb, Matrix4f pose, Vec3 camPos, double[] seg, float y, double timeSec) {
        boolean alongX = seg[3] - seg[1] < 1.0E-6;
        float x0 = (float) (seg[0] - camPos.x);
        float z0 = (float) (seg[1] - camPos.z);
        float x1 = (float) (seg[2] - camPos.x);
        float z1 = (float) (seg[3] - camPos.z);
        float nx = alongX ? 0.0F : 1.0F;
        float nz = alongX ? 1.0F : 0.0F;
        float p0 = pulseAt(seg[0], seg[1], timeSec);
        float p1 = pulseAt(seg[2], seg[3], timeSec);

        for (int side = -1; side <= 1; side += 2) {
            emitRibbonQuad(
                    bb, pose, x0, y, z0, x1, y, z1,
                    nx * side * 0.025F, 0.0F, nz * side * 0.025F,
                    245, 248, 255, (int) (235.0F * p0), (int) (235.0F * p1), (int) (190.0F * p0), (int) (190.0F * p1));
            emitRibbonQuad(
                    bb, pose, x0, y, z0, x1, y, z1,
                    nx * side * 0.22F, 0.0F, nz * side * 0.22F,
                    140, 175, 255, (int) (95.0F * p0), (int) (95.0F * p1), 0, 0);
        }
        emitRibbonQuad(
                bb, pose, x0, y, z0, x1, y, z1,
                0.0F, 0.3F * (p0 + p1) / 2.0F, 0.0F,
                175, 200, 255, (int) (70.0F * p0), (int) (70.0F * p1), 0, 0);
    }

    private static void emitRibbonQuad(
            BufferBuilder bb,
            Matrix4f pose,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            float dx,
            float dy,
            float dz,
            int r,
            int g,
            int b,
            int a0,
            int a1,
            int a2,
            int a3) {
        bb.vertex(pose, x0, y0, z0).color(r, g, b, a0).endVertex();
        bb.vertex(pose, x0 + dx, y0 + dy, z0 + dz).color(r, g, b, a2).endVertex();
        bb.vertex(pose, x1 + dx, y1 + dy, z1 + dz).color(r, g, b, a3).endVertex();
        bb.vertex(pose, x1, y1, z1).color(r, g, b, a1).endVertex();
    }

    private static void emitEdgeParticles(
            BufferBuilder bb,
            Matrix4f pose,
            Vec3 camPos,
            double[] seg,
            float y,
            double timeSec,
            Vector3f right,
            Vector3f up,
            int count) {
        long seed = Double.hashCode(seg[0] * 31.0 + seg[1] * 961.0 + seg[2] * 7.0 + seg[3] * 113.0);
        if (count == 1 && (seed & 1L) == 0L) {
            return;
        }
        for (int i = 0; i < count; ++i) {
            double period = 1.3 + hashUnit(seed, i, 0) * 1.2;
            double cycle = timeSec / period + hashUnit(seed, i, 1);
            long epoch = (long) cycle;
            double life = cycle - epoch;
            double frac = hashUnit(seed + epoch, i, 2);
            double wobble = Math.sin(timeSec * 2.0 + hashUnit(seed + epoch, i, 3) * 6.28) * 0.07;
            float px = (float) (seg[0] + (seg[2] - seg[0]) * frac + wobble - camPos.x);
            float pz = (float) (seg[1] + (seg[3] - seg[1]) * frac - wobble - camPos.z);
            float py = (float) (y + 0.03 + life * (0.35 + hashUnit(seed + epoch, i, 4) * 0.45));
            double fade = Math.sin(life * Math.PI) * (0.7 + 0.3 * Math.sin(timeSec * 11.0 + i * 2.1 + seed));
            float size = (float) (0.028 + hashUnit(seed + epoch, i, 5) * 0.032);
            int alpha = (int) (255.0 * Mth.clamp(fade, 0.0, 1.0));
            emitDiamond(bb, pose, px, py, pz, right, up, size * 2.4F, 130, 165, 255, alpha / 3);
            emitDiamond(bb, pose, px, py, pz, right, up, size, 250, 252, 255, alpha);
        }
    }

    private static void emitDiamond(
            BufferBuilder bb,
            Matrix4f pose,
            float x,
            float y,
            float z,
            Vector3f right,
            Vector3f up,
            float radius,
            int r,
            int g,
            int b,
            int a) {
        bb.vertex(pose, x - right.x * radius, y - right.y * radius, z - right.z * radius).color(r, g, b, a).endVertex();
        bb.vertex(pose, x - up.x * radius, y - up.y * radius, z - up.z * radius).color(r, g, b, a).endVertex();
        bb.vertex(pose, x + right.x * radius, y + right.y * radius, z + right.z * radius).color(r, g, b, a).endVertex();
        bb.vertex(pose, x + up.x * radius, y + up.y * radius, z + up.z * radius).color(r, g, b, a).endVertex();
    }

    private static double hashUnit(long seed, int idx, int salt) {
        long h = (seed * 31L + idx) * -7046029254386353131L + salt * -4417276706812531889L;
        h = (h ^ (h >>> 31)) * -4658895280553007687L;
        return (h >>> 11 & 0xFFFFFL) / 1048576.0;
    }

    private static void emitFlatCap(
            BufferBuilder bb,
            Matrix4f pose,
            Vec3 camPos,
            double x0,
            double z0,
            double x1,
            double z1,
            float y,
            int r,
            int g,
            int b,
            int a) {
        float fx0 = (float) (x0 - camPos.x);
        float fz0 = (float) (z0 - camPos.z);
        float fx1 = (float) (x1 - camPos.x);
        float fz1 = (float) (z1 - camPos.z);
        bb.vertex(pose, fx0, y, fz0).color(r, g, b, a).endVertex();
        bb.vertex(pose, fx0, y, fz1).color(r, g, b, a).endVertex();
        bb.vertex(pose, fx1, y, fz1).color(r, g, b, a).endVertex();
        bb.vertex(pose, fx1, y, fz0).color(r, g, b, a).endVertex();
    }

    static Vec3 snapToCutLevel(Vec3 pos) {
        ClientLevel level = Minecraft.getInstance().level;
        int bx = Mth.floor(pos.x);
        int bz = Mth.floor(pos.z);
        Vec3 best = null;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                if (cutCollisionShape(level, cursor.set(bx + dx, floorY, bz + dz)).isEmpty()
                        && cutCollisionShape(level, cursor.set(bx + dx, floorY + 1, bz + dz)).isEmpty()) {
                    Vec3 candidate = new Vec3(bx + dx + 0.5, floorY, bz + dz + 0.5);
                    if (best == null
                            || candidate.distanceToSqr(pos.x, floorY, pos.z) < best.distanceToSqr(pos.x, floorY, pos.z)) {
                        best = candidate;
                    }
                }
            }
        }
        return best != null ? best : new Vec3(pos.x, floorY, pos.z);
    }

    enum CutMode {
        AUTO,
        ON,
        OFF
    }
}
