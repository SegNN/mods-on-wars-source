package ru.liko.tacz_mechanics.mixininterface;

import net.minecraft.world.phys.Vec3;

public interface EntityKineticBulletExtension {
    Vec3 taczMechanics$getDestination();

    void taczMechanics$setDestination(Vec3 var1);

    boolean taczMechanics$hasPlayedWhizz();

    void taczMechanics$setPlayedWhizz(boolean var1);
}
