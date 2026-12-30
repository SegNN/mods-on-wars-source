package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.ClientEvents;
import com.flpv.client.ui.UiFont;
import com.flpv.faq.FLPVFaq;
import com.fpsvo.client.intro.SvoIntro;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FaqApp extends StyledApp {
   private static final int J_BG = -15987959;
   private static final int J_BAR = -15922423;
   private static final int J_PANEL = -15593459;
   private static final int J_CARD = -15133166;
   private static final int J_ROW_HI = -14738666;
   private static final int J_SEL = -14081253;
   private static final int J_LINE = -13752287;
   private static final int J_LINE_HI = -10858432;
   private static final int J_TEXT = -857381;
   private static final int J_BODY = -3160652;
   private static final int J_MUTED = -6845318;
   private static final int J_DIM = -9542572;
   private static final int J_GOLD = -2307672;
   private static final int J_GOLD_HI = -596021;
   private static final int J_AMBER = -1457542;
   private static final int J_INK = -15462132;
   private static final float GROW_SECONDS = 0.3F;
   private static final float SHRINK_SECONDS = 0.25F;
   private static final float BODY = 16.5F;
   private static final float BODY_LH = 26.0F;
   private static int lastCategory;
   private static String lastQuestion = "";
   private static Set<String> read;
   private final AppWindow.Field search = new AppWindow.Field("Поиск по вопросам…", 40);
   private int category;
   private FLPVFaq.Item selected;
   private float listScroll;
   private float listShown;
   private float aScroll;
   private float aScrollShown;
   private boolean toChapter;
   private final Map<FLPVFaq.Item, List<String>> wrapped;
   private float wrappedW;
   private String lastQuery;
   private List<FLPVFaq.Hit> found;
   private float grow;
   private float shownFor;
   private boolean leaving;
   private boolean closed;
   private FLPVFaq.Item laidFor;
   private float laidW;
   private float laidH;
   private final List<FaqApp.Line> laid;
   private String picShown;
   private double picAt;
   private static final float HEAD = 66.0F;
   private static final Map<String, ResourceLocation> SHOTS = new HashMap<>();
   private static final Set<String> TERMS = Set.of(
      "КМБ", "PAY", "DAY", "БО", "ЧВК", "ССО", "ВП", "КПЗ", "КПП", "ШБ", "РБ", "ЛБ", "ТБ", "ВС", "AFK", "PvP", "GPS", "ОТК"
   );
   private static final Set<String> KEYS = Set.of("Esc", "Shift", "Ctrl", "Alt", "Tab", "ПКМ", "ЛКМ", "Пробел", "F1", "F2", "F3", "F5");

   public FaqApp(Runnable var1) {
      super(var1);
      this.category = lastCategory;
      this.toChapter = true;
      this.wrapped = new HashMap<>();
      this.wrappedW = -1.0F;
      this.lastQuery = "";
      this.found = new ArrayList<>();
      this.laidW = -1.0F;
      this.laid = new ArrayList<>();
      this.picShown = "";
      this.search.player = true;
      List var2 = FLPVFaq.get().categories;
      if (this.category >= var2.size()) {
         this.category = 0;
      }

      if (!var2.isEmpty()) {
         for (FLPVFaq.Item var4 : ((FLPVFaq.Category)var2.get(this.category)).items) {
            if (var4.q.equals(lastQuestion)) {
               this.selected = var4;
            }
         }

         if (this.selected == null && !((FLPVFaq.Category)var2.get(this.category)).items.isEmpty()) {
            this.selected = ((FLPVFaq.Category)var2.get(this.category)).items.get(0);
         }
      }

      this.showAtOnce();
   }

   @Override
   protected void onClosed() {
      lastCategory = this.category;
      lastQuestion = this.selected == null ? "" : this.selected.q;
      FaqPictures.release();
   }

   @Override
   protected boolean backInApp() {
      if (!this.search.text.isEmpty()) {
         this.search.clear();
         return true;
      } else {
         return false;
      }
   }

   @Override
   public float fullscreen() {
      float var1 = Math.max(0.0F, Math.min(1.0F, this.grow));
      return 1.0F - (1.0F - var1) * (1.0F - var1) * (1.0F - var1);
   }

   @Override
   public boolean handleBack() {
      if (this.backInApp()) {
         return true;
      } else {
         this.leaving = true;
         return true;
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      return this.leaving ? true : super.mouseClicked(var1, var3, var5);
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

      if (this.selected != null && !this.leaving) {
         this.shownFor += var1;
         if (this.shownFor > 2.0F) {
            markRead(this.selected);
         }
      }

      this.aScrollShown = this.aScrollShown + (this.aScroll - this.aScrollShown) * Math.min(1.0F, var1 * 14.0F);
      this.listShown = this.listShown + (this.listScroll - this.listShown) * Math.min(1.0F, var1 * 14.0F);
   }

   private static Path readFile() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("faq_read.txt");
   }

   private static String key(FLPVFaq.Item var0) {
      return Integer.toHexString(var0.q.hashCode());
   }

   private static Set<String> read() {
      if (read == null) {
         read = new HashSet<>();

         try {
            if (Files.exists(readFile())) {
               for (String var1 : Files.readAllLines(readFile(), StandardCharsets.UTF_8)) {
                  if (!var1.isBlank()) {
                     read.add(var1.trim());
                  }
               }
            }
         } catch (Exception var2) {
         }
      }

      return read;
   }

   private static boolean isRead(FLPVFaq.Item var0) {
      return read().contains(key(var0));
   }

   private static void markRead(FLPVFaq.Item var0) {
      if (read().add(key(var0))) {
         try {
            Files.createDirectories(readFile().getParent());
            Files.writeString(readFile(), String.join("\n", read) + "\n", StandardCharsets.UTF_8);
         } catch (Exception var2) {
         }
      }
   }

   private void openRules() {
      String var1 = FLPVFaq.get().rulesUrl;
      Minecraft var2 = Minecraft.getInstance();
      lastCategory = this.category;
      lastQuestion = this.selected == null ? "" : this.selected.q;
      var2.setScreen(new ConfirmLinkScreen(var2x -> {
         if (var2x) {
            try {
               Util.getPlatform().openUri(var1);
            } catch (Throwable var4) {
            }
         }

         var2.setScreen(null);
         ClientEvents.toggleTablet();
      }, var1, true));
   }

   private void openIntro() {
      lastCategory = this.category;
      lastQuestion = this.selected == null ? "" : this.selected.q;
      Minecraft.getInstance().setScreen(null);
      SvoIntro.open(ClientEvents::toggleTablet);
   }

   private void select(int var1, FLPVFaq.Item var2) {
      if (var2 != this.selected || var1 != this.category) {
         tick();
         if (var1 != this.category) {
            this.toChapter = true;
         }

         this.category = var1;
         this.selected = var2;
         this.aScroll = this.aScrollShown = 0.0F;
         this.shownFor = 0.0F;
      }
   }

   private void step(int var1) {
      List var2 = FLPVFaq.get().categories;
      int var3 = this.category;
      int var4 = this.selected == null ? -1 : ((FLPVFaq.Category)var2.get(var3)).items.indexOf(this.selected);

      for (var4 += var1;
         var3 >= 0 && var3 < var2.size() && (var4 < 0 || var4 >= ((FLPVFaq.Category)var2.get(var3)).items.size());
         var4 = var1 > 0 ? 0 : ((FLPVFaq.Category)var2.get(var3)).items.size() - 1
      ) {
         var3 += var1;
         if (var3 < 0 || var3 >= var2.size()) {
            return;
         }
      }

      if (var3 >= 0 && var3 < var2.size() && var4 >= 0) {
         this.select(var3, ((FLPVFaq.Category)var2.get(var3)).items.get(var4));
      }
   }

   private boolean more(int var1) {
      List var2 = FLPVFaq.get().categories;
      int var3 = this.selected == null ? -1 : ((FLPVFaq.Category)var2.get(this.category)).items.indexOf(this.selected) + var1;
      if (var3 >= 0 && var3 < ((FLPVFaq.Category)var2.get(this.category)).items.size()) {
         return true;
      } else {
         for (int var4 = this.category + var1; var4 >= 0 && var4 < var2.size(); var4 += var1) {
            if (!((FLPVFaq.Category)var2.get(var4)).items.isEmpty()) {
               return true;
            }
         }

         return false;
      }
   }

   private static void tick() {
      uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
   }

   private static String number(int var0) {
      return var0 < 9 ? "0" + (var0 + 1) : String.valueOf(var0 + 1);
   }

   @Override
   protected void draw() {
      UiFont.enterCaps();

      try {
         this.drawFaq();
      } finally {
         UiFont.exitCaps();
      }
   }

   private void drawFaq() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15987959);
      List var1 = FLPVFaq.get().categories;
      float var2 = 24.0F;
      int var3 = 0;
      int var4 = 0;

      for (FLPVFaq.Category var6 : (List<FLPVFaq.Category>)var1) {
         for (FLPVFaq.Item var8 : var6.items) {
            var3++;
            if (isRead(var8)) {
               var4++;
            }
         }
      }

      this.fill(0.0F, 0.0F, this.W, 66.0F, -15922423);
      this.fill(0.0F, 64.0F, this.W, 66.0F, -13752287);
      this.fill(0.0F, 64.0F, this.W * this.ease(200001, var3 == 0 ? 0.0F : (float)var4 / var3, 5.0F), 66.0F, -2307672);
      String var15 = "СПРАВОЧНИК БОЙЦА";
      String var16 = "ПРОЧИТАНО " + var4 + " ИЗ " + var3;
      this.textMid(var15, var2, 25.0F, 24.0F, -857381, 0);
      this.textMid(var16, var2, 46.0F, 12.0F, -6845318, 0);
      float var17 = 14.0F;
      float var18 = 50.0F;
      float var9 = this.W - var2;
      var9 = this.escButton("ЗАКРЫТЬ", var9, var17, var18, () -> this.leaving = true) - 10.0F;
      var9 = this.headButton("ПРАВИЛА", var9, var17, var18, "rules", this::openRules) - 10.0F;
      var9 = this.headButton("ПУТЬ НОВИЧКА", var9, var17, var18, "intro", this::openIntro) - 10.0F;
      float var10 = Math.max(var2 + this.tw(var15, 24.0F) + 40.0F, var9 - 320.0F);
      if (var9 - var10 > 120.0F) {
         this.fill(var10, var17, var9, var18, -15133166);
         this.field(this.search, var10, var17, var9, var18, 14.0F, -857381, -6845318, -15133166, -15133166, -15133166);
         this.outline(var10, var17, var9, var18, 1.2F, this.hasFocus(this.search) ? -2307672 : -10858432);
         this.mark("search", var10, var17, var9, var18);
      }

      if (var1.isEmpty()) {
         this.textMid("ВОПРОСЫ НЕ ЗАГРУЖЕНЫ", this.W / 2.0F, this.H / 2.0F, 20.0F, -6845318, 1);
      } else {
         float var11 = 86.0F;
         float var12 = this.H - var2;
         float var13 = Math.max(320.0F, Math.min(400.0F, this.W * 0.3F));
         String var14 = this.search.text.trim();
         if (!var14.equals(this.lastQuery)) {
            this.lastQuery = var14;
            this.listScroll = 0.0F;
            this.found = (List<FLPVFaq.Hit>)(var14.isEmpty() ? new ArrayList<>() : FLPVFaq.search(var14));
         }

         if (var14.isEmpty()) {
            this.chapters(var1, var2, var11, var2 + var13, var12);
         } else {
            this.hits(var2, var11, var2 + var13, var12, var14);
         }

         this.answer(var1, var2 + var13 + 16.0F, var11, this.W - var2, var12);
         this.drawToast();
      }
   }

   private void panelBox(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15593459);
      this.outline(var1, var2, var3, var4, 1.0F, -13752287);
   }

   private void hair(float var1, float var2, float var3, int var4) {
      this.fill(var1, var3 - Math.max(1, Math.round(this.u)) / this.u, var2, var3, var4);
   }

   private void diamond(float var1, float var2, float var3, int var4) {
      this.triangle(var1 - var3, var2, var1, var2 - var3, var1 + var3, var2, var4);
      this.triangle(var1 - var3, var2, var1 + var3, var2, var1, var2 + var3, var4);
   }

   private void chevron(float var1, float var2, float var3, int var4) {
      this.line(var1, var2 - var3, var1 + var3, var2, 2.4F, var4);
      this.line(var1 + var3, var2, var1, var2 + var3, 2.4F, var4);
   }

   private float headButton(String var1, float var2, float var3, float var4, String var5, Runnable var6) {
      float var7 = var2 - this.tw(var1, 14.0F) - 36.0F;
      this.plainButton(var1, var7, var3, var2, var4, true, var5, () -> {
         tick();
         var6.run();
      });
      return var7;
   }

   private void plainButton(String var1, float var2, float var3, float var4, float var5, boolean var6, String var7, Runnable var8) {
      boolean var9 = var6 && this.click(var2, var3, var4, var5, var8);
      boolean var10 = var6 && this.isPressed(var2, var3, var4, var5);
      float var11 = this.ease(200100 + var7.hashCode() % 1000, var9);
      this.fill(var2, var3, var4, var5, var10 ? -14081253 : mix(-15593459, -14081253, var11));
      this.outline(var2, var3, var4, var5, 1.2F, var6 ? mix(-10858432, -2307672, var11) : -13752287);
      this.textMid(var1, (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, 14.0F, var6 ? mix(-3160652, -857381, var11) : -9542572, 1);
      this.mark(var7, var2, var3, var4, var5);
   }

   private void mainButton(String var1, float var2, float var3, float var4, float var5, boolean var6, String var7, Runnable var8) {
      if (!var6) {
         this.plainButton(var1, var2, var3, var4, var5, false, var7, var8);
      } else {
         boolean var9 = this.click(var2, var3, var4, var5, var8);
         boolean var10 = this.isPressed(var2, var3, var4, var5);
         float var11 = this.ease(200100 + var7.hashCode() % 1000, var9);
         float var12 = (var3 + var5) / 2.0F;
         float var13 = var4 - 38.0F + 4.0F * var11;
         this.fill(var2, var3, var4, var5, var10 ? mix(-2307672, -16777216, 0.12F) : mix(-2307672, -596021, var11));
         this.textMid(var1, (var2 + var4) / 2.0F - 12.0F, var12, 15.0F, -15462132, 1);
         this.chevron(var13, var12, 6.0F, -15462132);
         this.chevron(var13 + 8.0F, var12, 6.0F, mix(-2307672, -15462132, 0.35F + 0.65F * var11));
         this.mark(var7, var2, var3, var4, var5);
      }
   }

   private float escButton(String var1, float var2, float var3, float var4, Runnable var5) {
      float var6 = this.tw("ESC", 12.0F) + 16.0F;
      float var7 = var2 - var6 - this.tw(var1, 14.0F) - 34.0F;
      float var8 = (var3 + var4) / 2.0F;
      boolean var9 = this.click(var7, var3, var2, var4, var5);
      float var10 = this.ease(200099, var9);
      this.fill(var7, var3, var2, var4, mix(-15133166, -14081253, var10));
      this.textMid(var1, var7 + 14.0F, var8, 14.0F, mix(-3160652, -2307672, var10), 0);
      this.fill(var2 - 8.0F - var6, var3 + 7.0F, var2 - 8.0F, var4 - 7.0F, mix(-13423839, -2307672, var10));
      this.textMid("ESC", var2 - 8.0F - var6 / 2.0F, var8, 12.0F, mix(-3160652, -15462132, var10), 1);
      this.mark("close", var7, var3, var2, var4);
      return var7;
   }

   private List<String> qLines(FLPVFaq.Item var1, float var2) {
      if (Math.abs(var2 - this.wrappedW) > 0.5F) {
         this.wrapped.clear();
         this.wrappedW = var2;
      }

      return this.wrapped.computeIfAbsent(var1, var2x -> {
         List var3 = this.pwrap(var2x.q, 15.0F, var2);
         if (var3.size() <= 2) {
            return var3;
         } else {
            ArrayList var4 = new ArrayList(var3.subList(0, 2));
            var4.set(1, this.pfit((String)var4.get(1) + "…", 15.0F, var2));
            return var4;
         }
      });
   }

   private void chapters(List<FLPVFaq.Category> var1, float var2, float var3, float var4, float var5) {
      this.panelBox(var2, var3, var4, var5);
      float var6 = 48.0F;
      float var7 = var2 + 54.0F;
      float var8 = var4 - var7 - 16.0F;
      float var9 = 0.0F;
      float var10 = 0.0F;

      for (int var11 = 0; var11 < var1.size(); var11++) {
         if (var11 == this.category) {
            var10 = var9;
         }

         var9 += var6;
         if (var11 == this.category) {
            for (FLPVFaq.Item var13 : ((FLPVFaq.Category)var1.get(var11)).items) {
               var9 += 16 + this.qLines(var13, var8).size() * 20;
            }

            var9 += 12.0F;
         }
      }

      float var37 = var5 - var3 - 2.0F;
      if (this.toChapter) {
         this.toChapter = false;
         this.listScroll = var10;
      }

      this.listScroll = Math.max(0.0F, Math.min(this.listScroll, Math.max(0.0F, var9 - var37)));
      this.listShown = Math.max(0.0F, Math.min(this.listShown, Math.max(0.0F, var9 - var37)));
      this.wheel(var2, var3, var4, var5, var1x -> this.listScroll -= var1x * 60);
      this.clip(var2 + 1.0F, var3 + 1.0F, var4 - 1.0F, var5 - 1.0F);
      float var38 = var3 + 1.0F - this.listShown;

      for (int var40 = 0; var40 < var1.size(); var40++) {
         FLPVFaq.Category var14 = (FLPVFaq.Category)var1.get(var40);
         float var15 = var38;
         float var16 = var38 + var6;
         float var17 = (var38 + var16) / 2.0F;
         var38 += var6;
         boolean var18 = var40 == this.category;
         if (var16 >= var3 && var15 <= var5) {
            int var19 = var40;
            boolean var20 = this.click(var2 + 1.0F, var15, var4 - 1.0F, var16, () -> {
               if (this.category != var19 || this.selected == null || !var14.items.contains(this.selected)) {
                  this.select(var19, var14.items.isEmpty() ? null : var14.items.get(0));
               }
            });
            float var21 = this.ease(201000 + var40, var18 || var20);
            this.fill(var2 + 1.0F, var15, var4 - 1.0F, var16, mix(-15593459, var18 ? -14081253 : -14738666, var21));
            this.hair(var2 + 1.0F, var4 - 1.0F, var16, -13752287);
            if (var18) {
               this.fill(var2 + 1.0F, var15, var2 + 4.0F, var16 - 1.0F, -2307672);
            }

            int var22 = 0;

            for (FLPVFaq.Item var24 : var14.items) {
               if (isRead(var24)) {
                  var22++;
               }
            }

            boolean var45 = var22 == var14.items.size() && var22 > 0;
            String var48 = var22 + "/" + var14.items.size();
            this.textMid(number(var40), var2 + 28.0F, var17, 14.0F, var18 ? -2307672 : -9542572, 1);
            this.textMid(
               this.fit(var14.title, 16.0F, var4 - var7 - 30.0F - this.tw(var48, 12.0F)),
               var7,
               var17,
               16.0F,
               var18 ? -857381 : mix(-3160652, -857381, var21),
               0
            );
            this.textMid(var48, var4 - 16.0F, var17, 12.0F, var45 ? -2307672 : -9542572, 2);
            this.mark("cat:" + var14.id, var2 + 1.0F, var15, var4 - 1.0F, var16);
         }

         if (var18) {
            var38 += 6.0F;
            float var41 = var2 + 28.0F;
            float var42 = var38 + 16.0F;
            float var43 = var42;
            float var44 = var38;

            for (int var46 = 0; var46 < var14.items.size(); var46++) {
               var43 = var44 + 16.0F;
               var44 += 16 + this.qLines(var14.items.get(var46), var8).size() * 20;
            }

            for (int var47 = 0; var47 < var14.items.size(); var47++) {
               FLPVFaq.Item var49 = var14.items.get(var47);
               List var25 = this.qLines(var49, var8);
               float var26 = 16 + var25.size() * 20;
               float var27 = var38;
               float var28 = var38 + var26;
               var38 += var26;
               if (!(var28 < var3) && !(var27 > var5)) {
                  boolean var29 = var49 == this.selected;
                  boolean var30 = isRead(var49);
                  int var31 = var40;
                  boolean var32 = this.click(var2 + 1.0F, var27, var4 - 1.0F, var28, () -> this.select(var31, var49));
                  float var33 = this.ease(202000 + var40 * 64 + var47, var29 || var32);
                  float var34 = var27 + 16.0F;
                  int var35 = mix(-15593459, -14738666, var33);
                  this.fill(var2 + 1.0F, var27, var4 - 1.0F, var28, var35);
                  if (var42 < var43) {
                     this.fill(var41 - 0.5F, Math.max(var27, var42), var41 + 0.5F, Math.min(var28, var43), -10858432);
                  }

                  this.diamond(var41, var34, var29 ? 9.0F : 6.0F, var35);
                  if (var29) {
                     this.diamond(var41, var34, 8.0F, -2307672);
                     this.diamond(var41, var34, 6.0F, var35);
                     this.diamond(var41, var34, 3.5F, -2307672);
                  } else if (var30) {
                     this.diamond(var41, var34, 4.5F, -2307672);
                  } else {
                     this.diamond(var41, var34, 5.0F, -9542572);
                     this.diamond(var41, var34, 3.2F, var35);
                  }

                  for (int var36 = 0; var36 < var25.size(); var36++) {
                     this.ptext(
                        (String)var25.get(var36), var7, var27 + 9.0F + var36 * 20, 15.0F, var29 ? -857381 : mix(var30 ? -6845318 : -3160652, -857381, var33), 0
                     );
                  }

                  this.mark("q:" + var47, var2 + 1.0F, var27, var4 - 1.0F, var28);
               }
            }

            var38 += 6.0F;
            this.hair(var2 + 1.0F, var4 - 1.0F, var38, -13752287);
         }
      }

      this.unclip();
   }

   private void hits(float var1, float var2, float var3, float var4, String var5) {
      this.panelBox(var1, var2, var3, var4);
      this.textMid("НАЙДЕНО: " + this.found.size(), var1 + 18.0F, var2 + 22.0F, 13.0F, -2307672, 0);
      this.hair(var1 + 1.0F, var3 - 1.0F, var2 + 44.0F, -13752287);
      if (this.found.isEmpty()) {
         List var20 = this.pwrap("Ничего не нашлось. Попробуйте другое слово или очистите поиск (Esc).", 15.0F, var3 - var1 - 36.0F);

         for (int var21 = 0; var21 < var20.size(); var21++) {
            this.ptext((String)var20.get(var21), var1 + 18.0F, var2 + 58.0F + var21 * 22, 15.0F, -6845318, 0);
         }
      } else {
         float var6 = 56.0F;
         float var7 = var2 + 44.0F;
         float var8 = this.found.size() * var6;
         float var9 = var4 - var7 - 1.0F;
         this.listScroll = Math.max(0.0F, Math.min(this.listScroll, Math.max(0.0F, var8 - var9)));
         this.listShown = this.listScroll;
         this.wheel(var1, var7, var3, var4, var1x -> this.listScroll -= var1x * 60);
         this.clip(var1 + 1.0F, var7, var3 - 1.0F, var4 - 1.0F);
         float var10 = var7 - this.listScroll;
         List var11 = FLPVFaq.get().categories;

         for (int var12 = 0; var12 < this.found.size(); var12++) {
            FLPVFaq.Hit var13 = this.found.get(var12);
            float var14 = var10;
            float var15 = var10 + var6;
            var10 += var6;
            if (!(var15 < var7) && !(var14 > var4)) {
               boolean var16 = var13.item() == this.selected;
               int var17 = var11.indexOf(var13.category());
               boolean var18 = this.click(var1 + 1.0F, var14, var3 - 1.0F, var15, () -> this.select(Math.max(0, var17), var13.item()));
               float var19 = this.ease(203000 + var12, var16 || var18);
               this.fill(var1 + 1.0F, var14, var3 - 1.0F, var15, mix(-15593459, var16 ? -14081253 : -14738666, var19));
               this.hair(var1 + 1.0F, var3 - 1.0F, var15, -13752287);
               if (var16) {
                  this.fill(var1 + 1.0F, var14, var1 + 4.0F, var15 - 1.0F, -2307672);
               }

               this.textMid(
                  this.fit(number(Math.max(0, var17)) + " · " + var13.category().title.toUpperCase(Locale.ROOT), 11.0F, var3 - var1 - 36.0F),
                  var1 + 18.0F,
                  var14 + 16.0F,
                  11.0F,
                  var16 ? -2307672 : -9542572,
                  0
               );
               this.ptext(
                  this.pfit(var13.item().q, 15.0F, var3 - var1 - 36.0F), var1 + 18.0F, var14 + 26.0F, 15.0F, var16 ? -857381 : mix(-3160652, -857381, var19), 0
               );
               this.mark("q:" + var12, var1 + 1.0F, var14, var3 - 1.0F, var15);
            }
         }

         this.unclip();
      }
   }

   private void answer(List<FLPVFaq.Category> var1, float var2, float var3, float var4, float var5) {
      this.panelBox(var2, var3, var4, var5);
      if (this.selected == null) {
         this.textMid("ВЫБЕРИТЕ ВОПРОС СЛЕВА", (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, 18.0F, -6845318, 1);
      } else {
         FLPVFaq.Category var6 = (FLPVFaq.Category)var1.get(Math.min(this.category, var1.size() - 1));
         float var7 = 24.0F;
         float var8 = 60.0F;
         float var9 = var4 - var2 - var7 * 2.0F;
         float var10 = var3 + 1.0F;
         float var11 = var5 - var8;
         boolean var12 = SvoIntro.blue();
         String var13 = FaqPictures.known(this.selected.pic, var12) ? this.selected.pic : var6.pic;
         float var15 = FaqPictures.known(var13, var12) ? Math.min(var9 * 416.0F / 1440.0F, (var11 - var10) * 0.46F) : 0.0F;
         List var16 = this.pwrap(this.selected.q, 28.0F, var9);
         float var17 = 34.0F;
         if (this.laidFor != this.selected || Math.abs(this.laidW - var9) > 0.5F) {
            this.layout(this.selected.a, var9);
         }

         List<FLPVFaq.Step> var18 = this.selected.steps;
         float var19 = var18.isEmpty() ? 0.0F : (var9 - 12 * (var18.size() - 1)) / var18.size();
         float var20 = Math.min(var19 * 0.875F, (var11 - var10) * 0.42F);
         float var21 = var20 + 34.0F;

         for (FLPVFaq.Step var23 : var18) {
            var21 = Math.max(var21, var20 + 44.0F + this.pwrap(var23.d, 13.5F, var19 - 28.0F).size() * 19 + 10.0F);
         }

         if (!var18.isEmpty()) {
            var15 = var21;
         }

         float var33 = var7 + (var15 > 0.0F ? var15 + 22.0F : 0.0F) + 26.0F + var16.size() * var17 + 12.0F + this.laidH + 20.0F;
         float var34 = var11 - var10;
         this.aScroll = Math.max(0.0F, Math.min(this.aScroll, Math.max(0.0F, var33 - var34)));
         this.aScrollShown = Math.max(0.0F, Math.min(this.aScrollShown, Math.max(0.0F, var33 - var34)));
         this.wheel(var2, var10, var4, var11, var1x -> this.aScroll -= var1x * 26.0F * 3.0F);
         this.clip(var2 + 1.0F, var10, var4 - 1.0F, var11);
         float var24 = var10 + var7 - this.aScrollShown;
         if (var15 > 0.0F) {
            if (var18.isEmpty()) {
               this.picture(var13, var12, var2 + var7, var24, var2 + var7 + var9, var24 + var15);
            }

            for (int var25 = 0; var25 < var18.size(); var25++) {
               this.step((FLPVFaq.Step)var18.get(var25), var25, var2 + var7 + var25 * (var19 + 12.0F), var24, var19, var20, var21);
            }

            var24 += var15 + 22.0F;
         }

         String var37 = number(var1.indexOf(var6)) + " · " + var6.title.toUpperCase(Locale.ROOT);
         String var26 = isRead(this.selected) ? "ПРОЧИТАНО" : "НОВОЕ";
         this.textMid(var37, var2 + var7, var24 + 6.0F, 13.0F, -2307672, 0);
         this.textMid(var26, var4 - var7, var24 + 6.0F, 12.0F, isRead(this.selected) ? -6845318 : -1457542, 2);
         this.hair(var2 + var7 + this.tw(var37, 13.0F) + 14.0F, var4 - var7 - this.tw(var26, 12.0F) - 14.0F, var24 + 6.5F, -10858432);
         var24 += 26.0F;

         for (String var28 : (List<String>)var16) {
            this.ptext(var28, var2 + var7, var24, 28.0F, -857381, 0);
            var24 += var17;
         }

         var24 += 12.0F;

         for (FaqApp.Line var41 : this.laid) {
            float var29 = var24 + var41.y;
            if (!(var29 > var11) && !(var29 + 26.0F < var10)) {
               float var30 = var2 + var7 + var41.indent;
               if (var41.bullet == 1) {
                  this.diamond(var30 - 15.0F, var29 + 10.0F, 4.5F, -2307672);
               }

               if (var41.number != null) {
                  this.ptext(var41.number, var2 + var7, var29, 16.5F, -2307672, 0);
               }

               for (FaqApp.Run var32 : var41.runs) {
                  this.ptext(var32.text, var30 + var32.x, var29, 16.5F, var32.color, 0);
               }
            }
         }

         if (var33 - var34 - this.aScrollShown > 1.0F) {
            this.gradient(var2 + 1.0F, var11 - 34.0F, var4 - 1.0F, var11, 1183757, 1183757, -15593459, -15593459);
         }

         this.unclip();
         if (var33 > var34) {
            float var39 = var10 + var7;
            float var42 = var11 - 12.0F;
            float var44 = var4 - 12.0F;
            this.fill(var44, var39, var44 + 3.0F, var42, -13752287);
            float var46 = Math.max(30.0F, (var42 - var39) * var34 / var33);
            float var47 = var39 + (var42 - var39 - var46) * (this.aScrollShown / Math.max(1.0F, var33 - var34));
            this.fill(var44, var47, var44 + 3.0F, var47 + var46, -10858432);
         }

         this.hair(var2 + 1.0F, var4 - 1.0F, var11 + 1.0F, -13752287);
         float var40 = var11 + 11.0F;
         float var43 = var5 - 11.0F;
         float var45 = var4 - var7;
         this.textMid("ВОПРОС " + (var6.items.indexOf(this.selected) + 1) + " ИЗ " + var6.items.size(), var2 + var7, (var40 + var43) / 2.0F, 13.0F, -6845318, 0);
         this.mainButton("ДАЛЕЕ", var45 - 168.0F, var40, var45, var43, this.more(1), "next", () -> this.step(1));
         this.plainButton("НАЗАД", var45 - 168.0F - 10.0F - 118.0F, var40, var45 - 178.0F, var43, this.more(-1), "prev", () -> this.step(-1));
      }
   }

   private void step(FLPVFaq.Step var1, int var2, float var3, float var4, float var5, float var6, float var7) {
      this.fill(var3, var4, var3 + var5, var4 + var7, -15133166);
      float var8 = Math.min(1.0F, var6 / (var5 * 0.875F)) / 2.0F;
      this.texUvSmooth(shot(var1.pic), var3, var4, var3 + var5, var4 + var6, 0.0F, 0.5F - var8, 1.0F, 0.5F + var8, -1);
      this.fill(var3, var4 + var6 - 2.0F, var3 + var5, var4 + var6, -2307672);
      this.outline(var3, var4, var3 + var5, var4 + var7, 1.0F, -10858432);
      this.fill(var3, var4, var3 + 32.0F, var4 + 32.0F, -2307672);
      this.textMid(Integer.toString(var2 + 1), var3 + 16.0F, var4 + 16.0F, 17.0F, -15462132, 1);
      String var9 = var1.t.toUpperCase(Locale.ROOT);
      this.textMid(var9, var3 + 14.0F, var4 + var6 + 22.0F, Math.min(16.0F, 16.0F * (var5 - 28.0F) / this.tw(var9, 16.0F)), -857381, 0);
      List var10 = this.pwrap(var1.d, 13.5F, var5 - 28.0F);

      for (int var11 = 0; var11 < var10.size(); var11++) {
         this.ptext((String)var10.get(var11), var3 + 14.0F, var4 + var6 + 38.0F + var11 * 19, 13.5F, -3160652, 0);
      }
   }

   private static ResourceLocation shot(String var0) {
      return SHOTS.computeIfAbsent(var0, var0x -> new ResourceLocation("flpv", "textures/gui/faq/" + var0x + ".jpg"));
   }

   private void picture(String var1, boolean var2, float var3, float var4, float var5, float var6) {
      if (!var1.equals(this.picShown)) {
         this.picShown = var1;
         this.picAt = this.time;
      }

      float var7 = (float)(this.time - this.picAt);
      float var8 = Math.min(1.0F, var7 / 0.3F);
      float var9 = Math.min(1.0F, var7 / 9.0F);
      float var10 = 1.0F + 0.045F * var9 * var9 * (3.0F - 2.0F * var9);
      float var11 = Math.min(1.0F, (var6 - var4) / ((var5 - var3) * 416.0F / 1440.0F));
      float var12 = 1.0F / var10;
      float var13 = var11 / var10;
      float var14 = (1.0F - var12) * 0.5F;
      float var15 = (1.0F - var13) * 0.35F;
      this.fill(var3, var4, var5, var6, -15133166);
      this.texUvSmooth(FaqPictures.texture(var1, var2), var3, var4, var5, var6, var14, var15, var14 + var12, var15 + var13, alpha(-1, var8));
      this.fill(var3, var6 - 2.0F, var5, var6, -2307672);
      this.outline(var3, var4, var5, var6, 1.0F, -10858432);

      for (FaqPictures.Tag var17 : FaqPictures.tags(var1, var2)) {
         float var18 = var3 + (var5 - var3) * (var17.u() - var14) / var12;
         float var19 = var4 + (var6 - var4) * (var17.v() - var15) / var13;
         float var20 = this.tw(var17.label(), 12.0F) + 20.0F;
         float var21 = 23.0F;
         float var22 = Math.max(var3 + 8.0F, Math.min(var5 - 8.0F - var20, var18 - var20 / 2.0F));
         float var23 = Math.max(var4 + 8.0F, var19 - var21 - 8.0F) - 5.0F * (1.0F - var8);
         this.fill(var22, var23, var22 + var20, var23 + var21, alpha(-435418617, var8));
         this.fill(var22, var23 + var21 - 2.0F, var22 + var20, var23 + var21, alpha(-2307672, var8));
         this.textMid(var17.label(), var22 + var20 / 2.0F, var23 + var21 / 2.0F - 1.0F, 12.0F, alpha(-857381, var8), 1);
         this.diamond(var18, var23 + var21 + 6.0F, 3.0F, alpha(-2307672, var8));
      }
   }

   private static int alpha(int var0, float var1) {
      return Math.round((var0 >>> 24) * var1) << 24 | var0 & 16777215;
   }

   private void layout(String var1, float var2) {
      this.laidFor = this.selected;
      this.laidW = var2;
      this.laid.clear();
      float var3 = 0.0F;

      for (String var7 : var1.split("\n")) {
         String var8 = var7.trim();
         if (var8.isEmpty()) {
            var3 += 13.0F;
         } else {
            byte var9 = 0;
            String var10 = null;
            float var11 = 0.0F;
            if (!var8.startsWith("•") && !var8.startsWith("- ")) {
               Matcher var12 = Pattern.compile("^(\\d{1,2})[.)]\\s+").matcher(var8);
               if (var12.find()) {
                  var10 = var12.group(1) + ".";
                  var8 = var8.substring(var12.end());
                  var11 = 30.0F;
               }
            } else {
               var9 = 1;
               var8 = var8.substring(1).trim();
               var11 = 22.0F;
            }

            List<String[]> var28 = colour(var8);
            ArrayList<List<String[]>> var13 = new ArrayList<>();
            ArrayList<String[]> var14 = new ArrayList<>();
            StringBuilder var15 = new StringBuilder();

            for (String[] var17 : var28) {
               String var18 = var15.isEmpty() ? var17[0] : var15 + " " + var17[0];
               if (!var14.isEmpty() && this.ptw(var18, 16.5F) > var2 - var11) {
                  var13.add(var14);
                  var14 = new ArrayList();
                  var15.setLength(0);
                  var18 = var17[0];
               }

               var14.add(var17);
               var15.setLength(0);
               var15.append(var18);
            }

            if (!var14.isEmpty()) {
               var13.add(var14);
            }

            boolean var29 = true;

            for (List<String[]> var31 : var13) {
               ArrayList var19 = new ArrayList();
               StringBuilder var20 = new StringBuilder();
               StringBuilder var21 = new StringBuilder();
               int var22 = 0;
               float var23 = 0.0F;

               for (String[] var25 : var31) {
                  int var26 = (int)Long.parseLong(var25[1], 16);
                  String var27 = var20.length() == 0 ? "" : var20 + " ";
                  if (var21.length() > 0 && var26 == var22) {
                     var21.append(' ').append(var25[0]);
                  } else {
                     if (var21.length() > 0) {
                        var19.add(new FaqApp.Run(var21.toString(), var23, var22));
                     }

                     var21.setLength(0);
                     var21.append(var25[0]);
                     var22 = var26;
                     var23 = this.ptw(var27, 16.5F);
                  }

                  var20.setLength(0);
                  var20.append(var27).append(var25[0]);
               }

               if (var21.length() > 0) {
                  var19.add(new FaqApp.Run(var21.toString(), var23, var22));
               }

               this.laid.add(new FaqApp.Line(var3, var11, var19, var29 ? var9 : 0, var29 ? var10 : null));
               var29 = false;
               var3 += 26.0F;
            }

            var3 += 6.0F;
         }
      }

      this.laidH = var3;
   }

   private static List<String[]> colour(String var0) {
      String[] var1 = var0.split(" +");
      int[] var2 = new int[var1.length];
      boolean var3 = false;

      for (int var4 = 0; var4 < var1.length; var4++) {
         String var5 = var1[var4];
         String var6 = var5.replaceAll("^[(«\"„]+|[)»\".,:;!?]+$", "");
         int var7 = -3160652;
         if (var5.contains("«")) {
            var3 = true;
         }

         if (var3) {
            var7 = -1457542;
         } else if (var6.startsWith("/") && var6.length() > 1) {
            var7 = -857381;
         } else if (var6.equals("$") || var6.endsWith("$") || var6.equals("%") || var6.matches("[+\\-–]?\\d[\\d\\s.,–-]*%")) {
            var7 = -1457542;
         } else if (var6.equals("FP") || var6.startsWith("коин")) {
            var7 = -1457542;
         } else if (TERMS.contains(var6)) {
            var7 = -857381;
         } else if (!var6.matches("[A-Z]") && (var6.length() <= 1 || !KEYS.contains(var6))) {
            if (var4 == 0 && var5.endsWith(":")) {
               var7 = -857381;
            } else if (var6.matches("[+\\-–]?\\d[\\d.,–-]*")) {
               var7 = -857381;
            }
         } else {
            var7 = -1457542;
         }

         if (var5.contains("»")) {
            var3 = false;
         }

         var2[var4] = var7;
      }

      for (int var8 = 1; var8 < var1.length; var8++) {
         String var10 = var1[var8].replaceAll("[.,:;!?)]+$", "");
         if ((var10.equals("$") || var10.equals("%")) && var1[var8 - 1].matches("[+\\-–]?[\\d.,–-]+")) {
            var2[var8 - 1] = -1457542;
         }
      }

      ArrayList var9 = new ArrayList(var1.length);

      for (int var11 = 0; var11 < var1.length; var11++) {
         if (!var1[var11].isEmpty()) {
            if (var11 > 0 && !var9.isEmpty() && var1[var11].matches("[$%][.,:;!?)]*") && var1[var11 - 1].matches("[(+\\-–]*[\\d.,–-]+")) {
               String[] var10000 = (String[])var9.get(var9.size() - 1);
               var10000[0] = var10000[0] + " " + var1[var11];
            } else {
               var9.add(new String[]{var1[var11], Integer.toHexString(var2[var11])});
            }
         }
      }

      return var9;
   }

   private record Line(float y, float indent, List<FaqApp.Run> runs, int bullet, String number) {
   }

   private record Run(String text, float x, int color) {
   }
}
