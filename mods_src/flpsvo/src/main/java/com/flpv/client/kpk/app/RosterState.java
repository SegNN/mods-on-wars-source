package com.flpv.client.kpk.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;

public final class RosterState {
   public static final Map<String, Long> LAST_SEEN = new HashMap<>();
   static final Map<String, Integer> REPRIMANDS = new HashMap<>();
   static int unitLimit;
   static int scope;
   static String team = "";
   static String sub = "";
   static boolean manage;
   static int online;
   static int total;
   static int filled;
   static long factionDollars;
   static int factionMaterials;
   static long unitDollars;
   static int unitMaterials;
   static String commander = "";
   static int myUnit;
   static final List<RosterState.Row> ROWS = new ArrayList<>();
   static final List<RosterState.LogLine> LOG = new ArrayList<>();
   static final List<RosterState.Blank> BLANKS = new ArrayList<>();
   static boolean known;
   static int rights = 1;
   static boolean logKnown;
   static boolean blanksKnown;
   static String result = "";
   static boolean resultOk;
   static long resultAt;

   private RosterState() {
   }

   static void reset() {
      known = false;
      logKnown = false;
      blanksKnown = false;
      ROWS.clear();
      LOG.clear();
      BLANKS.clear();
      result = "";
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            scope = var1.readByte();
            team = var1.readUtf(40);
            sub = var1.readUtf(60);
            manage = var1.readBoolean();
            online = var1.readInt();
            total = var1.readInt();
            filled = var1.readInt();
            factionDollars = var1.readLong();
            factionMaterials = var1.readInt();
            unitDollars = var1.readLong();
            unitMaterials = var1.readInt();
            commander = var1.readUtf(32);
            myUnit = var1.readByte();
            int var6 = Math.min(var1.readVarInt(), 600);
            ROWS.clear();

            for (int var8 = 0; var8 < var6; var8++) {
               ROWS.add(
                  new RosterState.Row(
                     var1.readUtf(40),
                     var1.readUtf(32),
                     var1.readInt(),
                     var1.readByte(),
                     var1.readByte(),
                     var1.readInt(),
                     var1.readBoolean(),
                     var1.readByte()
                  )
               );
            }

            rights = var1.isReadable() ? var1.readByte() : 1;
            LAST_SEEN.clear();
            if (var1.isReadable()) {
               int var9 = Math.min(var1.readVarInt(), ROWS.size());

               for (int var4 = 0; var4 < var9; var4++) {
                  LAST_SEEN.put(ROWS.get(var4).uuid(), var1.readLong());
               }
            }

            REPRIMANDS.clear();
            unitLimit = var1.isReadable() ? var1.readVarInt() : 0;

            for (int var10 = 0; var10 < ROWS.size() && var1.isReadable(); var10++) {
               byte var11 = var1.readByte();
               if (var11 > 0) {
                  REPRIMANDS.put(ROWS.get(var10).uuid(), Integer.valueOf(var11));
               }
            }

            known = true;
            break;
         case 2:
            int var5 = Math.min(var1.readVarInt(), 400);
            LOG.clear();

            for (int var7 = 0; var7 < var5; var7++) {
               LOG.add(new RosterState.LogLine(var1.readLong(), var1.readByte(), var1.readUtf(40), var1.readUtf(40), var1.readUtf(100)));
            }

            logKnown = true;
            break;
         case 3:
            resultOk = var1.readBoolean();
            result = var1.readUtf(120);
            resultAt = System.currentTimeMillis();
            break;
         case 4:
            int var2 = Math.min(var1.readVarInt(), 200);
            BLANKS.clear();

            for (int var3 = 0; var3 < var2; var3++) {
               BLANKS.add(
                  new RosterState.Blank(
                     var1.readInt(),
                     var1.readLong(),
                     var1.readByte(),
                     var1.readUtf(32),
                     var1.readUtf(40),
                     var1.readUtf(32),
                     var1.readUtf(40),
                     var1.readUtf(120),
                     var1.readUtf(60),
                     var1.readUtf(200),
                     var1.readInt(),
                     var1.readInt()
                  )
               );
            }

            blanksKnown = true;
      }
   }

   public record Blank(
      int id,
      long ts,
      int kind,
      String subject,
      String subjectWritten,
      String officer,
      String officerWritten,
      String reason,
      String article,
      String notes,
      int minutes,
      int amount
   ) {
      public boolean fine() {
         return this.kind == 1;
      }
   }

   public record LogLine(long ts, int kind, String actor, String target, String text) {
   }

   public record Row(String uuid, String name, int id, int rank, int unit, int seconds, boolean online, int flags) {
      public boolean leader() {
         return (this.flags & 1) != 0;
      }

      public boolean commander() {
         return (this.flags & 2) != 0;
      }

      public boolean cuffed() {
         return (this.flags & 4) != 0;
      }

      public boolean jailed() {
         return (this.flags & 8) != 0;
      }
   }
}
