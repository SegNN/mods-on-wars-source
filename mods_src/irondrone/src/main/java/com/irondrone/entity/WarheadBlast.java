package com.irondrone.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public class WarheadBlast extends BlastPressure {
    private static final float HOLDS = 0.4F;
    private static final double CRATER = 0.3;
    private static final double LEAST_CRATER = 1.2;
    private static final double DISH = 0.35;
    private static final double ROCK = 0.6;
    private static final double THROWN = 1.7;
    private static final double EJECTA = 0.35;
    private static final double EJECTA_PER_RADIUS = 5.0;
    private static final int MOST_EJECTA = 24;
    private final float harm;
    private final float holds;
    private final boolean calm;
    private static final int BUILT_ROUND = 20;

    public WarheadBlast(float harm) {
        this(harm, 0.4F, false);
    }

    public WarheadBlast(float harm, float holds, boolean calm) {
        this.harm = harm;
        this.holds = holds;
        this.calm = calm;
    }

    public float getEntityDamageAmount(Explosion explosion, Entity entity) {
        return super.getEntityDamageAmount(explosion, entity) * this.harm;
    }

    @Override
    protected float vehicleShare() {
        return this.harm;
    }

    public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
        Destruction.mark(explosion, this.calm);
        Optional<Float> resistance = super.getBlockExplosionResistance(explosion, level, pos, state, fluid);
        return fluid.isEmpty() && !state.isAir() ? resistance.map(r -> r * this.holds) : resistance;
    }

    public static void crater(ServerLevel level, Vec3 at, float power) {
        crater(level, at, power, true);
    }

    public static void crater(ServerLevel level, Vec3 at, float power, boolean thrown) {
        double r = craterRadius(power);
        if (!(r < 1.2)) {
            RandomSource random = level.random;
            BlockPos c = BlockPos.containing(at);
            int n = Mth.ceil(r);
            List<BlockPos> gone = new ArrayList<>();
            List<BlockState> was = new ArrayList<>();

            for (BlockPos p : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
                double dx = p.getX() + 0.5 - at.x;
                double dy = p.getY() + 0.5 - at.y;
                double dz = p.getZ() + 0.5 - at.z;
                double flat = Math.sqrt(dx * dx + dz * dz);
                if (!(flat > r * 1.05)) {
                    BlockState s = level.getBlockState(p);
                    float hold = s.getBlock().getExplosionResistance();
                    if (!s.isAir() && s.getFluidState().isEmpty() && !(s.getDestroySpeed(level, p) < 0.0F) && !(hold >= 600.0F)) {
                        double edge = r * (0.85 + 0.2 * random.nextDouble()) * (hold >= 6.0F ? 0.6 : 1.0);
                        double k = flat / edge;
                        boolean blown = dy < 0.0 ? k < 1.0 && -dy <= 0.35 * edge * (1.0 - k * k) : Math.sqrt(flat * flat + dy * dy * 2.25) <= edge;
                        if (blown) {
                            gone.add(p.immutable());
                            was.add(s);
                        }
                    }
                }
            }

            for (BlockPos px : gone) {
                level.setBlock(px, Blocks.AIR.defaultBlockState(), 3);
            }

            int flung = 0;
            int most = thrown ? Mth.clamp((int)(r * 5.0), 4, 24) : 0;

            for (int i = 0; i < gone.size() && flung < most; i++) {
                BlockPos px = gone.get(i);
                BlockState s = was.get(i);
                if (px.getY() >= c.getY() - 1 && !(random.nextDouble() > 0.35) && Destruction.throwable(level, px, s)) {
                    Vec3 out = new Vec3(px.getX() + 0.5 - at.x, 0.0, px.getZ() + 0.5 - at.z);
                    out = out.lengthSqr() < 0.01 ? new Vec3(random.nextGaussian(), 0.0, random.nextGaussian()).normalize() : out.normalize();
                    Destruction.throwOut(
                        level,
                        px,
                        Destruction.debris(s),
                        out.scale((0.12 + 0.2 * random.nextDouble()) * Math.sqrt(r)).add(0.0, 0.32 + 0.22 * random.nextDouble(), 0.0)
                    );
                    flung++;
                }
            }

            int out = Mth.ceil(r * 1.7);

            for (int x = -out; x <= out; x++) {
                for (int z = -out; z <= out; z++) {
                    double k = Math.sqrt(x * x + z * z) / (r * 1.7);
                    if (!(k > 1.0) && !(random.nextDouble() < k * k)) {
                        BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, c.offset(x, 0, z)).below();
                        if (Math.abs(top.getY() - c.getY()) <= n + 1 && level.getBlockState(top).is(Blocks.GRASS_BLOCK)) {
                            level.setBlock(top, (random.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    public static double craterRadius(float power) {
        return 0.3 * power;
    }

    public static boolean building(Level level, Vec3 c) {
        BlockPos at = BlockPos.containing(c);
        MutableBlockPos p = new MutableBlockPos();
        int top = Integer.MIN_VALUE;

        for (int i = 0; i <= 12; i++) {
            p.set(at.getX(), at.getY() - i, at.getZ());
            if (!level.hasChunkAt(p)) {
                return false;
            }

            if (level.getBlockState(p).blocksMotion()) {
                top = p.getY();
                break;
            }
        }

        if (top != Integer.MIN_VALUE && built(level.getBlockState(p))) {
            for (int d = 1; d <= 12; d++) {
                p.set(at.getX(), top - d, at.getZ());
                BlockState s = level.getBlockState(p);
                if (!s.blocksMotion()) {
                    return true;
                }

                if (!built(s)) {
                    break;
                }
            }
        }

        int from = top == Integer.MIN_VALUE ? at.getY() - 3 : Math.max(top + 1, at.getY() - 3);
        int to = Math.max(from + 5, at.getY() + 5);
        int walls = 0;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int y = from; y <= to; y++) {
                    p.set(at.getX() + dx, y, at.getZ() + dz);
                    if (level.hasChunkAt(p)) {
                        BlockState sx = level.getBlockState(p);
                        if (sx.blocksMotion() && built(sx)) {
                            if (++walls >= 20) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    private static boolean built(BlockState s) {
        return !ground(s) && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES) && s.getFluidState().isEmpty();
    }

    public static boolean ground(BlockState state) {
        return state.is(BlockTags.DIRT)
            || state.is(BlockTags.SAND)
            || state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(BlockTags.ICE)
            || state.is(BlockTags.NYLIUM)
            || state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
            || state.is(Blocks.GRAVEL)
            || state.is(Blocks.SUSPICIOUS_GRAVEL)
            || state.is(Blocks.CLAY)
            || state.is(Blocks.FARMLAND)
            || state.is(Blocks.DIRT_PATH)
            || state.is(Blocks.SNOW_BLOCK)
            || state.is(Blocks.POWDER_SNOW)
            || state.is(Blocks.DRIPSTONE_BLOCK)
            || state.is(Blocks.END_STONE)
            || state.is(Blocks.SOUL_SAND)
            || state.is(Blocks.SOUL_SOIL)
            || state.is(Blocks.MAGMA_BLOCK)
            || state.is(Blocks.BEDROCK);
    }
}
