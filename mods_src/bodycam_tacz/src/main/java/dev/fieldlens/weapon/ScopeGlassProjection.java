package dev.fieldlens.weapon;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.ScopePassBridge;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class ScopeGlassProjection {
    private static final int MAX_FACES = 96;
    private static final int RAYS = 64;
    private static final float[] RAY_X = new float[64];
    private static final float[] RAY_Y = new float[64];
    private static final Map<BedrockPart, List<float[]>> MODEL_FACES = new WeakHashMap<>();
    private static final PoseStack IDENTITY = new PoseStack();
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Matrix4f PART_PROJECTION = new Matrix4f();
    private static final Vector4f CORNER = new Vector4f();
    private static final float[] START = new float[96];
    private static final float[] END = new float[96];
    private static float halfWidth;
    private static float halfHeight;

    private ScopeGlassProjection() {
    }

    public static void capture(PoseStack pose, List<List<BedrockPart>> ocular, List<Boolean> scopeKinds, boolean selective, List<BedrockPart> ring) {
        ScopePassBridge.endGlass();
        if (ScopePassBridge.magnifiedPassAllowed() && !ocular.isEmpty()) {
            RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
            halfWidth = target.width * 0.5F;
            halfHeight = target.height * 0.5F;
            VIEW_PROJECTION.set(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
            List<float[]> rim = projectOcular(pose, ring);
            IdentityHashMap<List<BedrockPart>, List<float[]>> faces = new IdentityHashMap<>(ocular.size());

            for (int i = 0; i < ocular.size(); i++) {
                if (!selective || i < scopeKinds.size() && scopeKinds.get(i)) {
                    List<BedrockPart> path = ocular.get(i);
                    faces.put(path, projectOcular(pose, path));
                }
            }

            ScopePassBridge.beginGlass((pathx, x, y) -> {
                List<float[]> glass = faces.get(pathx);
                if (glass == null) {
                    return 0.0F;
                } else {
                    float radius = inscribedRadius(glass, x, y);
                    float opening = innerRimRadius(rim, x, y, radius);
                    return Math.min(radius, opening);
                }
            });
        }
    }

    private static List<float[]> projectOcular(PoseStack pose, List<BedrockPart> path) {
        if (path != null && !path.isEmpty()) {
            ArrayList<float[]> projected = new ArrayList<>();
            pose.pushPose();

            try {
                for (int i = 0; i < path.size() - 1; i++) {
                    path.get(i).translateAndRotateAndScale(pose);
                }

                projectPart(pose, path.get(path.size() - 1), projected);
            } finally {
                pose.popPose();
            }

            return projected;
        } else {
            return List.of();
        }
    }

    private static void projectPart(PoseStack pose, BedrockPart part, List<float[]> projected) {
        if (projected.size() < 96) {
            pose.pushPose();

            try {
                part.translateAndRotateAndScale(pose);
                PART_PROJECTION.set(VIEW_PROJECTION).mul(pose.last().pose());

                for (float[] face : MODEL_FACES.computeIfAbsent(part, ScopeGlassProjection::readModelFaces)) {
                    if (projected.size() >= 96) {
                        break;
                    }

                    float[] plane = projectFace(face);
                    if (plane != null) {
                        projected.add(plane);
                    }
                }

                ObjectListIterator var9 = part.children.iterator();

                while (var9.hasNext()) {
                    BedrockPart child = (BedrockPart)var9.next();
                    if (projected.size() >= 96) {
                        break;
                    }

                    projectPart(pose, child, projected);
                }
            } finally {
                pose.popPose();
            }
        }
    }

    private static float[] projectFace(float[] face) {
        float[] points = new float[8];

        for (int i = 0; i < 4; i++) {
            CORNER.set(face[3 * i], face[3 * i + 1], face[3 * i + 2], 1.0F);
            PART_PROJECTION.transform(CORNER);
            if (CORNER.w <= 0.001F) {
                return null;
            }

            points[2 * i] = (CORNER.x / CORNER.w + 1.0F) * halfWidth;
            points[2 * i + 1] = (CORNER.y / CORNER.w + 1.0F) * halfHeight;
        }

        float signed = 0.0F;

        for (int i = 0; i < 4; i++) {
            int j = i + 1 & 3;
            signed += points[2 * i] * points[2 * j + 1] - points[2 * i + 1] * points[2 * j];
        }

        if (Float.isFinite(signed) && !(Math.abs(signed) < 0.02F)) {
            float sign = Math.signum(signed);
            float[] plane = new float[12];

            for (int i = 0; i < 4; i++) {
                int j = i + 1 & 3;
                float a = (points[2 * i + 1] - points[2 * j + 1]) * sign;
                float b = (points[2 * j] - points[2 * i]) * sign;
                plane[3 * i] = a;
                plane[3 * i + 1] = b;
                plane[3 * i + 2] = a * points[2 * i] + b * points[2 * i + 1];
            }

            return plane;
        } else {
            return null;
        }
    }

    static float inscribedRadius(List<float[]> faces, float x, float y) {
        if (faces.isEmpty()) {
            return 0.0F;
        } else {
            float radius = Float.POSITIVE_INFINITY;

            for (int ray = 0; ray < 64; ray++) {
                float dx = RAY_X[ray];
                float dy = RAY_Y[ray];
                int count = clipRay(faces, x, y, dx, dy);
                float extent = 0.0F;

                float previous;
                do {
                    previous = extent;

                    for (int i = 0; i < count; i++) {
                        if (START[i] <= extent + 0.02F) {
                            extent = Math.max(extent, END[i]);
                        }
                    }
                } while (extent > previous);

                if (extent <= 0.0F) {
                    return 0.0F;
                }

                radius = Math.min(radius, extent);
            }

            return radius;
        }
    }

    static float innerRimRadius(List<float[]> rim, float x, float y, float glass) {
        if (!rim.isEmpty() && !(glass <= 1.0F)) {
            int hits = 0;
            float nearest = Float.POSITIVE_INFINITY;

            for (int ray = 0; ray < 64; ray++) {
                int count = clipRay(rim, x, y, RAY_X[ray], RAY_Y[ray]);
                if (count != 0) {
                    hits++;

                    for (int i = 0; i < count; i++) {
                        nearest = Math.min(nearest, START[i]);
                    }
                }
            }

            return hits >= 48 && nearest > glass * 0.2F ? nearest * 1.01F : glass;
        } else {
            return glass;
        }
    }

    private static int clipRay(List<float[]> faces, float x, float y, float dx, float dy) {
        int count = 0;

        for (float[] face : faces) {
            float lower = 0.0F;
            float upper = Float.POSITIVE_INFINITY;

            for (int edge = 0; edge < 12; edge += 3) {
                float a = face[edge];
                float b = face[edge + 1];
                float offset = face[edge + 2] - a * x - b * y;
                float slope = a * dx + b * dy;
                if (slope > 1.0E-5F) {
                    lower = Math.max(lower, offset / slope);
                } else if (slope < -1.0E-5F) {
                    upper = Math.min(upper, offset / slope);
                } else if (offset > 1.0E-4F) {
                    upper = -1.0F;
                    break;
                }
            }

            if (upper > lower && Float.isFinite(upper)) {
                START[count] = lower;
                END[count++] = upper;
            }
        }

        return count;
    }

    private static List<float[]> readModelFaces(BedrockPart part) {
        ScopeGlassProjection.FaceWriter writer = new ScopeGlassProjection.FaceWriter();
        ObjectListIterator var2 = part.cubes.iterator();

        while (var2.hasNext()) {
            BedrockCube cube = (BedrockCube)var2.next();
            if (writer.faces.size() >= 96) {
                break;
            }

            cube.compile(IDENTITY.last(), writer, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F);
        }

        return writer.faces;
    }

    static {
        for (int i = 0; i < 64; i++) {
            double angle = (Math.PI * 2) * i / 64.0;
            RAY_X[i] = (float)Math.cos(angle);
            RAY_Y[i] = (float)Math.sin(angle);
        }
    }

    private static final class FaceWriter implements VertexConsumer {
        final List<float[]> faces = new ArrayList<>();
        private final float[] points = new float[12];
        private int index;

        public VertexConsumer vertex(double x, double y, double z) {
            this.points[this.index] = (float)x;
            this.points[this.index + 1] = (float)y;
            this.points[this.index + 2] = (float)z;
            return this;
        }

        public void endVertex() {
            this.index += 3;
            if (this.index == 12) {
                if (this.faces.size() < 96) {
                    this.faces.add((float[])this.points.clone());
                }

                this.index = 0;
            }
        }

        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        public VertexConsumer uv(float u, float v) {
            return this;
        }

        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        public void defaultColor(int r, int g, int b, int a) {
        }

        public void unsetDefaultColor() {
        }
    }
}
