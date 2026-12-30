package com.flpv.client.housing;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.work.WorkWindow;
import com.flpv.client.hud.HousingPlotsClient;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.Navigation;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.data.FLPVTeam;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

public final class HousingApp extends WorkWindow {
   private static final int C_MAP = 2;
   private static final int C_RENT = 3;
   private static final int C_EXTEND = 4;
   private static final int C_TRUST = 5;
   private static final int C_TRANSFER = 6;
   private static final int C_ANSWER = 7;
   private static final int C_BUY = 8;
   private static final int C_CLAIM = 9;
   private static final int C_CANCEL = 10;
   private static final int NO = 0;
   private static final int FREE = 1;
   private static final int TAKEN = 2;
   private static final int MINE = 3;
   private static final int GUEST = 4;
   private static final int MAP = 0;
   private static final int HOME = 1;
   private static final int PEOPLE = 2;
   private static final int SHOP = 3;
   private static final String[] TABS = new String[]{"Карта", "Моя квартира", "Доверенные", "Магазин для дома"};
   private static final String[] CATS = new String[]{"Блоки", "Мебель", "Свет", "Декор", "Новый год"};
   private static final int WINTER = 4;
   private static final String[] LEVELS = new String[]{"", "Строить", "Доступ", "Полный"};
   private static final String[] LEVEL_TEXT = new String[]{
      "", "Ставит и ломает блоки", "Открывает сундуки и двери, жмёт кнопки", "Строит, открывает и продлевает аренду"
   };
   private static final int GREEN = -6562950;
   private static final int BLUE = -9456920;
   private static final float SIDE = 416.0F;
   private static final float GAP = 18.0F;
   private static final float[] ZOOMS = new float[]{3.5F, 5.0F, 7.0F, 10.0F, 14.0F};
   private static final int ASK_W = 17;
   private static final int ASK_H = 11;
   private static final long ASK_EVERY = 230L;
   private static final long ASK_AGAIN = 20000L;
   private static final ResourceLocation ARROW = pic("arrow");
   private static final ResourceLocation HOUSE = pic("house");
   private static final ResourceLocation DOT = pic("dot");
   private static final ResourceLocation KEY = pic("key");
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM, HH:mm", new Locale("ru"));
   public final int npcId;
   private final Minecraft mc = Minecraft.getInstance();
   private final PlotGround ground = new PlotGround();
   private int dollars;
   private int price;
   private int days;
   private int maxDays;
   private int graceHours;
   private int maxTrusted = 8;
   private int dayPrice;
   private int freeHours;
   private int up = 10;
   private int down = 10;
   private boolean hasApt;
   private int aptCx;
   private int aptCz;
   private int placed;
   private long secondsLeft;
   private long stateAt;
   private final List<HousingApp.Trusted> trusted = new ArrayList<>();
   private String outgoing = "";
   private String incFrom = "";
   private boolean incoming;
   private int incCx;
   private int incCz;
   private int incSeconds;
   private final List<HousingApp.Guest> guests = new ArrayList<>();
   private final List<HousingApp.Lot> lots = new ArrayList<>();
   private int deliveries;
   private int[] locker;
   private int[] factory;
   private final Map<Long, Integer> states = new HashMap<>();
   private final Map<Long, String> names = new HashMap<>();
   private final Map<Long, Long> asked = new HashMap<>();
   private long lastAsk;
   private double camX;
   private double camZ;
   private double toX;
   private double toZ;
   private float zoom = 7.0F;
   private float vx0;
   private float vy0;
   private float vx1;
   private float vy1;
   private float grabX;
   private float grabY;
   private int level = 2;
   private boolean placedCam;
   private boolean held;
   private boolean grab;
   private boolean moved;
   private double anchorX = Double.NaN;
   private double anchorZ;
   private float anchorSx;
   private float anchorSy;
   private long pick = Long.MIN_VALUE;
   private boolean freeOnly;
   private final AppWindow.Field search = new AppWindow.Field("Номер или ник", 20);
   private final AppWindow.Field nick = new AppWindow.Field("Ник игрока", 16);
   private final AppWindow.Field heir = new AppWindow.Field("Ник игрока", 16);
   private String searched = "";
   private int found;
   private List<HousingApp.Quarter> quarters = List.of();
   private long countedAt;
   private float[] way;
   private CompletableFuture<float[]> seeking;
   private long wayOf = Long.MIN_VALUE;
   private int wayRead;
   private final float[] dots = new float[640];
   private int tab;
   private int term;
   private int cat;
   private int lot = -1;
   private int shopRow;
   private int trustLevel = 1;
   private String sure = "";
   private long sureAt;
   private long answerAt;
   private long sentAt;
   private String answer = "";
   private boolean answerOk;
   private float lineX = -1.0F;
   private float lineW;
   private float shownMoney = -1.0F;
   private boolean hoverExtend;

   private static ResourceLocation pic(String var0) {
      return new ResourceLocation("flpv", "textures/gui/housing/" + var0 + ".png");
   }

   public HousingApp(Runnable var1, int var2) {
      super(var1);
      this.npcId = var2;

      for (AppWindow.Field var6 : new AppWindow.Field[]{this.nick, this.heir}) {
         var6.player = true;
      }
   }

   void state(FriendlyByteBuf var1) {
      boolean var2 = this.stateAt == 0L;
      this.dollars = var1.readVarInt();
      var1.readVarInt();
      this.price = var1.readVarInt();
      this.days = Math.max(1, var1.readVarInt());
      this.maxDays = Math.max(1, var1.readVarInt());
      this.graceHours = var1.readVarInt();
      boolean var3 = this.hasApt;
      this.hasApt = var1.readBoolean();
      this.trusted.clear();
      this.outgoing = "";
      if (this.hasApt) {
         this.aptCx = var1.readVarInt();
         this.aptCz = var1.readVarInt();
         this.secondsLeft = var1.readLong();
         int var4 = Math.min(64, var1.readVarInt());

         for (int var5 = 0; var5 < var4; var5++) {
            this.trusted.add(new HousingApp.Trusted(var1.readUtf(16), var1.readByte()));
         }

         this.outgoing = var1.readUtf(16);
         this.placed = var1.readVarInt();
      }

      this.incoming = var1.readBoolean();
      if (this.incoming) {
         this.incFrom = var1.readUtf(16);
         this.incCx = var1.readVarInt();
         this.incCz = var1.readVarInt();
         this.incSeconds = var1.readVarInt();
      }

      this.guests.clear();
      int var9 = Math.min(64, var1.readVarInt());

      for (int var10 = 0; var10 < var9; var10++) {
         this.guests.add(new HousingApp.Guest(var1.readUtf(16), var1.readVarInt(), var1.readVarInt(), var1.readByte()));
      }

      this.lots.clear();
      int var11 = Math.min(256, var1.readVarInt());

      for (int var6 = 0; var6 < var11; var6++) {
         byte var7 = var1.readByte();
         String var8 = var1.readUtf(96);
         this.lots.add(new HousingApp.Lot(var6, var8.startsWith("flpv:decor_") ? 4 : var7, var8, var1.readVarInt(), var1.readVarInt(), var1.readUtf(48)));
      }

      this.deliveries = var1.readVarInt();
      int var12 = var1.readVarInt();
      int var13 = var1.readVarInt();
      if (var1.isReadable()) {
         this.maxTrusted = var1.readVarInt();
      }

      this.dayPrice = var1.isReadable() ? var1.readVarInt() : 0;
      this.freeHours = var1.isReadable() ? var1.readVarInt() : 0;
      if (var1.isReadable()) {
         this.up = var1.readVarInt();
         this.down = var1.readVarInt();
         this.locker = var1.readBoolean() ? new int[]{var1.readInt(), var1.readInt()} : null;
         this.factory = var1.readBoolean() ? new int[]{var1.readInt(), var1.readInt()} : null;
      }

      this.stateAt = System.currentTimeMillis();
      this.sentAt = 0L;
      if (var2) {
         this.begin(var12, var13);
      } else if (this.hasApt && !var3) {
         this.choose(ChunkPos.asLong(this.aptCx, this.aptCz), true);
      }

      if (this.hasApt != var3) {
         this.states.clear();
      }
   }

   void map(FriendlyByteBuf var1) {
      int var2 = var1.readVarInt();
      int var3 = var1.readVarInt();
      int var4 = Math.min(32, var1.readVarInt());
      int var5 = Math.min(32, var1.readVarInt());

      for (int var6 = 0; var6 < var5; var6++) {
         for (int var7 = 0; var7 < var4; var7++) {
            this.states.put(ChunkPos.asLong(var2 + var7, var3 + var6), Integer.valueOf(var1.readByte()));
         }
      }

      int var9 = Math.min(var4 * var5, var1.readVarInt());

      for (int var10 = 0; var10 < var9; var10++) {
         int var8 = var1.readVarInt();
         this.names.put(ChunkPos.asLong(var2 + var8 % var4, var3 + var8 / var4), var1.readUtf(16));
      }
   }

   void result(boolean var1, String var2) {
      this.answer = var2;
      this.answerOk = var1;
      this.answerAt = System.currentTimeMillis();
      this.sure = "";
      if (var1) {
         this.asked.clear();
      }
   }

   private void send(int var1, Consumer<FriendlyByteBuf> var2) {
      AppsClient.send("home", var1, var2x -> {
         var2x.writeInt(this.npcId);
         if (var2 != null) {
            var2.accept(var2x);
         }
      });
      if (var1 != 2) {
         this.sentAt = System.currentTimeMillis();
      }

      this.sure = "";
   }

   private void begin(int var1, int var2) {
      this.tab = !this.incoming && !this.hasApt ? 0 : 1;
      this.term = this.freeHours > 0 ? 1 : 0;
      double var3 = this.playerX();
      double var5 = this.playerZ();
      this.toX = this.camX = var3;
      this.toZ = this.camZ = var5;
      long var7 = this.hasApt ? ChunkPos.asLong(this.aptCx, this.aptCz) : Long.MIN_VALUE;
      if (!this.hasApt) {
         double var9 = Double.MAX_VALUE;

         for (HousingPlotsClient.Plot var12 : this.plots().values()) {
            double var13 = Math.hypot(var12.cx * 16 + 8 - var3, var12.cz * 16 + 8 - var5);
            if (!(var13 >= var9) && this.stateOf(var12) == 1) {
               var9 = var13;
               var7 = key(var12);
            }
         }
      }

      if (var7 != Long.MIN_VALUE) {
         this.choose(var7, true);
      } else {
         this.toX = this.camX = var1 * 16 + 8;
         this.toZ = this.camZ = var2 * 16 + 8;
      }
   }

   private String dim() {
      return this.mc.level == null ? "" : this.mc.level.dimension().location().toString();
   }

   private Map<Long, HousingPlotsClient.Plot> plots() {
      return HousingPlotsClient.of(this.dim());
   }

   private static long key(HousingPlotsClient.Plot var0) {
      return ChunkPos.asLong(var0.cx, var0.cz);
   }

   private double playerX() {
      return this.mc.player == null ? 0.0 : this.mc.player.getX();
   }

   private double playerZ() {
      return this.mc.player == null ? 0.0 : this.mc.player.getZ();
   }

