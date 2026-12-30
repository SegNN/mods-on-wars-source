package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVOrgs;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVNav {
   public static final String APP = "nav";
   public static final int C_ASK = 1;
   public static final int S_MARK = 1;
   public static final int S_ROADS = 2;
   public static final int S_PLACES = 3;
   public static final int LIFETIME_SECONDS = 1800;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

   private FLPVNav() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         FLPVPoi.Kind var3 = FLPVPoi.Kind.byId(var2.readUtf(24));
         long var4 = System.currentTimeMillis();
         Long var6 = LAST.get(var0.getUUID());
         if (var6 == null || var4 - var6 >= 1000L) {
            LAST.put(var0.getUUID(), var4);
            if (var3 != null) {
               String var7 = mark(var0, var3);
               var0.sendSystemMessage(Component.literal(var7));
            }
         }
      }
   }

   public static String mark(ServerPlayer var0, FLPVPoi.Kind var1) {
      return mark(var0, var1, FLPVTeams.teamOf(var0));
   }

   public static String mark(ServerPlayer var0, FLPVPoi.Kind var1, FLPVTeam var2) {
      return mark(var0, var1, var2, FLPVPoi.pmcOf(var0));
   }

   public static String mark(ServerPlayer var0, FLPVPoi.Kind var1, FLPVTeam var2, FLPVOrgs.Org var3) {
      FLPVPoi.Target var4 = FLPVPoi.nearest(var0, var1, var2, var3);
      if (var4 == null) {
         return "§c[Метка] Такого места на карте нет: " + var1.label + ".";
      } else {
         FLPVApps.send(var0, "nav", 1, var1x -> {
            var1x.writeUtf(var4.label(), 40);
            var1x.writeDouble(var4.x());
            var1x.writeDouble(var4.z());
            var1x.writeInt(1800);
            var1x.writeDouble(var4.y());
         });
         return "§a[Метка] " + var4.label() + ": " + describe(var0, var4) + ". Метка стоит на карте и на миникарте.";
      }
   }

   public static void roads(ServerPlayer var0) {
      List<double[]> var1 = FLPVPoi.newcomerWays(var0);
      if (!var1.isEmpty()) {
         FLPVApps.send(var0, "nav", 2, var1x -> {
            var1x.writeByte(var1.size());

            for (double[] var3 : var1) {
               for (double var7 : var3) {
                  var1x.writeDouble(var7);
               }
            }
         });
      }
   }

   static void places(ServerPlayer var0) {
      List<double[]> var1 = FLPVAreas.closedTo(var0);
      List<FLPVPoi.Own> var2 = FLPVPoi.ownPlaces(var0, var1);
      int var3 = Math.min(var2.size(), 40);
      int var4 = Math.min(var1.size(), 60);
      FLPVApps.send(var0, "nav", 3, var4x -> {
         var4x.writeByte(var3);

         for (FLPVPoi.Own var6 : var2.subList(0, var3)) {
            String var7 = var6.at().label();
            var4x.writeUtf(var6.kind().name(), 24);
            var4x.writeUtf(var7.length() > 40 ? var7.substring(0, 40) : var7, 40);
            var4x.writeDouble(var6.at().x());
            var4x.writeDouble(var6.at().y());
            var4x.writeDouble(var6.at().z());
         }

         var4x.writeByte(var4);

         for (double[] var13 : var1.subList(0, var4)) {
            for (double var10 : var13) {
               var4x.writeDouble(var10);
            }
         }
      });
   }

   public static String describe(ServerPlayer var0, FLPVPoi.Target var1) {
      double var2 = var1.x() - var0.getX();
      double var4 = var1.z() - var0.getZ();
      long var6 = Math.round(Math.sqrt(var2 * var2 + var4 * var4) / 10.0) * 10L;
      return var6 < 15L ? "вы уже здесь" : "примерно " + var6 + " м " + compass(var2, var4);
   }

   public static String compass(double var0, double var2) {
      double var4 = Math.toDegrees(Math.atan2(var0, -var2));
      if (var4 < 0.0) {
         var4 += 360.0;
      }

      String[] var6 = new String[]{"на север", "на северо-восток", "на восток", "на юго-восток", "на юг", "на юго-запад", "на запад", "на северо-запад"};
      return var6[(int)Math.round(var4 / 45.0) % 8];
   }
}
