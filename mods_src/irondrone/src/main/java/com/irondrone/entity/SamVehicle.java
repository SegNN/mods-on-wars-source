package com.irondrone.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class SamVehicle extends Strela10Entity {
    private SamVehicle.Stage stage = SamVehicle.Stage.DOWN;
    private int stageTicks;
    private boolean started;
    private boolean raisedByAnimation;
    private static final double MOVING = 0.03;
    private static final int UNFOLD_STILL = 30;
    private int stillTicks = 30;
    private static final int NET_ALERT = 300;
    private int alert;
    public float radarYawO;
    public float radarYaw;
    private float radarSpin;
    public float wheelTurn;
    public float wheelTurnO;
    private static final EntityDataAccessor<Boolean> DATA_CALLED = SynchedEntityData.defineId(SamVehicle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STOW = SynchedEntityData.defineId(SamVehicle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_STAGE = SynchedEntityData.defineId(SamVehicle.class, EntityDataSerializers.BYTE);

    @Override
    protected boolean oneAtATime() {
        return false;
    }

    protected SamVehicle(EntityType<? extends SamVehicle> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
    }

    protected SamVehicle(EntityType<? extends SamVehicle> type, Level level, TrackedVehicle.Chassis chassis, int extraParts) {
        super(type, level, chassis, extraParts);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CALLED, false);
        builder.define(DATA_STOW, false);
        builder.define(DATA_STAGE, (byte)-1);
    }

    public boolean crewed() {
        return this.operator() != null || this.driver() != null;
    }

    public boolean called() {
        return (Boolean)this.entityData.get(DATA_CALLED);
    }

    public boolean stowing() {
        return (Boolean)this.entityData.get(DATA_STOW);
    }

    public boolean atConsole(Player player) {
        return player != null && (player == this.operator() || this.boardsAtWheel() && player == this.driver());
    }

    public void order(Player player, boolean up) {
        if (!this.level().isClientSide && !this.isWreck() && this.atConsole(player)) {
            this.entityData.set(DATA_CALLED, up);
            this.entityData.set(DATA_STOW, !up);
        }
    }

    protected boolean boardsAtWheel() {
        return false;
    }

    public final boolean wheelFirst() {
        return this.boardsAtWheel();
    }

    @Override
    public boolean boardAny(Player player) {
        return this.boardsAtWheel() ? this.board(player, 1) || this.board(player, 0) : super.boardAny(player);
    }

    public boolean switchSeat(Player player) {
        return this.boardsAtWheel() && this.board(player, player == this.driver() ? 0 : 1);
    }

    private void callUp() {
        if (!this.level().isClientSide && !this.isWreck() && this.operator() != null) {
            this.entityData.set(DATA_CALLED, true);
            this.entityData.set(DATA_STOW, false);
        }
    }

    @Override
    public void trigger(Player player, boolean down) {
        if (down && player == this.operator() && this.stage == SamVehicle.Stage.DOWN && !this.called()) {
            this.callUp();
        } else {
            super.trigger(player, down);
        }
    }

    @Override
    public void designate(int id) {
        super.designate(id);
        if (id >= 0) {
            this.callUp();
        }
    }

    protected abstract int raiseTicks();

    protected abstract int foldTicks();

    protected abstract float radarRate();

    public boolean active() {
        return !this.isWreck() && (this.operator() != null || this.called() || this.mode() != Strela10Entity.Mode.OFF);
    }

    @Override
    public boolean netBack() {
        return this.stage != SamVehicle.Stage.DOWN;
    }

    public SamVehicle.Stage stage() {
        return this.stage;
    }

    public boolean raisedByAnimation() {
        return this.raisedByAnimation;
    }

    public float radarShown(float partialTick) {
        return Mth.lerp(partialTick, this.radarYawO, this.radarYaw);
    }

    protected boolean readyToFold() {
        return this.radarYaw == 0.0F;
    }

    protected boolean radarMayTurn() {
        return true;
    }

    protected float radarPark() {
        return 0.0F;
    }

    protected boolean foldsOnMove() {
        return false;
    }

    @Override
    protected boolean stowedForTravel() {
        return this.foldsOnMove() && this.stillTicks < 30;
    }

    @Override
    protected boolean folding() {
        return this.stowing() || this.operator() != null && (this.stage() == SamVehicle.Stage.RETURNING || this.stage() == SamVehicle.Stage.FOLDING);
    }

    @Override
    public void tick() {
        super.tick();
        boolean moving = !this.isWreck() && Math.abs(this.trackSpeed(false)) + Math.abs(this.trackSpeed(true)) > 0.03;
        this.stillTicks = moving ? 0 : Math.min(30, this.stillTicks + 1);
        if (this.level().isClientSide && !this.started && (Byte)this.entityData.get(DATA_STAGE) >= 0) {
            this.started = true;
            SamVehicle.Stage now = SamVehicle.Stage.values()[this.entityData.get(DATA_STAGE)];
            this.to(now == SamVehicle.Stage.RETURNING ? SamVehicle.Stage.UP : now);
            this.alert = now == SamVehicle.Stage.DOWN ? 0 : 300;
        }

        this.alert = !this.called() && this.targetId() < 0 ? Math.max(0, this.alert - 1) : 300;
        boolean on = this.active() && !this.stowedForTravel() && (!this.netted() || this.alert != 0);
        boolean crew = this.crewed();
        if (!this.level().isClientSide && this.called() && (!on || !crew)) {
            this.entityData.set(DATA_CALLED, false);
        }

        if (!this.level().isClientSide && this.stowing() && (!crew || this.stage == SamVehicle.Stage.DOWN)) {
            this.entityData.set(DATA_STOW, false);
        }

        boolean unfold = on && (!crew || this.called());
        boolean keepUp = on && !this.stowing();
        if (!this.started) {
            this.started = true;
            if (unfold) {
                this.stage = SamVehicle.Stage.UP;
            }

            this.tellStage();
        }

        this.stageTicks++;
        switch (this.stage) {
            case DOWN:
                if (unfold) {
                    this.to(SamVehicle.Stage.RAISING);
                }
                break;
            case RAISING:
                if (this.stageTicks >= this.raiseTicks()) {
                    this.to(SamVehicle.Stage.UP);
                }
                break;
            case UP:
                if (!keepUp) {
                    this.to(SamVehicle.Stage.RETURNING);
                }
                break;
            case RETURNING:
                if (keepUp) {
                    this.to(SamVehicle.Stage.UP);
                } else if (this.readyToFold()) {
                    this.to(SamVehicle.Stage.FOLDING);
                }
                break;
            case FOLDING:
                if (this.stageTicks >= this.foldTicks()) {
                    this.to(SamVehicle.Stage.DOWN);
                }
        }

        this.radarYawO = this.radarYaw;
        float rest = this.stage != SamVehicle.Stage.UP && this.radarMayTurn() ? 0.0F : this.radarPark();
        if (this.stage == SamVehicle.Stage.UP && this.radarMayTurn()) {
            this.radarSpin = Math.min(this.radarRate(), this.radarSpin + this.radarRate() / 20.0F);
            this.radarYaw = this.radarYaw + this.radarSpin;
        } else if (this.radarYaw != rest) {
            float left = rest - this.radarYaw;
            if (left <= 0.0F) {
                left += 360.0F;
            }

            this.radarSpin = Mth.clamp(left * 0.12F, 0.4F, Math.max(this.radarSpin, 0.4F));
            if (this.radarSpin >= left) {
                this.radarYaw = this.radarYaw + left >= 360.0F ? rest + 360.0F : rest;
            } else {
                this.radarYaw = this.radarYaw + this.radarSpin;
            }
        } else {
            this.radarSpin = 0.0F;
        }

        if (this.radarYaw >= 360.0F) {
            this.radarYaw -= 360.0F;
            this.radarYawO -= 360.0F;
        }
    }

    @Override
    protected void runningGear() {
        super.runningGear();
        float l = this.trackSpeed(false);
        float r = this.trackSpeed(true);
        double v = (l + r) / 2.0F;
        float rate = (float)Math.toDegrees((r - l) / (2.0 * this.chassis.halfTrack()));
        float most = this.chassis.turnMax() * (float)(1.0 - 0.45 * Math.min(1.0, Math.abs(v) / this.chassis.maxForward()));
        float want = !this.isWreck() && !(most <= 0.0F) ? Mth.clamp(rate / most * (v < -0.01 ? -1 : 1), -1.0F, 1.0F) : 0.0F;
        this.wheelTurnO = this.wheelTurn;
        this.wheelTurn = this.wheelTurn + (want - this.wheelTurn) * 0.35F;
    }

    private void to(SamVehicle.Stage next) {
        this.stage = next;
        this.stageTicks = 0;
        if (next == SamVehicle.Stage.RAISING) {
            this.raisedByAnimation = true;
        } else if (next == SamVehicle.Stage.DOWN) {
            this.raisedByAnimation = false;
        }

        this.tellStage();
    }

    private void tellStage() {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_STAGE, (byte)this.stage.ordinal());
        }
    }

    @Override
    protected boolean laying() {
        return this.stage == SamVehicle.Stage.UP;
    }

    @Override
    protected void launchSound(Vec3 exit) {
    }

    @Override
    protected boolean canLaunch() {
        return this.stage == SamVehicle.Stage.UP;
    }

    protected Vec3 onTurret(double pivotUp, double pivotForward, double right, double up, double forward) {
        float bearing = (this.getYRot() + this.turretYaw()) * (float) (Math.PI / 180.0);
        Vec3 r = new Vec3(-Mth.cos(bearing), 0.0, -Mth.sin(bearing));
        Vec3 f = new Vec3(-Mth.sin(bearing), 0.0, Mth.cos(bearing));
        return this.local(0.0, pivotUp, pivotForward).add(r.scale(right)).add(f.scale(forward)).add(0.0, up, 0.0);
    }

    public static enum Stage {
        DOWN,
        RAISING,
        UP,
        RETURNING,
        FOLDING;
    }
}
