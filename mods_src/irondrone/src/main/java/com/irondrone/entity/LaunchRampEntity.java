package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LaunchRampEntity extends Entity implements GeoEntity, Packable, LaunchRail {
    public static final LaunchRampEntity.Kind FIELD = new LaunchRampEntity.Kind("launch_ramp", 9.0, 56.0, 16.0, 20.0, -56.0, 15.0F, 9, 30.0F, false);
    public static final LaunchRampEntity.Kind LIGHT = new LaunchRampEntity.Kind("light_ramp", 8.0, 22.0, 13.0, 6.0, -28.0, 18.0F, 7, 16.0F, true);
    public static final byte EVENT_LAUNCH = 90;
    private final LaunchRampEntity.Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int stroke = -1;
    private float health;
    private boolean launchShown;
    private boolean launchRestart;

    public LaunchRampEntity(EntityType<? extends LaunchRampEntity> type, Level level) {
        this(type, level, FIELD);
    }

    public LaunchRampEntity(EntityType<? extends LaunchRampEntity> type, Level level, LaunchRampEntity.Kind kind) {
        super(type, level);
        this.kind = kind;
        this.health = kind.health();
    }

    public LaunchRampEntity.Kind kind() {
        return this.kind;
    }

    protected void defineSynchedData(Builder builder) {
    }

    private double belly(MunitionTypes type) {
        return switch (type) {
            case GERAN5 -> 3.5;
            case FP1, FP2 -> 5.0;
            case FP5 -> 7.0;
            case BANDEROL -> 4.5;
            case HORNET -> 1.5;
            case LANCET -> this.kind.light() ? 1.25 : 3.0;
            default -> 3.0;
        };
    }

    private double restZ(MunitionTypes type) {
        return type == MunitionTypes.FP5 ? this.kind.restZ() - 40.0 : this.kind.restZ();
    }

    private Vec3 onRail(double y, double z) {
        double t = this.kind.pitch() * (float) (Math.PI / 180.0);
        double dy = y - this.kind.hingeY();
        double dz = z - this.kind.hingeZ();
        double up = this.kind.hingeY() + dy * Math.cos(t) - dz * Math.sin(t);
        double back = this.kind.hingeZ() + dy * Math.sin(t) + dz * Math.cos(t);
        return this.forward().scale(-back / 16.0).add(0.0, up / 16.0, 0.0);
    }

    private Vec3 forward() {
        float yaw = this.getYRot() * (float) (Math.PI / 180.0);
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    private double thrown(double rest) {
        if (this.stroke < 0) {
            return 0.0;
        } else {
            double run = rest - this.kind.endZ();
            double t = this.stroke / (this.kind.strokeTicks() - 0.6);
            return Math.min(run, run * t * t);
        }
    }

    private Vec3 seat(GuidedMunition m) {
        MunitionTypes type = MunitionTypes.of(m);
        double rest = this.restZ(type);
        return this.position().add(this.onRail(this.kind.seatY() + this.belly(type), rest - this.thrown(rest))).subtract(0.0, m.spec().centerY(), 0.0);
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (passenger instanceof GuidedMunition m) {
            Vec3 at = this.seat(m);
            callback.accept(passenger, at.x, at.y, at.z);
            passenger.setYRot(this.getYRot());
            passenger.setXRot(-this.kind.pitch());
        } else {
            super.positionRider(passenger, callback);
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

        if (this.stroke >= 0) {
            this.stroke++;
        }

        if (this.stroke >= this.kind.strokeTicks()) {
            if (this.level().isClientSide) {
                this.stroke = this.getFirstPassenger() instanceof GuidedMunition ? this.kind.strokeTicks() : -1;
            } else {
                if (this.getFirstPassenger() instanceof GuidedMunition m) {
                    double t = this.kind.pitch() * (float) (Math.PI / 180.0);
                    Vec3 at = this.seat(m);
                    m.leaveRail(at, this.forward().scale(Math.cos(t)).add(0.0, Math.sin(t), 0.0), this);
                }

                this.stroke = -1;
            }
        }
    }

    @Override
    public void fire(GuidedMunition munition) {
        if (this.stroke < 0 && munition.getVehicle() == this) {
            this.stroke = 0;
            this.level().broadcastEntityEvent(this, (byte)90);
            this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.5F, 0.6F);
        }
    }

    public void handleEntityEvent(byte id) {
        if (id == 90) {
            this.stroke = 0;
            this.launchShown = true;
            this.launchRestart = true;
        } else {
            super.handleEntityEvent(id);
        }
    }

    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof GuidedMunition m && this.kind.takes(MunitionTypes.of(m)) && this.getPassengers().isEmpty();
    }

    @Override
    public boolean hasRoom() {
        return !this.isRemoved() && this.getPassengers().isEmpty() && this.stroke < 0;
    }

    @Override
    public boolean loadNew(MunitionTypes type) {
        if (this.hasRoom() && this.kind.takes(type)) {
            GuidedMunition m = (GuidedMunition)type.entity().create(this.level());
            if (m == null) {
                return false;
            } else {
                m.moveTo(this.getX(), this.getY() + 1.0, this.getZ(), this.getYRot(), -this.kind.pitch());
                this.level().addFreshEntity(m);
                if (!m.startRiding(this)) {
                    m.discard();
                    return false;
                } else {
                    this.level()
                        .playSound(
                            null,
                            this.getX(),
                            this.getY() + 1.0,
                            this.getZ(),
                            (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(),
                            SoundSource.NEUTRAL,
                            1.0F,
                            0.8F
                        );
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public void load(Player player, ItemStack stack) {
        MunitionTypes type = MunitionTypes.ofItem(stack);
        if (type == null || !this.kind.takes(type)) {
            player.displayClientMessage(
                Component.translatable("message.irondrone." + (this.kind.light() ? "light_ramp" : "ramp") + ".wrong_drone").withStyle(ChatFormatting.RED), true
            );
        } else if (!this.hasRoom()) {
            player.displayClientMessage(Component.translatable("message.irondrone.ramp.full"), true);
        } else if (this.loadNew(type)) {
            stack.consume(1, player);
        }
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved()) {
            if (source.getDirectEntity() instanceof Player player && source.getEntity() == player) {
                if (player.getAbilities().instabuild) {
                    this.getPassengers().forEach(Entity::discard);
                    this.discard();
                } else {
                    this.packUp();
                }

                return true;
            } else {
                this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount);
                if (this.health <= 0.0F) {
                    if (this.getFirstPassenger() instanceof GuidedMunition m) {
                        m.detonate();
                    }

                    this.level()
                        .playSound(
                            null, this.getX(), this.getY() + 0.5, this.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.8F, 1.4F
                        );
                    this.discard();
                }

                return true;
            }
        } else {
            return false;
        }
    }

    @Override
    public void packUp() {
        for (Entity e : this.getPassengers()) {
            if (e instanceof GuidedMunition m) {
                this.spawnAtLocation(m.getPickResult());
                m.discard();
            }
        }

        this.spawnAtLocation(this.getPickResult());
        this.discard();
    }

    public ItemStack getPickResult() {
        return new ItemStack((ItemLike)(this.kind.light() ? ModItems.LIGHT_RAMP : ModItems.LAUNCH_RAMP).get());
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(5.0, 2.0, 5.0);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 256.0 * getViewScale();
        return distance < range * range;
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Health", this.health);
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.kind.health();
    }

    public void registerControllers(ControllerRegistrar controllers) {
        RawAnimation launch = RawAnimation.begin().thenPlayAndHold("animation." + this.kind.id() + ".launch");
        controllers.add(new AnimationController(this, "launch", 0, state -> {
            if (!this.launchShown) {
                return PlayState.STOP;
            } else {
                if (this.launchRestart) {
                    this.launchRestart = false;
                    state.getController().forceAnimationReset();
                }

                return state.setAndContinue(launch);
            }
        }));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public record Kind(
        String id, double hingeY, double hingeZ, double seatY, double restZ, double endZ, float pitch, int strokeTicks, float health, boolean light
    ) {
        public boolean takes(MunitionTypes type) {
            return this.light ? type == MunitionTypes.HORNET || type == MunitionTypes.LANCET : LaunchRail.fitsRamp(type);
        }
    }
}
