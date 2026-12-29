package ru.liko.tacz_mechanics.client.sound;

import com.mojang.logging.LogUtils;
import com.tacz.guns.client.sound.GunSoundInstance;
import com.tacz.guns.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class DistantFireHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double NEAR_DISTANCE = 30.0;
    private static final double FAR_DISTANCE = 300.0;

    @Nullable
    public static GunSoundInstance handleGunSound(
        Entity entity, ResourceLocation soundName, float volume, float pitch, int attenuationDistance, boolean mono, double distanceToPlayer
    ) {
        LOGGER.debug("[DistantFire] handleGunSound called: sound={}, distance={}", soundName, distanceToPlayer);
        float muffleAmount = SoundFilterUtil.calculateMuffleFromDistance(distanceToPlayer, 30.0, 300.0);
        LOGGER.debug("[DistantFire] Calculated muffleAmount: {}", muffleAmount);
        if (muffleAmount <= 0.01F) {
            LOGGER.debug("[DistantFire] No muffle needed, returning null");
            return null;
        } else {
            GunSoundInstance soundInstance = new GunSoundInstance(
                (SoundEvent)ModSounds.GUN.get(), SoundSource.PLAYERS, volume, pitch, entity, attenuationDistance, soundName, mono, false, soundName != null
            );
            LOGGER.debug("[DistantFire] Created GunSoundInstance with muffle={}", muffleAmount);
            SoundFilterRegistry.register(soundInstance, muffleAmount);
            Minecraft.getInstance().getSoundManager().play(soundInstance);
            LOGGER.debug("[DistantFire] Sound played and registered for filtering");
            return soundInstance;
        }
    }
}
