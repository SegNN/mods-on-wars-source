package ivf.forge.test.fakec4.api.collision;

import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public interface C4OBBCollisionProvider {
   String id();

   C4OBBHit findHit(Level var1, Vec3 var2, Vec3 var3, double var4);

   C4OBBAttachmentPose getPose(Level var1, UUID var2, Vec3 var3, Vec3 var4, String var5, float var6);

   default boolean isProxy(Entity entity) {
      return false;
   }
}
