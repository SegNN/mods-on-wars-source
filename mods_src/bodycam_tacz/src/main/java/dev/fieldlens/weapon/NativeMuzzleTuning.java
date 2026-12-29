package dev.fieldlens.weapon;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.modifier.JsonProperty;
import com.tacz.guns.resource.index.CommonAttachmentIndex;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class NativeMuzzleTuning {
    public static boolean silenced(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return true;
        } else {
            ResourceLocation id = gun.getAttachmentId(stack, AttachmentType.MUZZLE);
            if (DefaultAssets.isEmptyAttachmentId(id)) {
                id = gun.getBuiltInAttachmentId(stack, AttachmentType.MUZZLE);
            }

            CommonAttachmentIndex attachment = (CommonAttachmentIndex)TimelessAPI.getCommonAttachmentIndex(id).orElse(null);
            if (attachment == null) {
                return false;
            } else {
                JsonProperty<?> entry = (JsonProperty<?>)attachment.getData().getModifier().get(SilenceModifier.ID);
                return entry != null && entry.getValue() instanceof Pair<?, ?> p && Boolean.TRUE.equals(p.right());
            }
        }
    }
}
