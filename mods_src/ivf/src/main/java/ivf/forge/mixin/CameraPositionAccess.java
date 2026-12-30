package ivf.forge.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Camera.class})
public interface CameraPositionAccess {
   @Invoker("setPosition")
   void ivfPosition(double var1, double var3, double var5);
}
