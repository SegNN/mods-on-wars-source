package com.irondrone.sound;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Acoustics {
    public static final double REACH = 40.0;
    private static final double ECHO_FROM = 12.0;
    private static final Vec3[] RAYS = sphere(48);
    private static final int CELLS = 4000;
    private static final double APART = 3.0;

    private Acoustics() {
    }

    public static Acoustics.Room measure(BlockGetter level, Vec3 at) {
        int counted = 0;
        int up = 0;
        int flat = 0;
        int echoes = 0;
        double covered = 0.0;
        double open = 0.0;
        double sizeSum = 0.0;
        double hardSum = 0.0;
        double echoSum = 0.0;

        for (Vec3 dir : RAYS) {
            BlockHitResult hit = level.clip(new ClipContext(at, at.add(dir.scale(40.0)), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
            boolean struck = hit.getType() == Type.BLOCK;
            double d = struck ? hit.getLocation().distanceTo(at) : 40.0;
            float solid = struck ? Math.min(1.0F, blocking(level, hit.getBlockPos(), level.getBlockState(hit.getBlockPos()))) : 0.0F;
            if (dir.y > 0.25) {
                up++;
                open += 1.0F - solid;
            }

            if (Math.abs(dir.y) < 0.3) {
                flat++;
                if (solid > 0.5 && d >= 12.0) {
                    echoes++;
                    echoSum += d;
                }
            }

            if (!(dir.y < 0.0)) {
                counted++;
                if (solid > 0.0F) {
                    covered += solid;
                    sizeSum += d * solid;
                    hardSum += hardness(level.getBlockState(hit.getBlockPos())) * solid;
                }
            }
        }

        return covered < 0.001
            ? new Acoustics.Room(0.0F, 40.0F, 1.0F, up == 0 ? 1.0F : (float)(open / up), 0.0F, 40.0F)
            : new Acoustics.Room(
                (float)(covered / counted),
                (float)(sizeSum / covered),
                (float)(hardSum / covered),
                up == 0 ? 0.0F : (float)(open / up),
                flat == 0 ? 0.0F : (float)echoes / flat,
                echoes == 0 ? 40.0F : (float)(echoSum / echoes)
            );
    }

    public static List<Acoustics.Opening> openings(LevelReader level, Vec3 from, int reach, int most) {
        BlockPos start = BlockPos.containing(from);
        List<Acoustics.Opening> out = new ArrayList<>();
        if (!sky(level, start) && passes(level, start)) {
            Long2IntOpenHashMap walked = new Long2IntOpenHashMap();
            walked.defaultReturnValue(-1);
            LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
            walked.put(start.asLong(), 0);
            queue.enqueue(start.asLong());
            MutableBlockPos next = new MutableBlockPos();

            while (!queue.isEmpty() && out.size() < most && walked.size() < 4000) {
                long p = queue.dequeueLong();
                int d = walked.get(p);
                BlockPos pos = BlockPos.of(p);
                if (d > 0 && sky(level, pos)) {
                    Vec3 at = Vec3.atCenterOf(pos);
                    if (out.stream().noneMatch(o -> o.at().distanceToSqr(at) < 9.0)) {
                        out.add(new Acoustics.Opening(at, d));
                    }
                } else if (d < reach) {
                    for (Direction dir : Direction.values()) {
                        next.setWithOffset(pos, dir);
                        long n = next.asLong();
                        if (!walked.containsKey(n)) {
                            boolean through = passes(level, next);
                            walked.put(n, through ? d + 1 : -2);
                            if (through) {
                                queue.enqueue(n);
                            }
                        }
                    }
                }
            }

            return out;
        } else {
            return out;
        }
    }

    private static boolean sky(LevelReader level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    private static boolean passes(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        net.minecraft.world.level.block.Block block = state.getBlock();
        if (block instanceof DoorBlock) {
            return (Boolean)state.getValue(DoorBlock.OPEN);
        } else if (block instanceof TrapDoorBlock) {
            return (Boolean)state.getValue(TrapDoorBlock.OPEN);
        } else {
            return !(block instanceof StairBlock) && !(block instanceof SlabBlock) && state.getSoundType() != SoundType.GLASS
                ? blocking(level, pos, state) <= 0.3F
                : false;
        }
    }

    public static float occlusion(BlockGetter level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double length = way.length() - 0.75;
        if (length <= 0.0) {
            return 0.0F;
        } else {
            Vec3 dir = way.normalize();
            double step = Math.max(0.2, length / 300.0);
            float walls = 0.0F;
            MutableBlockPos pos = new MutableBlockPos();
            MutableBlockPos last = new MutableBlockPos(Integer.MIN_VALUE, 0, 0);

            for (double t = 0.0; t < length; t += step) {
                pos.set(from.x + dir.x * t, from.y + dir.y * t, from.z + dir.z * t);
                if (!pos.equals(last)) {
                    last.set(pos);
                    walls += blocking(level, pos, level.getBlockState(pos));
                    if (walls > 8.0F) {
                        break;
                    }
                }
            }

            return walls;
        }
    }

    static float blocking(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return state.getFluidState().isEmpty() ? 0.0F : 0.3F;
        } else if (state.getCollisionShape(level, pos).isEmpty()) {
            return state.getFluidState().isEmpty() ? 0.05F : 0.3F;
        } else {
            SoundType sound = state.getSoundType();
            if (sound == SoundType.GRASS || sound == SoundType.AZALEA_LEAVES || sound == SoundType.CHERRY_LEAVES) {
                return 0.15F;
            } else if (!state.isCollisionShapeFullBlock(level, pos)) {
                return 0.3F;
            } else if (sound == SoundType.GLASS) {
                return 0.6F;
            } else {
                return sound == SoundType.WOOL ? 1.3F : 1.0F;
            }
        }
    }

    static float hardness(BlockState state) {
        SoundType s = state.getSoundType();
        if (s == SoundType.WOOL || s == SoundType.SNOW || s == SoundType.POWDER_SNOW || s == SoundType.MOSS || s == SoundType.MOSS_CARPET) {
            return 0.1F;
        } else if (s == SoundType.GRASS
            || s == SoundType.SAND
            || s == SoundType.GRAVEL
            || s == SoundType.ROOTED_DIRT
            || s == SoundType.WET_GRASS
            || s == SoundType.AZALEA_LEAVES
            || s == SoundType.CHERRY_LEAVES
            || s == SoundType.MUD
            || s == SoundType.SCULK) {
            return 0.4F;
        } else {
            return s != SoundType.WOOD
                    && s != SoundType.BAMBOO_WOOD
                    && s != SoundType.NETHER_WOOD
                    && s != SoundType.CHERRY_WOOD
                    && s != SoundType.LADDER
                    && s != SoundType.SCAFFOLDING
                ? 1.0F
                : 0.7F;
        }
    }

    private static Vec3[] sphere(int n) {
        Vec3[] out = new Vec3[n];
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));

        for (int i = 0; i < n; i++) {
            double y = 1.0 - (i + 0.5) * 2.0 / n;
            double r = Math.sqrt(1.0 - y * y);
            double a = golden * i;
            out[i] = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
        }

        return out;
    }

    public static float ease(float v, float to, float k) {
        return v + (to - v) * Mth.clamp(k, 0.0F, 1.0F);
    }

    public record Opening(Vec3 at, int walked) {
    }

    public record Room(float cover, float size, float hard, float sky, float echo, float echoDistance) {
        public static final Acoustics.Room OPEN = new Acoustics.Room(0.0F, 40.0F, 1.0F, 1.0F, 0.0F, 40.0F);
    }
}
