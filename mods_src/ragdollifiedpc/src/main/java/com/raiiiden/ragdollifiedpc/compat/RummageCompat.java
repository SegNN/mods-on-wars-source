package com.raiiiden.ragdollifiedpc.compat;

import com.raiiiden.ragdollifiedpc.compat.rummage.RummageHooks;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

public final class RummageCompat {
    public static final String MODID = "rummage";
    private static Boolean loaded;

    private RummageCompat() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get().isLoaded("rummage");
        }

        return loaded;
    }

    public static SimpleContainer createCorpseContainer(int size, CorpseEntity corpse) {
        return isLoaded() ? RummageHooks.createContainer(size, corpse) : new SimpleContainer(size);
    }

    public static boolean canBulkLoot(Player player, Container corpse) {
        return !(corpse instanceof CorpseRummageState state && !state.isFullyRummagedBy(player));
    }

    public static void save(CompoundTag tag, Container corpse) {
        if (corpse instanceof CorpseRummageState state) {
            state.saveRummageData(tag);
        }
    }

    public static void load(CompoundTag tag, Container corpse) {
        if (corpse instanceof CorpseRummageState state) {
            state.loadRummageData(tag);
        }
    }

    public static boolean isBulkLootLockedClient(int corpseSlots) {
        return isLoaded() && RummageHooks.anySlotMasked(corpseSlots);
    }
}
