package com.irondrone.entity;

import com.irondrone.IronDrone;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;

public final class BlastRays {
    private static final double[] DX;
    private static final double[] DY;
    private static final double[] DZ;
    private static final Map<Class<?>, Boolean> PLAIN_BLOWN;
    private static final boolean CHECK;

    private BlastRays() {
    }

    public static void cast(
        Explosion explosion,
        ServerLevel level,
        double x,
        double y,
        double z,
        float radius,
        boolean fire,
        ExplosionDamageCalculator calculator,
        List<BlockPos> out
    ) {
        RandomSource random = level.random;
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();
        double reach = (Math.ceil(radius * 1.3F / 0.22500001F) + 2.0) * 0.3 + 1.0;
        int cx0 = Mth.floor(x - reach) >> 4;
        int cz0 = Mth.floor(z - reach) >> 4;
        int cx1 = Mth.floor(x + reach) >> 4;
        int cz1 = Mth.floor(z + reach) >> 4;
        int w = cx1 - cx0 + 1;
        LevelChunk[] chunks = new LevelChunk[w * (cz1 - cz0 + 1)];
        boolean[] looked = new boolean[chunks.length];
        LongOpenHashSet hit = new LongOpenHashSet();
        MutableBlockPos pos = new MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        float[] lengths = new float[DX.length];

        for (int n = 0; n < lengths.length; n++) {
            lengths[n] = radius * (0.7F + random.nextFloat() * 0.6F);
        }

        for (int n = 0; n < DX.length; n++) {
            float f = lengths[n];
            double px = x;
            double py = y;
            double pz = z;
            double sx = DX[n];
            double sy = DY[n];
            double sz = DZ[n];
            int scx = Integer.MIN_VALUE;
            int scy = Integer.MIN_VALUE;
            int scz = Integer.MIN_VALUE;
            LevelChunkSection section = null;

            for (boolean empty = true; f > 0.0F; f -= 0.22500001F) {
                int bx = Mth.floor(px);
                int by = Mth.floor(py);
                int bz = Mth.floor(pz);
                if (by < minY || by >= maxY) {
                    break;
                }

                int cx = bx >> 4;
                int cy = by >> 4;
                int cz = bz >> 4;
                if (cx != scx || cy != scy || cz != scz) {
                    scx = cx;
                    scy = cy;
                    scz = cz;
                    LevelChunk chunk;
                    if (cx >= cx0 && cx <= cx1 && cz >= cz0 && cz <= cz1) {
                        int i = cx - cx0 + (cz - cz0) * w;
                        if (!looked[i]) {
                            looked[i] = true;
                            chunks[i] = level.getChunkSource().getChunkNow(cx, cz);
                        }

                        chunk = chunks[i];
                    } else {
                        chunk = level.getChunkSource().getChunkNow(cx, cz);
                    }

                    if (chunk == null) {
                        break;
                    }

                    section = chunk.getSections()[level.getSectionIndexFromSectionY(cy)];
                    empty = section.hasOnlyAir();
                }

                BlockState state = empty ? air : section.getBlockState(bx & 15, by & 15, bz & 15);
                if (state.isAir()) {
                    if (fire) {
                        hit.add(BlockPos.asLong(bx, by, bz));
                    }
                } else {
                    FluidState fluid = state.getFluidState();
                    pos.set(bx, by, bz);
                    Optional<Float> resistance = calculator.getBlockExplosionResistance(explosion, level, pos, state, fluid);
                    if (resistance.isPresent()) {
                        f -= (resistance.get() + 0.3F) * 0.3F;
                    }

                    if (f > 0.0F && calculator.shouldBlockExplode(explosion, level, pos, state, f)) {
                        hit.add(pos.asLong());
                    }
                }

                px += sx;
                py += sy;
                pz += sz;
            }
        }

        if (CHECK) {
            check(explosion, level, x, y, z, fire, calculator, lengths, hit);
        }

        LongIterator it = hit.iterator();

        while (it.hasNext()) {
            out.add(BlockPos.of(it.nextLong()));
        }
    }

