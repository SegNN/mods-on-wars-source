package com.flpv.client.kpk;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;

public final class KpkCapture {
   public static final int WAITING = 1;
   public static final int ACTIVE = 2;
   public static final int FINALS = 3;
   private static volatile KpkCapture.State state = KpkCapture.State.NONE;
   private static volatile KpkCapture.Grid grid = new KpkCapture.Grid(0, 0, new byte[0]);
   private static volatile boolean canChoose;
   private static volatile String choiceMessage = "";
   private static volatile boolean choiceOk;
   private static volatile long choiceAt;
   private static volatile int version;
   private static volatile KpkCapture.Result result = KpkCapture.Result.NONE;
   private static volatile long clockOffset;
   private static volatile KpkCapture.Sectors sectors;
   private static volatile long declareOpensAt;
   private static volatile boolean declareOverride;
   private static volatile int windowFromMin = -1;
   private static volatile int windowToMin = -1;
   private static volatile int window2FromMin = -1;
   private static volatile int window2ToMin = -1;
   private static volatile int neutralize;
   private static volatile Set<String> bases = Set.of();

   public static KpkCapture.Grid grid() {
      return grid;
   }

   public static boolean canChoose() {
      return canChoose;
   }

   public static String choiceMessage() {
      return System.currentTimeMillis() - choiceAt < 5000L ? choiceMessage : "";
   }

   public static boolean choiceOk() {
      return choiceOk;
   }

   private KpkCapture() {
   }

   public static KpkCapture.State state() {
      return state;
   }

   public static int version() {
      return version;
   }

   public static void clear() {
      state = KpkCapture.State.NONE;
      result = KpkCapture.Result.NONE;
      version++;
   }

