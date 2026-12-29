package com.scarasol.rummage.api.mixin;

import java.util.BitSet;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;

public interface IRummageableContainer extends Container, IRummageable {
    @Override
    default boolean isFullyRummaged(Player player) {
        return true;
    }

    @Override
    default BitSet initRummageBitSet(Player player) {
        return new BitSet();
    }
}
