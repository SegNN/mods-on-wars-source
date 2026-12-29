package com.example.remotec4.api.collision;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record C4OBBAttachmentPose(Vec3 position, Quaternionf rotation) {
}
