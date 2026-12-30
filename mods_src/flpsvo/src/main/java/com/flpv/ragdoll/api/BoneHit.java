package com.flpv.ragdoll.api;

import net.minecraft.world.phys.Vec3;

public record BoneHit(Vec3 pos, BonePart part, double distanceSqr) {
}
