package com.flpv;

import com.flpv.config.WalkieTalkieConfig;
import com.flpv.item.WalkieTalkieItem;
import java.util.ArrayList;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WalkieTalkieUtil {
   public static ItemStack getWalkieTalkieInHand(Player var0) {
      ItemStack var1 = var0.getItemInHand(InteractionHand.MAIN_HAND);
      ItemStack var2 = var0.getItemInHand(InteractionHand.OFF_HAND);
      if (var1.getItem() instanceof WalkieTalkieItem) {
         return var1;
      } else {
         return var2.getItem() instanceof WalkieTalkieItem ? var2 : null;
      }
   }

   public static boolean canBroadcastToReceiver(Level var0, Level var1, Vec3 var2, Vec3 var3, int var4) {
      double var5 = var0.dimensionType().coordinateScale();
      double var7 = var1.dimensionType().coordinateScale();
      double var9 = WalkieTalkieConfig.applyDimensionScale ? var4 / Math.max(var5, var7) : var4;
      return var2.closerThan(var3, var9);
   }

   public static ArrayList<ItemStack> getWalkieTalkies(Player var0) {
      ArrayList var1 = new ArrayList();
      Inventory var2 = var0.getInventory();

      for (ItemStack var4 : var2.items) {
         if (!var4.isEmpty() && var4.getItem() instanceof WalkieTalkieItem && var4.hasTag()) {
            var1.add(var4);
         }
      }

      for (ItemStack var6 : var2.offhand) {
         if (!var6.isEmpty() && var6.getItem() instanceof WalkieTalkieItem && var6.hasTag()) {
            var1.add(var6);
         }
      }

      return var1;
   }

   @Nullable
   public static ItemStack getOptimalWalkieTalkieRange(Player var0) {
      ArrayList<ItemStack> var1 = getWalkieTalkies(var0);
      if (var1.isEmpty()) {
         return null;
      } else {
         ItemStack var2 = null;
         int var3 = 0;

         for (ItemStack var5 : var1) {
            if (var5.getItem() instanceof WalkieTalkieItem var6 && var6.getRange() > var3) {
               var2 = var5;
               var3 = var6.getRange();
            }
         }

         return var2;
      }
   }

   @Nullable
   public static ItemStack getWalkieTalkieActivated(Player var0) {
      ItemStack var1 = getOptimalWalkieTalkieRange(var0);
      return var1 != null && var1.getTag() != null && var1.getTag().getBoolean("walkietalkie.activate") ? var1 : null;
   }

   public static int loop(int var0, int var1, int var2) {
      if (var0 > var2) {
         var0 = var1;
      } else if (var0 < var1) {
         var0 = var2;
      }

      return var0;
   }

   public static void playLocalWalkieTalkieSound(Level var0, double var1, double var3, double var5, SoundEvent var7, SoundSource var8, float var9, float var10) {
      if (var0 instanceof ServerLevel var11) {
         ClientboundSoundPacket var12 = new ClientboundSoundPacket(Holder.direct(var7), var8, var1, var3, var5, var9, var10, var11.getRandom().nextLong());

         for (ServerPlayer var14 : var11.players()) {
            double var15 = var14.getX() - var1;
            double var17 = var14.getY() - var3;
            double var19 = var14.getZ() - var5;
            if (var15 * var15 + var17 * var17 + var19 * var19 <= 64.0) {
               var14.connection.send(var12);
            }
         }
      }
   }

   public static void playWalkieTalkieSoundToPlayer(ServerPlayer var0, SoundEvent var1, SoundSource var2, float var3, float var4) {
      if (var0 != null && var0.connection != null) {
         ServerLevel var5 = var0.serverLevel();
         var0.connection
            .send(
               new ClientboundSoundPacket(
                  Holder.direct(var1), var2, var0.getX(), var0.getY(), var0.getZ(), var3, var4, var5.getRandom().nextLong()
               )
            );
      }
   }
}
