package ivf.forge.aircraft;

import ivf.aircraft.Su25Aircraft;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.Charring;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.frame.AircraftBreakup;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.wreck.WreckExpiry;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.EnumMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;

public final class Su25Wreck {
   public static final int FIRE_TO_TANKS = 500;
   public static final double EXPLOSIVE_FUEL = 100.0;
   public static final int ENGINE_FIRE = 1200;
   public static final int BLAZE = 2400;
   public static final int SMOULDER = 2400;
   public static final float HULL = 300.0F;
   public static final float SHATTERING_HIT = 200.0F;
   private final Su25Entity entity;
   private int ticks;
   private float hull = 300.0F;
   private long brokeAt;
   private boolean expiryChecked;

   private boolean burnt() {
      Su25Wreck.Stage s = this.stage();
      return s.destroyed() && s != Su25Wreck.Stage.DISABLED;
   }

   Su25Wreck(Su25Entity entity) {
      this.entity = entity;
   }

   public Su25Wreck.Stage stage() {
      return this.entity.wreckStage();
   }

   public boolean destroyed() {
      return this.stage().destroyed();
   }

   public int ticks() {
      return this.ticks;
   }

   public float hull() {
      return this.hull;
   }

   public void mend(float points) {
      if (!this.destroyed() && Float.isFinite(points) && points > 0.0F) {
         this.hull = Math.min(300.0F, this.hull + points);
      }
   }

