package ivf.forge.mixin;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.client.ClashClientBenchmark;
import ivf.forge.client.DamageClientBenchmark;
import ivf.forge.client.FpsClientBenchmark;
import ivf.forge.client.WheelOffClientBenchmark;
import ivf.forge.client.particle.ParticleOrderBenchmark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Window.class})
public abstract class PerformanceWindowMixin {
   @Inject(
      method = {"updateDisplay"},
      at = {@At("RETURN")}
   )
   private void ivfPresented(CallbackInfo callback) {
      FpsClientBenchmark.presented();
      ClashClientBenchmark.presented();
      WheelOffClientBenchmark.presented();
      DamageClientBenchmark.presented();
      ParticleOrderBenchmark.presented();
   }
}
