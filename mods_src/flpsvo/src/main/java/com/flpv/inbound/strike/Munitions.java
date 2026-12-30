package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.registry.ModItems;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.PlayerInvWrapper;
import org.jetbrains.annotations.Nullable;

public final class Munitions {
   private Munitions() {
   }

   public static Item warhead() {
      return (Item)ModItems.NUCLEAR_WARHEAD.get();
   }

   public static int perItem(Item var0) {
      for (WeaponType var4 : WeaponType.values()) {
         WeaponSpec.Munition var5 = var4.spec().munition();
         if (var5.item().get() == var0) {
            return var5.rounds();
         }
      }

      return 1;
   }

   public static int left(ItemStack var0, int var1) {
      Integer var2 = ModDataComponents.rounds(var0, 0);
      return var2 == null ? var1 : Mth.clamp(var2, 1, var1);
   }

   public static ItemStack pack(Item var0, int var1, int var2) {
      ItemStack var3 = new ItemStack(var0);
      setLeft(var3, var1, var2);
      return var3;
   }

   private static void setLeft(ItemStack var0, int var1, int var2) {
      if (var2 >= var1) {
         ModDataComponents.removeRounds(var0);
      } else {
         ModDataComponents.setRounds(var0, var2);
      }
   }

   public static Munitions.Store of(final ServerPlayer var0) {
      final PlayerInvWrapper var1 = new PlayerInvWrapper(var0.getInventory());
      return new Munitions.Store() {
         @Override
         public IItemHandlerModifiable items() {
            return var1;
         }

         @Override
         public void put(ItemStack var1x) {
            if (this.keeps()) {
               var0.getInventory().placeItemBackInInventory(var1x);
            } else {
               var0.drop(var1x, true, false);
            }
         }

         @Override
         public boolean keeps() {
            return Munitions.keeps(var0);
         }
      };
   }

   public static int held(IItemHandler var0, Item var1, int var2) {
      long var3 = 0L;

      for (int var5 = 0; var5 < var0.getSlots(); var5++) {
         ItemStack var6 = var0.getStackInSlot(var5);
         if (var6.is(var1)) {
            var3 += (long)var6.getCount() * left(var6, var2);
         }
      }

      return (int)Math.min(var3, 2147483647L);
   }

   @Nullable
   public static MutableComponent shortage(IItemHandler var0, Munitions.Bill var1) {
      WeaponSpec.Munition var2 = var1.weapon().spec().munition();
      MutableComponent var3 = shortage(var0, var2.item().get(), var2.rounds(), var1.shots());
      return var3 != null ? var3 : shortage(var0, warhead(), 1, var1.warheads());
   }

   @Nullable
   private static MutableComponent shortage(IItemHandler var0, Item var1, int var2, int var3) {
      if (var3 <= 0) {
         return null;
      } else {
         int var4 = held(var0, var1, var2);
         if (var4 >= var3) {
            return null;
         } else {
            return var2 > 1
               ? Component.translatable("inbound.munitions.short.rounds", new Object[]{var1.getDescription(), var3, var4, var2})
               : Component.translatable("inbound.munitions.short", new Object[]{var1.getDescription(), var3, var4});
         }
      }
   }

   @Nullable
   public static MutableComponent pay(Munitions.Store var0, Munitions.Bill var1) {
      MutableComponent var2 = shortage(var0.items(), var1);
      if (var2 != null) {
         return var2;
      } else {
         WeaponSpec.Munition var3 = var1.weapon().spec().munition();
         take(var0, var3.item().get(), var3.rounds(), var1.shots());
         take(var0, warhead(), 1, var1.warheads());
         return null;
      }
   }

   public static boolean pay(ServerPlayer var0, Munitions.Bill var1) {
      MutableComponent var2 = pay(of(var0), var1);
      if (var2 != null) {
         var0.displayClientMessage(var2.withStyle(ChatFormatting.RED), true);
      }

      return var2 == null;
   }

   private static void take(Munitions.Store var0, Item var1, int var2, int var3) {
      IItemHandlerModifiable var4 = var0.items();

      for (int var5 = 0; var5 < 3; var5++) {
         boolean var6 = var5 == 0;

         for (int var7 = 0; var7 < var4.getSlots() && var3 > 0; var7++) {
            ItemStack var8 = var4.getStackInSlot(var7);
            if (var8.is(var1) && ModDataComponents.hasRounds(var8) == var6 && (var5 != 1 || var8.getCount() <= 1)) {
               var8 = var8.copy();
               int var9 = left(var8, var2);
               ItemStack var10 = ItemStack.EMPTY;

               while (var3 > 0 && !var8.isEmpty()) {
                  if (var3 >= var9) {
                     var8.shrink(1);
                     var3 -= var9;
                  } else if (var8.getCount() == 1) {
                     setLeft(var8, var2, var9 - var3);
                     var3 = 0;
                  } else {
                     var8.shrink(1);
                     var10 = pack(var1, var2, var9 - var3);
                     var3 = 0;
                  }
               }

               var4.setStackInSlot(var7, var8);
               if (!var10.isEmpty()) {
                  var0.put(var10);
               }
            }
         }
      }

      if (var3 > 0) {
         throw new IllegalStateException("took fewer rounds than checked: short by " + var3);
      }
   }

