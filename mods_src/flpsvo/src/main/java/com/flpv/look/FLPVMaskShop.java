package com.flpv.look;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.donate.FLPVDonate;
import com.flpv.donate.FLPVTopDonors;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.kit.KitShop;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVMaskShop {
   public static final String APP = "mask";
   public static final int C_STATE = 1;
   public static final int C_BUY = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   private static final Map<UUID, Set<String>> OWNED = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_BUY = new ConcurrentHashMap<>();
   private static boolean loaded;

   private FLPVMaskShop() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("masks.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         OWNED.clear();
         FLPVMaskShop.Store var0 = FLPVJson.read(file(), FLPVMaskShop.Store.class);
         if (var0 != null && var0.owned != null) {
            for (Entry<String, List<String>> var2 : var0.owned.entrySet()) {
               try {
                  KeySetView<String, Boolean> var3 = ConcurrentHashMap.newKeySet();
                  if (var2.getValue() != null) {
                     for (String var5 : var2.getValue()) {
                        if (LookFaceMasks.byId(var5) != null) {
                           var3.add(var5);
                        }
                     }
                  }

                  if (!var3.isEmpty()) {
                     OWNED.put(UUID.fromString(var2.getKey()), var3);
                  }
               } catch (IllegalArgumentException var6) {
               }
            }
         }
      }
   }

   private static synchronized void save() {
      FLPVMaskShop.Store var0 = new FLPVMaskShop.Store();

      for (Entry var2 : OWNED.entrySet()) {
         var0.owned.put(((UUID)var2.getKey()).toString(), new ArrayList<>((Collection<? extends String>)var2.getValue()));
      }

      FLPVJson.write(file(), var0, false);
   }

   public static List<String> owned(UUID var0) {
      ensureLoaded();
      Set var1 = OWNED.get(var0);
      ArrayList var2 = new ArrayList();
      if (var1 == null) {
         return var2;
      } else {
         for (LookFaceMasks.Mask var4 : LookFaceMasks.all()) {
            if (var1.contains(var4.id())) {
               var2.add(var4.id());
            }
         }

         return var2;
      }
   }

   public static boolean owns(UUID var0, String var1) {
      ensureLoaded();
      Set var2 = OWNED.get(var0);
      return var2 != null && var2.contains(var1);
   }

   public static boolean hasAny(UUID var0) {
      ensureLoaded();
      Set var1 = OWNED.get(var0);
      return var1 != null && !var1.isEmpty();
   }

   public static boolean take(UUID var0, String var1) {
      ensureLoaded();
      Set var2 = OWNED.get(var0);
      if (var2 != null && var2.remove(var1)) {
         save();
         return true;
      } else {
         return false;
      }
   }

   public static void give(UUID var0, String var1) {
      if (LookFaceMasks.byId(var1) != null) {
         ensureLoaded();
         OWNED.computeIfAbsent(var0, var0x -> ConcurrentHashMap.newKeySet()).add(var1);
         save();
      }
   }

   public static LookData filterLook(ServerPlayer var0, LookData var1) {
      if (var1 == null) {
         return null;
      } else {
         for (LookSlot var5 : LookSlot.values()) {
            LookFaceMasks.Mask var6 = LookFaceMasks.ofAccessory(var1.accessory(var5));
            if (var6 != null && !owns(var0.getUUID(), var6.id())) {
               var1.setAccessory(var5, null);
            }
         }

         return var1;
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0);
            break;
         case 2:
            String var3 = var2.readUtf(48);
            long var4 = System.currentTimeMillis();
            Long var6 = LAST_BUY.get(var0.getUUID());
            if (var6 != null && var4 - var6 < 600L) {
               return;
            }

            LAST_BUY.put(var0.getUUID(), var4);
            String var7 = FLPVRecruitPath.shopRefusal(var0, null);
            String var8 = var7 != null ? var7 : buy(var0, var3);
            LookFaceMasks.Mask var9 = LookFaceMasks.byId(var3);
            FLPVApps.send(var0, "mask", 2, var2x -> {
               var2x.writeBoolean(var8 == null);
               var2x.writeUtf(var8 == null ? "Куплено! Маска «" + var9.name() + "» в инвентаре, надевается в шкафчике." : var8, 120);
            });
            sendState(var0);
            if (var8 == null) {
               FLPVDonate.sendInventory(var0);
            }
            break;
         case 3:
         case 4:
         case 5:
         case 6:
         case 7:
         case 8:
         case 9:
         case 12:
         case 14:
         case 15:
         case 16:
         case 17:
         case 18:
         case 19:
         default:
            FLPVSkinMarket.handle(var0, var1, var2);
            break;
         case 10:
         case 11:
         case 20:
         case 21:
            KitShop.handle(var0, var1, var2);
            break;
         case 13:
            FLPVTopDonors.handle(var0);
      }
   }

   public static String buy(ServerPlayer var0, String var1) {
      LookFaceMasks.Mask var2 = LookFaceMasks.byId(var1);
      if (var2 == null) {
         return "Такой маски нет.";
      } else if (owns(var0.getUUID(), var1)) {
         return "Эта маска уже ваша.";
      } else {
         String var3 = var0.getGameProfile().getName();
         int var4 = var2.coins();
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var0.getUUID(), var3);
            if (var6 == null) {
               return "Данные игрока недоступны.";
            }

            if (var6.coins < var4) {
               return "Не хватает FP коинов: нужно " + var4 + ", у вас " + var6.coins + ".";
            }

            String var7 = FLPVUserDataManager.coinSpendRefusal(var0, var6);
            if (var7 != null) {
               return var7;
            }

            var6.coins -= var4;
            FLPVUserDataManager.saveUserData(var3, var6);
            give(var0.getUUID(), var1);
            FLPVBackendClient.syncUserDataAsync(var3, var6);
         }

         FLPVUserDataManager.triggerSync(var0);
         FLPVActionLog.log(
            FLPVLogTypes.Type.DONATE_BUY,
            var3,
            "Донат",
            var3 + " купил маску «" + var2.name() + "» (" + var2.rarity().label.toLowerCase(Locale.ROOT) + ") за " + var4 + " FP (списано с профиля).",
            -var4,
            "FP"
         );
         return null;
      }
   }

   public static void sendState(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var2 = var1 == null ? 0 : var1.coins;
      List<String> var3 = owned(var0.getUUID());
      FLPVApps.send(var0, "mask", 1, var2x -> {
         var2x.writeInt(var2);
         var2x.writeVarInt(var3.size());

         for (String var4 : var3) {
            var2x.writeUtf(var4, 48);
         }
      });
   }

   public static void testReset() {
      OWNED.clear();
      LAST_BUY.clear();
      loaded = true;
   }

   private static final class Store {
      int version = 1;
      Map<String, List<String>> owned = new HashMap<>();
   }
}
