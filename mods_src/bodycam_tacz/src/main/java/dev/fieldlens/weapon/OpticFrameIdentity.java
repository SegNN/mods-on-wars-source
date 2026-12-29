package dev.fieldlens.weapon;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class OpticFrameIdentity {
    private static LocalPlayer player;
    private static ResourceLocation gunId;
    private static ResourceLocation scopeId;
    private static float zoom;
    private static int slot = -1;

    private OpticFrameIdentity() {
    }

    public static void remember(LocalPlayer owner, ItemStack rendered) {
        IGun gun = IGun.getIGunOrNull(rendered);
        if (gun == null) {
            player = null;
        } else {
            player = owner;
            slot = owner.getInventory().selected;
            gunId = gun.getGunId(rendered);
            scopeId = scope(gun, rendered);
            zoom = gun.getAimingZoom(rendered);
        }
    }

    public static boolean matchesHeld() {
        LocalPlayer current = Minecraft.getInstance().player;
        if (current != null && current == player && current.getInventory().selected == slot) {
            ItemStack held = current.getMainHandItem();
            IGun gun = IGun.getIGunOrNull(held);
            return gun != null
                && Objects.equals(gunId, gun.getGunId(held))
                && Objects.equals(scopeId, scope(gun, held))
                && Float.compare(zoom, gun.getAimingZoom(held)) == 0;
        } else {
            return false;
        }
    }

    private static ResourceLocation scope(IGun gun, ItemStack item) {
        ResourceLocation id = gun.getAttachmentId(item, AttachmentType.SCOPE);
        return DefaultAssets.isEmptyAttachmentId(id) ? gun.getBuiltInAttachmentId(item, AttachmentType.SCOPE) : id;
    }
}
