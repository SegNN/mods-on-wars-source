package com.flpv.client.kpk.app;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

final class PvpState {
   static final List<PvpState.Game> HISTORY = new ArrayList<>();
   static boolean historyKnown;
   static boolean historyFp;
   static boolean known;
   static boolean fp;
   static boolean allowed = true;
   static long balance;
   static long balanceFp;
   static long walletDollars;
   static long walletCoins;
   static long bonus;
   static int games;
   static int gamesFp;
   static long bestWin;
   static long bestWinFp;
   static long id;
   static int phase;
   static long remainingMs;
   static long receivedAt;
   static long pot;
   static long myStake;
   static final List<PvpState.Entry> ENTRIES = new ArrayList<>();
   static double roll;
   static int winner = -1;
   static long payout;
   static PvpState.Res last;
   static PvpState.Res top;
   static long minStake;
   static long maxStake;
   static int rakePercent = 5;
   static int refundMinutes = 10;
   static int spinMs = 9000;
   static String toast = "";
   static boolean toastOk;
   static long toastAt;
   static int toastSeq;

   private PvpState() {
   }

   static void reset() {
      known = false;
      allowed = true;
      ENTRIES.clear();
      phase = 0;
      toast = "";
   }

   static long left() {
      return remainingMs < 0L ? -1L : Math.max(0L, remainingMs - (System.currentTimeMillis() - receivedAt));
   }

   static void toast(String var0, boolean var1) {
      toast = var0;
      toastOk = var1;
      toastAt = System.currentTimeMillis();
      toastSeq++;
   }

   static long balance(boolean var0) {
      return var0 ? walletCoins + balanceFp : walletDollars + balance;
   }

   static long stakeable(boolean var0) {
      return balance(var0) + (var0 ? 0L : bonus);
   }

   static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 3) {
         historyFp = var1.readBoolean();
         int var21 = Math.min(var1.readVarInt(), 40);
         HISTORY.clear();

         for (int var22 = 0; var22 < var21; var22++) {
            long var4 = var1.readLong();
            long var6 = var1.readLong();
            String var8 = var1.readUtf(40);
            String var9 = var1.readUtf(32);
            long var10 = var1.readLong();
            long var12 = var1.readLong();
            long var14 = var1.readLong();
            int var16 = var1.readInt();
            int var17 = Math.min(var1.readVarInt(), 64);
            ArrayList var18 = new ArrayList(var17);

            for (int var19 = 0; var19 < var17; var19++) {
               var18.add(new PvpState.Entry(var1.readUtf(40), var1.readUtf(32), var1.readLong()));
            }

            HISTORY.add(new PvpState.Game(var4, var6, var8, var9, var10, var12, var14, var16, var18));
         }

         historyKnown = true;
      } else if (var0 == 2) {
         boolean var20 = var1.readBoolean();
         toast(var1.readUtf(120), var20);
      } else if (var0 == 1) {
         fp = var1.readBoolean();
         allowed = var1.readBoolean();
         balance = var1.readLong();
         balanceFp = var1.readLong();
         walletDollars = var1.readLong();
         walletCoins = var1.readLong();
         games = var1.readInt();
         gamesFp = var1.readInt();
         bestWin = var1.readLong();
         bestWinFp = var1.readLong();
         id = var1.readLong();
         phase = var1.readByte();
         remainingMs = var1.readLong();
         receivedAt = System.currentTimeMillis();
         pot = var1.readLong();
         myStake = var1.readLong();
         int var2 = Math.min(var1.readVarInt(), 64);
         ENTRIES.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            ENTRIES.add(new PvpState.Entry(var1.readUtf(40), var1.readUtf(32), var1.readLong()));
         }

         roll = var1.readDouble();
         winner = var1.readInt();
         payout = var1.readLong();
         last = readResult(var1);
         top = readResult(var1);
         minStake = var1.readLong();
         maxStake = var1.readLong();
         rakePercent = var1.readInt();
         var1.readInt();
         refundMinutes = var1.readInt();
         spinMs = Math.max(1000, var1.readInt());
         bonus = var1.readableBytes() >= 8 ? var1.readLong() : 0L;
         known = true;
      }
   }

   private static PvpState.Res readResult(FriendlyByteBuf var0) {
      return !var0.readBoolean() ? null : new PvpState.Res(var0.readUtf(40), var0.readUtf(32), var0.readInt(), var0.readLong(), var0.readLong());
   }

   record Entry(String uuid, String name, long amount) {
   }

   record Game(long id, long at, String uuid, String name, long pot, long payout, long net, int chanceBp, List<PvpState.Entry> bets) {
   }

   record Res(String uuid, String name, int chanceBp, long net, long payout) {
   }
}
