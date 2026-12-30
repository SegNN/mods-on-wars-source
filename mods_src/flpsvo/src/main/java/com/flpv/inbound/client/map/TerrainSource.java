package com.flpv.inbound.client.map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

interface TerrainSource {
   boolean offThread();

   default int parallelism() {
      return 1;
   }

   @Nullable
   TerrainSource.Reader open(ClientLevel var1);

   @Nullable
   default TerrainSource.Reader open(ClientLevel var1, int var2) {
      return this.open(var1);
   }

   long refreshNanos();

   default void changes(ClientLevel var1, TerrainSource.ChunkSink var2) {
   }

   default boolean arrivals() {
      return false;
   }

   @Nullable
   default TerrainSource.Column peek(int var1, int var2) {
      return null;
   }

   default boolean active() {
      return true;
   }

   default boolean waiting() {
      return false;
   }

   default String pendingNote() {
      return "inbound.map.far_pending";
   }

   default boolean invalidated(ClientLevel var1) {
      return false;
   }

   default void tickNear(double var1, double var3) {
   }

   default void close() {
   }

   default String describe() {
      return "";
   }

   @FunctionalInterface
   public interface ChunkSink {
      void changed(int var1, int var2);
   }

   public record Column(int height, MapColor color, int waterDepth) {
   }

   public interface Reader extends AutoCloseable {
      @Nullable
      TerrainSource.Column column(int var1, int var2);

      @Override
      void close();
   }
}
