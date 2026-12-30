package com.flpv.server;

import com.flpv.FLPV;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;

public final class FLPVFpCommands {
   public static final String[] MIRRORS = new String[]{
      "wipe",
      "general",
      "crate",
      "supplier",
      "grid",
      "fpschem",
      "lumberzone",
      "oilzone",
      "minezone",
      "dummyzavod",
      "unitmoney",
      "unitfund",
      "orgfund",
      "factionmoney",
      "factionmat",
      "givemat",
      "takemat",
      "setmat",
      "givecoins",
      "givevoucher",
      "keepgun",
      "media",
      "coins",
      "givedollars",
      "pay",
      "paymat",
      "donatemat",
      "donatemoney",
      "myid",
      "adminpanel",
      "report",
      "ticket",
      "podpis",
      "otchet",
      "reportbook",
      "tps",
      "mspt",
      "screenshot",
      "dummysklad",
      "factoryzone",
      "hangarzone",
      "dummymine",
      "dummymachine",
      "dummyhelper",
      "rain",
      "ugonka"
   };
   private static final List<FLPVFpCommands.Section> SECTIONS = List.of(
      new FLPVFpCommands.Section("economy", "Деньги и трофеи"),
      new FLPVFpCommands.Section("people", "Стороны, звания, опыт"),
      new FLPVFpCommands.Section("staff", "Подразделения, генералы, командиры"),
      new FLPVFpCommands.Section("areas", "Территории: база, КПП, непроходимая зона"),
      new FLPVFpCommands.Section("bases", "Базы и места рождения"),
      new FLPVFpCommands.Section("points", "Точки и захват квадрата"),
      new FLPVFpCommands.Section("map", "Карта КПК и метки"),
      new FLPVFpCommands.Section("hangar", "Ангар техники (стенды, зал за картой)"),
      new FLPVFpCommands.Section("research", "Прокачка фракций, классы техники, донат-статусы"),
      new FLPVFpCommands.Section("kpz", "КПЗ и наручники (камеры, выходы)"),
      new FLPVFpCommands.Section("pvp", "PvP battle (колесо ставок)"),
      new FLPVFpCommands.Section("supply", "Ящики, поставки, сетка"),
      new FLPVFpCommands.Section("factory", "Завод, шахта, станки, руды, промзона"),
      new FLPVFpCommands.Section("build", "Постройки и схемы"),
      new FLPVFpCommands.Section("match", "Вайп (сезон) и возрождение"),
      new FLPVFpCommands.Section("service", "Сервис, NPC и отладка"),
      new FLPVFpCommands.Section("orgs", "ЧВК, ССО и контракты"),
      new FLPVFpCommands.Section("ugon", "Угонки: машины под отмычку"),
      new FLPVFpCommands.Section("players", "Команды игроков"),
      new FLPVFpCommands.Section("moderation", "Модерация: варны, баны, муты, AFK, перезапуск"),
      new FLPVFpCommands.Section("convoy", "Конвои НАТО и РФ (раунд 90)"),
      new FLPVFpCommands.Section("weed", "Подработка: чёрный торговец, ферма, даркнет (раунд 95)"),
      new FLPVFpCommands.Section("range", "Тир и оружейник: тестовое оружие без урона (раунд 101)"),
      new FLPVFpCommands.Section("exam", "Лицензиар: экзамены на лицензии и полоса препятствий (раунд 135)"),
      new FLPVFpCommands.Section("housing", "Жилые зоны: управляющий, аренда квартир, магазин (раунд 139)")
   );
   private static final List<FLPVFpCommands.Entry> ENTRIES = new ArrayList<>();
   public static final List<String> PRUNED = List.of(
      "ap",
      "ticket",
      "reportbook",
      "paymat",
      "pay dollars",
      "pay money",
      "pay materials",
      "pay mat",
      "coins give",
      "fp coins",
      "machine place",
      "machine create",
      "machine add",
      "machine set",
      "fp machine",
      "fp factory machine",
      "fp factory area",
      "fp hangar zone",
      "fp garage zone",
      "fp dummy helper",
      "fp helper spawn",
      "fp dummyhelper",
      "fp dummy verb",
      "fp dummyverb",
      "fp warehouse spawn",
      "fp mine spawn",
      "fp unit commander",
      "fp newbonus status",
      "fp tent spawn",
      "fp delete"
   );
   private static final Set<String> STOP = Set.of(
      "как",
      "что",
      "где",
      "мне",
      "надо",
      "нужно",
      "можно",
      "чтобы",
      "это",
      "для",
      "про",
      "или",
      "и",
      "в",
      "на",
      "по",
      "с",
      "к",
      "а",
      "ли",
      "хочу",
      "сделать",
      "команда",
      "команду",
      "какая",
      "какую"
   );
   private static final String[][] SYNONYMS = new String[][]{
      {"спавн", "созда", "постав", "добав", "выдат", "получ", "разме", "spawn", "create", "add", "give"},
      {"удал", "убра", "снест", "remove", "delete", "clear", "очист"},
      {"нпс", "npc", "dummy", "терминал", "вербовщик", "персонаж", "торговц"},
      {"деньги", "доллар", "money", "баланс", "казн"},
      {"трофей", "mat"},
      {"монет", "коин", "coin", "донат", "fp"},
      {"сторон", "команд", "фракц", "team", "red", "blue", "краcн", "синий", "красн"},
      {"званi", "звани", "ранг", "rank", "повыш", "level", "опыт"},
      {"генерал", "лидер", "leader", "general", "командир", "commander"},
      {"ангар", "hangar", "гараж", "техник", "машин"},
      {"прокач", "изуч", "research", "открыть оружие", "класс", "тяжел", "авиац", "танк", "донат", "sso", "ссо", "чвк", "pmc"},
      {"кпз", "kpz", "наручник", "арест", "тюрьм", "камер"},
      {"квадрат", "захват", "точк", "point", "zone", "карт"},
      {"вайп", "wipe", "сезон", "сброс"},
      {"ящик", "crate", "поставк", "снабж", "supply", "supplier", "поставщик"},
      {"завод", "factory", "станок", "machine", "шахт", "mine", "руд", "ore"},
      {"склад", "sklad", "warehouse", "кладовщик", "dummysklad"},
      {"угон", "ugon", "отмычк", "lockpick", "взлом"},
      {"трав", "шишк", "нарк", "weed", "даркнет", "закладк", "торговец", "горшок"},
      {"помощ", "справк", "help", "команд"}
   };

   private static void e(String var0, String var1, String var2) {
      String[] var3 = var1.trim().split(" ");
      if (var3.length > 1 && var3[0].equals("/fp") && Arrays.asList(MIRRORS).contains(var3[1])) {
         var1 = "/" + var1.trim().substring(4);
      }

      if (!prunedUsage(var1)) {
         ENTRIES.add(new FLPVFpCommands.Entry(var0, var1, var2));
      }
   }

   private static boolean prunedUsage(String var0) {
      ArrayList var1 = new ArrayList();

      for (String var5 : var0.trim().split(" ")) {
         if (!var5.isEmpty()) {
            if (var5.startsWith("<") || var5.startsWith("[")) {
               break;
            }

            var1.add(var5.startsWith("/") ? var5.substring(1) : var5);
         }
      }

      for (String var8 : PRUNED) {
         String[] var9 = var8.split(" ");
         if (var9.length <= var1.size()) {
            boolean var10 = true;

            for (int var6 = 0; var6 < var9.length && var10; var6++) {
               var10 = ((String)var1.get(var6)).equals(var9[var6]);
            }

            if (var10) {
               return true;
            }
         }
      }

      return false;
   }

   static int prune(CommandDispatcher<CommandSourceStack> var0) {
      int var1 = 0;
      RootCommandNode<CommandSourceStack> var2 = var0.getRoot();
      CommandNode<CommandSourceStack> var3 = var2.getChild("fp");
      if (var3 != null) {
         for (String var7 : MIRRORS) {
            if (var2.getChild(var7) != null && var3.getChild(var7) != null && removeChild(var3, var7)) {
               var1++;
            }
         }
      }

      for (String var12 : PRUNED) {
         String[] var13 = var12.split(" ");
         ArrayList<CommandNode<CommandSourceStack>> var14 = new ArrayList<>();
         CommandNode<CommandSourceStack> var8 = var2;
         var14.add(var2);

         for (int var9 = 0; var9 < var13.length - 1 && var8 != null; var9++) {
            var8 = var8.getChild(var13[var9]);
            var14.add(var8);
         }

         if (var8 != null && var8.getChild(var13[var13.length - 1]) != null && removeChild(var8, var13[var13.length - 1])) {
            var1++;

            for (int var15 = var14.size() - 1; var15 > 0; var15--) {
               CommandNode<CommandSourceStack> var10 = var14.get(var15);
               if (var10 == null || !var10.getChildren().isEmpty() || var10.getCommand() != null) {
                  break;
               }

               removeChild(var14.get(var15 - 1), var10.getName());
            }
         }
      }

      return var1;
   }

   private static boolean removeChild(CommandNode<CommandSourceStack> var0, String var1) {
      boolean var2 = false;

      for (String var6 : new String[]{"children", "literals", "arguments"}) {
         try {
            Field var7 = CommandNode.class.getDeclaredField(var6);
            var7.setAccessible(true);
            var2 |= ((Map)var7.get(var0)).remove(var1) != null;
         } catch (ReflectiveOperationException var8) {
            FLPV.LOGGER.warn("Commands: cannot cut /{}: {}", var1, var8.toString());
         }
      }

      return var2;
   }

