package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.Sirens;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SirenEntity extends Entity implements GeoEntity, Packable {
    public static final double LINK = 512.0;
    private static final int CHECK = 20;
    public static final int CLEAR_FOR = 240;
    private static final float MAX_HEALTH = 12.0F;
    private static final byte EVENT_BROKEN = 90;
    private static final EntityDataAccessor<Byte> DATA_ALERT = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_ON = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALL = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    public static final byte VOICE_EN = 0;
    public static final byte VOICE_RU = 1;
    public static final byte VOICES = 2;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float health = 12.0F;
    @Nullable
    private UUID owner;
    public static final double HALF_ACROSS = 0.44;
    public static final double HEIGHT = 1.13;
    public static final double HALF_DEEP = 0.5;

    public SirenEntity(EntityType<? extends SirenEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    public void setWall(boolean wall) {
        this.entityData.set(DATA_WALL, wall);
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_ALERT, (byte)0);
        builder.define(DATA_ON, true);
        builder.define(DATA_WALL, true);
    }

    protected AABB makeBoundingBox() {
        if (!this.onWall()) {
            return new AABB(this.getX() - 0.44, this.getY(), this.getZ() - 0.44, this.getX() + 0.44, this.getY() + 1.13, this.getZ() + 0.44);
        } else {
            double a = Math.toRadians(this.getYRot());
            double c = Math.abs(Math.cos(a));
            double s = Math.abs(Math.sin(a));
            double hx = c * 0.44 + s * 0.5;
            double hz = s * 0.44 + c * 0.5;
            return new AABB(this.getX() - hx, this.getY(), this.getZ() - hz, this.getX() + hx, this.getY() + 1.13, this.getZ() + hz);
        }
    }

    public void setYRot(float yRot) {
        super.setYRot(yRot);
        this.setBoundingBox(this.makeBoundingBox());
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_WALL.equals(key)) {
            this.setBoundingBox(this.makeBoundingBox());
        }
    }

    public boolean canBeCollidedWith() {
        return !this.isRemoved();
    }

    public SirenEntity.Alert alert() {
        SirenEntity.Alert[] all = SirenEntity.Alert.values();
        return all[Mth.clamp((Byte)this.entityData.get(DATA_ALERT), 0, all.length - 1)];
    }

    public boolean on() {
        return (Boolean)this.entityData.get(DATA_ON);
    }

    public boolean onWall() {
        return (Boolean)this.entityData.get(DATA_WALL);
    }

    public BlockPos support() {
        return this.onWall() ? this.blockPosition().relative(Direction.fromYRot(this.getYRot()).getOpposite()) : this.blockPosition().below();
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (this.tickCount % 20 == 0) {
                BlockPos support = this.support();
                Direction face = this.onWall() ? Direction.fromYRot(this.getYRot()) : Direction.UP;
                if (this.level().isLoaded(support) && !this.level().getBlockState(support).isFaceSturdy(this.level(), support, face)) {
                    this.spawnAtLocation(new ItemStack((ItemLike)ModItems.SIREN.get()));
                    this.discard();
                } else {
                    if (this.level() instanceof ServerLevel server) {
                        this.show(Sirens.get(server.getServer()).note(this, this.muted()).alert);
                    }
                }
            }
        }
    }

    private boolean muted() {
        return this.level().hasNeighborSignal(this.blockPosition()) || this.level().hasNeighborSignal(this.support());
    }

    void show(SirenEntity.Alert alert) {
        this.entityData.set(DATA_ALERT, (byte)alert.ordinal());
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            Sirens.get(server.getServer()).remove(this.getUUID());
        }
    }

    public static boolean missile(GuidedMunition m) {
        return m instanceof NeptuneMissileEntity || MunitionTypes.of(m).group() == MunitionTypes.Group.MISSILE;
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public void toggle(Player player) {
        boolean now = !this.on();
        this.entityData.set(DATA_ON, now);
        if (this.level() instanceof ServerLevel server) {
            Sirens.Siren s = Sirens.get(server.getServer()).note(this, this.muted());
            if (!now) {
                s.alert = SirenEntity.Alert.NONE;
                this.show(SirenEntity.Alert.NONE);
            }
        }

        player.displayClientMessage(Component.translatable(now ? "message.irondrone.siren.on" : "message.irondrone.siren.off"), true);
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved()) {
            if (source.getDirectEntity() instanceof Player player && source.getEntity() == player) {
                if (!player.getAbilities().instabuild) {
                    ItemStack item = new ItemStack((ItemLike)ModItems.SIREN.get());
                    if (!player.getInventory().add(item)) {
                        this.spawnAtLocation(item);
                    }
                }

                this.discard();
                return true;
            } else {
                this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount);
                if (this.health <= 0.0F) {
                    this.level().broadcastEntityEvent(this, (byte)90);
                    this.level()
                        .playSound(
                            null, this.getX(), this.getY() + 0.5, this.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.5F, 1.6F
                        );
                    this.discard();
                }

                return true;
            }
        } else {
            return false;
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 90) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 0.6, 0.0), 0.8F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void packUp() {
        this.spawnAtLocation(new ItemStack((ItemLike)ModItems.SIREN.get()));
        this.discard();
    }

    public ItemStack getPickResult() {
        return new ItemStack((ItemLike)ModItems.SIREN.get());
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 256.0 * getViewScale();
        return distance < range * range;
    }

    public Vec3 getDeltaMovement() {
        return Vec3.ZERO;
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("On", this.on());
        tag.putBoolean("Wall", this.onWall());
        tag.putFloat("Health", this.health);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_ON, !tag.contains("On") || tag.getBoolean("On"));
        this.entityData.set(DATA_WALL, !tag.contains("Wall") || tag.getBoolean("Wall"));
        this.health = tag.contains("Health") ? tag.getFloat("Health") : 12.0F;
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Alert {
        NONE,
        YELLOW,
        RED_MISSILE,
        RED_BALLISTIC,
        CLEAR,
        NUCLEAR,
        RADIATION,
        ARTILLERY,
        STREET_FIGHTS,
        CHEMICAL;
    }
}
