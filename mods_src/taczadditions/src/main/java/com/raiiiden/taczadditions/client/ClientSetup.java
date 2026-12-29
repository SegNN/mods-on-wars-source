package com.raiiiden.taczadditions.client;

import com.raiiiden.taczadditions.ModParticles;
import com.raiiiden.taczadditions.client.particle.LaserDotParticle;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "taczadditions",
    bus = Bus.MOD,
    value = {Dist.CLIENT}
)
public class ClientSetup {
    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet((ParticleType)ModParticles.LASER_DOT.get(), LaserDotParticle.Factory::new);
    }
}
