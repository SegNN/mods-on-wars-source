package ivf.forge.mixin;

import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.gametest.framework.GameTestRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameTestRegistry.class})
public abstract class GameTestSelectionMixin {
   @Inject(
      method = {"register(Ljava/lang/reflect/Method;Ljava/util/Set;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void ivf$selectTest(Method method, Set<String> namespaces, CallbackInfo callback) {
      String name = method.getDeclaringClass().getSimpleName() + "." + method.getName();
      String pattern = System.getProperty("ivf.gameTestPattern", "");
      if (pattern.isEmpty()) {
         if (method.getDeclaringClass().getSimpleName().equals("ServerLoadGameTests") && !Boolean.getBoolean("ivf.loadScenario")) {
            callback.cancel();
         }
      } else if (!name.matches(pattern)) {
         callback.cancel();
      }
   }
}
