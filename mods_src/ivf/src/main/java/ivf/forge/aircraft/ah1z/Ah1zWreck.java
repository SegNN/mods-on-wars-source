package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zAirframe;
import ivf.aircraft.ah1z.Ah1zPart;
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

public final class Ah1zWreck {
   public static final int FIRE_TO_TANKS = 500;
   public static final int ENGINE_FIRE = 1200;
   public static final int BLAZE = 2400;
   public static final int SMOULDER = 2400;
   public static final double EXPLOSIVE_FUEL = 100.0;
   public static final double SHATTERING_HIT = 185.0;
   private final Ah1zEntity entity;
   private int ticks;
   private long brokeAt;
   private boolean expiryChecked;

   Ah1zWreck(Ah1zEntity entity) {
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

   public void destroy(String why, boolean shattered) {
      if (!this.entity.level().isClientSide) {
         if (!this.destroyed()) {
            Ah1zAssembly.LOG.info("AH1Z {} destroyed: {}{}", new Object[]{this.entity.physicsId(), why, shattered ? " (broke up)" : ""});
            this.entity.assembly().wreck();
            this.set(Su25Wreck.Stage.BURNING);
         }

         if (shattered && this.stage() == Su25Wreck.Stage.BURNING) {
            this.explode(why);
         }
      }
   }

   void tick() {
      if (this.destroyed()) {
         if (this.brokeAt == 0L) {
            this.brokeAt = WreckExpiry.now();
         }

         if (!WreckExpiry.tick(this.entity, this.brokeAt, !this.expiryChecked)) {
            this.expiryChecked = true;
            if (this.stage() != Su25Wreck.Stage.COLD) {
               this.ticks++;
               switch (this.stage()) {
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
      Vec3 p = root.worldPoint(Ah1zAirframe.FUEL_CELLS);
      Ah1zAssembly.LOG
         .info(
            "AH1Z {} exploded ({}), {} kg of fuel aboard at ({}, {}, {})",
            new Object[]{this.entity.physicsId(), why, Math.round(kg), Math.round(p.x()), Math.round(p.y()), Math.round(p.z())}
         );
      if (this.entity.level() instanceof ServerLevel level) {
         VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.EXPLOSION, p.add(new Vec3(0.0, 1.0, 0.0)), 1.0F);
      }

      this.entity.level().explode(this.entity, p.x(), p.y() + 0.5, p.z(), (float)(2.5 + 1.5 * Math.min(1.0, kg / 1500.0)), ExplosionInteraction.NONE);
      this.breakUp(p, kg);
   }

   private void breakUp(Vec3 burst, double kg) {
      Ah1zAssembly assembly = this.entity.assembly();
      Ah1zAirframe a = assembly.airframe();
      BodyHandle root = assembly.fuselage();
      ArrayList<AircraftBreakup.Member> members = new ArrayList<>();
      int boom = -1;

      for (Ah1zPart part : Ah1zPart.values()) {
         if (part != Ah1zPart.FUSELAGE) {
            if (part == Ah1zPart.TAIL_BOOM) {
               boom = members.size();
            }
            double area = switch (part) {
               case TAIL_BOOM -> 7.0;
               case WING_LEFT, WING_RIGHT -> 1.6;
               case SKID_LEFT, SKID_RIGHT -> 0.8;
               default -> 0.2;
            };

            double still = switch (part) {
               case TAIL_BOOM -> 0.85;
               case WING_LEFT, WING_RIGHT -> 0.5;
               case SKID_LEFT, SKID_RIGHT -> 0.3;
               default -> 0.1;
            };

            double crash = switch (part) {
               case TAIL_BOOM -> 0.97;
               case WING_LEFT, WING_RIGHT -> 0.8;
               case SKID_LEFT, SKID_RIGHT -> 0.6;
               default -> 0.4;
            };
            members.add(
               new AircraftBreakup.Member(
                  a.body(part),
                  part.carrier() == Ah1zPart.TAIL_BOOM ? boom : -1,
                  area,
                  still,
                  crash,
                  () -> a.broken(part),
                  () -> this.entity.damage().tear(part)
               )
            );
         }
      }

      ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
      assembly.blades(loose, assembly.turning());
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.AH1Z_TAIL_ROTOR, a.body(Ah1zPart.TAIL_BOOM), 0.5, 0.8, null));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.AH1Z_DOOR_FRONT, root, 0.8, 0.9, "hatch1"));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.AH1Z_DOOR_REAR, root, 0.8, 0.9, "hatch2"));
      loose.add(new AircraftBreakup.Loose(Su25Debris.Kind.AH1Z_GUN, root, 0.4, 0.75, null));
      this.entity.breakup().start(assembly, root, burst, kg, members, loose);
   }

   private void set(Su25Wreck.Stage stage) {
      this.ticks = 0;
      this.entity.wreckStage(stage);
   }

   void save(CompoundTag tag) {
      tag.putBoolean("Wreck", this.destroyed());
      tag.putByte("WreckStage", (byte)this.stage().ordinal());
      tag.putInt("WreckTicks", this.ticks);
      if (this.brokeAt > 0L) {
         tag.putLong("WreckedAt", this.brokeAt);
      }
   }

   void load(CompoundTag tag) {
      this.entity
         .wreckStage(
            tag.contains("WreckStage")
               ? Su25Wreck.Stage.of(tag.getByte("WreckStage"))
               : (tag.getBoolean("Wreck") ? Su25Wreck.Stage.COLD : Su25Wreck.Stage.INTACT)
         );
      this.ticks = Math.max(0, tag.getInt("WreckTicks"));
      this.brokeAt = this.destroyed() ? WreckExpiry.read(tag, "WreckedAt") : 0L;
   }
}
