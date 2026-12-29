package com.example.remotec4;

import com.example.remotec4.entity.C4ChargeEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE
)
public final class C4ChainReaction {
    private static final double REACTION_RADIUS = 6.0;

    private C4ChainReaction() {
    }

    @SubscribeEvent
    public static void onExplosion(Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Vec3 var6 = event.getExplosion().getPosition();
            AABB area = new AABB(var6, var6).inflate(6.0);

            for (C4ChargeEntity charge : level.getEntitiesOfClass(C4ChargeEntity.class, area)) {
                if (charge.distanceToSqr(var6) <= 36.0) {
                    charge.armForDetonation(level.getGameTime() + 1L);
                }
            }
        }
    }
}
