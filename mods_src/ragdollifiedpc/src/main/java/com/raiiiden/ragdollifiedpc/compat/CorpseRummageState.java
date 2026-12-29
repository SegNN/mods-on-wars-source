package com.raiiiden.ragdollifiedpc.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public interface CorpseRummageState {
    boolean isFullyRummagedBy(Player var1);

    void saveRummageData(CompoundTag var1);

    void loadRummageData(CompoundTag var1);
}
