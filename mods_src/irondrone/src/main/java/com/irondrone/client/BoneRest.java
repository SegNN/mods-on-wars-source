package com.irondrone.client;

import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;

public final class BoneRest {
    private BoneRest() {
    }

    public static void rest(GeoBone bone) {
        BoneSnapshot s = bone.getInitialSnapshot();
        bone.setRotX(s.getRotX());
        bone.setRotY(s.getRotY());
        bone.setRotZ(s.getRotZ());
        bone.setPosX(s.getOffsetX());
        bone.setPosY(s.getOffsetY());
        bone.setPosZ(s.getOffsetZ());
    }
}
