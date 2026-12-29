package com.scarasol.rummage.api.mixin;

import java.util.BitSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

public interface IRummageable {
    Set<UUID> getFullyRummagedPlayer();
    boolean isNeedRummage();
    Set<UUID> getRummagingPlayer();
    boolean isFullyRummaged(Player player);
    Map<UUID, BitSet> getRummageProgress();
    UUID getRummageableUUID();
    BitSet initRummageBitSet(Player player);
    void setNeedRummage(boolean b);
    boolean isInBlackList();
}
