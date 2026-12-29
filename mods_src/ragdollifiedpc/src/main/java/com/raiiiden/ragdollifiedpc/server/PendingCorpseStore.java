package com.raiiiden.ragdollifiedpc.server;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class PendingCorpseStore extends SavedData {
    private static final String NAME = "ragdollified_pending_corpses";
    public final Map<UUID, PendingCorpse> pending = new HashMap<>();
    public final Map<UUID, PendingCorpse> materialized = new HashMap<>();
    public final Map<UUID, UUID> lastDeaths = new HashMap<>();
    public final Set<UUID> removedCorpseIds = new HashSet<>();
    public final Map<UUID, CompoundTag> deathTargets = new HashMap<>();

    public static PendingCorpseStore get(ServerLevel overworld) {
        return (PendingCorpseStore)overworld.getDataStorage().computeIfAbsent(PendingCorpseStore::load, PendingCorpseStore::new, "ragdollified_pending_corpses");
    }

    public static PendingCorpseStore load(CompoundTag tag) {
        PendingCorpseStore store = new PendingCorpseStore();
        ListTag list = tag.getList("Pending", 10);

        for (int i = 0; i < list.size(); i++) {
            PendingCorpse p = PendingCorpse.load(list.getCompound(i));
            if (p.owner != null) {
                store.pending.put(p.owner, p);
            }
        }

        ListTag targets = tag.getList("DeathTargets", 10);

        for (int ix = 0; ix < targets.size(); ix++) {
            CompoundTag t = targets.getCompound(ix);
            if (t.hasUUID("Owner")) {
                store.deathTargets.put(t.getUUID("Owner"), t);
            }
        }

        ListTag materialized = tag.getList("Materialized", 10);

        for (int ixx = 0; ixx < materialized.size(); ixx++) {
            PendingCorpse p = PendingCorpse.load(materialized.getCompound(ixx));
            if (p.corpseId != null) {
                store.materialized.put(p.corpseId, p);
            }
        }

        ListTag lastDeaths = tag.getList("LastDeaths", 10);

        for (int ixxx = 0; ixxx < lastDeaths.size(); ixxx++) {
            CompoundTag entry = lastDeaths.getCompound(ixxx);
            if (entry.hasUUID("Owner") && entry.hasUUID("CorpseId")) {
                store.lastDeaths.put(entry.getUUID("Owner"), entry.getUUID("CorpseId"));
            }
        }

        ListTag removed = tag.getList("RemovedCorpseIds", 10);

        for (int ixxxx = 0; ixxxx < removed.size(); ixxxx++) {
            CompoundTag entry = removed.getCompound(ixxxx);
            if (entry.hasUUID("CorpseId")) {
                store.removedCorpseIds.add(entry.getUUID("CorpseId"));
            }
        }

        return store;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();

        for (PendingCorpse p : this.pending.values()) {
            list.add(p.save());
        }

        tag.put("Pending", list);
        ListTag targets = new ListTag();

        for (Entry<UUID, CompoundTag> e : this.deathTargets.entrySet()) {
            CompoundTag t = e.getValue().copy();
            t.putUUID("Owner", e.getKey());
            targets.add(t);
        }

        tag.put("DeathTargets", targets);
        ListTag materialized = new ListTag();

        for (PendingCorpse p : this.materialized.values()) {
            materialized.add(p.save());
        }

        tag.put("Materialized", materialized);
        ListTag lastDeaths = new ListTag();

        for (Entry<UUID, UUID> e : this.lastDeaths.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Owner", e.getKey());
            entry.putUUID("CorpseId", e.getValue());
            lastDeaths.add(entry);
        }

        tag.put("LastDeaths", lastDeaths);
        ListTag removed = new ListTag();

        for (UUID id : this.removedCorpseIds) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("CorpseId", id);
            removed.add(entry);
        }

        tag.put("RemovedCorpseIds", removed);
        return tag;
    }
}
