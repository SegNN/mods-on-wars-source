package ivf.forge.mixin;

import ivf.forge.client.particle.VanillaBlastFilter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Explosion.class})
public abstract class ExplosionPowerMixin {
   @Shadow
   @Final
   private Level level;
   @Shadow
   @Final
   private double x;
   @Shadow
   @Final
   private double y;
   @Shadow
   @Final
   private double z;
   @Shadow
   @Final
   private float radius;

   @Inject(
      method = {"finalizeExplosion"},
      at = {@At("HEAD")}
   )
   private void ivf$power(boolean particles, CallbackInfo ci) {
      if (particles && this.level.isClientSide) {
         VanillaBlastFilter.power(this.x, this.y, this.z, this.radius);
      }
   }
}
