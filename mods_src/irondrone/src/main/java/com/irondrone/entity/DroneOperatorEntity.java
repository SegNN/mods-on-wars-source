package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.Squads;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DroneOperatorEntity extends PathfinderMob {
    private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(DroneOperatorEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_TARGETS = SynchedEntityData.defineId(DroneOperatorEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(
        DroneOperatorEntity.class, EntityDataSerializers.OPTIONAL_UUID
    );
    private static final EntityDataAccessor<Boolean> DATA_FLYING = SynchedEntityData.defineId(DroneOperatorEntity.class, EntityDataSerializers.BOOLEAN);
    public static final FireRules.Category[] KINDS = new FireRules.Category[]{FireRules.Category.STRIKE, FireRules.Category.JET, FireRules.Category.RECON};
    public static final int EVERY_KIND = Arrays.stream(KINDS).mapToInt(k -> 1 << k.ordinal()).sum();
    public static final double REACH = 8.0;
    public static final double RADIUS = 600.0;
    protected static final int WATCH_EVERY = 10;
    private static final int RELOAD_TICKS = 100;
    private static final int PREP_TICKS = 70;
    private static final double SET_DOWN = 1.2;
    private int droneId = -1;
    @Nullable
    private UUID flown;
    private int flownWait;
    private static final int FLOWN_WAIT = 200;
    private static final int SITE_EVERY = 20;
    private int reload;
    @Nullable
    private UUID placed;
    private int prep;
    public static final int MOBS = 128;

    public DroneOperatorEntity(EntityType<? extends DroneOperatorEntity> type, Level level) {
        super(type, level);
    }

    public static Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MODE, (byte)Strela10Entity.Mode.HOSTILE.ordinal());
        builder.define(DATA_TARGETS, (byte)this.everyKind());
        builder.define(DATA_OWNER, Optional.empty());
        builder.define(DATA_FLYING, false);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public Strela10Entity.Mode mode() {
        return Strela10Entity.Mode.values()[Mth.clamp((Byte)this.entityData.get(DATA_MODE), 0, 2)];
    }

    public boolean flying() {
        return (Boolean)this.entityData.get(DATA_FLYING);
    }

    public int targets() {
        return (Byte)this.entityData.get(DATA_TARGETS) & this.everyKind();
    }

    public FireRules.Category[] kinds() {
        return KINDS;
    }

    public final int everyKind() {
        int bits = this.mobsOffered() ? 128 : 0;

        for (FireRules.Category k : this.kinds()) {
            bits |= 1 << k.ordinal();
        }

        return bits;
    }

    public boolean mobsOffered() {
        return false;
    }

    public boolean takesMobs() {
        return (this.targets() & 128) != 0;
    }

    public double reach() {
        return 600.0;
    }

    public int unitKind() {
        return 0;
    }

    public float mapHeading() {
        return this.yHeadRot;
    }

    public static String unitKey(int unit) {
        return switch (unit) {
            case 1 -> "entity.irondrone.yolka_operator";
            case 2 -> "entity.irondrone.igla_gunner";
            case 3 -> "entity.irondrone.stinger_gunner";
            case 4, 5 -> "entity.irondrone.m2_gunner";
            default -> "entity.irondrone.drone_operator";
        };
    }

    public String modeKey() {
        return "screen.irondrone.operator.mode";
    }

    protected void setBusy(boolean busy) {
        if (this.flying() != busy) {
            this.entityData.set(DATA_FLYING, busy);
        }
    }

    public boolean engages(FireRules.Category kind) {
        return (this.targets() >> kind.ordinal() & 1) != 0;
    }

    @Nullable
    public UUID owner() {
        return (UUID)((Optional)this.entityData.get(DATA_OWNER)).orElse(null);
    }

    public void setOwner(@Nullable UUID owner) {
        this.entityData.set(DATA_OWNER, Optional.ofNullable(owner));
    }

    public boolean commandedBy(Player player) {
        UUID owner = this.owner();
        return owner == null || Squads.allied(this.level().getServer(), owner, player.getUUID());
    }

    public void order(int mode, int targets) {
        this.entityData.set(DATA_MODE, (byte)Mth.clamp(mode, 0, 2));
        this.entityData.set(DATA_TARGETS, (byte)(targets & this.everyKind()));
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        int aloft = this.work();
        if ((this.tickCount + this.getId()) % 20 == 0 && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer())
                .update(this, (byte)26, aloft, this.owner(), (float)this.reach(), this.mode().ordinal(), this.mapHeading(), this.unitKind());
        }
    }

    protected int work() {
        if (this.reload > 0) {
            this.reload--;
        }

        P1SunEntity drone = this.drone();
        if (drone != null) {
            drone.only(this.targets());
        }

        P1SunEntity stood = drone == null ? this.stood() : null;
        if (stood != null && this.prep > 0) {
            this.prep--;
        }

        if (this.mode() != Strela10Entity.Mode.OFF && (this.tickCount + this.getId()) % 10 == 0) {
            if (drone != null) {
                if (drone.lockedId() < 0) {
                    GuidedMunition next = this.nearest(drone.position(), 600.0);
                    if (next != null) {
                        drone.lockOn(next.getId());
                    }
                }
            } else if (stood != null) {
                GuidedMunition target = this.prep > 0 ? null : this.nearest(this.getEyePosition(), 600.0);
                if (target != null) {
                    drone = this.send(stood, target);
                    stood = null;
                }
            } else if (this.reload == 0 && this.flown == null) {
                GuidedMunition target = this.nearest(this.getEyePosition(), 600.0);
                if (target != null) {
                    stood = this.setDown(target);
                }
            }
        }

        if (drone != null || stood != null) {
            this.getLookControl().setLookAt(drone != null ? drone : stood, 30.0F, 80.0F);
        }

        if (this.flying() != (drone != null)) {
            this.entityData.set(DATA_FLYING, drone != null);
        }

        return drone != null ? 1 : 0;
    }

    protected ItemStack unit() {
        return new ItemStack((ItemLike)ModItems.DRONE_OPERATOR.get());
    }

    public String launches() {
        return "entity.irondrone.p1_sun";
    }

    @Nullable
    private P1SunEntity stood() {
        if (!(this.placed != null && this.level() instanceof ServerLevel level)) {
            return null;
        } else if (level.getEntity(this.placed) instanceof P1SunEntity d && !d.isRemoved() && d.isIdle() && d.distanceToSqr(this) < 16.0) {
            return d;
        } else {
            this.placed = null;
            return null;
        }
    }

    @Nullable
    private P1SunEntity drone() {
        if (this.droneId < 0 && this.flown != null && this.level() instanceof ServerLevel level) {
            P1SunEntity up = level.getEntity(this.flown) instanceof P1SunEntity d ? d : null;

            for (GuidedMunition m : GuidedMunition.TRACKED) {
                if (up == null && m instanceof P1SunEntity dx && dx.getUUID().equals(this.flown) && !dx.isRemoved()) {
                    up = dx;
                }
            }

            if (up != null) {
                this.droneId = up.getId();
            } else if (++this.flownWait < 200) {
                return null;
            }
        }

        if (this.droneId < 0) {
            this.flown = null;
            return null;
        } else if (GuidedMunition.entity(this.level(), this.droneId) instanceof P1SunEntity d
            && !d.isRemoved()
            && d.getState() != GuidedMunition.State.DETONATED) {
            return d;
        } else {
            this.droneId = -1;
            this.flown = null;
            this.reload = 100;
            return null;
        }
    }

    @Nullable
    protected GuidedMunition nearest(Vec3 from, double within) {
        GuidedMunition best = null;
        double nearest = within * within;
        Set<Integer> taken = P1SunEntity.taken(this.level(), this.droneId);

        for (GuidedMunition m : GuidedMunition.airborne(this.level())) {
            double d = m.distanceToSqr(from);
            if (d < nearest && !taken.contains(m.getId()) && this.wanted(m)) {
                nearest = d;
                best = m;
            }
        }

        return best;
    }

    protected boolean wanted(GuidedMunition m) {
        return !(m instanceof P1SunEntity)
            && !m.isPassenger()
            && !m.cruiseMissile()
            && this.engages(FireRules.Category.of(MunitionTypes.of(m)))
            && (this.mode() == Strela10Entity.Mode.ALL || !Squads.allied(this.level().getServer(), this.owner(), m.ownerId()));
    }

    @Nullable
    private P1SunEntity setDown(GuidedMunition target) {
        if (this.level() instanceof ServerLevel level) {
            P1SunEntity drone = (P1SunEntity)((EntityType)ModEntities.P1_SUN.get()).create(level);
            if (drone == null) {
                return null;
            } else {
                float yaw = this.yawTo(target);
                double dx = -Mth.sin(yaw * (float) (Math.PI / 180.0));
                double dz = Mth.cos(yaw * (float) (Math.PI / 180.0));
                drone.moveTo(this.getX() + dx * 1.2, this.getY(), this.getZ() + dz * 1.2, yaw, 0.0F);
                if (!level.noCollision(drone)) {
                    drone.moveTo(this.getX(), this.getY(), this.getZ(), yaw, 0.0F);
                }

                level.addFreshEntity(drone);
                this.placed = drone.getUUID();
                this.prep = 70;
                this.face(yaw);
                return drone;
            }
        } else {
            return null;
        }
    }

    private P1SunEntity send(P1SunEntity drone, GuidedMunition target) {
        float yaw = this.yawTo(target);
        drone.setYRot(yaw);
        drone.launch(List.of(), target.position(), drone.spec().cruiseHeight(), this.owner());
        drone.only(this.targets());
        drone.lockOn(target.getId());
        this.droneId = drone.getId();
        this.flown = drone.getUUID();
        this.flownWait = 0;
        this.placed = null;
        this.face(yaw);
        return drone;
    }

    protected float yawTo(GuidedMunition target) {
        Vec3 to = target.position().subtract(this.position());
        return (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
    }

    protected void face(float yaw) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy()) {
            P1SunEntity stood = this.stood();
            if (stood != null) {
                stood.discard();
            }

            if (this.level() instanceof ServerLevel server) {
                AirDefenceSites.get(server.getServer()).remove(this.getUUID());
            }
        }

        super.remove(reason);
    }

    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        } else if (this.level().isClientSide) {
            return ClientHooks.openOperator(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        } else {
            return this.commandedBy(player) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
    }

    public void takeBack(Player player) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            ItemStack stack = this.unit();
            if (!player.getInventory().add(stack)) {
                this.spawnAtLocation(stack);
            }

            this.discard();
        }
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Mode", (Byte)this.entityData.get(DATA_MODE));
        tag.putByte("Targets", (Byte)this.entityData.get(DATA_TARGETS));
        UUID owner = this.owner();
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }

        if (this.flown != null) {
            tag.putUUID("Flown", this.flown);
        }

        if (this.placed != null) {
            tag.putUUID("Placed", this.placed);
            tag.putInt("Prep", this.prep);
        }
    }

    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mode")) {
            this.entityData.set(DATA_MODE, tag.getByte("Mode"));
        }

        if (tag.contains("Targets")) {
            this.entityData.set(DATA_TARGETS, tag.getByte("Targets"));
        }

        this.setOwner(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
        this.placed = tag.hasUUID("Placed") ? tag.getUUID("Placed") : null;
        this.flown = tag.hasUUID("Flown") ? tag.getUUID("Flown") : null;
        this.flownWait = 0;
        this.prep = tag.getInt("Prep");
    }

    public int getMaxHeadXRot() {
        return 80;
    }

    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    public ItemStack getPickResult() {
        return this.unit();
    }
}
