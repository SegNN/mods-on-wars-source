package ru.liko.tacz_mechanics.data.manager;

import java.util.Comparator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import ru.liko.tacz_mechanics.data.BulletInteractions;

public class BulletInteractionsManager extends BaseDataManager<BulletInteractions> {
    private static final Comparator<BulletInteractions> COMPARATOR = Comparator.comparingInt(BulletInteractions::getPriority)
        .thenComparing(i -> !i.getTarget().isEmpty() ? 0 : 1);
    public static final BulletInteractionsManager INSTANCE = new BulletInteractionsManager();

    private BulletInteractionsManager() {
        super("bullet_interactions", COMPARATOR, BulletInteractions.CODEC);
    }

    public BulletInteractions.PierceSettings findBlockPierce(
        ServerLevel level,
        ResourceLocation gunId,
        ResourceLocation ammoId,
        float damage,
        BlockHitResult result,
        BlockState state,
        double distance,
        RandomSource random
    ) {
        Map<ResourceLocation, BulletInteractions.BlockInteraction> interactions = this.byType(BulletInteractions.BlockInteraction.class);

        for (Entry<ResourceLocation, BulletInteractions.BlockInteraction> entry : interactions.entrySet()) {
            BulletInteractions.BlockInteraction interaction = entry.getValue();
            if (matchesTarget(interaction.target(), gunId, ammoId, damage)) {
                if (!interaction.blocks().isEmpty()) {
                    boolean matches = interaction.blocks().stream().anyMatch(b -> b.test(level, result.getBlockPos(), state));
                    if (!matches) {
                        continue;
                    }
                }

                BulletInteractions.PierceSettings pierce = interaction.pierce();
                if (this.canPierce(level, result.getBlockPos(), state, damage, distance, pierce, random)) {
                    this.logger.debug("Using block pierce interaction: {}", entry.getKey());
                    return pierce;
                }
            }
        }

        return null;
    }

    private boolean canPierce(
        ServerLevel level, BlockPos pos, BlockState state, float damage, double distance, BulletInteractions.PierceSettings pierce, RandomSource random
    ) {
        if (damage < pierce.minDamage()) {
            return false;
        } else if (pierce.maxDistance() >= 0.0F && distance > pierce.maxDistance()) {
            return false;
        } else {
            if (pierce.maxHardness() >= 0.0F) {
                float hardness = state.getDestroySpeed(level, pos);
                if (hardness < 0.0F || hardness > pierce.maxHardness()) {
                    return false;
                }
            }

            return !(pierce.chance() < 1.0F) || !(random.nextFloat() > pierce.chance());
        }
    }
}
