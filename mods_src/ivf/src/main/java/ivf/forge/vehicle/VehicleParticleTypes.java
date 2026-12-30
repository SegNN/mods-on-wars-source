package ivf.forge.vehicle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class VehicleParticleTypes {
   private static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "ivf");
   public static final RegistryObject<SimpleParticleType> SOURCE = TYPES.register("source", () -> new SimpleParticleType(false));

   private VehicleParticleTypes() {
   }

   public static void register(IEventBus bus) {
      TYPES.register(bus);
   }
}
