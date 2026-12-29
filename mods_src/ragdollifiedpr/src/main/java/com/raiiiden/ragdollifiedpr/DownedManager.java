package com.raiiiden.ragdollifiedpr;

import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.api.RagdollifiedServerApi;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class DownedManager {
    private static final double INTERACTION_RANGE_SQR = 25.0;
    private static final double REVIVE_RANGE_SQR = 6.25;
    private static final double DRAG_BREAK_RANGE_SQR = 49.0;
    private static final double MAX_BODY_STEP_SQR = 64.0;
    private static final double BODY_FEET_DROP = 0.35;
    private static final double BODY_FOLLOW_EPSILON_SQR = 0.04;
    private static final int DRAG_TIMEOUT_TICKS = 30;
    private static final int RESPAWN_NO_DOWNED_TICKS = 40;
    private static final int GIVE_UP_TICKS = 108;
    private static final int GIVE_UP_INPUT_TIMEOUT_TICKS = 3;
    private static final UUID DRAG_SLOW_UUID = UUID.fromString("d327c9c3-473a-47df-b6c2-8fb86a21d5f7");
    private static final AttributeModifier DRAG_SLOW = new AttributeModifier(
        DRAG_SLOW_UUID, "ragdollifiedpr dragging slowdown", -0.55, Operation.MULTIPLY_TOTAL
    );
    private static final float DRAG_JUMP_SCALE = 0.45F;
    private static final Map<UUID, DownedManager.Downed> DOWNED = new HashMap<>();
    private static final Map<Integer, UUID> BY_ENTITY_ID = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> RESPAWN_NO_DOWNED_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> FINAL_DEATH_ENTITY_IDS = new HashMap<>();
    private static final Set<UUID> FINALIZING = new HashSet<>();
    private static final Map<Integer, DownedManager.Drag> DRAGS = new HashMap<>();
    private static final Map<Integer, DownedManager.Revive> REVIVES = new HashMap<>();
    private static final Map<UUID, DownedManager.GiveUp> GIVE_UP = new HashMap<>();

    private DownedManager() {
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
            if (!FINALIZING.contains(player.getUUID())) {
                DownedManager.Downed existing = DOWNED.get(player.getUUID());
                if (existing != null) {
                    event.setCanceled(true);
                    float remaining = existing.knockedHealth() - event.getAmount();
                    if (remaining <= 0.0F) {
                        finishDeath(player, existing);
                    } else {
                        DOWNED.put(existing.owner(), existing.health(remaining));
                    }
                } else if (!knockingDisabled(player.server)) {
                    long now = player.server.getTickCount();
                    if (RESPAWN_NO_DOWNED_UNTIL.getOrDefault(player.getUUID(), 0L) <= now) {
                        if (COOLDOWNS.getOrDefault(player.getUUID(), 0L) <= now) {
                            if (!(event.getAmount() < player.getHealth() + player.getAbsorptionAmount())) {
                                event.setCanceled(true);
                                begin(player, now);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean knockingDisabled(MinecraftServer server) {
        return (Boolean)ReviveConfig.DISABLE_IN_SINGLEPLAYER.get() && server.isSingleplayer() && server.getPlayerCount() <= 1;
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DOWNED.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.LOWEST
    )
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UUID var5 = player.getUUID();
            DownedManager.Downed stale = DOWNED.get(var5);
            int formerEntityId = stale != null ? stale.entityId() : FINAL_DEATH_ENTITY_IDS.getOrDefault(var5, player.getId());
            if (stale != null) {
                releaseDragForBody(player.server, stale.entityId());
                clear(stale);
                broadcastState(stale, DownedNetwork.DownedState.ENDED);
            }

            releaseDragsBy(player.server, var5);
            COOLDOWNS.remove(var5);
            RESPAWN_NO_DOWNED_UNTIL.remove(var5);
            FINAL_DEATH_ENTITY_IDS.put(var5, formerEntityId);
            restoreNormalPlayerState(player);
            DownedNetwork.broadcastKnockedReset(var5, formerEntityId, false);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DownedManager.Downed var5 = DOWNED.get(player.getUUID());
            Integer recordedFinalEntityId = FINAL_DEATH_ENTITY_IDS.remove(player.getUUID());
            int formerEntityId = recordedFinalEntityId != null ? recordedFinalEntityId : player.getId();
            if (var5 != null) {
                releaseDragForBody(player.server, var5.entityId());
                RagdollifiedServerApi.stopRagdoll(var5.entityId());
                clear(var5);
                broadcastState(var5, DownedNetwork.DownedState.CANCELLED);
                formerEntityId = var5.entityId();
            }

            releaseDragsBy(player.server, player.getUUID());
            COOLDOWNS.remove(player.getUUID());
            restoreNormalPlayerState(player);
            RESPAWN_NO_DOWNED_UNTIL.put(player.getUUID(), player.server.getTickCount() + 40L);
            DownedNetwork.broadcastKnockedReset(player.getUUID(), formerEntityId, true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onInteract(PlayerInteractEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (handsBlocked(player.getUUID())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (handsBlocked(player.getUUID())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onDraggerJump(LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isTowing(player.getUUID())) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, motion.y * 0.45F, motion.z);
        }
    }

    public static boolean handsBlocked(UUID player) {
        return isTowing(player) || ReviveConfig.blockActionsWhileKnocked() && DOWNED.containsKey(player);
    }

    private static boolean isTowing(UUID player) {
        for (DownedManager.Drag drag : DRAGS.values()) {
            if (drag.dragger().equals(player)) {
                return true;
            }
        }

        return false;
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FINAL_DEATH_ENTITY_IDS.remove(player.getUUID());
            RESPAWN_NO_DOWNED_UNTIL.remove(player.getUUID());
            releaseDragsBy(player.server, player.getUUID());
            DownedManager.Downed downed = DOWNED.get(player.getUUID());
            if (downed != null) {
                finishDeath(player, downed);
                FINAL_DEATH_ENTITY_IDS.remove(player.getUUID());
                DownedNetwork.broadcastKnockedReset(player.getUUID(), downed.entityId(), true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (DownedManager.Downed downed : DOWNED.values()) {
                DownedNetwork.sendTo(player, statePacket(downed, DownedNetwork.DownedState.STARTED));
                DownedNetwork.sendTo(player, new DownedNetwork.TimerStatePacket(downed.entityId(), downed.elapsedTicks(), downed.timerPaused()));
                DownedManager.Drag drag = DRAGS.get(downed.entityId());
                if (drag != null) {
                    DownedNetwork.sendTo(
                        player,
                        new DownedNetwork.DragStatePacket(downed.entityId(), drag.dragger(), drag.part(), drag.facing().x, drag.facing().z, true)
                    );
                }
            }
        }
    }

    private static void begin(ServerPlayer player, long now) {
        DownedManager.Downed downed = new DownedManager.Downed(
            player.getUUID(),
            player.getId(),
            now,
            (Integer)ReviveConfig.DOWNED_SECONDS.get() * 20,
            0,
            false,
            ((Double)ReviveConfig.KNOCKED_HEALTH.get()).floatValue(),
            player.position(),
            player.getVisualRotationYInDegrees(),
            player.getXRot()
        );
        DOWNED.put(downed.owner(), downed);
        BY_ENTITY_ID.put(downed.entityId(), downed.owner());
        releaseDragsBy(player.server, player.getUUID());
        player.setHealth(Math.max(1.0F, Math.min(player.getMaxHealth(), player.getHealth())));
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        RagdollifiedServerApi.startPlayerRagdoll(player, downed.position(), downed.bodyYaw(), downed.pitch(), Integer.MAX_VALUE);
        broadcastState(downed, DownedNetwork.DownedState.STARTED);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            MinecraftServer server = event.getServer();
            long now = server.getTickCount();

            for (DownedManager.Downed downed : DOWNED.values().toArray(DownedManager.Downed[]::new)) {
                ServerPlayer player = server.getPlayerList().getPlayer(downed.owner());
                if (player != null) {
                    tickDrag(player, downed, now);
                    player.setDeltaMovement(Vec3.ZERO);
                    if (!tickGiveUp(player, downed, now)) {
                        boolean reviving = tickRevive(player, downed, now);
                        DownedManager.Downed timer = DOWNED.get(downed.owner());
                        if (timer != null) {
                            if (timer.timerPaused() != reviving) {
                                timer = timer.timer(timer.elapsedTicks(), reviving);
                                DOWNED.put(timer.owner(), timer);
                                DownedNetwork.broadcast(player, new DownedNetwork.TimerStatePacket(timer.entityId(), timer.elapsedTicks(), reviving));
                            }

                            if (!reviving) {
                                timer = timer.timer(timer.elapsedTicks() + 1, false);
                                DOWNED.put(timer.owner(), timer);
                                if (timer.elapsedTicks() >= timer.durationTicks()) {
                                    finishDeath(player, timer);
                                }
                            }
                        }
                    }
                }
            }

            COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);
            RESPAWN_NO_DOWNED_UNTIL.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
    }

    private static void tickDrag(ServerPlayer target, DownedManager.Downed downed, long now) {
        DownedManager.Drag drag = DRAGS.get(downed.entityId());
        if (drag != null) {
            ServerPlayer dragger = target.server.getPlayerList().getPlayer(drag.dragger());
            DownedManager.Downed current = DOWNED.getOrDefault(downed.owner(), downed);
            boolean valid = dragger != null
                && now - drag.lastInputTick() <= 30L
                && !dragger.isSpectator()
                && dragger.isAlive()
                && !DOWNED.containsKey(dragger.getUUID())
                && dragger.level() == target.level()
                && dragger.distanceToSqr(current.position()) <= 49.0;
            if (!valid) {
                endDrag(target, downed.entityId(), drag);
            }
        }
    }

    private static boolean tickRevive(ServerPlayer target, DownedManager.Downed downed, long now) {
        DownedManager.Revive attempt = REVIVES.get(downed.entityId());
        if (attempt == null) {
            return false;
        } else {
            ServerPlayer reviver = target.server.getPlayerList().getPlayer(attempt.reviver());
            DownedManager.Downed current = DOWNED.getOrDefault(downed.owner(), downed);
            boolean active = reviver != null
                && now - attempt.lastInputTick() <= 7L
                && !DRAGS.containsKey(downed.entityId())
                && !reviver.isSpectator()
                && reviver.isAlive()
                && !DOWNED.containsKey(reviver.getUUID())
                && reviver.level() == target.level()
                && reviver.distanceToSqr(current.position()) <= 6.25;
            float step = 1.0F / ((active ? (Integer)ReviveConfig.REVIVE_SECONDS.get() : (Integer)ReviveConfig.REVIVE_DECAY_SECONDS.get()).intValue() * 20.0F);
            attempt = attempt.progress(attempt.progress() + (active ? step : -step));
            if (reviver != null) {
                DownedNetwork.sendReviveProgress(reviver, downed.entityId(), attempt.progress());
            }

            if (attempt.progress() <= 0.0F) {
                REVIVES.remove(downed.entityId());
                return false;
            } else if (attempt.progress() >= 1.0F) {
                REVIVES.remove(downed.entityId());
                revive(target, current);
                return true;
            } else {
                REVIVES.put(downed.entityId(), attempt);
                return active;
            }
        }
    }

    private static boolean tickGiveUp(ServerPlayer player, DownedManager.Downed downed, long now) {
        DownedManager.GiveUp giveUp = GIVE_UP.get(downed.owner());
        if (giveUp == null) {
            return false;
        } else if (now - giveUp.lastInputTick() > 3L) {
            GIVE_UP.remove(downed.owner());
            return false;
        } else {
            giveUp = giveUp.advance();
            if (giveUp.heldTicks() >= 108) {
                GIVE_UP.remove(downed.owner());
                finishDeath(player, DOWNED.getOrDefault(downed.owner(), downed));
                return true;
            } else {
                GIVE_UP.put(downed.owner(), giveUp);
                return false;
            }
        }
    }

    private static void revive(ServerPlayer player, DownedManager.Downed downed) {
        releaseDragForBody(player.server, downed.entityId());
        RagdollifiedServerApi.stopRagdoll(downed.entityId());
        clear(downed);
        player.setNoGravity(false);
        player.teleportTo(downed.position().x, downed.position().y, downed.position().z);
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth((float)Math.min((double)player.getMaxHealth(), (Double)ReviveConfig.REVIVE_HEARTS.get() * 2.0));
        COOLDOWNS.put(player.getUUID(), player.server.getTickCount() + ((Integer)ReviveConfig.SECOND_CHANCE_COOLDOWN_SECONDS.get()).intValue() * 20L);
        broadcastState(downed, DownedNetwork.DownedState.REVIVED);
    }

    private static void finishDeath(ServerPlayer player, DownedManager.Downed downed) {
        releaseDragForBody(player.server, downed.entityId());
        clear(downed);
        FINAL_DEATH_ENTITY_IDS.put(player.getUUID(), downed.entityId());
        restoreNormalPlayerState(player);
        broadcastState(downed, DownedNetwork.DownedState.ENDED);
        FINALIZING.add(player.getUUID());

        try {
            player.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        } finally {
            FINALIZING.remove(player.getUUID());
        }
    }

    private static void restoreNormalPlayerState(ServerPlayer player) {
        player.setNoGravity(false);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        removeDragSlow(player);
    }

    private static void clear(DownedManager.Downed downed) {
        DOWNED.remove(downed.owner());
        GIVE_UP.remove(downed.owner());
        BY_ENTITY_ID.remove(downed.entityId());
        DRAGS.remove(downed.entityId());
        REVIVES.remove(downed.entityId());
    }

    private static void broadcastState(DownedManager.Downed downed, DownedNetwork.DownedState state) {
        DownedNetwork.broadcastAll(statePacket(downed, state));
    }

    private static DownedNetwork.DownedStatePacket statePacket(DownedManager.Downed downed, DownedNetwork.DownedState state) {
        return new DownedNetwork.DownedStatePacket(
            downed.entityId(),
            downed.owner(),
            state,
            downed.startedTick(),
            downed.durationTicks(),
            downed.position().x,
            downed.position().y,
            downed.position().z,
            downed.bodyYaw(),
            downed.pitch()
        );
    }

    public static void setDragging(ServerPlayer sender, int entityId, int part, boolean dragging) {
        DownedManager.Downed downed = find(entityId);
        if (downed != null) {
            ServerPlayer target = sender.server.getPlayerList().getPlayer(downed.owner());
            if (target != null) {
                DownedManager.Drag existing = DRAGS.get(entityId);
                if (!dragging) {
                    if (existing != null && existing.dragger().equals(sender.getUUID())) {
                        endDrag(target, entityId, existing);
                    }
                } else {
                    long now = sender.server.getTickCount();
                    if (existing != null) {
                        if (existing.dragger().equals(sender.getUUID())) {
                            DownedManager.Drag refreshed = existing.touch(now);
                            DRAGS.put(entityId, refreshed);
                            broadcastDrag(target, entityId, refreshed, true);
                        }
                    } else if (!sender.isSpectator() && sender.isAlive() && !DOWNED.containsKey(sender.getUUID()) && !(sender.distanceToSqr(downed.position()) > 25.0)) {
                        if (part == RagdollPart.HEAD.index || part == RagdollPart.LEFT_LEG.index || part == RagdollPart.RIGHT_LEG.index) {
                            DownedManager.Drag drag = new DownedManager.Drag(sender.getUUID(), part, horizontalFacing(sender.getLookAngle()), now);
                            DRAGS.put(entityId, drag);
                            applyDragSlow(sender);
                            broadcastDrag(target, entityId, drag, true);
                        }
                    }
                }
            }
        }
    }

    private static void endDrag(ServerPlayer target, int entityId, DownedManager.Drag drag) {
        DRAGS.remove(entityId);
        ServerPlayer dragger = target.server.getPlayerList().getPlayer(drag.dragger());
        if (dragger != null && DRAGS.values().stream().noneMatch(other -> other.dragger().equals(drag.dragger()))) {
            removeDragSlow(dragger);
        }

        broadcastDrag(target, entityId, drag, false);
    }

    private static void releaseDragForBody(MinecraftServer server, int entityId) {
        DownedManager.Drag drag = DRAGS.remove(entityId);
        if (drag != null) {
            ServerPlayer dragger = server.getPlayerList().getPlayer(drag.dragger());
            if (dragger != null && DRAGS.values().stream().noneMatch(other -> other.dragger().equals(drag.dragger()))) {
                removeDragSlow(dragger);
            }

            UUID owner = BY_ENTITY_ID.get(entityId);
            ServerPlayer target = owner == null ? null : server.getPlayerList().getPlayer(owner);
            if (target != null) {
                broadcastDrag(target, entityId, drag, false);
            }
        }
    }

    private static void releaseDragsBy(MinecraftServer server, UUID dragger) {
        for (Entry<Integer, DownedManager.Drag> entry : Map.copyOf(DRAGS).entrySet()) {
            if (entry.getValue().dragger().equals(dragger)) {
                DRAGS.remove(entry.getKey());
                UUID owner = BY_ENTITY_ID.get(entry.getKey());
                ServerPlayer target = owner == null ? null : server.getPlayerList().getPlayer(owner);
                if (target != null) {
                    broadcastDrag(target, entry.getKey(), entry.getValue(), false);
                }
            }
        }

        ServerPlayer player = server.getPlayerList().getPlayer(dragger);
        if (player != null && DRAGS.values().stream().noneMatch(other -> other.dragger().equals(dragger))) {
            removeDragSlow(player);
        }
    }

    private static void broadcastDrag(ServerPlayer target, int entityId, DownedManager.Drag drag, boolean dragging) {
        DownedNetwork.DragStatePacket packet = new DownedNetwork.DragStatePacket(
            entityId, drag.dragger(), drag.part(), drag.facing().x, drag.facing().z, dragging
        );
        DownedNetwork.broadcast(target, packet);
        ServerPlayer dragger = target.server.getPlayerList().getPlayer(drag.dragger());
        if (dragger != null && dragger != target) {
            DownedNetwork.sendTo(dragger, packet);
        }
    }

    public static void updateBodyPosition(ServerPlayer sender, int entityId, double x, double y, double z) {
        DownedManager.Downed downed = find(entityId);
        if (downed != null && downed.owner().equals(sender.getUUID())) {
            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                Vec3 position = new Vec3(x, y, z);
                if (!(position.distanceToSqr(downed.position()) > 64.0)) {
                    DOWNED.put(downed.owner(), downed.moveTo(position));
                    followBody(sender, position);
                }
            }
        }
    }

    private static void followBody(ServerPlayer player, Vec3 body) {
        double feetY = body.y - 0.35;
        if (!(player.distanceToSqr(body.x, feetY, body.z) < 0.04)) {
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            player.connection.teleport(body.x, feetY, body.z, player.getYRot(), player.getXRot());
        }
    }

    public static void reviveInput(ServerPlayer sender, int entityId) {
        DownedManager.Downed downed = find(entityId);
        if (downed != null
            && !DRAGS.containsKey(entityId)
            && !sender.isSpectator()
            && !DOWNED.containsKey(sender.getUUID())
            && !(sender.distanceToSqr(downed.position()) > 6.25)) {
            long now = sender.server.getTickCount();
            DownedManager.Revive current = REVIVES.get(entityId);
            REVIVES.put(entityId, current == null ? new DownedManager.Revive(sender.getUUID(), 0.0F, now) : current.touch(sender.getUUID(), now));
        }
    }

    public static void giveUpInput(ServerPlayer sender, boolean holding) {
        UUID owner = sender.getUUID();
        if (holding && DOWNED.containsKey(owner)) {
            long now = sender.server.getTickCount();
            GIVE_UP.compute(owner, (ignored, current) -> current == null ? new DownedManager.GiveUp(0, now) : current.touch(now));
        } else {
            GIVE_UP.remove(owner);
        }
    }

    private static DownedManager.Downed find(int entityId) {
        UUID owner = BY_ENTITY_ID.get(entityId);
        return owner == null ? null : DOWNED.get(owner);
    }

    private static void applyDragSlow(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(DRAG_SLOW_UUID) == null) {
            speed.addTransientModifier(DRAG_SLOW);
        }
    }

    private static void removeDragSlow(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DRAG_SLOW_UUID);
        }
    }

    private static Vec3 horizontalFacing(Vec3 look) {
        Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
        return horizontal.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : horizontal.normalize();
    }

    private record Downed(
        UUID owner,
        int entityId,
        long startedTick,
        int durationTicks,
        int elapsedTicks,
        boolean timerPaused,
        float knockedHealth,
        Vec3 position,
        float bodyYaw,
        float pitch
    ) {
        DownedManager.Downed moveTo(Vec3 target) {
            return new DownedManager.Downed(
                this.owner,
                this.entityId,
                this.startedTick,
                this.durationTicks,
                this.elapsedTicks,
                this.timerPaused,
                this.knockedHealth,
                target,
                this.bodyYaw,
                this.pitch
            );
        }

        DownedManager.Downed timer(int elapsed, boolean paused) {
            return new DownedManager.Downed(
                this.owner, this.entityId, this.startedTick, this.durationTicks, elapsed, paused, this.knockedHealth, this.position, this.bodyYaw, this.pitch
            );
        }

        DownedManager.Downed health(float value) {
            return new DownedManager.Downed(
                this.owner,
                this.entityId,
                this.startedTick,
                this.durationTicks,
                this.elapsedTicks,
                this.timerPaused,
                value,
                this.position,
                this.bodyYaw,
                this.pitch
            );
        }
    }

    private record Drag(UUID dragger, int part, Vec3 facing, long lastInputTick) {
        DownedManager.Drag touch(long tick) {
            return new DownedManager.Drag(this.dragger, this.part, this.facing, tick);
        }
    }

    private record GiveUp(int heldTicks, long lastInputTick) {
        DownedManager.GiveUp touch(long tick) {
            return new DownedManager.GiveUp(this.heldTicks, tick);
        }

        DownedManager.GiveUp advance() {
            return new DownedManager.GiveUp(this.heldTicks + 1, this.lastInputTick);
        }
    }

    private record Revive(UUID reviver, float progress, long lastInputTick) {
        DownedManager.Revive touch(UUID player, long tick) {
            return new DownedManager.Revive(player, this.progress, tick);
        }

        DownedManager.Revive progress(float value) {
            return new DownedManager.Revive(this.reviver, Math.max(0.0F, Math.min(1.0F, value)), this.lastInputTick);
        }
    }
}
