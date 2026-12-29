package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public class YolkaEntity extends P1SunEntity {
    private static final double CY = 0.46875;
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(3.0, 3.2, 0.12, 24, 2.5, 60.0, 1.2, 0.5F, 3.0F, 3.0F, 0.46875, 22);
    private static final double WING = 0.2;
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.46875, 0.5),
        new GuidedMunition.PartDef("body", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.46875, 0.1),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.46875, -0.3),
        new GuidedMunition.PartDef("wing_right_upper", GuidedMunition.PartKind.WING_RIGHT, 0.25F, 0.25F, 0.2, 0.66875, -0.27),
        new GuidedMunition.PartDef("wing_right_lower", GuidedMunition.PartKind.WING_RIGHT, 0.25F, 0.25F, 0.2, 0.26875, -0.27),
        new GuidedMunition.PartDef("wing_left_upper", GuidedMunition.PartKind.WING_LEFT, 0.25F, 0.25F, -0.2, 0.66875, -0.27),
        new GuidedMunition.PartDef("wing_left_lower", GuidedMunition.PartKind.WING_LEFT, 0.25F, 0.25F, -0.2, 0.26875, -0.27)
    );
    private static final double RAM = 0.4;
    private static final float BLOW = 1.4F;
    private static final double THROWN = 0.45;
    private static final double TOSS = Math.toRadians(65.0);
    private static final double HOLD = 0.35;
    @Nullable
    private Vec3 thrown;

    public YolkaEntity(EntityType<? extends YolkaEntity> type, Level level) {
        super(type, level);
    }

    public static Vec3 toss(Vec3 look) {
        double flat = Math.hypot(look.x, look.z);
        if (flat < 1.0E-4) {
            return new Vec3(0.0, 1.0, 0.0);
        } else {
            double pitch = Math.max(TOSS, Math.atan2(look.y, flat));
            return new Vec3(look.x / flat * Math.cos(pitch), Math.sin(pitch), look.z / flat * Math.cos(pitch));
        }
    }

    public void throwAt(Vec3 look, GuidedMunition target, UUID by) {
        this.thrown = toss(look);
        this.launch(List.of(), target.position(), this.spec().cruiseHeight(), by);
        this.lockOn(target.getId());
    }

    @Override
    protected String model() {
        return "yolka";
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
        return (Item)ModItems.YOLKA.get();
    }

    @Override
    protected double fuzeRange() {
        return 0.4;
    }

    @Override
    protected double fuzeRange(GuidedMunition target) {
        double reach = 0.0;

        for (PartEntity<?> part : target.getParts()) {
            if (part instanceof MunitionPart p) {
                reach = Math.max(reach, Math.hypot(p.def.right(), p.def.forward()) + p.def.width() / 2.0F);
            }
        }

        return 0.4 + Math.max(reach, (double)(target.getBbWidth() / 2.0F));
    }

    @Override
    public double frags() {
        return 0.0;
    }

    @Override
    protected float warhead() {
        return 1.4F;
    }

    @Override
    protected double linkHardness() {
        return 0.0;
    }

    @Override
    protected Vec3 launchDirection() {
        return this.thrown != null ? this.thrown : super.launchDirection();
    }

    @Override
    protected double launchSpeed() {
        return this.thrown != null ? 0.45 : super.launchSpeed();
    }

    @Override
    protected double launchPush(double push, int ticks) {
        return this.thrown != null ? push : super.launchPush(push, ticks);
    }

    @Override
    protected int launchGrace() {
        return this.thrown != null ? 6 : super.launchGrace();
    }

    @Override
    protected Vec3 launchAim(Vec3 planned, double k) {
        if (this.thrown == null) {
            return super.launchAim(planned, k);
        } else {
            Vec3 aim = this.pilotDirection();
            double s = Math.max(0.0, (k - 0.35) / 0.65);
            s = s * s * (3.0 - 2.0 * s);
            Vec3 v = this.thrown.scale(1.0 - s).add((aim != null ? aim : planned).scale(s));
            return v.lengthSqr() < 1.0E-6 ? planned : v.normalize();
        }
    }
}
