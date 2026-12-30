package com.flpv.donate;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVPayDay;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.flpv.look.FLPVDrawnPatch;
import com.flpv.look.FLPVMaskShop;
import com.flpv.org.FLPVOrgApp;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.util.FLPVSite;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVDonate {
   public static final String APP_DON = "don";
   public static final String APP_INV = "inv";
   public static final int C_STATE = 1;
   public static final int C_BUY = 2;
   public static final int C_REFRESH = 3;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int C_ORDER = 4;
   public static final int S_RECEIPT = 3;
   public static final int C_INV = 1;
   public static final int C_TOGGLE = 2;
   public static final int C_EQUIP = 3;
   public static final int S_INV = 1;
   private static FLPVDonate.Config config;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_REFRESH = new ConcurrentHashMap<>();
   private static final long DAY_MS = 86400000L;
   private static final ThreadLocal<String[]> ORDER_WORDS = new ThreadLocal<>();
   private static final ThreadLocal<FLPVDonateOrders.Order> ORDER_MADE = new ThreadLocal<>();

   private FLPVDonate() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("donate.json");
   }

   public static synchronized FLPVDonate.Config config() {
      if (config == null) {
         FLPVDonate.Config var0 = FLPVJson.read(file(), FLPVDonate.Config.class);
         if (var0 == null) {
            var0 = new FLPVDonate.Config();
            var0.version = 5;
            FLPVJson.write(file(), var0, true);
         } else if (var0.version < 2) {
            FLPVDonate.Config var1 = new FLPVDonate.Config();
            var0.version = 2;
            var0.ssoCoins = var1.ssoCoins;
            var0.pmcCoins = var1.pmcCoins;
            var0.unitFreeCoins = var1.unitFreeCoins;
            var0.termDays = var1.termDays;
            var0.graceDays = var1.graceDays;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 3) {
            if (var0.patchCoins == 200) {
               var0.patchCoins = 170;
            }

            if (var0.gunSkinCoins == 400) {
               var0.gunSkinCoins = 200;
            }

            var0.version = 3;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 4) {
            if (var0.patchCoins == 170 || var0.patchCoins == 200) {
               var0.patchCoins = 120;
            }

            if (var0.patchDays <= 0) {
               var0.patchDays = 30;
            }

            var0.version = 4;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 5) {
            if (var0.ssoCoins == 2000) {
               var0.ssoCoins = 3000;
            }

            if (var0.pmcCoins == 2500) {
               var0.pmcCoins = 4000;
            }

            var0.version = 5;
            FLPVJson.write(file(), var0, true);
         }

         var0.storeUrl = FLPVSite.fix(var0.storeUrl);
         if (var0.storeUrl == null || !var0.storeUrl.startsWith("https://")) {
            var0.storeUrl = (new FLPVDonate.Config()).storeUrl;
         }

         var0.ssoCoins = Math.max(0, var0.ssoCoins);
         var0.pmcCoins = Math.max(0, var0.pmcCoins);
         var0.unitFreeCoins = Math.max(0, var0.unitFreeCoins);
         var0.patchCoins = Math.max(0, var0.patchCoins);
         var0.gunSkinCoins = Math.max(0, var0.gunSkinCoins);
         var0.patchDays = Math.max(0, Math.min(3650, var0.patchDays));
         var0.drawnPatchCoins = Math.max(0, var0.drawnPatchCoins);
         var0.drawnPatchDays = Math.max(1, Math.min(3650, var0.drawnPatchDays));
         var0.gearKeepCoins = Math.max(0, var0.gearKeepCoins);
         var0.orderFigureCoins = Math.max(0, var0.orderFigureCoins);
         var0.gearKeepDays = Math.max(1, Math.min(3650, var0.gearKeepDays));
         var0.toyotaRentCoins = Math.max(0, var0.toyotaRentCoins);
         var0.toyotaRentDays = Math.max(1, Math.min(3650, var0.toyotaRentDays));
         var0.termDays = Math.max(0, Math.min(3650, var0.termDays));
         var0.graceDays = Math.max(0, Math.min(365, var0.graceDays));
         config = var0;
      }

      return config;
   }

   public static synchronized void resetForTests() {
      config = new FLPVDonate.Config();
      config.version = 5;
   }

   private static FLPVUserDataManager.UserData data(ServerPlayer var0) {
      return FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
   }

   public static boolean ssoActive(FLPVUserDataManager.UserData var0) {
      return var0 != null && var0.elite && !var0.ssoOff;
   }

   public static boolean pmcActive(FLPVUserDataManager.UserData var0) {
      return var0 != null && var0.pmc && !var0.pmcOff;
   }

   public static boolean ssoActive(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
      return ssoActive(var1) || FLPVOrgs.isMemberOf(var0.getUUID(), "sso");
   }

   public static boolean pmcActive(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
      return pmcActive(var1) || FLPVOrgs.isMemberOf(var0.getUUID(), "pmc");
   }

   public static boolean hasPatches(FLPVUserDataManager.UserData var0) {
      if (var0 != null && var0.inventory != null) {
         for (FLPVUserDataManager.ItemData var2 : var0.inventory) {
            if (isPatch(var2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isPatch(FLPVUserDataManager.ItemData var0) {
      return var0 != null && var0.patchId != null && !var0.patchId.isEmpty();
   }

   public static boolean hasDonate(FLPVUserDataManager.UserData var0) {
      return var0 != null && (var0.elite || var0.pmc || var0.unitFree || hasPatches(var0));
   }

   public static void applyRuntime(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
   }

   public static String vehicleOfferId(FLPVFactoryCatalog.Entry var0) {
      return "v" + String.format(Locale.ROOT, "%08x", var0.id.hashCode());
   }

   private static List<FLPVDonate.Offer> vehicleOffers(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return var1;
         } else {
            for (FLPVFactoryCatalog.Entry var4 : FLPVFactoryCatalog.donateVehicles()) {
               String var5 = FLPVFactoryCatalog.vehicleSide(var4);
               if (var5 != null && IvfRules.sideServes(var5, var2.configName())) {
                  boolean var6 = FLPVVehicleClass.of(var4.vehicleRegistry, var4.vehicleSub) != FLPVVehicleClass.Kind.LIGHT;
                  String var7 = FLPVVehicleClass.unitTag(var4.vehicleRegistry, var4.vehicleSub);
                  ArrayList var8 = new ArrayList();
                  var8.add("Ваша навсегда: машина ждёт в личном ангаре");
                  var8.add("Уничтожили — через 30 мин снова в ангаре");
                  var8.add(
                     var6
                        ? "Тяжёлая техника: выезд только для " + (var7.isEmpty() ? "ТБ" : var7) + " (или «Без ограничений техники»)"
                        : "Лёгкая техника: для любого подразделения"
                  );
                  var8.add("Окраска и обвесы — в личном ангаре");
                  var1.add(
                     new FLPVDonate.Offer(
                        vehicleOfferId(var4),
                        var4.name != null && !var4.name.isBlank() ? var4.name : var4.vehicleSub,
                        var6 ? "ДОНАТ-ТЕХНИКА · ТЯЖЁЛАЯ · " + (var7.isEmpty() ? "ТБ" : var7) : "ДОНАТ-ТЕХНИКА · ЛИЧНЫЙ АНГАР",
                        var8,
                        FLPVFactoryCatalog.donateCoins(var4),
                        false,
                        false,
                        var4
                     )
                  );
               }
            }

            return var1;
         }
      }
   }

   private static List<FLPVDonate.Offer> offers(ServerPlayer var0) {
      return new ArrayList<>(baseOffers());
   }

   private static List<FLPVDonate.Offer> baseOffers() {
      FLPVDonate.Config var0 = config();
      FLPVOrgs.Config var1 = FLPVOrgs.config();
      return List.of(
         new FLPVDonate.Offer(
            "sso",
            "ССО",
            "СИЛЫ СПЕЦИАЛЬНЫХ ОПЕРАЦИЙ · ЭЛИТНЫЙ ОТРЯД",
            List.of(
               "Нашивка отряда на всех бойцов, ×1,5 к награде за ящики",
               "Без лимитов на технику, оружие и закупки",
               "PAY DAY " + FLPVPayDay.ssoSalary() + " $ в час, завод и поставщик по ценам ЧВК +7%",
               "Наручники, обыск и помощь ВП и другим подразделениям",
               "Покраска и надпись на технике раз в месяц, набор до " + var1.ssoRecruits + " бойцов",
               termLine(var0)
            ),
            var0.ssoCoins,
            false,
            var0.termDays > 0
         ),
         new FLPVDonate.Offer(
            "pmc",
            "ЧВК",
            "СТАТУС И СВОЯ ВОЕННАЯ КОМПАНИЯ",
            List.of(
               "Набор до " + var1.pmcRecruits + " игроков по приглашению",
               "Нашивка каждому участнику, рисуется один раз",
               "Снятие ограничений по подразделениям на всю ЧВК",
               "Повышенный PAY DAY: " + FLPVPayDay.config().org + " $ в час",
               "Контракты фракций за доллары",
               "Своя казна, название и флаг компании",
               termLine(var0)
            ),
            var0.pmcCoins,
            false,
            var0.termDays > 0
         ),
         new FLPVDonate.Offer(
            "ovehicle",
            "ТЕХНИКА НА ЗАКАЗ",
            "ВОЕННАЯ МАШИНА ПОД ВАШ СТИЛЬ",
            List.of(
               "Своя военная техника: модель, раскраска и обвесы",
               "При оплате впишите модель и подробное описание",
               "Придёт чек: отправьте его в поддержку или в Telegram @pipkas15",
               "Детали и сроки согласует администрация",
               "Готовая машина приходит в личный ангар"
            ),
            var0.orderVehicleCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "oweapon",
            "ОРУЖИЕ НА ЗАКАЗ",
            "СВОЙ СТВОЛ И ЕГО ВИД",
            List.of(
               "Свой ствол: модель, внешний вид и характеристики",
               "При оплате впишите модель и подробное описание",
               "Придёт чек: отправьте его в поддержку или в Telegram @pipkas15",
               "Детали и сроки согласует администрация"
            ),
            var0.orderGunCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "oarmor",
            "БРОНЯ НА ЗАКАЗ",
            "ЭЛЕМЕНТ БРОНИ С ВАШИМ ДИЗАЙНОМ",
            List.of(
               "Один элемент брони: ваш дизайн и защита",
               "При оплате впишите модель и подробное описание",
               "Придёт чек: отправьте его в поддержку или в Telegram @pipkas15",
               "Детали и сроки согласует администрация"
            ),
            var0.orderArmorCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "ofigure",
            "ФИГУРКА В ТЕХНИКУ",
            "СВОЯ ФИГУРКА НА ТОРПЕДУ МАШИНЫ",
            List.of(
               "Фигурка по вашей картинке на торпеде вашей машины",
               "При оплате впишите, кто на ней, и ссылку на картинку",
               "Чек отправьте в Telegram @pipkas15 или репортом на сайте",
               "Картинку и сроки согласует администрация"
            ),
            var0.orderFigureCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "unit",
            "БЕЗ ОГРАНИЧЕНИЙ ТЕХНИКИ",
            "СНЯТИЕ ОГРАНИЧЕНИЯ ПО ПОДРАЗДЕЛЕНИЮ",
            List.of("Техника других классов в любом подразделении", "Например, в ШБ доступны танки и авиация"),
            var0.unitFreeCoins,
            false,
            false
         ),
         new FLPVDonate.Offer(
            "gearkeep",
            "БРОНЯ НЕ ВЫПАДАЕТ",
            "БРОНЯ И АКСЕССУАРЫ ОСТАЮТСЯ ПРИ СМЕРТИ · НА МЕСЯЦ",
            List.of(
               "После смерти каска, бронежилет, форма и аксессуары остаются у вас",
               "Возвращаются в свои слоты сразу после возрождения",
               "Износ остаётся: пробитые плиты меняете как обычно",
               "Оружие, патроны и остальные вещи выпадают как раньше",
               "Срок: " + var0.gearKeepDays + " дн., продление добавляет " + var0.gearKeepDays + " дн."
            ),
            var0.gearKeepCoins,
            false,
            true
         ),
         new FLPVDonate.Offer(
            "toyota",
            "АРЕНДА TOYOTA",
            "БЫСТРЕЕ ДОБРАТЬСЯ НА УДОБНОМ ТС · НА МЕСЯЦ",
            List.of(
               "Пикап в зелёном камуфляже: выдают только вам",
               "До 144 км/ч: быстрее арендных УАЗ и Буханки",
               "6 мест: 2 в кабине и 4 стоя в кузове",
               "Полный привод, дизель; брони и вооружения нет",
               "Бесплатно и без прав: на 1 час, раз в 25 минут",
               "Срок: " + var0.toyotaRentDays + " дн., продление добавляет " + var0.toyotaRentDays + " дн."
            ),
            var0.toyotaRentCoins,
            false,
            true
         ),
         new FLPVDonate.Offer(
            "patch",
            "НАШИВКА",
            "СВОЯ НАШИВКА НА БРОНЮ",
            List.of(
               "Рисуете один раз, потом носите на броне",
               var0.patchDays > 0 ? "Срок: " + var0.patchDays + " дней с покупки" : "Навсегда",
               "Можно купить несколько"
            ),
            var0.patchCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "dpatch",
            "ПАТЧ",
            "РИСУЕТЕ САМИ · КРЕПИТЕ В ШКАФЧИКЕ",
            List.of(
               "Рисуете сами: 16 × 16 пикселей, фон может быть прозрачным",
               "В шкафчике выбираете место: грудь, плечо или спина",
               "Видна всем поверх формы и бронежилета",
               "Перерисовать можно в любой момент",
               "Срок: " + var0.drawnPatchDays + " дн., продление добавляет " + var0.drawnPatchDays + " дн."
            ),
            var0.drawnPatchCoins,
            false,
            true
         ),
         new FLPVDonate.Offer(
            "gskin",
            "СКИН НА ОРУЖИЕ",
            "СВОЯ РАСКРАСКА ОРУЖИЯ ФРАКЦИИ · НАВСЕГДА",
            List.of(
               "Купон: выберите оружие из прокачки своей фракции",
               "Рисуете текстуру оружия по пикселям в планшете, с 3D-просмотром",
               "Рисуется один раз и остаётся навсегда: вайп скин не снимает",
               "Скин сам надевается на это оружие: с завода, поставщика, от игрока",
               "Можно купить несколько"
            ),
            var0.gunSkinCoins,
            true,
            false
         ),
         new FLPVDonate.Offer(
            "gkeep",
            "НЕВЫПАДАЮЩЕЕ ОРУЖИЕ",
            "СТВОЛ, КОТОРЫЙ НЕ ВЫПАДАЕТ ПРИ СМЕРТИ · НА МЕСЯЦ",
            List.of(
               "Выбираете ствол из изученных вашей стороной: он ваш на весь вайп (около месяца)",
               "Пока ствол в инвентаре, после смерти он остаётся у вас",
               "Цена от тира и урона: от " + FLPVGunKeep.config().minCoins + " FP за пистолет до " + FLPVGunKeep.config().maxCoins + " FP за оружие 5-го тира",
               "Каждый ствол покупается один раз за вайп"
            ),
            FLPVGunKeep.config().minCoins,
            true,
            false
         )
      );
   }

   static boolean isOrder(String var0) {
      return "ovehicle".equals(var0) || "oweapon".equals(var0) || "oarmor".equals(var0) || "ofigure".equals(var0);
   }

   private static String termLine(FLPVDonate.Config var0) {
      return var0.termDays > 0 ? "Срок: " + var0.termDays + " дней, потом продлить в «Маркете»" : "Навсегда";
   }

   public static int daysLeft(FLPVUserDataManager.UserData var0, String var1, long var2) {
      if (var0 == null) {
         return -1;
      } else {
         boolean var4 = "sso".equals(var1);
         boolean var5 = var4 ? var0.elite : var0.pmc;
         long var6 = var4 ? var0.eliteUntil : var0.pmcUntil;
         return var5 && var6 > 0L ? (int)Math.max(0L, (var6 - var2 + 86400000L - 1L) / 86400000L) : -1;
      }
   }

   public static List<String> expire(FLPVUserDataManager.UserData var0, long var1) {
      ArrayList var3 = new ArrayList();
      if (var0 == null) {
         return var3;
      } else {
         if (var0.pmc && var0.pmcUntil > 0L && var1 > var0.pmcUntil) {
            var0.pmc = false;
            var3.add("pmc");
         }

         if (var0.elite && var0.eliteUntil > 0L && var1 > var0.eliteUntil) {
            var0.elite = false;
            var3.add("sso");
         }

         return var3;
      }
   }

   public static long disbandAt(FLPVUserDataManager.UserData var0, String var1) {
      if (var0 == null) {
         return 0L;
      } else {
         boolean var2 = "sso".equals(var1);
         boolean var3 = var2 ? var0.elite : var0.pmc;
         long var4 = var2 ? var0.eliteUntil : var0.pmcUntil;
         return !var3 && var4 > 0L ? var4 + config().graceDays * 86400000L : 0L;
      }
   }

   public static List<String> expirePatches(FLPVUserDataManager.UserData var0, long var1) {
      ArrayList var3 = new ArrayList();
      if (var0 != null && var0.inventory != null) {
         Iterator var4 = var0.inventory.iterator();

         while (var4.hasNext()) {
            FLPVUserDataManager.ItemData var5 = (FLPVUserDataManager.ItemData)var4.next();
            if (isPatch(var5) && var5.expiryTimestamp > 0L && var1 >= var5.expiryTimestamp) {
               if (var5.patchId.equals(var0.equippedPatch)) {
                  var0.equippedPatch = "";
               }

               var3.add(var5.name == null ? "Нашивка" : var5.name);
               var4.remove();
            }
         }

         return var3;
      } else {
         return var3;
      }
   }

   public static void checkTerms(ServerPlayer var0) {
      List<String> var1;
      List<String> var2;
      synchronized (FLPVUserDataManager.class) {
         FLPVUserDataManager.UserData var4 = data(var0);
         var1 = expire(var4, System.currentTimeMillis());
         var2 = expirePatches(var4, System.currentTimeMillis());
         if (!var2.isEmpty()) {
            if (var4.equippedPatch == null || var4.equippedPatch.isEmpty()) {
               FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
            }

            FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var4);
         }

         if (!var1.isEmpty()) {
            FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var4);
            applyRuntime(var0, var4);
         }
      }

      if (!var2.isEmpty()) {
         FLPVUserDataManager.triggerSync(var0);

         for (String var9 : var2) {
            var0.sendSystemMessage(Component.literal("§6[Маркет] §cСрок нашивки «" + var9 + "» закончился. §fНовую можно купить в «Маркете»."));
         }
      }

      if (!var1.isEmpty()) {
         FLPVUserDataManager.triggerSync(var0);

         for (String var10 : var1) {
            String var5 = "pmc".equals(var10) ? "ЧВК" : "ССО";
            var0.sendSystemMessage(
               Component.literal(
                  "§6[Маркет] §cСрок «"
                     + var5
                     + "» закончился. §fПродлите в приложении «Маркет» в течение "
                     + config().graceDays
                     + " дн., иначе организация будет распущена."
               )
            );
            FLPVActionLog.log(var0.getGameProfile().getName(), "Донат", "срок вышел", var5);
         }
      }
   }

   private static int owned(ServerPlayer var0, FLPVUserDataManager.UserData var1, FLPVDonate.Offer var2) {
      if (var2.vehicle() != null) {
         return FLPVHangarStore.ownsModel(var0.getUUID(), var2.vehicle().vehicleRegistry, var2.vehicle().vehicleSub) ? 1 : 0;
      } else if ("gkeep".equals(var2.id())) {
         return FLPVGunKeep.countOf(var0.getUUID());
      } else if ("dpatch".equals(var2.id())) {
         return FLPVDrawnPatch.active(var0.getUUID(), System.currentTimeMillis()) ? 1 : 0;
      } else if ("gearkeep".equals(var2.id())) {
         return FLPVGearKeep.active(var0.getUUID(), System.currentTimeMillis()) ? 1 : 0;
      } else if ("toyota".equals(var2.id())) {
         return FLPVRentPass.active(var0.getUUID(), System.currentTimeMillis()) ? 1 : 0;
      } else {
         return isOrder(var2.id()) ? FLPVDonateOrders.count(var0.getUUID(), var2.id()) : owned(var1, var2.id());
      }
   }

   private static int owned(FLPVUserDataManager.UserData var0, String var1) {
      return switch (var1) {
         case "sso" -> var0.elite ? 1 : 0;
         case "pmc" -> var0.pmc ? 1 : 0;
         case "unit" -> var0.unitFree ? 1 : 0;
         case "gskin" -> 0;
         case "gearkeep" -> 0;
         case "toyota" -> 0;
         case "gkeep" -> 0;
         case "ovehicle", "oweapon", "oarmor", "ofigure" -> 0;
         default -> {
            int var4 = 0;

            for (FLPVUserDataManager.ItemData var6 : var0.inventory) {
               if (isPatch(var6) && var6.patchId.startsWith("custom_patch_")) {
                  var4++;
               }
            }

            yield var4;
         }
      };
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendShop(var0);
            break;
         case 2:
            String var13 = var2.readUtf(16);
            long var14 = System.currentTimeMillis();
            Long var16 = LAST.get(var0.getUUID());
            if (var16 != null && var14 - var16 < 600L) {
               return;
            }

            LAST.put(var0.getUUID(), var14);
            String var7 = FLPVRecruitPath.shopRefusal(var0, null);
            String var17 = var7 != null ? var7 : buy(var0, var13);
            boolean var18 = var13.startsWith("v");
            FLPVApps.send(
               var0,
               "don",
               2,
               var3x -> {
                  var3x.writeBoolean(var17 == null);
                  var3x.writeUtf(
                     var17 == null
                        ? (
                           var18
                              ? "Куплено! Машина ждёт в личном ангаре."
                              : (
                                 "dpatch".equals(var13)
                                    ? "Куплено! Нажмите «НАРИСОВАТЬ», место выберите в шкафчике."
                                    : (isOrder(var13) ? "Заказ оплачен! Чек пришёл в чат." : "Куплено!")
                              )
                        )
                        : var17,
                     120
                  );
               }
            );
            sendShop(var0);
            sendInventory(var0);
            break;
         case 3:
            long var12 = System.currentTimeMillis();
            Long var15 = LAST_REFRESH.get(var0.getUUID());
            if (var15 != null && var12 - var15 < 10000L) {
               sendShop(var0);
               return;
            }

            LAST_REFRESH.put(var0.getUUID(), var12);
            FLPVUserDataManager.refreshCoinsFromProfileApi(var0, true);
            FLPVApps.send(var0, "don", 2, var0x -> {
               var0x.writeBoolean(true);
               var0x.writeUtf("Баланс обновляется…", 120);
            });
            break;
         case 4:
            String var3 = var2.readUtf(16);
            String var4 = var2.readUtf(120);
            String var5 = var2.readUtf(600);
            long var6 = System.currentTimeMillis();
            Long var8 = LAST.get(var0.getUUID());
            if (var8 != null && var6 - var8 < 1500L) {
               return;
            }

            LAST.put(var0.getUUID(), var6);
            String var9 = FLPVRecruitPath.shopRefusal(var0, null);
            Object var10 = var9 != null ? var9 : buyOrder(var0, var3, var4, var5);
            FLPVApps.send(
               var0,
               "don",
               2,
               var1x -> {
                  var1x.writeBoolean(!(var10 instanceof String));
                  var1x.writeUtf(
                     var10 instanceof String var2x ? var2x : "Заказ оплачен! Сохраните чек и отправьте его в Telegram @pipkas15 или репортом на сайте.", 120
                  );
               }
            );
            if (var10 instanceof FLPVDonateOrders.Order var11) {
               FLPVApps.send(var0, "don", 3, var1x -> {
                  var1x.writeVarInt(var11.no);
                  var1x.writeLong(var11.at);
                  var1x.writeUtf(var11.title, 60);
                  var1x.writeUtf(var11.model, 120);
                  var1x.writeUtf(var11.text, 600);
                  var1x.writeVarInt(var11.coins);
                  var1x.writeUtf(var11.name, 40);
                  var1x.writeUtf(var11.code, 16);
               });
            }

            sendShop(var0);
      }
   }

   public static Object buyOrder(ServerPlayer var0, String var1, String var2, String var3) {
      if (!isOrder(var1)) {
         return "Такого заказа нет.";
      } else {
         String var4 = FLPVDonateOrders.clean(var2, 60);
         String var5 = FLPVDonateOrders.clean(var3, 300);
         String var6 = FLPVDonateOrders.refusal(var4, var5);
         if (var6 != null) {
            return var6;
         } else {
            ORDER_WORDS.set(new String[]{var4, var5});
            ORDER_MADE.remove();

            String var8;
            try {
               String var7 = buy(var0, var1);
               if (var7 == null) {
                  FLPVDonateOrders.Order var13 = ORDER_MADE.get();
                  return var13 == null ? "Заказ не записан, напишите в поддержку." : var13;
               }

               var8 = var7;
            } finally {
               ORDER_WORDS.remove();
               ORDER_MADE.remove();
            }

            return var8;
         }
      }
   }

   public static String buy(ServerPlayer var0, String var1) {
      if (isOrder(var1) && ORDER_WORDS.get() == null) {
         return "Заказ оформляется через форму: впишите модель и описание.";
      } else {
         FLPVDonate.Offer var2 = null;

         for (FLPVDonate.Offer var4 : offers(var0)) {
            if (var4.id().equals(var1)) {
               var2 = var4;
            }
         }

         if (var2 == null) {
            return var1 != null && var1.startsWith("v") ? "Эта техника сейчас не продаётся для вашей стороны." : "Такого товара нет.";
         } else if (var2.vehicle() != null) {
            return buyVehicle(var0, var2);
         } else if ("gkeep".equals(var1)) {
            return "Оружие выбирается в окне покупки: нажмите «Выбрать оружие».";
         } else if ("gearkeep".equals(var1)) {
            return buyGearKeep(var0, var2);
         } else if ("toyota".equals(var1)) {
            return buyToyotaRent(var0, var2);
         } else if ("dpatch".equals(var1)) {
            return buyDrawnPatch(var0, var2);
         } else {
            String var22 = var0.getGameProfile().getName();
            synchronized (FLPVUserDataManager.class) {
               FLPVUserDataManager.UserData var5 = data(var0);
               if (var5 == null) {
                  return "Данные игрока недоступны.";
               }

               long var6 = System.currentTimeMillis();
               expire(var5, var6);
               boolean var8 = var2.term() && owned(var5, var1) > 0 && daysLeft(var5, var1, var6) >= 0;
               if (var2.term() && owned(var5, var1) > 0 && daysLeft(var5, var1, var6) < 0) {
                  return "Это уже куплено навсегда.";
               }

               if (!var2.term() && !var2.repeatable() && owned(var5, var1) > 0) {
                  return "Это уже куплено.";
               }

               if (var8 && daysLeft(var5, var1, var6) > config().termDays * 3L) {
                  return "Срок уже продлён вперёд на " + daysLeft(var5, var1, var6) + " дн.";
               }

               if (var5.coins < var2.price()) {
                  return "Не хватает FP коинов: нужно " + var2.price() + ", у вас " + var5.coins + ".";
               }

               String var9 = FLPVUserDataManager.coinSpendRefusal(var0, var5);
               if (var9 != null) {
                  return var9;
               }

               var5.coins = var5.coins - var2.price();
               long var10 = config().termDays * 86400000L;
               byte var13 = -1;
               switch (var1.hashCode()) {
                  case -1545978861:
                     if (var1.equals("ofigure")) {
                        var13 = 7;
                     }
                     break;
                  case -1063161013:
                     if (var1.equals("oweapon")) {
                        var13 = 5;
                     }
                     break;
                  case -1024045520:
                     if (var1.equals("oarmor")) {
                        var13 = 6;
                     }
                     break;
                  case 111110:
                     if (var1.equals("pmc")) {
                        var13 = 1;
                     }
                     break;
                  case 114191:
                     if (var1.equals("sso")) {
                        var13 = 0;
                     }
                     break;
                  case 3594628:
                     if (var1.equals("unit")) {
                        var13 = 2;
                     }
                     break;
                  case 98654820:
                     if (var1.equals("gskin")) {
                        var13 = 3;
                     }
                     break;
                  case 520487901:
                     if (var1.equals("ovehicle")) {
                        var13 = 4;
                     }
               }

               label202: {
                  long var14;
                  int var16;
                  int var17;
                  Iterator var18;
                  switch (var13) {
                     case 0:
                        var5.elite = true;
                        var5.ssoOff = false;
                        if (var10 > 0L) {
                           var5.eliteUntil = Math.max(var6, var5.eliteUntil) + var10;
                        }
                        break label202;
                     case 1:
                        var5.pmc = true;
                        var5.pmcOff = false;
                        if (var10 > 0L) {
                           var5.pmcUntil = Math.max(var6, var5.pmcUntil) + var10;
                        }
                        break label202;
                     case 2:
                        var5.unitFree = true;
                        break label202;
                     case 3:
                        FLPVGunSkins.giveCoupon(var0.getUUID());
                     case 4:
                     case 5:
                     case 6:
                     case 7:
                        break label202;
                     default:
                        var14 = System.currentTimeMillis();
                        var16 = (int)(Math.random() * 900.0) + 100;
                        var17 = 1;
                        var18 = var5.inventory.iterator();
                  }

                  while (var18.hasNext()) {
                     FLPVUserDataManager.ItemData var19 = (FLPVUserDataManager.ItemData)var18.next();
                     if (isPatch(var19) && var19.patchId.startsWith("custom_patch_")) {
                        var17++;
                     }
                  }

                  var5.inventory
                     .add(
                        new FLPVUserDataManager.ItemData(
                           "Пустая нашивка #" + var17, "COVERT", "Патч", "custom_patch_" + var14 + "_" + var16, null, 1, config().patchDays
                        )
                     );
               }

               FLPVUserDataManager.saveUserData(var22, var5);
               applyRuntime(var0, var5);
               FLPVBackendClient.syncUserDataAsync(var22, var5);
            }

            FLPVUserDataManager.triggerSync(var0);
            FLPVActionLog.log(
               FLPVLogTypes.Type.DONATE_BUY,
               var22,
               "Донат",
               var22 + " купил в донат-магазине «" + var2.name() + "» за " + var2.price() + " FP (списано с профиля).",
               -var2.price(),
               "FP"
            );
            if (isOrder(var1)) {
               String[] var24 = ORDER_WORDS.get();
               ORDER_MADE.set(FLPVDonateOrders.add(var0, var1, var2.name(), var2.price(), var24[0], var24[1]));
            }

            if (("sso".equals(var1) || "pmc".equals(var1)) && FLPVOrgs.of(var0.getUUID()) == null) {
               FLPVOrgApp.sendState(var0);
               FLPVApps.send(var0, "org", 2, var0x -> {
                  var0x.writeBoolean(true);
                  var0x.writeUtf("Куплено! Дайте название и выберите флаг.", 120);
               });
            }

            return null;
         }
      }
   }

   public static void givePatchVoucher(ServerPlayer var0) {
      String var1 = var0.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         FLPVUserDataManager.UserData var3 = data(var0);
         if (var3 == null) {
            return;
         }

         long var4 = System.currentTimeMillis();
         int var6 = (int)(Math.random() * 900.0) + 100;
         int var7 = 1;

         for (FLPVUserDataManager.ItemData var9 : var3.inventory) {
            if (isPatch(var9) && var9.patchId.startsWith("custom_patch_")) {
               var7++;
            }
         }

         var3.inventory.add(new FLPVUserDataManager.ItemData("Пустая нашивка #" + var7, "COVERT", "Патч", "custom_patch_" + var4 + "_" + var6, null, 1));
         FLPVUserDataManager.saveUserData(var1, var3);
         FLPVBackendClient.syncUserDataAsync(var1, var3);
      }

      FLPVUserDataManager.triggerSync(var0);
      sendInventory(var0);
   }

   private static String buyDrawnPatch(ServerPlayer var0, FLPVDonate.Offer var1) {
      String var2 = var0.getGameProfile().getName();
      int var3 = FLPVDrawnPatch.daysLeft(var0.getUUID(), System.currentTimeMillis());
      if (var3 > config().drawnPatchDays * 3L) {
         return "Срок уже продлён вперёд на " + var3 + " дн.";
      } else {
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var5 = data(var0);
            if (var5 == null) {
               return "Данные игрока недоступны.";
            }

            if (var5.coins < var1.price()) {
               return "Не хватает FP коинов: нужно " + var1.price() + ", у вас " + var5.coins + ".";
            }

            String var6 = FLPVUserDataManager.coinSpendRefusal(var0, var5);
            if (var6 != null) {
               return var6;
            }

            var5.coins = var5.coins - var1.price();
            FLPVUserDataManager.saveUserData(var2, var5);
            FLPVBackendClient.syncUserDataAsync(var2, var5);
         }

         FLPVDrawnPatch.extend(var0, config().drawnPatchDays);
         FLPVUserDataManager.triggerSync(var0);
         FLPVActionLog.log(
            FLPVLogTypes.Type.DONATE_BUY,
            var2,
            "Донат",
            var2 + " купил в донат-магазине «" + var1.name() + "» на " + config().drawnPatchDays + " дн. за " + var1.price() + " FP (списано с профиля).",
            -var1.price(),
            "FP"
         );
         return null;
      }
   }

   private static String buyGearKeep(ServerPlayer var0, FLPVDonate.Offer var1) {
      String var2 = var0.getGameProfile().getName();
      int var3 = FLPVGearKeep.daysLeft(var0.getUUID(), System.currentTimeMillis());
      int var4 = config().gearKeepDays;
      if (var3 > var4 * 3L) {
         return "Срок уже продлён вперёд на " + var3 + " дн.";
      } else {
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var6 = data(var0);
            if (var6 == null) {
               return "Данные игрока недоступны.";
            }

            if (var6.coins < var1.price()) {
               return "Не хватает FP коинов: нужно " + var1.price() + ", у вас " + var6.coins + ".";
            }

            String var7 = FLPVUserDataManager.coinSpendRefusal(var0, var6);
            if (var7 != null) {
               return var7;
            }

            var6.coins = var6.coins - var1.price();
            FLPVUserDataManager.saveUserData(var2, var6);
            FLPVBackendClient.syncUserDataAsync(var2, var6);
         }

         FLPVGearKeep.extend(var0.getUUID(), var4);
         FLPVUserDataManager.triggerSync(var0);
         FLPVActionLog.log(
            FLPVLogTypes.Type.DONATE_BUY,
            var2,
            "Донат",
            var2 + " купил в донат-магазине «" + var1.name() + "» на " + var4 + " дн. за " + var1.price() + " FP (списано с профиля).",
            -var1.price(),
            "FP"
         );
         return null;
      }
   }

   private static String buyToyotaRent(ServerPlayer var0, FLPVDonate.Offer var1) {
      String var2 = var0.getGameProfile().getName();
      int var3 = FLPVRentPass.daysLeft(var0.getUUID(), System.currentTimeMillis());
      int var4 = config().toyotaRentDays;
      if (var3 > var4 * 3L) {
         return "Срок уже продлён вперёд на " + var3 + " дн.";
      } else if (!IvfFleet.hasModel(FLPVRental.TOYOTA[1])) {
         return "Аренда недоступна (нет мода техники).";
      } else {
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var6 = data(var0);
            if (var6 == null) {
               return "Данные игрока недоступны.";
            }

            if (var6.coins < var1.price()) {
               return "Не хватает FP коинов: нужно " + var1.price() + ", у вас " + var6.coins + ".";
            }

            String var7 = FLPVUserDataManager.coinSpendRefusal(var0, var6);
            if (var7 != null) {
               return var7;
            }

            var6.coins = var6.coins - var1.price();
            FLPVUserDataManager.saveUserData(var2, var6);
            FLPVBackendClient.syncUserDataAsync(var2, var6);
         }

         FLPVRentPass.extend(var0.getUUID(), var4);
         FLPVUserDataManager.triggerSync(var0);
         var0.sendSystemMessage(Component.literal("§6[Маркет] §aToyota добавлена в аренду §fна " + var4 + " дн. §7Берите её у арендовщика или у помощника на базе."));
         FLPVActionLog.log(
            FLPVLogTypes.Type.DONATE_BUY,
            var2,
            "Донат",
            var2 + " купил в донат-магазине «" + var1.name() + "» на " + var4 + " дн. за " + var1.price() + " FP (списано с профиля).",
            -var1.price(),
            "FP"
         );
         return null;
      }
   }

   private static String buyVehicle(ServerPlayer var0, FLPVDonate.Offer var1) {
      FLPVFactoryCatalog.Entry var2 = var1.vehicle();
      String var3 = var0.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         FLPVUserDataManager.UserData var5 = data(var0);
         if (var5 == null) {
            return "Данные игрока недоступны.";
         }

         if (FLPVHangarStore.ownsModel(var0.getUUID(), var2.vehicleRegistry, var2.vehicleSub)) {
            return "Эта машина уже есть в вашем личном ангаре.";
         }

         if (var5.coins < var1.price()) {
            return "Не хватает FP коинов: нужно " + var1.price() + ", у вас " + var5.coins + ".";
         }

         String var6 = FLPVUserDataManager.coinSpendRefusal(var0, var5);
         if (var6 != null) {
            return var6;
         }

         var5.coins = var5.coins - var1.price();
         FLPVUserDataManager.saveUserData(var3, var5);
         FLPVHangarStore.addDonate(var0.getUUID(), var2.vehicleRegistry, var2.vehicleSub, var1.name());
         FLPVBackendClient.syncUserDataAsync(var3, var5);
      }

      FLPVUserDataManager.triggerSync(var0);
      FLPVActionLog.log(
         FLPVLogTypes.Type.DONATE_VEHICLE,
         var3,
         "Донат",
         var3 + " купил технику «" + var1.name() + "» (" + var2.vehicleSub + ") за " + var1.price() + " FP (списано с профиля), машина добавлена в ангар.",
         -var1.price(),
         "FP"
      );
      return null;
   }

   private static void sendShop(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = data(var0);
      if (var1 != null) {
         List<FLPVDonate.Offer> var2 = offers(var0);
         FLPVApps.send(
            var0,
            "don",
            1,
            var3 -> {
               var3.writeInt(var1.coins);
               var3.writeUtf(config().storeUrl, 120);
               var3.writeVarInt(var2.size());

               for (FLPVDonate.Offer var5 : var2) {
                  var3.writeUtf(var5.id(), 16);
                  var3.writeUtf(var5.name(), 60);
                  var3.writeUtf(var5.tag(), 80);
                  var3.writeVarInt(var5.perks().size());

                  for (String var7 : var5.perks()) {
                     var3.writeUtf(var7, 120);
                  }

                  var3.writeInt(var5.price());
                  var3.writeBoolean(var5.repeatable());
                  var3.writeInt(owned(var0, var1, var5));
                  var3.writeInt(
                     !var5.term()
                        ? -1
                        : (
                           "dpatch".equals(var5.id())
                              ? FLPVDrawnPatch.daysLeft(var0.getUUID(), System.currentTimeMillis())
                              : (
                                 "gearkeep".equals(var5.id())
                                    ? FLPVGearKeep.daysLeft(var0.getUUID(), System.currentTimeMillis())
                                    : (
                                       "toyota".equals(var5.id())
                                          ? FLPVRentPass.daysLeft(var0.getUUID(), System.currentTimeMillis())
                                          : daysLeft(var1, var5.id(), System.currentTimeMillis())
                                    )
                              )
                        )
                  );
                  var3.writeBoolean(var5.term());
               }

               int var8 = 0;

               for (FLPVDonate.Offer var11 : var2) {
                  if (var11.vehicle() != null) {
                     var8++;
                  }
               }

               var3.writeVarInt(var8);

               for (FLPVDonate.Offer var12 : var2) {
                  if (var12.vehicle() != null) {
                     FLPVFactoryCatalog.Entry var13 = var12.vehicle();
                     var3.writeUtf(var12.id(), 16);
                     var3.writeUtf(IvfRules.isIvfRegistry(var13.vehicleRegistry) ? IvfRules.itemId(var13.vehicleSub) : var13.vehicleRegistry, 80);
                     var3.writeBoolean(FLPVVehicleClass.of(var13.vehicleRegistry, var13.vehicleSub) != FLPVVehicleClass.Kind.LIGHT);
                  }
               }
            }
         );
      }
   }

   public static List<String> offerIdsForTests(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVDonate.Offer var3 : offers(var0)) {
         var1.add(var3.id());
      }

      return var1;
   }

   public static void handleInventory(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendInventory(var0);
            break;
         case 2:
            byte var8 = var2.readByte();
            FLPVUserDataManager.UserData var4 = data(var0);
            if (var4 == null) {
               return;
            }

            synchronized (FLPVUserDataManager.class) {
               if (var8 == 0 && var4.elite) {
                  var4.ssoOff = !var4.ssoOff;
               } else {
                  if (var8 != 1 || !var4.pmc) {
                     return;
                  }

                  var4.pmcOff = !var4.pmcOff;
               }

               FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var4);
               applyRuntime(var0, var4);
            }

            sendInventory(var0);
            break;
         case 3:
            String var3 = var2.readUtf(64);
            equip(var0, var3);
            sendInventory(var0);
      }
   }

   public static boolean equip(ServerPlayer var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      if (!var2.isEmpty() && !var2.matches("[A-Za-z0-9_.:-]{1,64}")) {
         return false;
      } else {
         FLPVUserDataManager.UserData var3 = data(var0);
         if (var3 == null) {
            return false;
         } else {
            synchronized (FLPVUserDataManager.class) {
               if (var2.isEmpty()) {
                  FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
               } else {
                  boolean var5 = sidePatches(var0).contains(var2);

                  for (FLPVUserDataManager.ItemData var7 : var3.inventory) {
                     if (var2.equals(var7.patchId) && var7.count > 0) {
                        var5 = true;
                     }
                  }

                  if (!var5) {
                     return false;
                  }

                  if (var2.startsWith("custom_patch_") && !painted(var0, var3, var2)) {
                     return false;
                  }

                  FLPVServerEvents.EQUIPPED_PATCHES.put(var0.getUUID(), var2);
               }

               var3.equippedPatch = var2;
               FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var3);
            }

            FLPVUserDataManager.triggerSync(var0);
            return true;
         }
      }
   }

   public static boolean painted(ServerPlayer var0, FLPVUserDataManager.UserData var1, String var2) {
      for (FLPVUserDataManager.ItemData var4 : var1.inventory) {
         if (var2.equals(var4.patchId) && var4.painted) {
            return true;
         }
      }

      try {
         return new File("config/flpv/custom_patches/" + var0.getUUID() + "/" + var2 + ".png").exists();
      } catch (Throwable var5) {
         return false;
      }
   }

   public static String sidePatch(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var1 == FLPVTeam.RED ? "russian_flag_patch" : (var1 == FLPVTeam.BLUE ? "nato_patch" : "");
   }

   private static List<String> sidePatches(ServerPlayer var0) {
      String var1 = sidePatch(var0);
      return var1.isEmpty() ? List.of() : ("russian_flag_patch".equals(var1) ? List.of("rf_patch", var1) : List.of(var1));
   }

   private static boolean isSidePatch(String var0) {
      return "russian_flag_patch".equals(var0) || "rf_patch".equals(var0) || "nato_patch".equals(var0);
   }

   private static void dropForeignSidePatch(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
      if (var1 != null && isSidePatch(var1.equippedPatch) && !sidePatches(var0).contains(var1.equippedPatch)) {
         var1.equippedPatch = "";
         FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
         FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var1);
      }
   }

   public static void sendInventory(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = data(var0);
      if (var1 != null) {
         synchronized (FLPVUserDataManager.class) {
            dropForeignSidePatch(var0, var1);
         }

         ArrayList<FLPVUserDataManager.ItemData> var9 = new ArrayList<>();

         for (String var4 : sidePatches(var0)) {
            String var5 = switch (var4) {
               case "rf_patch" -> "Герб РФ";
               case "russian_flag_patch" -> "Флаг РФ";
               default -> "Нашивка НАТО";
            };
            var9.add(new FLPVUserDataManager.ItemData(var5, "COVERT", "Патч", var4, null, 1, 0));
         }

         for (FLPVUserDataManager.ItemData var12 : var1.inventory) {
            if (isPatch(var12) && !isSidePatch(var12.patchId) && var9.size() < 60) {
               var9.add(var12);
            }
         }

         boolean var11 = hasDonate(var1) || FLPVGunSkins.hasAny(var0.getUUID()) || FLPVMaskShop.hasAny(var0.getUUID());
         FLPVApps.send(var0, "inv", 1, var4x -> {
            var4x.writeBoolean(var11);
            var4x.writeBoolean(var1.elite);
            var4x.writeBoolean(!var1.ssoOff);
            var4x.writeBoolean(var1.pmc);
            var4x.writeBoolean(!var1.pmcOff);
            var4x.writeBoolean(var1.unitFree);
            var4x.writeUtf(var1.equippedPatch == null ? "" : var1.equippedPatch, 64);
            var4x.writeVarInt(var9.size());

            for (FLPVUserDataManager.ItemData var6 : var9) {
               boolean var7 = var6.patchId.startsWith("custom_patch_");
               var4x.writeUtf(var6.patchId, 64);
               var4x.writeUtf(var6.name == null ? "" : var6.name, 60);
               var4x.writeBoolean(var7);
               var4x.writeBoolean(!var7 || painted(var0, var1, var6.patchId));
            }
         });
      }
   }

   public static void onLogin(ServerPlayer var0) {
      try {
         checkTerms(var0);
         FLPVUserDataManager.UserData var1 = data(var0);
         if (var1 != null) {
            synchronized (FLPVUserDataManager.class) {
               dropForeignSidePatch(var0, var1);
            }

            applyRuntime(var0, var1);
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("Donate: login of {} failed: {}", var0.getGameProfile().getName(), var5.toString());
      }
   }

   public static final class Config {
      public int version;
      public String storeUrl = "https://frontpole.ru";
      public int ssoCoins = 3000;
      public int orderVehicleCoins = 600;
      public int orderGunCoins = 400;
      public int orderArmorCoins = 300;
      public int orderFigureCoins = 80;
      public int pmcCoins = 4000;
      public int unitFreeCoins = 300;
      public int patchCoins = 120;
      public int patchDays = 30;
      public int gunSkinCoins = 200;
      public int drawnPatchCoins = 80;
      public int drawnPatchDays = 30;
      public int gearKeepCoins = 100;
      public int gearKeepDays = 30;
      public int toyotaRentCoins = 70;
      public int toyotaRentDays = 30;
      public int termDays = 30;
      public int graceDays = 3;
   }

   private record Offer(String id, String name, String tag, List<String> perks, int price, boolean repeatable, boolean term, FLPVFactoryCatalog.Entry vehicle) {
      Offer(String var1, String var2, String var3, List<String> var4, int var5, boolean var6, boolean var7) {
         this(var1, var2, var3, var4, var5, var6, var7, null);
      }
   }
}
