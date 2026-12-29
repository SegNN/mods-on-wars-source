package com.irondrone.client;

import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.SkynexEntity;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;

class PantsirModel extends WheeledRenderer.Model<PantsirEntity> {
    PantsirModel() {
        super(e -> "pantsir", "pantsir", WheeledRenderer.Rig.numbered(4));
    }

    public void setCustomAnimations(PantsirEntity entity, long instanceId, AnimationState<PantsirEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (!entity.isWreck()) {
            for (int tube = 0; tube < 12; tube++) {
                boolean gone = entity.fired(tube);
                this.getBone("cap_" + tube).ifPresent(b -> b.setHidden(gone));
            }

            SkynexEntity.Stance stance = entity.stance();
            boolean aimed = stance == SkynexEntity.Stance.DEPLOYED || stance == SkynexEntity.Stance.RETURNING;
            float kick = aimed ? entity.recoil * 0.8F : 0.0F;

            for (int k = 0; k < 4; k++) {
                this.getBone("barrel_" + k).ifPresent(b -> b.setPosZ(kick));
            }

            if (aimed) {
                float pt = state.getPartialTick();
                float[] laid = entity.laidOnHull(
                    Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret), Mth.lerp(pt, entity.gunO, entity.gun)
                );
                this.getBone("turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));
                this.getBone("launcher").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
                this.getBone("guns").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
                this.getBone("track_radar").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
            } else {
                this.getBone("turret").ifPresent(PantsirModel::rest);
                if (stance == SkynexEntity.Stance.STOWED) {
                    for (String bone : new String[]{"launcher", "guns", "track_radar"}) {
                        this.getBone(bone).ifPresent(PantsirModel::rest);
                    }
                }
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
