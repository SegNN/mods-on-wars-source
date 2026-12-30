package com.flpv.inbound.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

public final class DiskStatus {
   private static final ResourceLocation FULL = new ResourceLocation("full");
   private static final Set<ResourceLocation> FINISHED = Set.of(
      new ResourceLocation("light"), new ResourceLocation("spawn"), new ResourceLocation("heightmaps"), FULL
   );

   private DiskStatus() {
   }

   public static DiskStatus.State of(@Nullable CompoundTag var0) {
      if (var0 == null) {
         return DiskStatus.State.PARTIAL;
      } else if (var0.contains("below_zero_retrogen", 10)) {
         return finished(var0.getCompound("below_zero_retrogen").getString("target_status")) ? DiskStatus.State.FINAL : DiskStatus.State.PARTIAL;
      } else if (var0.contains("Status", 8)) {
         return FULL.equals(ResourceLocation.tryParse(var0.getString("Status"))) ? DiskStatus.State.WHOLE : DiskStatus.State.PARTIAL;
      } else if (var0.contains("Level", 10)) {
         return finished(var0.getCompound("Level").getString("Status")) ? DiskStatus.State.FINAL : DiskStatus.State.PARTIAL;
      } else {
         return DiskStatus.State.PARTIAL;
      }
   }

   private static boolean finished(String var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0);
      return var1 != null && FINISHED.contains(var1);
   }

   private static CollectFields fields() {
      return fields(new FieldSelector[0]);
   }

   static CollectFields fields(FieldSelector... var0) {
      ArrayList<FieldSelector> var1 = new ArrayList<>(
         List.of(
            new FieldSelector(StringTag.TYPE, "Status"),
            new FieldSelector(CompoundTag.TYPE, "below_zero_retrogen"),
            new FieldSelector("Level", StringTag.TYPE, "Status")
         )
      );
      var1.addAll(List.of(var0));
      return new CollectFields(var1.toArray(FieldSelector[]::new));
   }

   public static CompletableFuture<DiskStatus.State> scan(ServerLevel var0, ChunkPos var1) {
      CollectFields var2 = fields();
      return var0.getChunkSource().chunkMap.chunkScanner().scanChunk(var1, var2).handle((var1x, var2x) -> {
         DiskStatus.State var3;
         if (var2x == null) {
            CompoundTag var5;
            if (var2.getResult() instanceof CompoundTag var6) {
               var5 = var6;
            } else {
               var5 = null;
            }

            var3 = of(var5);
         } else {
            var3 = DiskStatus.State.PARTIAL;
         }

         return var3;
      });
   }

   public static enum State {
      PARTIAL,
      FINAL,
      WHOLE;

      public boolean blocksFinal() {
         return this != PARTIAL;
      }
   }
}