    private static void check(
        Explosion explosion,
        ServerLevel level,
        double x,
        double y,
        double z,
        boolean fire,
        ExplosionDamageCalculator calculator,
        float[] lengths,
        LongOpenHashSet own
    ) {
        long start = System.nanoTime();
        Set<BlockPos> set = new HashSet<>();

        for (int n = 0; n < DX.length; n++) {
            float f = lengths[n];
            double d4 = x;
            double d6 = y;
            double d8 = z;

            for (float f1 = 0.3F; f > 0.0F; f -= 0.22500001F) {
                BlockPos blockpos = BlockPos.containing(d4, d6, d8);
                BlockState blockstate = level.getBlockState(blockpos);
                FluidState fluidstate = level.getFluidState(blockpos);
                if (!level.isInWorldBounds(blockpos)) {
                    break;
                }

                Optional<Float> optional = calculator.getBlockExplosionResistance(explosion, level, blockpos, blockstate, fluidstate);
                if (optional.isPresent()) {
                    f -= (optional.get() + 0.3F) * 0.3F;
                }

                if (f > 0.0F && calculator.shouldBlockExplode(explosion, level, blockpos, blockstate, f)) {
                    set.add(blockpos);
                }

                d4 += DX[n];
                d6 += DY[n];
                d8 += DZ[n];
            }
        }

        long took = System.nanoTime() - start;
        int game = 0;
        int missing = 0;
        int air = 0;

        for (BlockPos p : set) {
            if (!fire && level.getBlockState(p).isAir()) {
                air++;
            } else {
                game++;
                if (!own.contains(p.asLong())) {
                    missing++;
                }
            }
        }

        int extra = 0;
        LongIterator it = own.iterator();

        while (it.hasNext()) {
            if (!set.contains(BlockPos.of(it.nextLong()))) {
                extra++;
            }
        }

        IronDrone.LOGGER
            .info(
                "Blast check: power {} at {} {} {}: the game's way {} blocks (+{} air, {} ms), own {}; the game's not found {}, found and not the game's {}",
                new Object[]{
                    explosion.radius(),
                    Mth.floor(x),
                    Mth.floor(y),
                    Mth.floor(z),
                    game,
                    air,
                    String.format(Locale.ROOT, "%.1f", took / 1000000.0),
                    own.size(),
                    missing,
                    extra
                }
            );
    }

    public static void blowOut(ServerLevel level, Explosion explosion, List<BlockPos> blown) {
        Util.shuffle(blown, level.random);
        List<BlockPos> standing = new ArrayList<>();
        List<BlockPos> whole = new ArrayList<>(blown.size());

        for (BlockPos p : blown) {
            BlockState s = level.getBlockState(p);
            if (plain(s)) {
                (s.isCollisionShapeFullBlock(level, p) ? whole : standing).add(p);
            }
        }

        standing.sort((a, b) -> Integer.compare(b.getY(), a.getY()));

        for (BlockPos px : standing) {
            blowOut(level, explosion, px);
        }

        for (BlockPos px : whole) {
            blowOut(level, explosion, px);
        }
    }

    private static void blowOut(ServerLevel level, Explosion explosion, BlockPos p) {
        BlockState now = level.getBlockState(p);
        if (plain(now)) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            now.getBlock().wasExploded(level, p, explosion);
        }
    }

    private static boolean plain(BlockState state) {
        if (!state.isAir() && !state.hasBlockEntity() && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            Block b = state.getBlock();
            return !(b instanceof BedBlock) && !(b instanceof InfestedBlock)
                ? PLAIN_BLOWN.computeIfAbsent(
                    b.getClass(),
                    c -> {
                        try {
                            return c.getMethod("onBlockExploded", BlockState.class, Level.class, BlockPos.class, Explosion.class).getDeclaringClass()
                                == IBlockExtension.class;
                        } catch (NoSuchMethodException var2) {
                            return false;
                        }
                    }
                )
                : false;
        } else {
            return false;
        }
    }

    static {
        List<double[]> rays = new ArrayList<>();

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                for (int l = 0; l < 16; l++) {
                    if (j == 0 || j == 15 || k == 0 || k == 15 || l == 0 || l == 15) {
                        double d0 = j / 15.0F * 2.0F - 1.0F;
                        double d1 = k / 15.0F * 2.0F - 1.0F;
                        double d2 = l / 15.0F * 2.0F - 1.0F;
                        double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                        d0 /= d3;
                        d1 /= d3;
                        d2 /= d3;
                        rays.add(new double[]{d0 * 0.3F, d1 * 0.3F, d2 * 0.3F});
                    }
                }
            }
        }

        DX = new double[rays.size()];
        DY = new double[rays.size()];
        DZ = new double[rays.size()];

        for (int i = 0; i < rays.size(); i++) {
            DX[i] = rays.get(i)[0];
            DY[i] = rays.get(i)[1];
            DZ[i] = rays.get(i)[2];
        }

        PLAIN_BLOWN = new ConcurrentHashMap<>();
        CHECK = Boolean.getBoolean("irondrone.blastCheck");
    }
}
