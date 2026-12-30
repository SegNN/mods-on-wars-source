package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.hangar.VehiclePics;
import com.flpv.ivf.IvfRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

public final class ResearchApp extends StyledApp {
   private static final int C_WIN = -15856630;
   private static final int C_CARD = -15265008;
   private static final int C_FIELD = -16053752;
   private static final int C_LINE = -13423838;
   private static final int C_LINE_HI = -10793409;
   private static final int C_TEXT = -1055018;
   private static final int C_MUTED = -6056318;
   private static final int C_DIM = -8227222;
   private static final int C_YELLOW = -998837;
   private static final int C_GREEN = -7552913;
   private static final int C_RED = -2070182;
   private static final int C_OPEN = -14936044;
   private static final int C_NOW = -14410474;
   private static final int C_VIEW = -15725301;
   private static final String[] COLUMNS = new String[]{
      "Гражданская",
      "Грузовики",
      "Колёсная",
      "БМП и БТР",
      "Танки",
      "Противотанковые",
      "ПВО",
      "Вертолёты",
      "Авиация",
      "Автоматы",
      "Карабины",
      "ПП",
      "Марксманские",
      "Снайперские",
      "Дробовики",
      "Пистолеты",
      "ПТ и спецсредства",
      "Прицелы",
      "Дульные",
      "Рукояти",
      "ЛЦУ и фонари",
      "Магазины",
      "Приклады",
      "Броня"
   };
   private static final String[] CLASS_LABEL = new String[]{"лёгкая", "тяжёлая", "авиация"};
   private static final String[] ROMAN = new String[]{"I", "II", "III", "IV", "V", "VI", "VII"};
   private static final String[] BRANCH = new String[]{"Техника", "Оружие", "Обвесы"};
   private static final String HINT = "Дерево тянется мышью, колесо листает, Shift и колесо листают вбок";
   private static final float GROW_SECONDS = 0.3F;
   private static final float SHRINK_SECONDS = 0.25F;
   private static final float GUT = 40.0F;
   private static final float HEAD = 32.0F;
   private static final float CW = 152.0F;
   private static final float CH = 100.0F;
   private static final float ROW = 126.0F;
   private static final float SLOT = 10.0F;
   private static final float PAD = 12.0F;
   private static final float COL_GAP = 8.0F;
   private static final int GRID_COLS = 6;
   private static final boolean SMOKE = Boolean.getBoolean("fpsvo.smoke.tree") || Boolean.getBoolean("fpsvo.smoke.r221");
   private static final float SIDE_RATIO = 2.6666667F;
   private int branch;
   private float grow;
   private boolean leaving;
   private boolean closed;
   private float pollIn;
   private float waited;
   private String sel;
   private float treePanX;
   private float treePanY;
   private float treeLastX;
   private float treeLastY;
   private float treeDrag;
   private boolean treeHeld;
   private boolean treeGrab;
   private final List<ResearchApp.Card> cards = new ArrayList<>();
   private final Map<String, ResearchApp.Card> byKey = new HashMap<>();
   private final List<ResearchApp.Seg> segs = new ArrayList<>();
   private final List<float[]> arrows = new ArrayList<>();
   private final List<float[]> ors = new ArrayList<>();
   private final boolean[] branchHas = new boolean[3];
   private int[] cols = new int[0];
   private float[] colX = new float[0];
   private float[] colW = new float[0];
   private String[] colName = new String[0];
   private int rows;
   private boolean grid;
   private float contentW;
   private float contentH;
   private int builtVersion = -1;
   private int builtBranch = -1;
   private float builtU;
   private float lastU;
   private boolean builtOrg;
   private String sPointsLabel = "";
   private String sPoints = "";
   private String sDollars = "";
   private String sMaterials = "";
   private String sDay = "";
   private String sPhase = "";
   private String sWho = "";
   private String sGroup = "";
   private String pKey;
   private int pVersion = -1;
   private String pHead = "";
   private String pPill = "";
   private String pDead = "";
   private String pButton = "";
   private int pPillColor;
   private int pDeadColor;
   private final List<String> pName = new ArrayList<>();
   private final List<String[]> pFacts = new ArrayList<>();
   private final List<String[]> pNeed = new ArrayList<>();
   private final List<String[]> pPrice = new ArrayList<>();
   private final List<String> pOpens = new ArrayList<>();
   private String pNeedTitle = "";
   private float pMass = -1.0F;
   private float pSeats = -1.0F;
   private final Runnable pick = this::pickAtCursor;
   private final Runnable closeAction = this::leave;
   private final Runnable unlockAction = this::unlockSelected;
   private final Runnable[] branchAction = new Runnable[3];
   private final IntConsumer wheelAction = var1x -> {
      if (Screen.hasShiftDown()) {
         this.treePanX += var1x * 80;
      } else {
         this.treePanY += var1x * 80;
      }
   };
   private float vx0;
   private float vy0;
   private float vx1;
   private float vy1;
   private float px0;
   private float px1;
   private static final String[] BRANCH_MARK = new String[]{"branch0", "branch1", "branch2"};
   private String[] headNames = new String[0];
   private String[] headMarks = new String[0];
   private int[] headOf = new int[0];
   private final IntConsumer headGo = var1x -> this.branchAction[this.headOf[var1x]].run();

   public ResearchApp(Runnable var1) {
      super(var1);
      ResearchState.reset();

      for (int var2 = 0; var2 < 3; var2++) {
         int var3 = var2;
         this.branchAction[var2] = () -> {
            if (this.branch != var3) {
               this.branch = var3;
               this.sel = null;
               this.treePanX = this.treePanY = 0.0F;
            }
         };
      }

      this.showAtOnce();
      this.request();
   }

   @Override
   public float fullscreen() {
      float var1 = Math.max(0.0F, Math.min(1.0F, this.grow));
      return 1.0F - (1.0F - var1) * (1.0F - var1) * (1.0F - var1);
   }

   @Override
   public boolean handleBack() {
      this.leave();
      return true;
   }

   private void leave() {
      this.leaving = true;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      return this.leaving ? true : super.mouseClicked(var1, var3, var5);
   }

   private static boolean orgMode() {
      return OrgState.known && OrgState.has;
   }

   private void request() {
      AppsClient.send("org", 1);
      if (orgMode()) {
         AppsClient.send("org", 16);
      } else {
         AppsClient.send("res", 1);
      }
   }

   private boolean ready() {
      return ResearchState.known && ResearchState.org == orgMode() && (OrgState.known || this.waited > 1.5F);
   }

