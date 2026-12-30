package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HitOutcome {
   public final List<HitOutcome.Step> steps = new ArrayList<>();
   public final List<HitOutcome.ComponentHit> components = new ArrayList<>();
   public double hullDamage;
   public boolean exited;
   public boolean stopped;
   public double residualMm;
   public String noDamageReason = "";
   public boolean penetratedAnything;

   void add(HitOutcome.Step var1) {
      this.steps.add(var1);
   }

   void add(HitOutcome.ComponentHit var1) {
      this.components.add(var1);
   }

   public HitOutcome.Step first() {
      return this.steps.isEmpty() ? null : this.steps.get(0);
   }

   public String describe() {
      StringBuilder var1 = new StringBuilder();
      int var2 = 0;

      for (HitOutcome.Step var4 : this.steps) {
         var1.append(++var2).append(") ").append(var4.surface.zone.russian());
         if (var4.surface.label != null && !var4.surface.label.isEmpty()) {
            var1.append(" [").append(var4.surface.label).append(']');
         }

         var1.append(": ").append(var4.outcome.reason);
         if (var4.hullDamage > 0.0) {
            var1.append(String.format(Locale.ROOT, "; корпус +%.1f", var4.hullDamage));
         }

         var1.append('\n');
      }

      for (HitOutcome.ComponentHit var6 : this.components) {
         var1.append("   узел ").append(var6.zone.russian()).append(var6.index >= 0 ? " #" + var6.index : "");
         if (var6.tireDamage > 0.0) {
            var1.append(String.format(Locale.ROOT, ": шина +%.1f, крепление +%.1f", var6.tireDamage, var6.mountDamage));
         } else {
            var1.append(String.format(Locale.ROOT, ": +%.1f", var6.damage));
         }

         var1.append('\n');
      }

      var1.append(String.format(Locale.ROOT, "итого корпус %.1f%s", this.hullDamage, this.exited ? "; снаряд прошёл насквозь" : ""));
      if (!this.noDamageReason.isEmpty()) {
         var1.append("; причина: ").append(this.noDamageReason);
      }

      return var1.toString();
   }

   public static final class ComponentHit {
      public final ZoneType zone;
      public final int index;
      public final double tireDamage;
      public final double mountDamage;
      public final double damage;
      public final boolean penetrated;

      ComponentHit(ZoneType var1, int var2, double var3, double var5, double var7, boolean var9) {
         this.zone = var1;
         this.index = var2;
         this.tireDamage = var3;
         this.mountDamage = var5;
         this.damage = var7;
         this.penetrated = var9;
      }
   }

   public static final class Step {
      public final Surface surface;
      public final PenetrationModel.Outcome outcome;
      public final double hullDamage;
      public final double integrityDamage;

      Step(Surface var1, PenetrationModel.Outcome var2, double var3, double var5) {
         this.surface = var1;
         this.outcome = var2;
         this.hullDamage = var3;
         this.integrityDamage = var5;
      }
   }
}
