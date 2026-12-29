package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.Fp1Entity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class RadarScope {
    static final float[] DELTA = shape(
        four(-0.75F, -4.0F, 0.75F, -4.0F, 0.75F, 4.4F, -0.75F, 4.4F),
        tri(-0.75F, -4.0F, 0.75F, -4.0F, 0.0F, -5.2F),
        mirror(tri(0.0F, -2.8F, -4.8F, 2.2F, 0.0F, 3.4F), tri(-4.8F, 2.2F, -4.8F, 3.4F, 0.0F, 3.4F), four(-5.3F, 1.2F, -4.5F, 1.2F, -4.5F, 3.7F, -5.3F, 3.7F)),
        four(-1.7F, 4.4F, 1.7F, 4.4F, 1.7F, 5.0F, -1.7F, 5.0F)
    );
    static final float[] PLANE = shape(
        four(-0.7F, -4.6F, 0.7F, -4.6F, 0.7F, 4.6F, -0.7F, 4.6F),
        tri(-0.7F, -4.6F, 0.7F, -4.6F, 0.0F, -5.4F),
        mirror(four(-0.7F, -1.4F, -5.4F, -0.6F, -5.4F, 0.4F, -0.7F, 0.6F), four(-0.7F, 3.5F, -2.4F, 3.7F, -2.4F, 4.4F, -0.7F, 4.5F))
    );
    private static final float D = 0.7071F;
    private static final float[][] AROUND = new float[][]{
        {-1.0F, 0.0F}, {1.0F, 0.0F}, {0.0F, -1.0F}, {0.0F, 1.0F}, {-0.7071F, -0.7071F}, {0.7071F, 0.7071F}, {-0.7071F, 0.7071F}, {0.7071F, -0.7071F}
    };
    static final float[] MISSILE = shape(
        four(-0.6F, -4.2F, 0.6F, -4.2F, 0.6F, 4.7F, -0.6F, 4.7F),
        tri(-0.6F, -4.2F, 0.6F, -4.2F, 0.0F, -5.5F),
        mirror(four(-0.6F, -0.9F, -3.7F, 1.1F, -3.7F, 1.7F, -0.6F, 1.0F), four(-0.6F, 3.0F, -2.1F, 4.3F, -2.1F, 4.9F, -0.6F, 4.5F))
    );

    private RadarScope() {
    }

    static List<RadarScope.Track> tracks(Minecraft mc, AirDefence ad, float pt, double search) {
        Vec3 me = ad.entity().getPosition(pt);
        Entity engaged = ad.engagedTarget();
        boolean jets = FireRules.possible(ad.siteKind(), MunitionTypes.SU24M);
        Map<Entity, Boolean> seen = new IdentityHashMap<>();
        List<RadarScope.Track> out = new ArrayList<>();
        List<Entity> all = new ArrayList<>(FarDrones.aloft());
        mc.level.entitiesForRendering().forEach(all::add);

        for (Entity e : all) {
            Su24mEntity jet = e instanceof Su24mEntity j && jets && j.heatTarget() ? j : null;
            GuidedMunition munition = e instanceof GuidedMunition m && m.isFlying() ? m : null;
            if ((jet != null || munition != null) && seen.put(e, Boolean.TRUE) == null) {
                Vec3 d = e.getPosition(pt).subtract(me);
                double dist = Math.sqrt(d.x * d.x + d.z * d.z);
                if (!(dist > search) && (munition == null || munition == engaged || AirDefence.noticed(ad, munition))) {
                    float bearing = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
                    Vec3 v = jet != null ? jet.flightPath() : e.getDeltaMovement();
                    float course = v.x * v.x + v.z * v.z > 1.0E-4 ? (float)(Mth.atan2(-v.x, v.z) * 180.0F / (float)Math.PI) : bearing + 180.0F;
                    out.add(new RadarScope.Track(e, dist, bearing, d.y, v.length() * 20.0, course));
                }
            }
        }

        out.sort(Comparator.comparingDouble(RadarScope.Track::dist));
        return out;
    }

    static double search(AirDefence ad) {
        return ad instanceof DerivatsiyaEntity ? 1200.0 : (ad instanceof CannonAirDefence ? 1000.0 : ad.reach() * 1.25);
    }

    static double reach(AirDefence ad) {
        return ad instanceof DerivatsiyaEntity ? 1000.0 : (ad instanceof CannonAirDefence ? 800.0 : ad.reach());
    }

    static void silhouette(VertexConsumer vc, Matrix4f m, float[] shape, float x, float y, float ca, float sa, float u, int colour) {
        for (int i = 0; i < shape.length; i += 6) {
            float x1 = x + (shape[i] * ca - shape[i + 1] * sa) * u;
            float y1 = y + (shape[i] * sa + shape[i + 1] * ca) * u;
            float x2 = x + (shape[i + 2] * ca - shape[i + 3] * sa) * u;
            float y2 = y + (shape[i + 2] * sa + shape[i + 3] * ca) * u;
            float x3 = x + (shape[i + 4] * ca - shape[i + 5] * sa) * u;
            float y3 = y + (shape[i + 4] * sa + shape[i + 5] * ca) * u;
            GuiGeometry.quad(vc, m, x1, y1, x2, y2, x3, y3, x3, y3, colour, colour, colour, colour);
        }
    }

    static float[] silhouetteOf(GuidedMunition munition) {
        if (munition instanceof Fp1Entity) {
            return PLANE;
        } else {
            for (MunitionTypes t : MunitionTypes.ALL) {
                if (t.entity() == munition.getType()) {
                    return switch (t) {
                        case GERAN2, GERAN4, GERAN5 -> DELTA;
                        case BANDEROL, STORM_SHADOW, TAURUS, KH101, FP5 -> MISSILE;
                        default -> PLANE;
                    };
                }
            }

            return MISSILE;
        }
    }

    static void edged(VertexConsumer vc, Matrix4f m, float[] shape, float x, float y, float u, float edge, int colour, int edgeColour) {
        for (float[] o : AROUND) {
            silhouette(vc, m, shape, x + o[0] * edge, y + o[1] * edge, 1.0F, 0.0F, u, edgeColour);
        }

        silhouette(vc, m, shape, x, y, 1.0F, 0.0F, u, colour);
    }

    private static float[] tri(float x1, float y1, float x2, float y2, float x3, float y3) {
        return new float[]{x1, y1, x2, y2, x3, y3};
    }

    private static float[] four(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4) {
        return new float[]{x1, y1, x2, y2, x3, y3, x1, y1, x3, y3, x4, y4};
    }

    private static float[] mirror(float[]... parts) {
        float[] one = shape(parts);
        float[] out = new float[one.length * 2];
        System.arraycopy(one, 0, out, 0, one.length);

        for (int i = 0; i < one.length; i += 2) {
            out[one.length + i] = -one[i];
            out[one.length + i + 1] = one[i + 1];
        }

        return out;
    }

    private static float[] shape(float[]... parts) {
        int n = 0;

        for (float[] p : parts) {
            n += p.length;
        }

        float[] out = new float[n];
        int at = 0;

        for (float[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }

        return out;
    }

    record Track(Entity target, double dist, float bearing, double height, double speed, float course) {
        boolean falling() {
            return this.target instanceof GuidedMunition m && m.getState() == GuidedMunition.State.FALLING;
        }
    }
}
