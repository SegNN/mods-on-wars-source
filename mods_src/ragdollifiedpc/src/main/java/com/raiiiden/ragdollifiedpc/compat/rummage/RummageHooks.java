package com.raiiiden.ragdollifiedpc.compat.rummage;

import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.scarasol.rummage.manager.ClientRummageManager;
import java.util.BitSet;
import net.minecraft.world.SimpleContainer;

public final class RummageHooks {
    private RummageHooks() {
    }

    public static SimpleContainer createContainer(int size, CorpseEntity corpse) {
        return new RummageCorpseContainer(size, corpse);
    }

    public static boolean anySlotMasked(int corpseSlots) {
        BitSet masked = ClientRummageManager.MASKED_MENU_SLOTS;
        int first = masked.nextSetBit(0);
        return first >= 0 && first < corpseSlots;
    }
}
