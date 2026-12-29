package com.irondrone.client;

import com.irondrone.entity.PilotBodyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.resources.ResourceLocation;

public class PilotBodyRenderer extends LivingEntityRenderer<PilotBodyEntity, PlayerModel<PilotBodyEntity>> {
    private final PlayerModel<PilotBodyEntity> wide = (PlayerModel<PilotBodyEntity>)this.model;
    private final PlayerModel<PilotBodyEntity> slim;

    public PilotBodyRenderer(Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(
            new HumanoidArmorLayer(
                this,
                new HumanoidArmorModel(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()
            )
        );
        this.addLayer(new ItemInHandLayer(this, context.getItemInHandRenderer()));
        this.addLayer(new CustomHeadLayer(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new FpvGearLayer(this, context.getModelSet()));
    }

    private static PlayerSkin skin(PilotBodyEntity body) {
        UUID id = body.ownerId();
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = id != null && connection != null ? connection.getPlayerInfo(id) : null;
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id != null ? id : body.getUUID());
    }

    public void render(PilotBodyEntity body, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        this.model = skin(body).model() == Model.SLIM ? this.slim : this.wide;
        super.render(body, yaw, partialTick, pose, buffers, light);
    }

    public ResourceLocation getTextureLocation(PilotBodyEntity body) {
        return skin(body).texture();
    }

    protected void scale(PilotBodyEntity body, PoseStack pose, float partialTick) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }
}
