package com.raiiiden.ragdollifiedpc.server;

import com.raiiiden.ragdollified.RagdollTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class PendingCorpse {
    public UUID owner;
    public String name = "";
    public UUID corpseId;
    public ResourceKey<Level> dimension;
    public Vec3 deathPos = Vec3.ZERO;
    public int deathEntityId = -1;
    public final List<ItemStack> items = new ArrayList<>();
    public final List<ItemStack> curioStacks = new ArrayList<>();
    public final List<String> curioIds = new ArrayList<>();
    public ItemStack helmet = ItemStack.EMPTY;
    public ItemStack chest = ItemStack.EMPTY;
    public ItemStack legs = ItemStack.EMPTY;
    public ItemStack boots = ItemStack.EMPTY;
    public int storedXp = 0;
    public int impulseRevision = 0;
    public transient long deadlineTick;
    public transient Vec3 settleOrigin;
    public transient RagdollTransform[] settleTransforms;
    public transient int settleRevision = -1;
    public transient long settleReadyTick;

    public void invalidateSettleCandidate() {
        this.settleOrigin = null;
        this.settleTransforms = null;
        this.settleRevision = -1;
        this.settleReadyTick = 0L;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        if (this.owner != null) {
            t.putUUID("Owner", this.owner);
        }

        if (this.corpseId != null) {
            t.putUUID("CorpseId", this.corpseId);
        }

        t.putString("Name", this.name);
        if (this.dimension != null) {
            t.putString("Dim", this.dimension.location().toString());
        }

        t.putDouble("Dx", this.deathPos.x);
        t.putDouble("Dy", this.deathPos.y);
        t.putDouble("Dz", this.deathPos.z);
        t.putInt("StoredXp", this.storedXp);
        t.putInt("DeathEntityId", this.deathEntityId);
        t.putInt("ImpulseRevision", this.impulseRevision);
        t.put("Items", saveStacks(this.items));
        t.put("CurioStacks", saveStacks(this.curioStacks));
        ListTag ids = new ListTag();

        for (String id : this.curioIds) {
            ids.add(StringTag.valueOf(id));
        }

        t.put("CurioIds", ids);
        t.put("Helmet", this.helmet.save(new CompoundTag()));
        t.put("Chest", this.chest.save(new CompoundTag()));
        t.put("Legs", this.legs.save(new CompoundTag()));
        t.put("Boots", this.boots.save(new CompoundTag()));
        return t;
    }

    public static PendingCorpse load(CompoundTag t) {
        PendingCorpse p = new PendingCorpse();
        if (t.hasUUID("Owner")) {
            p.owner = t.getUUID("Owner");
        }

        if (t.hasUUID("CorpseId")) {
            p.corpseId = t.getUUID("CorpseId");
        }

        p.name = t.getString("Name");
        if (t.contains("Dim")) {
            p.dimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("Dim")));
        }

        p.deathPos = new Vec3(t.getDouble("Dx"), t.getDouble("Dy"), t.getDouble("Dz"));
        p.storedXp = t.getInt("StoredXp");
        p.deathEntityId = t.contains("DeathEntityId") ? t.getInt("DeathEntityId") : -1;
        p.impulseRevision = t.getInt("ImpulseRevision");
        ListTag ids = t.getList("CurioIds", 8);

        for (int i = 0; i < ids.size(); i++) {
            p.curioIds.add(ids.getString(i));
        }

        loadStacks(t.getList("Items", 10), p.items, 41);
        loadStacks(t.getList("CurioStacks", 10), p.curioStacks, p.curioIds.size());
        p.helmet = ItemStack.of(t.getCompound("Helmet"));
        p.chest = ItemStack.of(t.getCompound("Chest"));
        p.legs = ItemStack.of(t.getCompound("Legs"));
        p.boots = ItemStack.of(t.getCompound("Boots"));
        return p;
    }

    public PendingCorpse copy() {
        return load(this.save());
    }

    private static ListTag saveStacks(List<ItemStack> list) {
        ListTag t = new ListTag();

        for (int i = 0; i < list.size(); i++) {
            ItemStack s = list.get(i);
            if (s != null && !s.isEmpty()) {
                CompoundTag c = s.save(new CompoundTag());
                c.putInt("Slot", i);
                t.add(c);
            }
        }

        return t;
    }

    private static void loadStacks(ListTag t, List<ItemStack> out, int size) {
        out.clear();

        for (int i = 0; i < size; i++) {
            out.add(ItemStack.EMPTY);
        }

        for (int i = 0; i < t.size(); i++) {
            CompoundTag c = t.getCompound(i);
            int slot = c.getInt("Slot");
            if (slot >= 0 && slot < size) {
                out.set(slot, ItemStack.of(c));
            }
        }
    }
}
