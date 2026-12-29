package com.example.remotec4.compat;

import com.example.remotec4.api.collision.C4OBBAttachmentPose;
import com.example.remotec4.api.collision.C4OBBCollisionProvider;
import com.example.remotec4.api.collision.C4OBBHit;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ImmersiveVehiclesOBBProvider implements C4OBBCollisionProvider {
    public static final String ID = "immersive_vehicles";

    @Override
    public String id() {
        return "immersive_vehicles";
    }

    @Nullable
    @Override
    public C4OBBHit findHit(Level level, Vec3 start, Vec3 end, double surfaceOffset) {
        ImmersiveVehiclesCompat.VehicleHit hit = ImmersiveVehiclesCompat.findHit(level, start, end, surfaceOffset);
        return hit == null ? null : new C4OBBHit("immersive_vehicles", hit.targetId(), hit.position(), hit.localOffset(), hit.localNormal(), hit.objectName());
    }

    @Nullable
    @Override
    public C4OBBAttachmentPose getPose(Level level, UUID targetId, Vec3 localOffset, Vec3 localNormal, String subTarget, float partialTick) {
        ImmersiveVehiclesCompat.AttachmentPose pose = ImmersiveVehiclesCompat.getPose(level, targetId, localOffset, localNormal, subTarget, partialTick);
        return pose == null ? null : new C4OBBAttachmentPose(pose.position(), pose.rotation());
    }

    @Override
    public boolean isProxy(Entity entity) {
        return ImmersiveVehiclesCompat.isProxy(entity);
    }
}
