package cc.cassian.mru.mixin;

import cc.cassian.mru.util.Identifiable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Fluid.class)
public class FluidMixin implements Identifiable {
	@Shadow
	@Final
	private Holder.Reference<Fluid> builtInRegistryHolder;

	@Override
	public ResourceLocation mru$identifier() {
		//~ if >26 'location'->'identifier'
		return builtInRegistryHolder.key().location();
	}
}
