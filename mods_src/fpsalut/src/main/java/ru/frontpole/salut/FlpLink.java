package ru.frontpole.salut;

import com.flpv.apps.FLPVBank;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVUserDataManager.UserData;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class FlpLink {
   private static UserData data(ServerPlayer p) {
      return FLPVUserDataManager.getUserData(p.getUUID(), p.getGameProfile().getName());
   }

   static void check() throws Exception {
      UserData.class.getField("dollars");
      UserData.class.getField("coins");
      FLPVUserDataManager.class.getMethod("coinSpendRefusal", ServerPlayer.class, UserData.class);
      FLPVUserDataManager.class.getMethod("saveUserDataChecked", String.class, UserData.class);
      FLPVUserDataManager.class.getMethod("triggerSync", ServerPlayer.class);
      FLPVBackendClient.class.getMethod("syncUserDataAsync", String.class, UserData.class);
      FLPVBank.class.getMethod("note", String.class, String.class);
      FLPVDummyEntity.class.getMethod("isSanta");
      FLPVActionLog.class.getMethod("log", Type.class, String.class, String.class, String.class, long.class, String.class);
   }

   private static boolean saved(String name, UserData d) {
      try {
         return FLPVUserDataManager.saveUserDataChecked(name, d);
      } catch (Throwable var3) {
         Salut.LOG.error("[Salut] профиль {} не записан", name, var3);
         return false;
      }
   }

   static long dollars(ServerPlayer p) {
      UserData d = data(p);
      return d == null ? 0L : (long)d.dollars;
   }

   static int coins(ServerPlayer p) {
      UserData d = data(p);
      return d == null ? 0 : d.coins;
   }

   static String payDollars(ServerPlayer p, int n, String what) {
      String name = p.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         UserData d = data(p);
         if (d == null) {
            return "Данные игрока недоступны.";
         }

         if (d.dollars < n) {
            return "Не хватает денег: нужно " + n + " $.";
         }

         FLPVBank.note(name, "Дед Мороз: " + what);
         d.dollars -= n;
         if (!saved(name, d)) {
            d.dollars += n;
            return "Покупка не записалась, деньги на месте. Попробуй ещё раз.";
         }
      }

      FLPVUserDataManager.triggerSync(p);
      FLPVActionLog.log(name, "Дед Мороз", "покупка", what + " за " + n + " $");
      return null;
   }

   static String payCoins(ServerPlayer p, int n, String what) {
      String name = p.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         UserData d = data(p);
         if (d == null) {
            return "Данные игрока недоступны.";
         }

         if (d.coins < n) {
            return "Не хватает FP коинов: нужно " + n + ", у вас " + d.coins + ".";
         }

         String unverified = FLPVUserDataManager.coinSpendRefusal(p, d);
         if (unverified != null) {
            return unverified;
         }

         d.coins -= n;
         if (!saved(name, d)) {
            d.coins += n;
            return "Покупка не записалась, FP на месте. Попробуй ещё раз.";
         }

         FLPVBackendClient.syncUserDataAsync(name, d);
      }

      FLPVUserDataManager.triggerSync(p);
      FLPVActionLog.log(Type.DONATE_BUY, name, "Донат", name + " купил у Деда Мороза «" + what + "» за " + n + " FP (списано с профиля).", -((long)n), "FP");
      return null;
   }

   static void backCoins(ServerPlayer p, int n, String what) {
      String name = p.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         UserData d = data(p);
         if (d == null) {
            throw new IllegalStateException("no data");
         }

         d.coins += n;
         if (!saved(name, d)) {
            d.coins -= n;
            throw new IllegalStateException("the profile is not written");
         }

         FLPVBackendClient.syncUserDataAsync(name, d);
      }

      FLPVUserDataManager.triggerSync(p);
      FLPVActionLog.log(Type.DONATE_BUY, name, "Донат", name + ": возврат за «" + what + "», " + n + " FP.", (long)n, "FP");
   }

   static void log(ServerPlayer p, String what) {
      FLPVActionLog.log(p.getGameProfile().getName(), "Фейерверки", "салют", what);
   }

   static boolean nearSanta(ServerPlayer p) {
      return !p.serverLevel().getEntitiesOfClass(FLPVDummyEntity.class, p.getBoundingBox().inflate(8.0), entity -> { try { return (boolean)entity.getClass().getMethod("isSanta").invoke(entity); } catch (ReflectiveOperationException ex) { return false; } }).isEmpty();
   }

   static String zone(ServerPlayer p, Vec3 at) {
      return FLPVCapture.inAnyPoint(at.x, at.z) ? "На точке захвата фейерверки не поджечь." : null;
   }
}
