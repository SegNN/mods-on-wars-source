package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class ModelOverride {
   public String vehicleClass;
   public Double damageScale;
   public Double ordnanceVulnerability;
   public Double blastFactor;
   public Map<ZoneType, ModelOverride.ZoneOverride> zones;
   public Map<Integer, ModelOverride.GroupOverride> groups;
   public ModelOverride.StageOverride stage;
   public ModelOverride.ExplosionOverride explosion;
   public ModelOverride.AttachmentOverride wheelMount;
   public ModelOverride.AttachmentOverride door;
   public ModelOverride.AttachmentOverride weapon;
   public Double tireHealth;
   public ModelOverride.EngineOverride engine;
   public ModelOverride.GlassOverride glass;
   public Boolean panelAsArmor;

   public ClassProfile apply(ClassProfile var1) {
      ClassProfile var2 = var1.copy();
      if (this.damageScale != null) {
         var2.damageScale = this.damageScale;
      }

      if (this.ordnanceVulnerability != null) {
         var2.ordnanceVulnerability = this.ordnanceVulnerability;
      }

      if (this.blastFactor != null) {
         var2.blastFactor = this.blastFactor;
      }

      if (this.zones != null) {
         for (Entry var4 : this.zones.entrySet()) {
            if (var4.getKey() != null && var4.getValue() != null) {
               ZoneSpec var5 = var2.zones.get(var4.getKey());
               if (var5 == null) {
                  var5 = new ZoneSpec();
                  var2.zones.put((ZoneType)var4.getKey(), var5);
               }

               ((ModelOverride.ZoneOverride)var4.getValue()).applyTo(var5);
            }
         }
      }

      if (this.stage != null) {
         this.stage.applyTo(var2.stage);
      }

      if (this.explosion != null) {
         this.explosion.applyTo(var2.explosion);
      }

      if (this.wheelMount != null) {
         this.wheelMount.applyTo(var2.wheelMount);
      }

      if (this.door != null) {
         this.door.applyTo(var2.door);
      }

      if (this.weapon != null) {
         this.weapon.applyTo(var2.weapon);
      }

      if (this.tireHealth != null) {
         var2.tire.health = this.tireHealth;
      }

      if (this.engine != null) {
         this.engine.applyTo(var2.engine);
      }

      if (this.glass != null) {
         this.glass.applyTo(var2.glass);
      }

      if (this.panelAsArmor != null) {
         var2.panelAsArmor = this.panelAsArmor;
      }

      return var2;
   }

   public Map<Integer, ModelOverride.GroupOverride> groupsOrEmpty() {
      return (Map<Integer, ModelOverride.GroupOverride>)(this.groups != null ? this.groups : new LinkedHashMap<>());
   }

   public static final class AttachmentOverride {
      public Double health;
      public Double scale;
      public Double minDamage;
      public Double microFactor;
      public Double detachFraction;
      public Double functionLossFraction;
      public Double maxHitFraction;

      void applyTo(AttachmentSpec var1) {
         if (this.health != null) {
            var1.health = this.health;
         }

         if (this.scale != null) {
            var1.scale = this.scale;
         }

         if (this.minDamage != null) {
            var1.minDamage = this.minDamage;
         }

         if (this.microFactor != null) {
            var1.microFactor = this.microFactor;
         }

         if (this.detachFraction != null) {
            var1.detachFraction = this.detachFraction;
         }

         if (this.functionLossFraction != null) {
            var1.functionLossFraction = this.functionLossFraction;
         }

         if (this.maxHitFraction != null) {
            var1.maxHitFraction = this.maxHitFraction;
         }
      }
   }

   public static final class EngineOverride {
      public Double fullPowerAbove;
      public Double minPower;
      public Double stallBelow;

      void applyTo(EngineSpec var1) {
         if (this.fullPowerAbove != null) {
            var1.fullPowerAbove = this.fullPowerAbove;
         }

         if (this.minPower != null) {
            var1.minPower = this.minPower;
         }

         if (this.stallBelow != null) {
            var1.stallBelow = this.stallBelow;
         }
      }
   }

   public static final class ExplosionOverride {
      public Boolean enabled;
      public Double power;
      public Boolean fire;
      public Boolean breakBlocks;
      public Double riderDamage;
      public Double chainDamageCap;
      public Double vehicleFactor;

      void applyTo(ExplosionSpec var1) {
         if (this.enabled != null) {
            var1.enabled = this.enabled;
         }

         if (this.power != null) {
            var1.power = this.power;
         }

         if (this.fire != null) {
            var1.fire = this.fire;
         }

         if (this.breakBlocks != null) {
            var1.breakBlocks = this.breakBlocks;
         }

         if (this.riderDamage != null) {
            var1.riderDamage = this.riderDamage;
         }

         if (this.chainDamageCap != null) {
            var1.chainDamageCap = this.chainDamageCap;
         }

         if (this.vehicleFactor != null) {
            var1.vehicleFactor = this.vehicleFactor;
         }
      }
   }

   public static final class GlassOverride {
      public Boolean heuristic;
      public Double minHeight;
      public Double maxHeight;
      public Double zFrom;
      public List<GlassSpec.Region> regions;

      void applyTo(GlassSpec var1) {
         if (this.heuristic != null) {
            var1.heuristic = this.heuristic;
         }

         if (this.minHeight != null) {
            var1.minHeight = this.minHeight;
         }

         if (this.maxHeight != null) {
            var1.maxHeight = this.maxHeight;
         }

         if (this.zFrom != null) {
            var1.zFrom = this.zFrom;
         }

         if (this.regions != null) {
            var1.regions = new ArrayList<>(this.regions);
         }
      }
   }

   public static final class GroupOverride {
      public ZoneType zone;
      public MaterialType material;
      public Double thicknessMm;
      public Double hullFactor;
      public Double chip;
      public Double strength;

      public ModelOverride.ZoneOverride asZoneOverride() {
         ModelOverride.ZoneOverride var1 = new ModelOverride.ZoneOverride();
         var1.material = this.material;
         var1.thicknessMm = this.thicknessMm;
         var1.hullFactor = this.hullFactor;
         var1.chip = this.chip;
         var1.strength = this.strength;
         return var1;
      }
   }

   public static final class StageOverride {
      public Double damagedBelow;
      public Double criticalBelow;
      public Double fireBelow;
      public Double damagedPower;
      public Double criticalPower;

      void applyTo(StageSpec var1) {
         if (this.damagedBelow != null) {
            var1.damagedBelow = this.damagedBelow;
         }

         if (this.criticalBelow != null) {
            var1.criticalBelow = this.criticalBelow;
         }

         if (this.fireBelow != null) {
            var1.fireBelow = this.fireBelow;
         }

         if (this.damagedPower != null) {
            var1.damagedPower = this.damagedPower;
         }

         if (this.criticalPower != null) {
            var1.criticalPower = this.criticalPower;
         }
      }
   }

   public static final class ZoneOverride {
      public MaterialType material;
      public Double thicknessMm;
      public Double hullFactor;
      public Double chip;
      public Double strength;

      public void applyTo(ZoneSpec var1) {
         if (this.material != null) {
            var1.material = this.material;
         }

         if (this.thicknessMm != null) {
            var1.thicknessMm = this.thicknessMm;
         }

         if (this.hullFactor != null) {
            var1.hullFactor = this.hullFactor;
         }

         if (this.chip != null) {
            var1.chip = this.chip;
         }

         if (this.strength != null) {
            var1.strength = this.strength;
         }
      }
   }
}
