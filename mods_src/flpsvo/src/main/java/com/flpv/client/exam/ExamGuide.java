package com.flpv.client.exam;

import com.flpv.client.hud.ExamKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class ExamGuide {
   private ExamGuide() {
   }

   public static List<ExamGuide.Row> keys(int var0) {
      ArrayList var1 = new ArrayList();
      Options var2 = Minecraft.getInstance().options;
      if (var2 == null) {
         return var1;
      } else {
         switch (var0) {
            case 1:
               add(var1, "Огонь", ExamKeys.key("key.tacz.shoot.desc", "ЛКМ"));
               add(var1, "Прицел", ExamKeys.key("key.tacz.aim.desc", "ПКМ"));
               add(var1, "Перезарядка", ExamKeys.key("key.tacz.reload.desc", "R"));
               add(var1, "Сменить ствол", ExamKeys.of(var2.keyHotbarSlots[0]), ExamKeys.of(var2.keyHotbarSlots[1]));
               break;
            case 2:
               add(var1, "Завести двигатель", ExamKeys.key("key.ivf.engine", "I"));
               add(var1, "Газ и тормоз", ExamKeys.of(var2.keyUp), ExamKeys.of(var2.keyDown));
               add(var1, "Руль", ExamKeys.of(var2.keyLeft), ExamKeys.of(var2.keyRight));
               add(var1, "Ручник", ExamKeys.key("key.ivf.park", "ПРОБЕЛ"));
               add(var1, "Вперёд или назад", ExamKeys.key("key.ivf.reverse", "R"));
               add(var1, "Вид", ExamKeys.key("key.ivf.view", "F6"));
               break;
            case 3:
               String var3 = "key.ivf_helicopter.";
               int var4 = ExamKeys.flightMode();
               boolean var5 = var4 == 0;
               add(var1, "Запустить двигатели", engine());
               add(var1, "Вверх и вниз", up(), down());
               add(var1, var5 ? "Нос вниз, вверх, в стороны" : (var4 == 1 ? "Куда лететь" : "Наклон"), "МЫШЬ");
               if (var5) {
                  add(var1, "Крен влево, вправо", ExamKeys.of(var2.keyLeft), ExamKeys.of(var2.keyRight));
                  add(var1, "Висеть на месте", hover());
               } else {
                  boolean var6 = ExamKeys.mi8Arcade();
                  add(var1, var6 ? "Боком" : "Развернуться", ExamKeys.key(var3 + "pedal_left", "A"), ExamKeys.key(var3 + "pedal_right", "D"));
                  add(
                     var1,
                     var6 ? "Вперёд, тормоз" : "Нос вниз, вверх",
                     var6 ? ExamKeys.of(var2.keyUp) : ExamKeys.key(var3 + "cyclic_forward", "W"),
                     var6 ? ExamKeys.of(var2.keyDown) : ExamKeys.key(var3 + "cyclic_aft", "S")
                  );
               }

               add(var1, "Режим полёта", ExamKeys.key("key.ivf_aircraft.flight_mode", "K"));
               break;
            default:
               add(var1, "Бег", ExamKeys.of(var2.keySprint));
               add(var1, "Прыжок", ExamKeys.of(var2.keyJump));
         }

         return var1;
      }
   }

   private static void add(List<ExamGuide.Row> var0, String var1, String... var2) {
      for (String var6 : var2) {
         if (var6 == null) {
            return;
         }
      }

      var0.add(new ExamGuide.Row(var1, var2));
   }

   static String engine() {
      String var0 = ExamKeys.key("key.ivf_helicopter.engine_1", "HOME");
      return var0 != null ? var0 : ExamKeys.key("key.ivf_helicopter.engine_2", "END");
   }

   static String up() {
      return ExamKeys.flightMode() == 0 ? ExamKeys.of(Minecraft.getInstance().options.keyUp) : ExamKeys.key("key.ivf_helicopter.collective_up", "ПРОБЕЛ");
   }

   static String down() {
      return ExamKeys.flightMode() == 0 ? ExamKeys.of(Minecraft.getInstance().options.keyDown) : ExamKeys.key("key.ivf_helicopter.collective_down", "CTRL");
   }

   static String hover() {
      return ExamKeys.flightMode() == 0 ? ExamKeys.of(Minecraft.getInstance().options.keyJump) : null;
   }

   static String turn(double var0) {
      double var2 = Math.abs(var0);
      String var4 = var0 > 0.0 ? "правее" : "левее";
      return var2 < 12.0 ? "Прямо" : (var2 < 45.0 ? "Чуть " + var4 : (var2 < 130.0 ? (var0 > 0.0 ? "Поверните направо" : "Поверните налево") : "Развернитесь"));
   }

   static String advice(int var0, String var1) {
      String var2 = var1.toLowerCase(Locale.ROOT);
      if (var2.contains("зону")) {
         return var0 == 1 ? "Стреляйте с того места, куда вас перенесло" : "Держитесь линии меток: за её краем есть несколько секунд, чтобы вернуться";
      } else if (var2.contains("время")) {
         return var0 == 1 ? "Бейте одиночными и с прицелом" : "Идите от метки к метке, без кругов";
      } else if (var2.contains("крушение")) {
         return "Снижайтесь медленно и гасите скорость до земли";
      } else if (var2.contains("разбита")) {
         return "Сбавляйте перед поворотом, а не в нём";
      } else if (var2.contains("покинули технику")) {
         return "Из техники нельзя выходить до конца экзамена";
      } else {
         return var2.contains("бегом") ? "Без техники и без полёта: только ноги" : "";
      }
   }

   public record Row(String text, String... caps) {
   }
}
