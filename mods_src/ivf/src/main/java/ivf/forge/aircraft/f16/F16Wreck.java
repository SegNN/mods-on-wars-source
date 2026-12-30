package ivf.forge.aircraft.f16;

import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Part;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftBreakup;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;

public final class F16Wreck {
   public static final int FIRE_TO_TANKS = 400;
   public static final int ENGINE_FIRE = 1200;
   public static final int BLAZE = 2400;
   public static final int SMOULDER = 2400;
   public static final double EXPLOSIVE_FUEL = 100.0;
   public static final float HULL = 150.0F;
   public static final float SHATTERING_HIT = 150.0F;
   private final F16Entity entity;
   private int ticks;
   private float hull = 150.0F;

   F16Wreck(F16Entity entity) {
      this.entity = entity;
   }

   public Su25Wreck.Stage stage() {
      return this.entity.wreckStage();
   }

   public boolean destroyed() {
      return this.stage().destroyed();
   }

   public float hull() {
      return this.hull;
   }

   public void destroy(String why, boolean shattered) {
      if (!this.entity.level().isClientSide) {
         Su25Wreck.Stage stage = this.stage();
         if (stage == Su25Wreck.Stage.INTACT || stage == Su25Wreck.Stage.DISABLED) {
            F16Assembly.LOG.info("F16 {} destroyed: {}", this.entity.physicsId(), why);
            this.entity.engineDead();
            this.set(Su25Wreck.Stage.BURNING);
         }

         if (shattered && this.stage().fire() && this.stage() != Su25Wreck.Stage.BLAZING) {
            this.explode(why);
         }
      }
   }

   boolean hit(float amount, String what) {
      if (!this.entity.level().isClientSide && amount > 0.0F && Float.isFinite(amount)) {
         this.hull = Math.max(0.0F, this.hull - amount);
         if (this.hull == 0.0F || amount >= 150.0F) {
            this.destroy("hull shot away by " + what + " (" + Math.round(amount) + ")", amount >= 150.0F);
         }

         return true;
      } else {
         return false;
      }
   }

   void tick() {
      Su25Wreck.Stage stage = this.stage();
      if (stage != Su25Wreck.Stage.INTACT && stage != Su25Wreck.Stage.COLD) {
         this.ticks++;
         switch (stage) {
            case BURNING:
               if (this.ticks >= 400 && this.entity.fuel() >= 100.0) {
                  this.explode("the fire reached the tanks");
               } else if (this.ticks >= 1200) {
                  this.set(Su25Wreck.Stage.SMOULDERING);
               }
               break;
            case BLAZING:
               LivingEntity pilot = this.entity.getControllingPassenger();
               if (this.ticks % 20 == 0 && pilot != null) {
                  pilot.setSecondsOnFire(4);
               }

               if (this.ticks >= 2400) {
                  this.set(Su25Wreck.Stage.SMOULDERING);
               }
               break;
            case SMOULDERING:
               if (this.ticks >= 2400) {
                  this.set(Su25Wreck.Stage.COLD);
               }
         }
      }
   }

   private void explode(String why) {
      double kg = this.entity.fuel();
      this.set(Su25Wreck.Stage.BLAZING);
      this.entity.fuelBurnt();
      Vec3 p = this.entity.assembly().fuselagePose().centerOfMass();
      F16Assembly.LOG.info("F16 {} exploded ({}), {} kg of fuel aboard", new Object[]{this.entity.physicsId(), why, Math.round(kg)});
      if (this.entity.level() instanceof ServerLevel level) {
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.EXPLOSION, p.add(new Vec3(0.0, 1.0, 0.0)), 1.0F);
      }

      this.entity.level().explode(this.entity, p.x(), p.y() + 0.5, p.z(), (float)(2.5 + 1.5 * Math.min(1.0, kg / 1500.0)), ExplosionInteraction.NONE);
      this.breakUp(p, kg);
   }

   private void breakUp(Vec3 burst, double kg) {
      F16Assembly assembly = this.entity.assembly();
      F16Airframe a = assembly.aircraft().airframe();
      BodyHandle root = assembly.fuselage();
      RandomSource random = this.entity.level().random;
      ArrayList<AircraftBreakup.Member> members = new ArrayList<>();
      EnumMap<F16Part, Integer> index = new EnumMap<>(F16Part.class);

      for (F16Part part : F16Part.values()) {
         if (part != F16Part.FUSELAGE) {
            index.put(part, members.size());

            double area = switch (part) {
               case WING_LEFT, WING_RIGHT -> 11.0;
               case TAIL -> 5.0;
               case FIN -> 5.0;
               default -> 3.5;
            };

            double still = switch (part) {
               case WING_LEFT, WING_RIGHT -> 0.6;
               case TAIL -> 0.8;
               case FIN -> 0.4;
               default -> 0.3;
            };

            double crash = switch (part) {
               case WING_LEFT, WING_RIGHT, TAIL -> 0.95;
               default -> 0.5;
            };
            members.add(
               new AircraftBreakup.Member(
                  a.body(part),
                  part.carrier() == F16Part.FUSELAGE ? -1 : index.get(part.carrier()),
                  area,
                  still,
                  crash,
                  () -> a.broken(part),
                  () -> this.entity.damage().groundStrike(part)
               )
            );
         }
      }

      for (int i = 0; i < assembly.gear().legs().size(); i++) {
         if (random.nextDouble() < 0.6) {
            this.entity.damage().foldGear(i);
         }
      }

      ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.F16_NOSE, root, 0.35, 0.85, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.F16_NOZZLE, a.body(F16Part.TAIL), 0.4, 0.7, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.F16_CANOPY, root, 0.9, 0.95, "canopy"));
      this.entity.breakup().start(assembly, root, burst, kg, members, loose);
   }

   private void set(Su25Wreck.Stage stage) {
      this.ticks = 0;
      this.entity.wreckStage(stage);
   }

   void checkStructure() {
      if (!this.destroyed()) {
         F16Airframe a = this.entity.assembly().aircraft().airframe();
         if (a.integrity(F16Part.FUSELAGE).failed()) {
            this.structureFailed("fuselage crushed");
         } else {
            for (F16Part part : F16Part.values()) {
               if (a.broken(part) && !this.entity.damage().wounded(part)) {
                  this.structureFailed(part.name().toLowerCase(Locale.ROOT) + " torn off");
                  return;
               }
            }
         }
      }
   }

   private void structureFailed(String why) {
      this.entity.engineDead();
      this.set(Su25Wreck.Stage.DISABLED);
      F16Assembly.LOG.info("F16 {} disabled by structural damage: {}", this.entity.physicsId(), why);
   }

   void save(CompoundTag tag) {
      tag.putFloat("Hull", this.hull);
      tag.putInt("WreckTicks", this.ticks);
      tag.putByte("Wreck", (byte)this.stage().ordinal());
   }

   void load(CompoundTag tag) {
      if (tag.contains("Hull")) {
         this.hull = Math.max(0.0F, Math.min(150.0F, tag.getFloat("Hull")));
      }

      this.ticks = tag.getInt("WreckTicks");
      this.entity.wreckStage(Su25Wreck.Stage.of(tag.getByte("Wreck")));
   }
}
