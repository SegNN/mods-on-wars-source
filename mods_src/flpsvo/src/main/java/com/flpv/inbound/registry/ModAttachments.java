package com.flpv.inbound.registry;

import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.VoxyLods;
import com.flpv.inbound.defense.DefenseWorld;
import com.flpv.inbound.grid.BlackoutWorld;
import com.flpv.inbound.grid.Blackouts;
import com.flpv.inbound.nuclear.flash.FlashMarks;
import com.flpv.inbound.nuclear.flash.FlashSync;
import com.flpv.inbound.nuclear.radiation.RadiationDose;
import com.flpv.inbound.nuclear.radiation.RetinaScars;
import com.flpv.inbound.nuclear.world.FarLods;
import com.flpv.inbound.nuclear.world.NuclearWorld;
import com.flpv.inbound.nuclear.world.NukeSeen;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.strike.ArrivalTickets;
import com.flpv.inbound.strike.CameraLink;
import com.flpv.inbound.strike.PickHints;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.target.Sightings;
import com.flpv.inbound.util.TerrainSurvey;
import com.flpv.inbound.warhead.CraterFalls;
import com.flpv.inbound.warhead.FuelFires;
import com.flpv.inbound.warhead.SurfaceDamage;
import com.flpv.inbound.work.ImpactTiming;
import com.flpv.inbound.work.WorkScheduler;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public final class ModAttachments {
   private static final Map<Object, Map<ModAttachments.Token<?>, Object>> VALUES = Collections.synchronizedMap(new WeakHashMap<>());
   public static final ModAttachments.Token<RadiationDose> RADIATION = saved("radiation", () -> RadiationDose.NONE);
   public static final ModAttachments.Token<NukeSeen> NUKE_SEEN = saved("nuke_seen", () -> NukeSeen.NONE);
   public static final ModAttachments.Token<RetinaScars> RETINA = saved("retina", () -> RetinaScars.NONE);
   public static final ModAttachments.Token<Integer> CHUNK_SCAR = saved("chunk_scar", () -> 0);
   public static final ModAttachments.Token<List<SurfaceDamage.Mark>> SURFACE_DAMAGE = saved("surface_damage", List::of);
   public static final ModAttachments.Token<SurfaceDamage.Displays> SURFACE_DISPLAYS = token("surface_displays", SurfaceDamage.Displays::new);
   public static final ModAttachments.Token<Integer> FLASH_LAYER = saved("flash_layer", () -> 0);
   public static final ModAttachments.Token<FlashMarks> FLASH_MARKS = saved("flash_marks", () -> FlashMarks.EMPTY);
   public static final ModAttachments.Token<FlashSync.Pending> FLASH_PENDING = token("flash_pending", FlashSync.Pending::new);
   public static final ModAttachments.Token<Boolean> GRID_DARK = token("grid_dark", () -> false);
   public static final ModAttachments.Token<BlackoutWorld> BLACKOUT_WORLD = token("blackout_world", BlackoutWorld::new);
   public static final ModAttachments.Token<WorkClock> GRID_CLOCK = token("grid_clock", Blackouts::newClock);
   public static final ModAttachments.Token<WorkClock> IMPACT_CLOCK = token("impact_clock", WorkScheduler::newImpactClock);
   public static final ModAttachments.Token<ImpactTiming> IMPACT_TIMING = token("impact_timing", ImpactTiming::new);
   public static final ModAttachments.Token<StrikeWorld> STRIKE_WORLD = token("strike_world", StrikeWorld::new);
   public static final ModAttachments.Token<FarLods> FAR_LODS = token("far_lods", FarLods::new);
   public static final ModAttachments.Token<DhUpdates> DH_UPDATES = token("dh_updates", DhUpdates::new);
   public static final ModAttachments.Token<VoxyLods> VOXY_LODS = token("voxy_lods", VoxyLods::new);
   public static final ModAttachments.Token<TerrainSurvey> TERRAIN_SURVEY = token("terrain_survey", TerrainSurvey::new);
   public static final ModAttachments.Token<CraterFalls> CRATER_FALLS = token("crater_falls", CraterFalls::new);
   public static final ModAttachments.Token<FuelFires> FUEL_FIRES = saved("fuel_fires", FuelFires::new);
   public static final ModAttachments.Token<NuclearWorld> NUCLEAR_WORLD = token("nuclear_world", NuclearWorld::new);
   public static final ModAttachments.Token<WorkClock> NUCLEAR_CLOCK = token("nuclear_clock", WorkClock::new);
   public static final ModAttachments.Token<Long> LAST_FIRE = token("last_fire", () -> 0L);
   public static final ModAttachments.Token<Long> LAST_RETARGET = token("last_retarget", () -> 0L);
   public static final ModAttachments.Token<Optional<CameraLink>> CAMERA_LINK = token("camera_link", Optional::empty);
   public static final ModAttachments.Token<Long> LAST_MAP_PLAYERS = token("last_map_players", () -> 0L);
   public static final ModAttachments.Token<Boolean> FLIGHTS_SHOWN = token("flights_shown", () -> false);
   public static final ModAttachments.Token<PickHints.Slot> PICK_HINT = token("pick_hint", PickHints.Slot::new);
   public static final ModAttachments.Token<ArrivalTickets.Slot> ARRIVAL = token("arrival", ArrivalTickets.Slot::new);
   public static final ModAttachments.Token<Sightings> SIGHTINGS = token("sightings", Sightings::new);
   public static final ModAttachments.Token<DefenseWorld> DEFENSE_WORLD = token("defense_world", DefenseWorld::new);

   private static <T> ModAttachments.Token<T> token(String var0, Supplier<T> var1) {
      return new ModAttachments.Token<>(var0, var1, false);
   }

   private static <T> ModAttachments.Token<T> saved(String var0, Supplier<T> var1) {
      return new ModAttachments.Token<>(var0, var1, true);
   }

   public static <T> T get(Object var0, ModAttachments.Token<T> var1) {
      return (T)VALUES.computeIfAbsent(var0, var0x -> new HashMap<>()).computeIfAbsent(var1, var1x -> var1.factory.get());
   }

   public static boolean has(Object var0, ModAttachments.Token<?> var1) {
      Map var2 = VALUES.get(var0);
      return var2 != null && var2.containsKey(var1);
   }

   public static <T> Optional<T> existing(Object var0, ModAttachments.Token<T> var1) {
      return has(var0, var1) ? Optional.of(get(var0, var1)) : Optional.empty();
   }

   public static <T> T existingOrNull(Object var0, ModAttachments.Token<T> var1) {
      return has(var0, var1) ? get(var0, var1) : null;
   }

   public static <T> void set(Object var0, ModAttachments.Token<T> var1, T var2) {
      VALUES.computeIfAbsent(var0, var0x -> new HashMap<>()).put(var1, var2);
   }

   public static void remove(Object var0, ModAttachments.Token<?> var1) {
      Map var2 = VALUES.get(var0);
      if (var2 != null) {
         var2.remove(var1);
      }
   }

   static Map<ModAttachments.Token<?>, Object> values(Object var0) {
      return VALUES.computeIfAbsent(var0, var0x -> new HashMap<>());
   }

   public static void clear() {
      VALUES.clear();
   }

   private ModAttachments() {
   }

   public static final class Token<T> implements Supplier<ModAttachments.Token<T>> {
      final String name;
      final Supplier<T> factory;
      final boolean persistent;

      Token(String var1, Supplier<T> var2, boolean var3) {
         this.name = var1;
         this.factory = var2;
         this.persistent = var3;
      }

      public ModAttachments.Token<T> get() {
         return this;
      }
   }
}