   public static void refund(Munitions.Store var0, Munitions.Bill var1) {
      WeaponSpec.Munition var2 = var1.weapon().spec().munition();
      give(var0, var2.item().get(), var2.rounds(), var1.shots());
      give(var0, warhead(), 1, var1.warheads());
   }

   private static void refund(ServerPlayer var0, Munitions.Bill var1) {
      WeaponSpec.Munition var2 = var1.weapon().spec().munition();
      refunded(var0, var2.item().get(), var2.rounds(), var1.shots());
      refunded(var0, warhead(), 1, var1.warheads());
      refund(of(var0), var1);
      if (!keeps(var0)) {
         var0.sendSystemMessage(Component.translatable("inbound.munitions.refunded.dead").withStyle(ChatFormatting.GRAY));
      }
   }

   private static void refunded(ServerPlayer var0, Item var1, int var2, int var3) {
      if (var3 > 0) {
         var0.sendSystemMessage(
            (var2 > 1
                  ? Component.translatable("inbound.munitions.refunded.rounds", new Object[]{var1.getDescription(), var3})
                  : Component.translatable("inbound.munitions.refunded", new Object[]{var1.getDescription(), var3}))
               .withStyle(ChatFormatting.GRAY)
         );
      }
   }

   private static boolean keeps(ServerPlayer var0) {
      return var0.isAlive() || var0.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
   }

   public static void refund(Collection<? extends ServerPlayer> var0, @Nullable UUID var1, Munitions.Bill var2, String var3) {
      if (var1 != null && (var2.shots() > 0 || var2.warheads() > 0)) {
         for (ServerPlayer var5 : var0) {
            if (var5.getUUID().equals(var1)) {
               refund(var5, var2);
               Inbound.LOG
                  .info(
                     "Munitions refund ({}): {} ×{}{} — {}",
                     new Object[]{
                        var3,
                        var2.weapon().getSerializedName(),
                        var2.shots(),
                        var2.warheads() > 0 ? ", nuclear warheads ×" + var2.warheads() : "",
                        var5.getGameProfile().getName()
                     }
                  );
               return;
            }
         }

         Inbound.LOG
            .info(
               "Munitions refund ({}): {} ×{}{} not returned — owner {} is offline",
               new Object[]{var3, var2.weapon().getSerializedName(), var2.shots(), var2.warheads() > 0 ? ", nuclear warheads ×" + var2.warheads() : "", var1}
            );
      }
   }

   private static void give(Munitions.Store var0, Item var1, int var2, int var3) {
      if (var3 > 0) {
         IItemHandlerModifiable var4 = var0.items();
         if (var2 > 1 && var0.keeps()) {
            for (int var5 = 0; var5 < var4.getSlots() && var3 > 0; var5++) {
               ItemStack var6 = var4.getStackInSlot(var5);
               if (var6.is(var1) && var6.getCount() == 1 && ModDataComponents.hasRounds(var6)) {
                  int var7 = left(var6, var2);
                  int var8 = Math.min(var2 - var7, var3);
                  var6 = var6.copy();
                  setLeft(var6, var2, var7 + var8);
                  var4.setStackInSlot(var5, var6);
                  var3 -= var8;
               }
            }
         }

         int var9 = var3 / var2;
         int var12 = new ItemStack(var1).getMaxStackSize();

         while (var9 > 0) {
            int var11 = Math.min(var9, var12);
            var0.put(new ItemStack(var1, var11));
            var9 -= var11;
         }

         if (var3 % var2 > 0) {
            var0.put(pack(var1, var2, var3 % var2));
         }
      }
   }

   public record Bill(WeaponType weapon, int shots, int warheads) {
      public static Munitions.Bill of(Loadout var0) {
         boolean var1 = var0.nuclear() && !var0.weapon().spec().warhead().always();
         return new Munitions.Bill(var0.weapon(), var0.count(), var1 ? var0.count() : 0);
      }
   }

   public interface Store {
      IItemHandlerModifiable items();

      void put(ItemStack var1);

      default boolean keeps() {
         return true;
      }
   }
}
