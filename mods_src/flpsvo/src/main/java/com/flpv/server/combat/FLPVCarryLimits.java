package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.org.FLPVOrgs;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVCarryLimits {
   public static final int NONE = -1;
   public static final int GUN = 0;
   public static final int LAUNCHER = 1;
   public static final int BANDAGE = 2;
   public static final int KINDS = 3;
   private static final String TAG = "flpv_carry";
   private static final Map<UUID, FLPVCarryLimits.Held> HELD = new ConcurrentHashMap<>();
   private static final Map<Item, Integer> BY_ITEM = new ConcurrentHashMap<>();
   private static final Map<String, Boolean> LAUNCHER_GUNS = new ConcurrentHashMap<>();
   private static FLPVCarryLimits.Data data;

   private FLPVCarryLimits() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("carry.json");
   }

   public static synchronized FLPVCarryLimits.Data get() {
      if (data == null) {
         FLPVCarryLimits.Data var0 = FLPVJson.read(file(), FLPVCarryLimits.Data.class);
         boolean var1 = var0 == null;
         if (var1) {
            var0 = new FLPVCarryLimits.Data();
         }

         var0.guns = Math.max(1, var0.guns);
         var0.launchers = Math.max(1, var0.launchers);
         var0.bandages = Math.max(1, var0.bandages);
         var0.launchersPerSize = Math.max(0, var0.launchersPerSize);
         var0.bandagesPerSize = Math.max(0, var0.bandagesPerSize);
         data = var0;
         if (var1) {
            FLPVJson.write(file(), var0, true);
         }
      }

      return data;
   }

   private static int limit(int var0, int var1) {
      FLPVCarryLimits.Data var2 = get();
      int var3 = Math.max(0, var1 - 1);
      return var0 == 0 ? var2.guns : (var0 == 1 ? var2.launchers + var3 * var2.launchersPerSize : var2.bandages + var3 * var2.bandagesPerSize);
   }

   public static String text(Player var0, int var1) {
      int var2 = var0 == null ? 0 : FLPVBackpackRules.size(ReforgerInventoryMenu.getEquippedBackpackStack(var0));
      String var3 = var2 >= 3 ? "." : ", с рюкзаком побольше ещё.";

      return switch (var1) {
         case 0 -> "Стволов при себе не больше " + limit(0, var2) + (var2 == 0 ? ", рюкзак возьмёт ещё 1-3." : ", ещё " + var2 + " можно убрать в рюкзак.");
         case 1 -> "Труб (РПГ, ПТУР, ПЗРК) при себе не больше " + limit(1, var2) + var3;
         default -> "Бинтов при себе не больше " + limit(2, var2) + var3;
      };
   }

   public static int kind(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return -1;
      } else if (ReforgerInventoryMenu.isTacZGun(var0)) {
         return FLPVRangeGun.is(var0) ? -1 : (ReforgerInventoryMenu.isRPG(var0) ? 1 : 0);
      } else {
         return BY_ITEM.computeIfAbsent(var0.getItem(), FLPVCarryLimits::kindOf);
      }
   }

   private static int kindOf(Item var0) {
      for (Class var1 = var0.getClass(); var1 != null && var1 != Object.class; var1 = var1.getSuperclass()) {
         if (var1.getName().equals("ivf.forge.launcher.LauncherItem")) {
            return 1;
         }
      }

      ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var0);
      return var2 != null && var2.getPath().contains("bandage") ? 2 : -1;
   }

   private static int kindQuick(ItemStack var0) {
      if (var0.isEmpty()) {
         return -1;
      } else if (!ReforgerInventoryMenu.isTacZGun(var0)) {
         return BY_ITEM.computeIfAbsent(var0.getItem(), FLPVCarryLimits::kindOf);
      } else if (FLPVRangeGun.is(var0)) {
         return -1;
      } else {
         String var1 = var0.hasTag() ? var0.getTag().getString("GunId") : "";
         return LAUNCHER_GUNS.computeIfAbsent(var1, var1x -> ReforgerInventoryMenu.isRPG(var0)) ? 1 : 0;
      }
   }

   private static void inside(ItemStack var0, int[] var1) {
      CompoundTag var2 = var0.getTag();
      if (var2 != null && var2.contains("BackpackCap")) {
         ListTag var3 = var2.getCompound("BackpackCap").getList("Items", 10);

         for (int var4 = 0; var4 < var3.size(); var4++) {
            ItemStack var5 = ItemStack.of(var3.getCompound(var4));
            int var6 = kindQuick(var5);
            if (var6 != -1) {
               var1[var6] += var5.getCount();
            }
         }
      }
   }

   private static int[] count(ServerPlayer var0, FLPVCarryLimits.Held var1, ItemStack var2) {
      int[] var3 = new int[3];
      Inventory var4 = var0.getInventory();

      for (int var5 = 0; var5 < var4.getContainerSize(); var5++) {
         ItemStack var6 = var4.getItem(var5);
         if (!var6.isEmpty() && var6 != var2) {
            int var7 = kindQuick(var6);
            if (var7 != -1) {
               var3[var7] += var6.getCount();
            } else if (FLPVBackpackRules.isBackpack(var6)) {
               int var8 = var3[0];
               inside(var6, var3);
               var3[0] = var8;
            }
         }
      }

      ItemStack var9 = ReforgerInventoryMenu.getEquippedBackpackStack(var0);
      var1.size = FLPVBackpackRules.size(var9);
      Tag var10 = !var9.isEmpty() && var9.getTag() != null ? var9.getTag().get("BackpackCap") : null;
      if (var10 != var1.pack) {
         var1.pack = var10;
         Arrays.fill(var1.inPack, 0);
         if (var10 != null) {
            inside(var9, var1.inPack);
         }
      }

      for (int var11 = 1; var11 < 3; var11++) {
         var3[var11] += var1.inPack[var11];
      }

      return var3;
   }

   static boolean free(ServerPlayer var0) {
      return var0.isCreative() || var0.isSpectator() || !get().enabled || FLPVOrgs.general(var0.getUUID());
   }

   public static int room(Player var0, ItemStack var1) {
      if (var0 instanceof ServerPlayer var2 && !(var2 instanceof FakePlayer)) {
         int var3 = kind(var1);
         if (var3 != -1 && !free(var2)) {
            FLPVCarryLimits.Held var4 = held(var2);
            int[] var5 = count(var2, var4, var1);
            return Math.max(0, Math.max(var4.may[var3], limit(var3, var4.size)) - var5[var3]);
         } else {
            return Integer.MAX_VALUE;
         }
      } else {
         return Integer.MAX_VALUE;
      }
   }

   public static String problem(ServerPlayer var0, Iterable<ItemStack> var1, Iterable<ItemStack> var2) {
      if (!(var0 instanceof FakePlayer) && !free(var0)) {
         int[] var3 = new int[3];

         for (ItemStack var5 : var1) {
            if (kind(var5) != -1) {
               var3[kind(var5)] += var5.getCount();
            }
         }

         for (ItemStack var9 : var2) {
            if (kind(var9) != -1) {
               var3[kind(var9)] -= var9.getCount();
            }
         }

         FLPVCarryLimits.Held var8 = held(var0);
         int[] var10 = null;

         for (int var6 = 0; var6 < 3; var6++) {
            if (var3[var6] > 0) {
               if (var10 == null) {
                  var10 = count(var0, var8, ItemStack.EMPTY);
               }

               if (var10[var6] + var3[var6] > Math.max(var8.may[var6], limit(var6, var8.size))) {
                  return text(var0, var6);
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static void add(ServerPlayer var0, ItemStack var1) {
      int var2 = room(var0, var1);
      if (var2 >= var1.getCount()) {
         var0.getInventory().add(var1);
      } else {
         FLPVBackpackRules.tell(var0, "§c" + text(var0, kind(var1)));
         if (var2 > 0) {
            ItemStack var3 = var1.split(var2);
            var0.getInventory().add(var3);
            var1.grow(var3.getCount());
         }
      }
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   private static FLPVCarryLimits.Held held(ServerPlayer var0) {
      FLPVCarryLimits.Held var1 = HELD.get(var0.getUUID());
      if (var1 != null) {
         return var1;
      } else {
         var1 = new FLPVCarryLimits.Held();
         int[] var2 = persisted(var0).getIntArray("flpv_carry");
         int[] var3 = count(var0, var1, ItemStack.EMPTY);
         int[] var4 = var2.length == 3 ? var2 : var3;

         for (int var5 = 0; var5 < 3; var5++) {
            var1.may[var5] = Math.max(limit(var5, var1.size), var4[var5]);
         }

         if (var2.length != 3) {
            persisted(var0).putIntArray("flpv_carry", (int[])var1.may.clone());
         }

         HELD.put(var0.getUUID(), var1);
         return var1;
      }
   }

   @SubscribeEvent
   public static void onTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && !(var1 instanceof FakePlayer) && var1.isAlive()) {
         FLPVCarryLimits.Held var5 = held(var1);
         if (var1.getInventory().getTimesChanged() != var5.times || var1.tickCount % 10 == 3) {
            try {
               look(var1, var5);
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("[FLPV] carry limits of {} failed: {}", var1.getGameProfile().getName(), var4.toString());
            }

            var5.times = var1.getInventory().getTimesChanged();
         }
      }
   }

   private static void look(ServerPlayer var0, FLPVCarryLimits.Held var1) {
      int[] var2 = count(var0, var1, ItemStack.EMPTY);
      boolean var3 = free(var0);
      boolean var4 = false;
      boolean var5 = false;

      for (int var6 = 0; var6 < 3; var6++) {
         int var7 = var3 ? 0 : var2[var6] - var1.may[var6];
         if (var7 > 0) {
            var2[var6] -= var7 - putBack(var0, var1, var6, var7);
            var4 = true;
         }

         int var8 = Math.max(limit(var6, var1.size), var3 ? var2[var6] : Math.min(var1.may[var6], var2[var6]));
         if (var8 != var1.may[var6]) {
            var1.may[var6] = var8;
            var5 = true;
         }
      }

      if (var5) {
         persisted(var0).putIntArray("flpv_carry", (int[])var1.may.clone());
      }

      Inventory var10 = var0.getInventory();

      for (int var11 = 0; var11 < var1.was.length && var11 < var10.getContainerSize(); var11++) {
         ItemStack var12 = var10.getItem(var11);
         int var9 = kindQuick(var12);
         var1.was[var11] = var9 == -1 ? 0 : (var9 + 1) * 1000 + var12.getCount();
      }

      if (var4) {
         var0.containerMenu.broadcastChanges();
         var0.inventoryMenu.broadcastChanges();
      }
   }

   private static int putBack(ServerPlayer var0, FLPVCarryLimits.Held var1, int var2, int var3) {
      Inventory var4 = var0.getInventory();
      int var5 = 0;

      for (int var6 = 0; var6 < 2; var6++) {
         for (int var7 = Math.min(var4.getContainerSize(), var1.was.length) - 1; var7 >= 0 && var3 > 0; var7--) {
            ItemStack var8 = var4.getItem(var7);
            if (kindQuick(var8) == var2) {
               int var9 = var6 > 0 ? var8.getCount() : var8.getCount() - (var1.was[var7] / 1000 == var2 + 1 ? var1.was[var7] % 1000 : 0);
               if (var9 > 0) {
                  ItemStack var10 = var8.split(Math.min(var3, var9));
                  if (var8.isEmpty()) {
                     var4.setItem(var7, ItemStack.EMPTY);
                  }

                  var3 -= var10.getCount();
                  var5 += away(var0, var10, var2);
               }
            }
         }
      }

      if (var3 > 0 && var2 != 0) {
         IItemHandler var11 = backpack(var0);

         for (int var12 = 0; var11 != null && var12 < var11.getSlots() && var3 > 0; var12++) {
            if (kindQuick(var11.getStackInSlot(var12)) == var2) {
               ItemStack var13 = var11.extractItem(var12, var3, false);
               var3 -= var13.getCount();
               var5 += away(var0, var13, var2);
            }
         }
      }

      FLPVBackpackRules.tell(var0, "§c" + text(var0, var2) + (var5 > 0 ? " Лишнее у ваших ног." : ""));
      return var3;
   }

   private static IItemHandler backpack(ServerPlayer var0) {
      if (var0.containerMenu instanceof ReforgerInventoryMenu var3) {
         return var3.resolveBackpackHandler();
      } else {
         ItemStack var1 = ReforgerInventoryMenu.getEquippedBackpackStack(var0);
         return var1.isEmpty() ? null : new ReforgerInventoryMenu.NbtBackedBackpackHandler(var1, 27);
      }
   }

   private static int away(ServerPlayer var0, ItemStack var1, int var2) {
      if (var1.isEmpty()) {
         return 0;
      } else {
         if (var0.containerMenu != var0.inventoryMenu) {
            for (Slot var4 : var0.containerMenu.slots) {
               if (var1.isEmpty()) {
                  return 0;
               }

               if (var4.container != var0.getInventory() && !(var4 instanceof ReforgerInventoryMenu.DynamicBackpackSlot)) {
                  var1 = var4.safeInsert(var1);
               }
            }
         }

         if (!var1.isEmpty() && FLPVGunKeep.isKeptBy(var1, var0.getUUID())) {
            FLPVGunKeep.putAway(var0, var1);
            return 0;
         } else {
            IItemHandler var5 = var2 == 0 && !var1.isEmpty() ? backpack(var0) : null;
            if (var5 != null && FLPVBackpackRules.refusal(var0, var5, -1, var1) == null) {
               var1 = FLPVBackpackRules.insert(var0, var5, var1);
            }

            if (var1.isEmpty()) {
               return 0;
            } else {
               ItemEntity var6 = new ItemEntity(var0.level(), var0.getX(), var0.getY() + 0.5, var0.getZ(), var1);
               var6.setDefaultPickUpDelay();
               var0.level().addFreshEntity(var6);
               FLPV.LOGGER
                  .info(
                     "[Carry] {}: {} x{} over the limit was put on the ground",
                     new Object[]{var0.getGameProfile().getName(), var1.getHoverName().getString(), var1.getCount()}
                  );
               return var1.getCount();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPickup(EntityItemPickupEvent var0) {
      if (!var0.isCanceled() && var0.getEntity() instanceof ServerPlayer var1) {
         ItemEntity var7 = var0.getItem();
         ItemStack var3 = var7.getItem();
         int var4 = room(var1, var3);
         if (var4 < var3.getCount()) {
            var0.setCanceled(true);
            FLPVBackpackRules.tell(var1, "§c" + text(var1, kind(var3)));
            if (var4 > 0) {
               ItemStack var5 = var3.copyWithCount(var4);
               var1.getInventory().add(var5);
               int var6 = var4 - var5.getCount();
               if (var6 > 0) {
                  var1.take(var7, var6);
                  var7.setItem(var3.copyWithCount(var3.getCount() - var6));
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      HELD.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      HELD.clear();
      LAUNCHER_GUNS.clear();
      synchronized (FLPVCarryLimits.class) {
         data = null;
      }

      get();
   }

   public static synchronized void setForTests(FLPVCarryLimits.Data var0) {
      data = var0;
      HELD.clear();
   }

   public static void forgetForTests(List<ServerPlayer> var0) {
      for (ServerPlayer var2 : var0) {
         HELD.remove(var2.getUUID());
         persisted(var2).remove("flpv_carry");
      }
   }

   public static final class Data {
      public int version = 1;
      public boolean enabled = true;
      public int guns = 2;
      public int launchers = 2;
      public int bandages = 20;
      public int launchersPerSize = 1;
      public int bandagesPerSize = 10;
   }

   private static final class Held {
      int times = -1;
      final int[] may = new int[3];
      final int[] was = new int[41];
      Tag pack;
      final int[] inPack = new int[3];
      int size;
   }
}
