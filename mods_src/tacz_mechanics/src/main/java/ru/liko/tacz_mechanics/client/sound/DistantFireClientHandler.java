package ru.liko.tacz_mechanics.client.sound;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.data.distant_fire.DistantFireSound;
import ru.liko.tacz_mechanics.data.distant_fire.DistantFireSoundManager;
import ru.liko.tacz_mechanics.network.DistantFireSoundPacket;

@OnlyIn(Dist.CLIENT)
public class DistantFireClientHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TACZ_RANGE = 32;

    public static void handleDistantFireSound(DistantFireSoundPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            if (Config.DistantFire.enabled) {
                Vec3 playerPos = mc.player.position();
                Vec3 soundPos = new Vec3(packet.x(), packet.y(), packet.z());
                double distance = playerPos.distanceTo(soundPos);
                LOGGER.debug("[DistantFire] Received packet: caliber={}, distance={}", packet.caliberId(), distance);
                if (distance < 32.0) {
                    LOGGER.debug("[DistantFire] Within TACZ range, skipping");
                } else {
                    DistantFireSound config = DistantFireSoundManager.INSTANCE.getConfigForCaliber(packet.caliberId());
                    DistantFireSound.SoundLevel level = config.getSoundLevel(distance, 32);
                    float[] crossfadeVolumes = config.getCrossfadeVolumes(distance, 32);
                    LOGGER.debug("[DistantFire] Level: {}, Crossfade volumes: [{}, {}]", new Object[]{level, crossfadeVolumes[0], crossfadeVolumes[1]});
                    ResourceLocation mainSoundLoc = config.getSoundForDistance(distance, 32);
                    if (mainSoundLoc != null && crossfadeVolumes[0] > 0.01F) {
                        float mainVolume = crossfadeVolumes[0] * packet.volume() * (float)Config.DistantFire.volumeMultiplier;
                        playSound(mc, mainSoundLoc, packet.x(), packet.y(), packet.z(), mainVolume, packet.pitch());
                    }

                    if (crossfadeVolumes[1] > 0.01F) {
                        ResourceLocation nextSoundLoc = config.getNextSoundForCrossfade(distance, 32);
                        if (nextSoundLoc != null) {
                            float nextVolume = crossfadeVolumes[1] * packet.volume() * (float)Config.DistantFire.volumeMultiplier;
                            playSound(mc, nextSoundLoc, packet.x(), packet.y(), packet.z(), nextVolume, packet.pitch());
                            LOGGER.debug("[DistantFire] Playing crossfade sound: {} at volume {}", nextSoundLoc, nextVolume);
                        }
                    }
                }
            }
        }
    }

    private static void playSound(Minecraft mc, ResourceLocation soundLoc, double x, double y, double z, float volume, float pitch) {
        SoundEvent soundEvent = (SoundEvent)BuiltInRegistries.SOUND_EVENT.get(soundLoc);
        if (soundEvent == null) {
            soundEvent = SoundEvent.createVariableRangeEvent(soundLoc);
        }

        FilteredSoundInstance soundInstance = new FilteredSoundInstance(soundEvent, SoundSource.PLAYERS, volume, pitch, x, y, z, 0.0F);
        mc.getSoundManager().play(soundInstance);
        LOGGER.debug("[DistantFire] Played sound: {} at volume {}", soundLoc, volume);
    }
}