   private int mySide() {
      FLPVTeam var1 = FLPVClientData.team();
      return var1 == FLPVTeam.RED ? 1 : (var1 == FLPVTeam.BLUE ? 2 : 0);
   }

   private boolean guestOf(int var1, int var2) {
      for (HousingApp.Guest var4 : this.guests) {
         if (var4.cx() == var1 && var4.cz() == var2) {
            return true;
         }
      }

      return false;
   }

   private int stateOf(HousingPlotsClient.Plot var1) {
      if (this.hasApt && var1.cx == this.aptCx && var1.cz == this.aptCz) {
         return 3;
      } else if (this.guestOf(var1.cx, var1.cz)) {
         return 4;
      } else if (var1.rented()) {
         return 2;
      } else {
         Integer var2 = this.states.get(key(var1));
         if (var2 != null) {
            return var2 == 3 ? 2 : var2;
         } else {
            int var3 = this.mySide();
            return var1.side != 0 && var3 != 0 && var1.side != var3 ? 0 : 1;
         }
      }
   }

   private String ownerOf(HousingPlotsClient.Plot var1) {
      return !var1.owner.isEmpty() ? var1.owner : this.names.getOrDefault(key(var1), "");
   }

   private HousingApp.Quarter quarterOf(int var1, int var2) {
      HousingApp.Quarter var3 = null;
      double var4 = Double.MAX_VALUE;

      for (HousingApp.Quarter var7 : this.quarters) {
         HousingPlotsClient.Area var8 = var7.area();
         double var9 = Math.max(0, Math.max(var8.minCx() - var1, var1 - var8.maxCx()));
         double var11 = Math.max(0, Math.max(var8.minCz() - var2, var2 - var8.maxCz()));
         double var13 = var9 * var9 + var11 * var11;
         if (var13 < var4) {
            var4 = var13;
            var3 = var7;
         }
      }

      return var3;
   }

   private void count() {
      this.countedAt = System.currentTimeMillis();
      String var1 = this.dim();
      int var2 = this.mySide();
      Map<Long, HousingPlotsClient.Plot> var3 = this.plots();
      ArrayList var4 = new ArrayList();

      for (HousingPlotsClient.Area var6 : HousingPlotsClient.areas()) {
         if (var6.dim().equals(var1) && (var6.side() == 0 || var2 == 0 || var6.side() == var2)) {
            int var7 = 0;
            int var8 = 0;

            for (HousingPlotsClient.Plot var10 : var3.values()) {
               if (var10.cx >= var6.minCx() && var10.cx <= var6.maxCx() && var10.cz >= var6.minCz() && var10.cz <= var6.maxCz()) {
                  var8++;
                  if (this.stateOf(var10) == 1) {
                     var7++;
                  }
               }
            }

            if (var8 > 0) {
               var4.add(new HousingApp.Quarter(var6, var7, var8));
            }
         }
      }

      this.quarters = var4;
   }

   private void choose(long var1, boolean var3) {
      boolean var4 = this.pick != var1;
      this.pick = var1;
      if (var4) {
         this.sure = "";
         this.way = null;
      }

      if (var3) {
         double var5 = ChunkPos.getX(var1) * 16 + 8;
         double var7 = ChunkPos.getZ(var1) * 16 + 8;
         double var9 = this.playerX();
         double var11 = this.playerZ();
         boolean var13 = Math.abs(var5 - var9) < 100.0 && Math.abs(var7 - var11) < 60.0;
         this.toX = var13 ? (var5 + var9) / 2.0 : var5;
         this.toZ = var13 ? (var7 + var11) / 2.0 : var7;
         this.anchorX = Double.NaN;
      }
   }

   private HousingPlotsClient.Plot picked() {
      return this.pick == Long.MIN_VALUE ? null : this.plots().get(this.pick);
   }

   @Override
   protected float designHeight() {
      return Math.max(830.0F, Math.min(1010.0F, this.gh * 0.55F + 416.0F));
   }

   @Override
   protected float wantW() {
      return 1660.0F;
   }

   @Override
   protected float wantH() {
      return 940.0F;
   }

   @Override
   protected String title() {
      return "Участки";
   }

   @Override
   protected String subtitle() {
      HousingApp.Quarter var1 = this.quarterOf((int)Math.floor(this.camX / 16.0), (int)Math.floor(this.camZ / 16.0));
      return var1 == null
         ? "Жилых зон здесь пока нет"
         : (var1.area().name().isBlank() ? "Жилая зона" : var1.area().name()) + ": свободно " + var1.free() + " из " + var1.all();
   }

   @Override
   protected void headRight(float var1, float var2) {
      this.shownMoney = this.shownMoney < 0.0F ? this.dollars : this.shownMoney + (this.dollars - this.shownMoney) * (1.0F - (float)Math.exp(-this.dt * 9.0F));
      this.textMid(num(Math.round(this.shownMoney)) + " $", var1, var2 - 8.0F, 18.0F, -998837, 2);
      this.textMid("у вас", var1, var2 + 10.0F, 13.5F, -8161174, 2);
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 16.0F;
   }

   @Override
   protected void onClosed() {
      if (System.currentTimeMillis() - this.sentAt < 3000L) {
         FLPVHousingScreen.owed(this.npcId);
      }

      this.ground.close();
   }

   @Override
   protected void update(float var1) {
      super.update(var1);
      long var2 = System.currentTimeMillis();
      if (!this.sure.isEmpty() && var2 - this.sureAt > 5000L) {
         this.sure = "";
      }

      if (var2 - this.countedAt > 250L) {
         this.count();
      }

      float var4 = 1.0F - (float)Math.exp(-var1 * 11.0F);
      float var5 = ZOOMS[this.level];
      this.zoom = this.zoom + (var5 - this.zoom) * var4;
      if (Math.abs(var5 - this.zoom) < 0.01F) {
         this.zoom = var5;
      }

      if (!Double.isNaN(this.anchorX)) {
         this.toX = this.camX = this.anchorX - this.anchorSx / this.zoom;
         this.toZ = this.camZ = this.anchorZ - this.anchorSy / this.zoom;
         if (this.zoom == var5) {
            this.anchorX = Double.NaN;
         }
      } else {
         this.camX = this.camX + (this.toX - this.camX) * var4;
         this.camZ = this.camZ + (this.toZ - this.camZ) * var4;
      }

      this.askStates(var2);
      this.seekWay();
   }

   private void askStates(long var1) {
      if (this.tab == 0 && !(this.vx1 <= this.vx0) && var1 - this.lastAsk >= 230L) {
         double var3 = (this.vx1 - this.vx0) / 2.0F / this.zoom / 16.0F;
         double var5 = (this.vy1 - this.vy0) / 2.0F / this.zoom / 16.0F;
         int var7 = Math.floorDiv((int)Math.floor(this.camX / 16.0 - var3), 17);
         int var8 = Math.floorDiv((int)Math.floor(this.camX / 16.0 + var3), 17);
         int var9 = Math.floorDiv((int)Math.floor(this.camZ / 16.0 - var5), 11);
         int var10 = Math.floorDiv((int)Math.floor(this.camZ / 16.0 + var5), 11);
         HashSet var11 = new HashSet();

         for (HousingPlotsClient.Plot var13 : this.plots().values()) {
            int var14 = Math.floorDiv(var13.cx, 17);
            int var15 = Math.floorDiv(var13.cz, 11);
            if (var14 >= var7 && var14 <= var8 && var15 >= var9 && var15 <= var10) {
               var11.add(ChunkPos.asLong(var14, var15));
            }
         }

         for (long var17 : (List<Long>)var11) {
            Long var18 = this.asked.get(var17);
            if (var18 == null || var1 - var18 >= 20000L) {
               this.asked.put(var17, var1);
               this.lastAsk = var1;
               this.send(2, var2 -> {
                  var2.writeVarInt(ChunkPos.getX(var17) * 17);
                  var2.writeVarInt(ChunkPos.getZ(var17) * 11);
               });
               return;
            }
         }
      }
   }

   private void seekWay() {
      if (this.seeking != null) {
         if (!this.seeking.isDone()) {
            return;
         }

         this.way = this.wayOf == this.pick ? this.seeking.exceptionally(var0 -> null).join() : null;
         this.seeking = null;
      }

      if (this.pick != Long.MIN_VALUE && this.tab == 0 && this.way == null && (this.wayOf != this.pick || this.wayRead != this.ground.read)) {
         this.wayOf = this.pick;
         this.wayRead = this.ground.read;
         Map var1 = this.ground.tops();
         int var2 = (int)Math.floor(this.playerX());
         int var3 = (int)Math.floor(this.playerZ());
         int var4 = ChunkPos.getX(this.pick);
         int var5 = ChunkPos.getZ(this.pick);
         HashSet var6 = new HashSet();

         for (HousingPlotsClient.Plot var8 : this.plots().values()) {
            if (var8.rented() && key(var8) != this.pick) {
               var6.add(key(var8));
            }
         }

         this.seeking = CompletableFuture.supplyAsync(() -> PlotWay.find(var1, var6, var2, var3, var4, var5), Util.backgroundExecutor());
      }
   }

   private static void sound() {
      FLPVMenusDesign.playClickSound();
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      this.tabs(var1, var2, var3);
      float var5 = var2 + 60.0F;
      float var6 = var4 - 50.0F;
      switch (this.tab) {
         case 0:
            float var7 = var3 - 416.0F - 18.0F;
            this.map(var1, var5, var7, var6);
            this.legend(var1 + 1.0F, var4 - 24.0F);
            this.side(var7 + 18.0F, var5, var3, var6);
            break;
         case 1:
            this.home(var1, var5, var3, var6);
            break;
         case 2:
            this.people(var1, var5, var3, var6);
            break;
         default:
            this.shop(var1, var5, var3, var6);
      }

      if (this.tab != 0) {
         this.held = this.grab = this.moved = false;
      }

      this.toast(this.tab == 0 ? var3 - 416.0F - 18.0F : var3, var1, var6);
   }

   private void go(int var1) {
      if (this.tab != var1) {
         this.tab = var1;
         this.sure = "";
         this.focus(var1 == 2 && this.hasApt ? this.nick : null);
      }
   }