   @Override
   protected void update(float var1) {
      if (this.leaving) {
         this.grow = Math.max(0.0F, this.grow - var1 / 0.25F);
         if (this.grow <= 0.0F && !this.closed) {
            this.closed = true;
            this.closeApp();
         }
      } else {
         this.grow = Math.min(1.0F, this.grow + var1 / 0.3F);
      }

      this.waited += var1;
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         this.request();
      }

      if ((OrgState.known || this.waited > 1.5F) && (!ResearchState.known || ResearchState.org != orgMode())) {
         if (orgMode()) {
            ResearchState.ask("org", 16);
         } else {
            ResearchState.ask("res", 1);
         }
      }
   }

   private boolean capture() {
      return ResearchState.org || !ResearchState.personal;
   }

   private boolean affordable(ResearchState.Node var1) {
      if (this.capture()) {
         return ResearchState.dollars >= var1.dollars() && ResearchState.materials >= var1.materials() && ResearchState.points >= var1.points();
      } else {
         return var1.branch() == 0
            ? ResearchState.battle >= var1.points()
            : ResearchState.dollars >= var1.dollars() && ResearchState.materials >= var1.materials() && ResearchState.battle >= var1.points();
      }
   }

   private String moneyText(ResearchState.Node var1) {
      return (this.capture() || var1.branch() != 0 && var1.dollars() > 0L) && (var1.dollars() > 0L || var1.materials() > 0)
         ? OrgUi.money(var1.dollars()) + " $" + (var1.materials() > 0 ? " и " + OrgUi.money(var1.materials()) + " троф." : "")
         : "";
   }

   private String pointsText(ResearchState.Node var1, boolean var2) {
      return var1.points() <= 0 ? "" : OrgUi.money(var1.points()) + (this.capture() ? " трофеев" : " БО");
   }

   private int stateOf(ResearchState.Node var1, ResearchState.Tree var2, Set<String> var3) {
      if (var1.status() != 2) {
         return 0;
      } else if (var2 == null) {
         return 1;
      } else if (ResearchState.wipeDay > 0 && var2.day() > ResearchState.wipeDay) {
         return 3;
      } else {
         if (!var2.parents().isEmpty()) {
            int var4 = 0;

            for (String var6 : var2.parents()) {
               if (var3.contains(var6)) {
                  var4++;
               }
            }

            if (var2.all() ? var4 < var2.parents().size() : var4 == 0) {
               return 2;
            }
         }

         return 1;
      }
   }

   private static boolean early(ResearchState.Node var0, ResearchState.Tree var1) {
      return var0.status() == 1 && var1 != null && ResearchState.wipeDay > 0 && var1.day() > ResearchState.wipeDay;
   }

   private void rebuild() {
      this.cards.clear();
      this.byKey.clear();
      this.segs.clear();
      this.arrows.clear();
      this.ors.clear();
      this.pVersion = -1;

      for (int var1 = 0; var1 < 3; var1++) {
         this.branchHas[var1] = false;
      }

      for (ResearchState.Node var2 : ResearchState.NODES) {
         if (var2.branch() >= 0 && var2.branch() < 3) {
            this.branchHas[var2.branch()] = true;
         }
      }

      if (!this.branchHas[this.branch]) {
         for (int var18 = 0; var18 < 3; var18++) {
            if (this.branchHas[var18]) {
               this.branch = var18;
               break;
            }
         }
      }

      this.builtVersion = ResearchState.version;
      this.builtU = this.u;
      this.builtBranch = this.branch;
      this.builtOrg = ResearchState.org;
      boolean var19 = ResearchState.org;
      this.sPointsLabel = this.capture() ? "фонд трофеев" : "ваши БО";
      this.sPoints = OrgUi.money(this.capture() ? ResearchState.points : ResearchState.battle);
      this.sDollars = "$ " + OrgUi.money(ResearchState.dollars);
      this.sMaterials = OrgUi.money(ResearchState.materials);
      this.sDay = ResearchState.wipeDay > 0 ? "День " + ResearchState.wipeDay : "—";
      this.sPhase = ResearchState.wipeDay <= 0 ? "вайп не идёт" : (ResearchState.phaseName.isEmpty() ? "вайпа" : ResearchState.phaseName);
      this.sGroup = var19 ? OrgState.tag() + (OrgState.name.isEmpty() ? "" : " «" + OrgState.name + "»") : "Прокачка фракции";
      this.sWho = ResearchState.can ? "вы можете изучать" : (var19 ? "изучает командир или зам" : "изучают генерал, замы и командиры");
      HashSet var20 = new HashSet();

      for (ResearchState.Node var4 : ResearchState.NODES) {
         if (var4.status() != 2) {
            var20.add(var4.key());
         }
      }

      ArrayList var21 = new ArrayList();
      boolean var22 = false;

      for (ResearchState.Node var6 : ResearchState.NODES) {
         if (var6.branch() == this.branch) {
            var21.add(var6);
            if (ResearchState.TREE.containsKey(var6.key())) {
               var22 = true;
            }
         }
      }

      this.grid = !var22;
      if (this.grid) {
         this.layoutGrid(var21);
      } else {
         this.layoutTree(var21);
      }

      for (ResearchApp.Card var25 : this.cards) {
         var25.state = this.stateOf(var25.n, var25.t, var20);
         var25.afford = this.affordable(var25.n);
         String var7 = this.moneyText(var25.n);
         String var8 = this.pointsText(var25.n, false);
         boolean var9 = (var25.state == 1 || var25.state == 2) && !var7.isEmpty() && !var8.isEmpty();
         List var10 = this.wrap(var25.n.name(), 13.0F, 140.0F);
         var25.name1 = var10.isEmpty() ? "" : (var10.size() > 1 && var9 ? this.fit((String)var10.get(0) + "…", 13.0F, 140.0F) : (String)var10.get(0));
         var25.name2 = !var9 && var10.size() >= 2 ? (var10.size() > 2 ? this.fit((String)var10.get(1) + "…", 13.0F, 140.0F) : (String)var10.get(1)) : "";
         if (var25.state == 0) {
            boolean var11 = early(var25.n, var25.t);
            var25.foot1 = var25.n.status() == 0 ? "есть сразу" : (var11 ? "с " + var25.t.day() + "-го дня" : "изучено");
            var25.foot2 = "";
            var25.footColor = var11 ? -998837 : -7552913;
         } else if (var25.state == 3) {
            var25.foot1 = "с " + var25.t.day() + "-го дня";
            var25.foot2 = "";
            var25.footColor = -2070182;
         } else {
            var25.foot1 = this.fit(var9 ? var7 : (var7.isEmpty() ? var8 : var7), 13.0F, 140.0F);
            var25.foot2 = var9 ? this.fit(var8, 13.0F, 140.0F) : "";
            var25.footColor = var25.state == 2 ? -6056318 : (var25.afford ? -998837 : -2070182);
         }

         if (var25.n.branch() == 0) {
            var25.pic = VehiclePics.side(IvfRules.modelOfItemId(var25.n.itemId()));
            var25.wide = var25.pic != null;
            if (var25.pic == null) {
               var25.pic = VehiclePics.ofItemId(var25.n.itemId());
            }

            if (SMOKE && !var25.wide) {
               System.out.println("[SVO] research picture: no side view of " + var25.n.key() + (var25.pic == null ? " and no icon" : ""));
            }
         }
      }

      if (!this.grid) {
         for (ResearchApp.Card var26 : this.cards) {
            if (var26.t != null && !var26.t.parents().isEmpty()) {
               float var27 = var26.x + 76.0F;
               float var28 = var26.y;
               float var29 = var28 - 13.0F + 2.0F;
               boolean var30 = false;

               for (String var12 : var26.t.parents()) {
                  ResearchApp.Card var13 = this.byKey.get(var12);
                  if (var13 != null) {
                     int var14 = var20.contains(var12) ? mix(-7552913, -16777216, 0.45F) : -10793409;
                     float var15 = var13.x + 76.0F;
                     float var16 = var13.y + 100.0F;
                     this.segs.add(new ResearchApp.Seg(var15, var16, var15, var29, var14));
                     this.segs.add(new ResearchApp.Seg(var15, var29, var27, var29, var14));
                     var30 = true;
                  }
               }

               if (var30) {
                  int var32 = var26.state == 2 ? -10793409 : mix(-7552913, -16777216, 0.45F);
                  this.segs.add(new ResearchApp.Seg(var27, var29, var27, var28 - 5.0F, var32));
                  this.arrows.add(new float[]{var27, var28, var32});
                  if (var26.t.parents().size() > 1 && !var26.t.all()) {
                     this.ors.add(new float[]{var27, var29});
                  }
               }
            }
         }
      }
   }

   private ResearchApp.Card card(ResearchState.Node var1, ResearchState.Tree var2, float var3, float var4) {
      ResearchApp.Card var5 = new ResearchApp.Card();
      var5.n = var1;
      var5.t = var2;
      var5.x = var3;
      var5.y = var4;
      this.cards.add(var5);
      this.byKey.put(var1.key(), var5);
      return var5;
   }

   private void layoutTree(List<ResearchState.Node> var1) {
      ArrayList var2 = new ArrayList();

      for (ResearchState.Node var4 : var1) {
         if (ResearchState.TREE.containsKey(var4.key())) {
            var2.add(var4);
         }
      }

      int[][] var21 = new int[COLUMNS.length][8];

      for (ResearchState.Node var5 : (List<ResearchState.Node>)var2) {
         ResearchState.Tree var6 = ResearchState.TREE.get(var5.key());
         if (var6.col() >= 0 && var6.col() < COLUMNS.length) {
            var21[var6.col()][tier(var6)]++;
         }
      }

      int[] var23 = new int[COLUMNS.length];
      int var24 = 0;

      for (int var25 = 0; var25 < COLUMNS.length; var25++) {
         for (int var7 = 1; var7 <= 7; var7++) {
            var23[var25] = Math.max(var23[var25], var21[var25][var7]);
         }

         if (var23[var25] > 0) {
            var24++;
         }
      }

      this.cols = new int[var24];
      this.colX = new float[var24];
      this.colW = new float[var24];
      this.colName = new String[var24];
      float[] var26 = new float[COLUMNS.length];
      float[] var27 = new float[COLUMNS.length];
      float var8 = 48.0F;
      int var9 = 0;

      for (int var10 = 0; var10 < COLUMNS.length; var10++) {
         if (var23[var10] != 0) {
            var26[var10] = var8;
            var27[var10] = var23[var10] * 162.0F - 10.0F + 24.0F;
            this.cols[var9] = var10;
            this.colX[var9] = var8;
            this.colW[var9] = var27[var10];
            this.colName[var9] = this.fit(COLUMNS[var10], 15.0F, var27[var10] - 8.0F);
            var9++;
            var8 += var27[var10] + 8.0F;
         }
      }

      this.rows = 7;
      this.contentW = var8;
      this.contentH = 32.0F + this.rows * 126.0F + 10.0F;
      HashMap<String, Float> var28 = new HashMap<>();

      for (int var11 = 0; var11 < COLUMNS.length; var11++) {
         if (var23[var11] != 0) {
            for (int var12 = 1; var12 <= 7; var12++) {
               ArrayList<ResearchState.Node> var13 = new ArrayList<>();

               for (ResearchState.Node var15 : (List<ResearchState.Node>)var2) {
                  ResearchState.Tree var16 = ResearchState.TREE.get(var15.key());
                  if (var16.col() == var11 && tier(var16) == var12) {
                     var13.add(var15);
                  }
               }

               if (!var13.isEmpty()) {
                  var28.clear();

                  for (ResearchState.Node var31 : var13) {
                     float var33 = 0.0F;
                     int var17 = 0;

                     for (String var19 : ResearchState.TREE.get(var31.key()).parents()) {
                        ResearchApp.Card var20 = this.byKey.get(var19);
                        if (var20 != null) {
                           var33 += var20.x;
                           var17++;
                        }
                     }

                     var28.put(var31.key(), var17 == 0 ? 0.0F : var33 / var17);
                  }

                  var13.sort(
                     (var1x, var2x) -> Float.compare((Float)var28.get(var1x.key()), (Float)var28.get(var2x.key())) != 0
                        ? Float.compare((Float)var28.get(var1x.key()), (Float)var28.get(var2x.key()))
                        : (var1x.points() != var2x.points() ? Integer.compare(var1x.points(), var2x.points()) : var1x.name().compareTo(var2x.name()))
                  );
                  float var30 = var27[var11] - 24.0F;
                  float var32 = var13.size() * 162.0F - 10.0F;
                  float var34 = var26[var11] + 12.0F + (var30 - var32) / 2.0F;

                  for (int var35 = 0; var35 < var13.size(); var35++) {
                     ResearchState.Node var36 = (ResearchState.Node)var13.get(var35);
                     this.card(var36, ResearchState.TREE.get(var36.key()), var34 + var35 * 162.0F, 32.0F + (var12 - 1) * 126.0F + 13.0F);
                  }
               }
            }
         }
      }
   }

   private void layoutGrid(List<ResearchState.Node> var1) {
      var1.sort(
         (var0, var1x) -> Integer.compare(var0.status() == 2 ? 0 : (var0.status() == 1 ? 1 : 2), var1x.status() == 2 ? 0 : (var1x.status() == 1 ? 1 : 2))
      );
      float var2 = 986.0F;
      this.cols = new int[]{-1};
      this.colX = new float[]{48.0F};
      this.colW = new float[]{var2};
      this.colName = new String[]{"Все позиции"};
      this.rows = Math.max(1, (var1.size() + 6 - 1) / 6);

      for (int var3 = 0; var3 < var1.size(); var3++) {
         this.card((ResearchState.Node)var1.get(var3), null, 60.0F + var3 % 6 * 162.0F, 32.0F + var3 / 6 * 126.0F + 13.0F);
      }

      this.contentW = 48.0F + var2 + 8.0F;
      this.contentH = 32.0F + this.rows * 126.0F + 10.0F;
   }

   private static int tier(ResearchState.Tree var0) {
      return Math.max(1, Math.min(7, var0.tier()));
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      float var1 = this.W >= 1180.0F ? 330.0F : 280.0F;
      this.vx0 = 22.0F;
      this.vx1 = this.W - var1 - 34.0F;
      this.vy0 = 100.0F;
      this.vy1 = this.H - 16.0F;
      this.px0 = this.W - var1 - 22.0F;
      this.px1 = this.W - 22.0F;
      boolean var2 = this.ready();
      boolean var3 = this.u == this.lastU;
      this.lastU = this.u;
      if (var2
         && (
            this.builtVersion != ResearchState.version
               || this.builtBranch != this.branch
               || this.builtOrg != ResearchState.org
               || this.builtU != this.u && var3
         )) {
         this.rebuild();
      }

      this.drawTopBar(var2);
      if (ResearchState.resultFresh) {
         ResearchState.resultFresh = false;
         this.say(ResearchState.result, ResearchState.resultOk);
      }

      if (OrgState.resultFresh && orgMode()) {
         OrgState.resultFresh = false;
         this.say(OrgState.result, OrgState.resultOk);
      }

      if (!var2) {
         this.message("Загрузка…", -6056318);
      } else if (!ResearchState.enabled) {
         this.message("Прокачка выключена администратором: всё открыто.", -998837);
      } else if (this.cards.isEmpty()) {
         this.message("В этой ветке пока ничего нет", -6056318);
      } else {
         this.drawTree();
         this.drawPanel();
         this.drawToast();
      }
   }

   private void message(String var1, int var2) {
      this.fill(this.vx0, this.vy0, this.px1, this.vy1, -15725301);
      this.outline(this.vx0, this.vy0, this.px1, this.vy1, 1.0F, -13423838);
      this.textMid(var1, (this.vx0 + this.px1) / 2.0F, (this.vy0 + this.vy1) / 2.0F, 18.0F, var2, 1);
   }

   private void drawTopBar(boolean var1) {
      float var2 = this.headline("Прокачка");
      float var3 = this.W - 22.0F;
      float var4 = var3 - 32.0F;
      float var5 = 14.0F;
      boolean var6 = this.click(var4, var5, var3, var5 + 32.0F, this.closeAction);
      this.fill(var4, var5, var3, var5 + 32.0F, var6 ? -12968166 : -14870251);
      this.outline(var4, var5, var3, var5 + 32.0F, 1.0F, var6 ? -2070182 : -13423838);
      float var7 = (var4 + var3) / 2.0F;
      float var8 = var5 + 16.0F;
      this.line(var7 - 6.0F, var8 - 6.0F, var7 + 6.0F, var8 + 6.0F, 2.0F, var6 ? -1055018 : -6056318);
      this.line(var7 - 6.0F, var8 + 6.0F, var7 + 6.0F, var8 - 6.0F, 2.0F, var6 ? -1055018 : -6056318);
      if (SMOKE) {
         this.mark("close", var4, var5, var3, var5 + 32.0F);
      }

      if (var1) {
         var3 = this.headValue(this.sDay, this.sPhase, -1055018, var4 - 26.0F);
         var3 = this.headValue(this.sPoints, this.sPointsLabel, -998837, var3);
         int var9 = 0;
         int var10 = 0;

         for (int var11 = 0; var11 < 3; var11++) {
            if (this.branchHas[var11]) {
               var9++;
            }
         }

         if (this.headNames.length != var9) {
            this.headNames = new String[var9];
            this.headMarks = new String[var9];
            this.headOf = new int[var9];
         }

         var9 = 0;

         for (int var16 = 0; var16 < 3; var16++) {
            if (this.branchHas[var16]) {
               this.headNames[var9] = BRANCH[var16];
               this.headMarks[var9] = BRANCH_MARK[var16];
               this.headOf[var9] = var16;
               if (var16 == this.branch) {
                  var10 = var9;
               }

               var9++;
            }
         }

         this.words(this.headNames, this.headMarks, var10, this.headGo, var2, var3);
         float var17 = 81.0F;
         this.textMid(this.sGroup, 22.0F, var17, 15.0F, -1055018, 0);
         float var12 = 22.0F + this.tw(this.sGroup, 15.0F) + 14.0F;
         this.textMid(this.sWho, var12, var17, 15.0F, ResearchState.can ? -7552913 : -6056318, 0);
         var12 += this.tw(this.sWho, 15.0F) + 30.0F;
         if (this.W - 22.0F - var12 > this.tw("Дерево тянется мышью, колесо листает, Shift и колесо листают вбок", 14.0F)) {
            this.textMid("Дерево тянется мышью, колесо листает, Shift и колесо листают вбок", this.W - 22.0F, var17, 14.0F, -8227222, 2);
         }
      }
   }

   private void drawTree() {
      float var1 = this.vx0 + 40.0F;
      float var2 = this.vy0 + 32.0F;
      float var3 = this.vx1 - 2.0F;
      float var4 = this.vy1 - 2.0F;
      int var5 = this.heldButton();
      if (var5 >= 0) {
         if (!this.treeHeld) {
            this.treeHeld = true;
            this.treeGrab = this.over(var1, var2, var3, var4);
            this.treeLastX = this.mx;
            this.treeLastY = this.my;
            this.treeDrag = 0.0F;
         } else if (this.treeGrab) {
            float var6 = this.mx - this.treeLastX;
            float var7 = this.my - this.treeLastY;
            this.treePanX += var6;
            this.treePanY += var7;
            this.treeDrag = this.treeDrag + (Math.abs(var6) + Math.abs(var7));
            this.treeLastX = this.mx;
            this.treeLastY = this.my;
         }
      } else {
         this.treeHeld = false;
      }

      this.wheel(this.vx0, this.vy0, this.vx1, this.vy1, this.wheelAction);
      float var18 = this.vx1 - this.vx0;
      float var19 = this.vy1 - this.vy0;
      this.treePanX = Math.max(Math.min(0.0F, var18 - this.contentW - 6.0F), Math.min(0.0F, this.treePanX));
      this.treePanY = Math.max(Math.min(0.0F, var19 - this.contentH), Math.min(0.0F, this.treePanY));
      float var8 = this.vx0 + this.treePanX;
      float var9 = this.vy0 + this.treePanY;
      this.fill(this.vx0, this.vy0, this.vx1, this.vy1, -15725301);
      this.outline(this.vx0, this.vy0, this.vx1, this.vy1, 1.0F, -13423838);
      this.click(var1, var2, var3, var4, this.pick);
      boolean var10 = this.over(var1, var2, var3, var4);
      ResearchApp.Card var11 = var10 ? this.cardAt(this.mx, this.my, var8, var9) : null;
      if (this.sel == null || !this.byKey.containsKey(this.sel)) {
         this.chooseDefault();
      }

      this.clip(var1, var2, var3, var4);

      for (int var12 = 1; var12 <= this.rows; var12++) {
         float var13 = var9 + 32.0F + (var12 - 1) * 126.0F;
         if (!(var13 > var4) && !(var13 + 126.0F < var2) && var12 % 2 == 0) {
            this.fill(var1, var13, var3, var13 + 126.0F, mix(-15725301, -1, 0.025F));
         }
      }

      for (int var20 = 0; var20 < this.cols.length; var20++) {
         float var29 = var8 + this.colX[var20];
         float var14 = var29 + this.colW[var20];
         if (!(var14 < var1) && !(var29 > var3)) {
            this.fill(var29, var9 + 32.0F + 2.0F, var29 + 1.0F, var9 + this.contentH - 4.0F, mix(-13423838, -16777216, 0.35F));
            this.fill(var14 - 1.0F, var9 + 32.0F + 2.0F, var14, var9 + this.contentH - 4.0F, mix(-13423838, -16777216, 0.35F));
         }
      }

      for (int var21 = 0; var21 < this.segs.size(); var21++) {
         ResearchApp.Seg var30 = this.segs.get(var21);
         float var38 = var8 + var30.x0();
         float var15 = var9 + var30.y0();
         float var16 = var8 + var30.x1();
         float var17 = var9 + var30.y1();
         if (!(Math.max(var38, var16) < var1) && !(Math.min(var38, var16) > var3) && !(Math.max(var15, var17) < var2) && !(Math.min(var15, var17) > var4)) {
            this.line(var38, var15, var16, var17, 2.0F, var30.color());
         }
      }

      for (int var22 = 0; var22 < this.arrows.size(); var22++) {
         float[] var31 = this.arrows.get(var22);
         float var39 = var8 + var31[0];
         float var45 = var9 + var31[1];
         if (!(var39 < var1 - 10.0F) && !(var39 > var3 + 10.0F) && !(var45 < var2) && !(var45 > var4 + 10.0F)) {
            this.triangle(var39 - 5.0F, var45 - 7.0F, var39 + 5.0F, var45 - 7.0F, var39, var45 - 1.0F, (int)var31[2]);
         }
      }

      for (int var23 = 0; var23 < this.ors.size(); var23++) {
         float[] var32 = this.ors.get(var23);
         float var40 = var8 + var32[0];
         float var46 = var9 + var32[1];
         if (!(var40 < var1 - 20.0F) && !(var40 > var3 + 20.0F) && !(var46 < var2 - 10.0F) && !(var46 > var4 + 10.0F)) {
            this.fill(var40 - 16.0F, var46 - 9.0F, var40 + 16.0F, var46 + 9.0F, -15725301);
            this.outline(var40 - 16.0F, var46 - 9.0F, var40 + 16.0F, var46 + 9.0F, 1.0F, -10793409);
            this.textMid("или", var40, var46 - 1.0F, 13.0F, -6056318, 1);
         }
      }

      for (int var24 = 0; var24 < this.cards.size(); var24++) {
         ResearchApp.Card var33 = this.cards.get(var24);
         float var41 = var8 + var33.x;
         float var47 = var9 + var33.y;
         if (!(var41 + 152.0F < var1) && !(var41 > var3) && !(var47 + 100.0F < var2) && !(var47 > var4)) {
            this.drawCard(var33, var41, var47, var33 == var11);
            if (SMOKE) {
               this.mark("tree:" + var33.n.key(), var41, var47, var41 + 152.0F, var47 + 100.0F);
            }
         }
      }

      this.unclip();
      this.fill(this.vx0 + 2.0F, this.vy0 + 2.0F, this.vx1 - 2.0F, var2, mix(-15265008, -16777216, 0.2F));
      this.fill(this.vx0 + 2.0F, var2 - 1.0F, this.vx1 - 2.0F, var2, -13423838);
      this.clip(var1, this.vy0, var3, var2);

      for (int var25 = 0; var25 < this.cols.length; var25++) {
         float var34 = var8 + this.colX[var25];
         float var42 = var34 + this.colW[var25];
         if (!(var42 < var1) && !(var34 > var3)) {
            this.textMid(this.colName[var25], (var34 + var42) / 2.0F, this.vy0 + 16.0F, 15.0F, -1055018, 1);
         }
      }

      this.unclip();
      this.fill(this.vx0 + 2.0F, var2, var1, this.vy1 - 2.0F, mix(-15265008, -16777216, 0.2F));
      this.fill(var1 - 1.0F, var2, var1, this.vy1 - 2.0F, -13423838);
      if (!this.grid) {
         this.clip(this.vx0, var2, var1, var4);

         for (int var26 = 1; var26 <= this.rows && var26 <= ROMAN.length; var26++) {
            float var35 = var9 + 32.0F + (var26 - 0.5F) * 126.0F;
            if (!(var35 < var2 - 20.0F) && !(var35 > var4 + 20.0F)) {
               this.textMid(ROMAN[var26 - 1], this.vx0 + 20.0F + 1.0F, var35, 18.0F, var26 <= 2 ? -6056318 : (var26 <= 4 ? -1055018 : -998837), 1);
            }
         }

         this.unclip();
      }

      if (this.contentH > var19) {
         float var27 = var4 - var2 - 4.0F;
         float var36 = Math.max(30.0F, var27 * var19 / this.contentH);
         float var43 = var2 + 2.0F + (var27 - var36) * -this.treePanY / Math.max(1.0F, this.contentH - var19);
         this.fill(this.vx1 - 6.0F, var43, this.vx1 - 3.0F, var43 + var36, -10793409);
      }

      if (this.contentW + 6.0F > var18) {
         float var28 = var3 - var1 - 4.0F;
         float var37 = Math.max(30.0F, var28 * var18 / (this.contentW + 6.0F));
         float var44 = var1 + 2.0F + (var28 - var37) * -this.treePanX / Math.max(1.0F, this.contentW + 6.0F - var18);
         this.fill(var44, this.vy1 - 6.0F, var44 + var37, this.vy1 - 3.0F, -10793409);
      }
   }

   private void drawCard(ResearchApp.Card var1, float var2, float var3, boolean var4) {
      int var5 = var1.state;
      float var6 = var2 + 152.0F;
      float var7 = var3 + 100.0F;
      boolean var8 = var1.n.key().equals(this.sel);
      int var9 = var8 ? -14015977 : (var5 == 0 ? -14936044 : (var5 == 1 ? -14410474 : -15527927));
      int var10 = var5 == 1 ? -10793409 : (var5 >= 2 ? -14015716 : -13423838);
      if (var4 && !var8) {
         var9 = mix(var9, -1, 0.05F);
         var10 = -4217476;
      }

      this.fill(var2, var3, var6, var7, var9);
      this.outline(var2, var3, var6, var7, var8 ? 2.0F : 1.0F, var8 ? -998837 : var10);
      int var11 = var5 <= 1 ? -1 : 2013265919;
      float var12 = (var2 + var6) / 2.0F;
      if (var1.n.branch() == 0) {
         this.pic(var1, var2 + 6.0F, var3 + 4.0F, var6 - 6.0F, var3 + 50.0F, var11, false);
      } else {
         this.pic(var1, var12 - 22.0F, var3 + 5.0F, var12 + 22.0F, var3 + 49.0F, var11, false);
      }

      int var13 = var5 >= 2 ? -6056318 : -1055018;
      boolean var14 = var1.foot2.isEmpty() && !var1.name2.isEmpty();
      this.textMid(var1.name1, var12, var3 + (var14 ? 58 : 62), 13.0F, var13, 1);
      if (var14) {
         this.textMid(var1.name2, var12, var3 + 72.0F, 13.0F, var13, 1);
      }

      if (var1.foot2.isEmpty()) {
         this.textMid(var1.foot1, var12, var7 - 12.0F, 13.0F, var1.footColor, 1);
      } else {
         this.textMid(var1.foot1, var12, var7 - 25.0F, 13.0F, var1.footColor, 1);
         this.textMid(var1.foot2, var12, var7 - 11.0F, 13.0F, var1.footColor, 1);
      }
   }

   private void pic(ResearchApp.Card var1, float var2, float var3, float var4, float var5, int var6, boolean var7) {
      if (var1.n.branch() == 0) {
         if (var1.pic != null) {
            if (!var1.wide) {
               float var12 = Math.min(var4 - var2, var5 - var3) / 2.0F;
               float var13 = (var2 + var4) / 2.0F;
               float var14 = (var3 + var5) / 2.0F;
               this.tex(var1.pic, var13 - var12, var14 - var12, var13 + var12, var14 + var12, var6);
            } else {
               float var8 = Math.min(var4 - var2, (var5 - var3) * 2.6666667F) / 2.0F;
               float var9 = var8 / 2.6666667F;
               float var10 = (var2 + var4) / 2.0F;
               float var11 = (var3 + var5) / 2.0F;
               this.texSmooth(var1.pic, var10 - var8, var11 - var9, var10 + var8, var11 + var9, var6);
            }
         }
      } else {
         if (var7) {
            if (var1.texLarge == 0 && this.time >= var1.largeRetry) {
               var1.texLarge = ItemIcons.textureLarge(var1.n.itemId(), var1.n.nbt());
               var1.largeRetry = this.time + 0.5;
            }

            if (var1.texLarge != 0) {
               this.texId(var1.texLarge, var2, var3, var4, var5, var6);
               return;
            }
         }

         if (var1.tex == 0 && this.time >= var1.texRetry) {
            var1.tex = ItemIcons.texture(var1.n.itemId(), var1.n.nbt());
            var1.texRetry = this.time + 0.5;
         }

         if (var1.tex != 0) {
            this.texId(var1.tex, var2, var3, var4, var5, var6);
         }
      }
   }

   private ResearchApp.Card cardAt(float var1, float var2, float var3, float var4) {
      for (int var5 = 0; var5 < this.cards.size(); var5++) {
         ResearchApp.Card var6 = this.cards.get(var5);
         float var7 = var3 + var6.x;
         float var8 = var4 + var6.y;
         if (var1 >= var7 && var1 < var7 + 152.0F && var2 >= var8 && var2 < var8 + 100.0F) {
            return var6;
         }
      }

      return null;
   }

   private void pickAtCursor() {
      if (!(this.treeDrag >= 6.0F)) {
         ResearchApp.Card var1 = this.cardAt(this.mx, this.my, this.vx0 + this.treePanX, this.vy0 + this.treePanY);
         if (var1 != null) {
            this.sel = var1.n.key();
         }
      }
   }

   private void chooseDefault() {
      this.sel = null;

      for (int var1 = 0; var1 < this.cards.size() && this.sel == null; var1++) {
         if (this.cards.get(var1).state == 1 && this.cards.get(var1).afford) {
            this.sel = this.cards.get(var1).n.key();
         }
      }

      for (int var2 = 0; var2 < this.cards.size() && this.sel == null; var2++) {
         if (this.cards.get(var2).state == 1) {
            this.sel = this.cards.get(var2).n.key();
         }
      }

      if (this.sel == null && !this.cards.isEmpty()) {
         this.sel = this.cards.get(0).n.key();
      }
   }

   private void unlockSelected() {
      String var1 = this.sel;
      if (var1 != null && !this.leaving) {
         if (ResearchState.org) {
            AppsClient.send("org", 17, var1x -> var1x.writeUtf(var1, 120));
         } else {
            AppsClient.send("res", 2, var1x -> var1x.writeUtf(var1, 120));
         }
      }
   }

   private void buildPanel(ResearchApp.Card var1) {
      this.pKey = var1.n.key();
      this.pVersion = this.builtVersion;
      ResearchState.Node var2 = var1.n;
      ResearchState.Tree var3 = var1.t;
      float var4 = this.px1 - this.px0 - 28.0F;
      int var5 = var1.state;
      String var6 = var3 != null && var3.col() >= 0 && var3.col() < COLUMNS.length ? COLUMNS[var3.col()] : BRANCH[Math.max(0, Math.min(2, var2.branch()))];
      this.pHead = var3 != null ? var6 + ", уровень " + ROMAN[tier(var3) - 1] : var6;
      this.pPill = var5 == 0
         ? (var2.status() == 0 ? "есть сразу" : "изучено")
         : (var5 == 1 ? "можно изучить" : (var5 == 3 ? "с " + var3.day() + "-го дня" : "закрыто"));
      this.pPillColor = var5 == 0 ? -7552913 : (var5 == 1 ? -998837 : (var5 == 3 ? -2070182 : -8227222));
      this.pHead = this.fit(this.pHead, 14.0F, var4 - this.tw(this.pPill, 14.0F) - 14.0F);
      this.pName.clear();
      List var7 = this.wrap(var2.name(), 20.0F, var4);

      for (int var8 = 0; var8 < var7.size() && var8 < 2; var8++) {
         this.pName.add(var8 == 1 && var7.size() > 2 ? this.fit((String)var7.get(1) + "…", 20.0F, var4) : (String)var7.get(var8));
      }

      this.pFacts.clear();
      String var13 = var2.branch() != 0
         ? (var2.unit().isEmpty() ? "—" : var2.unit())
         : (var2.cls() >= 0 && var2.cls() < 3 ? CLASS_LABEL[var2.cls()] + (var2.unit().isEmpty() ? "" : ", " + var2.unit()) : "—");
      this.pFacts.add(new String[]{"Класс", this.fit(var13, 15.0F, var4 - 70.0F)});
      this.pMass = this.pSeats = -1.0F;
      if (var3 != null) {
         if (var3.mass() > 0) {
            this.pFacts.add(new String[]{"Масса", String.format(Locale.ROOT, "%.1f т", var3.mass() / 1000.0F)});
            this.pMass = var3.mass() / 62000.0F;
         }

         if (var3.seats() > 0) {
            this.pFacts.add(new String[]{"Мест", String.valueOf(var3.seats())});
            this.pSeats = var3.seats() / 12.0F;
         }

         this.pFacts.add(new String[]{"Открытие", var3.day() <= 1 ? "с начала вайпа" : var3.day() + "-й день вайпа", var5 == 3 ? "3" : ""});
      }

      this.pFacts.add(new String[]{"Изучает", ResearchState.org ? OrgState.tag() : (!this.capture() && var2.branch() == 0 ? "лично вы" : "фракция")});
      this.pNeed.clear();
      this.pNeedTitle = "";
      if (var3 != null && !var3.parents().isEmpty()) {
         this.pNeedTitle = var3.parents().size() > 1 ? (var3.all() ? "Нужны все" : "Нужна одна из") : "Сначала нужна";

         for (String var10 : var3.parents()) {
            ResearchApp.Card var11 = this.byKey.get(var10);
            if (var11 != null) {
               boolean var12 = var11.n.status() != 2;
               this.pNeed.add(new String[]{this.fit(var11.n.name(), 14.0F, var4 - 6.0F), var12 ? "1" : ""});
            }
         }
      }

      this.pOpens.clear();

      for (ResearchState.Node var16 : ResearchState.NODES) {
         ResearchState.Tree var19 = ResearchState.TREE.get(var16.key());
         if (var19 != null && var19.parents().contains(var2.key()) && this.pOpens.size() < 3) {
            this.pOpens.add(this.fit(var16.name(), 14.0F, var4 - 6.0F));
         }
      }

      this.pPrice.clear();
      boolean var15 = var2.branch() != 0 || this.capture();
      if (var5 != 0) {
         if (var2.points() > 0) {
            boolean var17 = (this.capture() ? ResearchState.points : ResearchState.battle) >= var2.points();
            this.pPrice
               .add(
                  new String[]{
                     "trophy",
                     this.pointsText(var2, true),
                     this.capture() ? "есть " + OrgUi.money(ResearchState.points) : "у вас " + OrgUi.money(ResearchState.battle),
                     var17 ? "1" : ""
                  }
               );
         }

         if (var15 && var2.dollars() > 0L) {
            this.pPrice
               .add(
                  new String[]{
                     "dollar",
                     OrgUi.money(var2.dollars()) + " $",
                     "в казне " + OrgUi.money(ResearchState.dollars),
                     ResearchState.dollars >= var2.dollars() ? "1" : ""
                  }
               );
         }

         if (var15 && var2.materials() > 0) {
            this.pPrice
               .add(
                  new String[]{
                     "trophy",
                     OrgUi.money(var2.materials()) + " трофеев",
                     "есть " + OrgUi.money(ResearchState.materials),
                     ResearchState.materials >= var2.materials() ? "1" : ""
                  }
               );
         }
      }

      String var18 = ResearchState.org ? "Изучает командир или зам" : "Изучают командиры";
      this.pDead = var5 == 0
         ? (var2.status() == 0 ? "Есть сразу" : (early(var2, var3) ? "В продаже с " + var3.day() + "-го дня" : "Изучено"))
         : (
            var5 == 3
               ? "Откроется на " + var3.day() + "-й день"
               : (
                  var5 == 2
                     ? "Нужны предыдущие"
                     : (var15 && !ResearchState.can ? var18 : (!var1.afford ? (var15 ? "Не хватает трофеев" : "Не хватает БО") : ""))
               )
         );
      this.pDeadColor = var5 == 0 ? (early(var2, var3) ? -998837 : -7552913) : (var5 == 3 ? -2070182 : -6056318);
      this.pButton = !var15
         ? "Изучить за " + OrgUi.money(var2.points()) + " БО"
         : (ResearchState.org ? "Изучить для " + OrgState.tag() : "Изучить для фракции");
   }

   private void drawPanel() {
      float var1 = this.px0;
      float var2 = this.px1;
      float var3 = this.vy0;
      float var4 = this.vy1;
      this.fill(var1, var3, var2, var4, -15265008);
      this.outline(var1, var3, var2, var4, 1.0F, -13423838);
      ResearchApp.Card var5 = this.sel == null ? null : this.byKey.get(this.sel);
      if (var5 == null) {
         this.textMid(
            this.branch == 0 ? "Выберите технику в дереве" : "Выберите позицию в дереве", (var1 + var2) / 2.0F, (var3 + var4) / 2.0F, 16.0F, -6056318, 1
         );
      } else {
         if (!var5.n.key().equals(this.pKey) || this.pVersion != this.builtVersion) {
            this.buildPanel(var5);
         }

         float var6 = var1 + 14.0F;
         float var7 = var2 - 14.0F;
         float var8 = var3 + 18.0F;
         this.textMid(this.pHead, var6, var8, 14.0F, -6056318, 0);
         this.textMid(this.pPill, var7, var8, 14.0F, this.pPillColor, 2);
         var8 += 27.0F;

         for (int var9 = 0; var9 < this.pName.size(); var9++) {
            this.textMid(this.pName.get(var9), var6, var8 + var9 * 24, 20.0F, -1055018, 0);
         }

         var8 += this.pName.size() > 1 ? 44.0F : 20.0F;
         float var25 = Math.min(150.0F, Math.max(90.0F, (var4 - var3) * 0.26F));
         this.fill(var6, var8, var7, var8 + var25, -16053752);
         this.outline(var6, var8, var7, var8 + var25, 1.0F, -13423838);
         float var10 = var25 - 12.0F;
         float var11 = (var6 + var7) / 2.0F;
         if (var5.n.branch() == 0) {
            this.pic(var5, var6 + 8.0F, var8 + 6.0F, var7 - 8.0F, var8 + 6.0F + var10, var5.state <= 1 ? -1 : -1426063361, true);
         } else {
            this.pic(var5, var11 - var10 / 2.0F, var8 + 6.0F, var11 + var10 / 2.0F, var8 + 6.0F + var10, var5.state <= 1 ? -1 : -1426063361, true);
         }

         var8 += var25 + 16.0F;

         for (int var12 = 0; var12 < this.pFacts.size(); var12++) {
            String[] var13 = this.pFacts.get(var12);
            this.textMid(var13[0], var6, var8, 15.0F, -6056318, 0);
            this.textMid(var13[1], var7, var8, 15.0F, var13.length > 2 && !var13[2].isEmpty() ? -2070182 : -1055018, 2);
            var8 += 21.0F;
         }

         if (this.pMass >= 0.0F || this.pSeats >= 0.0F) {
            var8 += 4.0F;
         }

         if (this.pMass >= 0.0F) {
            var8 = this.segBar("Масса", this.pMass, var6, var7, var8, -2307672);
         }

         if (this.pSeats >= 0.0F) {
            var8 = this.segBar("Экипаж и десант", this.pSeats, var6, var7, var8, -2307672);
         }

         float var26 = var4 - 68.0F - this.pPrice.size() * 22;
         if (!this.pNeedTitle.isEmpty() && var8 + 30.0F < var26) {
            var8 += 6.0F;
            this.textMid(this.pNeedTitle, var6, var8, 14.0F, -6056318, 0);
            var8 += 18.0F;

            for (int var27 = 0; var27 < this.pNeed.size() && var8 + 14.0F < var26; var27++) {
               this.textMid(this.pNeed.get(var27)[0], var6 + 6.0F, var8, 14.0F, this.pNeed.get(var27)[1].isEmpty() ? -1055018 : -7552913, 0);
               var8 += 17.0F;
            }
         }

         if (!this.pOpens.isEmpty() && var8 + 30.0F < var26) {
            var8 += 6.0F;
            this.textMid("Открывает", var6, var8, 14.0F, -6056318, 0);
            var8 += 18.0F;

            for (int var28 = 0; var28 < this.pOpens.size() && var8 + 14.0F < var26; var28++) {
               this.textMid(this.pOpens.get(var28), var6 + 6.0F, var8, 14.0F, -1055018, 0);
               var8 += 17.0F;
            }
         }

         float var29 = var4 - 14.0F;
         float var14 = var29 - 42.0F;
         if (!this.pPrice.isEmpty()) {
            this.fill(var6, var26 - 8.0F, var7, var26 - 7.0F, -13423838);
            float var15 = var26 + 4.0F;

            for (int var16 = 0; var16 < this.pPrice.size(); var16++) {
               String[] var17 = this.pPrice.get(var16);
               boolean var18 = !var17[3].isEmpty();
               this.pixelArt(PixelIcons.of(var17[0]), var6, var15 - 8.0F, 1.0F, var18 ? -7552913 : -2070182);
               this.textMid(var17[1], var6 + 24.0F, var15, 16.0F, var18 ? -1055018 : -2070182, 0);
               this.textMid(var17[2], var7, var15, 14.0F, -6056318, 2);
               var15 += 22.0F;
            }
         }

         if (!this.pDead.isEmpty()) {
            this.fill(var6, var14, var7, var29, -15462131);
            this.outline(var6, var14, var7, var29, 1.0F, -13423838);
            this.textMid(this.fit(this.pDead, 16.0F, var7 - var6 - 12.0F), (var6 + var7) / 2.0F, (var14 + var29) / 2.0F, 16.0F, this.pDeadColor, 1);
         } else {
            this.button(this.pButton, var6, var14, var7, var29, -2307672, -990520, -15068147, 16.0F, this.unlockAction);
            this.mark("unlock:" + var5.n.key(), var6, var14, var7, var29);
         }
      }
   }

   private float segBar(String var1, float var2, float var3, float var4, float var5, int var6) {
      this.textMid(var1, var3, var5, 14.0F, -6056318, 0);
      byte var7 = 8;
      float var8 = 13.0F;
      float var9 = 3.0F;
      float var10 = var4 - var7 * (var8 + var9) + var9;
      int var11 = Math.max(1, Math.min(var7, Math.round(Math.max(0.0F, Math.min(1.0F, var2)) * var7)));

      for (int var12 = 0; var12 < var7; var12++) {
         this.fill(
            var10 + var12 * (var8 + var9), var5 - 4.0F, var10 + var12 * (var8 + var9) + var8, var5 + 4.0F, var12 < var11 ? var6 : mix(-16053752, -1, 0.08F)
         );
      }

      return var5 + 20.0F;
   }

   private static final class Card {
      ResearchState.Node n;
      ResearchState.Tree t;
      float x;
      float y;
      int state;
      int footColor;
      boolean afford;
      String name1 = "";
      String name2 = "";
      String foot1 = "";
      String foot2 = "";
      ResourceLocation pic;
      boolean wide;
      int tex;
      int texLarge;
      double texRetry;
      double largeRetry;
   }

   private record Seg(float x0, float y0, float x1, float y1, int color) {
   }
}
