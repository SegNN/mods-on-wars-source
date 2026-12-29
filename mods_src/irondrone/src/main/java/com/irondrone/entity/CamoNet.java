package com.irondrone.entity;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public final class CamoNet {
    public static final int REMOVE_TICKS = 24;

    private CamoNet() {
    }

    public static <T extends Nettable & GeoAnimatable> AnimationController<T> controller(T vehicle, String family) {
        RawAnimation cover = RawAnimation.begin().thenPlayAndHold("animation." + family + ".net_cover");
        RawAnimation remove = RawAnimation.begin().thenPlayAndHold("animation." + family + ".net_remove");
        return new AnimationController(
                vehicle,
                "net",
                0,
                state -> vehicle.covered()
                    ? state.setAndContinue(cover)
                    : (!vehicle.netted() && !vehicle.netComingOff() ? PlayState.STOP : state.setAndContinue(remove))
            )
            .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler());
    }
}
