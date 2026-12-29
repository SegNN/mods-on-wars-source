package dev.fieldlens.weapon.compat;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.GunDisplayInstance;
import net.minecraft.world.item.ItemStack;

public final class TaczMuzzleState {
    public static boolean renew(ItemStack stack) {
        return TaczApiLayout.modern() && TaczMuzzleState.Modern.renew(stack);
    }

    static final class Modern {
        static boolean renew(ItemStack stack) {
            GunDisplayInstance display = (GunDisplayInstance)TimelessAPI.getGunDisplay(stack).orElse(null);
            return display != null && display.getMuzzleFlash() != null && display.getMuzzleFlash().isRenew();
        }
    }
}
