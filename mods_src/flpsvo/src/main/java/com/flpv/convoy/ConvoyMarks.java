package com.flpv.convoy;

import com.flpv.apps.FLPVApps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ConvoyMarks {
   public static final String APP = "cvm";
   public static final int S_MARKS = 1;
   public static final long CLIENT_EXPIRE_MS = 30000L;
   private static final int KEEP_ALIVE = 10;
   private static final int MAX = 16;
   static final int GRID = 16;
   private static final Map<UUID, ConvoyMarks.Sent> SENT = new HashMap<>();

   private ConvoyMarks() {
   }

   public static List<ConvoyMarks.Mark> marksIn(ResourceKey<Level> var0) {
      ArrayList<ConvoyMarks.Mark> var1 = new ArrayList<>();

      for (ConvoyRuntime.Active var5 : ConvoyRuntime.snapshot()) {
         if (!var5.dead && var5.dim.equals(var0)) {
            Vec3 var6 = var5.headPosition();
            if (var6 != null) {
               var1.add(
                  new ConvoyMarks.Mark(
                     var5.id.hashCode(), (int)Math.round(var6.x / 16.0) * 16, (int)Math.round(var6.z / 16.0) * 16, var5.side.ordinal()
                  )
               );
               if (var1.size() >= 16) {
                  break;
               }
            }
         }
      }

      return var1;
   }

   public static List<ConvoyMarks.Mark> marksFor(ServerPlayer var0) {
      return marksIn(var0.level().dimension());
   }

   static void send(MinecraftServer var0) {
      if (!ConvoyRuntime.isEmpty() || !SENT.isEmpty()) {
         SENT.keySet().removeIf(var1x -> var0.getPlayerList().getPlayer(var1x) == null);
         HashMap<ResourceKey<Level>, List<ConvoyMarks.Mark>> var1 = new HashMap<>();

         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            List<ConvoyMarks.Mark> var4 = var1.computeIfAbsent(var3.level().dimension(), ConvoyMarks::marksIn);
            int var5 = var4.hashCode();
            ConvoyMarks.Sent var6 = SENT.get(var3.getUUID());
            if (var6 == null) {
               if (var4.isEmpty()) {
                  continue;
               }

               SENT.put(var3.getUUID(), new ConvoyMarks.Sent(var5, 0));
            } else if (var4.isEmpty()) {
               SENT.remove(var3.getUUID());
            } else {
               if (var6.hash == var5 && var6.age < 10) {
                  SENT.put(var3.getUUID(), new ConvoyMarks.Sent(var5, var6.age + 1));
                  continue;
               }

               SENT.put(var3.getUUID(), new ConvoyMarks.Sent(var5, 0));
            }

            FLPVApps.send(var3, "cvm", 1, var1x -> {
               var1x.writeVarInt(var4.size());

               for (ConvoyMarks.Mark var3x : var4) {
                  var1x.writeInt(var3x.id());
                  var1x.writeInt(var3x.x());
                  var1x.writeInt(var3x.z());
                  var1x.writeByte(var3x.side());
               }
            });
         }
      }
   }

   static void clear() {
      SENT.clear();
   }

   public record Mark(int id, int x, int z, int side) {
   }

   private record Sent(int hash, int age) {
   }
}
