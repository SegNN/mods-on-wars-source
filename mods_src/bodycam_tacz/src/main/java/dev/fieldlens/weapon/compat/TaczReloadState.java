package dev.fieldlens.weapon.compat;

import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import net.minecraft.client.Minecraft;

public final class TaczReloadState {
    private static final ReloadStartLatch LEGACY = new ReloadStartLatch();

    private TaczReloadState() {
    }

    public static boolean starting(LocalPlayerDataHolder holder) {
        return TaczApiLayout.modern() ? TaczReloadState.Modern.starting(holder) : LEGACY.pending(Minecraft.getInstance().player, System.nanoTime());
    }

    public static void legacyBegin() {
        LEGACY.begin(Minecraft.getInstance().player, System.nanoTime());
    }

    public static void legacyCancel() {
        LEGACY.clear();
    }

    private static final class Modern {
        static boolean starting(LocalPlayerDataHolder holder) {
            return holder.clientReloadStarting;
        }
    }
}
