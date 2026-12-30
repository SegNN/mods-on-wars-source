package ivf.forge.test.fakec4.api.collision;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class C4OBBCollisionProviders {
   private static final List<C4OBBCollisionProvider> PROVIDERS = new ArrayList<>();

   private C4OBBCollisionProviders() {
   }

   public static synchronized void register(C4OBBCollisionProvider provider) {
      PROVIDERS.removeIf(existing -> existing.id().equals(provider.id()));
      PROVIDERS.add(provider);
   }

   public static synchronized int count() {
      return PROVIDERS.size();
   }

   public static synchronized C4OBBHit findHit(Level level, Vec3 from, Vec3 to, double maxDistance) {
      return PROVIDERS.stream()
         .map(p -> p.findHit(level, from, to, maxDistance))
         .filter(h -> h != null)
         .min(Comparator.comparingDouble(h -> from.distanceToSqr(h.position())))
         .orElse(null);
   }

   public static synchronized C4OBBAttachmentPose getPose(
      String providerId, Level level, UUID target, Vec3 localOffset, Vec3 localNormal, String subTarget, float partialTick
   ) {
      return PROVIDERS.stream()
         .filter(p -> p.id().equals(providerId))
         .findFirst()
         .map(p -> p.getPose(level, target, localOffset, localNormal, subTarget, partialTick))
         .orElse(null);
   }

   public static synchronized boolean isProxy(Entity entity) {
      return PROVIDERS.stream().anyMatch(p -> p.isProxy(entity));
   }
}
