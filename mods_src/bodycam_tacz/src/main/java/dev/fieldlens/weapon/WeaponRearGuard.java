package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockCubeBox;
import com.tacz.guns.client.model.bedrock.BedrockCubePerFace;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class WeaponRearGuard {
    static int lastProbeCount;
    private static final Map<BedrockGunModel, List<WeaponRearGuard.Probe>> cache = new LinkedHashMap<BedrockGunModel, List<WeaponRearGuard.Probe>>() {
        @Override
        protected boolean removeEldestEntry(Entry<BedrockGunModel, List<WeaponRearGuard.Probe>> entry) {
            return this.size() > 16;
        }
    };
    private static final PoseStack stack = new PoseStack();

    static Vector3f shoulder(BedrockGunModel model, Matrix4f pose, Vector3f forward) {
        List<WeaponRearGuard.Probe> probes = cache.computeIfAbsent(model, m -> collect(m, pose));
        float rear = Float.POSITIVE_INFINITY;
        Vector3f result = new Vector3f();
        int count = 0;
        boolean namedStock = probes.stream().anyMatch(px -> px.stock && px.path.stream().noneMatch(b -> !b.visible));

        for (WeaponRearGuard.Probe probe : probes) {
            if ((!namedStock || probe.stock) && !probe.path.stream().anyMatch(px -> !px.visible)) {
                stack.setIdentity();
                stack.mulPoseMatrix(pose);

                for (BedrockPart p : probe.path) {
                    p.translateAndRotateAndScale(stack);
                }

                for (Vector3f corner : probe.corners) {
                    Vector3f v = stack.last().pose().transformPosition(new Vector3f(corner));
                    float d = v.dot(forward);
                    if (d < rear - 0.025F) {
                        rear = d;
                        result.set(v);
                        count = 1;
                    } else if (d < rear + 0.025F) {
                        result.add(v);
                        count++;
                    }
                }
            }
        }

        lastProbeCount = probes.size();
        return count == 0 ? null : result.div(count);
    }

    static float closest(BedrockGunModel model, Matrix4f pose) {
        List<WeaponRearGuard.Probe> probes = cache.computeIfAbsent(model, m -> collect(m, pose));
        lastProbeCount = probes.size();
        float closest = -10.0F;

        for (WeaponRearGuard.Probe probe : probes) {
            if (visible(probe)) {
                stack.setIdentity();
                stack.mulPoseMatrix(pose);

                for (BedrockPart p : probe.path) {
                    p.translateAndRotateAndScale(stack);
                }

                Matrix4f matrix = stack.last().pose();

                for (Vector3f v : probe.corners) {
                    closest = Math.max(closest, matrix.m02() * v.x + matrix.m12() * v.y + matrix.m22() * v.z + matrix.m32());
                }
            }
        }

        return closest;
    }

    static float lensClearance(BedrockGunModel model, Matrix4f pose) {
        List<WeaponRearGuard.Probe> probes = cache.computeIfAbsent(model, m -> collect(m, pose));
        float required = 0.0F;

        for (WeaponRearGuard.Probe probe : probes) {
            if (visible(probe)) {
                stack.setIdentity();
                stack.mulPoseMatrix(pose);

                for (BedrockPart p : probe.path) {
                    p.translateAndRotateAndScale(stack);
                }

                Matrix4f m = stack.last().pose();
                float x0 = Float.POSITIVE_INFINITY;
                float y0 = x0;
                float z0 = x0;
                float x1 = -x0;
                float y1 = x1;
                float z1 = x1;

                for (Vector3f c : probe.corners) {
                    float x = m.m00() * c.x + m.m10() * c.y + m.m20() * c.z + m.m30();
                    float y = m.m01() * c.x + m.m11() * c.y + m.m21() * c.z + m.m31();
                    float z = m.m02() * c.x + m.m12() * c.y + m.m22() * c.z + m.m32();
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    y0 = Math.min(y0, y);
                    y1 = Math.max(y1, y);
                    z0 = Math.min(z0, z);
                    z1 = Math.max(z1, z);
                }

                required = Math.max(required, ViewmodelPlacement.clearance(x0, y0, z0, x1, y1, z1));
            }
        }

        return required;
    }

    private static boolean visible(WeaponRearGuard.Probe probe) {
        for (BedrockPart part : probe.path) {
            if (!part.visible) {
                return false;
            }
        }

        return true;
    }

    private static List<WeaponRearGuard.Probe> collect(BedrockGunModel model, Matrix4f pose) {
        IdentityHashMap<BedrockPart, String> names = new IdentityHashMap<>();

        for (String name : model.getIndexBones().keySet()) {
            BedrockPart part = model.getNode(name);
            if (part != null) {
                names.put(part, name);
            }
        }

        ArrayList<WeaponRearGuard.Probe> all = new ArrayList<>();
        walk(model.getRootNode(), new ArrayList<>(), all, 0, names);
        all.sort(Comparator.<WeaponRearGuard.Probe>comparingInt(p -> p.stock ? 0 : 1).thenComparingDouble(p -> -depth(p, pose)));
        return List.copyOf(all);
    }

    private static double depth(WeaponRearGuard.Probe p, Matrix4f pose) {
        PoseStack local = new PoseStack();
        local.mulPoseMatrix(pose);

        for (BedrockPart part : p.path) {
            part.translateAndRotateAndScale(local);
        }

        float max = -10.0F;
        Matrix4f m = local.last().pose();

        for (Vector3f v : p.corners) {
            max = Math.max(max, m.m02() * v.x + m.m12() * v.y + m.m22() * v.z + m.m32());
        }

        return max;
    }

    private static void walk(BedrockPart part, ArrayList<BedrockPart> parents, List<WeaponRearGuard.Probe> out, int depth, Map<BedrockPart, String> names) {
        if (part != null && depth <= 48 && out.size() <= 512) {
            String name = names.getOrDefault(part, part.name == null ? "" : part.name).toLowerCase(Locale.ROOT);
            if (!name.equals("lefthand") && !name.equals("righthand") && !name.endsWith("_arm") && !name.equals("leftarm") && !name.equals("rightarm")) {
                parents.add(part);
                if (!part.cubes.isEmpty()) {
                    WeaponRearGuard.Bounds bounds = new WeaponRearGuard.Bounds();
                    Pose identity = new PoseStack().last();
                    ObjectListIterator corners = part.cubes.iterator();

                    while (corners.hasNext()) {
                        BedrockCube cube = (BedrockCube)corners.next();
                        if (cube instanceof BedrockCubePerFace c) {
                            bounds.vertex(c.minX / 16.0F, c.minY / 16.0F, c.minZ / 16.0F);
                            bounds.vertex(c.maxX / 16.0F, c.maxY / 16.0F, c.maxZ / 16.0F);
                        } else if (cube instanceof BedrockCubeBox c) {
                            bounds.vertex(c.minX / 16.0F, c.minY / 16.0F, c.minZ / 16.0F);
                            bounds.vertex(c.maxX / 16.0F, c.maxY / 16.0F, c.maxZ / 16.0F);
                        } else {
                            cube.compile(identity, bounds, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F);
                        }
                    }

                    if (Float.isFinite(bounds.minX)) {
                        Vector3f[] cornersx = new Vector3f[8];

                        for (int i = 0; i < 8; i++) {
                            cornersx[i] = new Vector3f(
                                (i & 1) == 0 ? bounds.minX : bounds.maxX, (i & 2) == 0 ? bounds.minY : bounds.maxY, (i & 4) == 0 ? bounds.minZ : bounds.maxZ
                            );
                        }

                        boolean stock = name.contains("stock")
                            || parents.stream().anyMatch(p -> names.getOrDefault(p, "").toLowerCase(Locale.ROOT).contains("stock"));
                        out.add(new WeaponRearGuard.Probe(List.copyOf(parents), cornersx, stock));
                    }
                }

                ObjectListIterator var12 = part.children.iterator();

                while (var12.hasNext()) {
                    BedrockPart child = (BedrockPart)var12.next();
                    walk(child, parents, out, depth + 1, names);
                }

                parents.remove(parents.size() - 1);
            }
        }
    }

    private static final class Bounds implements VertexConsumer {
        float minX = Float.POSITIVE_INFINITY;
        float minY = this.minX;
        float minZ = this.minX;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = this.maxX;
        float maxZ = this.maxX;

        public VertexConsumer vertex(double x, double y, double z) {
            this.minX = Math.min(this.minX, (float)x);
            this.minY = Math.min(this.minY, (float)y);
            this.minZ = Math.min(this.minZ, (float)z);
            this.maxX = Math.max(this.maxX, (float)x);
            this.maxY = Math.max(this.maxY, (float)y);
            this.maxZ = Math.max(this.maxZ, (float)z);
            return this;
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

        public void endVertex() {
        }

        public void defaultColor(int r, int g, int b, int a) {
        }

        public void unsetDefaultColor() {
        }
    }

    private record Probe(List<BedrockPart> path, Vector3f[] corners, boolean stock) {
    }
}
