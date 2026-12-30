package com.flpv.inbound.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
   public static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, "flpv");
   public static final RegistryObject<SimpleParticleType> SMOKE = register("smoke");
   public static final RegistryObject<SimpleParticleType> FIRE = register("fire");
   public static final RegistryObject<SimpleParticleType> SPARK = register("spark");
   public static final RegistryObject<SimpleParticleType> FLASH = register("flash");
   public static final RegistryObject<SimpleParticleType> RING = register("ring");
   public static final RegistryObject<SimpleParticleType> NONE = REGISTER.register("none", () -> new SimpleParticleType(false));

   private ModParticles() {
   }

   private static RegistryObject<SimpleParticleType> register(String var0) {
      return REGISTER.register(var0, () -> new SimpleParticleType(true));
   }
}
