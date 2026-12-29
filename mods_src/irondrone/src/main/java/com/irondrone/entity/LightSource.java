package com.irondrone.entity;

import net.minecraft.world.phys.Vec3;

public interface LightSource {
    void lights(LightSource.Sink var1);

    public interface Sink {
        void add(Vec3 var1, int var2);
    }
}
