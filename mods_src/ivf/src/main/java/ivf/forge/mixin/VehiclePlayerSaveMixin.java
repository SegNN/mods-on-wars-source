package ivf.forge.mixin;

import ivf.forge.vehicle.VehicleReconnect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerPlayer.class})
public abstract class VehiclePlayerSaveMixin {
   @Inject(
      method = {"addAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void ivf$saveSeat(CompoundTag tag, CallbackInfo callback) {
      VehicleReconnect.save((ServerPlayer)(Object)this, tag);
   }

   @Inject(
      method = {"readAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void ivf$loadSeat(CompoundTag tag, CallbackInfo callback) {
      VehicleReconnect.load((ServerPlayer)(Object)this, tag);
   }
}
