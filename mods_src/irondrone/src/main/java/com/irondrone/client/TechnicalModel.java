package com.irondrone.client;

import com.irondrone.entity.TechnicalEntity;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;

class TechnicalModel extends WheeledRenderer.Model<TechnicalEntity> {
    TechnicalModel() {
        super(e -> "hilux_m2", "hilux_m2", WheeledRenderer.Rig.CAR);
    }

    public void setCustomAnimations(TechnicalEntity entity, long instanceId, AnimationState<TechnicalEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (!entity.isWreck()) {
            float pt = state.getPartialTick();
            float[] laid = entity.laidOnHull(
                Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret), Mth.lerp(pt, entity.gunO, entity.gun)
            );
            this.getBone("m2_turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));
            this.getBone("m2_gun").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
        }
    }
}
