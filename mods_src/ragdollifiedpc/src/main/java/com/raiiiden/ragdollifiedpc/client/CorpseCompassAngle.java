package com.raiiiden.ragdollifiedpc.client;

import com.raiiiden.ragdollified.api.RagdollState;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpc.item.CorpseCompassItem;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CorpseCompassAngle implements ClampedItemPropertyFunction {
    private final CorpseCompassAngle.Wobble wobble = new CorpseCompassAngle.Wobble();
    private final CorpseCompassAngle.Wobble wobbleRandom = new CorpseCompassAngle.Wobble();

    public float unclampedCall(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
        Entity holder = (Entity)(entity != null ? entity : stack.getEntityRepresentation());
        if (holder == null) {
            return 0.0F;
        } else {
            if (level == null && holder.level() instanceof ClientLevel cl) {
                level = cl;
            }

            if (level == null) {
                return 0.0F;
            } else {
                long ticks = level.getGameTime();
                return CorpseCompassItem.hasTarget(stack) && dimensionMatches(stack, holder)
                    ? this.towards(holder, ticks, resolveTarget(level, stack))
                    : this.spinning(seed, ticks);
            }
        }
    }

    private static Vec3 resolveTarget(ClientLevel level, ItemStack stack) {
        UUID corpseId = CorpseCompassItem.getCorpseId(stack);
        if (corpseId != null) {
            for (Entity candidate : level.entitiesForRendering()) {
                if (candidate instanceof CorpseEntity corpse && corpseId.equals(corpse.getCorpseId())) {
                    return corpse.position();
                }
            }
        }

        int ragdollId = CorpseCompassItem.getRagdollEntityId(stack);
        UUID ownerId = CorpseCompassItem.getOwnerId(stack);
        if (ragdollId >= 0 && (ownerId == null || ownerId.equals(RagdollifiedApi.getPlayerUUID(ragdollId).orElse(null)))) {
            RagdollState state = (RagdollState)RagdollifiedApi.getState(ragdollId).orElse(null);
            if (state != null) {
                return state.torsoPosition();
            }
        }

        return CorpseCompassItem.getTargetPos(stack);
    }

    private static boolean dimensionMatches(ItemStack stack, Entity holder) {
        ResourceKey<Level> dim = CorpseCompassItem.getTargetDimension(stack);
        return dim == null || dim.equals(holder.level().dimension());
    }

    private float towards(Entity holder, long ticks, Vec3 target) {
        double angle = Math.atan2(target.z - holder.getZ(), target.x - holder.getX()) / (Math.PI * 2);
        double facing = Mth.positiveModulo(holder.getVisualRotationYInDegrees() / 360.0, 1.0);
        if (holder instanceof Player player && player.isLocalPlayer()) {
            if (this.wobble.shouldUpdate(ticks)) {
                this.wobble.update(ticks, 0.5 - (facing - 0.25));
            }

            return Mth.positiveModulo((float)(angle + this.wobble.rotation), 1.0F);
        } else {
            return Mth.positiveModulo((float)(0.5 - (facing - 0.25 - angle)), 1.0F);
        }
    }

    private float spinning(int seed, long ticks) {
        if (this.wobbleRandom.shouldUpdate(ticks)) {
            this.wobbleRandom.update(ticks, Math.random());
        }

        double d = this.wobbleRandom.rotation + hash(seed) / 2.1474836E9F;
        return Mth.positiveModulo((float)d, 1.0F);
    }

    private static int hash(int value) {
        return value * 1327217883;
    }

    private static final class Wobble {
        double rotation;
        private double deltaRotation;
        private long lastUpdateTick;

        boolean shouldUpdate(long ticks) {
            return this.lastUpdateTick != ticks;
        }

        void update(long ticks, double target) {
            this.lastUpdateTick = ticks;
            double d = Mth.positiveModulo(target - this.rotation + 0.5, 1.0) - 0.5;
            this.deltaRotation += d * 0.1;
            this.deltaRotation *= 0.8;
            this.rotation = Mth.positiveModulo(this.rotation + this.deltaRotation, 1.0);
        }
    }
}
