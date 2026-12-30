package com.flpv.loadout;

import com.flpv.FLPV;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonGunIndex;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVLoadoutManager {
   private static final Map<String, String> GUN_ID_FIXES = Map.ofEntries(
      Map.entry("maxstuff:spr15hb", "tacz:spr15hb"),
      Map.entry("daffas_arsenal:glock_17", "tacz:glock_17"),
      Map.entry("daffas_arsenal:glock_18_fade", "maxstuff:glock_18c"),
      Map.entry("daffas_arsenal:desert_eagle_blaze", "tacz:deagle"),
      Map.entry("daffas_arsenal:beretta_m92", "tacz:m9a4"),
      Map.entry("daffas_arsenal:usp_s_kill_confirmed", "tacz:hk_mk23"),
      Map.entry("daffas_arsenal:sw_model_3", "tacz:rhino357"),
      Map.entry("daffas_arsenal:awp_dragon_lore", "tacz:ai_awp"),
      Map.entry("daffas_arsenal:m4a4_howl", "tacz:m4a1"),
      Map.entry("daffas_arsenal:ak_47_vulcan", "tacz:ak47"),
      Map.entry("daffas_arsenal:p99", "daffas_arsenal:p99_nohak")
   );

   private FLPVLoadoutManager() {
   }

   public static String getTacZGunId(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && var0.hasTag() ? var0.getTag().getString("GunId") : null;
   }

   public static int getGunDefaultAmmoCount(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            ResourceLocation var1 = new ResourceLocation(var0);
            Optional var2 = TimelessAPI.getCommonGunIndex(var1);
            if (var2.isPresent()) {
               int var3 = ((CommonGunIndex)var2.get()).getGunData().getAmmoAmount();
               if (var3 > 0) {
                  return var3;
               }
            }
         } catch (Throwable var4) {
         }

         String var5 = var0.toLowerCase(Locale.ROOT);
         if (var5.contains("p99")) {
            return 15;
         } else if (var5.contains("hk45")) {
            return 10;
         } else if (var5.contains("m1911") || var5.contains("deagle")) {
            return 7;
         } else if (var5.contains("m9") || var5.contains("p320") || var5.contains("glock_17")) {
            return 17;
         } else {
            return var5.contains("mk23") ? 12 : 30;
         }
      } else {
         return 30;
      }
   }

   public static ItemStack createGunStack(String var0) {
      return createGunStack(var0, null);
   }

   public static ItemStack createGunStack(String var0, String var1) {
      Item var2 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
      if (var2 != null && var2 != Items.AIR) {
         var0 = fixGunId(var0);
         if (!gunKnown(var0)) {
            FLPV.LOGGER.warn("[Guns] no gun {} in the loaded TaCZ packs, not given", var0);
            return ItemStack.EMPTY;
         } else {
            ItemStack var3 = new ItemStack(var2);
            CompoundTag var4 = new CompoundTag();
            var4.putString("GunId", var0);
            String var5 = var0 != null ? var0.toLowerCase(Locale.ROOT) : "";
            boolean var6 = var5.contains("pistol")
               || var5.contains("p99")
               || var5.contains("hk45")
               || var5.contains("m1911")
               || var5.contains("deagle")
               || var5.contains("mk23")
               || var5.contains("p320")
               || var5.contains("m9");
            var4.putString("GunFireMode", var6 ? "SEMI" : "AUTO");
            var4.putInt("GunCurrentAmmoCount", getGunDefaultAmmoCount(var0));
            var4.putBoolean("HasBulletInBarrel", true);
            if (var1 != null && !var1.isEmpty()) {
               try {
                  var4.merge(TagParser.parseTag(var1));
               } catch (Throwable var8) {
               }
            }

            var3.setTag(var4);
            return var3;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static String fixGunId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = GUN_ID_FIXES.get(var0.trim().toLowerCase(Locale.ROOT));
         return var1 != null && !gunKnownStrict(var0) ? var1 : var0;
      }
   }

   private static boolean gunKnownStrict(String var0) {
      try {
         ResourceLocation var1 = ResourceLocation.tryParse(var0.trim());
         return var1 != null && TimelessAPI.getCommonGunIndex(var1).isPresent();
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean gunKnown(String var0) {
      if (var0 != null && !var0.isBlank()) {
         try {
            ResourceLocation var1 = ResourceLocation.tryParse(var0.trim());
            if (var1 == null) {
               return false;
            } else {
               return TimelessAPI.getCommonGunIndex(var1).isPresent() ? true : TimelessAPI.getAllCommonGunIndex().isEmpty();
            }
         } catch (Throwable var2) {
            return true;
         }
      } else {
         return false;
      }
   }

   public static void fixInventoryGunIds(ServerPlayer var0) {
      try {
         int var1 = fixGunIds(var0.getInventory()) + fixGunIds(var0.getEnderChestInventory());
         if (var1 > 0) {
            FLPV.LOGGER.info("[Guns] {}: {} gun(s) with an old GunId fixed", var0.getGameProfile().getName(), var1);
         }
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("[Guns] GunId fix of {} failed", var0.getGameProfile().getName(), var2);
      }
   }

   private static int fixGunIds(Container var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.getContainerSize(); var2++) {
         ItemStack var3 = var0.getItem(var2);
         if (!var3.isEmpty() && var3.hasTag() && var3.getTag().contains("GunId", 8)) {
            String var4 = var3.getTag().getString("GunId");
            String var5 = fixGunId(var4);
            if (!var5.equals(var4) && gunKnown(var5)) {
               var3.getTag().putString("GunId", var5);
               var0.setChanged();
               var1++;
            }
         }
      }

      return var1;
   }

   public static ItemStack createItemByName(String var0, int var1) {
      return createItemByName(var0, var1, null);
   }

   public static ItemStack createItemByName(String var0, int var1, String var2) {
      try {
         Item var3 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var0));
         if (var3 != null && var3 != Items.AIR) {
            ItemStack var4 = new ItemStack(var3, var1);
            if (var2 != null && !var2.isEmpty()) {
               var4.setTag(TagParser.parseTag(var2));
            }

            return var4;
         } else {
            return ItemStack.EMPTY;
         }
      } catch (Throwable var5) {
         return ItemStack.EMPTY;
      }
   }

   public static boolean isTacZGun(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && "tacz:modern_kinetic_gun".equals(var1.toString());
      } else {
         return false;
      }
   }

   public static String getGunAttachmentId(ItemStack var0, String var1) {
      if (var0 != null && !var0.isEmpty() && var0.hasTag()) {
         CompoundTag var2 = var0.getTag();
         String var3 = "Attachment" + var1.toUpperCase(Locale.ROOT);
         if (var2 != null && var2.contains(var3, 10)) {
            CompoundTag var4 = var2.getCompound(var3);
            if (var4.contains("tag", 10)) {
               return var4.getCompound("tag").getString("AttachmentId");
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static void setGunAttachment(ItemStack var0, String var1, String var2) {
      if (var0 != null && !var0.isEmpty()) {
         CompoundTag var3 = var0.getOrCreateTag();
         String var4 = "Attachment" + var1.toUpperCase(Locale.ROOT);
         if (var2 != null && !var2.isEmpty()) {
            CompoundTag var5 = new CompoundTag();
            var5.putByte("Count", (byte)1);
            var5.putString("id", "tacz:attachment");
            CompoundTag var6 = new CompoundTag();
            var6.putString("AttachmentId", var2);
            var5.put("tag", var6);
            var3.put(var4, var5);
         } else {
            var3.remove(var4);
         }
      }
   }

   public static void removeGunAttachment(ItemStack var0, String var1) {
      setGunAttachment(var0, var1, null);
   }

   public static ItemStack createAttachmentStack(String var0) {
      Item var1 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "attachment"));
      if (var1 != null && var1 != Items.AIR) {
         ItemStack var2 = new ItemStack(var1);
         CompoundTag var3 = new CompoundTag();
         var3.putString("AttachmentId", var0);
         var2.setTag(var3);
         return var2;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static void wipeAllSavedLoadouts() {
      try {
         Path var0 = Path.of("player_inventories");
         if (Files.exists(var0)) {
            try (Stream<Path> var1 = Files.list(var0)) {
               var1.filter(var0x -> var0x.getFileName().toString().endsWith("_loadouts.json")).forEach(var0x -> {
                  try {
                     Files.deleteIfExists(var0x);
                  } catch (Exception var2) {
                  }
               });
            }
         }
      } catch (Exception var6) {
      }
   }
}
