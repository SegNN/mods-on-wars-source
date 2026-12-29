package com.irondrone.client;


import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import com.irondrone.entity.TechnicalEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

public final class TechnicalClient {
    private TechnicalClient() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderLivingEvent.Pre event) -> TechnicalEntity.drawnRider = event.getEntity());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderLivingEvent.Post event) -> TechnicalEntity.drawnRider = null);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre event) -> {
            if (event.getEntity().getVehicle() instanceof TechnicalEntity t && t.atGun(event.getEntity())) {
                HumanoidModel<?> model = (HumanoidModel<?>)event.getRenderer().getModel();
                model.rightArmPose = ArmPose.CROSSBOW_HOLD;
                model.leftArmPose = ArmPose.CROSSBOW_HOLD;
            }
        });
    }
}
