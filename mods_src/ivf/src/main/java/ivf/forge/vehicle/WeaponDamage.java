package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class WeaponDamage {
   private static final ResourceKey<DamageType> PROJECTILE = key("vehicle_projectile");
   private static final ResourceKey<DamageType> EXPLOSION = key("vehicle_explosion");
   private static final ThreadLocal<WeaponDamage.Batch> CURRENT = new ThreadLocal<>();
   private static long sequence;

   private WeaponDamage() {
   }

   private static ResourceKey<DamageType> key(String path) {
      return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("ivf:" + path));
   }

   public static WeaponDamage.Source projectile(ServerLevel level, Entity vehicle, LivingEntity shooter) {
      return source(level, PROJECTILE, vehicle, shooter, null, ++sequence);
   }

   public static WeaponDamage.Source explosion(ServerLevel level, Entity vehicle, LivingEntity shooter, Vec3 centre) {
      return source(level, EXPLOSION, vehicle, shooter, centre, ++sequence);
   }

   public static WeaponDamage.Source explosion(ServerLevel level, Entity vehicle, LivingEntity shooter, Vec3 centre, WeaponDamage.Source round) {
      return source(level, EXPLOSION, vehicle, shooter, centre, round.attack()).of(round);
   }

   private static WeaponDamage.Source source(ServerLevel level, ResourceKey<DamageType> type, Entity vehicle, LivingEntity shooter, Vec3 centre, long attack) {
      return new WeaponDamage.Source(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), vehicle, shooter, centre, attack);
   }

   public static WeaponDamage.Batch batch() {
      return new WeaponDamage.Batch();
   }

   public static Boolean collect(Entity target, DamageSource source, float amount) {
      WeaponDamage.Batch batch = CURRENT.get();
      if (batch != null && source instanceof WeaponDamage.Source own) {
         if (target.isAlive() && !target.isInvulnerableTo(source) && Float.isFinite(amount) && !(amount <= 0.0F)) {
            batch.add(target, own, amount);
            return true;
         } else {
            return false;
         }
      } else {
         return null;
      }
   }

   public static void hull(Entity target, DamageSource source, float amount) {
      if (collect(target, source, amount) == null) {
         apply(target, source, amount);
      }
   }

   public static void wreckCrew(Entity vehicle, DamageSource cause, Iterable<Entity> occupants) {
      wreckCrew(vehicle, cause, occupants, 80.0F);
   }

   public static void wreckCrew(Entity vehicle, DamageSource cause, Iterable<Entity> occupants, float amount) {
      WeaponDamage.Source source = explosion(
            (ServerLevel)vehicle.level(),
            vehicle,
            cause.getEntity() instanceof LivingEntity living ? living : null,
            new Vec3(vehicle.getX(), vehicle.getY() + 1.0, vehicle.getZ())
         )
         .of(cause);

      for (Entity passenger : occupants) {
         CrewProtection.hurtResolved(passenger, source, amount);
      }
   }

   private static void apply(Entity target, DamageSource source, float amount) {
      if (target instanceof HumveeEntity h) {
         h.applyWeaponDamage(amount, source);
      } else if (target instanceof Bmp2Entity b) {
         b.applyHullDamage(amount, source);
      } else {
         CrewProtection.hurtResolved(target, source, amount);
      }
   }

   public static final class Batch implements AutoCloseable {
      private final WeaponDamage.Batch parent = WeaponDamage.CURRENT.get();
      private final Map<WeaponDamage.Key, WeaponDamage.Hit> hits = new LinkedHashMap<>();
      private boolean closed;

      private Batch() {
         WeaponDamage.CURRENT.set(this);
      }

      private void add(Entity target, WeaponDamage.Source source, float amount) {
         WeaponDamage.Key key = new WeaponDamage.Key(target, source.attack());
         WeaponDamage.Hit old = this.hits.get(key);
         if (old == null || amount > old.amount()) {
            this.hits.put(key, new WeaponDamage.Hit(target, source, amount));
         }
      }

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            if (this.parent == null) {
               WeaponDamage.CURRENT.remove();
            } else {
               WeaponDamage.CURRENT.set(this.parent);
            }

            for (WeaponDamage.Hit hit : this.hits.values()) {
               if (this.parent != null) {
                  this.parent.add(hit.target(), (WeaponDamage.Source)hit.source(), hit.amount());
               } else {
                  WeaponDamage.apply(hit.target(), hit.source(), hit.amount());
               }
            }
         }
      }
   }

   private record Hit(Entity target, DamageSource source, float amount) {
   }

   private record Key(Entity target, long attack) {
   }

   public static final class Source extends DamageSource {
      private final long attack;
      private final net.minecraft.world.phys.Vec3 centre;
      private double calibre;
      private String munition = "";
      private Entity carrier;

      private Source(Holder<DamageType> type, Entity vehicle, LivingEntity shooter, Vec3 centre, long attack) {
         super(type, vehicle, shooter);
         this.attack = attack;
         this.centre = centre == null ? null : new net.minecraft.world.phys.Vec3(centre.x(), centre.y(), centre.z());
      }

      public long attack() {
         return this.attack;
      }

      public double calibre() {
         return this.calibre;
      }

      public String munition() {
         return this.munition;
      }

      public Entity carrier() {
         return this.carrier != null ? this.carrier : this.getDirectEntity();
      }

      public WeaponDamage.Source fired(double mm) {
         if (this.calibre <= 0.0) {
            this.calibre = mm;
         }

         return this;
      }

      public WeaponDamage.Source named(String name) {
         this.munition = name == null ? "" : name;
         return this;
      }

      private WeaponDamage.Source of(DamageSource shot) {
         if (shot instanceof WeaponDamage.Source s) {
            this.calibre = s.calibre;
            this.munition = s.munition;
            this.carrier = s.carrier();
         } else {
            this.carrier = shot.getDirectEntity();
         }

         return this;
      }

      public net.minecraft.world.phys.Vec3 getSourcePosition() {
         return this.centre == null ? super.getSourcePosition() : this.centre;
      }
   }
}
