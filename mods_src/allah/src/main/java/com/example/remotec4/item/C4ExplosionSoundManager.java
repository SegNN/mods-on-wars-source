package com.example.remotec4.item;

import com.example.remotec4.AllahMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE
)
public final class C4ExplosionSoundManager {
    private static final double MERGE_DISTANCE_SQR = 144.0;
    private static final double NEAR_SOUND_RANGE_SQR = 1024.0;
    private static final double FAR_SOUND_RANGE_SQR = 6400.0;
    private static final double MAX_SOUND_RANGE_SQR = 14400.0;
    private static final long QUIET_TICKS_BEFORE_PLAYBACK = 2L;
    private static final Map<ServerLevel, List<C4ExplosionSoundManager.PendingBoom>> PENDING = new HashMap<>();

    private C4ExplosionSoundManager() {
    }

    public static void queue(ServerLevel level, Vec3 position) {
        long gameTime = level.getGameTime();
        List<C4ExplosionSoundManager.PendingBoom> booms = PENDING.computeIfAbsent(level, ignored -> new ArrayList<>());
        C4ExplosionSoundManager.PendingBoom nearest = null;
        double nearestDistance = 144.0;

        for (C4ExplosionSoundManager.PendingBoom boom : booms) {
            double distance = boom.center().distanceToSqr(position);
            if (distance <= nearestDistance) {
                nearest = boom;
                nearestDistance = distance;
            }
        }

        if (nearest == null) {
            booms.add(new C4ExplosionSoundManager.PendingBoom(position, gameTime));
        } else {
            nearest.add(position, gameTime);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            Iterator<Entry<ServerLevel, List<C4ExplosionSoundManager.PendingBoom>>> levels = PENDING.entrySet().iterator();

            while (levels.hasNext()) {
                Entry<ServerLevel, List<C4ExplosionSoundManager.PendingBoom>> entry = levels.next();
                ServerLevel level = entry.getKey();
                if (level.getServer().isStopped()) {
                    levels.remove();
                } else {
                    Iterator<C4ExplosionSoundManager.PendingBoom> booms = entry.getValue().iterator();

                    while (booms.hasNext()) {
                        C4ExplosionSoundManager.PendingBoom boom = booms.next();
                        if (level.getGameTime() - boom.lastTick >= 2L) {
                            playBoom(level, boom);
                            booms.remove();
                        }
                    }

                    if (entry.getValue().isEmpty()) {
                        levels.remove();
                    }
                }
            }
        }
    }

    private static void playBoom(ServerLevel level, C4ExplosionSoundManager.PendingBoom boom) {
        Vec3 center = boom.center();
        float chainMultiplier = Math.min(1.75F, 1.0F + 0.25F * (float)Math.sqrt(Math.max(0, boom.count - 1)));

        for (ServerPlayer player : level.players()) {
            double distanceSqr = player.distanceToSqr(center);
            if (!(distanceSqr > 14400.0)) {
                RegistryObject<SoundEvent> sound;
                float volume;
                if (distanceSqr <= 1024.0) {
                    sound = AllahMod.BOOM_3P;
                    volume = 3.5F * chainMultiplier;
                } else if (distanceSqr <= 6400.0) {
                    sound = AllahMod.BOOM_FAR;
                    volume = 2.0F * chainMultiplier;
                } else {
                    sound = AllahMod.BOOM_VERYFAR;
                    volume = 2.0F * chainMultiplier;
                }

                player.connection
                    .send(
                        new ClientboundSoundPacket(
                            (Holder)sound.getHolder().orElseThrow(),
                            SoundSource.BLOCKS,
                            center.x,
                            center.y,
                            center.z,
                            volume,
                            1.0F,
                            level.getRandom().nextLong()
                        )
                    );
            }
        }
    }

    private static final class PendingBoom {
        private double x;
        private double y;
        private double z;
        private int count = 1;
        private long lastTick;

        private PendingBoom(Vec3 firstPosition, long firstTick) {
            this.x = firstPosition.x;
            this.y = firstPosition.y;
            this.z = firstPosition.z;
            this.lastTick = firstTick;
        }

        private void add(Vec3 position, long gameTime) {
            this.x = this.x + position.x;
            this.y = this.y + position.y;
            this.z = this.z + position.z;
            this.count++;
            this.lastTick = gameTime;
        }

        private Vec3 center() {
            return new Vec3(this.x / this.count, this.y / this.count, this.z / this.count);
        }
    }
}
