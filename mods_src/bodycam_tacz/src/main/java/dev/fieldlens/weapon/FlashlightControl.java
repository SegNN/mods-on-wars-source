package dev.fieldlens.weapon;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.ModPresence;
import dev.fieldlens.RendererReload;
import dev.fieldlens.WeaponDynamicsBridge;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.IEventBus;

public final class FlashlightControl {
    public static KeyMapping TOGGLE;
    private static final AutomaticLight automatic = new AutomaticLight();
    private static final LightViewSession viewSession = new LightViewSession();
    private static final Map<ResourceLocation, Boolean> moduleTypes = new HashMap<>();
    private static long moduleGeneration = Long.MIN_VALUE;

    private static KeyMapping createKey() {
        return new KeyMapping("key.bodycam.weapon_light", KeyConflictContext.IN_GAME, Type.KEYSYM, 75, "key.categories.bodycam.weapon");
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            TOGGLE = createKey();
            e.register(TOGGLE);
        });
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == Stage.AFTER_LEVEL) {
                LensRenderer.lightBeforeScopeCapture();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientTickEvent e) -> {
            if (e.phase == Phase.END) {
                Minecraft mc = Minecraft.getInstance();
                if (viewSession.update(mc.player, mc.level, mc.options.getCameraType().ordinal(), RendererReload.completed)) {
                    TaczLaserIntegration.resetView();
                    MuzzleLight.clear();
                    TaczMuzzleAlignment.invalidateEmitter();
                    BuiltinFlashlight.invalidateTarget();
                    if (viewSession.resourcesChanged()) {
                        Runnable release = WeaponDynamicsBridge::closeLight;
                        if (RenderSystem.isOnRenderThread()) {
                            release.run();
                        } else {
                            RenderSystem.recordRenderCall(release::run);
                        }
                    }
                }

                if (mc.level != null && mc.player != null) {
                    while (TOGGLE != null && TOGGLE.consumeClick()) {
                        if (mc.screen == null) {
                            toggle();
                            ExperimentalAim.config.save();
                            mc.player.displayClientMessage(modeLabel(), true);
                        }
                    }

                    int light = mc.level.getMaxLocalRawBrightness(BlockPos.containing(mc.player.getEyePosition()));
                    automatic.update(light, canIlluminate() && !GunViewState.customizing(), 0.05, ExperimentalAim.config.lightMode);
                } else {
                    automatic.reset();
                }
            }
        });
    }

    public static boolean installed() {
        return ModPresence.loaded("tacz");
    }

    public static ResourceLocation module() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getMainHandItem().getItem() instanceof IGun gun) {
            ItemStack var4 = p.getMainHandItem();
            ResourceLocation id = gun.getAttachmentId(var4, AttachmentType.LASER);
            if (!validModule(id)) {
                id = gun.getBuiltInAttachmentId(var4, AttachmentType.LASER);
            }

            return validModule(id) ? id : null;
        } else {
            return null;
        }
    }

    private static boolean validModule(ResourceLocation id) {
        if (id != null && !DefaultAssets.isEmptyAttachmentId(id)) {
            if (moduleGeneration != RendererReload.completed) {
                moduleTypes.clear();
                moduleGeneration = RendererReload.completed;
            }

            return moduleTypes.computeIfAbsent(
                id, key -> TimelessAPI.getCommonAttachmentIndex(key).map(index -> index.getType() == AttachmentType.LASER).orElse(false)
            );
        } else {
            return false;
        }
    }

    public static boolean hasGun() {
        return module() != null;
    }

    public static boolean canIlluminate() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getMainHandItem().getItem() instanceof IGun gun) {
            ItemStack var3 = p.getMainHandItem();
            return validModule(gun.getAttachmentId(var3, AttachmentType.LASER))
                || ExperimentalAim.config.builtInWeaponLight && validModule(gun.getBuiltInAttachmentId(var3, AttachmentType.LASER));
        } else {
            return false;
        }
    }

    public static boolean enabled() {
        return ExperimentalAim.config.lightMode != FlashlightMode.OFF && automatic.amount() > 0.01 && canIlluminate();
    }

    public static double strength() {
        return automatic.amount();
    }

    public static void setEnabled(boolean value) {
        ExperimentalAim.config.lightMode = value ? FlashlightMode.ON : FlashlightMode.OFF;
    }

    public static boolean toggle() {
        FlashlightMode mode = ExperimentalAim.config.lightMode;
        boolean on = mode == FlashlightMode.ON || mode == FlashlightMode.AUTO && automatic.amount() > 0.5;
        ExperimentalAim.config.lightMode = on ? FlashlightMode.OFF : FlashlightMode.ON;
        return true;
    }

    public static void cycleMode() {
        ExperimentalAim.config.lightMode = ExperimentalAim.config.lightMode.next();
    }

    public static void cycleMode(int direction) {
        FlashlightMode[] values = FlashlightMode.values();
        ExperimentalAim.config.lightMode = values[Math.floorMod(ExperimentalAim.config.lightMode.ordinal() + direction, values.length)];
    }

    public static Component modeLabel() {
        return Component.translatable("bodycam.flashlight_switch")
            .append(": ")
            .append(Component.translatable("bodycam.light_mode." + ExperimentalAim.config.lightMode.name().toLowerCase(Locale.ROOT)));
    }

    public static boolean showLaser() {
        return LaserVisibility.showLaser(ExperimentalAim.config.lightMode, automatic.amount(), canIlluminate());
    }
}
