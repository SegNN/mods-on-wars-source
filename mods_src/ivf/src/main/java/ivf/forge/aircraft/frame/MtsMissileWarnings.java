package ivf.forge.aircraft.frame;

import ivf.aircraft.crew.MissileApproach;
import ivf.physics.math.Vec3;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.slf4j.LoggerFactory;

public final class MtsMissileWarnings {
   private static MtsMissileWarnings.Access access;
   private static boolean checked;
   private static boolean warned;

   private MtsMissileWarnings() {
   }

   public static boolean incoming(AircraftEntity aircraft) {
      if (!checked) {
         checked = true;
         if (ModList.get() != null && ModList.get().isLoaded("mts")) {
            try {
               access = new MtsMissileWarnings.Access(MtsMissileWarnings.class.getClassLoader());
            } catch (LinkageError | ReflectiveOperationException var3) {
               warn(var3);
            }
         }
      }

      if (access == null) {
         return false;
      } else {
         try {
            return access.incoming(aircraft);
         } catch (RuntimeException | LinkageError | ReflectiveOperationException var2) {
            warn(var2);
            return false;
         }
      }
   }

   private static void warn(Throwable e) {
      if (!warned) {
         warned = true;
         LoggerFactory.getLogger("ivf-alerts").warn("MTS missile-warning adapter unavailable", e);
      }
   }

   public static void verify(ClassLoader loader) throws ReflectiveOperationException {
      new MtsMissileWarnings.Access(loader);
   }

   private static final class Access {
      final Class<?> bullet;
      final Method world;
      final Method entities;
      final Field position;
      final Field motion;
      final Field valid;
      final Field definition;
      final Field bulletSpec;
      final Field turnRate;
      final Field lastHit;
      final Field x;
      final Field y;
      final Field z;

      Access(ClassLoader loader) throws ReflectiveOperationException {
         Class<?> wrapper = Class.forName("mcinterface1201.WrapperWorld", false, loader);
         this.bullet = Class.forName("minecrafttransportsimulator.entities.instances.EntityBullet", false, loader);
         this.world = wrapper.getMethod("getWrapperFor", Level.class);
         this.entities = wrapper.getMethod("getEntitiesOfType", Class.class);
         this.position = this.bullet.getField("position");
         this.motion = this.bullet.getField("motion");
         this.valid = this.bullet.getField("isValid");
         this.lastHit = this.bullet.getField("lastHit");
         this.definition = this.bullet.getField("definition");
         this.bulletSpec = Class.forName("minecrafttransportsimulator.jsondefs.JSONBullet", false, loader).getField("bullet");
         this.turnRate = this.bulletSpec.getType().getField("turnRate");
         Class<?> point = this.position.getType();
         this.x = point.getField("x");
         this.y = point.getField("y");
         this.z = point.getField("z");
      }

      Vec3 point(Object p) throws IllegalAccessException {
         return new Vec3(this.x.getDouble(p), this.y.getDouble(p), this.z.getDouble(p));
      }

      boolean incoming(AircraftEntity a) throws ReflectiveOperationException {
         Vec3 at = a.trackPoint();
         Vec3 velocity = a.trackVelocity();
         int inspected = 0;

         for (Object b : (Iterable)this.entities.invoke(this.world.invoke(null, a.level()), this.bullet)) {
            if (++inspected > 512) {
               break;
            }

            if (this.valid.getBoolean(b) && this.lastHit.get(b) == null) {
               Object spec = this.bulletSpec.get(this.definition.get(b));
               if (!(this.turnRate.getDouble(spec) <= 0.0)) {
                  Vec3 p = this.point(this.position.get(b));
                  if (!(p.subtract(at).lengthSquared() > 9000000.0)) {
                     Vec3 v = this.point(this.motion.get(b)).multiply(20.0);
                     if (MissileApproach.threatening(at, velocity, p, v, false) && AircraftWarnings.visible(a, p)) {
                        return true;
                     }
                  }
               }
            }
         }

         return false;
      }
   }
}
