package ivf.forge.aircraft.weapons;

import ivf.aircraft.ah1z.Ah1zArmament;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.Rocket;
import ivf.humvee.VehicleAcoustics;

public final class WeaponFx {
   public static final double WHISTLE_SPEED = 25.0;

   private WeaponFx() {
   }

   public static WeaponFx.Warhead of(Blast blast) {
      if (blast == Ah1zArmament.HELLFIRE_BLAST) {
         return WeaponFx.Warhead.HELLFIRE;
      } else if (blast == Ah1zArmament.AIM9_BLAST) {
         return WeaponFx.Warhead.SIDEWINDER;
      } else if (blast == Su25Armament.FAB_250) {
         return WeaponFx.Warhead.FAB250;
      } else if (blast == Su25Armament.FAB_500) {
         return WeaponFx.Warhead.FAB500;
      } else if (blast == Su25Armament.S8) {
         return WeaponFx.Warhead.S8;
      } else if (blast == Su25Armament.S13) {
         return WeaponFx.Warhead.S13;
      } else if (blast == Su25Armament.S24) {
         return WeaponFx.Warhead.S24;
      } else if (blast == Su25Armament.S25) {
         return WeaponFx.Warhead.S25;
      } else if (blast == Su25Armament.KH25) {
         return WeaponFx.Warhead.KH25;
      } else if (blast == Su25Armament.KH29) {
         return WeaponFx.Warhead.KH29;
      } else if (blast == Su25Armament.R60) {
         return WeaponFx.Warhead.R60;
      } else {
         return blast == Su25Armament.R73 ? WeaponFx.Warhead.R73 : WeaponFx.Warhead.GENERIC;
      }
   }

   public static WeaponFx.Warhead of(String id, Blast blast) {
      return id.startsWith("kab500") ? WeaponFx.Warhead.KAB500 : of(blast);
   }

   public static enum Warhead {
      GENERIC(null, VehicleAcoustics.Kind.BLAST_MEDIUM, 1.0, 1.0, null, 0.0),
      FAB250("fab250", VehicleAcoustics.Kind.BLAST_MEDIUM, 0.0, 0.0, null, 100.0),
      FAB500("fab500", VehicleAcoustics.Kind.BLAST_HEAVY, 0.0, 0.0, null, 210.0),
      KAB500("kab500", VehicleAcoustics.Kind.BLAST_HEAVY, 0.0, 0.0, null, 210.0),
      S8("s8", VehicleAcoustics.Kind.BLAST_ROCKET, 0.45, 0.75, Su25Armament.S8_FLIGHT, 1.2),
      S13("s13", VehicleAcoustics.Kind.BLAST_ROCKET, 0.6, 0.85, Su25Armament.S13_FLIGHT, 7.0),
      S24("s24", VehicleAcoustics.Kind.BLAST_MEDIUM, 1.0, 1.0, Su25Armament.S24_FLIGHT, 23.5),
      S25("s25", VehicleAcoustics.Kind.BLAST_MEDIUM, 1.2, 1.2, Su25Armament.S25_FLIGHT, 27.0),
      KH25("x25ml", VehicleAcoustics.Kind.BLAST_MEDIUM, 0.9, 0.9, Su25Armament.KH25_FLIGHT, 40.0),
      KH29("x29l", VehicleAcoustics.Kind.BLAST_HEAVY, 1.1, 1.1, Su25Armament.KH29_FLIGHT, 116.0),
      R60("r60", VehicleAcoustics.Kind.BLAST_ROCKET, 0.55, 0.75, Su25Armament.R60_FLIGHT, 3.0),
      R73("r73", VehicleAcoustics.Kind.BLAST_ROCKET, 0.65, 0.8, Su25Armament.R73_FLIGHT, 7.3),
      HELLFIRE("x25ml", VehicleAcoustics.Kind.BLAST_ROCKET, 0.55, 0.65, Ah1zArmament.HELLFIRE, 7.0),
      SIDEWINDER("r73", VehicleAcoustics.Kind.BLAST_ROCKET, 0.65, 0.8, Ah1zArmament.SIDEWINDER, 7.0);

      public final String profile;
      public final VehicleAcoustics.Kind sound;
      public final double launch;
      public final double trail;
      public final Rocket flight;
      public final double kg;

      private Warhead(String profile, VehicleAcoustics.Kind sound, double launch, double trail, Rocket flight, double kg) {
         this.profile = profile;
         this.sound = sound;
         this.launch = launch;
         this.trail = trail;
         this.flight = flight;
         this.kg = kg;
      }

      public VehicleAcoustics.Kind sound(boolean ground) {
         return ground ? this.sound : VehicleAcoustics.Kind.BLAST_AIR;
      }

      public int burnTicks() {
         return this.flight == null ? 0 : (int)Math.round(this.flight.burn() * 20.0);
      }

      public boolean guided() {
         return this.flight != null && this.flight.guided();
      }

      public static WeaponFx.Warhead byId(int id) {
         return id >= 0 && id < values().length ? values()[id] : GENERIC;
      }
   }
}
