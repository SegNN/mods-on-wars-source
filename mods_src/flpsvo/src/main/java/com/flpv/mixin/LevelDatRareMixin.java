package com.flpv.mixin;

import com.flpv.server.AutosaveSpread;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.WorldData;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {LevelStorageAccess.class},
   priority = 500
)
public abstract class LevelDatRareMixin {
   @Inject(
      method = {"saveDataTag(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/nbt/CompoundTag;)V", "m_78290_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$rare(RegistryAccess var1, WorldData var2, CompoundTag var3, CallbackInfo var4) {
      if (AutosaveSpread.skipsLevelDat()) {
         var4.cancel();
      }
   }
}
