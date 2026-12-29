package com.example.remotec4;

import com.example.remotec4.entity.C4ChargeEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE
)
public final class C4DisarmManager {
    public static final int DISARM_TICKS = 100;
    private static final int HEARTBEAT_TIMEOUT_TICKS = 12;
    private static final double REACH_SQR = 25.0;
    private static final Map<UUID, C4DisarmManager.Session> SESSIONS = new HashMap<>();

    private C4DisarmManager() {
    }

    public static void handleInput(ServerPlayer player, int chargeId, boolean holding) {
        C4DisarmManager.Session existing = SESSIONS.get(player.getUUID());
        if (!holding) {
            if (existing != null && existing.chargeId == chargeId) {
                SESSIONS.remove(player.getUUID());
            }
        } else if (player.level().getEntity(chargeId) instanceof C4ChargeEntity charge && canDisarm(player, charge)) {
            long now = player.level().getGameTime();
            ResourceKey<Level> dimension = player.level().dimension();
            if (existing != null && existing.chargeId == chargeId && existing.dimension.equals(dimension)) {
                existing.lastHeartbeat = now;
            } else {
                SESSIONS.put(player.getUUID(), new C4DisarmManager.Session(chargeId, dimension, now));
            }
        } else {
            SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
            C4DisarmManager.Session session = SESSIONS.get(player.getUUID());
            if (session != null) {
                long now = player.level().getGameTime();
                if (!session.dimension.equals(player.level().dimension()) || now - session.lastHeartbeat > 12L) {
                    SESSIONS.remove(player.getUUID());
                } else if (player.level().getEntity(session.chargeId) instanceof C4ChargeEntity charge && canDisarm(player, charge)) {
                    if (now - session.startedAt >= 100L && session.lastHeartbeat - session.startedAt >= 100L) {
                        SESSIONS.remove(player.getUUID());
                        charge.discard();
                        ItemStack returned = new ItemStack((ItemLike)AllahMod.C4_ITEM.get());
                        if (!player.addItem(returned)) {
                            player.drop(returned, false);
                        }
                    }
                } else {
                    SESSIONS.remove(player.getUUID());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    private static boolean canDisarm(ServerPlayer player, C4ChargeEntity charge) {
        if (player.isAlive() && !player.isSpectator() && player.isShiftKeyDown() && charge.isAlive() && charge.isStuck() && !charge.isArmed()) {
            Vec3 eye = player.getEyePosition();
            Vec3 center = charge.getBoundingBox().getCenter();
            if (eye.distanceToSqr(center) > 25.0) {
                return false;
            } else {
                Vec3 towards = center.subtract(eye);
                if (towards.lengthSqr() > 1.0E-6 && player.getLookAngle().dot(towards.normalize()) < 0.45) {
                    return false;
                } else {
                    BlockHitResult block = player.level().clip(new ClipContext(eye, center, Block.COLLIDER, Fluid.NONE, player));
                    return block.getType() == Type.MISS || eye.distanceToSqr(block.getLocation()) + 0.05 >= eye.distanceToSqr(center);
                }
            }
        } else {
            return false;
        }
    }

    private static final class Session {
        private final int chargeId;
        private final ResourceKey<Level> dimension;
        private final long startedAt;
        private long lastHeartbeat;

        private Session(int chargeId, ResourceKey<Level> dimension, long now) {
            this.chargeId = chargeId;
            this.dimension = dimension;
            this.startedAt = now;
            this.lastHeartbeat = now;
        }
    }
}
