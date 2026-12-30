package com.flpv.inbound.nuclear;

import com.flpv.inbound.Inbound;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class NuclearEvents extends SavedData {
   private static final String NAME = "inbound_nuclear";
   public static final long FORGET_AFTER = 168000L;
   private final List<Detonation> detonations = new ArrayList<>();
   private final List<Detonation> past = new ArrayList<>();
   private final List<NuclearEvents.ScheduledStrike> scheduled = new ArrayList<>();
   private final Map<Integer, Integer> craters = new LinkedHashMap<>();
   private static final Codec<Map<Integer, Integer>> CRATERS_CODEC = Codec.unboundedMap(Codec.STRING.xmap(Integer::parseInt, String::valueOf), Codec.INT);
   private int nextId = 1;
   private int lateFrom = 1;

   public static NuclearEvents get(ServerLevel var0) {
      return (NuclearEvents)var0.getDataStorage().computeIfAbsent(NuclearEvents::load, NuclearEvents::new, "inbound_nuclear");
   }

   public int nextId() {
      this.setDirty();
      return this.nextId++;
   }

   public int lastId() {
      int var1 = this.nextId - 1;

      for (Detonation var3 : this.detonations) {
         var1 = Math.max(var1, var3.id());
      }

      for (Detonation var5 : this.past) {
         var1 = Math.max(var1, var5.id());
      }

      return var1;
   }

   public int lateFrom() {
      return this.lateFrom;
   }

   public List<Detonation> detonations() {
      return this.detonations;
   }

   public List<Detonation> past() {
      return this.past;
   }

   public boolean isPast(int var1) {
      return this.past.stream().anyMatch(var1x -> var1x.id() == var1);
   }

   public List<NuclearEvents.ScheduledStrike> scheduled() {
      return this.scheduled;
   }

   public void add(Detonation var1) {
      this.detonations.add(var1);
      this.setDirty();
   }

   public void schedule(NuclearEvents.ScheduledStrike var1) {
      this.scheduled.add(var1);
      this.setDirty();
   }

   public void unschedule(NuclearEvents.ScheduledStrike var1) {
      if (this.scheduled.remove(var1)) {
         this.setDirty();
      }
   }

   public Map<Integer, Integer> craters() {
      return this.craters;
   }

   public void craterProgress(int var1, int var2, boolean var3) {
      Integer var4 = var3 ? this.craters.remove(var1) : this.craters.put(var1, var2);
      if (var4 == null || var4 != var2 || var3) {
         this.setDirty();
      }
   }

   public int clear() {
      int var1 = this.scheduled.size() + this.detonations.size();
      this.scheduled.clear();
      this.detonations.clear();
      this.past.clear();
      this.craters.clear();
      this.setDirty();
      return var1;
   }

   public void prune(long var1) {
      List var3 = this.detonations.stream().filter(var2 -> var1 - var2.gameTime() > 168000L).toList();
      if (!var3.isEmpty()) {
         this.detonations.removeAll(var3);
         this.past.addAll(var3);
         this.setDirty();
      }

      if (this.craters.keySet().removeIf(var1x -> this.detonations.stream().noneMatch(var1xx -> var1xx.id() == var1x))) {
         this.setDirty();
      }
   }

   private static NuclearEvents load(CompoundTag var0) {
      NuclearEvents var1 = new NuclearEvents();
      var1.nextId = Math.max(1, var0.getInt("next_id"));
      var1.lateFrom = var0.contains("late_from") ? var0.getInt("late_from") : var1.nextId;
      Detonation.CODEC.listOf().parse(NbtOps.INSTANCE, var0.get("detonations")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.detonations::addAll);
      if (var0.contains("past")) {
         Detonation.CODEC.listOf().parse(NbtOps.INSTANCE, var0.get("past")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.past::addAll);
      }

      NuclearEvents.ScheduledStrike.CODEC
         .listOf()
         .parse(NbtOps.INSTANCE, var0.get("scheduled"))
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1.scheduled::addAll);
      if (var0.contains("craters")) {
         CRATERS_CODEC.parse(NbtOps.INSTANCE, var0.get("craters")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.craters::putAll);
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      var1.putInt("next_id", this.nextId);
      var1.putInt("late_from", this.lateFrom);
      Detonation.CODEC
         .listOf()
         .encodeStart(NbtOps.INSTANCE, this.detonations)
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1.put("detonations", var1x));
      Detonation.CODEC.listOf().encodeStart(NbtOps.INSTANCE, this.past).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("past", var1x));
      NuclearEvents.ScheduledStrike.CODEC
         .listOf()
         .encodeStart(NbtOps.INSTANCE, this.scheduled)
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1.put("scheduled", var1x));
      CRATERS_CODEC.encodeStart(NbtOps.INSTANCE, this.craters).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("craters", var1x));
      return var1;
   }

   public record ScheduledStrike(
      int id,
      Vec3 target,
      double yieldKt,
      boolean airBurst,
      long launchTime,
      long detonateTime,
      Vec3 launchPos,
      Optional<UUID> owner,
      boolean surface,
      int highExplosiveKg
   ) {
      public static final Codec<NuclearEvents.ScheduledStrike> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.INT.fieldOf("id").forGetter(NuclearEvents.ScheduledStrike::id),
               Vec3.CODEC.fieldOf("target").forGetter(NuclearEvents.ScheduledStrike::target),
               Codec.DOUBLE.fieldOf("yield").xmap(var0x -> Math.min(var0x, 25.0), var0x -> var0x).forGetter(NuclearEvents.ScheduledStrike::yieldKt),
               Codec.BOOL.fieldOf("air_burst").forGetter(NuclearEvents.ScheduledStrike::airBurst),
               Codec.LONG.fieldOf("launch_time").forGetter(NuclearEvents.ScheduledStrike::launchTime),
               Codec.LONG.fieldOf("detonate_time").forGetter(NuclearEvents.ScheduledStrike::detonateTime),
               Vec3.CODEC.fieldOf("launch_pos").forGetter(NuclearEvents.ScheduledStrike::launchPos),
               UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(NuclearEvents.ScheduledStrike::owner),
               Codec.BOOL.optionalFieldOf("surface", false).forGetter(NuclearEvents.ScheduledStrike::surface),
               Codec.intRange(0, 10000).optionalFieldOf("he_kg", 0).forGetter(NuclearEvents.ScheduledStrike::highExplosiveKg)
            )
            .apply(var0, NuclearEvents.ScheduledStrike::new)
      );

      public ScheduledStrike(int var1, Vec3 var2, double var3, boolean var5, long var6, long var8, Vec3 var10, Optional<UUID> var11, boolean var12) {
         this(var1, var2, var3, var5, var6, var8, var10, var11, var12, 0);
      }
   }
}
