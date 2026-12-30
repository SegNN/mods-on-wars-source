package com.flpv.inbound.client.map;

import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.target.Sightings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MapPlayers {
   private static List<S2C.MapPlayer> players = List.of();
   private static boolean shown;
   @Nullable
   private static ResourceKey<Level> dimension;

   private MapPlayers() {
   }

   public static void request() {
      InboundNetwork.sendToServer(new C2S.MapPlayers());
   }

   public static void received(S2C.MapPlayers var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null) {
         players = List.copyOf(var0.players());
         shown = var0.shown();
         dimension = var1.dimension();
      }
   }

   public static List<MapPlayers.Mark> marks(@Nullable ClientLevel var0, float var1) {
      if (var0 != null && shown && var0.dimension().equals(dimension)) {
         ArrayList var2 = new ArrayList(players.size());

         for (S2C.MapPlayer var4 : players) {
            Player var5 = var4.kind() == Sightings.Kind.PLAYER && var4.age() == 0 ? var0.getPlayerByUUID(var4.id()) : null;
            var2.add(
               var5 != null
                  ? new MapPlayers.Mark(var4.name(), var5.getPosition(var1).x, var5.getPosition(var1).z, var4.kind(), var4.friendly(), 0)
                  : new MapPlayers.Mark(var4.name(), var4.x(), var4.z(), var4.kind(), var4.friendly(), var4.age())
            );
         }

         return var2;
      } else {
         return List.of();
      }
   }

   public static List<String> targets(@Nullable ClientLevel var0) {
      if (var0 != null && var0.dimension().equals(dimension)) {
         ArrayList var1 = new ArrayList();

         for (S2C.MapPlayer var3 : players) {
            if (var3.kind() == Sightings.Kind.PLAYER && !var3.friendly()) {
               var1.add(var3.name());
            }
         }

         var1.sort(String.CASE_INSENSITIVE_ORDER);
         return var1;
      } else {
         return List.of();
      }
   }

   public static void reset() {
      players = List.of();
      shown = false;
      dimension = null;
   }

   public record Mark(String name, double x, double z, Sightings.Kind kind, boolean friendly, int age) {
      public boolean target() {
         return this.kind == Sightings.Kind.PLAYER && !this.friendly;
      }
   }
}