   private void tabs(float var1, float var2, float var3) {
      float var4 = var1 + 2.0F;
      float var5 = var2 + 26.0F;
      float var6 = 1.0F - (float)Math.exp(-this.dt * 16.0F);

      for (int var7 = 0; var7 < TABS.length; var7++) {
         float var8 = this.tw(TABS[var7], 18.0F);
         int var9 = var7;
         boolean var10 = this.click(var4 - 15.0F, var2 + 2.0F, var4 + var8 + 15.0F, var2 + 50.0F, () -> {
            sound();
            this.go(var9);
         });
         this.textMid(TABS[var7], var4, var5, 18.0F, mix(-5003631, -923173, this.ease(8100 + var7, var10 || this.tab == var7)), 0);
         this.mark("tab:" + var7, var4, var2, var4 + var8, var2 + 50.0F);
         if (var7 == 1 && this.incoming || var7 == 3 && this.deliveries > 0) {
            this.circle(var4 + var8 + 8.0F, var5 - 8.0F, 4.0F, -998837);
         }

         if (this.tab == var7) {
            if (this.lineX < 0.0F) {
               this.lineX = var4 - var1;
               this.lineW = var8;
            }

            this.lineX = this.lineX + (var4 - var1 - this.lineX) * var6;
            this.lineW = this.lineW + (var8 - this.lineW) * var6;
         }

         var4 += var8 + 38.0F;
      }

      this.fill(var1 + this.lineX, var2 + 47.0F, var1 + this.lineX + this.lineW, var2 + 50.0F, -998837);
      if (this.tab == 0) {
         float var15 = var3 - 240.0F;
         float var16 = var2 + 27.0F;
         this.field(this.search, var15, var16 - 17.0F, var3, var16 + 17.0F, 16.0F, -923173, -8161174, -14475752, -12963544, -998837);
         this.mark("search", var15, var16 - 17.0F, var3, var16 + 17.0F);
         String var17 = "Только свободные";
         float var18 = this.tw(var17, 16.0F);
         float var11 = var15 - 22.0F - var18 - 28.0F;
         boolean var12 = this.click(var11 - 6.0F, var16 - 17.0F, var15 - 14.0F, var16 + 17.0F, () -> {
            sound();
            this.freeOnly = !this.freeOnly;
         });
         float var13 = this.ease(8120, var12);
         float var14 = this.ease(8121, this.freeOnly);
         this.fill(var11, var16 - 9.0F, var11 + 18.0F, var16 + 9.0F, mix(-14475752, -998837, var14));
         this.outline(var11, var16 - 9.0F, var11 + 18.0F, var16 + 9.0F, 1.5F, mix(mix(-10793409, -5003631, var13), -998837, var14));
         if (var14 > 0.3F) {
            this.line(var11 + 4.0F, var16, var11 + 7.6F, var16 + 4.0F, 2.2F, -15068147);
            this.line(var11 + 7.6F, var16 + 4.0F, var11 + 14.0F, var16 - 4.4F, 2.2F, -15068147);
         }

         this.textMid(var17, var11 + 28.0F, var16, 16.0F, mix(-5003631, -923173, Math.max(var13, var14)), 0);
         this.mark("only", var11 - 6.0F, var16 - 17.0F, var15 - 14.0F, var16 + 17.0F);
      }
   }

   private void toast(float var1, float var2, float var3) {
      long var4 = System.currentTimeMillis() - this.answerAt;
      if (!this.answer.isEmpty() && var4 <= 6500L) {
         float var6 = Math.min(1.0F, (float)var4 / 180.0F) * Math.min(1.0F, (float)(6500L - var4) / 400.0F);
         float var7 = Math.min(var1 - var2 - 40.0F, this.tw(this.answer, 17.0F) + 54.0F);
         float var8 = (var2 + var1) / 2.0F;
         float var9 = var3 - 74.0F + (1.0F - var6) * 12.0F;
         int var10 = Math.round(var6 * 245.0F) << 24;
         this.fill(var8 - var7 / 2.0F, var9, var8 + var7 / 2.0F, var9 + 46.0F, var10 | 1446415);
         this.fill(
            var8 - var7 / 2.0F,
            var9,
            var8 - var7 / 2.0F + 4.0F,
            var9 + 46.0F,
            Math.round(var6 * 255.0F) << 24 | (this.answerOk ? -7552913 : -2070182) & 16777215
         );
         this.textMid(this.fit(this.answer, 17.0F, var7 - 40.0F), var8 + 2.0F, var9 + 23.0F, 17.0F, Math.round(var6 * 255.0F) << 24 | 15854043, 1);
      }
   }

   private float sx(double var1) {
      return Math.round((this.vx0 + this.vx1) / 2.0F * this.u) / this.u
         + (float)(var1 * this.zoom)
         - (float)Math.round(this.camX * this.zoom * this.u) / this.u;
   }

   private float sy(double var1) {
      return Math.round((this.vy0 + this.vy1) / 2.0F * this.u) / this.u
         + (float)(var1 * this.zoom)
         - (float)Math.round(this.camZ * this.zoom * this.u) / this.u;
   }

   private double worldX(float var1) {
      return this.camX + (var1 - (this.vx0 + this.vx1) / 2.0F) / this.zoom;
   }

   private double worldZ(float var1) {
      return this.camZ + (var1 - (this.vy0 + this.vy1) / 2.0F) / this.zoom;
   }

   private void drag(boolean var1) {
      boolean var2 = this.heldButton() >= 0;
      if (var2 && !this.held) {
         this.grab = var1;
         this.grabX = this.mx;
         this.grabY = this.my;
      }

      if (!var2) {
         this.grab = this.moved = false;
      }

      if (this.grab && (this.moved || Math.hypot(this.mx - this.grabX, this.my - this.grabY) > 5.0)) {
         this.moved = true;
         this.anchorX = Double.NaN;
         this.toX = this.camX = this.camX - (this.mx - this.grabX) / this.zoom;
         this.toZ = this.camZ = this.camZ - (this.my - this.grabY) / this.zoom;
         this.grabX = this.mx;
         this.grabY = this.my;
      }

      this.held = var2;
   }

   private void zoomBy(int var1, float var2, float var3) {
      int var4 = Math.max(0, Math.min(ZOOMS.length - 1, this.level + var1));
      if (var4 != this.level) {
         this.level = var4;
         this.anchorX = this.worldX(var2);
         this.anchorZ = this.worldZ(var3);
         this.anchorSx = var2 - (this.vx0 + this.vx1) / 2.0F;
         this.anchorSy = var3 - (this.vy0 + this.vy1) / 2.0F;
      }
   }

   private void map(float var1, float var2, float var3, float var4) {
      this.vx0 = var1;
      this.vy0 = var2;
      this.vx1 = var3;
      this.vy1 = var4;
      boolean var5 = this.click(var1, var2, var3, var4, () -> {
         if (!this.moved) {
            long var1x = ChunkPos.asLong((int)Math.floor(this.worldX(this.mx) / 16.0), (int)Math.floor(this.worldZ(this.my) / 16.0));
            if (this.plots().containsKey(var1x)) {
               sound();
               this.choose(var1x, false);
            }
         }
      });
      this.wheel(var1, var2, var3, var4, var1x -> this.zoomBy(var1x, this.mx, this.my));
      this.drag(var5);
      double var6 = this.worldX(var1);
      double var8 = this.worldZ(var2);
      double var10 = this.worldX(var3);
      double var12 = this.worldZ(var4);
      this.ground.frame(var6, var8, var10, var12);
      this.clip(var1, var2, var3, var4);
      this.fill(var1, var2, var3, var4, -15264751);
      this.ground(var6, var8, var10, var12, var1, var2, var3, var4);
      Map var14 = this.plots();
      HousingPlotsClient.Plot var15 = this.picked();
      HousingPlotsClient.Plot var16 = null;
      String var17 = this.search.text.trim().toLowerCase(Locale.ROOT);
      List var18 = this.search(var14, var17);
      float var19 = 16.0F * this.zoom;
      float var20 = this.ease(8130, this.freeOnly);
      long var21 = var5 && !this.moved
         ? ChunkPos.asLong((int)Math.floor(this.worldX(this.mx) / 16.0), (int)Math.floor(this.worldZ(this.my) / 16.0))
         : Long.MIN_VALUE;

      for (HousingPlotsClient.Plot var24 : ((Map<Long, HousingPlotsClient.Plot>)var14).values()) {
         float var25 = this.sx(var24.cx * 16);
         float var26 = this.sy(var24.cz * 16);
         if (!(var25 > var3) && !(var26 > var4) && !(var25 + var19 < var1) && !(var26 + var19 < var2)) {
            boolean var27 = !var17.isEmpty() && !var18.contains(var24);
            if (key(var24) == var21) {
               var16 = var24;
            }

            this.plot(var24, var25, var26, var19, var24 == var15, var24 == var16, var27, var20);
         }
      }

      if (var15 != null) {
         this.way(var1, var2, var3, var4);
         this.frame(var15, this.sx(var15.cx * 16), this.sy(var15.cz * 16), var19);
      }

      this.manager();
      this.me();
      if (var15 != null) {
         this.pin(var15, this.sx(var15.cx * 16) + var19 / 2.0F, this.sy(var15.cz * 16), var19, var2);
      }

      if (var14.isEmpty()) {
         this.textMid("Участков пока нет", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 22.0F, -923173, 1);
      }

      this.quarterChips(var1 + 12.0F, var2 + 12.0F, var3);
      float var28 = 40.0F;
      this.zoomButton("−", var3 - 14.0F - 2.0F * var28 - 6.0F, var4 - 14.0F - var28, var28, -1, this.level > 0);
      this.zoomButton("+", var3 - 14.0F - var28, var4 - 14.0F - var28, var28, 1, this.level < ZOOMS.length - 1);
      if (var16 != null && var16 != var15 && var19 < 70.0F) {
         this.tip(var16, var1, var2, var3);
      }

      this.unclip();
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
   }

   private void ground(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12) {
      this.worldPicture(var1, var3, var5, var7, var9, var10, var11, var12, -7370108);
      int var13 = this.ground.far((int)Math.floor(this.playerX() / 16.0), (int)Math.floor(this.playerZ() / 16.0));
      if (var13 > 0) {
         int[] var14 = this.ground.farBlocks();
         this.texIdSmooth(var13, this.sx(var14[0]), this.sy(var14[1]), this.sx(var14[2]), this.sy(var14[3]), 0.0F, 0.0F, 1.0F, 1.0F, -4606802);
      }

      for (int var17 = (int)Math.floor(var3 / 16.0); var17 <= (int)Math.floor(var7 / 16.0); var17++) {
         for (int var15 = (int)Math.floor(var1 / 16.0); var15 <= (int)Math.floor(var5 / 16.0); var15++) {
            int var16 = this.ground.texture(var15, var17);
            if (var16 != 0) {
               this.texIdUv(
                  var16,
                  this.sx(var15 * 16),
                  this.sy(var17 * 16),
                  this.sx(var15 * 16 + 16),
                  this.sy(var17 * 16 + 16),
                  0.0F,
                  1.0F,
                  1.0F,
                  0.0F,
                  Math.round(this.ground.alpha(var15, var17) * 255.0F) << 24 | 16777215
               );
            }
         }
      }
   }

