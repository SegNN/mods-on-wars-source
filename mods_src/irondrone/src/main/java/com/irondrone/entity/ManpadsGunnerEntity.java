package com.irondrone.entity;

import com.irondrone.item.ManpadsItem;
import com.irondrone.mission.Squads;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModSounds;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ManpadsGunnerEntity extends DroneOperatorEntity {
    private static final EntityDataAccessor<Byte> DATA_HOLD = SynchedEntityData.defineId(ManpadsGunnerEntity.class, EntityDataSerializers.BYTE);
    public static final byte LOADED = 0;
    public static final byte RAISED = 1;
    public static final byte EMPTY = 2;
    public static final FireRules.Category[] GUNNER_KINDS = new FireRules.Category[]{
        FireRules.Category.STRIKE, FireRules.Category.JET, FireRules.Category.CRUISE, FireRules.Category.RECON, FireRules.Category.AIR
    };
    private static final int AIM_TICKS = 52;
    private static final int RELOAD_TICKS = 160;
    private static final int LOST_TICKS = 25;
    private static final int CALM_TICKS = 40;
    private static final float TURN_SHARE = 0.3F;
    private static final float TURN_MAX = 16.0F;
    private static final float BODY_SHARE = 0.5F;
    private static final float IDLE_HEAD = 70.0F;
    private static final float IDLE_TURN = 5.0F;
    private static final double TOO_NEAR = 20.0;
    private static final float ON_TARGET = 6.0F;
    private static final Map<ManpadsGunnerEntity, Integer> AIMING = new WeakHashMap<>();
    public final ManpadsItem.Kind kind;
    private int targetId = -1;
    private int aim;
    private int lost;
    private int spent;
    private int missileId = -1;
    private int calm;
    @Nullable
    private Vec3 shotAt;
    @Nullable
    private Vec3 lastAt;
    private float raise;
    private float raiseO;
    private float frozenYaw;
    private float frozenPitch;
    private int since;
    private byte holdWas = -1;

    public ManpadsGunnerEntity(EntityType<? extends ManpadsGunnerEntity> type, Level level, ManpadsItem.Kind kind) {
        super(type, level);
        this.kind = kind;
        this.lookControl = new ManpadsGunnerEntity.Look(this);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ManpadsGunnerEntity.SkyWatch(this));
    }

    public boolean isPushable() {
        return false;
    }

    protected void doPush(Entity entity) {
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
    public FireRules.Category[] kinds() {
        return GUNNER_KINDS;
    }

    @Override
    public double reach() {
        return this.kind.range;
    }

    @Override
    public int unitKind() {
        return this.kind == ManpadsItem.Kind.STINGER ? 3 : 2;
    }

    @Override
    public String modeKey() {
        return "screen.irondrone.gunner.mode";
    }

    @Override
    protected ItemStack unit() {
        return new ItemStack(this.kind == ManpadsItem.Kind.STINGER ? (ItemLike)ModItems.STINGER_GUNNER.get() : (ItemLike)ModItems.IGLA_GUNNER.get());
    }

    @Override
    public String launches() {
        return this.kind == ManpadsItem.Kind.STINGER ? "item.irondrone.stinger" : "item.irondrone.igla";
    }

    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            public void clientTick() {
                byte hold = ManpadsGunnerEntity.this.hold();
                if (hold == 1
                    || hold == 2 && (ManpadsGunnerEntity.this.level().isClientSide ? ManpadsGunnerEntity.this.since : ManpadsGunnerEntity.this.spent) < 30) {
                    if (ManpadsGunnerEntity.this.level().isClientSide) {
                        ManpadsGunnerEntity.this.yBodyRot = ManpadsGunnerEntity.this.yBodyRot
                            + Mth.wrapDegrees(ManpadsGunnerEntity.this.getYRot() - ManpadsGunnerEntity.this.yBodyRot) * 0.5F;
                    }
                } else {
                    float diff = Mth.wrapDegrees(ManpadsGunnerEntity.this.yHeadRot - ManpadsGunnerEntity.this.yBodyRot);
                    if (Math.abs(diff) > 70.0F) {
                        ManpadsGunnerEntity.this.yBodyRot = ManpadsGunnerEntity.this.yBodyRot + Mth.clamp(diff - Math.copySign(70.0F, diff), -5.0F, 5.0F);
                    }
                }
            }
        };
    }

    @Override
    protected int work() {
        boolean up = this.missile() != null;
        byte hold = this.hold();
        if (hold == 2) {
            this.spent++;
            if (this.spent < 18 && this.shotAt != null) {
                this.getLookControl().setLookAt(this.shotAt.x, this.shotAt.y, this.shotAt.z, 30.0F, 30.0F);
            }

            if (this.spent >= 160) {
                this.setHold((byte)0);
            }

            this.setBusy(up);
            return up ? 1 : 0;
        } else if (this.mode() == Strela10Entity.Mode.OFF) {
            this.lower();
            this.setBusy(up);
            return up ? 1 : 0;
        } else {
            Entity target = this.targetId >= 0 ? GuidedMunition.entity(this.level(), this.targetId) : null;
            if (target != null && !this.fits(target)) {
                target = null;
            }

            if (this.targetId >= 0 && target == null) {
                if (++this.lost > 25) {
                    this.lower();
                    this.calm = 40;
                } else if (this.lastAt != null) {
                    this.getLookControl().setLookAt(this.lastAt.x, this.lastAt.y, this.lastAt.z, 30.0F, 30.0F);
                }

                this.setBusy(true);
                return 1;
            } else {
                this.lost = 0;
                if (this.calm > 0) {
                    this.calm--;
                }

                if (target == null) {
                    if (this.calm == 0 && (this.tickCount + this.getId()) % 10 == 0) {
                        target = this.nearestSeen();
                        if (target != null) {
                            this.targetId = target.getId();
                            AIMING.put(this, this.targetId);
                            this.aim = 0;
                            this.setHold((byte)1);
                        }
                    }

                    if (target == null) {
                        this.setBusy(up);
                        return up ? 1 : 0;
                    }
                }

                Vec3 at = aimPoint(target);
                this.lastAt = at;
                this.getLookControl().setLookAt(at.x, at.y, at.z, 30.0F, 30.0F);
                float yaw = this.yawTo(at);
                this.stand(yaw);
                if (++this.aim >= 52 && this.onTarget(at, yaw)) {
                    this.fire(target, at);
                }

                this.setBusy(true);
                return 1;
            }
        }
    }

    private void lower() {
        this.targetId = -1;
        this.aim = this.lost = 0;
        AIMING.remove(this);
        if (this.hold() == 1) {
            this.setHold((byte)0);
        }
    }

    private void stand(float yaw) {
        float want = yaw + ManpadsGunnerPose.of(this.kind).stance() * (180.0F / (float)Math.PI);
        float body = this.getYRot() + Mth.clamp(Mth.wrapDegrees(want - this.getYRot()) * 0.3F, -16.0F, 16.0F);
        this.setYRot(body);
        this.yBodyRot = body;
    }

    private boolean onTarget(Vec3 at, float yaw) {
        Vec3 to = at.subtract(this.getEyePosition());
        float pitch = (float)(-(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI));
        return Math.abs(Mth.wrapDegrees(this.yHeadRot - yaw)) < 6.0F && Math.abs(this.getXRot() - pitch) < 6.0F;
    }

    private static Vec3 aimPoint(Entity e) {
        return e instanceof Su24mEntity jet ? jet.heat() : e.getBoundingBox().getCenter();
    }

    private float yawTo(Vec3 at) {
        Vec3 to = at.subtract(this.position());
        return (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
    }

    private boolean fits(Entity e) {
        if (e.isRemoved()) {
            return false;
        } else {
            if (e instanceof GuidedMunition m) {
                if (!m.isFlying()
                    || m instanceof P1SunEntity
                    || m.isPassenger()
                    || !this.engages(FireRules.Category.of(MunitionTypes.of(m)))
                    || this.mode() != Strela10Entity.Mode.ALL && Squads.allied(this.level().getServer(), this.owner(), m.ownerId())) {
                    return false;
                }
            } else {
                if (!(e instanceof Su24mEntity jet)) {
                    return false;
                }

                UUID flier = jet.flier();
                if (!jet.targetable()
                    || flier == null
                    || !this.engages(FireRules.Category.AIR)
                    || this.mode() != Strela10Entity.Mode.ALL && Squads.allied(this.level().getServer(), this.owner(), flier)) {
                    return false;
                }
            }

            Vec3 at = aimPoint(e);
            double d = at.distanceToSqr(this.getEyePosition());
            return d < this.kind.range * this.kind.range && d > 400.0 && this.sees(at);
        }
    }

    private boolean sees(Vec3 at) {
        return Ballistics.seesLoaded(this.level(), this.getEyePosition(), at, this);
    }

    private boolean taken(Entity e, Set<Integer> locked) {
        if (locked.contains(e.getId())) {
            return true;
        } else {
            for (StrelaMissileEntity m : List.copyOf(StrelaMissileEntity.FLYING)) {
                if (!m.isRemoved() && m.level() == this.level() && m.targetId() == e.getId()) {
                    return true;
                }
            }

            for (Entry<ManpadsGunnerEntity, Integer> a : List.copyOf(AIMING.entrySet())) {
                if (a.getKey() != this && a.getValue() == e.getId() && !a.getKey().isRemoved() && a.getKey().level() == this.level()) {
                    return true;
                }
            }

            return false;
        }
    }

    @Nullable
    private Entity nearestSeen() {
        Entity best = null;
        double nearest = Double.MAX_VALUE;
        Set<Integer> locked = P1SunEntity.taken(this.level(), -1);
        List<Entity> all = new ArrayList<>(GuidedMunition.airborne(this.level()));

        for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
            if (jet.level() == this.level()) {
                all.add(jet);
            }
        }

        for (Entity e : all) {
            double d = e.distanceToSqr(this);
            if (d < nearest && this.fits(e) && !this.taken(e, locked)) {
                nearest = d;
                best = e;
            }
        }

        return best;
    }

    private void fire(Entity target, Vec3 at) {
        this.lower();
        if (this.level() instanceof ServerLevel server) {
            ManpadsMissileEntity m = (ManpadsMissileEntity)((EntityType)(this.kind == ManpadsItem.Kind.STINGER
                        ? ModEntities.STINGER_MISSILE
                        : ModEntities.IGLA_MISSILE)
                    .get())
                .create(server);
            if (m != null) {
                ManpadsGunnerPose.Kit kit = ManpadsGunnerPose.of(this.kind);
                float yaw = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot) * (float) (Math.PI / 180.0);
                float pitch = this.getXRot() * (float) (Math.PI / 180.0);
                Quaternionf turn = new Quaternionf();
                Vector3f grip = new Vector3f();
                ManpadsGunnerAnim.aim(kit, yaw, pitch, turn, grip);
                Vec3 from = this.world(ManpadsGunnerPose.place(kit, kit.muzzle(), turn, grip));
                m.fire(from, at.subtract(from).normalize(), target);
                this.shotAt = at;
                m.setShooter(this);
                server.addFreshEntity(m);
                m.kickedOut();
                this.missileId = m.getId();
                server.playSound(null, from.x, from.y, from.z, (SoundEvent)ModSounds.STRELA_LAUNCH.get(), SoundSource.NEUTRAL, 1.4F, 1.25F);
                this.setHold((byte)2);
                this.spent = 0;
            }
        }
    }

    @Nullable
    private StrelaMissileEntity missile() {
        if (this.missileId >= 0) {
            for (StrelaMissileEntity m : StrelaMissileEntity.FLYING) {
                if (m.getId() == this.missileId && m.level() == this.level() && !m.isRemoved()) {
                    return m;
                }
            }
        }

        this.missileId = -1;
        return null;
    }

    private Vec3 world(Vector3f v) {
        Vector3f local = new Vector3f(-v.x / 16.0F, 1.501F - v.y / 16.0F, v.z / 16.0F);
        new Quaternionf().rotationY((180.0F - this.yBodyRot) * (float) (Math.PI / 180.0)).transform(local);
        return this.position().add(local.x, local.y, local.z);
    }

    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            byte hold = this.hold();
            if (hold != this.holdWas) {
                this.since = this.holdWas == -1 && hold == 2 ? 30 : 0;
                this.holdWas = hold;
            } else {
                this.since++;
            }

            this.raiseO = this.raise;
            this.raise = Mth.approach(this.raise, hold == 1 ? 1.0F : 0.0F, 0.083333336F);
            if (hold == 2 && this.since == 18) {
                this.frozenYaw = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot) * (float) (Math.PI / 180.0);
                this.frozenPitch = this.getXRot() * (float) (Math.PI / 180.0);
            }
        }
    }

    public ManpadsGunnerAnim.Phase phase() {
        return this.hold() == 2 ? ManpadsGunnerAnim.Phase.EMPTY : ManpadsGunnerAnim.Phase.CARRY;
    }

    public float phaseTime(float partialTick) {
        return this.since + partialTick;
    }

    public float raised(float partialTick) {
        return Mth.lerp(partialTick, this.raiseO, this.raise);
    }

    public float frozenYaw() {
        return this.frozenYaw;
    }

    public float frozenPitch() {
        return this.frozenPitch;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            AIMING.remove(this);
        }

        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.hold() == 2) {
            tag.putInt("Spent", this.spent);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spent = tag.getInt("Spent");
        this.setHold((byte)(tag.contains("Spent") ? 2 : 0));
    }

    private static final class Look extends LookControl {
        private static final float SETTLE = 3.0F;

        private Look(ManpadsGunnerEntity gunner) {
            super(gunner);
        }

        protected boolean resetXRotOnTick() {
            return false;
        }

        public void tick() {
            boolean looking = this.lookAtCooldown > 0;
            super.tick();
            if (!looking) {
                this.mob.setXRot(this.rotateTowards(this.mob.getXRot(), 0.0F, 3.0F));
            }
        }
    }

    private static final class SkyWatch extends Goal {
        private static final float LEFT = 60.0F;
        private static final float RIGHT = 16.0F;
        private static final float LOW = 4.0F;
        private static final float HIGH = 26.0F;
        private static final float PER_DEGREE = 0.55F;
        private static final float PLAYER_CHANCE = 0.3F;
        private static final int MOVE_MIN = 10;
        private static final int MOVE_MAX = 30;
        private static final int HOLD_MIN = 40;
        private static final int HOLD_MAX = 110;
        private static final double PLAYER_NEAR = 8.0;
        private final ManpadsGunnerEntity gunner;
        private float yaw;
        private float pitch;
        private float fromYaw;
        private float fromPitch;
        private float toYaw;
        private float toPitch;
        private int t;
        private int move;
        private int hold;
        @Nullable
        private Player watched;

        private SkyWatch(ManpadsGunnerEntity gunner) {
            this.gunner = gunner;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        public boolean canUse() {
            return true;
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void start() {
            this.yaw = this.gunner.yHeadRot;
            this.pitch = this.gunner.getXRot();
            this.hold = 0;
        }

        public void tick() {
            if (Math.abs(Mth.wrapDegrees(this.gunner.yHeadRot - this.yaw)) > 2.0F || Math.abs(this.gunner.getXRot() - this.pitch) > 2.0F) {
                this.yaw = this.gunner.yHeadRot;
                this.pitch = this.gunner.getXRot();
                this.go(this.toYaw, this.toPitch);
            }

            if (this.watched != null && (!this.watched.isAlive() || this.watched.distanceTo(this.gunner) > 12.0)) {
                this.watched = null;
                this.hold = 0;
            }

            if (--this.hold <= 0) {
                this.pick();
            }

            if (this.watched != null) {
                Vec3 d = this.watched.getEyePosition().subtract(this.gunner.getEyePosition());
                this.toYaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
                this.toPitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0F / (float)Math.PI));
                this.toYaw = this.gunner.yBodyRot + Mth.clamp(Mth.wrapDegrees(this.toYaw - this.gunner.yBodyRot), -60.0F, 16.0F);
            }

            if (this.t < this.move) {
                float a = ManpadsGunnerAnim.smooth((float)(++this.t) / this.move);
                this.yaw = this.fromYaw + Mth.wrapDegrees(this.toYaw - this.fromYaw) * a;
                this.pitch = Mth.lerp(a, this.fromPitch, this.toPitch);
            } else {
                this.yaw = this.yaw + Mth.wrapDegrees(this.toYaw - this.yaw) * 0.25F;
                this.pitch = this.pitch + (this.toPitch - this.pitch) * 0.25F;
            }

            Vec3 look = Vec3.directionFromRotation(this.pitch, this.yaw).scale(8.0).add(this.gunner.getEyePosition());
            this.gunner.getLookControl().setLookAt(look.x, look.y, look.z, 180.0F, 180.0F);
        }

        private void pick() {
            RandomSource random = this.gunner.getRandom();
            this.watched = random.nextFloat() < 0.3F ? this.gunner.level().getNearestPlayer(this.gunner, 8.0) : null;
            if (this.watched != null && this.watched.isSpectator()) {
                this.watched = null;
            }

            this.hold = 40 + random.nextInt(70);
            if (this.watched != null) {
                this.go(this.toYaw, this.toPitch);
            } else {
                this.go(this.gunner.yBodyRot + Mth.lerp(random.nextFloat(), -60.0F, 16.0F), -Mth.lerp(random.nextFloat(), 4.0F, 26.0F));
            }
        }

        private void go(float y, float p) {
            this.fromYaw = this.yaw;
            this.fromPitch = this.pitch;
            this.toYaw = y;
            this.toPitch = p;
            this.t = 0;
            float angle = Math.max(Math.abs(Mth.wrapDegrees(y - this.yaw)), Math.abs(p - this.pitch));
            this.move = Mth.clamp((int)(angle * 0.55F), 10, 30);
        }
    }
}
