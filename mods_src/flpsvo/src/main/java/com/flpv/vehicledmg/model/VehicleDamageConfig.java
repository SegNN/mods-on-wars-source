package com.flpv.vehicledmg.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class VehicleDamageConfig {
   public int version = 1;
   public boolean enabled = true;
   public VehicleDamageConfig.Wreck wreck = new VehicleDamageConfig.Wreck();
   public VehicleDamageConfig.Tuning tuning = new VehicleDamageConfig.Tuning();
   public VehicleDamageConfig.Effects effects = new VehicleDamageConfig.Effects();
   public VehicleDamageConfig.Blocks blocks = new VehicleDamageConfig.Blocks();
   public VehicleDamageConfig.Sound sound = new VehicleDamageConfig.Sound();
   public Map<AmmoClass, AmmoSpec> ammo = AmmoSpec.defaults();
   public List<VehicleDamageConfig.AmmoRule> taczAmmoRules = defaultRules();
   public Map<VehicleClass, ClassProfile> classes = DefaultProfiles.create();
   public Map<String, ModelOverride> models = new LinkedHashMap<>();
   private transient Map<String, ClassProfile> mergedCache = new HashMap<>();

   public static List<VehicleDamageConfig.AmmoRule> defaultRules() {
      ArrayList var0 = new ArrayList();
      var0.add(new VehicleDamageConfig.AmmoRule("(rpg|rocket|panzerfaust|at4|pg-?7|law\\b)", AmmoClass.ROCKET_HEAT));
      var0.add(new VehicleDamageConfig.AmmoRule("(javelin|atgm|kornet|konkurs|fagot|missile|spike|tow\\b|metis)", AmmoClass.ATGM_HEAT));
      var0.add(new VehicleDamageConfig.AmmoRule("(105mm|115mm|120mm|125mm|apfsds|sabot)", AmmoClass.CANNON_AP));
      var0.add(new VehicleDamageConfig.AmmoRule("(122mm|152mm|155mm|he_?shell|howitzer)", AmmoClass.CANNON_HE));
      var0.add(new VehicleDamageConfig.AmmoRule("(25mm|30mm|35mm|20mm|autocannon)", AmmoClass.AUTOCANNON));
      var0.add(new VehicleDamageConfig.AmmoRule("(40mm|grenade|m79|gp-?25|gl\\b)", AmmoClass.GRENADE));
      var0.add(new VehicleDamageConfig.AmmoRule("((^|[^0-9])(338|416)|50bmg|127x|145x|12\\.7|14\\.5|50_bmg|barrett)", AmmoClass.HEAVY_MG));
      var0.add(
         new VehicleDamageConfig.AmmoRule("(545x39|556x45|762x39|300blk|223|762x51|762x54|68x51|30_06|308|792x57|300winmag|75fk|45_70|762x25)", AmmoClass.RIFLE)
      );
      var0.add(new VehicleDamageConfig.AmmoRule("(9mm|45acp|46x30|57x28|22wmr|357mag|50ae|500mag|40sw|380|12g|nails|9x\\d+)", AmmoClass.SMALL_ARMS));
      return var0;
   }

   public void normalize() {
      if (this.wreck == null) {
         this.wreck = new VehicleDamageConfig.Wreck();
      }

      if (this.tuning == null) {
         this.tuning = new VehicleDamageConfig.Tuning();
      }

      if (this.effects == null) {
         this.effects = new VehicleDamageConfig.Effects();
      }

      if (this.blocks == null) {
         this.blocks = new VehicleDamageConfig.Blocks();
      }

      if (this.sound == null) {
         this.sound = new VehicleDamageConfig.Sound();
      }

      if (this.models == null) {
         this.models = new LinkedHashMap<>();
      }

      if (this.taczAmmoRules == null || this.taczAmmoRules.isEmpty()) {
         this.taczAmmoRules = defaultRules();
      }

      Map<AmmoClass, AmmoSpec> var1 = AmmoSpec.defaults();
      EnumMap<AmmoClass, AmmoSpec> var2 = new EnumMap<>(AmmoClass.class);
      if (this.ammo != null) {
         var2.putAll(this.ammo);
      }

      for (Entry var4 : var1.entrySet()) {
         var2.putIfAbsent((AmmoClass)var4.getKey(), (AmmoSpec)var4.getValue());
      }

      this.ammo = var2;
      Map<VehicleClass, ClassProfile> var10 = DefaultProfiles.create();
      EnumMap<VehicleClass, ClassProfile> var11 = new EnumMap<>(VehicleClass.class);
      if (this.classes != null) {
         var11.putAll(this.classes);
      }

      for (Entry var6 : var10.entrySet()) {
         ClassProfile var7 = (ClassProfile)var11.get(var6.getKey());
         if (var7 == null) {
            var11.put((VehicleClass)var6.getKey(), (ClassProfile)var6.getValue());
         } else {
            if (var7.zones == null) {
               var7.zones = new EnumMap<>(ZoneType.class);
            }

            for (Entry var9 : ((ClassProfile)var6.getValue()).zones.entrySet()) {
               var7.zones.putIfAbsent((ZoneType)var9.getKey(), (ZoneSpec)var9.getValue());
            }

            if (var7.tire == null) {
               var7.tire = ((ClassProfile)var6.getValue()).tire;
            }

            if (var7.wheelMount == null) {
               var7.wheelMount = ((ClassProfile)var6.getValue()).wheelMount;
            }

            if (var7.door == null) {
               var7.door = ((ClassProfile)var6.getValue()).door;
            }

            if (var7.weapon == null) {
               var7.weapon = ((ClassProfile)var6.getValue()).weapon;
            }

            if (var7.engine == null) {
               var7.engine = ((ClassProfile)var6.getValue()).engine;
            }

            if (var7.stage == null) {
               var7.stage = ((ClassProfile)var6.getValue()).stage;
            }

            if (var7.explosion == null) {
               var7.explosion = ((ClassProfile)var6.getValue()).explosion;
            }

            if (var7.glass == null) {
               var7.glass = ((ClassProfile)var6.getValue()).glass;
            }
         }
      }

      this.classes = var11;
      this.mergedCache = new HashMap<>();
   }

   public AmmoSpec ammo(AmmoClass var1) {
      AmmoSpec var2 = this.ammo.get(var1);
      return var2 != null ? var2 : this.ammo.get(AmmoClass.UNKNOWN);
   }

   public ModelOverride override(String var1, String var2) {
      if (this.models != null && !this.models.isEmpty()) {
         String var3 = (var1 == null ? "" : var1) + ":" + (var2 == null ? "" : var2);
         ModelOverride var4 = this.models.get(var3);
         if (var4 == null) {
            var4 = this.models.get((var1 == null ? "" : var1) + ":*");
         }

         return var4;
      } else {
         return null;
      }
   }

   public VehicleClass classFor(String var1, String var2, VehicleClass var3) {
      ModelOverride var4 = this.override(var1, var2);
      return var4 != null && var4.vehicleClass != null ? VehicleClass.parse(var4.vehicleClass, var3) : var3;
   }

   public ClassProfile profileFor(String var1, String var2, VehicleClass var3) {
      VehicleClass var4 = this.classFor(var1, var2, var3);
      String var5 = var4.name() + "|" + var1 + ":" + var2;
      ClassProfile var6 = this.mergedCache.get(var5);
      if (var6 == null) {
         ClassProfile var7 = this.classes.get(var4);
         if (var7 == null) {
            var7 = DefaultProfiles.create().get(var4);
         }

         ModelOverride var8 = this.override(var1, var2);
         var6 = var8 != null ? var8.apply(var7) : var7;
         this.mergedCache.put(var5, var6);
      }

      return var6;
   }

   public AmmoClass matchRule(String var1, String var2) {
      AmmoClass var3 = this.matchRule(var1);
      return var3 != null ? var3 : this.matchRule(var2);
   }

   private AmmoClass matchRule(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         String var2 = var1.toLowerCase(Locale.ROOT);

         for (VehicleDamageConfig.AmmoRule var4 : this.taczAmmoRules) {
            if (var4 != null && var4.matches(var2)) {
               return var4.ammoClass;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public AmmoClass classifyTacz(String var1, String var2, double var3, boolean var5, double var6) {
      AmmoClass var8 = this.matchRule(var1, var2);
      if (!var5) {
         if (var8 != null) {
            return var8;
         } else if (var3 >= 40.0) {
            return AmmoClass.HEAVY_MG;
         } else if (var3 >= 12.0) {
            return AmmoClass.RIFLE;
         } else {
            return var3 >= 7.0 ? AmmoClass.RIFLE : AmmoClass.SMALL_ARMS;
         }
      } else if (var8 != AmmoClass.ROCKET_HEAT && var8 != AmmoClass.ATGM_HEAT && var8 != AmmoClass.CANNON_HE && var8 != AmmoClass.GRENADE) {
         return !(var6 >= 5.0) && !(var3 >= 80.0) ? AmmoClass.GRENADE : AmmoClass.ROCKET_HEAT;
      } else {
         return var8;
      }
   }

   public long wreckLifetimeMs() {
      return Math.max(1, this.wreck.lifetimeSeconds) * 1000L;
   }

   public static final class AmmoRule {
      public String pattern;
      public AmmoClass ammoClass = AmmoClass.RIFLE;
      public transient Pattern compiled;

      public AmmoRule() {
      }

      public AmmoRule(String var1, AmmoClass var2) {
         this.pattern = var1;
         this.ammoClass = var2;
      }

      boolean matches(String var1) {
         if (this.compiled == null) {
            try {
               this.compiled = Pattern.compile(this.pattern == null ? "$^" : this.pattern);
            } catch (PatternSyntaxException var3) {
               this.compiled = Pattern.compile("$^");
            }
         }

         return this.compiled.matcher(var1).find();
      }
   }

   public static final class Blocks {
      public boolean vehicleBlastsBreakBlocks = false;
      public double nearVehicleMargin = 2.5;
      public int sameDestructionMs = 3000;
   }

   public static final class Effects {
      public double smokePerTickAtFull = 1.5;
      public int smokeGlobalPerTick = 20;
      public double smokeMaxDistance = 80.0;
      public int hitParticlesPerSecond = 60;
      public double debugRange = 128.0;
   }

   public static final class Sound {
      public boolean enabled = true;
      public double maxDistance = 128.0;
      public double volume = 1.0;
      public double distantFrom = 40.0;
      public double closedCabFactor = 0.45;
      public boolean hitSounds = true;
      public int sameEventTicks = 40;
      public double sameEventBlocks = 14.0;
   }

   public static final class Tuning {
      public boolean dedupeBullets = true;
      public boolean dedupeBlasts = true;
      public double ivBulletMaxMultiplier = 4.0;
      public double crashScale = 1.0;
      public double fireScale = 1.0;
      public boolean scriptedBlastsBypassModel = true;
      public boolean crashLeavesWreck = true;
   }

   public static final class Wreck {
      public int lifetimeSeconds = 900;
      public int fireSeconds = 45;
   }
}
