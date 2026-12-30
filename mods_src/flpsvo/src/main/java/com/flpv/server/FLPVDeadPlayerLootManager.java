package com.flpv.server;

import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkHooks;

public final class FLPVDeadPlayerLootManager {
   private static final Map<UUID, FLPVDeadPlayerLootManager.DeadLoot> LOOT_MAP = new ConcurrentHashMap<>();

   private FLPVDeadPlayerLootManager() {
   }

   public static void registerDeadPlayerLoot(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < var0.getInventory().getContainerSize(); var2++) {
         ItemStack var3 = var0.getInventory().getItem(var2);
         if (!var3.isEmpty()) {
            var1.add(var3.copy());
         }
      }

      try {
         Class var12 = Class.forName("top.theillusivec4.curios.api.CuriosApi");
         Optional var13 = (Optional)var12.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, var0);
         if (var13.isPresent()) {
            Object var4 = var13.get();
            Map var5 = (Map)var4.getClass().getMethod("getCurios").invoke(var4);

            for (Object var7 : var5.values()) {
               IItemHandler var8 = (IItemHandler)var7.getClass().getMethod("getStacks").invoke(var7);

               for (int var9 = 0; var9 < var8.getSlots(); var9++) {
                  ItemStack var10 = var8.getStackInSlot(var9);
                  if (!var10.isEmpty()) {
                     var1.add(var10.copy());
                  }
               }
            }
         }
      } catch (Throwable var11) {
      }

      if (!var1.isEmpty()) {
         LOOT_MAP.put(var0.getUUID(), new FLPVDeadPlayerLootManager.DeadLoot(var0.getUUID(), var0.getGameProfile().getName(), var0.position(), var1));
      }
   }

   public static synchronized boolean openLootMenu(ServerPlayer var0, UUID var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (var0.isAlive() && !var0.isSpectator()) {
         FLPVDeadPlayerLootManager.DeadLoot var2 = LOOT_MAP.get(var1);
         if (var2 != null && !var2.isExpired()) {
            if (var2.deathPos != null && var0.position().distanceToSqr(var2.deathPos) > 49.0) {
               return false;
            } else {
               long var3 = System.currentTimeMillis();
               if (var2.activeLooterUuid != null && !var2.activeLooterUuid.equals(var0.getUUID())) {
                  ServerPlayer var5 = var0.server.getPlayerList().getPlayer(var2.activeLooterUuid);
                  if (var5 != null
                     && var5.isAlive()
                     && (var5.containerMenu instanceof ReforgerInventoryMenu || var5.containerMenu instanceof ChestMenu)
                     && var3 - var2.lastLootAccessTime < 15000L) {
                     var0.sendSystemMessage(Component.literal("§cЭтот труп уже осматривает другой боец!"));
                     return false;
                  }
               }

               var2.activeLooterUuid = var0.getUUID();
               var2.lastLootAccessTime = var3;
               NetworkHooks.openScreen(
                  var0,
                  new SimpleMenuProvider(
                     (var1x, var2x, var3x) -> new ReforgerInventoryMenu(var1x, var2x, var2.container, null), Component.literal("Труп: " + var2.playerName)
                  ),
                  var1x -> {
                     var1x.writeInt(-2);
                     var1x.writeInt(var2.container.getContainerSize());
                     var1x.writeUtf(var2.playerName);
                  }
               );
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static FLPVDeadPlayerLootManager.DeadLoot getNearestLoot(Vec3 var0, double var1) {
      if (var0 == null) {
         return null;
      } else {
         FLPVDeadPlayerLootManager.DeadLoot var3 = null;
         double var4 = var1 * var1;

         for (FLPVDeadPlayerLootManager.DeadLoot var7 : LOOT_MAP.values()) {
            if (!var7.isExpired() && !var7.isEmpty()) {
               double var8 = var7.deathPos.distanceToSqr(var0);
               if (var8 <= var4) {
                  var4 = var8;
                  var3 = var7;
               }
            }
         }

         return var3;
      }
   }

   public static boolean openNearestLootMenu(ServerPlayer var0, Vec3 var1, double var2) {
      FLPVDeadPlayerLootManager.DeadLoot var4 = getNearestLoot(var1, var2);
      return var4 != null ? openLootMenu(var0, var4.playerUuid) : false;
   }

   public static void tick() {
      LOOT_MAP.entrySet().removeIf(var0 -> var0.getValue().isExpired());
   }

   public static class DeadLoot {
      public final UUID playerUuid;
      public final String playerName;
      public final Vec3 deathPos;
      public final long deathTime;
      public final SimpleContainer container;
      public long emptySince = 0L;
      public UUID activeLooterUuid = null;
      public long lastLootAccessTime = 0L;

      public DeadLoot(UUID var1, String var2, Vec3 var3, List<ItemStack> var4) {
         this.playerUuid = var1;
         this.playerName = var2;
         this.deathPos = var3;
         this.deathTime = System.currentTimeMillis();
         this.container = new SimpleContainer(54);
         int var5 = 0;

         for (ItemStack var7 : var4) {
            if (var7 != null && !var7.isEmpty() && var5 < 54) {
               this.container.setItem(var5++, var7.copy());
            }
         }
      }

      public boolean isEmpty() {
         return this.container.isEmpty();
      }

      public boolean isExpired() {
         long var1 = System.currentTimeMillis();
         if (var1 - this.deathTime > 600000L) {
            return true;
         } else if (this.isEmpty()) {
            if (this.emptySince == 0L) {
               this.emptySince = var1;
            }

            return var1 - this.emptySince > 60000L;
         } else {
            this.emptySince = 0L;
            return false;
         }
      }
   }
}
