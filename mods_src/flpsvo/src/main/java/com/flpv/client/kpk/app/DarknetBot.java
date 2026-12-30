package com.flpv.client.kpk.app;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public final class DarknetBot {
   static int FINE = 60;
   static long MS_PER_STASH = 210000L;
   private static final long TYPING_MS = 450L;
   private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
   static final int TEXT = 0;
   static final int BOARD_CARD = 1;
   static final int MINE_CARD = 2;
   static final String NAME = "Dark Market";
   static final String[] KEYS = new String[]{"ЗАКАЗЫ", "МОЙ ЗАКАЗ", "КАК РАБОТАТЬ"};
   static final List<DarknetBot.Offer> BOARD = new ArrayList<>();
   private static final List<DarknetBot.Msg> CHAT = new ArrayList<>();
   private static long lastBotAt;
   private static long readUpTo;
   static int have;
   static int resting;
   static long nextBackAt;
   static DarknetBot.Mine mine;
   static boolean known;

   private DarknetBot() {
   }

   static void greet() {
      if (CHAT.isEmpty()) {
         bot(0, "Йо. Это Dark Market: заказы на закладки.");
         bot(0, "Крутишь закладки на столе, берёшь заказ, раскидываешь по точкам с карты КПК и фоткаешь каждую. Деньги — сразу после последней точки.");
         bot(1, "");
      }
   }

   static void ask() {
      AppsClient.send("weed", 30);
   }

   public static void receive(FriendlyByteBuf var0) {
      long var1 = System.currentTimeMillis();
      have = var0.readVarInt();
      int var3 = Math.min(32, var0.readVarInt());
      BOARD.clear();

      for (int var4 = 0; var4 < var3; var4++) {
         BOARD.add(new DarknetBot.Offer(var0.readVarInt(), var0.readUtf(32), var0.readVarInt(), var0.readVarInt()));
      }

      resting = var0.readVarInt();
      nextBackAt = var1 + var0.readLong();
      mine = null;
      if (var0.readBoolean()) {
         String var9 = var0.readUtf(32);
         int var5 = var0.readVarInt();
         int var6 = var0.readVarInt();
         long var7 = var0.readLong();
         mine = new DarknetBot.Mine(var9, var5, var6, var1 + var7, var0.readVarInt());
      }

      if (var0.isReadable()) {
         FINE = var0.readVarInt();
         MS_PER_STASH = var0.readVarInt() * 1000L;
      }

      known = true;
   }

   public static void receiveBot(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      String var2 = var0.readUtf(400);
      bot(0, var2);
      if (var1 == 1) {
         bot(2, "");
      }
   }

   static void bot(int var0, String var1) {
      long var2 = System.currentTimeMillis();
      long var4 = Math.max(var2, lastBotAt) + 450L;
      lastBotAt = var4;
      if (var0 != 0) {
         CHAT.removeIf(var1x -> var1x.kind() == var0);
      }

      CHAT.add(new DarknetBot.Msg(var0, true, var1, LocalTime.now().format(HM), var4));
   }

   static void me(String var0) {
      CHAT.add(new DarknetBot.Msg(0, false, var0, LocalTime.now().format(HM), System.currentTimeMillis()));
   }

   static boolean typing() {
      return lastBotAt > System.currentTimeMillis();
   }

   static List<DarknetBot.Msg> shown() {
      long var0 = System.currentTimeMillis();
      ArrayList var2 = new ArrayList();

      for (DarknetBot.Msg var4 : CHAT) {
         if (var4.appearAt() <= var0) {
            var2.add(var4);
         }
      }

      return var2;
   }

   static int unread() {
      long var0 = System.currentTimeMillis();
      int var2 = 0;

      for (DarknetBot.Msg var4 : CHAT) {
         if (var4.bot() && var4.appearAt() <= var0 && var4.appearAt() > readUpTo) {
            var2++;
         }
      }

      return var2;
   }

   static void read() {
      readUpTo = System.currentTimeMillis();
   }

   static String lastLine() {
      List var0 = shown();
      if (var0.isEmpty()) {
         return "заказы на закладки";
      } else {
         DarknetBot.Msg var1 = (DarknetBot.Msg)var0.get(var0.size() - 1);

         String var2 = switch (var1.kind()) {
            case 1 -> "Свежие заказы";
            case 2 -> "Твой заказ";
            default -> var1.text();
         };
         return var1.bot() ? var2 : "Вы: " + var2;
      }
   }

   static String lastTime() {
      List var0 = shown();
      return var0.isEmpty() ? "" : ((DarknetBot.Msg)var0.get(var0.size() - 1)).time();
   }

   static String clock(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      return var2 / 60L + ":" + String.format("%02d", var2 % 60L);
   }

   static void take(DarknetBot.Offer var0) {
      me("Беру: " + var0.nick() + ", " + var0.count() + " шт.");
      AppsClient.send("weed", 31, var1 -> var1.writeVarInt(var0.id()));
   }

   static void giveUp() {
      me("Бросаю заказ");
      AppsClient.send("weed", 32);
   }

   static void key(int var0) {
      switch (var0) {
         case 0:
            me("Заказы");
            ask();
            bot(1, "");
            break;
         case 1:
            me("Мой заказ");
            if (mine != null) {
               bot(2, "");
            } else {
               bot(0, "Заказа нет. Жми «Заказы» и бери любой, на который хватает закладок.");
            }
            break;
         default:
            me("Как работать?");
            bot(0, "1. Закладки крутят на столе: пакет, шишка, чёрная и оранжевая изолента.");
            bot(0, "2. Берёшь заказ, на который хватает закладок. Время идёт сразу: " + clock(MS_PER_STASH).replace(":", " мин. ") + " с на штуку.");
            bot(0, "3. Точки — зелёные метки на карте КПК. У точки кидаешь закладку в круг (Q или ПКМ), потом фоткаешь её камерой КПК.");
            bot(0, "4. Последняя точка — деньги на счёт. Не успел или бросил — штраф " + FINE + " $ за каждую неразложенную.");
      }
   }

   record Mine(String nick, int count, int price, long until, int laid) {
   }

   record Msg(int kind, boolean bot, String text, String time, long appearAt) {
   }

   record Offer(int id, String nick, int count, int price) {
   }
}
