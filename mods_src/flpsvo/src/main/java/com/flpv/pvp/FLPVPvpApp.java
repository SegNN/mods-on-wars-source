package com.flpv.pvp;

import com.flpv.apps.FLPVApps;
import com.flpv.server.FLPVUserDataManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVPvpApp {
   public static final String APP = "pvp";
   public static final int C_STATE = 1;
   public static final int C_STAKE = 2;
   public static final int C_HISTORY = 5;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int S_HISTORY = 3;
   public static final int HISTORY_GAMES = 15;
   public static final int HISTORY_BETS = 24;

   private FLPVPvpApp() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0, var2.readBoolean());
            break;
         case 2:
            boolean var3 = var2.readBoolean();
            long var4 = var2.readLong();
            long var6 = var2.isReadable(8) ? var2.readLong() : -1L;
            long var8 = var2.isReadable(8) ? var2.readLong() : 0L;
            String var10 = FLPVPvp.stake(var0, var3, var4, var6, var8);
            result(var0, var10 == null, var10 == null ? "Ставка принята." : var10);
            sendState(var0, var3);
         case 3:
         case 4:
         default:
            break;
         case 5:
            sendHistory(var0, var2.readBoolean());
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "pvp", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 120);
      });
   }

   public static void notifyRoundEnd(ServerPlayer var0) {
      FLPVPvp.Table[] var1 = new FLPVPvp.Table[]{FLPVPvp.table(false), FLPVPvp.table(true)};

      for (FLPVPvp.Table var5 : var1) {
         if ("RESULT".equals(var5.state) && var5.winner >= 0 && var5.winner < var5.entries.size()) {
            FLPVPvp.Entry var6 = null;

            for (FLPVPvp.Entry var8 : var5.entries) {
               if (var8.uuid.equals(var0.getUUID().toString())) {
                  var6 = var8;
               }
            }

            if (var6 != null) {
               String var9 = var5.fp ? " FP" : " $";
               if (var5.entries.get(var5.winner) == var6) {
                  var0.sendSystemMessage(Component.literal("§6[PvP] §fВы выиграли §a" + var5.payout + var9 + " §7(игра #" + var5.id + ")"));
               } else {
                  var0.sendSystemMessage(
                     Component.literal(
                        "§6[PvP] §fИгра #"
                           + var5.id
                           + ": выиграл §e"
                           + var5.entries.get(var5.winner).name
                           + "§f, ваша ставка "
                           + var6.amount
                           + var9
                           + " не сыграла."
                     )
                  );
               }
            }
         }
      }
   }

   public static void sendState(ServerPlayer var0, boolean var1) {
      FLPVPvp.Config var2 = FLPVPvp.config();
      long var7 = FLPVPvp.now();
      FLPVPvp.Table var3;
      FLPVPvp.Account var4;
      List var5;
      FLPVPvp.Result var6;
      byte var9;
      long var10;
      long var12;
      FLPVPvp.Entry[] var14;
      double var15;
      int var17;
      long var18;
      synchronized (FLPVPvp.class) {
         var3 = FLPVPvp.table(var1);
         var4 = FLPVPvp.accountOf(var0.getUUID());
         var5 = FLPVPvp.history(var1, 1);
         var6 = FLPVPvp.top(var1);
         var14 = var3.entries.toArray(new FLPVPvp.Entry[0]);
         long var21 = 0L;

         for (FLPVPvp.Entry var26 : var14) {
            var21 += var26.amount;
         }

         var12 = var21;
         String var37 = var3.state;
         byte var39 = -1;
         switch (var37.hashCode()) {
            case -1881097187:
               if (var37.equals("RESULT")) {
                  var39 = 2;
               }
               break;
            case -156146159:
               if (var37.equals("COUNTDOWN")) {
                  var39 = 0;
               }
               break;
            case 2551874:
               if (var37.equals("SPIN")) {
                  var39 = 1;
               }
         }

         label91: {
            switch (var39) {
               case 0:
                  var9 = 1;
                  var10 = Math.max(0L, var3.stateSince + var2.countdownSeconds * 1000L - var7);
                  break label91;
               case 1:
                  var9 = 2;
                  var10 = Math.max(0L, var3.stateSince + var2.spinSeconds * 1000L - var7);
                  break label91;
               case 2:
                  var9 = 3;
                  var10 = Math.max(0L, var3.stateSince + var2.resultSeconds * 1000L - var7);
                  break label91;
            }

            var9 = 0;
            var10 = var14.length > 0 && var3.firstStakeAt > 0L ? Math.max(0L, var3.firstStakeAt + var2.refundMinutes * 60000L - var7) : -1L;
         }

         var15 = var3.roll;
         var17 = var3.winner;
         var18 = var3.payout;
      }

      long var36 = var3.id;
      FLPVPvp.Result var38 = var5.isEmpty() ? null : (FLPVPvp.Result)var5.get(0);
      long var40 = 0L;

      for (FLPVPvp.Entry var30 : var14) {
         if (var30.uuid.equals(var0.getUUID().toString())) {
            var40 = var30.amount;
         }
      }

      long var41 = var40;
      FLPVUserDataManager.UserData var42 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      long var43 = var42 == null ? 0L : var42.dollars;
      long var32 = var42 == null ? 0L : var42.coins;
      boolean var34 = FLPVPvp.allowed(var0);
      FLPVApps.send(var0, "pvp", 1, var25 -> {
         var25.writeBoolean(var1);
         var25.writeBoolean(var34);
         var25.writeLong(var4 == null ? 0L : var4.balance);
         var25.writeLong(var4 == null ? 0L : var4.balanceFp);
         var25.writeLong(var43);
         var25.writeLong(var32);
         var25.writeInt(var4 == null ? 0 : var4.games);
         var25.writeInt(var4 == null ? 0 : var4.gamesFp);
         var25.writeLong(var4 == null ? 0L : var4.bestWin);
         var25.writeLong(var4 == null ? 0L : var4.bestWinFp);
         var25.writeLong(var36);
         var25.writeByte(var9);
         var25.writeLong(var10);
         var25.writeLong(var12);
         var25.writeLong(var41);
         var25.writeVarInt(var14.length);

         for (FLPVPvp.Entry var29 : var14) {
            var25.writeUtf(var29.uuid, 40);
            var25.writeUtf(var29.name, 32);
            var25.writeLong(var29.amount);
         }

         var25.writeDouble(var15);
         var25.writeInt(var17);
         var25.writeLong(var18);
         writeResult(var25, var38);
         writeResult(var25, var6);
         var25.writeLong(var1 ? var2.minStakeFp : var2.minStake);
         var25.writeLong(var1 ? var2.maxStakeFp : var2.maxStake);
         var25.writeInt(var1 ? var2.rakePercentFp : var2.rakePercent);
         var25.writeInt(0);
         var25.writeInt(var2.refundMinutes);
         var25.writeInt(var2.spinSeconds * 1000);
         var25.writeLong(var4 == null ? 0L : var4.bonus);
      });
   }

   public static void sendHistory(ServerPlayer var0, boolean var1) {
      List<FLPVPvp.Result> var2;
      synchronized (FLPVPvp.class) {
         var2 = FLPVPvp.history(var1, 15);
      }

      FLPVApps.send(var0, "pvp", 3, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeVarInt(var2.size());

         for (FLPVPvp.Result var4 : var2) {
            var2x.writeLong(var4.id);
            var2x.writeLong(var4.at);
            var2x.writeUtf(var4.uuid, 40);
            var2x.writeUtf(var4.name, 32);
            var2x.writeLong(var4.pot);
            var2x.writeLong(var4.payout);
            var2x.writeLong(var4.net);
            var2x.writeInt(var4.chanceBp);
            List var5 = var4.bets == null ? List.of() : var4.bets;
            int var6 = Math.min(24, var5.size());
            var2x.writeVarInt(var6);

            for (int var7 = 0; var7 < var6; var7++) {
               var2x.writeUtf(((FLPVPvp.Bet)var5.get(var7)).uuid, 40);
               var2x.writeUtf(((FLPVPvp.Bet)var5.get(var7)).name, 32);
               var2x.writeLong(((FLPVPvp.Bet)var5.get(var7)).amount);
            }
         }
      });
   }

   private static void writeResult(FriendlyByteBuf var0, FLPVPvp.Result var1) {
      var0.writeBoolean(var1 != null);
      if (var1 != null) {
         var0.writeUtf(var1.uuid, 40);
         var0.writeUtf(var1.name, 32);
         var0.writeInt(var1.chanceBp);
         var0.writeLong(var1.net);
         var0.writeLong(var1.payout);
      }
   }

   public static UUID parse(String var0) {
      try {
         return UUID.fromString(var0);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }
}
