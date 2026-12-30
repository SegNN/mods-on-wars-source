package com.flpv.server.admin;

import com.flpv.server.FLPVTeams;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FLPVInvsee {
   private static final int SIZE = 54;

   private FLPVInvsee() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("invsee").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("player", EntityArgument.player())
                  .executes(var0x -> open(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), EntityArgument.getPlayer(var0x, "player")))
            )
      );
   }

   public static int open(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == var1) {
         var0.sendSystemMessage(Component.literal("§7[invsee] Свой инвентарь открывается на E."));
         return 0;
      } else {
         String var2 = var1.getGameProfile().getName();
         var0.openMenu(
            new SimpleMenuProvider(
               (var1x, var2x, var3) -> new FLPVInvsee.View(var1x, var2x, new FLPVInvsee.Live(var1), var1), Component.literal("Инвентарь: " + var2)
            )
         );
         FLPVActionLog.log(var0.getGameProfile().getName(), var2, "invsee: смотрел инвентарь");
         return 1;
      }
   }

   public static int slotOf(int var0) {
      if (var0 < 27) {
         return 9 + var0;
      } else if (var0 < 36) {
         return var0 - 27;
      } else if (var0 < 40) {
         return 36 + (39 - var0);
      } else {
         return var0 == 40 ? 40 : -1;
      }
   }

   static boolean online(ServerPlayer var0) {
      return !var0.isRemoved() && !var0.hasDisconnected() && var0.server.getPlayerList().getPlayer(var0.getUUID()) == var0;
   }

   private static ItemStack[] snapshot(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      ItemStack[] var2 = new ItemStack[var1.getContainerSize()];

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = var1.getItem(var3).copy();
      }

      return var2;
   }

   static void logMoves(ServerPlayer var0, ServerPlayer var1, ItemStack[] var2) {
      LinkedHashMap<String, Integer> var3 = new LinkedHashMap<>();
      LinkedHashMap<String, String> var4 = new LinkedHashMap<>();
      Inventory var5 = var1.getInventory();

      for (int var6 = 0; var6 < var2.length; var6++) {
         ItemStack var7 = var2[var6];
         ItemStack var8 = var6 < var5.getContainerSize() ? var5.getItem(var6) : ItemStack.EMPTY;
         if (!ItemStack.matches(var7, var8)) {
            count(var3, var4, var7, -var7.getCount());
            count(var3, var4, var8, var8.getCount());
         }
      }

      StringBuilder var13 = new StringBuilder();
      StringBuilder var14 = new StringBuilder();
      StringBuilder var15 = new StringBuilder();

      for (Entry<String, Integer> var10 : var3.entrySet()) {
         int var11 = var10.getValue();
         if (var11 != 0) {
            StringBuilder var12 = var11 < 0 ? var13 : var14;
            if (var12.length() > 0) {
               var12.append(", ");
            }

            var12.append(Math.abs(var11)).append("× ").append(var4.get(var10.getKey()));
            if (var15.length() > 0) {
               var15.append(", ");
            }

            var15.append(var11 > 0 ? "+" : "").append(var11).append(' ').append(var10.getKey().substring(0, var10.getKey().indexOf(124)));
         }
      }

      if (var13.length() != 0 || var14.length() != 0) {
         String var16 = "invsee: "
            + (var13.length() > 0 ? "забрал " + var13 : "")
            + (var13.length() > 0 && var14.length() > 0 ? "; " : "")
            + (var14.length() > 0 ? "положил " + var14 : "");
         FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), var16, var15.toString());
      }
   }

   private static void count(Map<String, Integer> var0, Map<String, String> var1, ItemStack var2, int var3) {
      if (!var2.isEmpty()) {
         String var4 = BuiltInRegistries.ITEM.getKey(var2.getItem()) + "|" + (var2.hasTag() ? var2.getTag().toString() : "");
         var0.merge(var4, var3, Integer::sum);
         var1.putIfAbsent(var4, var2.getHoverName().getString());
      }
   }

   public static final class Live implements Container {
      private final ServerPlayer target;
      private final ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);

      public Live(ServerPlayer var1) {
         this.target = var1;
         this.filler.setHoverName(Component.literal(" "));
      }

      private int real(int var1) {
         int var2 = FLPVInvsee.slotOf(var1);
         return var2 >= 0 && var2 < this.target.getInventory().getContainerSize() && FLPVInvsee.online(this.target) ? var2 : -1;
      }

      public int getContainerSize() {
         return 54;
      }

      public boolean isEmpty() {
         return this.target.getInventory().isEmpty();
      }

      public ItemStack getItem(int var1) {
         int var2 = FLPVInvsee.slotOf(var1);
         Inventory var3 = this.target.getInventory();
         if (var2 >= 0) {
            return var2 < var3.getContainerSize() ? var3.getItem(var2) : ItemStack.EMPTY;
         } else if (var1 == 49) {
            ItemStack var4 = new ItemStack(Items.NAME_TAG);
            var4.setHoverName(
               Component.literal(
                  "§f"
                     + this.target.getGameProfile().getName()
                     + " §7· HP "
                     + Math.round(this.target.getHealth())
                     + "/"
                     + Math.round(this.target.getMaxHealth())
                     + " · "
                     + FLPVTeams.teamOf(this.target).label()
               )
            );
            return var4;
         } else {
            return this.filler;
         }
      }

      public ItemStack removeItem(int var1, int var2) {
         int var3 = this.real(var1);
         return var3 < 0 ? ItemStack.EMPTY : this.target.getInventory().removeItem(var3, var2);
      }

      public ItemStack removeItemNoUpdate(int var1) {
         int var2 = this.real(var1);
         return var2 < 0 ? ItemStack.EMPTY : this.target.getInventory().removeItemNoUpdate(var2);
      }

      public void setItem(int var1, ItemStack var2) {
         int var3 = this.real(var1);
         if (var3 >= 0) {
            this.target.getInventory().setItem(var3, var2);
         }
      }

      public void setChanged() {
         this.target.getInventory().setChanged();
      }

      public boolean stillValid(Player var1) {
         return FLPVInvsee.online(this.target);
      }

      public void clearContent() {
      }
   }

   private static final class TargetSlot extends Slot {
      private final ServerPlayer target;
      private final int real;

      TargetSlot(FLPVInvsee.Live var1, int var2, int var3, int var4, ServerPlayer var5) {
         super(var1, var2, var3, var4);
         this.target = var5;
         this.real = FLPVInvsee.slotOf(var2);
      }

      public boolean mayPickup(Player var1) {
         return this.real >= 0 && FLPVInvsee.online(this.target);
      }

      public boolean mayPlace(ItemStack var1) {
         if (this.real < 0 || !FLPVInvsee.online(this.target)) {
            return false;
         } else {
            return this.real >= 36 && this.real <= 39 ? var1.canEquip(EquipmentSlot.byTypeAndIndex(Type.ARMOR, this.real - 36), this.target) : true;
         }
      }

      public int getMaxStackSize() {
         return this.real >= 36 && this.real <= 39 ? 1 : super.getMaxStackSize();
      }
   }

   private static final class View extends AbstractContainerMenu {
      private final ServerPlayer target;

      View(int var1, Inventory var2, FLPVInvsee.Live var3, ServerPlayer var4) {
         super(MenuType.GENERIC_9x6, var1);
         this.target = var4;
         checkContainerSize(var3, 54);

         for (int var5 = 0; var5 < 6; var5++) {
            for (int var6 = 0; var6 < 9; var6++) {
               this.addSlot(new FLPVInvsee.TargetSlot(var3, var6 + var5 * 9, 8 + var6 * 18, 18 + var5 * 18, var4));
            }
         }

         for (int var7 = 0; var7 < 3; var7++) {
            for (int var9 = 0; var9 < 9; var9++) {
               this.addSlot(new Slot(var2, var9 + var7 * 9 + 9, 8 + var9 * 18, 139 + var7 * 18));
            }
         }

         for (int var8 = 0; var8 < 9; var8++) {
            this.addSlot(new Slot(var2, var8, 8 + var8 * 18, 197));
         }
      }

      public void clicked(int var1, int var2, ClickType var3, Player var4) {
         if (var4 instanceof ServerPlayer var5 && FLPVInvsee.online(this.target) && var5.hasPermissions(2)) {
            ItemStack[] var6 = FLPVInvsee.snapshot(this.target);
            super.clicked(var1, var2, var3, var4);
            FLPVInvsee.logMoves(var5, this.target, var6);
         }
      }

      public ItemStack quickMoveStack(Player var1, int var2) {
         Slot var3 = (Slot)this.slots.get(var2);
         if (var3.hasItem() && var3.mayPickup(var1)) {
            ItemStack var4 = var3.getItem();
            ItemStack var5 = var4.copy();
            if (var2 < 54) {
               if (!this.moveItemStackTo(var4, 54, this.slots.size(), true)) {
                  return ItemStack.EMPTY;
               }
            } else if (!this.moveItemStackTo(var4, 0, 36, false)) {
               return ItemStack.EMPTY;
            }

            if (var4.isEmpty()) {
               var3.setByPlayer(ItemStack.EMPTY);
            } else {
               var3.setChanged();
            }

            return var5;
         } else {
            return ItemStack.EMPTY;
         }
      }

      public boolean stillValid(Player var1) {
         return FLPVInvsee.online(this.target);
      }
   }
}
