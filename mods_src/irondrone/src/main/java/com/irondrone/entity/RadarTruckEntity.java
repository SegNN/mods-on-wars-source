package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public class RadarTruckEntity extends ArmyTruckEntity {
    public static final Set<RadarTruckEntity> LOADED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    public static final double KASTA_RANGE = 7000.0;
    public static final double TRML_RANGE = 7000.0;
    public static final double S300_RANGE = 9000.0;
    public static final double PATRIOT_RANGE = 9000.0;
    public static final byte TRML = 0;
    public static final byte KASTA = 1;
    public static final byte S300 = 2;
    public static final byte PATRIOT = 3;
    private static final EntityDataAccessor<Byte> DATA_STANCE = SynchedEntityData.defineId(RadarTruckEntity.class, EntityDataSerializers.BYTE);
    private int stanceTicks;
    private float antenna;
    private float antennaO;
    static final float SCAN_RATE = 6.0F;

    public RadarTruckEntity(EntityType<? extends RadarTruckEntity> type, Level level, ArmyTruckEntity.Kind kind) {
        super(type, level, kind);
    }

    protected RadarTruckEntity(EntityType<? extends RadarTruckEntity> type, Level level, ArmyTruckEntity.Kind kind, int extraParts) {
        super(type, level, kind, extraParts);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STANCE, (byte)RadarTruckEntity.Stance.STOWED.ordinal());
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && !this.isWreck() && this.isRadar()) {
            LOADED.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            LOADED.remove(this);
        }
    }

    @Override
    protected void knockOut() {
        super.knockOut();
        LOADED.remove(this);
    }

    public RadarTruckEntity.Stance stance() {
        return RadarTruckEntity.Stance.values()[this.entityData.get(DATA_STANCE)];
    }

    private void setStance(RadarTruckEntity.Stance stance) {
        this.entityData.set(DATA_STANCE, (byte)stance.ordinal());
        this.stanceTicks = 0;
    }

    public boolean radarUp() {
        return this.stance() == RadarTruckEntity.Stance.UP && !this.isWreck();
    }

    public boolean isRadar() {
        return true;
    }

    public double range() {
        return this.kind == ArmyTruckEntity.Kind.KAMAZ_KASTA
            ? 7000.0
            : (this.kind == ArmyTruckEntity.Kind.S300_RADAR ? 9000.0 : (this.kind == ArmyTruckEntity.Kind.PATRIOT_RADAR ? 9000.0 : 7000.0));
    }

    public static String nameKey(byte type) {
        return switch (type) {
            case 1 -> "screen.irondrone.console.radar.kasta";
            case 2 -> "screen.irondrone.console.radar.s300";
            case 3 -> "screen.irondrone.console.radar.patriot";
            default -> "screen.irondrone.console.radar.trml";
        };
    }

    public byte type() {
        return (byte)(this.kind == ArmyTruckEntity.Kind.KAMAZ_KASTA
            ? 1
            : (this.kind == ArmyTruckEntity.Kind.S300_RADAR ? 2 : (this.kind == ArmyTruckEntity.Kind.PATRIOT_RADAR ? 3 : 0)));
    }

    public boolean sees(Entity e) {
        return this.radarUp()
            && e.level() == this.level()
            && Mth.square(e.getX() - this.getX()) + Mth.square(e.getZ() - this.getZ()) <= this.range() * this.range();
    }

    public boolean deploy(boolean up) {
        RadarTruckEntity.Stance s = this.stance();
        if (this.isWreck()) {
            return false;
        } else if (up && s == RadarTruckEntity.Stance.STOWED && Math.abs(this.speed()) < 0.01) {
            this.setStance(RadarTruckEntity.Stance.RAISING);
            return true;
        } else if (!up && s == RadarTruckEntity.Stance.UP) {
            this.setStance(RadarTruckEntity.Stance.RETURNING);
            return true;
        } else {
            return false;
        }
    }

    public void setRadarUp(boolean up) {
        this.setStance(up ? RadarTruckEntity.Stance.UP : RadarTruckEntity.Stance.STOWED);
    }

    public static List<RadarTruckEntity> of(Level level, Predicate<UUID> theirs) {
        List<RadarTruckEntity> radars = new ArrayList<>();

        for (RadarTruckEntity r : List.copyOf(LOADED)) {
            if (!r.isRemoved() && !r.isWreck() && r.level() == level && (r.owner() == null || theirs.test(r.owner()))) {
                radars.add(r);
            }
        }

        return radars;
    }

    public static boolean seen(List<RadarTruckEntity> radars, Entity e) {
        for (RadarTruckEntity r : radars) {
            if (r.sees(e)) {
                return true;
            }
        }

        return false;
    }

    protected int foldTicks() {
        return this.kind == ArmyTruckEntity.Kind.KAMAZ_KASTA ? 164 : 72;
    }

    protected float spinRate() {
        return this.kind == ArmyTruckEntity.Kind.KAMAZ_KASTA
            ? 3.0F
            : (this.kind == ArmyTruckEntity.Kind.S300_RADAR ? 1.2F : (this.kind == ArmyTruckEntity.Kind.PATRIOT_RADAR ? 0.0F : 4.5F));
    }

    public float antennaYaw(float partialTick) {
        return Mth.lerp(partialTick, this.antennaO, this.antenna);
    }

    public boolean fixedArray() {
        return this.spinRate() == 0.0F;
    }

    public float beamYaw(float partialTick) {
        return !this.fixedArray() ? this.antennaYaw(partialTick) : this.antennaYaw(partialTick) + (this.tickCount + partialTick) * 6.0F % 360.0F;
    }

    public int beamTurn(float partialTick) {
        return 1;
    }

    public float beamSector() {
        return 180.0F;
    }

    @Override
    public void tick() {
        super.tick();
        this.antennaO = this.antenna;
        RadarTruckEntity.Stance s = this.stance();
        if (s == RadarTruckEntity.Stance.UP) {
            this.antenna = this.antenna + this.spinRate();
        } else if (s == RadarTruckEntity.Stance.RETURNING) {
            this.antenna = Mth.approach(this.antenna, this.antenna > 180.0F ? 360.0F : 0.0F, this.spinRate());
        }

        if (this.antenna >= 360.0F) {
            this.antenna -= 360.0F;
            this.antennaO -= 360.0F;
        }

        this.stanceTicks++;
        if (!this.level().isClientSide && !this.isWreck()) {
            switch (s) {
                case RAISING:
                    if (this.stanceTicks >= this.foldTicks()) {
                        this.setStance(RadarTruckEntity.Stance.UP);
                    }
                case UP:
                default:
                    break;
                case RETURNING:
                    if (this.antenna == 0.0F) {
                        this.setStance(RadarTruckEntity.Stance.LOWERING);
                    }
                    break;
                case LOWERING:
                    if (this.stanceTicks >= this.foldTicks()) {
                        this.setStance(RadarTruckEntity.Stance.STOWED);
                    }
            }
        }
    }

    @Override
    public boolean netBack() {
        return this.stance() != RadarTruckEntity.Stance.STOWED;
    }

    @Override
    protected boolean canDrive() {
        return super.canDrive() && this.stance() == RadarTruckEntity.Stance.STOWED;
    }

    public boolean canDriveNow() {
        return this.canDrive();
    }

    @Nullable
    @Override
    protected Component whyNotDriving() {
        return (Component)(this.stance() != RadarTruckEntity.Stance.STOWED
            ? Component.translatable("message.irondrone.radar.fold_first", new Object[]{Component.keybind("key.irondrone.jacks")})
            : super.whyNotDriving());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        RadarTruckEntity.Stance s = this.stance();
        tag.putBoolean("RadarUp", s == RadarTruckEntity.Stance.RAISING || s == RadarTruckEntity.Stance.UP || s == RadarTruckEntity.Stance.RETURNING);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setRadarUp(tag.getBoolean("RadarUp"));
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController(this, "radar", 0, state -> {
            RawAnimation a = this.isWreck() ? null : this.stanceAnimation(this.stance());
            return a == null ? PlayState.STOP : state.setAndContinue(a);
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
    }

    @Nullable
    protected RawAnimation stanceAnimation(RadarTruckEntity.Stance stance) {
        return switch (stance) {
            case STOWED -> RawAnimation.begin().thenPlayAndHold(this.anim("radar_stowed"));
            case RAISING -> RawAnimation.begin().thenPlayAndHold(this.anim("radar_raise"));
            default -> null;
            case LOWERING -> RawAnimation.begin().thenPlayAndHold(this.anim("radar_lower"));
        };
    }

    public static enum Stance {
        STOWED,
        RAISING,
        UP,
        RETURNING,
        LOWERING;
    }
}
