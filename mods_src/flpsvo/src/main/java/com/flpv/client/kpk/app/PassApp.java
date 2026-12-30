package com.flpv.client.kpk.app;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.gunskin.CaseSkins;
import com.flpv.look.LookFaceMasks;
import com.flpv.pass.FLPVBattlePass;
import com.tacz.guns.api.TimelessAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class PassApp extends StyledApp {
   private static boolean known;
   private static String season = "";
   private static String about = "";
   private static int seasonNo;
   private static int daysLeft;
   private static int per = 1000;
   private static int passPrice;
   private static int levelPrice;
   private static int levels;
   private static long xp;
   private static boolean pass;
   private static final List<PassApp.Cell> FREE = new ArrayList<>();
   private static final List<PassApp.Cell> PAID = new ArrayList<>();
   private static final List<PassApp.Place> TOP = new ArrayList<>();
   private static String result = "";
   private static boolean resultOk;
   private static boolean resultFresh;
   public static boolean shortKnown;
   public static boolean shortOpen;
   public static int shortPer = 1000;
   public static int shortLevels;
   public static int shortGained;
   public static int tasksDone;
   public static int tasksAll;
   public static long shortXp;
   public static long gainedAt;
   private static final List<PassApp.Task> TASKS = new ArrayList<>();
   private static boolean tasksKnown;
   private static long msToReset;
   private static long receivedAt;
   private static long owed;
   private static int foundCases;
   private static int allXp;
   private static int rerolls;
   private static int streak;
   private static int streakDays = 7;
   private static int tab;
   private static final String[] TABS = new String[]{"Пропуск", "Задания дня", "Рейтинг"};
   private static final int[] TIER_COLOR = new int[]{-6643569, -10508071, -5210896};
   private static final String[] TIER_NAME = new String[]{"легко", "средне", "сложно"};
   private float pollIn;
   private float scroll = -1.0F;
   private float scrollTo;
   private float grow;
   private int asking;
   private static final Map<String, ResourceLocation> PICS = new HashMap<>();
   private static final float CW = 116.0F;
   private static final float CH = 108.0F;
   private static final float PITCH = 124.0F;
   private int shownKey = -1;
   private GunSkinPreview heroView;
   private String heroKey = "";

   public PassApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("pass", 1);
      AppsClient.send("ctr", 1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         season = var1.readUtf(64);
         about = var1.readUtf(400);
         seasonNo = var1.readVarInt();
         daysLeft = var1.readVarInt();
         per = Math.max(1, var1.readVarInt());
         xp = var1.readVarLong();
         pass = var1.readBoolean();
         passPrice = var1.readVarInt();
         levelPrice = var1.readVarInt();
         int var2 = Math.min(100, var1.readVarInt());
         ArrayList var3 = new ArrayList();
         ArrayList var4 = new ArrayList();

         for (int var5 = 0; var5 < var2; var5++) {
            for (int var6 = 0; var6 < 2; var6++) {
               FLPVBattlePass.Reward var7 = new FLPVBattlePass.Reward(var1.readUtf(8), var1.readUtf(80), var1.readVarInt());
               (var6 == 0 ? var3 : var4).add(new PassApp.Cell(var7, var1.readBoolean()));
            }
         }

         int var9 = Math.min(50, var1.readVarInt());
         ArrayList var10 = new ArrayList();

         for (int var11 = 0; var11 < var9; var11++) {
            var10.add(new PassApp.Place(var1.readUtf(32), var1.readVarLong()));
         }

         levels = var2;
         FREE.clear();
         FREE.addAll(var3);
         PAID.clear();
         PAID.addAll(var4);
         TOP.clear();
         TOP.addAll(var10);
         known = true;
      } else if (var0 == 2) {
         shortOpen = var1.readBoolean();
         shortPer = Math.max(1, var1.readVarInt());
         shortXp = var1.readVarLong();
         shortLevels = var1.readVarInt();
         int var8 = var1.readVarInt();
         if (var8 > 0) {
            shortGained = System.currentTimeMillis() - gainedAt < 4000L ? shortGained + var8 : var8;
            gainedAt = System.currentTimeMillis();
         }

         tasksDone = var1.readVarInt();
         tasksAll = var1.readVarInt();
         shortKnown = true;
      } else if (var0 == 3) {
         resultOk = var1.readBoolean();
         result = var1.readUtf(160);
         resultFresh = true;
      }
   }

   public static void receiveTasks(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         var1.readUtf(16);
         long var2 = var1.readLong();
         int var4 = Math.min(8, var1.readVarInt());
         String[] var5 = new String[var4];
         String[] var6 = new String[var4];
         int[][] var7 = new int[var4][5];
         boolean[] var8 = new boolean[var4];

         for (int var9 = 0; var9 < var4; var9++) {
            var5[var9] = var1.readUtf(120);
            var6[var9] = var1.readUtf(16);
            var7[var9][0] = var1.readVarInt();
            var7[var9][1] = var1.readVarInt();
            var7[var9][2] = var1.readVarInt();
            var8[var9] = var1.readBoolean();
         }

         long var13 = var1.readLong();
         int var11 = var1.readVarInt();

         for (int var12 = 0; var12 < var4; var12++) {
            var7[var12][3] = var1.readByte();
            var7[var12][4] = var1.readVarInt();
         }

         allXp = var1.readVarInt();
         rerolls = var1.readVarInt();
         streak = var1.readVarInt();
         streakDays = Math.max(1, var1.readVarInt());
         TASKS.clear();

         for (int var14 = 0; var14 < var4; var14++) {
            TASKS.add(
               new PassApp.Task(
                  var5[var14],
                  var6[var14],
                  var7[var14][0],
                  var7[var14][1],
                  var7[var14][2],
                  var8[var14],
                  Math.max(0, Math.min(2, var7[var14][3])),
                  var7[var14][4]
               )
            );
         }

         msToReset = var2;
         owed = var13;
         foundCases = var11;
         receivedAt = System.currentTimeMillis();
         tasksKnown = true;
      }
   }

   @Override
   protected void update(float var1) {
      this.grow = Math.min(1.0F, this.grow + var1 * 2.2F);
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("pass", 1);
         AppsClient.send("ctr", 1);
      }

      if (resultFresh) {
         resultFresh = false;
         if (!result.isEmpty()) {
            this.say(result, resultOk);
         }

         if (resultOk) {
            uiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.05F, 0.6F);
         }
      }

      this.scroll = this.scroll + (this.scrollTo - this.scroll) * (1.0F - (float)Math.exp(-var1 * 10.0F));
   }

   private static int level() {
      return (int)Math.min((long)levels, xp / per);
   }

   private static String num(long var0) {
      return String.format(Locale.US, "%,d", var0).replace(',', ' ');
   }

   @Override
   protected void draw() {
      this.setModal(this.asking != 0 || this.inspecting());
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      float var1 = this.topBar(TABS, tab, var1x -> {
         tab = var1x;
         this.grow = 0.0F;
      }, "pass:tab");
      float var2 = this.balance(this.W - 18.0F, FLPVClientData.coins);
      if (!known) {
         if (AppsClient.outdated("pass")) {
            this.versionNotice(this.W / 2.0F, this.H / 2.0F - 40.0F, Math.min(this.W - 36.0F, 560.0F));
         } else {
            this.textMid("Загрузка…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
         }
      } else {
         this.levelBar(var1 + 22.0F, var2 - 22.0F);
         switch (tab) {
            case 1:
               this.drawTasks();
               break;
            case 2:
               this.drawTop();
               break;
            default:
               this.drawPass();
         }

         if (this.asking != 0) {
            this.drawAsk();
         }

         this.drawInspect();
         this.drawToast();
      }
   }

   private void levelBar(float var1, float var2) {
      float var3 = 32.0F;
      if (!(var2 - var1 < 200.0F)) {
         boolean var4 = level() >= levels;
         String var5 = var4 ? "максимум" : num(xp % per) + " / " + num(per);
         float var6 = this.tw(var5, 13.0F);
         float var7 = 44.0F;
         if (var2 - var1 > 420.0F) {
            this.textMid("Уровень", var1, var3, 15.0F, -6056318, 0);
            var1 += this.tw("Уровень", 15.0F) + 12.0F;
         }

         this.fill(var1, var3 - 17.0F, var1 + var7, var3 + 17.0F, -14015977);
         this.outline(var1, var3 - 17.0F, var1 + var7, var3 + 17.0F, 1.0F, -10793409);
         this.textMid(String.valueOf(level()), var1 + var7 / 2.0F, var3, 18.0F, -998837, 1);
         float var8 = var1 + var7 + 12.0F;
         float var9 = Math.min(var8 + 300.0F, var2 - var6 - 14.0F);
         if (!(var9 - var8 < 30.0F)) {
            this.progress(var8, var3 - 3.0F, var9, var3 + 3.0F, var4 ? 1.0F : (float)(xp % per) / per * this.ease(91, 1.0F, 5.0F), -2307672);
            this.textMid(var5, var9 + 12.0F, var3, 13.0F, -1055018, 0);
         }
      }
   }

   private static ResourceLocation pic(String var0) {
      return PICS.computeIfAbsent(var0, var0x -> new ResourceLocation(var0x.contains(":") ? var0x : "flpv:textures/" + var0x + ".png"));
   }

   private static int quality(FLPVBattlePass.Reward var0) {
      if (var0.type().equals("skin")) {
         CaseSkins.Entry var2 = CaseSkins.byKey(var0.id());
         return var2 == null ? 0 : var2.rarity().color;
      } else if (var0.type().equals("mask")) {
         LookFaceMasks.Mask var1 = LookFaceMasks.byId(var0.id());
         return var1 == null ? 0 : var1.rarity().color;
      } else if (var0.type().equals("knife")) {
         return -4048332;
      } else {
         return var0.type().equals("gun") ? LookFaceMasks.Rarity.LEGENDARY.color : 0;
      }
   }

   private void picture(FLPVBattlePass.Reward var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      String var8 = var1.type();
      switch (var8) {
         case "money":
         case "fp":
         case "ammo":
         case "case":
         case "knife":
            String var19 = var1.type();

            String var16 = switch (var19) {
               case "money" -> "gui/pass/money";
               case "fp" -> "gui/pass/coin";
               case "ammo" -> "gui/pass/ammo";
               case "knife" -> "gunskin/case/knife";
               default -> {
                  CaseSkins.Case var13 = CaseSkins.caseOf(var1.id());
                  yield var13 == null ? "gui/pass/poly_orange" : var13.icon();
               }
            };
            float var20 = Math.min(var4 * 1.24F, var5 * 1.24F * 1.5F) * var6;
            float var23 = var20 / 1.5F;
            if (var16.contains("gunskin/case/")) {
               this.tex(pic(var16), var2 - var20 / 2.0F, var3 - var23 / 2.0F, var2 + var20 / 2.0F, var3 + var23 / 2.0F, var7);
            } else {
               this.texSmooth(pic(var16), var2 - var20 / 2.0F, var3 - var23 / 2.0F, var2 + var20 / 2.0F, var3 + var23 / 2.0F, var7);
            }
            break;
         case "skin":
         case "gun":
            float var15 = Math.min(var4, var5 * 384.0F / 144.0F) * var6;
            float var18 = var15 * 144.0F / 384.0F;
            CaseSkins.Entry var21 = CaseSkins.byKey(var1.type().equals("gun") ? FLPVBattlePass.gunOf(var1, false)[1] : var1.id());
            if (var21 != null) {
               this.texSmooth(pic(var21.card()), var2 - var15 / 2.0F, var3 - var18 / 2.0F, var2 + var15 / 2.0F, var3 + var18 / 2.0F, var7);
            }
            break;
         case "mask":
            LookFaceMasks.Mask var14 = LookFaceMasks.byId(var1.id());
            float var17 = var5 * 0.86F * var6;
            float var12 = var17 * 0.7222222F;
            if (var14 != null) {
               this.texUv(
                  pic(var14.texture()),
                  var2 - var12 / 2.0F,
                  var3 - var17 / 2.0F,
                  var2 + var12 / 2.0F,
                  var3 + var17 / 2.0F,
                  0.0390625F,
                  0.0078125F,
                  0.2421875F,
                  0.2890625F,
                  var7
               );
            }
            break;
         case "item":
            int var10 = ItemIcons.texture(var1.id(), null);
            float var11 = Math.min(var4, var5) * 0.78F * var6;
            if (var10 != 0) {
               this.texId(var10, var2 - var11 / 2.0F, var3 - var11 / 2.0F, var2 + var11 / 2.0F, var3 + var11 / 2.0F, var7);
            }
      }
   }

   private static String countOf(FLPVBattlePass.Reward var0) {
      String var1 = var0.type();

      return switch (var1) {
         case "money" -> num(var0.count()) + " $";
         case "fp" -> var0.count() + " FP";
         case "ammo", "item" -> "×" + var0.count();
         case "skin" -> var0.id().startsWith("knife_") ? "НОЖ" : "СКИН";
         case "mask" -> "МАСКА";
         case "gun" -> "ОРУЖИЕ";
         case "case", "knife" -> "КЕЙС";
         default -> "";
      };
   }

   private boolean ready(int var1, boolean var2) {
      PassApp.Cell var3 = (var2 ? PAID : FREE).get(var1 - 1);
      return !var3.reward().type().isEmpty() && !var3.taken() && var1 <= level() && (!var2 || pass);
   }

   private int waiting() {
      int var1 = 0;

      for (int var2 = 1; var2 <= levels; var2++) {
         for (int var3 = 0; var3 < 2; var3++) {
            if (this.ready(var2, var3 == 1)) {
               var1++;
            }
         }
      }

      return var1;
   }

   private int keyLevel(int var1) {
      for (int var2 = var1 + 1; var2 <= levels; var2++) {
         if (big(PAID.get(var2 - 1).reward())) {
            return var2;
         }
      }

      return levels;
   }

   private static boolean big(FLPVBattlePass.Reward var0) {
      return var0.type().equals("skin") || var0.type().equals("gun");
   }

   private void center(int var1) {
      float var2 = this.W - 36.0F - 34.0F;
      float var3 = levels * 124.0F;
      this.scrollTo = Math.max(0.0F, Math.min(Math.max(0.0F, var3 - var2), (var1 - 0.5F) * 124.0F - var2 / 2.0F));
   }

   private void drawPass() {
      if (levels != 0) {
         if (this.scroll < 0.0F) {
            this.center(Math.max(1, level()));
            this.scroll = this.scrollTo;
         }

         if (this.shownKey < 1 || this.shownKey > levels) {
            this.shownKey = levels;
         }

         float var1 = 1.0F - (float)Math.pow(1.0F - this.grow, 3.0);
         float var2 = this.H - 74.0F - 34.0F - 10.0F - 108.0F;
         float var3 = var2 - 8.0F - 108.0F;
         float var4 = var3 - 18.0F;
         this.hero(64.0F, var4, var1);
         this.rows(var3, var2);
         float var5 = this.H - 36.0F;
         int var6 = this.waiting();
         String var7 = var6 > 0 ? "Забрать награды: " + var6 : "Новых наград нет";
         float var8 = 300.0F;
         if (var6 > 0) {
            this.btn(
               var7,
               this.W / 2.0F - var8 / 2.0F,
               var5 - 20.0F,
               this.W / 2.0F + var8 / 2.0F,
               var5 + 20.0F,
               -2307672,
               -15068147,
               17.0F,
               "pass:all",
               () -> AppsClient.send("pass", 3)
            );
         } else {
            this.dead(var7, this.W / 2.0F - var8 / 2.0F, var5 - 20.0F, this.W / 2.0F + var8 / 2.0F, var5 + 20.0F, -6056318, 13.0F);
         }

         this.link("К моему уровню", this.W / 2.0F - var8 / 2.0F - 40.0F, var5, 2, () -> this.center(Math.max(1, level())));
         this.link("Следующая главная", this.W / 2.0F + var8 / 2.0F + 40.0F, var5, 0, () -> {
            int var1x = this.keyLevel(this.shownKey >= levels ? level() : this.shownKey);
            this.shownKey = var1x;
            this.center(var1x);
         });
      }
   }

   private void link(String var1, float var2, float var3, int var4, Runnable var5) {
      float var6 = this.tw(var1, 15.0F);
      float var7 = var4 == 2 ? var2 - var6 : var2;
      boolean var8 = this.click(var7 - 8.0F, var3 - 18.0F, var7 + var6 + 8.0F, var3 + 18.0F, var5);
      float var9 = this.ease(var1.hashCode(), var8);
      this.textMid(var1, var7, var3, 15.0F, mix(-4676221, -1, var9 * 0.8F), 0);
      this.fill(var7, var3 + 12.0F, var7 + var6 * var9, var3 + 14.0F, -2307672);
   }

   private void hero(float var1, float var2, float var3) {
      FLPVBattlePass.Reward var4 = PAID.get(this.shownKey - 1).reward();
      int var5 = quality(var4) == 0 ? -2307672 : quality(var4);
      float var6 = Math.min(this.W * 0.36F, 470.0F);
      float var7 = (var6 + this.W) / 2.0F;
      float var8 = (var1 + var2) / 2.0F + 40.0F;
      this.clip(0.0F, var1, this.W, var2);
      this.wedge(var7, var8, (this.W - var6) * 0.52F, 0.0F, 360.0F, var5 & 16777215 | 939524096, var5 & 16777215);
      float var9 = 1.0F + 0.012F * (float)Math.sin(this.time * 1.4);
      float var10 = (this.W - var6) * 0.92F;
      float var11 = var2 - var1 - 96.0F;
      float var12 = var8 + 8.0F * (float)Math.sin(this.time * 0.9);
      int var13 = big(var4) && !this.inspecting() ? this.heroTexture(var4, var10, var11) : 0;
      if (var13 != 0) {
         float var14 = Math.min(var10, var11 * this.heroView.w / this.heroView.h) * var9;
         float var15 = var14 * this.heroView.h / this.heroView.w;
         float var16 = var7 + (1.0F - var3) * 60.0F;
         this.texId(var13, var16 - var14 / 2.0F, var12 - var15 / 2.0F, var16 + var14 / 2.0F, var12 + var15 / 2.0F, Math.round(255.0F * var3) << 24 | 16777215);
      } else {
         this.picture(var4, var7 + (1.0F - var3) * 60.0F + 8.0F, var12 + 16.0F, var10, var11, var9 * 1.01F, Math.round(90.0F * var3) << 24);
         this.picture(var4, var7 + (1.0F - var3) * 60.0F, var12, var10, var11, var9, Math.round(255.0F * var3) << 24 | 16777215);
      }

      this.unclip();
      String var21 = quality(var4) == 0 ? "Награда" : "Главная награда";
      float var22 = var6 + 30.0F;
      float var23 = this.tw(var21, 18.0F) + 32.0F;
      this.fill(var22, var1 + 20.0F, var22 + var23, var1 + 52.0F, -14015977);
      this.fill(var22, var1 + 20.0F, var22 + 3.0F, var1 + 52.0F, var5);
      this.textMid(var21, var22 + var23 / 2.0F + 1.0F, var1 + 36.0F, 18.0F, mix(var5, -1, 0.25F), 1);
      this.textMid(this.fit(FLPVBattlePass.title(var4), 34.0F, this.W - 18.0F - 150.0F - var22), var22, var1 + 82.0F, 34.0F, -1055018, 0);
      if (big(var4) || var4.type().equals("mask")) {
         this.btn(
            "Осмотреть",
            this.W - 18.0F - 140.0F,
            var1 + 20.0F,
            this.W - 18.0F,
            var1 + 60.0F,
            -14936044,
            -1055018,
            15.0F,
            "pass:inspect",
            () -> this.inspectReward(var4, var5)
         );
      }

      this.textMid(
         "Уровень " + this.shownKey + ", сезонный пропуск" + (var4.type().equals("gun") ? ", урон 30, калибр .338" : ""),
         var22,
         var1 + 116.0F,
         15.0F,
         -6056318,
         0
      );
      float var17 = 26.0F - (1.0F - var3) * 30.0F;
      float var18 = var1 + 40.0F;
      this.textMid(this.fit(season, 30.0F, var6 - var17 - 10.0F), var17, var18, 30.0F, -1055018, 0);
      this.textMid("Сезон " + seasonNo + (daysLeft > 0 ? ", осталось дней: " + daysLeft : " окончен"), var17, var18 + 32.0F, 15.0F, -2307672, 0);
      this.paragraph(about, var17, var18 + 58.0F, 15.0F, var6 - var17 - 10.0F, -6056318, 6);
      float var19 = var2 - 66.0F;
      float var20 = Math.min(340.0F, var6 - var17 - 10.0F);
      if (pass) {
         this.dead("Пропуск куплен", var17, var19, var17 + var20, var19 + 56.0F, -8402566, 18.0F);
      } else {
         this.btn(
            "Купить пропуск за " + num(passPrice) + " FP",
            var17,
            var19,
            var17 + var20,
            var19 + 56.0F,
            -2307672,
            -15068147,
            18.0F,
            "pass:buy",
            () -> this.asking = 1
         );
      }

      if (level() < levels) {
         this.btn(
            "+1 уровень за " + num(levelPrice) + " FP",
            var17,
            var19 - 46.0F,
            var17 + Math.min(240.0F, var20),
            var19 - 10.0F,
            -14936044,
            -1055018,
            15.0F,
            "pass:level",
            () -> this.asking = 2
         );
      }
   }

   private int heroTexture(FLPVBattlePass.Reward var1, float var2, float var3) {
      String var4 = var1.type() + ":" + var1.id();
      if (this.heroView == null || GunSkinPreview.current() != this.heroView || !var4.equals(this.heroKey)) {
         this.heroKey = var4;
         this.heroView = openLook(var1, Math.round(Math.min(1400.0F, var2 * this.u)), var2 / Math.max(1.0F, var3));
         if (this.heroView != null) {
            this.heroView.transparent = true;
         }
      }

      if (this.heroView == null) {
         return 0;
      } else {
         this.heroView.touch();
         return this.heroView.viewTexture();
      }
   }

   private static GunSkinPreview openLook(FLPVBattlePass.Reward var0, int var1, float var2) {
      if (var0.type().equals("gun")) {
         String[] var5 = FLPVBattlePass.gunOf(var0, false);
         if (TimelessAPI.getClientGunIndex(new ResourceLocation(var5[0])).isEmpty()) {
            var5 = FLPVBattlePass.gunOf(var0, true);
         }

         if (TimelessAPI.getClientGunIndex(new ResourceLocation(var5[0])).isEmpty()) {
            return null;
         } else {
            CaseSkins.Entry var7 = CaseSkins.byKey(var5[1]);
            return GunSkinPreview.openSkin(var5[0], var7 == null ? null : var7.tag(), var1, var2);
         }
      } else {
         String var3 = CaseSkins.knifeId(var0.id());
         if (var3 != null) {
            Item var6 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var3));
            return var6 == null ? null : GunSkinPreview.openItem(new ItemStack(var6), var3, var1, var2);
         } else {
            CaseSkins.Entry var4 = CaseSkins.byKey(var0.id());
            return var4 == null ? null : GunSkinPreview.openSkin(var4.gunId(), var4.tag(), var1, var2);
         }
      }
   }

   private void inspectReward(FLPVBattlePass.Reward var1, int var2) {
      if (this.heroView != null && GunSkinPreview.current() == this.heroView) {
         GunSkinPreview.close();
      }

      this.heroView = null;
      String var3 = FLPVBattlePass.title(var1);
      if (var1.type().equals("mask")) {
         this.inspectMask(LookFaceMasks.byId(var1.id()), var2);
      } else if (var1.type().equals("gun")) {
         String[] var4 = FLPVBattlePass.gunOf(var1, false);
         CaseSkins.Entry var5 = CaseSkins.byKey(var4[1]);
         this.inspectGun(var4[0], var5 == null ? null : var5.tag(), var3, "ГЛАВНАЯ НАГРАДА", var2);
      } else {
         this.inspectSkin(var1.id(), var3, var2);
      }
   }

   @Override
   protected void onClosed() {
      this.closeInspect();
      if (this.heroView != null && GunSkinPreview.current() == this.heroView) {
         GunSkinPreview.close();
      }

      this.heroView = null;
   }

   private void rows(float var1, float var2) {
      float var3 = 52.0F;
      float var4 = this.W - 18.0F;
      float var5 = var2 + 108.0F + 10.0F;
      this.textUp("ВСЕМ", 28.0F, var1 + 54.0F, -6385282);
      this.textUp("ПРОПУСК", 28.0F, var2 + 54.0F, pass ? -998837 : -6385282);
      float var6 = Math.max(0.0F, levels * 124.0F - (var4 - var3));
      this.scrollTo = Math.max(0.0F, Math.min(var6, this.scrollTo));
      this.wheel(0.0F, var1 - 4.0F, this.W, var5 + 34.0F, var2x -> this.scrollTo = Math.max(0.0F, Math.min(var6, this.scrollTo - var2x * 124.0F * 2.0F)));
      this.clip(var3, var1 - 6.0F, var4, var5 + 36.0F);
      FLPVBattlePass.Reward var7 = null;
      int var8 = 0;
      float var9 = Math.min((float)levels, (float)xp / per);
      this.fill(var3, var5 + 10.0F, var4, var5 + 18.0F, -14015716);
      this.fill(var3, var5 + 10.0F, Math.min(var4, var3 - this.scroll + var9 * 124.0F), var5 + 18.0F, -5664924);

      for (int var10 = 1; var10 <= levels; var10++) {
         float var11 = var3 + (var10 - 1) * 124.0F - this.scroll;
         if (!(var11 + 124.0F < var3) && !(var11 > var4)) {
            for (int var12 = 0; var12 < 2; var12++) {
               float var13 = var12 == 0 ? var1 : var2;
               if (this.cell(var10, var12 == 1, var11, var13)) {
                  var7 = (var12 == 0 ? FREE : PAID).get(var10 - 1).reward();
                  var8 = var10;
               }
            }

            float var17 = var11 + 58.0F;
            boolean var19 = var10 == level();
            this.fill(var17 - 20.0F, var5, var17 + 20.0F, var5 + 28.0F, !var19 && var10 >= level() ? -15265008 : -14015977);
            this.outline(var17 - 20.0F, var5, var17 + 20.0F, var5 + 28.0F, var19 ? 2.0F : 1.0F, var19 ? -998837 : -13423838);
            this.textMid(String.valueOf(var10), var17, var5 + 14.0F, 14.0F, var19 ? -998837 : (var10 < level() ? -2307672 : -6056318), 1);
         }
      }

      this.unclip();
      if (var7 != null && !var7.type().isEmpty() && this.asking == 0) {
         String var15 = FLPVBattlePass.title(var7);
         String var16 = var8 <= level() ? "уровень " + var8 + " пройден" : "нужен уровень " + var8;
         float var18 = Math.max(this.tw(var15, 14.0F), this.tw(var16, 11.0F)) + 28.0F;
         float var20 = Math.max(18.0F, Math.min(this.W - 18.0F - var18, this.mx - var18 / 2.0F));
         float var14 = this.my - 64.0F;
         this.fill(var20, var14, var20 + var18, var14 + 48.0F, -133034228);
         this.outline(var20, var14, var20 + var18, var14 + 48.0F, 1.0F, -10793409);
         this.textMid(var15, var20 + var18 / 2.0F, var14 + 17.0F, 14.0F, -1055018, 1);
         this.textMid(var16, var20 + var18 / 2.0F, var14 + 36.0F, 11.0F, -6056318, 1);
      }
   }

   private void textUp(String var1, float var2, float var3, int var4) {
      float var5 = 14.0F;
      float var6 = var3 - var5 * (var1.length() - 1) / 2.0F;

      for (int var7 = 0; var7 < var1.length(); var7++) {
         this.textMid(var1.substring(var7, var7 + 1), var2, var6 + var7 * var5, 11.0F, var4, 1);
      }
   }

   private boolean cell(int var1, boolean var2, float var3, float var4) {
      PassApp.Cell var5 = (var2 ? PAID : FREE).get(var1 - 1);
      FLPVBattlePass.Reward var6 = var5.reward();
      float var7 = var3 + 116.0F;
      float var8 = var4 + 108.0F;
      if (var6.type().isEmpty()) {
         this.panel(var3, var4, var7, var8, -15593716, -14541802);
         return false;
      } else {
         boolean var9 = this.ready(var1, var2);
         boolean var10 = var1 <= level();
         boolean var11 = this.over(var3, var4, var7, var8);
         float var12 = this.ease(5000 + var1 * 2 + (var2 ? 1 : 0), var11);
         int var13 = quality(var6);
         if (var13 != 0) {
            this.glowCell(var3, var4, var7, var8, var13, var12);
         } else {
            this.panel(var3, var4, var7, var8, mix(-15001837, -13818338, var12), mix(-13423838, -2307672, var12 * 0.8F));
         }

         float var14 = var5.taken() ? 0.38F : (!var10 && !var11 ? 0.72F : 1.0F);
         this.clip(var3 + 1.0F, var4 + 1.0F, var7 - 1.0F, var8 - 1.0F);
         this.picture(var6, (var3 + var7) / 2.0F, var4 + 46.440002F, 102.0F, 66.0F, 1.0F + 0.08F * var12, Math.round(255.0F * var14) << 24 | 16777215);
         this.unclip();
         if (var9) {
            float var15 = 0.5F + 0.5F * (float)Math.sin(this.time * 4.0);
            this.outline(var3, var4, var7, var8, 2.0F, mix(-4217476, -990520, var15));
            this.fill(var3, var8 - 24.0F, var7, var8, mix(-2307672, -990520, var12));
            this.textMid("Забрать", (var3 + var7) / 2.0F, var8 - 12.0F, 14.0F, -15068147, 1);
            this.click(var3, var4, var7, var8, () -> AppsClient.send("pass", 2, var2x -> {
               var2x.writeVarInt(var1);
               var2x.writeBoolean(var2);
            }));
         } else {
            this.textMid(countOf(var6), var7 - 8.0F, var8 - 14.0F, 13.0F, var5.taken() ? -6056318 : -1055018, 2);
            if (var5.taken()) {
               this.fill(var7 - 24.0F, var4 + 4.0F, var7 - 4.0F, var4 + 24.0F, -2307672);
               this.icon("check", var7 - 14.0F, var4 + 14.0F, 13.0F, -15068147);
            } else if (var2 && !pass) {
               this.icon("unlock", var7 - 14.0F, var4 + 14.0F, 14.0F, -6387096);
            }

            if (var11 && big(var6)) {
               this.click(var3, var4, var7, var8, () -> this.shownKey = var2 ? var1 : this.shownKey);
            }
         }

         return var11;
      }
   }

   private void drawAsk() {
      this.popupLayer();
      this.fill(0.1F, 0.0F, this.W, this.H, -938800889);
      float var1 = 480.0F;
      float var2 = 210.0F;
      float var3 = this.W / 2.0F - var1 / 2.0F;
      float var4 = this.H / 2.0F - var2 / 2.0F;
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.asking = 0);
      this.absorb(var3, var4, var3 + var1, var4 + var2, () -> {});
      this.panel(var3, var4, var3 + var1, var4 + var2, -15265008, -10793409);
      boolean var5 = this.asking == 1;
      int var6 = var5 ? passPrice : levelPrice;
      this.textMid(var5 ? "Сезонный пропуск" : "Ещё один уровень", var3 + 30.0F, var4 + 38.0F, 24.0F, -1055018, 0);
      this.paragraph(
         var5
            ? "Откроет вторую линию наград, в том числе за уже пройденные уровни. Действует до конца сезона."
            : "Следующий уровень откроется сразу, набранный опыт сохранится.",
         var3 + 30.0F,
         var4 + 66.0F,
         16.0F,
         var1 - 60.0F,
         -6056318,
         3
      );
      boolean var7 = FLPVClientData.coins >= var6;
      this.btn(
         "Отмена", var3 + 30.0F, var4 + var2 - 62.0F, this.W / 2.0F - 6.0F, var4 + var2 - 20.0F, -14936044, -1055018, 17.0F, "ask:no", () -> this.asking = 0
      );
      if (var7) {
         this.btn(
            "Купить за " + num(var6) + " FP",
            this.W / 2.0F + 6.0F,
            var4 + var2 - 62.0F,
            var3 + var1 - 30.0F,
            var4 + var2 - 20.0F,
            -2307672,
            -15068147,
            17.0F,
            "ask:yes",
            () -> {
               AppsClient.send("pass", var5 ? 4 : 5);
               this.asking = 0;
            }
         );
      } else {
         this.dead("Нужно " + num(var6) + " FP", this.W / 2.0F + 6.0F, var4 + var2 - 62.0F, var3 + var1 - 30.0F, var4 + var2 - 20.0F, -2070182, 17.0F);
      }

      this.baseLayer();
   }

   private static String jobIcon(String var0) {
      return switch (var0) {
         case "SHIFT" -> "machine";
         case "VEIN" -> "gem";
         case "ORE" -> "bag";
         case "CRATE" -> "casing";
         case "TRUCK" -> "truck";
         case "WEED" -> "drop";
         case "KILL" -> "crosshair";
         case "ONLINE" -> "clock";
         case "UGON" -> "unlock";
         case "REVIVE" -> "medic";
         case "BOT" -> "skull";
         case "LUMBER" -> "logs";
         case "LOADER", "BASE" -> "casing";
         case "FIGHT" -> "clock";
         case "SNOW" -> "snow";
         case "FAR" -> "crosshair";
         case "TROPHY" -> "trophy";
         case "CAPTIVE" -> "lock";
         case "VEHICLE" -> "tank";
         default -> "shield";
      };
   }

   private static String hm(long var0) {
      long var2 = Math.max(0L, var0) / 60L;
      return var2 / 60L + " ч " + var2 % 60L + " мин";
   }

   private void drawTasks() {
      float var1 = 98.0F;
      float var2 = 1.0F - (float)Math.pow(1.0F - this.grow, 3.0);
      this.textMid("Задания дня", 26.0F, var1, 28.0F, -1055018, 0);
      if (!tasksKnown) {
         this.textMid("Загрузка…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         long var3 = Math.max(0L, msToReset - (System.currentTimeMillis() - receivedAt)) / 60000L;
         this.textMid("новые через " + var3 / 60L + " ч " + var3 % 60L + " мин, в 00:00 по Москве", 26.0F, var1 + 30.0F, 15.0F, -6056318, 0);
         float var5 = Math.min(320.0F, this.W * 0.28F);
         float var6 = 18.0F;
         float var7 = this.W - 18.0F - var5 - 14.0F;
         float var8 = var1 + 52.0F;
         float var9 = this.H - 64.0F;
         float var10 = 10.0F;
         int var11 = Math.max(1, TASKS.size());
         float var12 = Math.min(108.0F, (var9 - var8 - var10 * (var11 - 1)) / var11);
         int var13 = 0;

         for (int var14 = 0; var14 < TASKS.size(); var14++) {
            PassApp.Task var15 = TASKS.get(var14);
            if (var15.paid()) {
               var13++;
            }

            float var16 = Math.max(0.0F, Math.min(1.0F, var2 * 1.8F - var14 * 0.16F));
            this.task(var15, var14, var6 - (1.0F - var16) * 40.0F, var8 + var14 * (var12 + var10), var7 - (1.0F - var16) * 40.0F, var12);
         }

         float var19 = this.W - 18.0F - var5;
         float var20 = var8 + var11 * var12 + (var11 - 1) * var10;
         this.fill(var19, var8, this.W - 18.0F, var20, -15265008);
         this.outline(var19, var8, this.W - 18.0F, var20, 1.0F, -13423838);
         float var21 = (var19 + this.W - 18.0F) / 2.0F;
         this.picture(
            new FLPVBattlePass.Reward("case", "random", 1),
            var21,
            var8 + (var20 - var8) * 0.3F,
            var5 - 40.0F,
            (var20 - var8) * 0.42F,
            1.0F + 0.02F * (float)Math.sin(this.time * 1.5),
            -1
         );
         float var17 = var8 + (var20 - var8) * 0.6F;
         this.textMid("За все задания", var21, var17, 20.0F, -1055018, 1);
         this.textMid("+" + allXp + " XP", var21, var17 + 28.0F, 18.0F, -998837, 1);
         this.progress(var19 + 28.0F, var17 + 50.0F, this.W - 18.0F - 28.0F, var17 + 58.0F, (float)var13 / var11 * var2, -2307672);
         this.textMid(var13 + " из " + var11, var21, var17 + 78.0F, 15.0F, -1055018, 1);
         this.textMid(streakDays + " дней подряд: кейс", var21, var17 + 104.0F, 14.0F, -6056318, 1);
         this.textMid(
            "ваша серия: "
               + streak
               + " "
               + (
                  streak % 10 == 1 && streak % 100 != 11
                     ? "день"
                     : (streak % 10 < 2 || streak % 10 > 4 || streak % 100 >= 10 && streak % 100 <= 20 ? "дней" : "дня")
               ),
            var21,
            var17 + 126.0F,
            14.0F,
            -2307672,
            1
         );
         float var18 = this.H - 34.0F;
         if (owed > 0L) {
            this.btn(
               "Забрать " + num(owed) + " $",
               var6,
               var18 - 20.0F,
               var6 + 220.0F,
               var18 + 20.0F,
               -2307672,
               -15068147,
               17.0F,
               "ctr:claim",
               () -> AppsClient.send("ctr", 2)
            );
         } else {
            this.textMid(
               this.fit(
                  "Опыт идёт и без заданий: бой, захват, рейсы, смены. "
                     + (rerolls > 0 ? "Одно задание в день можно заменить." : "Замена на сегодня использована."),
                  15.0F,
                  var7 - var6
               ),
               var6 + 8.0F,
               var18,
               15.0F,
               -6056318,
               0
            );
         }

         if (foundCases > 0) {
            this.btn("Открыть кейсы: " + foundCases, var19, var18 - 20.0F, this.W - 18.0F, var18 + 20.0F, -14936044, -1055018, 16.0F, "ctr:market", () -> {
               if (Minecraft.getInstance().screen instanceof TabletScreen var0) {
                  var0.switchTo(MenuSection.MASKS);
               }
            });
         }
      }
   }

   private void task(PassApp.Task var1, int var2, float var3, float var4, float var5, float var6) {
      float var7 = var4 + var6;
      int var8 = var1.paid() ? -8402566 : TIER_COLOR[var1.tier()];
      float var9 = this.ease(7000 + var2, this.over(var3, var4, var5, var7));
      this.fill(var3, var4, var5, var7, mix(-15265008, -14607595, var9));
      this.outline(var3, var4, var5, var7, 1.0F, mix(-13423838, -4217476, var9));
      this.fill(var3 + 14.0F, var4 + var6 / 2.0F - 25.0F, var3 + 64.0F, var4 + var6 / 2.0F + 25.0F, -14607595);
      this.icon(jobIcon(var1.job()), var3 + 39.0F, var4 + var6 / 2.0F, 30.0F, var1.paid() ? -8402566 : -2307672);
      float var10 = var3 + 78.0F;
      float var11 = var5 - 18.0F;
      this.textMid(var1.paid() ? "выполнено" : TIER_NAME[var1.tier()], var10, var4 + var6 * 0.22F, 14.0F, var8, 0);
      boolean var12 = !var1.paid() && rerolls > 0;
      float var13 = this.tw("+" + var1.xp() + " XP", 20.0F) + 10.0F;
      this.textMid("+" + var1.xp() + " XP", var11, var4 + var6 * 0.3F, 20.0F, var1.paid() ? -8402566 : -998837, 2);
      if (var1.reward() > 0) {
         this.textMid("+" + num(var1.reward()) + " $", var11, var4 + var6 * 0.56F, 15.0F, -1055018, 2);
      }

      this.textMid(this.fit(var1.title(), 17.0F, var11 - var13 - var10 - 10.0F), var10, var4 + var6 * 0.48F, 17.0F, -1055018, 0);
      float var14 = var1.target() <= 0 ? 0.0F : Math.min(1.0F, (float)var1.progress() / var1.target());
      float var15 = var4 + var6 * 0.78F;
      String var16 = var1.job().equals("ONLINE") ? hm(var1.progress()) + " / " + hm(var1.target()) : num(var1.progress()) + " / " + num(var1.target());
      float var17 = 110.0F;
      float var18 = var11 - (var12 ? 130 : 0) - var17;
      this.progress(var10, var15 - 3.0F, var18 - 12.0F, var15 + 3.0F, var14 * this.ease(7100 + var2, 1.0F, 4.0F), var1.paid() ? -8402566 : -2307672);
      this.textMid(var16, var18, var15, 14.0F, -1055018, 0);
      if (var12) {
         this.btn(
            "Заменить",
            var11 - 112.0F,
            var15 - 16.0F,
            var11,
            var15 + 14.0F,
            -14936044,
            -1055018,
            14.0F,
            "task:swap" + var2,
            () -> AppsClient.send("ctr", 3, var1x -> var1x.writeVarInt(var2))
         );
      }
   }

   private void drawTop() {
      float var1 = 98.0F;
      float var2 = 1.0F - (float)Math.pow(1.0F - this.grow, 3.0);
      this.textMid("Рейтинг сезона", 26.0F, var1, 28.0F, -1055018, 0);
      this.textMid("кто дальше всех прошёл пропуск", 26.0F, var1 + 30.0F, 15.0F, -6056318, 0);
      if (TOP.isEmpty()) {
         this.textMid("Пока никто не набрал опыт, можно стать первым", this.W / 2.0F, this.H / 2.0F, 18.0F, -6056318, 1);
      } else {
         String var3 = Minecraft.getInstance().getUser().getName();
         float var4 = var1 + 54.0F;
         float var5 = 6.0F;
         float var6 = (this.W - 36.0F - 14.0F) / 2.0F;
         float var7 = Math.min(58.0F, (this.H - 18.0F - var4 - var5 * 9.0F) / 10.0F);
         long var8 = Math.max(1L, TOP.get(0).xp());

         for (int var10 = 0; var10 < TOP.size() && var10 < 20; var10++) {
            PassApp.Place var11 = TOP.get(var10);
            float var12 = 18.0F + var10 / 10 * (var6 + 14.0F);
            float var13 = var4 + var10 % 10 * (var7 + var5);
            float var14 = var12 + var6;
            float var15 = var13 + var7;
            boolean var16 = var11.name().equals(var3);
            int var17 = var10 == 0 ? -1657822 : (var10 == 1 ? -3551790 : (var10 == 2 ? -3568818 : -9741241));
            this.fill(var12, var13, var14, var15, var16 ? -14015977 : -15265008);
            this.outline(var12, var13, var14, var15, var16 ? 2.0F : 1.0F, var16 ? -998837 : -13423838);
            this.textMid(String.valueOf(var10 + 1), var12 + 30.0F, var13 + var7 / 2.0F, 18.0F, var10 < 3 ? var17 : -6385282, 1);
            this.ptextMid(this.fit(var11.name(), 16.0F, var6 - 240.0F), var12 + 58.0F, var13 + var7 * 0.36F, 16.0F, -1055018);
            this.progress(
               var12 + 58.0F,
               var13 + var7 * 0.72F,
               var14 - 130.0F,
               var13 + var7 * 0.72F + 5.0F,
               (float)var11.xp() / (float)var8 * var2,
               var10 < 3 ? var17 : -4217476
            );
            this.textMid("уровень " + Math.min((long)levels, var11.xp() / per), var14 - 16.0F, var13 + var7 * 0.34F, 15.0F, -1055018, 2);
            this.textMid(num(var11.xp()) + " XP", var14 - 16.0F, var13 + var7 * 0.7F, 14.0F, -6056318, 2);
         }
      }
   }

   private record Cell(FLPVBattlePass.Reward reward, boolean taken) {
   }

   private record Place(String name, long xp) {
   }

   private record Task(String title, String job, int target, int progress, int reward, boolean paid, int tier, int xp) {
   }
}
