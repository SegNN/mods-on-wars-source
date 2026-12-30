package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.List;

public final class HitSoundPlan {
   public static final String SHIELD_BLOCK = "item.shield.block";
   public static final String ANVIL_LAND = "block.anvil.land";
   public static final String CHAIN_HIT = "block.chain.hit";
   public static final String GLASS_BREAK = "block.glass.break";
   public static final String IRON_CRUNCH = "entity.iron_golem.damage";

   private HitSoundPlan() {
   }

   public static int weight(AmmoClass var0) {
      if (var0 == null) {
         return 0;
      } else {
         switch (var0) {
            case HEAVY_MG:
            case AUTOCANNON:
            case GRENADE:
            case BLAST:
               return 1;
            case CANNON_AP:
            case CANNON_HE:
            case ATGM_HEAT:
            case ROCKET_HEAT:
               return 2;
            default:
               return 0;
         }
      }
   }

   public static List<HitSoundPlan.Sound> plan(HitSoundPlan.Kind var0, AmmoClass var1, double var2) {
      ArrayList var4 = new ArrayList();
      double var5 = (var2 - 0.5) * 0.2;
      int var7 = weight(var1);
      switch (var0) {
         case BLOCKED:
            if (var7 == 0) {
               var4.add(new HitSoundPlan.Sound("item.shield.block", 0.3, 1.55 + var5));
               var4.add(new HitSoundPlan.Sound("block.chain.hit", 0.35, 1.4 + var5));
            } else if (var7 == 1) {
               var4.add(new HitSoundPlan.Sound("item.shield.block", 0.55, 0.95 + var5));
               var4.add(new HitSoundPlan.Sound("block.anvil.land", 0.45, 1.25 + var5));
            } else {
               var4.add(new HitSoundPlan.Sound("block.anvil.land", 0.7, 0.85 + var5 * 0.5));
               var4.add(new HitSoundPlan.Sound("item.shield.block", 0.6, 0.7));
            }
            break;
         case RICOCHET:
            var4.add(new HitSoundPlan.Sound("item.shield.block", 0.25, 1.85 + var5 * 0.5));
            var4.add(new HitSoundPlan.Sound("block.anvil.land", 0.2, 2.0));
            break;
         case GLASS:
            var4.add(new HitSoundPlan.Sound("block.glass.break", 0.35, 1.4 + var5));
            break;
         default:
            var4.add(new HitSoundPlan.Sound("entity.iron_golem.damage", 0.35, 1.5 + var5));
      }

      return var4;
   }

   public static enum Kind {
      BLOCKED,
      RICOCHET,
      PENETRATED,
      GLASS;
   }

   public static final class Sound {
      public final String event;
      public final float volume;
      public final float pitch;

      Sound(String var1, double var2, double var4) {
         this.event = var1;
         this.volume = (float)var2;
         this.pitch = (float)Math.max(0.5, Math.min(2.0, var4));
      }

      @Override
      public String toString() {
         return this.event + " v=" + this.volume + " p=" + this.pitch;
      }
   }
}
