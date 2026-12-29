package dev.fieldlens.weapon;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

final class TaczCompatibility {
    static boolean holdingGun() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getMainHandItem().getItem() instanceof IGun;
    }

    static boolean aiming() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && IClientPlayerGunOperator.fromLocalPlayer(p).isAim();
    }

    static double adsWeight() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0.0;
        } else {
            float cached = GunPresentation.cachedAds();
            double t = Float.isFinite(cached) ? cached : IClientPlayerGunOperator.fromLocalPlayer(mc.player).getClientAimingProgress(mc.getFrameTime());
            t = Math.max(0.0, Math.min(1.0, t));
            return t * t * (3.0 - 2.0 * t);
        }
    }
}
