package com.flpv.client.look;

import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitFp;
import com.flpv.kit.KitSlot;
import com.flpv.kit.client.KitBodyRender;
import com.flpv.look.LookData;
import com.flpv.look.LookFaceMasks;
import com.flpv.look.LookSlot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

final class HairCover {
   private static final String[] HOODS = new String[]{"maskalat", "ghillie_white", "ghillie_snow"};
   private static final String[] CLOSED = new String[]{"beta7", "ghillie_alpine", "mask_igil", "killa", "tagilla", "tankist", "sso_sniper"};
   private static final int LOOK_EVERY = 10;
   private static final int FORGET = 200;
   private static final Map<UUID, HairCover> ALL = new HashMap<>();
   private static int tick;
   private int worn;
   private int drawn;
   private int looked;
   static int body = -1;

   private HairCover() {
   }

   static int of(Player var0, LookData var1) {
      HairCover var2 = ALL.get(var0.getUUID());
      if (var2 == null) {
         ALL.put(var0.getUUID(), var2 = new HairCover());
         var2.looked = tick - 10;
      }

      var2.drawn = tick;
      if (tick - var2.looked >= 10 || KitBodyRender.preview) {
         var2.looked = tick - (var0.getId() & 3);
         var2.worn = look(var0, var1);
      }

      return var2.worn;
   }

   static int of(UUID var0) {
      if (body >= 0) {
         return body;
      } else {
         HairCover var1 = ALL.get(var0);
         if (var1 != null) {
            return var1.worn;
         } else {
            Player var2 = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getPlayerByUUID(var0);
            return var2 == null ? 0 : of(var2, ClientLook.lookFor(var0));
         }
      }
   }

   static void forget(UUID var0) {
      HairCover var1 = ALL.get(var0);
      if (var1 != null) {
         var1.looked = tick - 10;
      }
   }

   static void clear() {
      ALL.clear();
   }

   static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && !var0.isPaused()) {
         if (++tick % 40 == 0) {
            ALL.values().removeIf(var0x -> tick - var0x.drawn > 200);
         }
      }
   }

   private static int look(Player var0, LookData var1) {
      Optional var2 = CuriosApi.getCuriosInventory(var0).resolve();
      boolean var3 = var2.isPresent();
      return bits(
         var0.getItemBySlot(EquipmentSlot.HEAD),
         var0.getItemBySlot(EquipmentSlot.CHEST),
         var3 ? worn((ICuriosItemHandler)var2.get(), KitSlot.FACE) : ItemStack.EMPTY,
         var3 ? worn((ICuriosItemHandler)var2.get(), KitSlot.EYES) : ItemStack.EMPTY,
         var3 ? worn((ICuriosItemHandler)var2.get(), KitSlot.BACKPACK) : ItemStack.EMPTY,
         var1
      );
   }

   static int bits(ItemStack var0, ItemStack var1, ItemStack var2, ItemStack var3, ItemStack var4, LookData var5) {
      int var6 = var0.isEmpty() ? 0 : 32 | hood(var0);
      if (!var1.isEmpty()) {
         var6 |= 64;
      }

      String var7 = var5 == null ? "" : var5.accessory(LookSlot.FACE);
      if (LookFaceMasks.ofAccessory(var7) != null) {
         var6 |= 16;
      } else if ("glasses_pixel".equals(var7)) {
         var6 |= 1;
      }

      String var8 = path(var2);
      String var9 = path(var3);
      if (!var8.isEmpty()) {
         var6 |= var8.contains("balaclava") ? 4 : 2;
      }

      if (!var9.isEmpty()) {
         var6 |= 1 | (var9.contains("goggles") ? 8 : 0);
      }

      if (!path(var4).isEmpty()) {
         var6 |= 128;
      }

      return (var6 & 4) != 0 ? var6 & 197 : var6;
   }

   private static int hood(ItemStack var0) {
      Item var1 = var0.getItem();
      ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var1);
      if (var2 != null && var2.getPath().equals("kit_helmet_fast")) {
         return 256;
      } else if (KitArmorItem.closed(var0)) {
         return 5;
      } else {
         String var3 = KitFp.geoOf(var1);
         if (var3 == null) {
            return 0;
         } else {
            for (String var7 : HOODS) {
               if (var3.contains(var7)) {
                  return 2;
               }
            }

            for (String var11 : CLOSED) {
               if (var3.contains(var11)) {
                  return 4 | (var3.contains("beta7") ? 1 : 0);
               }
            }

            return 0;
         }
      }
   }

   private static ItemStack worn(ICuriosItemHandler var0, KitSlot var1) {
      Optional var2 = var0.getStacksHandler(var1.curio);
      return !var2.isEmpty() && ((ICurioStacksHandler)var2.get()).getSlots() >= 1
         ? ((ICurioStacksHandler)var2.get()).getStacks().getStackInSlot(0)
         : ItemStack.EMPTY;
   }

   private static String path(ItemStack var0) {
      ResourceLocation var1 = var0.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(var0.getItem());
      return var1 == null ? "" : var1.getPath();
   }
}
