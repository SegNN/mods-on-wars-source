package com.raiiiden.ragdollifiedpr.client;

import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.api.DragEnd;
import com.raiiiden.ragdollified.api.DragTarget;
import com.raiiiden.ragdollified.api.RagdollDrag;
import com.raiiiden.ragdollified.api.RagdollState;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class DragDriver {
    private static final double HOLD_HEIGHT = 0.62;
    private static final double HOLD_DISTANCE = 0.48;
    private static final double MIN_HOLD_DISTANCE = 0.32;
    private static final double MAX_HOLD_DISTANCE = 0.62;
    private static final double ABSOLUTE_MIN_DISTANCE = 0.2;
    private static final double PUSH_THROUGH_SPEED = 0.015;
    private static final float ARM_LIFT = 0.05F;
    private static final float LEG_LIFT = 0.03F;
    private static final float FOLLOW_RESPONSIVENESS = 45.0F;
    private static final float MAX_HORIZONTAL_SPEED = 10.0F;
    private static final float MAX_VERTICAL_SPEED = 1.1F;
    private static final float MAX_TURN_RATE_DEGREES = 200.0F;
    private static final Map<Integer, DragDriver.Session> SESSIONS = new HashMap<>();

    private DragDriver() {
    }

    public static void refreshTargets() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
        } else {
            SESSIONS.entrySet()
                .removeIf(
                    entryx -> {
                        if (ClientDownedState.isLocalDownedOwner((Integer)entryx.getKey())
                            && ClientDownedState.drag((Integer)entryx.getKey()) != null
                            && ((DragDriver.Session)entryx.getValue()).handle().isActive()) {
                            return false;
                        } else {
                            ((DragDriver.Session)entryx.getValue()).handle().close();
                            return true;
                        }
                    }
                );

            for (Entry<Integer, ClientDownedState.Drag> entry : ClientDownedState.drags()) {
                int bodyId = entry.getKey();
                if (ClientDownedState.isLocalDownedOwner(bodyId)) {
                    ClientDownedState.Drag drag = entry.getValue();
                    Player dragger = mc.level.getPlayerByUUID(drag.dragger());
                    if (dragger != null) {
                        DragEnd end = endFor(drag.part());
                        DragDriver.Session current = SESSIONS.get(bodyId);
                        if (current != null && (!current.dragger().equals(drag.dragger()) || current.end() != end)) {
                            current.handle().close();
                            SESSIONS.remove(bodyId);
                            current = null;
                        }

                        DragTarget target = targetFor(dragger, bodyId, end);
                        if (current == null) {
                            RagdollifiedApi.beginDrag(bodyId, end, target)
                                .ifPresent(handle -> SESSIONS.put(bodyId, new DragDriver.Session(drag.dragger(), end, handle)));
                        } else if (!current.handle().moveTo(target)) {
                            current.handle().close();
                            SESSIONS.remove(bodyId);
                        }
                    }
                }
            }
        }
    }

    private static DragEnd endFor(int part) {
        return part == RagdollPart.HEAD.index ? DragEnd.ARMS : DragEnd.LEGS;
    }

    private static DragTarget targetFor(Player dragger, int bodyId, DragEnd end) {
        Vec3 forward = facingOf(dragger);
        Vec3 base = dragger.position();
        double hold = holdDistance(dragger, bodyId, end, base, forward);
        Vec3 anchor = base.add(forward.scale(hold)).add(0.0, 0.62, 0.0);
        return new DragTarget(anchor, forward, 45.0F, end == DragEnd.ARMS ? 0.05F : 0.03F, 10.0F, 1.1F, 200.0F);
    }

    private static Vec3 facingOf(Player dragger) {
        float yaw = (float)Math.toRadians(dragger.getYHeadRot());
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    private static double holdDistance(Player dragger, int bodyId, DragEnd end, Vec3 base, Vec3 forward) {
        Vec3 grip = gripPosition(bodyId, end);
        if (grip == null) {
            return 0.48;
        } else {
            double dx = grip.x - base.x;
            double dz = grip.z - base.z;
            double current = Math.sqrt(dx * dx + dz * dz);
            if (current > 0.62) {
                return 0.62;
            } else if (current >= 0.32) {
                return current;
            } else {
                Vec3 motion = dragger.getDeltaMovement();
                double approach = motion.x * forward.x + motion.z * forward.z;
                return approach > 0.015 ? Math.max(current, 0.2) : 0.32;
            }
        }
    }

    private static Vec3 gripPosition(int bodyId, DragEnd end) {
        RagdollState state = (RagdollState)RagdollifiedApi.getState(bodyId).orElse(null);
        if (state == null) {
            return null;
        } else {
            Vec3 left = (Vec3)state.partPositions().get(end == DragEnd.ARMS ? RagdollPart.LEFT_ARM : RagdollPart.LEFT_LEG);
            Vec3 right = (Vec3)state.partPositions().get(end == DragEnd.ARMS ? RagdollPart.RIGHT_ARM : RagdollPart.RIGHT_LEG);
            return left != null && right != null ? left.add(right).scale(0.5) : null;
        }
    }

    public static Vec3 gripOf(UUID dragger) {
        if (dragger == null) {
            return null;
        } else {
            for (Entry<Integer, ClientDownedState.Drag> entry : ClientDownedState.drags()) {
                if (entry.getValue().dragger().equals(dragger)) {
                    return gripPosition(entry.getKey(), endFor(entry.getValue().part()));
                }
            }

            return null;
        }
    }

    public static double holdHeight() {
        return 0.62;
    }

    public static void stop(int entityId) {
        DragDriver.Session session = SESSIONS.remove(entityId);
        if (session != null) {
            session.handle().close();
        }
    }

    public static void clear() {
        for (DragDriver.Session session : SESSIONS.values()) {
            session.handle().close();
        }

        SESSIONS.clear();
    }

    private record Session(UUID dragger, DragEnd end, RagdollDrag handle) {
    }
}
