package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import com.irondrone.mission.AirDefenceKills;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.BatteryOrders;
import com.irondrone.mission.CommandPosts;
import com.irondrone.mission.KillLog;
import com.irondrone.mission.Squads;
import com.irondrone.mission.Supplies;
import com.irondrone.network.AirDefenceReportPayload;
import com.irondrone.network.AirPicturePayload;
import com.irondrone.network.Nearest;
import com.irondrone.network.PostLinkPayload;
import com.irondrone.network.RemotePosts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public class CommandPostEntity extends ArmyTruckEntity {
    public static final Set<CommandPostEntity> LOADED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    public static final int CONSOLE = 2;
    private static final int PICTURE_TICKS = 10;
    private static final EntityDataAccessor<Boolean> DATA_AUTO = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> DATA_RULES = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> DATA_RULES_OWN = SynchedEntityData.defineId(
        CommandPostEntity.class, EntityDataSerializers.COMPOUND_TAG
    );
    private static final EntityDataAccessor<Boolean> DATA_SHUTTERS = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AUTO_ALERTS = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ALERT = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_VOICE = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_OWN_ALERTS = SynchedEntityData.defineId(CommandPostEntity.class, EntityDataSerializers.BOOLEAN);
    private long alertAt;
    private boolean shuttersUsed;
    private static final AABB[] NO_SHUTTERS = new AABB[0];

    public CommandPostEntity(EntityType<? extends CommandPostEntity> type, Level level, ArmyTruckEntity.Kind kind) {
        super(type, level, kind);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHUTTERS, false);
        builder.define(DATA_AUTO, true);
        builder.define(DATA_RULES, FireRules.DEFAULT.pack());
        builder.define(DATA_RULES_OWN, new CompoundTag());
        builder.define(DATA_AUTO_ALERTS, false);
        builder.define(DATA_ALERT, (byte)0);
        builder.define(DATA_VOICE, (byte)0);
        builder.define(DATA_OWN_ALERTS, false);
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && !this.isWreck()) {
            LOADED.add(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            LOADED.remove(this);
        }

        if (this.getRemovalReason() != null && this.getRemovalReason().shouldDestroy() && this.level() instanceof ServerLevel server) {
            AirDefenceSites.get(server.getServer()).remove(this.getUUID());
            CommandPosts.get(server.getServer()).remove(this.getUUID());
        }
    }

    @Override
    protected void knockOut() {
        super.knockOut();
        LOADED.remove(this);
        AirDefenceSites.get(((ServerLevel)this.level()).getServer()).remove(this.getUUID());
        CommandPosts.get(((ServerLevel)this.level()).getServer()).remove(this.getUUID());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SHUTTERS.equals(key)) {
            this.shuttersUsed = true;
        }
    }

    public boolean shuttersClosed() {
        return (Boolean)this.entityData.get(DATA_SHUTTERS);
    }

    public void closeShutters(boolean closed) {
        if (!this.isWreck()) {
            this.entityData.set(DATA_SHUTTERS, closed);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isRemoved() && !this.level().isClientSide) {
            if (this.alert() == SirenEntity.Alert.CLEAR && this.level().getGameTime() - this.alertAt >= 240L) {
                this.entityData.set(DATA_ALERT, (byte)SirenEntity.Alert.NONE.ordinal());
            }

            if (!this.isWreck() && this.tickCount % 20 == 11 && this.level() instanceof ServerLevel server) {
                CommandPosts.get(server.getServer()).update(this);
            }

            if (!this.isWreck() && this.tickCount % 10 == 3) {
                for (AirDefence d : this.commanded()) {
                    d.setRules(this.rules());
                }
            }

            if (!this.isWreck() && this.tickCount % 40 == 7 && this.level() instanceof ServerLevel server) {
                AirDefenceWatch.callUp(
                    server,
                    by -> by == null || by.equals(this.owner()) || this.getPassengers().stream().anyMatch(p -> p instanceof Player && by.equals(p.getUUID()))
                );
            }

            if (!this.isWreck() && this.autoAssign() && this.tickCount % 10 == 5) {
                this.assign();
            }

            if (!this.isWreck() && this.tickCount % 10 == 0) {
                for (Entity e : this.getPassengers()) {
                    if (e instanceof ServerPlayer player && this.atConsole(player)) {
                        PacketDistributor.sendToPlayer(player, this.picture(player), new CustomPacketPayload[0]);
                        if (this.tickCount % 20 == 0) {
                            PacketDistributor.sendToPlayer(
                                player,
                                AirDefenceReportPayload.of(
                                    this.getId(),
                                    AirDefenceKills.get(player.server).report(Arrays.asList(this.owner(), player.getUUID(), null), this.level().getDayTime())
                                ),
                                new CustomPacketPayload[0]
                            );
                        }
                    }
                }

                for (ServerPlayer playerx : RemotePosts.watchers(this)) {
                    if (!this.getPassengers().contains(playerx)) {
                        PacketDistributor.sendToPlayer(playerx, this.picture(playerx), new CustomPacketPayload[0]);
                        PacketDistributor.sendToPlayer(playerx, this.link(false), new CustomPacketPayload[0]);
                        if (this.tickCount % 20 == 0) {
                            PacketDistributor.sendToPlayer(
                                playerx,
                                AirDefenceReportPayload.of(
                                    this.getId(),
                                    AirDefenceKills.get(playerx.server).report(Arrays.asList(this.owner(), playerx.getUUID(), null), this.level().getDayTime())
                                ),
                                new CustomPacketPayload[0]
                            );
                        }
                    }
                }
            }
        }
    }

    public boolean autoAlerts() {
        return (Boolean)this.entityData.get(DATA_AUTO_ALERTS);
    }

    public SirenEntity.Alert alert() {
        SirenEntity.Alert[] all = SirenEntity.Alert.values();
        return all[Math.floorMod((Byte)this.entityData.get(DATA_ALERT), all.length)];
    }

    public long alertAt() {
        return this.alertAt;
    }

    public void setAutoAlerts(boolean on) {
        this.entityData.set(DATA_AUTO_ALERTS, on);
        this.noted();
    }

    public byte voice() {
        return (byte)Math.floorMod((Byte)this.entityData.get(DATA_VOICE), 2);
    }

    public void setVoice(byte voice) {
        this.entityData.set(DATA_VOICE, (byte)Math.floorMod(voice, 2));
        this.noted();
    }

    public boolean ownAlerts() {
        return (Boolean)this.entityData.get(DATA_OWN_ALERTS);
    }

    public void setOwnAlerts(boolean on) {
        this.entityData.set(DATA_OWN_ALERTS, on);
        this.noted();
    }

    public void sound(SirenEntity.Alert alert) {
        this.entityData.set(DATA_ALERT, (byte)alert.ordinal());
        this.alertAt = this.level().getGameTime();
        this.noted();
    }

    private void noted() {
        if (this.level() instanceof ServerLevel server && !this.isWreck()) {
            CommandPosts.get(server.getServer()).update(this);
        }
    }

    public boolean controlledBy(Entity entity) {
        return this.atConsole(entity) || entity instanceof ServerPlayer player && RemotePosts.controls(player, this);
    }

    public PostLinkPayload link(boolean open) {
        return new PostLinkPayload(
            this.getId(),
            BuiltInRegistries.ENTITY_TYPE.getKey(this.getType()).toString(),
            this.getX(),
            this.getY(),
            this.getZ(),
            this.getYRot(),
            this.autoAssign(),
            (Long)this.entityData.get(DATA_RULES),
            ((CompoundTag)this.entityData.get(DATA_RULES_OWN)).getLongArray("Rows"),
            this.autoAlerts(),
            (Byte)this.entityData.get(DATA_ALERT),
            this.voice(),
            this.ownAlerts(),
            open
        );
    }

    public void acceptRemote(PostLinkPayload p) {
        this.entityData.set(DATA_AUTO, p.auto());
        this.entityData.set(DATA_RULES, p.rules());
        CompoundTag rows = new CompoundTag();
        rows.putLongArray("Rows", p.own());
        this.entityData.set(DATA_RULES_OWN, rows);
        this.entityData.set(DATA_AUTO_ALERTS, p.autoAlerts());
        this.entityData.set(DATA_ALERT, p.alert());
        this.entityData.set(DATA_VOICE, p.voice());
        this.entityData.set(DATA_OWN_ALERTS, p.ownAlerts());
    }

    public boolean atConsole(Entity entity) {
        return this.seatOf(entity) >= 2;
    }

    public int consoles() {
        return this.kind.seats.length - 2;
    }

    @Nullable
    @Override
    protected ArmyTruckEntity.Use pick(Vec3 eye, Vec3 look) {
        ArmyTruckEntity.Use use = super.pick(eye, look);
        if (use != null && use.door() == 2 && (use.seat() < 0 || use.seat() >= 2)) {
            for (int seat = 2; seat < this.kind.seats.length; seat++) {
                if (this.occupant(seat) < 0) {
                    return new ArmyTruckEntity.Use(seat, 2, true, use.distance());
                }
            }
        }

        return use;
    }

    @Override
    protected int firstConsole() {
        return 2;
    }

    public boolean boardConsole(Player player) {
        for (int seat = 2; seat < this.kind.seats.length; seat++) {
            if (this.occupant(seat) < 0) {
                return this.board(player, seat);
            }
        }

        return false;
    }

    public List<AirDefence> sites(Player player) {
        List<AirDefence> sites = new ArrayList<>();

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            Entity e = d.entity();
            if (!e.isRemoved() && e.level() == this.level() && this.commands(player, d)) {
                sites.add(d);
            }
        }

        return sites;
    }

    private boolean commands(Player player, AirDefence d) {
        return d.owner() == null || d.owner().equals(player.getUUID()) || d.owner().equals(this.owner());
    }

    @Nullable
    private AirDefence site(Player player, int id) {
        return this.sites(player).stream().filter(d -> d.entity().getId() == id).findFirst().orElse(null);
    }

    public List<GuidedMunition> airPicture(@Nullable Player player) {
        List<RadarTruckEntity> radars = this.radars(player);
        return GuidedMunition.airborne(this.level())
            .stream()
            .filter(m -> this.own(player, m) || this.friendly(player, m) || RadarTruckEntity.seen(radars, m))
            .toList();
    }

    public List<Entity> jammers(@Nullable Player player) {
        List<Entity> jammers = new ArrayList<>();

        for (Jamming.Jammer j : Jamming.placed(this.level())) {
            UUID by = j.jamOwner();
            if (j instanceof Entity e && !e.isRemoved() && by != null && (by.equals(this.owner()) || player != null && by.equals(player.getUUID()))) {
                jammers.add(e);
            }
        }

        return jammers;
    }

    public List<RadarTruckEntity> radars(@Nullable Player player) {
        MinecraftServer server = this.level().getServer();
        return RadarTruckEntity.of(
            this.level(), owner -> Squads.allied(server, owner, this.owner()) || player != null && Squads.allied(server, owner, player.getUUID())
        );
    }

    private boolean friendly(@Nullable Player player, GuidedMunition m) {
        MinecraftServer server = this.level().getServer();
        UUID by = m.ownerId();
        return by != null && (Squads.allied(server, by, this.owner()) || player != null && Squads.allied(server, by, player.getUUID()));
    }

    public void setDroneAltitude(Player player, int drone, int altitude) {
        if (GuidedMunition.entity(this.level(), drone) instanceof GuidedMunition m && m.isFlying() && this.own(player, m)) {
            m.setCruiseAltitude(Mth.clamp(altitude, 50, 250));
        }
    }

    public boolean own(@Nullable Player player, GuidedMunition m) {
        UUID by = m.ownerId();
        return by != null && (player != null && by.equals(player.getUUID()) || by.equals(this.owner()));
    }

    private List<Su24mEntity> jets(@Nullable Player player) {
        List<RadarTruckEntity> radars = this.radars(player);
        MinecraftServer server = this.level().getServer();
        List<Su24mEntity> jets = new ArrayList<>();

        for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
            if (jet.level() == this.level() && jet.heatTarget() && !jet.doomed()) {
                UUID by = jet.pilot() != null ? jet.pilot().getUUID() : jet.owner();
                if (!Squads.allied(server, by, this.owner())
                    && (player == null || !Squads.allied(server, by, player.getUUID()))
                    && RadarTruckEntity.seen(radars, jet)) {
                    jets.add(jet);
                }
            }
        }

        return jets;
    }

    private AirPicturePayload picture(Player player) {
        List<AirPicturePayload.Blip> blips = new ArrayList<>();

        for (GuidedMunition m : this.airPicture(player)) {
            boolean own = this.own(player, m) || this.friendly(player, m);
            float[] course = AirPicturePayload.Blip.NO_COURSE;
            if (own) {
                List<Vec3> ahead = m.course();
                course = new float[Math.min(ahead.size(), 64) * 2];

                for (int i = 0; i < course.length / 2; i++) {
                    course[2 * i] = (float)ahead.get(i).x;
                    course[2 * i + 1] = (float)ahead.get(i).z;
                }
            }

            blips.add(
                new AirPicturePayload.Blip(
                    m.getId(),
                    MunitionTypes.shown(m).id,
                    (float)m.getX(),
                    (float)m.getY(),
                    (float)m.getZ(),
                    m.getYRot(),
                    (float)m.getDeltaMovement().length() * 20.0F,
                    own,
                    m.getState() == GuidedMunition.State.DIVE,
                    own ? (float)m.cruiseAltitude() : 0.0F,
                    course
                )
            );
        }

        for (Su24mEntity jet : this.jets(player)) {
            blips.add(
                new AirPicturePayload.Blip(
                    jet.getId(),
                    EntityType.getKey(jet.getType()).getPath(),
                    (float)jet.getX(),
                    (float)jet.getY(),
                    (float)jet.getZ(),
                    jet.getYRot(),
                    (float)jet.motion().length() * 20.0F,
                    false,
                    false
                )
            );
        }

        List<AirPicturePayload.Unit> units = new ArrayList<>();

        for (AirDefence d : this.sites(player)) {
            Entity e = d.entity();
            byte status = (byte)(e instanceof GroundVehicle v && v.isWreck()
                ? 2
                : (d instanceof CannonAirDefence c && c.needsDeploying() && !c.deployed() ? 1 : 0));
            Entity engaging = d.engagedTarget();
            units.add(
                new AirPicturePayload.Unit(
                    e.getId(),
                    d.siteKind(),
                    (float)e.getX(),
                    (float)e.getZ(),
                    d.bearing(),
                    (short)d.ammo(),
                    (short)d.maxAmmo(),
                    (byte)d.mode().ordinal(),
                    status,
                    d.operator() != null,
                    (float)d.reach(),
                    engaging == null ? -1 : engaging.getId(),
                    d.designated(),
                    d.reserve()
                )
            );
        }

        units.sort(Comparator.comparingDouble(u -> this.distanceToSqr(u.x(), this.getY(), u.z())));
        List<AirPicturePayload.Radar> radars = new ArrayList<>();

        for (RadarTruckEntity r : this.radars(player)) {
            radars.add(new AirPicturePayload.Radar(r.getId(), r.type(), (float)r.getX(), (float)r.getZ(), (float)r.range(), r.radarUp()));
        }

        radars.sort(Comparator.comparingDouble(r -> this.distanceToSqr(r.x(), this.getY(), r.z())));
        List<AirPicturePayload.Jammer> jammers = new ArrayList<>();

        for (Entity e : this.jammers(player)) {
            Jamming.Jammer j = (Jamming.Jammer)e;
            jammers.add(
                new AirPicturePayload.Jammer(e.getId(), j.jamKind(), (float)e.getX(), (float)e.getZ(), (float)j.linkReach(), (float)j.gnssReach(), j.jamming())
            );
        }

        jammers.sort(Comparator.comparingDouble(j -> this.distanceToSqr(j.x(), this.getY(), j.z())));
        List<AirPicturePayload.Depot> depots = new ArrayList<>();

        for (AirDefenceSites.Site s : this.stores(player)) {
            ContainerEntity c = ((ServerLevel)this.level()).getEntity(s.uuid()) instanceof ContainerEntity ce ? ce : null;
            depots.add(
                new AirPicturePayload.Depot(
                    s.uuid().hashCode(),
                    (float)(c != null ? c.getX() : s.x()),
                    (float)(c != null ? c.getZ() : s.z()),
                    c != null ? c.getYRot() : s.heading(),
                    c != null ? c.crates() : s.ammo(),
                    c != null ? c.range() : Math.round(s.bearing())
                )
            );
        }

        List<AirPicturePayload.Battery> batteries = new ArrayList<>();

        for (AirDefenceSites.Site s : this.batteries(player)) {
            Entity e = ((ServerLevel)this.level()).getEntity(s.uuid());
            if (e instanceof Artillery a && !a.isWreck()) {
                batteries.add(
                    new AirPicturePayload.Battery(
                        s.uuid().hashCode(),
                        s.kind(),
                        (float)e.getX(),
                        (float)e.getZ(),
                        e.getYRot(),
                        (short)a.rounds(),
                        (short)a.capacity(),
                        !a.stowed(),
                        true,
                        (float)a.minRange(),
                        (float)a.maxRange(),
                        (short)a.maxSalvo()
                    )
                );
            } else {
                int[] n = AirDefenceSites.artilleryNumbers(s.kind());
                batteries.add(
                    new AirPicturePayload.Battery(
                        s.uuid().hashCode(),
                        s.kind(),
                        (float)s.x(),
                        (float)s.z(),
                        s.heading(),
                        (short)s.ammo(),
                        (short)n[0],
                        s.mode() != 0,
                        false,
                        n[1],
                        s.bearing(),
                        (short)n[2]
                    )
                );
            }
        }

        batteries.sort(Comparator.comparingDouble(b -> this.distanceToSqr(b.x(), this.getY(), b.z())));
        List<AirPicturePayload.Operator> operators = new ArrayList<>();
        if (this.level() instanceof ServerLevel server) {
            for (AirDefenceSites.Site sx : AirDefenceSites.get(server.getServer()).all()) {
                if (sx.kind() == 26
                    && sx.dimension() == this.level().dimension()
                    && sx.owner() != null
                    && (sx.owner().equals(player.getUUID()) || sx.owner().equals(this.owner()))) {
                    DroneOperatorEntity o = server.getEntity(sx.uuid()) instanceof DroneOperatorEntity there ? there : null;
                    operators.add(
                        new AirPicturePayload.Operator(
                            sx.uuid().hashCode(),
                            (float)(o != null ? o.getX() : sx.x()),
                            (float)(o != null ? o.getZ() : sx.z()),
                            o != null ? o.mapHeading() : sx.heading(),
                            (byte)(o != null ? o.mode().ordinal() : sx.mode()),
                            o != null ? o.flying() : sx.ammo() > 0,
                            (byte)(o != null ? o.unitKind() : sx.reserve()),
                            (float)(o != null ? o.reach() : sx.bearing())
                        )
                    );
                }
            }
        }

        return new AirPicturePayload(
            this.getId(),
            Nearest.cut(blips, 512, this, AirPicturePayload.Blip::x, AirPicturePayload.Blip::z),
            Nearest.cut(units, 256, this, AirPicturePayload.Unit::x, AirPicturePayload.Unit::z),
            Nearest.cut(radars, 64, this, AirPicturePayload.Radar::x, AirPicturePayload.Radar::z),
            Nearest.cut(depots, 128, this, AirPicturePayload.Depot::x, AirPicturePayload.Depot::z),
            Nearest.cut(batteries, 128, this, AirPicturePayload.Battery::x, AirPicturePayload.Battery::z),
            Nearest.cut(jammers, 128, this, AirPicturePayload.Jammer::x, AirPicturePayload.Jammer::z),
            Nearest.cut(operators, 128, this, AirPicturePayload.Operator::x, AirPicturePayload.Operator::z),
            KillLog.lately(this.level().getServer())
        );
    }

    private List<AirDefenceSites.Site> batteries(Player player) {
        List<AirDefenceSites.Site> batteries = new ArrayList<>();
        if (this.level() instanceof ServerLevel server) {
            for (AirDefenceSites.Site s : AirDefenceSites.get(server.getServer()).all()) {
                if (AirDefenceSites.artillery(s.kind())
                    && s.dimension() == this.level().dimension()
                    && s.owner() != null
                    && (s.owner().equals(player.getUUID()) || s.owner().equals(this.owner()))) {
                    batteries.add(s);
                }
            }
        }

        return batteries;
    }

    public void orderBattery(ServerPlayer player, int key, @Nullable BlockPos target, int rounds, int area) {
        if (this.level() instanceof ServerLevel server) {
            for (AirDefenceSites.Site s : this.batteries(player)) {
                if (s.uuid().hashCode() == key) {
                    BatteryOrders.give(server, s, player, target, rounds, area);
                    return;
                }
            }
        }
    }

    private List<AirDefenceSites.Site> stores(Player player) {
        List<AirDefenceSites.Site> stores = new ArrayList<>();
        if (this.level() instanceof ServerLevel server) {
            for (AirDefenceSites.Site s : AirDefenceSites.get(server.getServer()).all()) {
                if (s.kind() == 11
                    && s.dimension() == this.level().dimension()
                    && (s.owner() == null || s.owner().equals(player.getUUID()) || s.owner().equals(this.owner()))) {
                    stores.add(s);
                }
            }
        }

        return stores;
    }

    public void setStoreReach(Player player, int key, int blocks) {
        if (this.level() instanceof ServerLevel server) {
            for (AirDefenceSites.Site s : this.stores(player)) {
                if (s.uuid().hashCode() == key) {
                    if (server.getEntity(s.uuid()) instanceof ContainerEntity c) {
                        c.setRange(blocks);
                    } else {
                        int clamped = Mth.clamp(blocks, 32, 2560);
                        Supplies.get(server.getServer()).setReach(server.getServer(), s.uuid(), clamped);
                    }

                    return;
                }
            }
        }
    }

    public void setSiteMode(Player player, int siteId, Strela10Entity.Mode mode) {
        AirDefence d = this.site(player, siteId);
        if (d != null) {
            d.setMode(mode);
        }
    }

    public void setAllModes(Player player, Strela10Entity.Mode mode) {
        for (AirDefence d : this.sites(player)) {
            d.setMode(mode);
        }
    }

    public void designate(Player player, int siteId, int munitionId) {
        if (munitionId < 0) {
            AirDefence d = this.site(player, siteId);
            if (d != null) {
                d.designate(-1);
            }
        } else {
            Entity m = this.airPicture(player).stream().filter(x -> x.getId() == munitionId).findFirst().orElse(null);
            boolean jet = m == null;
            if (jet) {
                m = this.jets(player).stream().filter(x -> x.getId() == munitionId).findFirst().orElse(null);
            }

            if (m != null) {
                Entity target = m;
                AirDefence d = (siteId >= 0
                        ? Stream.ofNullable(this.site(player, siteId))
                        : this.sites(player).stream().filter(s -> ready(s) && s.entity().distanceTo(target) <= s.reach()))
                    .filter(s -> !jet || s.takesJets())
                    .min(Comparator.comparingDouble(s -> s.entity().distanceToSqr(target)))
                    .orElse(null);
                if (d == null) {
                    player.displayClientMessage(Component.translatable("message.irondrone.command_post.nobody").withStyle(ChatFormatting.RED), true);
                } else {
                    d.designate(target.getId());
                }
            }
        }
    }

    public void deploy(Player player, int id, boolean up) {
        for (Entity e : this.jammers(player)) {
            if (e.getId() == id) {
                if (e instanceof RepellentEntity r) {
                    if (!r.deploy(up) && up && r.stance() == RadarTruckEntity.Stance.STOWED) {
                        player.displayClientMessage(Component.translatable("message.irondrone.radar.stop_first").withStyle(ChatFormatting.YELLOW), true);
                    }
                } else if (e instanceof JammerEntity j) {
                    j.switchOn(up);
                }

                return;
            }
        }

        for (RadarTruckEntity rx : this.radars(player)) {
            if (rx.getId() == id) {
                if (!rx.deploy(up) && up && !rx.radarUp()) {
                    player.displayClientMessage(Component.translatable("message.irondrone.radar.stop_first").withStyle(ChatFormatting.YELLOW), true);
                }

                return;
            }
        }

        if (this.site(player, id) instanceof CannonAirDefence c && c.needsDeploying()) {
            c.deploy(up);
        }
    }

    public boolean autoAssign() {
        return (Boolean)this.entityData.get(DATA_AUTO);
    }

    public void setAuto(boolean on) {
        this.entityData.set(DATA_AUTO, on);
    }

    private void assign() {
        List<AirDefence> sites = this.commanded();
        List<GuidedMunition> picture = this.airPicture(null);
        Set<Integer> inSight = new HashSet<>();

        for (GuidedMunition m : picture) {
            inSight.add(m.getId());
        }

        for (Su24mEntity jet : this.jets(null)) {
            inSight.add(jet.getId());
        }

        Set<Integer> ordered = new HashSet<>();

        for (AirDefence d : sites) {
            if (d.operator() == null && d.designated() >= 0 && (!ready(d) || !inSight.contains(d.designated()))) {
                d.designate(-1);
            }

            if (d.designated() >= 0) {
                ordered.add(d.designated());
            }
        }

        for (GuidedMunition m : picture.stream()
            .filter(mx -> !this.friendly(null, mx))
            .filter(mx -> this.rules().anyEngages(mx))
            .filter(mx -> !ordered.contains(mx.getId()))
            .sorted(Comparator.comparingDouble(mx -> this.distanceToSqr(mx)))
            .toList()) {
            boolean fast = AirDefence.fast(m);
            AirDefence best = sites.stream()
                .filter(
                    dx -> dx.operator() == null
                        && dx.designated() < 0
                        && !AirDefence.ours(dx, m)
                        && ready(dx)
                        && dx.mode() != Strela10Entity.Mode.OFF
                        && dx.entity().distanceTo(m) <= dx.reach()
                        && this.rules().engages(dx.siteKind(), m)
                )
                .min(
                    Comparator.<AirDefence>comparingInt(dx -> !AirDefence.gun(dx.siteKind()) == fast ? 0 : 1)
                        .thenComparingDouble(dx -> dx.entity().distanceToSqr(m))
                )
                .orElse(null);
            if (best != null) {
                best.designate(m.getId());
            }
        }
    }

    private List<AirDefence> commanded() {
        return new ArrayList<>(
            AirDefence.LOADED
                .stream()
                .filter(d -> !d.entity().isRemoved() && d.entity().level() == this.level() && (d.owner() == null || d.owner().equals(this.owner())))
                .toList()
        );
    }

    public FireRules rules() {
        return FireRules.unpack((Long)this.entityData.get(DATA_RULES)).withOwn(((CompoundTag)this.entityData.get(DATA_RULES_OWN)).getLongArray("Rows"));
    }

    public void setRules(FireRules rules) {
        this.entityData.set(DATA_RULES, rules.pack());
        CompoundTag rows = new CompoundTag();
        rows.putLongArray("Rows", rules.own());
        this.entityData.set(DATA_RULES_OWN, rows);

        for (AirDefence d : this.commanded()) {
            d.setRules(rules);
        }
    }

    private static boolean ready(AirDefence d) {
        return !(d.entity() instanceof GroundVehicle v && v.isWreck())
            && d.mode() != Strela10Entity.Mode.OFF
            && d.ammo() > 0
            && !(d instanceof CannonAirDefence c && c.needsDeploying() && !c.deployed());
    }

    @Override
    protected boolean useOther(Player player, Vec3 from, Vec3 to, double nearer) {
        for (AABB shutter : NO_SHUTTERS) {
            if (hit(shutter, from, to) < nearer) {
                if (!this.level().isClientSide) {
                    this.closeShutters(!this.shuttersClosed());
                }

                return true;
            }
        }

        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Shutters", this.shuttersClosed());
        tag.putBoolean("Auto", this.autoAssign());
        tag.putLong("Rules", this.rules().pack());
        tag.putLongArray("RulesOwn", this.rules().own());
        tag.putBoolean("AutoAlerts", this.autoAlerts());
        tag.putByte("Alert", (Byte)this.entityData.get(DATA_ALERT));
        tag.putLong("AlertAt", this.alertAt);
        tag.putByte("Voice", this.voice());
        tag.putBoolean("OwnAlerts", this.ownAlerts());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SHUTTERS, tag.getBoolean("Shutters"));
        this.entityData.set(DATA_AUTO, !tag.contains("Auto") || tag.getBoolean("Auto"));
        this.entityData.set(DATA_RULES, tag.contains("Rules") ? FireRules.unpack(tag.getLong("Rules")).pack() : FireRules.DEFAULT.pack());
        CompoundTag rows = new CompoundTag();
        rows.putLongArray("Rows", tag.getLongArray("RulesOwn"));
        this.entityData.set(DATA_RULES_OWN, rows);
        this.entityData.set(DATA_AUTO_ALERTS, tag.getBoolean("AutoAlerts"));
        this.entityData.set(DATA_ALERT, tag.getByte("Alert"));
        this.alertAt = tag.getLong("AlertAt");
        this.entityData.set(DATA_VOICE, tag.getByte("Voice"));
        this.entityData.set(DATA_OWN_ALERTS, tag.getBoolean("OwnAlerts"));
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        RawAnimation shut = RawAnimation.begin().thenPlayAndHold(this.anim("shutters_close"));
        RawAnimation unshut = RawAnimation.begin().thenPlayAndHold(this.anim("shutters_open"));
        controllers.add(
            new AnimationController(
                    this,
                    "shutters",
                    0,
                    state -> !this.isWreck() && (this.shuttersUsed || this.shuttersClosed())
                        ? state.setAndContinue(this.shuttersClosed() ? shut : unshut)
                        : PlayState.STOP
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }
}
