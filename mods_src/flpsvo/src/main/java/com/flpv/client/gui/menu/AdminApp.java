package com.flpv.client.gui.menu;

import com.flpv.client.FLPVVersionClient;
import com.flpv.client.gui.economy.FLPVFactoryClient;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.Calm;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.network.AdminActionC2SPacket;
import com.flpv.network.FLPVAdminLogRequestC2SPacket;
import com.flpv.network.FLPVFactorySyncS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.OpenAdminPanelS2CPacket;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogQuery;
import com.flpv.server.admin.FLPVLogTypes;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class AdminApp extends AdminSheet {
   private static final String[] SECTIONS = new String[]{"Игроки", "Завод", "Журнал", "Фракции", "Креатив", "Подозрения", "Конвои"};
   private static final String[] TABS = new String[]{"tab:0", "tab:1", "tab:2", "tab:3", "tab:4", "tab:5", "tab:6"};
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm:ss").withZone(MOSCOW);
   private final List<OpenAdminPanelS2CPacket.AdminPlayerSummary> all = new ArrayList<>();
   private final List<OpenAdminPanelS2CPacket.AdminPlayerSummary> visible = new ArrayList<>();
   private final Map<String, List<FLPVActionLog.Entry>> logs = new HashMap<>();
   private final AppWindow.Field search = new AppWindow.Field("Поиск по нику", 32);
   private final AppWindow.Field amount = new AppWindow.Field("0", 10);
   private final AppWindow.Field logFilter = new AppWindow.Field("Ник, действие или слово", 32);
   private int fCat = FLPVLogTypes.Cat.ALL_MASK;
   private int fSign;
   private int fSort;
   private int fCur;
   private int sentSig;
   private final Map<String, AdminApp.SumSig> summaries = new HashMap<>();
   private final Map<String, AdminApp.Cached> viewCache = new HashMap<>();
   private final Set<String> opened = new HashSet<>();
   private float flowX;
   private float flowY;
   private float flowX0;
   private float flowX1;
   private float flowH;
   private String selectedName;
   private String lastQuery = "";
   private int section;
   private int listScroll;
   private int bottomScroll;
   private int bottomTab;
   private int zoneScroll;
   private int machineScroll;
   private int pointScroll;
   private int journalScroll;
   private String selectedZone;
   private final AppWindow.Field renameField = new AppWindow.Field("Новое название", 24);
   private String selectedFaction;
   private int factionScroll;
   private int memberScroll;
   private String disbandArmed;
   private long disbandArmedAt;
   private long lastFactionRequest;
   private String deleteArmed;
   private long deleteArmedAt;
   private long lastLogRequest;
   private int creativeId = -1;
   private int creativeScroll;
   private int creativeLineScroll;
   private long lastCreativeRequest;
   private long lastLinesRequest;
   private final AppWindow.Field creativeFilter = new AppWindow.Field("Поиск по нику", 32);
   private int convoySide;
   private int convoyClassScroll;
   private int convoyLiveScroll;
   private String convoySel;
   private String convoyArmed;
   private long lastConvoyRequest;
   private long convoyArmedAt;
   private final AppWindow.Field convoyName = new AppWindow.Field("Имя точки или состава", 32);
   public static String focusName;
   private int purse;
   private static final String[] STATS = new String[]{"Убийства", "Смерти", "Победы", "У/С", "В игре"};
   private static final float LIST = 48.0F;
   private static final String[] CURRENCIES = new String[]{"", "$", "троф", "FP"};
   private static final String[] CURRENCY_NAMES = new String[]{"все", "$", "трофеи", "FP"};
   private static final DateTimeFormatter TIME_FULL = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(MOSCOW);
   private static final int ALL_CATS = FLPVLogTypes.Cat.ALL_MASK;
   private static final String[] SORTS = new String[]{"Новые", "Старые", "Крупный приход", "Крупный расход"};
   private static final String[] SUM_NAMES = new String[]{" $", " троф.", " FP"};
   private static final String[] JOURNAL_COLUMNS = new String[]{"Время, МСК", "Кто", "Кому или где", "Действие", "Сумма", "Подробности"};
   private static final String[] SUSPICION_COLUMNS = new String[]{"Время, МСК", "Игрок", "Где замечено", "Что"};

   public AdminApp(Runnable var1, List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var2) {
      super(var1);
      this.amount.numeric = true;
      this.convoyName.player = true;
      this.amount.set("100");
      if (var2 != null) {
         this.all.addAll(var2);
      }

      this.rebuild();
      if (this.selectedName == null && !this.visible.isEmpty()) {
         this.selectedName = this.visible.get(0).name();
      }

      this.applyFocus();
   }

   public void updatePlayers(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var1) {
      this.all.clear();
      if (var1 != null) {
         this.all.addAll(var1);
      }

      this.rebuild();
      this.lastLogRequest = 0L;
      this.applyFocus();
   }

   private void applyFocus() {
      String var1 = focusName;
      if (var1 != null && !var1.isBlank()) {
         focusName = null;
         this.section = 0;
         this.bottomTab = 0;
         this.listScroll = 0;
         this.bottomScroll = 0;
         this.search.set(var1);
         this.rebuild();

         for (OpenAdminPanelS2CPacket.AdminPlayerSummary var3 : this.visible) {
            if (var1.equalsIgnoreCase(var3.name())) {
               this.selectedName = var3.name();
            }
         }

         if (this.selectedName == null && !this.visible.isEmpty()) {
            this.selectedName = this.visible.get(0).name();
         }

         this.lastLogRequest = 0L;
      }
   }

   public String selectedName() {
      return this.selectedName;
   }

   public int visibleCount() {
      return this.visible.size();
   }

   public String visibleName(int var1) {
      return var1 >= 0 && var1 < this.visible.size() ? this.visible.get(var1).name() : null;
   }

   public int section() {
      return this.section;
   }

   public int bottomTab() {
      return this.bottomTab;
   }

   public void onLog(String var1, List<FLPVActionLog.Entry> var2) {
      this.onLog(var1, var2, null, 0);
   }

   public void onLog(String var1, List<FLPVActionLog.Entry> var2, FLPVLogQuery.Summary var3, int var4) {
      if (var1 != null) {
         String var5 = var1.toLowerCase(Locale.ROOT);
         if (var4 == 0 || "!".equals(var5) || var4 == this.query().signature()) {
            this.logs.put(var5, var2 == null ? List.of() : var2);
            if (var3 != null) {
               this.summaries.put(var5, new AdminApp.SumSig(var3, var4));
            } else {
               this.summaries.remove(var5);
            }

            this.viewCache.remove(var5);
         }
      }
   }

   private void rebuild() {
      this.visible.clear();
      String var1 = this.search.text.trim().toLowerCase(Locale.ROOT);
      this.lastQuery = var1;

      for (OpenAdminPanelS2CPacket.AdminPlayerSummary var3 : this.all) {
         if (var1.isEmpty() || var3.name() != null && var3.name().toLowerCase(Locale.ROOT).contains(var1)) {
            this.visible.add(var3);
         }
      }

      this.visible
         .sort(
            Comparator.<OpenAdminPanelS2CPacket.AdminPlayerSummary, Boolean>comparing(var0 -> !var0.online())
               .thenComparing(var0 -> var0.name() == null ? "" : var0.name().toLowerCase(Locale.ROOT))
         );
      if (this.selectedName != null && this.all.stream().noneMatch(var1x -> this.selectedName.equalsIgnoreCase(var1x.name()))) {
         this.selectedName = this.visible.isEmpty() ? null : this.visible.get(0).name();
      }
   }

   private OpenAdminPanelS2CPacket.AdminPlayerSummary current() {
      if (this.selectedName == null) {
         return null;
      } else {
         for (OpenAdminPanelS2CPacket.AdminPlayerSummary var2 : this.all) {
            if (this.selectedName.equalsIgnoreCase(var2.name())) {
               return var2;
            }
         }

         return null;
      }
   }

   private void requestLog(String var1) {
      if (var1 != null) {
         this.lastLogRequest = System.currentTimeMillis();
         FLPVLogQuery.Query var2 = this.query();
         this.sentSig = var2.signature();
         FLPVNetwork.sendToServerSafe(new FLPVAdminLogRequestC2SPacket(var1, var2, "!".equals(var1) ? 0 : this.sentSig));
      }
   }

   private void act(String var1, String var2, int var3) {
      OpenAdminPanelS2CPacket.AdminPlayerSummary var4 = this.current();
      if (var4 != null) {
         FLPVNetwork.sendToServerSafe(new AdminActionC2SPacket(var4.name(), var1, var2, var3));
      }
   }

   private void command(String var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null) {
         var2.player.connection.sendCommand(var1);
      }
   }

   private int amountValue() {
      if (this.amount.text.isEmpty()) {
         return -1;
      } else {
         try {
            return (int)Math.min(Long.parseLong(this.amount.text), 1000000000L);
         } catch (NumberFormatException var2) {
            return -1;
         }
      }
   }

   @Override
   protected void update(float var1) {
      if (!this.search.text.trim().toLowerCase(Locale.ROOT).equals(this.lastQuery)) {
         this.rebuild();
         this.listScroll = 0;
      }

      long var2 = System.currentTimeMillis();
      if (this.section == 3 && var2 - this.lastFactionRequest > 3000L) {
         this.lastFactionRequest = var2;
         AppsClient.send("admf", 1);
         if (this.selectedFaction != null && this.selectedFaction.startsWith("org:")) {
            AppsClient.send("admf", 3, var1x -> var1x.writeUtf(this.selectedFaction, 40));
         }
      }

      if (this.section == 4 && var2 - this.lastCreativeRequest > 3000L) {
         this.lastCreativeRequest = var2;
         AppsClient.send("admc", 1);
      }

      if (this.section == 4 && this.creativeId >= 0 && var2 - this.lastLinesRequest > 3000L) {
         this.lastLinesRequest = var2;
         int var4 = this.creativeId;
         AppsClient.send("admc", 2, var1x -> var1x.writeVarInt(var4));
      }

      if (this.section == 6 && var2 - this.lastConvoyRequest > 2500L) {
         this.lastConvoyRequest = var2;
         AppsClient.send("cvy", 1);
      }

      boolean var5 = (this.section == 0 || this.section == 2) && this.query().signature() != this.sentSig && var2 - this.lastLogRequest > 250L;
      if (var2 - this.lastLogRequest > 4000L || var5) {
         if (this.section == 2) {
            this.requestLog("*");
         } else if (this.section == 5) {
            this.requestLog("!");
         } else if (this.section == 0 && this.current() != null) {
            this.requestLog(this.current().name());
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (!this.hasFocus(this.search)
         && !this.hasFocus(this.amount)
         && !this.hasFocus(this.logFilter)
         && !this.hasFocus(this.renameField)
         && !this.hasFocus(this.creativeFilter)
         && !this.hasFocus(this.convoyName)) {
         return false;
      } else {
         this.focus(null);
         return true;
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 16.0F;
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (super.keyPressed(var1, var2, var3)) {
         return true;
      } else if (!this.capturesKeyboard() && this.section == 0 && !this.visible.isEmpty()) {
         if (var1 != 265 && var1 != 264) {
            return false;
         } else {
            int var4 = 0;

            for (int var5 = 0; var5 < this.visible.size(); var5++) {
               if (this.selectedName != null && this.selectedName.equalsIgnoreCase(this.visible.get(var5).name())) {
                  var4 = var5;
               }
            }

            var4 = Math.max(0, Math.min(this.visible.size() - 1, var4 + (var1 == 265 ? -1 : 1)));
            this.selectedName = this.visible.get(var4).name();
            this.bottomScroll = 0;
            this.requestLog(this.selectedName);
            return true;
         }
      } else {
         return false;
      }
   }

   private static String playtime(int var0) {
      return var0 / 3600 + " ч " + var0 % 3600 / 60 + " мин";
   }

   private static String shortTime(int var0) {
      int var1 = var0 / 3600;
      return var1 > 0 ? var1 + " ч" : var0 / 60 + " м";
   }

   private static boolean contains(String var0, String var1) {
      return var0 != null && var0.toLowerCase(Locale.ROOT).contains(var1);
   }

   private void switchSection(int var1) {
      this.section = var1;
      this.lastLogRequest = 0L;
      this.lastFactionRequest = 0L;
      this.lastCreativeRequest = 0L;
      this.lastLinesRequest = 0L;
      this.lastConvoyRequest = 0L;
      this.journalScroll = 0;
      this.focus(null);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header();
      float var1 = 78.0F;
      float var2 = this.H - 18.0F;
      String var3 = FLPVVersionClient.problem();
      if (!var3.isEmpty()) {
         this.fill(22.0F, var1 - 6.0F, this.W - 22.0F, var1 + 24.0F, -14019053);
         this.fill(22.0F, var1 - 6.0F, 25.0F, var1 + 24.0F, -2070182);
         this.put(var3 + ": часть кнопок не сработает", 40.0F, var1 + 9.0F, 16.0F, this.W - 44.0F - 36.0F, -2070182, 0);
         var1 += 36.0F;
      }

      switch (this.section) {
         case 1:
            this.factoryTab(var1, var2);
            break;
         case 2:
            this.journalTab(var1, var2);
            break;
         case 3:
            this.factionsTab(var1, var2);
            break;
         case 4:
            this.creativeTab(var1, var2);
            break;
         case 5:
            this.suspicionTab(var1, var2);
            break;
         case 6:
            this.convoyTab(var1, var2);
            break;
         default:
            this.playersTab(var1, var2);
      }

      if (this.section == 3) {
         this.answer(AdminFactionsState.message(), AdminFactionsState.messageOk());
      } else if (this.section == 6) {
         this.answer(AdminConvoyState.message(), AdminConvoyState.messageOk());
      } else {
         this.answer("", true);
      }
   }

   private void header() {
      float var1 = this.headline("Администратор");
      float var2 = this.cross();
      int var3 = 0;

      for (OpenAdminPanelS2CPacket.AdminPlayerSummary var5 : this.all) {
         if (var5.online()) {
            var3++;
         }
      }

      var2 = this.headValue(var3 + " / " + this.all.size(), "в сети", -1055018, var2);
      this.words(SECTIONS, TABS, this.section, this::switchSection, var1, var2);
   }

   private void playersTab(float var1, float var2) {
      float var3 = this.W - 44.0F;
      float var4 = Math.max(250.0F, Math.min(320.0F, var3 * 0.24F));
      float var5 = Math.max(330.0F, Math.min(450.0F, var3 * 0.33F));
      float var6 = 22.0F;
      float var7 = var6 + var4;
      float var8 = var7 + 12.0F;
      float var9 = this.W - 22.0F - var5 - 12.0F;
      float var10 = var9 + 12.0F;
      float var11 = this.W - 22.0F;
      this.playerList(var6, var1, var7, var2);
      OpenAdminPanelS2CPacket.AdminPlayerSummary var12 = this.current();
      if (var12 == null) {
         this.panel(var8, var1, var11, var2);
         this.empty(this.all.isEmpty() ? "Список игроков пуст: сервер не прислал данные" : "Выберите игрока из списка слева", var8, var1, var11, var2);
      } else {
         float var13 = 96.0F;
         float var14 = 70.0F;
         float var15 = 42.0F;
         this.playerCard(var8, var1, var9, var1 + var13, var12);
         float var16 = var2 - var15 - 12.0F;
         float var17 = var16 - var14;
         float var18 = var1 + var13 + 12.0F;
         float var19 = var17 - 12.0F;
         this.panel(var8, var18, var9, var19);
         this.title("Баланс", var8 + 18.0F, var18 + 31.0F);
         float var20 = var9 - 16.0F;
         float var21 = var20 - 150.0F;
         this.textMid("Количество", var21 - 12.0F, var18 + 31.0F, 15.0F, -6056318, 2);
         this.field(this.amount, var21, var18 + 11.0F, var20, var18 + 51.0F, 17.0F, -1055018, -8227222, -15790838, -13423838, -998837);
         this.mark("amount", var21, var18 + 11.0F, var20, var18 + 51.0F);
         float var22 = var18 + 62.0F;
         float var23 = (var19 - var22 - 4.0F) / 3.0F;
         this.purse(
            0,
            "dollar",
            "Доллары",
            money(var12.dollars()) + " $",
            var8,
            var22,
            var9,
            var22 + var23,
            false,
            "add:DOLLARS",
            "remove:DOLLARS",
            "set:DOLLARS",
            (var1x, var2x) -> this.act(var1x + "DOLLARS", "", var2x)
         );
         this.purse(
            1,
            "trophy",
            "Трофеи",
            money(var12.materials()) + " / 1 000",
            var8,
            var22 + var23,
            var9,
            var22 + 2.0F * var23,
            false,
            "add:MATERIALS",
            "remove:MATERIALS",
            "set:MATERIALS",
            (var1x, var2x) -> this.act(var1x + "MATERIALS", "", var2x)
         );
         this.purse(
            2,
            "coin",
            "FP",
            money(var12.coins()),
            var8,
            var22 + 2.0F * var23,
            var9,
            var22 + 3.0F * var23,
            false,
            "add:COINS",
            "remove:COINS",
            "set:COINS",
            (var1x, var2x) -> this.act(var1x + "COINS", "", var2x)
         );
         this.stats(var8, var17, var9, var16, var12);
         boolean var24 = var12.ssoAccess();
         this.btn(
            var24 ? "Забрать права ССО" : "Выдать права ССО",
            var8,
            var2 - var15,
            var9,
            var2,
            var24 ? 2 : 1,
            16.0F,
            "sso",
            () -> this.act("TOGGLE_SSO", "", var24 ? 0 : 1)
         );
         this.bottomPanel(var10, var1, var11, var2, var12);
      }
   }

   private void purse(
      int var1,
      String var2,
      String var3,
      String var4,
      float var5,
      float var6,
      float var7,
      float var8,
      boolean var9,
      String var10,
      String var11,
      String var12,
      AdminApp.PurseAct var13
   ) {
      this.rule(var5 + 1.0F, var6, var7 - 1.0F);
      if (this.over(var5, var6, var7, var8)) {
         this.purse = var1;
      }

      int var14 = this.amountValue();
      boolean var15 = var14 > 0 || var9 && var14 == 0;
      float var16 = var8 - 14.0F;
      float var17 = var16 - 40.0F;
      float var18 = (var6 + var17) / 2.0F + 2.0F;
      float var19 = var5 + 18.0F;
      float var20 = var7 - 16.0F;
      float var21 = (var20 - var19 - 16.0F) / 3.0F;
      this.icon(var2, var19 + 10.0F, var18, 20.0F, -2307672);
      this.textMid(var3, var19 + 32.0F, var18, 17.0F, -6056318, 0);
      this.put(var4, var20, var18, 24.0F, var20 - var19 - 48.0F - this.tw(var3, 17.0F), -1055018, 2);
      String var22 = var14 >= 0 && !(this.tw("Установить " + money(var14), 14.0F) > var21 - 16.0F) ? " " + money(var14) : "";
      this.btn("Выдать" + var22, var19, var17, var19 + var21, var16, !var15 ? 3 : (this.purse == var1 ? 0 : 1), 15.0F, var10, () -> var13.go("ADD_", var14));
      this.btn(
         "Забрать" + var22, var19 + var21 + 8.0F, var17, var19 + 2.0F * var21 + 8.0F, var16, var15 ? 2 : 3, 15.0F, var11, () -> var13.go("REMOVE_", var14)
      );
      this.btn("Установить" + var22, var19 + 2.0F * var21 + 16.0F, var17, var20, var16, var14 >= 0 ? 1 : 3, 15.0F, var12, () -> var13.go("SET_", var14));
   }

   private void playerList(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4);
      this.field(this.search, var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var2 + 52.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
      this.mark("search", var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var2 + 52.0F);
      float var5 = var2 + 62.0F;
      float var6 = var4 - 10.0F;
      float var7 = 60.0F;
      if (this.visible.isEmpty()) {
         this.empty(this.all.isEmpty() ? "Нет данных" : "Никого не найдено", var1, var5, var3, var6);
      } else {
         int var8 = Math.max(1, (int)((var6 - var5) / var7));
         this.listScroll = clamp(this.listScroll, this.visible.size() - var8);
         this.wheel(var1, var5, var3, var6, var1x -> this.listScroll -= var1x);
         float var9 = this.glide(9001, this.listScroll);
         this.clip(var1 + 6.0F, var5, var3 - 6.0F, var6);

         for (int var10 = (int)var9; var10 < this.visible.size() && var5 + (var10 - var9) * var7 < var6; var10++) {
            OpenAdminPanelS2CPacket.AdminPlayerSummary var11 = this.visible.get(var10);
            float var12 = var5 + (var10 - var9) * var7;
            float var13 = var12 + var7 - 6.0F;
            float var14 = var1 + 12.0F;
            float var15 = var3 - 16.0F;
            boolean var16 = this.selectedName != null && this.selectedName.equalsIgnoreCase(var11.name());
            String var17 = var11.name();
            this.row(var14, var12, var15, var13, var16, "player:" + var17, () -> {
               this.selectedName = var17;
               this.bottomScroll = 0;
               this.requestLog(var17);
            });
            this.face(var17, var14 + 9.0F, var12 + 9.0F, 36.0F, var11.online());
            float var18 = var14 + 56.0F;
            float var19 = var15 - var18 - 10.0F;
            this.put(var17, var18, var12 + 18.0F, 17.0F, var19 - 14.0F, var16 ? -998837 : (var11.online() ? -1055018 : -6056318), 0);
            if (var11.online()) {
               this.lamp(var15 - 13.0F, var12 + 18.0F, -7552913);
            }

            String var20 = money(var11.dollars()) + " $";
            String var21 = var20 + "  ·  " + var11.materials() + " троф.";
            String var22 = var21 + "  ·  " + var11.coins() + " FP";
            this.put(this.tw(var22, 13.0F) <= var19 ? var22 : (this.tw(var21, 13.0F) <= var19 ? var21 : var20), var18, var12 + 38.0F, 13.0F, var19, -8227222, 0);
         }

         this.unclip();
         this.bar(var3 - 9.0F, var5, var6, var9, this.visible.size(), var8);
      }
   }

   private void playerCard(float var1, float var2, float var3, float var4, OpenAdminPanelS2CPacket.AdminPlayerSummary var5) {
      this.panel(var1, var2, var3, var4);
      float var6 = 64.0F;
      this.face(var5.name(), var1 + 16.0F, var2 + 16.0F, var6, var5.online());
      float var7 = var1 + 16.0F + var6 + 18.0F;
      float var8 = var3 - var7 - 14.0F;
      this.put(var5.name(), var7, var2 + 27.0F, 25.0F, var8, -1055018, 0);
      this.lamp(var7 + 4.0F, var2 + 53.0F, var5.online() ? -7552913 : -8227222);
      String var9 = var5.online() ? "в сети" : "не в сети";
      this.textMid(var9, var7 + 17.0F, var2 + 52.0F, 15.0F, var5.online() ? -7552913 : -6056318, 0);
      String var10 = "BLUE".equals(var5.team()) ? "НАТО" : ("RED".equals(var5.team()) ? "Россия" : "без стороны");
      this.textMid("·  " + var10 + (var5.ssoAccess() ? "  ·  права ССО" : ""), var7 + 17.0F + this.tw(var9, 15.0F) + 9.0F, var2 + 52.0F, 15.0F, -6056318, 0);
      String var11 = var5.uuid() != null && !var5.uuid().isEmpty() ? var5.uuid().substring(0, Math.min(8, var5.uuid().length())) : "";
      this.put("В игре " + playtime(var5.playtimeSeconds()) + (var11.isEmpty() ? "" : "  ·  UUID " + var11), var7, var2 + 75.0F, 15.0F, var8, -8227222, 0);
   }

   private void stats(float var1, float var2, float var3, float var4, OpenAdminPanelS2CPacket.AdminPlayerSummary var5) {
      String var6 = var5.deaths() <= 0 ? var5.kills() + ".0" : String.format(Locale.US, "%.2f", (double)var5.kills() / var5.deaths());
      String[] var7 = new String[]{
         String.valueOf(var5.kills()), String.valueOf(var5.deaths()), String.valueOf(var5.wins()), var6, shortTime(var5.playtimeSeconds())
      };
      this.panel(var1, var2, var3, var4);
      float var8 = (var3 - var1) / 5.0F;

      for (int var9 = 0; var9 < 5; var9++) {
         float var10 = var1 + var9 * var8;
         if (var9 > 0) {
            this.fill(var10, var2 + 14.0F, var10 + 1.0F, var4 - 14.0F, -13423838);
         }

         this.put(var7[var9], var10 + var8 / 2.0F, var2 + 27.0F, 21.0F, var8 - 10.0F, -1055018, 1);
         this.put(STATS[var9], var10 + var8 / 2.0F, var2 + 50.0F, 14.0F, var8 - 8.0F, -8227222, 1);
      }
   }

   private void bottomPanel(float var1, float var2, float var3, float var4, OpenAdminPanelS2CPacket.AdminPlayerSummary var5) {
      int var6 = var5.inventory() == null ? 0 : var5.inventory().size();
      float var7 = (var3 - var1 - 8.0F) / 2.0F;

      for (int var8 = 0; var8 < 2; var8++) {
         int var9 = var8;
         float var10 = var1 + var8 * (var7 + 8.0F);
         this.pick(
            var8 == 0 ? "Журнал" : "Инвентарь  " + var6, var10, var2, var10 + var7, var2 + 40.0F, this.bottomTab == var8, 16.0F, "bottom:" + var8, () -> {
               this.bottomTab = var9;
               this.bottomScroll = 0;
            }
         );
      }

      float var11 = var2 + 48.0F;
      this.panel(var1, var11, var3, var4);
      if (this.bottomTab == 0) {
         this.playerLog(var1, var11, var3, var4, var5);
      } else {
         this.inventory(var1, var11, var3, var4, var5);
      }
   }

   private void inventory(float var1, float var2, float var3, float var4, OpenAdminPanelS2CPacket.AdminPlayerSummary var5) {
      List var6 = var5.inventory() == null ? List.of() : var5.inventory();
      if (var6.isEmpty()) {
         this.empty("Инвентарь пуст", var1, var2, var3, var4);
      } else {
         float var7 = 62.0F;
         float var8 = var2 + 6.0F;
         float var9 = var4 - 6.0F;
         int var10 = Math.max(1, (int)((var9 - var8) / var7));
         this.bottomScroll = clamp(this.bottomScroll, var6.size() - var10);
         this.wheel(var1, var2, var3, var4, var1x -> this.bottomScroll -= var1x);
         float var11 = this.glide(9002, this.bottomScroll);
         this.clip(var1 + 2.0F, var8, var3 - 2.0F, var9);
         long var12 = System.currentTimeMillis();

         for (int var14 = (int)var11; var14 < var6.size() && var8 + (var14 - var11) * var7 < var9; var14++) {
            OpenAdminPanelS2CPacket.AdminItemData var15 = (OpenAdminPanelS2CPacket.AdminItemData)var6.get(var14);
            float var16 = var8 + (var14 - var11) * var7;
            this.fill(var1 + 14.0F, var16 + 9.0F, var1 + 58.0F, var16 + 53.0F, -15790838);
            this.outline(var1 + 14.0F, var16 + 9.0F, var1 + 58.0F, var16 + 53.0F, 1.0F, -13423838);
            ResourceLocation var17 = FLPVInventoryScreen.getItemTextureForName(var15.name(), var15.type(), var15.patchId());
            if (var17 != null) {
               this.tex(var17, var1 + 18.0F, var16 + 13.0F, var1 + 54.0F, var16 + 49.0F, -1);
            } else {
               this.icon("bag", var1 + 36.0F, var16 + 31.0F, 22.0F, -10793409);
            }

            float var18 = var3 - 18.0F - 92.0F;
            float var19 = var18 - (var1 + 70.0F) - 10.0F;
            List var20 = this.tw(var15.name(), 16.0F) <= var19 ? List.of(var15.name()) : this.wrap(var15.name(), 15.0F, var19);
            boolean var21 = var20.size() > 1;
            this.put((String)var20.get(0), var1 + 70.0F, var16 + (var21 ? 13 : 22), var21 ? 15.0F : 16.0F, var19, -1055018, 0);
            if (var21) {
               this.textMid(
                  this.fit(var20.size() == 2 ? (String)var20.get(1) : (String)var20.get(1) + " " + (String)var20.get(2), 15.0F, var19),
                  var1 + 70.0F,
                  var16 + 31.0F,
                  15.0F,
                  -1055018,
                  0
               );
            }

            this.put(var15.type() + "  ×" + var15.count(), var1 + 70.0F, var16 + (var21 ? 49 : 42), 14.0F, var19, -8227222, 0);
            String var22 = var15.name();
            boolean var23 = var22.equals(this.deleteArmed) && var12 - this.deleteArmedAt < 2500L;
            this.btn(var23 ? "Точно?" : "Удалить", var18, var16 + 14.0F, var3 - 18.0F, var16 + 48.0F, 2, 15.0F, "delete:" + var14, () -> {
               if (var22.equals(this.deleteArmed) && System.currentTimeMillis() - this.deleteArmedAt < 2500L) {
                  this.deleteArmed = null;
                  this.act("DELETE_ITEM", var22, 1);
               } else {
                  this.deleteArmed = var22;
                  this.deleteArmedAt = System.currentTimeMillis();
               }
            });
            if (var14 + 1 < var6.size()) {
               this.rule(var1 + 14.0F, var16 + var7 - 1.0F, var3 - 18.0F);
            }
         }

         this.unclip();
         this.bar(var3 - 8.0F, var8, var9, var11, var6.size(), var10);
      }
   }

   private void factoryTab(float var1, float var2) {
      List<FLPVFactorySyncS2CPacket.ZoneView> var3 = FLPVFactoryClient.zones();
      List var4 = FLPVFactoryClient.points();
      List var5 = FLPVFactoryClient.machines();
      long var6 = System.currentTimeMillis();
      if (this.selectedZone == null || var3.stream().noneMatch(var1x -> var1x.id().equals(this.selectedZone))) {
         this.selectedZone = var3.isEmpty() ? null : ((FLPVFactorySyncS2CPacket.ZoneView)var3.get(0)).id();
      }

      float var8 = this.W / 2.0F;
      float var9 = var1 + (var2 - var1) * 0.5F;
      this.zonesPanel(22.0F, var1, var8 - 6.0F, var9 - 6.0F, var3, var6);
      this.machinesPanel(22.0F, var9 + 6.0F, var8 - 6.0F, var2, var5);
      float var10 = var2 - 176.0F;
      this.faultsPanel(var8 + 6.0F, var1, this.W - 22.0F, var10 - 12.0F, var4, var6);
      this.toolsPanel(var8 + 6.0F, var10, this.W - 22.0F, var2);
   }

   private void zonesPanel(float var1, float var2, float var3, float var4, List<FLPVFactorySyncS2CPacket.ZoneView> var5, long var6) {
      this.panel(var1, var2, var3, var4);
      this.title("Зоны завода", var1 + 18.0F, var2 + 25.0F);
      if (!var5.isEmpty()) {
         this.textMid(String.valueOf(var5.size()), var3 - 18.0F, var2 + 25.0F, 15.0F, -8227222, 2);
      }

      float var8 = var2 + 48.0F;
      float var9 = var4 - 8.0F;
      float var10 = 94.0F;
      if (var5.isEmpty()) {
         this.empty("Зон завода нет в этом измерении", var1, var8, var3, var9);
      } else {
         int var11 = Math.max(1, (int)((var9 - var8) / var10));
         this.zoneScroll = clamp(this.zoneScroll, var5.size() - var11);
         this.wheel(var1, var8, var3, var9, var1x -> this.zoneScroll -= var1x);
         float var12 = this.glide(9003, this.zoneScroll);
         this.clip(var1 + 4.0F, var8, var3 - 4.0F, var9);

         for (int var13 = (int)var12; var13 < var5.size() && var8 + (var13 - var12) * var10 < var9; var13++) {
            FLPVFactorySyncS2CPacket.ZoneView var14 = (FLPVFactorySyncS2CPacket.ZoneView)var5.get(var13);
            float var15 = var8 + (var13 - var12) * var10;
            float var16 = var15 + var10 - 6.0F;
            float var17 = var1 + 28.0F;
            float var18 = var3 - 30.0F;
            int var19 = FLPVFactoryClient.integrity(var14.id(), var6);
            int var20 = FLPVFactoryClient.openFaults(var14.id());
            boolean var21 = var14.id().equals(this.selectedZone);
            String var22 = var14.id();
            this.row(var1 + 12.0F, var15, var3 - 16.0F, var16, var21, "zone:" + var22, () -> {
               this.selectedZone = var22;
               this.pointScroll = 0;
            });
            int var23 = var19 >= 70 ? -1055018 : (var19 >= 40 ? -998837 : -2070182);
            this.put(var14.name(), var17, var15 + 20.0F, 17.0F, var18 - var17 - 70.0F, var21 ? -998837 : -1055018, 0);
            this.textMid(var19 + " %", var18, var15 + 20.0F, 20.0F, var23, 2);
            this.fill(var17, var15 + 36.0F, var18, var15 + 41.0F, -14015716);
            this.fill(
               var17, var15 + 36.0F, var17 + (var18 - var17) * Math.max(0, Math.min(100, var19)) / 100.0F, var15 + 41.0F, var19 >= 40 ? -2307672 : -2070182
            );
            this.put(
               "Неисправностей "
                  + var20
                  + "  ·  "
                  + var14.minX()
                  + " "
                  + var14.minY()
                  + " "
                  + var14.minZ()
                  + "  ·  "
                  + (var14.maxX() - var14.minX())
                  + "×"
                  + (var14.maxY() - var14.minY())
                  + "×"
                  + (var14.maxZ() - var14.minZ()),
               var17,
               var15 + 56.0F,
               14.0F,
               var18 - var17,
               var20 > 0 ? -6056318 : -8227222,
               0
            );
            this.put(var14.id(), var17, var15 + 75.0F, 14.0F, var18 - var17, -8227222, 0);
         }

         this.unclip();
         this.bar(var3 - 9.0F, var8, var9, var12, var5.size(), var11);
      }
   }

   private void machinesPanel(float var1, float var2, float var3, float var4, List<FLPVFactoryClient.MachineState> var5) {
      this.panel(var1, var2, var3, var4);
      this.title("Станки", var1 + 18.0F, var2 + 25.0F);
      if (!var5.isEmpty()) {
         this.textMid(String.valueOf(var5.size()), var3 - 18.0F, var2 + 25.0F, 15.0F, -8227222, 2);
      }

      float var6 = var2 + 48.0F;
      float var7 = var4 - 8.0F;
      float var8 = 62.0F;
      if (var5.isEmpty()) {
         this.empty("Станков нет", var1, var6, var3, var7);
      } else {
         int var9 = Math.max(1, (int)((var7 - var6) / var8));
         this.machineScroll = clamp(this.machineScroll, var5.size() - var9);
         this.wheel(var1, var6, var3, var7, var1x -> this.machineScroll -= var1x);
         float var10 = this.glide(9004, this.machineScroll);
         this.clip(var1 + 4.0F, var6, var3 - 4.0F, var7);

         for (int var11 = (int)var10; var11 < var5.size() && var6 + (var11 - var10) * var8 < var7; var11++) {
            FLPVFactorySyncS2CPacket.MachineView var12 = ((FLPVFactoryClient.MachineState)var5.get(var11)).view;
            float var13 = var6 + (var11 - var10) * var8;
            float var14 = var13 + var8 - 6.0F;
            float var15 = var3 - 26.0F;
            float var16 = var15 - 104.0F;
            float var17 = var1 + 28.0F;
            float var18 = var16 - var17 - 14.0F;
            this.row(var1 + 12.0F, var13, var3 - 16.0F, var14, false, "machine:" + var12.id(), null);
            boolean var19 = var12.state() == 1;
            this.put(var12.name() + "  № " + var12.id(), var17, var13 + 18.0F, 16.0F, var18, -1055018, 0);
            String var20 = !var12.powered()
               ? "Нет питания"
               : (var19 ? "Работает" + (var12.user().isEmpty() ? "" : ": " + var12.user()) : (var12.state() == 2 ? "Готово" : "Свободен"));
            this.put(
               var20 + "  ·  " + (int)Math.floor(var12.x()) + " " + (int)Math.floor(var12.y()) + " " + (int)Math.floor(var12.z()),
               var17,
               var13 + 39.0F,
               14.0F,
               var18,
               !var12.powered() ? -2070182 : (var19 ? -998837 : (var12.state() == 2 ? -7552913 : -6056318)),
               0
            );
            double var21 = var12.x();
            double var23 = var12.y();
            double var25 = var12.z();
            this.btn("Телепорт", var16, var13 + 10.0F, var15, var14 - 10.0F, 1, 15.0F, "machine-tp:" + var11, () -> this.teleport(var21, var23 + 0.2, var25));
         }

         this.unclip();
         this.bar(var3 - 9.0F, var6, var7, var10, var5.size(), var9);
      }
   }

   private void faultsPanel(float var1, float var2, float var3, float var4, List<FLPVFactoryClient.PointState> var5, long var6) {
      this.panel(var1, var2, var3, var4);
      this.title("Неисправности", var1 + 18.0F, var2 + 25.0F);
      ArrayList var8 = new ArrayList();

      for (FLPVFactoryClient.PointState var10 : var5) {
         if (!var10.dying && var10.view.zone().equals(this.selectedZone) && var10.view.state() != 2) {
            var8.add(var10);
         }
      }

      var8.sort(Comparator.<FLPVFactoryClient.PointState>comparingInt(var0 -> var0.view.state() == 0 ? 0 : 1).thenComparingInt(var0 -> -var0.view.severity()));
      float var31 = var2 + 48.0F;
      float var32 = var4 - 8.0F;
      float var11 = 62.0F;
      if (var8.isEmpty()) {
         this.empty(this.selectedZone == null ? "Выберите зону" : "Неисправностей нет", var1, var31, var3, var32);
      } else {
         this.textMid(String.valueOf(var8.size()), var3 - 18.0F, var2 + 25.0F, 15.0F, -8227222, 2);
         int var12 = Math.max(1, (int)((var32 - var31) / var11));
         this.pointScroll = clamp(this.pointScroll, var8.size() - var12);
         this.wheel(var1, var31, var3, var32, var1x -> this.pointScroll -= var1x);
         float var13 = this.glide(9005, this.pointScroll);
         this.clip(var1 + 4.0F, var31, var3 - 4.0F, var32);
         Vec3 var14 = Minecraft.getInstance().player == null ? Vec3.ZERO : Minecraft.getInstance().player.position();

         for (int var15 = (int)var13; var15 < var8.size() && var31 + (var15 - var13) * var11 < var32; var15++) {
            FLPVFactoryClient.PointState var16 = (FLPVFactoryClient.PointState)var8.get(var15);
            FLPVFactorySyncS2CPacket.PointView var17 = var16.view;
            float var18 = var31 + (var15 - var13) * var11;
            float var19 = var18 + var11 - 6.0F;
            float var20 = var3 - 26.0F;
            float var21 = var20 - 104.0F;
            float var22 = var1 + 28.0F;
            boolean var23 = var17.state() == 1;
            this.row(var1 + 12.0F, var18, var3 - 16.0F, var19, false, "fault:" + var17.id(), null);
            this.textMid(FLPVFactoryPlant.faultName(var17.fault()), var22, var18 + 18.0F, 16.0F, -1055018, 0);
            this.textMid(
               var23 ? "Ремонт, " + (FLPVFactoryClient.remainingMs(var16, var6) + 999) / 1000 + " с" : "Повреждено",
               var22,
               var18 + 39.0F,
               14.0F,
               var23 ? -998837 : -6056318,
               0
            );
            float var24 = var21 - 84.0F;

            for (int var25 = 0; var25 < 5; var25++) {
               this.fill(var24 + var25 * 13, var18 + 13.0F, var24 + var25 * 13 + 9.0F, var18 + 22.0F, var25 < var17.severity() ? -2307672 : -13752545);
            }

            this.textMid((int)var14.distanceTo(new Vec3(var17.x(), var17.y(), var17.z())) + " м", var24, var18 + 39.0F, 14.0F, -8227222, 0);
            double var33 = var17.x();
            double var27 = var17.y();
            double var29 = var17.z();
            this.btn("Телепорт", var21, var18 + 10.0F, var20, var19 - 10.0F, 1, 15.0F, "fault-tp:" + var15, () -> this.teleport(var33, var27, var29));
         }

         this.unclip();
         this.bar(var3 - 9.0F, var31, var32, var13, var8.size(), var12);
      }
   }

   private void toolsPanel(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4);
      this.title("Проверка завода", var1 + 18.0F, var2 + 25.0F);
      float var5 = var1 + 16.0F;
      float var6 = var3 - 16.0F;
      float var7 = (var6 - var5 - 8.0F) / 2.0F;
      float var8 = 34.0F;
      float var9 = var2 + 48.0F;
      this.btn("Создать тестовую зону", var5, var9, var5 + var7, var9 + var8, 1, 15.0F, "tool:zone", () -> this.command("fp factory testzone create"));
      this.btn("Удалить зону", var5 + var7 + 8.0F, var9, var6, var9 + var8, 2, 15.0F, "tool:zone-remove", () -> this.command("fp factory testzone remove"));
      var9 += var8 + 7.0F;
      this.btn("Добавить 3 повреждения", var5, var9, var5 + var7, var9 + var8, 1, 15.0F, "tool:damage", () -> this.command("fp factory testzone damage 3"));
      this.btn("Починить всё", var5 + var7 + 8.0F, var9, var6, var9 + var8, 0, 15.0F, "tool:repair", () -> this.command("fp factory testzone repair"));
      var9 += var8 + 7.0F;
      this.btn("Создать станок", var5, var9, var5 + var7, var9 + var8, 1, 15.0F, "tool:machine", () -> this.command("fp factory machine create"));
      this.btn("Удалить станок", var5 + var7 + 8.0F, var9, var6, var9 + var8, 2, 15.0F, "tool:machine-remove", () -> this.command("fp factory machine remove"));
   }

   private void teleport(double var1, double var3, double var5) {
      this.command(String.format(Locale.US, "tp @s %.1f %.1f %.1f", var1, var3 + 0.5, var5));
      this.closeApp();
   }

   private AdminFactionsState.Row currentFaction() {
      for (AdminFactionsState.Row var2 : AdminFactionsState.rows()) {
         if (var2.id().equals(this.selectedFaction)) {
            return var2;
         }
      }

      return null;
   }

   private void factionAct(String var1, String var2, long var3) {
      if (this.selectedFaction != null) {
         AppsClient.send("admf", 2, var5 -> {
            var5.writeUtf(this.selectedFaction, 40);
            var5.writeUtf(var1, 24);
            var5.writeUtf(var2 == null ? "" : var2, 48);
            var5.writeLong(var3);
         });
      }
   }

   private void factionsTab(float var1, float var2) {
      List var3 = AdminFactionsState.rows();
      if (this.selectedFaction == null && !var3.isEmpty()) {
         this.selectedFaction = ((AdminFactionsState.Row)var3.get(0)).id();
      }

      float var4 = this.W - 44.0F;
      float var5 = Math.max(300.0F, Math.min(380.0F, var4 * 0.28F));
      float var6 = 22.0F;
      float var7 = var6 + var5;
      float var8 = var7 + 12.0F;
      float var9 = this.W - 22.0F;
      this.panel(var6, var1, var7, var2);
      this.title("Стороны и организации", var6 + 18.0F, var1 + 25.0F);
      float var10 = var1 + 48.0F;
      float var11 = var2 - 8.0F;
      float var12 = 80.0F;
      int var13 = Math.max(1, (int)((var11 - var10) / var12));
      this.factionScroll = clamp(this.factionScroll, var3.size() - var13);
      if (var3.isEmpty()) {
         this.empty("Загрузка списка…", var6, var10, var7, var11);
      }

      this.wheel(var6, var10, var7, var11, var1x -> this.factionScroll -= var1x);
      float var14 = this.glide(9006, this.factionScroll);
      this.clip(var6 + 6.0F, var10, var7 - 6.0F, var11);

      for (int var15 = (int)var14; var15 < var3.size() && var10 + (var15 - var14) * var12 < var11; var15++) {
         AdminFactionsState.Row var16 = (AdminFactionsState.Row)var3.get(var15);
         float var17 = var10 + (var15 - var14) * var12;
         float var18 = var17 + var12 - 6.0F;
         float var19 = var6 + 28.0F;
         float var20 = var7 - 16.0F - var19 - 14.0F;
         boolean var21 = var16.id().equals(this.selectedFaction);
         this.row(var6 + 12.0F, var17, var7 - 16.0F, var18, var21, "faction:" + var16.id(), () -> {
            this.selectedFaction = var16.id();
            this.memberScroll = 0;
            this.renameField.clear();
            this.lastFactionRequest = 0L;
         });
         this.icon(var16.kind() == 0 ? "shield" : (var16.kind() == 1 ? "gun" : "crosshair"), var19 + 9.0F, var17 + 21.0F, 18.0F, var21 ? -998837 : -2307672);
         this.put(var16.name(), var19 + 30.0F, var17 + 21.0F, 17.0F, var20 - 30.0F, var21 ? -998837 : -1055018, 0);
         String var22 = var16.online() + " из " + var16.members() + " в сети";
         this.put(
            var16.kind() == 0 ? "Сторона  ·  " + var16.tag() : var16.tag() + (var16.side().isEmpty() ? "" : "  ·  " + sideName(var16.side())),
            var19,
            var17 + 42.0F,
            14.0F,
            var20 - this.tw(var22, 14.0F) - 10.0F,
            -6056318,
            0
         );
         this.textMid(var22, var19 + var20, var17 + 42.0F, 14.0F, -8227222, 2);
         this.put(money(var16.dollars()) + " $  ·  " + money(var16.materials()) + " троф.", var19, var17 + 60.0F, 14.0F, var20, -8227222, 0);
      }

      this.unclip();
      this.bar(var7 - 9.0F, var10, var11, var14, var3.size(), var13);
      AdminFactionsState.Row var32 = this.currentFaction();
      this.panel(var8, var1, var9, var2);
      if (var32 == null) {
         this.empty("Выберите сторону или организацию слева", var8, var1, var9, var2);
      } else {
         float var33 = var8 + 18.0F;
         float var34 = var9 - 16.0F;
         this.put(var32.name(), var33, var1 + 28.0F, 25.0F, var34 - var33, -1055018, 0);
         this.put(
            var32.kind() == 0
               ? "Сторона: меняются казна и трофеи, удалить её нельзя"
               : var32.tag()
                  + (var32.leader().isEmpty() ? "  ·  без командира" : "  ·  командир " + var32.leader())
                  + "  ·  в сети "
                  + var32.online()
                  + " из "
                  + var32.members(),
            var33,
            var1 + 56.0F,
            16.0F,
            var34 - var33,
            -6056318,
            0
         );
         float var35 = var1 + 78.0F;
         this.rule(var8 + 1.0F, var35, var9 - 1.0F);
         this.title("Казна", var33, var35 + 31.0F);
         float var43 = var34 - 150.0F;
         this.textMid("Количество", var43 - 12.0F, var35 + 31.0F, 15.0F, -6056318, 2);
         this.field(this.amount, var43, var35 + 11.0F, var34, var35 + 51.0F, 17.0F, -1055018, -8227222, -15790838, -13423838, -998837);
         this.mark("faction:amount", var43, var35 + 11.0F, var34, var35 + 51.0F);
         var35 += 62.0F;
         this.purse(
            0,
            "dollar",
            "Доллары",
            money(var32.dollars()) + " $",
            var8,
            var35,
            var9,
            var35 + 100.0F,
            true,
            "faction:ADD_DOLLARS",
            "faction:REMOVE_DOLLARS",
            "faction:SET_DOLLARS",
            (var1x, var2x) -> this.factionAct(var1x + "DOLLARS", "", var2x)
         );
         var35 += 100.0F;
         this.purse(
            1,
            "trophy",
            "Трофеи",
            money(var32.materials()),
            var8,
            var35,
            var9,
            var35 + 100.0F,
            true,
            "faction:ADD_MATERIALS",
            "faction:REMOVE_MATERIALS",
            "faction:SET_MATERIALS",
            (var1x, var2x) -> this.factionAct(var1x + "MATERIALS", "", var2x)
         );
         var35 += 100.0F;
         this.rule(var8 + 1.0F, var35, var9 - 1.0F);
         int var44 = this.amountValue();
         if (var32.kind() == 0) {
            this.title("Очки", var33, var35 + 27.0F);
            var35 += 48.0F;
            String var46 = money(Math.max(0, var44));
            this.btn(
               "Выдать по " + var46 + " боевых очков каждому в сети",
               var33,
               var35,
               var34,
               var35 + 42.0F,
               var44 > 0 ? 1 : 3,
               16.0F,
               "faction:GIVE_BO",
               () -> this.factionAct("GIVE_BO", "", var44)
            );
            var35 += 50.0F;
            float var48 = (var34 - var33 - 8.0F) / 2.0F;
            this.btn(
               "Выдать стороне " + var46 + " очков захвата",
               var33,
               var35,
               var33 + var48,
               var35 + 42.0F,
               var44 > 0 ? 1 : 3,
               16.0F,
               "faction:GIVE_POINTS",
               () -> this.factionAct("GIVE_POINTS", "", var44)
            );
            this.btn(
               "Забрать " + var46 + " очков захвата",
               var33 + var48 + 8.0F,
               var35,
               var34,
               var35 + 42.0F,
               var44 > 0 ? 2 : 3,
               16.0F,
               "faction:TAKE_POINTS",
               () -> this.factionAct("TAKE_POINTS", "", var44)
            );
         } else {
            var35 += 12.0F;
            String var45 = this.renameField.text.trim();
            this.field(this.renameField, var33, var35, var34 - 178.0F, var35 + 40.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
            this.mark("faction:rename", var33, var35, var34 - 178.0F, var35 + 40.0F);
            this.btn("Переименовать", var34 - 170.0F, var35, var34, var35 + 40.0F, var45.isEmpty() ? 3 : 1, 16.0F, "faction:rename-go", () -> {
               this.factionAct("RENAME", var45, 0L);
               this.renameField.clear();
            });
            var35 += 52.0F;
            float var47 = var2 - 64.0F;
            float var23 = 42.0F;
            List var24 = AdminFactionsState.members(var32.id());
            int var25 = Math.max(1, (int)((var47 - var35) / var23));
            this.memberScroll = clamp(this.memberScroll, var24.size() - var25);
            this.wheel(var8, var35, var9, var47, var1x -> this.memberScroll -= var1x);
            if (var24.isEmpty()) {
               this.empty("Участников нет", var8, var35, var9, var47);
            }

            float var26 = this.glide(9007, this.memberScroll);
            this.clip(var8 + 2.0F, var35, var9 - 2.0F, var47);

            for (int var27 = (int)var26; var27 < var24.size() && var35 + (var27 - var26) * var23 < var47; var27++) {
               AdminFactionsState.Member var28 = (AdminFactionsState.Member)var24.get(var27);
               float var29 = var35 + (var27 - var26) * var23;
               float var30 = var29 + (var23 - 5.0F) / 2.0F;
               float var31 = var34 - 236.0F - var33 - 30.0F;
               this.fill(var33, var29, var34, var29 + var23 - 5.0F, -14936044);
               this.outline(var33, var29, var34, var29 + var23 - 5.0F, 1.0F, -13423838);
               this.lamp(var33 + 14.0F, var30, var28.online() ? -7552913 : -11910600);
               this.put(var28.name(), var33 + 28.0F, var30, 16.0F, var31, var28.leader() ? -998837 : (var28.online() ? -1055018 : -6056318), 0);
               if (var28.leader()) {
                  this.textMid("командир", var34 - 14.0F, var30, 15.0F, -998837, 2);
               } else {
                  this.btn(
                     "Командир",
                     var34 - 222.0F,
                     var29 + 4.0F,
                     var34 - 114.0F,
                     var29 + var23 - 9.0F,
                     1,
                     14.0F,
                     "faction:lead:" + var27,
                     () -> this.factionAct("SET_LEADER", var28.uuid(), 0L)
                  );
                  this.btn(
                     "Исключить",
                     var34 - 108.0F,
                     var29 + 4.0F,
                     var34 - 4.0F,
                     var29 + var23 - 9.0F,
                     2,
                     14.0F,
                     "faction:kick:" + var27,
                     () -> this.factionAct("KICK", var28.uuid(), 0L)
                  );
               }
            }

            this.unclip();
            this.bar(var9 - 9.0F, var35, var47, var26, var24.size(), var25);
            long var49 = System.currentTimeMillis();
            boolean var50 = var32.id().equals(this.disbandArmed) && var49 - this.disbandArmedAt < 2500L;
            this.btn(
               var50 ? "Точно распустить? Нажмите ещё раз" : "Распустить организацию",
               var33,
               var2 - 54.0F,
               var34,
               var2 - 14.0F,
               2,
               16.0F,
               "faction:disband",
               () -> {
                  if (var32.id().equals(this.disbandArmed) && System.currentTimeMillis() - this.disbandArmedAt < 2500L) {
                     this.disbandArmed = null;
                     this.factionAct("DISBAND", "", 0L);
                     this.selectedFaction = null;
                  } else {
                     this.disbandArmed = var32.id();
                     this.disbandArmedAt = System.currentTimeMillis();
                  }
               }
            );
         }
      }
   }

   private static String sideName(String var0) {
      return "red".equals(var0) ? "Россия" : "НАТО";
   }

   private void creativeTab(float var1, float var2) {
      float var3 = Math.max(380.0F, Math.min(500.0F, (this.W - 44.0F) * 0.37F));
      float var4 = 22.0F;
      float var5 = var4 + var3;
      float var6 = var5 + 12.0F;
      float var7 = this.W - 22.0F;
      this.panel(var4, var1, var5, var2);
      List<AdminCreativeState.Session> var8 = AdminCreativeState.sessions();
      String var9 = this.creativeFilter.text.trim().toLowerCase(Locale.ROOT);
      ArrayList var10 = new ArrayList();

      for (AdminCreativeState.Session var12 : var8) {
         if (var9.isEmpty() || contains(var12.name(), var9)) {
            var10.add(var12);
         }
      }

      this.title("Кто был в креативе", var4 + 18.0F, var1 + 25.0F);
      this.textMid(String.valueOf(var10.size()), var5 - 18.0F, var1 + 25.0F, 15.0F, -8227222, 2);
      this.field(this.creativeFilter, var4 + 12.0F, var1 + 48.0F, var5 - 12.0F, var1 + 48.0F + 40.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
      this.mark("creative:filter", var4 + 12.0F, var1 + 48.0F, var5 - 12.0F, var1 + 48.0F + 40.0F);
      float var25 = var1 + 48.0F + 50.0F;
      float var26 = var2 - 10.0F;
      float var13 = 64.0F;
      if (var10.isEmpty()) {
         this.empty(!AdminCreativeState.loaded() ? "Загрузка…" : (var8.isEmpty() ? "Никто не был в креативе" : "Никого не найдено"), var4, var25, var5, var26);
      } else {
         int var14 = Math.max(1, (int)((var26 - var25) / var13));
         this.creativeScroll = clamp(this.creativeScroll, var10.size() - var14);
         this.wheel(var4, var25, var5, var26, var1x -> this.creativeScroll -= var1x);
         float var15 = this.glide(9008, this.creativeScroll);
         this.clip(var4 + 6.0F, var25, var5 - 6.0F, var26);

         for (int var16 = (int)var15; var16 < var10.size() && var25 + (var16 - var15) * var13 < var26; var16++) {
            AdminCreativeState.Session var17 = (AdminCreativeState.Session)var10.get(var16);
            float var18 = var25 + (var16 - var15) * var13;
            float var19 = var18 + var13 - 6.0F;
            float var20 = var4 + 28.0F;
            float var21 = var5 - 30.0F;
            boolean var22 = var17.id() == this.creativeId;
            int var23 = var17.id();
            this.row(var4 + 12.0F, var18, var5 - 16.0F, var19, var22, "creative:" + var23, () -> {
               this.creativeId = var23;
               this.creativeLineScroll = 0;
               this.lastLinesRequest = 0L;
            });
            String var24 = "взял " + var17.take() + ", выкинул " + var17.drop();
            this.textMid(var24, var21, var18 + 19.0F, 14.0F, var17.take() + var17.drop() > 0 ? -998837 : -8227222, 2);
            this.put(var17.name(), var20, var18 + 19.0F, 17.0F, var21 - var20 - this.tw(var24, 14.0F) - 14.0F, var22 ? -998837 : -1055018, 0);
            this.put(
               TIME.format(Instant.ofEpochMilli(var17.start()))
                  + (var17.open() ? "  ·  сейчас в креативе" : "  –  " + TIME.format(Instant.ofEpochMilli(var17.end()))),
               var20,
               var18 + 41.0F,
               14.0F,
               var21 - var20,
               var17.open() ? -7552913 : -8227222,
               0
            );
         }

         this.unclip();
         this.bar(var5 - 9.0F, var25, var26, var15, var10.size(), var14);
      }

      this.creativeLines(var6, var1, var7, var2, var8);
   }

   private void creativeLines(float var1, float var2, float var3, float var4, List<AdminCreativeState.Session> var5) {
      this.panel(var1, var2, var3, var4);
      AdminCreativeState.Session var6 = null;

      for (AdminCreativeState.Session var8 : var5) {
         if (var8.id() == this.creativeId) {
            var6 = var8;
         }
      }

      if (var6 == null) {
         this.empty("Выберите сессию слева: здесь будет всё, что игрок взял и выкинул, пока был в креативе", var1, var2, var3, var4);
      } else {
         float var28 = var1 + 18.0F;
         float var29 = var3 - 22.0F;
         String var9 = "взял " + var6.take() + "  ·  выкинул " + var6.drop() + "  ·  убрал " + var6.gone();
         this.textMid(var9, var29, var2 + 28.0F, 16.0F, -998837, 2);
         this.put(var6.name(), var28, var2 + 28.0F, 25.0F, var29 - var28 - this.tw(var9, 16.0F) - 18.0F, -1055018, 0);
         this.put(
            "Сессия № " + var6.id() + (var6.how() != null && !var6.how().isEmpty() ? "  ·  " + var6.how() : ""),
            var28,
            var2 + 56.0F,
            15.0F,
            var29 - var28,
            -6056318,
            0
         );
         float var10 = var2 + 90.0F;
         float var11 = var28 + 120.0F;
         float var12 = var11 + 92.0F;
         this.rule(var1 + 1.0F, var2 + 74.0F, var3 - 1.0F);
         this.textMid("Время", var28, var10, 14.0F, -8227222, 0);
         this.textMid("Что", var11, var10, 14.0F, -8227222, 0);
         this.textMid("Предмет", var12, var10, 14.0F, -8227222, 0);
         this.textMid("Сколько", var29, var10, 14.0F, -8227222, 2);
         List var13 = AdminCreativeState.lines(var6.id());
         float var14 = var10 + 14.0F;
         float var15 = var4 - 8.0F;
         float var16 = 46.0F;
         if (var13 != null && !var13.isEmpty()) {
            int var17 = Math.max(1, (int)((var15 - var14) / var16));
            this.creativeLineScroll = clamp(this.creativeLineScroll, var13.size() - var17);
            this.wheel(var1, var14, var3, var15, var1x -> this.creativeLineScroll -= var1x * 2);
            float var18 = this.glide(9009, this.creativeLineScroll);
            this.clip(var1 + 2.0F, var14, var3 - 2.0F, var15);

            for (int var19 = (int)var18; var19 < var13.size() && var14 + (var19 - var18) * var16 < var15; var19++) {
               AdminCreativeState.Line var20 = (AdminCreativeState.Line)var13.get(var19);
               float var21 = var14 + (var19 - var18) * var16;
               float var22 = var21 + var16 / 2.0F;
               this.rule(var1 + 14.0F, var21, var3 - 16.0F);
               this.textMid(TIME.format(Instant.ofEpochMilli(var20.time())), var28, var22, 14.0F, -8227222, 0);
               boolean var23 = "take".equals(var20.kind());
               boolean var24 = "drop".equals(var20.kind());
               int var25 = var23 ? -998837 : (var24 ? -2070182 : -6056318);
               this.textMid(var23 ? "взял" : (var24 ? "выкинул" : "убрал"), var11, var22, 15.0F, var25, 0);
               String var26 = "×" + var20.count();
               float var27 = var29 - var12 - this.tw(var26, 17.0F) - 14.0F;
               this.put(var20.name(), var12, var22 - 9.0F, 16.0F, var27, -1055018, 0);
               this.put(var20.item(), var12, var22 + 10.0F, 13.0F, var27, -8227222, 0);
               this.textMid(var26, var29, var22, 17.0F, var25, 2);
            }

            this.unclip();
            this.bar(var3 - 9.0F, var14, var15, var18, var13.size(), var17);
         } else {
            this.empty(var13 == null ? "Загрузка…" : "Ничего не брал и не выкидывал", var1, var14, var3, var15);
         }
      }
   }

   private void convoyAct(String var1, String var2, String var3, String var4) {
      AppsClient.send("cvy", 2, var4x -> {
         var4x.writeUtf(var1, 24);
         var4x.writeUtf(var2 == null ? "" : var2, 8);
         var4x.writeUtf(var3 == null ? "" : var3, 40);
         var4x.writeUtf(var4 == null ? "" : var4, 40);
      });
      this.lastConvoyRequest = 0L;
   }

   private void convoyConfirm(String var1, Runnable var2) {
      long var3 = System.currentTimeMillis();
      if (var1.equals(this.convoyArmed) && var3 - this.convoyArmedAt < 3000L) {
         this.convoyArmed = null;
         var2.run();
      } else {
         this.convoyArmed = var1;
         this.convoyArmedAt = var3;
      }
   }

   private boolean convoyArmed(String var1) {
      return var1.equals(this.convoyArmed) && System.currentTimeMillis() - this.convoyArmedAt < 3000L;
   }

   private static String convoyEta(long var0) {
      long var2 = Math.max(0L, var0) / 60000L;
      return var2 >= 60L ? var2 / 60L + " ч " + var2 % 60L + " мин" : var2 + " мин";
   }

   private static String trimHours(double var0) {
      return var0 == Math.rint(var0) ? String.valueOf((long)var0) : String.format(Locale.US, "%.2f", var0).replaceAll("0+$", "");
   }

   private static String convoySideName(boolean var0) {
      return var0 ? "НАТО" : "Россия";
   }

   private void convoyTab(float var1, float var2) {
      List var3 = AdminConvoyState.sides();
      float var4 = Math.max(400.0F, Math.min(530.0F, (this.W - 44.0F) * 0.4F));
      float var5 = 22.0F;
      float var6 = var5 + var4;
      float var7 = var5 + 14.0F;
      float var8 = var6 - 14.0F;
      this.convoySide = clamp(this.convoySide, var3.size() - 1);
      AdminConvoyState.Side var9 = var3.isEmpty() ? null : (AdminConvoyState.Side)var3.get(this.convoySide);
      this.panel(var5, var1, var6, var2);
      this.title("Конвои", var5 + 18.0F, var1 + 27.0F);
      boolean var10 = AdminConvoyState.enabled();
      String var11 = var10 ? "включены" : "выключены";
      this.textMid(var11, var5 + 18.0F + this.tw("Конвои", 18.0F) + 12.0F, var1 + 27.0F, 15.0F, var10 ? -7552913 : -2070182, 0);
      this.btn(
         var10 ? "Выключить все" : "Включить все",
         var8 - 150.0F,
         var1 + 9.0F,
         var8,
         var1 + 45.0F,
         var10 ? 2 : 1,
         15.0F,
         "convoy:power",
         () -> this.convoyAct(var10 ? "disableall" : "enableall", "", "", "")
      );
      float var12 = var1 + 54.0F;
      float var13 = (var8 - var7 - 8.0F) / 2.0F;

      for (int var14 = 0; var14 < 2; var14++) {
         int var15 = var14;
         this.pick(
            convoySideName(var14 == 0),
            var7 + var14 * (var13 + 8.0F),
            var12,
            var7 + var14 * (var13 + 8.0F) + var13,
            var12 + 36.0F,
            this.convoySide == var14,
            16.0F,
            var14 == 0 ? "convoy:side:usa" : "convoy:side:isil",
            () -> {
               this.convoySide = var15;
               this.convoySel = null;
            }
         );
      }

      var12 += 56.0F;
      this.textMid("Точки появления" + (var9 == null ? "" : ": " + var9.spawns().size() + " из 4"), var5 + 18.0F, var12, 15.0F, -6056318, 0);
      var12 += 16.0F;
      long var32 = AdminConvoyState.serverNow();
      float var16 = 60.0F;
      if (var9 == null) {
         this.empty("Загрузка…", var5, var12, var6, var12 + 120.0F);
      } else {
         if (this.convoySel == null && !var9.spawns().isEmpty()) {
            this.convoySel = var9.spawns().get(0).name();
         }

         for (int var17 = 0; var17 < var9.spawns().size() && var17 < 4; var17++) {
            AdminConvoyState.Spawn var18 = var9.spawns().get(var17);
            float var19 = var12 + var17 * var16;
            float var20 = var19 + var16 - 6.0F;
            boolean var21 = var18.name().equals(this.convoySel);
            boolean var22 = !var18.aliveId().isEmpty();
            String var23 = var18.name();
            this.row(var7, var19, var8, var20, var21, "convoy:spawn:" + var23, () -> this.convoySel = var23);
            this.lamp(var7 + 16.0F, var19 + 18.0F, !var18.enabled() ? -11910600 : (var22 ? -7552913 : -998837));
            String var24 = !var18.enabled()
               ? "выключена"
               : (var18.routePoints() == 0 ? "нет маршрута" : (var22 ? "в пути, " + var18.aliveId() : "через " + convoyEta(var18.nextDueMs() - var32)));
            this.textMid(
               var24,
               var8 - 14.0F,
               var19 + 18.0F,
               14.0F,
               !var18.enabled() ? -8227222 : (var18.routePoints() == 0 ? -2070182 : (var22 ? -7552913 : -6056318)),
               2
            );
            this.typed(var23, var7 + 30.0F, var19 + 18.0F, 17.0F, var8 - var7 - 60.0F - this.tw(var24, 14.0F), var21 ? -998837 : -1055018, 0);
            this.put(
               "Состав " + (var18.className().isEmpty() ? "по кругу" : "«" + var18.className() + "»") + "  ·  маршрут " + var18.routePoints() + " точ.",
               var7 + 30.0F,
               var19 + 39.0F,
               14.0F,
               var8 - var7 - 44.0F,
               -8227222,
               0
            );
         }

         if (var9.spawns().isEmpty()) {
            this.empty("Точек пока нет", var5, var12, var6, var12 + 100.0F);
         }
      }

      var12 += 4.0F * var16 + 8.0F;
      this.rule(var5 + 1.0F, var12, var6 - 1.0F);
      List var33 = AdminConvoyState.live();
      this.textMid("Сейчас в пути: " + var33.size(), var5 + 18.0F, var12 + 26.0F, 15.0F, -6056318, 0);
      this.btn(
         "Остановить все",
         var8 - 150.0F,
         var12 + 9.0F,
         var8,
         var12 + 43.0F,
         var33.isEmpty() ? 3 : 2,
         15.0F,
         "convoy:stopall",
         () -> this.convoyAct("stopall", "", "", "")
      );
      float var34 = var12 + 52.0F;
      float var35 = var2 - 8.0F;
      float var36 = 58.0F;
      if (var33.isEmpty()) {
         this.empty("Ни один конвой сейчас не едет. Каждый живёт не дольше " + AdminConvoyState.ttlMinutes() + " мин.", var5, var34, var6, var35);
      } else {
         int var37 = Math.max(1, (int)((var35 - var34) / var36));
         this.convoyLiveScroll = clamp(this.convoyLiveScroll, var33.size() - var37);
         this.wheel(var5, var34, var6, var35, var1x -> this.convoyLiveScroll -= var1x);
         float var38 = this.glide(9010, this.convoyLiveScroll);
         this.clip(var5 + 6.0F, var34, var6 - 6.0F, var35);

         for (int var39 = (int)var38; var39 < var33.size() && var34 + (var39 - var38) * var36 < var35; var39++) {
            AdminConvoyState.Live var40 = (AdminConvoyState.Live)var33.get(var39);
            float var25 = var34 + (var39 - var38) * var36;
            float var26 = var25 + var36 - 6.0F;
            float var27 = var8 - 104.0F - var7 - 26.0F;
            this.fill(var7, var25, var8, var26, -14936044);
            this.outline(var7, var25, var8, var26, 1.0F, -13423838);
            this.textMid(var40.id(), var7 + 14.0F + var27, var25 + 17.0F, 14.0F, -8227222, 2);
            this.typed(
               convoySideName("usa".equals(var40.side())) + ", «" + var40.className() + "»",
               var7 + 14.0F,
               var25 + 17.0F,
               16.0F,
               var27 - this.tw(var40.id(), 14.0F) - 10.0F,
               -1055018,
               0
            );
            this.put(
               (var40.stalled() ? "стоит, " : "")
                  + var40.ageSeconds() / 60
                  + " мин  ·  машин "
                  + var40.vehiclesAlive()
                  + "/"
                  + var40.vehicles()
                  + "  ·  ботов "
                  + var40.botsAlive()
                  + "/"
                  + var40.bots(),
               var7 + 14.0F,
               var25 + 37.0F,
               14.0F,
               var27,
               var40.stalled() ? -998837 : -8227222,
               0
            );
            String var28 = var40.id();
            this.btn(
               "Стоп", var8 - 92.0F, var25 + 9.0F, var8 - 10.0F, var26 - 9.0F, 2, 15.0F, "convoy:stop:" + var28, () -> this.convoyAct("stopid", "", var28, "")
            );
         }

         this.unclip();
         this.bar(var6 - 8.0F, var34, var35, var38, var33.size(), var37);
      }

      this.convoyRight(var6 + 12.0F, var1, this.W - 22.0F, var2, var9, var32);
   }

   private void convoyRight(float var1, float var2, float var3, float var4, AdminConvoyState.Side var5, long var6) {
      this.panel(var1, var2, var3, var4);
      if (var5 == null) {
         this.empty("Сервер не прислал данные: возможно, на нём старая версия мода", var1, var2, var3, var4);
      } else {
         String var8 = var5.id();
         boolean var9 = "usa".equals(var8);
         float var10 = var1 + 16.0F;
         float var11 = var3 - 16.0F;
         String var12 = convoySideName(var9);
         this.textMid(var12, var10 + 2.0F, var2 + 27.0F, 22.0F, -1055018, 0);
         this.textMid(
            var5.enabled() ? "включена" : "выключена",
            var10 + 2.0F + this.tw(var12, 22.0F) + 12.0F,
            var2 + 28.0F,
            15.0F,
            var5.enabled() ? -7552913 : -2070182,
            0
         );
         this.btn(
            var5.enabled() ? "Выключить сторону" : "Включить сторону",
            var11 - 176.0F,
            var2 + 9.0F,
            var11,
            var2 + 45.0F,
            var5.enabled() ? 2 : 1,
            15.0F,
            "convoy:sideswitch",
            () -> this.convoyAct(var5.enabled() ? "sideoff" : "sideon", var8, "", "")
         );
         float var13 = var2 + 54.0F;
         double var14 = var5.intervalHours();
         this.put("Каждые " + trimHours(var14) + " ч, считая от последнего выезда", var10 + 2.0F, var13 + 17.0F, 15.0F, var11 - var10 - 180.0F, -6056318, 0);
         this.btn(
            "– 1 ч",
            var11 - 176.0F,
            var13,
            var11 - 92.0F,
            var13 + 34.0F,
            var14 > 1.0 ? 1 : 3,
            15.0F,
            "convoy:interval-",
            () -> this.convoyAct("interval", var8, "", trimHours(var14 - 1.0))
         );
         this.btn(
            "+ 1 ч",
            var11 - 84.0F,
            var13,
            var11,
            var13 + 34.0F,
            var14 < 700.0 ? 1 : 3,
            15.0F,
            "convoy:interval+",
            () -> this.convoyAct("interval", var8, "", trimHours(var14 + 1.0))
         );
         var13 += 46.0F;
         AdminConvoyState.Spawn var16 = null;

         for (AdminConvoyState.Spawn var18 : var5.spawns()) {
            if (var18.name().equals(this.convoySel)) {
               var16 = var18;
            }
         }

         float var42 = 172.0F;
         this.fill(var10, var13, var11, var13 + var42, -14936044);
         this.outline(var10, var13, var11, var13 + var42, 1.0F, -13423838);
         if (var16 == null) {
            this.empty(
               var5.spawns().isEmpty() ? "Точек появления нет: встаньте на место, введите имя ниже и нажмите «Новая точка здесь»" : "Выберите точку слева",
               var10,
               var13,
               var11,
               var13 + var42
            );
         } else {
            String var43 = var16.name();
            AdminConvoyState.Spawn var19 = var16;
            boolean var20 = !var16.aliveId().isEmpty();
            float var21 = var10 + 14.0F;
            float var22 = var11 - 14.0F;
            float var23 = (var22 - var21 - 16.0F) / 3.0F;
            float var24 = var13 + 42.0F;
            float var25 = var24 + 42.0F;
            float var26 = var25 + 42.0F;
            float var27 = 35.0F;
            float var28 = var21 + var23 + 8.0F;
            float var29 = var28 + var23 + 8.0F;
            String var30 = !var16.enabled()
               ? "выключена"
               : (var20 ? "в пути, " + var16.aliveId() : (var16.routePoints() == 0 ? "нет маршрута" : "следующий через " + convoyEta(var16.nextDueMs() - var6)));
            this.textMid(
               var30, var22, var13 + 22.0F, 15.0F, !var16.enabled() ? -8227222 : (var20 ? -7552913 : (var16.routePoints() == 0 ? -2070182 : -6056318)), 2
            );
            this.typed(var43, var21, var13 + 21.0F, 19.0F, var22 - var21 - this.tw(var30, 15.0F) - 16.0F, -998837, 0);
            this.btn(
               "Запустить сейчас",
               var21,
               var24,
               var21 + var23,
               var24 + var27,
               var16.enabled() && !var20 && var16.routePoints() > 0 ? 0 : 3,
               15.0F,
               "convoy:start",
               () -> this.convoyAct("start", var8, var43, "")
            );
            this.btn(
               "Остановить",
               var28,
               var24,
               var28 + var23,
               var24 + var27,
               var20 ? 2 : 3,
               15.0F,
               "convoy:stopone",
               () -> this.convoyAct("stopid", "", var19.aliveId(), "")
            );
            this.btn(
               var16.enabled() ? "Выключить точку" : "Включить точку",
               var29,
               var24,
               var22,
               var24 + var27,
               1,
               15.0F,
               "convoy:pointswitch",
               () -> this.convoyAct(var19.enabled() ? "spawnoff" : "spawnon", var8, var43, "")
            );
            this.btn(
               "Путь: точка здесь", var21, var25, var21 + var23, var25 + var27, 1, 15.0F, "convoy:routeadd", () -> this.convoyAct("routeadd", var8, var43, "")
            );
            this.btn(
               "Стереть путь",
               var28,
               var25,
               var28 + var23,
               var25 + var27,
               var16.routePoints() > 0 ? 2 : 3,
               15.0F,
               "convoy:routeclear",
               () -> this.convoyAct("routeclear", var8, var43, "")
            );
            boolean var31 = this.convoyArmed("spawn:" + var43);
            this.btn(
               var31 ? "Точно? Ещё раз" : "Удалить точку",
               var29,
               var25,
               var22,
               var25 + var27,
               2,
               15.0F,
               "convoy:spawnremove",
               () -> this.convoyConfirm("spawn:" + var43, () -> {
                  this.convoyAct("spawnremove", var8, var43, "");
                  this.convoySel = null;
               })
            );
            this.btn(
               "Состав: " + (var16.className().isEmpty() ? "по кругу" : "«" + var16.className() + "»") + " (нажмите, чтобы сменить)",
               var21,
               var26,
               var22,
               var26 + var27,
               var5.classes().isEmpty() ? 3 : 1,
               15.0F,
               "convoy:spawnclass",
               () -> {
                  List var5x = var5.classes();
                  String var6x = "";
                  if (var19.className().isEmpty()) {
                     var6x = var5x.isEmpty() ? "" : ((AdminConvoyState.Klass)var5x.get(0)).name();
                  } else {
                     for (int var7 = 0; var7 < var5x.size(); var7++) {
                        if (((AdminConvoyState.Klass)var5x.get(var7)).name().equals(var19.className())) {
                           var6x = var7 + 1 < var5x.size() ? ((AdminConvoyState.Klass)var5x.get(var7 + 1)).name() : "";
                        }
                     }
                  }

                  this.convoyAct("spawnclass", var8, var43, var6x.isEmpty() ? "auto" : var6x);
               }
            );
         }

         var13 += var42 + 12.0F;
         float var44 = var10 + (var11 - var10) * 0.4F;
         float var45 = var44 + 8.0F;
         float var46 = var45 + (var11 - var45 - 8.0F) * 0.56F;
         this.field(this.convoyName, var10, var13, var44, var13 + 38.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
         this.mark("convoy:name", var10, var13, var44, var13 + 38.0F);
         boolean var47 = !this.convoyName.text.trim().isEmpty();
         this.btn("Новая точка здесь", var45, var13, var46, var13 + 38.0F, var47 && var5.spawns().size() < 4 ? 1 : 3, 15.0F, "convoy:addspawn", () -> {
            this.convoyAct("spawnadd", var8, this.convoyName.text.trim(), "");
            this.convoySel = this.convoyName.text.trim();
            this.convoyName.clear();
         });
         this.btn("Новый состав", var46 + 8.0F, var13, var11, var13 + 38.0F, var47 ? 1 : 3, 15.0F, "convoy:addclass", () -> {
            this.convoyAct("classadd", var8, this.convoyName.text.trim(), "");
            this.convoyName.clear();
         });
         var13 += 58.0F;
         List<AdminConvoyState.Klass> var48 = var5.classes();
         this.textMid("Составы конвоя: " + var48.size(), var10 + 2.0F, var13, 15.0F, -6056318, 0);
         var13 += 16.0F;
         boolean var49 = false;

         for (AdminConvoyState.Klass var52 : var48) {
            var49 |= this.tw(vehicles(var52), 14.0F) > var11 - 258.0F - var10 - 26.0F;
         }

         float var51 = var4 - 54.0F;
         float var53 = var49 ? 76.0F : 60.0F;
         if (var48.isEmpty()) {
            this.empty("Составов нет: введите имя и нажмите «Новый состав»", var1, var13, var3, var51);
         } else {
            int var54 = Math.max(1, (int)((var51 - var13) / var53));
            this.convoyClassScroll = clamp(this.convoyClassScroll, var48.size() - var54);
            this.wheel(var1, var13, var3, var51, var1x -> this.convoyClassScroll -= var1x);
            float var56 = this.glide(9011, this.convoyClassScroll);
            this.clip(var1 + 6.0F, var13, var3 - 6.0F, var51);

            for (int var58 = (int)var56; var58 < var48.size() && var13 + (var58 - var56) * var53 < var51; var58++) {
               AdminConvoyState.Klass var60 = (AdminConvoyState.Klass)var48.get(var58);
               float var61 = var13 + (var58 - var56) * var53;
               float var62 = var61 + var53 - 6.0F;
               float var32 = var11 - 258.0F;
               float var33 = var32 - var10 - 26.0F;
               this.fill(var10, var61, var11, var62, -14936044);
               this.outline(var10, var61, var11, var62, 1.0F, -13423838);
               this.mark("convoy:class:" + var60.name(), var10, var61, var11, var62);
               this.typed(var60.name(), var10 + 14.0F, var61 + 17.0F, 16.0F, var33, -1055018, 0);
               List var34 = var49 ? this.wrap(vehicles(var60), 14.0F, var33) : List.of(vehicles(var60));
               this.put((String)var34.get(0), var10 + 14.0F, var61 + 37.0F, 14.0F, var33, var60.vehicles().isEmpty() ? -998837 : -8227222, 0);
               if (var34.size() > 1) {
                  this.put(
                     var34.size() == 2 ? (String)var34.get(1) : (String)var34.get(1) + " " + (String)var34.get(2),
                     var10 + 14.0F,
                     var61 + 54.0F,
                     14.0F,
                     var33,
                     -8227222,
                     0
                  );
               }

               String var35 = var60.name();
               float var36 = var60.hp();
               this.btn(
                  "– 10",
                  var32,
                  var61 + 9.0F,
                  var32 + 48.0F,
                  var62 - 9.0F,
                  var36 > 10.0F ? 1 : 3,
                  14.0F,
                  "convoy:hp-:" + var35,
                  () -> this.convoyAct("classhp", var8, var35, String.valueOf((int)Math.max(1.0F, var36 - 10.0F)))
               );
               this.textMid((int)var36 + " HP", var32 + 82.0F, (var61 + var62) / 2.0F, 15.0F, -1055018, 1);
               this.btn(
                  "+ 10",
                  var32 + 116.0F,
                  var61 + 9.0F,
                  var32 + 164.0F,
                  var62 - 9.0F,
                  var36 < 990.0F ? 1 : 3,
                  14.0F,
                  "convoy:hp+:" + var35,
                  () -> this.convoyAct("classhp", var8, var35, String.valueOf((int)(var36 + 10.0F)))
               );
               boolean var37 = this.convoyArmed("class:" + var35);
               this.btn(
                  var37 ? "Точно?" : "Удалить",
                  var32 + 172.0F,
                  var61 + 9.0F,
                  var11 - 8.0F,
                  var62 - 9.0F,
                  2,
                  14.0F,
                  "convoy:classremove:" + var35,
                  () -> this.convoyConfirm("class:" + var35, () -> this.convoyAct("classremove", var8, var35, ""))
               );
            }

            this.unclip();
            this.bar(var3 - 9.0F, var13, var51, var56, var48.size(), var54);
         }

         float var55 = var4 - 38.0F;

         for (String var59 : this.wrap(
            "Машины в состав: сядьте в них и введите /fp convoy class vehicle grab <сторона> <состав> <место> <ботов>", 14.0F, var11 - var10 - 4.0F
         )) {
            this.textMid(var59, var10 + 2.0F, var55, 14.0F, -8227222, 0);
            var55 += 19.0F;
         }
      }
   }

   private static String vehicles(AdminConvoyState.Klass var0) {
      if (var0.vehicles().isEmpty()) {
         return "Нет машин";
      } else {
         StringBuilder var1 = new StringBuilder();

         for (AdminConvoyState.Vehicle var3 : var0.vehicles()) {
            if (var1.length() > 0) {
               var1.append(", ");
            }

            var1.append(var3.slot()).append(": ").append(var3.model()).append(" ×").append(var3.bots());
         }

         return var1.toString();
      }
   }

   private FLPVLogQuery.Query query() {
      return new FLPVLogQuery.Query(this.fCat, this.fSign, this.fSort, CURRENCIES[this.fCur], this.section == 2 ? this.logFilter.text : "");
   }

   private void filterChanged() {
      this.journalScroll = 0;
      this.bottomScroll = 0;
   }

   private void toggleCat(FLPVLogTypes.Cat var1) {
      if (this.fCat == FLPVLogTypes.Cat.ALL_MASK) {
         this.fCat = var1.bit();
      } else {
         this.fCat = this.fCat ^ var1.bit();
      }

      if ((this.fCat & FLPVLogTypes.Cat.ALL_MASK) == 0) {
         this.fCat = FLPVLogTypes.Cat.ALL_MASK;
      }

      this.filterChanged();
   }

   private void cycleCat() {
      FLPVLogTypes.Cat[] var1 = FLPVLogTypes.Cat.values();
      if (this.fCat == FLPVLogTypes.Cat.ALL_MASK) {
         this.fCat = var1[0].bit();
      } else {
         int var2 = var1.length;

         for (int var3 = 0; var3 < var1.length; var3++) {
            if (this.fCat == var1[var3].bit()) {
               var2 = var3 + 1;
            }
         }

         this.fCat = var2 >= var1.length ? FLPVLogTypes.Cat.ALL_MASK : var1[var2].bit();
      }

      this.filterChanged();
   }

   private String catLabel() {
      if (this.fCat == ALL_CATS) {
         return "все";
      } else {
         for (FLPVLogTypes.Cat var4 : FLPVLogTypes.Cat.values()) {
            if (this.fCat == var4.bit()) {
               return Calm.of(var4.title);
            }
         }

         return "несколько";
      }
   }

   private void flowStart(float var1, float var2, float var3, float var4) {
      this.flowX0 = var1;
      this.flowX1 = var2;
      this.flowX = var1;
      this.flowY = var3;
      this.flowH = var4;
   }

   private void flowBreak() {
      this.flowX = this.flowX0;
      this.flowY = this.flowY + (this.flowH + 5.0F);
   }

   private void flowLabel(String var1) {
      float var2 = this.tw(var1, 14.0F) + 10.0F;
      if (this.flowX + var2 > this.flowX1 && this.flowX > this.flowX0) {
         this.flowBreak();
      }

      this.textMid(var1, this.flowX, this.flowY + this.flowH / 2.0F, 14.0F, -8227222, 0);
      this.flowX += var2;
   }

   private void flowChip(String var1, boolean var2, String var3, Runnable var4) {
      float var5 = this.tw(var1, 14.0F) + 20.0F;
      if (this.flowX + var5 > this.flowX1 && this.flowX > this.flowX0) {
         this.flowBreak();
      }

      this.pick(var1, this.flowX, this.flowY, this.flowX + var5, this.flowY + this.flowH, var2, 14.0F, var3, var4);
      this.flowX += var5 + 5.0F;
   }

   private float filterBar(float var1, float var2, float var3, boolean var4) {
      this.flowStart(var1, var2, var3, 28.0F);
      if (var4) {
         this.flowLabel("Деньги");
      }

      this.flowChip("Все", this.fSign == 0, "log:sign:0", () -> {
         this.fSign = 0;
         this.filterChanged();
      });
      this.flowChip("Приход", this.fSign == 1, "log:sign:1", () -> {
         this.fSign = 1;
         this.filterChanged();
      });
      this.flowChip("Расход", this.fSign == 2, "log:sign:2", () -> {
         this.fSign = 2;
         this.filterChanged();
      });
      this.flowChip("Валюта: " + CURRENCY_NAMES[this.fCur], this.fCur != 0, "log:cur", () -> {
         this.fCur = (this.fCur + 1) % CURRENCIES.length;
         this.filterChanged();
      });
      if (var4) {
         this.flowX += 12.0F;
         this.flowLabel("Порядок");
      }

      for (int var5 = 0; var5 < SORTS.length; var5++) {
         int var6 = var5;
         this.flowChip(SORTS[var5], this.fSort == var5, "log:sort:" + var5, () -> {
            this.fSort = var6;
            this.filterChanged();
         });
      }

      if (!var4) {
         this.flowChip("Действия: " + this.catLabel(), this.fCat != ALL_CATS, "log:cat:cycle", this::cycleCat);
         return this.flowY + this.flowH;
      } else {
         this.flowBreak();
         this.flowLabel("Действия");
         this.flowChip("Все", this.fCat == ALL_CATS, "log:cat:ALL", () -> {
            this.fCat = ALL_CATS;
            this.filterChanged();
         });

         for (FLPVLogTypes.Cat var8 : FLPVLogTypes.Cat.values()) {
            this.flowChip(Calm.of(var8.title), this.fCat != ALL_CATS && (this.fCat & var8.bit()) != 0, "log:cat:" + var8.name(), () -> this.toggleCat(var8));
         }

         return this.flowY + this.flowH;
      }
   }

   private FLPVLogQuery.Result view(String var1, boolean var2) {
      List var3 = this.logs.get(var1);
      if (var3 == null) {
         return null;
      } else {
         FLPVLogQuery.Query var4 = var2 ? new FLPVLogQuery.Query(FLPVLogTypes.Cat.ALL_MASK, 0, 0, "", this.logFilter.text) : this.query();
         int var5 = var4.signature();
         AdminApp.SumSig var6 = this.summaries.get(var1);
         AdminApp.Cached var7 = this.viewCache.get(var1);
         if (var7 != null && var7.source() == var3 && var7.sig() == var5) {
            return var7.result();
         } else {
            FLPVLogQuery.Result var8 = FLPVLogQuery.runLocal(var3, var4);
            if (!var2 && var6 != null && var6.sig() == var5) {
               var8 = new FLPVLogQuery.Result(var8.shown(), var6.summary());
            }

            this.viewCache.put(var1, new AdminApp.Cached(var3, var5, var8));
            return var8;
         }
      }
   }

   private static String entryKey(FLPVActionLog.Entry var0) {
      return var0.time() + "|" + var0.actor() + "|" + var0.action() + "|" + var0.amount();
   }

   private static String titleOf(FLPVActionLog.Entry var0) {
      if (var0.code() != null && !var0.code().isEmpty()) {
         return var0.type().title;
      } else {
         return var0.action() == null ? "" : var0.action();
      }
   }

   private static String fullText(FLPVActionLog.Entry var0) {
      String var1 = var0.action() == null ? "" : var0.action();
      String var2 = var0.details() == null ? "" : var0.details();
      if (var0.code() != null && !var0.code().isEmpty()) {
         boolean var3 = var1.equalsIgnoreCase(var0.type().title);
         if (!var3 && !var1.isEmpty()) {
            return var2.isEmpty() ? var1 : var1 + ". " + var2;
         } else {
            return var2;
         }
      } else {
         return var2.isEmpty() ? var1 : var1 + ". " + var2;
      }
   }

   private static String amountText(FLPVActionLog.Entry var0) {
      if (var0.amount() == 0L) {
         return "";
      } else {
         String var1 = FLPVLogTypes.currencyLabel(var0.currency());
         return (var0.amount() > 0L ? "+" : "–") + money(Math.abs(var0.amount())) + (var1.isEmpty() ? "" : " " + var1);
      }
   }

   private static int amountColor(FLPVActionLog.Entry var0) {
      return var0.amount() > 0L ? -7552913 : (var0.amount() < 0L ? -2070182 : -6056318);
   }

   private float summaryBar(float var1, float var2, float var3, FLPVLogQuery.Result var4) {
      FLPVLogQuery.Summary var5 = var4.summary();
      int var6 = Math.max(var5.total(), var4.shown().size());
      String var7 = "Записей " + money(var6) + (var4.shown().size() < var6 ? ", показано " + money(var4.shown().size()) : "");
      this.textMid(var7, var1, var3, 14.0F, -6056318, 0);
      float var8 = var1 + this.tw(var7, 14.0F) + 22.0F;

      for (int var9 = 0; var9 < 3; var9++) {
         long var10 = var5.in()[var9];
         long var12 = var5.out()[var9];
         if (var9 <= 0 || var10 != 0L || var12 != 0L) {
            long var14 = var10 - var12;
            String var16 = "+" + money(var10) + SUM_NAMES[var9];
            String var17 = "–" + money(var12) + SUM_NAMES[var9];
            String var18 = "итого " + (var14 >= 0L ? "+" : "–") + money(Math.abs(var14)) + SUM_NAMES[var9];
            float var19 = this.tw(var16, 14.0F);
            float var20 = this.tw(var17, 14.0F);
            float var21 = this.tw(var18, 14.0F);
            if (var8 + var19 + var20 + var21 + 24.0F > var2) {
               if (var9 > 0) {
                  break;
               }

               var8 = var1;
               var3 += 20.0F;
            }

            this.textMid(var16, var8, var3, 14.0F, -7552913, 0);
            this.textMid(var17, var8 + var19 + 12.0F, var3, 14.0F, -2070182, 0);
            this.textMid(var18, var8 + var19 + var20 + 24.0F, var3, 14.0F, -1055018, 0);
            var8 += var19 + var20 + var21 + 50.0F;
         }
      }

      return var3;
   }

   private void playerLog(float var1, float var2, float var3, float var4, OpenAdminPanelS2CPacket.AdminPlayerSummary var5) {
      String var6 = var5.name().toLowerCase(Locale.ROOT);
      float var7 = this.filterBar(var1 + 10.0F, var3 - 8.0F, var2 + 10.0F, false) + 8.0F;
      FLPVLogQuery.Result var8 = this.view(var6, false);
      if (var8 == null) {
         this.empty("Загрузка журнала…", var1, var7, var3, var4);
      } else {
         var7 = this.summaryBar(var1 + 14.0F, var3 - 10.0F, var7 + 10.0F, var8) + 14.0F;
         this.rule(var1 + 1.0F, var7, var3 - 1.0F);
         List var9 = var8.shown();
         if (var9.isEmpty()) {
            this.empty(this.logs.get(var6).isEmpty() ? "Действий с игроком пока нет" : "Нет записей по фильтру", var1, var7, var3, var4);
         } else {
            float var10 = 66.0F;
            float var11 = var7 + 1.0F;
            float var12 = var4 - 6.0F;
            float var13 = var1 + 14.0F;
            float var14 = var3 - 18.0F;
            float var15 = var14 - var13;
            int var16 = Math.max(1, (int)((var12 - var11) / var10));
            this.bottomScroll = clamp(this.bottomScroll, var9.size() - (this.opened.isEmpty() ? var16 : 1));
            this.wheel(var1, var11, var3, var12, var1x -> this.bottomScroll -= var1x);
            float var17 = this.glide(9012, this.bottomScroll);
            float var18 = var11;
            this.clip(var1 + 2.0F, var11, var3 - 2.0F, var12);

            for (int var19 = (int)var17; var19 < var9.size() && var18 < var12; var19++) {
               FLPVActionLog.Entry var20 = (FLPVActionLog.Entry)var9.get(var19);
               String var21 = entryKey(var20);
               String var22 = fullText(var20);
               float var23 = this.ease(var21.hashCode(), this.opened.contains(var21));
               List var24 = var23 > 0.01F ? this.wrap(var22, 14.0F, var15) : List.of();
               List var25 = var23 > 0.01F ? this.wrap(metaOf(var20), 13.0F, var15) : List.of();
               float var26 = var10 + var23 * (var24.size() * 19 + var25.size() * 18 + 6);
               if (var19 == (int)var17) {
                  var18 -= (var17 - var19) * var26;
               }

               boolean var27 = this.click(var1 + 2.0F, var18, var3 - 12.0F, Math.min(var18 + var26, var12), () -> this.toggleOpen(var21));
               float var28 = Math.max(var23, 0.5F * this.ease(var21.hashCode() + 1, var27));
               if (var28 > 0.01F) {
                  this.fill(var1 + 2.0F, var18, var3 - 12.0F, var18 + var26 - 1.0F, mix(-15265008, -14344424, var28));
               }

               boolean var29 = var5.name().equalsIgnoreCase(var20.actor());
               boolean var30 = var20.cat() == FLPVLogTypes.Cat.MODERATION && var20.actor() != null && !var29;
               String var31 = amountText(var20);
               float var32 = var31.isEmpty() ? 0.0F : this.tw(var31, 15.0F) + 12.0F;
               if (!var31.isEmpty()) {
                  this.textMid(var31, var14, var18 + 15.0F, 15.0F, amountColor(var20), 2);
               }

               this.put(
                  TIME.format(Instant.ofEpochMilli(var20.time())) + (var20.place() != null && !var20.place().isEmpty() ? "  ·  " + var20.place() : ""),
                  var13,
                  var18 + 15.0F,
                  14.0F,
                  var15 - var32,
                  -8227222,
                  0
               );
               this.put(titleOf(var20), var13, var18 + 34.0F, 16.0F, var15, var30 ? -998837 : -1055018, 0);
               String var33 = var30
                  ? "админ " + var20.actor()
                  : (
                     var29
                        ? (var20.target() != null && !var20.target().isEmpty() ? "кому: " + var20.target() : "")
                        : "от: " + (var20.actor() == null ? "" : var20.actor())
                  );
               String var34 = !var22.isEmpty() && !(var23 > 0.5F) ? (var33.isEmpty() ? var22 : var33 + "  ·  " + var22) : var33;
               this.textMid(this.fit(var34, 14.0F, var15), var13, var18 + 53.0F, 14.0F, -6056318, 0);
               if (var23 > 0.01F) {
                  this.clip(var1 + 2.0F, var18, var3 - 12.0F, var18 + var26 - 2.0F);
                  float var35 = var18 + var10 + 6.0F;

                  for (String var37 : (List<String>)var24) {
                     this.textMid(var37, var13, var35, 14.0F, -1055018, 0);
                     var35 += 19.0F;
                  }

                  for (String var40 : (List<String>)var25) {
                     this.textMid(var40, var13, var35, 13.0F, -8227222, 0);
                     var35 += 18.0F;
                  }

                  this.unclip();
               }

               this.rule(var1 + 12.0F, var18 + var26 - 1.0F, var3 - 16.0F);
               var18 += var26;
            }

            this.unclip();
            this.bar(var3 - 8.0F, var11, var12, var17, var9.size(), var16);
         }
      }
   }

   private void toggleOpen(String var1) {
      if (!this.opened.remove(var1)) {
         this.opened.add(var1);
      }
   }

   private static String metaOf(FLPVActionLog.Entry var0) {
      StringBuilder var1 = new StringBuilder(TIME_FULL.format(Instant.ofEpochMilli(var0.time()))).append(" МСК");
      if (var0.place() != null && !var0.place().isEmpty()) {
         var1.append("  ·  место: ").append(var0.place());
      }

      if (var0.code() != null && !var0.code().isEmpty()) {
         var1.append("  ·  ").append(Calm.of(var0.cat().title)).append(", ").append(var0.code());
      }

      if (var0.auto()) {
         var1.append("  ·  записано по изменению баланса или казны");
      }

      return var1.toString();
   }

   private void journalTab(float var1, float var2) {
      this.journalLike(var1, var2, "*", "Все действия и деньги", false);
   }

   private void suspicionTab(float var1, float var2) {
      this.journalLike(var1, var2, "!", "Подозрения, последние 300", true);
   }

   private void journalLike(float var1, float var2, String var3, String var4, boolean var5) {
      float var6 = 22.0F;
      float var7 = this.W - 22.0F;
      float var8 = var6 + 16.0F;
      float var9 = var7 - 22.0F;
      this.panel(var6, var1, var7, var2);
      this.title(var4, var6 + 18.0F, var1 + 31.0F);
      float var10 = var7 - 12.0F - 320.0F;
      this.field(this.logFilter, var10, var1 + 11.0F, var7 - 12.0F, var1 + 51.0F, 16.0F, -1055018, -8227222, -15790838, -13423838, -998837);
      this.mark(var5 ? "susp:filter" : "journal:filter", var10, var1 + 11.0F, var7 - 12.0F, var1 + 51.0F);
      float var11 = var1 + 60.0F;
      if (!var5) {
         var11 = this.filterBar(var8, var9, var11, true) + 8.0F;
      }

      FLPVLogQuery.Result var12 = this.view(var3, var5);
      if (var12 == null) {
         this.empty("Загрузка журнала…", var6, var11, var7, var2);
      } else {
         List var13 = var12.shown();
         if (!var5) {
            var11 = this.summaryBar(var8, var9, var11 + 10.0F, var12) + 16.0F;
         }

         this.rule(var6 + 1.0F, var11, var7 - 1.0F);
         if (var13.isEmpty()) {
            this.empty(this.logs.get(var3).isEmpty() ? (var5 ? "Подозрений нет" : "Журнал пуст") : "Нет записей по фильтру", var6, var11, var7, var2);
         } else {
            float var14 = var9 - var8;
            float var15 = Math.max(128.0F, Math.min(175.0F, var14 * 0.135F));
            float var16 = Math.max(200.0F, Math.min(290.0F, var14 * 0.21F));
            float var17 = var8 + 112.0F;
            float var18 = var17 + var15;
            float var19 = var18 + (var5 ? Math.min(210.0F, var14 * 0.2F) : var15);
            float var20 = var19 + var16;
            float var21 = var20 + 122.0F;
            String[] var22 = var5 ? SUSPICION_COLUMNS : JOURNAL_COLUMNS;

            for (int var23 = 0; var23 < var22.length; var23++) {
               this.textMid(
                  var22[var23],
                  var23 == 0 ? var8 : (var23 == 1 ? var17 : (var23 == 2 ? var18 : (var23 == 3 ? var19 : (var23 == 4 ? var20 + 106.0F : var21)))),
                  var11 + 15.0F,
                  14.0F,
                  -8227222,
                  var23 == 4 ? 2 : 0
               );
            }

            this.rule(var6 + 1.0F, var11 + 28.0F, var7 - 1.0F);
            float var44 = var11 + 29.0F;
            float var24 = var2 - 6.0F;
            float var25 = 34.0F;
            int var26 = Math.max(1, (int)((var24 - var44) / var25));
            this.journalScroll = clamp(this.journalScroll, var13.size() - (this.opened.isEmpty() ? var26 : 1));
            this.wheel(var6, var44, var7, var24, var1x -> this.journalScroll -= var1x * 2);
            float var27 = this.glide(9013, this.journalScroll);
            float var28 = var44;
            this.clip(var6 + 2.0F, var44, var7 - 2.0F, var24);

            for (int var29 = (int)var27; var29 < var13.size() && var28 < var24; var29++) {
               FLPVActionLog.Entry var30 = (FLPVActionLog.Entry)var13.get(var29);
               String var31 = entryKey(var30);
               String var32 = titleOf(var30);
               String var33 = fullText(var30);
               float var34 = this.ease(var31.hashCode(), this.opened.contains(var31));
               List var35 = var34 > 0.01F ? this.wrap(var5 ? var33 : (var33.isEmpty() ? var32 : var32 + ". " + var33), 15.0F, var14) : List.of();
               float var36 = var25 + var34 * (var35.size() * 20 + 30);
               float var37 = var28 + var25 / 2.0F;
               if (var29 == (int)var27) {
                  var28 -= (var27 - var29) * var36;
                  var37 = var28 + var25 / 2.0F;
               }

               boolean var38 = this.click(var6 + 2.0F, var28, var7 - 12.0F, Math.min(var28 + var36, var24), () -> this.toggleOpen(var31));
               float var39 = Math.max(var34, 0.5F * this.ease(var31.hashCode() + 1, var38));
               if (var39 > 0.01F) {
                  this.fill(var6 + 2.0F, var28, var7 - 12.0F, var28 + var36 - 1.0F, mix(-15265008, -14344424, var39));
               }

               this.textMid(TIME.format(Instant.ofEpochMilli(var30.time())), var8, var37, 14.0F, -8227222, 0);
               this.put(var30.actor(), var17, var37, 15.0F, var18 - var17 - 10.0F, !var5 && var30.cat() != FLPVLogTypes.Cat.MODERATION ? -1055018 : -998837, 0);
               String var40 = var30.target() != null && !var30.target().isEmpty() ? var30.target() : (var30.place() == null ? "" : var30.place());
               this.put(var40, var18, var37, 15.0F, var19 - var18 - 10.0F, -6056318, 0);
               if (var5) {
                  this.textMid(this.fit(var33, 15.0F, var9 - var19), var19, var37, 15.0F, -1055018, 0);
               } else {
                  this.put(var32, var19, var37, 15.0F, var20 - var19 - 8.0F, -1055018, 0);
                  this.put(amountText(var30), var20 + 106.0F, var37, 15.0F, 106.0F, amountColor(var30), 2);
                  if (var34 < 0.5F) {
                     this.textMid(this.fit(var33, 14.0F, var9 - var21), var21, var37, 14.0F, -6056318, 0);
                  }
               }

               if (var34 > 0.01F) {
                  this.clip(var6 + 2.0F, var28, var7 - 12.0F, var28 + var36 - 2.0F);
                  float var41 = var28 + var25 + 8.0F;

                  for (String var43 : (List<String>)var35) {
                     this.textMid(var43, var8, var41, 15.0F, -1055018, 0);
                     var41 += 20.0F;
                  }

                  this.put(metaOf(var30), var8, var41 + 2.0F, 14.0F, var14, -8227222, 0);
                  this.unclip();
               }

               this.rule(var6 + 12.0F, var28 + var36 - 1.0F, var7 - 16.0F);
               var28 += var36;
            }

            this.unclip();
            this.bar(var7 - 9.0F, var44, var24, var27, var13.size(), var26);
         }
      }
   }

   private record Cached(List<FLPVActionLog.Entry> source, int sig, FLPVLogQuery.Result result) {
   }

   private interface PurseAct {
      void go(String var1, int var2);
   }

   private record SumSig(FLPVLogQuery.Summary summary, int sig) {
   }
}
