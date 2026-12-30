package com.flpv.guncarry;

import com.flpv.apps.FLPVApps;
import com.tacz.guns.api.item.IGun;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class GunCarry {
   public static final String APP = "guns";
   public static final int S_GUNS = 1;
   public static final int MOST = 4;
   private static final double RANGE = 128.0;
   private static final Map<UUID, List<ItemStack>> TOLD = new ConcurrentHashMap<>();

   private GunCarry() {
   }

   public static List<ItemStack> carried(Player var0) {
      Inventory var1 = var0.getInventory();
      ArrayList<ItemStack> var2 = null;

      for (int var3 = 0; var3 < 9; var3++) {
         ItemStack var4 = (ItemStack)var1.items.get(var3);
         if (!var4.isEmpty() && var4.getItem() instanceof IGun) {
            if (var2 == null) {
               var2 = new ArrayList<>(4);
            }

            var2.add(var4);
            if (var2.size() == 4) {
               break;
            }
         }
      }

      return var2 == null ? List.of() : var2;
   }

   private static boolean same(List<ItemStack> var0, List<ItemStack> var1) {
      if (var0.size() != var1.size()) {
         return false;
      } else {
         for (int var2 = 0; var2 < var0.size(); var2++) {
            if (!same((ItemStack)var0.get(var2), (ItemStack)var1.get(var2))) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean seen(String var0) {
      return var0.equals("GunId")
         || var0.equals("GunDisplayId")
         || var0.equals("LaserColor")
         || var0.equals("FlpvSkin")
         || var0.startsWith("Attachment") && !var0.equals("AttachmentLock");
   }

   private static boolean same(ItemStack var0, ItemStack var1) {
      if (var0 == var1) {
         return true;
      } else if (var0.getItem() != var1.getItem()) {
         return false;
      } else {
         CompoundTag var2 = var0.getTag();
         CompoundTag var3 = var1.getTag();
         if (var2 != null && var3 != null) {
            for (String var5 : var2.getAllKeys()) {
               if (seen(var5) && !var2.get(var5).equals(var3.get(var5))) {
                  return false;
               }
            }

            for (String var7 : var3.getAllKeys()) {
               if (seen(var7) && !var2.contains(var7)) {
                  return false;
               }
            }

            return true;
         } else {
            return var2 == var3;
         }
      }
   }

   private static ItemStack picture(ItemStack var0) {
      ItemStack var1 = new ItemStack(var0.getItem());
      CompoundTag var2 = var0.getTag();
      if (var2 != null) {
         CompoundTag var3 = new CompoundTag();

         for (String var5 : var2.getAllKeys()) {
            if (seen(var5)) {
               var3.put(var5, var2.get(var5).copy());
            }
         }

         var1.setTag(var3);
      }

      return var1;
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && (var1.tickCount + var1.getId()) % 4 == 0) {
         List<ItemStack> var7 = !var1.isSpectator() && var1.isAlive() ? carried(var1) : List.of();
         List<ItemStack> var3 = TOLD.getOrDefault(var1.getUUID(), List.of());
         if ((!var7.isEmpty() || !var3.isEmpty()) && !same(var7, var3)) {
            ArrayList<ItemStack> var4 = new ArrayList<>(var7.size());

            for (ItemStack var6 : var7) {
               var4.add(picture(var6));
            }

            if (var4.isEmpty()) {
               TOLD.remove(var1.getUUID());
            } else {
               TOLD.put(var1.getUUID(), var4);
            }

            for (ServerPlayer var9 : var1.serverLevel().players()) {
               if (var9 != var1 && var9.distanceToSqr(var1) < 16384.0) {
                  tell(var9, var1, var4);
               }
            }
         }
      }
   }

   private static void tell(ServerPlayer var0, ServerPlayer var1, List<ItemStack> var2) {
      FLPVApps.send(var0, "guns", 1, var2x -> {
         var2x.writeVarInt(var1.getId());
         var2x.writeByte(var2.size());

         for (ItemStack var4 : var2) {
            var2x.writeItem(var4);
         }
      });
   }

   @SubscribeEvent
   public static void sees(StartTracking var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getTarget() instanceof ServerPlayer var2) {
         tell(var1, var2, TOLD.getOrDefault(var2.getUUID(), List.of()));
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      TOLD.remove(var0.getEntity().getUUID());
   }
}
