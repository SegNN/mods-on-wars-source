package dev.fieldlens.weapon;

import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockCubeBox;
import com.tacz.guns.client.model.bedrock.BedrockCubePerFace;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.RendererReload;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class WeaponRestGeometry {
    private static final Map<BedrockGunModel, WeaponRestGeometry.Shape> cache = new LinkedHashMap<BedrockGunModel, WeaponRestGeometry.Shape>() {
        @Override
        protected boolean removeEldestEntry(Entry<BedrockGunModel, WeaponRestGeometry.Shape> e) {
            return this.size() > 64;
        }
    };
    private static int reload = -1;

    static List<BedrockPart> barrelPath(BedrockGunModel model) {
        List<BedrockPart> path = model.getMuzzleFlashPosPath();
        return path != null && !path.isEmpty() ? path : model.getConstraintPath();
    }

    static WeaponRestGeometry.Shape shape(BedrockGunModel model) {
        if (reload != RendererReload.completed) {
            cache.clear();
            reload = RendererReload.completed;
        }

        return cache.computeIfAbsent(model, WeaponRestGeometry::analyze);
    }

    static Vector3f contact(BedrockGunModel model, WeaponHandlingProfile type, String id) {
        WeaponRestGeometry.Shape shape = shape(model);
        float rear = shape.rear();
        rear *= WeaponMountConfig.rearFraction(type, id);
        return new Vector3f(0.0F, -0.11F, rear);
    }

    private static WeaponRestGeometry.Shape analyze(BedrockGunModel model) {
        Matrix4f muzzle = path(barrelPath(model));
        List<BedrockPart> sight = model.getIronSightPath();
        if (sight == null || sight.isEmpty()) {
            sight = model.getIdleSightPath();
        }

        Vector3f forward = muzzle.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        Vector3f baseline = muzzle.getTranslation(new Vector3f()).sub(path(sight).getTranslation(new Vector3f()));
        float sign = baseline.lengthSquared() > 1.0E-4F ? (forward.dot(baseline) < 0.0F ? -1 : 1) : (forward.z > 0.0F ? -1 : 1);
        if (sign < 0.0F) {
            muzzle.rotateY((float) Math.PI);
        }

        Matrix4f inverse = muzzle.invert(new Matrix4f());
        ArrayList<Float> all = new ArrayList<>();
        ArrayList<Float> stocks = new ArrayList<>();
        walk(model.getRootNode(), new Matrix4f(), inverse, false, all, stocks, 0);
        ArrayList<Float> candidates = stocks.isEmpty() ? all : stocks;
        return new WeaponRestGeometry.Shape(sign, restReach(candidates));
    }

    static float restReach(List<Float> values) {
        ArrayList<Float> finite = new ArrayList<>();

        for (float v : values) {
            if (Float.isFinite(v) && v > 0.0F) {
                finite.add(v);
            }
        }

        if (finite.isEmpty()) {
            return 1.5F;
        } else {
            finite.sort(Float::compare);
            float rear = finite.get(Math.min(finite.size() - 1, (int)(finite.size() * 0.97)));
            return Math.max(0.45F, Math.min(5.0F, rear));
        }
    }

    static Matrix4f path(List<BedrockPart> parts) {
        Matrix4f m = new Matrix4f();
        if (parts != null) {
            for (BedrockPart p : parts) {
                rest(m, p);
            }
        }

        return m;
    }

    private static void rest(Matrix4f matrix, BedrockPart p) {
        matrix.translate(p.x / 16.0F, p.y / 16.0F, p.z / 16.0F).rotateZ(p.getInitRotZ()).rotateY(p.getInitRotY()).rotateX(p.getInitRotX());
    }

    private static void walk(BedrockPart p, Matrix4f parent, Matrix4f inverse, boolean stock, List<Float> all, List<Float> stocks, int depth) {
        if (p != null && depth <= 48 && all.size() <= 8192) {
            String name = p.name == null ? "" : p.name.toLowerCase(Locale.ROOT);
            if (!name.equals("lefthand")
                && !name.equals("righthand")
                && !name.equals("lefthand_pos")
                && !name.equals("righthand_pos")
                && !name.endsWith("_arm")
                && !name.equals("leftarm")
                && !name.equals("rightarm")) {
                stock |= name.contains("stock");
                Matrix4f local = new Matrix4f(parent);
                rest(local, p);
                Matrix4f canonical = new Matrix4f(inverse).mul(local);
                ObjectListIterator var10 = p.cubes.iterator();

                while (true) {
                    float x0;
                    float y0;
                    float z0;
                    float x1;
                    float y1;
                    float z1;
                    while (true) {
                        if (!var10.hasNext()) {
                            var10 = p.children.iterator();

                            while (var10.hasNext()) {
                                BedrockPart child = (BedrockPart)var10.next();
                                walk(child, local, inverse, stock, all, stocks, depth + 1);
                            }

                            return;
                        }

                        BedrockCube cube = (BedrockCube)var10.next();
                        if (cube instanceof BedrockCubeBox c) {
                            x0 = c.minX / 16.0F;
                            y0 = c.minY / 16.0F;
                            z0 = c.minZ / 16.0F;
                            x1 = c.maxX / 16.0F;
                            y1 = c.maxY / 16.0F;
                            z1 = c.maxZ / 16.0F;
                            break;
                        }

                        if (cube instanceof BedrockCubePerFace c) {
                            x0 = c.minX / 16.0F;
                            y0 = c.minY / 16.0F;
                            z0 = c.minZ / 16.0F;
                            x1 = c.maxX / 16.0F;
                            y1 = c.maxY / 16.0F;
                            z1 = c.maxZ / 16.0F;
                            break;
                        }
                    }

                    for (int i = 0; i < 8; i++) {
                        Vector3f v = canonical.transformPosition(new Vector3f((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1));
                        all.add(v.z);
                        if (stock) {
                            stocks.add(v.z);
                        }
                    }
                }
            }
        }
    }

    record Shape(float sign, float rear) {
    }
}
