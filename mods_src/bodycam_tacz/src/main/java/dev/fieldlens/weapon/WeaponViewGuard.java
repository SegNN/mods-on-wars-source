package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockCubeBox;
import com.tacz.guns.client.model.bedrock.BedrockCubePerFace;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.RendererReload;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class WeaponViewGuard {
    private static final Map<BedrockGunModel, List<WeaponViewGuard.Probe>> cache = new LinkedHashMap<BedrockGunModel, List<WeaponViewGuard.Probe>>() {
        @Override
        protected boolean removeEldestEntry(Entry<BedrockGunModel, List<WeaponViewGuard.Probe>> e) {
            return this.size() > 64;
        }
    };
    private static final PoseStack stack = new PoseStack();
    private static int reload = -1;

    static float correction(BedrockGunModel model, Matrix4f root) {
        if (reload != RendererReload.completed) {
            cache.clear();
            reload = RendererReload.completed;
        }

        List<WeaponViewGuard.Probe> probes = cache.computeIfAbsent(model, WeaponViewGuard::collect);
        float correction = 0.0F;

        for (WeaponViewGuard.Probe probe : probes) {
            if (probe.hand && !probe.path.stream().anyMatch(p -> !p.visible)) {
                stack.setIdentity();
                stack.mulPoseMatrix(root);

                for (BedrockPart p : probe.path) {
                    p.translateAndRotateAndScale(stack);
                }

                Matrix4f m = stack.last().pose();
                float x0 = Float.POSITIVE_INFINITY;
                float y0 = x0;
                float z0 = x0;
                float x1 = Float.NEGATIVE_INFINITY;
                float y1 = x1;
                float z1 = x1;

                for (Vector3f v : probe.corners) {
                    float x = m.m00() * v.x + m.m10() * v.y + m.m20() * v.z + m.m30();
                    float y = m.m01() * v.x + m.m11() * v.y + m.m21() * v.z + m.m31();
                    float z = m.m02() * v.x + m.m12() * v.y + m.m22() * v.z + m.m32();
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    y0 = Math.min(y0, y);
                    y1 = Math.max(y1, y);
                    z0 = Math.min(z0, z);
                    z1 = Math.max(z1, z);
                }

                float dx = Math.max(0.0F, Math.max(x0, -x1));
                float dy = Math.max(0.0F, Math.max(y0, -y1));
                float influence = falloff(dx, 0.2F) * falloff(dy, 0.2F) * falloff(Math.max(0.0F, z0), 0.2F);
                correction = Math.max(correction, ViewClearance.retraction(z1) * influence);
            }
        }

        return correction;
    }

    private static float falloff(float value, float range) {
        float t = Math.max(0.0F, Math.min(1.0F, value / range));
        return 1.0F - t * t * (3.0F - 2.0F * t);
    }

    private static List<WeaponViewGuard.Probe> collect(BedrockGunModel model) {
        ArrayList<WeaponViewGuard.Probe> out = new ArrayList<>();
        walk(model.getRootNode(), new ArrayList<>(), out, false, 0);
        out.sort(Comparator.comparingInt(p -> p.hand ? 0 : 1));
        return List.copyOf(out.subList(0, Math.min(32, out.size())));
    }

    private static void walk(BedrockPart part, ArrayList<BedrockPart> parents, List<WeaponViewGuard.Probe> out, boolean hand, int depth) {
        if (part != null && depth <= 48 && out.size() <= 512) {
            String name = part.name == null ? "" : part.name.toLowerCase(Locale.ROOT);
            hand |= name.equals("righthand") || name.equals("lefthand") || name.endsWith("_arm");
            parents.add(part);
            boolean nativeHand = name.equals("righthand_pos") || name.equals("lefthand_pos");
            if (nativeHand) {
                float x0 = name.equals("righthand_pos") ? 0.2F : -0.55F;
                float x1 = name.equals("righthand_pos") ? 0.55F : -0.2F;
                out.add(new WeaponViewGuard.Probe(List.copyOf(parents), corners(x0, -0.8F, -0.175F, x1, 0.05F, 0.175F), true));
            } else if (!part.cubes.isEmpty()) {
                float x0 = Float.POSITIVE_INFINITY;
                float y0 = x0;
                float z0 = x0;
                float x1 = Float.NEGATIVE_INFINITY;
                float y1 = x1;
                float z1 = x1;
                ObjectListIterator var13 = part.cubes.iterator();

                while (var13.hasNext()) {
                    BedrockCube cube = (BedrockCube)var13.next();
                    float a;
                    float b;
                    float c;
                    float d;
                    float e;
                    float f;
                    if (cube instanceof BedrockCubeBox q) {
                        a = q.minX / 16.0F;
                        b = q.minY / 16.0F;
                        c = q.minZ / 16.0F;
                        d = q.maxX / 16.0F;
                        e = q.maxY / 16.0F;
                        f = q.maxZ / 16.0F;
                    } else {
                        if (!(cube instanceof BedrockCubePerFace q)) {
                            continue;
                        }

                        a = q.minX / 16.0F;
                        b = q.minY / 16.0F;
                        c = q.minZ / 16.0F;
                        d = q.maxX / 16.0F;
                        e = q.maxY / 16.0F;
                        f = q.maxZ / 16.0F;
                    }

                    x0 = Math.min(x0, a);
                    y0 = Math.min(y0, b);
                    z0 = Math.min(z0, c);
                    x1 = Math.max(x1, d);
                    y1 = Math.max(y1, e);
                    z1 = Math.max(z1, f);
                }

                if (Float.isFinite(x0)) {
                    out.add(new WeaponViewGuard.Probe(List.copyOf(parents), corners(x0, y0, z0, x1, y1, z1), hand));
                }
            }

            ObjectListIterator var25 = part.children.iterator();

            while (var25.hasNext()) {
                BedrockPart child = (BedrockPart)var25.next();
                walk(child, parents, out, hand, depth + 1);
            }

            parents.remove(parents.size() - 1);
        }
    }

    private static Vector3f[] corners(float x0, float y0, float z0, float x1, float y1, float z1) {
        Vector3f[] points = new Vector3f[8];

        for (int i = 0; i < 8; i++) {
            points[i] = new Vector3f((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1);
        }

        return points;
    }

    private record Probe(List<BedrockPart> path, Vector3f[] corners, boolean hand) {
    }
}
