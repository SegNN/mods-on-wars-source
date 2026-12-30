package ivf.forge.vehicle;

import ivf.humvee.C4Attachment;
import ivf.humvee.HumveePicker;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class C4Compat {
   public static final String ID = "ivf";
   public static final String ALLAH_PACKAGE = "com.example.remotec4";
   private static final Logger LOG = LoggerFactory.getLogger(C4Compat.class);
   private static final Set<String> REGISTERED = ConcurrentHashMap.newKeySet();

   private C4Compat() {
   }

   public static boolean register(String apiPackage) {
      if (REGISTERED.contains(apiPackage)) {
         return false;
      } else {
         try {
            Class<?> registry = Class.forName(apiPackage + ".api.collision.C4OBBCollisionProviders");
            Class<?> providerType = Class.forName(apiPackage + ".api.collision.C4OBBCollisionProvider");
            Class<?> hitType = Class.forName(apiPackage + ".api.collision.C4OBBHit");
            Class<?> poseType = Class.forName(apiPackage + ".api.collision.C4OBBAttachmentPose");
            Constructor<?> hitConstructor = hitType.getConstructor(String.class, UUID.class, Vec3.class, Vec3.class, Vec3.class, String.class);
            Constructor<?> poseConstructor = poseType.getConstructor(Vec3.class, Quaternionf.class);
            Object provider = Proxy.newProxyInstance(providerType.getClassLoader(), new Class[]{providerType}, (proxy, method, args) -> {
               try {
                  String t = method.getName();
                  switch (t) {
                     case "id":
                        return "ivf";
                     case "isProxy":
                        return args[0] instanceof HumveeEntity || args[0] instanceof Bmp2Entity;
                     case "findHit":
                        return findHit(hitConstructor, (Level)args[0], (Vec3)args[1], (Vec3)args[2], (Double)args[3]);
                     case "getPose":
                        return getPose(poseConstructor, (Level)args[0], (UUID)args[1], (Vec3)args[2], (Vec3)args[3], (String)args[4], (Float)args[5]);
                     case "hashCode":
                        return System.identityHashCode(proxy);
                     case "equals":
                        return proxy == args[0];
                     case "toString":
                        return "IVF C4 collision provider";
                     default:
                        return null;
                  }
               } catch (Throwable var7x) {
                  LOG.warn("IVF C4 provider {} failed: {}", method.getName(), var7x.toString());
                  return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
               }
            });
            registry.getMethod("register", providerType).invoke(null, provider);
            REGISTERED.add(apiPackage);
            LOG.info("IVF registered its C4 collision provider with {}", apiPackage);
            return true;
         } catch (ClassNotFoundException var8) {
            return false;
         } catch (LinkageError | ReflectiveOperationException var9) {
            LOG.warn("The C4 collision API of {} does not look as expected, C4 will stick to the vehicle's box: {}", apiPackage, var9.toString());
            return false;
         }
      }
   }

   public static void registerIfPresent() {
      register("com.example.remotec4");
   }

   private static Object findHit(Constructor<?> hitConstructor, Level level, Vec3 from, Vec3 to, double lift) throws ReflectiveOperationException {
      C4Compat.Found found = find(level, from, to, lift);
      if (found == null) {
         return null;
      } else {
         C4Attachment.Stick stick = found.stick();
         return hitConstructor.newInstance(
            "ivf", found.vehicle().getUUID(), minecraft(found.position()), minecraft(stick.localOffset()), minecraft(stick.localNormal()), stick.part()
         );
      }
   }

   private static Object getPose(Constructor<?> poseConstructor, Level level, UUID target, Vec3 offset, Vec3 normal, String subTarget, float partial) throws ReflectiveOperationException {
      C4Attachment.Pose pose = pose(level, target, ivf(offset), ivf(normal), subTarget, partial);
      if (pose == null) {
         return null;
      } else {
         Quat q = pose.rotation();
         return poseConstructor.newInstance(minecraft(pose.position()), new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()).normalize());
      }
   }

   public static C4Compat.Found find(Level level, Vec3 from, Vec3 to, double lift) {
      if (level != null && from != null && to != null && finite(from) && finite(to) && lift >= 0.0 && lift < 4.0) {
         VehicleWorld manager = VehicleWorld.find(level);
         if (manager == null) {
            return null;
         } else {
            C4Compat.Found best = null;

            for (HumveeEntity vehicle : level.getEntitiesOfClass(HumveeEntity.class, new AABB(from, to).inflate(lift + 1.5), e -> !e.isRemoved())) {
               if (manager.contains(vehicle)) {
                  VehicleWorld.Entry entry = manager.ensure(vehicle);
                  HumveePicker.SurfaceHit hit = entry.picker().surface(poses(manager, vehicle, level, 1.0), ivf(from), ivf(to));
                  if (hit != null && (best == null || !(hit.fraction() >= best.surface().fraction()))) {
                     C4Attachment.Stick stick = C4Attachment.stick(hit, lift);
                     best = new C4Compat.Found(vehicle, hit, stick, hit.point().add(hit.normal().multiply(lift)));
                  }
               }
            }

            for (Bmp2Entity tracked : level.getEntitiesOfClass(Bmp2Entity.class, new AABB(from, to).inflate(lift + 1.5), e -> !e.isRemoved())) {
               Map<String, BodyState> poses = trackedPoses(tracked, level, 1.0);

               for (TrackedBallistics.Hit hit : tracked.assembly().ballistics().cast(ivf(from), ivf(to))) {
                  if (!hit.startedInside() && hit.module() != TrackedBallistics.Module.AMMO) {
                     if (best == null || !(hit.fraction() >= best.surface().fraction())) {
                        BodyState pose = poses.get(hit.body().id());
                        if (pose != null) {
                           Quat inverse = pose.rotation().conjugate();
                           String part = hit.body().id().substring(tracked.physicsId().length());
                           HumveePicker.SurfaceHit surface = new HumveePicker.SurfaceHit(
                              HumveePicker.Kind.BODY,
                              part,
                              hit.fraction(),
                              hit.point(),
                              hit.normal(),
                              inverse.rotate(hit.point().subtract(pose.position())),
                              inverse.rotate(hit.normal())
                           );
                           C4Attachment.Stick stick = C4Attachment.stick(surface, lift);
                           best = new C4Compat.Found(tracked, surface, stick, hit.point().add(hit.normal().multiply(lift)));
                        }
                     }
                     break;
                  }
               }
            }

            return best;
         }
      } else {
         return null;
      }
   }

   private static Map<String, BodyState> trackedPoses(Bmp2Entity vehicle, Level level, double partial) {
      return level.isClientSide ? vehicle.assembly().binding().rendered(partial).bodies() : vehicle.assembly().owner().physics().snapshot().bodies();
   }

   public static C4Attachment.Pose pose(
      Level level, UUID target, ivf.physics.math.Vec3 localOffset, ivf.physics.math.Vec3 localNormal, String subTarget, float partial
   ) {
      Entity vehicle = entity(level, target);
      if (vehicle instanceof Bmp2Entity tracked && !tracked.isRemoved()) {
         String suffix = subTarget != null && !subTarget.isEmpty() ? subTarget : "/hull";
         BodyState state = trackedPoses(tracked, level, partial).get(tracked.physicsId() + suffix);
         if (state == null) {
            state = trackedPoses(tracked, level, partial).get(tracked.rig().hull().id());
         }

         return state == null ? null : C4Attachment.pose(state, localOffset, localNormal);
      } else if (vehicle instanceof HumveeEntity h && !h.isRemoved()) {
         VehicleWorld manager = VehicleWorld.find(level);
         if (manager != null && manager.contains(h)) {
            VehicleWorld.Entry entry = manager.ensure(h);
            String part = subTarget != null && !subTarget.isEmpty() ? subTarget : "body";
            BodyHandle body = entry.picker().bodyOf(part);
            if (body == null) {
               body = entry.rig().car().chassis();
            }

            BodyState state = poses(manager, h, level, partial).get(body.id());
            return state == null ? null : C4Attachment.pose(state, localOffset, localNormal);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Map<String, BodyState> poses(VehicleWorld manager, HumveeEntity vehicle, Level level, double partial) {
      return level.isClientSide ? manager.rendered(vehicle, partial).snapshot().bodies() : manager.physics().snapshot().bodies();
   }

   private static Entity entity(Level level, UUID id) {
      if (level instanceof ServerLevel server) {
         return server.getEntity(id);
      } else {
         return level != null && level.isClientSide ? C4Compat.ClientLookup.entity(level, id) : null;
      }
   }

   private static boolean finite(Vec3 v) {
      return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
   }

   private static ivf.physics.math.Vec3 ivf(Vec3 v) {
      return new ivf.physics.math.Vec3(v.x, v.y, v.z);
   }

   private static Vec3 minecraft(ivf.physics.math.Vec3 v) {
      return new Vec3(v.x(), v.y(), v.z());
   }

   private static final class ClientLookup {
      static Entity entity(Level level, UUID id) {
         if (level instanceof ClientLevel client) {
            for (Entity e : client.entitiesForRendering()) {
               if (e.getUUID().equals(id)) {
                  return e;
               }
            }

            return null;
         } else {
            return null;
         }
      }
   }

   public record Found(Entity vehicle, HumveePicker.SurfaceHit surface, C4Attachment.Stick stick, ivf.physics.math.Vec3 position) {
   }
}
