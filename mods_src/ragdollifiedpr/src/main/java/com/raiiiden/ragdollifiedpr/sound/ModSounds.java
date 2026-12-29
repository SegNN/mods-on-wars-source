package com.raiiiden.ragdollifiedpr.sound;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "ragdollifiedpr");
    public static final RegistryObject<SoundEvent> HEARTBEAT = SOUNDS.register(
        "heartbeat", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("ragdollifiedpr", "heartbeat"))
    );

    private ModSounds() {
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
