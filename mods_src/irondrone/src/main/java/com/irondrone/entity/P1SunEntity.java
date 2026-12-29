package com.irondrone.entity;

import com.irondrone.mission.Squads;
import com.irondrone.registry.ModItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class P1SunEntity extends PilotedMunition {
    private static final double CY = 0.40625;
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(3.6, 4.4, 0.1, 40, 2.5, 60.0, 1.2, 1.2F, 4.0F, 4.0F, 0.40625, 22);
    private static final double WING = 0.18;
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.40625, 0.32),
        new GuidedMunition.PartDef("body", GuidedMunition.PartKind.BODY, 0.3F, 0.3F, 0.0, 0.40625, 0.02),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.3F, 0.3F, 0.0, 0.40625, -0.28),
        new GuidedMunition.PartDef("wing_right_upper", GuidedMunition.PartKind.WING_RIGHT, 0.25F, 0.25F, 0.18, 0.5862499999999999, -0.13),
        new GuidedMunition.PartDef("wing_right_lower", GuidedMunition.PartKind.WING_RIGHT, 0.25F, 0.25F, 0.18, 0.22625, -0.13),
        new GuidedMunition.PartDef("wing_left_upper", GuidedMunition.PartKind.WING_LEFT, 0.25F, 0.25F, -0.18, 0.5862499999999999, -0.13),
        new GuidedMunition.PartDef("wing_left_lower", GuidedMunition.PartKind.WING_LEFT, 0.25F, 0.25F, -0.18, 0.22625, -0.13)
    );
    private static final float STOOD = -90.0F;
    private static final double SEEK = 320.0;
    private static final double FUZE = 2.5;
    private static final double BURST = 3.0;
    public static final double FRAGS = 10.0;
    private static final float FRAGS_FAR = 0.35F;
    private static final float WARHEAD = 0.9F;
    private static final double FASTEST = 1.5;
    private static final double LEAD_MOST = 60.0;
    private static final double LIFT_FROM = 0.04;
    private static final double LIFT_PUSH = 0.008;
    private static final double LIFT_LEAN = 0.05;
    private static final int LIFT = 40;
    private static final int LIFT_GRACE = 16;
    private static final double LOITER_RADIUS = 48.0;
    private static final int BATTERY_TICKS = 4800;
    private int kinds = -1;
    private int fuzedOn = -1;
    private boolean fuzing;

    protected double fuzeRange() {
        return 2.5;
    }

    protected double fuzeRange(GuidedMunition target) {
        return this.fuzeRange();
    }

    public double frags() {
        return 10.0;
    }

    protected float warhead() {
        return 0.9F;
    }

    public void only(int kinds) {
        this.kinds = kinds;
    }

    public P1SunEntity(EntityType<? extends P1SunEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "p1_sun";
    }

    @Override
    public GuidedMunition.Spec spec() {
        return SPEC;
    }

    @Override
    protected List<GuidedMunition.PartDef> partDefs() {
        return PARTS;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.P1_SUN.get();
    }

    @Override
    public boolean groundLaunch() {
        return true;
    }

    @Override
    protected boolean catapulted() {
        return false;
    }

    @Override
    protected double launchSpeed() {
        return 0.04;
    }

    @Override
    protected int launchGrace() {
        return 16;
    }

    @Override
    protected boolean launchArcs() {
        return true;
    }

    @Override
    protected Vec3 launchDirection() {
        return Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.05).add(0.0, 1.0, 0.0).normalize();
    }

    @Override
    protected Vec3 launchAim(Vec3 planned, double k) {
        Vec3 aim = this.pilotDirection();
        double s = k * k * (3.0 - 2.0 * k);
        Vec3 v = new Vec3(0.0, 1.0 - s, 0.0).add((aim != null ? aim : planned).scale(s));
        return v.lengthSqr() < 1.0E-6 ? planned : v.normalize();
    }

    @Override
    protected double launchPush(double push, int ticks) {
        double k = Math.min(1.0, ticks / 40.0);
        return 0.008 + (push - 0.008) * k * k;
    }

    @Override
    protected double loiterRadius() {
        return 48.0;
    }

    @Override
    protected int loiterTicks() {
        return 0;
    }

    @Override
    protected int maxFlightTicks() {
        return 4800;
    }

    @Override
    public void tick() {
        if (this.isIdle() && !this.isPassenger()) {
            this.setXRot(-90.0F);
        } else if (!this.level().isClientSide) {
            this.fuze();
        }

        super.tick();
    }

    @Override
    public boolean locks(@Nullable Entity e) {
        return e instanceof GuidedMunition m && m != this && !m.isRemoved() && m.isFlying() && m.getState() != GuidedMunition.State.FALLING && !m.isPassenger();
    }

    public static Set<Integer> taken(Level level, int butBy) {
        Set<Integer> taken = new HashSet<>();

        for (GuidedMunition m : airborne(level)) {
            if (m instanceof P1SunEntity p && p.getId() != butBy && p.lockedId() >= 0) {
                taken.add(p.lockedId());
            }
        }

        return taken;
    }

    @Nullable
    @Override
    protected Entity search() {
        UUID by = this.ownerId();
        Vec3 c = this.position();
        Set<Integer> taken = taken(this.level(), this.getId());
        Entity best = null;
        double nearest = 102400.0;

        for (GuidedMunition m : airborne(this.level())) {
            if (this.locks(m)
                && !taken.contains(m.getId())
                && !(m instanceof P1SunEntity)
                && !m.cruiseMissile()
                && !Squads.allied(this.level().getServer(), by, m.ownerId())
                && (this.kinds >> FireRules.Category.of(MunitionTypes.of(m)).ordinal() & 1) != 0) {
                Vec3 v = m.getDeltaMovement();
                double d = m.distanceToSqr(this);
                if (d < nearest && (!(v.length() > this.spec().diveSpeed()) || !(v.dot(c.subtract(m.position())) < 0.0))) {
                    nearest = d;
                    best = m;
                }
            }
        }

        return best;
    }

    @Override
    protected Vec3 homeOn(Entity e) {
        Vec3 from = this.position().add(0.0, this.spec().centerY(), 0.0);
        Vec3 aim = centre(e);
        Vec3 vel = e instanceof GuidedMunition m ? m.getDeltaMovement() : e.position().subtract(e.xo, e.yo, e.zo);
        Vec3 rel = aim.subtract(from);
        Vec3 to = rel.add(vel.scale(meeting(rel, vel, Math.max(1.0, this.getDeltaMovement().length()))));
        return to.lengthSqr() < 1.0E-6 ? this.forward() : to.normalize();
    }

    static double meeting(Vec3 rel, Vec3 vel, double speed) {
        double a = vel.lengthSqr() - speed * speed;
        double b = 2.0 * rel.dot(vel);
        double c = rel.lengthSqr();
        double t = -1.0;
        if (Math.abs(a) < 1.0E-9) {
            t = b < 0.0 ? -c / b : -1.0;
        } else {
            double disc = b * b - 4.0 * a * c;
            if (disc >= 0.0) {
                double q = Math.sqrt(disc);
                double t1 = (-b - q) / (2.0 * a);
                double t2 = (-b + q) / (2.0 * a);
                t = Math.min(t1, t2) > 0.0 ? Math.min(t1, t2) : Math.max(t1, t2);
            }
        }

        return Math.min(t > 0.0 ? t : Math.sqrt(c) / speed, 60.0);
    }

    private static Vec3 centre(Entity e) {
        return e instanceof GuidedMunition m ? m.position().add(0.0, m.spec().centerY(), 0.0) : e.getBoundingBox().getCenter();
    }

    @Override
    protected double pilotSpeed(Vec3 piloted) {
        return this.lockedId() >= 0 ? this.spec().diveSpeed() : super.pilotSpeed(piloted);
    }

    private void fuze() {
        GuidedMunition.State s = this.getState();
        if (this.isFlying()
            && s != GuidedMunition.State.FALLING
            && s != GuidedMunition.State.LAUNCH
            && this.lockedId() >= 0
            && GuidedMunition.entity(this.level(), this.lockedId()) instanceof GuidedMunition m
            && this.locks(m)) {
            Vec3 rel = centre(m).subtract(this.position().add(0.0, this.spec().centerY(), 0.0));
            Vec3 closing = m.getDeltaMovement().subtract(this.getDeltaMovement());
            double k = closing.lengthSqr() < 1.0E-9 ? 0.0 : Mth.clamp(-rel.dot(closing) / closing.lengthSqr(), 0.0, 1.0);
            double range = this.fuzeRange(m);
            if (!(rel.add(closing.scale(k)).lengthSqr() > range * range)) {
                Vec3 at = this.position().add(this.getDeltaMovement().scale(k));
                this.setPos(at.x, at.y, at.z);
                this.fuzedOn = m.getId();
                this.fuzing = true;
                boolean down = this.strike(m);
                this.detonate();
                this.fuzing = false;
                if (!down) {
                    this.fuzedOn = -1;
                }
            }
        }
    }

    @Override
    boolean hurtPart(MunitionPart part, DamageSource source, float amount) {
        return !this.fuzing && super.hurtPart(part, source, amount);
    }

    private boolean strike(GuidedMunition m) {
        float odds = Signature.of(m).lethal(this.warhead()) * Signature.speedOdds(m.getDeltaMovement().length(), this.spec().diveSpeed() * 1.5);
        if (this.random.nextFloat() >= odds) {
            return false;
        } else {
            m.intercept(this);
            return true;
        }
    }

    private boolean riddle(GuidedMunition m, double distance) {
        float thin = distance <= 3.0 ? 1.0F : Mth.lerp((float)((distance - 3.0) / 7.0), 1.0F, 0.35F);
        if (this.random.nextFloat() >= Signature.of(m).lethal(this.warhead()) * thin) {
            return false;
        } else {
            m.shred(this);
            return true;
        }
    }

    @Override
    public void detonate() {
        if (!this.level().isClientSide && this.isFlying() && this.getState() != GuidedMunition.State.FALLING) {
            boolean down = this.fuzedOn >= 0;
            Vec3 c = this.position().add(0.0, this.spec().centerY(), 0.0);

            for (GuidedMunition m : airborne(this.level())) {
                double d = centre(m).distanceTo(c);
                if (m.getId() != this.fuzedOn
                    && this.locks(m)
                    && d < this.frags()
                    && (m.getId() == this.lockedId() || !Squads.allied(this.level().getServer(), this.ownerId(), m.ownerId()))) {
                    down |= this.riddle(m, d);
                }
            }

            if (down) {
                this.logDown();
            }
        }

        super.detonate();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(1.0);
    }
}
