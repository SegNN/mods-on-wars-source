package com.irondrone.entity;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;

public final class PartGrid {
    private static final int FEW = 48;
    private static final int PAD = 16;
    private static final long MAX_COLUMNS = 64L;
    private final Long2ObjectOpenHashMap<ArrayList<PartEntity<?>>> columns = new Long2ObjectOpenHashMap();
    private long laidAt = Long.MIN_VALUE;
    private int laidCount = -1;

    public Collection<PartEntity<?>> near(Level level, Collection<PartEntity<?>> all, AABB box) {
        int count = all.size();
        if (count < 48) {
            return all;
        } else {
            long x0 = (long)Math.floor(box.minX) - 16L >> 4;
            long x1 = (long)Math.floor(box.maxX) + 16L >> 4;
            long z0 = (long)Math.floor(box.minZ) - 16L >> 4;
            long z1 = (long)Math.floor(box.maxZ) + 16L >> 4;
            if (x1 >= x0 && z1 >= z0 && (x1 - x0 + 1L) * (z1 - z0 + 1L) <= 64L) {
                long now = level.getGameTime();
                if (now != this.laidAt || count != this.laidCount) {
                    this.layOut(all, now);
                }

                ArrayList<PartEntity<?>> found = new ArrayList<>();

                for (long x = x0; x <= x1; x++) {
                    for (long z = z0; z <= z1; z++) {
                        ArrayList<PartEntity<?>> in = (ArrayList<PartEntity<?>>)this.columns.get(ChunkPos.asLong((int)x, (int)z));
                        if (in != null) {
                            found.addAll(in);
                        }
                    }
                }

                return found;
            } else {
                return all;
            }
        }
    }

    private void layOut(Collection<PartEntity<?>> all, long now) {
        ObjectIterator var4 = this.columns.values().iterator();

        while (var4.hasNext()) {
            ArrayList<PartEntity<?>> list = (ArrayList<PartEntity<?>>)var4.next();
            list.clear();
        }

        for (PartEntity<?> part : all) {
            long key = ChunkPos.asLong((int)Math.floor(part.getX()) >> 4, (int)Math.floor(part.getZ()) >> 4);
            ArrayList<PartEntity<?>> list = (ArrayList<PartEntity<?>>)this.columns.get(key);
            if (list == null) {
                list = new ArrayList<>();
                this.columns.put(key, list);
            }

            list.add(part);
        }

        if (this.columns.size() > 4 * all.size() + 64) {
            this.columns.values().removeIf(ArrayList::isEmpty);
        }

        this.laidAt = now;
        this.laidCount = all.size();
    }
}
