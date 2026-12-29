package com.irondrone.registry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTRY = DeferredRegister.create(Registries.PARTICLE_TYPE, "irondrone");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DARK_SMOKE = register("dark_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIRE_SMOKE = register("fire_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WHITE_SMOKE = register("white_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LAUNCH_CLOUD = register("launch_cloud");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ROCKET_TRAIL = register("rocket_trail");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREBALL = register("fireball");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREBALL_BIG = register("fireball_big");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAME_JET = register("flame_jet");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = register("spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = register("ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIRE_DEBRIS = register("fire_debris");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DEBRIS_SMOKE = register("debris_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLAST_CLOUD = register("blast_cloud");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLASH = register("flash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> IMPACT_FLASH = register("impact_flash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> IMPACT_SPARK = register("impact_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MISSILE_SMOKE = register("missile_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EXHAUST = register("exhaust");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GUN_SMOKE = register("gun_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GUN_HAZE = register("gun_haze");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> IMPACT_SMOKE = register("impact_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAK_SMOKE = register("flak_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COOK_SPARK = register("cook_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COOK_EMBER = register("cook_ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COOK_ROUND = register("cook_round");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COOK_CLOUD = register("cook_cloud");
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> DUST = coloured("dust");
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> IMPACT_DUST = coloured("impact_dust");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_FLASH = register("pixel_flash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_FIRE = register("pixel_fire");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_SMOKE = register("pixel_smoke");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_SPARK = register("pixel_spark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_EMBER = register("pixel_ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_SCRAP = register("pixel_scrap");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_GLOW = register("pixel_glow");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIXEL_GLASS = register("pixel_glass");

    private ModParticles() {
    }

    private static DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> coloured(String name) {
        return REGISTRY.register(name, () -> new ParticleType<ColorParticleOption>(true) {
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        });
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String name) {
        return REGISTRY.register(name, () -> new SimpleParticleType(true));
    }
}
