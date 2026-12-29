package com.irondrone.client.light;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.entity.LightSource;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

public final class DynamicLights {
    private static final int MAX_LIGHTS = 40;
    private static final double RANGE = 320.0;
    private static final double FLASH_RANGE = 48.0;
    private static final int FLASHES_PER_TICK = 4;
    private static int flashesThisTick;
    private static final int REBUILDS_PER_TICK = 24;
    private static final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
    private static volatile DynamicLights.Light[] lights = new DynamicLights.Light[0];
    private static Map<Long, DynamicLights.Light> shown = new HashMap<>();
    private static final List<DynamicLights.Flash> flashes = new ArrayList<>();
    private static final List<DynamicLights.Light> glows = new ArrayList<>();

    private DynamicLights() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    public static void flash(Vec3 at, int level, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        double reach = ticks <= 2 ? 48.0 : 320.0;
        if (mc.gameRenderer != null && !(at.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > reach * reach) && (ticks > 2 || flashesThisTick < 4)
            )
         {
            if (ticks <= 2) {
                flashesThisTick++;
            }

            flashes.add(new DynamicLights.Flash(at, Mth.clamp(level, 0, 15), Math.max(1, ticks)));
        }
    }

    public static void glow(Vec3 at, int level) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer != null && at.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) < 102400.0) {
            glows.add(new DynamicLights.Light(at.x, at.y, at.z, Mth.clamp(level, 0, 15)));
        }
    }

    private static void tick() {
        flashesThisTick = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.levelRenderer != null) {
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            List<DynamicLights.Light> next = new ArrayList<>(glows);
            glows.clear();
            Iterator<DynamicLights.Flash> it = flashes.iterator();

            while (it.hasNext()) {
                DynamicLights.Flash f = it.next();
                int level = Math.round(f.level * (1.0F - (float)f.age / f.ticks));
                if (level > 0) {
                    next.add(new DynamicLights.Light(f.at.x, f.at.y, f.at.z, level));
                }

                if (++f.age >= f.ticks) {
                    it.remove();
                }
            }

            LightSource.Sink sink = (at, levelx) -> {
                if (levelx > 0) {
                    next.add(new DynamicLights.Light(at.x, at.y, at.z, Math.min(15, levelx)));
                }
            };

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof LightSource source && e.distanceToSqr(eye) < 102400.0) {
                    source.lights(sink);
                }
            }

            if (next.size() > 40) {
                next.sort(Comparator.comparingDouble(l -> eye.distanceToSqr(l.x, l.y, l.z)));
                next.subList(40, next.size()).clear();
            }

            Map<Long, DynamicLights.Light> now = new HashMap<>();

            for (DynamicLights.Light l : next) {
                now.merge(l.key(), l, (a, b) -> (DynamicLights.Light)(a.level >= b.level ? a : b));
            }

            LongOpenHashSet dirty = new LongOpenHashSet();
            int far = mc.options.getEffectiveRenderDistance() + 1;

            for (Entry<Long, DynamicLights.Light> ex : now.entrySet()) {
                if (!shown.containsKey(ex.getKey())) {
                    around(ex.getValue(), dirty, mc.level, eye, far);
                }
            }

            for (Entry<Long, DynamicLights.Light> exx : shown.entrySet()) {
                if (!now.containsKey(exx.getKey())) {
                    around(exx.getValue(), dirty, mc.level, eye, far);
                }
            }

            shown = now;
            lights = now.values().toArray(DynamicLights.Light[]::new);
            pending.addAll(dirty);

            for (int i = 0; i < 24 && !pending.isEmpty(); i++) {
                long section = pending.removeFirstLong();
                mc.levelRenderer.setSectionDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
            }
        } else {
            if (lights.length > 0 || !flashes.isEmpty()) {
                lights = new DynamicLights.Light[0];
                shown = new HashMap<>();
                flashes.clear();
            }

            pending.clear();
            glows.clear();
        }
    }

    private static void around(DynamicLights.Light l, LongOpenHashSet into, Level level, Vec3 eye, int far) {
        int r = l.level;
        int cx = SectionPos.blockToSectionCoord(eye.x);
        int cz = SectionPos.blockToSectionCoord(eye.z);

        for (int sx = SectionPos.blockToSectionCoord(l.x - r); sx <= SectionPos.blockToSectionCoord(l.x + r); sx++) {
            for (int sy = SectionPos.blockToSectionCoord(l.y - r); sy <= SectionPos.blockToSectionCoord(l.y + r); sy++) {
                for (int sz = SectionPos.blockToSectionCoord(l.z - r); sz <= SectionPos.blockToSectionCoord(l.z + r); sz++) {
                    if (sy >= level.getMinSection() && sy < level.getMaxSection() && Math.abs(sx - cx) <= far && Math.abs(sz - cz) <= far) {
                        into.add(SectionPos.asLong(sx, sy, sz));
                    }
                }
            }
        }
    }

    public static int level(BlockPos pos) {
        DynamicLights.Light[] all = lights;
        if (all.length == 0) {
            return 0;
        } else {
            double px = pos.getX() + 0.5;
            double py = pos.getY() + 0.5;
            double pz = pos.getZ() + 0.5;
            int best = 0;

            for (DynamicLights.Light l : all) {
                double dx = px - l.x;
                double dy = py - l.y;
                double dz = pz - l.z;
                if (!(Math.abs(dx) > l.level) && !(Math.abs(dy) > l.level) && !(Math.abs(dz) > l.level)) {
                    int v = (int)(l.level - Math.sqrt(dx * dx + dy * dy + dz * dz));
                    if (v > best) {
                        best = v;
                        if (v >= 15) {
                            return 15;
                        }
                    }
                }
            }

            return best;
        }
    }

    private static final class Flash {
        final Vec3 at;
        final int level;
        final int ticks;
        int age;

        Flash(Vec3 at, int level, int ticks) {
            this.at = at;
            this.level = level;
            this.ticks = ticks;
        }
    }

    private record Light(double x, double y, double z, int level) {
        long key() {
            return BlockPos.asLong(Mth.floor(this.x), Mth.floor(this.y), Mth.floor(this.z)) * 31L + this.level;
        }
    }
}
