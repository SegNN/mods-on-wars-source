package ru.frontpole.salut;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class Flp {
   static final boolean ON = ModList.get().isLoaded("flpv");
   static boolean broken;

   static boolean lighter(ItemStack s) {
      if (s.isEmpty()) {
         return false;
      } else {
         String id = String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
         return id.equals("flpv:lighter") || id.equals("minecraft:flint_and_steel");
      }
   }

   static boolean hasLighter(Player p) {
      if (!lighter(p.getOffhandItem()) && !p.isCreative()) {
         for (ItemStack s : p.getInventory().items) {
            if (lighter(s)) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   static void check() {
      if (ON) {
         try {
            FlpLink.check();
            Salut.LOG.info("[Salut] flpsvo подключён, продажа возможна");
         } catch (Throwable var1) {
            broken = true;
            Salut.LOG.error("[Salut] flpsvo изменился, ПРОДАЖА ЗАКРЫТА", var1);
         }
      }
   }

   static long dollars(ServerPlayer p) {
      return ON ? FlpLink.dollars(p) : 1000000L;
   }

   static int coins(ServerPlayer p) {
      return ON ? FlpLink.coins(p) : 10000;
   }

   static String payDollars(ServerPlayer p, int n, String what) {
      return ON ? FlpLink.payDollars(p, n, what) : null;
   }

   static String payCoins(ServerPlayer p, int n, String what) {
      return ON ? FlpLink.payCoins(p, n, what) : null;
   }

   static void backCoins(ServerPlayer p, int n, String what) {
      if (ON) {
         FlpLink.backCoins(p, n, what);
      }
   }

   static void log(ServerPlayer p, String what) {
      Salut.LOG.info("[Salut] {}: {}", p.getGameProfile().getName(), what);
      if (ON) {
         try {
            FlpLink.log(p, what);
         } catch (Throwable var3) {
         }
      }
   }

   static boolean nearSanta(ServerPlayer p) {
      return !ON || FlpLink.nearSanta(p);
   }

   static String zone(ServerPlayer p, Vec3 at) {
      if (!ON) {
         return null;
      } else {
         try {
            return FlpLink.zone(p, at);
         } catch (Throwable var3) {
            return null;
         }
      }
   }
}
