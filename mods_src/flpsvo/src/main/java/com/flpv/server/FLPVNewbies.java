package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.gunkeep.FLPVGunKeep;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class FLPVNewbies {
   public static final int KEEP_HOURS = 8;
   public static final int BONUS_HOURS = 6;
   public static final int RENT_HOURS = 8;
   public static final double BONUS = 0.75;
   private static final String TAG = "FlpvNewbieKeep";
   public static volatile Integer testSeconds;

   private FLPVNewbies() {
   }

   public static void addLifetime(FLPVUserDataManager.UserData var0, int var1) {
      if (var0 != null) {
         if (!var0.lifetimeInit) {
            var0.lifetimeSeconds = Math.max(var0.lifetimeSeconds, var0.playtimeSeconds - Math.max(0, var1));
            var0.lifetimeInit = true;
         }

         if (var1 > 0) {
            var0.lifetimeSeconds = (int)Math.min(2147483647L, (long)var0.lifetimeSeconds + var1);
         }
      }
   }

   public static long played(ServerPlayer var0) {
      if (testSeconds != null) {
         return testSeconds.intValue();
      } else {
         FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var1 == null) {
            return Long.MAX_VALUE;
         } else {
            long var2 = var1.lifetimeInit ? var1.lifetimeSeconds : Math.max(var1.lifetimeSeconds, var1.playtimeSeconds);
            return var2 + FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var0.getUUID(), 0) / 20;
         }
      }
   }

   private static boolean newcomer(ServerPlayer var0, int var1) {
      if (var0 == null) {
         return false;
      } else {
         return testSeconds == null && FLPVRecruitPath.veteran(var0.getUUID()) ? false : played(var0) < var1 * 3600L;
      }
   }

   public static boolean keepsItems(ServerPlayer var0) {
      return newcomer(var0, 8);
   }

   public static boolean freeRent(ServerPlayer var0) {
      return newcomer(var0, 8);
   }

   public static boolean earnsBonus(ServerPlayer var0) {
      return newcomer(var0, 6);
   }

   public static void onEarned(UUID var0, long var1) {
      if (var0 != null && var1 > 0L) {
         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
         if (var4 != null && earnsBonus(var4)) {
            long var5 = Math.round(var1 * 0.75);
            if (var5 > 0L) {
               var3.tell(new TickTask(var3.getTickCount(), () -> {
                  String var3x = var4.getGameProfile().getName();
                  if (!FLPVUserDataManager.isProfileSyncPending(var3x)) {
                     FLPVUserDataManager.UserData var4x = FLPVUserDataManager.getUserData(var4.getUUID(), var3x);
                     if (var4x != null) {
                        FLPVBank.note(var3x, "Бонус новичка +75 %");
                        var4x.dollars = (int)Math.min(2147483647L, var4x.dollars + var5);
                        FLPVUserDataManager.saveUserData(var4.getUUID(), var4x);
                        FLPVUserDataManager.triggerSync(var4);
                        var4.displayClientMessage(Component.literal("§a+" + var5 + " $ §7бонус новичка (+75 % к заработку первые 6 ч)"), true);
                     }
                  }
               }));
            }
         }
      }
   }

   static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static boolean hasKept(Player var0) {
      return var0 != null && persisted(var0).contains("FlpvNewbieKeep", 9) && !persisted(var0).getList("FlpvNewbieKeep", 10).isEmpty();
   }

   public static void keepAtDeath(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide && !var0.isSpectator() && !hasKept(var0)) {
         try {
            if (!keepsItems(var0)) {
               return;
            }

            int var1 = keep(var0);
            if (var1 > 0) {
               long var2 = Math.max(0L, 28800L - played(var0));
               var0.sendSystemMessage(Component.literal("§a[Новичок] Вещи не выпали: защита новичка ещё " + var2 / 3600L + " ч " + var2 % 3600L / 60L + " мин."));
               FLPV.LOGGER.info("[Newbie] {}: {} stacks kept through the death", var0.getGameProfile().getName(), var1);
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Newbie keep at the death of {} failed", var0.getGameProfile().getName(), var4);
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

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         if (!var4.isEmpty()) {
            CompoundTag var5 = var4.save(new CompoundTag());
            var5.putInt("FlpvSlot", var3);
            var1.add(var5);
            var2.setItem(var3, ItemStack.EMPTY);
         }
      }

      try {
         Optional var11 = CuriosApi.getCuriosInventory(var0).resolve();
         if (var11.isPresent()) {
            for (Entry var13 : ((ICuriosItemHandler)var11.get()).getCurios().entrySet()) {
               if (!"backpack".equals(var13.getKey())) {
                  IDynamicStackHandler var6 = ((ICurioStacksHandler)var13.getValue()).getStacks();

                  for (int var7 = 0; var7 < var6.getSlots(); var7++) {
                     ItemStack var8 = var6.getStackInSlot(var7);
                     if (!var8.isEmpty()) {
                        CompoundTag var9 = var8.save(new CompoundTag());
                        var9.putString("FlpvCurio", (String)var13.getKey());
                        var9.putInt("FlpvSlot", var7);
                        var1.add(var9);
                        var6.setStackInSlot(var7, ItemStack.EMPTY);
                     }
                  }
               }
            }
         }
      } catch (Throwable var10) {
         FLPV.LOGGER.debug("Newbie keep: curios {}", var10.toString());
      }

      if (!var1.isEmpty()) {
         persisted(var0).put("FlpvNewbieKeep", var1);
      }

      return var1.size();
   }

   public static int giveBack(ServerPlayer var0) {
      if (!hasKept(var0)) {
         return 0;
      } else {
         ListTag var1 = persisted(var0).getList("FlpvNewbieKeep", 10);
         persisted(var0).remove("FlpvNewbieKeep");
         ListTag var2 = new ListTag();
         Inventory var3 = var0.getInventory();
         int var4 = 0;
         Map var5 = (Map)null;

         try {
            Optional var6 = CuriosApi.getCuriosInventory(var0).resolve();
            if (var6.isPresent()) {
               var5 = ((ICuriosItemHandler)var6.get()).getCurios();
            }
         } catch (Throwable var12) {
         }

         for (int var13 = 0; var13 < var1.size(); var13++) {
            CompoundTag var7 = var1.getCompound(var13);
            ItemStack var8 = ItemStack.of(var7);
            if (!var8.isEmpty()) {
               int var9 = var7.getInt("FlpvSlot");
               boolean var10 = false;
               if (var7.contains("FlpvCurio")) {
                  ICurioStacksHandler var11 = var5 == null ? null : (ICurioStacksHandler)var5.get(var7.getString("FlpvCurio"));
                  if (var11 != null && var9 >= 0 && var9 < var11.getStacks().getSlots() && var11.getStacks().getStackInSlot(var9).isEmpty()) {
                     var11.getStacks().setStackInSlot(var9, var8);
                     var10 = true;
                  }
               } else if (var9 >= 0 && var9 < var3.getContainerSize() && var3.getItem(var9).isEmpty()) {
                  var3.setItem(var9, var8);
                  var10 = true;
               }

               if (!var10) {
                  var10 = var3.add(var8) && var8.isEmpty();
               }

               if (var10) {
                  var4++;
               } else {
                  var2.add(var8.save(new CompoundTag()));
               }
            }
         }

         if (!var2.isEmpty()) {
            persisted(var0).put("FlpvNewbieKeep", var2);
         }

         var0.inventoryMenu.broadcastChanges();
         if (var4 > 0) {
            var0.displayClientMessage(Component.literal("§a[Новичок] Ваши вещи вернулись после смерти."), true);
         }

         return var4;
      }
   }

   @SubscribeEvent
   public static void onKitCommand(RegisterCommandsEvent var0) {
      FLPVNoviceKit.register(var0.getDispatcher());
   }

   @SubscribeEvent
   public static void onNewLife(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var0.isEndConquered()) {
         FLPVNoviceKit.died(var1);
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 20 == 7) {
         FLPVNoviceKit.tick(var1);
         if (hasKept(var1) && FLPVGunKeep.mayGiveBack(var1)) {
            try {
               giveBack(var1);
            } catch (Throwable var3) {
               FLPV.LOGGER.warn("Newbie give-back to {} failed", var1.getGameProfile().getName(), var3);
            }
         }
      }
   }
}
