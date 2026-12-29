package com.example.remotec4;

import com.example.remotec4.item.C4Explosion;
import com.example.remotec4.item.NokiaDetonatorItem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE
)
public final class SuicideVestManager {
    public static final int DETONATION_DELAY_TICKS = 60;
    public static final int DISARM_TICKS = 140;
    private static final String DETONATION_TIME = "AllahSuicideVestDetonationTime";
    private static final String DISARMING = "AllahSuicideVestDisarming";
    private static final String NOKIA_CONTROLLER = "AllahNokiaController";
    private static final int HEARTBEAT_TIMEOUT_TICKS = 12;
    private static final double DISARM_REACH_SQR = 36.0;
    private static final Map<UUID, SuicideVestManager.DisarmSession> DISARM_SESSIONS = new HashMap<>();

    private SuicideVestManager() {
    }

    public static boolean isVest(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        } else {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            return key != null && "armor_smertnika".equals(key.getPath());
        }
    }

    public static boolean isWearingVest(Player player) {
        return isVest(player.getItemBySlot(EquipmentSlot.CHEST));
    }

    public static boolean toggleNokiaConnection(ServerPlayer controller, ServerPlayer wearer) {
        if (controller != null
            && wearer != null
            && controller != wearer
            && controller.isAlive()
            && wearer.isAlive()
            && controller.serverLevel() == wearer.serverLevel()
            && isWearingVest(wearer)) {
            ItemStack vest = wearer.getItemBySlot(EquipmentSlot.CHEST);
            CompoundTag tag = vest.getOrCreateTag();
            if (tag.hasUUID("AllahNokiaController") && tag.getUUID("AllahNokiaController").equals(controller.getUUID())) {
                tag.remove("AllahNokiaController");
                return false;
            } else {
                tag.putUUID("AllahNokiaController", controller.getUUID());
                return true;
            }
        } else {
            return false;
        }
    }

    public static boolean isNokiaConnected(Player wearer, Player controller) {
        if (wearer != null && controller != null && wearer != controller && isWearingVest(wearer)) {
            CompoundTag tag = wearer.getItemBySlot(EquipmentSlot.CHEST).getTag();
            return tag != null && tag.hasUUID("AllahNokiaController") && tag.getUUID("AllahNokiaController").equals(controller.getUUID());
        } else {
            return false;
        }
    }

    public static boolean tryArm(ServerPlayer wearer, ServerPlayer activator) {
        if (wearer != null && activator != null && wearer.isAlive() && isWearingVest(wearer) && wearer.serverLevel() == activator.serverLevel()) {
            CompoundTag data = wearer.getPersistentData();
            if (data.contains("AllahSuicideVestDetonationTime")) {
                return false;
            } else {
                data.putLong("AllahSuicideVestDetonationTime", wearer.serverLevel().getGameTime() + 60L);
                NokiaDetonatorItem.playPrivateRingtone(activator);
                return true;
            }
        } else {
            return false;
        }
    }

    public static void handleDisarmInput(ServerPlayer rescuer, int targetId, boolean holding) {
        SuicideVestManager.DisarmSession existing = DISARM_SESSIONS.get(rescuer.getUUID());
        if (!holding) {
            if (existing != null && existing.targetId == targetId) {
                DISARM_SESSIONS.remove(rescuer.getUUID());
            }
        } else if (rescuer.level().getEntity(targetId) instanceof ServerPlayer wearer && canDisarm(rescuer, wearer)) {
            long now = rescuer.level().getGameTime();
            ResourceKey<Level> dimension = rescuer.level().dimension();
            if (existing != null && existing.targetId == targetId && existing.dimension.equals(dimension)) {
                existing.lastHeartbeat = now;
            } else {
                DISARM_SESSIONS.put(rescuer.getUUID(), new SuicideVestManager.DisarmSession(targetId, dimension, now));
            }
        } else {
            DISARM_SESSIONS.remove(rescuer.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
            CompoundTag data = player.getPersistentData();
            if (data.contains("AllahSuicideVestDetonationTime")) {
                if (!player.isAlive()) {
                    data.remove("AllahSuicideVestDetonationTime");
                } else if (player.serverLevel().getGameTime() >= data.getLong("AllahSuicideVestDetonationTime")) {
                    data.remove("AllahSuicideVestDetonationTime");
                    C4Explosion.detonateSuicideVest(player);
                }
            }

            tickDisarmSession(player);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer wearer
            && event.getSlot() == EquipmentSlot.CHEST
            && isVest(event.getFrom())
            && !isVest(event.getTo())
            && wearer.isAlive()) {
            CompoundTag data = wearer.getPersistentData();
            if (data.getBoolean("AllahSuicideVestDisarming")) {
                data.remove("AllahSuicideVestDisarming");
            } else {
                data.remove("AllahSuicideVestDetonationTime");
                if (wearer.getRandom().nextBoolean()) {
                    C4Explosion.detonateSuicideVest(wearer);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onShiftRightClickPlayer(EntityInteract event) {
        if (event.getHand() == InteractionHand.MAIN_HAND
            && event.getEntity() instanceof ServerPlayer rescuer
            && event.getTarget() instanceof ServerPlayer wearer
            && rescuer != wearer
            && rescuer.isShiftKeyDown()
            && !(rescuer.distanceToSqr(wearer) > 36.0)
            && isWearingVest(wearer)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        DISARM_SESSIONS.remove(event.getEntity().getUUID());
    }

    private static void tickDisarmSession(ServerPlayer rescuer) {
        SuicideVestManager.DisarmSession session = DISARM_SESSIONS.get(rescuer.getUUID());
        if (session != null) {
            long now = rescuer.level().getGameTime();
            if (session.dimension.equals(rescuer.level().dimension()) && now - session.lastHeartbeat <= 12L) {
                if (rescuer.level().getEntity(session.targetId) instanceof ServerPlayer wearer && canDisarm(rescuer, wearer)) {
                    if (now - session.startedAt >= 140L && session.lastHeartbeat - session.startedAt >= 140L) {
                        DISARM_SESSIONS.remove(rescuer.getUUID());
                        removeVest(wearer, rescuer);
                    }
                } else {
                    DISARM_SESSIONS.remove(rescuer.getUUID());
                }
            } else {
                DISARM_SESSIONS.remove(rescuer.getUUID());
            }
        }
    }

    private static boolean canDisarm(ServerPlayer rescuer, ServerPlayer wearer) {
        if (rescuer.isAlive() && !rescuer.isSpectator() && rescuer.isShiftKeyDown() && wearer.isAlive() && rescuer != wearer && isWearingVest(wearer)) {
            Vec3 eye = rescuer.getEyePosition();
            Vec3 center = wearer.getBoundingBox().getCenter();
            if (eye.distanceToSqr(center) > 36.0) {
                return false;
            } else {
                Vec3 towards = center.subtract(eye);
                if (towards.lengthSqr() > 1.0E-6 && rescuer.getLookAngle().dot(towards.normalize()) < 0.45) {
                    return false;
                } else {
                    BlockHitResult block = rescuer.level().clip(new ClipContext(eye, center, Block.COLLIDER, Fluid.NONE, rescuer));
                    return block.getType() == Type.MISS || eye.distanceToSqr(block.getLocation()) + 0.05 >= eye.distanceToSqr(center);
                }
            }
        } else {
            return false;
        }
    }

    private static void removeVest(ServerPlayer wearer, ServerPlayer rescuer) {
        ItemStack vest = wearer.getItemBySlot(EquipmentSlot.CHEST).copy();
        CompoundTag data = wearer.getPersistentData();
        data.remove("AllahSuicideVestDetonationTime");
        data.putBoolean("AllahSuicideVestDisarming", true);
        wearer.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        if (!rescuer.addItem(vest)) {
            rescuer.drop(vest, false);
        }
    }

    private static final class DisarmSession {
        private final int targetId;
        private final ResourceKey<Level> dimension;
        private final long startedAt;
        private long lastHeartbeat;

        private DisarmSession(int targetId, ResourceKey<Level> dimension, long now) {
            this.targetId = targetId;
            this.dimension = dimension;
            this.startedAt = now;
            this.lastHeartbeat = now;
        }
    }
}
