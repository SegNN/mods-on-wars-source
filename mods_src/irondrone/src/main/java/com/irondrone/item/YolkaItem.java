package com.irondrone.item;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.YolkaEntity;
import com.irondrone.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.phys.Vec3;

public class YolkaItem extends ManpadsItem {
    private static final double HAND_RIGHT = 0.34;
    private static final double HAND_UP = 0.06;
    private static final double HAND_AHEAD = 1.0;

    public YolkaItem(Properties properties) {
        super(ManpadsItem.Kind.YOLKA, null, properties);
    }

    @Override
    protected boolean launch(ServerLevel server, Player player, Entity target, Vec3 from, Vec3 look) {
        if (target instanceof GuidedMunition drone) {
            YolkaEntity yolka = (YolkaEntity)((EntityType)ModEntities.YOLKA.get()).create(server);
            if (yolka == null) {
                return false;
            } else {
                Vec3 eye = player.getEyePosition();
                Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
                right = right.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F) : right.normalize();
                Vec3 at = eye.add(right.scale(0.34)).add(right.cross(look).scale(0.06)).add(look.scale(1.0));
                Vec3 toss = YolkaEntity.toss(look);
                yolka.moveTo(at.x, at.y - yolka.spec().centerY(), at.z, player.getYRot(), (float)(-Math.toDegrees(Math.asin(toss.y))));
                server.addFreshEntity(yolka);
                yolka.throwAt(look, drone, player.getUUID());
                server.playSound(null, at.x, at.y, at.z, (SoundEvent)SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.3F);
                return true;
            }
        } else {
            return false;
        }
    }
}
