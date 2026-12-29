package dev.fieldlens.weapon;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.animation.AnimationController;
import com.tacz.guns.api.client.animation.ObjectAnimation;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ReloadState.StateType;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import com.tacz.guns.client.resource.GunDisplayInstance;
import dev.fieldlens.FieldLens;
import dev.fieldlens.weapon.compat.TaczReloadState;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class GunActionState {
    private static final MountReturnBlend returnBlend = new MountReturnBlend();
    private static Object player;
    private static Object level;
    private static Object item;
    private static long generation = -1L;
    private static float weight = 1.0F;
    private static boolean busy;
    private static long sampledFrame = -1L;
    private static long sprintFrame = -1L;
    private static float cachedSprint;

    public static boolean busy() {
        refresh();
        return busy;
    }

    public static float weight() {
        return weight;
    }

    public static void update(double dt) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) {
            sampledFrame = ExperimentalAim.frameId();
            LocalPlayer p = mc.player;
            IGun held = p == null ? null : IGun.getIGunOrNull(p.getMainHandItem());
            Object key = held == null ? null : held.getGunId(p.getMainHandItem());
            if (player != p || level != mc.level || !Objects.equals(item, key) || generation != FieldLens.RIG.generation) {
                returnBlend.reset();
                player = p;
                level = mc.level;
                item = key;
                generation = FieldLens.RIG.generation;
            }

            float ready = readiness();
            busy = ready < 0.999F;
            weight = returnBlend.update(ready, dt);
        }
    }

    public static void refresh() {
        if (!Minecraft.getInstance().isPaused() && sampledFrame != ExperimentalAim.frameId()) {
            sampledFrame = ExperimentalAim.frameId();
            float ready = readiness();
            busy = ready < 0.999F;
            weight = returnBlend.update(ready, 0.0);
        }
    }

    private static float readiness() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return 1.0F;
        } else {
            GunDisplayInstance display = (GunDisplayInstance)TimelessAPI.getGunDisplay(p.getMainHandItem()).orElse(null);
            float phase = Float.NaN;
            boolean action = activeFlags();
            if (display != null && display.getAnimationStateMachine() != null) {
                AnimationController controller = display.getAnimationStateMachine().getAnimationController();
                Iterable<Integer> tracks = controller == null ? null : controller.getUpdatingTrackArray();
                if (tracks != null) {
                    int count = 0;

                    for (Integer track : tracks) {
                        if (count++ >= 64) {
                            break;
                        }

                        ObjectAnimationRunner runner = controller.getAnimation(track);
                        if (runner != null) {
                            ObjectAnimationRunner next = runner.getTransitionTo();
                            ObjectAnimation animation = runner.getAnimation();
                            ObjectAnimation nextAnimation = next == null ? null : next.getAnimation();
                            String fromName = animation == null ? null : animation.name;
                            String toName = nextAnimation == null ? null : nextAnimation.name;
                            action |= ActionPoseBlend.actionTrack(fromName, runner.isRunning(), runner.isTransitioning(), toName);
                            float value = NativeActionPhase.readiness(
                                fromName,
                                runner.isRunning(),
                                runner.isTransitioning(),
                                toName,
                                (double)runner.getTransitionProgressNs() / Math.max(1L, runner.getTransitionTimeNs())
                            );
                            if (Float.isFinite(value)) {
                                phase = Float.isFinite(phase) ? Math.min(phase, value) : value;
                            }
                        }
                    }
                }
            }

            return NativeActionPhase.resolve(action, phase);
        }
    }

    public static float sprintWeight() {
        if (sprintFrame != ExperimentalAim.frameId() && !Minecraft.getInstance().isPaused()) {
            sprintFrame = ExperimentalAim.frameId();
            return cachedSprint = readSprint();
        } else {
            return cachedSprint;
        }
    }

    private static float readSprint() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return 0.0F;
        } else {
            GunDisplayInstance display = (GunDisplayInstance)TimelessAPI.getGunDisplay(p.getMainHandItem()).orElse(null);
            if (display != null && display.getAnimationStateMachine() != null) {
                AnimationController controller = display.getAnimationStateMachine().getAnimationController();
                Iterable<Integer> tracks = controller == null ? null : controller.getUpdatingTrackArray();
                if (tracks == null) {
                    return 0.0F;
                } else {
                    float amount = 0.0F;
                    int count = 0;

                    for (Integer track : tracks) {
                        if (count++ >= 64) {
                            break;
                        }

                        ObjectAnimationRunner runner = controller.getAnimation(track);
                        if (runner != null) {
                            ObjectAnimationRunner next = runner.getTransitionTo();
                            ObjectAnimation animation = runner.getAnimation();
                            ObjectAnimation nextAnimation = next == null ? null : next.getAnimation();
                            String fromName = animation == null ? null : animation.name;
                            String toName = nextAnimation == null ? null : nextAnimation.name;
                            boolean from = containsSprint(fromName);
                            boolean to = containsSprint(toName);
                            float t = runner.isTransitioning()
                                ? (float)Math.max(0.0, Math.min(1.0, (double)runner.getTransitionProgressNs() / Math.max(1L, runner.getTransitionTimeNs())))
                                : 0.0F;
                            t = t * t * (3.0F - 2.0F * t);
                            if (runner.isTransitioning()) {
                                amount = Math.max(amount, (from ? 1.0F - t : 0.0F) + (to ? t : 0.0F));
                            } else if (from && !runner.isStopped()) {
                                amount = 1.0F;
                            }
                        }
                    }

                    return amount;
                }
            } else {
                return 0.0F;
            }
        }
    }

    private static boolean activeFlags() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && TaczCompatibility.holdingGun()) {
            LocalPlayerDataHolder data = IClientPlayerGunOperator.fromLocalPlayer(p).getDataHolder();
            IGunOperator sync = IGunOperator.fromLivingEntity(p);
            ReloadState reload = sync.getSynReloadState();
            return TaczReloadState.starting(data)
                || data.isBolting
                || sync.getSynIsBolting()
                || sync.getSynDrawCoolDown() > 0L
                || sync.getSynMeleeCoolDown() > 0L
                || reload != null && reload.getStateType() != StateType.NOT_RELOADING;
        } else {
            return false;
        }
    }

    private static boolean containsSprint(String name) {
        if (name == null) {
            return false;
        } else {
            for (int i = 0; i <= name.length() - 6; i++) {
                if (name.regionMatches(true, i, "sprint", 0, 6)) {
                    return true;
                }
            }

            return false;
        }
    }
}
