package com.raiiiden.taczadditions.server;

import com.raiiiden.taczadditions.config.TacZAdditionsConfig;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import it.unimi.dsi.fastutil.Pair;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class GunFireEventHandler {
    @SubscribeEvent
    public static void onGunFire(GunFireEvent event) {
        if ((Boolean)TacZAdditionsConfig.SERVER.enableMuzzleFlash.get()) {
            if (event.getShooter().level() instanceof ServerLevel serverLevel) {
                LivingEntity var7 = event.getShooter();
                ItemStack gun = event.getGunItemStack();
                if (gun.getOrCreateTag().getByte("Jammed") == 0) {
                    int lightLevel = isSilenced(gun) ? 6 : 15;
                    Vec3 muzzleVec = var7.getEyePosition().add(var7.getLookAngle().scale(1.0));
                    BlockPos muzzlePos = BlockPos.containing(muzzleVec);
                    ServerMuzzleFlashManager.placeFlash(serverLevel, muzzlePos, lightLevel);
                }
            }
        }
    }

    private static boolean isSilenced(ItemStack gun) {
        if (!gun.isEmpty() && gun.getItem() instanceof IGun igun) {
            ResourceLocation gunId = igun.getGunId(gun);
            Optional<CommonGunIndex> gunIndexOpt = TimelessAPI.getCommonGunIndex(gunId);
            if (gunIndexOpt.isEmpty()) {
                return false;
            } else {
                GunData gunData = gunIndexOpt.get().getGunData();
                AttachmentCacheProperty cache = new AttachmentCacheProperty();
                cache.eval(gun, gunData);
                return cache.getCache(SilenceModifier.ID) instanceof Pair<?, ?> pair && pair.right() instanceof Boolean b && b;
            }
        } else {
            return false;
        }
    }
}
