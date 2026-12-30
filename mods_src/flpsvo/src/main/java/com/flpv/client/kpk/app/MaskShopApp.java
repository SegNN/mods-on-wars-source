package com.flpv.client.kpk.app;

import com.flpv.client.gunskin.GunSkinClient;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.gunskin.CaseSkins;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitCamo;
import com.flpv.kit.KitCatalog;
import com.flpv.kit.KitData;
import com.flpv.kit.KitDonate;
import com.flpv.kit.KitFaction;
import com.flpv.kit.KitNetwork;
import com.flpv.kit.KitPartItem;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitStock;
import com.flpv.kit.KitWearItem;
import com.flpv.kit.client.KitClient;
import com.flpv.look.LookFaceMasks;
import com.fpsvo.client.menu.SvoPauseScreen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class MaskShopApp extends StyledApp {
   private static final String MASK = "mask:";
   static final float U0 = 0.0390625F;
   static final float V0 = 0.0078125F;
   static final float U1 = 0.2421875F;
   static final float V1 = 0.2890625F;
   static final float FACE_ASPECT = 0.7222222F;
   private static final float CARD_ASPECT = 2.6666667F;
   static int coins;
   static boolean known;
   private static final Set<String> OWNED = new LinkedHashSet<>();
   private static final List<MaskShopApp.Mine> MINE = new ArrayList<>();
   private static final List<MaskShopApp.Lot> LOTS = new ArrayList<>();
   private static final Map<String, Integer> FOUND = new LinkedHashMap<>();
   private static boolean marketKnown;
   private static int casePrice = 60;
   private static int feePercent = 10;
   private static String resultText = "";
   private static boolean resultOk;
   private static boolean resultFresh;
   private static String openedKey;
   private static String openedId;
   private static final int CASES = 0;
   private static final int STORE = 1;
   private static final int MASKS = 2;
   private static final int THINGS = 3;
   private static final int SALES = 4;
   private static final int HOME = 5;
   private static final int STATUS = 6;
   private static final int ORDER_SEC = 7;
   private static final int GUNS = 8;
   private static final int COINS = 9;
   private static final int UPGRADE = 10;
   private static final int WEAR = 11;
   private static final int[] SIDE_ORDER = new int[]{5, 6, 7, 8, 0, 10, 11, 2, 1, 9, -1, 3, 4};
   private static final String[] SECTION = new String[]{
      "КЕЙСЫ И СКИНЫ", "ВОЕНТОРГ", "МАСКИ", "МОИ ВЕЩИ", "ПРОДАЖИ", "ГЛАВНАЯ", "СТАТУСЫ", "НА ЗАКАЗ", "ОРУЖИЕ", "FP-КОИНЫ", "АПГРЕЙД", "АКСЕССУАРЫ"
   };
   private static final String[] SECTION_ICON = new String[]{
      "gem", "bag", "skull", "user", "coin", "board", "shield", "wrench", "gun", "dollar", "bolt", "bag"
   };
   private static int tab = 5;
   private static String chosenCase = "set_ice";
   private static boolean fast;
   private float pollIn;
   private float scroll;
   private float scrollTo;
   private float page;
   private float sideY = -1.0F;
   private final Map<String, ResourceLocation> pics = new HashMap<>();
   private static int kind = 4;
   private static int order;
   private static final String[] KINDS = new String[]{"ВСЁ", "СКИНЫ", "НОЖИ", "МАСКИ", "СНАРЯЖЕНИЕ"};
   private static final String[] ORDERS = new String[]{"СНАЧАЛА НОВЫЕ", "СНАЧАЛА ДЕШЁВЫЕ", "СНАЧАЛА ДОРОГИЕ", "ПО РЕДКОСТИ"};
   private static final int GEAR = 4;
   private static final List<MaskShopApp.Offer> OFFERS = new ArrayList<>();
   private static boolean gearKnown;
   private static int dollars;
   private static KitFaction gearSide = KitFaction.ANY;
   private static boolean gearPmc;
   private static int gearGroup;
   private static String commonName = "";
   private static long commonDollars;
   private static int commonLeft;
   private static boolean payCommon;
   private static final String[] GEAR_GROUPS = new String[]{"ВСЕ", "ШЛЕМЫ", "БРОНЯ", "НАКИДКИ", "ПЕРЧАТКИ", "ЧАСЫ", "МАСКИ", "ШТАНЫ", "ПНВ"};
   private MaskShopApp.Offer gearBuying;
   private KitCamo gearCamo;
   private int gearQty = 1;
   private final AppWindow.Field search = new AppWindow.Field("Найти вещь", 24);
   private final AppWindow.Field find = new AppWindow.Field("Найти: ССО, маска, кейс, шлем", 30);
   private DonateApp.Offer detail;
   private final AppWindow.Field oModel = new AppWindow.Field("например: Т-90М «Прорыв» в зимнем камуфляже", 60);
   private final AppWindow.Field oText = new AppWindow.Field("подробно: вид, цвета, обвесы, характеристики…", 300);
   private float homeH;
   private float bannerT;
   private int banner;
   private long seenBank = BankApp.toastAt;
   private static int exAmount = 100;
   private static int quality = -1;
   private MaskShopApp.Lot buying;
   private LookFaceMasks.Mask buyingMask;
   private MaskShopApp.Mine looking;
   private boolean pricing;
   private final AppWindow.Field priceField = new AppWindow.Field("Цена в FP", 6);
   private static String pendingSell;
   private CaseSkins.Case rolling;
   private boolean rollDone;
   private final List<CaseSkins.Entry> strip = new ArrayList<>();
   private float stripPos;
   private float stripSpeed;
   private float rollTime;
   private float revealAt = -1.0F;
   private int stopAt = -1;
   private int lastCell = -1;
   private CaseSkins.Entry won;
   private String wonId;
   private final List<MaskShopApp.Spark> sparks = new ArrayList<>();
   private static final float SIDE = 232.0F;
   private static final int BRONYA = 2;
   private static final String[] WEAR_GROUPS = new String[]{
      "ВСЕ", "ГОЛОВА", "ЛИЦО И ШЕЯ", "ОЧКИ", "РЮКЗАКИ", "НА ЖИЛЕТ", "ЧАСЫ", "ПЕРЧАТКИ", "ПОЯС И НОГИ", "ПНВ"
   };
   private static final List<Set<KitSlot>> WEAR_SLOTS = List.of(
      Set.of(),
      Set.of(KitSlot.HEADGEAR, KitSlot.HCOVER, KitSlot.HBAND, KitSlot.HLIGHT_R),
      Set.of(KitSlot.FACE, KitSlot.NECK),
      Set.of(KitSlot.EYES),
      Set.of(KitSlot.BACKPACK),
      Set.of(KitSlot.POUCHES, KitSlot.PATCHES, KitSlot.ROLL),
      Set.of(KitSlot.WATCH),
      Set.of(KitSlot.GLOVES),
      Set.of(KitSlot.BELT, KitSlot.THIGH, KitSlot.KNEES),
      Set.of(KitSlot.NVG)
   );
   private static int wearGroup;
   private static KitDonate.Role wearRole;
   private KitDonate.Thing wearBuying;
   private KitCamo wearColour;
   private static final int UP_IDLE = 0;
   private static final int UP_WAIT = 1;
   private static final int UP_SPIN = 2;
   private static final int UP_DONE = 3;
   private static int upState;
   private static boolean upWon;
   private static boolean upAnswer;
   private static int upRoll;
   private static int upChance;
   private static String upKey;
   private static String upId;
   private static final List<String> STAKE = new ArrayList<>();
   private static String upTarget;
   private float upAngle;
   private float upFrom;
   private float upTo;
   private float upTime;
   private float upDoneAt;
   private int upTick;
   private int upOrder;
   private final float[] upScroll = new float[2];
   private final float[] upScrollTo = new float[2];
   private List<MaskShopApp.Mine> upMine = new ArrayList<>();
   private final List<MaskShopApp.Mine> upStaked = new ArrayList<>();
   private static final String[] PLUS = new String[]{"...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."};

   public MaskShopApp(Runnable var1) {
      super(var1);
      known = false;
      this.priceField.numeric = true;
      if (pendingSell != null) {
         tab = 3;
      }

      AppsClient.send("mask", 1);
      AppsClient.send("mask", 3);
      AppsClient.send("mask", 10);
      AppsClient.send("mask", 20);
      GunSkinClient.askState();
      AppsClient.send("don", 1);
      AppsClient.send("bank", 1);
      this.oModel.player = true;
      this.oText.player = true;
      this.find.player = true;
   }

   public static void sellFromInventory(String var0) {
      pendingSell = var0;
      if (Minecraft.getInstance().screen instanceof TabletScreen var1) {
         var1.switchTo(MenuSection.MASKS);
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 13) {
         TopDonor.receive(var1);
      } else if (var0 == 1) {
         coins = var1.readInt();
         int var2 = Math.min(var1.readVarInt(), 200);
         OWNED.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            OWNED.add(var1.readUtf(48));
         }

         known = true;
      } else if (var0 == 2) {
         resultOk = var1.readBoolean();
         resultText = var1.readUtf(120);
         resultFresh = true;
      } else if (var0 == 3) {
         int var10 = Math.min(var1.readVarInt(), 400);
         ArrayList var12 = new ArrayList();

         for (int var4 = 0; var4 < var10; var4++) {
            var12.add(new MaskShopApp.Mine(var1.readUtf(16), var1.readUtf(48)));
         }

         int var14 = Math.min(var1.readVarInt(), 400);
         ArrayList var5 = new ArrayList();

         for (int var6 = 0; var6 < var14; var6++) {
            var5.add(new MaskShopApp.Lot(var1.readUtf(16), var1.readUtf(48), var1.readVarInt(), var1.readUtf(32), var1.readBoolean()));
         }

         casePrice = var1.readVarInt();
         feePercent = var1.readVarInt();
         LinkedHashMap var18 = new LinkedHashMap();
         int var7 = var1.isReadable() ? Math.min(var1.readVarInt(), 60) : 0;

         for (int var8 = 0; var8 < var7; var8++) {
            var18.put(var1.readUtf(80), var1.readVarInt());
         }

         if (var1.isReadable()) {
            int[] var22 = new int[5];

            for (int var9 = 0; var9 < 5; var9++) {
               var22[var9] = var1.readVarInt();
            }

            CaseSkins.setChances(var22);
         }

         FOUND.clear();
         FOUND.putAll(var18);
         MINE.clear();
         MINE.addAll(var12);
         LOTS.clear();
         LOTS.addAll(var5);
         marketKnown = true;
      } else if (var0 == 4) {
         openedKey = var1.readUtf(48);
         openedId = var1.readUtf(16);
      } else if (var0 == 12) {
         upWon = var1.readBoolean();
         upRoll = var1.readVarInt();
         upChance = var1.readVarInt();
         upKey = var1.readUtf(60);
         upId = var1.readUtf(16);
         upAnswer = true;
      } else if (var0 == 10) {
         gearSide = KitFaction.byId(var1.readByte());
         dollars = var1.readInt();
         int var11 = Math.min(var1.readVarInt(), 600);
         KitSlot[] var13 = KitSlot.values();
         HashMap var15 = new HashMap();

         for (KitCatalog.Entry var19 : KitCatalog.countedLines()) {
            var15.put(var19.id().toString(), var19.faction());
         }

         ArrayList<MaskShopApp.Offer> var17 = new ArrayList<>();

         for (int var20 = 0; var20 < var11; var20++) {
            String var21 = var1.readUtf(80);
            int var23 = var1.readVarInt();
            int var24 = var1.readVarInt();
            if (var23 >= 0 && var23 < var13.length) {
               var17.add(new MaskShopApp.Offer(var21, var13[var23], var24, ((Map<String, KitFaction>)var15).getOrDefault(var21, KitFaction.ANY)));
            }
         }

         KitClient.stock(KitNetwork.readStock(var1));
         gearPmc = var1.isReadable() && var1.readBoolean();
         commonName = var1.isReadable() ? var1.readUtf(40) : "";
         commonDollars = commonName.isEmpty() ? 0L : var1.readLong();
         commonLeft = commonName.isEmpty() ? 0 : var1.readInt();
         if (commonName.isEmpty()) {
            payCommon = false;
         }

         OFFERS.clear();
         OFFERS.addAll(var17);
         gearKnown = true;
      }
   }

   public static boolean owns(String var0) {
      return OWNED.contains(var0);
   }

   public static List<String> owned() {
      return new ArrayList<>(OWNED);
   }

   public static void askState() {
      AppsClient.send("mask", 1);
   }

   static ResourceLocation texture(LookFaceMasks.Mask var0) {
      return new ResourceLocation(var0.texture());
   }

   private static LookFaceMasks.Mask maskOf(String var0) {
      return var0.startsWith("mask:") ? LookFaceMasks.byId(var0.substring("mask:".length())) : null;
   }

   private static boolean knife(String var0) {
      return var0.startsWith("knife_");
   }

   private static LookFaceMasks.Rarity rarity(String var0) {
      LookFaceMasks.Mask var1 = maskOf(var0);
      CaseSkins.Entry var2 = CaseSkins.byKey(var0);
      return var1 != null ? var1.rarity() : (var2 != null ? var2.rarity() : LookFaceMasks.Rarity.UNCOMMON);
   }

   private static boolean exists(String var0) {
      return maskOf(var0) != null || CaseSkins.byKey(var0) != null;
   }

   private static String name(String var0) {
      LookFaceMasks.Mask var1 = maskOf(var0);
      if (var1 != null) {
         return "«" + var1.name() + "»";
      } else {
         CaseSkins.Entry var2 = CaseSkins.byKey(var0);
         return knife(var0) ? var2.name() : "«" + var2.name() + "»";
      }
   }

   private static String what(String var0) {
      return maskOf(var0) != null ? "Маска" : (knife(var0) ? "Нож" : CaseSkins.byKey(var0).gunName());
   }

   private static String title(String var0) {
      return (knife(var0) ? "" : what(var0) + " ") + name(var0);
   }

   private static String word(String var0) {
      return maskOf(var0) != null ? rarity(var0).label : rarity(var0).skin();
   }

   private ResourceLocation pic(String var1) {
      return this.pics.computeIfAbsent(var1, ResourceLocation::new);
   }

   private void picture(String var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      LookFaceMasks.Mask var8 = maskOf(var1);
      if (var8 != null) {
         float var12 = Math.min(var5, var4 / 0.7222222F) * var6;
         float var13 = var12 * 0.7222222F;
         this.fill(var2 - var13 / 2.0F + 4.0F, var3 - var12 / 2.0F + 6.0F, var2 + var13 / 2.0F + 4.0F, var3 + var12 / 2.0F + 6.0F, 1426063360);
         this.texUv(
            this.pic(var8.texture()),
            var2 - var13 / 2.0F,
            var3 - var12 / 2.0F,
            var2 + var13 / 2.0F,
            var3 + var12 / 2.0F,
            0.0390625F,
            0.0078125F,
            0.2421875F,
            0.2890625F,
            var7
         );
      } else {
         CaseSkins.Entry var9 = CaseSkins.byKey(var1);
         if (var9 != null) {
            float var10 = Math.min(var4, var5 * 2.6666667F) * var6;
            float var11 = var10 / 2.6666667F;
            this.texSmooth(
               this.pic(var9.card()),
               var2 - var10 / 2.0F + 5.0F,
               var3 - var11 / 2.0F + 8.0F,
               var2 + var10 / 2.0F + 5.0F,
               var3 + var11 / 2.0F + 8.0F,
               1476395008
            );
            this.texSmooth(this.pic(var9.card()), var2 - var10 / 2.0F, var3 - var11 / 2.0F, var2 + var10 / 2.0F, var3 + var11 / 2.0F, var7);
         }
      }
   }

   private void caseRender(CaseSkins.Case var1, float var2, float var3, float var4, int var5) {
      float var6 = var4 * 1.32F;
      float var7 = var6 / 1.5F;
      this.tex(this.pic(var1.icon()), var2 - var6 / 2.0F, var3 - var7 / 2.0F, var2 + var6 / 2.0F, var3 + var7 / 2.0F, var5);
   }

   private static int accent(CaseSkins.Case var0) {
      String var1 = var0.gunId();

      return switch (var1) {
         case "set_ice" -> -12607524;
         case "set_front" -> -8412609;
         case "set_ash" -> -2404056;
         case "set_night" -> -8759848;
         case "set_sidearm" -> -2513855;
         case "set_assault" -> -6955996;
         case "set_heavy" -> -7390240;
         case "set_shotgun" -> -2070998;
         default -> -3590088;
      };
   }

   private static int priceOf(CaseSkins.Case var0) {
      return "cs2_wt:knives".equals(var0.gunId()) ? 50 : (CaseSkins.ELITE_CASES.contains(var0.gunId()) ? 90 : casePrice);
   }

   private static String num(int var0) {
      return String.format(Locale.US, "%,d", var0).replace(',', ' ');
   }

   private static int withAlpha(int var0, float var1) {
      return Math.max(0, Math.min(255, Math.round(var1 * 255.0F))) << 24 | var0 & 16777215;
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         AppsClient.send("mask", 1);
         AppsClient.send("mask", 3);
         if (tab == 1 && kind == 4 || tab == 5) {
            AppsClient.send("mask", 10);
         }

         AppsClient.send("don", 1);
         if (TopDonor.due()) {
            AppsClient.send("mask", 13);
         }
      }

      DonateApp.showResult(this);
      if (BankApp.toastAt != this.seenBank) {
         this.seenBank = BankApp.toastAt;
         this.say(BankApp.toast, BankApp.toastOk);
         AppsClient.send("don", 1);
         AppsClient.send("mask", 1);
      }

      this.bannerT += var1;
      if (this.bannerT > 7.0F) {
         this.bannerT = 0.0F;
         this.banner++;
      }

      this.page = Math.min(1.0F, this.page + var1 * 2.6F);
      this.scroll = this.scroll + (this.scrollTo - this.scroll) * (1.0F - (float)Math.exp(-var1 * 14.0F));
      if (resultFresh) {
         resultFresh = false;
         if (!resultText.isEmpty()) {
            this.say(resultText, resultOk);
         }

         if (!resultOk && this.rolling != null && this.stopAt < 0) {
            this.rolling = null;
         }

         if (!resultOk && upState == 1) {
            upState = 0;
         }

         if (resultOk && !resultText.isEmpty()) {
            uiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.5F);
         }
      }

      this.updateRoll(var1);
      this.updateUpgrade(var1);
      if (pendingSell != null && marketKnown) {
         for (MaskShopApp.Mine var3 : MINE) {
            if (var3.id().equals(pendingSell)) {
               tab = 3;
               this.askPrice(var3);
            }
         }

         pendingSell = null;
      }

      for (int var4 = this.sparks.size() - 1; var4 >= 0; var4--) {
         float[] var5 = this.sparks.get(var4).p();
         var5[0] += var5[2] * var1;
         var5[1] += var5[3] * var1;
         var5[3] += 160.0F * var1;
         var5[4] -= var1;
         if (var5[4] <= 0.0F) {
            this.sparks.remove(var4);
         }
      }
   }

   public static void showHome() {
      tab = 5;
   }

   public static void showArmour() {
      tab = 1;
      kind = 4;
      gearGroup = 2;
   }

   public static void showStatuses() {
      tab = 6;
   }

   static void showExclusiveMasks() {
      tab = 2;
      quality = LookFaceMasks.Rarity.EXCLUSIVE.ordinal();
   }

   static void showCases() {
      tab = 0;
   }

   private void openDonate() {
      this.go(6);
   }

   private void go(int var1) {
      boolean var2 = this.detail != null || !this.find.text.isEmpty();
      this.detail = null;
      this.find.clear();
      if (tab != var1 || var2) {
         tab = var1;
         this.refill(0.0F);
         uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
      }
   }

   private void refill(float var1) {
      this.page = var1;
      this.scroll = this.scrollTo = 0.0F;
   }

   @Override
   protected void draw() {
      if (DonateApp.receipt != null) {
         this.detail = null;
      }

      this.setModal(
         this.rolling != null
            || this.buying != null
            || this.buyingMask != null
            || this.looking != null
            || this.gearBuying != null
            || this.wearBuying != null
            || this.inspecting()
            || DonateApp.receipt != null
      );
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.shopBar();
      this.sideTabs();
      if (!known) {
         if (AppsClient.outdated("mask")) {
            this.versionNotice(this.W / 2.0F, this.H / 2.0F - 80.0F, Math.min(560.0F, this.W - 80.0F));
         } else {
            this.textMid("ЗАГРУЗКА…", (this.W + 232.0F) / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
         }
      } else {
         if (this.detail != null) {
            this.drawDetail();
         } else if (!this.find.text.trim().isEmpty()) {
            this.drawFind();
         } else {
            switch (tab) {
               case 1:
                  this.drawStore();
                  break;
               case 2:
                  this.drawMasks();
                  break;
               case 3:
                  this.drawThings();
                  break;
               case 4:
                  this.drawSales();
                  break;
               case 5:
                  this.drawHome();
                  break;
               case 6:
               case 7:
               case 8:
                  this.drawDonate(tab);
                  break;
               case 9:
                  this.drawCoins();
                  break;
               case 10:
                  this.drawUpgrade();
                  break;
               case 11:
                  this.drawWear();
                  break;
               default:
                  this.drawCases();
            }
         }

         if (path()) {
            this.drawPath();
         }

         if (DonateApp.receipt != null) {
            this.receiptSlip();
         }

         if (this.rolling != null) {
            this.drawRoll();
         } else if (this.buying != null || this.buyingMask != null) {
            this.drawBuy();
         } else if (this.looking != null) {
            this.drawThing();
         } else if (this.gearBuying != null) {
            this.drawGearBuy();
         } else if (this.wearBuying != null) {
            this.drawWearBuy();
         }

         this.drawInspect();
         this.drawToast();
      }
   }

   private static boolean path() {
      return FLPVRecruitPathHud.guides("store");
   }

   private void lit(float var1, float var2, float var3, float var4) {
      float var5 = FLPVRecruitPathHud.pulse();
      this.fill(var1, var2, var3, var4, withAlpha(-998837, 0.06F + 0.12F * var5));
      this.outline(var1 - 2.0F, var2 - 2.0F, var3 + 2.0F, var4 + 2.0F, 2.5F, -998837);
      this.outline(
         var1 - 5.0F - 4.0F * var5,
         var2 - 5.0F - 4.0F * var5,
         var3 + 5.0F + 4.0F * var5,
         var4 + 5.0F + 4.0F * var5,
         2.0F,
         withAlpha(-998837, 0.7F - 0.6F * var5)
      );
   }

   private void drawPath() {
      String var1;
      if (tab == 1 && this.detail == null && this.find.text.trim().isEmpty()) {
         var1 = kind != 4 ? "НАЖМИ «СНАРЯЖЕНИЕ» ВВЕРХУ" : (gearGroup != 2 ? "НАЖМИ «БРОНЯ»" : "ВЫБЕРИ БРОНЕЖИЛЕТ И КУПИ ЕГО");
      } else {
         float var2 = 80.0F;

         for (int var6 : SIDE_ORDER) {
            if (var6 == 1) {
               this.lit(4.0F, var2, 226.0F, var2 + 36.0F);
            }

            var2 += var6 < 0 ? 18.0F : 40.0F;
         }

         var1 = "НАЖМИ «ВОЕНТОРГ» СЛЕВА";
      }

      this.fill(232.0F, this.H - 46.0F, this.W, this.H, -233171960);
      this.fill(232.0F, this.H - 46.0F, this.W, this.H - 44.0F, -998837);
      this.textMid(var1, 252.0F, this.H - 22.0F, 17.0F, -998837, 0);
      float var7 = 252.0F + this.tw(var1, 17.0F) + 22.0F;
      this.textMid(
         this.fit("Деньги уже на счету. Купленное ляжет в шкафчик, там его надевают.", 13.0F, this.W - var7 - 16.0F), var7, this.H - 22.0F, 13.0F, -1055018, 0
      );
   }

   private void shopBar() {
      this.fill(0.0F, 0.01F, this.W, 64.0F, -15791094);
      this.fill(0.0F, 63.0F, this.W, 64.0F, -13423838);
      float var1 = 22.0F;
      float var2 = this.W < 1000.0F ? 24.0F : 30.0F;
      this.textMid("МАРКЕТ", var1, 32.0F, var2, -1055018, 0);
      var1 += this.tw("МАРКЕТ", var2) + 18.0F;
      float var3 = this.W - 18.0F;
      float var4 = this.tw("ПОПОЛНИТЬ", 14.0F) + 34.0F;
      this.btn("ПОПОЛНИТЬ", var3 - var4, 14.0F, var3, 50.0F, -2307672, -15068147, 14.0F, "shop:topup", () -> DonateApp.openSite(this));
      var3 = this.balance(var3 - var4 - 18.0F, coins) - 14.0F;
      if (gearKnown) {
         String var5 = num(dollars) + " $";
         this.textMid(var5, var3, 32.0F, 16.0F, -1055018, 2);
         var3 -= this.tw(var5, 16.0F) + 18.0F;
      }

      String var10 = "МАРКЕТ · "
         + (
            this.detail != null
               ? SECTION[sectionOf(this.detail.id())] + " · " + this.detail.name()
               : (!this.find.text.trim().isEmpty() ? "ПОИСК" : SECTION[tab])
         );
      float var6 = var3 - 4.0F;
      float var7 = Math.max(var1 + Math.min(this.tw(var10, 12.0F), 240.0F) + 22.0F, var6 - 380.0F);
      if (var6 - var7 >= 150.0F) {
         this.field(this.find, var7, 15.0F, var6, 49.0F, 13.0F, -1055018, -6056318, -15265009, -13292252, -2307672);
         this.mark("shop:find", var7, 15.0F, var6, 49.0F);
      } else {
         var7 = var6;
      }

      this.textMid(this.fit(var10, 12.0F, var7 - var1 - 14.0F), var1, 33.0F, 12.0F, -7371921, 0);
   }

   private void sideTabs() {
      this.fill(0.0F, 64.0F, 232.0F, this.H, 1711802118);
      this.fill(231.0F, 64.0F, 232.0F, this.H, -14015716);
      boolean var1 = TopDonor.known() && this.H > 640.0F;
      float var2 = var1 ? 30.0F : 36.0F;
      float var3 = var1 ? 2.0F : 4.0F;
      float var4 = 64.0F + (var1 ? 12 : 16);
      float var5 = var4;
      int var6 = this.detail != null ? sectionOf(this.detail.id()) : tab;
      float[] var7 = new float[SIDE_ORDER.length];

      for (int var8 = 0; var8 < SIDE_ORDER.length; var8++) {
         var7[var8] = var4;
         if (SIDE_ORDER[var8] == var6) {
            var5 = var4;
         }

         var4 += SIDE_ORDER[var8] < 0 ? (var1 ? 12.0F : 18.0F) : var2 + var3;
      }

      if (this.sideY < 0.0F) {
         this.sideY = var5;
      }

      this.sideY = this.sideY + (var5 - this.sideY) * (1.0F - (float)Math.exp(-this.dt * 16.0F));
      this.fill(0.0F, this.sideY, 231.0F, this.sideY + var2, -14015977);
      this.fill(0.0F, this.sideY, 3.0F, this.sideY + var2, -998837);
      int var20 = 0;

      for (MaskShopApp.Lot var10 : LOTS) {
         if (var10.mine()) {
            var20++;
         }
      }

      for (int var21 = 0; var21 < SIDE_ORDER.length; var21++) {
         int var23 = SIDE_ORDER[var21];
         float var11 = var7[var21];
         if (var23 < 0) {
            this.fill(18.0F, var11 + (var1 ? 5 : 8), 214.0F, var11 + (var1 ? 6 : 9), -13752802);
         } else {
            boolean var12 = this.click(0.0F, var11, 232.0F, var11 + var2, () -> this.go(var23));
            this.mark("tab:" + var23, 0.0F, var11, 232.0F, var11 + var2);
            float var13 = this.ease(300 + var23, var12 && var6 != var23);
            float var14 = Math.max(0.0F, 1.0F - Math.abs(this.sideY - var11) / var2);
            int var15 = mix(mix(-5858682, -1055018, var13), -1055018, var14);
            this.icon(SECTION_ICON[var23], 26.0F, var11 + var2 / 2.0F, 14.0F, mix(mix(-8227222, -2307672, var13), -2307672, var14));
            this.textMid(this.fit(SECTION[var23], 14.0F, 136.0F), 44.0F + 5.0F * var13, var11 + var2 / 2.0F, 14.0F, var15, 0);

            int var16 = switch (var23) {
               case 0 -> foundTotal() > 0 ? foundTotal() : CaseSkins.cases().size();
               case 1 -> LOTS.size() - var20 + OFFERS.size();
               case 2 -> LookFaceMasks.all().size();
               case 3 -> MINE.size() + OWNED.size();
               case 4 -> var20;
               default -> 0;
               case 6, 7, 8 -> donate(var23).size();
               case 11 -> KitDonate.things().size();
            };
            if (var16 > 0) {
               String var17 = String.valueOf(var16);
               float var18 = Math.max(22.0F, this.tw(var17, 11.0F) + 12.0F);
               boolean var19 = var23 == 0 && foundTotal() > 0;
               this.fill(218.0F - var18, var11 + var2 / 2.0F - 10.0F, 218.0F, var11 + var2 / 2.0F + 10.0F, var19 ? -2307672 : -14015716);
               this.textMid(var17, 218.0F - var18 / 2.0F, var11 + var2 / 2.0F, 11.0F, var19 ? -15068147 : -3555928, 1);
            }
         }
      }

      if (var1) {
         this.topDonor(12.0F, Math.max(var4 + 8.0F, this.H - 270.0F), 219.0F, this.H - 12.0F);
      }

      float var22 = this.H - 64.0F;
      if (!var1 && var22 > var4 + 10.0F) {
         for (String var25 : this.wrap("FP-коины покупаются на сайте. Покупки приходят в шкафчик и инвентарь.", 11.0F, 196.0F)) {
            this.textMid(var25, 18.0F, var22, 11.0F, -8490398, 0);
            var22 += 16.0F;
         }
      }
   }

   private void topDonor(float var1, float var2, float var3, float var4) {
      boolean var5 = this.click(var1, var2, var3, var4, () -> this.go(9));
      this.mark("top", var1, var2, var3, var4);
      float var6 = this.ease(391, var5);
      float var7 = (float)(System.currentTimeMillis() % 3600000L) / 1000.0F;
      float var8 = (var1 + var3) / 2.0F;
      float var9 = var4 - 50.0F;
      float var10 = var9 - 16.0F;
      this.gradient(var1, var2, var3, var4, -14344939, -14344939, -15922423, -15922423);
      this.clip(var1 + 5.0F, var2 + 5.0F, var3 - 5.0F, var4 - 5.0F);
      float var11 = 0.5F + 0.5F * (float)Math.sin(var7 * 1.3F);

      for (int var12 = 0; var12 < 7; var12++) {
         float var13 = 16 + var12 * 5;
         float var14 = 38 + var12 * 8;
         int var15 = withAlpha(16771524, 0.03F + 0.006F * var11 + 0.012F * var6);
         this.triangle(var8 - var13, var2 + 4.0F, var8 + var13, var2 + 4.0F, var8 + var14, var10 + 3.0F, var15);
         this.triangle(var8 - var13, var2 + 4.0F, var8 + var14, var10 + 3.0F, var8 - var14, var10 + 3.0F, var15);
      }

      this.wedge(var8, var10 - 88.0F, 104.0F, 0.0F, 360.0F, withAlpha(16766874, 0.16F + 0.05F * var6), withAlpha(16766874, 0.0F));
      this.disc(var8, var10 + 6.0F, 82.0F, 10.0F, -15265267);
      this.disc(var8, var10 + 3.0F, 82.0F, 10.0F, -9544898);
      this.disc(var8, var10 + 1.0F, 80.0F, 9.4F, -14016231);
      this.disc(var8, var10 + 1.0F, 62.0F, 7.0F, withAlpha(16769968, 0.16F + 0.05F * var11));
      TopDonor.want();
      float var22 = var10 + 8.0F - (var2 + 30.0F);
      float var23 = var22 * 460.0F / 560.0F;
      int var24 = TopDonor.texture();
      if (var24 != 0) {
         this.texIdSmooth(var24, var8 - var23 / 2.0F, var2 + 30.0F, var8 + var23 / 2.0F, var10 + 8.0F, 0.0F, 1.0F, 1.0F, 0.0F, -1);
      }

      for (int var25 = 0; var25 < 9; var25++) {
         float var16 = (var7 * (0.05F + 0.008F * var25) + var25 * 0.37F) % 1.0F;
         float var17 = var25 * 47 % 120 - 60 + 5.0F * (float)Math.sin(var7 * 0.8F + var25);
         this.fill(
            var8 + var17,
            var10 - 8.0F - var16 * 150.0F,
            var8 + var17 + 1.6F,
            var10 - 6.4F - var16 * 150.0F,
            withAlpha(16769968, 0.55F * (float)Math.sin(var16 * Math.PI))
         );
      }

      this.unclip();
      this.gradient(var1 + 5.0F, var9, var3 - 5.0F, var4 - 5.0F, -266923504, -266923504, -267712249, -267712249);
      this.fill(var1 + 5.0F, var9, var3 - 5.0F, var9 + 1.0F, -7571888);
      boolean var26 = TopDonor.amount() >= 0L;
      this.textMid(this.fit(TopDonor.name(), 17.0F, var3 - var1 - 26.0F), var8, var9 + (var26 ? 15 : 23), 17.0F, -1055018, 1);
      if (var26) {
         this.textMid(num((int)Math.min(2147483647L, TopDonor.amount())) + " FP", var8, var9 + 33.0F, 13.0F, -10662, 1);
      }

      float var27 = this.tw("ТОП ДОНАТЕР", 14.0F) / 2.0F + 9.0F;
      this.textMid("ТОП ДОНАТЕР", var8, var2 + 19.0F, 14.0F, -990520, 1);
      this.fill(var1 + 16.0F, var2 + 18.5F, var8 - var27, var2 + 19.5F, -1998796376);
      this.fill(var8 + var27, var2 + 18.5F, var3 - 16.0F, var2 + 19.5F, -1998796376);
      this.outline(var1, var2, var3, var4, 1.6F, mix(-6651303, -990520, var6));
      this.outline(var1 + 4.0F, var2 + 4.0F, var3 - 4.0F, var4 - 4.0F, 1.0F, 1440532904);

      for (int var28 = 0; var28 < 4; var28++) {
         float var18 = (var28 & 1) == 0 ? var1 - 1.0F : var3 + 1.0F;
         float var19 = var28 < 2 ? var2 - 1.0F : var4 + 1.0F;
         float var20 = (var28 & 1) == 0 ? 1.0F : -1.0F;
         float var21 = var28 < 2 ? 1.0F : -1.0F;
         this.fill(
            Math.min(var18, var18 + 20.0F * var20),
            Math.min(var19, var19 + 3.0F * var21),
            Math.max(var18, var18 + 20.0F * var20),
            Math.max(var19, var19 + 3.0F * var21),
            -990520
         );
         this.fill(
            Math.min(var18, var18 + 3.0F * var20),
            Math.min(var19, var19 + 20.0F * var21),
            Math.max(var18, var18 + 3.0F * var20),
            Math.max(var19, var19 + 20.0F * var21),
            -990520
         );
      }

      float var29 = var7 % 7.0F / 0.9F;
      if (var29 < 1.0F) {
         this.clip(var1, var2, var3, var4);
         float var30 = var1 - 90.0F + var29 * (var3 - var1 + 150.0F);
         int var31 = withAlpha(16774108, 0.13F);
         this.triangle(var30 + 60.0F, var2, var30 + 92.0F, var2, var30 + 32.0F, var4, var31);
         this.triangle(var30 + 60.0F, var2, var30 + 32.0F, var4, var30, var4, var31);
         this.unclip();
      }
   }

   private void disc(float var1, float var2, float var3, float var4, int var5) {
      int var6 = Math.max(4, Math.round(var4 * 2.0F));

      for (int var7 = 0; var7 < var6; var7++) {
         float var8 = -1.0F + 2.0F * (var7 + 0.5F) / var6;
         float var9 = var3 * (float)Math.sqrt(1.0F - var8 * var8);
         float var10 = var2 + var8 * var4;
         this.fill(var1 - var9, var10 - var4 / var6, var1 + var9, var10 + var4 / var6, var5);
      }
   }

   private static int foundTotal() {
      int var0 = 0;

      for (int var2 : FOUND.values()) {
         var0 += var2;
      }

      return var0;
   }

   private void grid(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, MaskShopApp.Cell var9) {
      int var10 = Math.max(2, Math.round((var6 - var5 + var4) / (var2 + var4)));
      float var11 = (var6 - var5 - var4 * (var10 - 1)) / var10;
      int var12 = (var1 + var10 - 1) / var10;
      float var13 = var12 * var3 + Math.max(0, var12 - 1) * var4;
      float var14 = Math.max(0.0F, var13 - (var8 - var7));
      this.scrollTo = Math.max(0.0F, Math.min(var14, this.scrollTo));
      this.wheel(var5, var7, var6 + 12.0F, var8, var2x -> this.scrollTo = Math.max(0.0F, Math.min(var14, this.scrollTo - var2x * 110.0F)));
      this.clip(var5 - 4.0F, var7 - 4.0F, var6 + 14.0F, var8);

      for (int var15 = 0; var15 < var1; var15++) {
         float var16 = Math.max(0.0F, Math.min(1.0F, this.page * 2.4F - var15 % (var10 * 4) * 0.05F));
         float var17 = 1.0F - (float)Math.pow(1.0F - var16, 3.0);
         float var18 = var5 + var15 % var10 * (var11 + var4);
         float var19 = var7 + var15 / var10 * (var3 + var4) - this.scroll + (1.0F - var17) * 34.0F;
         if (!(var16 <= 0.0F) && !(var19 + var3 < var7 - 6.0F) && !(var19 > var8 + 6.0F)) {
            var9.draw(var15, var18, var19, var18 + var11, var19 + var3);
         }
      }

      this.unclip();
      if (var14 > 0.0F) {
         float var20 = var8 - var7;
         float var21 = Math.max(36.0F, var20 * var20 / var13);
         float var22 = var7 + (var20 - var21) * (this.scroll / var14);
         this.fill(var6 + 8.0F, var7, var6 + 11.0F, var8, 872415231);
         this.fill(var6 + 8.0F, var22, var6 + 11.0F, var22 + var21, -4217476);
      }
   }

   private void thing(String var1, String var2, float var3, float var4, float var5, float var6, Runnable var7, float var8) {
      boolean var9 = var7 != null ? this.click(var3, var4, var5, var6, var7) : this.over(var3, var4, var5, var6);
      this.mark(var1, var3, var4, var5, var6);
      float var10 = this.ease(var1.hashCode(), var9);
      LookFaceMasks.Rarity var11 = rarity(var2);
      this.glowCell(var3, var4, var5, var6, var11.color, var10);
      float var12 = var6 - var8;
      this.clip(var3 + 1.0F, var4 + 1.0F, var5 - 1.0F, var6 - 3.0F);
      this.picture(
         var2, (var3 + var5) / 2.0F, (var4 + 18.0F + var12) / 2.0F - 3.0F * var10, var5 - var3 - 24.0F, var12 - var4 - 30.0F, 1.0F + 0.07F * var10, -1
      );
      if (var11.ordinal() >= LookFaceMasks.Rarity.EXCLUSIVE.ordinal()) {
         this.glint(var3, var4, var5, var6, var1.hashCode() & 7);
      }

      this.unclip();
      this.textMid(this.fit(word(var2), 10.0F, (var5 - var3) * 0.7F), var3 + 10.0F, var4 + 14.0F, 10.0F, mix(var11.color, -1, 0.2F), 0);
   }

   private void glint(float var1, float var2, float var3, float var4, int var5) {
      float var6 = (float)((this.time * 0.28 + var5 * 0.17) % 2.2) - 0.3F;
      if (!(var6 > 1.2F)) {
         float var7 = var1 + (var3 - var1) * var6;
         this.triangle(var7, var4, var7 + 18.0F, var4, var7 + 60.0F, var2, 419426496);
         this.triangle(var7, var4, var7 + 60.0F, var2, var7 + 42.0F, var2, 419426496);
      }
   }

   private void price(float var1, float var2, int var3, boolean var4) {
      String var5 = num(var3);
      this.textMid(var5, var1, var2, 17.0F, var4 ? -1055018 : -3577254, 2);
      this.coin(var1 - this.tw(var5, 17.0F) - 13.0F, var2, 18.0F);
   }

   private void chip(String var1, float var2, float var3, float var4, boolean var5, Runnable var6) {
      boolean var7 = this.click(var2, var3, var2 + var4, var3 + 32.0F, var6);
      float var8 = this.ease(var1.hashCode() ^ 85, var7 || var5);
      this.fill(var2, var3, var2 + var4, var3 + 32.0F, var5 ? -14015977 : mix(-15396338, -14607595, var8));
      this.outline(var2, var3, var2 + var4, var3 + 32.0F, var5 ? 2.0F : 1.0F, var5 ? -998837 : mix(-13423838, -4217476, var8));
      this.textMid(var1, var2 + var4 / 2.0F, var3 + 16.0F, 13.0F, var5 ? -1055018 : mix(-5858682, -1055018, var8), 1);
   }

   private static int sectionOf(String var0) {
      return switch (var0) {
         case "ovehicle", "oweapon", "oarmor", "ofigure" -> 7;
         case "gkeep", "gskin" -> 8;
         case "cases" -> 0;
         case "xmask" -> 2;
         default -> 6;
      };
   }

   private static List<DonateApp.Offer> donate(int var0) {
      ArrayList var1 = new ArrayList();

      for (DonateApp.Offer var3 : DonateApp.OFFERS) {
         if (sectionOf(var3.id()) == var0) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private static DonateApp.Offer offer(String var0) {
      for (DonateApp.Offer var2 : DonateApp.OFFERS) {
         if (var2.id().equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static boolean isOrder(String var0) {
      return "ovehicle".equals(var0) || "oweapon".equals(var0) || "oarmor".equals(var0) || "ofigure".equals(var0);
   }

   private static String chipOf(String var0) {
      return switch (var0) {
         case "sso", "pmc" -> "СТАТУС";
         case "unit" -> "ЛИМИТЫ";
         case "patch" -> "НАШИВКА";
         case "dpatch" -> "ПАТЧ";
         case "gkeep" -> "ОРУЖИЕ";
         case "gearkeep" -> "БРОНЯ";
         case "toyota" -> "АРЕНДА";
         case "gskin" -> "СКИН";
         case "cases" -> "КЕЙСЫ";
         case "xmask" -> "ЭКСКЛЮЗИВ";
         case "ovehicle", "oweapon", "oarmor", "ofigure" -> "НА ЗАКАЗ";
         default -> "МАРКЕТ";
      };
   }

   private static boolean renews(DonateApp.Offer var0) {
      return var0.term() && var0.owned() > 0 && var0.daysLeft() >= 0;
   }

   private static boolean bought(DonateApp.Offer var0) {
      return !var0.repeatable() && var0.owned() > 0 && !renews(var0);
   }

   private static String actionOf(DonateApp.Offer var0) {
      String var1 = var0.id();
      if ("cases".equals(var1)) {
         return "ОТКРЫТЬ";
      } else if ("xmask".equals(var1) || "gkeep".equals(var1)) {
         return "ВЫБРАТЬ";
      } else if (isOrder(var1)) {
         return "ЗАКАЗАТЬ";
      } else {
         return renews(var0) ? "ПРОДЛИТЬ" : "КУПИТЬ";
      }
   }

   private static String perOf(DonateApp.Offer var0) {
      String var1 = var0.id();

      return switch (var1) {
         case "patch", "dpatch", "gkeep" -> " /МЕС";
         case "unit", "gskin", "xmask" -> " НАВСЕГДА";
         case "cases" -> " /КЕЙС";
         case "ovehicle", "oweapon", "oarmor", "ofigure" -> " РАЗОВО";
         default -> var0.term() ? " /МЕС" : " НАВСЕГДА";
      };
   }

   private void act(DonateApp.Offer var1) {
      uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
      String var2 = var1.id();
      switch (var2) {
         case "cases":
            this.go(0);
            break;
         case "xmask":
            this.go(2);
            quality = LookFaceMasks.Rarity.EXCLUSIVE.ordinal();
            break;
         case "gkeep":
            openChildApp("Невыпадающее оружие", GunKeepApp::new);
            break;
         default:
            this.openOffer(var1);
      }
   }

   private void openOffer(DonateApp.Offer var1) {
      this.detail = var1;
      this.find.clear();
      this.oModel.clear();
      this.oText.clear();
      DonateApp.orderHints(var1.id(), this.oModel, this.oText);
      if (isOrder(var1.id())) {
         this.focus(this.oModel);
      }

      this.refill(0.3F);
   }

   private static void openChildApp(String var0, Function<Runnable, ? extends AppWindow> var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof TabletScreen var5) {
         var5.openChild(var1::apply);
      } else {
         Runnable var3 = () -> {
            tab = 8;
            var2.setScreen(new AppHostScreen(Component.literal("Маркет"), var1x -> new MaskShopApp(() -> var2.setScreen(new SvoPauseScreen(2)))));
         };
         var2.setScreen(new AppHostScreen(Component.literal(var0), var2x -> (AppWindow)var1.apply(var3)));
      }
   }

   private void ground(float var1, float var2, float var3, float var4) {
      float var5 = (var3 - var1) / (var4 - var2);
      float var6 = 1.5F;
      float var7 = Math.min(1.0F, var5 / var6) / 2.0F;
      float var8 = Math.min(1.0F, var6 / var5) / 2.0F;
      this.texUv(DonateApp.GROUND, var1, var2, var3, var4, 0.5F - var7, 0.5F - var8, 0.5F + var7, 0.5F + var8, -1);
   }

   private static float standing(String var0) {
      return switch (var0) {
         case "sso" -> 1.42F;
         case "pmc" -> 1.34F;
         default -> 0.0F;
      };
   }

   private void offerPicture(DonateApp.Offer var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      float var8 = var4 - var2;
      float var9 = var5 - var3;
      this.ground(var2, var3, var4, var5);
      ResourceLocation var10 = DonateApp.PICTURES.get(var1.id());
      if (var10 == null) {
         this.icon(DonateApp.iconOf(var1.id()), (var2 + var4) / 2.0F, (var3 + var5 - var7) / 2.0F, Math.min(var8, var9) * 0.46F * var6, -7496);
      } else {
         float var11 = standing(var1.id());
         float var12 = var9 - var7;
         float var15 = (var2 + var4) / 2.0F;
         float var13;
         float var14;
         float var16;
         if (var11 > 0.0F) {
            var13 = Math.min(var9 * 1.5F, var8 * var11) * var6;
            var14 = var13 / 1.5F;
            var16 = var5 - var14 / 2.0F + var14 * 0.02F;
         } else {
            var13 = Math.min(var12 * 1.5F, var8) * 0.95F * var6;
            var14 = var13 / 1.5F;
            var16 = var3 + var12 / 2.0F + Math.min(6.0F, var7 * 0.1F);
         }

         float var17 = Math.max(3.0F, var13 * 0.012F);
         this.texSmooth(
            var10,
            var15 - var13 / 2.0F + var17,
            var16 - var14 / 2.0F + var17 * 1.5F,
            var15 + var13 / 2.0F + var17,
            var16 + var14 / 2.0F + var17 * 1.5F,
            1879048192
         );
         this.texSmooth(var10, var15 - var13 / 2.0F, var16 - var14 / 2.0F, var15 + var13 / 2.0F, var16 + var14 / 2.0F, -1);
         if (var7 > 0.0F) {
            this.gradient(var2, var5 - var7 * 1.5F, var4, var5, 1444612, 1444612, -669644028, -669644028);
         }
      }
   }

   private static String[] captionOf(DonateApp.Offer var0) {
      String var1 = var0.id();

      return switch (var1) {
         case "sso" -> new String[]{"СТАТУС", "ССО"};
         case "pmc" -> new String[]{"СТАТУС", "ЧВК"};
         case "unit" -> new String[]{"БЕЗ ОГРАНИЧЕНИЙ", "ТЕХНИКА"};
         case "ovehicle" -> new String[]{"НА ЗАКАЗ", "ТЕХНИКА"};
         case "oweapon" -> new String[]{"НА ЗАКАЗ", "ОРУЖИЕ"};
         case "oarmor" -> new String[]{"НА ЗАКАЗ", "БРОНЯ"};
         case "ofigure" -> new String[]{"ПО ВАШЕЙ КАРТИНКЕ", "ФИГУРКА"};
         case "gskin" -> new String[]{"РИСУЕШЬ САМ", "СВОЙ СКИН"};
         case "gkeep" -> new String[]{"НЕ ВЫПАДАЕТ ПРИ СМЕРТИ", "ОРУЖИЕ"};
         case "gearkeep" -> new String[]{"НЕ ВЫПАДАЕТ ПРИ СМЕРТИ", "БРОНЯ"};
         case "toyota" -> new String[]{"БЫСТРЕЕ НА УДОБНОМ ТС", "TOYOTA"};
         case "patch" -> new String[]{"НА ФОРМУ", "НАШИВКА"};
         case "dpatch" -> new String[]{"РИСУЕШЬ САМ", "ПАТЧ"};
         case "cases" -> new String[]{"СКИНЫ И НОЖИ", "КЕЙСЫ"};
         case "xmask" -> new String[]{"ЭКСКЛЮЗИВ", "МАСКА"};
         default -> new String[]{chipOf(var0.id()), var0.name()};
      };
   }

   private void caption(DonateApp.Offer var1, float var2, float var3, float var4, float var5) {
      String[] var6 = captionOf(var1);
      float var7 = var5;

      while (var7 > 14.0F && this.tw(var6[1], var7) > var4) {
         var7--;
      }

      float var8 = var3 - var7 * 0.5F;
      float var9 = Math.max(2.0F, var7 * 0.09F);
      float var10 = Math.max(11.0F, var5 * 0.34F);
      float var11 = var8 - var7 * 0.5F - var10 * 0.95F;
      this.textMid("— " + var6[0], var2 + 1.5F, var11 + 1.5F, var10, -1340863996, 0);
      this.textMid("— " + var6[0], var2, var11, var10, -19372, 0);
      this.textMid(var6[1], var2 + var9, var8 + var9, var7, -535557628, 0);
      this.textMid(var6[1], var2, var8, var7, -1, 0);
   }

   private static List<LookFaceMasks.Mask> exclusiveMasks() {
      ArrayList var0 = new ArrayList();

      for (LookFaceMasks.Mask var2 : LookFaceMasks.all()) {
         if (var2.rarity() == LookFaceMasks.Rarity.EXCLUSIVE) {
            var0.add(var2);
         }
      }

      return var0;
   }

   private void dcard(DonateApp.Offer var1, float var2, float var3, float var4, float var5) {
      String var6 = var1.id();
      boolean var7 = bought(var1);
      boolean var8 = this.click(var2, var3, var4, var5, () -> this.act(var1));
      this.mark("don:" + var6, var2, var3, var4, var5);
      float var9 = this.ease(("dcard" + var6).hashCode(), var8);
      this.fill(var2, var3, var4, var5, -15265008);
      this.outline(var2, var3, var4, var5, var9 > 0.5F ? 2.0F : 1.0F, mix(-13423838, -4217476, var9));
      float var10 = var5 - 50.0F;
      this.clip(var2 + 3.0F, var3 + 3.0F, var4 - 3.0F, var10);
      this.offerPicture(var1, var2 + 3.0F, var3 + 3.0F, var4 - 3.0F, var10, 1.0F + 0.06F * var9, 70.0F);
      this.unclip();
      this.caption(var1, var2 + 16.0F, var10 - 12.0F, var4 - var2 - 32.0F, 36.0F);
      if (var7 || renews(var1)) {
         String var11 = var7 ? "КУПЛЕНО" : "ЕЩЁ " + var1.daysLeft() + " ДН.";
         float var12 = this.tw(var11, 10.0F) + 16.0F;
         this.fill(var4 - 10.0F - var12, var3 + 10.0F, var4 - 10.0F, var3 + 28.0F, -266923248);
         this.textMid(var11, var4 - 10.0F - var12 / 2.0F, var3 + 19.0F, 10.0F, -8402566, 1);
      }

      String var18 = actionOf(var1);
      float var19 = Math.max(104.0F, this.tw(var18, 13.0F) + 26.0F);
      float var13 = var5 - 38.0F;
      float var14 = var5 - 10.0F;
      String var15 = (!"cases".equals(var6) && !"xmask".equals(var6) && !"gkeep".equals(var6) ? "" : "ОТ ") + num(var1.price());
      String var16 = perOf(var1);
      float var17 = 20.0F;

      while (var17 > 12.0F && 22.0F + this.tw(var15, var17) + this.tw(var16, var17 * 0.55F) > var4 - var2 - var19 - 34.0F) {
         var17--;
      }

      this.coin(var2 + 21.0F, var5 - 24.0F, 20.0F);
      this.textMid(var15, var2 + 34.0F, var5 - 24.0F, var17, -998837, 0);
      if (!var16.isEmpty()) {
         this.textMid(var16, var2 + 36.0F + this.tw(var15, var17), var5 - 21.0F, var17 * 0.55F, mix(-998837, -1, 0.3F), 0);
      }

      if (var7) {
         this.dead("КУПЛЕНО", var4 - 12.0F - var19, var13, var4 - 12.0F, var14, -8402566, 13.0F);
      } else {
         this.btn(
            var18,
            var4 - 12.0F - var19,
            var13,
            var4 - 12.0F,
            var14,
            var8 ? -2307672 : -14936044,
            var8 ? -15068147 : -1055018,
            13.0F,
            "donbuy:" + var6,
            () -> this.act(var1)
         );
      }
   }

   private void drawDonate(int var1) {
      float var2 = 254.0F;
      float var3 = this.W - 18.0F - 14.0F;
      float var4 = 82.0F;

      String var5 = switch (var1) {
         case 7 -> "ВПИШИТЕ МОДЕЛЬ И ОПИСАНИЕ · ПОСЛЕ ОПЛАТЫ ПРИДЁТ ЧЕК";
         case 8 -> "СТВОЛ, КОТОРЫЙ НЕ ВЫПАДАЕТ ПРИ СМЕРТИ · СВОЯ РАСКРАСКА";
         default -> "ЧВК · ССО · БЕЗ ОГРАНИЧЕНИЙ ТЕХНИКИ · НАШИВКИ";
      };
      this.textMid(SECTION[var1], var2, var4 + 14.0F, 22.0F, -1055018, 0);
      this.textMid(
         this.fit(var5, 12.0F, var3 - var2 - this.tw(SECTION[var1], 22.0F) - 20.0F),
         var2 + this.tw(SECTION[var1], 22.0F) + 16.0F,
         var4 + 16.0F,
         12.0F,
         -6056318,
         0
      );
      if (!DonateApp.known) {
         this.textMid(AppsClient.outdated("don") ? "СЕРВЕР НЕ ОБНОВЛЁН" : "ЗАГРУЗКА…", (var2 + var3) / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         List var6 = donate(var1);
         if (var6.isEmpty()) {
            this.empty("ЗДЕСЬ ПОКА НИЧЕГО", "Загляните позже.");
         } else {
            this.grid(
               var6.size(),
               290.0F,
               318.0F,
               12.0F,
               var2,
               var3,
               var4 + 44.0F,
               this.H - 14.0F,
               (var2x, var3x, var4x, var5x, var6x) -> this.dcard((DonateApp.Offer)var6.get(var2x), var3x, var4x, var5x, var6x)
            );
         }
      }
   }

   private void drawDetail() {
      DonateApp.Offer var1 = offer(this.detail.id());
      if (var1 != null) {
         this.detail = var1;
      }

      DonateApp.Offer var2 = this.detail;
      String var3 = var2.id();
      float var4 = 1.0F - (float)Math.pow(1.0F - this.page, 3.0);
      float var5 = 254.0F;
      float var6 = this.W - 18.0F;
      float var7 = 78.0F;
      float var8 = var5 + (var6 - var5) * 0.5F;
      boolean var9 = this.click(var5, var7, var5 + 220.0F, var7 + 26.0F, () -> {
         this.detail = null;
         this.refill(0.3F);
      });
      this.mark("detail:back", var5, var7, var5 + 220.0F, var7 + 26.0F);
      this.textMid("‹ НАЗАД К РАЗДЕЛУ «" + SECTION[sectionOf(var3)] + "»", var5, var7 + 13.0F, 13.0F, var9 ? -1055018 : -2307672, 0);
      float var10 = var7 + 36.0F;
      float var11 = this.H - 22.0F;
      this.fill(var5, var10, var8 - 14.0F, var11, -15265008);
      this.outline(var5, var10, var8 - 14.0F, var11, 1.0F, -13423838);
      this.clip(var5 + 3.0F, var10 + 3.0F, var8 - 17.0F, var11 - 3.0F);
      this.offerPicture(var2, var5 + 3.0F, var10 + 3.0F, var8 - 17.0F, var11 - 3.0F, 1.04F - 0.04F * var4, 130.0F);
      this.unclip();
      this.caption(var2, var5 + 28.0F, var11 - 26.0F, var8 - var5 - 70.0F, 64.0F);
      float var12 = var8 + 10.0F;
      float var13 = var6;
      float var14 = var7 + 8.0F;
      float var15 = var12;

      for (String var17 : chipsOf(var2)) {
         float var18 = this.tw(var17, 11.0F) + 18.0F;
         boolean var19 = var15 == var12;
         this.fill(var15, var14, var15 + var18, var14 + 22.0F, -14015977);
         this.textMid(var17, var15 + var18 / 2.0F, var14 + 11.0F, 11.0F, var19 ? -2307672 : -3555928, 1);
         var15 += var18 + 8.0F;
      }

      var14 += 36.0F;
      float var36 = 32.0F;

      while (var36 > 18.0F && this.tw(var2.name(), var36) > var13 - var12) {
         var36--;
      }

      this.textMid(var2.name(), var12, var14 + var36 / 2.0F, var36, -1055018, 0);
      var14 += var36 + 12.0F;

      for (String var39 : this.wrap(var2.tag(), 13.0F, var13 - var12)) {
         this.textMid(var39, var12, var14, 13.0F, -4608616, 0);
         var14 += 18.0F;
      }

      var14 += 8.0F;
      boolean var38 = isOrder(var3);
      float var40 = 30.0F;
      float var41 = var38 ? this.H - 22.0F - 250.0F : this.H - 22.0F - 150.0F;
      int var20 = 0;

      for (String var22 : var2.perks()) {
         if (var14 + (var20 + 1) * var40 <= var41) {
            var20++;
         }
      }

      if (var20 > 0) {
         this.panel(var12, var14, var13, var14 + var20 * var40 + 4.0F, -15396338, -13752802);

         for (int var42 = 0; var42 < var20; var42++) {
            float var44 = var14 + 2.0F + var42 * var40;
            if (var42 > 0) {
               this.fill(var12 + 10.0F, var44, var13 - 10.0F, var44 + 1.0F, -14015716);
            }

            this.icon("check", var12 + 18.0F, var44 + var40 / 2.0F, 12.0F, -2307672);
            this.textMid(this.fit(var2.perks().get(var42), 13.0F, var13 - var12 - 46.0F), var12 + 34.0F, var44 + var40 / 2.0F, 13.0F, -1055018, 0);
         }

         var14 += var20 * var40 + 18.0F;
      }

      if (var38) {
         this.textMid(DonateApp.modelWord(var3), var12, var14 + 6.0F, 11.0F, -2307672, 0);
         this.field(this.oModel, var12, var14 + 16.0F, var13, var14 + 50.0F, 14.0F, -1055018, -6056318, -15790838, -13423838, -2307672);
         this.mark("order:model", var12, var14 + 16.0F, var13, var14 + 50.0F);
         this.oModel.onEnter = () -> this.focus(this.oText);
         this.textMid(DonateApp.textWord(var3), var12, var14 + 66.0F, 11.0F, -2307672, 0);
         this.textMid(this.oText.text.length() + " / 300", var13, var14 + 66.0F, 10.0F, -6056318, 2);
         this.field(this.oText, var12, var14 + 76.0F, var13, var14 + 110.0F, 14.0F, -1055018, -6056318, -15790838, -13423838, -2307672);
         this.mark("order:text", var12, var14 + 76.0F, var13, var14 + 110.0F);
         var14 += 122.0F;
      }

      float var43 = this.H - 70.0F;
      float var45 = var43 - 46.0F;
      String var23 = num(var2.price());
      String var24 = perOf(var2);
      this.coin(var12 + 16.0F, var45 - 32.0F, 30.0F);
      this.textMid(var23 + " FP", var12 + 38.0F, var45 - 32.0F, 34.0F, -998837, 0);
      if (!var24.isEmpty()) {
         this.textMid(var24, var12 + 44.0F + this.tw(var23 + " FP", 34.0F), var45 - 27.0F, 16.0F, mix(-998837, -1, 0.3F), 0);
      }

      String var25 = renews(var2) ? "ОСТАЛОСЬ " + var2.daysLeft() + " ДН." : (var2.repeatable() && var2.owned() > 0 ? "КУПЛЕНО: " + var2.owned() : "");
      if (!var25.isEmpty()) {
         this.textMid(var25, var13, var45 - 30.0F, 13.0F, renews(var2) && var2.daysLeft() <= 3 ? -30070 : -8402566, 2);
      }

      float var26 = var12 + (var13 - var12) * 0.64F;
      String var27 = null;
      if (bought(var2)) {
         var27 = "КУПЛЕНО";
      } else if (var38 && this.oModel.text.trim().length() < 2) {
         var27 = "ofigure".equals(var3) ? "КТО НА ФИГУРКЕ?" : "ВПИШИТЕ МОДЕЛЬ";
      } else if (var38 && this.oText.text.trim().length() < 10) {
         var27 = "ОПИШИТЕ ПОДРОБНЕЕ";
      } else if (coins < var2.price() && (!"dpatch".equals(var3) || var2.owned() <= 0)) {
         var27 = "НЕ ХВАТАЕТ FP";
      }

      if ("dpatch".equals(var3) && var2.owned() > 0) {
         int var46 = var2.daysLeft();
         this.btn("НАРИСОВАТЬ", var12, var45, var26 - 8.0F, var43, -2307672, -15068147, 17.0F, "detail:draw", () -> DrawnPatchEditorApp.open(var46));
      } else if (var27 != null) {
         this.dead(var27, var12, var45, var26 - 8.0F, var43, "КУПЛЕНО".equals(var27) ? -8402566 : -6056318, 16.0F);
      } else if (var38) {
         String var28 = this.oModel.text.trim();
         String var29 = this.oText.text.trim();
         this.btn(
            "ОПЛАТИТЬ ЗАКАЗ · " + num(var2.price()) + " FP",
            var12,
            var45,
            var26 - 8.0F,
            var43,
            -990520,
            -15068147,
            16.0F,
            "detail:pay",
            () -> AppsClient.send("don", 4, var3x -> {
               var3x.writeUtf(var3, 16);
               var3x.writeUtf(var28, 120);
               var3x.writeUtf(var29, 600);
            })
         );
      } else {
         this.btn(
            (renews(var2) ? "ПРОДЛИТЬ" : "КУПИТЬ") + " · " + num(var2.price()) + " FP",
            var12,
            var45,
            var26 - 8.0F,
            var43,
            -990520,
            -15068147,
            16.0F,
            "detail:buy",
            () -> {
               DonateApp.buying = var3;
               AppsClient.send("don", 2, var1x -> var1x.writeUtf(var3, 16));
            }
         );
      }

      if (coins < var2.price() && !bought(var2)) {
         this.btn("ПОПОЛНИТЬ", var26 + 8.0F, var45, var13, var43, -14936044, -1055018, 15.0F, "detail:topup", () -> DonateApp.openSite(this));
      } else {
         this.btn("НАЗАД", var26 + 8.0F, var45, var13, var43, -14936044, -1055018, 15.0F, "detail:back2", () -> {
            this.detail = null;
            this.refill(0.3F);
         });
      }

      String var47 = var38
         ? "После оплаты откроется чек: отправьте его в Telegram @pipkas15 или репортом на сайте."
         : (
            !"sso".equals(var3) && !"pmc".equals(var3)
               ? (
                  "patch".equals(var3)
                     ? "Нашивка на 30 дней. Ставится на броню в шкафчике."
                     : (
                        "toyota".equals(var3)
                           ? "После покупки машина появится в списке аренды: у арендовщика и у помощника на базе."
                           : "Покупка за FP-коины. FP покупаются на сайте, баланс обновится сам."
                     )
               )
               : "Срок 30 дней, продление прибавляет ещё 30. После покупки откроется форма: название и флаг."
         );
      float var48 = this.H - 44.0F;

      for (String var31 : this.wrap(var47, 11.0F, var13 - var12)) {
         this.textMid(var31, var12, var48, 11.0F, -7371921, 0);
         var48 += 15.0F;
      }
   }

   private static List<String> chipsOf(DonateApp.Offer var0) {
      ArrayList var1 = new ArrayList();
      var1.add(chipOf(var0.id()));
      if (var0.term() || "patch".equals(var0.id())) {
         var1.add("30 ДНЕЙ");
      }

      if (var0.repeatable()) {
         var1.add("МОЖНО НЕСКОЛЬКО");
      }

      if (isOrder(var0.id())) {
         var1.add("ЧЕК ДЛЯ ПОДДЕРЖКИ");
      }

      return var1;
   }

   private List<MaskShopApp.Slide> slides() {
      ArrayList var1 = new ArrayList();
      DonateApp.Offer var2 = offer("xmask");
      List var3 = exclusiveMasks();
      if (var2 != null && !var3.isEmpty()) {
         var1.add(
            new MaskShopApp.Slide(
               "ЭКСКЛЮЗИВ",
               "ЭКСКЛЮЗИВНАЯ МАСКА",
               "Дизайн, с которым не сравнится ни одна маска на сервере. Такая будет только у вас. Перед покупкой её можно осмотреть в 3D.",
               "ОТ " + num(var2.price()) + " FP",
               "ВЫБРАТЬ МАСКУ",
               () -> this.act(var2),
               var3.get((int)(this.time / 2.5) % var3.size()),
               -1657822
            )
         );
      }

      DonateApp.Offer var4 = offer("sso");
      if (var4 != null) {
         var1.add(
            new MaskShopApp.Slide(
               "СТАТУС",
               var4.name() + " · СПЕЦНАЗ",
               var4.perks().isEmpty() ? var4.tag() : String.join(". ", var4.perks().subList(0, Math.min(3, var4.perks().size()))) + ".",
               num(var4.price()) + " FP /МЕС",
               "ПОДРОБНЕЕ",
               () -> this.openOffer(var4),
               var4,
               DonateApp.pictureColor("sso")
            )
         );
      }

      DonateApp.Offer var5 = offer("ovehicle");
      if (var5 != null) {
         var1.add(
            new MaskShopApp.Slide(
               "НА ЗАКАЗ",
               var5.name(),
               "Опишите машину своей мечты: модель, камуфляж, обвесы. После оплаты придёт чек, по нему заказ оформят и сделают.",
               num(var5.price()) + " FP",
               "ЗАКАЗАТЬ",
               () -> this.openOffer(var5),
               var5,
               DonateApp.pictureColor("ovehicle")
            )
         );
      }

      List var6 = CaseSkins.cases();
      if (!var6.isEmpty()) {
         CaseSkins.Case var7 = (CaseSkins.Case)var6.get(this.banner / Math.max(1, 4) % var6.size());
         var1.add(
            new MaskShopApp.Slide(
               "КЕЙС",
               "Кейс «" + var7.gunName() + "»",
               "Скины на оружие и ножи. Шансы видны до открытия, каждую вещь можно осмотреть в 3D, лишнее продаётся другим игрокам.",
               num(priceOf(var7)) + " FP",
               "ОТКРЫТЬ КЕЙС",
               () -> {
                  chosenCase = var7.gunId();
                  this.go(0);
               },
               var7,
               accent(var7)
            )
         );
      }

      return var1;
   }

   private void drawBanner(float var1, float var2, float var3, float var4) {
      List var5 = this.slides();
      if (!var5.isEmpty()) {
         int var6 = Math.floorMod(this.banner, var5.size());
         MaskShopApp.Slide var7 = (MaskShopApp.Slide)var5.get(var6);
         this.fill(var1, var2, var3, var4, -15593716);
         this.outline(var1, var2, var3, var4, 1.0F, -13423838);
         float var8 = var1 + (var3 - var1) * 0.44F;
         this.clip(var1 + 3.0F, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F);
         this.fill(var1 + 3.0F, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F, -15396595);
         float var9 = Math.min(1.0F, this.bannerT * 2.5F);
         this.ground(var8, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F);
         if (var7.visual() instanceof DonateApp.Offer var10) {
            this.offerPicture(var10, var8, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F, 1.02F + 0.02F * (float)Math.sin(this.time * 0.5), 0.0F);
         } else if (var7.visual() instanceof LookFaceMasks.Mask var11) {
            this.picture(
               "mask:" + var11.id(),
               (var8 + var3) / 2.0F + 40.0F,
               (var2 + var4) / 2.0F + (1.0F - var9) * 10.0F,
               (var3 - var8) * 0.5F,
               (var4 - var2) * 0.84F,
               1.0F,
               -1
            );
            if (LookFaceMasks.Rarity.EXCLUSIVE.ordinal() <= var11.rarity().ordinal()) {
               this.glint(var8, var2, var3, var4, 3);
            }
         } else if (var7.visual() instanceof CaseSkins.Case var12) {
            this.caseRender(
               var12, (var8 + var3) / 2.0F + 30.0F, (var2 + var4) / 2.0F + (1.0F - var9) * 10.0F, Math.min((var3 - var8) * 0.62F, (var4 - var2) * 1.05F), -1
            );
         }

         this.gradient(var8, var2 + 3.0F, var8 + 190.0F, var4 - 3.0F, -15396595, 1380621, 1380621, -15396595);
         this.unclip();
         float var23 = var1 + 26.0F;
         float var24 = var8 + 40.0F;
         float var25 = var2 + 26.0F;
         float var30 = this.tw(var7.chip(), 11.0F) + 18.0F;
         this.fill(var23, var25, var23 + var30, var25 + 22.0F, -14015977);
         this.textMid(var7.chip(), var23 + var30 / 2.0F, var25 + 11.0F, 11.0F, -2307672, 1);
         var25 += 36.0F;
         float var14 = 36.0F;

         while (var14 > 18.0F && this.tw(var7.title(), var14) > var24 - var23) {
            var14--;
         }

         this.textMid(var7.title(), var23, var25 + var14 / 2.0F, var14, withAlpha(-1055018, var9), 0);
         var25 += var14 + 12.0F;
         int var15 = 0;

         for (String var17 : this.wrap(var7.text(), 13.0F, var24 - var23 - 20.0F)) {
            if (var15++ >= 3) {
               break;
            }

            this.textMid(var17, var23, var25, 13.0F, -3555928, 0);
            var25 += 18.0F;
         }

         float var31 = var4 - 22.0F;
         float var32 = var31 - 40.0F;
         this.textMid(var7.price(), var23, var32 + 20.0F, 26.0F, -998837, 0);
         float var18 = var23 + this.tw(var7.price(), 26.0F) + 22.0F;
         float var19 = this.tw(var7.action(), 15.0F) + 40.0F;
         this.btn(var7.action(), var18, var32, var18 + var19, var31, -990520, -15068147, 15.0F, "banner:go", var7.run());

         for (int var20 = 0; var20 < var5.size(); var20++) {
            int var21 = var20;
            float var22 = var3 - 26.0F - (var5.size() - var20) * 34;
            this.click(var22 - 2.0F, var4 - 26.0F, var22 + 28.0F, var4 - 10.0F, () -> {
               this.banner = this.banner - Math.floorMod(this.banner, var5.size()) + var21;
               this.bannerT = 0.0F;
            });
            this.fill(var22, var4 - 19.0F, var22 + 26.0F, var4 - 16.0F, var20 == var6 ? -990520 : 1728053247);
         }
      }
   }

   private float row(
      String var1,
      String var2,
      int var3,
      int var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      boolean var10,
      float var11,
      float var12,
      MaskShopApp.Row var13
   ) {
      if (var4 <= 0) {
         return var9;
      } else {
         this.textMid(var1, var7, var9 + 13.0F, 20.0F, -1055018, 0);
         if (!var2.isEmpty()) {
            this.textMid(
               this.fit(var2, 11.0F, var8 - var7 - this.tw(var1, 20.0F) - 120.0F), var7 + this.tw(var1, 20.0F) + 14.0F, var9 + 15.0F, 11.0F, -7371921, 0
            );
         }

         if (var3 >= 0) {
            String var14 = "ВСЕ " + var4 + " ›";
            float var15 = this.tw(var14, 12.0F);
            boolean var16 = var9 + 26.0F > var11 && var9 < var12 && this.click(var8 - var15 - 6.0F, var9, var8, var9 + 26.0F, () -> this.go(var3));
            this.textMid(var14, var8, var9 + 14.0F, 12.0F, var16 ? -1055018 : -2307672, 2);
         }

         var9 += 34.0F;
         float var23 = 12.0F;
         int var24 = Math.max(1, (int)((var8 - var7 + var23) / (var5 + var23)));
         float var25 = (var8 - var7 - var23 * (var24 - 1)) / var24;
         int var17 = var10 ? var4 : Math.min(var4, var24);
         int var18 = (var17 + var24 - 1) / var24;

         for (int var19 = 0; var19 < var17; var19++) {
            float var20 = var7 + var19 % var24 * (var25 + var23);
            float var21 = var9 + var19 / var24 * (var6 + var23);
            if (!(var21 + var6 < var11) && !(var21 > var12)) {
               var13.draw(var19, var20, var21, var20 + var25, var21 + var6);
            }
         }

         return var9 + var18 * (var6 + var23) + 18.0F;
      }
   }

   private void drawHome() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 78.0F;
      float var4 = this.H - 6.0F;
      float var5 = Math.max(0.0F, this.homeH - (var4 - var3));
      this.scrollTo = Math.max(0.0F, Math.min(var5, this.scrollTo));
      this.wheel(var1, var3, var2 + 12.0F, var4, var2x -> this.scrollTo = Math.max(0.0F, Math.min(var5, this.scrollTo - var2x * 120.0F)));
      this.clip(var1 - 4.0F, var3 - 2.0F, var2 + 6.0F, var4);
      float var6 = var3 - this.scroll;
      float var7 = Math.max(210.0F, Math.min(270.0F, (this.H - 64.0F) * 0.38F));
      if (var6 + var7 > var3) {
         this.drawBanner(var1, var6, var2, var6 + var7);
      }

      var6 += var7 + 22.0F;
      var6 = this.homeRows(var1, var2, var6, var3, var4, "", false);
      this.unclip();
      this.homeH = var6 + this.scroll - var3;
      if (var5 > 0.0F) {
         float var8 = var4 - var3;
         float var9 = Math.max(36.0F, var8 * var8 / this.homeH);
         float var10 = var3 + (var8 - var9) * (this.scroll / var5);
         this.fill(var2 + 8.0F, var3, var2 + 11.0F, var4, 872415231);
         this.fill(var2 + 8.0F, var10, var2 + 11.0F, var10 + var9, -4217476);
      }
   }

   private float homeRows(float var1, float var2, float var3, float var4, float var5, String var6, boolean var7) {
      boolean var8 = var6.isEmpty();

      for (int var12 : new int[]{6, 7, 8}) {
         ArrayList var13 = new ArrayList();

         for (DonateApp.Offer var15 : donate(var12)) {
            if (var8 || matches(var6, var15.name(), var15.tag(), String.join(" ", var15.perks()))) {
               var13.add(var15);
            }
         }

         String var30 = var12 == 6
            ? "ЧВК · ССО · БЕЗ ОГРАНИЧЕНИЙ · НАШИВКИ"
            : (var12 == 7 ? "ТЕХНИКА · ОРУЖИЕ · БРОНЯ · ФИГУРКА" : "НЕВЫПАДАЮЩЕЕ ОРУЖИЕ · СВОЯ РАСКРАСКА");
         var3 = this.row(
            SECTION[var12],
            var30,
            var8 ? var12 : -1,
            var13.size(),
            270.0F,
            300.0F,
            var1,
            var2,
            var3,
            var7,
            var4,
            var5,
            (var2x, var3x, var4x, var5x, var6x) -> this.dcard((DonateApp.Offer)var13.get(var2x), var3x, var4x, var5x, var6x)
         );
      }

      ArrayList var19 = new ArrayList();

      for (CaseSkins.Case var22 : CaseSkins.cases()) {
         if (var8 || matches(var6, var22.gunName(), "кейс скин")) {
            var19.add(var22);
         }
      }

      var3 = this.row(
         "КЕЙСЫ СО СКИНАМИ",
         "ШАНСЫ ВИДНЫ ДО ОТКРЫТИЯ · ОСМОТР В 3D",
         var8 ? 0 : -1,
         var19.size(),
         150.0F,
         176.0F,
         var1,
         var2,
         var3,
         var7,
         var4,
         var5,
         (var2x, var3x, var4x, var5x, var6x) -> {
            CaseSkins.Case var7x = (CaseSkins.Case)var19.get(var2x);
            boolean var8x = this.click(var3x, var4x, var5x, var6x, () -> {
               chosenCase = var7x.gunId();
               this.go(0);
            });
            this.mark("home:case:" + var7x.gunId(), var3x, var4x, var5x, var6x);
            float var9 = this.ease(("hcase" + var7x.gunId()).hashCode(), var8x);
            this.glowCell(var3x, var4x, var5x, var6x, accent(var7x), var9 * 0.7F);
            this.clip(var3x + 1.0F, var4x + 1.0F, var5x - 1.0F, var6x - 3.0F);
            this.caseRender(var7x, (var3x + var5x) / 2.0F, var4x + (var6x - var4x) * 0.4F - 4.0F * var9, (var5x - var3x) * (0.84F + 0.07F * var9), -1);
            this.unclip();
            this.textMid(this.fit(var7x.gunName(), 13.0F, var5x - var3x - 12.0F), (var3x + var5x) / 2.0F, var6x - 36.0F, 13.0F, -1055018, 1);
            int var10 = FOUND.getOrDefault(var7x.gunId(), 0);
            this.textMid(
               var10 > 0 ? "НАЙДЕНО: " + var10 : num(priceOf(var7x)) + " FP", (var3x + var5x) / 2.0F, var6x - 16.0F, 12.0F, var10 > 0 ? -8402566 : -998837, 1
            );
         }
      );
      ArrayList var21 = new ArrayList();

      for (KitDonate.Thing var25 : KitDonate.things()) {
         if (gearItem("flpv:" + var25.id()) != null
            && (var8 || matches(var6, wearName(var25), "аксессуар", var25.slot().title, var25.rarity().label, var25.role() == null ? "" : var25.role().title))) {
            var21.add(var25);
         }
      }

      ((List<KitDonate.Thing>)var21).sort(Comparator.comparingInt(var0 -> -var0.rarity().ordinal()));
      var3 = this.row(
         "АКСЕССУАРЫ",
         "ШЛЕМЫ · МАСКИ · РЮКЗАКИ · НАВЕСКА · ЧАСЫ · НАВСЕГДА, ТОЛЬКО ВАШИ",
         var8 ? 11 : -1,
         var21.size(),
         150.0F,
         196.0F,
         var1,
         var2,
         var3,
         var7,
         var4,
         var5,
         (var2x, var3x, var4x, var5x, var6x) -> this.wearCell((KitDonate.Thing)var21.get(var2x), var3x, var4x, var5x, var6x)
      );
      ArrayList var24 = new ArrayList();

      for (LookFaceMasks.Mask var28 : LookFaceMasks.all()) {
         if (var8 ? var28.rarity().ordinal() >= LookFaceMasks.Rarity.EPIC.ordinal() : matches(var6, var28.name(), "маска", var28.rarity().label)) {
            var24.add(var28);
         }
      }

      ((List<LookFaceMasks.Mask>)var24).sort(Comparator.comparingInt(var0 -> -var0.rarity().ordinal()));
      var3 = this.row(
         "МАСКИ",
         "ЭКСКЛЮЗИВНЫЕ И ЭПИЧЕСКИЕ · ОСМОТР В 3D",
         var8 ? 2 : -1,
         var24.size(),
         150.0F,
         196.0F,
         var1,
         var2,
         var3,
         var7,
         var4,
         var5,
         (var2x, var3x, var4x, var5x, var6x) -> {
            LookFaceMasks.Mask var7x = (LookFaceMasks.Mask)var24.get(var2x);
            boolean var8x = OWNED.contains(var7x.id());
            this.thing("home:mask:" + var7x.id(), "mask:" + var7x.id(), var3x, var4x, var5x, var6x, () -> {
               if (var8x) {
                  this.inspectMask(var7x, var7x.rarity().color);
               } else {
                  this.buyingMask = var7x;
               }
            }, 50.0F);
            this.textMid(this.fit(var7x.name(), 14.0F, var5x - var3x - 20.0F), var3x + 10.0F, var6x - 38.0F, 14.0F, -1055018, 0);
            if (var8x) {
               this.textMid("ВАША", var3x + 10.0F, var6x - 17.0F, 12.0F, -8402566, 0);
            } else {
               this.price(var5x - 10.0F, var6x - 18.0F, var7x.coins(), coins >= var7x.coins());
            }
         }
      );
      ArrayList var27 = new ArrayList();

      for (MaskShopApp.Offer var31 : OFFERS) {
         if (gearItem(var31.id()) != null && (var8 || matches(var6, gearName(var31), var31.slot().title))) {
            var27.add(var31);
         }
      }

      return this.row(
         "ВОЕНТОРГ",
         "СНАРЯЖЕНИЕ ВАШЕЙ СТОРОНЫ ЗА $ · ЦВЕТ ВЫБИРАЕТСЯ ПРИ ПОКУПКЕ",
         var8 ? 1 : -1,
         var27.size(),
         190.0F,
         186.0F,
         var1,
         var2,
         var3,
         var7,
         var4,
         var5,
         (var2x, var3x, var4x, var5x, var6x) -> this.gearCell((MaskShopApp.Offer)var27.get(var2x), var3x, var4x, var5x, var6x)
      );
   }

   private static boolean matches(String var0, String... var1) {
      for (String var5 : var1) {
         if (var5 != null && var5.toLowerCase(Locale.ROOT).contains(var0)) {
            return true;
         }
      }

      return false;
   }

   private void drawFind() {
      String var1 = this.find.text.trim().toLowerCase(Locale.ROOT);
      float var2 = 254.0F;
      float var3 = this.W - 18.0F - 14.0F;
      float var4 = 78.0F;
      float var5 = this.H - 6.0F;
      float var6 = Math.max(0.0F, this.homeH - (var5 - var4));
      this.scrollTo = Math.max(0.0F, Math.min(var6, this.scrollTo));
      this.wheel(var2, var4, var3 + 12.0F, var5, var2x -> this.scrollTo = Math.max(0.0F, Math.min(var6, this.scrollTo - var2x * 120.0F)));
      this.clip(var2 - 4.0F, var4 - 2.0F, var3 + 6.0F, var5);
      float var7 = var4 - this.scroll;
      this.textMid("ПОИСК: «" + this.find.text.trim() + "»", var2, var7 + 14.0F, 22.0F, -1055018, 0);
      var7 += 40.0F;
      var7 = this.homeRows(var2, var3, var7, var4, var5, var1, true);
      this.unclip();
      this.homeH = var7 + this.scroll - var4;
      if (var7 == var7) {
         this.empty("НИЧЕГО НЕ НАЙДЕНО", "Попробуйте другое слово: ССО, маска, кейс, шлем, заказ.");
      }
   }

   private void drawCoins() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      this.textMid(SECTION[9], var1, var3 + 14.0F, 22.0F, -1055018, 0);
      this.textMid("ПОКУПКА НА САЙТЕ · ОБМЕН НА ДОЛЛАРЫ", var1 + this.tw(SECTION[9], 22.0F) + 16.0F, var3 + 16.0F, 12.0F, -6056318, 0);
      float var4 = var3 + 48.0F;
      float var5 = Math.min(this.H - 20.0F, var4 + 300.0F);
      float var6 = (var1 + var2) / 2.0F;
      this.fill(var1, var4, var6 - 8.0F, var5, -15265008);
      this.outline(var1, var4, var6 - 8.0F, var5, 1.0F, -13423838);
      this.coin(var1 + 60.0F, var4 + 70.0F, 72.0F);
      this.textMid("НА СЧЕТУ", var1 + 116.0F, var4 + 50.0F, 12.0F, -6056318, 0);
      this.textMid(num(coins) + " FP", var1 + 116.0F, var4 + 80.0F, 32.0F, -998837, 0);
      float var7 = var4 + 136.0F;

      for (String var9 : this.wrap(
         "FP-коины покупаются на сайте магазина. После оплаты вернитесь в игру и нажмите «ОБНОВИТЬ БАЛАНС».", 13.0F, var6 - var1 - 48.0F
      )) {
         this.textMid(var9, var1 + 24.0F, var7, 13.0F, -3555928, 0);
         var7 += 18.0F;
      }

      float var20 = (var6 - 8.0F - var1 - 60.0F) / 2.0F;
      this.btn(
         "КУПИТЬ FP НА САЙТЕ",
         var1 + 24.0F,
         var5 - 64.0F,
         var1 + 24.0F + var20,
         var5 - 22.0F,
         -990520,
         -15068147,
         14.0F,
         "coins:site",
         () -> DonateApp.openSite(this)
      );
      this.btn("ОБНОВИТЬ БАЛАНС", var1 + 36.0F + var20, var5 - 64.0F, var6 - 32.0F, var5 - 22.0F, -14936044, -1055018, 14.0F, "coins:refresh", () -> {
         AppsClient.send("don", 3);
         AppsClient.send("mask", 1);
         this.say("Баланс запрошен у сайта", true);
      });
      this.fill(var6 + 8.0F, var4, var2, var5, -15265008);
      this.outline(var6 + 8.0F, var4, var2, var5, 1.0F, -13423838);
      float var21 = var6 + 32.0F;
      float var10 = var2 - 24.0F;
      this.textMid("ОБМЕН FP НА $", var21, var4 + 36.0F, 20.0F, -1055018, 0);
      this.textMid("1 FP = " + num(BankApp.rate) + " $", var10, var4 + 36.0F, 15.0F, -6056318, 2);
      this.textMid("НА СЧЕТУ: " + num(dollars) + " $", var21, var4 + 66.0F, 13.0F, -3555928, 0);
      int[] var11 = new int[]{100, 500, 1000, 0};
      float var12 = 8.0F;
      float var13 = (var10 - var21 - var12 * 3.0F) / 4.0F;
      float var14 = var4 + 96.0F;
      float var15 = var4 + 134.0F;

      for (int var16 = 0; var16 < var11.length; var16++) {
         int var17 = var11[var16];
         float var18 = var21 + var16 * (var13 + var12);
         boolean var19 = exAmount == var17;
         this.pickBtn(var17 == 0 ? "Всё" : num(var17), var18, var14, var18 + var13, var15, var19, 15.0F, "coins:ex:" + var17, () -> exAmount = var17);
      }

      int var22 = exAmount == 0 ? coins : Math.min(exAmount, coins);
      this.textMid(
         var22 > 0 ? "ВЫ ПОЛУЧИТЕ " + num((int)Math.min(2147483647L, (long)var22 * BankApp.rate)) + " $" : "НА СЧЕТУ НЕТ FP-КОИНОВ",
         var21,
         var15 + 30.0F,
         15.0F,
         var22 > 0 ? -1055018 : -6056318,
         0
      );
      if (var22 > 0) {
         this.btn(
            "ОБМЕНЯТЬ " + num(var22) + " FP",
            var21,
            var5 - 64.0F,
            var10,
            var5 - 22.0F,
            -14936044,
            -1055018,
            15.0F,
            "coins:ex:go",
            () -> AppsClient.send("bank", 3, var1x -> var1x.writeInt(var22))
         );
      } else {
         this.dead("НЕТ FP", var21, var5 - 64.0F, var10, var5 - 22.0F, -6056318, 14.0F);
      }
   }

   private void drawCases() {
      List var1 = CaseSkins.cases();
      CaseSkins.Case var2 = CaseSkins.caseOf(chosenCase);
      CaseSkins.Case var3 = var2 == null ? (CaseSkins.Case)var1.get(0) : var2;
      float var4 = Math.max(290.0F, Math.min(350.0F, this.W * 0.29F));
      float var5 = 254.0F;
      float var6 = this.W - var4 - 24.0F;
      float var7 = 86.0F;
      float var8 = 1.0F - (float)Math.pow(1.0F - this.page, 3.0);
      int var9 = var1.size();
      float var10 = 10.0F;
      float var11 = (var6 - var5 - var10 * (var9 - 1)) / var9;
      float var12 = Math.min(190.0F, var11 * 1.16F);

      for (int var13 = 0; var13 < var9; var13++) {
         CaseSkins.Case var14 = (CaseSkins.Case)var1.get(var13);
         float var15 = Math.max(0.0F, Math.min(1.0F, var8 * 1.6F - var13 * 0.12F));
         float var16 = var5 + var13 * (var11 + var10);
         float var17 = var7 + (1.0F - var15) * 30.0F;
         boolean var18 = var14 == var3;
         boolean var19 = this.click(var16, var17, var16 + var11, var17 + var12, () -> {
            if (!chosenCase.equals(var14.gunId())) {
               chosenCase = var14.gunId();
               this.refill(0.35F);
               uiSound(SoundEvents.ARMOR_EQUIP_IRON, 1.4F, 0.35F);
            }
         });
         this.mark("case:" + var14.gunId(), var16, var17, var16 + var11, var17 + var12);
         float var20 = this.ease(("case" + var14.gunId()).hashCode(), var19 || var18);
         this.glowCell(var16, var17, var16 + var11, var17 + var12, accent(var14), var18 ? 1.0F : var20 * 0.6F);
         this.clip(var16 + 1.0F, var17 + 1.0F, var16 + var11 - 1.0F, var17 + var12 - 3.0F);
         this.caseRender(var14, var16 + var11 / 2.0F, var17 + var12 * 0.42F - 4.0F * var20, var11 * (0.86F + 0.07F * var20), -1);
         this.unclip();
         this.textMid(this.fit(var14.gunName(), 13.0F, var11 - 12.0F), var16 + var11 / 2.0F, var17 + var12 - 38.0F, 13.0F, -1055018, 1);
         int var21 = FOUND.getOrDefault(var14.gunId(), 0);
         this.textMid(
            var21 > 0 ? "НАЙДЕНО: " + var21 : priceOf(var14) + " FP", var16 + var11 / 2.0F, var17 + var12 - 18.0F, 12.0F, var21 > 0 ? -8402566 : -2307672, 1
         );
         if (var18) {
            this.outline(var16, var17, var16 + var11, var17 + var12, 2.0F, -998837);
         }
      }

      float var22 = var7 + var12 + 26.0F;
      this.textMid("ЧТО ВНУТРИ", var5, var22, 16.0F, -1055018, 0);
      this.textMid(
         "ВЕЩЕЙ: " + var3.skins().size() + " · НАЖМИТЕ, ЧТОБЫ ОСМОТРЕТЬ", var5 + this.tw("ЧТО ВНУТРИ", 16.0F) + 14.0F, var22 + 1.0F, 12.0F, -6056318, 0
      );
      ArrayList<CaseSkins.Entry> var23 = new ArrayList<>(var3.skins());
      var23.sort(Comparator.comparingInt(var0 -> -var0.rarity().ordinal()));
      this.grid(var23.size(), 150.0F, 106.0F, 8.0F, var5, var6 - 12.0F, var22 + 18.0F, this.H - 14.0F, (var3x, var4x, var5x, var6x, var7x) -> {
         String var8x = ((CaseSkins.Entry)var23.get(var3x)).key();
         this.thing("in:" + var3.gunId() + var8x, var8x, var4x, var5x, var6x, var7x, () -> {
            LookFaceMasks.Mask var2xx = maskOf(var8x);
            if (var2xx != null) {
               this.inspectMask(var2xx, rarity(var8x).color);
            } else {
               this.inspectSkin(var8x, title(var8x), rarity(var8x).color);
            }
         }, 34.0F);
         this.textMid(this.fit(name(var8x), 12.0F, var6x - var4x - 16.0F), var4x + 10.0F, var7x - 28.0F, 12.0F, -1055018, 0);
         this.textMid(this.fit(what(var8x), 10.0F, var6x - var4x - 16.0F), var4x + 10.0F, var7x - 13.0F, 10.0F, -5858682, 0);
      });
      this.chosenPanel(var3, var4, var8);
   }

   private void chosenPanel(CaseSkins.Case var1, float var2, float var3) {
      float var4 = this.W - var2;
      float var5 = var4 + var2 / 2.0F;
      this.gradient(var4, 64.0F, this.W, this.H, -15001837, -15001837, -15790837, -15790837);
      this.fill(var4, 64.0F, var4 + 1.0F, this.H, -12963544);
      int var6 = accent(var1);
      this.clip(var4 + 1.0F, 64.0F, this.W, this.H);
      this.wedge(var5, 194.0F, var2 * 0.7F, 0.0F, 360.0F, withAlpha(var6, 0.34F), withAlpha(var6, 0.0F));
      this.caseRender(var1, var5, 192.0F + 5.0F * (float)Math.sin(this.time * 1.1), var2 * 0.8F, -1);
      this.unclip();
      float var7 = 312.0F;
      this.textMid(this.fit("КЕЙС «" + var1.gunName() + "»", 22.0F, var2 - 36.0F), var4 + 20.0F, var7, 22.0F, -1055018, 0);
      this.textMid("ВЫПАДЕТ ОДНА ВЕЩЬ", var4 + 20.0F, var7 + 24.0F, 12.0F, -2307672, 0);
      int[] var8 = var1.odds();
      float var9 = var7 + 50.0F;
      float var10 = Math.min(34.0F, (this.H - 150.0F - var9) / 5.0F);
      int var11 = 0;

      for (LookFaceMasks.Rarity var15 : LookFaceMasks.Rarity.values()) {
         int var16 = var8[var15.ordinal()];
         if (var16 > 0) {
            float var17 = var9 + var11++ * var10;
            float var18 = (float)Math.sqrt(var16 / 10000.0F);
            this.fill(var4 + 20.0F, var17, this.W - 20.0F, var17 + var10 - 6.0F, -15265009);
            this.gradient(
               var4 + 20.0F,
               var17,
               var4 + 20.0F + (var2 - 40.0F) * var18 * var3,
               var17 + var10 - 6.0F,
               withAlpha(var15.color, 0.55F),
               withAlpha(var15.color, 0.12F),
               withAlpha(var15.color, 0.12F),
               withAlpha(var15.color, 0.55F)
            );
            this.fill(var4 + 20.0F, var17, var4 + 24.0F, var17 + var10 - 6.0F, var15.color);
            this.textMid(var15.skin(), var4 + 34.0F, var17 + (var10 - 6.0F) / 2.0F, 12.0F, mix(var15.color, -1, 0.45F), 0);
            this.textMid(var1.percent(var15), this.W - 30.0F, var17 + (var10 - 6.0F) / 2.0F, 14.0F, -1055018, 2);
         }
      }

      boolean var19 = FOUND.getOrDefault(var1.gunId(), 0) > 0;
      int var20 = priceOf(var1);
      float var21 = this.H - 112.0F;
      if (var19) {
         this.btn("ОТКРЫТЬ НАЙДЕННЫЙ", var4 + 20.0F, var21, this.W - 20.0F, var21 + 48.0F, -2307672, -15068147, 17.0F, "open", () -> this.startRoll(var1, true));
      } else if (coins < var20) {
         this.dead("НУЖНО " + var20 + " FP", var4 + 20.0F, var21, this.W - 20.0F, var21 + 48.0F, -6056318, 16.0F);
      } else {
         this.btn(
            "ОТКРЫТЬ · " + var20 + " FP",
            var4 + 20.0F,
            var21,
            this.W - 20.0F,
            var21 + 48.0F,
            -2307672,
            -15068147,
            17.0F,
            "open",
            () -> this.startRoll(var1, false)
         );
      }

      boolean var22 = this.click(var4 + 20.0F, this.H - 50.0F, this.W - 20.0F, this.H - 16.0F, () -> fast = !fast);
      float var23 = this.ease(4242, fast);
      float var24 = var4 + 22.0F;
      float var25 = this.H - 33.0F;
      this.panel(var24, var25 - 9.0F, var24 + 38.0F, var25 + 9.0F, mix(-15265009, -4217476, var23), -11911373);
      this.fill(var24 + 3.0F + 18.0F * var23, var25 - 6.0F, var24 + 17.0F + 18.0F * var23, var25 + 6.0F, fast ? -15068147 : -5858682);
      this.textMid("БЕЗ ПРОКРУТКИ", var24 + 50.0F, var25, 13.0F, var22 ? -1055018 : -5858682, 0);
   }

   private boolean fits(String var1) {
      boolean var2 = switch (kind) {
         case 1 -> maskOf(var1) == null && !knife(var1);
         case 2 -> knife(var1);
         case 3 -> maskOf(var1) != null;
         default -> true;
      };
      String var3 = this.search.text.trim().toLowerCase(Locale.ROOT);
      return var2 && (var3.isEmpty() || title(var1).toLowerCase(Locale.ROOT).contains(var3));
   }

   private void drawStore() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      float var4 = var1;

      for (int var5 = 0; var5 < KINDS.length; var5++) {
         int var6 = (var5 + 4) % KINDS.length;
         float var8 = this.tw(KINDS[var6], 13.0F) + 28.0F;
         this.chip(KINDS[var6], var4, var3, var8, kind == var6, () -> {
            kind = var6;
            this.refill(0.2F);
            if (var6 == 4) {
               AppsClient.send("mask", 10);
            }
         });
         if (path() && var6 == 4 && kind != 4) {
            this.lit(var4, var3, var4 + var8, var3 + 32.0F);
         }

         var4 += var8 + 6.0F;
      }

      float var10 = 150.0F;
      float var11 = this.tw(ORDERS[1], 13.0F) + 26.0F;
      this.field(
         this.search,
         var4 + 6.0F,
         var3,
         Math.max(var4 + 100.0F, var2 - var10 - var11 - 20.0F),
         var3 + 32.0F,
         14.0F,
         -1055018,
         -6056318,
         -15265009,
         -13292252,
         -2307672
      );
      this.chip(ORDERS[order], var2 - var10 - var11 - 8.0F, var3, var11, false, () -> order = (order + 1) % ORDERS.length);
      this.btn("ПРОДАТЬ СВОЁ", var2 - var10, var3, var2, var3 + 32.0F, -2307672, -15068147, 13.0F, "store:sell", () -> this.go(3));
      if (kind == 4) {
         this.drawGear(var1, var2, var3);
      } else if (!marketKnown) {
         this.textMid("ЗАГРУЗКА…", (var1 + var2) / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         ArrayList var7 = new ArrayList();

         for (MaskShopApp.Lot var9 : LOTS) {
            if (!var9.mine() && exists(var9.key()) && this.fits(var9.key())) {
               var7.add(var9);
            }
         }

         if (order == 1) {
            var7.sort(Comparator.comparingInt(MaskShopApp.Lot::price));
         }

         if (order == 2) {
            ((List<MaskShopApp.Lot>)var7).sort(Comparator.comparingInt(var0 -> -var0.price()));
         }

         if (order == 3) {
            ((List<MaskShopApp.Lot>)var7).sort(Comparator.comparingInt(var0 -> -rarity(var0.key()).ordinal()));
         }

         if (var7.isEmpty()) {
            this.empty(LOTS.isEmpty() ? "ПОКА НИКТО НИЧЕГО НЕ ПРОДАЁТ" : "НИЧЕГО НЕ НАШЛОСЬ", "Скин, нож или маску можно выставить из раздела «МОИ ВЕЩИ».");
         } else {
            this.grid(var7.size(), 226.0F, 168.0F, 10.0F, var1, var2, var3 + 48.0F, this.H - 14.0F, (var2x, var3x, var4x, var5x, var6x) -> {
               MaskShopApp.Lot var7x = (MaskShopApp.Lot)var7.get(var2x);
               this.thing("lot:" + var7x.id(), var7x.key(), var3x, var4x, var5x, var6x, () -> this.buying = var7x, 54.0F);
               this.textMid(this.fit(title(var7x.key()), 14.0F, var5x - var3x - 20.0F), var3x + 10.0F, var6x - 42.0F, 14.0F, -1055018, 0);
               this.ptextMid(this.pfit("продаёт " + var7x.seller(), 11.0F, (var5x - var3x) * 0.6F), var3x + 10.0F, var6x - 19.0F, 11.0F, -6385282);
               this.price(var5x - 10.0F, var6x - 18.0F, var7x.price(), coins >= var7x.price());
            });
         }
      }
   }

   private static int gearGroupOf(KitSlot var0) {
      return switch (var0) {
         case HEADGEAR -> 1;
         case VEST, SHOULDERS -> 2;
         case VGHILLIE -> 3;
         case GLOVES -> 4;
         case WATCH -> 5;
         case FACE -> 6;
         case PANTS -> 7;
         case NVG -> 8;
         default -> 0;
      };
   }

   private static Item gearItem(String var0) {
      ResourceLocation var1 = ResourceLocation.tryParse(var0);
      Item var2 = var1 == null ? null : (Item)ForgeRegistries.ITEMS.getValue(var1);
      return var2 != null && var2 != Items.AIR ? var2 : null;
   }

   private static String gearName(MaskShopApp.Offer var0) {
      Item var1 = gearItem(var0.id());
      return var1 == null ? var0.id() : var1.getDescription().getString();
   }

   private static List<KitCamo> gearCamos(MaskShopApp.Offer var0) {
      return KitCatalog.camos(KitCatalog.findCounted(ResourceLocation.tryParse(var0.id())), gearSide, gearPmc);
   }

   private static ItemStack gearStack(MaskShopApp.Offer var0, KitCamo var1) {
      Item var2 = gearItem(var0.id());
      if (var2 == null) {
         return ItemStack.EMPTY;
      } else if (var2 instanceof KitArmorItem var5) {
         return var5.create(var1);
      } else if (var2 instanceof KitWearItem var4) {
         return var4.create(var1);
      } else {
         return var2 instanceof KitPartItem var3 ? var3.create(var1) : new ItemStack(var2);
      }
   }

   private static int gearIcon(MaskShopApp.Offer var0, KitCamo var1) {
      return ItemIcons.textureOf("kitshop:" + var0.id() + "|" + (var1 == null ? "" : var1.id), () -> gearStack(var0, var1));
   }

   private static int gearColor(MaskShopApp.Offer var0) {
      return var0.side() == KitFaction.RF ? -2071462 : (var0.side() == KitFaction.NATO ? -9461792 : -2307672);
   }

   private static String gearSideWord(MaskShopApp.Offer var0) {
      return var0.side() == KitFaction.RF ? "РФ" : (var0.side() == KitFaction.NATO ? "НАТО" : "ОБЩЕЕ");
   }

   private void drawGear(float var1, float var2, float var3) {
      if (!gearKnown) {
         this.textMid(AppsClient.outdated("mask") ? "СЕРВЕР НЕ ОБНОВЛЁН" : "ЗАГРУЗКА…", (var1 + var2) / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         float var4 = var3 + 40.0F;
         float var5 = var1;

         for (int var6 = 0; var6 < GEAR_GROUPS.length; var6++) {
            int var7 = var6;
            float var8 = this.tw(GEAR_GROUPS[var6], 13.0F) + 24.0F;
            if (var5 + var8 > var2) {
               break;
            }

            this.chip(GEAR_GROUPS[var6], var5, var4, var8, gearGroup == var6, () -> {
               gearGroup = var7;
               this.refill(0.2F);
            });
            if (path() && var7 == 2 && gearGroup != var7) {
               this.lit(var5, var4, var5 + var8, var4 + 32.0F);
            }

            var5 += var8 + 6.0F;
         }

         String var11 = commonName.isEmpty()
            ? "НА СЧЕТУ: " + num(dollars) + " $"
            : "СВОИ: " + num(dollars) + " $ · " + commonName + ": " + many(commonDollars) + " $";
         if (var5 + this.tw(var11, 13.0F) + 12.0F >= var2) {
            var11 = "НА СЧЕТУ: " + num(dollars) + " $";
         }

         if (var5 + this.tw(var11, 13.0F) + 12.0F < var2) {
            this.textMid(var11, var2, var4 + 16.0F, 13.0F, -3555928, 2);
         }

         String var12 = this.search.text.trim().toLowerCase(Locale.ROOT);
         ArrayList var13 = new ArrayList();

         for (MaskShopApp.Offer var10 : OFFERS) {
            if (gearItem(var10.id()) != null
               && (gearGroup == 0 || gearGroupOf(var10.slot()) == gearGroup)
               && (var12.isEmpty() || gearName(var10).toLowerCase(Locale.ROOT).contains(var12))) {
               var13.add(var10);
            }
         }

         if (order == 1) {
            var13.sort(Comparator.comparingInt(MaskShopApp.Offer::price));
         }

         if (order == 2) {
            ((List<MaskShopApp.Offer>)var13).sort(Comparator.comparingInt(var0 -> -var0.price()));
         }

         if (var13.isEmpty()) {
            this.empty(OFFERS.isEmpty() ? "ДЛЯ ВАШЕЙ СТОРОНЫ ПОКА НИЧЕГО" : "НИЧЕГО НЕ НАШЛОСЬ", "Шлемы, броня, накидки, перчатки, часы и маски вашей стороны.");
         } else {
            this.grid(
               var13.size(),
               200.0F,
               186.0F,
               10.0F,
               var1,
               var2,
               var4 + 48.0F,
               path() ? this.H - 54.0F : this.H - 14.0F,
               (var2x, var3x, var4x, var5x, var6x) -> this.gearCell((MaskShopApp.Offer)var13.get(var2x), var3x, var4x, var5x, var6x)
            );
         }
      }
   }

   private void gearCell(MaskShopApp.Offer var1, float var2, float var3, float var4, float var5) {
      String var6 = "gear:" + var1.id();
      boolean var7 = path() && var1.slot() != KitSlot.VEST;
      boolean var8 = this.click(var2, var3, var4, var5, () -> {
         if (var7) {
            this.say("Сначала задание: купите бронежилет (БРОНЯ)", false);
         } else {
            this.openGear(var1);
         }
      });
      this.mark(var6, var2, var3, var4, var5);
      float var9 = this.ease(var6.hashCode(), var8);
      int var10 = gearColor(var1);
      this.glowCell(var2, var3, var4, var5, var10, var9);
      float var11 = var5 - 54.0F;
      List var12 = gearCamos(var1);
      int var13 = gearIcon(var1, var12.isEmpty() ? null : (KitCamo)var12.get(0));
      float var14 = Math.max(20.0F, Math.min(var4 - var2 - 40.0F, var11 - var3 - 26.0F)) * (1.0F + 0.07F * var9);
      float var15 = (var2 + var4) / 2.0F;
      float var16 = (var3 + 22.0F + var11) / 2.0F - 3.0F * var9;
      if (var13 != 0) {
         this.texId(var13, var15 - var14 / 2.0F, var16 - var14 / 2.0F, var15 + var14 / 2.0F, var16 + var14 / 2.0F, -1);
      }

      this.textMid(this.fit(var1.slot().title, 11.0F, (var4 - var2) * 0.7F), var2 + 10.0F, var3 + 15.0F, 11.0F, mix(var10, -1, 0.2F), 0);
      int var17 = KitClient.stockAll(var1.id());
      if (var17 > 0) {
         this.textMid("×" + var17, var4 - 10.0F, var3 + 14.0F, 12.0F, -8402566, 2);
      }

      this.textMid(this.fit(gearName(var1), 14.0F, var4 - var2 - 20.0F), var2 + 10.0F, var5 - 42.0F, 14.0F, -1055018, 0);
      String var18 = var12.size() > 1 ? "цветов: " + var12.size() : "один цвет";
      this.textMid(this.fit(var18, 11.0F, (var4 - var2) * 0.58F), var2 + 10.0F, var5 - 19.0F, 11.0F, -6385282, 0);
      String var19 = num(var1.price()) + " $";
      this.textMid(var19, var4 - 10.0F, var5 - 18.0F, 17.0F, gearMoney() >= var1.price() ? -1055018 : -3577254, 2);
      if (var7) {
         this.fill(var2, var3, var4, var5, -1341322487);
      } else if (path() && dollars >= var1.price()) {
         this.lit(var2 + 4.0F, var3 + 4.0F, var4 - 4.0F, var5 - 4.0F);
      }
   }

   private static long gearMoney() {
      return payCommon ? Math.min(commonDollars, (long)commonLeft) : dollars;
   }

   private static String many(long var0) {
      return num((int)Math.min(2147483647L, var0));
   }

   private void openGear(MaskShopApp.Offer var1) {
      this.gearBuying = var1;
      List var2 = gearCamos(var1);
      this.gearCamo = var2.isEmpty() ? null : (KitCamo)var2.get(0);
      this.gearQty = 1;
      uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
   }

   private void drawGearBuy() {
      MaskShopApp.Offer var1 = this.gearBuying;
      Runnable var2 = () -> this.gearBuying = null;
      this.popupLayer();
      float var3 = this.ease(("gear" + var1.id()).hashCode(), 1.0F, 9.0F);
      this.fill(0.1F, 0.0F, this.W, this.H, withAlpha(-16054009, 0.8F * var3));
      float var4 = 560.0F;
      float var5 = Math.min(480.0F, this.H - 24.0F);
      float var6 = this.W / 2.0F - var4 / 2.0F;
      float var7 = this.H / 2.0F - var5 / 2.0F + (1.0F - var3) * 26.0F;
      float var8 = var6 + var4;
      float var9 = var7 + var5;
      this.absorb(0.0F, 0.0F, this.W, this.H, var2);
      this.absorb(var6, var7, var8, var9, () -> {});
      int var10 = gearColor(var1);
      this.panel(var6, var7, var8, var9, -15265008, -10793409);
      boolean var11 = !commonName.isEmpty();
      float var12 = var7 + (var11 ? 156 : 196);
      this.glowCell(var6 + 14.0F, var7 + 14.0F, var8 - 14.0F, var12, var10, 0.35F);
      this.clip(var6 + 15.0F, var7 + 15.0F, var8 - 15.0F, var12 - 4.0F);
      this.wedge(this.W / 2.0F, (var7 + var12) / 2.0F, 230.0F, 0.0F, 360.0F, withAlpha(var10, 0.28F), withAlpha(var10, 0.0F));
      int var13 = gearIcon(var1, this.gearCamo);
      float var14 = (var12 - var7 - 36.0F) * (0.9F + 0.1F * var3);
      float var15 = this.W / 2.0F;
      float var16 = (var7 + var12) / 2.0F + 4.0F * (float)Math.sin(this.time * 1.2);
      if (var13 != 0) {
         this.texId(var13, var15 - var14 / 2.0F, var16 - var14 / 2.0F, var15 + var14 / 2.0F, var16 + var14 / 2.0F, -1);
      }

      this.unclip();
      this.textMid("ВОЕНТОРГ · БЕЗ ЛИМИТА", var6 + 28.0F, var7 + 34.0F, 12.0F, mix(var10, -1, 0.25F), 0);
      float var17 = var12 + 24.0F;
      this.textMid(this.fit(gearName(var1), 22.0F, var4 - 40.0F), var6 + 20.0F, var17, 22.0F, -1055018, 0);
      this.textMid(this.fit(var1.slot().title + ", " + gearSideWord(var1), 12.0F, var4 - 40.0F), var6 + 20.0F, var17 + 22.0F, 12.0F, -6056318, 0);
      var17 += 50.0F;
      List<KitCamo> var18 = gearCamos(var1);
      this.textMid("ЦВЕТ", var6 + 20.0F, var17, 13.0F, -3555928, 0);
      if (var18.isEmpty()) {
         this.textMid("ОДИН ВАРИАНТ", var6 + 110.0F, var17, 13.0F, -1055018, 0);
      } else {
         float var19 = var6 + 110.0F;

         for (KitCamo var21 : var18) {
            if (var19 + 30.0F > var8 - 20.0F) {
               break;
            }

            boolean var23 = this.click(var19, var17 - 11.0F, var19 + 30.0F, var17 + 11.0F, () -> {
               this.gearCamo = var21;
               uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.5F, 0.2F);
            });
            this.mark("gear:camo:" + var21.id, var19, var17 - 11.0F, var19 + 30.0F, var17 + 11.0F);
            this.fill(var19, var17 - 11.0F, var19 + 30.0F, var17 + 11.0F, 0xFF000000 | var21.chip);
            if (var21 == this.gearCamo) {
               this.outline(var19 - 3.0F, var17 - 14.0F, var19 + 33.0F, var17 + 14.0F, 2.0F, -998837);
            } else if (var23) {
               this.outline(var19 - 2.0F, var17 - 13.0F, var19 + 32.0F, var17 + 13.0F, 1.0F, -1055018);
            }

            var19 += 38.0F;
         }
      }

      var17 += 24.0F;
      if (this.gearCamo != null) {
         this.textMid(this.gearCamo.title, var6 + 110.0F, var17, 12.0F, -6056318, 0);
      }

      var17 += 28.0F;
      this.textMid("КОЛИЧЕСТВО", var6 + 20.0F, var17, 13.0F, -3555928, 0);
      float var33 = var6 + 150.0F;
      this.btn(
         "-", var33, var17 - 15.0F, var33 + 32.0F, var17 + 15.0F, -14936044, -1055018, 16.0F, "gear:minus", () -> this.gearQty = Math.max(1, this.gearQty - 1)
      );
      this.textMid(String.valueOf(this.gearQty), var33 + 56.0F, var17, 18.0F, -1055018, 1);
      this.btn(
         "+",
         var33 + 80.0F,
         var17 - 15.0F,
         var33 + 112.0F,
         var17 + 15.0F,
         -14936044,
         -1055018,
         16.0F,
         "gear:plus",
         () -> this.gearQty = Math.min(10, this.gearQty + 1)
      );
      ResourceLocation var34 = ResourceLocation.tryParse(var1.id());
      int var35 = var34 == null ? 0 : KitClient.stock(KitStock.key(var34, this.gearCamo));
      this.textMid("В ШКАФЧИКЕ: " + var35 + " ШТ", var8 - 20.0F, var17, 13.0F, var35 > 0 ? -8402566 : -6056318, 2);
      long var22 = (long)var1.price() * this.gearQty;
      if (var11) {
         var17 += 38.0F;
         this.textMid("ПЛАТИТ", var6 + 20.0F, var17, 13.0F, -3555928, 0);
         String var24 = "СВОИ · " + num(dollars) + " $";
         String var25 = commonName + " · " + many(commonDollars) + " $";
         float var26 = this.tw(var24, 13.0F) + 24.0F;
         float var27 = Math.min(this.tw(var25, 13.0F) + 24.0F, var8 - 20.0F - var6 - 110.0F - var26 - 8.0F);
         this.chip(var24, var6 + 110.0F, var17 - 16.0F, var26, !payCommon, () -> payCommon = false);
         this.chip(this.fit(var25, 13.0F, var27 - 12.0F), var6 + 110.0F + var26 + 8.0F, var17 - 16.0F, var27, payCommon, () -> payCommon = true);
      }

      boolean var36 = gearMoney() >= var22;
      var17 += var11 ? 36.0F : 34.0F;
      this.textMid("ИТОГО", var6 + 20.0F, var17, 13.0F, -3555928, 0);
      this.textMid(
         payCommon && commonLeft != Integer.MAX_VALUE
            ? "ЛИМИТ НА СЕГОДНЯ: ЕЩЁ " + num(commonLeft) + " $"
            : (payCommon ? "ИЗ КАЗНЫ" : (var11 ? "СО СВОЕГО СЧЁТА" : "НА СЧЕТУ: " + num(dollars) + " $")),
         var6 + 150.0F,
         var17,
         12.0F,
         -6056318,
         0
      );
      this.textMid(num((int)Math.min(2147483647L, var22)) + " $", var8 - 20.0F, var17, 19.0F, var36 ? -1055018 : -3577254, 2);
      this.paragraph(
         "Вещь ложится в шкафчик раздевалки: одна купленная = одно надевание. Снятая в шкафчике возвращается туда же, её видно в количестве.",
         var6 + 20.0F,
         var17 + 22.0F,
         12.0F,
         var4 - 40.0F,
         -6385282,
         2
      );
      this.btn("ОТМЕНА", var6 + 20.0F, var9 - 60.0F, var6 + 180.0F, var9 - 18.0F, -14936044, -1055018, 15.0F, "gear:no", var2);
      if (!var36) {
         this.dead(
            payCommon && commonDollars >= var22 ? "ЛИМИТ НА СЕГОДНЯ" : (payCommon ? "НЕ ХВАТАЕТ В КАЗНЕ" : "НЕ ХВАТАЕТ $"),
            var6 + 192.0F,
            var9 - 60.0F,
            var8 - 20.0F,
            var9 - 18.0F,
            -2070182,
            15.0F
         );
      } else {
         String var37 = var1.id();
         String var38 = this.gearCamo == null ? "" : this.gearCamo.id;
         int var39 = this.gearQty;
         boolean var28 = payCommon;
         this.btn("КУПИТЬ · " + num((int)var22) + " $", var6 + 192.0F, var9 - 60.0F, var8 - 20.0F, var9 - 18.0F, -2307672, -15068147, 16.0F, "gear:ok", () -> {
            AppsClient.send("mask", 11, var4xx -> {
               var4xx.writeUtf(var37, 80);
               var4xx.writeUtf(var38, 32);
               var4xx.writeVarInt(var39);
               var4xx.writeBoolean(var28);
            });
            var2.run();
         });
         if (path()) {
            this.lit(var6 + 192.0F, var9 - 60.0F, var8 - 20.0F, var9 - 18.0F);
         }
      }

      this.baseLayer();
   }

   private void empty(String var1, String var2) {
      float var3 = (this.W + 232.0F) / 2.0F;
      this.icon("bag", var3, this.H / 2.0F - 40.0F, 52.0F, -11911373);
      this.textMid(var1, var3, this.H / 2.0F + 16.0F, 18.0F, -1055018, 1);
      this.textMid(var2, var3, this.H / 2.0F + 44.0F, 13.0F, -6056318, 1);
   }

   private static String wearName(KitDonate.Thing var0) {
      Item var1 = gearItem("flpv:" + var0.id());
      return var1 == null ? var0.id() : var1.getDescription().getString();
   }

   private static int wearIcon(KitDonate.Thing var0) {
      return ItemIcons.textureOf("kitshop:" + var0.id(), () -> new ItemStack(gearItem("flpv:" + var0.id())));
   }

   private static int wearIcon(KitDonate.Thing var0, KitCamo var1) {
      return var1 != null && KitDonate.colours(var0).contains(var1) ? ItemIcons.textureOf("kitshop:" + var0.id() + "|" + var1.id, () -> {
         ItemStack var2 = new ItemStack(gearItem("flpv:" + var0.id()));
         KitData.setCamo(var2, var1);
         return var2;
      }) : wearIcon(var0);
   }

   private void drawWear() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      float var4 = var1;

      for (int var5 = 0; var5 < WEAR_GROUPS.length; var5++) {
         int groupIdx = var5;
         float var7 = this.tw(WEAR_GROUPS[var5], 13.0F) + 24.0F;
         if (var4 + var7 > var2) {
            var4 = var1;
            var3 += 34.0F;
         }

         this.chip(WEAR_GROUPS[var5], var4, var3, var7, wearGroup == var5, () -> {
            wearGroup = groupIdx;
            this.refill(0.2F);
         });
         var4 += var7 + 6.0F;
      }

      var3 += 34.0F;
      var4 = var1;

      for (int var11 = -1; var11 < KitDonate.Role.values().length; var11++) {
         KitDonate.Role var6 = var11 < 0 ? null : KitDonate.Role.values()[var11];
         String var14 = var6 == null ? "ВСЕ КЛАССЫ" : var6.label;
         float var8 = this.tw(var14, 13.0F) + 24.0F;
         if (var4 + var8 > var2) {
            var4 = var1;
            var3 += 34.0F;
         }

         this.chip(var14, var4, var3, var8, wearRole == var6, () -> {
            wearRole = var6;
            this.refill(0.2F);
         });
         var4 += var8 + 6.0F;
      }

      this.textMid(
         this.fit(
            "ПОКУПКА ЛИЧНАЯ И НАВСЕГДА: НАДЕВАЕТ ТОЛЬКО ВЛАДЕЛЕЦ. ПРИ СМЕРТИ ВЕЩЬ ВЫПАДАЕТ (РЮКЗАК ОСТАЁТСЯ), НОВУЮ БЕСПЛАТНО ДАСТ ШКАФЧИК.",
            12.0F,
            var2 - var1
         ),
         var1,
         var3 + 48.0F,
         12.0F,
         -3555928,
         0
      );
      ArrayList var12 = new ArrayList();

      for (KitDonate.Thing var15 : KitDonate.things()) {
         if (gearItem("flpv:" + var15.id()) != null
            && (wearGroup <= 0 || WEAR_SLOTS.get(wearGroup).contains(var15.slot()))
            && (wearRole == null || var15.role() == wearRole)) {
            var12.add(var15);
         }
      }

      if (var12.isEmpty()) {
         this.textMid("В ЭТОМ РАЗДЕЛЕ ДЛЯ ЭТОГО КЛАССА НИЧЕГО НЕТ", (var1 + var2) / 2.0F, var3 + 130.0F, 15.0F, -6056318, 1);
      }

      this.grid(
         var12.size(),
         168.0F,
         206.0F,
         10.0F,
         var1,
         var2,
         var3 + 66.0F,
         this.H - 14.0F,
         (var2x, var3x, var4x, var5x, var6x) -> this.wearCell((KitDonate.Thing)var12.get(var2x), var3x, var4x, var5x, var6x)
      );
   }

   private void wearCell(KitDonate.Thing var1, float var2, float var3, float var4, float var5) {
      String var6 = "wear:" + var1.id();
      boolean var7 = KitClient.owns(var1.id());
      int var8 = KitClient.donatePrice(var1.id());
      boolean var9 = !var7 && var8 > 0 ? this.click(var2, var3, var4, var5, () -> {
         this.wearBuying = var1;
         this.wearColour = null;
         uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
      }) : this.over(var2, var3, var4, var5);
      this.mark(var6, var2, var3, var4, var5);
      float var10 = this.ease(var6.hashCode(), var9);
      int var11 = var1.rarity().color;
      this.glowCell(var2, var3, var4, var5, var11, var10);
      float var12 = var5 - 50.0F;
      float var13 = Math.max(20.0F, Math.min(var4 - var2 - 36.0F, var12 - var3 - 26.0F)) * (1.0F + 0.07F * var10);
      float var14 = (var2 + var4) / 2.0F;
      float var15 = (var3 + 20.0F + var12) / 2.0F - 3.0F * var10;
      int var16 = wearIcon(var1);
      this.clip(var2 + 1.0F, var3 + 1.0F, var4 - 1.0F, var5 - 3.0F);
      if (var16 != 0) {
         this.texId(var16, var14 - var13 / 2.0F, var15 - var13 / 2.0F, var14 + var13 / 2.0F, var15 + var13 / 2.0F, -1);
      }

      if (var1.rarity() == KitDonate.Rarity.EXCLUSIVE) {
         this.glint(var2, var3, var4, var5, var6.hashCode() & 7);
      }

      this.unclip();
      this.textMid(this.fit(var1.rarity().label, 10.0F, (var4 - var2) * 0.8F), var2 + 10.0F, var3 + 14.0F, 10.0F, mix(var11, -1, 0.2F), 0);
      if (var1.role() != null) {
         this.textMid(this.fit(var1.role().label, 10.0F, var4 - var2 - 20.0F), var2 + 10.0F, var3 + 28.0F, 10.0F, -3555928, 0);
      }

      String var17 = var1.sideLabel();
      if (var17 != null) {
         this.textMid(var1.side() == KitFaction.RF ? "РФ" : "НАТО", var4 - 10.0F, var3 + 28.0F, 10.0F, var1.side() == KitFaction.RF ? -2071462 : -9461792, 2);
      }

      this.textMid(this.fit(wearName(var1), 14.0F, var4 - var2 - 20.0F), var2 + 10.0F, var5 - 38.0F, 14.0F, -1055018, 0);
      if (var7) {
         this.icon("check", var2 + 17.0F, var5 - 17.0F, 13.0F, -8402566);
         this.textMid("В ШКАФЧИКЕ", var2 + 30.0F, var5 - 17.0F, 12.0F, -8402566, 0);
      } else if (var8 > 0) {
         this.price(var4 - 10.0F, var5 - 18.0F, var8, KitClient.coins() >= var8);
      } else {
         this.textMid("НЕ ПРОДАЁТСЯ", var2 + 10.0F, var5 - 17.0F, 12.0F, -6056318, 0);
      }
   }

   private void drawWearBuy() {
      KitDonate.Thing var1 = this.wearBuying;
      Runnable var2 = () -> this.wearBuying = null;
      this.popupLayer();
      float var3 = this.ease(("wear" + var1.id()).hashCode(), 1.0F, 9.0F);
      this.fill(0.1F, 0.0F, this.W, this.H, withAlpha(-16054009, 0.8F * var3));
      float var4 = 560.0F;
      float var5 = 382.0F;
      float var6 = this.W / 2.0F - var4 / 2.0F;
      float var7 = this.H / 2.0F - var5 / 2.0F + (1.0F - var3) * 26.0F;
      float var8 = var6 + var4;
      float var9 = var7 + var5;
      this.absorb(0.0F, 0.0F, this.W, this.H, var2);
      this.absorb(var6, var7, var8, var9, () -> {});
      int var10 = var1.rarity().color;
      int var11 = KitClient.donatePrice(var1.id());
      this.panel(var6, var7, var8, var9, -15265008, -10793409);
      this.glowCell(var6 + 14.0F, var7 + 14.0F, var8 - 14.0F, var7 + 214.0F, var10, 0.35F);
      this.clip(var6 + 15.0F, var7 + 15.0F, var8 - 15.0F, var7 + 210.0F);
      this.wedge(this.W / 2.0F, var7 + 114.0F, 230.0F, 0.0F, 360.0F, withAlpha(var10, 0.28F), withAlpha(var10, 0.0F));
      int var12 = wearIcon(var1, this.wearColour);
      float var13 = 176.0F * (0.9F + 0.1F * var3);
      float var14 = var7 + 114.0F + 4.0F * (float)Math.sin(this.time * 1.2);
      if (var12 != 0) {
         this.texId(var12, this.W / 2.0F - var13 / 2.0F, var14 - var13 / 2.0F, this.W / 2.0F + var13 / 2.0F, var14 + var13 / 2.0F, -1);
      }

      if (var1.rarity() == KitDonate.Rarity.EXCLUSIVE) {
         this.glint(var6, var7 + 14.0F, var8, var7 + 214.0F, 0);
      }

      this.unclip();
      this.textMid(var1.rarity().label, var6 + 28.0F, var7 + 34.0F, 12.0F, mix(var10, -1, 0.25F), 0);
      List<KitCamo> var15 = KitDonate.colours(var1);
      if (!var15.isEmpty()) {
         KitCamo var16 = this.wearColour == null ? (KitCamo)var15.get(0) : this.wearColour;
         this.textMid("РАСЦВЕТКИ, ВСЕ В ОДНОЙ ПОКУПКЕ: " + var16.title, var6 + 28.0F, var7 + 172.0F, 12.0F, -3555928, 0);
         float var17 = var6 + 28.0F;

         for (KitCamo var19 : var15) {
            if (var19 == var16) {
               this.fill(var17 - 2.0F, var7 + 182.0F, var17 + 32.0F, var7 + 206.0F, -2307672);
            }

            this.fill(var17, var7 + 184.0F, var17 + 30.0F, var7 + 204.0F, 0xFF000000 | var19.chip);
            String var20 = "wear:colour:" + var19.id;
            this.click(var17, var7 + 184.0F, var17 + 30.0F, var7 + 204.0F, () -> this.wearColour = var19);
            this.mark(var20, var17, var7 + 184.0F, var17 + 30.0F, var7 + 204.0F);
            var17 += 38.0F;
         }
      }

      if (var1.role() != null) {
         this.textMid("КЛАСС: " + var1.role().label, var6 + 28.0F, var7 + 52.0F, 12.0F, -3555928, 0);
      }

      if (var1.sideLabel() != null) {
         this.textMid(var1.sideLabel(), var8 - 28.0F, var7 + 34.0F, 12.0F, var1.side() == KitFaction.RF ? -2071462 : -9461792, 2);
      }

      this.textMid(this.fit(wearName(var1), 22.0F, var4 - 40.0F), var6 + 20.0F, var7 + 240.0F, 22.0F, -1055018, 0);
      this.paragraph(
         (KitDonate.note(var1) != null ? KitDonate.note(var1) + ". " : "")
            + (var1.slot() == KitSlot.NVG ? "Видит так же, как обычный ПНВ: отличается только видом. " : "")
            + "Покупается один раз, навсегда и лично для вас: надеть вещь может только владелец. "
            + (
               var1.slot() == KitSlot.BACKPACK
                  ? "При смерти рюкзак остаётся на вас. Надевается в шкафчике"
                  : "При смерти она выпадает, новую бесплатно даст шкафчик"
            )
            + " (СНАРЯЖЕНИЕ, «За FP коины»).",
         var6 + 20.0F,
         var7 + 268.0F,
         13.0F,
         var4 - 40.0F,
         -3555928,
         3
      );
      this.btn("ОТМЕНА", var6 + 20.0F, var9 - 56.0F, var6 + 180.0F, var9 - 16.0F, -14936044, -1055018, 15.0F, "wear:no", var2);
      if (KitClient.coins() < var11) {
         this.dead("НУЖНО " + num(var11) + " FP", var6 + 192.0F, var9 - 56.0F, var8 - 20.0F, var9 - 16.0F, -2070182, 15.0F);
      } else {
         this.btn("КУПИТЬ · " + num(var11) + " FP", var6 + 192.0F, var9 - 56.0F, var8 - 20.0F, var9 - 16.0F, -2307672, -15068147, 16.0F, "wear:ok", () -> {
            AppsClient.send("mask", 21, var1xx -> var1xx.writeUtf(var1.id(), 64));
            var2.run();
         });
      }

      this.baseLayer();
   }

   private void drawMasks() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      float var4 = var1;

      for (int var5 = -1; var5 < LookFaceMasks.Rarity.LEGENDARY.ordinal(); var5++) {
         int var6 = var5;
         String var7 = var5 < 0 ? "ВСЕ" : LookFaceMasks.Rarity.values()[var5].label;
         float var8 = this.tw(var7, 13.0F) + 28.0F;
         this.chip(var7, var4, var3, var8, quality == var5, () -> {
            quality = var6;
            this.refill(0.2F);
         });
         var4 += var8 + 6.0F;
      }

      this.textMid("ВАШИХ: " + OWNED.size() + " ИЗ " + LookFaceMasks.all().size(), var2, var3 + 16.0F, 13.0F, -3555928, 2);
      ArrayList var9 = new ArrayList();

      for (LookFaceMasks.Mask var11 : LookFaceMasks.all()) {
         if (quality < 0 || var11.rarity().ordinal() == quality) {
            var9.add(var11);
         }
      }

      this.grid(var9.size(), 168.0F, 214.0F, 10.0F, var1, var2, var3 + 48.0F, this.H - 14.0F, (var2x, var3x, var4x, var5x, var6x) -> {
         LookFaceMasks.Mask var7x = (LookFaceMasks.Mask)var9.get(var2x);
         boolean var8x = OWNED.contains(var7x.id());
         this.thing("mask:" + var7x.id(), "mask:" + var7x.id(), var3x, var4x, var5x, var6x, var8x ? null : () -> this.buyingMask = var7x, 50.0F);
         this.textMid(this.fit(var7x.name(), 14.0F, var5x - var3x - 20.0F), var3x + 10.0F, var6x - 38.0F, 14.0F, -1055018, 0);
         if (var8x) {
            this.icon("check", var3x + 17.0F, var6x - 17.0F, 13.0F, -8402566);
            this.textMid("ВАША", var3x + 30.0F, var6x - 17.0F, 12.0F, -8402566, 0);
         } else {
            this.price(var5x - 10.0F, var6x - 18.0F, var7x.coins(), coins >= var7x.coins());
         }
      });
   }

   private static boolean worn(String var0) {
      for (GunSkinClient.Skin var2 : GunSkinClient.skins) {
         if (var2.id().equals(var0)) {
            return var2.equipped();
         }
      }

      return false;
   }

   private void drawThings() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      ArrayList<MaskShopApp.Mine> var4 = new ArrayList<>();

      for (MaskShopApp.Mine var6 : MINE) {
         if (exists(var6.key())) {
            var4.add(var6);
         }
      }

      for (String var8 : OWNED) {
         if (LookFaceMasks.byId(var8) != null) {
            var4.add(new MaskShopApp.Mine("", "mask:" + var8));
         }
      }

      var4.sort(Comparator.comparingInt(var0 -> -rarity(var0.key()).ordinal()));
      this.textMid("МОИ ВЕЩИ", var1, var3 + 16.0F, 20.0F, -1055018, 0);
      this.textMid("НАЖМИТЕ НА ВЕЩЬ: НАДЕТЬ ИЛИ ПРОДАТЬ", var2, var3 + 16.0F, 13.0F, -6056318, 2);
      if (var4.isEmpty()) {
         this.empty("ЗДЕСЬ ПОКА ПУСТО", "Откройте кейс, купите вещь в Военторге или заберите награду батлпасса.");
      } else {
         this.grid(var4.size(), 206.0F, 156.0F, 10.0F, var1, var2, var3 + 48.0F, this.H - 14.0F, (var2x, var3x, var4x, var5, var6x) -> {
            MaskShopApp.Mine var7 = (MaskShopApp.Mine)var4.get(var2x);
            this.thing("mine:" + var7.id() + var7.key(), var7.key(), var3x, var4x, var5, var6x, () -> {
               this.looking = var7;
               this.pricing = false;
            }, 46.0F);
            this.textMid(this.fit(name(var7.key()), 14.0F, var5 - var3x - 20.0F), var3x + 10.0F, var6x - 36.0F, 14.0F, -1055018, 0);
            this.textMid(this.fit(what(var7.key()), 11.0F, var5 - var3x - 80.0F), var3x + 10.0F, var6x - 17.0F, 11.0F, -5858682, 0);
            if (!var7.id().isEmpty() && worn(var7.id())) {
               this.textMid("НАДЕТ", var5 - 10.0F, var6x - 17.0F, 11.0F, -8402566, 2);
            }
         });
      }
   }

   private void drawSales() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 82.0F;
      ArrayList<MaskShopApp.Lot> var4 = new ArrayList<>();

      for (MaskShopApp.Lot var6 : LOTS) {
         if (var6.mine() && exists(var6.key())) {
            var4.add(var6);
         }
      }

      this.textMid("МОИ ЛОТЫ", var1, var3 + 16.0F, 20.0F, -1055018, 0);
      this.textMid("КОМИССИЯ " + feePercent + " % · FP ПРИДУТ, ДАЖЕ ЕСЛИ ВЫ НЕ В СЕТИ", var2, var3 + 16.0F, 13.0F, -6056318, 2);
      if (var4.isEmpty()) {
         this.empty("НА ПРОДАЖЕ НИЧЕГО НЕТ", "Выставьте вещь из раздела «МОИ ВЕЩИ».");
      } else {
         this.grid(
            var4.size(),
            236.0F,
            196.0F,
            10.0F,
            var1,
            var2,
            var3 + 48.0F,
            this.H - 14.0F,
            (var2x, var3x, var4x, var5, var6x) -> {
               MaskShopApp.Lot var7 = (MaskShopApp.Lot)var4.get(var2x);
               this.thing("my:" + var7.id(), var7.key(), var3x, var4x, var5, var6x, null, 80.0F);
               this.textMid(this.fit(title(var7.key()), 14.0F, var5 - var3x - 20.0F), var3x + 10.0F, var6x - 66.0F, 14.0F, -1055018, 0);
               this.price(var5 - 10.0F, var6x - 26.0F, var7.price(), true);
               this.btn(
                  "СНЯТЬ",
                  var3x + 10.0F,
                  var6x - 44.0F,
                  var3x + 104.0F,
                  var6x - 11.0F,
                  -14936044,
                  -1055018,
                  13.0F,
                  "unlist:" + var7.id(),
                  () -> AppsClient.send("mask", 6, var1xx -> var1xx.writeUtf(var7.id(), 16))
               );
            }
         );
      }
   }

   private static String refOf(MaskShopApp.Mine var0) {
      return var0.id().isEmpty() ? var0.key() : var0.id();
   }

   private void updateUpgrade(float var1) {
      if (upState != 0 && (upState != 3 || tab == 10)) {
         this.upTime += var1;
         if (upState == 1) {
            this.upAngle += var1 * 620.0F;
            if (upAnswer && this.upTime > 0.35F) {
               upAnswer = false;
               upState = 2;
               this.upTime = 0.0F;
               this.upFrom = this.upAngle;
               float var5 = upRoll * 360.0F / 10000.0F + 0.018F;
               float var9 = ((var5 - this.upFrom) % 360.0F + 360.0F) % 360.0F;
               this.upTo = this.upFrom + var9 + (fast ? 360.0F : 1800.0F);
            } else if (this.upTime > 12.0F) {
               upState = 0;
            }
         } else if (upState == 2) {
            float var6 = fast ? 1.1F : 5.2F;
            float var10 = Math.min(1.0F, this.upTime / var6);
            this.upAngle = this.upFrom + (this.upTo - this.upFrom) * (1.0F - (float)Math.pow(1.0F - var10, 3.4));
            if (var10 >= 1.0F) {
               upState = 3;
               this.upDoneAt = (float)this.time;
               STAKE.clear();
               if (upWon) {
                  uiSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.7F);
                  uiSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.0F);
               } else {
                  uiSound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 0.8F);
                  uiSound(SoundEvents.ITEM_BREAK, 0.7F, 0.5F);
               }
            }
         }

         int var7 = (int)(this.upAngle / 15.0F);
         if (var7 != this.upTick && upState != 3) {
            uiSound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F, 0.22F);
         }

         this.upTick = var7;
      } else {
         if (upState == 3) {
            upState = 0;
         }

         this.upMine = new ArrayList<>();

         for (MaskShopApp.Mine var3 : MINE) {
            if (CaseSkins.worth(var3.key()) > 0) {
               this.upMine.add(var3);
            }
         }

         for (String var8 : OWNED) {
            if (CaseSkins.worth("mask:" + var8) > 0) {
               this.upMine.add(new MaskShopApp.Mine("", "mask:" + var8));
            }
         }

         this.upMine.sort(Comparator.comparingInt(var0 -> -CaseSkins.worth(var0.key())));
         STAKE.removeIf(var1x -> this.upMine.stream().noneMatch(var1xx -> refOf(var1xx).equals(var1x)));
         if (upTarget != null && upTarget.startsWith("mask:") && OWNED.contains(upTarget.substring("mask:".length()))) {
            upTarget = null;
         }
      }
   }

   private int stakeWorth() {
      int var1 = 0;

      for (MaskShopApp.Mine var3 : this.upMine) {
         if (STAKE.contains(refOf(var3))) {
            var1 += CaseSkins.worth(var3.key());
         }
      }

      return var1;
   }

   private List<String> upTargets(int var1) {
      ArrayList var2 = new ArrayList();

      for (CaseSkins.Entry var4 : CaseSkins.all()) {
         var2.add(var4.key());
      }

      for (LookFaceMasks.Mask var7 : LookFaceMasks.all()) {
         if (!OWNED.contains(var7.id())) {
            var2.add("mask:" + var7.id());
         }
      }

      ((List<String>)var2).removeIf(var1x -> CaseSkins.worth(var1x) <= 0 || var1 > 0 && CaseSkins.upgradeChance(var1, CaseSkins.worth(var1x)) <= 0);
      Comparator<String> var6 = Comparator.comparingInt(CaseSkins::worth);
      ((List<String>)var2).sort(this.upOrder == 0 ? var6.reversed() : var6);
      return var2;
   }

   private void pickTimes(int var1, double var2) {
      String var4 = null;

      for (String var6 : this.upTargets(var1)) {
         if (var4 == null || Math.abs(CaseSkins.worth(var6) - var1 * var2) < Math.abs(CaseSkins.worth(var4) - var1 * var2)) {
            var4 = var6;
         }
      }

      if (var4 != null) {
         upTarget = var4;
         uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.25F);
      }
   }

   private static String percent(int var0) {
      return String.format(Locale.US, var0 < 1000 ? "%.2f" : "%.1f", var0 / 100.0) + " %";
   }

   private void drawUpgrade() {
      float var1 = 254.0F;
      float var2 = this.W - 18.0F - 14.0F;
      float var3 = 78.0F;
      float var4 = Math.max(290.0F, Math.min(390.0F, this.H * 0.47F));
      float var5 = (var1 + var2) / 2.0F;
      boolean var6 = upState == 1 || upState == 2;
      boolean var7 = upState == 3;
      int var8 = this.stakeWorth();
      int var9 = CaseSkins.worth(upTarget);
      if (!var6 && !var7 && upTarget != null && var8 > 0 && CaseSkins.upgradeChance(var8, var9) <= 0) {
         upTarget = null;
      }

      int var10 = (!var6 || upState != 2) && !var7 ? CaseSkins.upgradeChance(var8, var9) : upChance;
      String var11 = !var7 && upState != 2 ? upTarget : upKey;
      float var12 = Math.min(var4 * 0.36F, (var2 - var1) * 0.17F);
      float var13 = (var2 - var1) / 2.0F - var12 - 34.0F;
      this.fill(var1, var3, var2, var3 + var4, -15462130);
      this.outline(var1, var3, var2, var3 + var4, 1.0F, -13423838);
      int var14 = var7 ? (upWon ? -8402566 : -3585990) : (var11 != null ? rarity(var11).color : -4217476);
      this.clip(var1 + 1.0F, var3 + 1.0F, var2 - 1.0F, var3 + var4 - 1.0F);
      this.wedge(
         var5, var3 + var4 * 0.45F, var12 * 2.3F, 0.0F, 360.0F, withAlpha(var14, 0.22F + 0.05F * (float)Math.sin(this.time * 2.0)), withAlpha(var14, 0.0F)
      );
      this.unclip();
      this.textMid("ВАША СТАВКА", var1 + 18.0F, var3 + 22.0F, 14.0F, -990520, 0);
      this.textMid(STAKE.size() + " / 6", var1 + var13 - 4.0F, var3 + 22.0F, 13.0F, -6056318, 2);
      List<MaskShopApp.Mine> var15 = !var6 && !var7 ? new ArrayList<>() : this.upStaked;
      if (!var6 && !var7) {
         for (String var17 : STAKE) {
            for (MaskShopApp.Mine var19 : this.upMine) {
               if (refOf(var19).equals(var17)) {
                  var15.add(var19);
               }
            }
         }
      }

      float var49 = var1 + 16.0F;
      float var50 = var3 + 40.0F;
      float var51 = var1 + var13 - 4.0F;
      float var52 = var3 + var4 - 52.0F;
      if (var15.isEmpty()) {
         this.panel(var49, var50, var51, var52, -15725301, -14015716);
         this.pixelArt(PLUS, (var49 + var51) / 2.0F - 12.0F, (var50 + var52) / 2.0F - 34.0F, 3.0F, -9543088);

         for (String var21 : this.wrap("Выберите свои вещи внизу", 13.0F, var51 - var49 - 24.0F)) {
            this.textMid(var21, (var49 + var51) / 2.0F, (var50 + var52) / 2.0F + 14.0F, 13.0F, -6056318, 1);
         }
      } else {
         int var53 = var15.size() == 1 ? 1 : (var15.size() <= 4 ? 2 : 3);
         int var55 = (var15.size() + var53 - 1) / var53;
         float var22 = (var51 - var49 - 6 * (var53 - 1)) / var53;
         float var23 = (var52 - var50 - 6 * (var55 - 1)) / var55;

         for (int var24 = 0; var24 < var15.size(); var24++) {
            MaskShopApp.Mine var25 = (MaskShopApp.Mine)var15.get(var24);
            float var26 = var49 + var24 % var53 * (var22 + 6.0F);
            float var27 = var50 + var24 / var53 * (var23 + 6.0F);
            this.upCell(
               "ups:" + var24, var25.key(), var26, var27, var26 + var22, var27 + var23, false, !var6 && !var7 ? () -> STAKE.remove(refOf(var25)) : null
            );
            if (var7 && !upWon) {
               this.fill(var26, var27, var26 + var22, var27 + var23, -1727002616);
            }
         }
      }

      this.textMid("ЦЕННОСТЬ", var1 + 18.0F, var3 + var4 - 26.0F, 12.0F, -6056318, 0);
      int var54 = 0;

      for (MaskShopApp.Mine var58 : var15) {
         var54 += CaseSkins.worth(var58.key());
      }

      if (var54 > 0) {
         this.price(var1 + var13 - 4.0F, var3 + var4 - 26.0F, var54, true);
      }

      float var57 = var2 - var13 + 4.0F;
      this.textMid("ЦЕЛЬ", var57, var3 + 22.0F, 14.0F, -990520, 0);
      if (var11 != null && var54 > 0) {
         this.textMid("×" + String.format(Locale.US, "%.1f", (double)CaseSkins.worth(var11) / var54), var2 - 16.0F, var3 + 22.0F, 15.0F, var14, 2);
      }

      if (var11 == null) {
         this.panel(var57, var50, var2 - 16.0F, var52, -15725301, -14015716);
         this.textMid("?", (var57 + var2 - 16.0F) / 2.0F, (var50 + var52) / 2.0F - 18.0F, 44.0F, -9543088, 1);
         this.textMid(
            this.fit("Выберите, что получить", 13.0F, var13 - 40.0F), (var57 + var2 - 16.0F) / 2.0F, (var50 + var52) / 2.0F + 22.0F, 13.0F, -6056318, 1
         );
      } else {
         this.upCell("upt", var11, var57, var50, var2 - 16.0F, var52, true, !var6 && !var7 ? () -> upTarget = null : null);
         this.price(var2 - 16.0F, var3 + var4 - 26.0F, CaseSkins.worth(var11), true);
      }

      this.textMid("ЦЕННОСТЬ", var57, var3 + var4 - 26.0F, 12.0F, -6056318, 0);
      float var59 = var3 + 26.0F + var12 + 8.0F;
      this.circle(var5, var59, var12 + 9.0F, -16054009);
      this.circle(var5, var59, var12 + 6.0F, -12963544);
      this.circle(var5, var59, var12, -14738923);
      float var60 = var10 * 360.0F / 10000.0F;
      int var61 = var7 && !upWon ? -7716040 : (var10 >= 5000 ? -8402566 : (var10 >= 2000 ? -990520 : -1537990));
      if (var10 > 0) {
         this.wedge(var5, var59, var12, 0.0F, Math.max(1.6F, var60), var61, var61);
      }

      for (int var62 = 0; var62 < 40; var62++) {
         double var64 = Math.toRadians(var62 * 9 - 90);
         float var28 = var12 * (var62 % 5 == 0 ? 0.88F : 0.93F);
         this.line(
            var5 + (float)Math.cos(var64) * var28,
            var59 + (float)Math.sin(var64) * var28,
            var5 + (float)Math.cos(var64) * var12,
            var59 + (float)Math.sin(var64) * var12,
            1.4F,
            1711276032
         );
      }

      this.circle(var5, var59, var12 * 0.8F, -12963544);
      this.circle(var5, var59, var12 * 0.785F, -15593716);
      String var63 = var7 ? (upWon ? "УСПЕХ" : "МИМО") : (var10 > 0 ? percent(var10) : "—");
      float var65 = Math.min(var7 ? 34.0F : 38.0F, var12 * 0.36F);
      this.textMid(var63, var5, var59 - 6.0F, var65, var7 ? var14 : (var10 > 0 ? -1055018 : -6056318), 1);
      this.textMid(var7 ? "выпало " + percent(upRoll) : (var6 ? "УДАЧИ!" : "ШАНС"), var5, var59 + var65 * 0.72F, 12.0F, -5858682, 1);
      double var66 = Math.toRadians((!var6 && !var7 ? 0.0F : this.upAngle) - 90.0F);
      float var29 = (float)Math.cos(var66);
      float var30 = (float)Math.sin(var66);
      float var31 = var12 * 0.84F;
      float var32 = var12 + 14.0F;
      this.triangle(
         var5 + var29 * var31,
         var59 + var30 * var31,
         var5 + var29 * var32 - var30 * 9.0F,
         var59 + var30 * var32 + var29 * 9.0F,
         var5 + var29 * var32 + var30 * 9.0F,
         var59 + var30 * var32 - var29 * 9.0F,
         -1
      );
      if (var7 && this.time - this.upDoneAt < 0.7F) {
         float var33 = (float)(this.time - this.upDoneAt) / 0.7F;
         this.ring(var5, var59, var12 + 9.0F + 60.0F * var33, 6.0F * (1.0F - var33) + 1.0F, withAlpha(var14, 1.0F - var33));
      }

      float var67 = Math.min(250.0F, var12 * 2.0F + 40.0F);
      float var34 = var59 + var12 + 22.0F;
      float var35 = Math.min(44.0F, var3 + var4 - var34 - 12.0F);
      if (var7) {
         this.btn(
            upWon ? "ЗАБРАТЬ" : "ЕЩЁ РАЗ",
            var5 - var67 / 2.0F,
            var34,
            var5 + var67 / 2.0F,
            var34 + var35,
            -2307672,
            -15068147,
            17.0F,
            "up:again",
            this::upReset
         );
      } else if (var6) {
         this.dead("КРУТИМ…", var5 - var67 / 2.0F, var34, var5 + var67 / 2.0F, var34 + var35, -990520, 17.0F);
      } else if (var10 > 0) {
         this.btn(
            "УЛУЧШИТЬ", var5 - var67 / 2.0F, var34, var5 + var67 / 2.0F, var34 + var35, -2307672, -15068147, 18.0F, "up:go", () -> this.startUpgrade(var10)
         );
      } else {
         this.dead(var8 <= 0 ? "ВЫБЕРИТЕ СТАВКУ" : "ВЫБЕРИТЕ ЦЕЛЬ", var5 - var67 / 2.0F, var34, var5 + var67 / 2.0F, var34 + var35, -6056318, 14.0F);
      }

      float var36 = var3 + var4 + 12.0F;
      float var37 = (var2 - var1) / 2.0F - 8.0F;
      float var38 = var1 + var37 + 16.0F;
      this.textMid("МОИ ВЕЩИ", var1, var36 + 16.0F, 16.0F, -1055018, 0);
      this.chip(fast ? "БЫСТРО: ДА" : "БЫСТРО: НЕТ", var1 + var37 - 118.0F, var36, 118.0F, fast, () -> fast = !fast);
      this.textMid("ПРОКАЧАТЬ ДО", var38, var36 + 16.0F, 16.0F, -1055018, 0);
      String var39 = this.upOrder == 0 ? "ДОРОГИЕ" : "ДЕШЁВЫЕ";
      float var40 = var2 - 96.0F;
      this.chip(var39, var40, var36, 96.0F, false, () -> this.upOrder = 1 - this.upOrder);
      double[] var41 = new double[]{10.0, 5.0, 2.0};

      for (double var45 : var41) {
         var40 -= 54.0F;
         if (var40 < var38 + this.tw("ПРОКАЧАТЬ ДО", 16.0F) + 8.0F) {
            break;
         }

         this.chip("×" + (int)var45, var40, var36, 48.0F, false, () -> {
            if (!var6 && var8 > 0) {
               if (var7) {
                  this.upReset();
               }

               this.pickTimes(var8, var45);
            }
         });
      }

      float var68 = var36 + 42.0F;
      float var69 = this.H - 34.0F;
      List var70 = this.upMine;
      if (var70.isEmpty()) {
         this.textMid(
            this.fit("Скинов и масок пока нет: откройте кейс или купите маску", 13.0F, var37 - 10.0F),
            var1 + var37 / 2.0F,
            (var68 + var69) / 2.0F,
            13.0F,
            -6056318,
            1
         );
      }

      this.upGrid(0, var70.size(), var1, var1 + var37 - 14.0F, var68, var69, (var4x, var5x, var6x, var7x, var8x) -> {
         MaskShopApp.Mine var9x = (MaskShopApp.Mine)var70.get(var4x);
         boolean var10x = STAKE.contains(refOf(var9x));
         this.upCell("upm:" + var4x, var9x.key(), var5x, var6x, var7x, var8x, true, var6 ? null : () -> {
            if (var7) {
               this.upReset();
            }

            if (!STAKE.remove(refOf(var9x))) {
               if (STAKE.size() < 6) {
                  STAKE.add(refOf(var9x));
               } else {
                  this.say("В ставке не больше 6 вещей", false);
               }
            }
         });
         if (var10x) {
            this.outline(var5x, var6x, var7x, var8x, 2.0F, -998837);
         }
      });
      List var71 = this.upTargets(!var6 && !var7 ? var8 : 0);
      if (var71.isEmpty()) {
         this.textMid(this.fit("Дороже этой ставки ничего нет", 13.0F, var37 - 10.0F), var38 + var37 / 2.0F, (var68 + var69) / 2.0F, 13.0F, -6056318, 1);
      }

      this.upGrid(1, var71.size(), var38, var2 - 14.0F, var68, var69, (var5x, var6x, var7x, var8x, var9x) -> {
         String var10x = (String)var71.get(var5x);
         this.upCell("upk:" + var5x, var10x, var6x, var7x, var8x, var9x, true, var6 ? null : () -> {
            if (var7) {
               this.upReset();
            }

            upTarget = var10x;
         });
         if (var10x.equals(upTarget)) {
            this.outline(var6x, var7x, var8x, var9x, 2.0F, -998837);
         }

         int var11x = var8 > 0 && !var7 ? CaseSkins.upgradeChance(var8, CaseSkins.worth(var10x)) : 0;
         if (var11x > 0) {
            this.textMid(percent(var11x), var8x - 8.0F, var7x + 13.0F, 11.0F, var11x >= 5000 ? -8402566 : (var11x >= 2000 ? -990520 : -1537990), 2);
         }
      });
      this.textMid(
         this.fit("Шанс честный: ценность ставки ÷ ценность цели, минус комиссия 10 %. При неудаче вещи ставки сгорают.", 11.0F, var2 - var1),
         var1,
         this.H - 16.0F,
         11.0F,
         -7371921,
         0
      );

      for (MaskShopApp.Spark var47 : this.sparks) {
         float[] var48 = var47.p();
         this.fill(
            var48[0] - var48[5] / 2.0F,
            var48[1] - var48[5] / 2.0F,
            var48[0] + var48[5] / 2.0F,
            var48[1] + var48[5] / 2.0F,
            withAlpha(mix(var14, -1, 0.35F), 0.8F * Math.min(1.0F, var48[4] / 0.5F))
         );
      }

      if (var7 && upWon && this.sparks.isEmpty() && this.time - this.upDoneAt < 0.1F) {
         this.burst(var5, var59);
      }
   }

   private void burst(float var1, float var2) {
      Random var3 = new Random();

      for (int var4 = 0; var4 < 70; var4++) {
         double var5 = var3.nextDouble() * Math.PI * 2.0;
         float var7 = 60.0F + var3.nextFloat() * 240.0F;
         this.sparks
            .add(
               new MaskShopApp.Spark(
                  new float[]{
                     var1, var2, (float)Math.cos(var5) * var7, (float)Math.sin(var5) * var7 - 110.0F, 0.8F + var3.nextFloat(), 2.0F + var3.nextFloat() * 3.0F
                  }
               )
            );
      }
   }

   private void upReset() {
      upState = 0;
      upTarget = null;
      STAKE.clear();
      this.upStaked.clear();
      this.updateUpgrade(0.0F);
   }

   private void startUpgrade(int var1) {
      if (upState == 0 && upTarget != null && !STAKE.isEmpty()) {
         ArrayList<String> var2 = new ArrayList<>(STAKE);
         String var3 = upTarget;
         this.upStaked.clear();

         for (String var5 : var2) {
            for (MaskShopApp.Mine var7 : this.upMine) {
               if (refOf(var7).equals(var5)) {
                  this.upStaked.add(var7);
               }
            }
         }

         upState = 1;
         this.upTime = 0.0F;
         this.upAngle = 0.0F;
         upAnswer = false;
         uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 0.9F, 0.5F);
         AppsClient.send("mask", 12, var3x -> {
            var3x.writeVarInt(var2.size());

            for (String var5x : var2) {
               var3x.writeUtf(var5x, 60);
            }

            var3x.writeUtf(var3, 60);
            var3x.writeVarInt(var1);
         });
      }
   }

   private void upCell(String var1, String var2, float var3, float var4, float var5, float var6, boolean var7, Runnable var8) {
      this.thing(var1, var2, var3, var4, var5, var6, var8, var7 ? 40.0F : 6.0F);
      if (var7) {
         this.textMid(this.fit(name(var2), 12.0F, var5 - var3 - 18.0F), var3 + 9.0F, var6 - 30.0F, 12.0F, -1055018, 0);
         this.textMid(this.fit(what(var2), 10.0F, var5 - var3 - 74.0F), var3 + 9.0F, var6 - 14.0F, 10.0F, -5858682, 0);
         String var9 = num(CaseSkins.worth(var2));
         this.textMid(var9, var5 - 9.0F, var6 - 14.0F, 12.0F, -990520, 2);
         this.coin(var5 - 9.0F - this.tw(var9, 12.0F) - 10.0F, var6 - 14.0F, 13.0F);
      }
   }

   private void upGrid(int var1, int var2, float var3, float var4, float var5, float var6, MaskShopApp.Cell var7) {
      float var8 = 8.0F;
      float var9 = 118.0F;
      int var10 = Math.max(2, Math.round((var4 - var3 + var8) / (158.0F + var8)));
      float var11 = (var4 - var3 - var8 * (var10 - 1)) / var10;
      int var12 = (var2 + var10 - 1) / var10;
      float var13 = var12 * var9 + Math.max(0, var12 - 1) * var8;
      float var14 = Math.max(0.0F, var13 - (var6 - var5));
      this.upScrollTo[var1] = Math.max(0.0F, Math.min(var14, this.upScrollTo[var1]));
      this.wheel(var3, var5, var4 + 14.0F, var6, var3x -> this.upScrollTo[var1] = Math.max(0.0F, Math.min(var14, this.upScrollTo[var1] - var3x * 100.0F)));
      this.upScroll[var1] = this.upScroll[var1] + (this.upScrollTo[var1] - this.upScroll[var1]) * (1.0F - (float)Math.exp(-this.dt * 14.0F));
      this.clip(var3 - 3.0F, var5 - 3.0F, var4 + 14.0F, var6);

      for (int var15 = 0; var15 < var2; var15++) {
         float var16 = var3 + var15 % var10 * (var11 + var8);
         float var17 = var5 + var15 / var10 * (var9 + var8) - this.upScroll[var1];
         if (!(var17 + var9 < var5 - 6.0F) && !(var17 > var6 + 6.0F)) {
            var7.draw(var15, var16, var17, var16 + var11, var17 + var9);
         }
      }

      this.unclip();
      if (var14 > 0.0F) {
         float var18 = var6 - var5;
         float var19 = Math.max(30.0F, var18 * var18 / var13);
         float var20 = var5 + (var18 - var19) * (this.upScroll[var1] / var14);
         this.fill(var4 + 7.0F, var5, var4 + 10.0F, var6, 872415231);
         this.fill(var4 + 7.0F, var20, var4 + 10.0F, var20 + var19, -4217476);
      }
   }

   private float[] card(String var1, float var2, Runnable var3) {
      this.popupLayer();
      float var4 = this.ease(("card" + var1).hashCode(), 1.0F, 9.0F);
      this.fill(0.1F, 0.0F, this.W, this.H, withAlpha(-16054009, 0.8F * var4));
      float var5 = 560.0F;
      float var6 = this.W / 2.0F - var5 / 2.0F;
      float var7 = this.H / 2.0F - var2 / 2.0F + (1.0F - var4) * 26.0F;
      this.absorb(0.0F, 0.0F, this.W, this.H, var3);
      this.absorb(var6, var7, var6 + var5, var7 + var2, () -> {});
      LookFaceMasks.Rarity var8 = rarity(var1);
      this.panel(var6, var7, var6 + var5, var7 + var2, -15265008, -10793409);
      this.glowCell(var6 + 14.0F, var7 + 14.0F, var6 + var5 - 14.0F, var7 + 224.0F, var8.color, 0.35F);
      this.clip(var6 + 15.0F, var7 + 15.0F, var6 + var5 - 15.0F, var7 + 220.0F);
      this.wedge(this.W / 2.0F, var7 + 118.0F, 250.0F, 0.0F, 360.0F, withAlpha(var8.color, 0.28F), withAlpha(var8.color, 0.0F));
      this.picture(var1, this.W / 2.0F, var7 + 118.0F + 4.0F * (float)Math.sin(this.time * 1.2), var5 - 90.0F, 168.0F, 0.9F + 0.1F * var4, -1);
      if (var8.ordinal() >= LookFaceMasks.Rarity.EXCLUSIVE.ordinal()) {
         this.glint(var6, var7 + 14.0F, var6 + var5, var7 + 224.0F, 0);
      }

      this.unclip();
      this.textMid(word(var1), var6 + 28.0F, var7 + 34.0F, 12.0F, mix(var8.color, -1, 0.25F), 0);
      this.textMid(this.fit(title(var1), 22.0F, var5 - 40.0F), var6 + 20.0F, var7 + 250.0F, 22.0F, -1055018, 0);
      LookFaceMasks.Mask var9 = maskOf(var1);
      this.btn("ОСМОТР", var6 + var5 - 124.0F, var7 + 22.0F, var6 + var5 - 24.0F, var7 + 52.0F, -535687412, -1055018, 12.0F, "card:inspect", () -> {
         if (var9 != null) {
            this.inspectMask(var9, var8.color);
         } else {
            this.inspectSkin(var1, title(var1), var8.color);
         }
      });
      return new float[]{var6, var7, var6 + var5, var7 + var2};
   }

   private void drawBuy() {
      MaskShopApp.Lot var1 = this.buying;
      String var2 = var1 != null ? var1.key() : "mask:" + this.buyingMask.id();
      int var3 = var1 != null ? var1.price() : this.buyingMask.coins();
      Runnable var4 = () -> {
         this.buying = null;
         this.buyingMask = null;
      };
      float[] var5 = this.card(var2, 366.0F, var4);
      String var6 = var1 == null
         ? "Надевается в шкафчике, остаётся навсегда."
         : "Продаёт "
            + var1.seller()
            + ". "
            + (
               maskOf(var2) != null
                  ? "Маска надевается в шкафчике."
                  : (knife(var2) ? "Нож откроется для вас на заводе." : "Скин надевается в разделе «МОИ ВЕЩИ».")
            );
      this.paragraph(var6, var5[0] + 20.0F, var5[1] + 278.0F, 13.0F, var5[2] - var5[0] - 40.0F, -3555928, 2);
      this.btn("ОТМЕНА", var5[0] + 20.0F, var5[3] - 60.0F, var5[0] + 180.0F, var5[3] - 18.0F, -14936044, -1055018, 15.0F, "buy:no", var4);
      if (coins < var3) {
         this.dead("НУЖНО " + num(var3) + " FP", var5[0] + 192.0F, var5[3] - 60.0F, var5[2] - 20.0F, var5[3] - 18.0F, -2070182, 15.0F);
      } else {
         this.btn(
            "КУПИТЬ · " + num(var3) + " FP", var5[0] + 192.0F, var5[3] - 60.0F, var5[2] - 20.0F, var5[3] - 18.0F, -2307672, -15068147, 16.0F, "buy:ok", () -> {
               if (var1 != null) {
                  AppsClient.send("mask", 7, var1xx -> var1xx.writeUtf(var1.id(), 16));
               } else {
                  AppsClient.send("mask", 2, var1xx -> var1xx.writeUtf(var2.substring("mask:".length()), 48));
               }

               var4.run();
            }
         );
      }

      this.baseLayer();
   }

   private void askPrice(MaskShopApp.Mine var1) {
      this.looking = var1;
      this.pricing = true;
      this.priceField.set("");
      this.focus(this.priceField);
   }

   private void drawThing() {
      MaskShopApp.Mine var1 = this.looking;
      LookFaceMasks.Mask var2 = maskOf(var1.key());
      float[] var3 = this.card(var1.key(), 376.0F, () -> this.looking = null);
      float var4 = var3[0] + 20.0F;
      float var5 = var3[2] - 20.0F;
      float var6 = var3[3] - 60.0F;
      if (this.pricing) {
         int var7 = this.parsePrice();
         this.field(this.priceField, var4, var3[1] + 272.0F, var4 + 200.0F, var3[1] + 310.0F, 19.0F, -1055018, -6056318, -15593716, -11911373, -2307672);
         String var8 = var7 < 10
            ? "ЦЕНА ОТ 10 ДО 50 000 FP"
            : "ВЫ ПОЛУЧИТЕ " + num(var7 - (var7 * feePercent + 99) / 100) + " FP (КОМИССИЯ " + feePercent + " %)";
         this.textMid(var8, var4 + 214.0F, var3[1] + 291.0F, 13.0F, -3555928, 0);
         this.btn("НАЗАД", var4, var6, var4 + 160.0F, var6 + 42.0F, -14936044, -1055018, 15.0F, "sell:cancel", () -> this.pricing = false);
         if (var7 >= 10 && var7 <= 50000) {
            this.btn("ВЫСТАВИТЬ", var4 + 172.0F, var6, var5, var6 + 42.0F, -2307672, -15068147, 16.0F, "sell:ok", () -> {
               AppsClient.send("mask", var2 != null ? 9 : 5, var3xx -> {
                  if (var2 != null) {
                     var3xx.writeUtf(var2.id(), 48);
                  } else {
                     var3xx.writeUtf(var1.id(), 16);
                  }

                  var3xx.writeVarInt(var7);
               });
               this.looking = null;
            });
         } else {
            this.dead("ВЫСТАВИТЬ", var4 + 172.0F, var6, var5, var6 + 42.0F, -6056318, 16.0F);
         }
      } else {
         boolean var10 = knife(var1.key());
         boolean var11 = var2 == null && !var10;
         boolean var9 = var11 && worn(var1.id());
         this.paragraph(
            var2 != null
               ? "Маска надевается в шкафчике на базе."
               : (var10 ? "Нож открыт для вас на заводе: раздел «СНАРЯЖЕНИЕ»." : "Скин ложится на каждый ваш ствол этой модели и остаётся навсегда."),
            var4,
            var3[1] + 280.0F,
            13.0F,
            var5 - var4,
            -3555928,
            2
         );
         this.btn(
            "ПРОДАТЬ В ВОЕНТОРГЕ", var4, var6, var11 ? var4 + 250.0F : var5, var6 + 42.0F, -14936044, -1055018, 14.0F, "thing:sell", () -> this.askPrice(var1)
         );
         if (var11) {
            this.btn(
               var9 ? "СНЯТЬ" : "НАДЕТЬ",
               var4 + 262.0F,
               var6,
               var5,
               var6 + 42.0F,
               var9 ? -14936044 : -2307672,
               var9 ? -1055018 : -15068147,
               16.0F,
               "thing:wear",
               () -> {
                  GunSkinClient.equip(var9 ? "" : var1.id(), CaseSkins.byKey(var1.key()).gunId());
                  uiSound(SoundEvents.ARMOR_EQUIP_IRON, 1.1F, 0.6F);
                  this.looking = null;
               }
            );
         }
      }

      this.baseLayer();
   }

   private int parsePrice() {
      try {
         return this.priceField.text.isEmpty() ? 0 : Integer.parseInt(this.priceField.text);
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private void startRoll(CaseSkins.Case var1, boolean var2) {
      this.rolling = var1;
      this.strip.clear();
      Random var3 = new Random();

      for (int var4 = 0; var4 < 70; var4++) {
         this.strip.add(CaseSkins.roll(var1, var3.nextInt(10000), var3.nextInt(1048576)));
      }

      this.stripPos = 0.0F;
      this.stripSpeed = 16.0F;
      this.rollTime = 0.0F;
      this.stopAt = -1;
      this.rollDone = false;
      this.won = null;
      this.wonId = null;
      openedId = null;
      openedKey = null;
      this.lastCell = -1;
      this.revealAt = -1.0F;
      this.sparks.clear();
      uiSound(SoundEvents.BARREL_OPEN, 1.15F, 0.7F);
      uiSound(SoundEvents.ARMOR_EQUIP_IRON, 1.3F, 0.5F);
      if (var2) {
         FOUND.computeIfPresent(var1.gunId(), (var0, var1x) -> var1x > 1 ? var1x - 1 : null);
         AppsClient.send("mask", 8, var1x -> var1x.writeUtf(var1.gunId(), 80));
      } else {
         AppsClient.send("mask", 4, var1x -> var1x.writeUtf(var1.gunId(), 80));
      }
   }

   private void updateRoll(float var1) {
      if (this.rolling != null && !this.rollDone) {
         this.rollTime += var1;
         if (this.stopAt < 0 && openedKey != null && this.rollTime > (fast ? 0.25F : 0.9F)) {
            CaseSkins.Entry var2 = CaseSkins.byKey(openedKey);
            openedKey = null;
            if (var2 != null) {
               this.wonId = openedId;
               this.won = var2;
               this.stopAt = Math.min(this.strip.size() - 8, (int)this.stripPos + 26);
               this.strip.set(this.stopAt, var2);
               if (fast) {
                  this.stripPos = this.stopAt - 0.6F;
               }
            }
         }

         if (this.stopAt >= 0) {
            float var3 = this.stopAt - this.stripPos;
            this.stripSpeed = Math.max(0.35F, Math.min(this.stripSpeed, var3 * (fast ? 5.0F : 1.05F)));
            this.stripPos = Math.min((float)this.stopAt, this.stripPos + this.stripSpeed * var1);
            if (this.stopAt - this.stripPos < 0.002F) {
               this.stripPos = this.stopAt;
               this.rollDone = true;
               this.reveal();
            }
         } else {
            this.stripPos = this.stripPos + this.stripSpeed * var1;
            if (this.stripPos > this.strip.size() - 36) {
               this.stripPos -= 20.0F;
            }

            if (this.rollTime > 12.0F) {
               this.rolling = null;
            }
         }
      }
   }

   private void reveal() {
      this.revealAt = (float)this.time;
      if (this.won != null) {
         switch (this.won.rarity()) {
            case UNCOMMON:
               uiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9F, 0.55F);
               break;
            case RARE:
               uiSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.1F, 0.6F);
               uiSound((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F, 0.5F);
               break;
            case EPIC:
               uiSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.0F);
               uiSound(SoundEvents.PLAYER_LEVELUP, 1.2F, 0.5F);
               break;
            default:
               uiSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.7F);
               uiSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.0F);
         }

         if (this.won.rarity().ordinal() >= LookFaceMasks.Rarity.EPIC.ordinal()) {
            Random var1 = new Random();
            int var2 = this.won.rarity() == LookFaceMasks.Rarity.EPIC ? 24 : (this.won.rarity() == LookFaceMasks.Rarity.EXCLUSIVE ? 44 : 80);

            for (int var3 = 0; var3 < var2; var3++) {
               double var4 = var1.nextDouble() * Math.PI * 2.0;
               float var6 = 60.0F + var1.nextFloat() * 220.0F;
               this.sparks
                  .add(
                     new MaskShopApp.Spark(
                        new float[]{
                           this.W / 2.0F,
                           this.H * 0.7F,
                           (float)Math.cos(var4) * var6,
                           (float)Math.sin(var4) * var6 - 110.0F,
                           0.8F + var1.nextFloat(),
                           2.0F + var1.nextFloat() * 3.0F
                        }
                     )
                  );
            }
         }
      }
   }

   private void drawRoll() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> {});
      if (!this.rollDone) {
         int var1 = (int)Math.floor(this.stripPos + 0.5F);
         if (var1 != this.lastCell) {
            if (this.lastCell >= 0) {
               uiSound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.5F + 0.2F * Math.min(1.0F, this.stripSpeed / 16.0F), 0.28F);
            }

            this.lastCell = var1;
         }
      }

      boolean var13 = this.rollDone && this.won != null;
      int var2 = var13 ? this.won.rarity().color : accent(this.rolling);
      float var3 = Math.min(1.0F, this.rollTime * 3.0F);
      float var4 = var13 ? (float)this.time - this.revealAt : 0.0F;
      this.fill(0.1F, 0.0F, this.W, this.H, withAlpha(-16054009, 0.97F * var3));
      this.wedge(
         this.W / 2.0F,
         this.H * 0.36F,
         this.W * 0.48F,
         0.0F,
         360.0F,
         withAlpha(var2, (0.26F + 0.05F * (float)Math.sin(this.time * 2.0)) * var3),
         withAlpha(var2, 0.0F)
      );
      this.textMid("КЕЙС «" + this.rolling.gunName() + "»", this.W / 2.0F, 46.0F, 28.0F, -1055018, 1);
      float var5 = Math.min(190.0F, this.H * 0.27F);
      float var6 = var5 * 1.22F;
      float var7 = this.H * 0.7F - var5 / 2.0F;
      float var8 = Math.min(this.W * 0.36F, (var7 - 100.0F) * 1.35F);
      float var9 = 84.0F + (var7 - 84.0F) / 2.0F;
      if (var13) {
         float var10 = 1.0F - (float)Math.pow(1.0F - Math.min(1.0F, var4 * 1.8F), 3.0);
         this.caseRender(this.rolling, this.W / 2.0F, var9 + 24.0F * var10, var8 * (1.0F - 0.18F * var10), withAlpha(-1, 1.0F - 0.86F * var10));
         this.picture(
            this.won.key(),
            this.W / 2.0F,
            var9 + 5.0F * (float)Math.sin(this.time * 1.3),
            this.W * 0.52F,
            (var7 - 110.0F) * 0.86F,
            0.55F + 0.45F * var10,
            withAlpha(-1, var10)
         );
      } else {
         float var14 = this.stopAt < 0 ? 1.0F : Math.max(0.0F, 1.0F - this.stripPos / Math.max(1, this.stopAt));
         this.caseRender(
            this.rolling,
            this.W / 2.0F + 2.5F * var14 * (float)Math.sin(this.time * 47.0),
            var9 + 2.0F * var14 * (float)Math.cos(this.time * 41.0),
            var8 * (0.85F + 0.15F * var3),
            -1
         );
      }

      this.drawStrip(var7, var6, var5, var2, var13, var4);

      for (MaskShopApp.Spark var11 : this.sparks) {
         float[] var12 = var11.p();
         this.fill(
            var12[0] - var12[5] / 2.0F,
            var12[1] - var12[5] / 2.0F,
            var12[0] + var12[5] / 2.0F,
            var12[1] + var12[5] / 2.0F,
            withAlpha(mix(var2, -1, 0.35F), 0.8F * Math.min(1.0F, var12[4] / 0.5F))
         );
      }

      if (var13) {
         this.drawWon(var7 + var5 + 20.0F);
      }

      this.baseLayer();
   }

   private void drawStrip(float var1, float var2, float var3, int var4, boolean var5, float var6) {
      this.fill(0.0F, var1 - 12.0F, this.W, var1 + var3 + 12.0F, -804385782);
      this.fill(0.0F, var1 - 13.0F, this.W, var1 - 12.0F, -12963544);
      this.fill(0.0F, var1 + var3 + 12.0F, this.W, var1 + var3 + 13.0F, -12963544);
      this.clip(0.0F, var1 - 12.0F, this.W, var1 + var3 + 12.0F);
      int var7 = (int)this.stripPos - (int)(this.W / var2 / 2.0F) - 2;

      for (int var8 = Math.max(0, var7); var8 < this.strip.size() && var8 < var7 + (int)(this.W / var2) + 5; var8++) {
         if (!var5 || var8 != this.stopAt) {
            float var9 = var8 - this.stripPos;
            float var10 = this.W / 2.0F + var9 * (var2 + 8.0F);
            float var11 = Math.max(0.0F, 1.0F - Math.abs(var9) / 4.5F);
            CaseSkins.Entry var12 = this.strip.get(var8);
            this.glowCell(var10 - var2 / 2.0F, var1, var10 + var2 / 2.0F, var1 + var3, var12.rarity().color, 0.25F * var11);
            this.picture(var12.key(), var10, var1 + var3 * 0.46F, var2 - 18.0F, var3 - 34.0F, 1.0F, -1);
            this.fill(var10 - var2 / 2.0F, var1, var10 + var2 / 2.0F, var1 + var3, withAlpha(-16054009, var5 ? 0.62F : 0.55F * (1.0F - var11)));
         }
      }

      if (var5) {
         float var14 = 1.0F + 0.06F * Math.min(1.0F, var6 * 3.0F);
         float var15 = var2 * var14 / 2.0F;
         float var16 = var3 * var14 / 2.0F;
         float var17 = var1 + var3 / 2.0F;
         float var18 = 0.5F + 0.5F * (float)Math.sin(this.time * 2.4);

         for (int var13 = 1; var13 <= 5; var13++) {
            this.outline(
               this.W / 2.0F - var15 - var13 * 4,
               var17 - var16 - var13 * 3,
               this.W / 2.0F + var15 + var13 * 4,
               var17 + var16 + var13 * 3,
               4.0F,
               withAlpha(var4, (0.12F + 0.06F * var18) * (1.0F - var13 / 6.0F))
            );
         }

         this.glowCell(this.W / 2.0F - var15, var17 - var16, this.W / 2.0F + var15, var17 + var16, var4, 1.0F);
         this.picture(this.won.key(), this.W / 2.0F, var17 - 4.0F, var2 - 14.0F, var3 - 30.0F, 1.04F, -1);
         if (var6 < 0.6F) {
            this.fill(0.0F, var1 - 12.0F, this.W, var1 + var3 + 12.0F, withAlpha(mix(var4, -1, 0.7F), 0.3F * (1.0F - var6 / 0.6F)));
         }
      }

      this.unclip();
      if (!var5) {
         this.fill(this.W / 2.0F - 1.5F, var1 - 20.0F, this.W / 2.0F + 1.5F, var1 + var3 + 20.0F, -990520);
         this.triangle(this.W / 2.0F - 9.0F, var1 - 22.0F, this.W / 2.0F + 9.0F, var1 - 22.0F, this.W / 2.0F, var1 - 9.0F, -990520);
         this.triangle(this.W / 2.0F - 9.0F, var1 + var3 + 22.0F, this.W / 2.0F, var1 + var3 + 9.0F, this.W / 2.0F + 9.0F, var1 + var3 + 22.0F, -990520);
      }
   }

   private void drawWon(float var1) {
      String var2 = this.won.key();
      String var3 = title(var2) + " · ";
      String var4 = this.won.rarity().skin();
      float var5 = this.H - var1;
      float var6 = var1 + var5 * 0.26F;
      float var7 = 20.0F;
      float var8 = this.tw(var3, var7) + this.tw(var4, var7);
      this.textMid(var3, this.W / 2.0F - var8 / 2.0F, var6, var7, -1055018, 0);
      this.textMid(var4, this.W / 2.0F - var8 / 2.0F + this.tw(var3, var7), var6, var7, this.won.rarity().color, 0);
      float var9 = var1 + var5 * 0.52F;
      float var10 = Math.min(42.0F, var5 * 0.4F);
      float var11 = this.W / 2.0F - 330.0F;
      CaseSkins.Case var12 = this.rolling;
      String var13 = this.wonId;
      boolean var14 = knife(var2);
      this.btn(var14 ? "ЗАБРАТЬ" : "НАДЕТЬ", var11, var9, var11 + 210.0F, var9 + var10, -2307672, -15068147, 16.0F, "roll:take", () -> {
         if (!var14 && var13 != null) {
            GunSkinClient.equip(var13, CaseSkins.byKey(var2).gunId());
         }

         this.rolling = null;
      });
      this.btn("В ВОЕНТОРГ", var11 + 220.0F, var9, var11 + 390.0F, var9 + var10, -14936044, -1055018, 14.0F, "roll:sell", () -> {
         this.rolling = null;
         if (var13 != null) {
            this.askPrice(new MaskShopApp.Mine(var13, var2));
         }
      });
      boolean var15 = FOUND.getOrDefault(var12.gunId(), 0) > 0;
      String var16 = var15 ? "ЕЩЁ РАЗ · НАЙДЕННЫЙ" : "ЕЩЁ РАЗ · " + priceOf(var12) + " FP";
      if (!var15 && coins < priceOf(var12)) {
         this.dead("НЕ ХВАТАЕТ FP", var11 + 400.0F, var9, var11 + 660.0F, var9 + var10, -6056318, 14.0F);
      } else {
         this.btn(var16, var11 + 400.0F, var9, var11 + 660.0F, var9 + var10, -14936044, -1055018, 14.0F, "roll:again", () -> this.startRoll(var12, var15));
      }

      boolean var17 = this.click(this.W - 64.0F, 16.0F, this.W - 16.0F, 64.0F, () -> this.rolling = null);
      this.line(this.W - 50.0F, 30.0F, this.W - 30.0F, 50.0F, 3.0F, var17 ? -1 : -6056318);
      this.line(this.W - 30.0F, 30.0F, this.W - 50.0F, 50.0F, 3.0F, var17 ? -1 : -6056318);
   }

   @Override
   protected void onClosed() {
      this.closeInspect();
   }

   private interface Cell {
      void draw(int var1, float var2, float var3, float var4, float var5);
   }

   private record Lot(String id, String key, int price, String seller, boolean mine) {
   }

   private record Mine(String id, String key) {
   }

   private record Offer(String id, KitSlot slot, int price, KitFaction side) {
   }

   private interface Row {
      void draw(int var1, float var2, float var3, float var4, float var5);
   }

   private record Slide(String chip, String title, String text, String price, String action, Runnable run, Object visual, int color) {
   }

   private record Spark(float[] p) {
   }
}
