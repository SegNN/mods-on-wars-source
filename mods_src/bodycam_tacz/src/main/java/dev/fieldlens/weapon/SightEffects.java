package dev.fieldlens.weapon;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.MotionContext;
import dev.fieldlens.MotionModel.Input;
import dev.fieldlens.MotionModel.Pose;
import java.lang.ref.WeakReference;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.LogicalSide;

public final class SightEffects {
    private static final SightMotion motion = new SightMotion();
    private static final ReadyMotion hold = new ReadyMotion();
    private static long generation = -1L;
    private static WeakReference<Object> player = new WeakReference<>(null);
    private static WeakReference<Object> level = new WeakReference<>(null);
    private static Object gun;

    private SightEffects() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(SightEffects::fire);
    }

    private static void fire(GunFireEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getLogicalSide() == LogicalSide.CLIENT
            && event.getShooter() == mc.player
            && mc.player != null
            && !mc.isPaused()
            && FieldLens.active()
            && GunCompatibility.holdingGun()) {
            motion.fire();
        }
    }

    public static void update(double dt) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        IGun held = p == null ? null : IGun.getIGunOrNull(p.getMainHandItem());
        Object key = held == null ? null : held.getGunId(p.getMainHandItem());
        if (player.get() != p || level.get() != mc.level || !Objects.equals(gun, key) || generation != FieldLens.RIG.generation) {
            motion.reset();
            hold.reset();
            player = new WeakReference<>(p);
            level = new WeakReference<>(mc.level);
            gun = key;
            generation = FieldLens.RIG.generation;
        }

        if (p != null && held != null && FieldLens.active() && mc.options.getCameraType().isFirstPerson()) {
            double vx = (p.getX() - p.xo) * 20.0;
            double vz = (p.getZ() - p.zo) * 20.0;
            Input input = new Input(
                Math.hypot(vx, vz),
                0.0,
                p.getDeltaMovement().y,
                p.getYRot(),
                p.getXRot(),
                p.onGround(),
                p.isSprinting(),
                p.isCrouching(),
                p.getAbilities().flying || p.isFallFlying() || p.isPassenger(),
                0.0,
                p.getY()
            );
            ExperimentalConfig c = ExperimentalAim.config;
            motion.setRecoilReturnSpeed(c.adsReturnSpeed);
            FieldLens.RIG.handBreathing = motion.update(
                input,
                new MotionContext(p.isInWater(), p.isUnderWater(), p.isSwimming(), p.onClimbable(), p.hurtTime),
                mc.isPaused() ? 0.0 : dt,
                GunCompatibility.adsWeight(),
                SightMotion.breathingStrength(FieldLens.settings().breathing, c.adsBreathing),
                c.adsSway,
                c.adsRecoil,
                FieldLens.RIG.handBreathing
            );
            Pose a = FieldLens.RIG.handBreathing;
            Pose b = hold.update(
                input.speed(),
                input.sprinting(),
                GunCompatibility.adsWeight(),
                motion.effort(),
                mc.isPaused() ? 0.0 : dt,
                c.settling,
                c.gripAdjust,
                c.weaponReturnSpeed
            );
            FieldLens.RIG.handBreathing = new Pose(a.pitch() + b.pitch(), a.yaw(), a.roll() + b.roll(), a.vertical() + b.vertical(), a.lateral() + b.lateral());
        }
    }
}
