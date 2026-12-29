package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.JammerItem;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class JammerEntity extends Entity implements GeoEntity, Packable, Jamming.Jammer {
    private static final int WRECK_TICKS = 3600;
    private static final byte EVENT_BROKEN = 90;
    private static final EntityDataAccessor<Boolean> DATA_ON = SynchedEntityData.defineId(JammerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WRECK = SynchedEntityData.defineId(JammerEntity.class, EntityDataSerializers.BOOLEAN);
    public final JammerEntity.Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float health;
    private int wreckAge;
    @Nullable
    private UUID owner;

    public JammerEntity(EntityType<? extends JammerEntity> type, Level level, JammerEntity.Kind kind) {
        super(type, level);
        this.kind = kind;
        this.health = kind.maxHealth;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_ON, false);
        builder.define(DATA_WRECK, false);
    }

    public boolean on() {
        return (Boolean)this.entityData.get(DATA_ON);
    }

    public boolean isWreck() {
        return (Boolean)this.entityData.get(DATA_WRECK);
    }

    @Override
    public Level jamLevel() {
        return this.level();
    }

    @Override
    public Vec3 jamOrigin() {
        return this.position().add(0.0, this.kind.antennaUp, 0.0);
    }

    @Override
    public boolean jamming() {
        return this.on() && !this.isWreck() && !this.isRemoved();
    }

    @Override
    public double linkReach() {
        return this.kind.linkReach;
    }

    @Override
    public double gnssReach() {
        return this.kind.gnssReach;
    }

    @Nullable
    @Override
    public UUID jamOwner() {
        return this.isWreck() ? null : this.owner;
    }

    @Override
    public String jamKind() {
        return this.kind.model;
    }

    @Override
    public float jamYaw() {
        return this.getYRot();
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide) {
            Jamming.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            Jamming.remove(this);
        }
    }

    public void tick() {
        super.tick();
        if (!this.onGround()) {
            this.setDeltaMovement(0.0, Math.max(this.getDeltaMovement().y - 0.04, -1.0), 0.0);
            this.move(MoverType.SELF, this.getDeltaMovement());
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }

        if (!this.level().isClientSide) {
            if (this.isWreck() && ++this.wreckAge > 3600) {
                this.discard();
            }
        }
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public void toggle(Player player) {
        if (!this.isWreck()) {
            boolean now = !this.on();
            this.switchOn(now);
            player.displayClientMessage(
                Component.translatable(now ? "message.irondrone.jammer.on" : "message.irondrone.jammer.off", new Object[]{this.getType().getDescription()}),
                true
            );
        }
    }

    public void switchOn(boolean now) {
        if (!this.isWreck() && now != this.on()) {
            this.entityData.set(DATA_ON, now);
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved()) {
            if (source.getDirectEntity() instanceof Player player && source.getEntity() == player) {
                if (!this.isWreck() && !player.getAbilities().instabuild) {
                    ItemStack item = new ItemStack(this.kind.item());
                    if (!player.getInventory().add(item)) {
                        this.spawnAtLocation(item);
                    }
                }

                this.discard();
                return true;
            } else if (this.isWreck()) {
                return false;
            } else {
                this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount);
                if (this.health <= 0.0F) {
                    this.level().broadcastEntityEvent(this, (byte)90);
                    this.level()
                        .playSound(
                            null, this.getX(), this.getY() + 0.5, this.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.8F, 1.4F
                        );
                    if (this.kind.wreckModel) {
                        this.entityData.set(DATA_WRECK, true);
                        this.entityData.set(DATA_ON, false);
                    } else {
                        this.discard();
                    }
                }

                return true;
            }
        } else {
            return false;
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 90) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 0.5, 0.0), 1.5F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void packUp() {
        if (!this.isWreck()) {
            this.spawnAtLocation(new ItemStack(this.kind.item()));
        }

        this.discard();
    }

    public ItemStack getPickResult() {
        return new ItemStack(this.kind.item());
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 768.0 * getViewScale();
        return distance < range * range;
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("On", this.on());
        tag.putBoolean("Wreck", this.isWreck());
        tag.putFloat("Health", this.health);
        tag.putInt("WreckAge", this.wreckAge);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_ON, tag.getBoolean("On"));
        this.entityData.set(DATA_WRECK, tag.getBoolean("Wreck"));
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.kind.maxHealth;
        this.wreckAge = tag.getInt("WreckAge");
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        String a = "animation." + this.kind.model + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation destroy = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        controllers.add(new AnimationController(this, "main", 4, state -> {
            if (this.isWreck()) {
                return this.kind.wreckModel ? state.setAndContinue(destroy) : PlayState.STOP;
            } else {
                return this.on() ? PlayState.STOP : state.setAndContinue(idle);
            }
        }));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Kind {
        TRENCH("trench_jammer", 90.0, 0.0, 20.0F, 1.4, false),
        POLE21("pole21", 0.0, 650.0, 90.0F, 8.6, true);

        public final String model;
        public final double linkReach;
        public final double gnssReach;
        public final float maxHealth;
        public final double antennaUp;
        public final boolean wreckModel;

        private Kind(String model, double linkReach, double gnssReach, float maxHealth, double antennaUp, boolean wreckModel) {
            this.model = model;
            this.linkReach = linkReach;
            this.gnssReach = gnssReach;
            this.maxHealth = maxHealth;
            this.antennaUp = antennaUp;
            this.wreckModel = wreckModel;
        }

        public Item item() {
            return switch (this) {
                case TRENCH -> (JammerItem)ModItems.TRENCH_JAMMER.get();
                case POLE21 -> (JammerItem)ModItems.POLE21.get();
            };
        }
    }
}
