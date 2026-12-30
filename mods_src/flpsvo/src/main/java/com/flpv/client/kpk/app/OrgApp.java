package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.client.patch.FLPVPatchManager;
import com.flpv.data.FLPVRanks;
import com.flpv.org.OrgFlag;
import com.flpv.org.PmcRanks;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public final class OrgApp extends OrgUi {
   private static final String[] TABS = new String[]{"Состав", "Казна", "Контракты", "Прокачка", "Подразделения", "Настройки"};
   private int tab;
   private int scroll;
   private float pollIn;
   private final AppWindow.Field fName = new AppWindow.Field("название организации", 24);
   private final AppWindow.Field fSetup = new AppWindow.Field("название ЧВК или ССО", 24);
   private final AppWindow.Field fDollars = new AppWindow.Field("доллары", 9);
   private final AppWindow.Field fMat = new AppWindow.Field("трофеи", 6);
   private static String setupType = "";
   private static String setupFlag = "f01";
   private static String setupName = "";
   private static byte[] setupCustom;
   private boolean nameLoaded;
   private String armed = "";
   private String grantUuid = "";
   private long armedAt;
   private static final int RED_DIM = -5242848;
   private static final int RED_HOT = -54742;
   private static final int QUIET = -8227222;

   public OrgApp(Runnable var1) {
      super(var1);
      OrgState.reset();
      this.fDollars.numeric = true;
      this.fMat.numeric = true;
      this.fSetup.set(setupName);
      this.request();
   }

   private void request() {
      AppsClient.send("org", 1);
      if (this.tab == 2 && OrgState.pmc()) {
         this.requestContracts();
      }

      if (this.tab == 4 && OrgState.pmc()) {
         AppsClient.send("org", 20);
      }
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         this.request();
      }

      if (OrgState.resultFresh) {
         OrgState.resultFresh = false;
         this.say(OrgState.result, OrgState.resultOk);
      }

      if (OrgState.has && (!setupName.isEmpty() || setupCustom != null)) {
         setupName = "";
         setupCustom = null;
         setupFlag = "f01";
         setupType = "";
      }

      if (OrgState.has && !this.nameLoaded) {
         this.nameLoaded = true;
         this.fName.set(OrgState.name);
      }

      if (!OrgState.has) {
         this.nameLoaded = false;
      }
   }

   private boolean twice(String var1) {
      long var2 = System.currentTimeMillis();
      if (var1.equals(this.armed) && var2 - this.armedAt < 3500L) {
         this.armed = "";
         return true;
      } else {
         this.armed = var1;
         this.armedAt = var2;
         return false;
      }
   }

   private boolean pending(String var1) {
      return var1.equals(this.armed) && System.currentTimeMillis() - this.armedAt < 3500L;
   }

   private static ResourceLocation skin(String var0) {
      try {
         UUID var1 = UUID.fromString(var0);
         ClientPacketListener var2 = Minecraft.getInstance().getConnection();
         PlayerInfo var3 = var2 == null ? null : var2.getPlayerInfo(var1);
         return var3 != null ? var3.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(var1);
      } catch (IllegalArgumentException var4) {
         return DefaultPlayerSkin.getDefaultSkin();
      }
   }

   private void head(String var1, float var2, float var3, float var4) {
      ResourceLocation var5 = skin(var1);
      this.texUv(var5, var2, var3, var2 + var4, var3 + var4, 0.125F, 0.125F, 0.25F, 0.25F, -1);
      this.texUv(var5, var2 - 1.0F, var3 - 1.0F, var2 + var4 + 1.0F, var3 + var4 + 1.0F, 0.625F, 0.125F, 0.75F, 0.25F, -1);
   }

   private static String time(int var0) {
      return var0 >= 360000 ? var0 / 3600 + " ч" : var0 / 3600 + " ч " + var0 % 3600 / 60 + " мин";
   }

   @Override
   protected void draw() {
      this.setModal(!this.grantUuid.isEmpty());
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15067630);
      if (AppsClient.outdated("org")) {
         this.header("ЧВК и ССО", "Частные военные компании и спецназ", 0.0F);
         this.versionNotice(this.W / 2.0F, this.H / 2.0F - 80.0F, Math.min(560.0F, this.W - 80.0F));
      } else {
         if (!OrgState.known) {
            this.header("ЧВК и ССО", "Частные военные компании и спецназ", 0.0F);
            this.textMid("ЗАГРУЗКА…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
         } else if (!OrgState.has) {
            this.drawSetup();
         } else {
            this.drawMain();
         }

         this.drawToast();
      }
   }

   private void drawSetup() {
      this.header("ЧВК и ССО", "Частные военные компании и спецназ", 0.0F);
      float var1 = 78.0F;
      if (!OrgState.canPmc && !OrgState.canSso) {
         float var14 = Math.min(640.0F, this.W - 60.0F);
         float var15 = (this.W - var14) / 2.0F;
         float var16 = var1 + 40.0F;
         this.panel(var15, var16, var15 + var14, var16 + 250.0F, -15265008, -13423838);
         this.textMid("У вас нет ЧВК и ССО", this.W / 2.0F, var16 + 48.0F, 25.0F, -1055018, 1);
         this.paragraph(
            "Купить ЧВК (своя военная компания до 12 бойцов) или ССО (элитный отряд) можно в приложении «Маркет». Вступить в чужую организацию можно по приглашению её командира: он зовёт через быстрое меню, вы принимаете или отклоняете.",
            var15 + 40.0F,
            var16 + 96.0F,
            16.0F,
            var14 - 80.0F,
            -6056318,
            6
         );
      } else {
         if (setupType.isEmpty() || setupType.equals("pmc") && !OrgState.canPmc || setupType.equals("sso") && !OrgState.canSso) {
            setupType = OrgState.canPmc ? "pmc" : "sso";
         }

         float var2 = Math.min(900.0F, this.W - 40.0F);
         float var3 = (this.W - var2) / 2.0F;
         float var4 = var3 + var2;
         float var6 = this.H - 18.0F;
         this.panel(var3, var1, var4, var6, -15265008, -13423838);
         this.textMid("Основание организации", var3 + 28.0F, var1 + 32.0F, 23.0F, -1055018, 0);
         this.textMid("Название и флаг можно менять потом в настройках приложения", var3 + 28.0F, var1 + 60.0F, 15.0F, -6056318, 0);
         float var7 = var3 + 28.0F;
         float var8 = var2 - 56.0F;
         float var9 = var1 + 84.0F;
         if (OrgState.canPmc && OrgState.canSso) {
            float var10 = (var8 - 12.0F) / 2.0F;
            this.typeChip("pmc", "ЧВК, частная военная компания", var7, var9, var7 + var10, var9 + 40.0F);
            this.typeChip("sso", "ССО, силы специальных операций", var7 + var10 + 12.0F, var9, var7 + var8, var9 + 40.0F);
            var9 += 52.0F;
         } else {
            this.textMid(setupType.equals("pmc") ? "ЧВК, частная военная компания" : "ССО, силы специальных операций", var7, var9 + 14.0F, 18.0F, -998837, 0);
            var9 += 36.0F;
         }

         if (setupType.equals("sso")) {
            boolean var20 = !OrgState.sideLabel.isEmpty();
            this.textMid(
               var20 ? "Подчинено фракции «" + OrgState.sideLabel + "», бойцы только из неё" : "Сначала вступите во фракцию: ССО подчинено генералу",
               var7,
               var9 + 8.0F,
               15.0F,
               var20 ? -8402566 : -2511252,
               0
            );
            var9 += 28.0F;
         } else {
            this.textMid("Набор до 12 игроков по приглашению через быстрое меню", var7, var9 + 8.0F, 15.0F, -6056318, 0);
            var9 += 28.0F;
         }

         this.textMid("Название", var7, var9 + 4.0F, 14.0F, -6056318, 0);
         this.field(this.fSetup, var7, var9 + 18.0F, var7 + var8, var9 + 60.0F, 18.0F, -1055018, -6056318, -13620959, -13423838, -998837);
         this.mark("setup_name", var7, var9 + 18.0F, var7 + var8, var9 + 60.0F);
         setupName = this.fSetup.text;
         var9 += 76.0F;
         this.textMid("Флаг", var7, var9 + 4.0F, 14.0F, -6056318, 0);
         this.flagGrid(var7, var9 + 18.0F, var8, setupFlag, var0 -> setupFlag = var0, true);
         float var21 = 2.0F * ((var8 - 70.0F) / 8.0F * 2.0F / 3.0F) + 10.0F;
         this.customFlagRow(
            var7,
            var9 + 18.0F + var21 + 14.0F,
            var8,
            "custom".equals(setupFlag),
            setupCustom,
            true,
            var0 -> setupFlag = var0,
            () -> FlagEditorApp.open(setupCustom, var0 -> {
               setupCustom = var0;
               setupFlag = "custom";
            })
         );
         float var11 = var6 - 18.0F;
         float var12 = var11 - 48.0F;
         boolean var13 = this.fSetup.text.trim().length() >= 3 && (setupType.equals("pmc") || !OrgState.sideLabel.isEmpty());
         if (var13) {
            this.btn("Основать", var4 - 28.0F - 260.0F, var12, var4 - 28.0F, var11, mix(-8402566, -16777216, 0.25F), -16777216, 20.0F, "found", () -> {
               boolean var1x = "custom".equals(setupFlag) && OrgFlag.valid(setupCustom);
               String var2x = setupType;
               String var3x = this.fSetup.text.trim();
               String var4x = var1x ? "custom" : ("custom".equals(setupFlag) ? "f01" : setupFlag);
               byte[] var5 = var1x ? setupCustom : new byte[0];
               AppsClient.send("org", 2, var4xx -> {
                  var4xx.writeUtf(var2x, 8);
                  var4xx.writeUtf(var3x, 40);
                  var4xx.writeUtf(var4x, 16);
                  var4xx.writeByteArray(var5);
               });
            });
         } else {
            this.dead("Основать", var4 - 28.0F - 260.0F, var12, var4 - 28.0F, var11, -6056318, 20.0F);
         }

         this.textMid("Название от 3 до 24 символов", var7, (var12 + var11) / 2.0F, 15.0F, -6056318, 0);
      }
   }

   private void typeChip(String var1, String var2, float var3, float var4, float var5, float var6) {
      this.choice(var2, var3, var4, var5, var6, setupType.equals(var1), 15.0F, () -> setupType = var1);
      this.mark("type_" + var1, var3, var4, var5, var6);
   }

   private void customFlagRow(float var1, float var2, float var3, boolean var4, byte[] var5, boolean var6, Consumer<String> var7, Runnable var8) {
      float var9 = 96.0F;
      float var10 = 64.0F;
      this.textMid("Свой флаг", var1, var2 + 4.0F, 14.0F, -6056318, 0);
      float var11 = var2 + 18.0F;
      boolean var12 = OrgFlag.valid(var5);
      if (var12) {
         if (var6) {
            this.click(var1 - 4.0F, var11 - 4.0F, var1 + var9 + 4.0F, var11 + var10 + 4.0F, () -> var7.accept("custom"));
         }

         if (var4) {
            this.fill(var1 - 5.0F, var11 - 5.0F, var1 + var9 + 5.0F, var11 + var10 + 5.0F, -998837);
         }

         this.drawFlag("custom", var5, var1, var11, var1 + var9, var11 + var10);
         this.mark("flag_custom", var1, var11, var1 + var9, var11 + var10);
      } else {
         this.panel(var1, var11, var1 + var9, var11 + var10, mix(-14936044, -16777216, 0.3F), -13423838);
         this.textMid("нет", var1 + var9 / 2.0F, var11 + var10 / 2.0F, 16.0F, -6056318, 1);
      }

      float var13 = var1 + var9 + 22.0F;
      this.paragraph(
         "Рисуется как нашивка: 24 × 16 клеток, 32 цвета. Виден на Tab.", var13, var11 + 8.0F, 14.0F, var3 - var9 - 22.0F - 8.0F - 240.0F, -6056318, 4
      );
      if (var6) {
         this.btn(
            var12 ? "Изменить свой флаг" : "Нарисовать флаг",
            var1 + var3 - 220.0F,
            var11 + var10 / 2.0F - 22.0F,
            var1 + var3,
            var11 + var10 / 2.0F + 22.0F,
            -14936044,
            -1055018,
            15.0F,
            "draw_flag",
            var8
         );
      } else {
         this.dead("Только командир", var1 + var3 - 220.0F, var11 + var10 / 2.0F - 22.0F, var1 + var3, var11 + var10 / 2.0F + 22.0F, -6056318, 15.0F);
      }
   }

   private void flagGrid(float var1, float var2, float var3, String var4, Consumer<String> var5, boolean var6) {
      byte var7 = 8;
      float var8 = 10.0F;
      float var9 = (var3 - var8 * (var7 - 1)) / var7;
      float var10 = var9 * 2.0F / 3.0F;

      for (int var11 = 0; var11 < FLAGS.length; var11++) {
         float var12 = var1 + var11 % var7 * (var9 + var8);
         float var13 = var2 + var11 / var7 * (var10 + var8);
         String var14 = FLAGS[var11].id();
         boolean var15 = var14.equals(var4);
         if (var6) {
            this.click(var12 - 4.0F, var13 - 4.0F, var12 + var9 + 4.0F, var13 + var10 + 4.0F, () -> var5.accept(var14));
         }

         if (var15) {
            this.fill(var12 - 5.0F, var13 - 5.0F, var12 + var9 + 5.0F, var13 + var10 + 5.0F, -998837);
         }

         this.drawFlag(var14, var12, var13, var12 + var9, var13 + var10);
         if (!var6 && !var15) {
            this.fill(var12, var13, var12 + var9, var13 + var10, -2013265920);
         }

         this.mark("flag_" + var14, var12, var13, var12 + var9, var13 + var10);
      }
   }

   private void drawMain() {
      boolean var1 = OrgState.pmc();
      if ((this.tab == 2 || this.tab == 4) && !var1) {
         this.tab = 0;
      }

      this.headline("");
      this.drawFlag(OrgState.flag, OrgState.flagData, 22.0F, 14.0F, 73.0F, 48.0F);
      float var2 = this.headValue(money(OrgState.dollars) + " $", "казна", -998837, this.W - 22.0F);
      var2 = this.headValue(OrgState.recruits + " из " + OrgState.max, "набор", OrgState.recruits >= OrgState.max ? -2511252 : -1055018, var2);
      String var3 = (var1 ? "ЧВК" : "ССО")
         + (OrgState.leader ? ", вы командир" : (OrgState.deputy ? ", вы зам командира" : ", командир " + OrgState.leaderName));
      float var4 = this.W < 1200.0F ? 190.0F : 280.0F;
      String var5 = this.fit(OrgState.name, 20.0F, var4);
      String var6 = this.fit(var3, 14.0F, var4);
      this.textMid(var5, 90.0F, 22.0F, 20.0F, -1055018, 0);
      this.textMid(var6, 90.0F, 44.0F, 14.0F, -8227222, 0);
      int[] var7 = var1 ? new int[]{0, 1, 2, 3, 4, 5} : new int[]{0, 1, 3, 5};
      String[] var8 = new String[var7.length];
      String[] var9 = new String[var7.length];
      int var10 = 0;

      for (int var11 = 0; var11 < var7.length; var11++) {
         var8[var11] = TABS[var7[var11]];
         var9[var11] = "tab" + var7[var11];
         if (var7[var11] == this.tab) {
            var10 = var11;
         }
      }

      this.words(var8, var9, var10, var2x -> {
         if (var7[var2x] == 3) {
            if (Minecraft.getInstance().screen instanceof TabletScreen var3x) {
               var3x.switchTo(MenuSection.RESEARCH);
            }
         } else {
            this.tab = var7[var2x];
            this.scroll = 0;
            this.request();
         }
      }, 90.0F + Math.max(this.tw(var5, 20.0F), this.tw(var6, 14.0F)) + 40.0F, var2);
      float var14 = 78.0F;
      float var12 = this.H - 18.0F;
      switch (this.tab) {
         case 0:
            this.drawMembers(18.0F, var14, this.W - 18.0F, var12);
            break;
         case 1:
            this.drawTreasury(18.0F, var14, this.W - 18.0F, var12);
            break;
         case 2:
            this.drawContracts(18.0F, var14, this.W - 18.0F, var12, true);
            break;
         case 3:
         default:
            this.drawSettings(18.0F, var14, this.W - 18.0F, var12);
            break;
         case 4:
            this.drawUnits(18.0F, var14, this.W - 18.0F, var12);
      }

      if (!this.grantUuid.isEmpty()) {
         this.drawGrant();
      }
   }

   private void drawGrant() {
      OrgState.Member var1 = null;

      for (OrgState.Member var3 : OrgState.MEMBERS) {
         if (var3.uuid().equals(this.grantUuid)) {
            var1 = var3;
         }
      }

      if (var1 != null && OrgState.pmc() && (OrgState.leader || OrgState.deputy) && !var1.leader()) {
         OrgState.Member var21 = var1;
         this.popupLayer();
         this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.grantUuid = "");
         this.fill(0.0F, 0.0F, this.W, this.H, -1341190901);
         float var22 = Math.min(760.0F, this.W - 60.0F);
         float var4 = 438.0F;
         float var5 = (this.W - var22) / 2.0F;
         float var6 = (this.H - var4) / 2.0F;
         this.absorb(var5, var6, var5 + var22, var6 + var4, () -> {});
         this.fill(var5, var6, var5 + var22, var6 + var4, -15265008);
         this.outline(var5, var6, var5 + var22, var6 + var4, 1.0F, -10793409);
         float var7 = var5 + 22.0F;
         float var8 = var22 - 44.0F;
         float var9 = 10.0F;
         this.textMid("Выдать бойцу " + this.fit(var21.name(), 22.0F, var22 - 220.0F), var7, var6 + 32.0F, 22.0F, -1055018, 0);
         this.textMid("Звание", var7, var6 + 66.0F, 14.0F, -6056318, 0);
         byte var10 = 4;
         float var11 = (var8 - var9 * (var10 - 1)) / var10;
         float var12 = 36.0F;

         for (int var13 = 0; var13 <= PmcRanks.MAX; var13++) {
            int var14 = var13;
            boolean var15 = var21.rank() == var13;
            float var16 = var7 + var13 % var10 * (var11 + var9);
            float var17 = var6 + 80.0F + var13 / var10 * (var12 + var9);
            this.choice(PmcRanks.NAMES[var13], var16, var17, var16 + var11, var17 + var12, var15, 14.0F, () -> {
               if (!var15) {
                  AppsClient.send("org", 22, var2x -> {
                     var2x.writeUtf(var21.uuid(), 40);
                     var2x.writeByte(var14);
                  });
               }
            });
            this.mark("grant_rank" + var13, var16, var17, var16 + var11, var17 + var12);
         }

         this.textMid("Подразделение", var7, var6 + 184.0F, 14.0F, -6056318, 0);
         byte var23 = 7;
         float var24 = (var8 - var9 * (var23 - 1)) / var23;

         for (int var25 = 0; var25 < var23; var25++) {
            int unitId = var25;
            boolean var29 = var25 == 0 ? var21.unit() <= 0 : var21.unit() == var25;
            float var18 = var7 + var25 * (var24 + var9);
            float var19 = var6 + 198.0F;
            this.choice(var25 == 0 ? "Нет" : FLPVRanks.Subdivision.byId(var25).getTag(), var18, var19, var18 + var24, var19 + 38.0F, var29, 15.0F, () -> {
               if (!var29) {
                  AppsClient.send("org", 23, var2x -> {
                     var2x.writeUtf(var21.uuid(), 40);
                     var2x.writeByte(unitId);
                  });
               }
            });
            this.mark("grant_unit" + var25, var18, var19, var18 + var24, var19 + 38.0F);
         }

         this.textMid("Командир подразделения", var7, var6 + 260.0F, 14.0F, -6056318, 0);
         float var26 = var6 + 274.0F;
         if (var21.unit() <= 0) {
            this.dead("Сначала выберите подразделение", var7, var26, var7 + var8, var26 + 40.0F, -6056318, 15.0F);
         } else {
            boolean var27 = OrgState.isUnitCmdRow(var21.uuid());
            String var30 = FLPVRanks.Subdivision.byId(var21.unit()).getTag();
            this.btn(
               var27 ? "Снять с командира " + var30 : "Назначить командиром " + var30,
               var7,
               var26,
               var7 + var8,
               var26 + 40.0F,
               var27 ? -5242848 : -14936044,
               -1055018,
               15.0F,
               "grant_cmd",
               () -> AppsClient.send("org", 24, var2 -> {
                  var2.writeUtf(var21.uuid(), 40);
                  var2.writeBoolean(!var27);
               })
            );
            String var31 = "";

            for (OrgState.Member var20 : OrgState.MEMBERS) {
               if (var20.unit() == var21.unit() && OrgState.isUnitCmdRow(var20.uuid()) && !var20.uuid().equals(var21.uuid())) {
                  var31 = var20.name();
               }
            }

            if (!var31.isEmpty()) {
               this.textMid(
                  this.fit("Сейчас командир: " + var31 + ", он останется бойцом подразделения.", 14.0F, var8), var7, var26 + 56.0F, 14.0F, -2511252, 0
               );
            }
         }

         this.paragraph(
            "Командир подразделения — должность внутри ЧВК: он отмечен в составе и во вкладке «Подразделения». Прав над подразделениями стороны она не даёт.",
            var7,
            var6 + 350.0F,
            14.0F,
            var8,
            -6056318,
            2
         );
         if (OrgState.leader) {
            boolean var28 = OrgState.isDeputyRow(var21.uuid());
            this.btn(
               var28 ? "Снять с зама" : "Назначить замом",
               var7,
               var6 + var4 - 54.0F,
               var7 + 240.0F,
               var6 + var4 - 16.0F,
               var28 ? -5242848 : -14936044,
               -1055018,
               15.0F,
               "grant_deputy",
               () -> AppsClient.send("org", 25, var2 -> {
                  var2.writeUtf(var21.uuid(), 40);
                  var2.writeBoolean(!var28);
               })
            );
         }

         this.btn(
            "Готово",
            var5 + var22 - 22.0F - 160.0F,
            var6 + var4 - 54.0F,
            var5 + var22 - 22.0F,
            var6 + var4 - 16.0F,
            -2307672,
            -15068147,
            16.0F,
            "grant_done",
            () -> this.grantUuid = ""
         );
         this.baseLayer();
      } else {
         this.grantUuid = "";
      }
   }

   private void drawUnits(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      float var5 = var3 - var1;
      this.textMid(
         "Подразделения ЧВК" + (OrgState.unitsSide.isEmpty() ? "" : ", сторона " + OrgState.unitsSide), var1 + 22.0F, var2 + 28.0F, 19.0F, -1055018, 0
      );
      float var6 = var2 + 56.0F;

      for (String var8 : this.wrap(
         "Бойцам ЧВК доступно всё, что есть у подразделений: их склады, дроны, снайперские винтовки, глушители, наручники, любая техника. Надбавок подразделений у ЧВК нет: у неё свой PAY DAY и x1.5 за ящики. Командира и состав подразделения назначает командир ЧВК или его зам: «Состав», «Выдать».",
         15.0F,
         var5 - 44.0F
      )) {
         this.textMid(var8, var1 + 22.0F, var6, 15.0F, -6056318, 0);
         var6 += 20.0F;
      }

      float var20 = var6 + 12.0F;
      float var21 = var1 + 22.0F;
      float var9 = var1 + 90.0F;
      float var10 = var1 + var5 * 0.36F;
      float var11 = var1 + var5 * 0.58F;
      float var12 = var1 + var5 * 0.7F;
      this.textMid("Код", var21, var20, 14.0F, -8227222, 0);
      this.textMid("Название", var9, var20, 14.0F, -8227222, 0);
      this.textMid("Командир", var10, var20, 14.0F, -8227222, 0);
      this.textMid("Бойцов", var11, var20, 14.0F, -8227222, 0);
      this.textMid("Казна и трофеи", var12, var20, 14.0F, -8227222, 0);
      if (!OrgState.unitsKnown) {
         this.textMid("Загрузка…", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else if (OrgState.UNITS.isEmpty()) {
         this.textMid("Подразделений нет.", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else {
         float var13 = Math.min(58.0F, (var4 - var20 - 24.0F) / 6.0F);

         for (int var14 = 0; var14 < OrgState.UNITS.size(); var14++) {
            OrgState.UnitRow var15 = OrgState.UNITS.get(var14);
            FLPVRanks.Subdivision var16 = FLPVRanks.Subdivision.byId(var15.id());
            float var17 = var20 + 14.0F + var14 * var13;
            float var18 = var17 + var13 - 4.0F;
            if (var14 % 2 == 0) {
               this.fill(var1 + 8.0F, var17, var3 - 8.0F, var18, -14936044);
            }

            float var19 = (var17 + var18) / 2.0F;
            this.textMid(var16.getTag(), var21, var19, 18.0F, -998837, 0);
            this.textMid(this.fit(var16.getFullName(), 15.0F, var10 - var9 - 10.0F), var9, var19, 15.0F, -1055018, 0);
            this.textMid(
               var15.commander().isEmpty() ? "—" : this.fit(var15.commander(), 15.0F, var11 - var10 - 10.0F),
               var10,
               var19,
               15.0F,
               var15.commander().isEmpty() ? -6056318 : -1055018,
               0
            );
            this.textMid(String.valueOf(var15.members()), var11, var19, 16.0F, -1055018, 0);
            this.textMid(
               this.fit(money(var15.dollars()) + " $ и " + money(var15.materials()) + " трофеев", 15.0F, var3 - 16.0F - var12), var12, var19, 15.0F, -998837, 0
            );
         }
      }
   }

   private void drawMembers(float var1, float var2, float var3, float var4) {
      float var5 = var3 - var1;
      boolean var6 = OrgState.leader || OrgState.deputy;
      float var7 = 56.0F;
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      float var8 = var2 + 24.0F;
      float var9 = var1 + 18.0F;
      float var10 = var1 + 52.0F;
      float var11 = var1 + 100.0F;
      float var12 = var1 + var5 * 0.28F;
      float var13 = var1 + var5 * 0.43F;
      float var14 = var1 + var5 * 0.52F;
      float var15 = var1 + var5 * (!OrgState.pmc() && !OrgState.leader ? 0.62F : 0.59F);
      float var16 = var3 - (OrgState.pmc() ? 330 : (OrgState.leader ? 330 : 150));
      this.textMid("№", var9, var8, 14.0F, -8227222, 0);
      this.textMid("Боец", var11, var8, 14.0F, -8227222, 0);
      this.textMid(OrgState.pmc() ? "Роль" : "Звание", var12, var8, 14.0F, -8227222, 0);
      this.textMid("Подр.", var13, var8, 14.0F, -8227222, 0);
      this.textMid("Уб. / см.", var14, var8, 14.0F, -8227222, 0);
      this.textMid("В игре", var15, var8, 14.0F, -8227222, 0);
      float var17 = var2 + 42.0F;
      float var18 = var4 - var7;
      float var19 = 50.0F;
      int var20 = OrgState.MEMBERS.size();
      int var21 = Math.max(1, (int)((var18 - var17) / var19));
      int var22 = Math.max(0, var20 - var21);
      this.scroll = Math.max(0, Math.min(var22, this.scroll));
      this.wheel(var1, var17, var3, var18, var1x -> this.scroll -= var1x);
      this.clip(var1 + 2.0F, var17, var3 - 2.0F, var18);

      for (int var23 = 0; var23 < var21 + 1 && this.scroll + var23 < var20; var23++) {
         OrgState.Member var24 = OrgState.MEMBERS.get(this.scroll + var23);
         float var25 = var17 + var23 * var19;
         float var26 = var25 + var19 - 4.0F;
         boolean var27 = this.over(var1 + 6.0F, var25, var3 - 14.0F, var26);
         this.fill(var1 + 6.0F, var25, var3 - 14.0F, var26, var27 ? -14015977 : ((this.scroll + var23) % 2 == 0 ? -14936044 : -15265008));
         float var28 = (var25 + var26) / 2.0F;
         this.textMid(String.valueOf(this.scroll + var23 + 1), var9, var28, 16.0F, var24.online() ? -1055018 : -6056318, 0);
         this.head(var24.uuid(), var10, var28 - 17.0F, 34.0F);
         boolean var29 = OrgState.isDeputyRow(var24.uuid());
         this.textMid(
            this.fit(var24.name(), 16.0F, var12 - var11 - 10.0F),
            var11,
            var28,
            16.0F,
            var24.leader() ? -998837 : (var29 ? -2307672 : (var24.online() ? -1055018 : -6056318)),
            0
         );
         String var30 = OrgState.pmc()
            ? (var24.leader() ? "Командир" : (var29 ? "Зам, " : "") + PmcRanks.name(var24.rank()))
            : (var29 ? "Зам, " : "") + FLPVRanks.Rank.byLevel(var24.rank()).getDisplayName();
         this.textMid(this.fit(var30, 15.0F, var13 - var12 - 8.0F), var12, var28, 15.0F, var24.online() ? -1055018 : -6056318, 0);
         boolean var31 = OrgState.pmc() && var24.unit() > 0 && OrgState.isUnitCmdRow(var24.uuid());
         this.textMid(
            var24.unit() <= 0 ? "—" : FLPVRanks.Subdivision.byId(var24.unit()).getTag(),
            var13,
            var31 ? var28 - 8.0F : var28,
            15.0F,
            var31 ? -998837 : (var24.online() ? -1055018 : -6056318),
            0
         );
         if (var31) {
            this.textMid("командир", var13, var28 + 10.0F, 12.0F, -998837, 0);
         }

         this.textMid(var24.kills() + " / " + var24.deaths(), var14, var28, 15.0F, var24.online() ? -1055018 : -6056318, 0);
         this.textMid(
            this.fit(time(var24.seconds()), 15.0F, (!mayAct(var24, var29, var6) && !var24.leader() && !var29 ? var3 - 24.0F : var16) - var15 - 8.0F),
            var15,
            var28,
            15.0F,
            var24.online() ? -1055018 : -6056318,
            0
         );
         if (var24.online()) {
            this.fill(var3 - 22.0F, var25 + 4.0F, var3 - 19.0F, var26 - 4.0F, -8402566);
         }

         if (mayAct(var24, var29, var6)) {
            String var32 = "kick:" + var24.uuid();
            float var33 = var16;
            if (OrgState.pmc()) {
               this.btn(
                  "Выдать",
                  var16,
                  var28 - 16.0F,
                  var16 + 96.0F,
                  var28 + 16.0F,
                  -14936044,
                  -2307672,
                  14.0F,
                  "grant:" + var24.name(),
                  () -> this.grantUuid = var24.uuid()
               );
               if (OrgState.leader) {
                  String var34 = "give:" + var24.uuid();
                  this.btn(
                     this.pending(var34) ? "Точно?" : "Передать",
                     var16 + 102.0F,
                     var28 - 16.0F,
                     var16 + 204.0F,
                     var28 + 16.0F,
                     this.pending(var34) ? -54742 : -14936044,
                     -1055018,
                     14.0F,
                     "give:" + var24.name(),
                     () -> {
                        if (this.twice(var34)) {
                           AppsClient.send("org", 21, var1xx -> var1xx.writeUtf(var24.uuid(), 40));
                        }
                     }
                  );
                  var33 = var16 + 208.0F;
               } else {
                  var33 = var16 + 102.0F;
               }
            } else if (OrgState.leader) {
               String var35 = "dep:" + var24.uuid();
               this.btn(
                  this.pending(var35) ? "Точно?" : (var29 ? "Снять зама" : "Сделать замом"),
                  var16,
                  var28 - 16.0F,
                  var16 + 196.0F,
                  var28 + 16.0F,
                  this.pending(var35) ? -54742 : -14936044,
                  -1055018,
                  14.0F,
                  "dep:" + var24.name(),
                  () -> {
                     if (this.twice(var35)) {
                        AppsClient.send("org", 25, var2xx -> {
                           var2xx.writeUtf(var24.uuid(), 40);
                           var2xx.writeBoolean(!var29);
                        });
                     }
                  }
               );
               var33 = var16 + 202.0F;
            }

            this.btn(
               this.pending(var32) ? "Точно?" : "Исключить",
               var33,
               var28 - 16.0F,
               var33 + (OrgState.pmc() ? 100 : 112),
               var28 + 16.0F,
               this.pending(var32) ? -54742 : -5242848,
               -1,
               14.0F,
               "kick:" + var24.name(),
               () -> {
                  if (this.twice(var32)) {
                     AppsClient.send("org", 3, var1xx -> var1xx.writeUtf(var24.uuid(), 40));
                  }
               }
            );
         } else if (var24.leader()) {
            this.textMid("Командир", var16, var28, 15.0F, -998837, 0);
         } else if (var29) {
            this.textMid("Зам командира", var16, var28, 15.0F, -2307672, 0);
         }
      }

      this.unclip();
      if (var22 > 0) {
         this.scroller(var3 - 9.0F, var17, var18, var21, var20, (float)this.scroll / var22);
      }

      this.fill(var1 + 10.0F, var4 - var7, var3 - 10.0F, var4 - var7 + 1.0F, -13423838);
      float var36 = var4 - var7 / 2.0F;
      if (var6) {
         boolean var37 = OrgState.recruits < OrgState.max;
         this.icon("user", var1 + 30.0F, var36, 18.0F, var37 ? -8402566 : -2511252);
         this.footLines(
            var37
               ? "Чтобы пригласить, наведитесь на игрока и откройте быстрое меню: «Пригласить в "
                  + OrgState.orgTag()
                  + "». Он примет или откажется."
                  + (
                     OrgState.pmc()
                        ? " «Выдать»: звание, подразделение, командир подразделения" + (OrgState.leader ? ", зам. «Передать»: новый командир." : ".")
                        : (OrgState.leader ? " Замов (до двух) назначает командир." : "")
                  )
               : "Набор заполнен: исключите бойца, чтобы принять нового.",
            var1 + 50.0F,
            var36,
            var3 - var1 - 72.0F,
            var37 ? -6056318 : -2511252
         );
      } else {
         this.footLines("Приглашает только командир. Покинуть организацию можно в разделе «Настройки».", var1 + 22.0F, var36, var3 - var1 - 44.0F, -6056318);
      }
   }

   private static boolean mayAct(OrgState.Member var0, boolean var1, boolean var2) {
      return var2 && !var0.leader() && (OrgState.leader || !var1);
   }

   private void footLines(String var1, float var2, float var3, float var4, int var5) {
      List var6 = this.wrap(var1, 14.0F, var4);
      int var7 = Math.min(2, var6.size());

      for (int var8 = 0; var8 < var7; var8++) {
         this.textMid(
            var8 == 1 && var6.size() > 2 ? this.fit((String)var6.get(1) + "…", 14.0F, var4) : (String)var6.get(var8),
            var2,
            var3 + (var8 - (var7 - 1) / 2.0F) * 19.0F,
            14.0F,
            var5,
            0
         );
      }
   }

   private void drawTreasury(float var1, float var2, float var3, float var4) {
      float var5 = 14.0F;
      float var6 = Math.min(560.0F, (var3 - var1) * 0.56F);
      this.panel(var1, var2, var1 + var6, var4, -15265008, -13423838);
      this.textMid("Казна организации", var1 + 22.0F, var2 + 28.0F, 20.0F, -1055018, 0);
      float var7 = var2 + 84.0F;
      this.icon("dollar", var1 + 38.0F, var7, 32.0F, -2307672);
      this.textMid(money(OrgState.dollars) + " $", var1 + 72.0F, var7, 32.0F, -998837, 0);
      this.icon("trophy", var1 + 38.0F, var7 + 52.0F, 32.0F, -2307672);
      this.textMid(money(OrgState.materials) + " трофеев", var1 + 72.0F, var7 + 52.0F, 24.0F, -1055018, 0);
      float var8 = var7 + 100.0F;
      float var9 = (var6 - 44.0F - 12.0F) / 2.0F;
      this.textMid("Доллары", var1 + 22.0F, var8 - 2.0F, 14.0F, -6056318, 0);
      this.textMid("Трофеи", var1 + 22.0F + var9 + 12.0F, var8 - 2.0F, 14.0F, -6056318, 0);
      this.field(this.fDollars, var1 + 22.0F, var8 + 12.0F, var1 + 22.0F + var9, var8 + 54.0F, 16.0F, -1055018, -6056318, -13620959, -13423838, -8402566);
      this.field(
         this.fMat,
         var1 + 22.0F + var9 + 12.0F,
         var8 + 12.0F,
         var1 + 22.0F + 2.0F * var9 + 12.0F,
         var8 + 54.0F,
         16.0F,
         -1055018,
         -6056318,
         -13620959,
         -13423838,
         -2511252
      );
      this.mark("t_dollars", var1 + 22.0F, var8 + 12.0F, var1 + 22.0F + var9, var8 + 54.0F);
      this.mark("t_mat", var1 + 22.0F + var9 + 12.0F, var8 + 12.0F, var1 + 22.0F + 2.0F * var9 + 12.0F, var8 + 54.0F);
      float var10 = var8 + 70.0F;
      float var11 = var10 + 44.0F;
      float var12 = OrgState.leader ? var9 : var6 - 44.0F;
      this.btn("Внести в казну", var1 + 22.0F, var10, var1 + 22.0F + var12, var11, -2307672, -15068147, 16.0F, "deposit", () -> {
         long var1x = parse(this.fDollars.text);
         int var3x = (int)Math.min(100000L, parse(this.fMat.text));
         AppsClient.send("org", 7, var3xx -> {
            var3xx.writeLong(var1x);
            var3xx.writeInt(var3x);
         });
         this.fDollars.clear();
         this.fMat.clear();
      });
      if (OrgState.leader) {
         this.btn(
            "Снять с казны", var1 + 22.0F + var9 + 12.0F, var10, var1 + 22.0F + 2.0F * var9 + 12.0F, var11, -14936044, -1055018, 16.0F, "withdraw", () -> {
               long var1x = parse(this.fDollars.text);
               int var3x = (int)Math.min(100000L, parse(this.fMat.text));
               AppsClient.send("org", 8, var3xx -> {
                  var3xx.writeLong(var1x);
                  var3xx.writeInt(var3x);
               });
               this.fDollars.clear();
               this.fMat.clear();
            }
         );
      } else {
         this.textMid("Снимать с казны может только командир", var1 + 22.0F, var11 + 20.0F, 14.0F, -6056318, 0);
      }

      float var13 = var11 + 38.0F;
      if (var13 + 74.0F < var4) {
         this.panel(var1 + 22.0F, var13, var1 + var6 - 22.0F, Math.min(var4 - 18.0F, var13 + 104.0F), -14936044, -13423838);
         this.textMid("PAY DAY", var1 + 40.0F, var13 + 24.0F, 17.0F, -1055018, 0);
         String var14 = OrgState.payday <= 0 ? "Выплат нет" : "+" + money(OrgState.payday) + " $ каждые " + Math.max(1, OrgState.paydayHours / 24) + " сут.";
         this.textMid(var14, var1 + 40.0F, var13 + 50.0F, 16.0F, OrgState.payday > 0 ? -8402566 : -6056318, 0);
         if (OrgState.payday > 0) {
            this.textMid(
               this.fit("Следующая через " + left(OrgState.nextPay) + ", если вы в игре", 15.0F, var6 - 80.0F), var1 + 40.0F, var13 + 75.0F, 15.0F, -6056318, 0
            );
         }
      }

      float var23 = var1 + var6 + var5;
      this.panel(var23, var2, var3, var4, -15265008, -13423838);
      this.textMid("Журнал", var23 + 22.0F, var2 + 28.0F, 20.0F, -1055018, 0);
      float var15 = var2 + 52.0F;
      float var16 = 46.0F;
      int var17 = OrgState.LOG.size();
      int var18 = Math.max(1, (int)((var4 - var15 - 8.0F) / var16));
      int var19 = Math.max(0, var17 - var18);
      this.scroll = Math.max(0, Math.min(var19, this.scroll));
      this.wheel(var23, var15, var3, var4, var1x -> this.scroll -= var1x);
      if (var17 == 0) {
         this.textMid("Записей пока нет", (var23 + var3) / 2.0F, (var15 + var4) / 2.0F, 16.0F, -6056318, 1);
      } else {
         this.clip(var23 + 2.0F, var15, var3 - 2.0F, var4 - 4.0F);

         for (int var20 = 0; var20 < var18 + 1 && this.scroll + var20 < var17; var20++) {
            OrgState.Line var21 = OrgState.LOG.get(this.scroll + var20);
            float var22 = var15 + var20 * var16;
            if (var20 % 2 == 0) {
               this.fill(var23 + 6.0F, var22, var3 - 12.0F, var22 + var16 - 2.0F, -14936044);
            }

            this.textMid(var21.who().isEmpty() ? "Организация" : var21.who(), var23 + 18.0F, var22 + 13.0F, 15.0F, -2307672, 0);
            this.textMid(when(var21.ts()), var3 - 22.0F, var22 + 13.0F, 13.0F, -8227222, 2);
            this.textMid(this.fit(var21.text(), 14.0F, var3 - var23 - 44.0F), var23 + 18.0F, var22 + 32.0F, 14.0F, -6056318, 0);
         }

         this.unclip();
      }
   }

   private ResourceLocation patchPic() {
      return OrgState.painted
         ? FLPVPatchManager.getPatchTexture(OrgState.patchId)
         : new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
   }

   private void drawSettings(float var1, float var2, float var3, float var4) {
      float var5 = 14.0F;
      float var6 = (var3 - var1) * 0.56F;
      boolean var7 = OrgState.leader;
      this.panel(var1, var2, var1 + var6, var4, -15265008, -13423838);
      this.textMid("Название и флаг", var1 + 22.0F, var2 + 28.0F, 20.0F, -1055018, 0);
      float var8 = var1 + 22.0F;
      float var9 = var6 - 44.0F;
      if (var7) {
         this.field(this.fName, var8, var2 + 52.0F, var8 + var9 - 190.0F, var2 + 94.0F, 17.0F, -1055018, -6056318, -13620959, -13423838, -998837);
         this.mark("s_name", var8, var2 + 52.0F, var8 + var9 - 190.0F, var2 + 94.0F);
         this.btn("Сохранить", var8 + var9 - 178.0F, var2 + 52.0F, var8 + var9, var2 + 94.0F, -2307672, -15068147, 16.0F, "rename", () -> {
            String var1x = this.fName.text.trim();
            AppsClient.send("org", 5, var1xx -> var1xx.writeUtf(var1x, 40));
         });
      } else {
         this.textMid(this.fit(OrgState.name, 22.0F, var9), var8, var2 + 72.0F, 22.0F, -1055018, 0);
      }

      this.textMid("Флаг", var8, var2 + 116.0F, 14.0F, -6056318, 0);
      this.flagGrid(var8, var2 + 132.0F, var9, OrgState.flag, var0 -> AppsClient.send("org", 6, var1x -> var1x.writeUtf(var0, 16)), var7);
      float var10 = 2.0F * ((var9 - 70.0F) / 8.0F * 2.0F / 3.0F) + 10.0F;
      this.customFlagRow(
         var8,
         var2 + 132.0F + var10 + 16.0F,
         var9,
         "custom".equals(OrgState.flag),
         OrgState.flagData,
         var7,
         var0 -> AppsClient.send("org", 6, var1x -> var1x.writeUtf(var0, 16)),
         () -> FlagEditorApp.open(OrgState.flagData, var0 -> AppsClient.send("org", 18, var1x -> var1x.writeByteArray(var0)))
      );
      if (!var7) {
         this.textMid("Название и флаг меняет только командир", var8, var2 + 132.0F + var10 + 16.0F + 112.0F, 14.0F, -6056318, 0);
      }

      float var11 = var1 + var6 + var5;
      this.panel(var11, var2, var3, var4 - 96.0F - var5, -15265008, -13423838);
      this.textMid("Нашивка организации", var11 + 22.0F, var2 + 28.0F, 20.0F, -1055018, 0);
      float var12 = Math.min(150.0F, var4 - 96.0F - var5 - var2 - 150.0F);
      float var14 = var11 + 22.0F;
      float var15 = var2 + 52.0F;
      this.panel(var14 - 4.0F, var15 - 4.0F, var14 + var12 + 4.0F, var15 + var12 + 4.0F, mix(-14936044, -16777216, 0.35F), -13423838);
      this.tex(this.patchPic(), var14, var15, var14 + var12, var15 + var12, -1);
      float var16 = var14 + var12 + 24.0F;
      if (OrgState.painted) {
         this.textMid("Готова", var16, var15 + 16.0F, 19.0F, -8402566, 0);
         this.paragraph(
            "Все бойцы носят её: откройте «Инвентарь», раздел «Нашивки», и наденьте.", var16, var15 + 44.0F, 15.0F, var3 - var16 - 22.0F, -6056318, 5
         );
      } else if (var7) {
         this.textMid(this.fit("Не нарисована", 19.0F, var3 - var16 - 16.0F), var16, var15 + 16.0F, 19.0F, -2511252, 0);
         this.paragraph("Рисуется один раз и сразу уходит всему составу.", var16, var15 + 44.0F, 15.0F, var3 - var16 - 22.0F, -6056318, 5);
      } else {
         this.textMid(this.fit("Ждём командира", 19.0F, var3 - var16 - 16.0F), var16, var15 + 16.0F, 19.0F, -2511252, 0);
         this.paragraph("Командир ещё не нарисовал нашивку.", var16, var15 + 44.0F, 15.0F, var3 - var16 - 22.0F, -6056318, 4);
      }

      if (var7 && !OrgState.painted) {
         this.btn(
            "Нарисовать нашивку",
            var11 + 22.0F,
            var4 - 96.0F - var5 - 62.0F,
            var3 - 22.0F,
            var4 - 96.0F - var5 - 16.0F,
            -14936044,
            -2307672,
            16.0F,
            "paint",
            () -> PatchEditorApp.open(OrgState.patchId, "Нашивка " + OrgState.orgTag())
         );
      }

      float var17 = var4 - 96.0F;
      this.panel(var11, var17, var3, var4, -15265008, -13423838);
      float var18 = Math.min(210.0F, (var3 - var11) * 0.42F);
      float var19 = var3 - var11 - 44.0F - var18 - 16.0F;
      if (var7) {
         this.textMid(this.fit("Распустить организацию", 17.0F, var19), var11 + 22.0F, var17 + 24.0F, 17.0F, -1055018, 0);
         this.paragraph("Казна достанется вам, бойцы потеряют бонусы и нашивку.", var11 + 22.0F, var17 + 49.0F, 14.0F, var19, -6056318, 3);
         this.btn(
            this.pending("disband") ? "Точно распустить?" : "Распустить",
            var3 - 22.0F - var18,
            var17 + 28.0F,
            var3 - 22.0F,
            var17 + 68.0F,
            this.pending("disband") ? -54742 : -5242848,
            -1,
            15.0F,
            "disband",
            () -> {
               if (this.twice("disband")) {
                  AppsClient.send("org", 9);
               }
            }
         );
      } else {
         this.textMid(this.fit("Покинуть организацию", 17.0F, var19), var11 + 22.0F, var17 + 24.0F, 17.0F, -1055018, 0);
         this.paragraph("Бонусы и нашивка организации пропадут.", var11 + 22.0F, var17 + 49.0F, 14.0F, var19, -6056318, 3);
         this.btn(
            this.pending("leave") ? "Точно покинуть?" : "Покинуть",
            var3 - 22.0F - var18,
            var17 + 28.0F,
            var3 - 22.0F,
            var17 + 68.0F,
            this.pending("leave") ? -54742 : -5242848,
            -1,
            15.0F,
            "leave",
            () -> {
               if (this.twice("leave")) {
                  AppsClient.send("org", 4);
               }
            }
         );
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return var1 == this.fSetup ? 18.0F : (var1 == this.fName ? 17.0F : 16.0F);
   }
}
