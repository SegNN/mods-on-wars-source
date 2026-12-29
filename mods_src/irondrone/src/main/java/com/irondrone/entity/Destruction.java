package com.irondrone.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent.Detonate;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

public final class Destruction {
    private static final double DEBRIS_SHARE = 0.3;
    private static final double DEBRIS_PER_POWER = 3.0;
    private static final int MOST_DEBRIS = 40;
    private static final double DEBRIS_SPEED = 0.09;
    private static final double DEBRIS_LIFT = 0.3;
    private static final double COLLAPSE_REACH = 1.3;
    private static final int LEAST_COLLAPSE = 4;
    private static final int MOST_COLLAPSE_REACH = 16;
    private static final int COLLAPSE_AFTER = 12;
    private static final int MOST_FALLING = 1500;
    private static final int SETTLE_DOWN = 16;
    private static final int SETTLE_UP = 8;
    private static final double CAVE_IN = 2.2;
    private static final int MOST_CAVE_IN = 48;
    private static final double CRACKS = 2.4;
    private static final int MOST_CRACKS = 120;
    private static final Set<FallingBlockEntity> RUBBLE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Explosion> OURS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ServerLevel, List<Destruction.Later>> LATER = new WeakHashMap<>();
    private static int crackId = -1073741824;
    private static final RecentBlasts CRACKED = new RecentBlasts(40);
    private static final Set<Explosion> CALM = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int CALM_DEBRIS = 10;
    private static final double CALM_SPEED = 0.3;
    private static final double CALM_LIFT = 0.4;
    private static Explosion marking;

    private Destruction() {
    }

    static void mark(Explosion explosion, boolean calm) {
        if (explosion != marking) {
            marking = explosion;
            OURS.add(explosion);
            if (calm) {
                CALM.add(explosion);
            }
        }
    }

    public static void onDetonate(Detonate event) {
        if (event.getExplosion() == marking) {
            marking = null;
        }

        if (event.getLevel() instanceof ServerLevel level && OURS.remove(event.getExplosion())) {
            Vec3 from = event.getExplosion().center();
            float power = event.getExplosion().radius();
            RandomSource r = level.random;
            boolean calm = CALM.remove(event.getExplosion());
            int left = Math.min(calm ? 10 : 40, (int)(power * 3.0));
            Iterator<BlockPos> it = event.getAffectedBlocks().iterator();

            while (it.hasNext() && left > 0) {
                BlockPos p = it.next();
                BlockState s = level.getBlockState(p);
                if (!(r.nextDouble() > 0.3) && throwable(level, p, s)) {
                    it.remove();
                    Vec3 away = Vec3.atCenterOf(p).subtract(from);
                    away = away.lengthSqr() < 1.0E-4 ? new Vec3(r.nextGaussian(), 0.5, r.nextGaussian()).normalize() : away.normalize();
                    double speed = 0.09 * Math.sqrt(power) * (0.7 + 0.6 * r.nextDouble()) * (calm ? 0.3 : 1.0);
                    throwOut(level, p, debris(s), away.scale(speed).add(0.0, 0.3 * (0.6 + 0.8 * r.nextDouble()) * (calm ? 0.4 : 1.0), 0.0));
                    left--;
                }
            }
        }
    }

    public static void after(ServerLevel level, Vec3 at, float power) {
        double crater = Math.max(1.5, WarheadBlast.craterRadius(power));
        double reach = Math.max(crater * 2.4 + 3.0, Mth.clamp(crater * 2.2, 3.0, 10.0) + 2.0);
        boolean there = MunitionChunkLoader.loaded(level, new AABB(at, at).inflate(reach, 0.0, reach));
        if (there && !CRACKED.covered(level, at, power, Math.max(3.0, crater * 1.5))) {
            cracks(level, at, crater);
        }

        later(level, 12, l -> collapse(l, at, power));
        if (there && underground(level, at)) {
            caveIn(level, at, crater);
        }
    }

    static void throwOut(ServerLevel level, BlockPos p, BlockState state, Vec3 velocity) {
        FallingBlockEntity block = rubble(FallingBlockEntity.fall(level, p, state));
        block.setDeltaMovement(velocity);
        block.hurtMarked = true;
    }

