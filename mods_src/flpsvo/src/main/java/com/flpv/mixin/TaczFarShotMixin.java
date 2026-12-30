package com.flpv.mixin;

import com.flpv.compat.FLPVGunFarShots;
import com.tacz.guns.sound.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {SoundManager.class},
   remap = false
)
public abstract class TaczFarShotMixin {
   @Inject(
      method = {"sendSoundToNearby"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$farShot(
      LivingEntity var0, int var1, ResourceLocation var2, ResourceLocation var3, String var4, float var5, float var6, CallbackInfo var7
   ) {
      FLPVGunFarShots.send(var0, var1, var2, var4);
   }
}