   private void plot(HousingPlotsClient.Plot var1, float var2, float var3, float var4, boolean var5, boolean var6, boolean var7, float var8) {
      int var9 = this.stateOf(var1);
      float var10 = this.ease(9000 + (var1.cx * 73 ^ var1.cz * 151) % 900, var6);
      boolean var11 = var4 >= 78.0F;
      if (var9 == 1) {
         this.fill(var2, var3, var2 + var4, var3 + var4, var7 ? -1945236727 : 445431919 + (Math.round(var10 * 22.0F) << 24));
         if (!var5) {
            this.outline(var2 + 3.0F, var3 + 3.0F, var2 + var4 - 3.0F, var3 + var4 - 3.0F, 2.5F, var7 ? 1721490298 : mix(-6562950, -1, var10 * 0.5F));
            if (!(var4 < 50.0F)) {
               String var17 = String.valueOf(var1.number);
               float var18 = var11 ? 18.0F : 14.5F;
               float var19 = Math.max(var11 ? 38.0F : 28.0F, this.tw(var17, var18) + 14.0F);
               float var20 = var11 ? 27.0F : 21.0F;
               this.fill(var2 + 3.0F, var3 + 3.0F, var2 + 3.0F + var19, var3 + 3.0F + var20, var7 ? -10782133 : -6562950);
               this.textMid(var17, var2 + 3.0F + var19 / 2.0F, var3 + 3.0F + var20 / 2.0F, var18, -15589365, 1);
            }
         }
      } else {
         int var12 = var9 == 3 ? -998837 : (var9 == 4 ? -9456920 : 0);
         float var13 = var9 == 3 ? 0.12F : (var9 == 4 ? 0.4F : (var9 == 0 ? 0.74F : 0.56F + 0.3F * var8));
         if (var7) {
            var13 = Math.max(var13, 0.8F);
         }

         if (var5) {
            var13 *= 0.55F;
         }

         this.fill(var2, var3, var2 + var4, var3 + var4, Math.round((var13 - var10 * 0.1F) * 255.0F) << 24 | 920329);
         if (var12 != 0 && !var5) {
            this.outline(var2 + 1.0F, var3 + 1.0F, var2 + var4 - 1.0F, var3 + var4 - 1.0F, 2.5F, var7 ? var12 & 1728053247 : var12);
         } else if (var10 > 0.02F && !var5) {
            this.outline(var2 + 1.0F, var3 + 1.0F, var2 + var4 - 1.0F, var3 + var4 - 1.0F, 1.5F, Math.round(var10 * 150.0F) << 24 | 16777215);
         }

         if (var11 && !var7 && var9 != 0 && (!(var8 > 0.5F) || var9 != 2 || var5)) {
            String var14 = var9 == 3 ? "Ваша" : this.fit(this.ownerOf(var1), 14.5F, var4 - 8.0F);
            float var15 = var2 + var4 / 2.0F;
            float var16 = var3 + var4 - 16.0F;
            this.textMid(var14, var15 + 1.0F, var16 + 1.0F, 14.5F, -804780282, 1);
            this.textMid(var14, var15, var16, 14.5F, var9 == 3 ? -7264 : (var9 == 4 ? -4202246 : -1910584), 1);
         }
      }
   }

   private void frame(HousingPlotsClient.Plot var1, float var2, float var3, float var4) {
      float var5 = 4.0F + (float)Math.sin(this.time * 2.6) * 1.2F;
      float var6 = Math.min(26.0F, var4 * 0.3F);
      float var7 = 6.0F;
      this.outline(var2 - 1.0F, var3 - 1.0F, var2 + var4 + 1.0F, var3 + var4 + 1.0F, 2.5F, -998837);

      for (int var8 = 0; var8 < 4; var8++) {
         boolean var9 = (var8 & 1) == 1;
         boolean var10 = (var8 & 2) == 2;
         float var11 = var9 ? var2 + var4 + var5 : var2 - var5;
         float var12 = var10 ? var3 + var4 + var5 : var3 - var5;
         this.fill(var9 ? var11 - var6 : var11, var10 ? var12 - var7 : var12, var9 ? var11 : var11 + var6, var10 ? var12 : var12 + var7, -998837);
         this.fill(var9 ? var11 - var7 : var11, var10 ? var12 - var6 : var12, var9 ? var11 : var11 + var7, var10 ? var12 : var12 + var6, -998837);
      }
   }

   private static String called(HousingPlotsClient.Plot var0) {
      return var0.number > 0 ? "Участок " + var0.number : "Участок";
   }

   private void pin(HousingPlotsClient.Plot var1, float var2, float var3, float var4, float var5) {
      String var6 = called(var1);
      float var7 = this.tw(var6, 20.0F) + 30.0F;
      float var8 = 38.0F;
      float var9 = (float)Math.sin(this.time * 2.6) * 1.6F;
      boolean var10 = var3 - var8 - 20.0F < var5;
      float var11 = var10 ? var3 + var4 + 18.0F + var9 : var3 - var8 - 18.0F + var9;
      this.fill(var2 - var7 / 2.0F + 2.0F, var11 + 3.0F, var2 + var7 / 2.0F + 2.0F, var11 + var8 + 3.0F, 1342177280);
      this.fill(var2 - var7 / 2.0F, var11, var2 + var7 / 2.0F, var11 + var8, -998837);
      if (var10) {
         this.triangle(var2 - 9.0F, var11, var2 + 9.0F, var11, var2, var11 - 10.0F, -998837);
      } else {
         this.triangle(var2 - 9.0F, var11 + var8, var2 + 9.0F, var11 + var8, var2, var11 + var8 + 10.0F, -998837);
      }

      this.textMid(var6, var2, var11 + var8 / 2.0F, 20.0F, -15068147, 1);
   }

   private void way(float var1, float var2, float var3, float var4) {
      float[] var5 = this.way;
      if (var5 != null && var5.length >= 8) {
         float var6 = 11.0F;
         float var7 = 24.0F + (float)(this.time * 14.0 % var6);
         int var8 = 0;
         float var9 = this.sx(var5[0]);
         float var10 = this.sy(var5[1]);

         for (byte var11 = 2; var11 < var5.length && var8 < this.dots.length / 2; var11 += 2) {
            float var12 = this.sx(var5[var11]);
            float var13 = this.sy(var5[var11 + 1]);

            float var14;
            for (var14 = (float)Math.hypot(var12 - var9, var13 - var10); var7 <= var14 && var8 < this.dots.length / 2; var7 += var6) {
               float var15 = var7 / var14;
               float var16 = var9 + (var12 - var9) * var15;
               float var17 = var10 + (var13 - var10) * var15;
               if (var16 > var1 && var16 < var3 && var17 > var2 && var17 < var4) {
                  this.dots[var8 * 2] = var16;
                  this.dots[var8 * 2 + 1] = var17;
                  var8++;
               }
            }

            var7 -= var14;
            var9 = var12;
            var10 = var13;
         }

         if (var8 != 0) {
            float[] var18 = Arrays.copyOf(this.dots, var8 * 2);
            this.stamps(DOT, var18, var8, 9.0F, -2146826233);
            this.stamps(DOT, this.dots, var8, 5.0F, -1);
         }
      }
   }

   private void manager() {
      Entity var1 = this.mc.level == null ? null : this.mc.level.getEntity(this.npcId);
      if (var1 != null) {
         float var2 = this.sx(var1.getX());
         float var3 = this.sy(var1.getZ());
         float var4 = 17.0F;
         this.fill(var2 - var4 + 2.0F, var3 - var4 + 3.0F, var2 + var4 + 2.0F, var3 + var4 + 3.0F, 1342177280);
         this.fill(var2 - var4, var3 - var4, var2 + var4, var3 + var4, -2307672);
         this.icon(HOUSE, var2, var3, 25.0F, 0.0F, -15068147);
      }
   }

   private void me() {
      if (this.mc.player != null) {
         float var1 = this.sx(this.playerX());
         float var2 = this.sy(this.playerZ());
         this.circle(var1, var2, 19.0F, -1207302137);
         this.icon(ARROW, var1, var2, 28.0F, this.mc.player.getYRot() + 180.0F, -1);
      }
   }

   private void zoomButton(String var1, float var2, float var3, float var4, int var5, boolean var6) {
      boolean var7 = var6 && this.click(var2, var3, var2 + var4, var3 + var4, () -> {
         sound();
         this.zoomBy(var5, (this.vx0 + this.vx1) / 2.0F, (this.vy0 + this.vy1) / 2.0F);
      });
      if (!var6) {
         this.absorb(var2, var3, var2 + var4, var3 + var4, null);
      }

      float var8 = this.ease(8140 + var5, var7);
      float var9 = var2 + var4 / 2.0F;
      float var10 = var3 + var4 / 2.0F;
      float var11 = 8.0F;
      this.fill(var2, var3, var2 + var4, var3 + var4, mix(-401667062, -264621784, var8));
      int var12 = var6 ? mix(-2568773, -1, var8) : -10793409;
      this.fill(var9 - var11, var10 - 1.2F, var9 + var11, var10 + 1.2F, var12);
      if (var5 > 0) {
         this.fill(var9 - 1.2F, var10 - var11, var9 + 1.2F, var10 + var11, var12);
      }

      this.mark(var5 > 0 ? "zoom+" : "zoom-", var2, var3, var2 + var4, var3 + var4);
   }

   private void quarterChips(float var1, float var2, float var3) {
      if (this.quarters.size() >= 2) {
         HousingApp.Quarter var4 = this.quarterOf((int)Math.floor(this.camX / 16.0), (int)Math.floor(this.camZ / 16.0));
         int var5 = 0;

         for (HousingApp.Quarter var7 : this.quarters) {
            String var8 = (var7.area().name().isBlank() ? "Зона " + (var5 + 1) : var7.area().name()) + "  " + var7.free();
            float var9 = this.tw(var8, 15.5F) + 26.0F;
            if (var1 + var9 > var3 - 12.0F) {
               return;
            }

            boolean var10 = this.click(var1, var2, var1 + var9, var2 + 32.0F, () -> {
               sound();
               this.toX = (var7.area().minCx() + var7.area().maxCx() + 1) * 8;
               this.toZ = (var7.area().minCz() + var7.area().maxCz() + 1) * 8;
               this.anchorX = Double.NaN;
            });
            float var11 = this.ease(8150 + var5, var10);
            boolean var12 = var7 == var4;
            this.fill(var1, var2, var1 + var9, var2 + 32.0F, mix(-401667062, -264621784, var11));
            this.outline(var1, var2, var1 + var9, var2 + 32.0F, var12 ? 2.0F : 1.0F, var12 ? -998837 : -10793409);
            this.textMid(var8, var1 + var9 / 2.0F, var2 + 16.0F, 15.5F, var12 ? -923173 : mix(-5003631, -923173, var11), 1);
            this.mark("zone:" + var5++, var1, var2, var1 + var9, var2 + 32.0F);
            var1 += var9 + 8.0F;
         }
      }
   }

   private void tip(HousingPlotsClient.Plot var1, float var2, float var3, float var4) {
      int var5 = this.stateOf(var1);
      String var6 = called(var1) + ", " + (var5 != 2 && var5 != 4 ? (var5 == 1 ? "свободен" : (var5 == 3 ? "ваш" : "не сдаётся вам")) : this.ownerOf(var1));
      float var7 = this.tw(var6, 15.5F) + 24.0F;
      float var8 = Math.max(var2 + 8.0F, Math.min(var4 - var7 - 8.0F, this.mx - var7 / 2.0F));
      float var9 = this.my - 48.0F < var3 + 8.0F ? this.my + 24.0F : this.my - 48.0F;
      this.fill(var8, var9, var8 + var7, var9 + 32.0F, -267251956);
      this.outline(var8, var9, var8 + var7, var9 + 32.0F, 1.0F, -10793409);
      this.textMid(var6, var8 + var7 / 2.0F, var9 + 16.0F, 15.5F, -923173, 1);
   }

