package com.flpv.ragdoll.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FLPVRagdollEntities {
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "flpv");
   public static final RegistryObject<EntityType<RagdollEntity>> RAGDOLL = ENTITIES.register(
      "ragdoll", () -> Builder.of(RagdollEntity::new, MobCategory.MISC).sized(0.8F, 0.4F).clientTrackingRange(10).updateInterval(1).build("ragdoll")
   );

   private FLPVRagdollEntities() {
   }
}