   private FLPVFpCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      RootCommandNode var1 = var0.getRoot();
      CommandNode var2 = var1.getChild("fp");
      LiteralArgumentBuilder var3 = (LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2));
      var3.then(
         ((LiteralArgumentBuilder)Commands.literal("help").executes(var0x -> overview((CommandSourceStack)var0x.getSource())))
            .then(
               Commands.argument("topic", StringArgumentType.greedyString())
                  .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(SECTIONS.stream().map(FLPVFpCommands.Section::id), var1x))
                  .executes(var0x -> topic((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "topic")))
            )
      );
      var0.register(var3);
      int var4 = prune(var0);
      FLPV.LOGGER.info("Commands: {} duplicate command paths removed", var4);
   }

   private static ArgumentBuilder<CommandSourceStack, ?> copy(CommandNode<CommandSourceStack> var0) {
      ArgumentBuilder var1 = var0.createBuilder();

      for (CommandNode var3 : var0.getChildren()) {
         var1.then(copy(var3));
      }

      return var1;
   }

   private static MutableComponent clickable(String var0, String var1, String var2) {
      return Component.literal(var0)
         .withStyle(
            var2x -> var2x.withClickEvent(new ClickEvent(Action.SUGGEST_COMMAND, var1))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(var2)))
         );
   }

   private static int count(FLPVFpCommands.Section var0) {
      int var1 = 0;

      for (FLPVFpCommands.Entry var3 : ENTRIES) {
         if (var3.section.equals(var0.id) && !var3.alias()) {
            var1++;
         }
      }

      return var1;
   }

   private static int overview(CommandSourceStack var0) {
      var0.sendSuccess(() -> Component.literal("§6=== FrontPunch: все команды через /fp ==="), false);

      for (FLPVFpCommands.Section var2 : SECTIONS) {
         int var3 = count(var2);
         var0.sendSuccess(() -> clickable("§e/fp help " + var2.id + " §7— " + var2.title + " (" + var3 + ")", "/fp help " + var2.id, "Показать раздел"), false);
      }

      var0.sendSuccess(
         () -> Component.literal(
            "§7/fp help <слово> — поиск по командам, например §e/fp help wipe§7. Старые команды без /fp (например §e/wipe§7) тоже работают."
         ),
         false
      );
      var0.sendSuccess(
         () -> Component.literal("§7Карта, квадраты и точки: §e/fp help map§7 и §e/fp help points§7. Старое §e/kpkmap ...§7 переехало в §e/fp map ...§7."),
         false
      );
      return 1;
   }

   private static int topic(CommandSourceStack var0, String var1) {
      String var2 = var1.trim().toLowerCase(Locale.ROOT);

      while (var2.startsWith("/")) {
         var2 = var2.substring(1);
      }

      if (var2.startsWith("fp ")) {
         var2 = var2.substring(3).trim();
      }

      if (var2.isEmpty()) {
         return overview(var0);
      } else {
         for (FLPVFpCommands.Section var4 : SECTIONS) {
            if (var4.id.equals(var2) || var4.title.toLowerCase(Locale.ROOT).equals(var2)) {
               return section(var0, var4);
            }
         }

         List<FLPVFpCommands.Entry> var6 = search(var2);
         if (var6.isEmpty()) {
            var0.sendFailure(Component.literal("§c[FLPV] Ничего не найдено по «" + var1.trim() + "». §7/fp help — список разделов."));
            return 0;
         } else {
            var0.sendSuccess(() -> Component.literal("§6=== Подходящие команды (лучшая первая; клик подставит в чат) ==="), false);

            for (FLPVFpCommands.Entry var5 : var6) {
               line(var0, var5);
            }

            return var6.size();
         }
      }
   }

   private static int section(CommandSourceStack var0, FLPVFpCommands.Section var1) {
      var0.sendSuccess(() -> Component.literal("§6=== " + var1.title + " ==="), false);
      int var2 = 0;

      for (FLPVFpCommands.Entry var4 : ENTRIES) {
         if (var4.section.equals(var1.id) && !var4.alias()) {
            line(var0, var4);
            var2++;
         }
      }

      var0.sendSuccess(() -> Component.literal("§7Строка кликабельна: подставит команду в чат. §e/fp help§7 — все разделы."), false);
      return var2;
   }

   private static void line(CommandSourceStack var0, FLPVFpCommands.Entry var1) {
      var0.sendSuccess(() -> clickable("§e" + var1.usage + " §7— " + var1.text, var1.suggestion(), "Подставить в чат"), false);
   }

   private static String stem(String var0) {
      return var0.length() > 5 ? var0.substring(0, 5) : var0;
   }

   private static List<String> expand(String var0) {
      ArrayList<String> var1 = new ArrayList<>();
      var1.add(stem(var0));

      for (String[] var5 : SYNONYMS) {
         boolean var6 = false;

         for (String var10 : var5) {
            if (var0.startsWith(var10) || var10.startsWith(stem(var0)) && var0.length() >= 3) {
               var6 = true;
            }
         }

         if (var6) {
            for (String var14 : var5) {
               var1.add(var14);
            }
         }
      }

      return var1;
   }

   private static List<FLPVFpCommands.Entry> search(String var0) {
      ArrayList<String[]> var1 = new ArrayList<>();

      for (String var5 : var0.split("[^\\p{L}\\p{N}/_|-]+")) {
         if (!var5.isEmpty() && !STOP.contains(var5)) {
            var1.add(expand(var5).toArray(new String[0]));
         }
      }

      if (var1.isEmpty()) {
         return new ArrayList<>();
      } else {
         record Hit(FLPVFpCommands.Entry entry, int score) {
         }

         ArrayList<Hit> var17 = new ArrayList<>();

         for (FLPVFpCommands.Entry var20 : ENTRIES) {
            if (!var20.alias()) {
               String var22 = (var20.usage + " " + var20.text + " " + var20.section).toLowerCase(Locale.ROOT);
               int var6 = 0;

               for (String[] var8 : var1) {
                  for (String var12 : var8) {
                     if (!var12.isEmpty() && var22.contains(var12)) {
                        var6++;
                        break;
                     }
                  }
               }

               for (String[] var25 : var1) {
                  for (String var29 : var20.words()) {
                     for (String var16 : var25) {
                        if (!var16.isEmpty() && var29.toLowerCase(Locale.ROOT).startsWith(var16)) {
                           var6 += 2;
                        }
                     }
                  }
               }

               if (var6 > 0 && var6 >= Math.max(1, Math.min(var1.size(), 2))) {
                  var17.add(new Hit(var20, var6));
               }
            }
         }

         var17.sort((var0x, var1x) -> Integer.compare(var1x.score, var0x.score));
         ArrayList<FLPVFpCommands.Entry> var19 = new ArrayList<>();

         for (Hit var23 : var17) {
            var19.add(var23.entry);
            if (var19.size() >= 8) {
               break;
            }
         }

         return var19;
      }
   }

   public static List<String> undocumented(CommandDispatcher<CommandSourceStack> var0) {
      ArrayList var1 = new ArrayList();
      CommandNode var2 = var0.getRoot().getChild("fp");
      if (var2 == null) {
         return var1;
      } else {
         walk(var2, new ArrayList<>(), var1);
         return var1;
      }
   }

   private static void walk(CommandNode<CommandSourceStack> var0, List<String> var1, List<String> var2) {
      for (CommandNode var4 : var0.getChildren()) {
         if (var4 instanceof LiteralCommandNode) {
            ArrayList var5 = new ArrayList(var1);
            var5.add(var4.getName());
            if (!documented(var5)) {
               var2.add("/fp " + String.join(" ", var5));
            }

            if (var5.size() < 3) {
               walk(var4, var5, var2);
            }
         }
      }
   }

   private static boolean documented(List<String> var0) {
      for (FLPVFpCommands.Entry var2 : ENTRIES) {
         String[] var3 = var2.words();
         if (var3.length >= var0.size()) {
            boolean var4 = true;

            for (int var5 = 0; var5 < var0.size() && var4; var5++) {
               var4 = Arrays.asList(var3[var5].split("\\|")).contains(var0.get(var5));
            }

            if (var4) {
               return true;
            }
         }
      }

      return false;
   }

   public static int entryCount() {
      return ENTRIES.size();
   }

   public static List<String> searchUsages(String var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVFpCommands.Entry var3 : search(var0.trim().toLowerCase(Locale.ROOT))) {
         var1.add(var3.usage);
      }

      return var1;
   }

   static {
      e("economy", "/fp givedollars <игрок> <сумма>", "выдать игроку доллары");
      e("economy", "/fp givemat <игрок> <число>", "выдать игроку трофеи");
      e("economy", "/fp takemat <игрок> <число>", "забрать трофеи у игрока");
      e("economy", "/fp setmat <игрок> <число>", "выставить игроку точное число трофеев");
      e("economy", "/fp givecoins <игрок> <число>", "выдать игроку монеты");
      e("economy", "/fp givevoucher <игрок> skin|patch [число]", "выдать ваучер: скин на оружие или нашивка (рисуются в «Инвентаре»)");
      e(
         "economy",
         "/fp keepgun give|hand|list <игрок> [ган]",
         "невыпадающее оружие: выдать любой ствол TaCZ (give tacz:ak47), пометить ствол в руке (hand), покупки вайпа (list)"
      );
      e(
         "economy",
         "/fp keepgun remove|free <игрок> <ган|all>",
         "невыпадающее оружие: удалить у игрока (remove) или сделать обычным, чтобы его можно было выбросить (free)"
      );
      e("economy", "/fp coins give <игрок> <число>", "то же самое, другая запись");
      e("economy", "/fp coin give|ungive <игрок> <число>", "выдать монеты / забрать монеты");
      e("economy", "/fp factionmoney give|take|set <red|blue> <сумма>", "казна стороны: добавить, списать, задать");
      e("economy", "/fp factionmat give|take|set <red|blue> <число>", "фонд трофеев стороны");
      e("economy", "/fp unitmoney give|take|set <red|blue> <подразделение> <$> [троф]", "казна подразделения (ШБ РБ ЛБ ВС ТБ ВП)");
      e("economy", "/fp unitmoney info <red|blue> <подразделение>", "сколько денег и трофеев у подразделения");
      e("economy", "/fp unitfund <подразделение> <$> [троф]", "генерал: перевести из казны стороны в казну подразделения");
      e("people", "/fp team set <игрок> <red|blue|none>", "назначить игроку сторону");
      e("people", "/fp team clear <игрок>", "убрать игрока из стороны");
      e("people", "/fp team get <игрок>", "узнать сторону игрока");
      e("people", "/fp gm <игрок> <survival|creative|adventure|spectator>", "режим игры обычному игроку (сохраняется; adventure — снова как у всех)");
      e("people", "/fp team reset", "сбросить стороны у всех (новый матч)");
      e(
         "orgs",
         "/fp team set <игрок> greece",
         "выдать фракцию «Греция» (ЧВК): без стороны сразу её боец и уходит на базу Греции; ЧВК «Греция» нет — основать (игрок командир)"
      );
      e(
         "orgs",
         "/fp team set <игрок> чвк|ссо <название>",
         "ввести в ЧВК/ССО; нет такой — основать (игрок командир); игрок без стороны в ЧВК сразу становится её бойцом (ЧВК как фракция) и уходит на базу ЧВК"
      );
      e("orgs", "/fp org list", "все ЧВК и ССО: название, командир, набор, казна");
      e("orgs", "/fp org info <название>", "состав и казна одной организации");
      e("orgs", "/fp org kick <игрок>", "исключить игрока из его ЧВК или ССО");
      e("orgs", "/fp org disband <название>", "распустить организацию (казна выплачивается командиру)");
      e("orgs", "/fp orgfund <название ССО> <$> [троф]", "генерал: из казны фракции в казну ССО");
      e("orgs", "/fp org points <число> <название ЧВК>", "трофеи ЧВК (минус — убрать)");
      e("orgs", "/fp org research all <название ЧВК>", "открыть ЧВК всю её прокачку (подарок или проверка)");
      e("service", "/fp head remove|restore <ник>", "убрать голову игрока, нарисованную на сайте (у всех сразу) / вернуть её");
      e("service", "/fp head list", "у кого голова убрана командой");
      e("service", "/fp netstat", "что сервер шлёт игрокам: пакеты и КБ/с по видам (чем забит канал, когда пинг высокий)");
      e("service", "/fp netstat reset", "обнулить счётчики /fp netstat");
      e("service", "/fp diag", "отчёт обо всём на сервере и ссылка на него: лаги, ошибки, вылеты игроков, сеть, деньги, дыры (файл в config/flpv/diag)");
      e("service", "/fp diag <секунды>", "то же после частого профиля (10-600 с): что грузит сервер прямо сейчас");
      e("service", "/fp diag link", "ссылка на последний готовый отчёт (сервер пишет его и сам, когда TPS ниже 12)");
      e(
         "service",
         "/fp resetplayer <ник> confirm",
         "полностью обнулить игрока, как новичка: сторона, звание, ЧВК/подразделение/отряд, лицензии, деньги, БО, прокачка, техника ангара, вещи, путь новобранца; FP-коины и донат остаются, игрока выкинет с сервера"
      );
      e("service", "/fp inactive", "обнуление за неактивность (5 дней без входа, config/flpv/inactive_reset.json): включено ли, срок, кто обнулён с запуска");
      e("service", "/fp inactive run", "проверить все профили на неактивность сейчас (иначе раз в 30 мин)");
      e("orgs", "/fp org payday", "выплатить payday бойцам онлайн сейчас (orgs_config.json)");
      e("orgs", "/fp org contracts", "все контракты фракций для ЧВК");
      e("orgs", "/fp org leader <игрок>", "сделать игрока командиром его организации (сам командир передаёт ЧВК в приложении: СОСТАВ, ПЕРЕДАТЬ)");
      e(
         "orgs",
         "/fp org deputy give <игрок>",
         "назначить бойца ЧВК или ССО замом командира (не больше 2 на организацию): приглашает, меняет звания и исключает бойцов, берёт контракты и прокачку; не передаёт ЧВК, не снимает с казны"
      );
      e("orgs", "/fp org deputy take <ник>", "снять зама ЧВК/ССО");
      e("orgs", "/fp org deputy list", "замы всех ЧВК и ССО");
      e(
         "orgs",
         "/fp org rank <ник> <звание>",
         "выдать бойцу ЧВК звание сразу (Новичок, Боец, Старший боец, Сержант, Лейтенант, Капитан, Майор или номер 0-6); то же командир и зам делают в приложении ЧВК"
      );
      e("orgs", "/fp org unit <ник> <ШБ|РБ|ЛБ|ВС|ТБ|ВП|нет>", "зачислить бойца ЧВК в подразделение или снять с него («нет»)");
      e(
         "orgs",
         "/fp org unitcmd give|take <ник>",
         "назначить бойца ЧВК командиром его подразделения внутри ЧВК (один на подразделение) или снять; прав над подразделением стороны не даёт"
      );
      e(
         "orgs",
         "/fp org zone set <base|safe|nogo|kpp|oil|mine|drop|factory|vehicles|crates> <x y z> <x y z> <название ЧВК>",
         "зона ЧВК: база (серая на карте), неприкосновенная, промзона-завод, выдача техники, выдача ящиков"
      );
      e(
         "orgs",
         "/fp org square [клетка] <название ЧВК>",
         "выделить квадрат карты за ЧВК (золотая рамка на карте планшета и миникарте, видна всем), пример: C4; без клетки берётся квадрат, где вы стоите"
      );
      e("orgs", "/fp org square remove [клетка] <название ЧВК>", "снять выделение квадрата ЧВК (без клетки: тот, где вы стоите)");
      e(
         "orgs",
         "/fp org spawn <название ЧВК>",
         "точка спавна бойцов ЧВК: где вы стоите (после смерти и после вербовщика они появляются здесь; без неё — на базе ЧВК, иначе на базе стороны)"
      );
      e("orgs", "/fp org spawn remove <название ЧВК>", "снять точку спавна ЧВК");
      e(
         "orgs",
         "/fp org npc <plant|mine|helper|trucker> <название ЧВК>",
         "поставить NPC ЧВК там, куда смотрите: заводчанин (ремонт и завод), шахтёр, помощник, дальнобой; им пользуются только бойцы этой ЧВК и операторы"
      );
      e(
         "orgs",
         "/fp org zone add <nogo|kpp> <x y z> <x y z> <название ЧВК>",
         "ещё одна непроходимая зона или КПП этой ЧВК: прежние остаются (set заменяет все на одну)"
      );
      e("orgs", "/fp org zone remove <вид> <название ЧВК>", "убрать зону ЧВК (nogo и kpp: все сразу)");
      e("orgs", "/fp org zone list [название ЧВК]", "зоны ЧВК с координатами");
      e("orgs", "/fp org contracts clear", "стереть историю контрактов (действующие отменяются, залог в казну)");
      e("orgs", "/fp org cancel <номер>", "отменить контракт, залог вернётся в казну заказчика");
      e("people", "/fp faction set <игрок> <сторона>", "назначить сторону и сообщить игроку");
      e("people", "/fp rank set <игрок> <звание>", "поставить звание");
      e("people", "/fp rank get <игрок>", "показать звание игрока");
      e("people", "/fp level add|remove|set <игрок> <число>", "опыт игрока: добавить, снять, задать");
      e("people", "/fp level get <игрок>", "показать опыт игрока");
      e("people", "/fp promotion status <игрок>", "задания на повышение и подписи");
      e("people", "/fp promotion clear <игрок>", "сбросить прогресс повышения");
      e("people", "/fp inventory clear <игрок>", "очистить косметический инвентарь");
      e("staff", "/fp unit set <игрок> <подразделение>", "зачислить игрока в подразделение");
      e("staff", "/fp unit get <игрок>", "в каком подразделении игрок");
      e("staff", "/fp unit remove <игрок>", "исключить из подразделения");
      e("staff", "/fp unit list", "списки подразделений");
      e("staff", "/fp unit commander <подразделение> <игрок|clear>", "командир подразделения (старая запись)");
      e("staff", "/fp leader <сторона> <ник>", "назначить генерала стороны");
      e("staff", "/fp leader clear <сторона>", "снять генерала");
      e("staff", "/fp leader list", "кто генерал");
      e("staff", "/fp commander <сторона> <подразделение> <ник>", "назначить командира подразделения");
      e("staff", "/fp commander clear <сторона> <подразделение>", "снять командира");
      e("staff", "/fp commander list", "кто командир");
      e("staff", "/fp general give <игрок>", "выдать звание генерала напрямую");
      e("staff", "/fp general take <кто>", "забрать генерала");
      e("staff", "/fp general list", "список генералов");
      e("areas", "/fp area pos1|pos2 [x z]", "запомнить угол выделения (на месте или по координатам)");
      e(
         "areas",
         "/fp area add <base|kpp|nogo|factory> <red|blue> [id]",
         "создать территорию: база, КПП, непроходимая зона (сколько угодно, номера сами: nogo_red_1, nogo_red_2...), зона завода (factory: никакого урона внутри, враг погибает через 30 с)"
      );
      e("areas", "/fp area remove <id>", "удалить территорию по номеру");
      e("areas", "/fp area clear <вид> <сторона>", "удалить все территории такого вида");
      e("areas", "/fp area list", "список территорий");
      e("areas", "/fp area warn [секунды]", "время до наказания нарушителя (по умолчанию 15)");
      e(
         "areas",
         "/fp area raid [<процент> <минут> <часы МСК>|off]",
         "глубокий проход ЧВК и ССО в чужую непроходимую зону по часам: сейчас 50 60 14 18 22 (до 50 % глубины, по часу с 14:00, 18:00 и 22:00), без чисел — что идёт сейчас, off — выключить"
      );
      e("areas", "/fp kpp create <имя> <радиус>", "круглая зона КПП вокруг вас (старая запись)");
      e("areas", "/fp kpp remove <имя>", "удалить зону КПП");
      e("areas", "/fp kpp list", "список зон КПП");
      e(
         "areas",
         "/fp zone create <id> <тип> <угол1> <угол2>",
         "зона по двум углам (тип: training = полигон, checkpoint, base, spawn ...; опечатка в типе даст КПП, для полигона лучше /fp trainingzone)"
      );
      e(
         "areas",
         "/fp blastcheck",
         "диагностика взрыва там, где вы стоите: промзона, база, зона спавна, ломается ли блок, хуки Shaded War и итог последнего взрыва дрона"
      );
      e(
         "areas",
         "/fp trainingzone create <радиус> [red|blue|any]",
         "полигон новобранцев вокруг вас (радиус 2-100; 6 вниз, 24 вверх): в нём считаются попадания по мишеням, оружие и лёгкая техника без лицензии"
      );
      e("areas", "/fp trainingzone pos1", "первый угол полигона там, где вы стоите (или pos1 <x y z>)");
      e("areas", "/fp trainingzone pos2 [red|blue|any]", "второй угол: полигон создаётся между углами (или pos2 <x y z>)");
      e("areas", "/fp trainingzone corners <от> <до> [red|blue|any]", "полигон между двумя блоками (можно ~ ~ ~)");
      e("areas", "/fp trainingzone remove <id|here>", "убрать полигон по номеру или тот, где вы стоите");
      e("areas", "/fp trainingzone list", "все полигоны: номер, мир, границы, сторона");
      e("areas", "/fp trainingzone info [id]", "полигон по номеру или тот, где вы стоите: размер, сколько игроков и новобранцев на шаге «Полигон»");
      e("areas", "/fp zone delete <id>", "удалить зону");
      e("areas", "/fp zone list", "список зон");
      e("areas", "/fp zone info <id>", "подробности зоны");
      e("areas", "/fp bounds a|b <x> <z>", "углы границы мира");
      e("areas", "/fp protection height [y]", "высота защищённого слоя блоков");
      e("bases", "/fp base create <id> [имя]", "создать базу");
      e("bases", "/fp base delete <id>", "удалить базу");
      e("bases", "/fp base setspawn <id>", "место рождения базы на ваших координатах");
      e("bases", "/fp base info <id>", "сведения о базе");
      e("bases", "/fp base list", "список баз");
      e("bases", "/fp base set <команда> <угол>", "угол базы стороны (старая запись)");
      e("bases", "/fp base unset <игрок>", "открепить игрока от базы");
      e("bases", "/fp base spawn set <команда> [x y z]", "точка рождения стороны");
      e("bases", "/fp baseborder <команда> <угол>", "угол базы (короткая запись)");
      e("bases", "/fp spawn set <буква> <команда> [x y z]", "точка рождения у пункта");
      e("bases", "/fp newspawn here", "место новичков без стороны — здесь");
      e("bases", "/fp newspawn set <x> <y> <z>", "место новичков по координатам");
      e("bases", "/fp newspawn apply", "перенести на это место всех, кто сейчас онлайн и ещё без стороны");
      e("bases", "/fp newspawn info|tp|clear", "где место новичков / прийти туда / убрать");
      e("areas", "/fp spawnzone here <радиус> [id]", "зона спавна вокруг вас: без урона, PvP, взрывов и ломания блоков");
      e("areas", "/fp spawnzone pos1|pos2 [x y z] [id]", "зона спавна по двум углам: pos1 в одном, pos2 в другом");
      e("areas", "/fp spawnzone remove [id]", "убрать зону спавна");
      e("areas", "/fp spawnzone list", "список зон спавна");
      e("areas", "/fp explosions off|on", "выключить / включить все взрывы на сервере: урон и разрушение блоков");
      e("areas", "/fp spawnzone setspawn [<x> <y> <z> [поворот]]", "точка спавна для всех без стороны и АДМ (то же, что /fp newspawn)");
      e("areas", "/fp cratezone here <радиус> [id]", "круг сдачи ящиков и поставок вокруг вас");
      e("areas", "/fp cratezone pos1|pos2 [x y z] [id]", "зона сдачи по двум углам: pos1, pos2; пол — нижний угол");
      e("areas", "/fp cratezone height <y> [id]", "поднять / опустить площадку зоны сдачи на уровень блока y");
      e("areas", "/fp cratezone side <red|blue|auto> [id]", "чья зона для угонок (auto — по хозяину квадрата)");
      e("areas", "/fp cratezone remove [id]", "убрать зону сдачи ящиков");
      e("areas", "/fp cratezone list", "список зон сдачи ящиков");
      e("areas", "/fp truckzone here <радиус> <id> [red|blue|any]", "зона выгрузки дальнобойщика вокруг вас (any — для обеих сторон)");
      e("areas", "/fp truckzone remove <id>", "убрать зону выгрузки (заказы в неё сорвутся)");
      e("areas", "/fp truckzone list", "зоны выгрузки и заказы дальнобойщиков");
      e("areas", "/fp truckzone reset <ник>", "снять заказ дальнобойщика с игрока");
      e("areas", "/fp loader <red|blue> pile", "грузчик: склад рабочих ящиков здесь");
      e(
         "areas",
         "/fp neutralzone pos1, pos2 <id>",
         "нейтральная зона: нет урона, PvP, взрывов, блоки не меняются, игроки видят друг друга, значок на карте; name <id> <подпись>, remove <id>, list"
      );
      e("areas", "/fp pbr npc <red|blue|pmc> [имя]", "ПБР (пункт быстрого расположения): NPC стороны, ПКМ - переброска на её точки за $");
      e(
         "areas",
         "/fp pbr point add <red|blue|pmc> <название>",
         "точка переброски ПБР здесь (с подписью); point remove <id>, point price <id> <$>, price <$>, cooldown <сек>, list"
      );
      e("moderation", "/palkabot", "палка админа: удар по NPC удаляет его навсегда (метки помощника и склада его забывают)");
      e("moderation", "/inb nukefix [радиус]", "вернуть траву на месте старого прилёта ядерки (по умолчанию 400 блоков вокруг, до 3000)");
      e(
         "areas",
         "/pvd list | /pvd give <ед.>",
         "базы ПВД: список; снабжение в пункт боепитания рядом. Командир или генерал берёт схему в ядре (первое ядро: /pvd у точки ПБР), строят сапёрной лопатой, один человек 5 минут"
      );
      e(
         "areas",
         "/fp lumber tree add <red|blue|pmc>",
         "лесопилка: отметить дерево, на ствол которого смотрите (рубят топором мини-игрой, отрастает через 7 мин); tree remove, tree list; pmc = площадка ЧВК «Свобода» (svoboda)"
      );
      e("areas", "/fp lumber store|sheets <red|blue|pmc>", "лесопилка: склад брёвен здесь / склад досок и фанеры здесь (ряды стопок по взгляду)");
      e(
         "areas",
         "/fp lumber saw <red|blue|pmc> [turn|remove|block]",
         "лесопилка: поставить пилу (модель 3 на 1) туда, куда смотрите; turn - повернуть, remove - убрать, block - пилой станет обычный блок под взглядом"
      );
      e(
         "areas",
         "/fp lumber unload <red|blue|pmc> <радиус>",
         "лесопилка: метка сдачи досок здесь (фура стоит 10 с, водителю оплата за стопку); /fp lumber info, reload"
      );
      e(
         "areas",
         "/fp lumber forest <red|blue|pmc> <радиус> | forest clear <red|blue|pmc>",
         "лесопилка: лесная зона здесь, любое дерево в ней рубится и само отрастает через 7 мин"
      );
      e(
         "areas",
         "/fp lumber sawout <red|blue|pmc> | npc [имя]",
         "лесопилка: точка выхода досок из пилы здесь / NPC «Лесоруб» (выбор смены: лесоруб, рамщик, перевозчик)"
      );
      e("areas", "/fp loader <red|blue> drop", "грузчик: точка сдачи здесь (+2 $ за ящик, до 200 в час)");
      e("areas", "/fp loader <red|blue> remove", "убрать точки грузчика стороны");
      e("areas", "/fp loader list", "точки грузчика и правила оплаты (config/flpv/loader.json)");
      e("areas", "/fp crateyard here <red|blue|pmc>", "склад ящиков для ПВД (ящики со станков) здесь; без команды он у дальнобойщика стороны");
      e("areas", "/fp crateyard clear <red|blue|pmc>", "вернуть склад ящиков к дальнобойщику");
      e("areas", "/fp crateyard add <red|blue|pmc> <ammo|supply> <штук>", "положить ящики на склад (для проверки)");
      e("areas", "/fp crateyard list", "где склады ящиков и сколько в них лежит");
      e("economy", "/fp warehouse spawn <red|blue> [имя]", "поставить NPC-склад фракции");
      e("economy", "/fp warehouse unit <red|blue> <sb|rb|lb|vs|tb|vp> [имя]", "поставить NPC-склад подразделения");
      e("economy", "/fp warehouse pmc [имя]", "поставить NPC-склад ЧВК (у каждой ЧВК свой склад, открывают её бойцы)");
      e("economy", "/fp dummysklad <red|blue> [имя]", "поставить склад стороны там, куда смотрите (… unit <подразделение> — склад подразделения)");
      e("economy", "/fp warehouse list", "сколько позиций и предметов лежит на складах красных и синих");
      e("economy", "/fp refill add <red|blue>", "ящик пополнения стороны там, куда смотрите");
      e("economy", "/fp refill remove <номер>", "убрать точку ящика пополнения");
      e("economy", "/fp refill list", "список ящиков пополнения");
      e("economy", "/fp refill now", "обновить добычу во всех ящиках пополнения сейчас");
      e("economy", "/fp refill interval <минут>", "как часто обновляются ящики пополнения");
      e(
         "economy",
         "/fp skladchest set [red|blue|any]",
         "сундук, на который смотрите, пополняется каждый PAY DAY (патроны, еда, ящик находок, броня, редко пистолет)"
      );
      e("economy", "/fp skladchest remove", "сундук, на который смотрите, больше не пополняется");
      e("economy", "/fp skladchest list", "список сундуков склада");
      e("economy", "/fp skladchest now", "пополнить все сундуки склада сейчас");
      e("economy", "/fp dummyhelper [имя] [red|blue]", "NPC-помощник (форма — по базе)");
      e("economy", "/helper", "окно помощника без NPC");
      e("economy", "/fp helper spawn [имя] [red|blue]", "поставить NPC-помощника (отвечает про места, ставит метку на карте)");
      e("economy", "/fp pricebook", "цены каталогов: сколько позиций, от и до");
      e("economy", "/fp pricebook apply", "пересчитать каталоги по price_book.json");
      e("economy", "/fp arsenal", "дерево оружия: уровни 0–7 и цены");
      e("economy", "/fp arsenal apply", "записать дерево оружия в каталоги заново");
      e("economy", "/fp economyreset", "что сотрёт очистка экономики");
      e("economy", "/fp economyreset confirm", "очистить экономику (копия в config/flpv/backup)");
      e("economy", "/fp fullreset", "что обнулит полный сброс (казны, балансы и статистика игроков, PvP)");
      e("economy", "/fp fullreset confirm", "полный сброс балансов и статистики (копия в config/flpv/backup)");
      e("economy", "/fp rewipe", "что откатит рейвайп (квадраты, казны, прокачки, вещи, профили; кроме FP-коинов) и одноразовый код на 60 с");
      e("economy", "/fp rewipe confirm <код>", "назначить рейвайп по коду из /fp rewipe: применится при следующем запуске сервера");
      e("economy", "/fp rewipe confirm everything <код>", "то же, но и купленные статусы, косметика и ангар доната (скины оружия стираются при любом вайпе)");
      e("economy", "/fp rewipe cancel", "отменить назначенный рейвайп");
      e("economy", "/fp newbonus", "бонус новобранца: сумма, сезон, сколько получили");
      e("economy", "/fp newbonus status", "то же, что /fp newbonus");
      e("economy", "/fp newbonus newseason", "новый сезон бонуса: каждый получит ещё раз");
      e("economy", "/fp bonus <$> [причина]", "бонус долларами всем: онлайн сразу (надпись «Выдан бонус!»), остальные при входе в течение 3 суток");
      e(
         "economy",
         "/fp moneyrestore <с ЧЧ.ММ> <до ЧЧ.ММ> [confirm]",
         "вернуть доллары, списанные без причины (сверка с сайтом) в это время сегодня; без confirm только список"
      );
      e("economy", "/fp bonus list", "действующие бонусы всем: сколько получили, сколько часов ещё");
      e("economy", "/fp bonus cancel <номер>", "остановить бонус: кто не получил, уже не получит");
      e("staff", "/fp task list <игрок>", "задания отчётной книги его звания с номерами и прогрессом");
      e("staff", "/fp task done <игрок> <номер|all>", "подтвердить задание (или все) отчётной книги текущего звания");
      e("staff", "/fp kppcheck [игрок]", "отчётная книга: звание, таймеры КПП/базы, стоит ли он сейчас в КПП и где зоны КПП");
      e("points", "/fp map zone [клетка] [дд.мм.гггг]", "выбрать активный квадрат (без клетки — где стоите)");
      e("points", "/fp map zone status", "активный квадрат: фаза боя, счёт, когда конец");
      e("points", "/fp map zone remove", "снять активный квадрат (счёт сбрасывается)");
      e("points", "/fp map zone finish", "закончить бои сейчас: квадрат отходит стороне с большим счётом");
      e("points", "/fp rollback", "откат карты: сколько разрушенных блоков в журнале, когда автовосстановление (04:00 МСК)");
      e("points", "/fp rollback now", "вернуть все разрушенные блоки сейчас (кроме непроходимой зоны и промзон); незагруженные чанки — при загрузке");
      e("points", "/fp rollback clear", "забыть журнал: текущая карта становится исходной");
      e(
         "points",
         "/fp map zone force [клетка]",
         "принудительный захват сегодня: в окне боя (13-18 и 19-00 МСК) бой сразу до конца окна, раньше — с начала ближайшего окна (без клетки — активный квадрат). Если квадрат не выбран до 11:00 МСК, он выпадает случайно стороне, чья очередь"
      );
      e("points", "/fp map zone window <с> <до>", "первое окно боя по Москве (по умолчанию 13 18)");
      e("points", "/fp map zone window second <с> <до>|off", "второе окно боя того же дня (по умолчанию 19 24, итог квадрата после него); off — одно окно");
      e(
         "points",
         "/fp map zone window today <чч:мм> <чч:мм>",
         "окно боя только на сегодня (например 21:30 24:00), today off — снять; остальные дни по обычным часам"
      );
      e(
         "points",
         "/fp map zone resetall",
         "откатить все квадраты к началу: владельцы очищены, базы и F6 на месте, точки нейтральны, очередь проигравшего забыта (активный квадрат не тронут)"
      );
      e("points", "/fp map zone days <дней>", "сколько дней квадрат остаётся активным (по умолчанию 2)");
      e("points", "/fp map zone finals <часов>", "сколько последних часов - финальные бои (по умолчанию 2)");
      e(
         "points",
         "/fp map zone sectors [on|off <сек> <дней отдыха> [сек врага]]",
         "захват по секторам 24x24: сторона одна в нейтральном секторе N секунд (30), во вражеском — сек врага (60) красит его, квадрат берёт тот, у кого больше секторов; следующий бой через N дней"
      );
      e("points", "/fp map zone score <red|blue> <очки>", "поправить счёт стороны (можно минус)");
      e("points", "/fp map point [имя] [радиус]", "точка активности вокруг вас (радиус 12)");
      e("points", "/fp map point area [имя]", "точка активности по /fp area pos1 и pos2 (до 200×200)");
      e("points", "/fp map point remove [имя]", "удалить точку по имени или ближайшую к вам");
      e("points", "/fp map point list", "все точки активности и кто их держит");
      e("points", "/fp map point title [код] <название>", "показываемое название точки (любой текст до 24 знаков; без кода - ближайшая точка, «-» снимает)");
      e("points", "/fp map point clear [клетка]", "удалить все точки (или только в одном квадрате)");
      e("points", "/fp map point owner <имя> <red|blue|neutral>", "отдать точку стороне без боя");
      e("points", "/fp map cell <блоков>", "сторона квадрата сетки в блоках");
      e("points", "/fp map cell auto", "квадраты ~780 блоков, подогнанные под карту");
      e("points", "/fp point set <буква> [x z] [радиус] [имя]", "старые точки с буквами: создать точку захвата");
      e("points", "/fp point remove <буква>", "старые точки: удалить точку");
      e("points", "/fp point capture <буква> <владелец>", "старые точки: отдать точку стороне");
      e("points", "/fp point clear", "старые точки: удалить все");
      e("points", "/fp point list", "старые точки: список");
      e("points", "/fp pointsnab <буква> [x z] [радиус] [имя]", "создать пункт снабжения");
      e("points", "/fp pointsnab remove <буква>", "удалить пункт снабжения");
      e("points", "/fp pointsnab clear", "удалить все пункты снабжения");
      e("points", "/fp pointsnab list", "список пунктов снабжения");
      e("map", "/fp map point1|point2 [x z]", "углы области карты");
      e("map", "/fp map pos1|pos2 [x z]", "углы карты (после pos2 карта рисуется сама)");
      e("map", "/fp map info", "границы карты, квадрат под вами, активный захват");
      e("map", "/fp map render [строк в тик]", "нарисовать картинку карты (идёт в фоне)");
      e("map", "/fp map status", "как идёт отрисовка");
      e("map", "/fp map cancel", "прервать отрисовку");
      e("map", "/fp map reshare", "заново сделать уменьшенную картинку для игроков");
      e("map", "/fp markers clear", "убрать все метки игроков с карты");
      e("map", "/fp markers clear_player <игрок>", "убрать метки одного игрока");
      e("map", "/fp markers ban <игрок>", "запретить игроку ставить метки");
      e("map", "/fp markers unban <игрок>", "разрешить снова");
      e("hangar", "/fp hangar info", "стенды ангаров и цены");
      e("hangar", "/fp hangar restore <ник>", "вся личная техника игрока (потерянная, угнанная, уничтоженная) сразу в его ангар");
      e("hangar", "/fp hangar bay add <red|blue|pmc>", "стенд ангара здесь, носом по взгляду (pmc — ангар ЧВК «Свобода»: только её бойцы)");
      e("hangar", "/fp hangar bay view <red|blue|pmc> <номер>", "перенести место зрителя этого стенда туда, где вы стоите");
      e("hangar", "/fp hangar bay remove <red|blue|pmc> <номер>", "удалить стенд");
      e("hangar", "/fp hangar bay tp <red|blue|pmc> <номер>", "телепорт на место зрителя стенда");
      e("hangar", "/fp hangar bay clear <red|blue|pmc>", "удалить все стенды стороны (или ЧВК)");
      e("hangar", "/fp hangar open", "открыть ангар своей стороны без терминала (проверка и админы)");
      e("hangar", "/fp ivf", "мод техники IVF: найден ли, сколько моделей");
      e("hangar", "/fp ivf info", "то же со списком моделей IVF: класс, сторона, места, окраски, обвесы");
      e("hangar", "/fp ivf sync", "добавить новые модели IVF в каталог завода");
      e("hangar", "/fp ivf fleet", "парк техники сторон: модели, цены, продажа");
      e("hangar", "/fp ivf fleet apply", "применить парк к каталогу завода заново");
      e("hangar", "/fp keys info", "ключ и замок ближайшей машины");
      e("hangar", "/fp keys unbind", "отвязать ключ и открыть машину");
      e("hangar", "/fp keys unlock", "открыть запертую ключом машину (ключ остаётся привязанным)");
      e("hangar", "/fp terminal garage <red|blue|pmc>", "терминал гаража стороны (pmc — ЧВК) перед собой");
      e("hangar", "/fp terminal air <red|blue|pmc>", "терминал авиации перед собой: только самолёты и вертолёты, в обычном гараже их больше нет");
      e("hangar", "/fp terminal remove air", "убрать ближайший терминал авиации (в шести блоках)");
      e(
         "hangar",
         "/fp terminal field [red|blue|pmc]",
         "терминал спавна техники перед собой (ПВД, нейтральная зона): игрок сам ставит свою технику камерой в радиусе 20 блоков; без стороны — для всех"
      );
      e("hangar", "/fp terminal remove field", "убрать ближайший терминал спавна (в шести блоках)");
      e("areas", "/fp trader npc [имя]", "торговец (нейтральная зона): магазин для всех сторон");
      e("areas", "/fp trader add <$> [трофеи]", "добавить торговцу товар из руки (стопка = одна покупка)");
      e("areas", "/fp trader remove <номер>", "убрать товар торговца");
      e("areas", "/fp trader price <номер> <$> [трофеи]", "цена товара торговца");
      e("areas", "/fp trader list", "товары торговца с номерами");
      e("areas", "/fp trader day", "сменить товар дня у торговца сейчас");
      e("areas", "/fp trader reload", "перечитать neutral_trader.json");
      e("hangar", "/fp terminal remove garage", "убрать ближайший терминал гаража (в шести блоках)");
      e("hangar", "/fp garage zone add <red|blue|pmc> [радиус]", "зона въезда в ангар квадратом вокруг вас (радиус 10); коротко /hangarzone");
      e("hangar", "/fp hangar zone add <red|blue|pmc> [радиус]", "то же, что /fp garage zone add: зона въезда в ангар стороны");
      e("hangar", "/fp hangar zone list|show|tp|remove|clear [номер]", "то же, что /fp garage zone list|show|tp|remove|clear");
      e("hangar", "/fp airpad add <red|blue|pmc>", "площадка авиации здесь, носом по взгляду (pmc — для ангара ЧВК)");
      e("hangar", "/fp airpad list", "площадки авиации обеих сторон");
      e("hangar", "/fp airpad remove <id>", "убрать площадку авиации");
      e("hangar", "/fp airpad clear", "убрать все площадки авиации (авиация снова выезжает у терминала)");
      e("hangar", "/fp hangarzone add|list|show|tp|remove|clear", "короткая форма /hangarzone: те же команды зоны въезда в ангар");
      e("hangar", "/fp garage zone pos1|pos2 [x y z] <red|blue|pmc>", "зона въезда в ангар по двум углам: pos1, затем pos2 red|blue|pmc");
      e("hangar", "/fp hangar zone pos1|pos2 [x y z] <red|blue|pmc>", "то же, что /fp garage zone pos1|pos2");
      e("hangar", "/fp hangarzone pos1|pos2 [x y z] <red|blue|pmc>", "то же, коротко");
      e("hangar", "/fp garage zone list", "зоны гаража с координатами");
      e("hangar", "/fp garage zone show <номер>", "показать границы зоны частицами");
      e("hangar", "/fp garage zone tp <номер>", "телепорт в зону гаража");
      e("hangar", "/fp garage zone remove <номер>", "удалить зону гаража");
      e("hangar", "/fp garage zone clear", "удалить все зоны гаража");
      e("hangar", "/fp terminal list", "все терминалы гаража");
      e("research", "/fp research status", "прокачка: включена ли, трофеи и сколько открыто у каждой стороны");
      e("research", "/fp research on|off", "прокачка вкл / выкл");
      e(
         "research",
         "/fp research weaponlock on|off",
         "запрет применять оружие своей стороны, которое не изучено (вражеское трофейное можно); off = закрыта только покупка"
      );
      e("clientcheck", "/fp clientcheck list", "сверка клиента при входе: режим, разрешённые jar мода и какие хэши видели (журнал подозрений в админ-панели)");
      e("clientcheck", "/fp clientcheck allow <хэш>", "разрешить jar мода (хэш или его первые 8+ знаков из списка); пока список пуст, разрешён любой");
      e("clientcheck", "/fp clientcheck forget <хэш>", "убрать jar из разрешённых");
      e("clientcheck", "/fp clientcheck mode log|kick", "log: только журнал подозрений; kick: отключать чужой jar, запрещённые моды и клиентов без отчёта");
      e("research", "/fp research attachments", "обвесы прокачки: трофеи, сколько пушек РФ и НАТО берут каждый (прицел виден, только если подходит обеим)");
      e("research", "/fp research open <red|blue> <часть названия|all>", "открыть стороне технику или оружие бесплатно (all = всё)");
      e("research", "/fp research early", "что открыто раньше своего дня вайпа и у кого (стороны, ЧВК, ССО); до этого дня оно не продаётся");
      e(
         "research",
         "/fp research close <red|blue|all> <часть названия>",
         "закрыть одну открытую позицию (all = у обеих сторон, всех ЧВК и ССО); трофеи не возвращаются"
      );
      e("research", "/fp research reset <red|blue>", "закрыть всё изученное стороной снова");
      e(
         "research",
         "/fp research rollback confirm",
         "откат прокачки: закрыть изученное у сторон, ЧВК, ССО и личную технику игроков, обнулить трофеи (тиры 1-2 оружия остаются)"
      );
      e("research", "/fp research points <red|blue> <число>", "выставить трофеи стороны (ими платят за прокачку)");
      e("research", "/fp research givepoints <red|blue> <число>", "выдать стороне трофеи (минус - забрать), в отличие от points, которая выставляет число");
      e("research", "/fp vehicleclass <пак:машина> <light|heavy|air|auto>", "класс машины вручную: тяжёлая = ТБ, авиация = ВС, auto = по описанию");
      e(
         "research",
         "/fp donate give|take <игрок> <sso|pmc|unit|gear|toyota>",
         "выдать / забрать донат (gear = броня не выпадает, toyota = аренда Тойоты; 30 дней)"
      );
      e("economy", "/fp badge [<ник> gold|pass|off|auto]", "значок проходки в табе и чате: золотая, обычная, убрать, как на сайте");
      e("economy", "/fp donor list", "кто купил больше всех FP-коинов (рамка «ТОП ДОНАТЕР» в маркете)");
      e("economy", "/fp donor set <ник> <FP>", "поставить игроку сумму купленных FP вручную");
      e("economy", "/fp donor hide|show <ник>", "убрать игрока из рамки «ТОП ДОНАТЕР» или вернуть");
      e("kpz", "/fp kpz info", "камеры, выходы, заключённые");
      e(
         "kpz",
         "/fp kpz set <red|blue|pmc>",
         "камера КПЗ стороны (pmc: КПЗ ЧВК, туда командир сажает своих бойцов): туда переносит заключённого; встаньте в камеру"
      );
      e("kpz", "/fp kpz exit <red|blue|pmc>", "выход из КПЗ стороны (или ЧВК) здесь");
      e("kpz", "/fp kpz radius <red|blue|pmc> <блоков>", "как далеко от камеры можно отойти (дальше возвращает назад)");
      e("kpz", "/fp kpz tp <red|blue|pmc>", "телепорт в камеру стороны или ЧВК");
      e("kpz", "/fp kpz cuff <игрок>", "надеть наручники (администратор, без проверок)");
      e("kpz", "/fp kpz uncuff <игрок>", "снять наручники");
      e("kpz", "/fp kpz release <игрок>", "выпустить из КПЗ досрочно, вещи вернутся");
      e("kpz", "/dopusk <игрок> weapon|drive|all", "ВП: временный допуск без лицензии к стрельбе / вождению на 10 мин, одному игроку раз в 20 мин");
      e("pvp", "/fp pvp info", "доход приложения PvP и колёса");
      e("pvp", "/fp pvp refund <dollars|fp>", "вернуть ставки колеса, если оно не крутится (аварийно)");
      e("supply", "/fp crate spawn <1-3> [троф] [сторона] [locked]", "поставить ящик перед собой");
      e("supply", "/fp crate supply <сторона> <размер>", "поставка с маяком для стороны");
      e("supply", "/fp crate point add [размер] [сторона]", "постоянная точка появления ящиков");
      e("supply", "/fp crate point remove <id>", "убрать точку ящиков");
      e("supply", "/fp crate point list", "список точек ящиков");
      e("supply", "/fp crate list", "все ящики на сервере");
      e("supply", "/fp crate clear", "убрать все ящики");
      e("supply", "/fp crate reload", "перечитать настройки ящиков");
      e("supply", "/fp crate hackwindow always|msk", "когда можно вскрывать чужие: всегда или с 14 до 20 МСК");
      e("supply", "/fp crate status [игрок]", "лимит заработка с ящиков (с ником — сколько осталось)");
      e("supply", "/fp crate limit reset <игрок>", "обнулить игроку счётчик ящиков");
      e("supply", "/fp supplier list", "заказы поставщика");
      e("supply", "/fp supplier spawn <заказ>", "выдать ящик заказа вручную");
      e("supply", "/fp supplier remove <заказ>", "удалить заказ");
      e("supply", "/fp supplier reloadcatalog", "перечитать каталог поставщика");
      e("supply", "/fp supplier neutral", "нейтральная поставка сейчас");
      e("supply", "/fp supplier neutral hours <часы>", "как часто нейтральная поставка (0 — выкл.)");
      e("supply", "/fp grid info|list", "сетка владения: клетка под вами / все клетки");
      e("supply", "/fp grid set <клетка> <владелец>", "отдать клетку стороне");
      e("factory", "/fp oilzone create|pos1|pos2|remove|list|info|rescan|repair|point [аргументы]", "зона нефтекачки (как промзона)");
      e(
         "factory",
         "/fp minezone create <радиус> <red|blue> | pos1, pos2 <red|blue>",
         "зона шахты (прочность, ремонт у шахтёра); remove|list|info|rescan|repair|point [id|here]"
      );
      e(
         "factory",
         "/fp bridge create <id> <от> <до> [название]",
         "мост: рамка по двум углам (id латиницей), блоки снимаются как целый мост; взрывы его ломают, откат карты не чинит, ремонт за доллары у заводчанина (окно ремонта)"
      );
      e("factory", "/fp bridge list", "мосты и их целостность");
      e(
         "factory",
         "/fp bridge info|delete|repair|rescan <id>",
         "мост: состояние / удалить (блоки остаются) / бесплатный ремонт / снять заново как стоит сейчас"
      );
      e("factory", "/fp bridge price <ед.>", "цена ремонта моста за блок постройки (1 ед. = 3 $, по умолчанию 2)");
      e(
         "factory",
         "/fp lumberzone create <радиус> <red|blue> | pos1, pos2 <red|blue>",
         "зона лесопилки (прочность, ремонт у заводчанина, топор на карте); remove|list|info|rescan|repair|point [id|here]"
      );
      e("factory", "/fp factory area create <радиус> [red|blue|any]", "зона завода квадратом вокруг вас (4 вниз, 12 вверх)");
      e("factory", "/fp factory area pos1|pos2 [x y z] [red|blue|any]", "создать зону завода по двум углам: pos1, затем pos2");
      e("factory", "/fp factory area remove <id|here>", "убрать зону завода по номеру (factory_1 ...) или ту, в которой стоите");
      e("factory", "/fp factory area list", "все зоны завода: номер, размер, сторона, прочность, станки");
      e("factory", "/fp factory area info [id]", "подробности зоны завода (без номера — той, в которой вы стоите)");
      e("factory", "/fp factory area rescan|repair|point <id|here>", "снять зону заново как целое / отремонтировать сразу / точка выдачи");
      e(
         "factory",
         "/fp factoryzone create|pos1|pos2|remove|list|info|rescan|repair|point [аргументы]",
         "создать зону завода и управлять ей (как /fp factory area)"
      );
      e("factory", "/fp dummyzavod [red|blue] [имя]", "NPC-заводчанин: ремонт завода, нефтекачки и промзоны");
      e("factory", "/fp npcside <red|blue|none>", "сторона ближайшего склада или помощника");
      e(
         "factory",
         "/fp factory zone set <crates|vehicles|helis> <red|blue> <x1 y1 z1> <x2 y2 z2> [угол]",
         "зона выдачи заказов завода по двум углам (угол — куда смотрит выданное)"
      );
      e("factory", "/fp factory zone remove <crates|vehicles|helis> <red|blue>", "убрать зону выдачи (вертолёты без своей зоны идут в зону техники)");
      e("factory", "/fp factory zone list", "все зоны выдачи заказов завода");
      e("factory", "/fp factory pending", "сколько заказов в работе");
      e("factory", "/fp factory cobwebs", "паутина в зоне завода: сколько и где ближайшая");
      e("factory", "/fp factory cobwebs list", "паутина по всем зонам завода");
      e("factory", "/fp factory cobwebs clear", "убрать всю паутину в зоне завода, где вы стоите");
      e("factory", "/fp factory cobwebs fill <число>", "развесить паутину в зоне завода");
      e("factory", "/fp factory testzone create [радиус]", "испытательная зона завода");
      e("factory", "/fp factory testzone remove|info|repair", "убрать / сведения / починить всё");
      e("factory", "/fp factory testzone damage [число]", "сломать блоки зоны завода (как взрыв)");
      e("factory", "/fp factory machine place|create|add|set <имя>", "станок завода: поставить, создать, добавить");
      e("factory", "/fp factory machine remove|list", "убрать станок / список станков");
      e("factory", "/fp machine place|create|add|set <имя>", "то же без слова factory");
      e("factory", "/fp machine remove [id]|list", "убрать ближайший станок или по номеру из list / список станков");
      e("factory", "/machine remove [id]|list", "убрать ближайший станок (или по номеру из list) вместе с моделью / список станков");
      e("factory", "/machine model [all]", "поставить модель станка 3х1 на ближайшую старую точку / на все точки рядом");
      e("factory", "/machine turn", "повернуть ближайший станок на четверть круга");
      e("factory", "/fp mine spawn [имя]", "NPC-шахтёр: скупка руды, кнопка «РЕМОНТ ШАХТЫ» (доллары)");
      e("factory", "/fp ore add <coal|iron|gold> [секунд до возврата]", "жила на блоке, куда смотрите");
      e("factory", "/fp ore add <coal|iron|gold> <x y z> [секунд до возврата]", "то же в заданной точке (для консоли и командных блоков)");
      e("factory", "/fp ore remove", "убрать жилу");
      e("factory", "/fp ore list", "все жилы");
      e("factory", "/fp ore types", "типы руды");
      e("factory", "/fp dummymine [имя]", "NPC-шахтёр (короткая запись)");
      e("factory", "/fp dummymachine [имя]", "станок (короткая запись)");
      e("build", "/fp tent spawn", "палатка штаба перед вами (то же, что просто /fp tent)");
      e("build", "/fp tent createtest", "начать запись шаблона палатки");
      e("build", "/fp tent tentpos", "место стола в шаблоне");
      e("build", "/fp tent create", "сохранить шаблон палатки");
      e("build", "/fp tent remove|cancel", "убрать ближайшую палатку / отменить запись");
      e("build", "/fp maintenance red|blue", "пункт техобслуживания стороны");
      e("build", "/fp maintenance remove", "убрать ближайший пункт");
      e("build", "/fp maintenance vehicle add <сторона> <снабжение> <звание> <перезарядка>", "добавить технику в пункт");
      e("build", "/fp maintenance vehicle remove <сторона> <id>", "убрать технику");
      e("build", "/fp maintenance vehicle list <сторона>", "список техники");
      e("build", "/fp build <постройка>", "построить постройку перед собой");
      e("build", "/fp remove", "убрать постройку, на которую смотрите");
      e("build", "/fp delete", "то же самое");
      e("build", "/fp fpschem list|reload|example", "схемы: список, перечитать, пример");
      e("build", "/fp fpschem info|place <имя>", "сведения о схеме / поставить постепенную стройку");
      e("build", "/fp fpschem save <имя> <от> <до>", "сохранить схему из мира");
      e("build", "/fp fpschem jobs", "идущие стройки");
      e("build", "/fp fpschem progress <id> <процент>", "задать прогресс стройки");
      e("build", "/fp fpschem finish|cancel <id>", "достроить / отменить стройку");
      e("build", "/fp fpschem cancelall", "отменить все стройки");
      e("match", "/fp wipe info", "сколько идёт и сколько осталось до конца сезона");
      e("match", "/fp wipe start [дней]", "начать сезон сейчас");
      e("match", "/fp wipe setstart <дата> [время]", "дата начала сезона");
      e("match", "/fp wipe duration <дней>", "длина сезона");
      e("match", "/fp wipe label <текст>", "подпись над таймером");
      e("match", "/fp wipe note <текст>", "заметка рядом с таймером");
      e("match", "/fp wipe note clear", "убрать заметку");
      e("match", "/fp wipe stop", "остановить сезон");
      e("match", "/fp respawn [игрок]", "вернуть игрока в игру");
      e("service", "/fp rain", "когда следующий дождь, сколько тумана");
      e("service", "/fp help [раздел|слово]", "эта справка: без аргументов - разделы, со словом - поиск");
      e("service", "/fp reload", "перечитать карту, пункты, базы, наборы");
      e("service", "/fp auth reset <ник>", "сбросить пароль игрока");
      e("service", "/fp auth set <ник> <пароль>", "задать пароль игроку");
      e("service", "/fp adminpanel", "панель администратора");
      e("service", "/fp tps", "TPS сервера");
      e("service", "/fp mspt", "время тика сервера");
      e("service", "/fp screenshot gui", "скриншот интерфейса");
      e("service", "/fp debug hitboxes <true|false>", "показать коллизии построек");
      e("service", "/fp copy_chest", "скопировать содержимое сундука, на который смотрите");
      e("service", "/fp dummy spawn [имя] [сторона]", "поставить NPC-вербовщика");
      e("service", "/fp dummy get <тип>", "получить предмет-NPC");
      e("service", "/fp dummy tp [цель]", "телепорт к NPC");
      e("service", "/fp dummy verb [имя]", "NPC-вербовщик");
      e("service", "/fp dummy helper [имя] [red|blue]", "NPC-помощник (то же, что /fp dummyhelper)");
      e("service", "/fp dummy remove [цель]", "убрать NPC");
      e("service", "/fp dummy list", "список NPC");
      e("service", "/fp dummyverb [имя]", "NPC-вербовщик (короткая запись)");
      e(
         "service",
         "/fp siren start|stop <группа|all>",
         "сирены С-40: тревога / отбой для группы (цвет красителя: red, blue, ...) или для всех загруженных сирен мира"
      );
      e("service", "/fp siren list", "группы сирен С-40: сколько загружено и включены ли");
      e("service", "/fp siren info", "тревога сирен по дронам: радиус, задержка, шахеды/герани/фламинго в мире, ближайшая сирена и её сторона");
      e(
         "service",
         "/pusk <название>",
         "взрыв в блок по взгляду: mortar_shell (прилёт мины 120 мм), mortar_shell_82, гранаты (f_1, rgd_5, m67...), мины (tm_62m, pmn_1, lepestok), заряды (tnt, tnt_x4, tnt_x10, rpg26...), дроны (shahed, geran, flamingo)"
      );
      e(
         "service",
         "/shadedwar pusk shahed|shahed238|geran|flamingo",
         "пуск Shaded War в блок по взгляду (луч до 3000 бл. по загруженным чанкам): виден весь путь издалека (до 4096 бл.), над хотбаром оператора отсчёт до удара, у цели становится настоящим и взрывается там"
      );
      e("service", "/fp guard", "какие команды доступны игрокам");
      e("service", "/fp guard allow <команда>", "разрешить команду всем игрокам");
      e("service", "/fp guard deny <команда>", "закрыть команду для игроков без опки");
      e("service", "/fp guard on", "включить защиту команд");
      e("service", "/fp guard off", "выключить защиту команд (игроки снова видят все команды)");
      e("ugon", "/fp ugonka add [имя]", "точка угонки здесь, машина носом по взгляду");
      e("ugon", "/fp ugonka remove <имя>", "убрать точку угонки (её машина, если стоит, остаётся)");
      e("ugon", "/fp ugonka list", "все точки угонок: где, стоит ли машина, когда новая");
      e("ugon", "/fp ugonka spawn <имя>", "новая машина на точке сейчас");
      e(
         "ugon",
         "/fp ivfclear",
         "превью очистки: сколько машин IVF в загруженных чанках уйдёт (по измерениям и моделям) и сколько угонок останется; ничего не удаляет"
      );
      e(
         "ugon",
         "/fp ivfclear confirm",
         "убрать все машины IVF, кроме угонок (точек и перебитых Перебойщиком) и экспонатов ангара; конвои целиком; пассажиры выходят живыми"
      );
      e("weed", "/fp weeddealer point add <id>", "точка чёрного торговца там, где вы стоите (пул точек: он приходит на случайную)");
      e("weed", "/fp weeddealer point remove <id>", "убрать точку торговца");
      e("weed", "/fp weeddealer point list", "все точки торговца и где он сейчас");
      e("weed", "/fp weeddealer spawn [id]", "поставить торговца сейчас (на точку id или на случайную)");
      e("weed", "/fp weeddealer leave", "отправить торговца прочь до следующего прихода");
      e("weed", "/fp weeddealer status", "стоит ли торговец, на каком квадрате, когда уйдёт или придёт");
      e("weed", "/fp weedspot add <id>", "место закладки (круг на земле) там, где вы стоите");
      e("weed", "/fp weedspot remove <id>", "убрать место закладки");
      e("weed", "/fp weedspot list", "все места закладок");
      e("weed", "/fp weedorders list", "заказы даркнета: на доске, в работе, отдыхают");
      e("weed", "/fp weedorders reset", "новые заказы вместо свободных (заказы в работе остаются)");
      e("weed", "/fp weedorders reset all", "заново все заказы, и те, что в работе (без оплаты и штрафа)");
      e("weed", "/fp weedcap <игрок> [reset]", "сколько даркнет заплатил игроку за час (reset: сбросить часовой лимит)");
      e("weed", "/fp weedkit <игрок>", "набор травника: стол, горшок, ведро, лейка, семя, секатор, пакеты, изолента");
      e("weed", "/fp weedpot skip", "горшок, на который вы смотрите: таймер роста кончается сейчас (проверка)");
      e("weed", "/fp weedreload", "перечитать config/flpv/weed_config.json (цены торговца, заказы, лимит) и обновить доску");
      e(
         "range",
         "/fp range create <радиус>",
         "зона тира вокруг вас (2-100 блоков в сторону; высота: 8 вниз, 64 вверх): внутри оружейник выдаёт тестовое оружие"
      );
      e("range", "/fp range pos1", "первый угол тира там, где вы стоите (или pos1 <x y z>)");
      e("range", "/fp range pos2", "второй угол: тир создаётся между углами (или pos2 <x y z>)");
      e("range", "/fp range corners <от> <до>", "тир между двумя блоками (можно ~ ~ ~)");
      e("range", "/fp range remove <id|here>", "убрать тир по номеру или тот, где вы стоите (тестовое оружие у игроков пропадёт)");
      e("range", "/fp range list", "все тиры: номер, мир, границы");
      e("range", "/fp range info [id]", "тир по номеру или тот, где вы стоите: размер, сколько игроков внутри, сколько тестового оружия на сервере");
      e(
         "range",
         "/fp gunsmith spawn [имя] [red|blue]",
         "поставить оружейника там, куда вы смотрите (сторона только красит форму; оружие зависит от стороны игрока и прокачки)"
      );
      e("range", "/fp gunsmith remove", "убрать ближайшего оружейника (8 блоков)");
      e("range", "/fp gunsmith remove all", "убрать всех оружейников");
      e("range", "/fp gunsmith list", "оружейники: где стоят, в тире ли");
      e("range", "/fp gunsmith reload", "перечитать config/flpv/gunsmith.json (пауза, дистанция, проверка, операторы)");
      e("range", "/fp gunsmith clear <игрок>", "убрать у игрока тестовое оружие отовсюду");
      e("exam", "/fp exam npc [имя] [red|blue]", "поставить лицензиара там, куда вы смотрите (со стороной обслуживает только её, без — обе)");
      e("exam", "/fp exam remove", "убрать ближайшего лицензиара (8 блоков)");
      e("exam", "/fp exam remove all", "убрать всех лицензиаров");
      e("exam", "/fp exam list", "лицензиары и идущие экзамены");
      e("exam", "/fp exam info", "цены, места, старты, маршруты, готовность каждого экзамена");
      e("exam", "/fp exam reload", "перечитать config/flpv/licence_exams.json");
      e(
         "exam",
         "/fp exam spot weapon|drive|air [red|blue]",
         "старт экзамена там, где вы стоите; red|blue — место только этой стороны, без — общее (техника встанет носом туда, куда вы смотрите; мишени — в радиусе зоны от старта стрельбы)"
      );
      e(
         "exam",
         "/fp exam point drive|air|obstacle [red|blue]",
         "добавить точку маршрута там, где вы стоите (у ВВС кольцо на вашей высоте; у полосы первая точка — старт)"
      );
      e("exam", "/fp exam final drive|air|obstacle [red|blue]", "добавить последнюю точку: красный финиш (у ВВС — посадка на землю)");
      e("exam", "/fp exam undo drive|air|obstacle [red|blue]", "убрать последнюю точку маршрута");
      e("exam", "/fp exam point remove drive|air|obstacle [red|blue]", "убрать точку маршрута, ближайшую к вам (40 блоков); остальные сохраняют порядок");
      e("exam", "/fp exam spot remove weapon|drive|air [red|blue]", "убрать старт экзамена (со стороной: место стороны, она сдаёт на общем)");
      e("exam", "/fp exam clear drive|air|obstacle [red|blue]", "очистить маршрут");
      e("exam", "/fp exam show drive|air|obstacle [red|blue]", "показать себе метки маршрута на минуту");
      e("exam", "/fp exam radius weapon|drive|air|obstacle <блоки>", "радиус зоны экзамена (у маршрутов — коридор вокруг линии точек)");
      e("exam", "/fp exam price weapon|drive|air <$>", "цена экзамена (по умолчанию 240, 240, 400)");
      e(
         "housing",
         "/fp housing npc [red|blue] [имя]",
         "поставить управляющего жилыми зонами там, куда вы смотрите; red/blue - управляющий одной стороны: сдаёт только зоны своей стороны (и общие) в радиусе 100 чанков от себя, без стороны - любые зоны"
      );
      e("housing", "/fp housing remove", "убрать ближайшего управляющего (8 блоков)");
      e("housing", "/fp housing remove all", "убрать всех управляющих");
      e(
         "housing",
         "/fp housing area add <имя> <радиус> [red|blue|any]",
         "жилая зона: квадрат чанков вокруг вашего чанка (радиус в чанках, 0 = один чанк), сторона: red/blue снимают только её игроки"
      );
      e("housing", "/fp housing pos1", "угол 1 прямоугольника чанков (чанк, где вы стоите)");
      e("housing", "/fp housing pos2", "угол 2 прямоугольника чанков");
      e("housing", "/fp housing area create <имя> [red|blue|any]", "жилая зона по углам pos1..pos2");
      e("housing", "/fp housing area side <имя> <red|blue|any>", "сменить сторону жилой зоны");
      e("housing", "/fp housing plot add", "отметить участки под сдачу: прямоугольник pos1..pos2 или ваш чанк (без отметок сдаётся вся зона)");
      e("housing", "/fp housing plot remove", "снять отметку участков (дороги, дворы): pos1..pos2 или ваш чанк");
      e("housing", "/fp housing plot list", "участки под сдачу по зонам");
      e("housing", "/fp housing plot clear <зона>", "сбросить участки зоны: сдаётся вся зона");
      e("housing", "/fp housing area remove <имя>", "убрать жилую зону (сданные квартиры остаются до конца срока)");
      e("housing", "/fp housing area list", "жилые зоны");
      e("housing", "/fp housing list", "все квартиры: владелец, участок, срок, доверенные");
      e("housing", "/fp housing info", "цена, срок, управляющие, зоны, квартира под вами");
      e("housing", "/fp housing evict <игрок>", "выселить: квартира освобождается сразу, поставленные блоки убираются");
      e("housing", "/fp housing extend <игрок> <дни>", "продлить аренду игрока бесплатно");
      e("housing", "/fp housing price <$> [дни]", "цена аренды (по умолчанию 1000 $ за 3 дня)");
      e("housing", "/fp housing reload", "перечитать config/flpv/housing.json (цены, зоны, магазин)");
      e("exam", "/fp exam stop <игрок> [refund]", "остановить экзамен игрока: вещи и место вернутся (refund — с возвратом денег)");
      e("ugon", "/fp ugonka cooldown [минуты]", "через сколько минут точка ставит новую машину");
      e("ugon", "/fp ugonka rotate", "убрать невзломанные машины и выбрать новые точки (как в PAY DAY)");
      e("ugon", "/fp ugonka share [процент]", "на какой доле точек стоят машины (по умолчанию 40 %)");
      e("players", "/pay dollar <игрок> <сумма>", "передать доллары");
      e("players", "/pay material <игрок> <число>", "передать трофеи (старая форма /paymat <число> <игрок> работает)");
      e("players", "/pay dollars <игрок> <сумма>", "то же, что /pay dollar");
      e("players", "/pay money <игрок> <сумма>", "то же, что /pay dollar");
      e("players", "/pay materials <игрок> <число>", "то же, что /pay material");
      e("players", "/pay mat <игрок> <число>", "то же, что /pay material");
      e("players", "/paymat <число> <игрок>", "то же, что /pay material (старая запись)");
      e("players", "/donatemat <число>", "отдать трофеи в запас стороны");
      e("players", "/donatemoney <сумма>", "отдать доллары в казну стороны");
      e("players", "/myid [игрок]", "показать ID игрока");
      e("players", "/report", "обращения к администрации");
      e("players", "/ticket", "то же самое");
      e("players", "/podpis <игрок> <задание>", "подписать чужое задание на повышение");
      e("players", "/otchet [игрок]", "отчётная книга");
      e("players", "/n <текст>", "НРП-чат: голубым, с ником, в радиусе 60 блоков (мут тоже глушит)");
      e("players", "/reportbook [игрок]", "то же самое");
      e(
         "moderation",
         "/fp sideclose <red|blue> <часы>",
         "закрыть набор новичков в сторону на N часов (поверх правила перевеса), до какого времени МСК видно в меню выбора"
      );
      e("moderation", "/fp sideopen <red|blue>", "снять ручное закрытие стороны");
      e("moderation", "/maintenance on [причина]", "тех.работы: закрыть сервер для всех, кроме операторов (через 10 с)");
      e("moderation", "/maintenance off", "тех.работы закончены: сервер открыт");
      e("moderation", "/broadcast <текст>", "объявление всему серверу");
      e("moderation", "/jail <ник> <время> <причина>", "посадить в КПЗ стороны игрока: время 30 / 30m / 2h / 1d, причина видна всем");
      e("moderation", "/unjail <ник>", "выпустить из КПЗ досрочно; кто не в сети, выйдет при входе, а срок от /jailoff отменится");
      e("moderation", "/jailoff <ник> <время> <причина>", "игроку не в сети: сядет в КПЗ, как только зайдёт (отменить: /unjailoff <ник>)");
      e("moderation", "/unjailoff <ник>", "отменить срок, который ждёт входа игрока");
      e("moderation", "/banoff <ник> <время> <причина>", "бан игрока не в сети: 30m / 2h / 3d / 1w / perm (навсегда)");
      e("moderation", "/muteoff <ник> <время> <причина>", "мут игрока не в сети: 30m / 2h / 3d / 1w / perm (навсегда)");
      e("moderation", "/tempban <ник> <время> <причина>", "бан на время: 30m / 2h / 3d; причину и срок игрок видит при попытке зайти");
      e("moderation", "/invsee <ник>", "инвентарь игрока в сети: смотреть, забирать и класть вещи (клик, Shift, цифры); всё пишется в журнал");
      e("moderation", "/admchat <текст> (/ac)", "чат только для операторов");
      e("moderation", "/fp media give|take|list <ник>", "роль MEDIA: только метка [MEDIA] в табе и чате, прав не даёт");
      e("moderation", "/skills set <ник> machine|mine|ugon <число>", "поставить счётчик навыка");
      e("moderation", "/warn <ник> <причина>", "предупреждение (5/5 — бан на 12 часов)");
      e("moderation", "/warn list [страница]", "все, у кого есть предупреждения");
      e("moderation", "/warn list <ник>", "предупреждения игрока, можно часть ника");
      e("moderation", "/unwarn <ник> [номер|all]", "снять предупреждение (без номера последнее, all все)");
      e("moderation", "/ban <ник> [время] [причина]", "бан: 30m, 12h, 3d, 1w; без времени — навсегда");
      e("moderation", "/fp watch <игрок>", "оператору: стать наблюдателем и смотреть глазами игрока (кнопка в тревоге античита)");
      e("moderation", "/unban <ник>", "снять бан (и ванильный тоже)");
      e("moderation", "/mute <ник> [время] [причина]", "мут чата и голоса (по умолчанию 60 мин.)");
      e("moderation", "/unmute <ник>", "снять мут");
      e("moderation", "/fp restart status", "ежедневный перезапуск: вкл., когда следующий");
      e("moderation", "/fp restart now <секунды>", "перезапустить сервер через N секунд (с предупреждениями и отсчётом)");
      e("moderation", "/fp restart cancel today", "отменить ближайший перезапуск (по команде или сегодняшний ежедневный)");
      e("moderation", "/fp restart on|off", "включить / выключить ежедневный перезапуск");
      e("moderation", "/fp restart in <минуты> [причина]", "перезапуск через N минут: у всех таймер сверху экрана");
      e("moderation", "/fp restart at <ЧЧ:ММ> [причина]", "перезапуск в указанное время по Москве (сегодня или завтра)");
      e("moderation", "/fp shutdown", "что запланировано: перезапуск / отключение, когда");
      e("moderation", "/fp shutdown in <минуты> [причина]", "отключить сервер через N минут: таймер у всех, предупреждения, сохранение");
      e("moderation", "/fp shutdown at <ЧЧ:ММ> [причина]", "отключить сервер в указанное время по Москве");
      e("moderation", "/fp shutdown cancel", "отменить отключение / перезапуск по команде");
      e("areas", "/fp smoke <время> <сила 1-4> [x y z]", "дым и огонь горящей нефтяной скважины (время: 30s, 10m, 2h или 0 — пока не потушат)");
      e("areas", "/fp smoke list", "все пожары мира: где, сила, сколько осталось");
      e("areas", "/fp smoke off [радиус]", "потушить пожары рядом (16 м) или в радиусе");
      e("areas", "/fp smoke off all", "потушить все пожары мира");
      e("areas", "/fp smoke remove <id>", "потушить один пожар по номеру из списка");
      e(
         "areas",
         "/fp oilfires",
         "горящие скважины в полях: 5 шт. на 30 мин раз в 1,5 ч (земля 52-56, не в городе, не на зонах и чужих квадратах) — где горят, когда следующие"
      );
      e("areas", "/fp oilfires on", "включить горящие скважины в полях");
      e("areas", "/fp oilfires off", "выключить и потушить текущие");
      e("areas", "/fp oilfires now", "зажечь новые сейчас");
      e("areas", "/fp oilfires stop", "потушить текущие (следующие по расписанию)");
      e("areas", "/fp oilfires count <n>", "сколько скважин горит за раз (по умолчанию 5)");
      e("convoy", "/fp convoy", "конвои: включены ли, по сторонам интервал, классы и точки (когда следующий), какие идут сейчас");
      e("convoy", "/fp convoy list", "то же, что /fp convoy: сводка по сторонам и идущим конвоям");
      e("convoy", "/fp convoy class add <side> <имя>", "создать класс конвоя стороны usa или isil (имя в кавычках, если с пробелом или по-русски)");
      e("convoy", "/fp convoy class remove <side> <класс>", "удалить класс (точки, которые его слали, снова берут классы по кругу)");
      e("convoy", "/fp convoy class edit <side> <класс> hp <число>", "HP каждого бота класса (по умолчанию 15)");
      e(
         "convoy",
         "/fp convoy class edit <side> <класс> crate <true|false>",
         "класс везёт ящик конвоя в одной случайной небронированной машине (по умолчанию да)"
      );
      e("convoy", "/fp convoy class list <side>", "классы стороны: машины по местам колонны, ботов в каждой, HP бота");
      e(
         "convoy",
         "/fp convoy class vehicle add <side> <класс> <место> <ботов> <модель IVF>",
         "добавить новую машину в класс: место 1 = голова колонны, ботов не больше мест в машине"
      );
      e(
         "convoy",
         "/fp convoy class vehicle grab <side> <класс> <место> <ботов>",
         "добавить в класс машину IVF, в которой вы сидите или на которую смотрите (цвет, комплекты и состояние сохраняются)"
      );
      e("convoy", "/fp convoy class vehicle remove <side> <класс> <место>", "убрать машину с места из класса");
      e("convoy", "/fp convoy spawn add <side> <имя>", "точка спавна конвоя на вашем месте (до 4 на сторону)");
      e("convoy", "/fp convoy spawn remove <side> <имя>", "удалить точку спавна (идущий с неё конвой убирается)");
      e("convoy", "/fp convoy spawn list <side>", "точки стороны: место, маршрут, класс, когда следующий конвой");
      e("convoy", "/fp convoy spawn class <side> <имя> <класс|auto>", "какой класс шлёт точка (auto: классы стороны по кругу)");
      e("convoy", "/fp convoy spawn on <side> <имя>", "включить точку спавна");
      e("convoy", "/fp convoy spawn off <side> <имя>", "выключить точку спавна");
      e("convoy", "/fp convoy route add <side> <точка>", "добавить на маршрут точки спавна ваше место (ставьте точки по пути, по порядку)");
      e("convoy", "/fp convoy route clear <side> <точка>", "очистить маршрут точки спавна");
      e("convoy", "/fp convoy route show <side> <точка>", "точки маршрута и его длина");
      e(
         "convoy",
         "/fp convoy start <side> [точка]",
         "запустить конвой сейчас; отсчёт интервала точки идёт заново от запуска; без точки берётся первая свободная"
      );
      e("convoy", "/fp convoy stop <id|all|usa|isil>", "убрать конвой по id из /fp convoy, все или все одной стороны");
      e("convoy", "/fp convoy interval <side> <часов>", "как часто стороне идти конвою (по умолчанию 2 ч, от последнего спавна точки)");
      e("convoy", "/fp convoy on [side]", "включить конвои (всех или одной стороны)");
      e("convoy", "/fp convoy off [side]", "выключить конвои и убрать идущие (всех или одной стороны)");
      e("convoy", "/fp convoy reload", "перечитать config/flpv/convoys.json (идущие конвои не трогает)");
      e("points", "/fp pass", "батлпасс: сезон, сколько игроков, у скольких куплен пропуск, сколько дней осталось");
      e("points", "/fp pass xp <ник> <число>", "дать игроку опыт батлпасса");
      e("points", "/fp pass give <ник>", "выдать игроку сезонный пропуск бесплатно");
      e("points", "/fp pass newseason", "начать новый сезон батлпасса: уровни и пропуска с нуля (с новым вайпом это происходит само)");
      e("points", "/fp pass reload", "перечитать config/flpv/battle_pass.json (награды, цены, опыт за уровень)");
      e("points", "/fp helicrash", "падение грузового Ми-8 (случайное событие): что сейчас, где борт или обломки, когда следующий");
      e("points", "/fp helicrash now", "пустить вертолёт сейчас: найдёт поле, пролетит, загорится и упадёт с ящиком и охраной");
      e("points", "/fp helicrash stop", "снять событие: борт в воздухе, охрану и нетронутый ящик убрать");
      e("points", "/fp helicrash on", "включить падение вертолёта по расписанию");
      e("points", "/fp helicrash off", "выключить падение вертолёта по расписанию");
      e("points", "/fp helicrash reload", "перечитать config/flpv/heli_crash.json (груз, охрана, частота, квадраты)");
      e("points", "/fp raiders", "мародёры активного квадрата: включены ли, квадрат, сколько живых и тел, когда следующая группа");
      e("points", "/fp raiders status", "то же, что /fp raiders: сводка по мародёрам");
      e("points", "/fp raiders on", "включить мародёров в активном квадрате захвата (config/flpv/square_bots.json)");
      e("points", "/fp raiders off", "выключить мародёров и убрать живых (тела остаются до срока)");
      e("points", "/fp raiders wave", "выпустить группу сейчас: в активном квадрате, далеко от игроков, с наградой и лутом");
      e("points", "/fp raiders spawn [число]", "тестовые мародёры перед вами (1-4): без награды и без лута");
      e("points", "/fp raiders clear", "убрать всех загруженных мародёров и их тела");
      e("points", "/fp raiders reload", "перечитать config/flpv/square_bots.json");
      e("moderation", "/fp glow", "подсветка игроков цветом стороны (вкл / выкл)");
      e("moderation", "/fp glow on", "включить подсветку игроков цветом стороны");
      e("moderation", "/fp glow off", "выключить подсветку игроков");
      e("moderation", "/setwarp <имя>", "поставить варп там, где стоите (то же имя: перенести); имя можно по-русски");
      e("moderation", "/warp <имя>", "перенестись на варп");
      e("moderation", "/az", "в админ-зону (-1105 64 -6436); перенести её: /setwarp az");
      e("moderation", "/warplist", "все варпы: клик по строке переносит");
      e("moderation", "/delwarp <имя>", "удалить варп");
      e("moderation", "/nickoff", "скрыть ники игроков над головами и в подсказках (только у вас, сохраняется)");
      e("moderation", "/nickon", "снова показать ники игроков");
      e("moderation", "/fp afk", "кто AFK и сколько минут");
      e("moderation", "/fp patch clear <игрок>", "стереть рисунок донат-патча игрока («ПАТЧ»), срок остаётся");
   }

   private record Entry(String section, String usage, String text) {
      boolean alias() {
         String var1 = this.text.toLowerCase(Locale.ROOT);
         return var1.contains("то же ")
            || var1.contains("то же самое")
            || var1.contains("старая запись")
            || var1.contains("старые точки")
            || var1.contains("старые точки:")
            || var1.contains("короткая запись")
            || var1.contains("другая запись")
            || var1.contains("бывшие /kpkmap")
            || var1.contains("(старая")
            || var1.contains("без слова factory")
            || var1.contains("то же, что");
      }

      String[] words() {
         ArrayList<String> var1 = new ArrayList<>();

         for (String var5 : this.usage.split(" ")) {
            if (!var5.isEmpty()) {
               if (var5.startsWith("<") || var5.startsWith("[")) {
                  break;
               }

               var1.add(var5.startsWith("/") ? var5.substring(1) : var5);
            }
         }

         if (!var1.isEmpty() && ((String)var1.get(0)).equals("fp")) {
            var1.remove(0);
         }

         return var1.toArray(new String[0]);
      }

      String suggestion() {
         StringBuilder var1 = new StringBuilder("/");

         for (String var5 : this.usage.substring(1).split(" ")) {
            if (var5.startsWith("<") || var5.startsWith("[")) {
               break;
            }

            var1.append(var5.contains("|") ? var5.substring(0, var5.indexOf(124)) : var5).append(' ');
         }

         return var1.toString();
      }
   }

   private record Section(String id, String title) {
   }
}