   public void destroy(String why, boolean shattered) {
      if (!this.entity.level().isClientSide) {
         Su25Wreck.Stage stage = this.stage();
         if (stage == Su25Wreck.Stage.INTACT || stage == Su25Wreck.Stage.DISABLED) {
            Su25Assembly.LOG.info("SU25 {} destroyed: {}", this.entity.physicsId(), why);
            this.entity.enginesDead();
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
         if (this.hull == 0.0F || amount >= 200.0F) {
            this.destroy("hull shot away by " + what + " (" + Math.round(amount) + ")", amount >= 200.0F);
         }

         return true;
      } else {
         return false;
      }
   }

   void tick() {
      if (this.burnt()) {
         if (this.brokeAt == 0L) {
            this.brokeAt = WreckExpiry.now();
         }

         if (WreckExpiry.tick(this.entity, this.brokeAt, !this.expiryChecked)) {
            return;
         }
      }

      this.expiryChecked = true;
      Su25Wreck.Stage stage = this.stage();
      if (stage != Su25Wreck.Stage.INTACT && stage != Su25Wreck.Stage.COLD) {
         this.ticks++;
         switch (stage) {
            case BURNING:
               if (this.ticks >= 500 && this.fuel() >= 100.0) {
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

   private double fuel() {
      Su25Aircraft a = this.entity.assembly().aircraft();
      double kg = a.fuel().total();
      Loadout loadout = a.rack().loadout();

      for (int i = 0; i < 10; i++) {
         kg += loadout.slot(i).empty() ? 0.0 : loadout.slot(i).fuel();
      }

      return kg;
   }

   private void explode(String why) {
      double kg = this.fuel();
      this.set(Su25Wreck.Stage.BLAZING);
      Su25Aircraft a = this.entity.assembly().aircraft();

      for (int i = 0; i < 4; i++) {
         a.fuel().set(i, 0.0);
      }

      BodyState root = this.entity.assembly().owner().physics().state(this.entity.assembly().fuselage());
      Vec3 p = root.centerOfMass();
      Su25Assembly.LOG
         .info(
            "SU25 {} exploded ({}), {} kg of fuel aboard at ({}, {}, {})",
            new Object[]{this.entity.physicsId(), why, Math.round(kg), Math.round(p.x()), Math.round(p.y()), Math.round(p.z())}
         );
      if (this.entity.level() instanceof ServerLevel level) {
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.EXPLOSION, p.add(new Vec3(0.0, 1.0, 0.0)), 1.0F);
      }

      this.entity.level().explode(this.entity, p.x(), p.y() + 0.5, p.z(), (float)(2.5 + 1.5 * Math.min(1.0, kg / 1500.0)), ExplosionInteraction.NONE);
      this.breakUp(p, kg);
   }

   private void breakUp(Vec3 burst, double kg) {
      Su25Assembly assembly = this.entity.assembly();
      Su25Airframe a = assembly.aircraft().airframe();
      BodyHandle root = assembly.fuselage();
      LandingGear gear = assembly.aircraft().gear();
      RandomSource random = this.entity.level().random;
      ArrayList<AircraftBreakup.Member> members = new ArrayList<>();
      EnumMap<Su25Part, Integer> index = new EnumMap<>(Su25Part.class);

      for (Su25Part part : Su25Part.values()) {
         if (part != Su25Part.FUSELAGE) {
            index.put(part, members.size());

            double area = switch (part) {
               case WING_LEFT, WING_RIGHT -> 12.0;
               case TAIL -> 5.0;
               case FIN -> 4.5;
               default -> 3.0;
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
                  part.carrier() == Su25Part.FUSELAGE ? -1 : index.get(part.carrier()),
                  area,
                  still,
                  crash,
                  () -> a.broken(part),
                  () -> this.entity.damage().groundStrike(part)
               )
            );
         }
      }

      for (int i = 0; i < gear.legs().size(); i++) {
         if (random.nextDouble() < 0.6) {
            this.entity.damage().foldGear(i);
         }
      }

      ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.SU25_NOSE, root, 0.35, 0.85, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.SU25_ENGINE_LEFT, root, 0.35, 0.7, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.SU25_ENGINE_RIGHT, root, 0.35, 0.7, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.CANOPY, root, 0.9, 0.95, "kabina"));
      this.entity.breakup().start(assembly, root, burst, kg, members, loose);
   }

   private void set(Su25Wreck.Stage stage) {
      this.ticks = 0;
      this.entity.wreckStage(stage);
   }

   void checkStructure() {
      if (!this.destroyed()) {
         Su25Airframe a = this.entity.assembly().aircraft().airframe();
         if (a.integrity(Su25Part.FUSELAGE).failed()) {
            this.structureFailed("fuselage crushed");
         } else {
            for (Su25Part part : Su25Part.values()) {
               if (a.broken(part) && !this.entity.damage().wounded(part)) {
                  this.structureFailed(part.name().toLowerCase() + " torn off");
                  return;
               }
            }
         }
      }
   }

   private void structureFailed(String why) {
      this.entity.enginesDead();
      this.set(Su25Wreck.Stage.DISABLED);
      Su25Assembly.LOG.info("SU25 {} disabled by structural damage: {}", this.entity.physicsId(), why);
   }

   void save(CompoundTag tag) {
      tag.putByte("Wreck", (byte)this.stage().ordinal());
      tag.putInt("WreckTicks", this.ticks);
      tag.putFloat("Hull", this.hull);
      if (this.brokeAt > 0L) {
         tag.putLong("WreckedAt", this.brokeAt);
      }
   }

   void load(CompoundTag tag) {
      this.entity.wreckStage(Su25Wreck.Stage.of(tag.getByte("Wreck")));
      this.ticks = Math.max(0, tag.getInt("WreckTicks"));
      this.brokeAt = this.burnt() ? WreckExpiry.read(tag, "WreckedAt") : 0L;
      if (tag.contains("Hull")) {
         this.hull = Math.max(0.0F, Math.min(300.0F, tag.getFloat("Hull")));
      }
   }

   public static enum Stage {
      INTACT,
      BURNING,
      BLAZING,
      SMOULDERING,
      COLD,
      DISABLED;

      public boolean destroyed() {
         return this != INTACT;
      }

      public boolean fire() {
         return this == BURNING || this == BLAZING;
      }

      public Charring.Heat heat() {
         return switch (this) {
            case BURNING -> Charring.Heat.FIRE;
            case BLAZING -> Charring.Heat.BLAZE;
            case SMOULDERING, COLD -> Charring.Heat.EMBERS;
            default -> Charring.Heat.NONE;
         };
      }

      public static Su25Wreck.Stage of(int id) {
         return id >= 0 && id < values().length ? values()[id] : INTACT;
      }
   }
}
