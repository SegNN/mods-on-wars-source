package ru.liko.tacz_mechanics.compat;

import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.network.DistantFireSoundPacket;
import ru.liko.tacz_mechanics.network.ModNetworking;

@EventBusSubscriber(
    modid = "tacz_mechanics"
)
public class DistantFireEventHandler {
    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (Config.DistantFire.enabled) {
            if (!event.getLevel().isClientSide()) {
                if (event.getLevel() instanceof ServerLevel level) {
                    if (event.getEntity() instanceof EntityKineticBullet bullet) {
                        Entity owner = bullet.getOwner();
                        if (owner != null) {
                            Vec3 bulletPos = bullet.position();
                            String caliberId = bullet.getAmmoId().toString();

                            for (ServerPlayer player : level.players()) {
                                if (player != owner && player.level().dimension() == level.dimension()) {
                                    double distance = player.position().distanceTo(bulletPos);
                                    if (!(distance < Config.DistantFire.minDistance) && !(distance > Config.DistantFire.maxDistance)) {
                                        ModNetworking.CHANNEL
                                            .send(
                                                PacketDistributor.PLAYER.with(() -> player),
                                                new DistantFireSoundPacket(
                                                    bulletPos.x, bulletPos.y, bulletPos.z, caliberId, "", 1.0F, 1.0F
                                                )
                                            );
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
