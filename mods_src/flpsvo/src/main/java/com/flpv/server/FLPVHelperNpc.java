package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVPayDay;
import com.flpv.economy.FLPVTrophies;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.haul.FLPVCrateEarnings;
import com.flpv.haul.FLPVHaul;
import com.flpv.org.FLPVOrgs;
import com.flpv.util.FLPVSite;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVHelperNpc {
   public static final String APP = "help";
   public static final int C_ASK = 1;
   public static final int C_RENT = 2;
   public static final int S_OPEN = 1;
   public static final int S_ANSWER = 2;
   public static final int S_RENT = 3;
   private static final double MAX_DIST_SQR = 64.0;
   public static final int NO_NPC = -1;
   public static final String DEFAULT_RULES_URL = "https://frontpole.ru/rules";
   private static FLPVHelperNpc.HelpConfig helpConfig;
   private static final List<FLPVHelperNpc.Q> QUESTIONS = List.of(
      new FLPVHelperNpc.Q(1, "Где КПП?", FLPVPoi.Kind.CHECKPOINT),
      new FLPVHelperNpc.Q(2, "Где моя база?", FLPVPoi.Kind.BASE),
      new FLPVHelperNpc.Q(3, "Где завод?", FLPVPoi.Kind.FACTORY),
      new FLPVHelperNpc.Q(4, "Где шахта?", FLPVPoi.Kind.MINE),
      new FLPVHelperNpc.Q(21, "Где лесорубка?", FLPVPoi.Kind.LUMBER),
      new FLPVHelperNpc.Q(5, "Где склад фракции?", FLPVPoi.Kind.WAREHOUSE),
      new FLPVHelperNpc.Q(6, "Где сдавать ящики?", FLPVPoi.Kind.CRATEZONE),
      new FLPVHelperNpc.Q(7, "Где взять технику?", FLPVPoi.Kind.HANGAR),
      new FLPVHelperNpc.Q(20, "Как арендовать машину?", null),
      new FLPVHelperNpc.Q(8, "Где почитать устав и правила?", null),
      new FLPVHelperNpc.Q(9, "Где идёт захват?", FLPVPoi.Kind.CAPTURE),
      new FLPVHelperNpc.Q(10, "Как заработать деньги?", null),
      new FLPVHelperNpc.Q(11, "Что такое PAY DAY?", null),
      new FLPVHelperNpc.Q(12, "Как сдать ящик?", null),
      new FLPVHelperNpc.Q(13, "Что такое трофеи и где их взять?", null),
      new FLPVHelperNpc.Q(14, "Как купить технику?", null),
      new FLPVHelperNpc.Q(15, "Как вступить в ЧВК или ССО?", null),
      new FLPVHelperNpc.Q(16, "Как выбирают следующий захват?", null),
      new FLPVHelperNpc.Q(17, "Как получить лицензии?", null),
      new FLPVHelperNpc.Q(18, "Кто такие ВП?", null),
      new FLPVHelperNpc.Q(19, "Где полигон?", FLPVPoi.Kind.TRAINING)
   );
   private static final Set<Integer> NOT_FOR_PMC = Set.of(6, 15, 19);

   public static synchronized String rulesUrl() {
      if (helpConfig == null) {
         Path var0 = FLPVJson.dir().resolve("help.json");
         FLPVHelperNpc.HelpConfig var1 = FLPVJson.read(var0, FLPVHelperNpc.HelpConfig.class);
         if (var1 != null) {
            var1.rulesUrl = FLPVSite.fix(var1.rulesUrl);
         }

         if (var1 == null || var1.rulesUrl == null || var1.rulesUrl.isBlank() || var1.rulesUrl.contains("1_Nt0DWQqYs74qbmpY3_Ax1r823iypsBscRVBWBV8MxE")) {
            var1 = new FLPVHelperNpc.HelpConfig();
            FLPVJson.write(var0, var1, true);
         }

         helpConfig = var1;
      }

      return helpConfig.rulesUrl;
   }

   private FLPVHelperNpc() {
   }

   public static List<String> questions() {
      return QUESTIONS.stream().map(FLPVHelperNpc.Q::text).toList();
   }

   private static boolean forPmc(ServerPlayer var0, String var1) {
      return FLPVPoi.pmcOf(var0) != null || var1 != null && !var1.isEmpty();
   }

   private static List<FLPVHelperNpc.Q> questionsFor(boolean var0) {
      return var0 ? QUESTIONS.stream().filter(var0x -> !NOT_FOR_PMC.contains(var0x.id())).toList() : QUESTIONS;
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         FLPVRental.offer(var0);
         if (!FLPVRecruitPath.onHelper(var0)) {
            sendOpen(var0, var1.getId(), questionsFor(forPmc(var0, var1.pmcOrg())));
         }
      }
   }

   private static void sendOpen(ServerPlayer var0, int var1, List<FLPVHelperNpc.Q> var2) {
      List<String[]> var3 = FLPVRental.helperCars(var0);
      String var4 = var1 == -1 ? "Машину выдаёт помощник на базе: подойди к нему." : FLPVRental.renterRefusal(var0);
      long var5 = FLPVRental.minutesLeftOf(var0);
      boolean var7 = FLPVRental.newcomer(var0);
      FLPVApps.send(var0, "help", 1, var8 -> {
         var8.writeInt(var1);
         var8.writeUtf("Какие вопросы, боец?", 80);
         var8.writeVarInt(var2.size());

         for (FLPVHelperNpc.Q var10 : var2) {
            var8.writeVarInt(var10.id());
            var8.writeUtf(var10.text(), 60);
            var8.writeBoolean(var10.kind() != null);
         }

         var8.writeVarInt(var3.size());

         for (String[] var13 : var3) {
            var8.writeUtf(var13[0], 16);
            var8.writeUtf(var13[1], 40);
            var8.writeUtf(var13[2], 40);
            var8.writeVarInt(Integer.parseInt(var13[3]));
         }

         var8.writeBoolean(var7);
         var8.writeVarInt((int)var5);
         var8.writeUtf(var5 > 0L ? FLPVRental.rentedName(var0) : "", 40);
         var8.writeUtf(var4 != null && var5 <= 0L ? var4 : "", 200);
         var8.writeVarInt(var3.size());

         for (String[] var14 : var3) {
            var8.writeUtf(var14.length > 4 ? var14[4] : "", 64);
         }
      });
   }

   public static void openWithoutNpc(ServerPlayer var0) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         sendOpen(var0, -1, questionsFor(forPmc(var0, "")));
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2) {
         rent(var0, var2.readInt(), var2.readUtf(16));
      } else if (var1 == 1) {
         int var3 = var2.readInt();
         int var4 = var2.readVarInt();
         FLPVTeam var5 = FLPVTeam.NONE;
         String var6 = "";
         if (var3 != -1) {
            if (!(var0.level().getEntity(var3) instanceof FLPVDummyEntity var8) || var8.npcRole() != 5 || var0.distanceToSqr(var8) > 64.0 || !var8.pmcAllows(var0)) {
               return;
            }

            var5 = FLPVTeam.byId(var8.getFactionId());
            var6 = var8.pmcOrg();
         }

         String[] var10 = answer(var0, var4, var5, var6);
         boolean var11 = var10[1] != null;
         String var9 = var10.length > 2 && var10[2] != null ? var10[2] : "";
         FLPVApps.send(var0, "help", 2, var3x -> {
            var3x.writeUtf(var10[0], 600);
            var3x.writeBoolean(var11);
            var3x.writeUtf(var9, 400);
         });
      }
   }

   private static void rent(ServerPlayer var0, int var1, String var2) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         if ((var1 == -1 ? null : var0.level().getEntity(var1)) instanceof FLPVDummyEntity var4
            && var4.npcRole() == 5
            && !(var0.distanceToSqr(var4) > 64.0)
            && var4.pmcAllows(var0)) {
            if ("cancel".equals(var2)) {
               FLPVRental.cancel(var0);
               rentResult(var0, 2, "Аренда отменена: машина возвращена.");
            } else {
               if (FLPVRental.rentFromHelper(var0, var2, var4) == 1) {
                  rentResult(var0, 1, "");
                  return;
               }

               rentResult(var0, 0, FLPVRental.lastFail());
            }

            sendOpen(var0, var4.getId(), questionsFor(forPmc(var0, var4.pmcOrg())));
         } else {
            rentResult(var0, 0, "Машину выдаёт помощник на базе: подойди к нему.");
         }
      }
   }

   private static void rentResult(ServerPlayer var0, int var1, String var2) {
      FLPVApps.send(var0, "help", 3, var2x -> {
         var2x.writeByte(var1);
         var2x.writeUtf(var2 == null ? "" : var2, 200);
      });
   }

   private static String crateLimitText(FLPVHaul.Config var0) {
      return var0.crateHourlyCap <= 0
         ? ""
         : " Но с ящиков можно получить не больше "
            + FLPVCrateEarnings.cap(null)
            + " в час (трофей считается за "
            + var0.materialDollars
            + " $), у членов ЧВК в полтора раза больше";
   }

   public static String[] answer(ServerPlayer var0, int var1) {
      return answer(var0, var1, FLPVTeam.NONE);
   }

   public static String[] answer(ServerPlayer var0, int var1, FLPVTeam var2) {
      return answer(var0, var1, var2, "");
   }

   public static String[] answer(ServerPlayer var0, int var1, FLPVTeam var2, String var3) {
      FLPVOrgs.Org var4 = FLPVPoi.pmcOf(var0);
      if (var4 == null && var3 != null && !var3.isEmpty()) {
         FLPVOrgs.Org var5 = FLPVOrgs.byId(var3);
         if (var5 != null && var5.isPmc()) {
            var4 = var5;
         }
      }

      if (var4 != null && NOT_FOR_PMC.contains(var1)) {
         return new String[]{"Не понял вопроса, боец.", null};
      } else {
         FLPVTeam var15 = FLPVTeams.teamOf(var0);
         FLPVTeam var6 = var15.isPlayable() ? var15 : (var2 == null ? FLPVTeam.NONE : var2);
         FLPVHelperNpc.Q var7 = null;

         for (FLPVHelperNpc.Q var9 : QUESTIONS) {
            if (var9.id() == var1) {
               var7 = var9;
            }
         }

         if (var7 == null) {
            return new String[]{"Не понял вопроса, боец.", null};
         } else if (var7.kind() != null) {
            FLPVPoi.Target var17 = FLPVPoi.nearest(var0, var7.kind(), var6, var4);
            if (var17 == null) {
               return new String[]{"Такого места на карте пока нет: " + var7.kind().label + ". Спросите у командира.", null};
            } else {
               String var19 = FLPVNav.mark(var0, var7.kind(), var6, var4);
               return new String[]{
                  var7.kind().label.substring(0, 1).toUpperCase(Locale.ROOT)
                     + var7.kind().label.substring(1)
                     + ": "
                     + FLPVNav.describe(var0, var17)
                     + ". Метку поставил на карте и на миникарте.",
                  var19
               };
            }
         } else {
            FLPVPayDay.Config var16 = FLPVPayDay.config();
            FLPVHaul.Config var18 = FLPVHaul.config();
            FLPVBattleCoins.Config var10 = FLPVBattleCoins.config();

            String var11 = switch (var1) {
               case 8 -> "Правила и устав сервера лежат на сайте. Нажми кнопку «Открыть правила» ниже: они откроются в браузере. Незнание правил от ответственности не освобождает.";
               default -> "Не понял вопроса, боец.";
               case 10 -> "Деньги идут из четырёх мест: PAY DAY раз в час ("
                  + var16.recruit
                  + "–"
                  + var16.max
                  + " $ по званию), шахта (уголь, железо и золото, не больше "
                  + FLPVJobIncome.cap(1000L)
                  + " $ в час), станки завода (норма — десять смен, на выбор короче в пять с выплатой поменьше и длиннее в пятнадцать с выплатой побольше; обычная норма: "
                  + FLPVJobIncome.scale(100L)
                  + " $ и себе, в казну "
                  + FLPVJobIncome.scale(20L)
                  + " $, не больше "
                  + FLPVJobIncome.cap(833L)
                  + " $ в час) и сдача ящиков в зоне сдачи (ящик tier 1 / 2 / 3: "
                  + var18.deliverDollars[0]
                  + " / "
                  + var18.deliverDollars[1]
                  + " / "
                  + var18.deliverDollars[2]
                  + " $)"
                  + crateLimitText(var18)
                  + "."
                  + FLPVJobIncome.note();
               case 11 -> "PAY DAY — зарплата раз в час по московскому времени, только в долларах. Её платит казна вашей стороны всем, кто сейчас в сети: полностью от "
                  + var16.minMinutes
                  + " минут в этом часе, меньше времени — меньше денег. Не хватает в казне — остаток делят на всех, пусто — зарплаты нет. Новобранец и рядовой получают "
                  + var16.privateFirst
                  + " $, дальше +"
                  + var16.step
                  + " $ за звание, командиры и генералы "
                  + var16.leader
                  + " $. ЧВК ("
                  + var16.org
                  + " $) и ССО ("
                  + FLPVPayDay.ssoSalary()
                  + " $) получают не из казны.";
               case 12 -> "Взломайте закрытый ящик (чем ближе к вражеской территории, тем сложнее) или поднимите открытый, отнесите его в зону сдачи ящиков и поставьте там: Shift + ПКМ. Зона на карте и светится лучом. Ящик в зону можно привезти и на Урале."
                  + crateLimitText(var18)
                  + ".";
               case 13 -> FLPVTrophies.text().replaceAll("§.", "")
                  + " Карманными трофеями доплачивают на заводе за сильное оружие и технику, фондом командиры открывают прокачку. Работа трофеев не даёт, только доллары.";
               case 14 -> "Техника фракции стоит в ангаре, брать её можно по званию (сержант, лейтенант, капитан); завод-терминал технику больше не продаёт. Привезённую машину можно завезти в ангар: радиальное меню — «завезти технику». Личную технику можно купить в ангаре, но только ту модель, которую изучила фракция.";
               case 15 -> "ЧВК и ССО покупаются за FP-коины в приложении «Маркет» на 30 дней и продлеваются там же. Командир организации приглашает бойцов через радиальное меню. У членов ЧВК PAY DAY "
                  + var16.org
                  + " $ в час, у ССО "
                  + FLPVPayDay.ssoSalary()
                  + " $.";
               case 16 -> "Следующий квадрат захвата выбирает лидер стороны: в планшете, в приложении «Карта», вкладка «ЗАХВАТ». Можно взять только квадрат, который граничит с зоной его стороны. Бои идут по расписанию.";
               case 17 -> "Лицензии на оружие, наземную и воздушную технику выдаёт военная полиция (ВП) вашей стороны. Найдите бойца ВП, пусть он наведёт прицел на вас и выберет в радиальном меню: «Фракционные» — «Военная полиция» — «Выдать лицензию». Свои лицензии видно в трудовой карточке, вкладка «Лицензии». Офицерская лицензия приходит вместе с офицерским званием.";
               case 18 -> "ВП — военная полиция, подразделение стороны. Только ВП выписывает штрафы, сажает в КПЗ и выдаёт лицензии. Боец ВП получает свою долю штрафа с PAY DAY: 20 %, офицер 30 %, командир ВП 40 %; остальное идёт в казну подразделения. Чтобы попасть в ВП, обратитесь к командиру или генералу своей стороны.";
               case 20 -> {
                  StringBuilder var12 = new StringBuilder();

                  for (String[] var14 : FLPVRental.helperCars(var0)) {
                     var12.append(var12.length() == 0 ? "" : ", ").append(var14[2]).append(" — ").append("0".equals(var14[3]) ? "бесплатно" : var14[3] + " $");
                  }

                  String var20 = FLPVRental.renterRefusal(var0);
                  String var21 = "Машину дают напрокат любому бойцу на 1 час, без прав. За рулём только ты, другие садятся пассажирами. "
                     + (
                        var12.length() == 0
                           ? "Машин для аренды сейчас нет."
                           : (
                                 FLPVNewbies.freeRent(var0)
                                    ? "Первые 8 часов игры: "
                                    : (FLPVRental.newcomer(var0) ? "Тебе как новичку по старой цене: " : "Цена за час: ")
                              )
                              + var12
                              + "."
                     )
                     + " Машины внизу этого окна: жми «Взять», и машина встанет перед тобой. Одна машина на бойца; отмена — без возврата денег."
                     + (var20 == null ? "" : " Сейчас нельзя: " + var20);
                  yield var21.length() > 590 ? var21.substring(0, 590) : var21;
               }
            };
            return var1 == 8 ? new String[]{var11, null, rulesUrl()} : new String[]{var11, null};
         }
      }
   }

   private static final class HelpConfig {
      String rulesUrl = "https://frontpole.ru/rules";
   }

   private record Q(int id, String text, FLPVPoi.Kind kind) {
   }
}
