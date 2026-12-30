package com.flpv.inbound.registry;

import com.flpv.inbound.Inbound;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ModDamageTypes {
   public static final ResourceKey<DamageType> STRIKE = key("strike");
   public static final ResourceKey<DamageType> SHOCKWAVE = key("shockwave");
   public static final ResourceKey<DamageType> KINETIC = key("kinetic");
   public static final ResourceKey<DamageType> NUCLEAR_BLAST = key("nuclear_blast");
   public static final ResourceKey<DamageType> NUCLEAR_THERMAL = key("nuclear_thermal");
   public static final ResourceKey<DamageType> RADIATION = key("radiation");
   public static final ResourceKey<DamageType> BURN_SHOCK = key("burn_shock");
   public static final ResourceKey<DamageType> DEBRIS = key("debris");
   public static final ResourceKey<DamageType> FRAGMENT = key("fragment");
   public static final ResourceKey<DamageType> PLAYER_NUCLEAR_BLAST = key("player_nuclear_blast");
   public static final ResourceKey<DamageType> PLAYER_NUCLEAR_THERMAL = key("player_nuclear_thermal");
   public static final ResourceKey<DamageType> PLAYER_RADIATION = key("player_radiation");
   private static final Map<ResourceKey<DamageType>, ResourceKey<DamageType>> WITH_OWNER = Map.of(
      NUCLEAR_BLAST, PLAYER_NUCLEAR_BLAST, NUCLEAR_THERMAL, PLAYER_NUCLEAR_THERMAL, RADIATION, PLAYER_RADIATION
   );

   private ModDamageTypes() {
   }

   private static ResourceKey<DamageType> key(String var0) {
      return ResourceKey.create(Registries.DAMAGE_TYPE, Inbound.id(var0));
   }

   public static DamageSource source(Level var0, ResourceKey<DamageType> var1, @Nullable Entity var2, @Nullable Entity var3) {
      ResourceKey var4 = var3 == null ? var1 : WITH_OWNER.getOrDefault(var1, var1);
      return new DamageSource(var0.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(var4), var2, var3);
   }
}
