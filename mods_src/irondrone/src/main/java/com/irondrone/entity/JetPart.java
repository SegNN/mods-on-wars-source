package com.irondrone.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public class JetPart extends PartEntity<Su24mEntity> {
    public final Vec3 at;
    private final Vec3 half;
    private final int wing;
    private final EntityDimensions size;
    private final boolean solid;
    @Nullable
    private AABB box;

    public JetPart(Su24mEntity parent, Su24mEntity.PartBox b) {
        super(parent);
        this.at = b.at();
        this.half = new Vec3(b.width() / 2.0, b.height() / 2.0, b.depth() / 2.0);
        this.wing = b.wing();
        this.solid = b.solid();
        this.size = EntityDimensions.scalable(Math.max(b.width(), b.depth()), b.height());
        this.refreshDimensions();
    }

    void place() {
        Su24mEntity jet = (Su24mEntity)this.getParent();
        if (this.gone()) {
            this.box = new AABB(jet.getX(), jet.getY(), jet.getZ(), jet.getX(), jet.getY(), jet.getZ());
            this.setOldPosAndRot();
            this.setPos(jet.getX(), jet.getY(), jet.getZ());
        } else {
            Vec3 c = this.at;
            double cos = 1.0;
            double sin = 0.0;
            Vec3 pivot = Vec3.ZERO;
            boolean swings = this.wing != 0 && jet.airframe().swingWings();
            if (swings) {
                double a = -this.wing * jet.wingSweep();
                cos = Math.cos(a);
                sin = Math.sin(a);
                pivot = new Vec3(this.wing * Su24mEntity.WING_PIVOT.x, Su24mEntity.WING_PIVOT.y, Su24mEntity.WING_PIVOT.z);
            }

            double x0 = Double.MAX_VALUE;
            double y0 = Double.MAX_VALUE;
            double z0 = Double.MAX_VALUE;
            double x1 = -Double.MAX_VALUE;
            double y1 = -Double.MAX_VALUE;
            double z1 = -Double.MAX_VALUE;

            for (int k = 0; k < 8; k++) {
                double x = c.x + ((k & 1) == 0 ? -this.half.x : this.half.x);
                double y = c.y + ((k & 2) == 0 ? -this.half.y : this.half.y);
                double z = c.z + ((k & 4) == 0 ? -this.half.z : this.half.z);
                if (swings) {
                    double dx = x - pivot.x;
                    double dz = z - pivot.z;
                    x = pivot.x + dx * cos - dz * sin;
                    z = pivot.z + dx * sin + dz * cos;
                }

                Vec3 w = jet.toWorld(new Vec3(x, y, z));
                x0 = Math.min(x0, w.x);
                y0 = Math.min(y0, w.y);
                z0 = Math.min(z0, w.z);
                x1 = Math.max(x1, w.x);
                y1 = Math.max(y1, w.y);
                z1 = Math.max(z1, w.z);
            }

            this.box = new AABB(x0, y0, z0, x1, y1, z1);
            this.setOldPosAndRot();
            this.setPos((x0 + x1) / 2.0, y0, (z0 + z1) / 2.0);
        }
    }

    public int wing() {
        return this.wing;
    }

    public boolean gone() {
        return this.wing != 0 && ((Su24mEntity)this.getParent()).wingLost(this.wing) || ((Su24mEntity)this.getParent()).isWreck();
    }

    protected AABB makeBoundingBox() {
        return this.box != null ? this.box : super.makeBoundingBox();
    }

    protected void defineSynchedData(Builder builder) {
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public boolean isPickable() {
        return !((Su24mEntity)this.getParent()).isRemoved() && !this.gone();
    }

    public boolean canBeCollidedWith() {
        return this.solid && !((Su24mEntity)this.getParent()).isRemoved() && !((Su24mEntity)this.getParent()).flying() && !this.gone();
    }

    public boolean hurt(DamageSource source, float amount) {
        return !this.gone() && !this.isInvulnerableTo(source) && ((Su24mEntity)this.getParent()).hurt(source, amount);
    }

    @Nullable
    public ItemStack getPickResult() {
        return ((Su24mEntity)this.getParent()).getPickResult();
    }

    public boolean is(Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    public boolean shouldBeSaved() {
        return false;
    }
}
