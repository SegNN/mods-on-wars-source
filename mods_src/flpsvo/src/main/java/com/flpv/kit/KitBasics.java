package com.flpv.kit;

import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVTeams;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class KitBasics {
   public static final List<KitSlot> SLOTS = List.of(KitSlot.HEADGEAR, KitSlot.JACKET, KitSlot.VEST, KitSlot.GLOVES, KitSlot.PANTS, KitSlot.BOOTS);

   private KitBasics() {
   }

   private static String id(KitSlot var0, KitFaction var1) {
      boolean var2 = var1 == KitFaction.RF;

      return switch (var0) {
         case HEADGEAR -> var2 ? "kit_helmet_6b47" : "kit_helmet_mich";
         case JACKET -> var2 ? "kit_jacket_vkpo" : "kit_jacket_ubacs";
         case VEST -> var2 ? "kit_vest_6b23" : "kit_vest_jpc";
         case GLOVES -> "kit_gloves";
         case PANTS -> var2 ? "kit_pants_vkpo" : "kit_pants_g3";
         case BOOTS -> "kit_boots_combat";
         default -> "";
      };
   }

   public static KitCatalog.Entry of(KitSlot var0, KitFaction var1, boolean var2) {
      KitCatalog.Entry var3 = KitCatalog.find(var0, new ResourceLocation("flpv", id(var0, var1)));
      if (var3 != null && var3.item() != null && KitCatalog.openTo(var3, var1, var2)) {
         return var3;
      } else {
         for (KitCatalog.Entry var5 : KitCatalog.of(var0)) {
            if (var5.item() != null && !KitCatalog.restricted(var5) && KitCatalog.openTo(var5, var1, var2)) {
               return var5;
            }
         }

         return null;
      }
   }

   public static ItemStack loot(FLPVTeam var0, RandomSource var1) {
      return piece(var1.nextBoolean() ? KitSlot.VEST : KitSlot.HEADGEAR, var0, var1);
   }

   public static ItemStack piece(KitSlot var0, FLPVTeam var1, RandomSource var2) {
      KitFaction var3 = KitFaction.of(var1);
      KitCatalog.Entry var4 = of(var0, var3, false);
      if (var2 != null) {
         List var5 = KitCatalog.of(var0).stream().filter(var1x -> var1x.piece() != null && var1x.faction() == var3).toList();
         if (!var5.isEmpty()) {
            var4 = (KitCatalog.Entry)var5.get(var2.nextInt(var5.size()));
         }
      }

      if (var4 != null && var4.item() != null) {
         List var6 = KitCatalog.camos(var4, var3, false);
         return KitServer.make(var4.item(), var6.isEmpty() ? null : (KitCamo)var6.get(0));
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static KitFaction side(ServerPlayer var0) {
      return KitFaction.of(FLPVTeams.teamOf(var0));
   }

   public static boolean worn(ServerPlayer var0, KitSlot var1) {
      return (var1 == KitSlot.JACKET || var1 == KitSlot.PANTS) && KitServer.wears(var0, KitSlot.UNIFORM, false) ? true : KitServer.wears(var0, var1, true);
   }

   public static int wornCount(ServerPlayer var0) {
      int var1 = 0;

      for (KitSlot var3 : SLOTS) {
         if (worn(var0, var3)) {
            var1++;
         }
      }

      return var1;
   }

   public static boolean hasVest(ServerPlayer var0) {
      if (worn(var0, KitSlot.VEST)) {
         return true;
      } else {
         for (KitCatalog.Entry var2 : KitCatalog.of(KitSlot.VEST)) {
            if (KitStock.countAll(var0.getUUID(), var2.id()) > 0) {
               return true;
            }
         }

         return false;
      }
   }

   public static int vestPrice(ServerPlayer var0) {
      KitCatalog.Entry var1 = of(KitSlot.VEST, side(var0), KitServer.pmc(var0));
      return var1 == null ? 0 : KitShop.price(var0, var1);
   }

   private static ItemStack plated(KitFaction var0) {
      for (KitCatalog.Entry var2 : KitCatalog.of(KitSlot.VEST)) {
         if (var2.item() == FLPVKit.VEST_CARRIER.get()) {
            List var3 = KitCatalog.camos(var2, var0, false);
            ItemStack var4 = KitServer.make(var2.item(), var3.isEmpty() ? null : (KitCamo)var3.get(0));
            KitFp.fillPlates(var4);
            return var4;
         }
      }

      return ItemStack.EMPTY;
   }

   public static int dress(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      int var2 = 0;

      for (KitSlot var4 : SLOTS) {
         if (!worn(var0, var4)) {
            ItemStack var5 = var4 == KitSlot.VEST ? plated(KitFaction.of(var1)) : piece(var4, var1, null);
            if (!var5.isEmpty()) {
               KitData.markLocker(var5);
               if (var4.kind == KitSlot.Kind.ARMOR) {
                  var0.setItemSlot(var4.armor, var5);
               } else {
                  KitServer.curio(var0, var4).ifPresent(var1x -> var1x.getStacks().setStackInSlot(0, var5));
               }

               if (worn(var0, var4)) {
                  var2++;
               }
            }
         }
      }

      return var2;
   }

   public static void issue(ServerPlayer var0, boolean var1) {
      KitFaction var2 = side(var0);
      boolean var3 = KitServer.pmc(var0);

      for (KitSlot var5 : SLOTS) {
         if (var5 != KitSlot.VEST || var1 && !hasVest(var0)) {
            KitCatalog.Entry var6 = of(var5, var2, var3);
            if (var6 != null && KitCatalog.counted(var6) && !worn(var0, var5) && KitStock.countAll(var0.getUUID(), var6.id()) <= 0) {
               List var7 = KitCatalog.camos(var6, var2, var3);
               KitStock.add(var0.getUUID(), KitStock.key(var6.id(), var7.isEmpty() ? null : (KitCamo)var7.get(0)), 1);
            }
         }
      }

      KitServer.syncStock(var0);
   }
}
