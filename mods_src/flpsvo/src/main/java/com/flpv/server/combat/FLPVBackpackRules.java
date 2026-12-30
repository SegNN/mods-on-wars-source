package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.economy.FLPVOreNodes;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.kit.KitDonate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Open;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVBackpackRules {
   private static final Map<String, Integer> SIZES = Map.ofEntries(
      Map.entry("shturmovik_ru_backpack", 2),
      Map.entry("nato_sqad_leader_backpack_woodland", 2),
      Map.entry("squad_lider_ru_backpack", 3),
      Map.entry("nato_sqad_leader_backpack", 3),
      Map.entry("sso_soldier_backpack", 2),
      Map.entry("insurgency_shturmovik_backpack", 2),
      Map.entry("sso_machine_gunner_backpack", 3),
      Map.entry("nato_shturmovik2_backpack", 3),
      Map.entry("nato_ukr_backpack", 3)
   );
   private static final Map<Item, Integer> SIZE_OF = new ConcurrentHashMap<>();
   public static final String MSG_PVP = "§cPVP РЕЖИМ: в рюкзак ничего не положить";
   public static final String MSG_ORE = "§cРуда тяжёлая: в рюкзак её не положить";
   public static final String MSG_NESTED = "§cРюкзак в рюкзак не положить";
   public static final String MSG_LIMIT = "§cМаксимум: один рюкзак надет и один в инвентаре";
   private static final String WARBORN_MENU = "com.raiiiden.warborn.common.object.BackpackMenu";
   private static final Map<Item, Boolean> BACKPACK_ITEMS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_TOLD = new ConcurrentHashMap<>();

   public static int size(ItemStack var0) {
      return var0 != null && !var0.isEmpty() ? SIZE_OF.computeIfAbsent(var0.getItem(), var0x -> {
         if (KitDonate.is(var0x)) {
            return 2;
         } else {
            ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0x);
            return var1 != null && "fracturepoint".equals(var1.getNamespace()) ? SIZES.getOrDefault(var1.getPath(), 1) : 1;
         }
      }) : 0;
   }

   public static int weapons(ItemStack var0) {
      return Math.max(1, size(var0));
   }

   public static int weapons(Player var0, IItemHandler var1) {
      if (var1 instanceof ReforgerInventoryMenu.NbtBackedBackpackHandler var3) {
         return weapons(var3.pack());
      } else {
         ItemStack var2 = var0 == null ? ItemStack.EMPTY : ReforgerInventoryMenu.getEquippedBackpackStack(var0);
         if (var2.isEmpty() && var0 != null && isBackpack(var0.getMainHandItem())) {
            var2 = var0.getMainHandItem();
         }

         return weapons(var2);
      }
   }

   public static String weaponsText(int var0) {
      return "§cВ этом рюкзаке не больше " + var0 + (var0 == 1 ? " оружия" : " единиц оружия");
   }

   private FLPVBackpackRules() {
   }

   public static boolean isBackpack(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && isBackpackItem(var0.getItem());
   }

   public static void markBackpackForTests(Item var0, boolean var1) {
      BACKPACK_ITEMS.put(var0, var1);
   }

   public static boolean isBackpackItem(Item var0) {
      return var0 == null
         ? false
         : BACKPACK_ITEMS.computeIfAbsent(
            var0,
            var0x -> {
               for (Class var1 = var0x.getClass(); var1 != null && var1 != Object.class; var1 = var1.getSuperclass()) {
                  if (var1.getName().equals("com.raiiiden.warborn.common.item.BackpackItem")) {
                     return true;
                  }
               }

               ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var0x);
               return var2 == null || "minecraft".equals(var2.getNamespace()) || !var2.getPath().contains("backpack") && !var2.getPath().contains("rucksack")
                  ? new ItemStack(var0x).is(ItemTags.create(new ResourceLocation("curios", "backpack")))
                  : true;
            }
         );
   }

   public static boolean isWeapon(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            if (!ReforgerInventoryMenu.isTacZGun(var0) && FLPVCarryLimits.kind(var0) != 1) {
               ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
               return var1 != null && !"minecraft".equals(var1.getNamespace())
                  ? ReforgerInventoryMenu.isRPG(var0) || ReforgerInventoryMenu.isMortarItem(var0)
                  : false;
            } else {
               return true;
            }
         } catch (Throwable var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int weaponsIn(IItemHandler var0, int var1) {
      if (var0 == null) {
         return 0;
      } else {
         int var2 = 0;

         for (int var3 = 0; var3 < var0.getSlots(); var3++) {
            if (var3 != var1) {
               ItemStack var4 = var0.getStackInSlot(var3);
               if (isWeapon(var4)) {
                  var2 += var4.getCount();
               }
            }
         }

         return var2;
      }
   }

   public static String refusal(Player var0, IItemHandler var1, int var2, ItemStack var3) {
      if (var3 == null || var3.isEmpty()) {
         return null;
      } else if (FLPVRangeGun.is(var3)) {
         return "§cТестовое оружие тира не убрать в рюкзак";
      } else if (var0 != null && FLPVPvpMode.active(var0)) {
         return "§cPVP РЕЖИМ: в рюкзак ничего не положить";
      } else if (FLPVOreNodes.isOre(var3)) {
         return "§cРуда тяжёлая: в рюкзак её не положить";
      } else if (isBackpack(var3)) {
         return "§cРюкзак в рюкзак не положить";
      } else if (!isWeapon(var3)
         || weaponsIn(var1, var2) + var3.getCount() <= weapons(var0, var1)
         || var0 instanceof ServerPlayer var4 && FLPVCarryLimits.free(var4)) {
         int var5 = FLPVCarryLimits.kind(var3);
         return (var5 == 1 || var5 == 2) && FLPVCarryLimits.room(var0, var3) < var3.getCount() ? "§c" + FLPVCarryLimits.text(var0, var5) : null;
      } else {
         return weaponsText(weapons(var0, var1));
      }
   }

   public static boolean mayPut(Player var0, IItemHandler var1, int var2, ItemStack var3) {
      return refusal(var0, var1, var2, var3) == null;
   }

   public static void tell(Player var0, String var1) {
      if (var0 instanceof ServerPlayer var2 && var1 != null) {
         long var3 = System.currentTimeMillis();
         Long var5 = LAST_TOLD.get(var2.getUUID());
         if (var5 == null || var3 - var5 >= 1000L) {
            LAST_TOLD.put(var2.getUUID(), var3);
            var2.displayClientMessage(Component.literal(var1), true);
         }
      }
   }

   public static ItemStack insert(Player var0, IItemHandler var1, ItemStack var2) {
      if (var1 != null && var2 != null && !var2.isEmpty()) {
         String var3 = refusal(var0, var1, -1, var2.copyWithCount(1));
         if (var3 != null) {
            tell(var0, var3);
            return var2;
         } else {
            int var4 = FLPVCarryLimits.kind(var2);
            int var5 = var4 != -1 && var4 != 0 ? FLPVCarryLimits.room(var0, var2) : Integer.MAX_VALUE;
            if (var5 < var2.getCount()) {
               tell(var0, "§c" + FLPVCarryLimits.text(var0, var4));
               return var2.copyWithCount(var2.getCount() - var5 + insert(var0, var1, var2.copyWithCount(var5)).getCount());
            } else {
               ItemStack var6 = var2;
               boolean var7 = isWeapon(var2);

               for (int var8 = 0; var8 < var1.getSlots() && !var6.isEmpty(); var8++) {
                  if (var7) {
                     int var9 = weapons(var0, var1) - weaponsIn(var1, -1);
                     if (var9 <= 0) {
                        break;
                     }

                     if (var6.getCount() > var9) {
                        ItemStack var10 = var1.insertItem(var8, var6.copyWithCount(var9), false);
                        var6 = var6.copyWithCount(var6.getCount() - var9 + var10.getCount());
                        continue;
                     }
                  }

                  var6 = var1.insertItem(var8, var6, false);
               }

               return var6;
            }
         }
      } else {
         return var2;
      }
   }

   private static boolean isWarbornMenu(AbstractContainerMenu var0) {
      return var0 != null && "com.raiiiden.warborn.common.object.BackpackMenu".equals(var0.getClass().getName());
   }

   @SubscribeEvent
   public static void onOpen(Open var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && isWarbornMenu(var0.getContainer())) {
         AbstractContainerMenu var3 = var0.getContainer();
         if (FLPVPvpMode.active(var1)) {
            tell(var1, "§cPVP РЕЖИМ: в рюкзак ничего не положить");
            var1.closeContainer();
         } else {
            guard(var3, var1);
         }
      }
   }

   public static int guard(AbstractContainerMenu var0, Player var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < var0.slots.size(); var3++) {
         Slot var4 = (Slot)var0.slots.get(var3);
         if (!(var4 instanceof FLPVBackpackRules.Guarded) && var4 instanceof SlotItemHandler var5) {
            FLPVBackpackRules.Guarded var6 = new FLPVBackpackRules.Guarded(var5.getItemHandler(), var5.getSlotIndex(), var4.x, var4.y, var1);
            ((Slot)var6).index = var4.index;
            var0.slots.set(var3, var6);
            var2++;
         }
      }

      return var2;
   }

   private static int inventoryBackpacks(Player var0) {
      int var1 = 0;

      for (ItemStack var3 : var0.getInventory().items) {
         if (isBackpack(var3)) {
            var1++;
         }
      }

      for (ItemStack var5 : var0.getInventory().offhand) {
         if (isBackpack(var5)) {
            var1++;
         }
      }

      return var1;
   }

   public static boolean mayTakeIntoInventory(Player var0, ItemStack var1) {
      if (isBackpack(var1) && inventoryBackpacks(var0) >= 1) {
         tell(var0, "§cМаксимум: один рюкзак надет и один в инвентаре");
         return false;
      } else {
         return true;
      }
   }

   @SubscribeEvent
   public static void onPickup(EntityItemPickupEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && isBackpack(var0.getItem().getItem())) {
         if (inventoryBackpacks(var1) >= 1) {
            var0.setCanceled(true);
            tell(var1, "§cМаксимум: один рюкзак надет и один в инвентаре");
         }
      }
   }

   @SubscribeEvent
   public static void onSweep(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 40 == 7) {
         try {
            sweep(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("[FLPV] backpack sweep of {} failed: {}", var1.getGameProfile().getName(), var3.toString());
         }
      }
   }

   public static void sweep(ServerPlayer var0) {
      boolean var1 = false;
      boolean var2 = false;

      for (List var4 : List.of(var0.getInventory().items, var0.getInventory().offhand)) {
         for (int var5 = 0; var5 < var4.size(); var5++) {
            ItemStack var6 = (ItemStack)var4.get(var5);
            if (isBackpack(var6)) {
               if (!var1) {
                  var1 = true;
                  unnest(var0, var6);
               } else {
                  var4.set(var5, ItemStack.EMPTY);
                  var0.drop(var6, false);
                  var2 = true;
               }
            }
         }
      }

      ItemStack var7 = ReforgerInventoryMenu.getEquippedBackpackStack(var0);
      if (!var7.isEmpty()) {
         unnest(var0, var7);
      }

      if (var2) {
         tell(var0, "§cМаксимум: один рюкзак надет и один в инвентаре");
         FLPV.LOGGER.info("[Backpack] {}: an extra backpack was put on the ground", var0.getGameProfile().getName());
      }
   }

   private static void unnest(ServerPlayer var0, ItemStack var1) {
      CompoundTag var2 = var1.getTag();
      if (var2 != null && var2.contains("BackpackCap")) {
         ListTag var3 = var2.getCompound("BackpackCap").getList("Items", 10);
         boolean var4 = false;

         for (int var5 = 0; var5 < var3.size() && !var4; var5++) {
            var4 = isBackpackItem((Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var3.getCompound(var5).getString("id"))));
         }

         if (var4) {
            ReforgerInventoryMenu.NbtBackedBackpackHandler var8 = new ReforgerInventoryMenu.NbtBackedBackpackHandler(var1, 27);

            for (int var6 = 0; var6 < var8.getSlots(); var6++) {
               ItemStack var7 = var8.getStackInSlot(var6);
               if (isBackpack(var7)) {
                  var8.setStackInSlot(var6, ItemStack.EMPTY);
                  var0.drop(var7, false);
                  tell(var0, "§cРюкзак в рюкзак не положить");
                  FLPV.LOGGER.info("[Backpack] {}: a backpack inside a backpack was put on the ground", var0.getGameProfile().getName());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && (var1.tickCount & 3) == 0) {
         if (isWarbornMenu(var1.containerMenu) && FLPVPvpMode.active(var1)) {
            tell(var1, "§cPVP РЕЖИМ: в рюкзак ничего не положить");
            var1.closeContainer();
         }
      }
   }

   public static final class Guarded extends SlotItemHandler {
      private final Player who;

      public Guarded(IItemHandler var1, int var2, int var3, int var4, Player var5) {
         super(var1, var2, var3, var4);
         this.who = var5;
      }

      public boolean mayPlace(ItemStack var1) {
         if (!super.mayPlace(var1)) {
            return false;
         } else {
            String var2 = FLPVBackpackRules.refusal(this.who, this.getItemHandler(), this.getSlotIndex(), var1);
            if (var2 != null) {
               FLPVBackpackRules.tell(this.who, var2);
               return false;
            } else {
               return true;
            }
         }
      }
   }
}
