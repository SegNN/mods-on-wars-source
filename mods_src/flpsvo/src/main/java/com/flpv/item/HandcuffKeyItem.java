package com.flpv.item;

import com.flpv.kpz.FLPVKpz;
import com.flpv.server.admin.FLPVActionLog;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class HandcuffKeyItem extends Item {
   public static final String TAG_VICTIM = "Victim";
   public static final String TAG_NAME = "VictimName";

   public HandcuffKeyItem(Properties var1) {
      super(var1);
   }

   public static ItemStack keyFor(UUID var0, String var1) {
      ItemStack var2 = new ItemStack((ItemLike)FLPVItems.HANDCUFF_KEY.get());
      CompoundTag var3 = var2.getOrCreateTag();
      var3.putUUID("Victim", var0);
      var3.putString("VictimName", var1 == null ? "" : var1);
      return var2;
   }

   @Nullable
   public static UUID victimOf(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      return var1 != null && var1.hasUUID("Victim") ? var1.getUUID("Victim") : null;
   }

   public InteractionResult interactLivingEntity(ItemStack var1, Player var2, LivingEntity var3, InteractionHand var4) {
      if (var2.level().isClientSide) {
         return var3 instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
      } else if (var2 instanceof ServerPlayer var5 && var3 instanceof ServerPlayer var6) {
         UUID var7 = victimOf(var1);
         if (var7 == null || !FLPVKpz.isCuffed(var7)) {
            var5.setItemInHand(var4, new ItemStack((ItemLike)FLPVItems.HANDCUFFS.get()));
            var5.sendSystemMessage(Component.literal("§7[Взаимодействие] §fНа игроке уже нет наручников: ключ снова стал наручниками."));
            return InteractionResult.CONSUME;
         } else if (!var7.equals(var6.getUUID())) {
            var5.sendSystemMessage(
               Component.literal("§c[Взаимодействие] Этот ключ от наручников другого человека (§e" + var1.getOrCreateTag().getString("VictimName") + "§c).")
            );
            return InteractionResult.CONSUME;
         } else {
            String var8 = FLPVKpz.uncuff(var5, var6);
            if (var8 != null) {
               var5.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var8));
               return InteractionResult.CONSUME;
            } else {
               FLPVActionLog.log(var5.getGameProfile().getName(), var6.getGameProfile().getName(), "снял наручники ключом");
               var5.sendSystemMessage(
                  Component.literal("§7[Взаимодействие] §fВы сняли наручники с игрока §e" + var6.getGameProfile().getName() + "§f: ключ снова стал наручниками.")
               );
               return InteractionResult.CONSUME;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public void inventoryTick(ItemStack var1, Level var2, Entity var3, int var4, boolean var5) {
      if (!var2.isClientSide && var3.tickCount % 20 == 7 && var3 instanceof Player var6) {
         UUID var7 = victimOf(var1);
         if (var7 == null || !FLPVKpz.isCuffed(var7)) {
            if (var4 >= 0 && var4 < var6.getInventory().items.size() && var6.getInventory().items.get(var4) == var1) {
               var6.getInventory().items.set(var4, new ItemStack((ItemLike)FLPVItems.HANDCUFFS.get()));
            } else if (var6.getOffhandItem() == var1) {
               var6.getInventory().offhand.set(0, new ItemStack((ItemLike)FLPVItems.HANDCUFFS.get()));
            }
         }
      }
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      String var5 = var1.hasTag() ? var1.getTag().getString("VictimName") : "";
      var3.add(Component.literal(var5.isEmpty() ? "Ключ от наручников" : "Ключ от наручников: " + var5).withStyle(ChatFormatting.GRAY));
      var3.add(Component.literal("ПКМ по этому человеку: снять наручники (ключ снова станет наручниками)").withStyle(ChatFormatting.DARK_GRAY));
   }
}
