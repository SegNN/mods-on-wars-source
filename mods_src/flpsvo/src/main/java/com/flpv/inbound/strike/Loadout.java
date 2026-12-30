package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public record Loadout(WeaponType weapon, int count, int spread, TargetMode mode, String player, Loadout.Nuke nuke) {
   public static final int MAX_COUNT = 100;
   public static final int MAX_SPREAD = 500;
   public static final Loadout DEFAULT = new Loadout(WeaponType.MISSILE, 1, 0, TargetMode.LOOK, "", Loadout.Nuke.DEFAULT);
   public static final Codec<Loadout> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            WeaponType.CODEC.optionalFieldOf("weapon", DEFAULT.weapon).forGetter(Loadout::weapon),
            Codec.INT.optionalFieldOf("count", DEFAULT.count).forGetter(Loadout::count),
            Codec.INT.optionalFieldOf("spread", DEFAULT.spread).forGetter(Loadout::spread),
            TargetMode.CODEC.optionalFieldOf("mode", DEFAULT.mode).forGetter(Loadout::mode),
            Codec.STRING.optionalFieldOf("player", "").forGetter(Loadout::player),
            Loadout.Nuke.CODEC.optionalFieldOf("nuke", Loadout.Nuke.DEFAULT).forGetter(Loadout::nuke)
         )
         .apply(var0, Loadout::new)
   );
   public static final StreamCodec<ByteBuf, Loadout> STREAM_CODEC = StreamCodec.composite(
      WeaponType.STREAM_CODEC,
      Loadout::weapon,
      ByteBufCodecs.VAR_INT,
      Loadout::count,
      ByteBufCodecs.VAR_INT,
      Loadout::spread,
      TargetMode.STREAM_CODEC,
      Loadout::mode,
      ByteBufCodecs.stringUtf8(16),
      Loadout::player,
      Loadout.Nuke.STREAM_CODEC,
      Loadout::nuke,
      Loadout::new
   );

   public Loadout(WeaponType weapon, int count, int spread, TargetMode mode, String player, Loadout.Nuke nuke) {
      count = Mth.clamp(count, 1, 100);
      spread = Mth.clamp(spread, 0, 500);
      player = player == null ? "" : (player.length() > 16 ? player.substring(0, 16) : player);
      nuke = nuke == null ? Loadout.Nuke.DEFAULT : nuke;
      this.weapon = weapon;
      this.count = count;
      this.spread = spread;
      this.mode = mode;
      this.player = player;
      this.nuke = nuke;
   }

   public boolean nuclear() {
      return this.weapon.spec().warhead().always() || this.nuke.onCarrier() && carriesNuke(this.weapon);
   }

   public boolean heavyConventional() {
      return this.weapon == WeaponType.NUKE && this.nuke.highExplosiveTier() > 0;
   }

   public Component displayName() {
      return (Component)(this.heavyConventional() ? Component.translatable("inbound.pda.he_missile") : this.weapon.displayName());
   }

   public static boolean carriesNuke(WeaponType var0) {
      return var0.spec().warhead().optional();
   }

   public Loadout withWeapon(WeaponType var1) {
      WeaponSpec.Salvo var2 = var1.spec().salvo();
      return var2.count() > 1 && this.weapon != var1 && this.count == 1
         ? new Loadout(var1, var2.count(), Math.max(this.spread, var2.spread()), this.mode, this.player, this.nuke)
         : new Loadout(var1, this.count, this.spread, this.mode, this.player, this.nuke);
   }

   public Loadout withCount(int var1) {
      return new Loadout(this.weapon, var1, this.spread, this.mode, this.player, this.nuke);
   }

   public Loadout withSpread(int var1) {
      return new Loadout(this.weapon, this.count, var1, this.mode, this.player, this.nuke);
   }

   public Loadout withMode(TargetMode var1) {
      return new Loadout(this.weapon, this.count, this.spread, var1, this.player, this.nuke);
   }

   public Loadout withPlayer(String var1) {
      return new Loadout(this.weapon, this.count, this.spread, this.mode, var1, this.nuke);
   }

   public Loadout withNuke(Loadout.Nuke var1) {
      return new Loadout(this.weapon, this.count, this.spread, this.mode, this.player, var1);
   }

   public record Nuke(int yieldKt, boolean airBurst, boolean onCarrier, int highExplosiveTier, int flightClearance) {
      public static final int MAX_YIELD = 25;
      public static final int HE_MIN_KG = 1000;
      public static final int HE_MAX_KG = 10000;
      public static final int HE_STEP_KG = 250;
      public static final int MAX_FLIGHT_CLEARANCE = 120;
      private static final int[] HE_KG = new int[]{
         0,
         1000,
         2000,
         4000,
         1250,
         1500,
         1750,
         2250,
         2500,
         2750,
         3000,
         3250,
         3500,
         3750,
         4250,
         4500,
         4750,
         5000,
         5250,
         5500,
         5750,
         6000,
         6250,
         6500,
         6750,
         7000,
         7250,
         7500,
         7750,
         8000,
         8250,
         8500,
         8750,
         9000,
         9250,
         9500,
         9750,
         10000
      };
      public static final Loadout.Nuke DEFAULT = new Loadout.Nuke(15, false, false);
      public static final Codec<Loadout.Nuke> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.INT.optionalFieldOf("yield", DEFAULT.yieldKt).forGetter(Loadout.Nuke::yieldKt),
               Codec.BOOL.optionalFieldOf("air_burst", DEFAULT.airBurst).forGetter(Loadout.Nuke::airBurst),
               Codec.BOOL.optionalFieldOf("on_carrier", false).forGetter(Loadout.Nuke::onCarrier),
               Codec.INT.optionalFieldOf("he_tier", 0).forGetter(Loadout.Nuke::highExplosiveTier),
               Codec.INT.optionalFieldOf("flight_clearance", 0).forGetter(Loadout.Nuke::flightClearance)
            )
            .apply(var0, Loadout.Nuke::new)
      );
      public static final StreamCodec<ByteBuf, Loadout.Nuke> STREAM_CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         Loadout.Nuke::yieldKt,
         ByteBufCodecs.BOOL,
         Loadout.Nuke::airBurst,
         ByteBufCodecs.BOOL,
         Loadout.Nuke::onCarrier,
         ByteBufCodecs.VAR_INT,
         Loadout.Nuke::highExplosiveTier,
         ByteBufCodecs.VAR_INT,
         Loadout.Nuke::flightClearance,
         Loadout.Nuke::new
      );

      public Nuke(int yieldKt, boolean airBurst, boolean onCarrier, int highExplosiveTier, int flightClearance) {
         yieldKt = Mth.clamp(yieldKt, 1, 25);
         highExplosiveTier = Mth.clamp(highExplosiveTier, 0, HE_KG.length - 1);
         flightClearance = Mth.clamp(flightClearance, 0, 120);
         this.yieldKt = yieldKt;
         this.airBurst = airBurst;
         this.onCarrier = onCarrier;
         this.highExplosiveTier = highExplosiveTier;
         this.flightClearance = flightClearance;
      }

      public Nuke(int var1, boolean var2, boolean var3, int var4) {
         this(var1, var2, var3, var4, 0);
      }

      public Nuke(int var1, boolean var2, boolean var3) {
         this(var1, var2, var3, 0);
      }

      public Nuke(int var1, boolean var2) {
         this(var1, var2, false);
      }

      public Loadout.Nuke withOnCarrier(boolean var1) {
         return new Loadout.Nuke(this.yieldKt, this.airBurst, var1, this.highExplosiveTier, this.flightClearance);
      }

      public Loadout.Nuke withYield(int var1) {
         return new Loadout.Nuke(var1, this.airBurst, this.onCarrier, this.highExplosiveTier, this.flightClearance);
      }

      public Loadout.Nuke withAirBurst(boolean var1) {
         return new Loadout.Nuke(this.yieldKt, var1, this.onCarrier, this.highExplosiveTier, this.flightClearance);
      }

      public Loadout.Nuke withHighExplosiveTier(int var1) {
         return new Loadout.Nuke(this.yieldKt, this.airBurst, this.onCarrier, var1, this.flightClearance);
      }

      public Loadout.Nuke withFlightClearance(int var1) {
         return new Loadout.Nuke(this.yieldKt, this.airBurst, this.onCarrier, this.highExplosiveTier, var1);
      }

      public int highExplosiveKg() {
         return HE_KG[this.highExplosiveTier];
      }

      public Loadout.Nuke withHighExplosiveKg(int var1) {
         int var2 = Mth.clamp(Math.round(var1 / 250.0F) * 250, 1000, 10000);

         for (int var3 = 1; var3 < HE_KG.length; var3++) {
            if (HE_KG[var3] == var2) {
               return this.withHighExplosiveTier(var3);
            }
         }

         return this;
      }
   }
}
