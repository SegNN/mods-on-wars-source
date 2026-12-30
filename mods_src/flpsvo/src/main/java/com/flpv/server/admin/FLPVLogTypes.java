package com.flpv.server.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FLPVLogTypes {
   public static final String USD = "$";
   public static final String MAT = "троф";
   public static final String FP = "FP";
   private static final FLPVLogTypes.Type[] ALL = FLPVLogTypes.Type.values();
   private static final Pattern MONEY = Pattern.compile(
      "([+\\-−–])?\\s?(\\d{1,3}(?:[  ]\\d{3})+|\\d{1,12})\\s?(\\$|троф\\b|троф\\.|мат\\b|мат\\.|FP\\b|fp\\b|ФП\\b|коин)"
   );

   private FLPVLogTypes() {
   }

   public static FLPVLogTypes.Type classify(String var0, String var1, String var2) {
      String var3 = lower(var0);
      String var4 = lower(var1);
      String var5 = lower(var2).trim();

      for (FLPVLogTypes.Type var9 : ALL) {
         if (var9 != FLPVLogTypes.Type.OTHER && var9.matches(var3, var4, var5)) {
            return var9;
         }
      }

      return FLPVLogTypes.Type.OTHER;
   }

   private static String lower(String var0) {
      return var0 == null ? "" : var0.toLowerCase(Locale.ROOT);
   }

   public static FLPVLogTypes.Amount parseAmount(FLPVLogTypes.Type var0, String... var1) {
      if (var1 == null) {
         return null;
      } else {
         String[] var2 = var1;
         int var3 = var1.length;
         int var4 = 0;

         Matcher var6;
         long var7;
         label77:
         while (true) {
            if (var4 >= var3) {
               return null;
            }

            String var5 = var2[var4];
            if (var5 != null && !var5.isEmpty()) {
               var6 = MONEY.matcher(var5);

               while (var6.find()) {
                  try {
                     var7 = Long.parseLong(var6.group(2).replaceAll("[  ]", ""));
                     break label77;
                  } catch (NumberFormatException var13) {
                  }
               }
            }

            var4++;
         }

         String var9 = var6.group(3).toLowerCase(Locale.ROOT);
         String var10 = var9.equals("$") ? "$" : (!var9.startsWith("мат") && !var9.startsWith("троф") ? "FP" : "троф");
         String var11 = var6.group(1);
         if (var11 != null) {
            boolean var12 = !var11.equals("+");
            return new FLPVLogTypes.Amount(var12 ? -var7 : var7, var10);
         } else if (var0 != null && var0.sign == FLPVLogTypes.Sign.IN) {
            return new FLPVLogTypes.Amount(var7, var10);
         } else {
            return var0 != null && var0.sign == FLPVLogTypes.Sign.OUT ? new FLPVLogTypes.Amount(-var7, var10) : null;
         }
      }
   }

   public static List<FLPVLogTypes.Type> all() {
      ArrayList var0 = new ArrayList(ALL.length);

      for (FLPVLogTypes.Type var4 : ALL) {
         var0.add(var4);
      }

      return var0;
   }

   public static String currencyLabel(String var0) {
      if ("$".equals(var0)) {
         return "$";
      } else if ("троф".equals(var0)) {
         return "троф.";
      } else {
         return "FP".equals(var0) ? "FP" : "";
      }
   }

   public static int currencyIndex(String var0) {
      if ("$".equals(var0)) {
         return 0;
      } else if ("троф".equals(var0)) {
         return 1;
      } else {
         return "FP".equals(var0) ? 2 : -1;
      }
   }

   public record Amount(long amount, String currency) {
   }

   public static enum Cat {
      MONEY("ДЕНЬГИ", -11744401),
      TREASURY("КАЗНА", -670639),
      TRADE("ОБМЕН", -10832651),
      LAW("ПРАВОПОРЯДОК", -38050),
      DOCS("ДОКУМЕНТЫ", -4602625),
      RANKS("ЗВАНИЯ И СОСТАВ", -4160260),
      ORGS("ОРГАНИЗАЦИИ", -2061608),
      VEHICLE("ТЕХНИКА", -26052),
      LOGISTICS("СКЛАД И ЗАВОД", -11546171),
      JOBS("РАБОТА", -6035915),
      CAPTURE("ЗАХВАТ", -41054),
      MODERATION("МОДЕРАЦИЯ", -11686),
      CREATIVE("КРЕАТИВ", -6587393),
      RECRUIT("НОВОБРАНЕЦ", -7351297),
      PROGRESS("ПРОКАЧКА", -19472),
      OTHER("ПРОЧЕЕ", -8088669);

      public final String title;
      public final int color;
      public static final int ALL_MASK = (1 << values().length) - 1;

      private Cat(String var3, int var4) {
         this.title = var3;
         this.color = var4;
      }

      public int bit() {
         return 1 << this.ordinal();
      }

      public static FLPVLogTypes.Cat byCode(String var0) {
         if (var0 != null) {
            for (FLPVLogTypes.Cat var4 : values()) {
               if (var4.name().equals(var0)) {
                  return var4;
               }
            }
         }

         return OTHER;
      }
   }

   private record Rule(String actor, String target, String word, boolean prefix) {
      static FLPVLogTypes.Rule of(String var0) {
         String var1 = "";
         String var2 = "";
         String var3 = var0;
         boolean var4 = false;
         int var5 = var0.indexOf(124);
         if (var5 >= 0) {
            String var6 = var0.substring(0, var5);
            var3 = var0.substring(var5 + 1);
            if (var6.startsWith("@")) {
               var1 = var6.substring(1).toLowerCase(Locale.ROOT);
            } else {
               var2 = var6.toLowerCase(Locale.ROOT);
            }
         }

         if (var3.startsWith("^")) {
            var4 = true;
            var3 = var3.substring(1);
         }

         return new FLPVLogTypes.Rule(var1, var2, var3.toLowerCase(Locale.ROOT), var4);
      }

      boolean matches(String var1, String var2, String var3) {
         if (!this.actor.isEmpty() && !this.actor.equals(var1)) {
            return false;
         } else if (!this.target.isEmpty() && !var2.startsWith(this.target)) {
            return false;
         } else if (!this.word.isEmpty()) {
            return this.prefix ? var3.startsWith(this.word) : var3.contains(this.word);
         } else {
            return !this.actor.isEmpty() || !this.target.isEmpty();
         }
      }
   }

   public static enum Sign {
      NONE,
      IN,
      OUT,
      ANY;
   }

   public static enum Type {
      TRADE_BOT("Обмен с ботом завершён", FLPVLogTypes.Cat.TRADE, FLPVLogTypes.Sign.NONE, "обмен с ботом"),
      TRADE_DONE("Обмен завершён", FLPVLogTypes.Cat.TRADE, FLPVLogTypes.Sign.NONE, "обмен завершён"),
      TRADE_OFFER("Предложен обмен", FLPVLogTypes.Cat.TRADE, FLPVLogTypes.Sign.NONE, "предложил обмен"),
      OFFER_ACCEPT("Принято предложение", FLPVLogTypes.Cat.TRADE, FLPVLogTypes.Sign.NONE, "принял предложение"),
      OFFER_DECLINE("Отклонено предложение", FLPVLogTypes.Cat.TRADE, FLPVLogTypes.Sign.NONE, "отклонил предложение"),
      BANK_MATERIALS_DEPOSIT("Взнос трофеев в фонд через банк", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "троф. в фонд"),
      BANK_TREASURY_DEPOSIT("Взнос в казну через банк", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "банк: взнос"),
      BANK_TRANSFER("Банковский перевод игроку", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "банк: перевод"),
      BANK_COINS_EXCHANGE("Обмен FP на доллары", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "банк: обмен", "^обмен "),
      PLAYER_TRANSFER(
         "Передача денег игроку", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "передал доллары", "передал трофеи", "перевод игроку", "перевод от"
      ),
      ORG_PAYDAY("Выплата организации (PayDay)", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.IN, "^payday ЧВК", "^payday ССО", "^payday чвк", "^payday ссо"),
      PAYDAY("Зарплата PayDay", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "pay day", "payday"),
      BONUS_ALL("Бонус всем игрокам", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "бонус всем"),
      BONUS_NEWCOMER("Бонус новичку", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "стартовый бонус", "бонус новичка", "бонус подразделения", "сезонный бонус"),
      MONEY_RESTORE("Возврат денег после перезапуска", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "возврат после перезапуска"),
      SITE_TOPUP("Пополнение баланса с сайта", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "пополнение с сайта"),
      PVP_DEPOSIT("PvP: пополнение баланса", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "pvp: пополнение"),
      PVP_WITHDRAW("PvP: вывод средств", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "pvp: вывод"),
      PVP_VOUCHER("PvP: ваучер на бонусный баланс", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.IN, "pvp: ваучер"),
      DONATE_VEHICLE("Донат: покупка техники", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "Донат|покупка техники"),
      DONATE_BUY("Донат: покупка", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.OUT, "Донат|покупка"),
      DONATE_EXPIRE("Донат: срок услуги вышел", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.NONE, "Донат|срок вышел"),
      DONATE_VOUCHER("Донат: выдан ваучер", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.NONE, "Донат|ваучер"),
      LICENCE_BUY("Покупка лицензии", FLPVLogTypes.Cat.DOCS, FLPVLogTypes.Sign.OUT, "^лицензия:"),
      FUEL_BUY("Заправка техники", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "^заправка"),
      WEAPON_UPGRADE("Улучшение оружия", FLPVLogTypes.Cat.PROGRESS, FLPVLogTypes.Sign.OUT, "улучшение оружия"),
      WALLET_CHANGE("Изменение баланса", FLPVLogTypes.Cat.MONEY, FLPVLogTypes.Sign.ANY, "^баланс:"),
      TREASURY_TRANSFER("Перевод между казнами", FLPVLogTypes.Cat.TREASURY, FLPVLogTypes.Sign.ANY, "перевод между казнами"),
      TREASURY_ORDER("Заказ за счёт казны", FLPVLogTypes.Cat.TREASURY, FLPVLogTypes.Sign.OUT, "заказ за счёт"),
      TREASURY_DONATE("Пожертвование в казну", FLPVLogTypes.Cat.TREASURY, FLPVLogTypes.Sign.OUT, "пожертвование"),
      ORG_TREASURY_SET("Организации выделена казна", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.OUT, "выставлена"),
      ORG_TREASURY_RETURN("Казна ССО возвращена во фракцию", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.IN, "казна ссо вернулась"),
      ORG_TREASURY_PAYOUT("Казна организации выплачена командиру", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.OUT, "казна выплачена"),
      ORG_TREASURY_FUND("Перевод в казну ССО", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.OUT, "перевёл в казну"),
      TREASURY_CHANGE("Движение по казне", FLPVLogTypes.Cat.TREASURY, FLPVLogTypes.Sign.ANY, "^казна:"),
      DOC_SHOW("Показан документ", FLPVLogTypes.Cat.DOCS, FLPVLogTypes.Sign.NONE, "показал "),
      DOC_ASK("Запрошен документ", FLPVLogTypes.Cat.DOCS, FLPVLogTypes.Sign.NONE, "попросил "),
      LICENCE_GIVE("Выдана лицензия", FLPVLogTypes.Cat.DOCS, FLPVLogTypes.Sign.NONE, "выдал лицензию"),
      PERMIT_GIVE("Выдан временный допуск", FLPVLogTypes.Cat.DOCS, FLPVLogTypes.Sign.NONE, "временный допуск"),
      KEY_BIND("Привязан ключ от техники", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "привязал ключ"),
      FINE_ISSUE("Выписан штраф", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "выписал штраф"),
      FINE_PAID("Штраф списан с игрока", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.OUT, "^штраф"),
      CUFFS_OFF("Сняты наручники", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "снял наручники"),
      CUFFS_ON("Надеты наручники", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "надел наручники"),
      SEARCH("Обыск", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.ANY, "обыск"),
      JAIL("Посажен в КПЗ", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "посадил в кпз"),
      JAIL_RELEASE("Выпущен из КПЗ", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "выпустил из кпз"),
      VEH_PUT("Посажен в технику", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "посадил в технику"),
      VEH_OUT("Высажен из техники", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "высадил из техники"),
      CAPTIVE("Взят в плен", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "взял в плен"),
      REVIVE_ENEMY("Поднят вражеский игрок из нокаута", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "поднимает врага"),
      ZONE_KILL("Убит за нахождение в чужой зоне", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "убит за нахождение"),
      EXECUTION("Казнь ножом закованного врага", FLPVLogTypes.Cat.LAW, FLPVLogTypes.Sign.NONE, "казнил"),
      PROMOTE("Повышение в звании", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "повысил"),
      REPORT_BOOK("Подтверждены задания отчётной книги", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "подтвердил задания"),
      UNIT_ASSIGN("Назначен в подразделение", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "назначил в подразделение"),
      UNIT_INVITE("Приглашён в подразделение", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "пригласил в подразделение"),
      UNIT_JOIN("Вступил в подразделение", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "вступил в подразделение"),
      ROLE_ASSIGN("Назначен на должность", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "^назначен "),
      ROLE_REMOVE("Снят с должности", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE, "^снят с "),
      ORG_FOUND("Основана организация", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "основал"),
      ORG_INVITE("Приглашён в организацию", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "пригласил в"),
      ORG_JOIN("Вступил в организацию", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "вступил в"),
      ORG_RENAME("Организация переименована", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "переименовал"),
      ORG_COMMANDER("Назначен командиром организации", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "назначил командиром"),
      ORG_KICK("Исключён из организации", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "исключил из"),
      ORG_DISBAND("Организация распущена", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "распустил"),
      ORG_RESEARCH("Прокачка организации", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.OUT, "^прокачка "),
      CONTRACT_ORDER("Заказан контракт", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.OUT, "заказал контракт"),
      CONTRACT_TAKE("Принят контракт", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.NONE, "взял контракт"),
      CONTRACT_DONE("Закрыт контракт", FLPVLogTypes.Cat.ORGS, FLPVLogTypes.Sign.IN, "закрыл контракт"),
      HANGAR_BUY("Покупка техники в ангаре", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "Ангар|покупка техники"),
      HANGAR_SELL("Продажа техники в ангаре", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.IN, "Ангар|продажа техники"),
      HANGAR_PAINT("Окраска техники", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "окраска техники"),
      HANGAR_TUNE("Обвес техники", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "обвес техники"),
      HANGAR_GRAFFITI("Открыто граффити", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "граффити открыто"),
      HANGAR_OUT("Выезд техники из ангара", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "Ангар|выезд"),
      HANGAR_IN("Техника завезена в ангар", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "завёз технику"),
      VEH_FLIP("Техника поставлена на колёса или гусеницы", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "техника: поставил"),
      TROPHY_GEAR("Сданы трофеи на заводе", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.IN, "сдал трофеи"),
      TROPHY_HANGAR("Трофейная техника завезена в ангар", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "завёз трофей"),
      TROPHY_TURN_IN("Сдан трофей", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.IN, "сдал трофей", "^сдача трофея"),
      UGON_UNLOCK("Вскрыт замок машины", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "вскрыл замок"),
      UGON_FAIL("Взлом замка сорван", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "взлом замка сорван"),
      UGON_TURNIN("Сдана угнанная машина", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.IN, "сдал угонку", "^сдача угонки"),
      UGON_PAINT("Перекраска угнанной машины", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "Угонка|перекраска"),
      PEREBIV("Перебиты номера", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.OUT, "перебил номера"),
      PEREBIV_EXPIRE("Номера сгорели", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "номера сгорели"),
      IVF_CLEAR("Очистка техники IVF", FLPVLogTypes.Cat.VEHICLE, FLPVLogTypes.Sign.NONE, "очистка /fp ivfclear"),
      FACTORY_REPAIR_START("Начат ремонт на заводе", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "начал ремонт"),
      FACTORY_REPAIR_DONE("Ремонт на заводе завершён", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "ремонт завершён"),
      MACHINE_REJECT("Сборка на станке отклонена", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "сборка отклонена"),
      MACHINE_SHIFT("Смена на станке засчитана", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.IN, "смена засчитана", "работа на станке"),
      MACHINE_NORM("Норма станка выполнена", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.IN, "норма выполнена"),
      FACTORY_BUY("Покупка на заводе", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.OUT, "покупка на заводе"),
      FACTORY_REFUND("Возврат за заказ на заводе", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.IN, "возврат за заказ"),
      SKLAD_BOX("Ящик находок со склада", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "ящик находок"),
      REFILL_FOUND("Находка в ящике пополнения", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "нашёл деньги"),
      CRATE_HACK_START("Начат взлом вражеского ящика", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "начал вражеский взлом"),
      CRATE_HACK_FAIL("Взлом ящика сорван", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "взлом сорван"),
      CRATE_OPEN("Вскрыт ящик", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "вскрыл ящик", "вскрыл чужой ящик"),
      CRATE_DESTROY("Ящик уничтожен", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "Ящик|уничтожен"),
      HAUL_TURNIN("Груз сдан на заводе", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.IN, "сдал груз", "доставка ящиков"),
      SUPPLIER_UNPACK("Заказ поставщика распакован", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "распаковал заказ"),
      SUPPLIER_ORDER("Заказ у поставщика", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.OUT, "Поставщик|заказ №"),
      SUPPLIER_EVENT("Поставщик: событие поставки", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.NONE, "@Поставщик|", "Заказ №|"),
      INDUSTRY_EVENT("Промзона: событие", FLPVLogTypes.Cat.LOGISTICS, FLPVLogTypes.Sign.ANY, "Промзона|"),
      LOADER_CRATE("Грузчик: занесён ящик", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.IN, "занёс ящик", "^грузчик"),
      TRUCKER_TAKE("Дальнобой: взят заказ", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "Дальнобой|взял заказ"),
      TRUCKER_FAIL("Дальнобой: заказ сорван", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "Дальнобой|заказ сорван"),
      TRUCKER_DONE("Дальнобой: заказ сдан", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.IN, "Дальнобой|сдал заказ"),
      TRUCKER_UNLOAD("Дальнобой: выгрузка груза", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "Дальнобой|выгрузил"),
      DARKNET_TAKE("Даркнет: взят заказ", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "Даркнет|взял заказ"),
      DARKNET_RESULT("Даркнет: итог заказа", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.ANY, "Даркнет|"),
      WEED_DEALER("Чёрный торговец", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.OUT, "Чёрный торговец|"),
      WEED_ADMIN("Подработка: действие администратора", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "Подработка|"),
      MINE_SELL("Продажа руды", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.IN, "продажа руды"),
      ANTIBOT("Антибот: проверка не пройдена", FLPVLogTypes.Cat.JOBS, FLPVLogTypes.Sign.NONE, "не прошёл проверку"),
      CAPTURE_PICK("Выбран квадрат захвата", FLPVLogTypes.Cat.CAPTURE, FLPVLogTypes.Sign.NONE, "выбрал квадрат"),
      RECRUIT_TASK("Путь новобранца: задание выполнено", FLPVLogTypes.Cat.RECRUIT, FLPVLogTypes.Sign.IN, "Путь новобранца|задание"),
      RECRUIT_DONE("Путь новобранца пройден", FLPVLogTypes.Cat.RECRUIT, FLPVLogTypes.Sign.IN, "Путь новобранца|пройден"),
      ONBOARD_SEND("Новобранец отправлен вербовщиком на базу", FLPVLogTypes.Cat.RECRUIT, FLPVLogTypes.Sign.NONE, "отправлен на базу"),
      RECRUIT_KICK("Новобранец выкинут вербовщиком", FLPVLogTypes.Cat.RECRUIT, FLPVLogTypes.Sign.NONE, "выкинут с сервера"),
      SIDE_SWITCH("Смена стороны", FLPVLogTypes.Cat.RECRUIT, FLPVLogTypes.Sign.IN, "Смена стороны|"),
      RESEARCH_OPEN("Открыта прокачка", FLPVLogTypes.Cat.PROGRESS, FLPVLogTypes.Sign.OUT, "Прокачка|открыто"),
      SKILL_LEVEL("Новый уровень навыка", FLPVLogTypes.Cat.PROGRESS, FLPVLogTypes.Sign.NONE, "уровень навыка"),
      GUNSKIN("Создан скин оружия", FLPVLogTypes.Cat.PROGRESS, FLPVLogTypes.Sign.NONE, "Скин оружия|"),
      GUNSMITH("Тестовое оружие у оружейника", FLPVLogTypes.Cat.PROGRESS, FLPVLogTypes.Sign.NONE, "тестовое оружие"),
      CREATIVE_ENTER("Вход в креатив", FLPVLogTypes.Cat.CREATIVE, FLPVLogTypes.Sign.NONE, "креатив: вошёл"),
      CREATIVE_EXIT("Выход из креатива", FLPVLogTypes.Cat.CREATIVE, FLPVLogTypes.Sign.NONE, "креатив: вышел"),
      WARN_REMOVE("Снят варн", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "снят варн"),
      MUTE_REMOVE("Снят мут", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "снят мут"),
      WARN("Варн", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "^варн "),
      BAN("Бан", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "^бан "),
      UNBAN("Разбан", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "^разбан"),
      MUTE("Мут", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "^мут "),
      AFK_KICK("Кик за AFK", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "кик за afk"),
      RESTART(
         "Перезапуск или отключение сервера", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "перезапуск", "отмена отключения", "^перезапуск", " сервера"
      ),
      MAINTENANCE("Технические работы", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "тех.работы"),
      BROADCAST("Объявление серверу", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "объявление серверу"),
      ADMIN_MONEY(
         "Админ: изменение денег, трофеев или монет",
         FLPVLogTypes.Cat.MODERATION,
         FLPVLogTypes.Sign.ANY,
         "Админ: доллар",
         "Админ: трофе",
         "Админ: коин",
         "Админ: fp"
      ),
      ADMIN_ACTION("Админ: действие", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "^админ:"),
      ADMIN_WATCH("Наблюдение за игроком по тревоге", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "наблюдение"),
      VANISH("Vanish администратора", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "vanish"),
      INVSEE("Просмотр инвентаря (invsee)", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "invsee"),
      CMD_DENIED("Команда без прав", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "команда без прав"),
      GAMEMODE("Выдан режим игры", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "выдан режим игры"),
      ECONOMY_WIPE("Очистка экономики", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "Экономика|очистка"),
      FULL_RESET("Полный сброс экономики", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "полный сброс", "сброс экономики"),
      REWIPE("Назначен рейвайп", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "рейвайп назначен"),
      WIPE("Вайп", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE, "Вайп|"),
      BACKPACK_KEEP("Рюкзак сохранён при смерти", FLPVLogTypes.Cat.OTHER, FLPVLogTypes.Sign.NONE, "рюкзак сохранён"),
      SMOKE("Дым скважины", FLPVLogTypes.Cat.OTHER, FLPVLogTypes.Sign.NONE, "дым скважины"),
      MESSENGER("Мессенджер: управление группой", FLPVLogTypes.Cat.OTHER, FLPVLogTypes.Sign.NONE, "^мессенджер:"),
      SIDE_LOST("Потеря стороны", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE),
      SIDE_SET("Получена сторона", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE),
      RANK_CHANGE("Изменено звание", FLPVLogTypes.Cat.RANKS, FLPVLogTypes.Sign.NONE),
      INVENTORY_WIPE("Очищен инвентарь", FLPVLogTypes.Cat.OTHER, FLPVLogTypes.Sign.NONE),
      NICK_CASE("Вход под ником в другом регистре", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE),
      DATA_FAIL("Сбой чтения данных игроков", FLPVLogTypes.Cat.MODERATION, FLPVLogTypes.Sign.NONE),
      OTHER("Действие", FLPVLogTypes.Cat.OTHER, FLPVLogTypes.Sign.ANY);

      public final String title;
      public final FLPVLogTypes.Cat cat;
      public final FLPVLogTypes.Sign sign;
      private final FLPVLogTypes.Rule[] rules;

      private Type(String var3, FLPVLogTypes.Cat var4, FLPVLogTypes.Sign var5, String... var6) {
         this.title = var3;
         this.cat = var4;
         this.sign = var5;
         FLPVLogTypes.Rule[] var7 = new FLPVLogTypes.Rule[var6.length];

         for (int var8 = 0; var8 < var6.length; var8++) {
            var7[var8] = FLPVLogTypes.Rule.of(var6[var8]);
         }

         this.rules = var7;
      }

      public String code() {
         return this.name();
      }

      public static FLPVLogTypes.Type byCode(String var0) {
         if (var0 != null && !var0.isEmpty()) {
            for (FLPVLogTypes.Type var4 : values()) {
               if (var4.name().equals(var0)) {
                  return var4;
               }
            }
         }

         return null;
      }

      boolean matches(String var1, String var2, String var3) {
         for (FLPVLogTypes.Rule var7 : this.rules) {
            if (var7.matches(var1, var2, var3)) {
               return true;
            }
         }

         return false;
      }
   }
}
