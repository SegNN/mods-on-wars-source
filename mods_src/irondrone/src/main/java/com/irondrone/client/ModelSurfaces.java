package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Marking;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

final class ModelSurfaces {
    private static final Map<BakedGeoModel, Map<ResourceLocation, ModelSurfaces>> CACHE = new WeakHashMap<>();
    private static final ResourceLocation NO_TEXTURE = IronDrone.id("none");
    final Map<String, ModelSurfaces.Bone> bones = new HashMap<>();
    final List<ModelSurfaces.Face> faces = new ArrayList<>();
    private final ModelSurfaces.Mask mask;
    float minX = Float.MAX_VALUE;
    float minY = Float.MAX_VALUE;
    float minZ = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    float maxY = -Float.MAX_VALUE;
    float maxZ = -Float.MAX_VALUE;
    static final int STRIDE = 8;
    private static final float TAKES = 0.35F;
    private static final float LIFT = 0.003F;
    private static final int C = 6;
    private static final float CELL = 0.03125F;
    private static final float SMALLEST = 7.0F;

    private static boolean leftOut(String bone) {
        return bone.equals("camo_net") || bone.equals("camo_net_rear") || bone.equals("fob_net");
    }

    static ModelSurfaces of(BakedGeoModel model, @Nullable ResourceLocation texture) {
        return CACHE.computeIfAbsent(model, k -> new HashMap<>())
            .computeIfAbsent(texture == null ? NO_TEXTURE : texture, t -> new ModelSurfaces(model, texture));
    }

    static void clear() {
        CACHE.clear();
    }

    private ModelSurfaces(BakedGeoModel model, @Nullable ResourceLocation texture) {
        this.mask = ModelSurfaces.Mask.of(texture);

        for (GeoBone bone : model.topLevelBones()) {
            this.walk(bone, new Matrix4f());
        }

        if (this.faces.isEmpty()) {
            this.minX = this.minY = this.minZ = this.maxX = this.maxY = this.maxZ = 0.0F;
        }
    }

    private void walk(GeoBone geo, Matrix4f parent) {
        if (!leftOut(geo.getName())) {
            Matrix4f m = new Matrix4f(parent);
            float px = geo.getPivotX() / 16.0F;
            float py = geo.getPivotY() / 16.0F;
            float pz = geo.getPivotZ() / 16.0F;
            BoneSnapshot bind = geo.getInitialSnapshot();
            float rx = bind != null ? bind.getRotX() : geo.getRotX();
            float ry = bind != null ? bind.getRotY() : geo.getRotY();
            float rz = bind != null ? bind.getRotZ() : geo.getRotZ();
            m.translate(px, py, pz);
            if (rx != 0.0F || ry != 0.0F || rz != 0.0F) {
                m.rotate(new Quaternionf().rotationZYX(rz, ry, rx));
            }

            m.translate(-px, -py, -pz);
            ModelSurfaces.Bone bone = new ModelSurfaces.Bone(geo.getName(), m);
            this.bones.put(bone.name, bone);
            float[] local = new float[12];
            float[] rest = new float[12];
            float[] uv = new float[8];
            Vector4f v = new Vector4f();

            for (GeoCube cube : geo.getCubes()) {
                Vec3 pivot = cube.pivot();
                Vec3 rot = cube.rotation();
                Matrix4f c = new Matrix4f()
                    .translate((float)pivot.x / 16.0F, (float)pivot.y / 16.0F, (float)pivot.z / 16.0F)
                    .rotateZ((float)rot.z)
                    .rotateY((float)rot.y)
                    .rotateX((float)rot.x)
                    .translate((float)(-pivot.x) / 16.0F, (float)(-pivot.y) / 16.0F, (float)(-pivot.z) / 16.0F);

                for (GeoQuad quad : cube.quads()) {
                    if (quad != null && quad.vertices().length == 4) {
                        GeoVertex[] vs = quad.vertices();

                        for (int i = 0; i < 4; i++) {
                            Vector3f p = vs[i].position();
                            c.transform(v.set(p.x(), p.y(), p.z(), 1.0F));
                            local[i * 3] = v.x;
                            local[i * 3 + 1] = v.y;
                            local[i * 3 + 2] = v.z;
                            m.transform(v);
                            rest[i * 3] = v.x;
                            rest[i * 3 + 1] = v.y;
                            rest[i * 3 + 2] = v.z;
                            uv[i * 2] = vs[i].texU();
                            uv[i * 2 + 1] = vs[i].texV();
                        }

                        Vector3f e1 = new Vector3f(local[3] - local[0], local[4] - local[1], local[5] - local[2]);
                        Vector3f e3 = new Vector3f(local[9] - local[0], local[10] - local[1], local[11] - local[2]);
                        if (!(e1.lengthSquared() < 1.0E-9F) && !(e3.lengthSquared() < 1.0E-9F) && !(new Vector3f(e1).cross(e3).length() < 1.0E-7F)) {
                            Vector3f ln = c.transformDirection(new Vector3f(quad.normal())).normalize();
                            Vector3f n = m.transformDirection(new Vector3f(ln)).normalize();
                            ModelSurfaces.Face face = new ModelSurfaces.Face(bone, local, rest, uv, ln, n, this.mask);
                            bone.faces.add(face);
                            this.faces.add(face);
                            this.minX = Math.min(this.minX, face.minX);
                            this.minY = Math.min(this.minY, face.minY);
                            this.minZ = Math.min(this.minZ, face.minZ);
                            this.maxX = Math.max(this.maxX, face.maxX);
                            this.maxY = Math.max(this.maxY, face.maxY);
                            this.maxZ = Math.max(this.maxZ, face.maxZ);
                        }
                    }
                }
            }

            for (GeoBone child : geo.getChildBones()) {
                this.walk(child, m);
            }
        }
    }

