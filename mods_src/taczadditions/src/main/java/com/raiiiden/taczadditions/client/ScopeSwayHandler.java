package com.raiiiden.taczadditions.client;

import com.raiiiden.taczadditions.config.TacZAdditionsConfig;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
    modid = "taczadditions",
    value = {Dist.CLIENT}
)
public class ScopeSwayHandler {
    private static float swayTimer = 0.0F;
    private static long crouchStartTime = 0L;
    private static long crouchCooldownEnd = 0L;
    private static boolean wasAiming = false;
    private static final Random rand = new Random();

    @SubscribeEvent(
        priority = EventPriority.LOW
    )
    public static void onComputeCameraAngles(ComputeCameraAngles event) {
        if ((Boolean)TacZAdditionsConfig.CLIENT.enableScopeSway.get()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                ItemStack main = player.getMainHandItem();
                if (main.getItem() instanceof IGun iGun) {
                    float var30 = iGun.getAimingZoom(main);
                    float minZoom = ((Double)TacZAdditionsConfig.CLIENT.scopeSwayMinZoom.get()).floatValue();
                    if (!(var30 < minZoom)) {
                        IClientPlayerGunOperator op = IClientPlayerGunOperator.fromLocalPlayer(player);
                        float aim = op.getClientAimingProgress(Minecraft.getInstance().getFrameTime());
                        boolean isAiming = aim >= 0.95F;
                        if (!isAiming && wasAiming) {
                        }

                        wasAiming = isAiming;
                        if (isAiming) {
                            float baseStrength = ((Double)TacZAdditionsConfig.CLIENT.scopeSwayStrength.get()).floatValue();
                            float baseSpeed = ((Double)TacZAdditionsConfig.CLIENT.scopeSwaySpeed.get()).floatValue();
                            float delta = Minecraft.getInstance().getDeltaFrameTime();
                            swayTimer += delta;
                            long now = System.currentTimeMillis();
                            boolean crouching = player.isCrouching();
                            float swayMult = 1.0F;
                            float speedMult = 1.0F;
                            long stabilizeMs = ((Double)TacZAdditionsConfig.CLIENT.crouchStabilizeTime.get()).longValue();
                            long sporadicMs = ((Double)TacZAdditionsConfig.CLIENT.crouchSporadicTime.get()).longValue();
                            long cooldownMs = ((Double)TacZAdditionsConfig.CLIENT.crouchCooldownTime.get()).longValue();
                            double sporadicStrength = (Double)TacZAdditionsConfig.CLIENT.sporadicSwayStrength.get();
                            double sporadicSpeed = (Double)TacZAdditionsConfig.CLIENT.sporadicSwaySpeed.get();
                            if (now < crouchCooldownEnd) {
                                crouching = false;
                            }

                            if (crouching) {
                                if (crouchStartTime == 0L) {
                                    crouchStartTime = now;
                                }

                                long crouchDuration = now - crouchStartTime;
                                if (crouchDuration <= stabilizeMs) {
                                    swayMult = 0.25F;
                                } else if (crouchDuration <= stabilizeMs + sporadicMs) {
                                    swayMult = (float)sporadicStrength;
                                    speedMult = (float)sporadicSpeed;
                                } else {
                                    crouchCooldownEnd = now + cooldownMs;
                                    crouchStartTime = 0L;
                                }
                            } else if (now >= crouchCooldownEnd) {
                                crouchStartTime = 0L;
                            }

                            float time = swayTimer / (baseSpeed * speedMult) * (float) Math.PI * 2.0F;
                            float pitch = (float)Math.sin(time * 0.7F) * baseStrength * swayMult;
                            float yaw = (float)Math.sin(time * 0.45F + 1.3F) * baseStrength * swayMult;
                            player.setXRot(player.getXRot() + pitch);
                            player.setYRot(player.getYRot() + yaw);
                        }
                    }
                }
            }
        }
    }
}
