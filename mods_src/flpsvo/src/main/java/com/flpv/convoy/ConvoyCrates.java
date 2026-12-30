package com.flpv.convoy;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVResearch;
import com.flpv.ivf.IvfFleet;
import com.flpv.supplier.FLPVSupplier;
import com.tacz.guns.api.TimelessAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ConvoyCrates {
   public static final int POP_TICKS = 200;
   private static final String[] ARMORED = new String[]{
      "bradley", "abrams", "maxxpro", "tigr", "scorpion", "brdm", "bmp", "btr", "t72", "t80", "t90", "m113", "stryker", "lav", "apc", "tank", "ifv"
   };
   private static final String[] NO_CARGO = new String[]{"pitbike", "quad", "scout", "motorcycle", "bike"};
   static final long GUARD_MAX_TICKS = 84000L;

   private ConvoyCrates() {
   }

   public static boolean unarmoured(String var0) {
      IvfFleet.Model var1 = IvfFleet.model(var0);
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.vehicleClass() == null ? "" : var1.vehicleClass().toUpperCase(Locale.ROOT);
         if (!var2.equals("LIGHT") && !var2.equals("TRUCK")) {
            return false;
         } else {
            String var3 = (var1.family() == null ? "" : var1.family()).toLowerCase(Locale.ROOT);
            String var4 = var0.toLowerCase(Locale.ROOT);

            for (String var8 : ARMORED) {
               if (var3.contains(var8) || var4.contains(var8)) {
                  return false;
               }
            }

            for (String var12 : NO_CARGO) {
               if (var3.contains(var12) || var4.contains(var12)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   static int pickCarrier(List<FLPVConvoys.Vehicle> var0, Random var1) {
      ArrayList<Integer> var2 = new ArrayList<>();

      for (int var3 = 0; var3 < var0.size(); var3++) {
         if (unarmoured(((FLPVConvoys.Vehicle)var0.get(var3)).model)) {
            var2.add(var3);
         }
      }

      return var2.isEmpty() ? -1 : var2.get(var1.nextInt(var2.size()));
   }

   public static List<FLPVArsenal.Gun> gunPool(ConvoySide var0) {
      FLPVTeam var1 = ConvoyProtection.teamOf(var0);
      ArrayList<FLPVArsenal.Gun> var2 = new ArrayList<>();

      for (FLPVArsenal.Gun var4 : FLPVArsenal.side(var1.configName())) {
         if (var4.tier() >= 1 && var4.tier() <= 5) {
            var2.add(var4);
         }
      }

      ArrayList<FLPVArsenal.Gun> var8 = new ArrayList<>();

      for (FLPVArsenal.Gun var5 : var2) {
         try {
            if (TimelessAPI.getCommonGunIndex(new ResourceLocation(var5.gunId())).isPresent()) {
               var8.add(var5);
            }
         } catch (Throwable var7) {
         }
      }

      return var8.isEmpty() ? var2 : var8;
   }

   private static boolean researched(FLPVTeam var0, FLPVArsenal.Gun var1) {
      try {
         FLPVResearch.Node var2 = FLPVResearch.nodeOf(FLPVArsenal.factoryEntry(var1), var0);
         return var2 != null && FLPVResearch.nodeOpen(var0, var2);
      } catch (Throwable var3) {
         return false;
      }
   }

   static List<FLPVArsenal.Gun> pickGuns(ConvoySide var0, Random var1) {
      FLPVTeam var2 = ConvoyProtection.teamOf(var0);
      ArrayList<FLPVArsenal.Gun> var3 = new ArrayList<>(gunPool(var0));
      ArrayList<FLPVArsenal.Gun> var4 = new ArrayList<>();
      int var5 = 1 + var1.nextInt(3);

      while (var4.size() < var5 && !var3.isEmpty()) {
         int var6 = 0;
         int[] var7 = new int[var3.size()];

         for (int var8 = 0; var8 < var7.length; var8++) {
            var7[var8] = researched(var2, (FLPVArsenal.Gun)var3.get(var8)) ? 3 : 1;
            var6 += var7[var8];
         }

         int var10 = var1.nextInt(var6);
         int var9 = 0;

         while (var10 >= var7[var9]) {
            var10 -= var7[var9++];
         }

         var4.add((FLPVArsenal.Gun)var3.remove(var9));
      }

      return var4;
   }

   static List<FLPVArsenal.Gun> pickExtraGuns(List<FLPVArsenal.Gun> var0, Random var1) {
      FLPVConvoys.Config var2 = FLPVConvoys.config();
      int var3 = Math.max(0, var2.crateExtraGunKindsMin);
      int var4 = Math.max(var3, var2.crateExtraGunKindsMax);
      int var5 = var3 + (var4 > var3 ? var1.nextInt(var4 - var3 + 1) : 0);
      ArrayList<FLPVArsenal.Gun> var6 = new ArrayList<>();

      for (FLPVArsenal.Gun var8 : gunPool(ConvoySide.ISIL)) {
         boolean var9 = false;

         for (FLPVArsenal.Gun var11 : var0) {
            if (var11.gunId().equals(var8.gunId())) {
               var9 = true;
            }
         }

         if (!var9 && researched(FLPVTeam.RED, var8)) {
            var6.add(var8);
         }
      }

      ArrayList var12 = new ArrayList();

      while (var12.size() < var5 && !var6.isEmpty()) {
         var12.add((FLPVArsenal.Gun)var6.remove(var1.nextInt(var6.size())));
      }

      return var12;
   }

   public static List<ItemStack> goods(ConvoySide var0, Random var1) {
      ArrayList<ItemStack> var2 = new ArrayList<>();
      ArrayList<String> var3 = new ArrayList<>();
      ArrayList<FLPVArsenal.Gun> var4 = new ArrayList<>(pickGuns(var0, var1));
      var4.addAll(pickExtraGuns(var4, var1));

      for (FLPVArsenal.Gun var6 : var4) {
         ItemStack var7 = FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var6), 1);
         if (!var7.isEmpty()) {
            var2.add(var7);
         }

         if (!var3.contains(var6.ammo())) {
            var3.add(var6.ammo());
         }
      }

      for (String var10 : var3) {
         ItemStack var12 = FLPVFactoryCatalog.buildStack(FLPVArsenal.ammoEntry(var10, var10), 1);
         if (!var12.isEmpty()) {
            var12.setCount(Math.min(var12.getMaxStackSize(), 60 + var1.nextInt(61)));
            var2.add(var12);
         }
      }

      FLPVConvoys.Config var9 = FLPVConvoys.config();
      int var11 = Math.max(0, var9.crateCigarettesMin);
      int var13 = Math.max(var11, var9.crateCigarettesMax);
      add(var2, "flpv:cigarette", var11 + (var13 > var11 ? var1.nextInt(var13 - var11 + 1) : 0));
      add(var2, "minecraft:baked_potato", 16 + var1.nextInt(17));
      add(var2, "minecraft:apple", 8 + var1.nextInt(17));
      return var2;
   }

   private static void add(List<ItemStack> var0, String var1, int var2) {
      ResourceLocation var3 = ResourceLocation.tryParse(var1);
      if (var3 != null && BuiltInRegistries.ITEM.containsKey(var3)) {
         Item var4 = (Item)BuiltInRegistries.ITEM.get(var3);
         int var5 = var2;

         while (var5 > 0) {
            ItemStack var6 = new ItemStack(var4);
            int var7 = Math.min(var5, var6.getMaxStackSize());
            var6.setCount(var7);
            var0.add(var6);
            var5 -= var7;
         }
      }
   }

   static ConvoyCrates.Guard guardOver(MinecraftServer var0, ConvoyRuntime.Active var1) {
      long var2 = var1.waiting ? FLPVConvoys.config().waitMinutes * 1200L : 84000L;
      if (var0.getTickCount() - var1.guardTick > var2) {
         return ConvoyCrates.Guard.TIME_OVER;
      } else if (!var1.crateOut) {
         return ConvoyCrates.Guard.GOING;
      } else if (FLPVSupplier.convoyCrateState(var1.crateOrder) == 1) {
         var1.crateGoneSeconds = 0;
         return ConvoyCrates.Guard.GOING;
      } else {
         return ++var1.crateGoneSeconds >= 3 ? ConvoyCrates.Guard.TAKEN : ConvoyCrates.Guard.GOING;
      }
   }

   static boolean crateLies(ConvoyRuntime.Active var0) {
      return var0.crateGoods != null && var0.crateOut && FLPVSupplier.convoyCrateState(var0.crateOrder) == 1;
   }

   static void popForWait(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      if (var2.crateGoods != null && !var2.crateOut) {
         Entity var3 = var2.crateCarrier;
         boolean var4 = var3 == null || var3.isRemoved() || IvfFleet.isWreck(var3) || IvfFleet.isDestroyed(var3);
         if (!var4) {
            var2.crateLast = var3.position();
         }

         pop(var0, var1, var2, var4, true);
      }
   }

   static void tick(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2) {
      if (var2.crateGoods != null && !var2.crateOut) {
         Entity var3 = var2.crateCarrier;
         if (var3 != null || !var2.crateAwaitsVehicle() || var2.stalled) {
            boolean var4 = var3 == null
               || (var3.isRemoved() ? ConvoyScheduler.isGone(var3) || IvfFleet.isWreck(var3) : IvfFleet.isWreck(var3) || IvfFleet.isDestroyed(var3));
            if (!var4 && !var3.isRemoved()) {
               var2.crateLast = var3.position();
            }

            boolean var5 = var2.stalled || var2.drive != null && var2.drive.halted() && var2.drive.blockedTicks() >= 200 && var2.drive.enemySeen();
            if (var4 || var5) {
               pop(var0, var1, var2, var4 || var3 == null || var3.isRemoved(), true);
            }
         }
      }
   }

   private static void pop(MinecraftServer var0, ServerLevel var1, ConvoyRuntime.Active var2, boolean var3, boolean var4) {
      Entity var5 = var2.crateCarrier;
      Vec3 var6 = var2.crateLast;
      if (var6 != null) {
         if (!var3) {
            float var7 = IvfFleet.headingYawFast(var5);
            double var8 = Math.toRadians(Float.isNaN(var7) ? var5.getYRot() : var7);
            String var10 = IvfFleet.modelId(var5);
            double var11 = var10 != null && !var10.isEmpty() ? IvfFleet.size(var10)[2] : 6.0;
            double var13 = var11 * 0.5 + 1.6;
            var6 = var6.add(Math.sin(var8) * var13, 0.5, -Math.cos(var8) * var13);
         } else {
            var6 = var6.add(0.0, 0.5, 0.0);
         }

         if (var1.getChunkSource().getChunkNow((int)Math.floor(var6.x) >> 4, (int)Math.floor(var6.z) >> 4) != null) {
            int var16 = FLPVSupplier.makeConvoyCrate(var0, var1, var6, var2.crateGoods, var2.side.title());
            if (var16 > 0) {
               var2.crateOut = true;
               var2.crateOrder = var16;
               FLPV.LOGGER
                  .info(
                     "Convoys: {} {}: the crate (order {}) is out at {} {} {} ({})",
                     new Object[]{
                        var2.side.id(),
                        var2.shortId(),
                        var16,
                        (int)var6.x,
                        (int)var6.y,
                        (int)var6.z,
                        var3 ? "the vehicle is destroyed" : "the column stands"
                     }
                  );
               if (var4 && var2.drive != null) {
                  var2.drive.guard(var6);
                  var2.guarding = true;
                  var2.guardTick = var0.getTickCount();
                  var2.crateGoneSeconds = 0;
               }
            }
         }
      }
   }

   static void onCleanup(MinecraftServer var0, ConvoyRuntime.Active var1, boolean var2) {
      if (var1.crateGoods != null) {
         try {
            if (var2) {
               ServerLevel var3 = var0.getLevel(var1.dim);
               if (!var1.crateOut && var3 != null) {
                  Entity var4 = var1.crateCarrier;
                  pop(var0, var3, var1, var4 == null || var4.isRemoved() || IvfFleet.isWreck(var4) || IvfFleet.isDestroyed(var4), false);
               }

               return;
            }

            if (var1.crateOut && var1.crateOrder > 0 && FLPVSupplier.convoyCrateFree(var1.crateOrder)) {
               FLPVSupplier.removeConvoyCrate(var0, var1.crateOrder);
            }
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("Convoys: the crate of {} could not be removed: {}", var1.shortId(), var5.toString());
         }
      }
   }

   static enum Guard {
      GOING,
      TAKEN,
      TIME_OVER;
   }
}
