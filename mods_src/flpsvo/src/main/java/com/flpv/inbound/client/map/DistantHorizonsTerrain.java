package com.flpv.inbound.client.map;

import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.Nullable;

final class DistantHorizonsTerrain implements TerrainSource {
   static boolean supported() {
      return false;
   }

   static void subscribe() {
   }

   static void clearChanges() {
   }

   @Override
   public boolean offThread() {
      return true;
   }

   @Override
   public long refreshNanos() {
      return 300000000000L;
   }

   @Override
   public int parallelism() {
      return 1;
   }

   @Override
   public void changes(ClientLevel var1, TerrainSource.ChunkSink var2) {
   }

   @Nullable
   @Override
   public TerrainSource.Reader open(ClientLevel var1) {
      return null;
   }

   @Override
   public String describe() {
      return "DH: off in FLPV";
   }
}
