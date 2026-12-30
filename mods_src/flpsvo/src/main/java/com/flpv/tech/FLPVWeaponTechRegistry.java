package com.flpv.tech;

import com.flpv.loadout.FLPVLoadoutManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FLPVWeaponTechRegistry {
   private static final Map<String, WeaponResearchNode> NODES = new LinkedHashMap<>();
   private static final Map<String, List<String>> CHILDREN_MAP = new LinkedHashMap<>();
   private static boolean initialized = false;
   public static final String CENTER_NODE_ID = "center_hub";
   public static final String RF_HUB_ID = "rf_hub";
   public static final String NATO_HUB_ID = "nato_hub";

   private FLPVWeaponTechRegistry() {
   }

   public static synchronized void ensureInitialized() {
      if (!initialized) {
         NODES.clear();
         CHILDREN_MAP.clear();
         registerNode(
            WeaponResearchNode.builder("center_hub")
               .name("АРСЕНАЛ ШТАБА")
               .category("ЦЕНТРАЛЬНЫЙ УЗЕЛ")
               .description("Центральный командный узел распределения вооружения. Открывает доступ к арсеналам РФ и NATO.")
               .faction(WeaponFaction.ALL)
               .spec(WeaponSpecialization.COMMANDER)
               .level(1)
               .cost(0)
               .pos(0, -340)
               .type(WeaponResearchNode.NodeType.CENTER)
               .defaultUnlocked(true)
               .build()
         );
         registerNode(
            WeaponResearchNode.builder("rf_hub")
               .name("АРСЕНАЛ РФ")
               .category("ГЛАВНЫЙ ШТАБ РФ")
               .description("Главный арсенал вооруженных сил РФ. Доступно вооружение всех 10 воинских специальностей.")
               .faction(WeaponFaction.RF)
               .spec(WeaponSpecialization.COMMANDER)
               .level(1)
               .cost(0)
               .parent("center_hub")
               .pos(0, -220)
               .type(WeaponResearchNode.NodeType.SPECIALIZATION_HUB)
               .defaultUnlocked(true)
               .build()
         );
         registerNode(
            WeaponResearchNode.builder("nato_hub")
               .name("АРСЕНАЛ NATO")
               .category("ГЛАВНЫЙ ШТАБ NATO")
               .description("Главный арсенал сил альянса NATO. Доступно вооружение всех 10 воинских специальностей.")
               .faction(WeaponFaction.NATO)
               .spec(WeaponSpecialization.COMMANDER)
               .level(1)
               .cost(0)
               .parent("center_hub")
               .pos(0, -220)
               .type(WeaponResearchNode.NodeType.SPECIALIZATION_HUB)
               .defaultUnlocked(true)
               .build()
         );
         registerRfBranch();
         registerNatoBranch();
         registerAutomaticGunAttachments();
         initialized = true;
      }
   }

   private static void registerRfBranch() {
      registerRfAssault(-4000);
      registerRfMedic(-3200);
      registerRfSniper(-2400);
      registerRfGunner(-1600);
      registerRfEngineer(-800);
      registerRfRecon(800);
      registerRfGrenadier(1600);
      registerRfAntiTank(2400);
      registerRfArtillery(3200);
      registerRfCommander(4000);
   }

   private static void registerRfSharedBranches(String var0, String var1, WeaponSpecialization var2, int var3) {
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_pistol_m1911")
            .name("Кольт M1911")
            .category("ПИСТОЛЕТ")
            .description("Классический армейский пистолет калибра .45 ACP.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 - 160, 80)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:m1911")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "40", "Скорострельность", "300 в/м", "Магазин", "7 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_pistol_p99")
            .name("Walter P99")
            .category("ПИСТОЛЕТ")
            .description("Компактный немецкий полуавтоматический пистолет калибра 9x19 мм.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(5)
            .cost(450)
            .parent("rf_" + var0 + "_pistol_m1911")
            .pos(var3 - 160, 230)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("daffas_arsenal:p99_nohak")
            .stats(createStats("Урон", "28", "Скорострельность", "450 в/м", "Магазин", "15 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_pistol_hk45")
            .name("HK45 Tactical")
            .category("ПИСТОЛЕТ")
            .description("Мощный тактический пистолет калибра .45 ACP с высокой надежностью.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(12)
            .cost(1050)
            .parent("rf_" + var0 + "_pistol_p99")
            .pos(var3 - 160, 380)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("daffas_arsenal:hk45")
            .stats(createStats("Урон", "38", "Скорострельность", "380 в/м", "Магазин", "10 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_pistol_deagle")
            .name("Desert Eagle .50")
            .category("ПИСТОЛЕТ")
            .description("Крупнокалиберный пистолет магнум-класса с огромной убойной силой.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(20)
            .cost(2250)
            .parent("rf_" + var0 + "_pistol_hk45")
            .pos(var3 - 160, 530)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:deagle")
            .stats(createStats("Урон", "65", "Скорострельность", "250 в/м", "Магазин", "7 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_grenade_rgd5")
            .name("Граната РГД-5")
            .category("ГРАНАТА")
            .description("Советская наступательная ручная осколочная граната.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 + 160, 80)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:rgd_5")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "5м", "Задержка", "3.5 сек", "Тип", "Наступательная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_grenade_rgo")
            .name("Граната РГО")
            .category("ГРАНАТА")
            .description("Ручная оборонительная граната с контактным ударным взрывателем.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(8)
            .cost(675)
            .parent("rf_" + var0 + "_grenade_rgd5")
            .pos(var3 + 160, 230)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:rgo")
            .stats(createStats("Радиус", "8м", "Взрыватель", "Ударный", "Тип", "Оборонительная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_grenade_dm51")
            .name("Граната DM51A3")
            .category("ГРАНАТА")
            .description("Универсальная наступательно-оборонительная граната со съемным осколочным чехлом.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(16)
            .cost(1350)
            .parent("rf_" + var0 + "_grenade_rgo")
            .pos(var3 + 160, 380)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:dm51a3")
            .stats(createStats("Радиус", "10м", "Корпус", "Осколочный", "Тип", "Универсальная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_heal_bandages")
            .name("Индивидуальные бинты")
            .category("МЕДИЦИНА")
            .description("Полевые стерильные бинты для быстрой перевязки и остановки кровотечений.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 + 320, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:bandages")
            .defaultUnlocked(true)
            .stats(createStats("Эффект", "Остановка кровотечения", "Время", "3 сек", "Запас", "Пополняемый"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_heal_curative")
            .name("Таблетки Curative")
            .category("МЕДИЦИНА")
            .description("Терапевтические антисептические таблетки для снятия легкого шока.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(10)
            .cost(900)
            .parent("rf_" + var0 + "_heal_bandages")
            .pos(var3 + 320, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:curative_pills")
            .stats(createStats("Эффект", "Снятие шока", "Регенерация", "Средняя", "Время", "5 сек"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_heal_pain")
            .name("Обезболивающее Pain Pills")
            .category("МЕДИЦИНА")
            .description("Сильнодействующий анальгетик для глубокого подавления боли и быстрого восстановления.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(25)
            .cost(2700)
            .parent("rf_" + var0 + "_heal_curative")
            .pos(var3 + 320, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:pain_pills")
            .stats(createStats("Регенерация", "Высокая", "Действие", "Быстрое", "Стойкость", "Максимальная"))
            .build()
      );
   }

   private static void registerRfPrimaryAkChain(String var0, String var1, WeaponSpecialization var2, int var3) {
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_ak74")
            .name("АК-74")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Надежный армейский автомат калибра 5.45x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak74")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "32", "Скорострельность", "600 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_ak74m")
            .name("АК-74М")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Модернизированный автомат с улучшенной кучностью и боковой планкой ласточкин хвост.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(6)
            .cost(1050)
            .parent("rf_" + var0 + "_ak74")
            .pos(var3 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak74m")
            .stats(createStats("Урон", "34", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_ak12")
            .name("АК-12")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Современный российский автомат нового поколения с планками Пикатинни и телескопическим прикладом.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(12)
            .cost(1950)
            .parent("rf_" + var0 + "_ak74m")
            .pos(var3 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak12")
            .stats(createStats("Урон", "36", "Скорострельность", "700 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_ak63e")
            .name("АК-63Е")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Штурмовая винтовка калибра 7.62x39 мм повышенной убойности.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(18)
            .cost(3000)
            .parent("rf_" + var0 + "_ak12")
            .pos(var3 - 320, 530)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak63e")
            .stats(createStats("Урон", "38", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_" + var0 + "_mk47")
            .name("CMMG Mk47 Mutant")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Топовая штурмовая винтовка на платформе AR-15 под калибр 7.62x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(var2)
            .level(24)
            .cost(4800)
            .parent("rf_" + var0 + "_ak63e")
            .pos(var3 - 320, 680)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:mk47")
            .stats(createStats("Урон", "44", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
   }

   private static void registerRfAssault(int var0) {
      String var1 = "rf_head_assault";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("ШТУРМОВИК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Основная штурмовая пехотная единица с широким арсеналом стрелкового оружия.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ASSAULT)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerRfPrimaryAkChain("assault", var1, WeaponSpecialization.ASSAULT, var0);
      registerRfSharedBranches("assault", var1, WeaponSpecialization.ASSAULT, var0);
      registerNode(
         WeaponResearchNode.builder("rf_assault_spec_rgd5")
            .name("РГД-5 (Спец-слот)")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Дополнительный комплект наступательных гранат.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ASSAULT)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:rgd_5")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "5м", "Тип", "Наступательная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_assault_spec_rgo")
            .name("РГО (Спец-слот)")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Дополнительный комплект оборонительных ударных гранат.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ASSAULT)
            .level(8)
            .cost(600)
            .parent("rf_assault_spec_rgd5")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:rgo")
            .stats(createStats("Радиус", "8м", "Тип", "Оборонительная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_assault_spec_pmn1")
            .name("Мина ПМН-1")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Противопехотная фугасная нажимная мина.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ASSAULT)
            .level(15)
            .cost(1500)
            .parent("rf_assault_spec_rgo")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:pmn_1")
            .stats(createStats("Тип", "Противопехотная мина", "Срабатывание", "Нажимное"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_assault_spec_lepestok")
            .name("ПФМ-1 Лепесток")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Кассета малогабаритных противопехотных мин.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ASSAULT)
            .level(22)
            .cost(2400)
            .parent("rf_assault_spec_pmn1")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:lepestok")
            .stats(createStats("Тип", "Дистанционное минирование", "Количество", "8 шт."))
            .build()
      );
   }

   private static void registerRfMedic(int var0) {
      String var1 = "rf_head_medic";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("МЕДИК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Полевая медицинская служба и эвакуация раненых бойцов.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MEDIC)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerRfPrimaryAkChain("medic", var1, WeaponSpecialization.MEDIC, var0);
      registerRfSharedBranches("medic", var1, WeaponSpecialization.MEDIC, var0);
      registerNode(
         WeaponResearchNode.builder("rf_medic_spec_medkit")
            .name("Полевая аптечка АИ")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Индивидуальный набор для восстановления здоровья и перевязки ран.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MEDIC)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medkit")
            .defaultUnlocked(true)
            .stats(createStats("Эффект", "Полное лечение", "Время", "4 сек"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_medic_spec_bag")
            .name("Медицинская сумка фельдшера")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Расширенная полевая сумка для интенсивной терапии раненых.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MEDIC)
            .level(12)
            .cost(1350)
            .parent("rf_medic_spec_medkit")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medkit")
            .stats(createStats("Эффект", "Массовое лечение", "Запас", "Повышенный"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_medic_spec_morphine")
            .name("Морфин (2 шт.)")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Мощный анальгетик для экстренного снятия критического шока.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MEDIC)
            .level(20)
            .cost(2250)
            .parent("rf_medic_spec_bag")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:morphine")
            .stats(createStats("Эффект", "Мгновенное действие", "Запас", "2 ампулы"))
            .build()
      );
   }

   private static void registerRfSniper(int var0) {
      String var1 = "rf_head_sniper";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("СНАЙПЕР")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Высокоточная стрельба на сверхдальние дистанции и ликвидация ключевых целей.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.SNIPER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_sniper_svd")
            .name("СВД (ПСО-1)")
            .category("СНАЙПЕРСКАЯ ВИНТОВКА")
            .description("Легендарная винтовка Драгунова с оптическим прицелом ПСО-1 4x.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.SNIPER)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:dragonuv_svd", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"maxstuff:scope_pso1_ak\"}}}")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "78", "Оптика", "ПСО-1 4x", "Магазин", "10 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_sniper_svdm")
            .name("СВДМ")
            .category("СНАЙПЕРСКАЯ ВИНТОВКА")
            .description("Модернизированная СВДМ с планкой Пикатинни и улучшенным прицелом LPVO 1-6x.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.SNIPER)
            .level(12)
            .cost(2250)
            .parent("rf_sniper_svd")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:dragonuv_svdm", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_lpvo_1_6\"}}}")
            .stats(createStats("Урон", "85", "Оптика", "LPVO 1-6x", "Планка", "Пикатинни"))
            .build()
      );
      registerRfSharedBranches("sniper", var1, WeaponSpecialization.SNIPER, var0);
      registerNode(
         WeaponResearchNode.builder("rf_sniper_spec_bino")
            .name("Тактический бинокль")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Оптический бинокль с угломерной сеткой.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.SNIPER)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:binoculars")
            .sponsorItem(true)
            .stats(createStats("Кратность", "8x-20x", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_sniper_spec_range")
            .name("Лазерный дальномер")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Высокоточный лазерный прибор для замера дистанции и баллистических поправок.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.SNIPER)
            .level(10)
            .cost(0)
            .parent("rf_sniper_spec_bino")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:rangefinder")
            .sponsorItem(true)
            .stats(createStats("Дистанция", "До 2000м", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerRfGunner(int var0) {
      String var1 = "rf_head_gunner";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("ПУЛЕМЕТЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Огневое подавление пехоты и плотный заградительный огонь.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_gunner_rpk74")
            .name("РПК-74")
            .category("РУЧНОЙ ПУЛЕМЕТ")
            .description("Ручной пулемет Калашникова с удлиненным стволом и сошками калибра 5.45x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:rpk_74")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "34", "Скорострельность", "600 в/м", "Магазин", "40 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_gunner_rpk16")
            .name("РПК-16")
            .category("РУЧНОЙ ПУЛЕМЕТ")
            .description("Современный российский пулемет с барабанным магазином высокой емкости.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(10)
            .cost(1800)
            .parent("rf_gunner_rpk74")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:rpk16")
            .stats(createStats("Урон", "36", "Скорострельность", "700 в/м", "Магазин", "95 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_gunner_rpk")
            .name("РПК 7.62")
            .category("РУЧНОЙ ПУЛЕМЕТ")
            .description("Тяжелый ручной пулемет под мощный патрон 7.62x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(20)
            .cost(3750)
            .parent("rf_gunner_rpk16")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:rpk")
            .stats(createStats("Урон", "42", "Скорострельность", "600 в/м", "Магазин", "75 патр."))
            .build()
      );
      registerRfSharedBranches("gunner", var1, WeaponSpecialization.MACHINE_GUNNER, var0);
   }

   private static void registerRfEngineer(int var0) {
      String var1 = "rf_head_engineer";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("ИНЖЕНЕР")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Полевая фортификация, ремонт бронетехники и инженерно-саперные работы.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_aks74u")
            .name("АКС-74У")
            .category("УКОРОЧЕННЫЙ АВТОМАТ")
            .description("Компактный автомат для экипажей боевых машин и десанта.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aks74u")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "30", "Скорострельность", "700 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_ak74ub")
            .name("АКС-74УБ")
            .category("БЕСШУМНЫЙ АВТОМАТ")
            .description("Специальная модификация с интегрированным прибором бесшумной стрельбы.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(10)
            .cost(1350)
            .parent("rf_engineer_aks74u")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aks74ub")
            .stats(createStats("Урон", "32", "Глушитель", "Интегрированный", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_ak63e")
            .name("АК-63Е")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Мощный автомат калибра 7.62x39 мм с повышенной пробиваемостью.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(18)
            .cost(3000)
            .parent("rf_engineer_ak74ub")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak63e")
            .stats(createStats("Урон", "38", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerRfSharedBranches("engineer", var1, WeaponSpecialization.MECHANIC, var0);
      registerNode(
         WeaponResearchNode.builder("rf_engineer_spec_brevno")
            .name("Бревно для самовытаскивания")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Инженерный инвентарь для самовытаскивания застрявшей тяжелой техники.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:brevno")
            .defaultUnlocked(true)
            .stats(createStats("Тип", "Инженерный инвентарь", "Применение", "Эвакуация техники"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_spec_bmd_kustar")
            .name("БМД Кустарная экранировка")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Кустарные противокумулятивные решетки и экраны для усиления бортов БМД.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(10)
            .cost(1500)
            .parent("rf_engineer_spec_brevno")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:bmd_kustar")
            .stats(createStats("Тип", "Модуль брони", "Защита", "Кумулятивная решетка"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_spec_bmd_armor")
            .name("БМД Комплекс ДЗ")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Полевой комплект навесной динамической защиты для тяжелой бронетехники.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(18)
            .cost(3300)
            .parent("rf_engineer_spec_bmd_kustar")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:bmd_armor")
            .stats(createStats("Тип", "Комплекс ДЗ", "Защита", "Тандемы и ПТУР"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_engineer_spec_mask_set")
            .name("Маскировочная сеть")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Табельное маскировочное покрытие для укрытия огневых позиций и техники.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.MECHANIC)
            .level(25)
            .cost(4500)
            .parent("rf_engineer_spec_bmd_armor")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:mask_set")
            .stats(createStats("Тип", "Маскировка", "Эффект", "Скрытие позиций"))
            .build()
      );
   }

   private static void registerRfRecon(int var0) {
      String var1 = "rf_head_recon";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("РАЗВЕДЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Глубинная разведка, фланговые рейды и скрытные диверсионные операции.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_recon_ak74")
            .name("АК-74 (Retro 2x)")
            .category("ШТУРМОВОЙ КОМПЛЕКС")
            .description("Автомат АК-74 с установленным компактным прицелом Retro 2x.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak74", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"maxstuff:retro_2x_ak\"}}}")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "32", "Оптика", "Retro 2x", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_recon_ak74m")
            .name("АК-74М (ELCAN 4x)")
            .category("ШТУРМОВОЙ КОМПЛЕКС")
            .description("Модернизированный автомат с высокоточной оптикой ELCAN Specter 4x.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(10)
            .cost(1800)
            .parent("rf_recon_ak74")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak74m", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_elcan_4x\"}}}")
            .stats(createStats("Урон", "34", "Оптика", "ELCAN 4x", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_recon_mk47")
            .name("CMMG Mk47 Mutant")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Топовая штурмовая винтовка калибра 7.62x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(20)
            .cost(3750)
            .parent("rf_recon_ak74m")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:mk47")
            .stats(createStats("Урон", "44", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerRfSharedBranches("recon", var1, WeaponSpecialization.RECON, var0);
      registerNode(
         WeaponResearchNode.builder("rf_recon_spec_bino")
            .name("Тактический бинокль")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Оптический бинокль с угломерной сеткой.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:binoculars")
            .sponsorItem(true)
            .stats(createStats("Кратность", "8x-20x", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_recon_spec_range")
            .name("Лазерный дальномер")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Высокоточный лазерный прибор для замера дистанции.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.RECON)
            .level(10)
            .cost(0)
            .parent("rf_recon_spec_bino")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:rangefinder")
            .sponsorItem(true)
            .stats(createStats("Дистанция", "До 2000м", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerRfGrenadier(int var0) {
      String var1 = "rf_head_grenadier";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("ГРАНАТОМЕТЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Огневая поддержка отделения гранатометным и осколочно-фугасным вооружением.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerRfPrimaryAkChain("grenadier", var1, WeaponSpecialization.GRENADE_LAUNCHER, var0);
      registerRfSharedBranches("grenadier", var1, WeaponSpecialization.GRENADE_LAUNCHER, var0);
      registerNode(
         WeaponResearchNode.builder("rf_grenadier_spec_m79")
            .name("Гранатомет M79")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Однозарядный пехотный гранатомет калибра 40-мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.RPG)
            .gun("daffas_arsenal:m79")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "40-мм", "Урон", "Фугасный", "Перезарядка", "Однозарядный"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_grenadier_spec_rpg7v")
            .name("РПГ-7В")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Ручной противотанковый гранатомет РПГ-7В с оптическим прицелом ПГО-7В.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(10)
            .cost(0)
            .parent("rf_grenadier_spec_m79")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("tacz:modern_kinetic_gun")
            .sponsorItem(true)
            .stats(createStats("Калибр", "85-мм ПГ-7В", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerRfAntiTank(int var0) {
      String var1 = "rf_head_at";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("АНТИ-ТАНК")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Истребитель бронетехники и тяжелых укрепленных позиций противника.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerRfPrimaryAkChain("at", var1, WeaponSpecialization.ANTI_TANK, var0);
      registerRfSharedBranches("at", var1, WeaponSpecialization.ANTI_TANK, var0);
      registerNode(
         WeaponResearchNode.builder("rf_at_spec_rpg18")
            .name("РПГ-18 Муха")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Одноразовый реактивный противотанковый гранатомет калибра 64-мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:rpg18")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "64-мм", "Пробитие", "300мм", "Тип", "Одноразовый РПГ"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_at_spec_tm62m")
            .name("Мина ТМ-62М")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Тяжелая противотанковая мина с мощным фугасным зарядом.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(8)
            .cost(900)
            .parent("rf_at_spec_rpg18")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:tm_62m")
            .stats(createStats("Тип", "Противотанковая мина", "Взрывчатка", "7.5 кг ТНТ"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_at_spec_rpg29")
            .name("РПГ-29 «Вампир»")
            .category("ПРОТИВОТАНКОВЫЙ РПГ")
            .description("Многоразовый 105-мм гранатомёт с тандемным выстрелом ПГ-29В и термобарическим ТБГ-29В.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(14)
            .cost(3500)
            .parent("rf_at_spec_tm62m")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:rpg29", "{Ammo:\"pg29v\"}")
            .stats(createStats("Калибр", "105 мм", "Пробитие", "750 мм", "Тип", "Многоразовый"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_at_spec_igla")
            .name("9К338 «Игла-С»")
            .category("ПЗРК РФ")
            .description("Переносной зенитный ракетный комплекс: авиация и дроны, тепловая головка самонаведения.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(20)
            .cost(6000)
            .parent("rf_at_spec_rpg29")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:igla_s", "{Ammo:\"igla_missile\"}")
            .stats(createStats("Цели", "Авиация, дроны", "Наведение", "Тепловое", "Дальность", "320 м"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_at_spec_kornet")
            .name("ПТРК Корнет")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Тяжелый противотанковый ракетный комплекс с лазерным наведением.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(26)
            .cost(0)
            .parent("rf_at_spec_igla")
            .pos(var0, 680)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("tacz:modern_kinetic_gun")
            .sponsorItem(true)
            .stats(createStats("Тип", "Управляемый ПТРК", "Пробитие", "1200мм", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerRfArtillery(int var0) {
      String var1 = "rf_head_artillery";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("АРТИЛЕРИСТ")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Носимые минометные комплексы и огневая поддержка с закрытых позиций.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_artillery_aks74u")
            .name("АКС-74У")
            .category("УКОРОЧЕННЫЙ АВТОМАТ")
            .description("Компактный автомат для расчетов орудий и минометов.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aks74u")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "30", "Скорострельность", "700 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_artillery_ak74ub")
            .name("АКС-74УБ")
            .category("БЕСШУМНЫЙ АВТОМАТ")
            .description("Модификация с глушителем для скрытной смены позиций.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(10)
            .cost(1350)
            .parent("rf_artillery_aks74u")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aks74ub")
            .stats(createStats("Урон", "32", "Глушитель", "Интегрированный", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_artillery_ak63e")
            .name("АК-63Е")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Мощный автомат калибра 7.62x39 мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(18)
            .cost(3000)
            .parent("rf_artillery_ak74ub")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:ak63e")
            .stats(createStats("Урон", "38", "Скорострельность", "650 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerRfSharedBranches("artillery", var1, WeaponSpecialization.ARTILLERY, var0);
      registerNode(
         WeaponResearchNode.builder("rf_artillery_spec_2b14")
            .name("Миномет 2Б14 Поднос")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Батальонный носимый миномет калибра 82-мм.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("mts:qmp_s.2b14")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "82-мм", "Дальность", "До 3100м", "Расчет", "1-2 чел."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_artillery_spec_2b11")
            .name("Миномет 2Б11")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Тяжелый 120-мм возимо-носимый миномет повышенного могущества.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(20)
            .cost(3750)
            .parent("rf_artillery_spec_2b14")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("mts:qmp_s.2b14")
            .stats(createStats("Калибр", "120-мм", "Дальность", "До 7100м", "Урон", "Сокрушительный"))
            .build()
      );
   }

   private static void registerRfCommander(int var0) {
      String var1 = "rf_head_commander";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("КОМАНДИР")
            .category("СПЕЦИАЛИЗАЦИЯ РФ")
            .description("Управление боем, вызов артподдержки, координация штурмовых групп.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.COMMANDER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerRfPrimaryAkChain("commander", var1, WeaponSpecialization.COMMANDER, var0);
      registerRfSharedBranches("commander", var1, WeaponSpecialization.COMMANDER, var0);
      registerNode(
         WeaponResearchNode.builder("rf_commander_spec_bino")
            .name("Командирский бинокль")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Штатный командирский бинокль для наблюдения за полем боя.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.COMMANDER)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:binoculars")
            .sponsorItem(true)
            .stats(createStats("Кратность", "8x-20x", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("rf_commander_spec_range")
            .name("Лазерный дальномер")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Лазерный дальномер для точного наведения авиации и артиллерии.")
            .faction(WeaponFaction.RF)
            .spec(WeaponSpecialization.COMMANDER)
            .level(10)
            .cost(0)
            .parent("rf_commander_spec_bino")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:rangefinder")
            .sponsorItem(true)
            .stats(createStats("Дистанция", "До 2000м", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerNatoBranch() {
      short var0 = -4000;
      String var1 = "nato_head_assault";
      registerNode(
         WeaponResearchNode.builder(var1)
            .name("ШТУРМОВИК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Штурмовые винтовки и карабины NATO. Универсальная огневая мощь на ближних и средних дистанциях.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ASSAULT)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoAssaultPrimaryChain("as", var1, WeaponSpecialization.ASSAULT, var0);
      registerNatoSharedBranches("as", var1, WeaponSpecialization.ASSAULT, var0);
      registerNode(
         WeaponResearchNode.builder("nato_as_spec_m67")
            .name("Граната M67")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Штатная наступательная осколочная граната.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ASSAULT)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:m67")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "15 м", "Задержка", "4.0 сек"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_as_spec_l109")
            .name("Граната L109A2")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Британская осколочная граната высокой поражающей способности.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ASSAULT)
            .level(8)
            .cost(800)
            .parent("nato_as_spec_m67")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:l109a2")
            .stats(createStats("Радиус", "20 м", "Осколки", "Высокий урон"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_as_spec_pmn1")
            .name("Мина ПМН-1")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Противопехотная нажимная фугасная мина.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ASSAULT)
            .level(16)
            .cost(2200)
            .parent("nato_as_spec_l109")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("explosives:pmn_1")
            .stats(createStats("Тип", "Нажимная", "Урон", "Тяжелый"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_as_spec_lepestok")
            .name("Мина «Лепесток» (x8)")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Комплект противопехотных мин ПФМ-1 дистанционного минирования.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ASSAULT)
            .level(24)
            .cost(4500)
            .parent("nato_as_spec_pmn1")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item(FLPVLoadoutManager.createItemByName("explosives:pmn_1", 8))
            .stats(createStats("Количество", "8 шт.", "Тип", "Рассеиваемая"))
            .build()
      );
      var0 = -3200;
      String var2 = "nato_head_medic";
      registerNode(
         WeaponResearchNode.builder(var2)
            .name("МЕДИК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Полевой медик отделения. Оказание экстренной помощи, стабилизация раненых и реанимация.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MEDIC)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoAssaultPrimaryChain("med", var2, WeaponSpecialization.MEDIC, var0);
      registerNatoSharedBranches("med", var2, WeaponSpecialization.MEDIC, var0);
      registerNode(
         WeaponResearchNode.builder("nato_med_spec_kit")
            .name("Аптечка первой помощи")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Индивидуальная тактическая аптечка для полного полевого лечения.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MEDIC)
            .level(1)
            .cost(0)
            .parent(var2)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medkit")
            .defaultUnlocked(true)
            .stats(createStats("Лечение", "+70 HP", "Время", "Быстрое"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_med_spec_bag")
            .name("Медицинская сумка")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Расширенная полевая сумка медика для лечения всего отделения.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MEDIC)
            .level(8)
            .cost(1600)
            .parent("nato_med_spec_kit")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medical_bag")
            .stats(createStats("Лечение", "+100 HP", "Вместимость", "14 слотов"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_med_spec_morphine")
            .name("Морфин (2 шт.)")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Автоинжекторы морфина для мгновенного снятия болевого шока (выдаётся 2 шт.).")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MEDIC)
            .level(16)
            .cost(3200)
            .parent("nato_med_spec_bag")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:morphine")
            .stats(createStats("Количество", "2 шт.", "Эффект", "Снятие болевого шока"))
            .build()
      );
      var0 = -2400;
      String var3 = "nato_head_sniper";
      registerNode(
         WeaponResearchNode.builder(var3)
            .name("СНАЙПЕР")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Высокоточные снайперские винтовки и прицельные комплексы дальнего действия.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.SNIPER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_snp_m700")
            .name("Remington M700 (LPVO)")
            .category("СНАЙПЕРСКАЯ ВИНТОВКА")
            .description("Тактическая винтовка калибра .30-06 с оптическим прицелом LPVO 1-6x.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.SNIPER)
            .level(1)
            .cost(0)
            .parent(var3)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:m700", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_lpvo_1_6\"}}}")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "88", "Прицел", "LPVO 1-6x", "Магазин", "5 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_snp_awp")
            .name("AI AWP .338 (LPVO)")
            .category("СНАЙПЕРСКАЯ ВИНТОВКА")
            .description("Высокоточная армейская винтовка Accuracy International под патрон .338 Lapua.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.SNIPER)
            .level(12)
            .cost(4000)
            .parent("nato_snp_m700")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:ai_awp", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_lpvo_1_6\"}}}")
            .stats(createStats("Урон", "125", "Прицел", "LPVO 1-6x", "Пробитие", "100%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_snp_spr15")
            .name("SPR-15 HB (LPVO)")
            .category("ВИНТОВКА ВЫСОКОЙ ТОЧНОСТИ")
            .description("Полуавтоматическая снайперская платформа специального назначения.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.SNIPER)
            .level(24)
            .cost(8500)
            .parent("nato_snp_awp")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:spr15hb", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_lpvo_1_6\"}}}")
            .stats(createStats("Урон", "140", "Прицел", "LPVO 1-6x", "Скорострельность", "Высокая"))
            .build()
      );
      registerNatoSharedBranches("snp", var3, WeaponSpecialization.SNIPER, var0);
      registerNatoBinoRangeChain("snp", var3, WeaponSpecialization.SNIPER, var0);
      var0 = -1600;
      String var4 = "nato_head_mg";
      registerNode(
         WeaponResearchNode.builder(var4)
            .name("ПУЛЕМЕТЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Пулеметы высокой плотности огня и подавления живой силы.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_mg_quatro15")
            .name("Quatro-15 5.56")
            .category("РУЧНОЙ ПУЛЕМЕТ")
            .description("Облегченный ручной пулемет на платформе AR-15 с магазином повышенной емкости.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(1)
            .cost(0)
            .parent(var4)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:quatro15")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "33", "Скорострельность", "750 в/м", "Магазин", "50 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_mg_aug_hbar")
            .name("AUG HBAR")
            .category("РУЧНОЙ ПУЛЕМЕТ")
            .description("Австрийский пулемет компоновки буллпап с утяжеленным стволом и сошками.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(8)
            .cost(2400)
            .parent("nato_mg_quatro15")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aug_hbar")
            .stats(createStats("Урон", "36", "Скорострельность", "700 в/м", "Магазин", "42 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_mg_scar_hamr")
            .name("FN SCAR HAMR")
            .category("ЕДИНЫЙ ПУЛЕМЕТ")
            .description("Модульный пулемет высокой надежности калибра 5.56х45 мм.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(16)
            .cost(5200)
            .parent("nato_mg_aug_hbar")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:scar_hamr")
            .stats(createStats("Урон", "38", "Скорострельность", "650 в/м", "Контроль", "95%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_mg_m249")
            .name("M249 SAW")
            .category("ЕДИНЫЙ ПУЛЕМЕТ")
            .description("Стандартный армейский пулемет ленточного питания на 200 патронов.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MACHINE_GUNNER)
            .level(26)
            .cost(8800)
            .parent("nato_mg_scar_hamr")
            .pos(var0 - 320, 530)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:m249")
            .stats(createStats("Урон", "40", "Скорострельность", "800 в/м", "Короб", "200 патр."))
            .build()
      );
      registerNatoSharedBranches("mg", var4, WeaponSpecialization.MACHINE_GUNNER, var0);
      var0 = -800;
      String var5 = "nato_head_engineer";
      registerNode(
         WeaponResearchNode.builder(var5)
            .name("ИНЖЕНЕР")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Ремонт и навесное оборудование бронетехники, компактные пистолеты-пулеметы.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MECHANIC)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoSmgChain("eng", var5, WeaponSpecialization.MECHANIC, var0);
      registerNatoSharedBranches("eng", var5, WeaponSpecialization.MECHANIC, var0);
      registerNode(
         WeaponResearchNode.builder("nato_eng_spec_brevno")
            .name("Бревно самовытаскивания")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Бревно для преодоления тяжелого бездорожья и самовытаскивания бронетехники.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MECHANIC)
            .level(1)
            .cost(0)
            .parent(var5)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:brevno")
            .defaultUnlocked(true)
            .stats(createStats("Тип", "Навесное", "Проходимость", "+100%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_eng_spec_kustar")
            .name("Кустарная защита БМД")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Полевые решетчатые и навесные экраны от кумулятивных гранат.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MECHANIC)
            .level(6)
            .cost(1200)
            .parent("nato_eng_spec_brevno")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:bmd_kustar")
            .stats(createStats("Защита от РПГ", "+40%", "Прочность", "500 HP"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_eng_spec_armor")
            .name("Броня БМД")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Комплект тяжелого дополнительного бронирования корпуса боевой техники.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MECHANIC)
            .level(14)
            .cost(3500)
            .parent("nato_eng_spec_kustar")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:bmd_armor")
            .stats(createStats("Защита корпуса", "+75%", "Поглощение", "+50%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_eng_spec_mask")
            .name("Маскировочная сеть")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Маскировочное покрытие, снижающее видимость техники на местности.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.MECHANIC)
            .level(25)
            .cost(7000)
            .parent("nato_eng_spec_armor")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:mask_set")
            .stats(createStats("Маскировка", "+80%", "Обнаружение", "-70%"))
            .build()
      );
      var0 = 800;
      String var6 = "nato_head_recon";
      registerNode(
         WeaponResearchNode.builder(var6)
            .name("РАЗВЕДЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Оптические прицельные комплексы Elcan 4x, скрытное наблюдение и целеуказание.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.RECON)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_rec_qbz")
            .name("QBZ-191 (Elcan 4x)")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Штурмовая винтовка с установленным оптическим прицелом Elcan SpecterDR 4x.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.RECON)
            .level(1)
            .cost(0)
            .parent(var6)
            .pos(var0 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:qbz_191", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_elcan_4x\"}}}")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "33", "Прицел", "Elcan 4x", "Скорострельность", "800 в/м"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_rec_g33")
            .name("HK G33 (Elcan 4x)")
            .category("БОЕВОЙ КАРАБИН")
            .description("Немецкий штурмовой карабин калибра 5.56 мм с оптикой Elcan 4x.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.RECON)
            .level(8)
            .cost(2200)
            .parent("nato_rec_qbz")
            .pos(var0 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:hk_g33", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_elcan_4x\"}}}")
            .stats(createStats("Урон", "35", "Прицел", "Elcan 4x", "Точность", "94%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_rec_adar")
            .name("ADAR 2-15 (Elcan 4x)")
            .category("ТОЧНАЯ ВИНТОВКА")
            .description("Полуавтоматический карабин повышенной кучности с оптикой Elcan 4x.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.RECON)
            .level(16)
            .cost(4800)
            .parent("nato_rec_g33")
            .pos(var0 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:adar2", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_elcan_4x\"}}}")
            .stats(createStats("Урон", "44", "Прицел", "Elcan 4x", "Кучность", "98%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_rec_fal")
            .name("FN FAL Tactical (Elcan 4x)")
            .category("БОЕВАЯ ВИНТОВКА 7.62")
            .description("Мощная боевая винтовка калибра 7.62х51 мм с оптикой Elcan 4x.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.RECON)
            .level(25)
            .cost(8000)
            .parent("nato_rec_adar")
            .pos(var0 - 320, 530)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:fn_fal", "{AttachmentSCOPE:{Count:1b,id:\"tacz:attachment\",tag:{AttachmentId:\"tacz:scope_elcan_4x\"}}}")
            .stats(createStats("Урон", "54", "Прицел", "Elcan 4x", "Бронепробитие", "96%"))
            .build()
      );
      registerNatoSharedBranches("rec", var6, WeaponSpecialization.RECON, var0);
      registerNatoBinoRangeChain("rec", var6, WeaponSpecialization.RECON, var0);
      var0 = 1600;
      String var7 = "nato_head_grenadier";
      registerNode(
         WeaponResearchNode.builder(var7)
            .name("ГРАНАТОМЕТЧИК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Подствольные и автономные гранатометы 40 мм, зачистка укреплений.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoAssaultPrimaryChain("gren", var7, WeaponSpecialization.GRENADE_LAUNCHER, var0);
      registerNatoSharedBranches("gren", var7, WeaponSpecialization.GRENADE_LAUNCHER, var0);
      registerNode(
         WeaponResearchNode.builder("nato_gren_spec_m79")
            .name("Гранатомет M79 / M320")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Пехотный гранатомет калибра 40 мм для навесной стрельбы.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(1)
            .cost(0)
            .parent(var7)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:m320")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "40 мм", "Радиус", "12 м", "Урон", "Тяжелый"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_gren_spec_m320")
            .name("Гранатомет M320 Standalone")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Автономный гранатомет M320 с лазерным прицелом.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.GRENADE_LAUNCHER)
            .level(10)
            .cost(0)
            .parent("nato_gren_spec_m79")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:m320")
            .sponsorItem(true)
            .stats(createStats("Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
      var0 = 2400;
      String var8 = "nato_head_antitank";
      registerNode(
         WeaponResearchNode.builder(var8)
            .name("АНТИ-ТАНК")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Тяжелые противотанковые комплексы и реактивные гранатометы NATO.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoAssaultPrimaryChain("at", var8, WeaponSpecialization.ANTI_TANK, var0);
      registerNatoSharedBranches("at", var8, WeaponSpecialization.ANTI_TANK, var0);
      registerNode(
         WeaponResearchNode.builder("nato_at_spec_m72")
            .name("M72 LAW")
            .category("ПРОТИВОТАНКОВЫЙ РПГ")
            .description("Одноразовый легкий противотанковый гранатомет 66 мм.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(1)
            .cost(0)
            .parent(var8)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:m72")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "66 мм", "Бронепробитие", "320 мм", "Урон", "Высокий"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_at_spec_at4")
            .name("M136 AT4")
            .category("ПРОТИВОТАНКОВЫЙ РПГ")
            .description("Тяжелый противотанковый гранатомет 84 мм повышенной пробиваемости.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(8)
            .cost(2200)
            .parent("nato_at_spec_m72")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:at4")
            .stats(createStats("Калибр", "84 мм", "Бронепробитие", "420 мм", "Урон", "450"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_at_spec_javelin")
            .name("FGM-148 Javelin")
            .category("ПТРК ТРЕТЬЕГО ПОКОЛЕНИЯ")
            .description("Переносной ракетный комплекс с атакой в верхнюю полусферу.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(18)
            .cost(5000)
            .parent("nato_at_spec_at4")
            .pos(var0, 380)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:javelin", "{Ammo:\"javelin_missile\"}")
            .stats(createStats("Тип", "Top-Attack", "Цели", "Техника IVF", "Пробитие", "800 мм"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_at_spec_stinger")
            .name("FIM-92 Stinger")
            .category("ПЗРК NATO")
            .description("Переносной зенитно-ракетный комплекс для поражения воздушных целей.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ANTI_TANK)
            .level(26)
            .cost(6000)
            .parent("nato_at_spec_javelin")
            .pos(var0, 530)
            .type(WeaponResearchNode.NodeType.RPG)
            .item("ivf:stinger", "{Ammo:\"stinger_missile\"}")
            .stats(createStats("Цели", "Авиация, дроны", "Наведение", "Тепловое", "Дальность", "320 м"))
            .build()
      );
      var0 = 3200;
      String var9 = "nato_head_artillery";
      registerNode(
         WeaponResearchNode.builder(var9)
            .name("АРТИЛЛЕРИСТ")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Минометы 82 мм, дальнобойные осколочно-фугасные и дымовые мины.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoSmgChain("art", var9, WeaponSpecialization.ARTILLERY, var0);
      registerNatoSharedBranches("art", var9, WeaponSpecialization.ARTILLERY, var0);
      registerNode(
         WeaponResearchNode.builder("nato_art_spec_2b14")
            .name("Миномет 2Б14 «Поднос»")
            .category("АРТИЛЛЕРИЯ")
            .description("Переносной 82-мм батальонный миномет для навесного огня по закрытым позициям.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(1)
            .cost(0)
            .parent(var9)
            .pos(var0, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("mts:qmp_s.2b14")
            .defaultUnlocked(true)
            .stats(createStats("Калибр", "82 мм", "Дальность", "3100 м", "Урон", "Массивный"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_art_spec_2b11")
            .name("Миномет 2Б11 «Сани»")
            .category("ТЯЖЕЛАЯ АРТИЛЛЕРИЯ")
            .description("Тяжелый 120-мм минометный комплекс повышенной разрушительной силы.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.ARTILLERY)
            .level(20)
            .cost(6500)
            .parent("nato_art_spec_2b14")
            .pos(var0, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("mts:qmp_s.2b14")
            .stats(createStats("Калибр", "120 мм", "Дальность", "7100 м", "Урон", "Колоссальный"))
            .build()
      );
      var0 = 4000;
      String var10 = "nato_head_commander";
      registerNode(
         WeaponResearchNode.builder(var10)
            .name("КОМАНДИР")
            .category("СПЕЦИАЛИЗАЦИЯ NATO")
            .description("Командный состав альянса. Управление подразделениями, вызов артподдержки.")
            .faction(WeaponFaction.NATO)
            .spec(WeaponSpecialization.COMMANDER)
            .level(1)
            .cost(0)
            .pos(var0, -60)
            .type(WeaponResearchNode.NodeType.SPECIALIZATION_HEADER)
            .defaultUnlocked(true)
            .build()
      );
      registerNatoAssaultPrimaryChain("cmd", var10, WeaponSpecialization.COMMANDER, var0);
      registerNatoSharedBranches("cmd", var10, WeaponSpecialization.COMMANDER, var0);
      registerNatoBinoRangeChain("cmd", var10, WeaponSpecialization.COMMANDER, var0);
   }

   private static void registerNatoAssaultPrimaryChain(String var0, String var1, WeaponSpecialization var2, int var3) {
      String var4 = "nato_" + var0 + "_qbz";
      String var5 = "nato_" + var0 + "_xm177";
      String var6 = "nato_" + var0 + "_aug_a3";
      String var7 = "nato_" + var0 + "_scar_l";
      String var8 = "nato_" + var0 + "_g36k";
      registerNode(
         WeaponResearchNode.builder(var4)
            .name("QBZ-191")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Современная модульная штурмовая винтовка калибра 5.8х42 мм.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:qbz_191")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "33", "Скорострельность", "800 в/м", "Магазин", "30 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var5)
            .name("XM177 E1")
            .category("ШТУРМОВОЙ КАРАБИН")
            .description("Компактный автоматический карабин с модератором звука.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(7)
            .cost(1500)
            .parent(var4)
            .pos(var3 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:xm177")
            .stats(createStats("Урон", "34", "Скорострельность", "750 в/м", "Эргономика", "94%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var6)
            .name("AUG A3")
            .category("ШТУРМОВАЯ ВИНТОВКА")
            .description("Австрийская модульная винтовка буллпап калибра 5.56х45 NATO.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(14)
            .cost(3200)
            .parent(var5)
            .pos(var3 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aug_a3")
            .stats(createStats("Урон", "36", "Скорострельность", "720 в/м", "Точность", "96%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var7)
            .name("FN SCAR-L")
            .category("БОЕВАЯ ВИНТОВКА")
            .description("Бельгийская штурмовая винтовка для сил специальных операций.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(21)
            .cost(5800)
            .parent(var6)
            .pos(var3 - 320, 530)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:scar_l")
            .stats(createStats("Урон", "38", "Скорострельность", "650 в/м", "Бронепробитие", "90%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var8)
            .name("HK G36K")
            .category("ВИНТОВКА НОВОГО ПОКОЛЕНИЯ")
            .description("Штурмовая винтовка компании Heckler & Koch с высокой кучностью огня.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(30)
            .cost(9500)
            .parent(var7)
            .pos(var3 - 320, 680)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:g36k")
            .stats(createStats("Урон", "42", "Скорострельность", "750 в/м", "Надежность", "100%"))
            .build()
      );
   }

   private static void registerNatoSmgChain(String var0, String var1, WeaponSpecialization var2, int var3) {
      String var4 = "nato_" + var0 + "_mp5sd";
      String var5 = "nato_" + var0 + "_ump45";
      String var6 = "nato_" + var0 + "_aug_para";
      registerNode(
         WeaponResearchNode.builder(var4)
            .name("HK MP5-SD")
            .category("ПИСТОЛЕТ-ПУЛЕМЕТ")
            .description("Пистолет-пулемет со встроенным глушителем для бесшумных операций.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 - 320, 80)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:hk_mp5sd")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "30", "Скорострельность", "800 в/м", "Глушитель", "Встроенный"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var5)
            .name("HK UMP-45")
            .category("ПИСТОЛЕТ-ПУЛЕМЕТ .45")
            .description("Пистолет-пулемет калибра .45 ACP с огромным останавливающим действием.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(8)
            .cost(1800)
            .parent(var4)
            .pos(var3 - 320, 230)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("tacz:ump45")
            .stats(createStats("Урон", "38", "Скорострельность", "600 в/м", "Калибр", ".45 ACP"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var6)
            .name("AUG A3 9mm Para")
            .category("ПИСТОЛЕТ-ПУЛЕМЕТ")
            .description("Компактный буллпап пистолет-пулемет под патрон 9х19 мм Parabellum.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(16)
            .cost(4200)
            .parent(var5)
            .pos(var3 - 320, 380)
            .type(WeaponResearchNode.NodeType.PRIMARY_GUN)
            .gun("maxstuff:aug_a3_para")
            .stats(createStats("Урон", "34", "Скорострельность", "850 в/м", "Контроль", "96%"))
            .build()
      );
   }

   private static void registerNatoBinoRangeChain(String var0, String var1, WeaponSpecialization var2, int var3) {
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_spec_bino")
            .name("Бинокль Steiner")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Тактический оптический бинокль с сеткой дальномера.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:binoculars")
            .sponsorItem(true)
            .stats(createStats("Кратность", "8x-20x", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_spec_range")
            .name("Лазерный дальномер")
            .category("СПЕЦ-ПРЕДМЕТ")
            .description("Лазерный дальномерный комплекс высокой точности.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(15)
            .cost(0)
            .parent("nato_" + var0 + "_spec_bino")
            .pos(var3, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("flpv:rangefinder")
            .sponsorItem(true)
            .stats(createStats("Дистанция", "До 2500м", "Статус", "В разработке", "Разработка", "Поддержите проект!"))
            .build()
      );
   }

   private static void registerNatoSharedBranches(String var0, String var1, WeaponSpecialization var2, int var3) {
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_pistol_p320")
            .name("SIG Sauer P320")
            .category("ПИСТОЛЕТ")
            .description("Штатный модульный пистолет Вооруженных сил США калибра 9х19 мм.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 - 160, 80)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:p320")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "30", "Скорострельность", "380 в/м", "Магазин", "17 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_pistol_m9a4")
            .name("Beretta M9A4")
            .category("ПИСТОЛЕТ")
            .description("Тактическая версия классического армейского пистолета Беретта.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(6)
            .cost(550)
            .parent("nato_" + var0 + "_pistol_p320")
            .pos(var3 - 160, 230)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:m9a4")
            .stats(createStats("Урон", "32", "Скорострельность", "400 в/м", "Магазин", "18 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_pistol_mk23")
            .name("HK MK23")
            .category("ТАКТИЧЕСКИЙ ПИСТОЛЕТ")
            .description("Тяжелый пистолет спецназа под мощный патрон .45 ACP.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(14)
            .cost(1200)
            .parent("nato_" + var0 + "_pistol_m9a4")
            .pos(var3 - 160, 380)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("maxstuff:mk23")
            .stats(createStats("Урон", "42", "Скорострельность", "320 в/м", "Калибр", ".45 ACP"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_pistol_deagle")
            .name("Desert Eagle .50")
            .category("ТЯЖЕЛЫЙ ПИСТОЛЕТ")
            .description("Сверхмощный пистолет магнум-класса калибра .50 Action Express.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(30)
            .cost(3000)
            .parent("nato_" + var0 + "_pistol_mk23")
            .pos(var3 - 160, 530)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:deagle")
            .stats(createStats("Урон", "85", "Скорострельность", "220 в/м", "Останавливающий урон", "100%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_grenade_m67")
            .name("Граната M67")
            .category("ГРАНАТА")
            .description("Стандартная осколочная ручная граната Вооруженных сил США.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 + 160, 80)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:m67")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "15 м", "Задержка", "4.0 сек", "Тип", "Осколочная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_grenade_l109")
            .name("Граната L109A2")
            .category("ГРАНАТА")
            .description("Осколочная наступательная граната британской армии.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(8)
            .cost(750)
            .parent("nato_" + var0 + "_grenade_m67")
            .pos(var3 + 160, 230)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:l109a2")
            .stats(createStats("Радиус", "20 м", "Осколки", "350 шт", "Тип", "Наступательная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_grenade_dm51")
            .name("Граната DM51A3")
            .category("ГРАНАТА")
            .description("Немецкая универсальная граната с осколочной рубашкой.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(18)
            .cost(1800)
            .parent("nato_" + var0 + "_grenade_l109")
            .pos(var3 + 160, 380)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:dm51a2")
            .stats(createStats("Радиус", "25 м", "Поражение", "Высокое", "Тип", "Универсальная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_heal_bandages")
            .name("Бинты первой помощи")
            .category("МЕДИЦИНА")
            .description("Армейский стерильный перевязочный бинт для остановки кровотечений.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var3 + 320, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:bandages")
            .defaultUnlocked(true)
            .stats(createStats("Лечение", "+15 HP", "Кровотечение", "Останавливает"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_heal_curative")
            .name("Лечебные таблетки")
            .category("МЕДИЦИНА")
            .description("Комплексные препараты для ускоренного заживления ран и восстановления сил.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(10)
            .cost(900)
            .parent("nato_" + var0 + "_heal_bandages")
            .pos(var3 + 320, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:curative_pills")
            .stats(createStats("Лечение", "+45 HP", "Регенерация", "Средняя"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder("nato_" + var0 + "_heal_pain")
            .name("Обезболивающие таблетки")
            .category("МЕДИЦИНА")
            .description("Сильнодействующие обезболивающие таблетки для подавления болевого шока.")
            .faction(WeaponFaction.NATO)
            .spec(var2)
            .level(25)
            .cost(2400)
            .parent("nato_" + var0 + "_heal_curative")
            .pos(var3 + 320, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:pain_pills")
            .stats(createStats("Регенерация", "Высокая", "Обезболивание", "Максимальное"))
            .build()
      );
   }

   private static void registerRfPistolBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_pm")
            .name("ПМ (Макаров)")
            .category("ПИСТОЛЕТ")
            .description("Легендарный советский пистолет калибра 9х18 мм.")
            .faction(WeaponFaction.RF)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:m1911")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "26", "Магазин", "8 патр.", "Надежность", "100%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_grach")
            .name("ПЯ «Грач»")
            .category("ПИСТОЛЕТ")
            .description("Армейский пистолет Ярыгина калибра 9х19 мм повышенной мощности.")
            .faction(WeaponFaction.RF)
            .level(5)
            .cost(975)
            .parent(var0 + "_pm")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:cz75")
            .stats(createStats("Урон", "30", "Магазин", "18 патр.", "Пробитие", "Высокое"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_aps")
            .name("АПС Стечкин")
            .category("АВТОМАТИЧЕСКИЙ ПИСТОЛЕТ")
            .description("Автоматический пистолет Стечкина с режимом стрельбы очередями.")
            .faction(WeaponFaction.RF)
            .level(11)
            .cost(2700)
            .parent(var0 + "_grach")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("maxstuff:glock_18c")
            .stats(createStats("Урон", "28", "Скорострельность", "750 в/м", "Магазин", "20 патр."))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_glock")
            .name("Глок-17 Тактический")
            .category("ТАКТИЧЕСКИЙ ПИСТОЛЕТ")
            .description("Модернизированный Glock 17 с облегченным спуском и фонарем.")
            .faction(WeaponFaction.RF)
            .level(16)
            .cost(5250)
            .parent(var0 + "_aps")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:glock_17")
            .stats(createStats("Урон", "32", "Магазин", "17 патр.", "Эргономика", "98%"))
            .build()
      );
   }

   private static void registerNatoPistolBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_m9")
            .name("Beretta M9A3")
            .category("ПИСТОЛЕТ")
            .description("Штатный армейский пистолет калибра 9х19 мм.")
            .faction(WeaponFaction.NATO)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:m9a4")
            .defaultUnlocked(true)
            .stats(createStats("Урон", "30", "Магазин", "17 патр.", "Точность", "88%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_usp")
            .name("HK USP Tactical .45")
            .category("ТАКТИЧЕСКИЙ ПИСТОЛЕТ")
            .description("Пистолет с удлиненным стволом под патрон .45 ACP.")
            .faction(WeaponFaction.NATO)
            .level(5)
            .cost(1125)
            .parent(var0 + "_m9")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("maxstuff:mk23")
            .stats(createStats("Урон", "40", "Калибр", ".45 ACP", "Точность", "92%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_m17")
            .name("SIG Sauer M17")
            .category("МОДУЛЬНЫЙ ПИСТОЛЕТ")
            .description("Штатный модульный пистолет Вооруженных сил США.")
            .faction(WeaponFaction.NATO)
            .level(11)
            .cost(2850)
            .parent(var0 + "_usp")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("maxstuff:m17")
            .stats(createStats("Урон", "32", "Магазин", "17 патр.", "Эргономика", "96%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_deagle")
            .name("Desert Eagle .50")
            .category("ТЯЖЕЛЫЙ ПИСТОЛЕТ")
            .description("Сверхмощный крупнокалиберный пистолет калибра .50 Action Express.")
            .faction(WeaponFaction.NATO)
            .level(17)
            .cost(5850)
            .parent(var0 + "_m17")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.PISTOL)
            .gun("tacz:deagle")
            .stats(createStats("Урон", "85", "Калибр", ".50 AE", "Останавливающее действие", "100%"))
            .build()
      );
   }

   private static void registerRfGrenadeBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_rgd5")
            .name("РГД-5")
            .category("ГРАНАТА")
            .description("Советская наступательная осколочная граната дистанционного действия.")
            .faction(WeaponFaction.RF)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:rgd_5")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "15 м", "Задержка", "3.5 сек", "Тип", "Наступательная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_f1")
            .name("Ф-1 «Лимонка»")
            .category("ГРАНАТА")
            .description("Оборонительная граната с тяжелым чугунным корпусом и радиусом поражения 30м.")
            .faction(WeaponFaction.RF)
            .level(4)
            .cost(750)
            .parent(var0 + "_rgd5")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:f_1")
            .stats(createStats("Радиус", "30 м", "Осколки", "300 шт", "Тип", "Оборонительная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_rdg2")
            .name("РДГ-2 Дымовая")
            .category("ДЫМОВАЯ ЗАВЕСА")
            .description("Дымовая граната мгновенной постановки густой белой маскирующей завесы.")
            .faction(WeaponFaction.RF)
            .level(8)
            .cost(1425)
            .parent(var0 + "_f1")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("lrtactical:throwable", "{ThrowableId:\"lrtactical:smoke_grenade\"}")
            .stats(createStats("Длительность", "45 сек", "Радиус дыма", "12 м"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_zarya")
            .name("Заря-2 Светошумовая")
            .category("ТАКТИЧЕСКАЯ ГРАНАТА")
            .description("Светозвуковая граната для ослепления и оглушения противника при штурме.")
            .faction(WeaponFaction.RF)
            .level(14)
            .cost(3300)
            .parent(var0 + "_rdg2")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .stats(createStats("Ослепление", "8 сек", "Оглушение", "12 сек"))
            .build()
      );
   }

   private static void registerNatoGrenadeBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_m67")
            .name("Граната M67")
            .category("ГРАНАТА")
            .description("Стандартная осколочная ручная граната Вооруженных сил США.")
            .faction(WeaponFaction.NATO)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:m67")
            .defaultUnlocked(true)
            .stats(createStats("Радиус", "15 м", "Задержка", "4.0 сек", "Тип", "Осколочная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_mk2")
            .name("Граната Mk2")
            .category("ГРАНАТА")
            .description("Оборонительная осколочная граната тяжелого действия.")
            .faction(WeaponFaction.NATO)
            .level(4)
            .cost(825)
            .parent(var0 + "_m67")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("explosives:m67")
            .stats(createStats("Радиус", "25 м", "Тип", "Оборонительная"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_m18")
            .name("M18 Smoke Дым")
            .category("ДЫМОВАЯ ГРАНАТА")
            .description("Штатная дымовая граната Армии США для скрытия маневров.")
            .faction(WeaponFaction.NATO)
            .level(8)
            .cost(1470)
            .parent(var0 + "_mk2")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .item("lrtactical:throwable", "{ThrowableId:\"lrtactical:smoke_grenade\"}")
            .stats(createStats("Длительность", "50 сек", "Радиус дыма", "14 м"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_m84")
            .name("Flashbang M84")
            .category("СВЕТОШУМОВАЯ ГРАНАТА")
            .description("Светошумовая тактическая граната спецподразделений NATO.")
            .faction(WeaponFaction.NATO)
            .level(14)
            .cost(3450)
            .parent(var0 + "_m18")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.GRENADE)
            .stats(createStats("Вспышка", "2 млн кд", "Ослепление", "10 сек"))
            .build()
      );
   }

   private static void registerRfHealBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_bandage")
            .name("Бинт ИПП")
            .category("МЕДИЦИНА")
            .description("Индивидуальный перевязочный пакет для быстрой остановки легких кровотечений.")
            .faction(WeaponFaction.RF)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("firstaid:bandage")
            .defaultUnlocked(true)
            .stats(createStats("Лечение", "+15 HP", "Остановка кровотечения", "Легкое"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_tourniquet")
            .name("Жгут Эсмарха")
            .category("МЕДИЦИНА")
            .description("Резиновый кровоостанавливающий жгут для спасения конечностей при артериальных кровотечениях.")
            .faction(WeaponFaction.RF)
            .level(4)
            .cost(675)
            .parent(var0 + "_bandage")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:bandages")
            .stats(createStats("Критическое кровотечение", "Останавливает мгновенно"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_ai4")
            .name("Аптечка АИ-4")
            .category("МЕДИЦИНА")
            .description("Индивидуальная армейская аптечка с обезболивающими и противошоковыми препаратами.")
            .faction(WeaponFaction.RF)
            .level(9)
            .cost(1800)
            .parent(var0 + "_tourniquet")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medkit")
            .stats(createStats("Лечение", "+60 HP", "Снятие контузии", "Есть"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_promedol")
            .name("Промедол (Шприц-тюбик)")
            .category("МЕДИЦИНА")
            .description("Мощный обезболивающий препарат для мгновенного снятия болевого шока и регенерации.")
            .faction(WeaponFaction.RF)
            .level(15)
            .cost(4200)
            .parent(var0 + "_ai4")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:curative_pills")
            .stats(createStats("Регенерация", "+8 HP/сек (15с)", "Болевой шок", "Иммунитет"))
            .build()
      );
   }

   private static void registerNatoHealBranch(String var0, String var1, int var2) {
      registerNode(
         WeaponResearchNode.builder(var0 + "_bandage")
            .name("Field Dressing Bandage")
            .category("МЕДИЦИНА")
            .description("Армейский стерильный перевязочный бинт первой помощи.")
            .faction(WeaponFaction.NATO)
            .level(1)
            .cost(0)
            .parent(var1)
            .pos(var2, 80)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("firstaid:bandage")
            .defaultUnlocked(true)
            .stats(createStats("Лечение", "+15 HP", "Время наложения", "Быстрое"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_tourniquet")
            .name("Турникет CAT Gen 7")
            .category("МЕДИЦИНА")
            .description("Современный тактический жгут для одноручного наложения при ранениях.")
            .faction(WeaponFaction.NATO)
            .level(4)
            .cost(720)
            .parent(var0 + "_bandage")
            .pos(var2, 230)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:bandages")
            .stats(createStats("Остановка артериального кровотечения", "100%"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_ifak")
            .name("Аптечка IFAK II")
            .category("МЕДИЦИНА")
            .description("Индивидуальная тактическая аптечка бойца NATO с гемостатической марлей QuikClot.")
            .faction(WeaponFaction.NATO)
            .level(9)
            .cost(1950)
            .parent(var0 + "_tourniquet")
            .pos(var2, 380)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:medkit")
            .stats(createStats("Лечение", "+65 HP", "Стабилизация", "Мгновенно"))
            .build()
      );
      registerNode(
         WeaponResearchNode.builder(var0 + "_morphine")
            .name("Morphine Auto-Injector")
            .category("МЕДИЦИНА")
            .description("Автоинжектор морфина для экстренного подавления болевого шока и восстановления выносливости.")
            .faction(WeaponFaction.NATO)
            .level(15)
            .cost(4350)
            .parent(var0 + "_ifak")
            .pos(var2, 530)
            .type(WeaponResearchNode.NodeType.EQUIPMENT)
            .item("marbledsfirstaid:curative_pills")
            .stats(createStats("Регенерация", "+10 HP/сек (12с)", "Выносливость", "+100%"))
            .build()
      );
   }

   private static void registerNode(WeaponResearchNode var0) {
      NODES.put(var0.id(), var0);
      if (var0.parentNodeId() != null) {
         CHILDREN_MAP.computeIfAbsent(var0.parentNodeId(), var0x -> new ArrayList<>()).add(var0.id());
      }
   }

   public static Map<String, WeaponResearchNode> getAllNodes() {
      ensureInitialized();
      return Collections.unmodifiableMap(NODES);
   }

   public static List<WeaponResearchNode> getNodesByFaction(WeaponFaction var0) {
      ensureInitialized();
      ArrayList var1 = new ArrayList();

      for (WeaponResearchNode var3 : NODES.values()) {
         if (var3.nodeType() != WeaponResearchNode.NodeType.ATTACHMENT
            && (var0 == null || var0 == WeaponFaction.ALL || var3.faction() == var0 || var3.faction() == WeaponFaction.ALL)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static List<WeaponResearchNode> getAllNodesByFaction(WeaponFaction var0) {
      ensureInitialized();
      if (var0 != null && var0 != WeaponFaction.ALL) {
         ArrayList var1 = new ArrayList();

         for (WeaponResearchNode var3 : NODES.values()) {
            if (var3.faction() == var0 || var3.faction() == WeaponFaction.ALL) {
               var1.add(var3);
            }
         }

         return var1;
      } else {
         return new ArrayList<>(NODES.values());
      }
   }

   public static List<WeaponResearchNode> getNodesByFactionAndSpec(WeaponFaction var0, WeaponSpecialization var1) {
      ensureInitialized();
      ArrayList var2 = new ArrayList();

      for (WeaponResearchNode var4 : NODES.values()) {
         if (var4.nodeType() != WeaponResearchNode.NodeType.ATTACHMENT) {
            boolean var5 = var0 == null || var0 == WeaponFaction.ALL || var4.faction() == var0 || var4.faction() == WeaponFaction.ALL;
            boolean var6 = var1 == null || var4.specialization() == var1;
            if (var5 && var6) {
               var2.add(var4);
            }
         }
      }

      return var2;
   }

   public static Set<String> getDefaultUnlockedNodeIds() {
      ensureInitialized();
      LinkedHashSet var0 = new LinkedHashSet();
      var0.add("center_hub");
      var0.add("rf_hub");
      var0.add("nato_hub");
      var0.add("start");

      for (WeaponResearchNode var2 : NODES.values()) {
         if (var2.isDefaultUnlocked() || var2.costDollars() == 0 && var2.requiredLevel() <= 1) {
            var0.add(var2.id());
         }
      }

      return var0;
   }

   public static WeaponResearchNode getNode(String var0) {
      ensureInitialized();
      return NODES.get(var0);
   }

   public static List<String> getChildrenOf(String var0) {
      ensureInitialized();
      return CHILDREN_MAP.getOrDefault(var0, Collections.emptyList());
   }

   public static List<WeaponResearchNode> getAttachmentsForGun(String var0) {
      ensureInitialized();
      ArrayList<WeaponResearchNode> var1 = new ArrayList<>();
      List<String> var2 = CHILDREN_MAP.get(var0);
      if (var2 != null) {
         for (String var4 : var2) {
            WeaponResearchNode var5 = NODES.get(var4);
            if (var5 != null && var5.nodeType() == WeaponResearchNode.NodeType.ATTACHMENT) {
               var1.add(var5);
            }
         }
      }

      return var1;
   }

   public static FLPVWeaponTechRegistry.AttachmentDirection getAttachmentDirection(WeaponResearchNode var0) {
      String var1 = var0.categoryName() != null ? var0.categoryName().toUpperCase(Locale.ROOT) : "";
      String var2 = var0.attachmentId() != null ? var0.attachmentId().toLowerCase(Locale.ROOT) : "";
      if (var1.contains("ПРИЦЕЛ") || var1.contains("ОПТИКА") || var1.contains("КОЛЛИМАТОР") || var2.contains("sight") || var2.contains("scope")) {
         return FLPVWeaponTechRegistry.AttachmentDirection.TOP;
      } else if (var1.contains("МАГАЗИН") || var2.contains("mag")) {
         return FLPVWeaponTechRegistry.AttachmentDirection.BOTTOM;
      } else {
         return !var1.contains("ДУЛО")
               && !var1.contains("ГЛУШИТЕЛЬ")
               && !var1.contains("ДТК")
               && !var1.contains("ПЛАМЕГАСИТЕЛЬ")
               && !var2.contains("muzzle")
               && !var2.contains("silencer")
            ? FLPVWeaponTechRegistry.AttachmentDirection.LEFT
            : FLPVWeaponTechRegistry.AttachmentDirection.RIGHT;
      }
   }

   private static void registerAutomaticGunAttachments() {
      ArrayList<WeaponResearchNode> var0 = new ArrayList<>();

      for (WeaponResearchNode var2 : NODES.values()) {
         if (var2.nodeType() == WeaponResearchNode.NodeType.PRIMARY_GUN
            || var2.nodeType() == WeaponResearchNode.NodeType.PISTOL
            || var2.nodeType() == WeaponResearchNode.NodeType.SHOTGUN
            || var2.itemResId() != null && var2.itemResId().startsWith("gun:")) {
            var0.add(var2);
         }
      }

      for (WeaponResearchNode var13 : var0) {
         String var3 = var13.id();
         WeaponFaction var4 = var13.faction();
         WeaponSpecialization var5 = var13.specialization();
         int var6 = Math.max(1, var13.requiredLevel());
         int var7 = Math.max(200, var13.costDollars());
         String var8 = "att_" + var3 + "_sight";
         if (!NODES.containsKey(var8) && !hasAttachmentCategory(var3, "Прицел", "Коллиматор", "Оптика")) {
            boolean var9 = var4 == WeaponFaction.RF;
            registerNode(
               WeaponResearchNode.builder(var8)
                  .name(var9 ? "Коллиматор ОКП-7" : "Коллиматор EXP3")
                  .category("ОБВЕС: ПРИЦЕЛ")
                  .description("Тактический прицел для быстрого наведения и улучшения эргономики.")
                  .faction(var4)
                  .spec(var5)
                  .level(Math.max(2, var6 + 1))
                  .cost(Math.max(200, var7 / 3))
                  .parent(var3)
                  .pos(0, 0)
                  .type(WeaponResearchNode.NodeType.ATTACHMENT)
                  .attachment(var9 ? "tacz:sight_okp7" : "tacz:sight_exp3")
                  .stats(createStats("Тип", "Коллиматор", "Кратность", var9 ? "1.5x" : "1.25x", "Эргономика", "+15%"))
                  .build()
            );
         }

         String var14 = "att_" + var3 + "_mag";
         if (!NODES.containsKey(var14) && !hasAttachmentCategory(var3, "Магазин")) {
            registerNode(
               WeaponResearchNode.builder(var14)
                  .name("Увеличенный магазин")
                  .category("ОБВЕС: МАГАЗИН")
                  .description("Магазин повышенной емкости для непрерывного подавления целей.")
                  .faction(var4)
                  .spec(var5)
                  .level(Math.max(3, var6 + 2))
                  .cost(Math.max(250, (int)(var7 * 0.35F)))
                  .parent(var3)
                  .pos(0, 0)
                  .type(WeaponResearchNode.NodeType.ATTACHMENT)
                  .attachment("tacz:extended_mag_1")
                  .stats(createStats("Тип", "Магазин", "Емкость", "+10 патр.", "Перезарядка", "+5%"))
                  .build()
            );
         }

         String var10 = "att_" + var3 + "_silencer";
         if (!NODES.containsKey(var10) && !hasAttachmentCategory(var3, "Глушитель", "ДТК", "Пламегаситель")) {
            boolean var11 = var4 == WeaponFaction.RF;
            registerNode(
               WeaponResearchNode.builder(var10)
                  .name(var11 ? "Глушитель ТАКТ-Урсус" : "Глушитель Phantom-S1")
                  .category("ОБВЕС: ДУЛО")
                  .description("Быстросъемный тактический глушитель для бесшумных боевых операций.")
                  .faction(var4)
                  .spec(var5)
                  .level(Math.max(4, var6 + 3))
                  .cost(Math.max(350, (int)(var7 * 0.45F)))
                  .parent(var3)
                  .pos(0, 0)
                  .type(WeaponResearchNode.NodeType.ATTACHMENT)
                  .attachment(var11 ? "tacz:muzzle_silencer_ursus" : "tacz:muzzle_silencer_phantom_s1")
                  .stats(createStats("Тип", "Глушитель", "Скрытность", "+60%", "Отдача", "-15%"))
                  .build()
            );
         }

         String var15 = "att_" + var3 + "_tactical";
         if (!NODES.containsKey(var15) && !hasAttachmentCategory(var3, "Рукоятка", "ЛЦУ", "Фонарь")) {
            registerNode(
               WeaponResearchNode.builder(var15)
                  .name("Рукоятка / ЛЦУ PEQ-15")
                  .category("ОБВЕС: ТАКТИКА")
                  .description("Подствольный тактический блок для стабилизации огня и целеуказания.")
                  .faction(var4)
                  .spec(var5)
                  .level(Math.max(3, var6 + 2))
                  .cost(Math.max(300, (int)(var7 * 0.4F)))
                  .parent(var3)
                  .pos(0, 0)
                  .type(WeaponResearchNode.NodeType.ATTACHMENT)
                  .attachment("tacz:grip_vertical_military")
                  .stats(createStats("Тип", "Тактический модуль", "Контроль", "+25%", "Скорость прицеливания", "+20%"))
                  .build()
            );
         }
      }
   }

   private static boolean hasAttachmentCategory(String var0, String... var1) {
      List<String> var2 = CHILDREN_MAP.get(var0);
      if (var2 == null) {
         return false;
      } else {
         for (String var4 : var2) {
            WeaponResearchNode var5 = NODES.get(var4);
            if (var5 != null && var5.nodeType() == WeaponResearchNode.NodeType.ATTACHMENT) {
               for (String var9 : var1) {
                  if (var5.displayName().contains(var9) || var5.categoryName().contains(var9)) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private static Map<String, String> createStats(String... var0) {
      LinkedHashMap var1 = new LinkedHashMap();

      for (byte var2 = 0; var2 < var0.length - 1; var2 += 2) {
         var1.put(var0[var2], var0[var2 + 1]);
      }

      return var1;
   }

   public static enum AttachmentDirection {
      TOP("ВЕРХ: ПРИЦЕЛЫ / ОПТИКА"),
      BOTTOM("НИЗ: МАГАЗИНЫ"),
      RIGHT("ПРАВО: ДУЛЬНЫЕ НАСАДКИ"),
      LEFT("ЛЕВО: ТАКТИЧЕСКИЕ БЛОКИ / РУКОЯТКИ");

      private final String title;

      private AttachmentDirection(String var3) {
         this.title = var3;
      }

      public String getTitle() {
         return this.title;
      }
   }
}