   private List<HousingPlotsClient.Plot> search(Map<Long, HousingPlotsClient.Plot> var1, String var2) {
      if (var2.isEmpty()) {
         this.searched = "";
         return List.of();
      } else {
         ArrayList var3 = new ArrayList();
         boolean var4 = var2.chars().allMatch(Character::isDigit);

         for (HousingPlotsClient.Plot var6 : var1.values()) {
            if (var4 ? String.valueOf(var6.number).equals(var2) : this.ownerOf(var6).toLowerCase(Locale.ROOT).contains(var2)) {
               var3.add(var6);
            }
         }

         ((List<HousingPlotsClient.Plot>)var3).sort(Comparator.comparingDouble(var1x -> Math.hypot(var1x.cx * 16 - this.playerX(), var1x.cz * 16 - this.playerZ())));
         this.search.onEnter = () -> {
            if (!var3.isEmpty()) {
               this.choose(key((HousingPlotsClient.Plot)var3.get(++this.found % var3.size())), true);
            }
         };
         if (!var2.equals(this.searched)) {
            this.searched = var2;
            this.found = 0;
            if (!var3.isEmpty()) {
               this.choose(key((HousingPlotsClient.Plot)var3.get(0)), true);
            }
         }

         return var3;
      }
   }

   private void legend(float var1, float var2) {
      String[] var3 = new String[]{"свободен", "занят", "вас вписали", "управляющий"};

      for (int var4 = 0; var4 < var3.length; var4++) {
         if (var4 != 0 && var4 != 2) {
            this.fill(var1, var2 - 8.0F, var1 + 15.0F, var2 + 7.0F, var4 == 1 ? -11910341 : -2307672);
         } else {
            this.outline(var1, var2 - 8.0F, var1 + 15.0F, var2 + 7.0F, 2.5F, var4 == 0 ? -6562950 : -9456920);
         }

         this.textMid(var3[var4], var1 + 23.0F, var2, 16.0F, -5003631, 0);
         var1 += 23.0F + this.tw(var3[var4], 16.0F) + 26.0F;
      }
   }

   private void photo(int var1, int var2, float var3, float var4, float var5, float var6, float var7) {
      this.ground.ask(var1, var2);
      float var8 = (var5 - var3) / var7 * (1.02F + 0.02F * (float)Math.sin(this.time * 0.35));
      float var9 = (var3 + var5) / 2.0F;
      float var10 = (var4 + var6) / 2.0F;
      double var11 = var1 * 16 + 8;
      double var13 = var2 * 16 + 8;
      this.clip(var3, var4, var5, var6);
      this.fill(var3, var4, var5, var6, -15264751);
      int var15 = this.ground.photo(var1, var2);
      float var16 = var15 == 0 ? 0.0F : this.ground.photoAlpha();
      if (var16 < 1.0F) {
         for (int var17 = var2 - 1; var17 <= var2 + 1; var17++) {
            for (int var18 = var1 - 2; var18 <= var1 + 2; var18++) {
               int var19 = this.ground.texture(var18, var17);
               if (var19 != 0) {
                  this.texIdSmooth(
                     var19,
                     var9 + (float)(var18 * 16 - var11) * var8,
                     var10 + (float)(var17 * 16 - var13) * var8,
                     var9 + (float)(var18 * 16 + 16 - var11) * var8,
                     var10 + (float)(var17 * 16 + 16 - var13) * var8,
                     0.0F,
                     0.0F,
                     1.0F,
                     1.0F,
                     -1
                  );
               }
            }
         }
      }

      float var20 = 22.0F * var8;
      float var21 = 14.0F * var8;
      if (var15 != 0) {
         this.texIdSmooth(var15, var9 - var20, var10 - var21, var9 + var20, var10 + var21, 0.0F, 0.0F, 1.0F, 1.0F, Math.round(var16 * 255.0F) << 24 | 16777215);
      }

      this.outline(var9 - 8.0F * var8, var10 - 8.0F * var8, var9 + 8.0F * var8, var10 + 8.0F * var8, 2.0F, -1057963445);
      this.unclip();
      this.outline(var3, var4, var5, var6, 1.0F, -12963544);
   }

   private float fact(String var1, String var2, float var3, float var4, float var5, int var6) {
      this.textMid(var1, var3, var4 + 20.0F, 16.0F, -5003631, 0);
      this.textMid(var2, var5, var4 + 20.0F, 16.0F, var6, 2);
      this.rule(var3, var4 + 40.0F, var5);
      return var4 + 41.0F;
   }

   private static String metres(double var0) {
      return var0 < 995.0 ? Math.max(1L, Math.round(var0)) + " м" : String.format(Locale.ROOT, "%.1f км", var0 / 1000.0).replace('.', ',');
   }

   private static String until(long var0) {
      return DAY.format(Instant.ofEpochMilli(var0).atZone(ZoneId.systemDefault()));
   }

   private static String many(long var0, String var2, String var3, String var4) {
      long var5 = var0 % 100L;
      long var7 = var0 % 10L;
      return var0 + " " + ((var5 <= 10L || var5 >= 20L) && var7 != 0L && var7 <= 4L ? (var7 == 1L ? var2 : var3) : var4);
   }

   private static String span(long var0) {
      long var2 = Math.max(0L, var0) / 60L;
      long var4 = var2 / 1440L;
      long var6 = var2 / 60L % 24L;
      if (var4 > 0L) {
         return many(var4, "день", "дня", "дней") + (var6 > 0L ? " " + many(var6, "час", "часа", "часов") : "");
      } else {
         return var6 > 0L
            ? many(var6, "час", "часа", "часов") + (var2 % 60L > 0L ? " " + many(var2 % 60L, "минута", "минуты", "минут") : "")
            : many(Math.max(1L, var2), "минута", "минуты", "минут");
      }
   }

   private boolean sure(String var1) {
      return this.sure.equals(var1);
   }

   private void ask(String var1, Runnable var2) {
      if (this.sure.equals(var1)) {
         this.sure = "";
         var2.run();
      } else {
         this.sure = var1;
         this.sureAt = System.currentTimeMillis();
      }
   }

   private void side(float var1, float var2, float var3, float var4) {
      HousingPlotsClient.Plot var5 = this.picked();
      if (var5 == null) {
         this.card(var1, var2, var3, var4, false, 0.0F);
         this.textMid("Участок не выбран", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F - 14.0F, 20.0F, -923173, 1);
         this.textMid(
            this.plots().isEmpty() ? "Жилой зоны здесь ещё нет" : "Нажмите на любой на карте",
            (var1 + var3) / 2.0F,
            (var2 + var4) / 2.0F + 16.0F,
            16.0F,
            -5003631,
            1
         );
      } else {
         int var6 = this.stateOf(var5);
         float var7 = Math.max(110.0F, Math.min(238.0F, var4 - var2 - 530.0F));
         float var8 = var2 + var7;
         this.photo(var5.cx, var5.cz, var1, var2, var3, var8, 29.7F);
         var8 += 34.0F;
         this.textMid(called(var5), var1, var8, 29.0F, -923173, 0);
         String var9 = var6 == 1 ? "свободен" : (var6 == 2 ? "занят" : (var6 == 3 ? "ваша квартира" : (var6 == 4 ? "вас вписали" : "не сдаётся вам")));
         this.textMid(var9, var3, var8 + 3.0F, 18.0F, var6 == 1 ? -7552913 : (var6 == 3 ? -998837 : (var6 == 4 ? -9456920 : -5003631)), 2);
         var8 += 24.0F;
         double var10 = var5.cx * 16 + 8;
         double var12 = var5.cz * 16 + 8;
         if (var6 != 2 && var6 != 4) {
            var8 = this.fact("Размер", "16 × 16 блоков", var1, var8, var3, -923173);
         } else {
            var8 = this.tenant(var5, var1, var8, var3);
         }

         var8 = this.fact("До вас", metres(Math.hypot(var10 - this.playerX(), var12 - this.playerZ())), var1, var8, var3, -923173);
         if (this.locker != null) {
            var8 = this.fact("До шкафчика", metres(Math.hypot(var10 - this.locker[0], var12 - this.locker[1])), var1, var8, var3, -923173);
         }

         if (this.factory != null) {
            var8 = this.fact("До завода", metres(Math.hypot(var10 - this.factory[0], var12 - this.factory[1])), var1, var8, var3, -923173);
         }

         float var14 = var4 - 112.0F;
         this.btn("Показать дорогу", var1, var4 - 44.0F, var3, var4, 1, 17.0F, "way", () -> this.showWay(var5));
         if (var6 == 3) {
            long var29 = this.leftNow();
            this.textMid(
               var29 > 0L ? "Оплачена до " + until(System.currentTimeMillis() + var29 * 1000L) : "Срок аренды истёк",
               var1,
               var8 + 24.0F,
               16.0F,
               var29 > 0L ? -5003631 : -2070182,
               0
            );
            this.btn("Открыть мою квартиру", var1, var14, var3, var14 + 58.0F, 0, 20.0F, "mine", () -> this.go(1));
         } else if (var6 != 1) {
            if (var6 == 0) {
               this.words("Этот участок другой стороны или стоит в закрытой зоне.", var1, var8 + 14.0F, 16.0F, var3 - var1, 22.0F, 3, -5003631);
            }

            this.btn(var6 == 0 ? "Недоступен" : "Участок занят", var1, var14, var3, var14 + 58.0F, 3, 20.0F, "rent", () -> {});
         } else if (this.hasApt) {
            this.words("У игрока может быть только одна квартира. Свою можно передать другому.", var1, var8 + 14.0F, 16.0F, var3 - var1, 22.0F, 3, -5003631);
            this.btn("У вас уже есть квартира", var1, var14, var3, var14 + 58.0F, 3, 20.0F, "rent", () -> {});
         } else {
            this.textMid("На сколько", var1, var8 + 27.0F, 16.0F, -5003631, 0);
            float var15 = var8 + 44.0F;
            float var16 = (var3 - var1 - 10.0F) / 2.0F;
            boolean var17 = this.freeHours > 0 || this.dayPrice > 0;
            if (!var17) {
               this.term = 0;
            }

            if (var17) {
               this.termCard(
                  1,
                  this.freeHours > 0 ? "Бесплатно" : num(this.dayPrice) + " $",
                  this.freeHours > 0 ? many(this.freeHours, "час", "часа", "часов") + ", новичку" : "1 день",
                  var1,
                  var15,
                  var1 + var16
               );
            }

            this.termCard(0, num(this.price) + " $", many(this.days, "день", "дня", "дней"), var17 ? var1 + var16 + 10.0F : var1, var15, var3);
            boolean var18 = this.term == 1 && this.freeHours > 0;
            int var19 = var18 ? 0 : (this.term == 1 ? this.dayPrice : this.price);
            long var20 = var18 ? this.freeHours * 3600000L : (this.term == 1 ? 1 : this.days) * 86400000L;
            if (var15 + 74.0F + 32.0F < var14) {
               this.textMid("Будет вашим до " + until(System.currentTimeMillis() + var20), var1, var15 + 74.0F + 21.0F, 16.0F, -5003631, 0);
            }

            String var22 = "rent:" + this.pick + ":" + this.term;
            boolean var23 = this.dollars >= var19;
            String var24 = !var23
               ? "Не хватает " + num(var19 - this.dollars) + " $"
               : (!this.sure(var22) ? "Арендовать" : (var18 ? "Да, занять бесплатно" : "Да, списать " + num(var19) + " $"));
            this.btn(var24, var1, var14, var3, var14 + 58.0F, var23 ? 0 : 3, 20.0F, "rent", () -> this.ask(var22, () -> this.send(3, var2xx -> {
               var2xx.writeVarInt(var5.cx);
               var2xx.writeVarInt(var5.cz);
               var2xx.writeVarInt(this.term);
            })));
         }
      }
   }

