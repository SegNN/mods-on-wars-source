package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.server.admin.FLPVActionLog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class FLPVBackpackKeep {
   public static final int KEEP_STACKS = Integer.MAX_VALUE;
   public static final String TAG = "flpv_kept_backpack";
   public static final String MORE = "flpv_kept_backpacks_more";

   private FLPVBackpackKeep() {
   }

   public static List<ItemStack> trim(IItemHandler var0) {
      return trim(var0, var0 == null ? 0 : FLPVBackpackRules.weapons(null, var0));
   }

   private static List<ItemStack> trim(IItemHandler var0, int var1) {
      ArrayList var2 = new ArrayList();
      if (var0 == null) {
         return var2;
      } else {
         int var3 = 0;
         int var4 = 0;

         for (int var5 = 0; var5 < var0.getSlots(); var5++) {
            ItemStack var6 = var0.getStackInSlot(var5);
            if (!var6.isEmpty()) {
               if (FLPVBackpackRules.isWeapon(var6)) {
                  int var7 = var1 - var3;
                  if (var7 >= var6.getCount()) {
                     var3 += var6.getCount();
                  } else {
                     ItemStack var8 = var0.extractItem(var5, var6.getCount() - Math.max(0, var7), false);
                     var3 += Math.max(0, var7);
                     if (!var8.isEmpty()) {
                        var2.add(var8);
                     }
                  }
               } else if (var4 < Integer.MAX_VALUE) {
                  var4++;
               } else {
                  ItemStack var9 = var0.extractItem(var5, var6.getCount(), false);
                  if (!var9.isEmpty()) {
                     var2.add(var9);
                  }
               }
            }
         }

         return var2;
      }
   }

   private static IItemHandler backSlot(Player var0) {
      try {
         ICuriosItemHandler var1 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
         if (var1 == null) {
            return null;
         }

         for (String var5 : new String[]{"backpack", "back"}) {
            ICurioStacksHandler var6 = (ICurioStacksHandler)var1.getCurios().get(var5);
            if (var6 != null && var6.getStacks().getSlots() > 0 && !var6.getStacks().getStackInSlot(0).isEmpty()) {
               return var6.getStacks();
            }
         }

         for (String var11 : new String[]{"backpack", "back"}) {
            ICurioStacksHandler var12 = (ICurioStacksHandler)var1.getCurios().get(var11);
            if (var12 != null && var12.getStacks().getSlots() > 0) {
               return var12.getStacks();
            }
         }
      } catch (Throwable var7) {
      }

      return null;
   }

   private static List<ItemStack> takeAll(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      ICuriosItemHandler var2 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
      if (var2 != null) {
         for (String var6 : new String[]{"backpack", "back"}) {
            ICurioStacksHandler var7 = (ICurioStacksHandler)var2.getCurios().get(var6);
            if (var7 != null) {
               for (int var8 = 0; var8 < var7.getStacks().getSlots(); var8++) {
                  ItemStack var9 = var7.getStacks().getStackInSlot(var8);
                  if (!var9.isEmpty() && (var1.isEmpty() || FLPVBackpackRules.isBackpack(var9))) {
                     ItemStack var10 = var9.copy();
                     var7.getStacks().setStackInSlot(var8, ItemStack.EMPTY);
                     if (var7.getStacks().getStackInSlot(var8).isEmpty()) {
                        var1.add(var10);
                     }
                  }
               }
            }
         }
      }

      ItemStack var11 = var0.containerMenu.getCarried();
      if (!var11.isEmpty()) {
         var0.containerMenu.setCarried(ItemStack.EMPTY);
         if (FLPVBackpackRules.isBackpack(var11)) {
            var1.add(var11.copy());
         } else if (!var0.getInventory().add(var11) && !var11.isEmpty()) {
            dropAt(var0, var11);
         }
      }

      if (var0.containerMenu != var0.inventoryMenu) {
         var0.closeContainer();
      }

      for (List var13 : List.of(var0.getInventory().armor, var0.getInventory().items, var0.getInventory().offhand)) {
         for (int var14 = 0; var14 < var13.size(); var14++) {
            if (FLPVBackpackRules.isBackpack((ItemStack)var13.get(var14))) {
               var1.add(((ItemStack)var13.get(var14)).copy());
               var13.set(var14, ItemStack.EMPTY);
            }
         }
      }

      return var1;
   }

   private static void dropAt(ServerPlayer var0, ItemStack var1) {
      ItemEntity var2 = new ItemEntity(var0.level(), var0.getX(), var0.getY() + 0.5, var0.getZ(), var1);
      var2.setDefaultPickUpDelay();
      var0.level().addFreshEntity(var2);
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static boolean hasKept(Player var0) {
      return var0 != null && var0.getPersistentData().getCompound("PlayerPersisted").contains("flpv_kept_backpack");
   }

   public static boolean hasMore(Player var0) {
      return var0 != null && var0.getPersistentData().getCompound("PlayerPersisted").contains("flpv_kept_backpacks_more");
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide && !var1.isCreative() && !var1.isSpectator()) {
         try {
            if (var1.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
               return;
            }

            keep(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Backpack keep at the death of {} failed", var1.getGameProfile().getName(), var3);
         }
      }
   }

   public static void keepAtDeath(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide && !var0.isCreative() && !var0.isSpectator()) {
         try {
            if (var0.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
               return;
            }

            if (!keep(var0) && !hasKept(var0)) {
               FLPV.LOGGER.info("[Backpack] {}: died without a backpack", var0.getGameProfile().getName());
            }
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Backpack keep at the death of {} failed", var0.getGameProfile().getName(), var2);
         }
      }
   }

   public static boolean keep(ServerPlayer var0) {
      if (hasKept(var0)) {
         return false;
      } else {
         List<ItemStack> var1 = takeAll(var0);
         if (var1.isEmpty()) {
            return false;
         } else {
            ArrayList<ItemStack> var2 = new ArrayList<>();
            CompoundTag var3 = persisted(var0);
            ListTag var4 = var3.getList("flpv_kept_backpacks_more", 10);

            for (int var5 = 0; var5 < var1.size(); var5++) {
               ItemStack var6 = (ItemStack)var1.get(var5);
               ReforgerInventoryMenu.NbtBackedBackpackHandler var7 = new ReforgerInventoryMenu.NbtBackedBackpackHandler(var6, 27);
               var2.addAll(var5 == 0 ? trim(var7) : trim(var7, 0));
               if (var5 == 0) {
                  var3.put("flpv_kept_backpack", var6.save(new CompoundTag()));
               } else {
                  var4.add(var6.save(new CompoundTag()));
               }
            }

            if (!var4.isEmpty()) {
               var3.put("flpv_kept_backpacks_more", var4);
            }

            for (ItemStack var9 : var2) {
               if (!var0.getInventory().add(var9) && !var9.isEmpty()) {
                  dropAt(var0, var9);
               }
            }

            FLPV.LOGGER
               .info(
                  "[Backpack] {}: the backpack is kept through the death ({} extra stacks out, {} more backpacks)",
                  new Object[]{var0.getGameProfile().getName(), var2.size(), var1.size() - 1}
               );
            FLPVActionLog.log(var0.getGameProfile().getName(), "", "рюкзак сохранён при смерти", var2.isEmpty() ? "всё" : "лишнее в труп: " + var2.size() + " стак.");
            return true;
         }
      }
   }

   public static boolean giveBack(ServerPlayer var0) {
      if (!hasKept(var0)) {
         return false;
      } else {
         CompoundTag var1 = persisted(var0);
         ItemStack var2 = ItemStack.of(var1.getCompound("flpv_kept_backpack"));
         var1.remove("flpv_kept_backpack");
         if (var2.isEmpty()) {
            return false;
         } else {
            IItemHandler var3 = backSlot(var0);
            boolean var4 = false;
            if (var3 instanceof IItemHandlerModifiable var5 && var3.getStackInSlot(0).isEmpty()) {
               var5.setStackInSlot(0, var2);
               var4 = true;
            }

            if (!var4 && !var0.getInventory().add(var2)) {
               var0.drop(var2, false);
            }

            FLPV.LOGGER.info("[Backpack] {}: the kept backpack is given back ({})", var0.getGameProfile().getName(), var4 ? "on the back" : "in the inventory");
            var0.displayClientMessage(
               Component.literal(
                  "§a[Рюкзак] Рюкзак сохранён после смерти (оружия в нём — не больше " + FLPVBackpackRules.weapons(var4 ? var3.getStackInSlot(0) : var2) + ")."
               ),
               true
            );
            return true;
         }
      }
   }

   private static void giveMore(ServerPlayer var0) {
      CompoundTag var1 = persisted(var0);
      ListTag var2 = var1.getList("flpv_kept_backpacks_more", 10);
      var1.remove("flpv_kept_backpacks_more");

      for (int var3 = 0; var3 < var2.size(); var3++) {
         ItemStack var4 = ItemStack.of(var2.getCompound(var3));
         if (!var4.isEmpty()) {
            if (backSlot(var0) instanceof IItemHandlerModifiable var5 && var5.getStackInSlot(0).isEmpty()) {
               var5.setStackInSlot(0, var4);
            } else if (!FLPVBackpackRules.mayTakeIntoInventory(var0, var4) || !var0.getInventory().add(var4)) {
               var0.drop(var4, false);
            }
         }
      }

      FLPV.LOGGER.info("[Backpack] {}: {} more kept backpacks are given back", var0.getGameProfile().getName(), var2.size());
      var0.displayClientMessage(Component.literal("§a[Рюкзак] Второй рюкзак тоже сохранён, оружие из него осталось на месте гибели."), false);
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 20 == 0) {
         if (var1.isAlive() && !var1.isDeadOrDying() && !(var1.getHealth() <= 0.0F) && (hasKept(var1) || hasMore(var1))) {
            try {
               if (hasKept(var1)) {
                  giveBack(var1);
               }

               if (hasMore(var1) && FLPVGunKeep.mayGiveBack(var1)) {
                  giveMore(var1);
               }
            } catch (Throwable var3) {
               FLPV.LOGGER.warn("Backpack give-back to {} failed", var1.getGameProfile().getName(), var3);
            }
         }
      }
   }
}
