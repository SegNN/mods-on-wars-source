package com.flpv.inbound.entity;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum FlightPhase {
   READY,
   IGNITION,
   BOOST,
   CLIMB,
   CRUISE,
   POP_UP,
   TERMINAL,
   DRILL,
   EGRESS,
   LOITER;

   private static final FlightPhase[] VALUES = values();

   public static FlightPhase byId(int var0) {
      return var0 >= 0 && var0 < VALUES.length ? VALUES[var0] : CRUISE;
   }

   public static FlightPhase byName(String var0) {
      for (FlightPhase var4 : VALUES) {
         if (var4.getSerializedName().equals(var0)) {
            return var4;
         }
      }

      return CRUISE;
   }

   public String getSerializedName() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public Component displayName() {
      return Component.translatable("inbound.phase." + this.getSerializedName());
   }

   public boolean boosterLit() {
      return this == IGNITION || this == BOOST;
   }

   public boolean onLauncher() {
      return this == READY || this == IGNITION;
   }

   public boolean launching() {
      return this.ordinal() <= BOOST.ordinal();
   }
}
