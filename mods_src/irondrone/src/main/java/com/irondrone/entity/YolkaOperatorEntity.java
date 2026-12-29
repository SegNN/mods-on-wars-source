package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.ManpadsItem;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class YolkaOperatorEntity extends DroneOperatorEntity {
    private static final EntityDataAccessor<Byte> DATA_HOLD = SynchedEntityData.defineId(YolkaOperatorEntity.class, EntityDataSerializers.BYTE);
    public static final byte LOADED = 0;
    public static final byte RAISED = 1;
    public static final byte EMPTY = 2;
    public static final int RAISE_TICKS = 6;
    private static final int AIM_TICKS = 46;
    private static final int RELOAD_TICKS = 80;
    private static final int LOST_TICKS = 10;
    private static final double RANGE = ManpadsItem.Kind.YOLKA.range;
    private static final double TOO_NEAR = 12.0;
    private int targetId = -1;
    private int aim;
    private int lost;
    private int reload;
    private float raise;
    private float raiseO;
    private float kick;
    private float kickO;
    private byte holdWas;

    public YolkaOperatorEntity(EntityType<? extends YolkaOperatorEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HOLD, (byte)0);
    }

    public byte hold() {
        return (Byte)this.entityData.get(DATA_HOLD);
    }

    private void setHold(byte hold) {
        this.entityData.set(DATA_HOLD, hold);
    }

    @Override
    protected ItemStack unit() {
        return new ItemStack((ItemLike)ModItems.YOLKA_OPERATOR.get());
    }

    @Override
    public String launches() {
        return "entity.irondrone.yolka";
    }

    @Override
    public int unitKind() {
        return 1;
    }

    @Override
    protected int work() {
        if (this.hold() == 2) {
            if (--this.reload <= 0) {
                this.setHold((byte)0);
            }

            return 0;
        } else if (this.mode() == Strela10Entity.Mode.OFF) {
            this.lower();
            return 0;
        } else {
            GuidedMunition target = this.targetId >= 0 && GuidedMunition.entity(this.level(), this.targetId) instanceof GuidedMunition m && this.fits(m)
                ? m
                : null;
            if (this.targetId >= 0 && target == null) {
                if (++this.lost > 10) {
                    this.lower();
                }

                return 0;
            } else {
                this.lost = 0;
                if (target == null) {
                    if ((this.tickCount + this.getId()) % 10 == 0) {
                        target = this.nearestSeen();
                        if (target != null) {
                            this.targetId = target.getId();
                            this.aim = 0;
                            this.setHold((byte)1);
                        }
                    }

                    if (target == null) {
                        return 0;
                    }
                }

                this.getLookControl().setLookAt(target, 30.0F, 80.0F);
                this.face(this.yawTo(target));
                if (++this.aim >= 46) {
                    this.send(target);
                }

                return 0;
            }
        }
    }

    private void lower() {
        this.targetId = -1;
        this.aim = this.lost = 0;
        if (this.hold() == 1) {
            this.setHold((byte)0);
        }
    }

    private boolean fits(GuidedMunition m) {
        if (!m.isRemoved() && m.isFlying() && this.wanted(m) && MunitionTypes.of(m).group() != MunitionTypes.Group.MISSILE) {
            double d = m.distanceToSqr(this.getEyePosition());
            return d < RANGE * RANGE && d > 144.0 && this.sees(m);
        } else {
            return false;
        }
    }

    private boolean sees(GuidedMunition m) {
        return Ballistics.seesLoaded(this.level(), this.getEyePosition(), m.getBoundingBox().getCenter(), this);
    }

    @Nullable
    private GuidedMunition nearestSeen() {
        GuidedMunition best = null;
        double nearest = Double.MAX_VALUE;
        Set<Integer> taken = P1SunEntity.taken(this.level(), -1);

        for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
            double d = m.distanceToSqr(this);
            if (d < nearest && !taken.contains(m.getId()) && this.fits(m)) {
                nearest = d;
                best = m;
            }
        }

        return best;
    }

    private void send(GuidedMunition target) {
        this.lower();
        if (this.level() instanceof ServerLevel server) {
            YolkaEntity yolka = (YolkaEntity)((EntityType)ModEntities.YOLKA.get()).create(server);
            if (yolka != null) {
                Vec3 at = this.held(YolkaOperatorPose.MID);
                Vec3 look = target.getBoundingBox().getCenter().subtract(at).normalize();
                Vec3 toss = YolkaEntity.toss(look);
                yolka.moveTo(at.x, at.y - yolka.spec().centerY(), at.z, this.yBodyRot, (float)(-Math.toDegrees(Math.asin(toss.y))));
                server.addFreshEntity(yolka);
                yolka.throwAt(look, target, this.owner());
                yolka.only(this.targets());
                this.setHold((byte)2);
                this.reload = 80;
                server.playSound(null, at.x, at.y, at.z, (SoundEvent)SoundEvents.TRIDENT_THROW.value(), SoundSource.NEUTRAL, 1.0F, 1.3F);
            }
        }
    }

    private Vec3 held(float[] p) {
        float s = 1.0F;
        float[] mount = YolkaOperatorPose.MOUNT;
        float[] at = YolkaOperatorPose.UP_AT;
        Vector3f v = new Vector3f(-(p[0] - mount[0]) * s, -(p[1] - mount[1]) * s, (p[2] - mount[2]) * s);
        new Quaternionf().rotationZYX(0.0F, 0.0F, -0.6632F).transform(v);
        v.add(at[0], at[1], at[2]).div(16.0F);
        Vector3f local = new Vector3f(-v.x, 1.501F - v.y, v.z);
        new Quaternionf().rotationY((180.0F - this.yBodyRot) * (float) (Math.PI / 180.0)).transform(local);
        return this.position().add(local.x, local.y, local.z);
    }

    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            byte hold = this.hold();
            this.raiseO = this.raise;
            this.kickO = this.kick;
            this.kick *= 0.72F;
            if (hold == 2 && this.holdWas != 2) {
                this.kick = 1.0F;
            }

            if (hold == 1 && this.holdWas != 1) {
                ClientHooks.yolkaSpin(this, () -> this.hold() == 1);
            }

            this.holdWas = hold;
            this.raise = Mth.approach(this.raise, hold != 1 && (hold != 2 || !(this.kick > 0.08F)) ? 0.0F : 1.0F, 0.16666667F);
        }
    }

    public float raised(float partialTick) {
        float t = Mth.lerp(partialTick, this.raiseO, this.raise);
        return t * t * (3.0F - 2.0F * t);
    }

    public float kick(float partialTick) {
        return Mth.lerp(partialTick, this.kickO, this.kick);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.hold() == 2) {
            tag.putInt("Reload", this.reload);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.reload = tag.getInt("Reload");
        this.setHold((byte)(this.reload > 0 ? 2 : 0));
    }
}
