package com.flpv.client.ui;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public final class BlockLetters {
   private static final Map<Character, String[]> G = Map.ofEntries(
      Map.entry('Н', new String[]{"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}),
      Map.entry('А', new String[]{".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}),
      Map.entry('Т', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."}),
      Map.entry('О', new String[]{".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."}),
      Map.entry('Р', new String[]{"####.", "#...#", "#...#", "####.", "#....", "#....", "#...."}),
      Map.entry('С', new String[]{".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."}),
      Map.entry('И', new String[]{"#...#", "#...#", "#..##", "#.#.#", "##..#", "#...#", "#...#"}),
      Map.entry('Я', new String[]{".####", "#...#", "#...#", ".####", "..#.#", ".#..#", "#...#"}),
      Map.entry('Ч', new String[]{"#...#", "#...#", "#...#", ".####", "....#", "....#", "....#"}),
      Map.entry('В', new String[]{"####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."}),
      Map.entry('К', new String[]{"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"})
   );

   private BlockLetters() {
   }

   public static int cells(String var0) {
      return Math.max(0, var0.length() * 6 - 1);
   }

   public static void draw(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5, int var6) {
      for (int var7 = 0; var7 < 2; var7++) {
         float var8 = var7 == 0 ? var4 * 0.6F : 0.0F;
         int var9 = var7 == 0 ? var6 : var5;

         for (int var10 = 0; var10 < var1.length(); var10++) {
            String[] var11 = G.get(var1.charAt(var10));
            if (var11 != null) {
               float var12 = var2 + var10 * 6 * var4;

               for (int var13 = 0; var13 < 7; var13++) {
                  String var14 = var11[var13];
                  int var15 = -1;

                  for (int var16 = 0; var16 <= 5; var16++) {
                     boolean var17 = var16 < 5 && var14.charAt(var16) == '#';
                     if (var17 && var15 < 0) {
                        var15 = var16;
                     }

                     if (!var17 && var15 >= 0) {
                        fill(var0, var12 + var15 * var4 + var8, var3 + var13 * var4 + var8, (var16 - var15) * var4, var4, var9);
                        var15 = -1;
                     }
                  }
               }
            }
         }
      }
   }

   private static void fill(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      var0.fill(Math.round(var1), Math.round(var2), Math.round(var1 + var3), Math.round(var2 + var4), var5);
   }
}
