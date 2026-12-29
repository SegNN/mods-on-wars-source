package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import com.irondrone.mission.Squads;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface AirDefence extends Packable {
    byte STRELA = 0;
    byte GEPARD = 1;
    byte SKYNEX = 2;
    byte DERIVATSIYA = 3;
    byte TOR = 4;
    byte ROLAND = 5;
    byte PANTSIR = 6;
    byte SHILKA = 7;
    byte TUNGUSKA = 8;
    byte AVENGER = 9;
    byte BUK = 17;
    byte BUK_M3 = 18;
    byte IRIS_T = 20;
    byte S300 = 21;
    byte PATRIOT = 24;
    byte OSA = 28;
    byte PANTSIR_SA = 29;
    byte TECHNICAL = 27;
    Set<AirDefence> LOADED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    int PER_TARGET = 3;
    double SEARCH_BEYOND = 1.25;

    static boolean gun(byte kind) {
        return kind != 0
            && kind != 4
            && kind != 5
            && kind != 9
            && kind != 17
            && kind != 18
            && kind != 20
            && kind != 21
            && kind != 24
            && kind != 28
            && kind != 29;
    }

    static byte rulesRow(byte kind) {
        return kind != 4
                && kind != 5
                && kind != 6
                && kind != 8
                && kind != 9
                && kind != 17
                && kind != 18
                && kind != 20
                && kind != 21
                && kind != 24
                && kind != 28
                && kind != 29
            ? (kind == 7 ? 1 : kind)
            : 0;
    }

    static double engageRange(byte kind) {
        return switch (kind) {
            case 0 -> 1000.0;
            default -> 800.0;
            case 3 -> 1000.0;
            case 4 -> 1400.0;
            case 5 -> 1400.0;
            case 6 -> 1600.0;
            case 8 -> 1200.0;
            case 9 -> 900.0;
            case 17 -> 3000.0;
            case 18 -> 4000.0;
            case 20 -> 3000.0;
            case 21 -> 6000.0;
            case 24 -> 6500.0;
            case 27 -> 450.0;
            case 28 -> 1500.0;
            case 29 -> 1600.0;
        };
    }

    static int maxAmmo(byte kind) {
        return switch (kind) {
            case 0 -> 4;
            default -> 640;
            case 2 -> 252;
            case 3 -> 148;
            case 4 -> 8;
            case 5 -> 2;
            case 6 -> 500;
            case 7 -> 1000;
            case 8 -> 1000;
            case 9 -> 8;
            case 17 -> 4;
            case 18 -> 6;
            case 20 -> 8;
            case 21 -> 4;
            case 24 -> 4;
            case 27 -> 200;
            case 28 -> 6;
            case 29 -> 18;
        };
    }

    static String nameKey(byte kind) {
        return switch (kind) {
            case 1 -> "gui.irondrone.map.site.gepard";
            case 2 -> "gui.irondrone.map.site.skynex";
            case 3 -> "gui.irondrone.map.site.derivatsiya";
            case 4 -> "gui.irondrone.map.site.tor";
            case 5 -> "gui.irondrone.map.site.roland";
            case 6 -> "gui.irondrone.map.site.pantsir";
            case 7 -> "gui.irondrone.map.site.shilka";
            case 8 -> "gui.irondrone.map.site.tunguska";
            case 9 -> "gui.irondrone.map.site.avenger";
            default -> "gui.irondrone.map.site";
            case 17 -> "gui.irondrone.map.site.buk";
            case 18 -> "gui.irondrone.map.site.buk_m3";
            case 20 -> "gui.irondrone.map.site.iris_t";
            case 21 -> "gui.irondrone.map.site.s300";
            case 24 -> "gui.irondrone.map.site.patriot";
            case 27 -> "gui.irondrone.map.site.hilux_m2";
            case 28 -> "gui.irondrone.map.site.osa";
            case 29 -> "gui.irondrone.map.site.pantsir_sa";
        };
    }

    default Entity entity() {
        return (Entity)this;
    }

    byte siteKind();

    Strela10Entity.Mode mode();

    void setMode(Strela10Entity.Mode var1);

    int ammo();

    int maxAmmo();

    int reserve();

    default int maxReserve() {
        return this.maxAmmo() * 2;
    }

    int resupply(int var1);

    void setReserve(int var1);

    static int crateRounds(byte kind) {
        return switch (kind) {
            case 0, 4, 5, 9, 17, 18, 20, 21, 24, 28, 29 -> 1;
            default -> 160;
            case 2 -> 63;
            case 3 -> 37;
            case 6 -> 125;
            case 7 -> 250;
            case 8 -> 250;
            case 27 -> 100;
        };
    }

    float bearing();

    @Nullable
    UUID owner();

    @Nullable
    Player operator();

    @Override
    void packUp();

    void trigger(Player var1, boolean var2);

    double reach();

    @Nullable
    GuidedMunition currentTarget();

    @Nullable
    default Entity engagedTarget() {
        return this.currentTarget();
    }

    void designate(int var1);

    int designated();

    default boolean takesJets() {
        return FireRules.possible(this.siteKind(), MunitionTypes.SU24M);
    }

    @Nullable
    static Su24mEntity standingJet(AirDefence site, int id) {
        return id >= 0 && site.takesJets() && GuidedMunition.entity(site.entity().level(), id) instanceof Su24mEntity jet && jet.targetable() ? jet : null;
    }

    @Nullable
    static Su24mEntity orderedJet(AirDefence site, Vec3 eye, double range) {
        Su24mEntity jet = standingJet(site, site.designated());
        return jet != null && jet.middle().distanceTo(eye) <= range && Ballistics.clearLine(site.entity().level(), eye, jet.middle(), site.entity())
            ? jet
            : null;
    }

    FireRules rules();

    void setRules(FireRules var1);

    default double gunRange() {
        return this.reach();
    }

    default boolean holdFire(double distance) {
        FireRules.Economy e = this.rules().economy();
        return distance > (gun(this.siteKind()) ? this.gunRange() * e.gunReach : this.reach() * e.missileReach);
    }

    static boolean wanted(AirDefence self, GuidedMunition m) {
        if (self.rules().engages(self.siteKind(), m) && noticed(self, m) && m.noticedBy(self.entity())) {
            int most = self.rules().economy().oneEach ? 1 : 3;
            int on = 0;
            Entity me = self.entity();

            for (AirDefence other : List.copyOf(LOADED)) {
                Entity e = other.entity();
                if (other != self
                    && !e.isRemoved()
                    && e.level() == me.level()
                    && e.getId() < me.getId()
                    && Objects.equals(other.owner(), self.owner())
                    && other.currentTarget() == m) {
                    if (++on >= most) {
                        return false;
                    }
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static boolean noticed(AirDefence self, GuidedMunition m) {
        byte kind = self.siteKind();
        double reach = self.reach() * 1.25 * Signature.of(m).visibility(kind != 0 && kind != 9);
        return m.distanceToSqr(self.entity()) <= reach * reach;
    }

    static boolean fast(GuidedMunition m) {
        return m.jetEngine()
            || m instanceof BanderolEntity
            || m instanceof StormShadowEntity
            || m instanceof TaurusEntity
            || m instanceof Kh101Entity
            || m.getDeltaMovement().length() > 2.0;
    }

    static boolean standing(Level level, int id) {
        return id >= 0 && GuidedMunition.entity(level, id) instanceof GuidedMunition m && m.isFlying() && m.getState() != GuidedMunition.State.FALLING;
    }

    @Nullable
    static GuidedMunition ordered(Entity site, int id, Vec3 eye, double range, Predicate<GuidedMunition> sees) {
        return standing(site.level(), id)
                && GuidedMunition.entity(site.level(), id) instanceof GuidedMunition m
                && !FireRules.never(m)
                && m.getBoundingBox().getCenter().distanceTo(eye) <= range
                && sees.test(m)
            ? m
            : null;
    }

    static double heightOverGround(Entity target) {
        BlockPos at = target.blockPosition();
        return MunitionChunkLoader.loaded(target.level(), at)
            ? target.getY() - target.level().getHeight(Types.MOTION_BLOCKING, at.getX(), at.getZ())
            : target.getY() - target.level().getMinBuildHeight();
    }

    static boolean ours(AirDefence site, GuidedMunition m) {
        return ours(site, m.ownerId());
    }

    static boolean ours(AirDefence site, @Nullable UUID by) {
        if (by == null) {
            return false;
        } else {
            Player at = site.operator();
            if (!by.equals(site.owner()) && (at == null || !by.equals(at.getUUID()))) {
                MinecraftServer server = site.entity().level().getServer();
                return Squads.allied(server, by, site.owner()) || at != null && Squads.allied(server, by, at.getUUID());
            } else {
                return true;
            }
        }
    }
}
