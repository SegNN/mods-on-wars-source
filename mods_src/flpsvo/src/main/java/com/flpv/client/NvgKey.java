package com.flpv.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;

final class NvgKey {
   private static final TagKey<Item> GOGGLES = TagKey.create(Registries.ITEM, new ResourceLocation("fracturepoint", "has_goggle"));
   private static final TagKey<Item> THERMAL = TagKey.create(Registries.ITEM, new ResourceLocation("fracturepoint", "has_thermal"));
   private static boolean told;

   private NvgKey() {
   }

   static void tick(Minecraft var0) {
      if (!told && var0.player != null && var0.player.tickCount % 20 == 0 && var0.player.tickCount >= 100) {
         boolean var1 = var0.player.getItemBySlot(EquipmentSlot.HEAD).is(THERMAL);
         if (var1 || var0.player.getItemBySlot(EquipmentSlot.HEAD).is(GOGGLES)) {
            told = true;
            KeyMapping var2 = find(var0, "key.warborn.toggle_special_vision");
            KeyMapping var3 = find(var0, "key.warborn.toggle_helmet_top");
            if (var2 != null) {
               if (var2.isUnbound()) {
                  var2.setKey(Type.KEYSYM.getOrCreate(333));
                  KeyMapping.resetMapping();
                  var0.options.save();
               }

               String var4 = (var1 ? "§a[Тепловизор] §fВключить тепловизор: §e" : "§a[ПНВ] §fВключить ночное видение: §e") + var2.getTranslatedKeyMessage().getString();
               if (var3 != null && !var3.isUnbound()) {
                  var4 = var4 + "§f, поднять или опустить прибор: §e" + var3.getTranslatedKeyMessage().getString();
               }

               var0.player.displayClientMessage(Component.literal(var4 + "§f. Клавиши меняются в настройках управления."), false);
            }
         }
      }
   }

   private static KeyMapping find(Minecraft var0, String var1) {
      for (KeyMapping var5 : var0.options.keyMappings) {
         if (var5 != null && var1.equals(var5.getName())) {
            return var5;
         }
      }

      return null;
   }
}
