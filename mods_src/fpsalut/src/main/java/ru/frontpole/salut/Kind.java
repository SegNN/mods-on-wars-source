package ru.frontpole.salut;

public enum Kind {
   PETARD("petard", "Хлопушки", 15, false, 10, 60, 1, 5, true, "Щёлкают сухо и громко. Поставь или брось."),
   SHUT("shut", "Шутихи", 20, false, 3, 40, 90, 5, true, "Четыре секунды прыгают, свистят и сыплют искрами."),
   GROM("grom", "«Гром»", 25, false, 3, 80, 1, 5, true, "Вспышка и тяжёлый хлопок с эхом."),
   FOUNT("fount", "Фонтан «Метель»", 50, false, 1, 60, 420, 10, false, "Двадцать секунд серебряных искр."),
   ROMAN("roman", "Римская свеча", 70, false, 1, 60, 260, 10, false, "Восемь цветных звёзд, одна за другой."),
   T30("t30", "Труба 30 мм", 90, false, 1, 100, 40, 15, false, "Один выстрел, шар на высоте 25 м."),
   T50("t50", "Труба 50 мм", 200, false, 1, 100, 40, 10, false, "Один выстрел, большой двухцветный шар с хвостами."),
   BAT("bat", "Батарея «Куранты»", 900, false, 1, 100, 560, 2, false, "Шестнадцать залпов веером."),
   TSAR("tsar", "«Царь-петарда»", 20, true, 1, 100, 1, 0, true, "Самая жёсткая: огненный шар, ударная волна и эхо на всю округу."),
   T150("t150", "Салют 150 мм", 20, true, 1, 140, 160, 0, false, "Его видит в небе весь сервер, где бы кто ни был. Твой ник будет в чате.");

   public final String id;
   public final String title;
   public final String about;
   public final int price;
   public final int pack;
   public final int fuse;
   public final int life;
   public final int daily;
   public final boolean fp;
   public final boolean small;

   private Kind(String id, String title, int price, boolean fp, int pack, int fuse, int life, int daily, boolean small, String about) {
      this.id = id;
      this.title = title;
      this.price = price;
      this.fp = fp;
      this.pack = pack;
      this.fuse = fuse;
      this.life = life;
      this.daily = daily;
      this.small = small;
      this.about = about;
   }

   public static Kind of(String id) {
      for (Kind k : values()) {
         if (k.id.equals(id)) {
            return k;
         }
      }

      return null;
   }

   public static Kind of(int i) {
      return values()[Math.floorMod(i, values().length)];
   }
}
