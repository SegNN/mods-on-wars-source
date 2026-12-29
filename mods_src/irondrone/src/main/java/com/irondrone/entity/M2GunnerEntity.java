package com.irondrone.entity;

import com.irondrone.mission.Squads;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class M2GunnerEntity extends DroneOperatorEntity {
    public static final FireRules.Category[] KINDS = new FireRules.Category[]{
        FireRules.Category.STRIKE, FireRules.Category.JET, FireRules.Category.RECON, FireRules.Category.CRUISE, FireRules.Category.AIR
    };
    private static final double LOOK_FOR = 16.0;
    private static final double GET_UP = 3.5;
    private static final int LOOK_EVERY = 20;
    public static final int AT_GUN = 5;

    public M2GunnerEntity(EntityType<? extends M2GunnerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public FireRules.Category[] kinds() {
        return KINDS;
    }

    @Override
    public boolean mobsOffered() {
        return true;
    }

    @Override
    public double reach() {
        return 450.0;
    }

    @Override
    public int unitKind() {
        return this.getVehicle() instanceof TechnicalEntity ? 5 : 4;
    }

    @Override
    public float mapHeading() {
        return this.getVehicle() instanceof TechnicalEntity t ? t.getYRot() : super.mapHeading();
    }

    @Override
    public String modeKey() {
        return "screen.irondrone.gunner.mode";
    }

    @Override
    protected ItemStack unit() {
        return new ItemStack((ItemLike)ModItems.M2_GUNNER.get());
    }

    @Override
    public String launches() {
        return "screen.irondrone.m2_gunner.weapon";
    }

    @Override
    protected int work() {
        if (this.getVehicle() instanceof TechnicalEntity) {
            this.getNavigation().stop();
            return this.flying() ? 1 : 0;
        } else {
            this.setBusy(false);
            if ((this.tickCount + this.getId()) % 20 == 0) {
                TechnicalEntity gun = this.freeGun();
                if (gun != null) {
                    if (this.distanceTo(gun) < 3.5) {
                        this.getNavigation().stop();
                        gun.man(this);
                    } else {
                        this.getNavigation().moveTo(gun, 1.0);
                    }
                }
            }

            return 0;
        }
    }

    @Nullable
    private TechnicalEntity freeGun() {
        TechnicalEntity best = null;
        double nearest = Double.MAX_VALUE;
        UUID mine = this.owner();

        for (TechnicalEntity t : this.level().getEntitiesOfClass(TechnicalEntity.class, this.getBoundingBox().inflate(16.0))) {
            UUID theirs = t.owner();
            if (t.gunFree() && !t.overturned() && (mine == null || theirs == null || Squads.allied(this.level().getServer(), mine, theirs))) {
                double d = this.distanceToSqr(t);
                if (d < nearest) {
                    nearest = d;
                    best = t;
                }
            }
        }

        return best;
    }

    public int getMaxHeadYRot() {
        return this.isPassenger() ? 0 : super.getMaxHeadYRot();
    }
}
