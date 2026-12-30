package com.flpv.inbound.grid;

import com.flpv.inbound.Inbound;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

public final class PowerGrid extends SavedData {
   private static final String NAME = "inbound_grid";
   private static final Codec<Map<Integer, Long>> PROGRESS_CODEC = Codec.unboundedMap(Codec.STRING.xmap(Integer::parseInt, String::valueOf), Codec.LONG);
   private final Map<Integer, Node> nodes = new LinkedHashMap<>();
   private final List<Outage> outages = new ArrayList<>();
   private final Map<Integer, Long> darkSwept = new LinkedHashMap<>();
   private final Map<Integer, Long> lightSwept = new LinkedHashMap<>();
   private int nextId = 1;

   public static PowerGrid get(ServerLevel var0) {
      return (PowerGrid)var0.getDataStorage().computeIfAbsent(PowerGrid::load, PowerGrid::new, "inbound_grid");
   }

   public Iterable<Node> nodes() {
      return Collections.unmodifiableCollection(this.nodes.values());
   }

   @Nullable
   public Node node(int var1) {
      return this.nodes.get(var1);
   }

   @Nullable
   public Node nodeAt(BlockPos var1) {
      for (Node var3 : this.nodes.values()) {
         if (var3.pos().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public Node addNode(BlockPos var1, double var2, boolean var4) {
      Node var5 = new Node(this.nextId++, var1.immutable(), var2, var4);
      this.nodes.put(var5.id(), var5);
      this.setDirty();
      return var5;
   }

   @Nullable
   public Node removeNode(int var1) {
      Node var2 = this.nodes.remove(var1);
      if (var2 != null) {
         this.setDirty();
      }

      return var2;
   }

   public Optional<Outage> downOutage(int var1, long var2) {
      return this.outages.stream().filter(var3 -> var3.node() == var1 && var2 < var3.restoreAt()).findFirst();
   }

   public List<Outage> outages() {
      return Collections.unmodifiableList(this.outages);
   }

   public Outage addOutage(double var1, double var3, double var5, long var7, double var9, long var11, int var13, int var14) {
      Outage var15 = new Outage(this.nextId++, var1, var3, var5, var7, var9, var11, var13, var14);
      this.outages.add(var15);
      this.setDirty();
      return var15;
   }

   public void replace(Outage var1) {
      for (int var2 = 0; var2 < this.outages.size(); var2++) {
         if (this.outages.get(var2).id() == var1.id()) {
            this.outages.set(var2, var1);
            this.lightSwept.remove(var1.id());
            this.setDirty();
            return;
         }
      }
   }

   public boolean dark(int var1, int var2, long var3) {
      if (this.outages.isEmpty()) {
         return false;
      } else {
         long var5 = Districts.of(var1, var2);

         for (Outage var8 : this.outages) {
            if (var8.dark(var5, var3)) {
               return true;
            }
         }

         return false;
      }
   }

   public boolean covered(int var1, int var2) {
      if (this.outages.isEmpty()) {
         return false;
      } else {
         long var3 = Districts.of(var1, var2);

         for (Outage var6 : this.outages) {
            if (var6.covers(var3)) {
               return true;
            }
         }

         return false;
      }
   }

   public void prune(long var1) {
      List<Outage> var3 = this.outages.stream().filter(var3x -> var3x.over(var1) && this.swept(var3x.id(), true) == Long.MAX_VALUE).toList();
      if (!var3.isEmpty()) {
         this.outages.removeAll(var3);
         var3.forEach(var1x -> {
            this.darkSwept.remove(var1x.id());
            this.lightSwept.remove(var1x.id());
         });
         this.setDirty();
      }
   }

   public long swept(int var1, boolean var2) {
      return (var2 ? this.lightSwept : this.darkSwept).getOrDefault(var1, Long.MIN_VALUE);
   }

   public void swept(int var1, boolean var2, long var3) {
      Long var5 = (var2 ? this.lightSwept : this.darkSwept).put(var1, var3);
      if (var5 == null || var5 != var3) {
         this.setDirty();
      }
   }

   private static PowerGrid load(CompoundTag var0) {
      PowerGrid var1 = new PowerGrid();
      var1.nextId = Math.max(1, var0.getInt("next_id"));
      Node.CODEC
         .listOf()
         .parse(NbtOps.INSTANCE, var0.get("nodes"))
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1x.forEach(var1xx -> var1.nodes.put(var1xx.id(), var1xx)));
      Outage.CODEC.listOf().parse(NbtOps.INSTANCE, var0.get("outages")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.outages::addAll);
      if (var0.contains("dark_swept")) {
         PROGRESS_CODEC.parse(NbtOps.INSTANCE, var0.get("dark_swept")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.darkSwept::putAll);
      }

      if (var0.contains("light_swept")) {
         PROGRESS_CODEC.parse(NbtOps.INSTANCE, var0.get("light_swept")).resultOrPartial(Inbound.LOG::error).ifPresent(var1.lightSwept::putAll);
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      var1.putInt("next_id", this.nextId);
      Node.CODEC
         .listOf()
         .encodeStart(NbtOps.INSTANCE, List.copyOf(this.nodes.values()))
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1.put("nodes", var1x));
      Outage.CODEC
         .listOf()
         .encodeStart(NbtOps.INSTANCE, this.outages)
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1.put("outages", var1x));
      PROGRESS_CODEC.encodeStart(NbtOps.INSTANCE, this.darkSwept).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("dark_swept", var1x));
      PROGRESS_CODEC.encodeStart(NbtOps.INSTANCE, this.lightSwept)
         .resultOrPartial(Inbound.LOG::error)
         .ifPresent(var1x -> var1.put("light_swept", var1x));
      return var1;
   }
}
