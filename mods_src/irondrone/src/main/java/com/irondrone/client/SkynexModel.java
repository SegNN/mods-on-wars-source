package com.irondrone.client;

import com.irondrone.entity.SkynexEntity;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;

class SkynexModel extends WheeledRenderer.Model<SkynexEntity> {
    SkynexModel() {
        super(e -> "skynex", "skynex", WheeledRenderer.Rig.numbered(4));
    }

    public void setCustomAnimations(SkynexEntity entity, long instanceId, AnimationState<SkynexEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (!entity.isWreck()) {
            SkynexEntity.Stance stance = entity.stance();
            boolean free = !entity.needsDeploying();
            boolean aimed = free || stance == SkynexEntity.Stance.DEPLOYED || stance == SkynexEntity.Stance.RETURNING;
            this.getBone("barrel").ifPresent(b -> b.setPosZ(aimed ? entity.recoil * 0.8F : b.getInitialSnapshot().getOffsetZ()));
            if (!free && stance == SkynexEntity.Stance.STOWED) {
                this.getBone("turret").ifPresent(SkynexModel::rest);
                this.getBone("gun").ifPresent(SkynexModel::rest);
            } else if (aimed) {
                float pt = state.getPartialTick();
                float[] laid = entity.laidOnHull(
                    Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret), Mth.lerp(pt, entity.gunO, entity.gun)
                );
                this.getBone("turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));
                this.getBone("gun").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
            }
        }
    }

    private static void rest(GeoBone bone) {
        BoneSnapshot s = bone.getInitialSnapshot();
        bone.setRotX(s.getRotX());
        bone.setRotY(s.getRotY());
        bone.setRotZ(s.getRotZ());
        bone.setPosX(s.getOffsetX());
        bone.setPosY(s.getOffsetY());
        bone.setPosZ(s.getOffsetZ());
    }
}
