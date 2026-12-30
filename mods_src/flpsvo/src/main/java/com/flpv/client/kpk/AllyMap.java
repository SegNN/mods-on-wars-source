package com.flpv.client.kpk;

import com.flpv.map.AllyPositionsS2CPacket;
import java.util.List;

public final class AllyMap {
   private static List<AllyPositionsS2CPacket.Entry> entries = List.of();
   private static long at;

   private AllyMap() {
   }

   public static void receive(AllyPositionsS2CPacket var0) {
      entries = var0.entries();
      at = System.currentTimeMillis();
   }

   public static List<AllyPositionsS2CPacket.Entry> entries() {
      return System.currentTimeMillis() - at > 8000L ? List.of() : entries;
   }
}
