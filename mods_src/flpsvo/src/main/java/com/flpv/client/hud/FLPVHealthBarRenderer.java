package com.flpv.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FLPVHealthBarRenderer {
   private static final int WHITE = -1;
   private static final int RED = -46532;
   private static final int RED_TRAIL = -1754827;
   private static final int BAR_EMPTY = 956301311;
   private static final int PLATE = -10505293;
   private static final int PLATE_TRACK = 811578291;
   private static final int PLATE_SPENT = -10398652;
   private static final int FOOD = -2056144;
   private static final int FOOD_TRACK = 820027440;
   private static float displayedHp = 20.0F;
   private static float trailingHp = 20.0F;
   private static float lastHp = 20.0F;
   private static float damageFlash = 0.0F;
   private static long lastDamageTime = 0L;
   private static float displayedPlate = -1.0F;

   private FLPVHealthBarRenderer() {
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      LocalPlayer var5 = var0.player;
      if (var5 != null && !var5.isSpectator() && !var5.isCreative()) {
         if (var5.getVehicle() == null || var5.getVehicle() instanceof LivingEntity) {
            float var6 = Math.max(1.0F, var5.getMaxHealth());
            float var7 = Math.max(0.0F, Math.min(var6, var5.getHealth()));
            if (var7 < lastHp - 0.01F) {
               damageFlash = 1.0F;
               lastDamageTime = System.currentTimeMillis();
            }

            lastHp = var7;
            float var8 = Math.max(0.05F, Math.min(0.35F, var4 * 0.25F));
            displayedHp = displayedHp + (var7 - displayedHp) * var8;
            if (Math.abs(displayedHp - var7) < 0.05F) {
               displayedHp = var7;
            }

            long var9 = System.currentTimeMillis() - lastDamageTime;
            if (var9 > 280L) {
               trailingHp = trailingHp + (var7 - trailingHp) * 0.12F;
               if (Math.abs(trailingHp - var7) < 0.05F) {
                  trailingHp = var7;
               }
            }

            if (trailingHp < var7) {
               trailingHp = var7;
            }

            damageFlash = Math.max(0.0F, damageFlash - 0.022F);
            byte var11 = 122;
            byte var12 = 34;
            byte var13 = 8;
            int var14 = BattleHud.height() - 8 - var12;
            BattleHud.push(var1);
            BattleHud.plate(
               var1,
               var13,
               var14,
               var11,
               var12,
               mix(-385875969, -46532, damageFlash),
               damageFlash > 0.05F ? mix(620756991, -1426109892, damageFlash) : 620756991
            );
            int var15 = mix(-1, -46532, damageFlash);
            drawHeart(var1, var13 + 8, var14 + 6, var15);
            int var16 = (int)Math.ceil(var7);
            int var17 = Math.round(var6);
            int var18 = var7 <= 5.0F && damageFlash < 0.05F ? mix(-1, -46532, (float)(Math.sin(System.currentTimeMillis() * 0.008) * 0.25 + 0.25)) : var15;
            String var19 = String.valueOf(var16);
            BattleHud.text(var1, var19, var13 + 22, var14 + 6, var18, false);
            int var20 = BattleHud.width(var19) + 1;
            String var21 = "/" + var17;
            BattleHud.small(var1, var21, var13 + 22 + var20, var14 + 6 + BattleHud.smallDrop(), -1194277193, false);
            float[] var22 = plates(var5);
            if (var22 == null) {
               displayedPlate = -1.0F;
            } else {
               displayedPlate = displayedPlate < 0.0F ? var22[0] : displayedPlate + (var22[0] - displayedPlate) * var8;
               if (Math.abs(displayedPlate - var22[0]) < 0.05F) {
                  displayedPlate = var22[0];
               }

               int var23 = Math.round(var22[0]);
               String var24 = "+" + var23;
               BattleHud.text(var1, var24, var13 + 22 + var20 + BattleHud.smallWidth(var21) + 5, var14 + 6, var23 > 0 ? -10505293 : -10398652, false);
            }

            int var39 = var13 + 8;
            int var40 = var11 - 16;
            byte var25 = 5;
            int var26 = var14 + 18;
            if (var22 != null) {
               int var27 = var26 - 3;
               float var28 = Math.max(0.0F, Math.min(1.0F, displayedPlate / var22[1]));
               var1.fill(var39, var27, var39 + var40, var27 + 2, 811578291);
               int var29 = Math.round(var40 * var28);
               if (var29 > 0) {
                  var1.fill(var39, var27, var39 + var29, var27 + 2, -10505293);
               }
            }

            float var41 = Math.max(0.0F, Math.min(1.0F, displayedHp / var6));
            float var42 = Math.max(var41, Math.min(1.0F, trailingHp / var6));
            drawBarPart(var1, var39, var26, var40, var25, var40, 956301311);
            int var43 = Math.round(var40 * var42);
            int var30 = Math.round(var40 * var41);
            if (var43 > var30) {
               drawBarPart(var1, var39, var26, var40, var25, var43, -1754827);
            }

            if (var30 > 0) {
               drawBarPart(var1, var39, var26, var40, var25, var30, var15);
            }

            int var31 = Math.max(0, Math.min(20, var5.getFoodData().getFoodLevel()));
            boolean var32 = var31 <= 3;
            int var33 = var32 ? mix(-2056144, -46532, (float)(Math.sin(System.currentTimeMillis() * 0.008) * 0.5 + 0.5)) : -2056144;
            int var34 = var26 + var25 + 2;
            var1.fill(var39, var34, var39 + var40, var34 + 2, 820027440);
            int var35 = Math.round(var40 * var31 / 20.0F);
            if (var35 > 0) {
               var1.fill(var39, var34, var39 + var35, var34 + 2, var33);
            }

            String var36 = String.valueOf(var31);
            int var37 = BattleHud.width(var36);
            int var38 = var13 + var11 - 8;
            BattleHud.text(var1, var36, var38 - var37, var14 + 6, var33, false);
            drawDrumstick(var1, var38 - var37 - 9, var14 + 6, var33);
            BattleHud.pop(var1);
            RenderSystem.disableBlend();
         }
      }
   }

   static float[] plates(Player var0) {
      try {
         ItemStack var1 = var0.getItemBySlot(EquipmentSlot.CHEST);
         if (!var1.isEmpty() && var1.hasTag()) {
            CompoundTag var2 = var1.getTag();
            if (var2 != null && var2.contains("PlateData", 10)) {
               CompoundTag var3 = var2.getCompound("PlateData");
               float var4 = 0.0F;
               float var5 = 0.0F;

               for (String var9 : new String[]{"FrontPlate", "BackPlate"}) {
                  if (var3.contains(var9, 10)) {
                     CompoundTag var10 = var3.getCompound(var9);
                     float var11 = var10.getFloat("MaxDurability");
                     if (!(var11 <= 0.0F)) {
                        var5 += var11;
                        var4 += Math.max(0.0F, Math.min(var11, var10.getFloat("CurrentDurability")));
                     }
                  }
               }

               return var5 > 0.0F ? new float[]{var4, var5} : null;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Throwable var12) {
         return null;
      }
   }

   private static void drawBarPart(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.fill(var1, var2, var1 + Math.min(var3, var5), var2 + var4, var6);
   }

   private static int mix(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = Math.round((var0 >>> 24 & 0xFF) * (1.0F - var2) + (var1 >>> 24 & 0xFF) * var2);
      int var4 = Math.round((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2);
      int var5 = Math.round((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2);
      int var6 = Math.round((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }

   private static void drawDrumstick(GuiGraphics var0, int var1, int var2, int var3) {
      String[] var4 = new String[]{"..XXX..", ".XXXXX.", ".XXXXX.", ".XXXXX.", "..XXX..", "...X...", "..X.X..", "...X..."};

      for (int var5 = 0; var5 < var4.length; var5++) {
         for (int var6 = 0; var6 < 7; var6++) {
            if (var4[var5].charAt(var6) == 'X') {
               var0.fill(var1 + var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var3);
            }
         }
      }
   }

   private static void drawHeart(GuiGraphics var0, int var1, int var2, int var3) {
      String[] var4 = new String[]{".XX...XX.", "XXXX.XXXX", "XXXXXXXXX", "XXXXXXXXX", ".XXXXXXX.", "..XXXXX..", "...XXX...", "....X...."};

      for (int var5 = 0; var5 < var4.length; var5++) {
         for (int var6 = 0; var6 < 9; var6++) {
            if (var4[var5].charAt(var6) == 'X') {
               var0.fill(var1 + var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var3);
            }
         }
      }
   }
}
