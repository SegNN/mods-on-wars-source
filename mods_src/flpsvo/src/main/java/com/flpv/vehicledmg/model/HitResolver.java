package com.flpv.vehicledmg.model;

import java.util.List;

public final class HitResolver {
   public static final double INTERNAL_SHARE = 0.5;
   public static final double EXIT_SHARE = 0.25;
   public static final double BLOCKED_COMPONENT_SHARE = 0.15;
   public static final double EXIT_MIN_MM = 1.0;

   private HitResolver() {
   }

   public static HitOutcome resolve(AmmoClass var0, AmmoSpec var1, double var2, double var4, double var6, ClassProfile var8, List<Surface> var9) {
      HitOutcome var10 = new HitOutcome();
      double var11 = var4;
      boolean var13 = false;
      boolean var14 = false;
      double var15 = var2 * var8.damageScale * var1.hullEffectiveness;
      var10.residualMm = var4;
      if (var9 != null && !var9.isEmpty()) {
         for (Surface var18 : var9) {
            PenetrationModel.Outcome var19 = PenetrationModel.cross(var0, var1, var11, var18);
            double var20 = 0.0;
            double var22 = 0.0;
            boolean var24 = var18.zone.isInternal();
            switch (var19.kind) {
               case PASSED:
                  var10.add(new HitOutcome.Step(var18, var19, 0.0, 0.0));
                  continue;
               case PENETRATED:
                  var22 = var2;
                  break;
               case PARTIAL:
                  var22 = var2 * 0.7;
                  break;
               case BLOCKED:
                  var22 = var2 * 0.4;
                  break;
               case RICOCHET:
                  var22 = var2 * 0.1;
            }

            boolean var25 = var19.kind == PenetrationModel.Kind.PENETRATED || var19.kind == PenetrationModel.Kind.PARTIAL;
            if (var25) {
               var10.penetratedAnything = true;
               var20 = var15 * var19.transmit;
               if (var24) {
                  var20 *= 0.5;
               } else if (var13) {
                  var20 *= 0.25;
               } else if (var1.minHullFraction > 0.0) {
                  double var26 = var1.minHullFraction * var6 * var8.ordnanceVulnerability * var18.hullFactor;
                  if (var19.kind == PenetrationModel.Kind.PARTIAL) {
                     var26 *= 0.35;
                  }

                  var20 = Math.max(var20, var26);
               }

               if (!var24) {
                  var13 = true;
               }
            } else if (var19.kind == PenetrationModel.Kind.BLOCKED && !var14) {
               var20 = var15 * var19.transmit;
            }

            if (var25 || var19.kind == PenetrationModel.Kind.BLOCKED && !var18.zone.isArmor() && var18.chip <= 0.0 && var18.zone.canDetach()) {
               double var29 = var25 ? 1.0 : 0.15;
               switch (var18.zone) {
                  case WHEEL:
                     var10.add(
                        new HitOutcome.ComponentHit(ZoneType.WHEEL, var18.index, var2 * var1.tireEffect * var29, var2 * var1.mountEffect * var29, 0.0, var25)
                     );
                     break;
                  case DOOR:
                     var10.add(new HitOutcome.ComponentHit(ZoneType.DOOR, var18.index, 0.0, 0.0, var2 * var1.doorEffect * var29, var25));
                     break;
                  case WEAPON:
                     var10.add(new HitOutcome.ComponentHit(ZoneType.WEAPON, var18.index, 0.0, 0.0, var2 * var1.weaponEffect * var29, var25));
                     break;
                  case ENGINE:
                     var10.add(
                        new HitOutcome.ComponentHit(
                           ZoneType.ENGINE, var18.index, 0.0, 0.0, var2 * var1.engineEffect * (var19.kind == PenetrationModel.Kind.PARTIAL ? 0.35 : 1.0), var25
                        )
                     );
                     break;
                  case INTERNAL:
                     var10.add(new HitOutcome.ComponentHit(ZoneType.INTERNAL, var18.index, 0.0, 0.0, var2, var25));
                     break;
                  case TURRET:
                     if (var25) {
                        var10.add(new HitOutcome.ComponentHit(ZoneType.WEAPON, var18.index, 0.0, 0.0, var2 * var1.weaponEffect, true));
                     }
               }
            }

            if (var19.kind == PenetrationModel.Kind.BLOCKED || var19.kind == PenetrationModel.Kind.RICOCHET) {
               var14 = true;
            }

            var10.hullDamage += var20;
            var10.add(new HitOutcome.Step(var18, var19, var20, var22));
            if (var19.stops()) {
               var10.stopped = true;
               var10.residualMm = 0.0;
               break;
            }

            var11 = var19.residualMm;
            var10.residualMm = var11;
         }

         if (!var10.stopped && var10.residualMm > 1.0 && var10.penetratedAnything) {
            var10.exited = true;
         }

         if (var10.hullDamage <= 0.0 && var10.components.isEmpty() || var10.stopped && !var10.penetratedAnything) {
            if (!var10.steps.isEmpty()) {
               HitOutcome.Step var28 = var10.steps.get(var10.steps.size() - 1);
               var10.noDamageReason = var28.outcome.reason;
            } else {
               var10.noDamageReason = "нечего повреждать на траектории";
            }
         }

         return var10;
      } else {
         var10.noDamageReason = "нет поражённых поверхностей на траектории";
         return var10;
      }
   }
}
