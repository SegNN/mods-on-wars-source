package dev.mcsrts.block;

import dev.mcsrts.server.Units;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class MedpostBlockEntity extends BlockEntity {
    private static final double HEAL_RADIUS = 5.0;
    private static final float HEAL_AMOUNT = 2.0F;

    MedpostBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MEDPOST_BE.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, MedpostBlockEntity be) {
        if (level instanceof ServerLevel serverLevel && (serverLevel.getGameTime() + pos.asLong()) % 20L == 0L) {
            AABB area = new AABB(pos).inflate(HEAL_RADIUS);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    area,
                    entity -> entity.isAlive()
                            && entity.getHealth() < entity.getMaxHealth()
                            && Units.canMedpostHeal(entity, pos))) {
                if (target.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= 25.0) {
                    target.heal(HEAL_AMOUNT);
                    serverLevel.sendParticles(
                            ParticleTypes.HAPPY_VILLAGER,
                            target.getX(),
                            target.getY() + 1.2,
                            target.getZ(),
                            6,
                            0.35,
                            0.5,
                            0.35,
                            0.0);
                }
            }
        }
    }
}
