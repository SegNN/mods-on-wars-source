package ivf.forge.mixin;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({LivingEntityRenderer.class})
public interface LivingRendererModelAccess {
   @Accessor("model")
   EntityModel<?> ivfModel();

   @Accessor("model")
   void ivfSetModel(EntityModel<?> var1);
}
