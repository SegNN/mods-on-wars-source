package ivf.forge.mixin;

import com.mojang.blaze3d.platform.Window;
import java.util.function.IntSupplier;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(
   value = {Window.class},
   priority = 1100
)
public abstract class ClientProbeWindowMixin {
   @ModifyArg(
      method = {"<init>"},
      index = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/fml/loading/ImmediateWindowHandler;setupMinecraftWindow(Ljava/util/function/IntSupplier;Ljava/util/function/IntSupplier;Ljava/util/function/Supplier;Ljava/util/function/LongSupplier;)J",
         remap = false
      )
   )
   private IntSupplier ivfHiddenProbe(IntSupplier width) {
      if (Boolean.getBoolean("ivf.clientSmoke")
         && !Boolean.getBoolean("ivf.fpsBenchmark")
         && !Boolean.getBoolean("ivf.clashBenchmark")
         && !Boolean.getBoolean("ivf.wheelOffBenchmark")
         && !Boolean.getBoolean("ivf.damageBenchmark")) {
         GLFW.glfwWindowHint(131076, 0);
      }

      if (System.getProperty("ivf.film") != null
         || Boolean.getBoolean("ivf.escortFilm")
         || Boolean.getBoolean("ivf.su25Video")
         || Boolean.getBoolean("ivf.su25AirVideo")) {
         GLFW.glfwWindowHint(131077, 0);
      }

      return width;
   }
}
