package com.flpv.donate;

import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVReports;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVDonateOrders {
   public static final String CONTACT = "@pipkas15";
   public static final int MODEL_MAX = 60;
   public static final int TEXT_MAX = 300;
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Moscow"));
   private static FLPVDonateOrders.File file;

   private FLPVDonateOrders() {
   }

   private static Path path() {
      return FLPVJson.dir().resolve("donate_orders.json");
   }

   private static synchronized FLPVDonateOrders.File get() {
      if (file == null) {
         FLPVDonateOrders.File var0 = FLPVJson.read(path(), FLPVDonateOrders.File.class);
         file = var0 != null ? var0 : new FLPVDonateOrders.File();
         if (file.orders == null) {
            file.orders = new ArrayList<>();
         }

         for (FLPVDonateOrders.Order var2 : file.orders) {
            file.last = Math.max(file.last, var2.no);
         }
      }

      return file;
   }

   public static synchronized int count(UUID var0, String var1) {
      int var2 = 0;

      for (FLPVDonateOrders.Order var4 : get().orders) {
         if (var4.uuid.equals(var0.toString()) && var4.kind.equals(var1)) {
            var2++;
         }
      }

      return var2;
   }

   public static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var2 = new StringBuilder();

         for (char var6 : var0.toCharArray()) {
            if (var6 >= ' ' && var6 != 127 && var6 != 167) {
               var2.append(var6);
            }
         }

         String var7 = var2.toString().trim().replaceAll("\\s{2,}", " ");
         return var7.length() > var1 ? var7.substring(0, var1) : var7;
      }
   }

   public static String refusal(String var0, String var1) {
      if (var0.length() < 2) {
         return "Впишите модель: что именно нужно сделать.";
      } else {
         return var1.length() < 10 ? "Опишите заказ подробнее: вид, цвета, характеристики." : null;
      }
   }

   public static String date(long var0) {
      return DATE.format(Instant.ofEpochMilli(var0));
   }

   public static String checkText(FLPVDonateOrders.Order var0) {
      return "ЧЕК ЗАКАЗА № "
         + var0.no
         + " · FrontPole\nДата: "
         + date(var0.at)
         + " МСК\nИгрок: "
         + var0.name
         + "\nТовар: "
         + var0.title
         + "\nМодель: "
         + var0.model
         + "\nОписание: "
         + var0.text
         + "\nОплачено: "
         + var0.coins
         + " FP\nКод проверки: "
         + var0.code
         + "\nОтправьте этот чек в Telegram @pipkas15 или репортом на сайте (можно и в игре: Y → «Обращение»), чтобы заказ оформили и сделали.";
   }

   public static FLPVDonateOrders.Order add(ServerPlayer var0, String var1, String var2, int var3, String var4, String var5) {
      FLPVDonateOrders.Order var6 = new FLPVDonateOrders.Order();
      var6.at = System.currentTimeMillis();
      var6.uuid = var0.getUUID().toString();
      var6.name = var0.getGameProfile().getName();
      var6.kind = var1;
      var6.title = var2;
      var6.coins = var3;
      var6.model = var4;
      var6.text = var5;
      ThreadLocalRandom var7 = ThreadLocalRandom.current();
      var6.code = String.format("%04X-%04X", var7.nextInt(65536), var7.nextInt(65536));
      synchronized (FLPVDonateOrders.class) {
         FLPVDonateOrders.File var9 = get();
         var6.no = ++var9.last;
         var9.orders.add(var6);
         FLPVJson.write(path(), var9, true);
      }

      String var14 = checkText(var6);
      FLPVReports.orderTicket(var0, "[ДОНАТ-ЗАКАЗ] " + var14.replace('\n', ' '));

      for (String var12 : var14.split("\n")) {
         var0.sendSystemMessage(Component.literal("§e" + var12));
      }

      for (ServerPlayer var17 : var0.server.getPlayerList().getPlayers()) {
         if (var17 != var0 && FLPVReports.isAdmin(var17)) {
            var17.sendSystemMessage(Component.literal("§6[Донат] §f" + var6.name + " §7оплатил заказ №" + var6.no + " §e«" + var2 + "» §7(" + var3 + " FP): " + var4));
         }
      }

      return var6;
   }

   private static final class File {
      int version = 1;
      int last;
      List<FLPVDonateOrders.Order> orders = new ArrayList<>();
   }

   public static final class Order {
      public int no;
      public long at;
      public String uuid = "";
      public String name = "";
      public String kind = "";
      public String title = "";
      public String model = "";
      public String text = "";
      public String code = "";
      public int coins;
      public String status = "new";
   }
}
