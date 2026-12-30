package com.flpv.client.kpk.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;

public final class ResearchState {
   static boolean enabled = true;
   static boolean can;
   static boolean known;
   static long dollars;
   static int materials;
   static int points;
   static int battle;
   static boolean personal;
   static final List<ResearchState.Node> NODES = new ArrayList<>();
   static final Map<String, ResearchState.Tree> TREE = new HashMap<>();
   static int wipeDay;
   static String phaseName = "";
   static String result = "";
   static boolean resultOk;
   static boolean resultFresh;
   static int version;
   static final int[] TIER_COLOR = new int[]{-6642514, -7617718, -11751600, -14043402, -12616705, -5552196, -12342529, -16121};
   static final int[] KIND_COLOR = new int[]{-14043402, -12342529, -7617718, -1092784, -16121, -5011201};
   public static boolean org;
   private static long askedAt;

   private ResearchState() {
   }

   static boolean tree(ResearchState.Node var0) {
      return var0.branch() == 1 && var0.cls() >= 0;
   }

   static String tierLabel(ResearchState.Node var0) {
      return "УР. " + var0.cls() + (var0.unit().isEmpty() ? "" : " · " + var0.unit());
   }

   static int tierColor(ResearchState.Node var0) {
      return TIER_COLOR[Math.max(0, Math.min(TIER_COLOR.length - 1, var0.cls()))];
   }

   static int chainNeed(ResearchState.Node var0) {
      if (tree(var0) && var0.status() == 2 && var0.cls() >= 2) {
         boolean var1 = false;
         boolean var2 = false;

         for (ResearchState.Node var4 : NODES) {
            if (tree(var4) && var4.cls() == var0.cls() - 1) {
               boolean var5 = var4.unit().equals(var0.unit());
               if (var4.status() != 2) {
                  if (var5) {
                     return -1;
                  }

                  var2 = true;
               }

               var1 |= var5;
            }
         }

         return !var1 && var2 ? -1 : var0.cls() - 1;
      } else {
         return -1;
      }
   }

   static int treeOrder(ResearchState.Node var0) {
      return tree(var0) ? var0.cls() : 99;
   }

   static int kindColor(ResearchState.Node var0) {
      return KIND_COLOR[Math.max(0, Math.min(KIND_COLOR.length - 1, var0.cls()))];
   }

   static void reset() {
      known = false;
   }

   public static void ask(String var0, int var1) {
      long var2 = System.currentTimeMillis();
      if (var2 - askedAt >= 1000L) {
         askedAt = var2;
         AppsClient.send(var0, var1);
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         org = false;
      }

      if (var0 == 1) {
         personal = false;
         enabled = var1.readBoolean();
         can = var1.readBoolean();
         dollars = var1.readLong();
         materials = var1.readInt();
         points = var1.readInt();
         int var2 = Math.min(var1.readVarInt(), 600);
         NODES.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            NODES.add(
               new ResearchState.Node(
                  var1.readUtf(120),
                  var1.readByte(),
                  var1.readUtf(60),
                  var1.readUtf(80),
                  var1.readUtf(160),
                  var1.readByte(),
                  var1.readUtf(8),
                  var1.readByte(),
                  var1.readLong(),
                  var1.readInt(),
                  var1.readInt()
               )
            );
         }

         if (var1.isReadable(5)) {
            battle = var1.readInt();
            personal = var1.readBoolean();
         }

         TREE.clear();
         wipeDay = 0;
         phaseName = "";
         if (var1.isReadable(4)) {
            wipeDay = var1.readInt();
            phaseName = var1.readUtf(40);
            int var13 = Math.min(var1.readVarInt(), var2);
            int[][] var4 = new int[var13][];
            int[][] var5 = new int[var13][];
            boolean[] var6 = new boolean[var13];

            for (int var7 = 0; var7 < var13; var7++) {
               byte var8 = var1.readByte();
               if (var8 >= 0) {
                  var5[var7] = new int[]{var8, var1.readByte(), var1.readByte(), var1.readInt(), var1.readByte()};
                  var6[var7] = var1.readBoolean();
                  int var9 = Math.min(var1.readVarInt(), 64);
                  var4[var7] = new int[var9];

                  for (int var10 = 0; var10 < var9; var10++) {
                     var4[var7][var10] = var1.readVarInt();
                  }
               }
            }

            for (int var14 = 0; var14 < var13; var14++) {
               if (var5[var14] != null) {
                  ArrayList var15 = new ArrayList();

                  for (int var12 : var4[var14]) {
                     if (var12 >= 0 && var12 < NODES.size()) {
                        var15.add(NODES.get(var12).key());
                     }
                  }

                  TREE.put(
                     NODES.get(var14).key(),
                     new ResearchState.Tree(var5[var14][0], var5[var14][1], var5[var14][2], var5[var14][3], var5[var14][4], var6[var14], List.copyOf(var15))
                  );
               }
            }
         }

         known = true;
         version++;
      } else if (var0 == 2) {
         resultOk = var1.readBoolean();
         result = var1.readUtf(120);
         resultFresh = true;
      }
   }

   public record Node(String key, int branch, String name, String itemId, String nbt, int cls, String unit, int status, long dollars, int materials, int points) {
   }

   public record Tree(int col, int tier, int day, int mass, int seats, boolean all, List<String> parents) {
   }
}
