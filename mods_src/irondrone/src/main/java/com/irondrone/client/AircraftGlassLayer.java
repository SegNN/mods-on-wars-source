package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class AircraftGlassLayer extends GeoRenderLayer<Su24mEntity> {
    private final List<AircraftGlassLayer.Pane> posed = new ArrayList<>(3);
    private Map<String, List<MeshLayer.Mesh>> byBone = Map.of();

    AircraftGlassLayer(Su24mRenderer renderer) {
        super(renderer);
    }

    public void preRender(
        PoseStack stack,
        Su24mEntity jet,
        BakedGeoModel model,
        RenderType type,
        MultiBufferSource source,
        VertexConsumer buffer,
        float tick,
        int light,
        int overlay
    ) {
        this.posed.clear();
        this.byBone = !jet.isWreck() && !jet.isInvisible() ? MeshLayer.byBone("glass/" + jet.airframe().id()) : Map.of();
    }

    public void renderForBone(
        PoseStack stack, Su24mEntity jet, GeoBone bone, RenderType type, MultiBufferSource source, VertexConsumer buffer, float tick, int light, int overlay
    ) {
        List<MeshLayer.Mesh> meshes = this.byBone.get(bone.getName());
        if (meshes != null && !bone.isHidden()) {
            this.posed.add(new AircraftGlassLayer.Pane(meshes, new Matrix4f(stack.last().pose()), new Matrix3f(stack.last().normal())));
        }
    }

    public void render(
        PoseStack stack,
        Su24mEntity jet,
        BakedGeoModel model,
        RenderType type,
        MultiBufferSource source,
        VertexConsumer buffer,
        float tick,
        int light,
        int overlay
    ) {
        if (!this.posed.isEmpty()) {
            boolean thermal = Su24mRenderer.hot(jet);
            ResourceLocation texture = thermal ? ThermalSight.BLANK : IronDrone.id("textures/entity/glass/" + jet.airframe().id() + ".png");
            VertexConsumer glass = source.getBuffer(RenderType.entityCutoutNoCull(texture));

            for (AircraftGlassLayer.Pane part : this.posed) {
                MeshLayer.draw(part.meshes, part.pose, part.normal, glass, thermal ? Su24mRenderer.thermalColor(jet) : -1, light, overlay);
            }

            this.posed.clear();
        }
    }

    private record Pane(List<MeshLayer.Mesh> meshes, Matrix4f pose, Matrix3f normal) {
    }
}