   private float tenant(HousingPlotsClient.Plot var1, float var2, float var3, float var4) {
      String var5 = this.ownerOf(var1);
      this.face(var1.ownerId, var5, var4 - 26.0F - this.tw(var5, 16.0F) - 10.0F, var3 + 7.0F, 26.0F);
      this.textMid("Живёт", var2, var3 + 20.0F, 16.0F, -5003631, 0);
      this.textMid(var5, var4, var3 + 20.0F, 16.0F, -923173, 2);
      this.rule(var2, var3 + 40.0F, var4);
      var3 += 41.0F;
      long var6 = (var1.until - System.currentTimeMillis()) / 1000L;
      if (var1.rented()) {
         var3 = this.fact("Оплачено ещё на", var6 > 0L ? span(var6) : "срок истёк", var2, var3, var4, var6 > 0L ? -923173 : -2070182);
      }

      for (HousingApp.Guest var9 : this.guests) {
         if (var9.cx() == var1.cx && var9.cz() == var1.cz) {
            var3 = this.fact("Вам можно", LEVELS[Math.max(1, Math.min(3, var9.level()))].toLowerCase(Locale.ROOT), var2, var3, var4, -9456920);
         }
      }

      return var3;
   }

   private void termCard(int var1, String var2, String var3, float var4, float var5, float var6) {
      boolean var7 = this.term == var1;
      float var8 = this.ease(8160 + var1, this.click(var4, var5, var6, var5 + 74.0F, () -> {
         sound();
         this.term = var1;
         this.sure = "";
      }));
      this.card(var4, var5, var6, var5 + 74.0F, var7, var8);
      this.textMid(var2, var4 + 16.0F, var5 + 27.0F, 21.0F, var7 ? -998837 : -923173, 0);
      this.textMid(var3, var4 + 16.0F, var5 + 51.0F, 15.5F, -5003631, 0);
      this.mark("term:" + var1, var4, var5, var6, var5 + 74.0F);
   }

   private void showWay(HousingPlotsClient.Plot var1) {
      Navigation.set(called(var1).toUpperCase(Locale.ROOT), var1.cx * 16 + 8, var1.cz * 16 + 8, 900);
      if (this.mc.player != null) {
         this.mc.player.displayClientMessage(Component.literal(called(var1) + ": дорога на миникарте, метка на карте планшета"), true);
      }

      this.closeApp();
   }

   private void face(UUID var1, String var2, float var3, float var4, float var5) {
      PlayerInfo var6 = this.mc.getConnection() == null ? null : (var1 != null ? this.mc.getConnection().getPlayerInfo(var1) : this.mc.getConnection().getPlayerInfo(var2));
      ResourceLocation var7 = var6 != null ? var6.getSkinLocation() : (var1 != null ? DefaultPlayerSkin.getDefaultSkin(var1) : DefaultPlayerSkin.getDefaultSkin());
      this.texUv(var7, var3, var4, var3 + var5, var4 + var5, 0.125F, 0.125F, 0.25F, 0.25F, -1);
      this.texUv(var7, var3, var4, var3 + var5, var4 + var5, 0.625F, 0.125F, 0.75F, 0.25F, -1);
   }

   private long leftNow() {
      return this.secondsLeft - (System.currentTimeMillis() - this.stateAt) / 1000L;
   }

   private String numberOf(int var1, int var2) {
      HousingPlotsClient.Plot var3 = this.plots().get(ChunkPos.asLong(var1, var2));
      return var3 != null && var3.number > 0 ? "Участок " + var3.number : "Участок";
   }

   private void home(float var1, float var2, float var3, float var4) {
      float var5 = Math.min(704.0F, (var3 - var1) * 0.47F);
      float var6 = Math.min(var5 * 28.0F / 44.0F, var4 - var2 - 150.0F);
      float var7 = var1 + var5 + 34.0F;
      if (!this.hasApt) {
         this.noHome(var1, var2, var1 + var5, var2 + var6, var7, var3, var4);
      } else {
         this.photo(this.aptCx, this.aptCz, var1, var2, var1 + var5, var2 + var6, 44.0F);
         float var8 = var2;
         if (this.incoming) {
            var8 = this.offer(var7, var2, var3) + 18.0F;
         }

         long var9 = this.leftNow();
         boolean var11 = var9 > 0L;
         this.textMid(this.numberOf(this.aptCx, this.aptCz), var7, var8 + 18.0F, 34.0F, -923173, 0);
         this.textMid(var11 ? "оплачена" : "срок истёк", var3, var8 + 21.0F, 18.0F, var11 ? -7552913 : -2070182, 2);
         HousingApp.Quarter var12 = this.quarterOf(this.aptCx, this.aptCz);
         this.textMid(
            (var12 != null && !var12.area().name().isBlank() ? var12.area().name() : "Жилая зона") + ", поставлено блоков: " + num(this.placed),
            var7,
            var8 + 52.0F,
            16.0F,
            -5003631,
            0
         );
         var8 += 84.0F;
         long var13 = System.currentTimeMillis();
         this.textMid(
            var11 ? "Осталось " + span(var9) : "Продлите: через " + span(var9 + this.graceHours * 3600L) + " освободится",
            var7,
            var8 + 12.0F,
            25.0F,
            var11 ? -998837 : -2070182,
            0
         );
         this.textMid(var11 ? "до " + until(var13 + var9 * 1000L) : "вещи пропадут", var3, var8 + 14.0F, 16.0F, -5003631, 2);
         var8 += 40.0F;
         boolean var15 = Math.max(0L, var9) + this.days * 86400L <= this.maxDays * 86400L;
         float var16 = 5.0F;
         float var17 = (var3 - var7 - var16 * (this.maxDays - 1)) / this.maxDays;
         float var18 = (float)Math.max(0L, var9) / 86400.0F;
         boolean var19 = var15 && this.hoverExtend;

         for (int var20 = 0; var20 < this.maxDays; var20++) {
            float var21 = var7 + var20 * (var17 + var16);
            float var22 = Math.max(0.0F, Math.min(1.0F, var18 - var20));
            float var23 = var19 ? Math.max(0.0F, Math.min(1.0F, var18 + this.days - var20)) : 0.0F;
            this.fill(var21, var8, var21 + var17, var8 + 16.0F, -13752545);
            float var24 = this.ease(8300 + var20, var23, 12.0F);
            if (var24 > 0.01F) {
               this.fill(var21, var8, var21 + var17 * var24, var8 + 16.0F, -8756176);
            }

            if (var22 > 0.0F) {
               this.fill(var21, var8, var21 + var17 * var22, var8 + 16.0F, -998837);
            }
         }

         var8 += 28.0F;
         this.textMid("Вперёд можно оплатить не больше " + many(this.maxDays, "дня", "дней", "дней"), var7, var8 + 8.0F, 15.0F, -8161174, 0);
         var8 += 32.0F;
         String var31 = !var15
            ? "Оплачено на весь срок"
            : (
               this.dollars < this.price
                  ? "Не хватает " + num(this.price - this.dollars) + " $"
                  : (
                     this.sure("extend")
                        ? "Да, списать " + num(this.price) + " $"
                        : "Продлить на " + many(this.days, "день", "дня", "дней") + " за " + num(this.price) + " $"
                  )
            );
         float var32 = var7 + (var3 - var7) * 0.62F;
         this.hoverExtend = this.btn(
            var31,
            var7,
            var8,
            var32,
            var8 + 58.0F,
            var15 && this.dollars >= this.price ? 0 : 3,
            20.0F,
            "extend",
            () -> this.ask("extend", () -> this.send(4, var0 -> var0.writeUtf("", 16)))
         );
         this.btn("Показать дорогу", var32 + 12.0F, var8, var3, var8 + 58.0F, 1, 17.0F, "way", () -> {
            HousingPlotsClient.Plot var1x = this.plots().get(ChunkPos.asLong(this.aptCx, this.aptCz));
            if (var1x != null) {
               this.showWay(var1x);
            }
         });
         var8 += 84.0F;
         this.rule(var7, var8, var3);
         var8 = this.give(var7, var8 + 24.0F, var3);
         this.rule(var7, var8, var3);
         this.rules(var7, var8 + 22.0F, var3, var4);
         this.guests(var1, var2 + var6 + 24.0F, var1 + var5, var4);
      }
   }

   private void rules(float var1, float var2, float var3, float var4) {
      String[] var5 = new String[]{
         "Стройте на " + many(this.up, "блок", "блока", "блоков") + " вверх от земли и копайте на " + many(this.down, "блок", "блока", "блоков") + " вниз.",
         "Взрывы и чужие игроки вашу квартиру не ломают.",
         "После срока даётся " + many(this.graceHours, "час", "часа", "часов") + ": забрать вещи или продлить."
      };

      for (String var9 : var5) {
         if (var2 + 20.0F > var4) {
            return;
         }

         this.fill(var1, var2 + 6.0F, var1 + 6.0F, var2 + 12.0F, -998837);
         var2 = this.words(var9, var1 + 18.0F, var2, 16.0F, var3 - var1 - 18.0F, 22.0F, 2, -5003631) + 6.0F;
      }
   }

   private float give(float var1, float var2, float var3) {
      this.textMid("Передать другому игроку", var1, var2 + 8.0F, 19.0F, -923173, 0);
      var2 += 32.0F;
      if (!this.outgoing.isEmpty()) {
         this.card(var1, var2, var3, var2 + 48.0F, true, 0.0F);
         this.face(null, this.outgoing, var1 + 11.0F, var2 + 11.0F, 26.0F);
         this.textMid("Ждём ответа: " + this.outgoing, var1 + 48.0F, var2 + 24.0F, 17.0F, -923173, 0);
         this.btn("Отозвать", var3 - 130.0F, var2 + 7.0F, var3 - 7.0F, var2 + 41.0F, 2, 16.0F, "cancel", () -> this.send(10, null));
         return var2 + 66.0F;
      } else {
         String var4 = this.heir.text.trim();
         this.field(this.heir, var1, var2, var1 + 300.0F, var2 + 42.0F, 16.0F, -923173, -8161174, -14475752, -12963544, -998837);
         this.mark("heir", var1, var2, var1 + 300.0F, var2 + 42.0F);
         this.btn(
            this.sure("give:" + var4) ? "Да, отдать квартиру" : "Передать",
            var1 + 312.0F,
            var2,
            var1 + 312.0F + 210.0F,
            var2 + 42.0F,
            var4.isEmpty() ? 3 : (this.sure("give:" + var4) ? 2 : 1),
            17.0F,
            "give",
            () -> this.ask("give:" + var4, () -> this.send(6, var1xxx -> var1xxx.writeUtf(var4, 16)))
         );
         var2 += 54.0F;
         return this.words(
               this.sure("give:" + var4)
                  ? "Срок и всё, что вы построили, уйдут вместе с ней. Деньги не вернутся."
                  : "Он должен быть в сети и ответить у управляющего за 10 минут. Своей квартиры у него быть не должно.",
               var1,
               var2,
               15.0F,
               var3 - var1,
               21.0F,
               2,
               this.sure("give:" + var4) ? -2070182 : -8161174
            )
            + 14.0F;
      }
   }

