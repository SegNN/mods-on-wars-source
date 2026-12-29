package ru.liko.tacz_mechanics.client.freeaim;

import com.mojang.logging.LogUtils;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.network.FreeAimSyncPacket;
import ru.liko.tacz_mechanics.network.ModNetworking;

public class FreeAimHandler {
    private static final FreeAimHandler INSTANCE = new FreeAimHandler();
    private float pitchOffset = 0.0F;
    private float yawOffset = 0.0F;
    private float prevPitchOffset = 0.0F;
    private float prevYawOffset = 0.0F;
    private float lastPitch = Float.NaN;
    private float lastYaw = Float.NaN;
    private int syncTimer = 0;

    public static FreeAimHandler getInstance() {
        return INSTANCE;
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!Config.FreeAim.enabled || player == null || mc.isPaused()) {
            this.reset();
        } else if (!this.isHoldingGun(player)) {
            this.reset();
        } else if (Config.FreeAim.disableWhenAiming && this.isAiming(player)) {
            this.smoothReset();
        } else {
            this.prevPitchOffset = this.pitchOffset;
            this.prevYawOffset = this.yawOffset;
            float currentPitch = player.getXRot();
            float currentYaw = player.getYRot();
            if (Float.isNaN(this.lastPitch)) {
                this.lastPitch = currentPitch;
                this.lastYaw = currentYaw;
            } else {
                float deltaPitch = currentPitch - this.lastPitch;
                float deltaYaw = currentYaw - this.lastYaw;

                while (deltaYaw > 180.0F) {
                    deltaYaw -= 360.0F;
                }

                while (deltaYaw < -180.0F) {
                    deltaYaw += 360.0F;
                }

                this.lastPitch = currentPitch;
                this.lastYaw = currentYaw;
                this.pitchOffset -= deltaPitch;
                this.yawOffset -= deltaYaw;
                float max = (float)Config.FreeAim.maxAngle;
                this.pitchOffset = Mth.clamp(this.pitchOffset, -max, max);
                this.yawOffset = Mth.clamp(this.yawOffset, -max, max);
                float lerp = (float)Config.FreeAim.lerpSpeed;
                this.pitchOffset *= 1.0F - lerp;
                this.yawOffset *= 1.0F - lerp;
                if (Math.abs(this.pitchOffset) < 0.001F) {
                    this.pitchOffset = 0.0F;
                }

                if (Math.abs(this.yawOffset) < 0.001F) {
                    this.yawOffset = 0.0F;
                }

                if (++this.syncTimer >= 2) {
                    this.syncTimer = 0;
                    if (this.pitchOffset != 0.0F || this.yawOffset != 0.0F) {
                        try {
                            ModNetworking.CHANNEL.sendToServer(new FreeAimSyncPacket(this.pitchOffset, this.yawOffset));
                        } catch (Exception var10) {
                            LogUtils.getLogger().warn("Failed to send FreeAim sync packet", var10);
                        }
                    }
                }
            }
        }
    }

    private boolean isHoldingGun(LocalPlayer player) {
        try {
            return IGun.mainHandHoldGun(player);
        } catch (Exception var3) {
            return false;
        }
    }

    private boolean isAiming(LocalPlayer player) {
        try {
            IClientPlayerGunOperator op = IClientPlayerGunOperator.fromLocalPlayer(player);
            return op.getClientAimingProgress(1.0F) > 0.5F;
        } catch (Exception var3) {
            return false;
        }
    }

    private void smoothReset() {
        this.prevPitchOffset = this.pitchOffset;
        this.prevYawOffset = this.yawOffset;
        float lerp = (float)Config.FreeAim.lerpSpeed * 2.0F;
        this.pitchOffset *= 1.0F - lerp;
        this.yawOffset *= 1.0F - lerp;
        if (Math.abs(this.pitchOffset) < 0.001F) {
            this.pitchOffset = 0.0F;
        }

        if (Math.abs(this.yawOffset) < 0.001F) {
            this.yawOffset = 0.0F;
        }
    }

    public void reset() {
        this.pitchOffset = 0.0F;
        this.yawOffset = 0.0F;
        this.prevPitchOffset = 0.0F;
        this.prevYawOffset = 0.0F;
        this.lastPitch = Float.NaN;
        this.lastYaw = Float.NaN;
    }

    public float getPitchOffset() {
        return this.pitchOffset;
    }

    public float getYawOffset() {
        return this.yawOffset;
    }

    public float getInterpolatedPitch(float pt) {
        return Mth.lerp(pt, this.prevPitchOffset, this.pitchOffset);
    }

    public float getInterpolatedYaw(float pt) {
        return Mth.lerp(pt, this.prevYawOffset, this.yawOffset);
    }

    public float getCrosshairX(float pt) {
        return !this.isEnabled() ? 0.0F : -this.getInterpolatedYaw(pt) * (float)Config.FreeAim.crosshairScale;
    }

    public float getCrosshairY(float pt) {
        return !this.isEnabled() ? 0.0F : -this.getInterpolatedPitch(pt) * (float)Config.FreeAim.crosshairScale;
    }

    public boolean isEnabled() {
        if (!Config.FreeAim.enabled) {
            return false;
        } else {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null) {
                return false;
            } else {
                return !this.isHoldingGun(player) ? false : !Config.FreeAim.disableWhenAiming || !this.isAiming(player);
            }
        }
    }

    public boolean hasOffset() {
        return this.pitchOffset != 0.0F || this.yawOffset != 0.0F;
    }
}
