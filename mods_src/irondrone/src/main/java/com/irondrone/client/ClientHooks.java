package com.irondrone.client;

import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.FlareEntity;
import com.irondrone.entity.Fragments;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.ShellEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.item.MissionPlan;
import com.irondrone.item.StrikePlan;
import com.irondrone.item.TabletLink;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.network.StrelaCommandPayload;
import com.irondrone.registry.ModSounds;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openTablet(InteractionHand hand, @Nullable TabletLink link, MissionPlan plan, StrikePlan strike) {
        Minecraft.getInstance().setScreen(new TabletScreen(hand, link, plan, strike));
    }

    public static void openMarkings(Entity vehicle) {
        Minecraft.getInstance().setScreen(new MarkingScreen(vehicle));
    }

    public static boolean openOperator(DroneOperatorEntity man) {
        if (!SquadClient.commands(man.owner())) {
            return false;
        } else {
            RadialMenu.openFor(man);
            return true;
        }
    }

    public static void yolkaSpin(Entity holder, BooleanSupplier on) {
    }

    public static void launcherAim(int player, byte state) {
        ManpadsClient.others(player, state);
    }

    public static void hint(Component message) {
        Notices.show(message);
    }

    public static float[] driverInput() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return new float[3];
        } else {
            Input in = player.input;
            return new float[]{Math.signum(in.forwardImpulse), Math.signum(in.leftImpulse), in.jumping ? 1.0F : 0.0F};
        }
    }

    public static void crashed(int vehicle, byte arg) {
        PacketDistributor.sendToServer(new StrelaCommandPayload(vehicle, (byte)10, arg), new CustomPacketPayload[0]);
    }

    public static boolean chaffKey() {
        return JetClient.CHAFF.isDown() && Minecraft.getInstance().screen == null;
    }

    public static void flareTick(FlareEntity flare) {
        FlareRenderer.tick(flare);
    }

    public static void jetTick(Su24mEntity jet) {
        JetClient.jetTick(jet);
    }

    public static void airburst(double x, double y, double z, float size) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            MunitionEffects.airburst(level, new Vec3(x, y, z), size);
        }
    }

    public static void cookOffStart(ContainerEntity store) {
        CookOff.start(store.level(), store.position(), store.goingUpSize());
    }

    public static void cookOffTick(ContainerEntity store, int t) {
        CookOff.tick(store.level(), store.position(), t, store.goingUpTicks(), store.goingUpSize());
    }

    public static void shards(Vec3 from, BlockPos window, BlockState glass, int windows) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            MunitionEffects.shards(level, from, window, glass, windows);
        }
    }

    public static void impact(Vec3 at, Vec3 normal, boolean metal, boolean explosive, @Nullable BlockState ground, float size) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            MunitionEffects.impact(level, at, normal, metal, explosive, ground, size);
        }
    }

    public static void vehicleTick(GroundVehicle vehicle) {
        VehicleEffects.tick(vehicle);
        VehicleEngineSound.keepRunning(vehicle, (SoundEvent)ModSounds.DERIVATSIYA_ENGINE.get());
    }

    public static void gepardShot(GepardEntity gepard, boolean right, boolean tracer) {
        Vec3 m = gepard.muzzle(right);
        MunitionEffects.cannonShot(gepard.level(), m, gepard.gunDirection(), tracer);
        ClientSounds.cannon(gepard, m.x, m.y, m.z);
    }

    public static void cannonShot(Entity gun, Vec3 muzzle, Vec3 dir, boolean tracer) {
        boolean heavy = gun instanceof DerivatsiyaEntity;
        boolean mg = gun instanceof TechnicalEntity;
        if (mg) {
            MunitionEffects.mgShot(gun.level(), muzzle, dir, tracer, 44.0, 900.0);
            ClientSounds.cannon(gun, muzzle.x, muzzle.y, muzzle.z, gunSounds(gun));
        } else {
            MunitionEffects.cannonShot(gun.level(), muzzle, dir, tracer, heavy ? 50.0 : (mg ? 44.0 : 58.0), heavy ? 1200.0 : (mg ? 900.0 : 1000.0));
            ClientSounds.cannon(gun, muzzle.x, muzzle.y, muzzle.z, gunSounds(gun));
        }
    }

    private static ClientSounds.GunSounds gunSounds(Entity gun) {
        return gun instanceof TechnicalEntity
            ? ClientSounds.MG_50
            : (
                gun instanceof DerivatsiyaEntity
                    ? ClientSounds.CANNON_57
                    : (gun instanceof SkynexEntity && !(gun instanceof PantsirEntity) ? ClientSounds.CANNON_SKYNEX : ClientSounds.CANNON_35)
            );
    }

    public static void munitionTracked(GuidedMunition munition) {
        FarDrones.realCame(munition);
    }

    public static void munitionUntracked(GuidedMunition munition) {
        FarDrones.realGone(munition);
    }

    public static boolean flown(Entity flying) {
        return FarDrones.fly(flying);
    }

    public static void munitionTick(GuidedMunition munition) {
        DroneWrecks.tick(munition);
        MunitionEffects.tick(munition);
        EngineSound.keepPlaying(munition);
    }

    public static void motorSmoke(Entity source, double lift, double back, double size, double flame) {
        SmokeTrails.feed(source, lift, back, size, flame);
    }

    public static void motorSmoke(Entity source, double lift, double back, double size, double flame, double thick) {
        SmokeTrails.feed(source, lift, back, size, flame, thick);
    }

    public static void motorSmoke(Entity source, double lift, double back, double size, double flame, double thick, double dense) {
        SmokeTrails.feed(source, lift, back, size, flame, thick, dense);
    }

    public static void strelaMissileTick(StrelaMissileEntity missile) {
        MissileSound.keepPlaying(missile);
    }

    public static void missileTracked(StrelaMissileEntity missile) {
        FarDrones.missileCame(missile);
    }

    public static void missileUntracked(StrelaMissileEntity missile) {
        FarDrones.missileGone(missile);
    }

    @Nullable
    public static Entity standIn(int id) {
        return FarDrones.standIn(id);
    }

    public static void missileWentOff(int id) {
        FarDrones.wentOff(id);
    }

    public static void distantSound(DistantSoundPayload p) {
        ClientLevel level = Minecraft.getInstance().level;
        boolean unseen = level != null && (p.source() < 0 || level.getEntity(p.source()) == null);
        Vec3 at = new Vec3(p.x(), p.y(), p.z());
        if (p.kind() == 1) {
            ClientSounds.launch(p.x(), p.y(), p.z());
        } else if (p.kind() == 4) {
            ClientSounds.droneLaunch(p.x(), p.y(), p.z());
        } else if (p.kind() == 6) {
            ClientSounds.himarsLaunch(p.x(), p.y(), p.z());
        } else if (p.kind() == 9) {
            ClientSounds.samLaunch(false, p.x(), p.y(), p.z());
        } else if (p.kind() == 10) {
            ClientSounds.samLaunch(true, p.x(), p.y(), p.z());
        } else if (p.kind() == 11) {
            ClientSounds.stingerLaunch(p.x(), p.y(), p.z());
        } else if (p.kind() == 7) {
            ClientSounds.howitzer(p.x(), p.y(), p.z(), p.power());
        } else if (p.kind() != 2 && p.kind() != 3 && p.kind() != 5 && p.kind() != 13) {
            if (p.kind() == 12 && p.power() <= 0.0F) {
                if (unseen && p.source() >= 0) {
                    FarDrones.wentOff(p.source());
                }
            } else if (p.kind() == 12) {
                if (unseen && p.source() >= 0) {
                    FarDrones.wentOff(p.source());
                }

                float size = p.power() >= 3.0F ? 2.4F : (p.power() >= 2.0F ? 1.2F : 0.45F);
                if (AirIntercepts.burst(at, size, true)) {
                    ClientSounds.intercept(p.x(), p.y(), p.z(), size);
                }
            } else {
                if (p.kind() == 8) {
                    ClientSounds.shellBlast(p.x(), p.y(), p.z(), p.power());
                } else {
                    ClientSounds.explosion(p.x(), p.y(), p.z(), p.power(), p.dx() > 0.0F);
                }

                if (unseen && p.source() >= 0) {
                    FarDrones.wentOff(p.source());
                    boolean shell = p.kind() == 8;
                    boolean big = !shell && p.dx() > 0.0F;
                    MunitionEffects.blast(level, at, p.power(), null, p.dy() > 0.0F, !shell && (p.dz() == 0.0F || big), big && p.dx() > 1.5F);
                }
            }
        } else if (unseen) {
            boolean mg = p.kind() == 13;
            ClientSounds.cannon(
                p.source(),
                p.x(),
                p.y(),
                p.z(),
                p.kind() == 3 ? ClientSounds.CANNON_57 : (p.kind() == 5 ? ClientSounds.CANNON_SKYNEX : (mg ? ClientSounds.MG_50 : ClientSounds.CANNON_35))
            );
            Vec3 dir = new Vec3(p.dx(), p.dy(), p.dz());
            if (dir.lengthSqr() > 1.0E-6) {
                boolean heavy = p.kind() == 3;
                MunitionEffects.farShot(level, at, dir.normalize(), p.power() > 0.0F, heavy ? 50.0 : (mg ? 44.0 : 58.0), heavy ? 1200.0 : (mg ? 900.0 : 1000.0));
            }
        }
    }

    public static void munitionEvent(GuidedMunition munition, byte event) {
        MunitionEffects.event(munition, event);
    }

    public static void himarsLaunch(Level level, Vec3 tube, Vec3 dir, double length, Vec3 ground) {
        MunitionEffects.himarsLaunch(level, tube, dir, length, ground);
    }

    public static void patriotLaunch(Level level, Vec3 mouth, Vec3 dir, double length, Vec3 ground) {
        MunitionEffects.patriotLaunch(level, mouth, dir, length, ground);
    }

    public static void s300Launch(Level level, Vec3 mouth, Vec3 dir, Vec3 ground) {
        MunitionEffects.s300Launch(level, mouth, dir, ground);
    }

    public static void coldIgnite(Level level, Vec3 nozzle, Vec3 dir, float size) {
        MunitionEffects.coldIgnite(level, nozzle, dir, size);
    }

    public static void tubeKick(Level level, Vec3 mouth, Vec3 dir, double back) {
        MunitionEffects.tubeKick(level, mouth, dir, back);
    }

    public static void coldThrow(Level level, Vec3 mouth, Vec3 dir, Vec3 ground, float size) {
        MunitionEffects.coldThrow(level, mouth, dir, ground, size);
    }

    public static void noseJets(Level level, Vec3 nose, Vec3 push, float size) {
        MunitionEffects.noseJets(level, nose, push, size);
    }

    public static void howitzerShot(Level level, Vec3 muzzle, Vec3 dir, Vec3 ground) {
        MunitionEffects.howitzerShot(level, muzzle, dir, ground);
    }

    public static void concussion(float suppressed, float stunned) {
        Concussion.hit(suppressed, stunned);
    }

    public static void fragments(double x, double y, double z, long seed, byte kind) {
        Level level = Minecraft.getInstance().level;
        Fragments.Kind[] kinds = Fragments.Kind.values();
        if (level != null && kind >= 0 && kind < kinds.length) {
            MunitionEffects.fragments(level, new Vec3(x, y, z), seed, kinds[kind]);
        }
    }

    public static void fallMark(double x, double z) {
        FirePanelScreen.fallMark(x, z);
    }

    public static void collapse(Vec3 foot, double hx, double hz, double fail, double height, BlockState dust) {
        PixelBlasts.collapse(foot, hx, hz, fail, height, dust);
    }

    public static void ballisticUntracked(HimarsRocketEntity missile) {
        FarBallistics.untracked(missile);
    }

    public static void ballisticGone(int id) {
        FarBallistics.gone(id);
    }

    public static void roundAdded(Entity round) {
        ShellFlight.add(round);
    }

    public static void shellTick(ShellEntity shell) {
        ShellWhistle.listen(shell);
    }

    public static void clusterOpen(Level level, Vec3 at) {
        MunitionEffects.clusterOpen(level, at);
    }

    public static void rocketMotor(Level level, Vec3 was, Vec3 now, Vec3 forward, int flown, float thrust) {
        MunitionEffects.rocketMotor(level, was, now, forward, flown, thrust);
    }

    public static void missileLaunch(Level level, Vec3 tube, Vec3 dir, Vec3 ground) {
        MunitionEffects.missileLaunch(level, tube, dir, ground);
    }

    public static void vehicleParticle(Entity vehicle, String effect, @Nullable String locator) {
        if (BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.tryParse(effect)) instanceof SimpleParticleType type) {
            if (locator != null
                && !locator.isEmpty()
                && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(vehicle) instanceof GeoEntityRenderer<?> renderer
                && renderer.getGeoModel().getBone(locator).isPresent()) {
                WreckBursts.queue(vehicle, type, locator);
            } else {
                WreckBursts.spawn(vehicle, type, WreckBursts.over(vehicle));
            }
        }
    }

    public static void blast(Level level, Vec3 c, float power) {
        MunitionEffects.blast(level, c, power, null);
    }
}