    @Nullable
    ModelSurfaces.Hit pick(Map<String, Matrix4f> poses, Vector3f origin, Vector3f dir) {
        ModelSurfaces.Hit best = null;
        Vector3f o = new Vector3f();
        Vector3f d = new Vector3f();
        float[] st = new float[2];

        for (Entry<String, Matrix4f> e : poses.entrySet()) {
            ModelSurfaces.Bone bone = this.bones.get(e.getKey());
            if (bone != null && !bone.faces.isEmpty()) {
                Matrix4f inv = new Matrix4f((Matrix4fc)e.getValue()).invert();
                inv.transformPosition(origin, o);
                inv.transformDirection(dir, d);

                for (ModelSurfaces.Face f : bone.faces) {
                    if (!(f.localNormal.dot(d) >= 0.0F)) {
                        float t = Math.min(triangle(f.local, 0, 1, 2, o, d), triangle(f.local, 0, 2, 3, o, d));
                        if (!(t >= (best == null ? Float.MAX_VALUE : best.t))) {
                            Vector3f at = new Vector3f(d).mul(t).add(o);
                            f.st(f.local, at.x, at.y, at.z, st);
                            if (f.painted(this.mask, st[0], st[1])) {
                                best = new ModelSurfaces.Hit(f, t, at);
                            }
                        }
                    }
                }
            }
        }

        return best;
    }

