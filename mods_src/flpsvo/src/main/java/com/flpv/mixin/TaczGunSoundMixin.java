package com.flpv.mixin;

import com.flpv.client.sound.GunSounds;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ServerMessageSound;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {SoundPlayManager.class},
   remap = false
)
public abstract class TaczGunSoundMixin {
   @Inject(
      method = {"playShootSound"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$shot(LivingEntity var0, GunDisplayInstance var1, GunData var2, CallbackInfo var3) {
      if (GunSounds.own(var0, false)) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"playSilenceSound"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$silencedShot(LivingEntity var0, GunDisplayInstance var1, GunData var2, CallbackInfo var3) {
      if (GunSounds.own(var0, true)) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"playMessageSound"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$somebodysShot(ServerMessageSound var0, CallbackInfo var1) {
      if (GunSounds.other(var0)) {
         var1.cancel();
      }
   }
}
