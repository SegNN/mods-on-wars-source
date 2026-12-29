package com.irondrone.entity;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ManpadsGunnerAnim {
    private static final float BREATH = 0.18F;
    private static final float BREATH_RATE = 0.09F;
    private static final float LEFT_LIFT = -2.0F;

    public static void frame(
        ManpadsGunnerPose.Kit kit,
        ManpadsGunnerAnim.Phase phase,
        float t,
        float raised,
        float hy,
        float hx,
        float fy,
        float fx,
        float age,
        ManpadsGunnerAnim.Frame out
    ) {
        float breath = 0.18F * Mth.sin(age * 0.09F);
        boolean left = false;
        set(out.leftPole, ManpadsGunnerPose.POLE_HANG);
        float held;
        float stance;
        if (phase == ManpadsGunnerAnim.Phase.EMPTY && t < 18.0F) {
            float j = kick(t);
            Quaternionf q = new Quaternionf().rotationYXZ(hy, hx, 0.0F);
            Vector3f eye = q.transform(new Vector3f(kit.aimAt()[0], kit.aimAt()[1], kit.aimAt()[2] + 1.4F * j));
            q.rotateX(-0.13F * j);
            out.turn.set(q);
            q.transform(gripOff(kit), out.grip).add(eye);
            held = 1.0F;
            stance = 1.0F;
            hx -= 0.06F * j;
            out.left.set(support(kit, out.turn, out.grip));
            left = true;
            set(out.leftPole, ManpadsGunnerPose.POLE_SUPPORT);
        } else {
            float r;
            if (phase == ManpadsGunnerAnim.Phase.EMPTY) {
                r = Math.max(0.0F, 1.0F - (t - 18.0F) / 12.0F);
            } else {
                r = raised;
                fy = hy;
                fx = hx;
            }

            float u = smoother(r);
            hy = Mth.lerp(u, Math.min(hy, 0.3491F), fy);
            hx = Mth.lerp(u, hx, fx);
            Vector3f carry = new Vector3f(kit.carry().grip()).add(0.0F, breath, 0.0F);
            if (u > 0.0F) {
                Quaternionf aq = new Quaternionf();
                Vector3f ag = new Vector3f();
                aim(kit, hy, hx, aq, ag);
                tween(kit.carry().turn(), carry, aq, ag, u, ManpadsGunnerPose.RAISE_ARC, out.turn, out.grip);
            } else {
                out.turn.set(kit.carry().turn());
                out.grip.set(carry);
            }

            stance = u;
            held = smooth((r - 0.25F) / 0.6F);
            if (held > 0.0F) {
                float arc = -2.0F * Mth.sin((float) Math.PI * held);
                hang(ManpadsGunnerPose.LEFT_SHOULDER, ManpadsGunnerPose.LEFT_HANG, breath, out.left)
                    .lerp(support(kit, out.turn, out.grip), held)
                    .add(0.0F, arc, arc);
                left = true;
                lerp(out.leftPole, ManpadsGunnerPose.POLE_HANG, ManpadsGunnerPose.POLE_SUPPORT, held);
            }
        }

        if (!left) {
            hang(ManpadsGunnerPose.LEFT_SHOULDER, ManpadsGunnerPose.LEFT_HANG, breath, out.left);
        }

        out.leftFore = 4.5F + 1.0F * held;
        out.headYaw = hy;
        out.headPitch = hx;
        out.stance = stance;
    }

    public static void aim(ManpadsGunnerPose.Kit kit, float hy, float hx, Quaternionf turn, Vector3f grip) {
        turn.rotationYXZ(hy, hx, 0.0F);
        float[] a = kit.aimAt();
        turn.transform(gripOff(kit).add(a[0], a[1], a[2]), grip);
    }

    private static Vector3f gripOff(ManpadsGunnerPose.Kit kit) {
        float[] g = kit.grip();
        float[] e = kit.eye();
        return new Vector3f(-(g[0] - e[0]) * 0.6F, -(g[1] - e[1]) * 0.6F, (g[2] - e[2]) * 0.6F);
    }

    private static Vector3f support(ManpadsGunnerPose.Kit kit, Quaternionf turn, Vector3f grip) {
        Vector3f a = ManpadsGunnerPose.place(kit, kit.supportA(), turn, grip);
        Vector3f b = ManpadsGunnerPose.place(kit, kit.supportB(), turn, grip);
        Vector3f j = new Vector3f(ManpadsGunnerPose.LEFT_SHOULDER[0], ManpadsGunnerPose.LEFT_SHOULDER[1], ManpadsGunnerPose.LEFT_SHOULDER[2]);
        Vector3f d = new Vector3f(b).sub(a);
        Vector3f m = new Vector3f(a).sub(j);
        float qa = d.dot(d);
        float qb = 2.0F * d.dot(m);
        float qc = m.dot(m) - 86.67611F;
        float disc = qb * qb - 4.0F * qa * qc;
        float at = -1.0F;
        if (disc >= 0.0F && qa > 1.0E-6F) {
            float r = Mth.sqrt(disc);

            for (float s : new float[]{(-qb + r) / (2.0F * qa), (-qb - r) / (2.0F * qa)}) {
                if (s >= 0.0F && s <= 1.0F) {
                    at = s;
                    break;
                }
            }
        }

        if (at < 0.0F) {
            float near = qa > 1.0E-6F ? Mth.clamp(-d.dot(m) / qa, 0.0F, 1.0F) : 0.0F;
            float err = Float.MAX_VALUE;

            for (float sx : new float[]{0.0F, 1.0F, near}) {
                float e = Math.abs(new Vector3f(d).mul(sx).add(a).distance(j) - 9.31F);
                if (e < err - 1.0E-6F || e < err + 1.0E-6F && sx < at) {
                    err = e;
                    at = sx;
                }
            }
        }

        return d.mul(at).add(a);
    }

    private static void tween(Quaternionf qa, Vector3f ga, Quaternionf qb, Vector3f gb, float t, float[] arc, Quaternionf turn, Vector3f grip) {
        new Quaternionf(qa).slerp(qb, t, turn);
        new Vector3f(ga).lerp(gb, t, grip);
        float s = Mth.sin((float) Math.PI * t);
        grip.add(arc[0] * s, arc[1] * s, arc[2] * s);
    }

    private static Vector3f hang(float[] shoulder, float[] hang, float breath, Vector3f out) {
        return out.set(shoulder[0] + hang[0], shoulder[1] + hang[1] + breath, shoulder[2] + hang[2]);
    }

    private static void set(Vector3f out, float[] v) {
        out.set(v[0], v[1], v[2]);
    }

    private static void lerp(Vector3f out, float[] a, float[] b, float t) {
        out.set(Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2]));
    }

    public static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public static float smoother(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
    }

    private static float kick(float t) {
        return t >= 0.0F ? (float)Math.exp(-t / 2.2) * Mth.cos(0.55F * t) : 0.0F;
    }

    private ManpadsGunnerAnim() {
    }

    public static final class Frame {
        public final Quaternionf turn = new Quaternionf();
        public final Vector3f grip = new Vector3f();
        public final Vector3f left = new Vector3f();
        public final Vector3f leftPole = new Vector3f();
        public float leftFore;
        public float headYaw;
        public float headPitch;
        public float stance;
    }

    public static enum Phase {
        CARRY,
        EMPTY;
    }
}