    static FallingBlockEntity rubble(FallingBlockEntity block) {
        block.disableDrop();
        RUBBLE.add(block);
        return block;
    }

    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level
            && event.getEntity() instanceof FallingBlockEntity block
            && RUBBLE.remove(block)
            && block.getRemovalReason() == RemovalReason.DISCARDED) {
            BlockState state = block.getBlockState();
            BlockPos at = block.blockPosition();
            if (!level.getBlockState(at).is(state.getBlock())) {
                Vec3 where = block.position();
                later(
                    level,
                    1,
                    l -> {
                        BlockPos q = at;

                        for (int i = 0;
                            i < 16 && q.getY() > l.getMinBuildHeight() && l.getBlockState(q).canBeReplaced() && FallingBlock.isFree(l.getBlockState(q.below()));
                            i++
                        ) {
                            q = q.below();
                        }

                        for (int i = 0; i < 8 && !l.getBlockState(q).canBeReplaced(); i++) {
                            q = q.above();
                        }

                        if (MunitionChunkLoader.loaded(l, q) && l.getBlockState(q).canBeReplaced()) {
                            l.setBlock(q, state, 3);
                        } else {
                            Block.popResource(l, BlockPos.containing(where), new ItemStack(state.getBlock()));
                        }
                    }
                );
            }
        }
    }

    static boolean throwable(ServerLevel level, BlockPos p, BlockState state) {
        return !state.isAir()
            && state.getFluidState().isEmpty()
            && !state.hasBlockEntity()
            && !twoPart(state)
            && state.getDestroySpeed(level, p) >= 0.0F
            && !state.getCollisionShape(level, p).isEmpty()
            && !state.is(Blocks.GLASS_BLOCKS)
            && !state.is(Blocks.GLASS_PANES)
            && !state.is(BlockTags.LEAVES);
    }

    static BlockState debris(BlockState state) {
        Block b = state.getBlock();
        if (b == net.minecraft.world.level.block.Blocks.GRASS_BLOCK
            || b == net.minecraft.world.level.block.Blocks.PODZOL
            || b == net.minecraft.world.level.block.Blocks.MYCELIUM
            || b == net.minecraft.world.level.block.Blocks.DIRT_PATH
            || b == net.minecraft.world.level.block.Blocks.FARMLAND
            || b == net.minecraft.world.level.block.Blocks.ROOTED_DIRT) {
            return net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        } else if (b == net.minecraft.world.level.block.Blocks.STONE) {
            return net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState();
        } else if (b == net.minecraft.world.level.block.Blocks.DEEPSLATE) {
            return net.minecraft.world.level.block.Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        } else if (b == net.minecraft.world.level.block.Blocks.STONE_BRICKS) {
            return net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        } else if (b == net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS) {
            return net.minecraft.world.level.block.Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        } else if (b == net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES) {
            return net.minecraft.world.level.block.Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        } else {
            return b == net.minecraft.world.level.block.Blocks.NETHER_BRICKS
                ? net.minecraft.world.level.block.Blocks.CRACKED_NETHER_BRICKS.defaultBlockState()
                : state;
        }
    }

    private static boolean twoPart(BlockState state) {
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.getBlock() instanceof BedBlock;
    }

    static void collapse(ServerLevel level, Vec3 at, float power) {
        int reach = Mth.clamp(Mth.ceil(power * 1.3), 4, 16);
        BlockPos c = BlockPos.containing(at);
        int x0 = c.getX() - reach;
        int z0 = c.getZ() - reach;
        int y0 = Math.max(level.getMinBuildHeight(), c.getY() - reach / 2);
        int y1 = Math.min(level.getMaxBuildHeight() - 1, c.getY() + 2 * reach);
        int sx = 2 * reach + 1;
        int sy = y1 - y0 + 1;
        int sz = 2 * reach + 1;
        if (sy > 0) {
            byte[] kind = new byte[sx * sy * sz];
            boolean[] held = new boolean[kind.length];
            ArrayDeque<Integer> reached = new ArrayDeque<>();
            MutableBlockPos m = new MutableBlockPos();

            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    for (int x = 0; x < sx; x++) {
                        m.set(x0 + x, y0 + y, z0 + z);
                        int i = (y * sz + z) * sx + x;
                        if (!MunitionChunkLoader.loaded(level, m)) {
                            kind[i] = 2;
                        } else {
                            BlockState s = level.getBlockState(m);
                            if (s.isAir() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.getCollisionShape(level, m).isEmpty()) {
                                continue;
                            }

                            kind[i] = (byte)(
                                !WarheadBlast.ground(s) && !(s.getDestroySpeed(level, m) < 0.0F) && !(s.getBlock().getExplosionResistance() >= 600.0F) ? 1 : 2
                            );
                        }

                        boolean edge = x == 0 || x == sx - 1 || z == 0 || z == sz - 1 || y == 0 || y == sy - 1;
                        if (kind[i] == 2 || edge) {
                            held[i] = true;
                            reached.add(i);
                        }
                    }
                }
            }

            while (!reached.isEmpty()) {
                int ix = reached.poll();

                for (int d = 0; d < 6; d++) {
                    int j = neighbour(ix, d, sx, sy, sz);
                    if (j >= 0 && kind[j] == 1 && !held[j]) {
                        held[j] = true;
                        reached.add(j);
                    }
                }
            }

            double near = (power + 3.0F) * (power + 3.0F);
            List<BlockPos> loose = new ArrayList<>();
            boolean[] seen = new boolean[kind.length];
            List<Integer> piece = new ArrayList<>();

            for (int ix = 0; ix < kind.length; ix++) {
                if (kind[ix] == 1 && !held[ix] && !seen[ix]) {
                    piece.clear();
                    boolean byBlast = false;
                    seen[ix] = true;
                    reached.add(ix);

                    while (!reached.isEmpty()) {
                        int j = reached.poll();
                        piece.add(j);
                        double dx = x0 + j % sx + 0.5 - at.x;
                        double dy = y0 + j / (sx * sz) + 0.5 - at.y;
                        double dz = z0 + j / sx % sz + 0.5 - at.z;
                        byBlast |= dx * dx + dy * dy + dz * dz <= near;

                        for (int dxx = 0; dxx < 6; dxx++) {
                            int k = neighbour(j, dxx, sx, sy, sz);
                            if (k >= 0 && kind[k] == 1 && !held[k] && !seen[k]) {
                                seen[k] = true;
                                reached.add(k);
                            }
                        }
                    }

                    if (byBlast) {
                        for (int j : piece) {
                            loose.add(new BlockPos(x0 + j % sx, y0 + j / (sx * sz), z0 + j / sx % sz));
                        }
                    }
                }
            }

            if (!loose.isEmpty()) {
                loose.sort(Comparator.comparingInt(Vec3i::getY));
                RandomSource r = level.random;
                int falling = 0;
                int sounds = 0;

                for (BlockPos p : loose) {
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir()) {
                        if (sounds < 6 && r.nextInt(Math.max(1, loose.size() / 6)) == 0) {
                            level.playSound(null, p, s.getSoundType().getBreakSound(), SoundSource.BLOCKS, 3.0F, 0.5F + r.nextFloat() * 0.2F);
                            sounds++;
                        }

                        if (r.nextInt(4) == 0) {
                            level.sendParticles(
                                new BlockParticleOption(ParticleTypes.BLOCK, s), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.4, 0.4, 0.4, 0.05
                            );
                        }

                        if (s.hasBlockEntity() || twoPart(s)) {
                            level.destroyBlock(p, true);
                        } else if (falling < 1500) {
                            rubble(FallingBlockEntity.fall(level, p, debris(s))).setHurtsEntities(1.0F, 12);
                            falling++;
                        }
                    }
                }
            }
        }
    }

    private static int neighbour(int i, int d, int sx, int sy, int sz) {
        int x = i % sx;
        int z = i / sx % sz;
        int y = i / (sx * sz);

        return switch (d) {
            case 0 -> x < sx - 1 ? i + 1 : -1;
            case 1 -> x > 0 ? i - 1 : -1;
            case 2 -> z < sz - 1 ? i + sx : -1;
            case 3 -> z > 0 ? i - sx : -1;
            case 4 -> y < sy - 1 ? i + sx * sz : -1;
            default -> y > 0 ? i - sx * sz : -1;
        };
    }

    private static boolean underground(ServerLevel level, Vec3 at) {
        BlockPos c = BlockPos.containing(at);
        if (level.canSeeSky(c.above())) {
            return false;
        } else {
            for (int dy = 1; dy <= 12; dy++) {
                if (WarheadBlast.ground(level.getBlockState(c.above(dy)))) {
                    return true;
                }
            }

            return false;
        }
    }

    private static void caveIn(ServerLevel level, Vec3 at, double crater) {
        RandomSource r = level.random;
        double reach = Mth.clamp(crater * 2.2, 3.0, 10.0);
        int n = Mth.ceil(reach);
        int left = 48;
        BlockPos c = BlockPos.containing(at);

        for (BlockPos p : BlockPos.betweenClosed(c.offset(-n, 0, -n), c.offset(n, Mth.ceil(reach * 1.5), n))) {
            double d = Math.sqrt(p.distToCenterSqr(at)) / reach;
            if (!(d > 1.0) && left > 0) {
                BlockState s = level.getBlockState(p);
                if (s.is(net.minecraft.world.level.block.Blocks.POINTED_DRIPSTONE) && s.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN) {
                    BlockPos at2 = p.immutable();
                    later(level, 2 + r.nextInt(20), l -> {
                        BlockState now = l.getBlockState(at2);
                        if (now.is(net.minecraft.world.level.block.Blocks.POINTED_DRIPSTONE)) {
                            FallingBlockEntity block = FallingBlockEntity.fall(l, at2, now);
                            block.disableDrop();
                            block.setHurtsEntities(6.0F, 40);
                        }
                    });
                    left--;
                } else if (WarheadBlast.ground(s) && level.getBlockState(p.below()).isAir() && !(r.nextDouble() > 0.6 * (1.0 - d)) && throwable(level, p, s)) {
                    BlockPos at2 = p.immutable();
                    later(
                        level,
                        4 + r.nextInt(36),
                        l -> {
                            BlockState now = l.getBlockState(at2);
                            if (WarheadBlast.ground(now) && l.getBlockState(at2.below()).isAir()) {
                                l.sendParticles(
                                    new BlockParticleOption(ParticleTypes.FALLING_DUST, now),
                                    at2.getX() + 0.5,
                                    at2.getY() - 0.05,
                                    at2.getZ() + 0.5,
                                    8,
                                    0.6,
                                    0.0,
                                    0.6,
                                    0.0
                                );
                                rubble(
                                        FallingBlockEntity.fall(
                                            l, at2, r.nextInt(3) == 0 ? net.minecraft.world.level.block.Blocks.GRAVEL.defaultBlockState() : debris(now)
                                        )
                                    )
                                    .setHurtsEntities(1.5F, 16);
                                if (r.nextInt(3) == 0) {
                                    l.playSound(null, at2, now.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.5F, 0.6F + r.nextFloat() * 0.2F);
                                }
                            }
                        }
                    );
                    left--;
                }
            }
        }

        for (int t = 0; t < 30; t += 3) {
            later(
                level,
                t,
                l -> {
                    for (int k = 0; k < 6; k++) {
                        BlockPos px = c.offset(r.nextInt(2 * n + 1) - n, 0, r.nextInt(2 * n + 1) - n);

                        for (int dy = 1; dy <= n + 4; dy++) {
                            BlockState sx = l.getBlockState(px.above(dy));
                            if (!sx.isAir()) {
                                l.sendParticles(
                                    new BlockParticleOption(ParticleTypes.FALLING_DUST, sx),
                                    px.getX() + 0.5,
                                    px.getY() + dy - 0.05,
                                    px.getZ() + 0.5,
                                    4,
                                    0.5,
                                    0.0,
                                    0.5,
                                    0.0
                                );
                                break;
                            }
                        }
                    }
                }
            );
        }
    }

    private static void cracks(ServerLevel level, Vec3 at, double crater) {
        RandomSource r = level.random;
        double from = crater * 0.6;
        double to = crater * 2.4 + 1.5;
        int n = Mth.ceil(to);
        int left = 120;
        BlockPos c = BlockPos.containing(at);

        for (BlockPos p : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
            double d = Math.sqrt(p.distToCenterSqr(at));
            if (!(d < from) && !(d > to) && r.nextInt(2) != 0 && left > 0) {
                BlockState s = level.getBlockState(p);
                if (!s.isAir() && s.getFluidState().isEmpty() && !(s.getDestroySpeed(level, p) < 0.0F) && open(level, p)) {
                    int stage = Mth.clamp((int)(2.0 + 7.0 * (1.0 - (d - from) / (to - from))), 1, 9);
                    level.destroyBlockProgress(crackId++, p.immutable(), stage);
                    left--;
                }
            }
        }
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(p.relative(d)).isAir()) {
                return true;
            }
        }

        return false;
    }

    static void later(ServerLevel level, int ticks, Consumer<ServerLevel> then) {
        LATER.computeIfAbsent(level, l -> new ArrayList<>()).add(new Destruction.Later(level.getGameTime() + ticks, then));
    }

    public static void onServerTick(Post event) {
        if (!LATER.isEmpty()) {
            for (Entry<ServerLevel, List<Destruction.Later>> e : LATER.entrySet()) {
                ServerLevel level = e.getKey();
                long now = level.getGameTime();
                List<Destruction.Later> due = new ArrayList<>();
                e.getValue().removeIf(lx -> lx.due() <= now && due.add(lx));

                for (Destruction.Later l : due) {
                    l.then().accept(level);
                }
            }
        }
    }

    private record Later(long due, Consumer<ServerLevel> then) {
    }
}
