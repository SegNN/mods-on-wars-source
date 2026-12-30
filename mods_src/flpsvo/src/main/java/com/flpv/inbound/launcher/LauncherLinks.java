package com.flpv.inbound.launcher;

import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.strike.ServerActions;
import com.flpv.inbound.target.Sides;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class LauncherLinks {
   public static final int MAX = 16;

   private LauncherLinks() {
   }

   public static List<GlobalPos> of(ItemStack var0) {
      return ModDataComponents.launchers(var0);
   }

   public static boolean mayCommand(ServerPlayer var0, FixedLauncherBlockEntity var1) {
      if (!ServerActions.mayUse(var0)) {
         return false;
      } else {
         return var1.owner() == null ? var0.hasPermissions(2) : Sides.friendly(var0.server, var1.owner(), var0.getUUID());
      }
   }

   public static Component toggle(ServerPlayer var0, ItemStack var1, FixedLauncherBlockEntity var2) {
      GlobalPos var3 = GlobalPos.of(var0.level().dimension(), var2.getBlockPos());
      ArrayList var4 = new ArrayList<>(of(var1));
      if (var4.remove(var3)) {
         set(var1, var4);
         return Component.translatable("inbound.fixed_launcher.unlinked", new Object[]{var4.size()}).withStyle(ChatFormatting.GRAY);
      } else if (!mayCommand(var0, var2)) {
         return Component.translatable("inbound.fixed_launcher.not_yours").withStyle(ChatFormatting.RED);
      } else if (var4.size() >= 16) {
         return Component.translatable("inbound.fixed_launcher.links_full", new Object[]{16}).withStyle(ChatFormatting.RED);
      } else {
         var4.add(var3);
         set(var1, var4);
         return Component.translatable("inbound.fixed_launcher.linked", new Object[]{var4.size()}).withStyle(ChatFormatting.GOLD);
      }
   }

   public static void forget(ItemStack var0, List<GlobalPos> var1) {
      ArrayList var2 = new ArrayList<>(of(var0));
      if (var2.removeAll(var1)) {
         set(var0, var2);
      }
   }

   private static void set(ItemStack var0, List<GlobalPos> var1) {
      if (var1.isEmpty()) {
         ModDataComponents.removeLaunchers(var0);
      } else {
         ModDataComponents.launchers(var0, List.copyOf(var1));
      }
   }
}
