package com.irondrone.entity;

import com.irondrone.network.CollapsePayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BuildingCollapse {
    private static final int SCAN = 40;
    private static final int BAND = 2;
    private static final int STREET_ROUND = 20;
    private static final double ALONG_PER_POWER = 0.4;
    private static final double ACROSS_PER_POWER = 0.6;
    private static final int LEAST_ALONG = 3;
    private static final int MOST_ALONG = 10;
    private static final int LEAST_ACROSS = 4;
    private static final int MOST_ACROSS = 12;
    private static final int FRINGE = 3;
    private static final double[] TORN = new double[]{0.85, 0.55, 0.25};
    private static final int OUT = 2;
    private static final double OUT_TORN = 0.9;
    private static final int FLOOR = 4;
    private static final int LEAST_HIGH = 5;
    private static final int MOST_HIGH = 80;
    private static final int CREAKS = 20;
    private static final double SAG = 0.035;
    private static final int BEND = 3;
    private static final int MOST_EACH_TICK = 12000;
    private static final double TORN_FALL = 0.35;
    private static final int MOST_FALLING = 250;
    private static final int MOST_LOOSE = 700;
    private static final double HEAP = 0.12;
    private static final double GRAVEL = 0.1;
    private static final int LEAST_HEAP = 2;
    private static final int MOST_HEAP = 8;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static int crackId = -536870912;

    private BuildingCollapse() {
    }

    public static void after(ServerLevel level, Vec3 at, float power) {
        BuildingCollapse.Fall f = plan(level, at, power);
        if (f != null) {
            for (int t = 2; t < 20; t += 4) {
                double done = t / 20.0;
                Destruction.later(level, t, l -> creak(l, f, done));
            }

            Destruction.later(level, 20, l -> begin(l, f));
        }
    }

    @Nullable
    private static BuildingCollapse.Fall plan(ServerLevel level, Vec3 at, float power) {
        BlockPos c = BlockPos.containing(at);
        int n = 81;
        int x0 = c.getX() - 40;
        int z0 = c.getZ() - 40;
        MutableBlockPos p = new MutableBlockPos();
        int street = Integer.MAX_VALUE;

        for (int dx = -20; dx <= 20; dx += 2) {
            for (int dz = -20; dz <= 20; dz += 2) {
                int t = top(level, p, c.getX() + dx, c.getZ() + dz);
                if (t != Integer.MIN_VALUE) {
                    street = Math.min(street, t);
                }
            }
        }

        if (street != Integer.MAX_VALUE && street <= c.getY() + 2) {
            int lo = Math.max(c.getY() - 2, street + 3);
            int hi = Math.max(c.getY() + 2, lo + 2);
            boolean[] built = new boolean[n * n];

            for (int iz = 0; iz < n; iz++) {
                for (int ix = 0; ix < n; ix++) {
                    p.set(x0 + ix, lo, z0 + iz);
                    if (MunitionChunkLoader.loaded(level, p)) {
                        for (int y = lo; y <= hi; y++) {
                            p.setY(y);
                            BlockState s = level.getBlockState(p);
                            if (s.blocksMotion() && part(level, p, s, false)) {
                                built[iz * n + ix] = true;
                                break;
                            }
                        }
                    }
                }
            }

            int start = -1;

            for (int r = 0; r <= 4 && start < 0; r++) {
                for (int dzx = -r; dzx <= r && start < 0; dzx++) {
                    for (int dx = -r; dx <= r; dx++) {
                        int i = (40 + dzx) * n + 40 + dx;
                        if (Math.max(Math.abs(dx), Math.abs(dzx)) == r && built[i]) {
                            start = i;
                            break;
                        }
                    }
                }
            }

            if (start < 0) {
                return null;
            } else {
                boolean[] own = new boolean[n * n];
                ArrayDeque<Integer> q = new ArrayDeque<>();
                own[start] = true;
                q.add(start);

                while (!q.isEmpty()) {
                    int i = q.poll();

                    for (int d = 0; d < 4; d++) {
                        int j = step(i, d, n);
                        if (j >= 0 && built[j] && !own[j]) {
                            own[j] = true;
                            q.add(j);
                        }
                    }
                }

                boolean[] outside = new boolean[n * n];

                for (int k = 0; k < n; k++) {
                    for (int i : new int[]{k, (n - 1) * n + k, k * n, k * n + n - 1}) {
                        if (!own[i] && !outside[i]) {
                            outside[i] = true;
                            q.add(i);
                        }
                    }
                }

                while (!q.isEmpty()) {
                    int ixx = q.poll();

                    for (int dxx = 0; dxx < 4; dxx++) {
                        int j = step(ixx, dxx, n);
                        if (j >= 0 && !own[j] && !outside[j]) {
                            outside[j] = true;
                            q.add(j);
                        }
                    }
                }

                int minX = n;
                int maxX = -1;
                int minZ = n;
                int maxZ = -1;

                for (int ixx = 0; ixx < n * n; ixx++) {
                    if (!outside[ixx]) {
                        own[ixx] = true;
                        minX = Math.min(minX, ixx % n);
                        maxX = Math.max(maxX, ixx % n);
                        minZ = Math.min(minZ, ixx / n);
                        maxZ = Math.max(maxZ, ixx / n);
                    }
                }

                boolean alongX = maxX - minX >= maxZ - minZ;
                int along = Mth.clamp(Math.round(power * 0.4F), 3, 10);
                int across = Mth.clamp(Math.round(power * 0.6F), 4, 12);
                int[] far = new int[n * n];
                Arrays.fill(far, -1);

                for (int ixxx = 0; ixxx < n * n; ixxx++) {
                    if (own[ixxx]) {
                        far[ixxx] = 0;
                        q.add(ixxx);
                    }
                }

                List<Integer> ground = new ArrayList<>();

                while (!q.isEmpty()) {
                    int ixxxx = q.poll();
                    if (far[ixxxx] >= 3 && Math.abs(u(ixxxx, n, alongX) - 40) <= along + 3 + 6) {
                        int t = top(level, p, x0 + ixxxx % n, z0 + ixxxx / n);
                        if (t != Integer.MIN_VALUE) {
                            ground.add(t);
                        }
                    }

                    if (far[ixxxx] < 5) {
                        for (int dxxx = 0; dxxx < 4; dxxx++) {
                            int j = step(ixxxx, dxxx, n);
                            if (j >= 0 && far[j] < 0) {
                                far[j] = far[ixxxx] + 1;
                                q.add(j);
                            }
                        }
                    }
                }

                Collections.sort(ground);
                int base = ground.isEmpty() ? street : ground.get(ground.size() / 5);
                if (base >= c.getY() + 2) {
                    return null;
                } else {
                    List<Integer> core = new ArrayList<>();
                    List<Integer> edge = new ArrayList<>();
                    int[] out = new int[n * n];
                    int top = base;

                    for (int ixxxxx = 0; ixxxxx < n * n; ixxxxx++) {
                        int du = Math.abs(u(ixxxxx, n, alongX) - 40) - along;
                        int dv = Math.abs(v(ixxxxx, n, alongX) - 40) - across;
                        int k = Math.max(du, dv);
                        if (own[ixxxxx] && k <= 3) {
                            (k <= 0 ? core : edge).add(ixxxxx);
                            out[ixxxxx] = Math.max(0, k);
                            if (k <= 0) {
                                int t = top(level, p, x0 + ixxxxx % n, z0 + ixxxxx / n);
                                if (t != Integer.MIN_VALUE) {
                                    top = Math.max(top, t);
                                }
                            }
                        }
                    }

                    if (core.isEmpty()) {
                        return null;
                    } else {
                        List<Integer> rim = new ArrayList<>(core);
                        boolean[] taken = new boolean[n * n];

                        for (int ixxxxxx : core) {
                            taken[ixxxxxx] = true;
                        }

                        for (int ixxxxxx : edge) {
                            taken[ixxxxxx] = true;
                        }

                        List<Integer> hanging = new ArrayList<>();

                        for (int o = 0; o < 2; o++) {
                            List<Integer> next = new ArrayList<>();

                            for (int ixxxxxx : rim) {
                                for (int dxxxx = 0; dxxxx < 4; dxxxx++) {
                                    int j = step(ixxxxxx, dxxxx, n);
                                    if (j >= 0 && !taken[j] && !built[j]) {
                                        taken[j] = true;
                                        next.add(j);
                                    }
                                }
                            }

                            hanging.addAll(next);
                            rim = next;
                        }

                        top = Math.min(top, base + 80);
                        if (top - base < 5) {
                            return null;
                        } else {
                            int fail = Mth.clamp(Mth.floor(at.y), base + 1, top);
                            RandomSource r = level.random;
                            BuildingCollapse.Fall f = new BuildingCollapse.Fall(at, power, base, top, fail, r.nextLong());
                            int peak = Mth.clamp(Math.round((top - base) * 0.12F), 2, 8);
                            int mx = n;
                            int Mx = -1;
                            int mz = n;
                            int Mz = -1;

                            for (int ixxxxxx : core) {
                                int x = x0 + ixxxxxx % n;
                                int z = z0 + ixxxxxx / n;
                                int bottom = bottom(level, p, x, z, base, top);
                                if (bottom != Integer.MIN_VALUE) {
                                    double du = (double)Math.abs(u(ixxxxxx, n, alongX) - 40) / along;
                                    double dv = (double)Math.abs(v(ixxxxxx, n, alongX) - 40) / across;
                                    double away = Math.min(1.0, Math.max(du, dv));
                                    f.core
                                        .add(
                                            new BuildingCollapse.Column(
                                                x,
                                                z,
                                                bottom,
                                                (int)Math.round(3.0 * away * away),
                                                Math.max(1, Math.round(peak * (0.7F + 0.45F * r.nextFloat()) * (float)(1.0 - 0.3 * away)))
                                            )
                                        );
                                    mx = Math.min(mx, ixxxxxx % n);
                                    Mx = Math.max(Mx, ixxxxxx % n);
                                    mz = Math.min(mz, ixxxxxx / n);
                                    Mz = Math.max(Mz, ixxxxxx / n);
                                }
                            }

                            if (f.core.isEmpty()) {
                                return null;
                            } else {
                                for (int ixxxxxxx : edge) {
                                    int x = x0 + ixxxxxxx % n;
                                    int z = z0 + ixxxxxxx / n;
                                    int bottom = bottom(level, p, x, z, base, top);
                                    int su = u(ixxxxxxx, n, alongX) - 40;
                                    int sv = v(ixxxxxxx, n, alongX) - 40;
                                    if (bottom != Integer.MIN_VALUE) {
                                        f.edge
                                            .add(
                                                new BuildingCollapse.Edge(
                                                    x,
                                                    z,
                                                    bottom,
                                                    Math.abs(su) - along,
                                                    Math.abs(sv) - across,
                                                    (su >> 1) * 2 + (sv < 0 ? 0 : 1),
                                                    (sv >> 1) * 2 + (su < 0 ? 0 : 1),
                                                    false,
                                                    out[ixxxxxxx] == 1 ? Math.round(peak * 0.5F * r.nextFloat()) : 0
                                                )
                                            );
                                    }
                                }

                                for (int ixxxxxxxx : hanging) {
                                    int x = x0 + ixxxxxxxx % n;
                                    int z = z0 + ixxxxxxxx / n;
                                    int bottom = bottom(level, p, x, z, base, top);
                                    if (bottom != Integer.MIN_VALUE) {
                                        f.edge.add(new BuildingCollapse.Edge(x, z, bottom, 0, 0, 0, 0, true, 0));
                                    }
                                }

                                f.box = new int[]{
                                    x0 + Math.max(0, mx - along),
                                    z0 + Math.max(0, mz - across),
                                    x0 + Math.min(n - 1, Mx + along),
                                    z0 + Math.min(n - 1, Mz + across)
                                };
                                f.foot = new Vec3(x0 + (mx + Mx + 1) / 2.0, base + 1, z0 + (mz + Mz + 1) / 2.0);
                                f.hx = (Mx - mx + 1) / 2.0;
                                f.hz = (Mz - mz + 1) / 2.0;
                                return f;
                            }
                        }
                    }
                }
            }
        } else {
            return null;
        }
    }

    private static void creak(ServerLevel level, BuildingCollapse.Fall f, double done) {
        RandomSource r = level.random;
        MutableBlockPos p = new MutableBlockPos();
        int sounds = 0;

        for (int k = 0; k < 28; k++) {
            BuildingCollapse.Column c = f.core.get(r.nextInt(f.core.size()));
            p.set(c.x, c.bottom + 1 + r.nextInt(Math.max(1, f.top - c.bottom)), c.z);
            if (MunitionChunkLoader.loaded(level, p)) {
                BlockState b = level.getBlockState(p);
                if (b.blocksMotion() && part(level, p, b, true)) {
                    level.destroyBlockProgress(crackId++, p.immutable(), Mth.clamp((int)(2.0 + 7.0 * done) + r.nextInt(2), 1, 9));
                    if (level.getBlockState(p.below()).isAir()) {
                        level.sendParticles(
                            new BlockParticleOption(ParticleTypes.FALLING_DUST, b), p.getX() + 0.5, p.getY() - 0.05, p.getZ() + 0.5, 5, 0.45, 0.0, 0.45, 0.0
                        );
                    }

                    if (sounds < 2 && r.nextInt(5) == 0) {
                        level.playSound(null, p, b.getSoundType().getBreakSound(), SoundSource.BLOCKS, 3.0F, 0.4F + 0.15F * r.nextFloat());
                        sounds++;
                    }
                }
            }
        }
    }

    private static void begin(ServerLevel level, BuildingCollapse.Fall f) {
        RandomSource r = level.random;
        MutableBlockPos p = new MutableBlockPos();
        int cells = 0;

        for (BuildingCollapse.Column c : f.core) {
            p.set(c.x, c.bottom, c.z);
            if (!MunitionChunkLoader.loaded(level, p)) {
                c.done = true;
            } else {
                int high = f.top - c.bottom;
                c.was = new BlockState[high];
                List<BlockState> own = new ArrayList<>();

                for (int k = 0; k < high && !c.done; k++) {
                    p.setY(c.bottom + 1 + k);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) {
                        c.was[k] = AIR;
                    } else {
                        if (s.getDestroySpeed(level, p) < 0.0F || s.getBlock().getExplosionResistance() >= 600.0F) {
                            c.done = true;
                            break;
                        }

                        if (!s.hasBlockEntity() && !twoPart(s) && s.getFluidState().isEmpty() && !(s.getBlock() instanceof BaseFireBlock)) {
                            c.was[k] = s;
                            if (s.isCollisionShapeFullBlock(level, p)) {
                                own.add(Destruction.debris(s));
                            }
                        } else {
                            level.setBlock(p, AIR, 3);
                            c.was[k] = AIR;
                        }
                    }
                }

                if (!c.done) {
                    cells += high;
                    if (f.kinds.size() < 64 && !own.isEmpty()) {
                        f.kinds.add(own.get(r.nextInt(own.size())));
                    }

                    c.heap = new BlockState[c.heapHigh];

                    for (int kx = 0; kx < c.heapHigh; kx++) {
                        c.heap[kx] = !(r.nextDouble() < 0.1) && !own.isEmpty() ? own.get(r.nextInt(own.size())) : heapFiller(f, r);
                    }
                }
            }
        }

        if (!f.kinds.isEmpty()) {
            f.dust = f.kinds.get(r.nextInt(f.kinds.size()));
        }

        f.every = cells > 12000 ? 2 : 1;
        level.playSound(null, f.foot.x, f.fail, f.foot.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.4F);
        CollapsePayload.send(level, f.foot, f.hx, f.hz, f.fail - f.base, f.top - f.base, f.dust);
        sag(level, f);
    }

    private static void sag(ServerLevel level, BuildingCollapse.Fall f) {
        int t = f.t;
        f.t = f.t + f.every;
        RandomSource r = level.random;
        MutableBlockPos p = new MutableBlockPos();
        boolean going = false;

        for (BuildingCollapse.Column c : f.core) {
            if (!c.done) {
                going = true;
                int span = f.top - c.bottom;
                int d = Mth.clamp((int)(0.0175 * t * t) - c.behind, 0, span);
                int h = heap(f, c, d);
                if (d != c.d || h != c.h) {
                    p.set(c.x, c.bottom, c.z);
                    if (!MunitionChunkLoader.loaded(level, p)) {
                        c.done = true;
                    } else {
                        for (int y = c.bottom + 1; y <= f.top; y++) {
                            BlockState now = state(f, c, y, d, h);
                            p.setY(y);
                            if (level.getBlockState(p) != now) {
                                level.setBlock(p, now, 18);
                            }
                        }

                        c.d = d;
                        c.h = h;
                        c.done = h >= c.heapHigh && f.top - d <= c.bottom + h;
                    }
                }
            }
        }

        int ed = Math.max(0, (int)(0.0175 * t * t) - 3);
        if (ed != f.edgeD) {
            for (BuildingCollapse.Edge e : f.edge) {
                tear(level, f, e, f.edgeD, ed, p, r);
            }

            f.edgeD = ed;
        }

        boolean edgeGoing = f.top - f.edgeD > f.base;
        BuildingCollapse.Column mid = f.core.get(r.nextInt(f.core.size()));
        int front = Math.max(mid.bottom + mid.h + 1, f.fail - 1 - mid.d);

        for (int k = 0; k < 3; k++) {
            BuildingCollapse.Column cx = f.core.get(r.nextInt(f.core.size()));
            int yx = Math.max(cx.bottom + cx.h + 1, f.fail - 1 - cx.d);
            if (yx <= f.top - cx.d && cx.was != null && !cx.done) {
                BlockState b = cx.was[Mth.clamp(yx - cx.bottom - 1, 0, cx.was.length - 1)];
                if (b != null && !b.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), cx.x + 0.5, yx + 0.5, cx.z + 0.5, 8, 0.8, 0.4, 0.8, 0.1);
                }
            }
        }

        if (t % 4 == 0 && going) {
            BlockState b = f.kinds.isEmpty() ? f.dust : f.kinds.get(r.nextInt(f.kinds.size()));
            level.playSound(null, mid.x + 0.5, front, mid.z + 0.5, b.getSoundType().getBreakSound(), SoundSource.BLOCKS, 6.0F, 0.4F + 0.15F * r.nextFloat());
        }

        if (!f.down && f.fail - 1 - mid.d <= mid.bottom) {
            f.down = true;
            level.playSound(null, f.foot.x, f.foot.y, f.foot.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 5.0F, 0.5F);
        }

        if (!going && !edgeGoing) {
            settle(level, f);
        } else {
            Destruction.later(level, f.every, l -> sag(l, f));
        }
    }

    private static BlockState state(BuildingCollapse.Fall f, BuildingCollapse.Column c, int y, int d, int h) {
        int k = y - c.bottom - 1;
        if (k < h) {
            return c.heap[k];
        } else if (y <= f.fail - 1 - d) {
            return c.was[k];
        } else {
            int from = y + d - c.bottom - 1;
            return from < c.was.length ? c.was[from] : AIR;
        }
    }

    private static int heap(BuildingCollapse.Fall f, BuildingCollapse.Column c, int d) {
        int crushed = d - (f.fail - 1 - c.bottom);
        if (crushed <= 0) {
            return 0;
        } else {
            int mass = Math.max(1, f.top - Math.max(f.fail, c.bottom + 1) + 1);
            return Math.min(c.heapHigh, crushed * c.heapHigh * 2 / mass + 1);
        }
    }

    private static void tear(ServerLevel level, BuildingCollapse.Fall f, BuildingCollapse.Edge e, int was, int d, MutableBlockPos p, RandomSource r) {
        p.set(e.x, e.bottom, e.z);
        if (MunitionChunkLoader.loaded(level, p)) {
            for (int y = Math.max(f.fail, f.top - d + 1); y <= f.top - was; y++) {
                tear(level, f, e, y, p, r);
            }

            for (int y = Math.max(e.bottom + 1, f.fail - d); y <= Math.min(f.fail - 1, f.fail - 1 - was); y++) {
                tear(level, f, e, y, p, r);
            }
        }
    }

    private static void tear(ServerLevel level, BuildingCollapse.Fall f, BuildingCollapse.Edge e, int y, MutableBlockPos p, RandomSource r) {
        if (y > e.bottom && torn(f, e, y)) {
            p.setY(y);
            BlockState b = level.getBlockState(p);
            if (!b.isAir() && part(level, p, b, true)) {
                boolean falls = f.falling < 250 && r.nextDouble() < 0.35 && Destruction.throwable(level, p, b);
                level.setBlock(p, AIR, 3);
                if (falls) {
                    FallingBlockEntity block = Destruction.rubble(FallingBlockEntity.fall(level, p.immutable(), Destruction.debris(b)));
                    block.setHurtsEntities(2.0F, 30);
                    block.setDeltaMovement(r.nextGaussian() * 0.008, -0.05, r.nextGaussian() * 0.008);
                    block.hurtMarked = true;
                    f.falling++;
                }
            }
        }
    }

    private static boolean torn(BuildingCollapse.Fall f, BuildingCollapse.Edge e, int y) {
        int floor = Math.floorDiv(y - f.base - 1, 4);
        return e.hanging
            ? chance(f.seed, e.x, floor, e.z, 3) < 0.9
            : (e.ku <= 0 || e.ku <= reach(chance(f.seed, e.gv, floor, 0, 1))) && (e.kv <= 0 || e.kv <= reach(chance(f.seed, e.gu, floor, 0, 2)));
    }

    private static int reach(double h) {
        int k = 0;

        while (k < TORN.length && h < TORN[k]) {
            k++;
        }

        return k;
    }

    private static double chance(long seed, int a, int b, int c, int salt) {
        long h = seed ^ a * 73856093L ^ b * 19349663L ^ c * 83492791L ^ salt * -7046029254386353131L;
        h ^= h >>> 33;
        h *= -49064778989728563L;
        h ^= h >>> 33;
        h *= -4265267296055464877L;
        h ^= h >>> 33;
        return (h & 16777215L) / 1.6777216E7;
    }

    private static void settle(ServerLevel level, BuildingCollapse.Fall f) {
        RandomSource r = level.random;
        MutableBlockPos p = new MutableBlockPos();

        for (BuildingCollapse.Edge e : f.edge) {
            int laid = 0;

            for (int y = e.bottom + 1; laid < e.heapHigh && y <= e.bottom + e.heapHigh + 3; y++) {
                p.set(e.x, y, e.z);
                if (MunitionChunkLoader.loaded(level, p) && level.getBlockState(p).canBeReplaced()) {
                    level.setBlock(p, !f.kinds.isEmpty() && !(r.nextDouble() < 0.1) ? f.kinds.get(r.nextInt(f.kinds.size())) : heapFiller(f, r), 2);
                    laid++;
                }
            }
        }

        Destruction.later(level, 2, l -> loose(l, f));
    }

    private static void loose(ServerLevel level, BuildingCollapse.Fall f) {
        int x0 = f.box[0] - 2;
        int z0 = f.box[1] - 2;
        int sx = f.box[2] - f.box[0] + 5;
        int sz = f.box[3] - f.box[1] + 5;
        int y0 = f.base;
        int sy = f.top + 2 - y0;
        byte[] kind = new byte[sx * sy * sz];
        boolean[] held = new boolean[kind.length];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        MutableBlockPos p = new MutableBlockPos();

        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    int i = (y * sz + z) * sx + x;
                    p.set(x0 + x, y0 + y, z0 + z);
                    if (!MunitionChunkLoader.loaded(level, p)) {
                        kind[i] = 2;
                    } else {
                        BlockState s = level.getBlockState(p);
                        if (s.isAir() || s.getCollisionShape(level, p).isEmpty()) {
                            continue;
                        }

                        kind[i] = (byte)(part(level, p, s, true) ? 1 : 2);
                    }

                    if (kind[i] == 2 || y == 0 || x == 0 || z == 0 || x == sx - 1 || z == sz - 1) {
                        held[i] = true;
                        q.add(i);
                    }
                }
            }
        }

        while (!q.isEmpty()) {
            int ix = q.poll();
            int x = ix % sx;
            int z = ix / sx % sz;
            int y = ix / (sx * sz);

            for (int d = 0; d < 6; d++) {
                int j = switch (d) {
                    case 0 -> x < sx - 1 ? ix + 1 : -1;
                    case 1 -> x > 0 ? ix - 1 : -1;
                    case 2 -> z < sz - 1 ? ix + sx : -1;
                    case 3 -> z > 0 ? ix - sx : -1;
                    case 4 -> y < sy - 1 ? ix + sx * sz : -1;
                    default -> y > 0 ? ix - sx * sz : -1;
                };
                if (j >= 0 && kind[j] == 1 && !held[j]) {
                    held[j] = true;
                    q.add(j);
                }
            }
        }

        RandomSource r = level.random;
        int falling = 0;

        for (int ix = 0; ix < kind.length; ix++) {
            if (kind[ix] == 1 && !held[ix]) {
                BlockPos at = new BlockPos(x0 + ix % sx, y0 + ix / (sx * sz), z0 + ix / sx % sz);
                BlockState s = level.getBlockState(at);
                boolean falls = falling < 700 && Destruction.throwable(level, at, s);
                level.setBlock(at, AIR, 3);
                if (falls) {
                    FallingBlockEntity block = Destruction.rubble(FallingBlockEntity.fall(level, at, Destruction.debris(s)));
                    block.setHurtsEntities(2.0F, 30);
                    block.setDeltaMovement(r.nextGaussian() * 0.005, -0.03, r.nextGaussian() * 0.005);
                    block.hurtMarked = true;
                    falling++;
                }
            }
        }
    }

    private static BlockState heapFiller(BuildingCollapse.Fall f, RandomSource r) {
        return (r.nextBoolean() ? Blocks.GRAVEL : Blocks.COBBLESTONE).defaultBlockState();
    }

    private static boolean twoPart(BlockState s) {
        return s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || s.getBlock() instanceof BedBlock;
    }

    private static boolean part(ServerLevel level, BlockPos p, BlockState s, boolean own) {
        return !s.isAir()
            && s.getFluidState().isEmpty()
            && !WarheadBlast.ground(s)
            && s.getDestroySpeed(level, p) >= 0.0F
            && s.getBlock().getExplosionResistance() < 600.0F
            && (own || !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES));
    }

    private static int bottom(ServerLevel level, MutableBlockPos p, int x, int z, int base, int top) {
        p.set(x, base, z);
        if (!MunitionChunkLoader.loaded(level, p)) {
            return Integer.MIN_VALUE;
        } else {
            int y;
            for (y = base; y < top - 1; y++) {
                p.setY(y + 1);
                if (!WarheadBlast.ground(level.getBlockState(p))) {
                    break;
                }
            }

            return y;
        }
    }

    private static int top(ServerLevel level, MutableBlockPos p, int x, int z) {
        p.set(x, 0, z);
        return !MunitionChunkLoader.loaded(level, p) ? Integer.MIN_VALUE : level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    private static int step(int i, int d, int n) {
        int x = i % n;
        int z = i / n;

        return switch (d) {
            case 0 -> x < n - 1 ? i + 1 : -1;
            case 1 -> x > 0 ? i - 1 : -1;
            case 2 -> z < n - 1 ? i + n : -1;
            default -> z > 0 ? i - n : -1;
        };
    }

    private static int u(int i, int n, boolean alongX) {
        return alongX ? i % n : i / n;
    }

    private static int v(int i, int n, boolean alongX) {
        return alongX ? i / n : i % n;
    }

    private static final class Column {
        final int x;
        final int z;
        final int bottom;
        final int behind;
        final int heapHigh;
        BlockState[] was;
        BlockState[] heap;
        int d;
        int h;
        boolean done;

        Column(int x, int z, int bottom, int behind, int heapHigh) {
            this.x = x;
            this.z = z;
            this.bottom = bottom;
            this.behind = behind;
            this.heapHigh = heapHigh;
        }
    }

    private static final class Edge {
        final int x;
        final int z;
        final int bottom;
        final int heapHigh;
        final int ku;
        final int kv;
        final int gu;
        final int gv;
        final boolean hanging;

        Edge(int x, int z, int bottom, int ku, int kv, int gu, int gv, boolean hanging, int heapHigh) {
            this.x = x;
            this.z = z;
            this.bottom = bottom;
            this.ku = ku;
            this.kv = kv;
            this.gu = gu;
            this.gv = gv;
            this.hanging = hanging;
            this.heapHigh = heapHigh;
        }
    }

    private static final class Fall {
        final List<BuildingCollapse.Column> core = new ArrayList<>();
        final List<BuildingCollapse.Edge> edge = new ArrayList<>();
        final List<BlockState> kinds = new ArrayList<>();
        final Vec3 at;
        final float power;
        final int base;
        final int top;
        final int fail;
        final long seed;
        Vec3 foot = Vec3.ZERO;
        double hx;
        double hz;
        BlockState dust = Blocks.STONE.defaultBlockState();
        int t;
        int edgeD;
        int falling;
        int every = 1;
        boolean down;
        int[] box;

        Fall(Vec3 at, float power, int base, int top, int fail, long seed) {
            this.at = at;
            this.power = power;
            this.base = base;
            this.top = top;
            this.fail = fail;
            this.seed = seed;
        }
    }
}
