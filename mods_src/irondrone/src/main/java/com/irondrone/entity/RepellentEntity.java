package com.irondrone.entity;

import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

public class RepellentEntity extends RadarTruckEntity implements Jamming.Jammer {
    public static final double LINK_REACH = 450.0;
    public static final double GNSS_REACH = 350.0;
    private static final double MAST_UP = 3.625;
    private static final double MAST_FORWARD = 2.75;

    public RepellentEntity(EntityType<? extends RepellentEntity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.REPELLENT);
    }

    @Override
    public boolean isRadar() {
        return false;
    }

    @Override
    protected int foldTicks() {
        return 112;
    }

    @Override
    protected float spinRate() {
        return 0.0F;
    }

    @Nullable
    @Override
    protected RawAnimation stanceAnimation(RadarTruckEntity.Stance stance) {
        return switch (stance) {
            case RAISING -> RawAnimation.begin().thenPlayAndHold(this.anim("deploy"));
            case UP, RETURNING -> RawAnimation.begin().thenLoop(this.anim("deployed"));
            case LOWERING -> RawAnimation.begin().thenPlayAndHold(this.anim("stow"));
            case STOWED -> null;
        };
    }

    @Override
    public Level jamLevel() {
        return this.level();
    }

    @Override
    public Vec3 jamOrigin() {
        return this.onHullPoint(0.0, 3.625, 2.75);
    }

    @Override
    public boolean jamming() {
        return this.radarUp() && !this.isRemoved();
    }

    @Override
    public double linkReach() {
        return 450.0;
    }

    @Override
    public double gnssReach() {
        return 350.0;
    }

    @Nullable
    @Override
    public UUID jamOwner() {
        return this.isWreck() ? null : this.owner();
    }

    @Override
    public String jamKind() {
        return "repellent";
    }

    @Override
    public float jamYaw() {
        return this.getYRot();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide) {
            Jamming.add(this);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            Jamming.remove(this);
        }
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), 8.5);
    }
}
