package com.raiiiden.ragdollifiedpr.client;

import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.api.CameraAttachment;
import com.raiiiden.ragdollified.api.CameraOptions;
import com.raiiiden.ragdollified.api.RagdollHandle;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ClientDownedState {
    private static final Map<Integer, ClientDownedState.Entry> DOWNED = new ConcurrentHashMap<>();
    private static final Map<Integer, ClientDownedState.Drag> DRAGS = new ConcurrentHashMap<>();
    private static final Map<Integer, RagdollHandle> HANDLES = new ConcurrentHashMap<>();
    private static final Map<Integer, ClientDownedState.PendingReveal> PENDING_REVEALS = new ConcurrentHashMap<>();
    private static volatile CameraAttachment cameraAttachment;
    private static volatile boolean cameraAvoidsBlocks;
    private static volatile int reviveEntityId = -1;
    private static volatile float reviveProgress;
    private static int reviveStaleTicks;
    private static final int REVIVE_STALE_TICKS = 20;

    private ClientDownedState() {
    }

    public static void handle(DownedNetwork.DownedStatePacket packet) {
        retireOtherBodiesOf(packet.owner(), packet.entityId());
        if (packet.state() == DownedNetwork.DownedState.STARTED) {
            Minecraft mc = Minecraft.getInstance();
            long tick = mc.level == null ? 0L : mc.level.getGameTime();
            DOWNED.put(packet.entityId(), new ClientDownedState.Entry(packet.owner(), packet.durationTicks(), 0, tick, false));
            HANDLES.remove(packet.entityId());
            PENDING_REVEALS.remove(packet.entityId());
            RagdollifiedApi.setEntityHidden(packet.entityId(), true);
        } else if (DOWNED.containsKey(packet.entityId()) || HANDLES.containsKey(packet.entityId())) {
            DOWNED.remove(packet.entityId());
            DRAGS.remove(packet.entityId());
            DragDriver.stop(packet.entityId());
            if (reviveEntityId == packet.entityId()) {
                reviveEntityId = -1;
                reviveProgress = 0.0F;
            }

            RagdollHandle handle = HANDLES.remove(packet.entityId());
            if (packet.state() == DownedNetwork.DownedState.REVIVED) {
                RagdollifiedApi.detachCamera(packet.entityId());
                RagdollifiedApi.remove(packet.entityId());
                RagdollifiedApi.setEntityHidden(packet.entityId(), true);
                Minecraft mc = Minecraft.getInstance();
                long expiry = mc.level == null ? 0L : mc.level.getGameTime() + 100L;
                PENDING_REVEALS.put(packet.entityId(), new ClientDownedState.PendingReveal(new Vec3(packet.x(), packet.y(), packet.z()), expiry));
            } else {
                if (packet.state() == DownedNetwork.DownedState.ENDED) {
                    RagdollifiedApi.detachCamera(packet.entityId());
                    RagdollHandle body = handle != null ? handle : (RagdollHandle)RagdollifiedApi.getHandle(packet.entityId()).orElse(null);
                    if (body != null) {
                        body.restartDeathLifetime();
                        return;
                    }
                } else if (handle != null) {
                    handle.remove();
                } else {
                    RagdollifiedApi.detachCamera(packet.entityId());
                    RagdollifiedApi.remove(packet.entityId());
                }

                RagdollifiedApi.setEntityHidden(packet.entityId(), false);
            }
        }
    }

    private static void retireOtherBodiesOf(UUID owner, int keepEntityId) {
        for (Map.Entry<Integer, ClientDownedState.Entry> entry : Map.copyOf(DOWNED).entrySet()) {
            int id = entry.getKey();
            if (id != keepEntityId && entry.getValue().owner().equals(owner)) {
                DOWNED.remove(id);
                DRAGS.remove(id);
                DragDriver.stop(id);
                PENDING_REVEALS.remove(id);
                if (reviveEntityId == id) {
                    reviveEntityId = -1;
                    reviveProgress = 0.0F;
                }

                RagdollHandle handle = HANDLES.remove(id);
                RagdollifiedApi.detachCamera(id);
                if (handle != null) {
                    handle.remove();
                } else {
                    RagdollifiedApi.remove(id);
                }

                RagdollifiedApi.setEntityHidden(id, false);
            }
        }
    }

    public static void handle(DownedNetwork.DragStatePacket packet) {
        if (packet.dragging()) {
            DRAGS.put(packet.entityId(), new ClientDownedState.Drag(packet.dragger(), packet.part(), new Vec3(packet.facingX(), 0.0, packet.facingZ())));
        } else {
            DRAGS.remove(packet.entityId());
            DragDriver.stop(packet.entityId());
        }
    }

    public static void handle(DownedNetwork.TimerStatePacket packet) {
        ClientDownedState.Entry entry = DOWNED.get(packet.entityId());
        Minecraft mc = Minecraft.getInstance();
        if (entry != null && mc.level != null) {
            DOWNED.put(packet.entityId(), entry.withTimer(packet.elapsedTicks(), mc.level.getGameTime(), packet.paused()));
        }
    }

    public static void handleRespawnCleanup(UUID owner, int formerEntityId, boolean releaseRagdoll) {
        Set<Integer> affectedIds = new HashSet<>();

        for (Map.Entry<Integer, ClientDownedState.Entry> entry : Map.copyOf(DOWNED).entrySet()) {
            if (entry.getValue().owner().equals(owner)) {
                affectedIds.add(entry.getKey());
            }
        }

        if (formerEntityId >= 0) {
            affectedIds.add(formerEntityId);
        }

        for (int id : affectedIds) {
            DOWNED.remove(id);
            DRAGS.remove(id);
            DragDriver.stop(id);
            PENDING_REVEALS.remove(id);
            RagdollifiedApi.detachCamera(id);
            if (releaseRagdoll || !RagdollifiedApi.hasRagdoll(id)) {
                RagdollifiedApi.setEntityHidden(id, false);
            }

            RagdollHandle handle = HANDLES.remove(id);
            if (releaseRagdoll) {
                RagdollHandle body = handle != null ? handle : (RagdollHandle)RagdollifiedApi.getHandle(id).orElse(null);
                if (body != null) {
                    body.setPersistent(false);
                }
            }
        }

        for (Map.Entry<Integer, ClientDownedState.Drag> entryx : Map.copyOf(DRAGS).entrySet()) {
            if (entryx.getValue().dragger().equals(owner) && DRAGS.remove(entryx.getKey(), entryx.getValue())) {
                DragDriver.stop(entryx.getKey());
            }
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Player player = mc.level.getPlayerByUUID(owner);
            if (player != null) {
                RagdollifiedApi.setEntityHidden(player.getId(), false);
            }
        }

        if (mc.player != null && mc.player.getUUID().equals(owner)) {
            RagdollifiedApi.detachCamera();
            reviveEntityId = -1;
            reviveProgress = 0.0F;
        } else if (reviveEntityId == formerEntityId) {
            reviveEntityId = -1;
            reviveProgress = 0.0F;
        }
    }

    public static boolean isDowned(int entityId) {
        return DOWNED.containsKey(entityId);
    }

    public static ClientDownedState.Entry get(int entityId) {
        return DOWNED.get(entityId);
    }

    public static ClientDownedState.Drag drag(int entityId) {
        return DRAGS.get(entityId);
    }

    public static void clearDrag(int entityId) {
        if (DRAGS.remove(entityId) != null) {
            DragDriver.stop(entityId);
        }
    }

    public static Iterable<Map.Entry<Integer, ClientDownedState.Drag>> drags() {
        return DRAGS.entrySet();
    }

    public static int localDraggingEntityId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return -1;
        } else {
            UUID playerId = mc.player.getUUID();

            for (Map.Entry<Integer, ClientDownedState.Drag> entry : DRAGS.entrySet()) {
                if (entry.getValue().dragger().equals(playerId)) {
                    return entry.getKey();
                }
            }

            return -1;
        }
    }

    public static int localDraggingPart() {
        ClientDownedState.Drag drag = DRAGS.get(localDraggingEntityId());
        return drag == null ? -1 : drag.part();
    }

    public static int localDownedEntityId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return -1;
        } else {
            UUID playerId = mc.player.getUUID();

            for (Map.Entry<Integer, ClientDownedState.Entry> entry : DOWNED.entrySet()) {
                if (entry.getValue().owner().equals(playerId)) {
                    return entry.getKey();
                }
            }

            return -1;
        }
    }

    public static boolean isLocalDownedOwner(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        ClientDownedState.Entry entry = DOWNED.get(entityId);
        return entry != null && mc.player != null && entry.owner().equals(mc.player.getUUID());
    }

    public static float localDownedProgress() {
        ClientDownedState.Entry entry = DOWNED.get(localDownedEntityId());
        Minecraft mc = Minecraft.getInstance();
        if (entry != null && mc.level != null && entry.durationTicks() > 0) {
            long elapsed = entry.elapsedTicks() + (entry.timerPaused() ? 0L : mc.level.getGameTime() - entry.clientSyncTick());
            return Math.max(0.0F, Math.min(1.0F, (float)elapsed / entry.durationTicks()));
        } else {
            return 0.0F;
        }
    }

    public static void tickPendingReveals() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            long now = mc.level.getGameTime();

            for (Map.Entry<Integer, ClientDownedState.PendingReveal> entry : Map.copyOf(PENDING_REVEALS).entrySet()) {
                int id = entry.getKey();
                ClientDownedState.PendingReveal reveal = entry.getValue();
                Entity entity = mc.level.getEntity(id);
                boolean arrived = entity != null && entity.position().distanceToSqr(reveal.destination()) <= 2.25;
                if ((arrived || now >= reveal.expiresAt()) && PENDING_REVEALS.remove(id, reveal)) {
                    RagdollifiedApi.setEntityHidden(id, false);
                }
            }
        }
    }

    public static void ensureRagdolls() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            for (Map.Entry<Integer, ClientDownedState.Entry> downed : DOWNED.entrySet()) {
                int id = downed.getKey();
                RagdollHandle handle = HANDLES.get(id);
                if (handle != null && RagdollifiedApi.getHandle(id).isEmpty()) {
                    HANDLES.remove(id);
                    handle = null;
                }

                if (handle == null) {
                    handle = (RagdollHandle)RagdollifiedApi.getHandle(id).orElse(null);
                    if (handle != null) {
                        handle.setPersistent(true);
                        RagdollifiedApi.setEntityHidden(id, true);
                        HANDLES.put(id, handle);
                    }
                }

                if (handle != null && downed.getValue().owner().equals(mc.player.getUUID())) {
                    attachCamera(handle);
                }
            }
        }
    }

    private static void attachCamera(RagdollHandle handle) {
        boolean avoidBlocks = ReviveConfig.cameraAvoidBlocks();
        CameraAttachment attachment = cameraAttachment;
        if (attachment == null || cameraAvoidsBlocks != avoidBlocks) {
            attachment = new CameraAttachment(RagdollPart.HEAD, new CameraOptions(true, avoidBlocks));
            cameraAttachment = attachment;
            cameraAvoidsBlocks = avoidBlocks;
        }

        handle.attachCamera(attachment);
    }

    public static void setReviveProgress(int id, float progress) {
        reviveEntityId = id;
        reviveProgress = Math.max(0.0F, Math.min(1.0F, progress));
        reviveStaleTicks = 0;
    }

    public static void tickReviveProgress() {
        if (reviveEntityId >= 0) {
            if (++reviveStaleTicks >= 20) {
                reviveEntityId = -1;
                reviveProgress = 0.0F;
            }
        }
    }

    public static int reviveEntityId() {
        return reviveEntityId;
    }

    public static float reviveProgress() {
        return reviveProgress;
    }

    public static void clear() {
        for (Integer id : DOWNED.keySet()) {
            RagdollHandle handle = HANDLES.remove(id);
            RagdollifiedApi.detachCamera(id);
            if (handle != null) {
                handle.remove();
            } else {
                RagdollifiedApi.remove(id);
            }

            RagdollifiedApi.setEntityHidden(id, false);
        }

        DOWNED.clear();
        DRAGS.clear();

        for (Integer id : PENDING_REVEALS.keySet()) {
            RagdollifiedApi.setEntityHidden(id, false);
        }

        PENDING_REVEALS.clear();
        DragDriver.clear();
        reviveEntityId = -1;
        reviveProgress = 0.0F;
    }

    public record Drag(UUID dragger, int part, Vec3 facing) {
    }

    public record Entry(UUID owner, int durationTicks, int elapsedTicks, long clientSyncTick, boolean timerPaused) {
        ClientDownedState.Entry withTimer(int elapsed, long tick, boolean paused) {
            return new ClientDownedState.Entry(this.owner, this.durationTicks, elapsed, tick, paused);
        }
    }

    private record PendingReveal(Vec3 destination, long expiresAt) {
    }
}
