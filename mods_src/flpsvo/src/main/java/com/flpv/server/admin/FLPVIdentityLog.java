package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVRoster;
import java.lang.StackWalker.StackFrame;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class FLPVIdentityLog {
   private static final boolean NICK_GUARD = !"false".equalsIgnoreCase(System.getProperty("flpv.nickCaseGuard", "true"));
   private static final StackWalker WALKER = StackWalker.getInstance();
   private static final Map<String, String> CALLERS = Map.ofEntries(
      Map.entry("FLPVFactionApp.kick", "исключён лидером из фракции"),
      Map.entry("FLPVServerEvents.setPlayerTeam", "команда /fp team"),
      Map.entry("FLPVServerEvents", "команда /fp или событие сервера"),
      Map.entry("FLPVSideBalance", "переход на другую сторону"),
      Map.entry("FLPVOrgs", "вступление в ССО"),
      Map.entry("FLPVKpz", "посадка в КПЗ"),
      Map.entry("ServerPacketHandler.forceBase", "возрождение на базе (принудительно)"),
      Map.entry("ServerPacketHandler", "выбор стороны / возрождение"),
      Map.entry("FLPVRecruiterSessions", "вербовщик"),
      Map.entry("FLPVOnboarding", "вербовщик"),
      Map.entry("FLPVRewipe", "рейвайп")
   );

   private FLPVIdentityLog() {
   }

   static String caller() {
      StackFrame var0 = WALKER.walk(
         var0x -> var0x.filter(
               var0xx -> {
                  String var1x = var0xx.getClassName();
                  return !var1x.equals(FLPVIdentityLog.class.getName())
                        && !var1x.endsWith(".FLPVTeams")
                        && !var1x.endsWith(".FLPVLevels")
                        && !var1x.endsWith(".FLPVKits")
                     ? !var1x.endsWith(".FLPVServerEvents") || !var0xx.getMethodName().equals("changeTeam")
                     : false;
               }
            )
            .findFirst()
            .orElse(null)
      );
      if (var0 == null) {
         return "?";
      } else {
         String var1 = var0.getClassName().substring(var0.getClassName().lastIndexOf(46) + 1);
         int var2 = var1.indexOf(36);
         if (var2 > 0) {
            var1 = var1.substring(0, var2);
         }

         String var3 = var1 + "." + var0.getMethodName() + ":" + var0.getLineNumber();
         String var4 = CALLERS.get(var1 + "." + var0.getMethodName());
         if (var4 == null) {
            var4 = CALLERS.get(var1);
         }

         return var4 == null ? var3 : var4 + " (" + var3 + ")";
      }
   }

   private static String name(UUID var0) {
      try {
         return FLPVFactionApp.nameOfPlayer(var0);
      } catch (Throwable var2) {
         return var0.toString();
      }
   }

   public static void side(UUID var0, FLPVTeam var1, FLPVTeam var2) {
      if (var0 != null && var1 != var2) {
         try {
            String var3 = caller();
            if (var3.startsWith("FLPVDummyManager")) {
               return;
            }

            String var4 = name(var0);
            String var5 = label(var1) + " -> " + label(var2) + " · " + var3;
            if (var2 != null && var2.isPlayable()) {
               FLPVActionLog.log(FLPVLogTypes.Type.SIDE_SET, FLPVFactionLog.actor(), var4, var5, 0L, "");
            } else {
               FLPVActionLog.log(FLPVLogTypes.Type.SIDE_LOST, FLPVFactionLog.actor(), var4, var5, 0L, "");
               FLPV.LOGGER.info("[FLPV] side of {} lost: {}", var4, var5);
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("[FLPV] side journal line failed", var6);
         }
      }
   }

   public static void allSides(int var0) {
      try {
         FLPVActionLog.log(
            FLPVLogTypes.Type.SIDE_LOST, FLPVFactionLog.actor(), "ВСЕ ИГРОКИ", "сброшены стороны всех игроков (" + var0 + ") · " + caller(), 0L, ""
         );
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("[FLPV] side journal line failed", var2);
      }
   }

   public static void rank(UUID var0, String var1, String var2) {
      try {
         FLPVActionLog.log(FLPVLogTypes.Type.RANK_CHANGE, FLPVFactionLog.actor(), name(var0), var1 + " -> " + var2 + " · " + caller(), 0L, "");
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("[FLPV] rank journal line failed", var4);
      }
   }

   public static void inventory(ServerPlayer var0, String var1) {
      if (var0 != null) {
         try {
            int var2 = 0;
            StringBuilder var3 = new StringBuilder();
            Inventory var4 = var0.getInventory();

            for (NonNullList<ItemStack> var6 : List.of(var4.items, var4.armor, var4.offhand)) {
               for (ItemStack var8 : var6) {
                  if (!var8.isEmpty()) {
                     var2++;
                     if (var3.length() < 120) {
                        if (var3.length() > 0) {
                           var3.append(", ");
                        }

                        var3.append(var8.getHoverName().getString()).append(var8.getCount() > 1 ? " x" + var8.getCount() : "");
                     }
                  }
               }
            }

            if (var2 == 0) {
               return;
            }

            String var10 = (var1 == null ? caller() : var1 + " · " + caller()) + " · " + var2 + " стак.: " + var3;
            FLPVActionLog.log(FLPVLogTypes.Type.INVENTORY_WIPE, FLPVFactionLog.actor(), var0.getGameProfile().getName(), var10, 0L, "");
            FLPV.LOGGER.info("[FLPV] inventory of {} cleared: {}", var0.getGameProfile().getName(), var10);
         } catch (Throwable var9) {
            FLPV.LOGGER.warn("[FLPV] inventory journal line failed", var9);
         }
      }
   }

   public static void dataFail(String var0, String var1) {
      try {
         FLPVActionLog.log(FLPVLogTypes.Type.DATA_FAIL, "Сервер", var0, var1, 0L, "");
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("[FLPV] data journal line failed", var3);
      }
   }

   public static boolean refuseOtherCase(ServerPlayer var0) {
      if (var0 != null && var0.server != null && var0.server.isDedicatedServer() && !var0.server.usesAuthentication()) {
         String var1 = var0.getGameProfile().getName();
         if (var1 != null && var0.getUUID().equals(UUIDUtil.createOfflinePlayerUUID(var1))) {
            UUID var2 = var0.getUUID();
            String var3 = null;
            String var4 = var1.toLowerCase(Locale.ROOT);

            for (FLPVTeam var8 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
               for (Entry var10 : FLPVRoster.members(var8)) {
                  String var11 = ((FLPVRoster.Member)var10.getValue()).name;
                  if (var11 != null && !var11.equals(var1) && var11.toLowerCase(Locale.ROOT).equals(var4) && !((UUID)var10.getKey()).equals(var2)) {
                     var3 = var11;
                     break;
                  }
               }

               if (var3 != null) {
                  break;
               }
            }

            if (var3 == null) {
               return false;
            } else {
               FLPVActionLog.log(
                  FLPVLogTypes.Type.NICK_CASE,
                  var1,
                  var3,
                  "вход под ником «"
                     + var1
                     + "», в фракции записан «"
                     + var3
                     + "»"
                     + (NICK_GUARD ? " · вход отклонён" : " · вход разрешён (-Dflpv.nickCaseGuard=false)"),
                  0L,
                  ""
               );
               FLPV.LOGGER
                  .warn("[FLPV] {} logged in, the roster knows the nick as {} (another UUID): {}", new Object[]{var1, var3, NICK_GUARD ? "refused" : "let in"});
               if (!NICK_GUARD) {
                  return false;
               } else {
                  var0.connection
                     .disconnect(
                        Component.literal(
                           "§cВаш ник записан как §e"
                              + var3
                              + "§c.\n§fЗайдите с ником ровно так, с теми же большими и маленькими буквами:\n§fс другим регистром сервер считает вас новым игроком (без стороны, звания и вещей)."
                        )
                     );
                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static String label(FLPVTeam var0) {
      return var0 != null && var0 != FLPVTeam.NONE ? var0.label() : "без стороны";
   }
}
