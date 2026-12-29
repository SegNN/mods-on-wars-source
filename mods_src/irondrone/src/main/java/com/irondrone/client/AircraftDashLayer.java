package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class AircraftDashLayer extends GeoRenderLayer<Su24mEntity> {
    private static final String BONE = "cockpit";
    private static final float NEAR = 14.0F;
    private static final RenderType SHINING = RenderType.create(
        "irondrone_cockpit",
        DefaultVertexFormat.NEW_ENTITY,
        Mode.QUADS,
        1536,
        false,
        false,
        CompositeState.builder()
            .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
            .setTextureState(new TextureStateShard(ThermalSight.BLANK, false, false))
            .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
            .setCullState(RenderStateShard.NO_CULL)
            .createCompositeState(false)
    );
    private final Matrix4f pose = new Matrix4f();
    private final Matrix3f normal = new Matrix3f();
    private final Vector3f at = new Vector3f();
    private final Vector3f facing = new Vector3f();
    private GeoBone cockpit;
    private CockpitState state;
    private boolean lit;

    AircraftDashLayer(Su24mRenderer renderer) {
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
        this.cockpit = null;
        boolean shown = !jet.isWreck() && !jet.isInvisible() && !ThermalSight.on() && !ModelShadows.capturing();
        this.state = shown ? CockpitState.of(jet) : null;
        this.lit = shown && !jet.getPassengers().isEmpty() && GroundVehicle.dark(jet);
    }

    public void renderForBone(
        PoseStack stack, Su24mEntity jet, GeoBone bone, RenderType type, MultiBufferSource source, VertexConsumer buffer, float tick, int light, int overlay
    ) {
        if ((this.lit || this.state != null) && !bone.isHidden() && bone.getName().equals("cockpit")) {
            this.cockpit = bone;
            this.pose.set(stack.last().pose());
            this.normal.set(stack.last().normal());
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
        if (this.cockpit != null) {
            if (this.state != null && this.inView(this.state.layout())) {
                CockpitDials.Frame frame = this.state.frame(jet, tick);
                if (!this.lit) {
                    this.draw(frame, source.getBuffer(RenderType.entityCutoutNoCull(ThermalSight.BLANK)), false, light, overlay);
                }

                this.draw(frame, source.getBuffer(SHINING), true, 15728880, overlay);
            }

            if (this.lit) {
                PoseStack posed = new PoseStack();
                posed.last().pose().set(this.pose);
                posed.last().normal().set(this.normal);
                LampLayers.dash(this.getRenderer(), this.getRenderer().getTextureLocation(jet), posed, this.cockpit, source, overlay);
            }

            this.cockpit = null;
        }
    }

    private boolean inView(CockpitDials.Layout layout) {
        if (layout.dials.length == 0) {
            return false;
        } else {
            CockpitDials.Dial first = layout.dials[0];
            this.pose.transformPosition(this.at.set(first.x / 16.0F, first.y / 16.0F, first.z / 16.0F));
            this.normal.transform(this.facing.set(0.0F, 0.0F, 1.0F)).normalize();
            return this.at.lengthSquared() < 196.0F && this.at.dot(this.facing) < 0.0F;
        }
    }

    private void draw(CockpitDials.Frame frame, VertexConsumer into, boolean shining, int light, int overlay) {
        CockpitDials.draw(this.state.layout(), frame, (dial, corners, lift, rgb, glow) -> {
            if (!this.lit && !(glow >= 1.0F) ? !shining : shining) {
                float strong = this.lit ? glow : 1.0F;
                int colour = 0xFF000000 | (int)((rgb >> 16 & 0xFF) * strong) << 16 | (int)((rgb >> 8 & 0xFF) * strong) << 8 | (int)((rgb & 0xFF) * strong);

                for (int i = 0; i < 8; i += 2) {
                    this.pose.transformPosition(this.at.set(corners[i] / 16.0F, corners[i + 1] / 16.0F, (dial.z + lift) / 16.0F));
                    into.addVertex(this.at.x, this.at.y, this.at.z, colour, 0.5F, 0.5F, overlay, light, this.facing.x, this.facing.y, this.facing.z);
                }
            }
        });
    }
}
