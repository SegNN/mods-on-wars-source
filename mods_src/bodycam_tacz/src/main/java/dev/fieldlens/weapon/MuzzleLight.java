package dev.fieldlens.weapon;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.modifier.JsonProperty;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.resource.index.CommonAttachmentIndex;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.LogicalSide;

public final class MuzzleLight {
    public static int acceptedShots;
    public static final FlashPulsePool PULSES = new FlashPulsePool();
    private static Object world;

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(MuzzleLight::fire);
    }

    public static void clear() {
        PULSES.clear();
        world = null;
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (ExperimentalAim.config.muzzleLight && !WeaponShaderPolicy.blocked() && mc.level != null && mc.player != null && world == mc.level) {
            return PULSES.active(System.nanoTime());
        } else {
            clear();
            return false;
        }
    }

    private static void fire(GunFireEvent event) {
        if (event.getLogicalSide() == LogicalSide.CLIENT && ExperimentalAim.config.muzzleLight && !WeaponShaderPolicy.blocked()) {
            Minecraft mc = Minecraft.getInstance();
            LivingEntity shooter = event.getShooter();
            ItemStack stack = event.getGunItemStack();
            if (mc.level != null && mc.player != null && shooter != null && shooter.level() == mc.level && !(shooter.distanceToSqr(mc.player) > 1024.0)) {
                IGun gun = IGun.getIGunOrNull(stack);
                if (gun != null) {
                    GunDisplayInstance display = (GunDisplayInstance)TimelessAPI.getGunDisplay(stack).orElse(null);
                    if (display != null && display.getMuzzleFlash() != null) {
                        ResourceLocation id = gun.getAttachmentId(stack, AttachmentType.MUZZLE);
                        if (DefaultAssets.isEmptyAttachmentId(id)) {
                            id = gun.getBuiltInAttachmentId(stack, AttachmentType.MUZZLE);
                        }

                        CommonAttachmentIndex attachment = (CommonAttachmentIndex)TimelessAPI.getCommonAttachmentIndex(id).orElse(null);
                        if (attachment != null) {
                            JsonProperty<?> silence = (JsonProperty<?>)attachment.getData().getModifier().get(SilenceModifier.ID);
                            if (silence != null && silence.getValue() instanceof Pair<?, ?> value && Boolean.TRUE.equals(value.right())) {
                                return;
                            }
                        }

                        if (world != mc.level) {
                            PULSES.clear();
                            world = mc.level;
                        }

                        Vec3 position = shooter == mc.player && mc.options.getCameraType().isFirstPerson() ? TaczMuzzleAlignment.muzzleWorld() : null;
                        if (position == null) {
                            position = shooter.getEyePosition().add(shooter.getViewVector(1.0F).scale(0.6));
                        }

                        PULSES.fire(shooter.getId(), position.x, position.y, position.z, System.nanoTime());
                        acceptedShots++;
                    }
                }
            }
        }
    }
}