    private static float triangle(float[] q, int a, int b, int c, Vector3f o, Vector3f d) {
        float ax = q[a * 3];
        float ay = q[a * 3 + 1];
        float az = q[a * 3 + 2];
        float e1x = q[b * 3] - ax;
        float e1y = q[b * 3 + 1] - ay;
        float e1z = q[b * 3 + 2] - az;
        float e2x = q[c * 3] - ax;
        float e2y = q[c * 3 + 1] - ay;
        float e2z = q[c * 3 + 2] - az;
        float px = d.y * e2z - d.z * e2y;
        float py = d.z * e2x - d.x * e2z;
        float pz = d.x * e2y - d.y * e2x;
        float det = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(det) < 1.0E-12F) {
            return Float.MAX_VALUE;
        } else {
            float inv = 1.0F / det;
            float tx = o.x - ax;
            float ty = o.y - ay;
            float tz = o.z - az;
            float u = (tx * px + ty * py + tz * pz) * inv;
            if (!(u < 0.0F) && !(u > 1.0F)) {
                float qx = ty * e1z - tz * e1y;
                float qy = tz * e1x - tx * e1z;
                float qz = tx * e1y - ty * e1x;
                float v = (d.x * qx + d.y * qy + d.z * qz) * inv;
                if (!(v < 0.0F) && !(u + v > 1.0F)) {
                    float t = (e2x * qx + e2y * qy + e2z * qz) * inv;
                    return t > 1.0E-6F ? t : Float.MAX_VALUE;
                } else {
                    return Float.MAX_VALUE;
                }
            } else {
                return Float.MAX_VALUE;
            }
        }
    }

    static ModelSurfaces.Frame frame(Marking sign, float aspect) {
        Vector3f n = new Vector3f(sign.nx(), sign.ny(), sign.nz()).normalize();
        Vector3f ref = Math.abs(n.y) < 0.85F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(0.0F, 0.0F, -1.0F);
        Vector3f up = ref.sub(new Vector3f(n).mul(ref.dot(n))).normalize();
        if (sign.rot() != 0.0F) {
            up.rotateAxis(-sign.rot() * (float) Math.PI / 180.0F, n.x, n.y, n.z);
        }

        Vector3f right = new Vector3f(up).cross(n).normalize();
        float h = sign.size() / 16.0F;
        return new ModelSurfaces.Frame(
            new Vector3f(sign.x(), sign.y(), sign.z()).div(16.0F), n, up, right, h, h * aspect, Math.max(1.5F, 0.3F * sign.size()) / 16.0F
        );
    }

    Map<String, float[]> paint(Marking sign, float aspect) {
        Map<String, ModelSurfaces.FloatList> out = new HashMap<>();
        this.lay(frame(sign, aspect), out);
        if (sign.mirrored() && Math.abs(sign.x()) > 1.5F) {
            this.lay(frame(sign.twin(), aspect), out);
        }

        Map<String, float[]> done = new HashMap<>();
        out.forEach((bone, list) -> done.put(bone, list.toArray()));
        return done;
    }

    private void lay(ModelSurfaces.Frame f, Map<String, ModelSurfaces.FloatList> out) {
        float bx0 = Float.MAX_VALUE;
        float by0 = Float.MAX_VALUE;
        float bz0 = Float.MAX_VALUE;
        float bx1 = -Float.MAX_VALUE;
        float by1 = -Float.MAX_VALUE;
        float bz1 = -Float.MAX_VALUE;

        for (int i = 0; i < 8; i++) {
            Vector3f c = new Vector3f(f.middle)
                .add(new Vector3f(f.right).mul((i & 1) == 0 ? -f.width / 2.0F : f.width / 2.0F))
                .add(new Vector3f(f.up).mul((i & 2) == 0 ? -f.height / 2.0F : f.height / 2.0F))
                .add(new Vector3f(f.normal).mul((i & 4) == 0 ? -f.depth : f.depth));
            bx0 = Math.min(bx0, c.x);
            by0 = Math.min(by0, c.y);
            bz0 = Math.min(bz0, c.z);
            bx1 = Math.max(bx1, c.x);
            by1 = Math.max(by1, c.y);
            bz1 = Math.max(bz1, c.z);
        }

        float[] poly = new float[72];
        float[] next = new float[72];
        float[] st = new float[2];
        float[] p = new float[3];

        for (ModelSurfaces.Face face : this.faces) {
            if (!(face.maxX < bx0)
                && !(face.minX > bx1)
                && !(face.maxY < by0)
                && !(face.minY > by1)
                && !(face.maxZ < bz0)
                && !(face.minZ > bz1)
                && !(face.normal.dot(f.normal) < 0.35F)) {
                for (int i = 0; i < 4; i++) {
                    corner(
                        poly,
                        i,
                        f,
                        face.rest[i * 3],
                        face.rest[i * 3 + 1],
                        face.rest[i * 3 + 2],
                        face.local[i * 3],
                        face.local[i * 3 + 1],
                        face.local[i * 3 + 2]
                    );
                }

                int n = clipToSign(poly, 4, next, f);
                if (n >= 3) {
                    float s0 = Float.MAX_VALUE;
                    float s1 = -Float.MAX_VALUE;
                    float t0 = Float.MAX_VALUE;
                    float t1 = -Float.MAX_VALUE;

                    for (int i = 0; i < n; i++) {
                        face.st(face.local, poly[i * 6 + 3], poly[i * 6 + 4], poly[i * 6 + 5], st);
                        s0 = Math.min(s0, st[0]);
                        s1 = Math.max(s1, st[0]);
                        t0 = Math.min(t0, st[1]);
                        t1 = Math.max(t1, st[1]);
                    }

                    int i0 = clamp((int)Math.floor(s0 * face.along1 + 1.0E-4F), face.along1);
                    int i1 = clamp((int)Math.ceil(s1 * face.along1 - 1.0E-4F) - 1, face.along1);
                    int j0 = clamp((int)Math.floor(t0 * face.along3 + 1.0E-4F), face.along3);
                    int j1 = clamp((int)Math.ceil(t1 * face.along3 - 1.0E-4F) - 1, face.along3);
                    int painted = 0;
                    int total = (i1 - i0 + 1) * (j1 - j0 + 1);

                    for (int j = j0; j <= j1; j++) {
                        for (int i = i0; i <= i1; i++) {
                            if (face.texel(this.mask, i, j)) {
                                painted++;
                            }
                        }
                    }

                    if (painted != 0) {
                        ModelSurfaces.FloatList list = out.computeIfAbsent(face.bone.name, k -> new ModelSurfaces.FloatList());
                        if (painted == total) {
                            emit(list, poly, n, f, face.localNormal);
                        } else {
                            for (int j = j0; j <= j1; j++) {
                                int ix = i0;

                                while (ix <= i1) {
                                    if (!face.texel(this.mask, ix, j)) {
                                        ix++;
                                    } else {
                                        int start = ix;

                                        while (ix <= i1 && face.texel(this.mask, ix, j)) {
                                            ix++;
                                        }

                                        float sa = (float)start / face.along1;
                                        float sb = (float)ix / face.along1;
                                        float ta = (float)j / face.along3;
                                        float tb = (float)(j + 1) / face.along3;
                                        float[][] stc = new float[][]{{sa, ta}, {sb, ta}, {sb, tb}, {sa, tb}};
                                        float[] l = new float[3];

                                        for (int k = 0; k < 4; k++) {
                                            ModelSurfaces.Face.at(face.rest, stc[k][0], stc[k][1], p, 0);
                                            ModelSurfaces.Face.at(face.local, stc[k][0], stc[k][1], l, 0);
                                            corner(poly, k, f, p[0], p[1], p[2], l[0], l[1], l[2]);
                                        }

                                        int m = clipToSign(poly, 4, next, f);
                                        if (m >= 3) {
                                            emit(list, poly, m, f, face.localNormal);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static int clamp(int i, int n) {
        return Math.max(0, Math.min(n - 1, i));
    }

    private static void corner(float[] poly, int i, ModelSurfaces.Frame f, float rx, float ry, float rz, float lx, float ly, float lz) {
        float dx = rx - f.middle.x;
        float dy = ry - f.middle.y;
        float dz = rz - f.middle.z;
        poly[i * 6] = dx * f.right.x + dy * f.right.y + dz * f.right.z;
        poly[i * 6 + 1] = dx * f.up.x + dy * f.up.y + dz * f.up.z;
        poly[i * 6 + 2] = dx * f.normal.x + dy * f.normal.y + dz * f.normal.z;
        poly[i * 6 + 3] = lx;
        poly[i * 6 + 4] = ly;
        poly[i * 6 + 5] = lz;
    }

    private static int clipToSign(float[] poly, int n, float[] next, ModelSurfaces.Frame f) {
        n = clip(poly, n, next, 0, -f.width / 2.0F, 1);
        n = clip(next, n, poly, 0, f.width / 2.0F, -1);
        n = clip(poly, n, next, 1, -f.height / 2.0F, 1);
        n = clip(next, n, poly, 1, f.height / 2.0F, -1);
        n = clip(poly, n, next, 2, -f.depth, 1);
        return clip(next, n, poly, 2, f.depth, -1);
    }

    private static void emit(ModelSurfaces.FloatList list, float[] poly, int n, ModelSurfaces.Frame f, Vector3f ln) {
        for (int i = 1; i + 1 < n; i += 2) {
            emitCorner(list, poly, 0, f, ln);
            emitCorner(list, poly, i, f, ln);
            emitCorner(list, poly, i + 1, f, ln);
            emitCorner(list, poly, Math.min(i + 2, n - 1), f, ln);
        }
    }

    private static void emitCorner(ModelSurfaces.FloatList list, float[] poly, int i, ModelSurfaces.Frame f, Vector3f ln) {
        float u = poly[i * 6] / f.width + 0.5F;
        float v = 0.5F - poly[i * 6 + 1] / f.height;
        list.add(poly[i * 6 + 3] + ln.x * 0.003F, poly[i * 6 + 4] + ln.y * 0.003F, poly[i * 6 + 5] + ln.z * 0.003F, u, v, ln.x, ln.y, ln.z);
    }

    private static int clip(float[] in, int n, float[] out, int axis, float at, int side) {
        int m = 0;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float a = (in[i * 6 + axis] - at) * side;
            float b = (in[j * 6 + axis] - at) * side;
            if (a >= 0.0F && m < 12) {
                System.arraycopy(in, i * 6, out, m++ * 6, 6);
            }

            if (a >= 0.0F != b >= 0.0F && m < 12) {
                float t = a / (a - b);

                for (int k = 0; k < 6; k++) {
                    out[m * 6 + k] = in[i * 6 + k] + (in[j * 6 + k] - in[i * 6 + k]) * t;
                }

                m++;
            }
        }

        return m;
    }

    @Nullable
    ModelSurfaces.Spot spot(ModelSurfaces.Side side) {
        int ax = side.axis;
        int a1 = ax == 0 ? 2 : 0;
        int a2 = ax == 1 ? 2 : 1;
        float lo1 = this.min(a1);
        float lo2 = this.min(a2);
        int w = (int)Math.ceil((this.max(a1) - lo1) / 0.03125F) + 1;
        int h = (int)Math.ceil((this.max(a2) - lo2) / 0.03125F) + 1;
        if (w > 1 && h > 1 && (long)w * h <= 4000000L) {
            float[] depth = new float[w * h];
            int[] owner = new int[w * h];
            Arrays.fill(depth, Float.NaN);
            Arrays.fill(owner, -1);
            Vector3f toViewer = new Vector3f();
            toViewer.setComponent(ax, side.sign);
            float[] st = new float[2];
            float[] pt = new float[3];

            for (int fi = 0; fi < this.faces.size(); fi++) {
                ModelSurfaces.Face f = this.faces.get(fi);
                float nAx = f.normal.get(ax);
                if (!(Math.abs(nAx) < 0.05F)) {
                    float k = f.normal.x * f.rest[0] + f.normal.y * f.rest[1] + f.normal.z * f.rest[2];
                    float c1min = Float.MAX_VALUE;
                    float c1max = -Float.MAX_VALUE;
                    float c2min = Float.MAX_VALUE;
                    float c2max = -Float.MAX_VALUE;
                    float[] p1 = new float[4];
                    float[] p2 = new float[4];

                    for (int i = 0; i < 4; i++) {
                        p1[i] = f.rest[i * 3 + a1];
                        p2[i] = f.rest[i * 3 + a2];
                        c1min = Math.min(c1min, p1[i]);
                        c1max = Math.max(c1max, p1[i]);
                        c2min = Math.min(c2min, p2[i]);
                        c2max = Math.max(c2max, p2[i]);
                    }

                    int i0 = Math.max(0, (int)Math.ceil((c1min - lo1) / 0.03125F - 0.5F));
                    int i1 = Math.min(w - 1, (int)Math.floor((c1max - lo1) / 0.03125F - 0.5F));
                    int j0 = Math.max(0, (int)Math.ceil((c2min - lo2) / 0.03125F - 0.5F));
                    int j1 = Math.min(h - 1, (int)Math.floor((c2max - lo2) / 0.03125F - 0.5F));

                    for (int i = i0; i <= i1; i++) {
                        float c1 = lo1 + (i + 0.5F) * 0.03125F;

                        for (int j = j0; j <= j1; j++) {
                            float c2 = lo2 + (j + 0.5F) * 0.03125F;
                            if (inside(p1, p2, c1, c2)) {
                                float d = (k - f.normal.get(a1) * c1 - f.normal.get(a2) * c2) / nAx;
                                int cell = j * w + i;
                                if (Float.isNaN(depth[cell]) || !(d * side.sign <= depth[cell] * side.sign)) {
                                    pt[a1] = c1;
                                    pt[a2] = c2;
                                    pt[ax] = d;
                                    f.st(f.rest, pt[0], pt[1], pt[2], st);
                                    if (f.painted(this.mask, st[0], st[1])) {
                                        depth[cell] = d;
                                        owner[cell] = fi;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            long[] plane = new long[w * h];

            for (int cell = 0; cell < plane.length; cell++) {
                int fix = owner[cell];
                if (fix >= 0) {
                    ModelSurfaces.Face f = this.faces.get(fix);
                    float facing = f.normal.dot(toViewer);
                    if (!f.bone.shunned && !(facing < (side == ModelSurfaces.Side.TOP ? 0.9F : 0.55F))) {
                        long qx = Math.round(f.normal.x * 20.0F);
                        long qy = Math.round(f.normal.y * 20.0F);
                        long qz = Math.round(f.normal.z * 20.0F);
                        long qk = Math.round((f.normal.x * f.rest[0] + f.normal.y * f.rest[1] + f.normal.z * f.rest[2]) * 64.0F);
                        plane[cell] = 1L + (qx + 32L | qy + 32L << 6 | qz + 32L << 12 | qk + 1048576L << 18);
                    }
                }
            }

            int[] sq = new int[w * h];
            int bestCell = -1;
            float bestScore = 0.0F;
            float mid1 = (this.min(a1) + this.max(a1)) / 2.0F;
            float span1 = Math.max(this.max(a1) - this.min(a1), 0.001F);
            float span2 = Math.max(this.max(a2) - this.min(a2), 0.001F);

            for (int jx = 0; jx < h; jx++) {
                for (int i = 0; i < w; i++) {
                    int cellx = jx * w + i;
                    if (plane[cellx] != 0L) {
                        int s = 1;
                        if (i > 0 && jx > 0) {
                            long p = plane[cellx];
                            int left = plane[cellx - 1] == p ? sq[cellx - 1] : 0;
                            int down = plane[cellx - w] == p ? sq[cellx - w] : 0;
                            int diag = plane[cellx - w - 1] == p ? sq[cellx - w - 1] : 0;
                            s = 1 + Math.min(left, Math.min(down, diag));
                        }

                        sq[cellx] = s;
                        if (!(s * 0.03125F * 16.0F < 7.0F)) {
                            float c1 = lo1 + (i + 1 - s / 2.0F) * 0.03125F;
                            float c2 = lo2 + (jx + 1 - s / 2.0F) * 0.03125F;
                            float off = Math.abs(c1 - mid1) / span1;
                            float high = side == ModelSurfaces.Side.TOP ? 0.0F : (c2 - this.min(a2)) / span2;
                            float score = s * (1.0F - 0.35F * off) * (1.0F + 0.15F * high);
                            if (ax == 0 && this.maxX > this.minX) {
                                float outward = side.sign * (depth[cellx] - (this.minX + this.maxX) / 2.0F) / (this.maxX - this.minX);
                                score *= 0.5F + outward;
                            }

                            if (score > bestScore) {
                                bestScore = score;
                                bestCell = cellx;
                            }
                        }
                    }
                }
            }

            if (bestCell < 0) {
                return null;
            } else {
                int sx = sq[bestCell];
                int bi = bestCell % w;
                int bj = bestCell / w;
                float sidePx = sx * 0.03125F * 16.0F;
                float c1x = lo1 + (bi + 1 - sx / 2.0F) * 0.03125F;
                float c2x = lo2 + (bj + 1 - sx / 2.0F) * 0.03125F;
                int middleCell = (int)Math.floor((c2x - lo2) / 0.03125F) * w + (int)Math.floor((c1x - lo1) / 0.03125F);
                if (middleCell < 0 || middleCell >= owner.length || owner[middleCell] < 0) {
                    middleCell = bestCell;
                }

                ModelSurfaces.Face f = this.faces.get(owner[middleCell]);
                Vector3f middle = new Vector3f();
                middle.setComponent(a1, c1x);
                middle.setComponent(a2, c2x);
                middle.setComponent(ax, depth[middleCell]);
                return new ModelSurfaces.Spot(
                    middle.mul(16.0F), new Vector3f(f.normal), Math.min(sidePx * 0.72F, side == ModelSurfaces.Side.TOP ? 26.0F : 18.0F)
                );
            }
        } else {
            return null;
        }
    }

    private float min(int axis) {
        return axis == 0 ? this.minX : (axis == 1 ? this.minY : this.minZ);
    }

    private float max(int axis) {
        return axis == 0 ? this.maxX : (axis == 1 ? this.maxY : this.maxZ);
    }

    private static boolean inside(float[] p1, float[] p2, float x, float y) {
        boolean pos = false;
        boolean neg = false;

        for (int i = 0; i < 4; i++) {
            int j = i + 1 & 3;
            float cross = (p1[j] - p1[i]) * (y - p2[i]) - (p2[j] - p2[i]) * (x - p1[i]);
            if (cross > 1.0E-9F) {
                pos = true;
            } else if (cross < -1.0E-9F) {
                neg = true;
            }

            if (pos && neg) {
                return false;
            }
        }

        return true;
    }

    static final class Bone {
        final String name;
        final Matrix4f rest;
        final Matrix4f back;
        final List<ModelSurfaces.Face> faces = new ArrayList<>();
        final boolean shunned;

        Bone(String name, Matrix4f rest) {
            this.name = name;
            this.rest = rest;
            this.back = new Matrix4f(rest).invert();
            String n = name.toLowerCase(Locale.ROOT);
            this.shunned = n.contains("wheel")
                || n.contains("track")
                || n.contains("sprocket")
                || n.contains("idler")
                || n.contains("roller")
                || n.contains("tyre")
                || n.contains("tire")
                || n.contains("antenna")
                || n.contains("rocket")
                || n.contains("missile")
                || n.contains("cap_")
                || n.contains("fx_");
        }
    }

    static final class Face {
        final ModelSurfaces.Bone bone;
        final float[] local = new float[12];
        final float[] rest = new float[12];
        final float[] uv = new float[8];
        final Vector3f localNormal;
        final Vector3f normal;
        final float minX;
        final float minY;
        final float minZ;
        final float maxX;
        final float maxY;
        final float maxZ;
        final int along1;
        final int along3;

        Face(ModelSurfaces.Bone bone, float[] local, float[] rest, float[] uv, Vector3f localNormal, Vector3f normal, ModelSurfaces.Mask mask) {
            this.bone = bone;
            System.arraycopy(local, 0, this.local, 0, 12);
            System.arraycopy(rest, 0, this.rest, 0, 12);
            System.arraycopy(uv, 0, this.uv, 0, 8);
            this.localNormal = localNormal;
            this.normal = normal;
            float x0 = Float.MAX_VALUE;
            float y0 = Float.MAX_VALUE;
            float z0 = Float.MAX_VALUE;
            float x1 = -Float.MAX_VALUE;
            float y1 = -Float.MAX_VALUE;
            float z1 = -Float.MAX_VALUE;

            for (int i = 0; i < 4; i++) {
                x0 = Math.min(x0, rest[i * 3]);
                y0 = Math.min(y0, rest[i * 3 + 1]);
                z0 = Math.min(z0, rest[i * 3 + 2]);
                x1 = Math.max(x1, rest[i * 3]);
                y1 = Math.max(y1, rest[i * 3 + 1]);
                z1 = Math.max(z1, rest[i * 3 + 2]);
            }

            this.minX = x0;
            this.minY = y0;
            this.minZ = z0;
            this.maxX = x1;
            this.maxY = y1;
            this.maxZ = z1;
            this.along1 = Math.max(1, Math.round(Math.abs(uv[2] - uv[0]) * mask.width + Math.abs(uv[3] - uv[1]) * mask.height));
            this.along3 = Math.max(1, Math.round(Math.abs(uv[6] - uv[0]) * mask.width + Math.abs(uv[7] - uv[1]) * mask.height));
        }

        void st(float[] frame, float px, float py, float pz, float[] out) {
            float ax = frame[0];
            float ay = frame[1];
            float az = frame[2];
            float e1x = frame[3] - ax;
            float e1y = frame[4] - ay;
            float e1z = frame[5] - az;
            float e3x = frame[9] - ax;
            float e3y = frame[10] - ay;
            float e3z = frame[11] - az;
            float dx = px - ax;
            float dy = py - ay;
            float dz = pz - az;
            out[0] = (dx * e1x + dy * e1y + dz * e1z) / (e1x * e1x + e1y * e1y + e1z * e1z);
            out[1] = (dx * e3x + dy * e3y + dz * e3z) / (e3x * e3x + e3y * e3y + e3z * e3z);
        }

        boolean painted(ModelSurfaces.Mask mask, float s, float t) {
            return mask.at(
                this.uv[0] + s * (this.uv[2] - this.uv[0]) + t * (this.uv[6] - this.uv[0]),
                this.uv[1] + s * (this.uv[3] - this.uv[1]) + t * (this.uv[7] - this.uv[1])
            );
        }

        boolean texel(ModelSurfaces.Mask mask, int i, int j) {
            return this.painted(mask, (i + 0.5F) / this.along1, (j + 0.5F) / this.along3);
        }

        static void at(float[] frame, float s, float t, float[] out, int offset) {
            for (int k = 0; k < 3; k++) {
                out[offset + k] = frame[k] + s * (frame[3 + k] - frame[k]) + t * (frame[9 + k] - frame[k]);
            }
        }
    }

    static final class FloatList {
        private float[] data = new float[64];
        private int size;

        void add(float... values) {
            if (this.size + values.length > this.data.length) {
                this.data = Arrays.copyOf(this.data, Math.max(this.data.length * 2, this.size + values.length));
            }

            System.arraycopy(values, 0, this.data, this.size, values.length);
            this.size += values.length;
        }

        float[] toArray() {
            return Arrays.copyOf(this.data, this.size);
        }
    }

    record Frame(Vector3f middle, Vector3f normal, Vector3f up, Vector3f right, float height, float width, float depth) {
    }

    record Hit(ModelSurfaces.Face face, float t, Vector3f local) {
        Vector3f restPixels() {
            return this.face.bone.rest.transformPosition(new Vector3f(this.local)).mul(16.0F);
        }
    }

    private static final class Mask {
        final int width;
        final int height;
        @Nullable
        final BitSet opaque;

        Mask(int width, int height, @Nullable BitSet opaque) {
            this.width = width;
            this.height = height;
            this.opaque = opaque;
        }

        boolean at(float u, float v) {
            if (this.opaque == null) {
                return true;
            } else {
                int x = Math.floorMod((int)Math.floor(u * this.width), this.width);
                int y = Math.floorMod((int)Math.floor(v * this.height), this.height);
                return this.opaque.get(y * this.width + x);
            }
        }

        static ModelSurfaces.Mask of(@Nullable ResourceLocation texture) {
            if (texture == null) {
                return new ModelSurfaces.Mask(1, 1, null);
            } else {
                try {
                    ModelSurfaces.Mask var11;
                    try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture)) {
                        NativeImage image = NativeImage.read(in);

                        try {
                            int[] pixels = image.getPixelsRGBA();
                            BitSet bits = new BitSet(pixels.length);

                            for (int i = 0; i < pixels.length; i++) {
                                if (pixels[i] >>> 24 >= 128) {
                                    bits.set(i);
                                }
                            }

                            var11 = new ModelSurfaces.Mask(image.getWidth(), image.getHeight(), bits);
                        } catch (Throwable var8) {
                            if (image != null) {
                                try {
                                    image.close();
                                } catch (Throwable var7) {
                                    var8.addSuppressed(var7);
                                }
                            }

                            throw var8;
                        }

                        if (image != null) {
                            image.close();
                        }
                    }

                    return var11;
                } catch (Exception var10) {
                    IronDrone.LOGGER.warn("Markings: could not read {} for its clear texels", texture, var10);
                    return new ModelSurfaces.Mask(1, 1, null);
                }
            }
        }
    }

    static enum Side {
        LEFT(0, -1),
        RIGHT(0, 1),
        FRONT(2, -1),
        REAR(2, 1),
        TOP(1, 1);

        final int axis;
        final int sign;

        private Side(int axis, int sign) {
            this.axis = axis;
            this.sign = sign;
        }
    }

    record Spot(Vector3f middle, Vector3f normal, float size) {
    }
}
