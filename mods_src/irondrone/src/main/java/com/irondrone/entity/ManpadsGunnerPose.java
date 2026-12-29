package com.irondrone.entity;

import com.irondrone.item.ManpadsItem;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ManpadsGunnerPose {
    public static final float SCALE = 0.6F;
    public static final float UPPER = 4.0F;
    public static final float FORE = 4.5F;
    public static final float FORE_HOLD = 5.5F;
    public static final float SHIFT = 2.5F;
    public static final float REACH = 9.31F;
    public static final float[] RIGHT_SHOULDER = new float[]{-6.0F, 2.0F, 0.0F};
    public static final float[] LEFT_SHOULDER = new float[]{6.0F, 2.0F, 0.0F};
    public static final float[] RIGHT_HANG = new float[]{-0.4F, 8.0F, -1.8F};
    public static final float[] LEFT_HANG = new float[]{0.4F, 8.0F, -1.8F};
    public static final float[] POLE_HANG = new float[]{0.0F, -0.2F, 1.0F};
    public static final float[] POLE_GRIP = new float[]{-0.7F, 1.0F, 0.35F};
    public static final float[] POLE_SUPPORT = new float[]{0.45F, 1.0F, 0.1F};
    public static final float HEAD_RIGHT = 0.3491F;
    public static final int RAISE_TICKS = 12;
    public static final int FOLLOW_TICKS = 18;
    public static final int LOWER_TICKS = 12;
    public static final float KICK_PITCH = 0.13F;
    public static final float KICK_BACK = 1.4F;
    public static final float KICK_HEAD = 0.06F;
    public static final float[] STEP_LEGS = new float[]{-0.2F, -0.05F, 0.16F, 0.05F};
    public static final float[] RAISE_ARC = new float[]{-1.5F, -2.5F, -0.5F};
    public static final ManpadsGunnerPose.Kit IGLA = new ManpadsGunnerPose.Kit(
        new float[]{-2.25F, 6.5F, 7.5F},
        new float[]{0.0F, -5.5F, 0.6F},
        new float[]{0.0F, -2.8F, -3.0F},
        new float[]{0.0F, -2.8F, -13.0F},
        new float[]{0.0F, 2.0F, -14.0F},
        0.8727F,
        new float[]{-4.15F, -5.0F, 0.0F},
        new float[]{0.0F, 2.0F, 18.0F},
        new ManpadsGunnerPose.Key(new float[]{-0.1908F, 0.0F, 0.0F, 0.9816F}, new float[]{-6.0F, 1.0F, -6.0F})
    );
    public static final ManpadsGunnerPose.Kit STINGER = new ManpadsGunnerPose.Kit(
        new float[]{-3.75F, 10.25F, 3.0F},
        new float[]{0.0F, -5.0F, 0.6F},
        new float[]{0.0F, -5.3F, -7.0F},
        new float[]{0.0F, -5.3F, -17.0F},
        new float[]{0.0F, 2.0F, -21.5F},
        1.0472F,
        new float[]{-3.25F, -5.0F, 0.0F},
        new float[]{0.0F, 2.0F, 7.0F},
        new ManpadsGunnerPose.Key(new float[]{-0.1908F, 0.0F, 0.0F, 0.9816F}, new float[]{-6.5F, 1.0F, -6.0F})
    );

    public static ManpadsGunnerPose.Kit of(ManpadsItem.Kind kind) {
        return kind == ManpadsItem.Kind.STINGER ? STINGER : IGLA;
    }

    public static Vector3f place(ManpadsGunnerPose.Kit kit, float[] p, Quaternionf turn, Vector3f grip) {
        float[] g = kit.grip();
        Vector3f v = new Vector3f(-(p[0] - g[0]) * 0.6F, -(p[1] - g[1]) * 0.6F, (p[2] - g[2]) * 0.6F);
        return turn.transform(v).add(grip);
    }

    private ManpadsGunnerPose() {
    }

    public record Key(Quaternionf turn, Vector3f grip) {
        Key(float[] q, float[] g) {
            this(new Quaternionf(q[0], q[1], q[2], q[3]), new Vector3f(g[0], g[1], g[2]));
        }
    }

    public record Kit(
        float[] eye, float[] grip, float[] supportA, float[] supportB, float[] muzzle, float stance, float[] aimAt, float[] middle, ManpadsGunnerPose.Key carry
    ) {
    }
}
