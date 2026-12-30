package com.flpv.client.gui.rp;

import com.flpv.client.gui.rp.paper.PaperBook;
import com.flpv.client.gui.rp.paper.PaperPhoto;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVRankIcons;
import com.flpv.client.ui.FLPVSignatureRenderer;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.data.PromotionData;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVPromotionSignC2SPacket;
import com.fpsvo.client.intro.IntroUi;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public class FLPVReportBookScreen extends PaperBook {
   private static final int NORMS = 0;
   private static final int DOSSIER = 1;
   private static final int YELLOW = 1441843516;
   private UUID ownerUuid;
   private String ownerName;
   private boolean isSelf;
   private PromotionData.PromotionView view;
   private FLPVDossierPage dossier;
   private boolean dossierOnly;
   private Screen parent;
   private int selected;
   private String note = "";
   private long noteUntil;
   private final Map<String, Long> events = new HashMap<>();
   private final Set<String> heard = new HashSet<>();
   private final Map<String, List<int[]>> pens = new HashMap<>();

   public FLPVReportBookScreen(PromotionData.PromotionView var1) {
      super("Отчётная книга");
      this.view = var1;
      Minecraft var2 = Minecraft.getInstance();
      FLPVSoldierCard var3 = this.card();
      this.ownerName = var1 != null && var1.playerName() != null ? var1.playerName() : (var2.player != null ? var2.player.getGameProfile().getName() : "Боец");
      this.isSelf = var2.player == null
         || (var3 != null ? var3.uuid().equals(var2.player.getUUID()) : var2.player.getGameProfile().getName().equalsIgnoreCase(this.ownerName));
      this.ownerUuid = var3 != null ? var3.uuid() : (this.isSelf && var2.player != null ? var2.player.getUUID() : null);
      this.pickFirst();
   }

   public FLPVReportBookScreen(UUID var1, String var2, int var3, String var4, int var5, String var6, boolean var7, String var8) {
      super("Отчётная книга");
      this.ownerUuid = var1;
      this.ownerName = var2 != null && !var2.isBlank() ? var2 : "Боец";
      this.isSelf = var7;
   }

   public static void openDossier(String var0, String var1) {
      UUID var2;
      try {
         var2 = UUID.fromString(var0);
      } catch (IllegalArgumentException var5) {
         return;
      }

      Minecraft var3 = Minecraft.getInstance();
      FLPVReportBookScreen var4 = new FLPVReportBookScreen(var2, var1, 0, "", 0, "", var3.player != null && var2.equals(var3.player.getUUID()), "");
      var4.dossierOnly = true;
      var4.parent = var3.screen;
      var4.dossier = new FLPVDossierPage(var0);
      var4.spread = 1;
      var3.setScreen(var4);
   }

   public void showPage(int var1) {
      if (var1 == 1 && this.dossier == null) {
         this.dossier = new FLPVDossierPage(this.isSelf ? "" : this.ownerName);
      }

      this.go(var1);
   }

   public void selectForTests(int var1) {
      this.selected = var1;
   }

   private FLPVSoldierCard card() {
      return this.view != null && this.view.book() != null ? this.view.book().card() : null;
   }

   private void pickFirst() {
      List var1 = this.tasks();

      for (int var2 = 0; var2 < var1.size(); var2++) {
         if (!((PromotionData.TaskView)var1.get(var2)).complete()) {
            this.selected = var2;
            return;
         }
      }
   }

   public void update(PromotionData.PromotionView var1) {
      FLPVSoldierCard var2 = this.card();
      FLPVSoldierCard var3 = var1 != null && var1.book() != null ? var1.book().card() : null;
      if (!this.dossierOnly && var1 != null && (var2 == null || var3 == null || var2.uuid().equals(var3.uuid()))) {
         long var4 = System.currentTimeMillis();
         HashMap var6 = new HashMap();
         if (this.view != null && this.view.tasks() != null) {
            for (PromotionData.TaskView var8 : this.view.tasks()) {
               var6.put(var8.id(), var8);
            }
         }

         for (PromotionData.TaskView var11 : var1.tasks()) {
            PromotionData.TaskView var9 = (PromotionData.TaskView)var6.get(var11.id());
            if (var9 != null) {
               if (var11.complete() && !var9.complete()) {
                  this.mark("done " + var11.id(), var4 + 500L);
               }

               if (var11.current() > var9.current() && "SIGNATURES".equalsIgnoreCase(var11.typeName())) {
                  this.mark("sign " + var11.id() + " " + (var11.current() - 1), var4);
               }
            }
         }

         if (this.view != null && !this.view.readyForPromotion() && var1.readyForPromotion()) {
            this.mark("ready", var4 + 900L);
         }

         if (this.view != null && this.view.rankLevel() != var1.rankLevel()) {
            this.shown = var4;
            this.events.clear();
            this.heard.clear();
         }

         this.view = var1;
      }
   }

   private void mark(String var1, long var2) {
      this.events.put(var1, var2);
      this.heard.remove(var1);
   }

   private float at(String var1, int var2, long var3) {
      Long var5 = this.events.get(var1);
      return var5 != null ? PaperUi.part(var5, 0L, var3) : PaperUi.part(this.shown, 220L + var2 * 90L, var3);
   }

   private void knock(String var1, float var2) {
      if (var2 >= 0.6F && this.heard.add(var1) && (this.events.containsKey(var1) || this.heard.size() < 4)) {
         PaperUi.stampSound();
      }
   }

   private boolean pmcView() {
      return this.view != null && "ЧВК".equals(this.view.rankTag());
   }

   private List<PromotionData.TaskView> tasks() {
      return this.view != null && this.view.tasks() != null ? this.view.tasks() : List.of();
   }

   @Override
   protected PaperBook.Mark[] marks() {
      PaperBook.Mark var1 = new PaperBook.Mark("Досье", -5951446, 1, () -> this.showPage(1));
      return this.dossierOnly ? new PaperBook.Mark[]{var1} : new PaperBook.Mark[]{new PaperBook.Mark("Нормативы", -8623541, 0, () -> this.showPage(0)), var1};
   }

   @Override
   protected boolean marked(PaperBook.Mark var1) {
      return var1.spread() == this.spread;
   }

   @Override
   protected int coverColor() {
      return -12966375;
   }

   private String sideWord() {
      FLPVSoldierCard var1 = this.card();
      FLPVDossierPage.State var2 = FLPVDossierPage.state();
      String var3 = var1 != null
         ? var1.faction()
         : (this.dossierOnly && var2 != null ? var2.faction : (this.view != null && this.view.factionLabel() != null ? this.view.factionLabel() : ""));
      return sideWord(var3);
   }

   static String sideWord(String var0) {
      String var1 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      return var1.contains("ЧВК")
         ? "ЧВК"
         : (!var1.contains("НАТО") && !var1.contains("США") ? (!var1.contains("РОСС") && !var1.equals("РФ") ? "ТАВРИДА" : "РОССИЯ") : "НАТО");
   }

   @Override
   protected void cover(FLPVPixelCanvas var1) {
      this.coverText(var1, new String[]{"Отчётная", "книга"}, "военнослужащего", "ВООРУЖЁННЫЕ СИЛЫ", this.sideWord());
   }

   @Override
   protected void page(FLPVPixelCanvas var1, int var2, boolean var3) {
      if (var2 == 1) {
         if (this.dossier != null) {
            if (var3) {
               this.dossier.left(this, var1, PaperPhoto.of(this.ownerUuid, this.ownerName), this.ownerName);
            } else {
               this.dossier.right(this, var1);
            }
         }
      } else {
         if (var3) {
            this.soldier(var1);
         } else if (this.pmcView()) {
            this.noRanks(var1);
         } else {
            this.norms(var1);
         }
      }
   }

   private void photo(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, float var6) {
      photo(var1, PaperPhoto.of(this.ownerUuid, this.ownerName), var2, var3, var4, var5, var6, this.in(0));
   }

   static void photo(FLPVPixelCanvas var0, PaperPhoto var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      float var8 = 1.0F + 0.12F * (1.0F - var7);
      float var9 = var0.alpha;
      var0.alpha = var9 * Mth.clamp(var7 * 2.0F, 0.0F, 1.0F);
      PaperUi.push(var0, var2 + var4 / 2.0F, var3 + var5 / 2.0F, var8, var8, var6 * var7);
      PaperUi.shadow(var0, var2, var3, var4, var5, 1.0F, 0.45F);
      var0.rect(var2, var3, var4, var5, -263951);
      var1.draw(var0, var2 + 3.0F, var3 + 3.0F, var4 - 6.0F, var5 - 6.0F);
      PaperUi.pop(var0);
      var0.alpha = var9;
   }

   private void soldier(FLPVPixelCanvas var1) {
      FLPVSoldierCard var2 = this.card();
      var1.text("Отчётная книга", 102.0F, 47.0F, 18.0F, 12.0F, -13949925);
      this.photo(var1, 101.0F, 74.0F, 78.0F, 96.0F, -1.8F);
      String var3 = this.view == null ? "" : (this.pmcView() ? "Боец ЧВК" : this.view.rankName());
      String var4 = var2 != null && !var2.unit().isEmpty()
         ? var2.unit()
         : (
            this.view != null && this.view.unitName() != null && this.view.unitTag() != null && !this.view.unitTag().isBlank()
               ? PaperUi.sentence(this.view.unitName())
               : ""
         );
      PaperUi.field(var1, "Боец", var2 != null ? var2.fullName() : this.ownerName, 189.0F, 74.0F, 113.0F, this.in(1));
      PaperUi.field(var1, "Звание", var3, 189.0F, 101.0F, 113.0F, this.in(2));
      PaperUi.field(var1, "Подразделение", var4.isEmpty() ? "Без подразделения" : var4, 189.0F, 128.0F, 113.0F, this.in(3));
      if (var2 != null) {
         var1.text("№ " + var2.number(), 189.0F, 155.0F, 12.0F, 6.4F, -9148337);
      }

      if (!this.pmcView() && this.view != null) {
         float var5 = this.in(5);
         float var6 = var1.alpha;
         var1.alpha = var6 * var5;
         boolean var7 = this.view.maxRank();
         rankIcon(var1, this.view.rankLevel(), 104.0F, 188.0F, 22.0F);
         if (!var7) {
            rankIcon(var1, this.view.nextRankLevel(), 278.0F, 188.0F, 22.0F);
         }

         var1.text(var7 ? "Высшее звание" : "Аттестация на звание", 136.0F, 187.0F, 10.0F, 6.2F, -9148337);
         PaperUi.line(var1, var7 ? this.view.rankName() : this.view.nextRankName(), 136.0F, 197.0F, 136.0F, 14.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -13949925);
         int var8 = 0;
         int var9 = this.tasks().size();

         for (PromotionData.TaskView var11 : this.tasks()) {
            if (var11.complete()) {
               var8++;
            }
         }

         var1.alpha = var6;
         var1.hLine(102.0F, 224.0F, 200.0F, -4609140);
         if (var9 > 0) {
            float var12 = (float)var8 / var9 * PaperUi.ease(this.in(7, 700L));
            if (var12 > 0.0F) {
               var1.rect(102.0F, 223.0F, 200.0F * var12, 1.6F, -12617163);
            }
         }

         if (this.view.readyForPromotion() && !var7) {
            float var13 = this.at("ready", 9, 380L);
            PaperUi.word(var1, "ГОТОВ К ПОВЫШЕНИЮ", 214.0F, 209.0F, 9.0F, -5.0F, -12617163, var13);
            this.knock("ready", var13);
         }
      }

      this.reprimands(var1);
   }

   private static void rankIcon(FLPVPixelCanvas var0, int var1, float var2, float var3, float var4) {
      ResourceLocation var5 = var1 <= 0 ? null : FLPVRankIcons.forRankIndex(var1);
      if (var5 != null) {
         var0.texture(var5, var2, var3, var4, var4, -1);
      } else {
         PaperUi.box(var0, var2 + 4.0F, var3 + var4 / 2.0F - 1.0F, var4 - 8.0F, 2.0F, 1.0F, 0, 0, -4609140);
      }
   }

   private void reprimands(FLPVPixelCanvas var1) {
      List var2 = this.view != null && this.view.book() != null ? this.view.book().reprimands() : List.of();
      var1.text("Выговоры", 102.0F, 237.0F, 10.0F, 6.4F, -9148337);

      for (int var3 = 0; var3 < 3; var3++) {
         float var4 = 102.0F + var3 * 68.0F;
         float var5 = 64.0F;
         if (var3 >= var2.size()) {
            PaperUi.dashed(var1, var4, 251.0F, var5, 48.0F, PaperUi.a(10984062, 0.75F));
            var1.text("чисто", var4, 251.0F, var5, 48.0F, FLPVPixelCanvas.Align.CENTER, 7.4F, -5793154);
         } else {
            float var6 = this.at("rep " + var3, 7 + var3, 380L);
            float var7 = PaperUi.slam(var6);
            float var8 = var1.alpha;
            if (!(var6 <= 0.0F)) {
               var1.alpha = var8 * Mth.clamp(var6 * 2.2F, 0.0F, 1.0F);
               PaperUi.push(var1, var4 + var5 / 2.0F, 275.0F, var7, var7, var3 % 2 == 0 ? -1.2F : 1.0F);
               PaperUi.box(var1, var4, 251.0F, var5, 48.0F, 0.8F, Math.max(1, Math.round(var1.k * 0.9F)), -5951446, PaperUi.a(10825770, 0.05F));
               List var9 = PaperUi.wrap(var1, ((FLPVSoldierCard.Reprimand)var2.get(var3)).reason(), 6.2F, var5 - 8.0F, 3);
               float var10 = 251.0F + (48 - var9.size() * 8 - 9) / 2.0F;

               for (int var11 = 0; var11 < var9.size(); var11++) {
                  var1.text(
                     (String)var9.get(var11),
                     var4,
                     var10 + var11 * 8,
                     var5,
                     8.0F,
                     FLPVPixelCanvas.Align.CENTER,
                     PaperUi.fit(var1, (String)var9.get(var11), 6.2F, var5 - 6.0F),
                     -5951446
                  );
               }

               var1.text(
                  PaperUi.date(PaperUi.SHORT, ((FLPVSoldierCard.Reprimand)var2.get(var3)).ts()),
                  var4,
                  var10 + var9.size() * 8 + 1.0F,
                  var5,
                  8.0F,
                  FLPVPixelCanvas.Align.CENTER,
                  6.0F,
                  PaperUi.a(10825770, 0.8F)
               );
               PaperUi.pop(var1);
               var1.alpha = var8;
               if (this.over(var4, 251.0F, var5, 48.0F)) {
                  this.tip(
                     "Выписал "
                        + ((FLPVSoldierCard.Reprimand)var2.get(var3)).by()
                        + ", "
                        + PaperUi.date(PaperUi.MOMENT, ((FLPVSoldierCard.Reprimand)var2.get(var3)).ts())
                        + ". "
                        + ((FLPVSoldierCard.Reprimand)var2.get(var3)).reason()
                  );
               }
            }
         }
      }
   }

   private void noRanks(FLPVPixelCanvas var1) {
      var1.text("Нормативы", 338.0F, 47.0F, 18.0F, 11.0F, -13949925);
      float var2 = PaperUi.text(var1, "У участников ЧВК нет званий, нормативов и повышений.", 338.0F, 74.0F, 200.0F, 8.0F, 12.0F, 3, -13949925);
      PaperUi.text(var1, "Вы служите по контракту своей компании.", 338.0F, var2 + 6.0F, 200.0F, 7.0F, 11.0F, 3, -9148337);
      float var3 = this.in(6, 380L);
      PaperUi.word(var1, "ПО КОНТРАКТУ", 438.0F, 170.0F, 13.0F, -8.0F, -13676657, var3);
      this.knock("contract", var3);
   }

   private static boolean signed(PromotionData.TaskView var0) {
      return "SIGNATURES".equalsIgnoreCase(var0.typeName());
   }

   private static String amount(PromotionData.TaskView var0) {
      return "TIMER_IN_ZONE".equalsIgnoreCase(var0.typeName())
         ? fmtTime(var0.current()) + " из " + fmtTime(var0.required())
         : var0.current() + " из " + var0.required();
   }

   private void norms(FLPVPixelCanvas var1) {
      List var2 = this.tasks();
      var1.text("Нормативы", 338.0F, 47.0F, 18.0F, 11.0F, -13949925);
      if (var2.isEmpty()) {
         PaperUi.text(
            var1,
            this.view == null
               ? "Книга ещё не заполнена: данные не пришли с сервера."
               : (this.view.maxRank() ? "Высшее звание получено, нормативов больше нет." : "Нормативов нет."),
            338.0F,
            74.0F,
            200.0F,
            7.6F,
            12.0F,
            3,
            -9148337
         );
      } else {
         this.selected = Mth.clamp(this.selected, 0, var2.size() - 1);
         int var3 = 0;

         for (PromotionData.TaskView var5 : (List<PromotionData.TaskView>)var2) {
            if (var5.complete()) {
               var3++;
            }
         }

         var1.text("готово " + var3 + " из " + var2.size(), 338.0F, 48.0F, 200.0F, 16.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, -9148337);
         float var23 = 196.0F;
         float var24 = 21.0F;
         float var6 = 19.0F;
         boolean[] var7 = new boolean[var2.size()];
         int var8 = 0;

         for (int var9 = 0; var9 < 2; var9++) {
            for (int var10 = 0; var10 < var2.size(); var10++) {
               if (!var7[var10]
                  && signed((PromotionData.TaskView)var2.get(var10))
                  && var9 == 0 == (var10 == this.selected)
                  && !((var8 + 1) * var24 + var2.size() * var6 > var23)) {
                  var7[var10] = true;
                  var8++;
               }
            }
         }

         float var25 = Math.min(27.0F, (var23 - var8 * var24) / var2.size());
         float var26 = 68.0F;

         for (int var11 = 0; var11 < var2.size(); var11++) {
            PromotionData.TaskView var12 = (PromotionData.TaskView)var2.get(var11);
            int var13 = var11;
            float var14 = this.in(var11 + 1);
            float var15 = var25 + (var7[var11] ? var24 : 0.0F);
            float var16 = var1.alpha;
            boolean var17 = this.zone(333.0F, var26, 210.0F, var15, () -> this.choose(var13));
            float var18 = IntroUi.hover("norm" + var11, var17 || var11 == this.selected);
            var1.alpha = var16 * var14;
            if (var11 == this.selected) {
               float var19 = Math.min(150.0F, var1.textWidth(var12.title(), 8.4F) + 10.0F) * PaperUi.ease(var18);
               PaperUi.box(var1, 352.0F, var26 + var25 / 2.0F - 5.5F, var19, 11.0F, 2.0F, 0, 0, 1441843516);
            } else if (var18 > 0.0F) {
               var1.rect(333.0F, var26, 210.0F, var15, PaperUi.a(7628879, 0.08F * var18));
            }

            int var27 = var12.complete() ? -12617163 : -9148337;
            float var20 = var12.complete() ? this.at("done " + var12.id(), var11, 420L) : 0.0F;
            PaperUi.box(
               var1, 338.0F, var26 + var25 / 2.0F - 6.0F, 12.0F, 12.0F, 0.6F, Math.max(1, Math.round(var1.k * 0.55F)), var20 > 0.0F ? var27 : -9148337, 0
            );
            PaperUi.tick(var1, 339.5F, var26 + var25 / 2.0F - 5.0F, 9.0F, -12617163, Mth.clamp(var20 * 1.6F, 0.0F, 1.0F));
            PaperUi.line(var1, var12.title(), 356.0F, var26, var12.complete() ? 122.0F : 134.0F, var25, FLPVPixelCanvas.Align.LEFT, 8.4F, -13949925);
            if (var12.complete()) {
               PaperUi.word(var1, "ЗАЧТЕНО", 512.0F, var26 + var25 / 2.0F, 7.6F, var11 % 2 == 0 ? -7.0F : 5.0F, -12617163, var20);
               this.knock("done " + var12.id(), var20);
            } else {
               var1.text(amount(var12), 338.0F, var26, 200.0F, var25, FLPVPixelCanvas.Align.RIGHT, 7.6F, -11253452);
            }

            var1.alpha = var16;
            if (var7[var11]) {
               this.signatures(var1, var12, var11, var26 + var25 - 3.0F);
            }

            float var21 = var26 + var15;
            var1.hLine(338.0F, var21, 200.0F, -4609140);
            if (!var12.complete() && var12.required() > 0) {
               float var22 = 200.0F * Math.min(1.0F, (float)var12.current() / var12.required()) * PaperUi.ease(this.in(var11 + 4, 600L));
               if (var22 > 0.0F) {
                  var1.rect(338.0F, var21 - 0.6F, var22, 1.4F, PaperUi.a(3100559, 0.75F));
               }
            }

            var26 = var21;
         }

         this.details(var1, (PromotionData.TaskView)var2.get(this.selected));
      }
   }

   private void choose(int var1) {
      List var2 = this.tasks();
      if (var1 < var2.size()) {
         this.selected = var1;
         click();
         PromotionData.TaskView var3 = (PromotionData.TaskView)var2.get(var1);
         if (this.isSelf && !var3.complete() && var3.id() != null) {
            AppsClient.send("path", 1, var1x -> var1x.writeUtf(var3.id(), 60));
         }
      }
   }

   private void signatures(FLPVPixelCanvas var1, PromotionData.TaskView var2, int var3, float var4) {
      List var5 = this.tasks();
      List var6 = List.of();
      if (this.view.book() != null && var3 < this.view.book().signers().size() && this.view.book().signers().size() == var5.size()) {
         var6 = this.view.book().signers().get(var3);
      }

      int var7 = Math.min(5, Math.max(1, var2.required()));
      int var8 = Math.min(var2.current(), var2.required());
      int var9 = Math.max(0, Math.min(var8, var2.required()) - (var8 >= var2.required() ? var7 : var7 - 1));
      var9 = Math.min(var9, Math.max(0, var2.required() - var7));
      float var10 = 33.0F;

      for (int var11 = 0; var11 < var7; var11++) {
         int var12 = var9 + var11;
         float var13 = 356.0F + var11 * (var10 + 3.6F);
         var1.hLine(var13, var4 + 14.0F, var10, -9148337);
         if (var12 >= var8) {
            if (this.over(var13, var4, var10, 22.0F)) {
               this.tip(
                  "Здесь распишется "
                     + (var2.requiredSignerLabel() != null && !var2.requiredSignerLabel().isBlank() ? var2.requiredSignerLabel() : "старший по званию")
               );
            }
         } else {
            int var14 = var6.size() - (var8 - var12);
            FLPVSoldierCard.Signer var15 = var14 >= 0 && var14 < var6.size() ? (FLPVSoldierCard.Signer)var6.get(var14) : null;
            float var16 = this.at("sign " + var2.id() + " " + var12, var3 + var11 + 1, 620L);
            if (var16 > 0.0F && var16 < 1.0F && this.heard.add("pen " + var2.id() + var12)) {
               PaperUi.sound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.6F, 0.25F);
            }

            PaperUi.signature(var1, this.pen(var15, var2.id() + var12), var13 + 2.0F, var4 - 1.0F, var10 - 4.0F, 14.0F, 0.5F, -14404257, var16);
            if (var15 != null) {
               PaperUi.line(var1, var15.name(), var13, var4 + 14.5F, var10, 7.0F, FLPVPixelCanvas.Align.CENTER, 4.8F, PaperUi.a(7628879, var16));
            }

            if (this.over(var13, var4, var10, 22.0F)) {
               this.tip(var15 == null ? "Подпись засчитана" : var15.name() + ", " + PaperUi.date(PaperUi.MOMENT, var15.ts()));
            }
         }
      }

      if (var9 > 0) {
         var1.text("и ещё " + var9, 356.0F + var7 * (var10 + 3.6F) - 34.0F, var4 - 10.0F, 34.0F, 8.0F, FLPVPixelCanvas.Align.RIGHT, 5.4F, -9148337);
      }
   }

   private List<int[]> pen(FLPVSoldierCard.Signer var1, String var2) {
      String var3 = var1 == null ? var2 : var1.name();
      return this.pens.computeIfAbsent(var3, var2x -> {
         List var3x = var1 == null ? List.of() : FLPVSignatureRenderer.decode(var1.signature());
         return var3x.isEmpty() ? PaperUi.flourish(var3) : var3x;
      });
   }

   private void details(FLPVPixelCanvas var1, PromotionData.TaskView var2) {
      boolean var3 = !this.isSelf && signed(var2) && !var2.complete();
      String var4 = this.isSelf && !var2.complete() ? markKindFor(var2) : "";
      String var5 = var2.complete()
         ? "Норматив зачтён."
         : (
            this.isSelf
               ? this.getTaskDescription(var2) + " " + hintFor(var2)
               : (var3 ? "Проверьте, что боец выполнил норматив, и распишитесь." : this.getTaskDescription(var2))
         );
      boolean var6 = var3 || !var4.isEmpty();
      PaperUi.text(var1, var5, 338.0F, 268.0F, 200.0F, 6.3F, 8.2F, var6 ? 3 : 5, -9148337);
      if (var6) {
         String var7 = var3 ? "Расписаться" : "Показать на карте: " + markLabel(var4);
         float var8 = Math.min(130.0F, var1.textWidth(var7, 7.4F) + 20.0F);
         boolean var9 = this.zone(338.0F, 297.0F, var8, 19.0F, () -> {
            click();
            if (var3) {
               FLPVNetwork.sendToServerSafe(new FLPVPromotionSignC2SPacket(this.ownerName, var2.id()));
            } else {
               AppsClient.send("nav", 1, var1xx -> var1xx.writeUtf(var4, 24));
            }

            this.note = var3 ? "Подпись отправлена" : "Метка стоит, смотрите миникарту";
            this.noteUntil = System.currentTimeMillis() + 4000L;
         });
         PaperUi.button(var1, "norm button", var7, 338.0F, 297.0F, var8, 19.0F, var9, var3 ? -13676657 : -12966375, -594986);
         if (System.currentTimeMillis() < this.noteUntil) {
            PaperUi.line(var1, this.note, 338.0F + var8 + 7.0F, 297.0F, 200.0F - var8 - 7.0F, 19.0F, FLPVPixelCanvas.Align.LEFT, 6.4F, -12617163);
         }
      }
   }

   @Override
   protected void unfocus() {
      if (this.dossier != null) {
         this.dossier.unfocus();
      }
   }

   public boolean charTyped(char var1, int var2) {
      return this.spread == 1 && this.dossier != null && this.dossier.typed(var1) || super.charTyped(var1, var2);
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.spread == 1 && this.dossier != null && this.dossier.key(var1)) {
         return true;
      } else if (this.dossierOnly || var1 != 258 && var1 != 263 && var1 != 262) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.showPage(1 - this.spread);
         return true;
      }
   }

   @Override
   protected boolean closeKey(int var1) {
      return super.closeKey(var1) || var1 == 79;
   }

   @Override
   protected void gone() {
      if (this.parent != null && this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      } else {
         super.gone();
      }
   }

   boolean place(float var1, float var2, float var3, float var4, Runnable var5) {
      return this.zone(var1, var2, var3, var4, var5);
   }

   boolean on(float var1, float var2, float var3, float var4) {
      return this.over(var1, var2, var3, var4);
   }

   void word(String var1) {
      this.tip(var1);
   }

   float line(int var1) {
      return this.in(var1);
   }

   long since() {
      return this.shown;
   }

   private static String taskKey(PromotionData.TaskView var0) {
      String var1 = var0.id() == null ? "" : var0.id().toLowerCase(Locale.ROOT);
      int var2 = var1.indexOf(95);
      return var2 >= 0 && var1.startsWith("r") ? var1.substring(var2 + 1) : var1;
   }

   private static String markKindFor(PromotionData.TaskView var0) {
      String var1 = taskKey(var0);

      return switch (var1) {
         case "kpp" -> "CHECKPOINT";
         case "base_time", "unit_join" -> "BASE";
         case "hold_time", "captures", "tokens", "kills", "fight" -> "CAPTURE";
         case "weapon_issue" -> "WAREHOUSE";
         case "shifts" -> "FACTORY";
         case "ore" -> "MINE";
         case "side" -> "TRUCKER";
         case "range", "driving_exam" -> "LICENSER";
         default -> "";
      };
   }

   private static String markLabel(String var0) {
      return switch (var0) {
         case "CHECKPOINT" -> "КПП";
         case "BASE" -> "БАЗА";
         case "CAPTURE" -> "ЗАХВАТ";
         case "WAREHOUSE" -> "СКЛАД";
         case "FACTORY" -> "ЗАВОД";
         case "MINE" -> "ШАХТА";
         case "TRUCKER" -> "ДАЛЬНОБОЙ";
         case "LICENSER" -> "ЛИЦЕНЗИАР";
         default -> var0;
      };
   }

   private static String hintFor(PromotionData.TaskView var0) {
      String var1 = taskKey(var0);
      String var2 = var0.requiredSignerLabel() != null && !var0.requiredSignerLabel().isBlank() ? var0.requiredSignerLabel() : "старший по званию";
      boolean var3 = "SIGNATURES".equalsIgnoreCase(var0.typeName());
      if (!var3 || !var1.equals("tour") && !var1.equals("instruction")) {
         if (!var3 || !var1.equals("weapon_issue") && !var1.equals("driving_exam") && !var1.equals("range")) {
            if (var3) {
               return "Подписи ставит сам штаб: одна за каждые 10 минут службы, в бою за квадрат быстрее. Бойцы (" + var2 + ") могут подписать сразу.";
            } else {
               return switch (var1) {
                  case "kpp" -> "Встаньте на пост у КПП и не уходите из зоны: время засчитывается автоматически.";
                  case "base_time" -> "Находитесь на территории своей базы: время засчитывается автоматически.";
                  case "obstacle" -> "Пройдите полосу препятствий на полигоне части до конца.";
                  case "range" -> "Сдайте стрелковый норматив на стрельбище части.";
                  case "money" -> "Деньги дают служба, сдача ящиков, PAY DAY и задания фракции.";
                  case "captures" -> "Участвуйте в захвате: идите в активный квадрат и сражайтесь там.";
                  case "tokens" -> "Боевые жетоны даются за бои в квадратах захвата.";
                  case "kills" -> "Засчитываются везде: бойцы противника, мародёры, охрана вражеского конвоя.";
                  case "shifts" -> "Смену дают на заводе. Норма из 10 смен идёт в счёт, когда её оплатили.";
                  case "ore" -> "Кирка и жилы шахты: считается каждый добытый кусок.";
                  case "side" -> "Рейс, угон, лесопилка, ящики, закладки: что нравится, то и делайте.";
                  case "fight" -> "Идёт, пока вы живы и стоите в квадрате боя.";
                  case "hunt" -> "Техника врага, ящик конвоя или нейтральная поставка.";
                  case "daily" -> "Планшет, «Батлпасс», задания дня. Сделанные сегодня уже в счёте.";
                  case "service" -> "Время идёт само, пока вы в игре и не в АФК.";
                  case "hold_time" -> "Находитесь на контрольной точке во время захвата, время идёт автоматически.";
                  case "unit_join" -> "Вступите в подразделение: планшет, приложение «Подразделение».";
                  default -> "COUNTER".equalsIgnoreCase(var0.typeName()) ? "Прогресс засчитывается автоматически." : "";
               };
            }
         } else {
            return "Сдайте экзамен у лицензиара, и задание закроется само. Или подпись: " + var2 + ".";
         }
      } else {
         return "Подпись ставит " + var2 + " или сам штаб: одна за каждые 10 минут службы, в бою за квадрат быстрее.";
      }
   }

   private String getTaskDescription(PromotionData.TaskView var1) {
      if (var1.description() != null && !var1.description().isBlank()) {
         return var1.description();
      } else {
         String var2 = var1.id().toLowerCase(Locale.ROOT);
         if (var2.contains("kpp") || var2.contains("checkpoint")) {
            return "Несение службы на контрольно-пропускном пункте базы. Время нахождения на посту фиксируется сервером автоматически.";
         } else if (var2.contains("tour")) {
            return "Ознакомление со структурой части и объектами базы. Требуется получить подтверждающие подписи от сослуживцев.";
         } else {
            return !var2.contains("trial") && !var2.contains("line")
               ? "Выполнение установленного фракционного норматива для продвижения по служебной лестнице."
               : "Прохождение полосы препятствий и боевой линии испытаний. Требуется утверждение рапорта старшим офицером.";
         }
      }
   }

   private static String fmtTime(int var0) {
      int var1 = var0 / 60;
      int var2 = var0 % 60;
      return var1 + ":" + (var2 < 10 ? "0" + var2 : String.valueOf(var2));
   }
}
