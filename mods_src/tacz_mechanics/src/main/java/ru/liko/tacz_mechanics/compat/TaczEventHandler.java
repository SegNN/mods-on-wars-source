package ru.liko.tacz_mechanics.compat;

import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Post;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.data.manager.BulletParticlesManager;
import ru.liko.tacz_mechanics.data.manager.BulletSoundsManager;
import ru.liko.tacz_mechanics.network.ModNetworking;
import ru.liko.tacz_mechanics.network.SuppressionPacket;

@EventBusSubscriber(
    modid = "tacz_mechanics"
)
public class TaczEventHandler {
    private static final Map<UUID, Long> LAST_MUZZLE_SMOKE_TIME = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAmmoHitBlock(AmmoHitBlockEvent event) {
        if (!event.getLevel().isClientSide()) {
            if (event.getLevel() instanceof ServerLevel serverLevel) {
                EntityKineticBullet bullet = event.getAmmo();
                float damage = bullet.getDamage(event.getHitResult().getLocation());
                BulletSoundsManager.INSTANCE
                    .handleBlockSound(
                        BulletSoundsManager.BlockSoundType.HIT,
                        serverLevel,
                        bullet.getGunId(),
                        bullet.getAmmoId(),
                        damage,
                        event.getHitResult(),
                        event.getState()
                    );
                BulletParticlesManager.INSTANCE
                    .handleBlockParticle(
                        BulletParticlesManager.BlockParticleType.HIT,
                        serverLevel,
                        bullet.getGunId(),
                        bullet.getAmmoId(),
                        damage,
                        event.getHitResult(),
                        event.getState()
                    );
                BlockState state = event.getState();
                if (!state.isAir()) {
                    BlockHitResult hitResult = event.getHitResult();
                    Direction direction = hitResult.getDirection();
                    Vec3 normal = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
                    Vec3 hitPos = hitResult.getLocation().add(normal.scale(0.05));
                    int smokeCount = 1 + serverLevel.random.nextInt(2);

                    for (int i = 0; i < smokeCount; i++) {
                        double rx = (serverLevel.random.nextDouble() - 0.5) * 0.04;
                        double ry = (serverLevel.random.nextDouble() - 0.5) * 0.04;
                        double rz = (serverLevel.random.nextDouble() - 0.5) * 0.04;
                        double speed = 0.01 + serverLevel.random.nextDouble() * 0.01;
                        serverLevel.sendParticles(
                            ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            hitPos.x + rx,
                            hitPos.y + ry,
                            hitPos.z + rz,
                            0,
                            normal.x * speed,
                            normal.y * speed,
                            normal.z * speed,
                            1.0
                        );
                    }

                    int debrisCount = 1 + serverLevel.random.nextInt(2);
                    serverLevel.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, state),
                        hitPos.x,
                        hitPos.y,
                        hitPos.z,
                        debrisCount,
                        0.02,
                        0.02,
                        0.02,
                        0.05
                    );
                }

                sendImpactSuppression(serverLevel, event.getHitResult().getLocation(), bullet.getOwner());
            }
        }
    }

    @SubscribeEvent
    public static void onEntityHurtByGun(Post event) {
        if (!event.getLogicalSide().isClient()) {
            if (event.getHurtEntity() != null) {
                if (event.getHurtEntity().level() instanceof ServerLevel serverLevel) {
                    Vec3 var7 = event.getHurtEntity().position().add(0.0, event.getHurtEntity().getBbHeight() / 2.0F, 0.0);
                    float damage = event.getBaseAmount();
                    BulletSoundsManager.INSTANCE
                        .handleEntitySound(BulletSoundsManager.EntitySoundType.HIT, serverLevel, event.getGunId(), null, damage, var7, event.getHurtEntity());
                    BulletParticlesManager.INSTANCE
                        .handleEntityParticle(
                            BulletParticlesManager.EntityParticleType.HIT, serverLevel, event.getGunId(), null, damage, var7, event.getHurtEntity()
                        );
                    LivingEntity attacker = event.getAttacker();
                    sendImpactSuppression(serverLevel, var7, attacker, event.getHurtEntity());
                    if (event.getHurtEntity() instanceof ServerPlayer victim && victim != attacker && Config.Suppression.enabled) {
                        float directHitIntensity = 0.7F;
                        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> victim), new SuppressionPacket(directHitIntensity));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEntityKillByGun(EntityKillByGunEvent event) {
        if (!event.getLogicalSide().isClient()) {
            if (event.getKilledEntity() != null) {
                if (event.getKilledEntity().level() instanceof ServerLevel serverLevel) {
                    Vec3 var4 = event.getKilledEntity().position().add(0.0, event.getKilledEntity().getBbHeight() / 2.0F, 0.0);
                    float damage = event.getBaseDamage();
                    BulletSoundsManager.INSTANCE
                        .handleEntitySound(BulletSoundsManager.EntitySoundType.KILL, serverLevel, event.getGunId(), null, damage, var4, event.getKilledEntity());
                    BulletParticlesManager.INSTANCE
                        .handleEntityParticle(
                            BulletParticlesManager.EntityParticleType.KILL, serverLevel, event.getGunId(), null, damage, var4, event.getKilledEntity()
                        );
                }
            }
        }
    }

    private static void sendImpactSuppression(ServerLevel level, Vec3 impactPos, Entity shooter, Entity... excludeExtra) {
        if (Config.Suppression.enabled) {
            double maxRadius = Config.Suppression.detectionRadius;
            double multiplier = Config.Suppression.impactIntensityMultiplier;

            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                if (player != shooter && player.level().dimension() == level.dimension()) {
                    boolean excluded = false;

                    for (Entity ex : excludeExtra) {
                        if (player == ex) {
                            excluded = true;
                            break;
                        }
                    }

                    if (!excluded) {
                        double distance = player.getEyePosition().distanceTo(impactPos);
                        if (!(distance > maxRadius)) {
                            double normalizedDist = 1.0 - distance / maxRadius;
                            float intensity = (float)(normalizedDist * Config.Suppression.flybyIntensity * multiplier);
                            if (intensity > 0.001F) {
                                ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SuppressionPacket(intensity));
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onGunFire(GunFireEvent event) {
    }
}
