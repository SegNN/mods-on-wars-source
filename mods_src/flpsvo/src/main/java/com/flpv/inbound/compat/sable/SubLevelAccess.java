package com.flpv.inbound.compat.sable;

import com.flpv.inbound.compat.sable.math.BoundingBox3d;
import com.flpv.inbound.compat.sable.math.Pose3d;
import java.util.UUID;

public interface SubLevelAccess {
   UUID getUniqueId();

   String getName();

   Pose3d logicalPose();

   BoundingBox3d boundingBox();
}
