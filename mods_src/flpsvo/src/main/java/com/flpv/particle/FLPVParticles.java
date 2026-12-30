package com.flpv.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FLPVParticles {
   public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "flpv");
   public static final RegistryObject<SimpleParticleType> BULLET_SMOKE = PARTICLES.register("bullet_smoke", () -> new SimpleParticleType(false));

   private FLPVParticles() {
   }

   public static void register(IEventBus var0) {
      PARTICLES.register(var0);
   }
}
