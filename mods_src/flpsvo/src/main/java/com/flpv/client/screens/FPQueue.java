package com.flpv.client.screens;

import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class FPQueue {
   public static final ResourceLocation PLACE = new ResourceLocation("fpqueue", "place");
   private static final String SHOP = "https://frontpole.ru/shop?seat=1";
   private static final long STALE = 12000L;
   private static volatile long heard;
   private static volatile int place;
   private static volatile int length;
   private static volatile int first;
   private static volatile boolean right;
   private static String placeOf = "";
   private static int placeAt = -1;
   private static int lengthAt = -1;

   private FPQueue() {
   }

   public static void told(FriendlyByteBuf var0) {
      FriendlyByteBuf var1 = new FriendlyByteBuf(var0.slice());
      if (var1.readByte() >= 1) {
         int var2 = var1.readVarInt();
         int var3 = var1.readVarInt();
         var1.readVarInt();
         var1.readVarInt();
         boolean var4 = var1.readBoolean();
         if (var2 >= 1) {
            place = var2;
            length = Math.max(var2, var3);
            if (!waiting() || var2 > first) {
               first = var2;
            }

            right = var4;
            heard = Util.getMillis();
         }
      }
   }

   static void clear() {
      heard = 0L;
      first = 0;
   }

   public static boolean waiting() {
      long var0 = heard;
      return var0 != 0L && Util.getMillis() - var0 < 12000L;
   }

   static String place() {
      if (place != placeAt || length != lengthAt) {
         placeAt = place;
         lengthAt = length;
         placeOf = place == 1 ? "ВЫ СЛЕДУЮЩИЙ" : "ВЫ " + place + "-Й ИЗ " + length;
      }

      return placeOf;
   }

   static String hint() {
      return right ? "У ВАС ПЛАТНОЕ МЕСТО. ПУСТИМ ПЕРВЫМИ, КАК ТОЛЬКО ОСВОБОДИТСЯ" : "ЗАНОВО НЕ ЗАХОДИТЕ. ПУСТИМ, КОГДА ОСВОБОДИТСЯ МЕСТО";
   }

   static boolean sells() {
      return !right;
   }

   static float gone() {
      return first <= 1 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float)(first - place) / (first - 1)));
   }

   static void buy() {
      Util.getPlatform().openUri("https://frontpole.ru/shop?seat=1");
   }
}
