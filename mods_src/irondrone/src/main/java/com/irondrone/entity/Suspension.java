package com.irondrone.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class Suspension {
    private static final double GRAVITY = 0.08;
    private static final int SUBSTEPS = 4;
    private static final double STIFFNESS = 0.36;
    private static final double DAMPING = 0.63;
    private static final double HARD = 0.25;
    private static final double HARD_DAMPING = 0.12;
    public static final double BUMP = 0.21875;
    public static final double DROOP = 0.21875;
    public static final double MASS_HEIGHT = 1.2;
    private static final double INERTIA_GAIN = 2.5;
    private static final double LEAN_PULL_MOST = 0.032;
    private static final double TIP_SHARE = 0.6;
    private static final double EDGES_DOWN = Math.toRadians(25.0);
    private static final int EDGES_STILL = 5;
    private static final double EDGE_REACH = 0.4;
    private static final double SUNK_LIFT = 0.5;
    private static final int SUNK_DEPTH = 3;
    private static final double MAX_TILT = Math.toRadians(45.0);
    private static final double AIR_DAMPING = 0.985;
    private static final double LOOSE_STIFFNESS = 0.35;
    private static final double LOOSE_DAMPING = 0.7;
    private static final double LOOSE_FADE = 0.012;
    private static final double LOOSE_PUSH = 0.05;
    private static final double RECOIL_ROLL = 0.35;
    private static final double[] RECOIL_COMES = new double[]{0.15, 0.3, 0.3, 0.15, 0.1};
    private static final double[] WHEEL_ARC = new double[]{-0.9, -0.75, -0.5, -0.25, 0.25, 0.5, 0.75, 0.9};
    public static final double REACH = 1.2;
    private final Suspension.Contact[] contacts;
    public final boolean rolls;
    public final double massHeight;
    private final double halfTrack;
    private boolean steadyInTurns;
    private final double wheelStiffness;
    private final double wheelDamping;
    private final double staticSag;
    private final double pitchInertia;
    private final double rollInertia;
    private final double massRight;
    private final double massForward;
    private final double[] ground;
    private final boolean[] wall;
    public final double[] travel;
    public final double[] shown;
    private final double[] dropping;
    private static final double WHEEL_KEEPS = 0.046875;
    private static final double WHEEL_UP = 0.5;
    private static final double WHEEL_DROP = 0.03125;
    private static final double WHEEL_DROP_MOST = 0.1875;
    private final double[] sag;
    @Nullable
    private final int[][] tracks;
    private final boolean[] onTrack;
    @Nullable
    public final double[][] trackGround;
    @Nullable
    public final int[] trackGroundCount;
    private static final double TRACK_STEP = 0.0625;
    private static final double TRACK_WHEEL = 0.4375;
    private static final double TRACK_END_REACH = 1.0;
    private static final double STAND_MOST = 0.25;
    public double heave;
    public double heaveO;
    public double pitch;
    public double pitchO;
    public double roll;
    public double rollO;
    private double vHeave;
    private double vPitch;
    private double vRoll;
    private boolean started;
    private boolean asleep;
    private boolean grounded;
    private boolean rests;
    private double loose;
    private final double[][] due = new double[RECOIL_COMES.length][3];
    private int dueLeft;
    private double startRoll;
    private double lastX;
    private double lastZ;
    private float lastYaw;
    private int still;

    public Suspension(Suspension.Contact[] contacts, double length, double width, double height) {
        this(contacts, length, width, height, false);
    }

    public Suspension(Suspension.Contact[] contacts, double length, double width, double height, boolean rolls) {
        this(contacts, length, width, height, rolls, 1.2);
    }

    public Suspension(Suspension.Contact[] contacts, double length, double width, double height, boolean rolls, double massHeight) {
        this.contacts = contacts;
        this.rolls = rolls;
        this.massHeight = massHeight;
        int sprung = 0;
        double right = 0.0;
        double forward = 0.0;

        for (Suspension.Contact c : contacts) {
            if (c.sprung() && !c.body()) {
                sprung++;
                right += c.right();
                forward += c.forward();
            }
        }

        this.massRight = right / sprung;
        this.massForward = forward / sprung;
        double track = 0.0;

        for (Suspension.Contact cx : contacts) {
            if (cx.sprung() && !cx.body()) {
                track = Math.max(track, Math.abs(cx.right()));
            }
        }

        this.halfTrack = track;
        this.wheelStiffness = 0.36 / sprung;
        this.wheelDamping = 0.63 / sprung;
        this.staticSag = 0.22222222222222224;
        this.pitchInertia = (length * length + height * height) / 12.0;
        this.rollInertia = (width * width + height * height) / 12.0;
        this.ground = new double[contacts.length];
        this.wall = new boolean[contacts.length];
        this.travel = new double[contacts.length];
        this.shown = new double[contacts.length];
        this.tracks = trackSides(contacts);
        this.onTrack = new boolean[contacts.length];
        if (this.tracks != null) {
            for (int[] side : this.tracks) {
                for (int i : side) {
                    this.onTrack[i] = true;
                }
            }
        }

        this.trackGround = this.tracks == null ? null : new double[this.tracks.length][0];
        this.trackGroundCount = this.tracks == null ? null : new int[this.tracks.length];
        this.dropping = new double[contacts.length];
        this.sag = new double[contacts.length];
    }

    @Nullable
    private static int[][] trackSides(Suspension.Contact[] contacts) {
        List<Integer> left = new ArrayList<>();
        List<Integer> right = new ArrayList<>();

        for (int i = 0; i < contacts.length; i++) {
            Suspension.Contact c = contacts[i];
            if (c.sprung() && !c.body() && c.reach() == 0.0 && c.right() != 0.0) {
                (c.right() < 0.0 ? left : right).add(i);
            }
        }

        if (left.size() >= 2 && right.size() >= 2) {
            Comparator<Integer> frontFirst = (a, b) -> Double.compare(contacts[b].forward(), contacts[a].forward());
            left.sort(frontFirst);
            right.sort(frontFirst);
            return new int[][]{left.stream().mapToInt(Integer::intValue).toArray(), right.stream().mapToInt(Integer::intValue).toArray()};
        } else {
            return null;
        }
    }

    public Suspension steadyInTurns() {
        this.steadyInTurns = true;
        return this;
    }

    public void sag(int contact, double by) {
        if (this.sag[contact] != by) {
            this.sag[contact] = by;
            this.asleep = false;
        }
    }

    public boolean started() {
        return this.started;
    }

    public boolean grounded() {
        return this.grounded;
    }

    @Nullable
    public double[] overhang() {
        double sinR = Math.sin(this.roll);
        double cosR = Math.cos(this.roll);
        double hr = 0.0;
        double hf = 0.0;
        double sr = 0.0;
        double sf = 0.0;
        int hanging = 0;
        int standing = 0;

        for (int i = 0; i < this.contacts.length; i++) {
            Suspension.Contact c = this.contacts[i];
            if (c.sprung() && !c.body()) {
                double right = this.across(c, sinR, cosR);
                if (!this.wall[i]) {
                    if (Double.isNaN(this.ground[i])) {
                        hr += right;
                        hf += c.forward();
                        hanging++;
                    } else {
                        sr += right;
                        sf += c.forward();
                        standing++;
                    }
                }
            }
        }

        return hanging != 0 && standing != 0 ? new double[]{hr / hanging - sr / standing, hf / hanging - sf / standing} : null;
    }

    public boolean rests() {
        return this.rests;
    }

    public void setRoll(double roll) {
        if (!this.started) {
            this.startRoll = roll;
        } else {
            this.roll = this.rollO = roll;
            this.vRoll = 0.0;
            this.asleep = false;
        }
    }

    private double across(Suspension.Contact c, double sinR, double cosR) {
        return this.rolls ? c.right() * cosR - (c.lift() - this.massHeight) * sinR : c.right() * cosR;
    }

    private double height(Suspension.Contact c, double sinR, double cosR) {
        return this.rolls ? c.right() * sinR + (c.lift() - this.massHeight) * cosR + this.massHeight : c.right() * sinR + c.lift();
    }

    public float pitchDegrees(float partialTick) {
        return (float)Math.toDegrees(Mth.lerp(partialTick, this.pitchO, this.pitch));
    }

    public float rollDegrees(float partialTick) {
        return (float)Math.toDegrees(Mth.lerp(partialTick, this.rollO, this.roll));
    }

    public void kick(float bearing, double strength) {
        float b = bearing * (float) (Math.PI / 180.0);
        this.vPitch = this.vPitch + strength * Mth.cos(b);
        this.vRoll = this.vRoll + strength * Mth.sin(b);
        this.asleep = false;
    }

    public void recoil(Vec3 at, Vec3 way, double push) {
        double r = at.x;
        double u = at.y - this.massHeight;
        double f = at.z;
        double along = r * way.x + u * way.y + f * way.z;
        double reach = 0.0;
        double front = Double.NEGATIVE_INFINITY;
        double rear = Double.POSITIVE_INFINITY;

        for (Suspension.Contact c : this.contacts) {
            if (c.sprung() && !c.body()) {
                reach = Math.max(reach, Math.abs(c.right()));
                front = Math.max(front, c.forward());
                rear = Math.min(rear, c.forward());
            }
        }

        r = Mth.clamp(r - along * way.x, -reach, reach);
        u -= along * way.y;
        f = Mth.clamp(f - along * way.z, rear, front);
        double down = -push * way.y;
        double back = push * (u * way.z - f * way.y) / this.pitchInertia;
        double aside = 0.35 * push * (u * way.x - r * way.y) / this.rollInertia;

        for (int i = 0; i < this.due.length; i++) {
            this.due[i][0] = this.due[i][0] + down * RECOIL_COMES[i];
            this.due[i][1] = this.due[i][1] + back * RECOIL_COMES[i];
            this.due[i][2] = this.due[i][2] + aside * RECOIL_COMES[i];
        }

        this.dueLeft = this.due.length;
        this.loose = Math.max(this.loose, Math.min(1.0, push / 0.05));
        this.asleep = false;
    }

    private void takeRecoil() {
        if (this.dueLeft != 0) {
            this.dueLeft--;
            double[] now = this.due[0];
            this.vHeave = this.vHeave + now[0];
            this.vPitch = this.vPitch + now[1];
            this.vRoll = this.vRoll + now[2];
            System.arraycopy(this.due, 1, this.due, 0, this.due.length - 1);
            Arrays.fill(now, 0.0);
            this.due[this.due.length - 1] = now;
        }
    }

    public void tick(Entity hull, double accel, double lateral, boolean authoritative) {
        this.heaveO = this.heave;
        this.pitchO = this.pitch;
        this.rollO = this.roll;
        double y = hull.getY();
        boolean placed = !this.started || Math.abs(this.heave - y) > 2.5;
        if (placed) {
            this.heave = this.heaveO = y;
            this.pitch = this.pitchO = this.vHeave = this.vPitch = this.vRoll = 0.0;
            this.roll = this.rollO = this.startRoll;
            this.startRoll = 0.0;
            this.started = true;
            this.asleep = false;
        } else if (authoritative && Math.abs(this.heave - y) > 1.0E-4) {
            this.heave = this.heaveO = y;
            this.vHeave = 0.0;
            this.asleep = false;
        }

        boolean moved = hull.getX() != this.lastX || hull.getZ() != this.lastZ || hull.getYRot() != this.lastYaw;
        this.lastX = hull.getX();
        this.lastZ = hull.getZ();
        this.lastYaw = hull.getYRot();
        this.still = moved ? 0 : Math.min(this.still + 1, 5);
        if (!this.asleep || moved || accel != 0.0 || lateral != 0.0 || hull.tickCount % 10 == 0) {
            boolean groundChanged = this.sample(hull);
            if (!this.asleep || moved || groundChanged || accel != 0.0 || lateral != 0.0) {
                this.asleep = false;
                this.takeRecoil();
                double damping = this.wheelDamping * (1.0 - 0.30000000000000004 * this.loose);
                double soft = 1.0 - 0.65 * this.loose;
                this.loose = Math.max(0.0, this.loose - 0.012);
                double dt = 0.25;

                for (int step = 0; step < 4; step++) {
                    this.grounded = false;
                    this.rests = false;
                    double sinP = Math.sin(this.pitch);
                    double cosP = Math.cos(this.pitch);
                    double sinR = Math.sin(this.roll);
                    double cosR = Math.cos(this.roll);
                    boolean edgesDown = Math.abs(this.roll) > EDGES_DOWN || this.still >= 5;
                    double force = -0.08;
                    double torquePitch = accel * this.massHeight * 2.5 - 0.08 * this.massForward * cosP;
                    double side = this.rolls ? lateral * 2.5 : Mth.clamp(lateral, -0.032, 0.032);
                    if (this.rolls && this.steadyInTurns) {
                        double lean = Math.abs(this.roll);
                        double hold = 0.08 * (this.halfTrack * Math.cos(lean) - this.massHeight * Math.sin(lean)) / this.massHeight;
                        double most = Math.max(0.0, 0.6 * hold);
                        side = Mth.clamp(side, -most, most);
                    }

                    double torqueRoll = side * this.massHeight - 0.08 * this.massRight * cosR;

                    for (int i = 0; i < this.contacts.length; i++) {
                        if (!Double.isNaN(this.ground[i])) {
                            Suspension.Contact c = this.contacts[i];
                            if (!c.body() || edgesDown) {
                                double across = this.across(c, sinR, cosR);
                                double base = this.heave + c.forward() * sinP + this.height(c, sinR, cosR);
                                double squeeze = this.ground[i] - this.sag[i] - base;
                                double rate = this.vHeave + c.forward() * cosP * this.vPitch + across * this.vRoll;
                                double f = 0.0;
                                if (c.sprung()) {
                                    if (squeeze * soft > -this.staticSag) {
                                        f = this.wheelStiffness * (squeeze * soft + this.staticSag) - damping * rate;
                                    }

                                    if (squeeze > 0.21875) {
                                        f += 0.25 * (squeeze - 0.21875) - 0.12 * rate;
                                    }
                                } else if (squeeze > 0.0) {
                                    f = 0.25 * squeeze - 0.12 * rate;
                                }

                                f = Math.max(0.0, f);
                                this.rests |= f > 0.0;
                                this.grounded = this.grounded | (f > 0.0 && !c.body());
                                force += f;
                                torquePitch += f * c.forward() * cosP;
                                torqueRoll += f * across;
                            }
                        }
                    }

                    this.vHeave += force * dt;
                    this.vPitch = this.vPitch + torquePitch / this.pitchInertia * dt;
                    this.vRoll = this.vRoll + torqueRoll / this.rollInertia * dt;
                    if (!this.rests) {
                        this.vPitch *= 0.985;
                        this.vRoll *= 0.985;
                    }

                    this.vHeave = Mth.clamp(this.vHeave, -2.0, 0.35);
                    this.vPitch = Mth.clamp(this.vPitch, -0.09, 0.09);
                    this.vRoll = this.rolls ? Mth.clamp(this.vRoll, -0.25, 0.25) : Mth.clamp(this.vRoll, -0.09, 0.09);
                    this.heave = this.heave + this.vHeave * dt;
                    this.pitch = this.pitch + this.vPitch * dt;
                    this.roll = this.roll + this.vRoll * dt;
                    this.stand();
                    if (Math.abs(this.pitch) > MAX_TILT) {
                        this.pitch = Math.copySign(MAX_TILT, this.pitch);
                        this.vPitch = 0.0;
                    }

                    if (this.rolls) {
                        this.roll = Mth.wrapDegrees(Math.toDegrees(this.roll)) * (float) (Math.PI / 180.0);
                    } else if (Math.abs(this.roll) > MAX_TILT) {
                        this.roll = Math.copySign(MAX_TILT, this.roll);
                        this.vRoll = 0.0;
                    }
                }

                if (!authoritative && (this.heave < y - 1.3 || this.heave > y + 1.3)) {
                    this.heave = Mth.clamp(this.heave, y - 1.3, y + 1.3);
                    this.vHeave = 0.0;
                }

                double sinPx = Math.sin(this.pitch);
                double sinRx = Math.sin(this.roll);
                double cosRx = Math.cos(this.roll);
                boolean wheelsStill = true;

                for (int ix = 0; ix < this.contacts.length; ix++) {
                    Suspension.Contact c = this.contacts[ix];
                    double base = this.heave + c.forward() * sinPx + this.height(c, sinRx, cosRx);
                    this.travel[ix] = !c.sprung()
                        ? 0.0
                        : (Double.isNaN(this.ground[ix]) ? -0.21875 : Mth.clamp(this.ground[ix] - this.sag[ix] - base, -0.21875, 0.21875));
                    double gap = this.travel[ix] - this.shown[ix];
                    if (placed || Math.abs(gap) <= 0.046875) {
                        this.shown[ix] = this.travel[ix];
                        this.dropping[ix] = 0.0;
                    } else if (gap > 0.0) {
                        this.shown[ix] = this.shown[ix] + Math.max(0.046875, gap * 0.5);
                        this.dropping[ix] = 0.0;
                    } else {
                        this.dropping[ix] = Math.min(0.1875, Math.max(0.046875, this.dropping[ix]) + 0.03125);
                        this.shown[ix] = Math.max(this.travel[ix], this.shown[ix] - this.dropping[ix]);
                    }

                    wheelsStill &= this.shown[ix] == this.travel[ix];
                }

                this.asleep = !moved
                    && wheelsStill
                    && this.dueLeft == 0
                    && Math.abs(this.vHeave) < 2.0E-4
                    && Math.abs(this.vPitch) < 5.0E-5
                    && Math.abs(this.vRoll) < 5.0E-5
                    && Math.abs(this.heave - this.heaveO) < 1.0E-4;
            }
        }
    }

    private void stand() {
        for (int pass = 0; pass < 3; pass++) {
            boolean moved = false;
            double sinP = Math.sin(this.pitch);
            double cosP = Math.cos(this.pitch);
            double sinR = Math.sin(this.roll);
            double cosR = Math.cos(this.roll);

            for (int i = 0; i < this.contacts.length; i++) {
                Suspension.Contact c = this.contacts[i];
                if (!c.body() && !Double.isNaN(this.ground[i])) {
                    double into = this.ground[i] - this.sag[i] - (this.heave + c.forward() * sinP + this.height(c, sinR, cosR)) - (c.sprung() ? 0.21875 : 0.0);
                    if (!(into <= 1.0E-4)) {
                        double f = c.forward() * cosP;
                        double a = this.across(c, sinR, cosR);
                        double give = 1.0 + f * f / this.pitchInertia + a * a / this.rollInertia;
                        double p = Math.min(into, 0.25) / give;
                        this.heave += p;
                        this.pitch = this.pitch + p * f / this.pitchInertia;
                        this.roll = this.roll + p * a / this.rollInertia;
                        double rate = this.vHeave + f * this.vPitch + a * this.vRoll;
                        if (rate < 0.0) {
                            double j = -rate / give;
                            this.vHeave += j;
                            this.vPitch = this.vPitch + j * f / this.pitchInertia;
                            this.vRoll = this.vRoll + j * a / this.rollInertia;
                        }

                        moved = true;
                        sinP = Math.sin(this.pitch);
                        cosP = Math.cos(this.pitch);
                        sinR = Math.sin(this.roll);
                        cosR = Math.cos(this.roll);
                    }
                }
            }

            if (!moved) {
                return;
            }
        }
    }

    public boolean standsOn(Entity hull, double below) {
        float yaw = hull.getYRot() * (float) (Math.PI / 180.0);
        double fx = -Mth.sin(yaw);
        double fz = Mth.cos(yaw);
        MutableBlockPos pos = new MutableBlockPos();
        int wheels = 0;
        int standing = 0;

        for (Suspension.Contact c : this.contacts) {
            if (c.sprung()) {
                wheels++;
                double x = hull.getX() - fz * c.right() + fx * c.forward();
                double z = hull.getZ() + fx * c.right() + fz * c.forward();
                double g = top(hull.level(), pos, Mth.floor(x), Mth.floor(z), hull.getY(), 1.2);
                if (!Double.isNaN(g) && g != Double.POSITIVE_INFINITY && g >= hull.getY() - below) {
                    standing++;
                }
            }
        }

        return standing * 4 >= wheels * 3;
    }

    private boolean sample(Entity hull) {
        Level level = hull.level();
        float yaw = hull.getYRot() * (float) (Math.PI / 180.0);
        double fx = -Mth.sin(yaw);
        double fz = Mth.cos(yaw);
        double sinP = Math.sin(this.pitch);
        double sinR = Math.sin(this.roll);
        double cosR = Math.cos(this.roll);
        boolean changed = false;
        MutableBlockPos pos = new MutableBlockPos();

        for (int i = 0; i < this.contacts.length; i++) {
            if (!this.onTrack[i]) {
                Suspension.Contact c = this.contacts[i];
                double right = this.rolls ? this.across(c, sinR, cosR) : c.right();
                double x = hull.getX() - fz * right + fx * c.forward();
                double z = hull.getZ() + fx * right + fz * c.forward();
                double at = this.heave + c.forward() * sinP + (this.rolls ? this.height(c, sinR, cosR) : c.right() * sinR);
                double g = top(level, pos, Mth.floor(x), Mth.floor(z), at, c.body() ? 0.4 : 1.2);
                boolean walled = g == Double.POSITIVE_INFINITY;
                if (walled) {
                    g = Double.NaN;
                }

                if (c.body() && Double.isNaN(g)) {
                    double out = surface(level, pos, Mth.floor(x), Mth.floor(z), at);
                    if (!Double.isNaN(out)) {
                        g = Math.min(out, at + 0.5);
                    }
                }

                double r = c.reach() > 0.0 ? c.reach() : (this.tracks != null && !c.sprung() && !c.body() ? 1.0 : 0.0);
                if (r > 0.0) {
                    for (double k : WHEEL_ARC) {
                        double d = k * r;
                        double sx = x + fx * d;
                        double sz = z + fz * d;
                        double edge = top(level, pos, Mth.floor(sx), Mth.floor(sz), at, 1.2);
                        if (!Double.isNaN(edge) && edge != Double.POSITIVE_INFINITY) {
                            edge -= r - Math.sqrt(r * r - d * d);
                            g = Double.isNaN(g) ? edge : Math.max(g, edge);
                        }
                    }
                }

                this.wall[i] = walled && Double.isNaN(g);
                if (Double.compare(g, this.ground[i]) != 0) {
                    changed = true;
                    this.ground[i] = g;
                }
            }
        }

        if (this.tracks != null) {
            for (int side = 0; side < this.tracks.length; side++) {
                changed |= this.lay(hull, level, pos, side, fx, fz, sinP, sinR);
            }
        }

        return changed;
    }

    private boolean lay(Entity hull, Level level, MutableBlockPos pos, int side, double fx, double fz, double sinP, double sinR) {
        int[] wheels = this.tracks[side];
        int n = wheels.length;
        double right = this.contacts[wheels[0]].right();
        double front = this.contacts[wheels[0]].forward();
        double rear = this.contacts[wheels[n - 1]].forward();
        double from = front + (front - this.contacts[wheels[1]].forward()) / 2.0;
        double to = rear - (this.contacts[wheels[n - 2]].forward() - rear) / 2.0;
        int count = Math.max(2, (int)Math.ceil((from - to) / 0.0625) + 1);
        double[] s = new double[count];
        double[] h = new double[count];
        double[] edges = this.trackGround[side];
        if (edges.length < count * 6 + 3) {
            edges = this.trackGround[side] = new double[count * 6 + 3];
        }

        int e = 0;
        int lastX = Integer.MIN_VALUE;
        int lastZ = Integer.MIN_VALUE;
        double lastTop = Double.NaN;
        double lastF = 0.0;

        for (int i = 0; i < count; i++) {
            double f = from - (from - to) * i / (count - 1);
            double x = hull.getX() - fz * right + fx * f;
            double z = hull.getZ() + fx * right + fz * f;
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            if (bx != lastX || bz != lastZ) {
                double top = top(level, pos, bx, bz, this.heave + f * sinP + right * sinR, 1.2);
                if (top == Double.POSITIVE_INFINITY) {
                    top = Double.NaN;
                }

                if (i > 0 && !Double.isNaN(lastTop)) {
                    e = edge(edges, e, hull, right, lastF, lastTop, fx, fz);
                }

                if (!Double.isNaN(top)) {
                    e = edge(edges, e, hull, right, f, top, fx, fz);
                }

                lastX = bx;
                lastZ = bz;
                lastTop = top;
            }

            lastF = f;
            s[i] = f;
            h[i] = lastTop;
        }

        if (!Double.isNaN(lastTop)) {
            e = edge(edges, e, hull, right, lastF, lastTop, fx, fz);
        }

        this.trackGroundCount[side] = e / 3;
        boolean changed = false;

        for (int j = 0; j < n; j++) {
            int c = wheels[j];
            double f = this.contacts[c].forward();
            double ahead = j > 1 ? this.contacts[wheels[j - 2]].forward() : from;
            double behind = j + 2 < n ? this.contacts[wheels[j + 2]].forward() : to;
            double at = (from - f) / (from - to) * (count - 1);
            int first = Mth.clamp((int)Math.floor((from - ahead) / (from - to) * (count - 1)), 0, count - 1);
            int upTo = Mth.clamp((int)Math.floor(at + 1.0E-9), 0, count - 1);
            int since = Mth.clamp((int)Math.ceil(at - 1.0E-9), 0, count - 1);
            int last = Mth.clamp((int)Math.ceil((from - behind) / (from - to) * (count - 1)), 0, count - 1);
            double g = Double.NaN;

            for (int a = first; a <= upTo; a++) {
                if (!Double.isNaN(h[a])) {
                    for (int b = since; b <= last; b++) {
                        if (!Double.isNaN(h[b])) {
                            double span = s[a] - s[b];
                            double under = span < 1.0E-6 ? Math.max(h[a], h[b]) : h[b] + (h[a] - h[b]) * (f - s[b]) / span;
                            if (Double.isNaN(g) || under > g) {
                                g = under;
                            }
                        }
                    }
                }
            }

            int near = Mth.clamp((int)Math.floor((from - f - 0.4375) / (from - to) * (count - 1)), 0, count - 1);
            int far = Mth.clamp((int)Math.ceil((from - f + 0.4375) / (from - to) * (count - 1)), 0, count - 1);

            for (int ax = near; ax <= far; ax++) {
                double d = s[ax] - f;
                if (!Double.isNaN(h[ax]) && !(Math.abs(d) > 0.4375)) {
                    double on = h[ax] - (0.4375 - Math.sqrt(0.19140625 - d * d));
                    if (Double.isNaN(g) || on > g) {
                        g = on;
                    }
                }
            }

            if (!Double.isNaN(g)) {
                this.wall[c] = false;
            }

            if (Double.compare(g, this.ground[c]) != 0) {
                this.ground[c] = g;
                changed = true;
            }
        }

        return changed;
    }

    private static int edge(double[] edges, int e, Entity hull, double right, double f, double y, double fx, double fz) {
        edges[e] = hull.getX() - fz * right + fx * f;
        edges[e + 1] = y;
        edges[e + 2] = hull.getZ() + fx * right + fz * f;
        return e + 3;
    }

    private static double surface(Level level, MutableBlockPos pos, int x, int z, double at) {
        int y = Mth.floor(at);
        double top = Double.NaN;

        for (int up = 0; up <= 3; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                return top;
            }

            top = y + shape.max(Axis.Y);
            if (shape.max(Axis.Y) < 1.0) {
                return top;
            }

            up++;
        }

        return Double.NaN;
    }

    private static double top(Level level, MutableBlockPos pos, int x, int z, double at, double reach) {
        int from = Mth.floor(at + reach);

        for (int y = from; y > from - 5; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = y + shape.max(Axis.Y);
                return top > at + reach ? Double.POSITIVE_INFINITY : top;
            }
        }

        return Double.NaN;
    }

    public record Contact(double right, double forward, double lift, boolean sprung, double reach, boolean body) {
        public Contact(double right, double forward, double lift, boolean sprung) {
            this(right, forward, lift, sprung, 0.0, false);
        }

        public Contact(double right, double forward, double lift, boolean sprung, double reach) {
            this(right, forward, lift, sprung, reach, false);
        }

        public static Suspension.Contact edge(double right, double forward, double lift) {
            return new Suspension.Contact(right, forward, lift, false, 0.0, true);
        }
    }
}
