package com.irondrone.client;

import com.irondrone.entity.JetWingEntity;
import com.irondrone.entity.Su24mEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

final class WingCut {
    private static final float ROOT = 2.5F;
    private static final Map<GeoCube, Integer> BODY = new WeakHashMap<>();

    private WingCut() {
    }

    static int side(String jet, GeoBone bone, GeoCube cube) {
        int side = side(jet, bone);
        return side == 0 && byPlace(jet, bone) ? BODY.computeIfAbsent(cube, WingCut::bodySide) : side;
    }

    static boolean byPlace(String jet, GeoBone bone) {
        return "tu95ms".equals(jet) && bone.getName().equals("body");
    }

    static int sideAt(float x) {
        return x > 2.5F ? 1 : (x < -2.5F ? -1 : 0);
    }

    static boolean cut(Entity entity, int side) {
        return entity instanceof JetWingEntity wing
            ? side != wing.side()
            : side != 0 && entity instanceof Su24mEntity jet && !jet.isWreck() && jet.wingLost(side);
    }

    static int side(String jet, GeoBone bone) {
        boolean bear = "tu95ms".equals(jet);

        for (GeoBone b = bone; b != null; b = b.getParent()) {
            String n = b.getName();
            if (n.equals("wing_r")) {
                return 1;
            }

            if (n.equals("wing_l")) {
                return -1;
            }

            if (bear) {
                if (n.startsWith("prop_") && n.length() > 5) {
                    return n.charAt(5) >= 51 ? 1 : -1;
                }

                if (n.startsWith("gear_r") || n.startsWith("main_door_r")) {
                    return 1;
                }

                if (n.startsWith("gear_l") || n.startsWith("main_door_l")) {
                    return -1;
                }
            }
        }

        return 0;
    }

    private static int bodySide(GeoCube cube) {
        Vec3 r = cube.rotation();
        Vec3 p = cube.pivot();
        boolean turned = r.x != 0.0 || r.y != 0.0 || r.z != 0.0;
        Quaternionf turn = new Quaternionf().rotationZYX((float)r.z, (float)r.y, (float)r.x);
        Vector3f pivot = new Vector3f((float)p.x / 16.0F, (float)p.y / 16.0F, (float)p.z / 16.0F);
        Vector3f at = new Vector3f();
        float x0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;

        for (GeoQuad q : cube.quads()) {
            if (q != null) {
                for (GeoVertex v : q.vertices()) {
                    at.set(v.position());
                    if (turned) {
                        at.sub(pivot).rotate(turn).add(pivot);
                    }

                    x0 = Math.min(x0, at.x);
                    x1 = Math.max(x1, at.x);
                }
            }
        }

        return sideAt((x0 + x1) / 2.0F);
    }

    static boolean hungOrGear(GeoBone bone) {
        for (GeoBone b = bone; b != null; b = b.getParent()) {
            String n = b.getName();
            if (n.startsWith("store_") || n.startsWith("gear_") || n.contains("door")) {
                return true;
            }
        }

        return false;
    }
}
