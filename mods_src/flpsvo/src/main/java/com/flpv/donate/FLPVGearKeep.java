package com.flpv.donate;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.gunkeep.FLPVGunKeep;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class FLPVGearKeep {
   private static final long DAY_MS = 86400000L;
   private static final String TAG = "FlpvGearKeep";
   private static FLPVGearKeep.Store store;

   private FLPVGearKeep() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("gear_keep.json");
   }

   private static FLPVGearKeep.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), FLPVGearKeep.Store.class);
         if (store == null) {
            store = new FLPVGearKeep.Store();
         }

         if (store.until == null) {
            store.until = new HashMap<>();
         }
      }

      return store;
   }

   public static synchronized boolean active(UUID var0, long var1) {
      return store().until.getOrDefault(var0.toString(), 0L) > var1;
   }

   public static synchronized int daysLeft(UUID var0, long var1) {
      long var3 = store().until.getOrDefault(var0.toString(), 0L) - var1;
      return var3 <= 0L ? -1 : (int)Math.max(1L, (var3 + 86400000L - 1L) / 86400000L);
   }

   public static synchronized void extend(UUID var0, int var1) {
      store().until.put(var0.toString(), Math.max(System.currentTimeMillis(), store().until.getOrDefault(var0.toString(), 0L)) + Math.max(1, var1) * 86400000L);
      FLPVJson.write(file(), store(), true);
   }

   public static synchronized void end(UUID var0) {
      if (store().until.remove(var0.toString()) != null) {
         FLPVJson.write(file(), store(), true);
      }
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static boolean hasKept(Player var0) {
      return var0 != null && !persisted(var0).getList("FlpvGearKeep", 10).isEmpty();
   }

   public static void keepAtDeath(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide && !var0.isSpectator() && !hasKept(var0)) {
         try {
            long var1 = System.currentTimeMillis();
            if (!active(var0.getUUID(), var1)) {
               return;
            }

            int var3 = keep(var0);
            if (var3 == 0) {
               return;
            }

            var0.sendSystemMessage(
               Component.literal("§6[Маркет] §aБроня и аксессуары не выпали §f(" + var3 + " шт.). §7Осталось " + daysLeft(var0.getUUID(), var1) + " дн.")
            );
            FLPV.LOGGER.info("[GearKeep] {}: {} thing(s) kept through the death", var0.getGameProfile().getName(), var3);
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Gear keep at the death of {} failed", var0.getGameProfile().getName(), var4);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         keepAtDeath(var1);
      }
   }

   static int keep(ServerPlayer var0) {
      ListTag var1 = new ListTag();
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.armor.size(); var3++) {
         ItemStack var4 = (ItemStack)var2.armor.get(var3);
         if (!var4.isEmpty()) {
            CompoundTag var5 = var4.save(new CompoundTag());
            var5.putInt("FlpvSlot", var3);
            var1.add(var5);
            var2.armor.set(var3, ItemStack.EMPTY);
         }
      }

      ICuriosItemHandler var10 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
      if (var10 != null) {
         for (Entry var12 : var10.getCurios().entrySet()) {
            if (!"backpack".equals(var12.getKey()) && !"back".equals(var12.getKey())) {
               IDynamicStackHandler var6 = ((ICurioStacksHandler)var12.getValue()).getStacks();

               for (int var7 = 0; var7 < var6.getSlots(); var7++) {
                  ItemStack var8 = var6.getStackInSlot(var7);
                  if (!var8.isEmpty()) {
                     CompoundTag var9 = var8.save(new CompoundTag());
                     var9.putString("FlpvCurio", (String)var12.getKey());
                     var9.putInt("FlpvSlot", var7);
                     var1.add(var9);
                     var6.setStackInSlot(var7, ItemStack.EMPTY);
                  }
               }
            }
         }
      }

      if (!var1.isEmpty()) {
         persisted(var0).put("FlpvGearKeep", var1);
      }

      return var1.size();
   }

   static void giveBack(ServerPlayer var0) {
      ListTag var1 = persisted(var0).getList("FlpvGearKeep", 10);
      ListTag var2 = new ListTag();
      persisted(var0).remove("FlpvGearKeep");
      Inventory var3 = var0.getInventory();
      ICuriosItemHandler var4 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);

      for (int var5 = 0; var5 < var1.size(); var5++) {
         CompoundTag var6 = var1.getCompound(var5);
         ItemStack var7 = ItemStack.of(var6);
         if (!var7.isEmpty()) {
            int var8 = var6.getInt("FlpvSlot");
            if (var6.contains("FlpvCurio")) {
               ICurioStacksHandler var9 = var4 == null ? null : (ICurioStacksHandler)var4.getCurios().get(var6.getString("FlpvCurio"));
               if (var9 != null && var8 >= 0 && var8 < var9.getStacks().getSlots() && var9.getStacks().getStackInSlot(var8).isEmpty()) {
                  var9.getStacks().setStackInSlot(var8, var7);
                  continue;
               }
            } else if (var8 >= 0 && var8 < var3.armor.size() && ((ItemStack)var3.armor.get(var8)).isEmpty()) {
               var3.armor.set(var8, var7);
               continue;
            }

            if (!var3.add(var7) || !var7.isEmpty()) {
               CompoundTag var10 = var7.save(new CompoundTag());
               if (var6.contains("FlpvCurio")) {
                  var10.putString("FlpvCurio", var6.getString("FlpvCurio"));
               }

               var10.putInt("FlpvSlot", var8);
               var2.add(var10);
            }
         }
      }

      if (!var2.isEmpty()) {
         persisted(var0).put("FlpvGearKeep", var2);
      }

      var0.inventoryMenu.broadcastChanges();
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 20 == 9 && hasKept(var1) && FLPVGunKeep.mayGiveBack(var1)) {
         try {
            giveBack(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Gear give-back to {} failed", var1.getGameProfile().getName(), var3);
         }
      }
   }

   private static final class Store {
      int version = 1;
      Map<String, Long> until = new HashMap<>();
   }
}
