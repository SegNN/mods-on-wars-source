package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.ZoneType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HitReport {
   public double x;
   public double y;
   public double z;
   public String vehicle = "";
   public String vehicleClass = "";
   public String source = "";
   public String ammo = "";
   public AmmoClass ammoClass = AmmoClass.UNKNOWN;
   public double baseDamage;
   public HitReport.Result result = HitReport.Result.IGNORED;
   public String zone = "";
   public ZoneType zoneType;
   public double hullDamage;
   public double healthLeftPercent;
   public String stage = "";
   public final List<String> lines = new ArrayList<>();
   public String reason = "";

   public String headline() {
      return String.format(
         Locale.ROOT,
         "%s %s [%s] %s %.1f -> %s %s корпус %.1f (осталось %.0f%%, %s)",
         this.source,
         this.vehicle,
         this.vehicleClass,
         this.ammo,
         this.baseDamage,
         this.result,
         this.zone.isEmpty() ? "" : "(" + this.zone + ")",
         this.hullDamage,
         this.healthLeftPercent,
         this.stage
      );
   }

   public String full() {
      StringBuilder var1 = new StringBuilder(this.headline());

      for (String var3 : this.lines) {
         var1.append('\n').append("  ").append(var3);
      }

      if (!this.reason.isEmpty()) {
         var1.append("\n  причина: ").append(this.reason);
      }

      return var1.toString();
   }

   public static enum Result {
      PENETRATED,
      PARTIAL,
      BLOCKED,
      RICOCHET,
      PASSED,
      BLAST,
      LEGACY,
      DUPLICATE,
      IGNORED;
   }
}
