package com.example.remotec4.api.collision;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class C4OBBCollisionProviders {
    private static final List<C4OBBCollisionProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private C4OBBCollisionProviders() {
    }

    public static void register(C4OBBCollisionProvider provider) {
        if (provider.id() != null && !provider.id().isBlank()) {
            if (PROVIDERS.stream().anyMatch(registered -> registered.id().equals(provider.id()))) {
                throw new IllegalArgumentException("C4 OBB provider already registered: " + provider.id());
            } else {
                PROVIDERS.add(provider);
            }
        } else {
            throw new IllegalArgumentException("C4 OBB provider id must not be blank");
        }
    }

    @Nullable
    public static C4OBBHit findHit(Level level, Vec3 start, Vec3 end, double surfaceOffset) {
        return PROVIDERS.stream()
            .map(provider -> provider.findHit(level, start, end, surfaceOffset))
            .filter(hit -> hit != null)
            .min(Comparator.comparingDouble(hit -> start.distanceToSqr(hit.position())))
            .orElse(null);
    }

    @Nullable
    public static C4OBBAttachmentPose getPose(
        String providerId, Level level, UUID targetId, Vec3 localOffset, Vec3 localNormal, String subTarget, float partialTick
    ) {
        return PROVIDERS.stream()
            .filter(provider -> provider.id().equals(providerId))
            .findFirst()
            .map(provider -> provider.getPose(level, targetId, localOffset, localNormal, subTarget, partialTick))
            .orElse(null);
    }

    public static boolean isProxy(Entity entity) {
        return PROVIDERS.stream().anyMatch(provider -> provider.isProxy(entity));
    }
}
