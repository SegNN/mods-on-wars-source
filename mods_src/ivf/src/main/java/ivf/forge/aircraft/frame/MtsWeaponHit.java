package ivf.forge.aircraft.frame;

import ivf.physics.math.Vec3;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
import org.slf4j.LoggerFactory;

public final class MtsWeaponHit {
   private static final Map<Object, MtsWeaponHit.Impact> IMPACTS = Collections.synchronizedMap(new WeakHashMap<>());
   private static final ClassValue<Optional<MtsWeaponHit.Access>> ACCESS = new ClassValue<Optional<MtsWeaponHit.Access>>() {
      protected Optional<MtsWeaponHit.Access> computeValue(Class<?> type) {
         if (!type.getName().startsWith("mcinterface1201.WrapperEntity$")) {
            return Optional.empty();
         } else {
            try {
               return Optional.of(new MtsWeaponHit.Access(type));
            } catch (RuntimeException | ReflectiveOperationException var3) {
               LoggerFactory.getLogger("ivf-damage").warn("MTS projectile damage adapter unavailable", var3);
               return Optional.empty();
            }
         }
      }
   };

   private MtsWeaponHit() {
   }

   static void impact(Object damage, Vec3 point, Vec3 velocity) {
      IMPACTS.put(damage, new MtsWeaponHit.Impact(point, velocity));
   }

   public static MtsWeaponHit.Hit read(DamageSource source) {
      MtsWeaponHit.Access access = ACCESS.get(source.getClass()).orElse(null);
      if (access == null) {
         return null;
      } else {
         try {
            Object d = access.damage.get(source);
            if (d != null && !access.hand.getBoolean(d)) {
               Object box = access.box.get(d);
               if (box == null) {
                  return null;
               } else {
                  Object p = access.centre.get(box);
                  Vec3 at = new Vec3(access.x.getDouble(p), access.y.getDouble(p), access.z.getDouble(p));
                  MtsWeaponHit.Impact impact = IMPACTS.get(d);
                  return Double.isFinite(at.lengthSquared())
                     ? new MtsWeaponHit.Hit(impact == null ? at : impact.point(), access.explosion.getBoolean(d), d, impact == null ? null : impact.velocity())
                     : null;
               }
            } else {
               return null;
            }
         } catch (RuntimeException | ReflectiveOperationException var7) {
            return null;
         }
      }
   }

   public static void verify(ClassLoader loader) throws ReflectiveOperationException {
      new MtsWeaponHit.Access(Class.forName("mcinterface1201.WrapperEntity$1", false, loader));
   }

   private record Access(Field damage, Field box, Field centre, Field x, Field y, Field z, Field hand, Field explosion) {
      Access(Class<?> source) throws ReflectiveOperationException {
         this(source.getDeclaredField("val$damage"));
      }

      Access(Field damage) throws ReflectiveOperationException {
         this(damage, damage.getType().getField("box"));
         damage.setAccessible(true);
      }

      Access(Field damage, Field box) throws ReflectiveOperationException {
         this(damage, box, box.getType().getField("globalCenter"));
      }

      Access(Field damage, Field box, Field centre) throws ReflectiveOperationException {
         this(
            damage,
            box,
            centre,
            centre.getType().getField("x"),
            centre.getType().getField("y"),
            centre.getType().getField("z"),
            damage.getType().getField("isHand"),
            damage.getType().getField("isExplosion")
         );
      }
   }

   public record Hit(Vec3 point, boolean explosion, Object attack, Vec3 velocity) {
   }

   private record Impact(Vec3 point, Vec3 velocity) {
   }
}
