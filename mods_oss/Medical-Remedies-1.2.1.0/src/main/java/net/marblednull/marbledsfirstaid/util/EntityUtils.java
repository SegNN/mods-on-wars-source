package net.marblednull.marbledsfirstaid.util;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class EntityUtils {

    public static Entity getLookedAtEntity(Player player, double distance) {
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle();
        Vec3 reachVec = eyePos.add(lookVec.scale(distance));

        AABB aabb = player.getBoundingBox()
                .expandTowards(lookVec.scale(distance))
                .inflate(1.0D, 1.0D, 1.0D);

        EntityHitResult result = ProjectileUtil.getEntityHitResult(
                player,
                eyePos,
                reachVec,
                aabb,
                e -> !e.isSpectator() && e.isPickable() && e != player,
                distance * distance
        );

        return result != null ? result.getEntity() : null;
    }

    public static Entity getEntityByUUID(Level level, String uuidString) {
        try {
            UUID uuid = UUID.fromString(uuidString);

            if (level instanceof ServerLevel serverLevel) {
                return serverLevel.getEntity(uuid);

            } else if (level instanceof ClientLevel clientLevel) {
                for (Entity entity : clientLevel.entitiesForRendering()) {
                    if (entity.getUUID().equals(uuid)) {
                        return entity;
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid Entity UUID");
        }
        return null;
    }

}