package ivf.forge.mixin;

import ivf.forge.aircraft.client.Su25EjectionClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidModel.class})
public abstract class ParachutistArmsMixin {
   @Inject(
      method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
      at = {@At("TAIL")}
   )
   private void ivfParachutist(LivingEntity person, float a, float b, float c, float d, float e, CallbackInfo ci) {
      Su25EjectionClient.arms((HumanoidModel<?>)(Object)this, person);
   }
}
