package ivf.forge.aircraft.frame;

import ivf.forge.ForgeGeometry;
import ivf.physics.math.Vec3;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.LoggerFactory;

public final class MtsAircraftHits {
   private static boolean warned;
   private static final ClassValue<MtsAircraftHits.Access> ACCESS = new ClassValue<MtsAircraftHits.Access>() {
      protected MtsAircraftHits.Access computeValue(Class<?> damage) {
         try {
            return new MtsAircraftHits.Access(damage);
         } catch (ReflectiveOperationException var3) {
            throw new IllegalStateException(var3);
         }
      }
   };

   private MtsAircraftHits() {
   }

   public static List<?> append(Level level, Object damage, Object motion, List<?> existing) {
      if (damage != null && motion != null && existing != null) {
         try {
            MtsAircraftHits.Access a = ACCESS.get(damage.getClass());
            Vec3 from = a.point(a.centre.get(a.box.get(damage)));
            Vec3 velocity = a.point(motion);
            Vec3 to = from.add(velocity);
            if (Double.isFinite(from.lengthSquared() + to.lengthSquared()) && !(velocity.lengthSquared() < 1.0E-12) && !(velocity.lengthSquared() > 1048576.0)) {
               Object owner = a.responsible.get(damage);
               Object ownerId = owner == null ? null : a.id.invoke(owner);
               ArrayList<Object> hits = new ArrayList<>((Collection<? extends Object>)existing);

               for (AircraftEntity craft : level.getEntitiesOfClass(
                  AircraftEntity.class, new AABB(ForgeGeometry.minecraft(from), ForgeGeometry.minecraft(to)).inflate(24.0), e -> e.isAlive() && !e.isRemoved()
               )) {
                  if (ownerId == null || !craft.getPassengers().stream().anyMatch(p -> p.getUUID().equals(ownerId))) {
                     AircraftHitboxes.Hit hit = craft.hitboxCast(from, to);
                     if (hit != null) {
                        Vec3 path = hit.point().subtract(from);
                        int steps = Math.max(1, (int)Math.ceil(Math.max(Math.abs(path.x()), Math.abs(path.z())) / 8.0));
                        boolean loaded = true;

                        for (int i = 0; i <= steps; i++) {
                           Vec3 p = from.lerp(hit.point(), (double)i / steps);
                           if (Surface.chunk(level, (int)Math.floor(p.x()), (int)Math.floor(p.z())) == null) {
                              loaded = false;
                              break;
                           }
                        }

                        if (loaded) {
                           BlockHitResult block = level.clip(
                              new ClipContext(ForgeGeometry.minecraft(from), ForgeGeometry.minecraft(hit.point()), Block.COLLIDER, Fluid.NONE, craft)
                           );
                           if (block.getType() == Type.MISS
                              || !(ForgeGeometry.physics(block.getLocation()).subtract(from).length() + 0.05 < hit.point().subtract(from).length())) {
                              Object delegate = a.wrap.invoke(null, craft);
                              Object impact = a.point.newInstance(hit.point().x(), hit.point().y(), hit.point().z());
                              Object proxy = Proxy.newProxyInstance(a.wrapper.getClassLoader(), new Class[]{a.wrapper}, (self, method, args) -> {
                                 if (method.getName().equals("getPosition")) {
                                    return impact;
                                 } else {
                                    if (method.getName().equals("getID") || method.getName().equals("attack")) {
                                       Object position = a.centre.get(a.box.get(damage));
                                       a.x.setDouble(position, hit.point().x());
                                       a.y.setDouble(position, hit.point().y());
                                       a.z.setDouble(position, hit.point().z());
                                    }

                                    if (method.getName().equals("attack")) {
                                       MtsWeaponHit.impact(args[0], hit.point(), velocity.multiply(20.0));
                                    }

                                    try {
                                       return method.invoke(delegate, args);
                                    } catch (InvocationTargetException var10x) {
                                       throw var10x.getCause();
                                    }
                                 }
                              });
                              hits.add(proxy);
                           }
                        }
                     }
                  }
               }

               return hits;
            } else {
               return existing;
            }
         } catch (RuntimeException | LinkageError | ReflectiveOperationException var21) {
            if (!warned) {
               warned = true;
               LoggerFactory.getLogger("ivf-damage").warn("MTS airframe collision adapter unavailable", var21);
            }

            return existing;
         }
      } else {
         return existing;
      }
   }

   public static boolean verifyQuery(AircraftEntity craft, Vec3 from, Vec3 to) throws ReflectiveOperationException {
      ClassLoader loader = MtsAircraftHits.class.getClassLoader();
      Class<?> damageType = Class.forName("minecrafttransportsimulator.baseclasses.Damage", false, loader);
      MtsAircraftHits.Access a = new MtsAircraftHits.Access(damageType);
      Object point = a.point.newInstance(from.x(), from.y(), from.z());
      Vec3 delta = to.subtract(from);
      Object motion = a.point.newInstance(delta.x(), delta.y(), delta.z());
      Object box = a.box.getType().getConstructor(point.getClass(), double.class).newInstance(point, 0.1);
      Object damage = Arrays.stream(damageType.getConstructors())
         .filter(c -> c.getParameterCount() == 5)
         .findFirst()
         .orElseThrow()
         .newInstance(125.0, box, null, null, null);
      Class<?> wrapper = Class.forName("mcinterface1201.WrapperWorld", false, loader);
      Object world = wrapper.getMethod("getWrapperFor", Level.class).invoke(null, craft.level());

      for (Object entry : (List)wrapper.getMethod("attackEntities", damageType, point.getClass(), boolean.class).invoke(world, damage, motion, true)) {
         if (craft.getUUID().equals(a.id.invoke(entry))) {
            return true;
         }
      }

      return false;
   }

   private static final class Access {
      final Field box;
      final Field centre;
      final Field x;
      final Field y;
      final Field z;
      final Field responsible;
      final Method wrap;
      final Method id;
      final Class<?> wrapper;
      final Constructor<?> point;

      Access(Class<?> damage) throws ReflectiveOperationException {
         this.box = damage.getField("box");
         this.centre = this.box.getType().getField("globalCenter");
         Class<?> p = this.centre.getType();
         this.x = p.getField("x");
         this.y = p.getField("y");
         this.z = p.getField("z");
         this.point = p.getConstructor(double.class, double.class, double.class);
         this.responsible = damage.getField("entityResponsible");
         this.id = this.responsible.getType().getMethod("getID");
         this.wrapper = this.responsible.getType();
         this.wrap = Class.forName("mcinterface1201.WrapperEntity", false, damage.getClassLoader()).getMethod("getWrapperFor", Entity.class);
      }

      Vec3 point(Object p) throws IllegalAccessException {
         return new Vec3(this.x.getDouble(p), this.y.getDouble(p), this.z.getDouble(p));
      }
   }
}
