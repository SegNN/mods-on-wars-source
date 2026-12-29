package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.resource.pojo.display.LaserConfig;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.weapon.mixin.TaczLaserConfigAccessor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class NativeLaserBridge {
    private NativeLaserBridge() {
    }

    public static boolean takeover(ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path) {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean local = player != null
            && (
                context.firstPerson()
                    || (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                        && WeaponRenderOwner.current() == player
            );
        if (!local) {
            return false;
        } else {
            boolean hidden = !FlashlightControl.showLaser();
            if (!GunViewState.customizing() && GunCompatibility.holdingGun()) {
                LaserConfig config = TaczLaserConfigAccessor.bodycam$config(item);
                boolean captured = context.firstPerson()
                    ? (path == null ? TaczLaserIntegration.captureApplied(item, pose, config) : TaczLaserIntegration.capture(item, pose, path, config))
                    : TaczLaserIntegration.captureThird(item, pose, path, config);
                return hidden || captured;
            } else {
                return hidden;
            }
        }
    }
}
