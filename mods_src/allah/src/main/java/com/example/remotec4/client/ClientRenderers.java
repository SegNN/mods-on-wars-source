package com.example.remotec4.client;

import com.example.remotec4.AllahMod;
import com.example.remotec4.client.particle.C4ExplosionParticles;
import com.example.remotec4.client.renderer.C4EntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.ModelEvent.ModifyBakingResult;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.MOD,
    value = {Dist.CLIENT}
)
public class ClientRenderers {
    @SubscribeEvent
    public static void registerRenderers(RegisterRenderers event) {
        event.registerEntityRenderer((EntityType)AllahMod.C4_CHARGE_ENTITY.get(), C4EntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet((ParticleType)AllahMod.C4_FLASH.get(), C4ExplosionParticles.Flash.Provider::new);
        event.registerSpriteSet((ParticleType)AllahMod.C4_SHOCKWAVE.get(), C4ExplosionParticles.Shockwave.Provider::new);
        event.registerSpriteSet((ParticleType)AllahMod.C4_SMOKE.get(), C4ExplosionParticles.Smoke.Provider::new);
        event.registerSpriteSet((ParticleType)AllahMod.C4_SPARK.get(), C4ExplosionParticles.Spark.Provider::new);
        event.registerSpriteSet((ParticleType)AllahMod.C4_CLUSTER.get(), C4ExplosionParticles.Cluster.Provider::new);
        event.registerSpriteSet((ParticleType)AllahMod.C4_LARGE_SMOKE.get(), C4ExplosionParticles.LargeSmoke.Provider::new);
        event.registerSpriteSet(
            (ParticleType)AllahMod.C4_SAND_DEBRIS.get(), sprites -> C4ExplosionParticles.environment(sprites, C4ExplosionParticles.EnvironmentKind.SAND_DEBRIS)
        );
        event.registerSpriteSet(
            (ParticleType)AllahMod.C4_SAND_DUST.get(), sprites -> C4ExplosionParticles.environment(sprites, C4ExplosionParticles.EnvironmentKind.SAND_DUST)
        );
        event.registerSpriteSet(
            (ParticleType)AllahMod.C4_WATER_BUBBLE.get(),
            sprites -> C4ExplosionParticles.environment(sprites, C4ExplosionParticles.EnvironmentKind.WATER_BUBBLE)
        );
        event.registerSpriteSet(
            (ParticleType)AllahMod.C4_WATER_SPLASH.get(),
            sprites -> C4ExplosionParticles.environment(sprites, C4ExplosionParticles.EnvironmentKind.WATER_SPLASH)
        );
        event.registerSpriteSet(
            (ParticleType)AllahMod.C4_WATER_MIST.get(), sprites -> C4ExplosionParticles.environment(sprites, C4ExplosionParticles.EnvironmentKind.WATER_MIST)
        );
    }

    @SubscribeEvent
    public static void registerNokiaItemModel(ModifyBakingResult event) {
        BakedModel missingModel = Objects.requireNonNull(
            (BakedModel)event.getModels().get(ModelBakery.MISSING_MODEL_LOCATION), "Minecraft's missing item model was not baked"
        );
        ModelResourceLocation nokiaModel = new ModelResourceLocation(AllahMod.NOKIA_DETONATOR.getId(), "inventory");
        BakedModel jsonModel = Objects.requireNonNull((BakedModel)event.getModels().get(nokiaModel), "Nokia's item model was not baked");
        final BakedModel firstPersonModel = new BakedModelWrapper<BakedModel>(missingModel) {
            public boolean isCustomRenderer() {
                return true;
            }

            public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
                this.originalModel.applyTransform(context, poseStack, leftHand);
                return this;
            }
        };
        event.getModels()
            .put(
                nokiaModel,
                new BakedModelWrapper<BakedModel>(jsonModel) {
                    public ItemOverrides getOverrides() {
                        return ItemOverrides.EMPTY;
                    }

                    public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
                        return context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                            ? this.originalModel.applyTransform(context, poseStack, leftHand)
                            : firstPersonModel.applyTransform(context, poseStack, leftHand);
                    }
                }
            );
    }
}