   public static void setForTests(KpkCapture.State var0) {
      state = var0 == null ? KpkCapture.State.NONE : var0;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         choiceOk = var1.readBoolean();
         choiceMessage = var1.readUtf(160);
         choiceAt = System.currentTimeMillis();
      } else if (var0 == 1) {
         long var2 = var1.readLong();
         clockOffset = var2 - System.currentTimeMillis();
         double var4 = var1.readDouble();
         MapStore.applyServerCell(var4);
         if (!var1.readBoolean()) {
            state = KpkCapture.State.NONE;
            readGrid(var1);
            version++;
         } else {
            String var6 = var1.readUtf(8);
            double var7 = var1.readDouble();
            double var9 = var1.readDouble();
            double var11 = var1.readDouble();
            double var13 = var1.readDouble();
            byte var15 = var1.readByte();
            long var16 = var1.readLong();
            long var18 = var1.readLong();
            byte var20 = var1.readByte();
            byte var21 = var1.readByte();
            int var22 = var1.readInt();
            int var23 = var1.readInt();
            byte var24 = var1.readByte();
            byte var25 = var1.readByte();
            short var26 = var1.readShort();
            short var27 = var1.readShort();
            byte var28 = var1.readByte();
            int var29 = Math.min(var1.readVarInt(), 200);
            ArrayList var30 = new ArrayList(var29);

            for (int var31 = 0; var31 < var29; var31++) {
               String var32 = var1.readUtf(12);
               String var33 = var1.readUtf(24);
               boolean var34 = var1.readBoolean();
               double var35 = var1.readDouble();
               double var37 = var1.readDouble();
               double var39 = var1.readDouble();
               double var41 = var1.readDouble();
               byte var43 = var1.readByte();
               byte var44 = var1.readByte();
               var30.add(new KpkCapture.Spot(var32, var33, var34, var35, var37, var39, var41, var43, var44));
            }

            state = new KpkCapture.State(
               true,
               var6,
               var7,
               var9,
               var11,
               var13,
               var15,
               var16,
               var18,
               var20,
               var21,
               var22,
               var23,
               var24,
               var25,
               var26,
               var27,
               var28,
               List.copyOf(var30),
               var2 - System.currentTimeMillis()
            );
            readGrid(var1);
            version++;
         }
      }
   }

   private static void readGrid(FriendlyByteBuf var0) {
      if (var0.readableBytes() < 2) {
         grid = new KpkCapture.Grid(0, 0, new byte[0]);
         canChoose = false;
      } else {
         int var1 = Math.min(var0.readVarInt(), 200);
         int var2 = Math.min(var0.readVarInt(), 999);
         byte[] var3 = new byte[Math.max(0, var1 * var2)];

         for (int var4 = 0; var4 < var3.length; var4++) {
            var3[var4] = var0.readByte();
         }

         grid = new KpkCapture.Grid(var1, var2, var3);
         canChoose = var0.isReadable() && var0.readBoolean();
         HashSet var7 = new HashSet();
         if (var0.isReadable()) {
            int var5 = Math.min(var0.readVarInt(), 200);

            for (int var6 = 0; var6 < var5; var6++) {
               var7.add(var0.readUtf(8).toUpperCase(Locale.ROOT));
            }
         }

         bases = Set.copyOf(var7);
         neutralize = var0.readableBytes() >= 2 ? var0.readShort() : 0;
         if (var0.readableBytes() >= 9) {
            declareOpensAt = var0.readLong();
            declareOverride = var0.readBoolean();
            if (var0.readableBytes() >= 4) {
               windowFromMin = var0.readShort();
               windowToMin = var0.readShort();
               readSectors(var0);
               boolean var8 = var0.readableBytes() >= 4;
               window2FromMin = var8 ? var0.readShort() : -1;
               window2ToMin = var8 ? var0.readShort() : -1;
               readResult(var0);
            } else {
               windowFromMin = -1;
               windowToMin = -1;
               window2FromMin = -1;
               window2ToMin = -1;
            }
         } else {
            declareOpensAt = 0L;
            declareOverride = false;
         }
      }
   }

   public static KpkCapture.Result result() {
      return result;
   }

   public static long serverNow() {
      return System.currentTimeMillis() + clockOffset;
   }

   private static void readResult(FriendlyByteBuf var0) {
      result = var0.readableBytes() < 26
         ? KpkCapture.Result.NONE
         : new KpkCapture.Result(var0.readUtf(8), var0.readLong(), var0.readByte(), var0.readInt(), var0.readInt(), var0.readLong());
   }

   public static void setResultForTests(KpkCapture.Result var0) {
      result = var0 == null ? KpkCapture.Result.NONE : var0;
   }

   public static KpkCapture.Sectors sectors() {
      return state.active ? sectors : null;
   }

   private static void readSectors(FriendlyByteBuf var0) {
      if (var0.isReadable() && var0.readBoolean()) {
         int var1 = var0.readInt();
         int var2 = var0.readInt();
         short var3 = var0.readShort();
         short var4 = var0.readShort();
         byte[] var5 = var0.readByteArray(10000);
         short var6 = var0.readShort();
         int var7 = var0.readInt();
         short var8 = var0.readShort();
         int var9 = var1 * 16;
         int var10 = var2 * 16;
         int var11 = 16;
         int var12 = (var1 + var3) * 16;
         int var13 = (var2 + var4) * 16;
         short var14 = var6;
         if (var0.readableBytes() >= 20) {
            var9 = var0.readInt();
            var10 = var0.readInt();
            var11 = Math.max(1, var0.readShort());
            var12 = var0.readInt();
            var13 = var0.readInt();
            var14 = var0.readShort();
         }

         if (var3 > 0 && var4 > 0 && var3 * var4 <= 10000 && var5.length * 4 >= var3 * var4) {
            byte[] var15 = new byte[var3 * var4];

            for (int var16 = 0; var16 < var15.length; var16++) {
               int var17 = var5[var16 >> 2] >> (var16 & 3) * 2 & 3;
               var15[var16] = (byte)(var17 == 1 ? 2 : (var17 == 2 ? 1 : 0));
            }

            sectors = new KpkCapture.Sectors(var1, var2, var3, var4, var15, var6, var7, var8, var9, var10, var11, var12, var13, var14);
         } else {
            sectors = null;
         }
      } else {
         sectors = null;
      }
   }

   public static String windowFrom(KpkCapture.State var0) {
      return clock(windowFromMin >= 0 ? windowFromMin : var0.fromHour() * 60);
   }

   public static String windowTo(KpkCapture.State var0) {
      return clock(windowToMin >= 0 ? windowToMin : var0.toHour() * 60);
   }

   public static String windows(KpkCapture.State var0) {
      String var1 = windowFrom(var0) + "-" + windowTo(var0);
      return window2FromMin >= 0 && window2ToMin > window2FromMin ? var1 + ", " + clock(window2FromMin) + "-" + clock(window2ToMin) : var1;
   }

   public static String untilClock(KpkCapture.State var0) {
      return var0.phaseUntil() <= 0L
         ? windowFrom(var0)
         : DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT).format(Instant.ofEpochMilli(var0.phaseUntil()).atZone(ZoneId.of("Europe/Moscow")));
   }

   private static String clock(int var0) {
      int var1 = var0 % 1440;
      return String.format(Locale.ROOT, "%02d:%02d", var1 / 60, var1 % 60);
   }

   public static long declareOpensAt() {
      return declareOpensAt;
   }

   public static boolean declareOverride() {
      return declareOverride;
   }

   public static boolean declareClosed(long var0) {
      return declareOpensAt > 0L && var0 < declareOpensAt && !declareOverride;
   }

   public static String declareOpensText() {
      return DateTimeFormatter.ofPattern("HH:mm 'МСК' dd.MM.yyyy", Locale.ROOT).format(Instant.ofEpochMilli(declareOpensAt).atZone(ZoneId.of("Europe/Moscow")));
   }

   public static void setDeclareForTests(long var0, boolean var2) {
      declareOpensAt = var0;
      declareOverride = var2;
   }

   public static int neutralizeSeconds() {
      return neutralize;
   }

   public static boolean isBase(String var0) {
      return var0 != null && bases.contains(var0.toUpperCase(Locale.ROOT));
   }

   public static void setGridForTests(KpkCapture.Grid var0, boolean var1) {
      grid = var0;
      canChoose = var1;
   }

   public record Grid(int columns, int rows, byte[] owners) {
      public int owner(int var1, int var2) {
         return var1 >= 0 && var2 >= 0 && var1 < this.columns && var2 < this.rows ? this.owners[var2 * this.columns + var1] : 0;
      }
   }

   public record Result(String cell, long endedAt, int winner, int blue, int red, long nextDrawAt) {
      public static final KpkCapture.Result NONE = new KpkCapture.Result("", 0L, 0, 0, 0, 0L);
   }

   public record Sectors(
      int x0, int z0, int w, int h, byte[] owners, int seconds, int mine, int progress, int ox, int oz, int size, int maxX, int maxZ, int enemySeconds
   ) {
      public int owner(int var1) {
         return var1 >= 0 && var1 < this.owners.length ? this.owners[var1] : 0;
      }

      public double edgeX(int var1) {
         return var1 >= this.w ? this.maxX : this.ox + (double)var1 * this.size;
      }

      public double edgeZ(int var1) {
         return var1 >= this.h ? this.maxZ : this.oz + (double)var1 * this.size;
      }

      public int need(int var1) {
         return this.owner(var1) != 0 ? this.enemySeconds : this.seconds;
      }

      public int count(int var1) {
         int var2 = 0;

         for (byte var6 : this.owners) {
            if (var6 == var1) {
               var2++;
            }
         }

         return var2;
      }
   }

   public record Spot(String name, String title, boolean circle, double minX, double minZ, double maxX, double maxZ, int owner, int ctl) {
      public String label() {
         return this.title != null && !this.title.isBlank() ? this.title : this.name;
      }

      public String badge() {
         if (this.title != null && !this.title.isBlank()) {
            return this.title.substring(0, 1).toUpperCase(Locale.ROOT);
         } else {
            return this.name.isEmpty() ? "?" : this.name.substring(this.name.length() - 1).toUpperCase(Locale.ROOT);
         }
      }

      public boolean blue() {
         return this.owner == 1;
      }

      public boolean red() {
         return this.owner == 2;
      }
   }

   public record State(
      boolean active,
      String cell,
      double minX,
      double minZ,
      double maxX,
      double maxZ,
      int phase,
      long phaseUntil,
      long periodEnd,
      int day,
      int days,
      int scoreBlue,
      int scoreRed,
      int fromHour,
      int toHour,
      int captureSeconds,
      int scoreSeconds,
      int killScore,
      List<KpkCapture.Spot> spots,
      long offsetMs
   ) {
      public static final KpkCapture.State NONE = new KpkCapture.State(false, "", 0.0, 0.0, 0.0, 0.0, 0, 0L, 0L, 0, 0, 0, 0, 17, 22, 30, 10, 2, List.of(), 0L);

      public boolean fighting() {
         return this.active && (this.phase == 2 || this.phase == 3);
      }

      public boolean finals() {
         return this.active && this.phase == 3;
      }

      public long serverNow() {
         return System.currentTimeMillis() + this.offsetMs;
      }

      public long millisLeft() {
         return Math.max(0L, this.phaseUntil - this.serverNow());
      }

      public float blueShare() {
         int var1 = this.scoreBlue + this.scoreRed;
         return var1 <= 0 ? 0.5F : (float)this.scoreBlue / var1;
      }

      public boolean contains(double var1, double var3) {
         return this.active && var1 >= this.minX && var1 <= this.maxX && var3 >= this.minZ && var3 <= this.maxZ;
      }
   }
}
