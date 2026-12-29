package com.raiiiden.ragdollifiedpc.compat.rummage;

import com.raiiiden.ragdollifiedpc.compat.CorpseRummageState;
import com.raiiiden.ragdollifiedpc.config.CorpseConfig;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.scarasol.rummage.api.mixin.IRummageableContainer;
import com.scarasol.rummage.configuration.CommonConfig;
import com.scarasol.rummage.util.CommonContainerUtil;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

public class RummageCorpseContainer extends SimpleContainer implements IRummageableContainer, CorpseRummageState {
    private static final String PROGRESS_KEY = "RummageProgress";
    private static final String PROGRESS_PLAYER_KEY = "Player";
    private static final String PROGRESS_BITS_KEY = "Bits";
    private final CorpseEntity corpse;
    private final Set<UUID> fullyRummaged = new HashSet<>();
    private final Set<UUID> rummaging = new HashSet<>();
    private final Map<UUID, BitSet> progress = new HashMap<>();
    private boolean needRummage;

    public RummageCorpseContainer(int size, CorpseEntity corpse) {
        super(size);
        this.corpse = corpse;
        this.needRummage = !this.isInBlackList();
    }

    public Set<UUID> getFullyRummagedPlayer() {
        return this.fullyRummaged;
    }

    public Set<UUID> getRummagingPlayer() {
        return this.rummaging;
    }

    public Map<UUID, BitSet> getRummageProgress() {
        return this.progress;
    }

    public boolean isNeedRummage() {
        return this.needRummage;
    }

    public void setNeedRummage(boolean needRummage) {
        this.needRummage = needRummage;
    }

    public UUID getRummageableUUID() {
        UUID corpseId = this.corpse.getCorpseId();
        return corpseId != null ? corpseId : this.corpse.getUUID();
    }

    public boolean isInBlackList() {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(this.corpse.getType());
        return id != null && CommonConfig.isBlacklisted(id);
    }

    public boolean isNeedRummage(Player player) {
        if (!(Boolean)CommonConfig.CREATIVE_RUMMAGE.get() && player.isCreative()) {
            return false;
        } else {
            UUID playerId = player.getUUID();
            return !CorpseConfig.shouldRummageOwnBody() && playerId.equals(this.corpse.getOwnerUUID())
                ? false
                : this.needRummage && !this.fullyRummaged.contains(playerId);
        }
    }

    @Override
    public boolean isFullyRummagedBy(Player player) {
        return this.isFullyRummaged(player);
    }

    @Override
    public void saveRummageData(CompoundTag tag) {
        tag.putBoolean("IsNeedRummage", this.needRummage);
        CommonContainerUtil.savePlayList(tag, this.fullyRummaged);
        ListTag entries = new ListTag();
        this.progress.forEach((playerId, bits) -> {
            if (!bits.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Player", playerId);
                entry.putByteArray("Bits", bits.toByteArray());
                entries.add(entry);
            }
        });
        tag.put("RummageProgress", entries);
    }

    @Override
    public void loadRummageData(CompoundTag tag) {
        this.needRummage = !tag.contains("IsNeedRummage") || tag.getBoolean("IsNeedRummage");
        this.fullyRummaged.clear();
        this.fullyRummaged.addAll(CommonContainerUtil.loadPlayList(tag));
        this.progress.clear();
        ListTag entries = tag.getList("RummageProgress", 10);

        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (entry.hasUUID("Player")) {
                BitSet bits = BitSet.valueOf(entry.getByteArray("Bits"));

                for (int slot = 0; slot < this.getContainerSize(); slot++) {
                    if (this.getItem(slot).isEmpty()) {
                        bits.set(slot);
                    }
                }

                this.progress.put(entry.getUUID("Player"), bits);
            }
        }
    }
}
