package com.flpv.inbound.registry;

import com.flpv.inbound.nuclear.radiation.BurnsEffect;
import com.flpv.inbound.nuclear.radiation.RadiationSicknessEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
   public static final DeferredRegister<MobEffect> REGISTER = DeferredRegister.create(Registries.MOB_EFFECT, "flpv");
   public static final RegistryObject<RadiationSicknessEffect> RADIATION_SICKNESS = REGISTER.register("radiation_sickness", RadiationSicknessEffect::new);
   public static final RegistryObject<BurnsEffect> BURNS = REGISTER.register("burns", BurnsEffect::new);

   private ModEffects() {
   }
}
