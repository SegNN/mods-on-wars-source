package com.flpv.client.screens;

public final class FPTips {
   public static final long SLOT_MS = 8000L;
   static final long FADE_MS = 350L;
   private static final String[] ALL = new String[]{
      "Раскалённый пулемёт клинит на 6 секунд. Бейте короткими очередями.",
      "Y открывает быстрый доступ: паспорт, обмен, отряд, наручники.",
      "M достаёт планшет: карта, захваты, банк, прокачка.",
      "N меняет масштаб миникарты, Shift + N возвращает прежний.",
      "ЛКМ в бинокле или по карте планшета зовёт внимание своих на 15 секунд.",
      "B: рация отряда. X: командирская рация. Обе надо удерживать.",
      "Тело павшего: R обыскать, Shift + ПКМ тащить за собой.",
      "Ничейный сектор берут за 30 секунд, вражеский за 60.",
      "Бои за квадраты каждый день: с 13 до 18 и с 19 до 00 по Москве.",
      "Трофеи дают только за бой. На них открывают оружие и технику.",
      "Граната отскакивает от стен и влетает в открытую дверь машины.",
      "ТМ-62 и ПМН взрываются только под колесом или гусеницей.",
      "Лёд ломается под техникой тяжелее 500 кг. Квадроцикл пройдёт.",
      "БМП-2, БМД-4М, БТР-80 и БРДМ-2 плавают. Танки идут по дну.",
      "Удерживайте K за рулём или у орудия: покажутся все клавиши.",
      "Посмотрите на магнитолу в кабине: клавиши 1-6 меняют станцию.",
      "Burn ускоряет на 30 секунд. Три банки подряд бьют по сердцу, шесть убивают.",
      "Бронестекло держит пулю, но изнашивается там, куда бьют. Чинит сварка.",
      "Здоровье само почти не растёт. Носите с собой бинты и аптечку.",
      "Дальняя прорисовка и шейдеры включаются в Esc, «Настройки», «Игра».",
      "Оружие 6 уровня открывается с 25-го дня вайпа.",
      "Команда /заправка наполняет бак на квадрате вашей стороны.",
      "Первые 8 часов игры вещи новичка остаются при нём после смерти.",
      "Новичка ведёт золотая метка: в мире, на миникарте и на карте.",
      "Дрон с РПГ-26 пробивает стену и бьёт тех, кто за ней."
   };
   private static final String[] SIDE = new String[]{
      "Квадрат боя выбирают до 11:00 по Москве. Не успели: выпадет сам.",
      "Штрафует и сажает в КПЗ только военная полиция, по бланку с причиной.",
      "Броню и шлемы продаёт военторг за доллары, прокачка для них не нужна."
   };
   private static final String[] PMC = new String[]{
      "ЧВК берёт форму, броню и шлемы в шкафчике бесплатно.",
      "ЧВК получает втрое больше трофеев, за убийство и казнь в 4,5 раза.",
      "ЧВК бьёт любой конвой, и охрана любого конвоя стреляет по ЧВК.",
      "В 14, 18 и 22 часа по Москве ЧВК на час открыт путь вглубь чужой зоны."
   };
   private static final String[] SSO = new String[]{
      "В 14, 18 и 22 часа по Москве ССО на час открыт путь вглубь чужой зоны.",
      "ССО заказывает у поставщика со скидкой 20 % и может надевать наручники.",
      "Броню и шлемы продаёт военторг за доллары, прокачка для них не нужна."
   };
   private static String[] tips = join(SIDE);
   private static int first = (int)(Math.abs(System.nanoTime() / 1000L) % ALL.length);
   private static int step = stepFor(tips.length);

   private FPTips() {
   }

   static void of(String var0) {
      tips = join("ЧВК".equals(var0) ? PMC : ("ССО".equals(var0) ? SSO : SIDE));
      step = stepFor(tips.length);
   }

   private static int stepFor(int var0) {
      int var1 = 11;

      while (true) {
         int var2 = var1;
         int var3 = var0;

         while (var3 != 0) {
            int var4 = var2 % var3;
            var2 = var3;
            var3 = var4;
         }

         if (var2 == 1) {
            return var1;
         }

         var1++;
      }
   }

   static void next() {
      first = (first + 11) % tips.length;
   }

   private static String[] join(String[] var0) {
      String[] var1 = new String[ALL.length + var0.length];
      int var2 = var1.length / var0.length;
      int var3 = 0;
      int var4 = 0;

      for (int var5 = 0; var5 < var1.length; var5++) {
         var1[var5] = (var5 % var2 != 1 || var3 >= var0.length) && var4 < ALL.length ? ALL[var4++] : var0[var3++];
      }

      return var1;
   }

   public static String current(long var0) {
      return tips[(int)Math.floorMod(first + var0 / 8000L * step, (long)tips.length)];
   }

   public static float alpha(long var0) {
      long var2 = Math.floorMod(var0, 8000L);
      if (var2 < 350L) {
         return (float)var2 / 350.0F;
      } else {
         return var2 > 7650L ? (float)(8000L - var2) / 350.0F : 1.0F;
      }
   }

   public static int count() {
      return tips.length;
   }
}
