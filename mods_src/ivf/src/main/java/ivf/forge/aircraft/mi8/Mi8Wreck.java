package ivf.forge.aircraft.mi8;

import ivf.aircraft.mi8.Mi8Airframe;
import ivf.aircraft.mi8.Mi8Part;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftBreakup;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.wreck.WreckExpiry;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level.ExplosionInteraction;

public final class Mi8Wreck {
   public static final int FIRE_TO_TANKS = 500;
   public static final double EXPLOSIVE_FUEL = 100.0;
   public static final int ENGINE_FIRE = 1200;
   public static final int BLAZE = 2400;
   public static final int SMOULDER = 2400;
   public static final double SHATTERING_HIT = 260.0;
   private final Mi8Entity entity;
   private int ticks;
   private long brokeAt;
   private boolean expiryChecked;

   Mi8Wreck(Mi8Entity entity) {
      this.entity = entity;
   }

   private boolean burnt() {
      Su25Wreck.Stage s = this.stage();
      return s.destroyed() && s != Su25Wreck.Stage.DISABLED;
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

   public void destroy(String why, boolean shattered) {
      if (!this.entity.level().isClientSide) {
         if (!this.destroyed()) {
            Mi8Assembly.LOG.info("MI8 {} destroyed: {}{}", new Object[]{this.entity.physicsId(), why, shattered ? " (broke up)" : ""});
            this.entity.assembly().wreck();
            this.set(Su25Wreck.Stage.BURNING);
         }

         if (shattered && this.stage() == Su25Wreck.Stage.BURNING) {
            this.explode(why);
         }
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
      if (stage != Su25Wreck.Stage.INTACT && stage != Su25Wreck.Stage.COLD && stage != Su25Wreck.Stage.DISABLED) {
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
               if (this.ticks % 20 == 0) {
                  for (Entity p : this.entity.getPassengers()) {
                     p.setSecondsOnFire(4);
                  }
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
      return this.entity.assembly().airframe().fuel();
   }

   private void explode(String why) {
      double kg = this.fuel();
      this.set(Su25Wreck.Stage.BLAZING);
      this.entity.assembly().airframe().fuel(0.0);
      BodyState root = this.entity.assembly().owner().physics().state(this.entity.assembly().fuselage());
      Vec3 p = root.worldPoint(Mi8Airframe.FUEL_CELLS);
      Mi8Assembly.LOG
         .info(
            "MI8 {} exploded ({}), {} kg of fuel aboard at ({}, {}, {})",
            new Object[]{this.entity.physicsId(), why, Math.round(kg), Math.round(p.x()), Math.round(p.y()), Math.round(p.z())}
         );
      if (this.entity.level() instanceof ServerLevel level) {
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.EXPLOSION, p.add(new Vec3(0.0, 1.0, 0.0)), 1.0F);
      }

      this.entity.level().explode(this.entity, p.x(), p.y() + 0.5, p.z(), (float)(2.5 + 1.5 * Math.min(1.0, kg / 1500.0)), ExplosionInteraction.NONE);
      this.breakUp(p, kg);
   }

   private void breakUp(Vec3 burst, double kg) {
      Mi8Assembly assembly = this.entity.assembly();
      Mi8Airframe a = assembly.airframe();
      BodyHandle root = assembly.fuselage();
      ArrayList<AircraftBreakup.Member> members = new ArrayList<>();

      for (Mi8Part part : Mi8Part.values()) {
         if (part != Mi8Part.FUSELAGE) {
            members.add(
               new AircraftBreakup.Member(
                  a.body(part),
                  -1,
                  part == Mi8Part.TAIL_BOOM ? 9.0 : 1.0,
                  part == Mi8Part.TAIL_BOOM ? 0.85 : 0.3,
                  part == Mi8Part.TAIL_BOOM ? 0.97 : 0.6,
                  () -> a.broken(part),
                  () -> this.entity.damage().tear(part)
               )
            );
         }
      }

      ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
      assembly.blades(loose, assembly.turning());
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_TAIL_ROTOR, a.body(Mi8Part.TAIL_BOOM), 0.5, 0.8, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_DOOR_LEFT, root, 0.7, 0.85, "zaddoor"));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_DOOR_RIGHT, root, 0.7, 0.85, "zaddoor2"));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_TANK_LEFT, root, 0.7, 0.7, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_TANK_RIGHT, root, 0.7, 0.7, null));
      this.entity.breakup().start(assembly, root, burst, kg, members, loose);
   }

   private void set(Su25Wreck.Stage stage) {
      this.ticks = 0;
      this.entity.wreckStage(stage);
   }

   void save(CompoundTag tag) {
      tag.putByte("Wreck", (byte)this.stage().ordinal());
      tag.putInt("WreckTicks", this.ticks);
      if (this.brokeAt > 0L) {
         tag.putLong("WreckedAt", this.brokeAt);
      }
   }

   void load(CompoundTag tag) {
      Su25Wreck.Stage stage = Su25Wreck.Stage.of(tag.getByte("Wreck"));
      this.entity.wreckStage(stage);
      this.ticks = Math.max(0, tag.getInt("WreckTicks"));
      this.brokeAt = this.burnt() ? WreckExpiry.read(tag, "WreckedAt") : 0L;
   }
}
