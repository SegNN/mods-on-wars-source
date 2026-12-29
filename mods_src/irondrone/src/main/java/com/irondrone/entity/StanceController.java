package com.irondrone.entity;

import java.util.function.ToDoubleFunction;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationController.AnimationStateHandler;
import software.bernie.geckolib.animation.AnimationController.State;

public class StanceController<T extends GeoAnimatable> extends AnimationController<T> {
    private final ToDoubleFunction<T> lead;
    private final T owner;

    public StanceController(T animatable, String name, ToDoubleFunction<T> lead, AnimationStateHandler<T> handler) {
        super(animatable, name, 0, handler);
        this.lead = lead;
        this.owner = animatable;
    }

    protected double adjustTick(double tick) {
        if (this.shouldResetTick && this.getAnimationState() == State.RUNNING) {
            this.tickOffset = tick - Math.max(0.0, this.lead.applyAsDouble(this.owner));
            this.shouldResetTick = false;
        }

        return super.adjustTick(tick);
    }
}