   private float offer(float var1, float var2, float var3) {
      this.card(var1, var2, var3, var2 + 122.0F, true, 0.0F);
      this.face(null, this.incFrom, var1 + 18.0F, var2 + 20.0F, 34.0F);
      long var4 = this.incSeconds - (System.currentTimeMillis() - this.stateAt) / 1000L;
      this.textMid(this.incFrom + " передаёт вам квартиру", var1 + 66.0F, var2 + 28.0F, 19.0F, -923173, 0);
      this.textMid(this.numberOf(this.incCx, this.incCz) + ", на ответ осталось " + span(var4), var1 + 66.0F, var2 + 51.0F, 15.5F, -5003631, 0);
      this.btn(
         "Принять",
         var1 + 18.0F,
         var2 + 72.0F,
         var1 + 228.0F,
         var2 + 110.0F,
         this.hasApt ? 3 : 0,
         17.0F,
         "accept",
         () -> this.send(7, var0 -> var0.writeBoolean(true))
      );
      this.btn(
         "Отказаться", var1 + 240.0F, var2 + 72.0F, var1 + 450.0F, var2 + 110.0F, 1, 17.0F, "refuse", () -> this.send(7, var0 -> var0.writeBoolean(false))
      );
      return var2 + 122.0F;
   }

   private void noHome(float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      HousingPlotsClient.Plot var8 = this.picked();
      if (var8 != null) {
         this.photo(var8.cx, var8.cz, var1, var2, var3, var4, 44.0F);
      } else {
         this.card(var1, var2, var3, var4, false, 0.0F);
         this.icon(HOUSE, (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 96.0F, 0.0F, -10793409);
      }

      float var9 = var2;
      if (this.incoming) {
         var9 = this.offer(var5, var2, var6) + 18.0F;
      }

      this.textMid("У вас пока нет квартиры", var5, var9 + 18.0F, 30.0F, -923173, 0);
      var9 = this.words(
         "Снимите свободный участок: "
            + (this.freeHours > 0 ? "первые " + many(this.freeHours, "час", "часа", "часов") + " бесплатно, дальше " : "")
            + num(this.price)
            + " $ за "
            + many(this.days, "день", "дня", "дней")
            + (this.dayPrice > 0 && this.freeHours <= 0 ? " или " + num(this.dayPrice) + " $ за один" : "")
            + ". Внутри вы строите, ставите сундуки и вписываете друзей.",
         var5,
         var9 + 52.0F,
         17.0F,
         Math.min(720.0F, var6 - var5),
         24.0F,
         3,
         -5003631
      );
      this.btn("Выбрать участок", var5, var9 + 18.0F, var5 + 300.0F, var9 + 76.0F, 0, 20.0F, "choose", () -> this.go(0));
      this.rule(var5, var9 + 104.0F, var6);
      this.rules(var5, var9 + 126.0F, var6, var7);
      this.guests(var1, var4 + 24.0F, var3, var7);
   }

   private void guests(float var1, float var2, float var3, float var4) {
      if (this.guests.isEmpty()) {
         if (var2 + 50.0F < var4) {
            this.words(
               "Вас пока никуда не вписали. Когда друг даст доступ к своей квартире, она появится здесь.", var1, var2, 15.5F, var3 - var1, 22.0F, 2, -8161174
            );
         }
      } else {
         this.textMid("Вас вписали", var1, var2 + 8.0F, 19.0F, -923173, 0);
         var2 += 32.0F;

         for (HousingApp.Guest var6 : this.guests) {
            if (var2 + 50.0F > var4) {
               return;
            }

            this.card(var1, var2, var3, var2 + 50.0F, false, 0.0F);
            this.face(null, var6.owner(), var1 + 12.0F, var2 + 12.0F, 26.0F);
            this.textMid(var6.owner(), var1 + 50.0F, var2 + 25.0F, 17.0F, -923173, 0);
            this.textMid(
               this.numberOf(var6.cx(), var6.cz()) + ", " + LEVELS[Math.max(1, Math.min(3, var6.level()))].toLowerCase(Locale.ROOT),
               var1 + 60.0F + this.tw(var6.owner(), 17.0F),
               var2 + 26.0F,
               15.0F,
               -5003631,
               0
            );
            String var7 = "extend:" + var6.owner();
            this.btn("На карте", var3 - 112.0F, var2 + 8.0F, var3 - 8.0F, var2 + 42.0F, 1, 15.5F, null, () -> {
               this.go(0);
               this.choose(ChunkPos.asLong(var6.cx(), var6.cz()), true);
            });
            if (var6.level() == 3) {
               this.btn(
                  this.sure(var7) ? "Да, списать" : "Продлить: " + num(this.price) + " $",
                  var3 - 292.0F,
                  var2 + 8.0F,
                  var3 - 120.0F,
                  var2 + 42.0F,
                  this.dollars >= this.price ? 1 : 3,
                  15.5F,
                  null,
                  () -> this.ask(var7, () -> this.send(4, var1xxx -> var1xxx.writeUtf(var6.owner(), 16)))
               );
            }

            var2 += 58.0F;
         }
      }
   }

   private void people(float var1, float var2, float var3, float var4) {
      if (!this.hasApt) {
         this.icon(KEY, (var1 + var3) / 2.0F, (var2 + var4) / 2.0F - 90.0F, 92.0F, -35.0F, -10793409);
         this.textMid("Сначала снимите участок", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F - 10.0F, 26.0F, -923173, 1);
         this.textMid("Вписывать друзей можно только в свою квартиру.", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F + 26.0F, 17.0F, -5003631, 1);
         this.btn(
            "Выбрать участок",
            (var1 + var3) / 2.0F - 150.0F,
            (var2 + var4) / 2.0F + 58.0F,
            (var1 + var3) / 2.0F + 150.0F,
            (var2 + var4) / 2.0F + 114.0F,
            0,
            20.0F,
            "choose",
            () -> this.go(0)
         );
      } else {
         float var5 = var1 + 560.0F;
         float var6 = var5 + 44.0F;
         this.textMid("Вписать игрока", var1, var2 + 14.0F, 25.0F, -923173, 0);
         float var7 = var2 + 48.0F;
         this.field(this.nick, var1, var7, var5, var7 + 46.0F, 16.0F, -923173, -8161174, -14475752, -12963544, -998837);
         this.mark("nick", var1, var7, var5, var7 + 46.0F);
         var7 += 56.0F;
         String var8 = this.nick.text.trim();
         List<String> var9 = this.online(var8);
         float var10 = var1;

         for (String var12 : var9) {
            float var13 = this.tw(var12, 15.5F) + 46.0F;
            if (var10 + var13 > var5) {
               break;
            }

            boolean var14 = this.click(var10, var7, var10 + var13, var7 + 34.0F, () -> {
               sound();
               this.nick.set(var12);
            });
            float var15 = this.ease(var12.hashCode(), var14);
            this.fill(var10, var7, var10 + var13, var7 + 34.0F, mix(-14475752, -13949666, var15));
            this.outline(var10, var7, var10 + var13, var7 + 34.0F, 1.0F, mix(-12963544, -10793409, var15));
            this.face(null, var12, var10 + 7.0F, var7 + 7.0F, 20.0F);
            this.textMid(var12, var10 + 35.0F, var7 + 17.0F, 15.5F, mix(-5003631, -923173, var15), 0);
            var10 += var13 + 8.0F;
         }

         if (var9.isEmpty()) {
            this.textMid(
               var8.isEmpty() ? "Ник можно ввести и того, кто сейчас не в сети" : "Такого сейчас нет в сети, но вписать можно",
               var1,
               var7 + 17.0F,
               15.5F,
               -8161174,
               0
            );
         }

         var7 += 58.0F;
         this.textMid("Что ему можно", var1, var7 + 6.0F, 16.0F, -5003631, 0);
         var7 += 26.0F;

         for (int var26 = 1; var26 <= 3; var26++) {
            int var28 = var26;
            float var30 = this.ease(8200 + var26, this.click(var1, var7, var5, var7 + 68.0F, () -> {
               sound();
               this.trustLevel = var28;
            }));
            this.card(var1, var7, var5, var7 + 68.0F, this.trustLevel == var26, var30);
            this.textMid(LEVELS[var26], var1 + 18.0F, var7 + 24.0F, 19.0F, this.trustLevel == var26 ? -998837 : -923173, 0);
            this.textMid(LEVEL_TEXT[var26], var1 + 18.0F, var7 + 48.0F, 15.5F, -5003631, 0);
            this.mark("level:" + var26, var1, var7, var5, var7 + 68.0F);
            var7 += 78.0F;
         }

         boolean var27 = this.trusted.size() >= this.maxTrusted && this.trusted.stream().noneMatch(var1x -> var1x.name().equalsIgnoreCase(var8));
         this.btn(var27 ? "Список полон" : "Вписать", var1, var7 + 10.0F, var5, var7 + 68.0F, !var8.isEmpty() && !var27 ? 0 : 3, 20.0F, "trust", () -> {
            this.trust(var8, this.trustLevel);
            this.nick.clear();
         });
         this.words("Передать или освободить квартиру может только владелец.", var1, var7 + 84.0F, 15.5F, var5 - var1, 22.0F, 2, -8161174);
         this.fill(var6 - 22.0F, var2, var6 - 21.0F, var4, -12963544);
         this.textMid("В вашей квартире", var6, var2 + 14.0F, 25.0F, -923173, 0);
         this.textMid(this.trusted.size() + " из " + this.maxTrusted, var3, var2 + 16.0F, 17.0F, -5003631, 2);
         var7 = var2 + 48.0F;
         if (this.trusted.isEmpty()) {
            this.textMid("Пока никого. Впишите тех, с кем живёте.", var6, var7 + 14.0F, 17.0F, -5003631, 0);
         }

         for (HousingApp.Trusted var31 : this.trusted) {
            if (var7 + 66.0F > var4) {
               break;
            }

            this.card(var6, var7, var3, var7 + 66.0F, false, 0.0F);
            this.face(null, var31.name(), var6 + 15.0F, var7 + 15.0F, 36.0F);
            this.textMid(this.fit(var31.name(), 19.0F, 230.0F), var6 + 66.0F, var7 + 34.0F, 19.0F, -923173, 0);
            String var32 = "out:" + var31.name();
            this.btn(
               this.sure(var32) ? "Точно?" : "Убрать",
               var3 - 118.0F,
               var7 + 13.0F,
               var3 - 14.0F,
               var7 + 53.0F,
               2,
               16.0F,
               "out:" + var31.name(),
               () -> this.ask(var32, () -> this.trust(var31.name(), 0))
            );
            float var33 = 104.0F;
            float var16 = var3 - 132.0F - 3.0F * var33;

            for (int var17 = 1; var17 <= 3; var17++) {
               int var18 = var17;
               boolean var19 = var31.level() == var17;
               float var20 = var16 + (var17 - 1) * var33;
               float var21 = this.ease((var31.name() + var17).hashCode(), this.click(var20, var7 + 13.0F, var20 + var33, var7 + 53.0F, () -> {
                  sound();
                  if (!var19) {
                     this.trust(var31.name(), var18);
                  }
               }));
               this.fill(var20, var7 + 13.0F, var20 + var33, var7 + 53.0F, var19 ? -13424358 : mix(-14870251, -13686752, var21));
               this.outline(var20, var7 + 13.0F, var20 + var33, var7 + 53.0F, var19 ? 2.0F : 1.0F, var19 ? -998837 : -12963544);
               this.textMid(LEVELS[var17], var20 + var33 / 2.0F, var7 + 33.0F, 15.5F, var19 ? -998837 : mix(-5003631, -923173, var21), 1);
               this.mark("set:" + var31.name() + ":" + var17, var20, var7 + 13.0F, var20 + var33, var7 + 53.0F);
            }

            var7 += 76.0F;
         }
      }
   }

   private void trust(String var1, int var2) {
      this.send(5, var2x -> {
         var2x.writeUtf(var1, 16);
         var2x.writeByte(var2);
      });
   }

   private List<String> online(String var1) {
      ArrayList var2 = new ArrayList();
      if (this.mc.getConnection() != null && this.mc.player != null) {
         String var3 = var1.toLowerCase(Locale.ROOT);
         String var4 = this.mc.player.getGameProfile().getName();

         for (PlayerInfo var6 : this.mc.getConnection().getOnlinePlayers()) {
            String var7 = var6.getProfile().getName();
            if (var7 != null
               && !var7.isEmpty()
               && var7.length() <= 16
               && !var7.equals(var4)
               && !var7.equals(var1)
               && (var3.isEmpty() || var7.toLowerCase(Locale.ROOT).contains(var3))
               && !this.trusted.stream().anyMatch(var1x -> var1x.name().equalsIgnoreCase(var7))) {
               var2.add(var7);
            }
         }

         var2.sort(
            Comparator.<String, Boolean>comparing(var1x -> !var1x.toLowerCase(Locale.ROOT).startsWith(var3)).thenComparing(String.CASE_INSENSITIVE_ORDER)
         );
         return (List<String>)(var2.size() > 5 ? var2.subList(0, 5) : var2);
      } else {
         return var2;
      }
   }

   private void shop(float var1, float var2, float var3, float var4) {
      float var5 = var3 - 416.0F - 18.0F;
      float var6 = var1;

      for (int var7 = 0; var7 < CATS.length; var7++) {
         if (var7 != 4 || !this.lots.stream().noneMatch(var0 -> var0.cat() == 4)) {
            int catIdx = var7;
            float var8 = this.tw(CATS[var7], 17.0F) + 36.0F;
            float var10 = this.ease(8250 + var7, this.click(var6, var2, var6 + var8, var2 + 40.0F, () -> {
               sound();
               this.cat = catIdx;
               this.shopRow = 0;
               this.lot = -1;
            }));
            this.card(var6, var2, var6 + var8, var2 + 40.0F, this.cat == var7, var10);
            this.textMid(CATS[var7], var6 + var8 / 2.0F, var2 + 20.0F, 17.0F, this.cat == var7 ? -998837 : mix(-5003631, -923173, var10), 1);
            this.mark("cat:" + var7, var6, var2, var6 + var8, var2 + 40.0F);
            var6 += var8 + 8.0F;
         }
      }

      ArrayList var24 = new ArrayList();

      for (HousingApp.Lot var9 : this.lots) {
         if (var9.cat() == this.cat) {
            var24.add(var9);
         }
      }

      if (this.lot < 0 && !var24.isEmpty()) {
         this.lot = ((HousingApp.Lot)var24.get(0)).index();
      }

      float var26 = var2 + 56.0F;
      float var27 = 10.0F;
      int var28 = Math.max(3, (int)((var5 - var1 + var27) / 196.0F));
      float var11 = (var5 - var1 - var27 * (var28 - 1)) / var28;
      float var12 = 184.0F;
      int var13 = Math.max(1, (int)((var4 - var26 + var27) / (var12 + var27)));
      int var14 = Math.max(0, (var24.size() + var28 - 1) / var28 - var13);
      this.shopRow = Math.max(0, Math.min(var14, this.shopRow));
      this.wheel(var1, var26, var5, var4, var2x -> this.shopRow = Math.max(0, Math.min(var14, this.shopRow - var2x)));

      for (int var15 = this.shopRow * var28; var15 < var24.size() && var15 < (this.shopRow + var13) * var28; var15++) {
         HousingApp.Lot var16 = (HousingApp.Lot)var24.get(var15);
         float var17 = var1 + var15 % var28 * (var11 + var27);
         float var18 = var26 + (var15 / var28 - this.shopRow) * (var12 + var27);
         float var19 = this.ease(8400 + var16.index(), this.click(var17, var18, var17 + var11, var18 + var12, () -> {
            sound();
            this.lot = var16.index();
         }));
         this.card(var17, var18, var17 + var11, var18 + var12, this.lot == var16.index(), var19);
         int var20 = ItemIcons.texture(var16.item(), "");
         float var21 = 74.0F + 5.0F * var19;
         float var22 = var17 + var11 / 2.0F;
         float var23 = var18 + 62.0F;
         if (var20 != 0) {
            this.texId(var20, var22 - var21 / 2.0F, var23 - var21 / 2.0F, var22 + var21 / 2.0F, var23 + var21 / 2.0F, -1);
         }

         if (var16.count() > 1) {
            this.textMid("×" + var16.count(), var17 + var11 - 12.0F, var18 + 20.0F, 15.5F, -5003631, 2);
         }

         this.textMid(this.fit(var16.label(), 16.0F, var11 - 16.0F), var22, var18 + 126.0F, 16.0F, -923173, 1);
         this.textMid(num(var16.price()) + " $", var22, var18 + 157.0F, 18.0F, this.dollars >= var16.price() ? -998837 : -2070182, 1);
         this.mark("lot:" + var16.index(), var17, var18, var17 + var11, var18 + var12);
      }

      if (var14 > 0) {
         float var29 = (var4 - var26) / (var14 + var13) * var13;
         float var30 = var26 + (var4 - var26 - var29) * this.shopRow / var14;
         this.fill(var5 + 6.0F, var26, var5 + 9.0F, var4, -13752545);
         this.fill(var5 + 6.0F, var30, var5 + 9.0F, var30 + var29, -4217476);
      }

      this.lotSide(var5 + 18.0F, var2, var3, var4);
   }

   private void lotSide(float var1, float var2, float var3, float var4) {
      HousingApp.Lot var5 = null;

      for (HousingApp.Lot var7 : this.lots) {
         if (var7.index() == this.lot) {
            var5 = var7;
         }
      }

      if (var5 == null) {
         this.card(var1, var2, var3, var4, false, 0.0F);
         this.textMid("Товаров пока нет", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 19.0F, -5003631, 1);
      } else {
         float var14 = Math.max(140.0F, Math.min(238.0F, var4 - var2 - 470.0F));
         float var15 = var2 + var14;
         this.fill(var1, var2, var3, var15, -15791094);
         this.outline(var1, var2, var3, var15, 1.0F, -12963544);
         int var8 = ItemIcons.textureLarge(var5.item(), "");
         float var9 = var14 * 0.74F + 4.0F * (float)Math.sin(this.time * 1.4);
         float var10 = (var1 + var3) / 2.0F;
         float var11 = var2 + var14 / 2.0F;
         if (var8 != 0) {
            this.texId(var8, var10 - var9 / 2.0F, var11 - var9 / 2.0F, var10 + var9 / 2.0F, var11 + var9 / 2.0F, -1);
         }

         var15 += 34.0F;
         this.textMid(this.fit(var5.label(), 27.0F, var3 - var1), var1, var15, 27.0F, -923173, 0);
         var15 += 24.0F;
         var15 = this.fact("В наборе", var5.count() + " шт.", var1, var15, var3, -923173);
         var15 = this.fact("Цена", num(var5.price()) + " $", var1, var15, var3, -998837);
         var15 = this.fact("Останется", num(Math.max(0, this.dollars - var5.price())) + " $", var1, var15, var3, -923173);
         this.words(
            "Покупка сразу падает в инвентарь. Если места нет, она не пройдёт и деньги не спишутся.",
            var1,
            var15 + 14.0F,
            15.5F,
            var3 - var1,
            22.0F,
            3,
            -8161174
         );
         if (this.deliveries > 0) {
            float var12 = var4 - 58.0F - 78.0F;
            this.card(var1, var12, var3, var12 + 64.0F, true, 0.0F);
            this.textMid("Ждут выдачи: " + this.deliveries, var1 + 16.0F, var12 + 32.0F, 17.0F, -923173, 0);
            this.btn("Забрать", var3 - 126.0F, var12 + 12.0F, var3 - 12.0F, var12 + 52.0F, 1, 16.0F, "claim", () -> this.send(9, null));
         }

         int var21 = var5.index();
         boolean var13 = this.dollars >= var5.price();
         this.btn(
            var13 ? "Купить за " + num(var5.price()) + " $" : "Не хватает " + num(var5.price() - this.dollars) + " $",
            var1,
            var4 - 58.0F,
            var3,
            var4,
            var13 ? 0 : 3,
            20.0F,
            "buy",
            () -> this.send(8, var1xx -> var1xx.writeVarInt(var21))
         );
      }
   }

   public String stateForTests() {
      HousingPlotsClient.Plot var1 = this.picked();
      return "tab "
         + this.tab
         + ", plots "
         + this.plots().size()
         + ", zones "
         + this.quarters.size()
         + ", pick "
         + (var1 == null ? "-" : var1.number + "/" + this.stateOf(var1))
         + ", way "
         + (this.way == null ? 0 : this.way.length / 2)
         + ", "
         + this.ground.state();
   }

   public boolean settledForTests() {
      return this.ground.settled()
         && this.seeking == null
         && this.ground.photo(this.pick == Long.MIN_VALUE ? 0 : ChunkPos.getX(this.pick), this.pick == Long.MIN_VALUE ? 0 : ChunkPos.getZ(this.pick))
            != 0;
   }

   public boolean pickFreeForTests() {
      for (HousingPlotsClient.Plot var2 : this.plots().values()) {
         if (this.stateOf(var2) == 1) {
            this.choose(key(var2), true);
            return true;
         }
      }

      return false;
   }

   public void typeForTests(String var1, String var2) {
      AppWindow.Field var3 = var1.equals("search") ? this.search : (var1.equals("heir") ? this.heir : this.nick);
      var3.set(var2);
   }

   private record Guest(String owner, int cx, int cz, int level) {
   }

   private record Lot(int index, int cat, String item, int count, int price, String label) {
   }

   private record Quarter(HousingPlotsClient.Area area, int free, int all) {
   }

   private record Trusted(String name, int level) {
   }
}
