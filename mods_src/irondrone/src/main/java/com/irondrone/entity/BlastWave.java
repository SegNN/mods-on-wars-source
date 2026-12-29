package com.irondrone.entity;

import com.irondrone.network.BlastShardsPayload;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

public final class BlastWave {
    private static final double REACH_PER_POWER = 8.0;
    private static final double SOUND = 17.0;
    private static final double SURE = 0.35;
    private static final int MOST = 1500;
    private static final double SEEN = 192.0;
    private static final int MOST_FOUND = 4000;
    private static final int MOST_LOOKS = 500;
    private static final Map<ServerLevel, List<BlastWave.Break>> PENDING = new WeakHashMap<>();
    private static final double CLUSTER = 0.5;
    private static final double CLUSTER_LEAST = 4.0;
    private static final RecentBlasts RECENT = new RecentBlasts(40);
    private static final Reference2DoubleOpenHashMap<BlockState> REACH = new Reference2DoubleOpenHashMap();
    private static volatile boolean stale;

    private BlastWave() {
    }

    public static void forget() {
        stale = true;
    }

    static double reach(BlockState state) {
        double known = REACH.getDouble(state);
        if (known < 0.0) {
            known = reachOf(state);
            REACH.put(state, known);
        }

        return known;
    }

    private static double reachOf(BlockState state) {
        if (!state.is(Blocks.GLASS_BLOCKS) && !state.is(Blocks.GLASS_PANES)) {
            Block b = state.getBlock();
            if (state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_TRAPDOORS)
                || b instanceof TorchBlock
                || b instanceof LanternBlock
                || b instanceof FlowerPotBlock
                || state.is(BlockTags.CANDLES)) {
                return 0.35;
            } else {
                return !state.is(BlockTags.LEAVES) && !(b instanceof BushBlock) ? 0.0 : 0.18;
            }
        } else {
            return 1.0;
        }
    }

    private static boolean glass(BlockState state) {
        return state.is(Blocks.GLASS_BLOCKS) || state.is(Blocks.GLASS_PANES);
    }

    public static void blast(ServerLevel level, Vec3 at, float power) {
        if (stale) {
            stale = false;
            REACH.clear();
        }

        if (!RECENT.covered(level, at, power, Math.max(4.0, 0.5 * power))) {
            double reach = 8.0 * power;
            RandomSource r = level.random;
            long now = level.getGameTime();
            List<BlastWave.Break> found = new ArrayList<>();
            int[] left = new int[]{1500};
            int cx0 = Mth.floor(at.x - reach) >> 4;
            int cx1 = Mth.floor(at.x + reach) >> 4;
            int cz0 = Mth.floor(at.z - reach) >> 4;
            int cz1 = Mth.floor(at.z + reach) >> 4;
            MutableBlockPos pos = new MutableBlockPos();

            for (int cx = cx0; cx <= cx1; cx++) {
                for (int cz = cz0; cz <= cz1; cz++) {
                    double fx = Math.max(0.0, Math.max((cx << 4) - at.x, at.x - ((cx << 4) + 16)));
                    double fz = Math.max(0.0, Math.max((cz << 4) - at.z, at.z - ((cz << 4) + 16)));
                    if (!(fx * fx + fz * fz > reach * reach)) {
                        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                        if (chunk != null) {
                            LevelChunkSection[] sections = chunk.getSections();

                            for (int i = 0; i < sections.length; i++) {
                                LevelChunkSection section = sections[i];
                                if (!section.hasOnlyAir()) {
                                    int y0 = level.getSectionYFromSectionIndex(i) << 4;
                                    double fy = Math.max(0.0, Math.max(y0 - at.y, at.y - (y0 + 16)));
                                    double near = Math.sqrt(fx * fx + fy * fy + fz * fz);
                                    if (!(near > reach)) {
                                        double least = near / reach;
                                        if (section.maybeHas(s -> {
                                            double sharex = reach(s);
                                            return sharex > 0.0 && sharex >= least;
                                        })) {
                                            for (int y = 0; y < 16; y++) {
                                                for (int z = 0; z < 16; z++) {
                                                    for (int x = 0; x < 16; x++) {
                                                        BlockState state = section.getBlockState(x, y, z);
                                                        double share = reach(state);
                                                        if (!(share <= 0.0) && !(share < least)) {
                                                            pos.set((cx << 4) + x, y0 + y, (cz << 4) + z);
                                                            double d = Math.sqrt(pos.distToCenterSqr(at));
                                                            double k = d / (reach * share);
                                                            if (!(k > 1.0)) {
                                                                double odds = (k < 0.4 ? 1.0 : 1.0 - (k - 0.4) / 0.6 * 0.85) * (share < 0.2 ? 0.6 : 1.0);
                                                                if (!(r.nextDouble() > odds)) {
                                                                    found.add(
                                                                        new BlastWave.Break(
                                                                            pos.immutable(),
                                                                            now + 1L + (long)(d / 17.0),
                                                                            at,
                                                                            glass(state),
                                                                            d / reach > 0.35,
                                                                            left
                                                                        )
                                                                    );
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (found.size() > 4000) {
                found.sort(Comparator.comparingLong(BlastWave.Break::due));
                found = found.subList(0, 4000);
            }

            PENDING.computeIfAbsent(level, l -> new ArrayList<>()).addAll(found);
        }
    }

    private static boolean seen(ServerLevel level, Vec3 at, BlockPos pos) {
        Vec3 to = Vec3.atCenterOf(pos);
        if (!MunitionChunkLoader.loaded(level, new AABB(at, to))) {
            return false;
        } else {
            BlockHitResult hit = level.clip(new ClipContext(at, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
            return hit.getType() == Type.MISS || hit.getBlockPos().equals(pos) || reach(level.getBlockState(hit.getBlockPos())) > 0.0;
        }
    }

    public static void onServerTick(Post event) {
        if (!PENDING.isEmpty()) {
            int looks = 0;

            for (Entry<ServerLevel, List<BlastWave.Break>> e : PENDING.entrySet()) {
                ServerLevel level = e.getKey();
                long now = level.getGameTime();
                List<BlockPos> shards = new ArrayList<>();
                List<Integer> states = new ArrayList<>();
                List<BlastWave.Break> list = e.getValue();
                List<BlastWave.Break> later = new ArrayList<>();
                e.setValue(later);
                Vec3 from = null;

                for (BlastWave.Break b : list) {
                    if (b.due() > now) {
                        later.add(b);
                    } else if (b.left()[0] > 0 && MunitionChunkLoader.loaded(level, b.pos())) {
                        BlockState state = level.getBlockState(b.pos());
                        if (!(reach(state) <= 0.0)) {
                            if (b.far()) {
                                if (looks >= 500) {
                                    later.add(b);
                                    continue;
                                }

                                looks++;
                                if (!seen(level, b.from(), b.pos())) {
                                    continue;
                                }
                            }

                            b.left()[0]--;
                            if (b.glass()) {
                                level.removeBlock(b.pos(), false);
                                shards.add(b.pos());
                                states.add(Block.getId(state));
                                from = b.from();
                                if (shards.size() % 12 == 1) {
                                    level.playSound(null, b.pos(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.2F, 0.8F + level.random.nextFloat() * 0.4F);
                                }
                            } else {
                                level.destroyBlock(b.pos(), false);
                            }
                        }
                    }
                }

                if (!shards.isEmpty()) {
                    BlockPos first = shards.get(0);
                    PacketDistributor.sendToPlayersNear(
                        level,
                        null,
                        first.getX(),
                        first.getY(),
                        first.getZ(),
                        192.0,
                        new BlastShardsPayload(from, shards.subList(0, Math.min(shards.size(), 512)), states.subList(0, Math.min(states.size(), 512))),
                        new CustomPacketPayload[0]
                    );
                }
            }

            PENDING.values().removeIf(List::isEmpty);
        }
    }

    static {
        REACH.defaultReturnValue(-1.0);
    }

    private record Break(BlockPos pos, long due, Vec3 from, boolean glass, boolean far, int[] left) {
    }
}
