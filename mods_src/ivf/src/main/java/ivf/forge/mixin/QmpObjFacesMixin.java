package ivf.forge.mixin;

import ivf.render.model.ObjFaceFilter;
import java.io.BufferedReader;
import java.io.Reader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"minecrafttransportsimulator.rendering.ModelParserOBJ"},
   remap = false
)
public abstract class QmpObjFacesMixin {
   @Redirect(
      method = {"parseModelInternal"},
      at = @At(
         value = "NEW",
         target = "java/io/BufferedReader"
      ),
      remap = false
   )
   private BufferedReader ivf$filterQmpFaces(Reader reader, String modelLocation) {
      return ObjFaceFilter.wrap(reader, modelLocation);
   }
}
