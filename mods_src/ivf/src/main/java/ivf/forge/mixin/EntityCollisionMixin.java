package ivf.forge.mixin;

import ivf.forge.ForgeCollisionScene;
import ivf.forge.vehicle.LooseTracks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class EntityCollisionMixin {
   @Inject(
      method = {"collide"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void ivf$collide(Vec3 wanted, CallbackInfoReturnable<Vec3> result) {
      result.setReturnValue(LooseTracks.clip((Entity)(Object)this, ForgeCollisionScene.clip((Entity)(Object)this, (Vec3)result.getReturnValue())));
   }

   @Inject(
      method = {"move"},
      at = {@At("HEAD")}
   )
   private void ivf$carry(MoverType type, Vec3 wanted, CallbackInfo callback) {
      if (type == MoverType.SELF) {
         ForgeCollisionScene.beforeMove((Entity)(Object)this, wanted);
      }
   }

   @Inject(
      method = {"move"},
      at = {@At("RETURN")}
   )
   private void ivf$support(MoverType type, Vec3 wanted, CallbackInfo callback) {
      ForgeCollisionScene.afterMove((Entity)(Object)this);
   }
}
