package com.flpv.optics.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PixelFont {
   public static final int ROWS = 10;
   private static final Map<Character, String[]> GLYPHS = Map.ofEntries(
      Map.entry('0', new String[]{"#######", "#######", "###.###", "###.###", "###.###", "###.###", "###.###", "###.###", "#######", "#######"}),
      Map.entry('1', new String[]{"..###", "#####", "#####", "..###", "..###", "..###", "..###", "..###", "..###", "..###"}),
      Map.entry('2', new String[]{"#######", "#######", "....###", "....###", "#######", "#######", "###....", "###....", "#######", "#######"}),
      Map.entry('3', new String[]{"#######", "#######", "....###", "....###", ".######", ".######", "....###", "....###", "#######", "#######"}),
      Map.entry(
         '4', new String[]{".....###.", "...#####.", "..######.", "..##.###.", ".###.###.", ".##..###.", "#########", "#########", ".....###.", ".....###."}
      ),
      Map.entry('5', new String[]{"#######", "#######", "###....", "###....", "#######", "#######", "....###", "....###", "#######", "#######"}),
      Map.entry('6', new String[]{"#######", "#######", "###....", "###....", "#######", "#######", "###.###", "###.###", "#######", "#######"}),
      Map.entry('7', new String[]{"#######", "#######", "....###", "....###", "....###", "....###", "....###", "....###", "....###", "....###"}),
      Map.entry('8', new String[]{"#######", "#######", "###.###", "###.###", ".#####.", "#######", "###.###", "###.###", "#######", "#######"}),
      Map.entry('9', new String[]{"#######", "#######", "###.###", "###.###", "#######", "#######", "....###", "....###", "#######", "#######"}),
      Map.entry('.', new String[]{"...", "...", "...", "...", "...", "...", "...", "###", "###", "###"}),
      Map.entry('-', new String[]{".....", ".....", ".....", ".....", "#####", "#####", ".....", ".....", ".....", "....."}),
      Map.entry('R', new String[]{"#######", "#######", "###.###", "###.###", "######.", "#######", "###.###", "###.###", "###.###", "###.###"}),
      Map.entry('A', new String[]{"#######", "#######", "###.###", "###.###", "#######", "#######", "###.###", "###.###", "###.###", "###.###"}),
      Map.entry('N', new String[]{"###..###", "###..###", "####.###", "####.###", "########", "########", "###.####", "###.####", "###..###", "###..###"}),
      Map.entry('G', new String[]{"#######", "#######", "###....", "###....", "###.###", "###.###", "###.###", "###.###", "#######", "#######"}),
      Map.entry('E', new String[]{"#######", "#######", "###....", "###....", "######.", "######.", "###....", "###....", "#######", "#######"}),
      Map.entry('S', new String[]{"#######", "#######", "###....", "###....", "#######", "#######", "....###", "....###", "#######", "#######"}),
      Map.entry('C', new String[]{"######", "######", "###...", "###...", "###...", "###...", "###...", "###...", "######", "######"}),
      Map.entry('L', new String[]{"###...", "###...", "###...", "###...", "###...", "###...", "###...", "###...", "######", "######"})
   );

   private PixelFont() {
   }

   public static boolean has(char var0) {
      return var0 == ' ' || GLYPHS.containsKey(Character.toUpperCase(var0));
   }

   public static int width(char var0) {
      if (var0 == ' ') {
         return 2;
      } else {
         String[] var1 = GLYPHS.get(Character.toUpperCase(var0));
         return var1 == null ? 0 : var1[0].length();
      }
   }

   public static int width(String var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.length(); var2++) {
         var1 += width(var0.charAt(var2)) + (var2 + 1 < var0.length() ? 1 : 0);
      }

      return var1;
   }

   public static boolean pixel(char var0, int var1, int var2) {
      String[] var3 = GLYPHS.get(Character.toUpperCase(var0));
      return var3 != null && var2 >= 0 && var2 < 10 && var1 >= 0 && var1 < var3[var2].length() && var3[var2].charAt(var1) == '#';
   }

   public static List<PixelFont.Run> runs(String var0) {
      ArrayList var1 = new ArrayList();
      int var2 = 0;

      for (int var3 = 0; var3 < var0.length(); var3++) {
         char var4 = var0.charAt(var3);
         String[] var5 = GLYPHS.get(Character.toUpperCase(var4));
         if (var5 != null) {
            for (int var6 = 0; var6 < 10; var6++) {
               int var7 = -1;
               String var8 = var5[var6];

               for (int var9 = 0; var9 <= var8.length(); var9++) {
                  boolean var10 = var9 < var8.length() && var8.charAt(var9) == '#';
                  if (var10 && var7 < 0) {
                     var7 = var9;
                  }

                  if (!var10 && var7 >= 0) {
                     var1.add(new PixelFont.Run(var2 + var7, var6, var9 - var7));
                     var7 = -1;
                  }
               }
            }
         }

         var2 += width(var4) + 1;
      }

      return var1;
   }

   public record Run(int column, int row, int length) {
   }
}
