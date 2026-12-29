package com.raiiiden.ragdollifiedpc.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ragdollifiedpc");
    public static final RegistryObject<EntityType<CorpseEntity>> CORPSE = ENTITIES.register(
        "corpse", () -> Builder.of(CorpseEntity::new, MobCategory.MISC).sized(1.0F, 0.8F).clientTrackingRange(8).updateInterval(1).build("corpse")
    );

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
