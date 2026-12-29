package com.irondrone.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ModelShadows {
    private static final int RES = 16;
    private static final int MAX_PX = 480;
    private static final int FINE_PX = 160;
    private static final float ALPHA = 0.5F;
    private static final double MAX_HEIGHT = 6.0;
    private static final double MAX_DIST = 128.0;
    private static final Set<String> SKIP = Set.of("flare", "chaff", "pilot_body");
    private static final Map<EntityType<?>, Boolean> TYPES = new IdentityHashMap<>();
    private static final Map<RenderType, Boolean> CASTS = new IdentityHashMap<>();
    private static final Map<RenderType, ModelShadows.Tee> TEES = new IdentityHashMap<>();
    private static final Map<Integer, ModelShadows.Mask> MASKS = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> SHADOW_TYPES = new HashMap<>();
    private static final ArrayDeque<Integer> FREE_SLOTS = new ArrayDeque<>();
    private static int nextSlot;
    private static MultiBufferSource target;
    private static boolean capturing;
    private static final Matrix4f INV = new Matrix4f();
    private static final Vector3f TMP = new Vector3f();
    private static float ox;
    private static float oy;
    private static float oz;
    private static float[] pts = new float[4096];
    private static int count;
    private static final ArrayList<float[]> bakedFaces = new ArrayList<>();
    private static float[] bakedPoses = new float[768];
    private static final Matrix4f REL = new Matrix4f();
    private static final MultiBufferSource CAPTURE = type -> {
        VertexConsumer real = target.getBuffer(type);
        if (!casts(type)) {
            return real;
        } else {
            ModelShadows.Tee tee = TEES.computeIfAbsent(type, t -> new ModelShadows.Tee());
            tee.delegate = real;
            return tee;
        }
    };
    private static long budgetStart;
    private static int budget;
    private static int calls;
    private static byte[] grid = new byte[0];
    private static float[] proj = new float[0];

    private ModelShadows() {
    }

    public static void render(
        EntityRenderDispatcher dispatcher,
        Entity entity,
        double x,
        double y,
        double z,
        float yaw,
        float partial,
        PoseStack pose,
        MultiBufferSource buffers,
        int light
    ) {
        Minecraft mc = Minecraft.getInstance();
        Level level = entity.level();
        if (!capturing
            && casts(entity)
            && !entity.isInvisible()
            && (Boolean)mc.options.entityShadows().get()
            && !(x * x + y * y + z * z > 16384.0)
            && !AfterShaders.deferring()) {
            double ex = Mth.lerp(partial, entity.xOld, entity.getX());
            double ey = Mth.lerp(partial, entity.yOld, entity.getY());
            double ez = Mth.lerp(partial, entity.zOld, entity.getZ());
            double ground = ground(level, ex, ey, ez);
            float strength = Double.isNaN(ground) ? 0.0F : Mth.clamp((float)(1.0 - (ey - ground) / 6.0), 0.0F, 1.0F);
            if (strength <= 0.0F) {
                dispatcher.render(entity, x, y, z, yaw, partial, pose, buffers, light);
            } else {
                pose.last().pose().invert(INV);
                ox = (float)x;
                oy = (float)y;
                oz = (float)z;
                count = 0;
                bakedFaces.clear();
                target = buffers;
                capturing = true;
                dispatcher.setRenderShadow(false);

                try {
                    dispatcher.render(entity, x, y, z, yaw, partial, pose, CAPTURE, light);
                } finally {
                    capturing = false;
                    target = null;
                    dispatcher.setRenderShadow(true);
                }

                if (count != 0 || !bakedFaces.isEmpty()) {
                    float dx = 0.0F;
                    ModelShadows.Mask mask = MASKS.computeIfAbsent(entity.getId(), id -> new ModelShadows.Mask());
                    mask.used = level.getGameTime();
                    float plane = (float)(ground - ey);
                    long caught = caught();
                    if (!mask.ready || mask.caught != caught) {
                        expandBaked();
                        if (!mask.update(plane, dx)) {
                            return;
                        }

                        mask.caught = mask.fresh ? caught : Long.MIN_VALUE;
                    }

                    mask.draw(level, pose, buffers.getBuffer(shadowType(mask.id)), ex, ey, ez, x, y, z, (float)ground, strength);
                    if (++calls % 64 == 0) {
                        sweep(level.getGameTime());
                    }
                }
            }
        } else {
            dispatcher.render(entity, x, y, z, yaw, partial, pose, buffers, light);
        }
    }

    private static RenderType shadowType(ResourceLocation texture) {
        return SHADOW_TYPES.computeIfAbsent(
            texture,
            t -> RenderType.create(
                "irondrone_model_shadow",
                DefaultVertexFormat.NEW_ENTITY,
                Mode.QUADS,
                1536,
                false,
                false,
                CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_SHADOW_SHADER)
                    .setTextureState(new TextureStateShard(t, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .setOverlayState(RenderStateShard.OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                    .createCompositeState(false)
            )
        );
    }

    private static double ground(Level level, double x, double y, double z) {
        MutableBlockPos p = new MutableBlockPos(Mth.floor(x), Mth.floor(y + 0.25), Mth.floor(z));
        int i = 0;

        while (i <= 6.0) {
            if (p.getY() < level.getMinBuildHeight()) {
                return Double.NaN;
            }

            BlockState state = level.getBlockState(p);
            if (!state.isAir()) {
                VoxelShape shape = state.getBlockSupportShape(level, p);
                if (!shape.isEmpty()) {
                    double top = p.getY() + shape.max(Axis.Y);
                    if (top <= y + 0.3) {
                        return top;
                    }
                }
            }

            i++;
            p.move(Direction.DOWN);
        }

        return Double.NaN;
    }

    private static boolean casts(Entity entity) {
        return TYPES.computeIfAbsent(entity.getType(), type -> {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            return key.getNamespace().equals("irondrone") && !SKIP.contains(key.getPath());
        });
    }

    private static boolean casts(RenderType type) {
        return CASTS.computeIfAbsent(
            type,
            t -> {
                if (t.mode() != Mode.QUADS) {
                    return false;
                } else {
                    String name = t.toString();
                    int open = name.indexOf(91);
                    name = name.substring(open + 1);
                    return (name.startsWith("entity_") || name.startsWith("armor_cutout"))
                        && !name.startsWith("entity_shadow")
                        && !name.contains("emissive")
                        && !name.contains("glint")
                        && !name.startsWith("entity_no_outline");
                }
            }
        );
    }

    public static boolean capturing() {
        return capturing;
    }

    public static VertexConsumer direct(VertexConsumer buffer) {
        return buffer instanceof ModelShadows.Tee tee ? tee.delegate : buffer;
    }

    public static void addBaked(float[] positions, Matrix4f pose) {
        if (positions.length != 0) {
            int k = bakedFaces.size();
            if ((k + 1) * 12 > bakedPoses.length) {
                bakedPoses = Arrays.copyOf(bakedPoses, bakedPoses.length * 2);
            }

            INV.mul(pose, REL);
            int b = k * 12;
            bakedPoses[b] = REL.m00();
            bakedPoses[b + 1] = REL.m01();
            bakedPoses[b + 2] = REL.m02();
            bakedPoses[b + 3] = REL.m10();
            bakedPoses[b + 4] = REL.m11();
            bakedPoses[b + 5] = REL.m12();
            bakedPoses[b + 6] = REL.m20();
            bakedPoses[b + 7] = REL.m21();
            bakedPoses[b + 8] = REL.m22();
            bakedPoses[b + 9] = REL.m30() - ox;
            bakedPoses[b + 10] = REL.m31() - oy;
            bakedPoses[b + 11] = REL.m32() - oz;
            bakedFaces.add(positions);
        }
    }

    private static long caught() {
        long sig = 1125899906842597L;

        for (int i = 0; i < count; i++) {
            sig = 31L * sig + Math.round(pts[i] * 32.0F);
        }

        for (int k = 0; k < bakedFaces.size(); k++) {
            sig = 31L * sig + System.identityHashCode(bakedFaces.get(k));
            int b = k * 12;

            for (int j = 0; j < 12; j++) {
                sig = 31L * sig + Math.round(bakedPoses[b + j] * (j < 9 ? 512 : 32));
            }
        }

        return sig;
    }

    private static void expandBaked() {
        for (int k = 0; k < bakedFaces.size(); k++) {
            float[] p = bakedFaces.get(k);
            int b = k * 12;
            float m00 = bakedPoses[b];
            float m01 = bakedPoses[b + 1];
            float m02 = bakedPoses[b + 2];
            float m10 = bakedPoses[b + 3];
            float m11 = bakedPoses[b + 4];
            float m12 = bakedPoses[b + 5];
            float m20 = bakedPoses[b + 6];
            float m21 = bakedPoses[b + 7];
            float m22 = bakedPoses[b + 8];
            float tx = bakedPoses[b + 9];
            float ty = bakedPoses[b + 10];
            float tz = bakedPoses[b + 11];
            int n = p.length - p.length % 3;
            if (count + n > pts.length) {
                pts = Arrays.copyOf(pts, Math.max(pts.length * 2, count + n));
            }

            for (int i = 0; i < n; i += 3) {
                float x = p[i];
                float y = p[i + 1];
                float z = p[i + 2];
                pts[count++] = m00 * x + m10 * y + m20 * z + tx;
                pts[count++] = m01 * x + m11 * y + m21 * z + ty;
                pts[count++] = m02 * x + m12 * y + m22 * z + tz;
            }
        }

        bakedFaces.clear();
    }

    private static void take(float x, float y, float z) {
        INV.transformPosition(x, y, z, TMP);
        if (count + 3 > pts.length) {
            pts = Arrays.copyOf(pts, pts.length * 2);
        }

        pts[count++] = TMP.x - ox;
        pts[count++] = TMP.y - oy;
        pts[count++] = TMP.z - oz;
    }

    private static void sweep(long now) {
        Iterator<ModelShadows.Mask> it = MASKS.values().iterator();

        while (it.hasNext()) {
            ModelShadows.Mask mask = it.next();
            if (now - mask.used > 40L || now < mask.used) {
                mask.release();
                it.remove();
            }
        }
    }

    public static void clear() {
        MASKS.values().forEach(ModelShadows.Mask::release);
        MASKS.clear();
    }

    private static final class Mask {
        final int slot;
        final ResourceLocation id;
        DynamicTexture texture;
        int texW;
        int texH;
        int px0;
        int pz0;
        int w;
        int h;
        int res;
        int dirtyW;
        int dirtyH;
        float plane;
        float dx;
        long signature = Long.MIN_VALUE;
        long caught = Long.MIN_VALUE;
        boolean fresh;
        long used;
        boolean ready;

        Mask() {
            Integer free = ModelShadows.FREE_SLOTS.poll();
            this.slot = free != null ? free : ModelShadows.nextSlot++;
            this.id = ResourceLocation.fromNamespaceAndPath("irondrone", "dynamic/shadow_" + this.slot);
        }

        boolean update(float plane, float dx) {
            int verts = ModelShadows.count / 3;
            if (ModelShadows.proj.length < verts * 2) {
                ModelShadows.proj = new float[verts * 2];
            }

            float minX = Float.MAX_VALUE;
            float minZ = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxZ = -Float.MAX_VALUE;
            int i = 0;

            for (int j = 0; i < ModelShadows.count; j += 2) {
                float above = Math.max(0.0F, ModelShadows.pts[i + 1] - plane);
                float px = ModelShadows.pts[i] - above * dx;
                float pz = ModelShadows.pts[i + 2];
                ModelShadows.proj[j] = px;
                ModelShadows.proj[j + 1] = pz;
                minX = Math.min(minX, px);
                maxX = Math.max(maxX, px);
                minZ = Math.min(minZ, pz);
                maxZ = Math.max(maxZ, pz);
                i += 3;
            }

            float extent = Math.max(maxX - minX, maxZ - minZ);
            int r = extent * 64.0F <= 160.0F
                ? 64
                : (extent * 32.0F <= 160.0F ? 32 : (extent * 16.0F <= 480.0F ? 16 : (extent * 8.0F <= 480.0F ? 8 : (extent * 4.0F <= 480.0F ? 4 : 0))));
            if (r == 0) {
                return false;
            } else {
                int nx0 = Mth.floor(minX * r) - 1;
                int nz0 = Mth.floor(minZ * r) - 1;
                int nw = Mth.ceil(maxX * r) + 1 - nx0;
                int nh = Mth.ceil(maxZ * r) + 1 - nz0;
                long sig = 1125899906842597L;
                sig = 31L * sig + r;
                sig = 31L * sig + nx0;
                sig = 31L * sig + nz0;
                sig = 31L * sig + nw;
                sig = 31L * sig + nh;

                for (int j = 0; j < verts * 2; j++) {
                    sig = 31L * sig + Math.round(ModelShadows.proj[j] * r * 2.0F);
                }

                if (this.ready && sig == this.signature) {
                    this.fresh = true;
                    return true;
                } else {
                    long now = System.nanoTime();
                    if (now - ModelShadows.budgetStart > 8000000L) {
                        ModelShadows.budgetStart = now;
                        ModelShadows.budget = 6;
                    }

                    if (this.ready && ModelShadows.budget <= 0) {
                        this.fresh = false;
                        return true;
                    } else {
                        this.fresh = true;
                        ModelShadows.budget--;
                        this.signature = sig;
                        this.res = r;
                        this.px0 = nx0;
                        this.pz0 = nz0;
                        this.w = nw;
                        this.h = nh;
                        this.plane = plane;
                        this.dx = dx;
                        this.rasterise(verts);
                        this.ready = true;
                        return true;
                    }
                }
            }
        }

        private void rasterise(int verts) {
            if (ModelShadows.grid.length < this.w * this.h) {
                ModelShadows.grid = new byte[Math.max(this.w * this.h, ModelShadows.grid.length * 2)];
            }

            Arrays.fill(ModelShadows.grid, 0, this.w * this.h, (byte)0);

            for (int j = 0; j < verts * 2; j += 2) {
                ModelShadows.proj[j] = ModelShadows.proj[j] * this.res - this.px0;
                ModelShadows.proj[j + 1] = ModelShadows.proj[j + 1] * this.res - this.pz0;
            }

            for (int q = 0; q + 3 < verts; q += 4) {
                int b = q * 2;
                this.triangle(
                    ModelShadows.proj[b],
                    ModelShadows.proj[b + 1],
                    ModelShadows.proj[b + 2],
                    ModelShadows.proj[b + 3],
                    ModelShadows.proj[b + 4],
                    ModelShadows.proj[b + 5]
                );
                this.triangle(
                    ModelShadows.proj[b],
                    ModelShadows.proj[b + 1],
                    ModelShadows.proj[b + 4],
                    ModelShadows.proj[b + 5],
                    ModelShadows.proj[b + 6],
                    ModelShadows.proj[b + 7]
                );
            }

            if (this.texture == null || this.texW < this.w || this.texH < this.h) {
                this.texW = Math.max(this.texW, this.w + 63 & -64);
                this.texH = Math.max(this.texH, this.h + 63 & -64);
                this.texture = new DynamicTexture(this.texW, this.texH, true);
                Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
                this.dirtyW = this.texW;
                this.dirtyH = this.texH;
            }

            NativeImage image = this.texture.getPixels();
            int cw = Math.max(this.dirtyW, this.w);
            int ch = Math.max(this.dirtyH, this.h);

            for (int j = 0; j < ch; j++) {
                for (int i = 0; i < cw; i++) {
                    image.setPixelRGBA(i, j, i < this.w && j < this.h && ModelShadows.grid[j * this.w + i] != 0 ? -16777216 : 0);
                }
            }

            this.dirtyW = this.w;
            this.dirtyH = this.h;
            this.texture.upload();
        }

        private void triangle(float ax, float az, float bx, float bz, float cx, float cz) {
            float area = (bx - ax) * (cz - az) - (bz - az) * (cx - ax);
            if (!(Math.abs(area) < 0.001F)) {
                if (area < 0.0F) {
                    float t = bx;
                    bx = cx;
                    cx = t;
                    t = bz;
                    bz = cz;
                    cz = t;
                }

                int x0 = Math.max(0, Mth.floor(Math.min(ax, Math.min(bx, cx))));
                int x1 = Math.min(this.w - 1, Mth.ceil(Math.max(ax, Math.max(bx, cx))));
                int z0 = Math.max(0, Mth.floor(Math.min(az, Math.min(bz, cz))));
                int z1 = Math.min(this.h - 1, Mth.ceil(Math.max(az, Math.max(bz, cz))));

                for (int j = z0; j <= z1; j++) {
                    float pz = j + 0.5F;
                    int row = j * this.w;

                    for (int i = x0; i <= x1; i++) {
                        float px = i + 0.5F;
                        if ((bx - ax) * (pz - az) - (bz - az) * (px - ax) >= 0.0F
                            && (cx - bx) * (pz - bz) - (cz - bz) * (px - bx) >= 0.0F
                            && (ax - cx) * (pz - cz) - (az - cz) * (px - cx) >= 0.0F) {
                            ModelShadows.grid[row + i] = 1;
                        }
                    }
                }
            }
        }

        void draw(
            Level level, PoseStack pose, VertexConsumer out, double ex, double ey, double ez, double rx, double ry, double rz, float ground, float strength
        ) {
            float mx0 = (float)this.px0 / this.res;
            float mx1 = (float)(this.px0 + this.w) / this.res;
            float mz0 = (float)this.pz0 / this.res;
            float mz1 = (float)(this.pz0 + this.h) / this.res;
            float lo = -2.0F;
            float hi = 1.5F;
            float spreadA = Math.min(lo * this.dx, hi * this.dx);
            float spreadB = Math.max(lo * this.dx, hi * this.dx);
            int bx0 = Mth.floor(ex + mx0 + spreadA);
            int bx1 = Mth.floor(ex + mx1 + spreadB);
            int bz0 = Mth.floor(ez + mz0);
            int bz1 = Mth.floor(ez + mz1);
            int top = Mth.floor(ground + hi);
            int bottom = Mth.floor(ground + lo);
            Pose last = pose.last();
            MutableBlockPos p = new MutableBlockPos();

            for (int bz = bz0; bz <= bz1; bz++) {
                for (int bx = bx0; bx <= bx1; bx++) {
                    for (int by = top; by >= bottom; by--) {
                        p.set(bx, by, bz);
                        BlockState state = level.getBlockState(p);
                        if (!state.isAir()) {
                            VoxelShape shape = state.getBlockSupportShape(level, p);
                            if (!shape.isEmpty()) {
                                if (state.getRenderShape() != RenderShape.INVISIBLE) {
                                    double surface = by + shape.max(Axis.Y);
                                    if (!(surface > ground + hi) && !(surface < ground + lo)) {
                                        p.setY(Mth.floor(surface + 0.01));
                                        int raw = level.getMaxLocalRawBrightness(p);
                                        float alpha = raw > 3 ? 0.5F * strength * LightTexture.getBrightness(level.dimensionType(), raw) : 0.0F;
                                        if (alpha > 0.01F) {
                                            this.quad(
                                                last,
                                                out,
                                                bx,
                                                bz,
                                                surface,
                                                alpha,
                                                ex,
                                                ey,
                                                ez,
                                                rx,
                                                ry,
                                                rz,
                                                (float)(surface - ey) - this.plane,
                                                mx0,
                                                mx1,
                                                mz0,
                                                mz1
                                            );
                                        }
                                    }
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }

        private void quad(
            Pose pose,
            VertexConsumer out,
            int bx,
            int bz,
            double surface,
            float alpha,
            double ex,
            double ey,
            double ez,
            double rx,
            double ry,
            double rz,
            float rise,
            float mx0,
            float mx1,
            float mz0,
            float mz1
        ) {
            float shift = rise * this.dx;
            float lx0 = (float)(bx - ex);
            float lx1 = lx0 + 1.0F;
            float lz0 = (float)(bz - ez);
            float lz1 = lz0 + 1.0F;
            float ux0 = Math.max(lx0 - shift, mx0);
            float ux1 = Math.min(lx1 - shift, mx1);
            float uz0 = Math.max(lz0, mz0);
            float uz1 = Math.min(lz1, mz1);
            if (!(ux0 >= ux1) && !(uz0 >= uz1)) {
                float y = (float)(surface - ey + ry);
                float x0 = (float)(ux0 + shift + rx);
                float x1 = (float)(ux1 + shift + rx);
                float z0 = (float)(uz0 + rz);
                float z1 = (float)(uz1 + rz);
                float u0 = (ux0 * this.res - this.px0) / this.texW;
                float u1 = (ux1 * this.res - this.px0) / this.texW;
                float v0 = (uz0 * this.res - this.pz0) / this.texH;
                float v1 = (uz1 * this.res - this.pz0) / this.texH;
                int color = Mth.floor(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 16777215;
                vertex(pose, out, color, x0, y, z0, u0, v0);
                vertex(pose, out, color, x0, y, z1, u0, v1);
                vertex(pose, out, color, x1, y, z1, u1, v1);
                vertex(pose, out, color, x1, y, z0, u1, v0);
            }
        }

        private static void vertex(Pose pose, VertexConsumer out, int color, float x, float y, float z, float u, float v) {
            Vector3f at = pose.pose().transformPosition(x, y, z, new Vector3f());
            out.addVertex(at.x(), at.y(), at.z(), color, u, v, OverlayTexture.NO_OVERLAY, 15728880, 0.0F, 1.0F, 0.0F);
        }

        void release() {
            if (this.texture != null) {
                Minecraft.getInstance().getTextureManager().release(this.id);
                this.texture = null;
            }

            ModelShadows.FREE_SLOTS.add(this.slot);
        }
    }

    public static final class Recorder implements VertexConsumer {
        private final VertexConsumer delegate;
        private float[] data = new float[768];
        private int n;

        public Recorder(VertexConsumer delegate) {
            this.delegate = delegate;
        }

        public float[] positions() {
            return Arrays.copyOf(this.data, this.n - this.n % 12);
        }

        private void keep(float x, float y, float z) {
            if (this.n + 3 > this.data.length) {
                this.data = Arrays.copyOf(this.data, this.data.length * 2);
            }

            this.data[this.n++] = x;
            this.data[this.n++] = y;
            this.data[this.n++] = z;
        }

        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            this.keep(x, y, z);
            return this;
        }

        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            this.delegate.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
            this.keep(x, y, z);
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.delegate.setColor(r, g, b, a);
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        public VertexConsumer setNormal(float x, float y, float z) {
            this.delegate.setNormal(x, y, z);
            return this;
        }
    }

    private static final class Tee implements VertexConsumer {
        VertexConsumer delegate;

        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            ModelShadows.take(x, y, z);
            return this;
        }

        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            this.delegate.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
            ModelShadows.take(x, y, z);
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.delegate.setColor(r, g, b, a);
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        public VertexConsumer setNormal(float x, float y, float z) {
            this.delegate.setNormal(x, y, z);
            return this;
        }
    }
}
