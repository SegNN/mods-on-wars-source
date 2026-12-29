package com.raiiiden.taczadditions.mixin;

import com.raiiiden.taczadditions.config.TacZAdditionsConfig;
import com.raiiiden.taczadditions.util.CurrentGunStack;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.pojo.data.gun.GunRecoil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({GunRecoil.class})
public class GunRecoilMixin {
    @ModifyVariable(
        method = {"genPitchSplineFunction"},
        at = @At("HEAD"),
        ordinal = 0,
        argsOnly = true,
        remap = false
    )
    private float applyVerticalMultiplier(float modifier) {
        IGun gun = IGun.getIGunOrNull(CurrentGunStack.get());
        GunTabType type = TimelessAPI.getCommonGunIndex(gun.getGunId(CurrentGunStack.get()))
            .map(index -> this.mapStringToGunTabType(index.getType()))
            .orElse(GunTabType.RIFLE);
        return modifier * this.getVerticalMultiplier(type);
    }

    @ModifyVariable(
        method = {"genYawSplineFunction"},
        at = @At("HEAD"),
        ordinal = 0,
        argsOnly = true,
        remap = false
    )
    private float applyHorizontalMultiplier(float modifier) {
        IGun gun = IGun.getIGunOrNull(CurrentGunStack.get());
        GunTabType type = TimelessAPI.getCommonGunIndex(gun.getGunId(CurrentGunStack.get()))
            .map(index -> this.mapStringToGunTabType(index.getType()))
            .orElse(GunTabType.RIFLE);
        return modifier * this.getHorizontalMultiplier(type);
    }

    private GunTabType mapStringToGunTabType(String type) {
        String var2 = type.toLowerCase();

        return switch (var2) {
            case "pistol" -> GunTabType.PISTOL;
            case "rifle" -> GunTabType.RIFLE;
            case "sniper" -> GunTabType.SNIPER;
            case "smg" -> GunTabType.SMG;
            case "shotgun" -> GunTabType.SHOTGUN;
            case "rpg" -> GunTabType.RPG;
            case "mg" -> GunTabType.MG;
            default -> GunTabType.RIFLE;
        };
    }

    private float getVerticalMultiplier(GunTabType type) {
        return switch (type) {
            case PISTOL -> ((Double)TacZAdditionsConfig.SERVER.recoilPistolVertical.get()).floatValue();
            case RIFLE -> ((Double)TacZAdditionsConfig.SERVER.recoilRifleVertical.get()).floatValue();
            case SNIPER -> ((Double)TacZAdditionsConfig.SERVER.recoilSniperVertical.get()).floatValue();
            case SMG -> ((Double)TacZAdditionsConfig.SERVER.recoilSMGVertical.get()).floatValue();
            case SHOTGUN -> ((Double)TacZAdditionsConfig.SERVER.recoilShotgunVertical.get()).floatValue();
            case RPG -> ((Double)TacZAdditionsConfig.SERVER.recoilRPGVertical.get()).floatValue();
            case MG -> ((Double)TacZAdditionsConfig.SERVER.recoilMGVertical.get()).floatValue();
            default -> throw new IncompatibleClassChangeError();
        };
    }

    private float getHorizontalMultiplier(GunTabType type) {
        return switch (type) {
            case PISTOL -> ((Double)TacZAdditionsConfig.SERVER.recoilPistolHorizontal.get()).floatValue();
            case RIFLE -> ((Double)TacZAdditionsConfig.SERVER.recoilRifleHorizontal.get()).floatValue();
            case SNIPER -> ((Double)TacZAdditionsConfig.SERVER.recoilSniperHorizontal.get()).floatValue();
            case SMG -> ((Double)TacZAdditionsConfig.SERVER.recoilSMGHorizontal.get()).floatValue();
            case SHOTGUN -> ((Double)TacZAdditionsConfig.SERVER.recoilShotgunHorizontal.get()).floatValue();
            case RPG -> ((Double)TacZAdditionsConfig.SERVER.recoilRPGHorizontal.get()).floatValue();
            case MG -> ((Double)TacZAdditionsConfig.SERVER.recoilMGHorizontal.get()).floatValue();
            default -> throw new IncompatibleClassChangeError();
        };
    }
}
