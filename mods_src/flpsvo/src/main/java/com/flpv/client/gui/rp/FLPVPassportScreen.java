package com.flpv.client.gui.rp;

import com.flpv.client.couple.CoupleClient;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.gui.rp.paper.PaperPhoto;
import com.flpv.client.gui.rp.paper.PaperScreen;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSignatureRenderer;
import com.flpv.data.FLPVTeam;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FLPVPassportScreen extends PaperScreen {
   private static final float X = 168.0F;
   private static final float Y = 25.0F;
   private static final float W = 304.0F;
   private static final float H = 312.0F;
   private static final float PX = 173.6F;
   private static final float PW = 292.8F;
   private static final float FOLD = 179.4F;
   private static final float TOP = 29.6F;
   private static final float BOTTOM = 332.6F;
   private final UUID ownerUuid;
   private final String ownerName;
   private final String firstName;
   private final String lastName;
   private final String number;
   private final String factionName;
   private final String rankName;
   private final String issueDate;
   private final String gender;
   private final int factionId;
   private final int age;
   private final List<int[]> signature;
   private final boolean stamped;
   private final String mrz1;
   private final String mrz2;
   private boolean knocked;

   public FLPVPassportScreen(
      UUID var1,
      String var2,
      String var3,
      String var4,
      String var5,
      int var6,
      String var7,
      int var8,
      String var9,
      boolean var10,
      String var11,
      String var12,
      boolean var13,
      int var14,
      String var15,
      byte[] var16,
      boolean var17
   ) {
      super("Паспорт");
      this.ownerUuid = var1;
      this.ownerName = var2 != null && !var2.isBlank() ? var2 : "Player";
      this.firstName = var3 != null && !var3.isBlank() ? var3 : "Не указано";
      this.lastName = var4 == null ? "" : var4;
      this.number = var5 != null && !var5.isBlank() ? var5 : "00000000";
      this.factionId = var6;
      this.factionName = var7 != null && !var7.isBlank() ? var7 : "НАТО";
      this.rankName = var9 != null && !var9.isBlank() ? var9 : "Рядовой";
      this.issueDate = var12 != null && !var12.isBlank() ? var12 : "—";
      this.age = var14;
      this.gender = var15 == null ? "" : var15;
      this.signature = FLPVSignatureRenderer.decode(var16);
      this.stamped = var17;
      String var18 = this.isPmc() ? "PMC" : (this.isBlue() ? "NAT" : (this.isRed() ? "RUS" : "TAV"));
      String var19 = latin(this.lastName.isBlank() ? this.firstName : this.lastName);
      String var20 = this.lastName.isBlank() ? "" : latin(this.firstName);
      this.mrz1 = pad("P<" + var18 + var19 + "<<" + var20);
      String var21 = this.issueDate.matches("\\d{2}\\.\\d{2}\\.\\d{4}")
         ? this.issueDate.substring(8) + this.issueDate.substring(3, 5) + this.issueDate.substring(0, 2)
         : "000000";
      this.mrz2 = pad(this.number.replaceAll("\\D", "") + "<0" + var18 + var21 + (this.gender.toUpperCase(Locale.ROOT).startsWith("Ж") ? "F" : "M"));
   }

   private static String pad(String var0) {
      StringBuilder var1 = new StringBuilder(var0.length() > 34 ? var0.substring(0, 34) : var0);

      while (var1.length() < 34) {
         var1.append('<');
      }

      return var1.toString();
   }

   private static String latin(String var0) {
      String var1 = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ";
      String[] var2 = new String[]{
         "A",
         "B",
         "V",
         "G",
         "D",
         "E",
         "E",
         "ZH",
         "Z",
         "I",
         "I",
         "K",
         "L",
         "M",
         "N",
         "O",
         "P",
         "R",
         "S",
         "T",
         "U",
         "F",
         "KH",
         "TS",
         "CH",
         "SH",
         "SHCH",
         "IE",
         "Y",
         "",
         "E",
         "IU",
         "IA"
      };
      StringBuilder var3 = new StringBuilder();

      for (char var7 : var0.toUpperCase(Locale.ROOT).toCharArray()) {
         int var8 = var1.indexOf(var7);
         var3.append(var8 >= 0 ? var2[var8] : ((var7 < 'A' || var7 > 'Z') && (var7 < '0' || var7 > '9') ? "<" : String.valueOf(var7)));
      }

      return var3.toString();
   }

   private boolean isPmc() {
      return this.factionName.toUpperCase(Locale.ROOT).startsWith("ЛИЦЕНЗИЯ ЧВК");
   }

   private boolean isBlue() {
      if (this.isPmc()) {
         return false;
      } else {
         String var1 = this.factionName.toLowerCase(Locale.ROOT);
         return this.factionId == FLPVTeam.BLUE.id() || var1.contains("нато") || var1.contains("nato") || var1.contains("коалиц") || var1.contains("сша");
      }
   }

   private boolean isRed() {
      if (this.isPmc()) {
         return false;
      } else {
         String var1 = this.factionName.toLowerCase(Locale.ROOT);
         return this.factionId == FLPVTeam.RED.id()
            || var1.contains("росси")
            || var1.equals("рф")
            || var1.contains("радикальн")
            || var1.contains("ирак")
            || var1.contains("игил")
            || var1.contains("igil")
            || var1.contains("сопротив");
      }
   }

   private int coverColor() {
      return this.isPmc() ? -14935267 : (this.isBlue() ? -14930084 : (this.isRed() ? -9561570 : -12891604));
   }

   private String sealWord() {
      return this.isPmc() ? "ЧВК" : (this.isBlue() ? "НАТО" : (this.isRed() ? "РОССИЯ" : "ТАВРИДА"));
   }

   private String sealTop() {
      return this.isPmc() ? "ВОЕННАЯ КОМПАНИЯ" : (!this.isBlue() && !this.isRed() ? "ПАСПОРТНЫЙ СТОЛ" : "ВООРУЖЁННЫЕ СИЛЫ");
   }

   @Override
   protected long openMs() {
      return 620L;
   }

   @Override
   protected long closeMs() {
      return 340L;
   }

   @Override
   protected boolean inside(float var1, float var2) {
      return var1 >= 168.0F && var1 < 472.0F && var2 >= 25.0F && var2 < 337.0F;
   }

   @Override
   protected void gone() {
      super.gone();
      FLPVNpcDialogueClient.onPassportClosed();
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 != 256 && var1 != 89 && var1 != 80) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.close();
         return true;
      }
   }

   private float in(int var1, long var2) {
      return PaperUi.part(this.opened, 430L + var1 * 55L, var2);
   }

   @Override
   protected void paint(FLPVPixelCanvas var1, float var2) {
      float var3 = PaperUi.smooth(var2);
      float var4 = var3 * 180.0F;
      float var5 = 156.0F;
      var1.alpha = Mth.clamp(var2 * 6.0F, 0.0F, 1.0F);
      PaperUi.shift(var1, 0.0F, -var5 / 2.0F * (1.0F - var3) + 16.0F * (1.0F - PaperUi.ease(var2 * 2.0F)));
      PaperUi.shadow(var1, 168.0F, var3 < 0.5F ? 179.4F : 25.0F, 304.0F, var3 < 0.5F ? var5 : 312.0F, 4.0F, 1.0F);
      PaperUi.box(var1, 168.0F, 175.4F, 304.0F, var5 + 4.0F + 1.6F, 4.0F, 0, 0, this.coverColor());
      this.lower(var1);
      if (var4 < 90.0F) {
         PaperUi.push(var1, 320.0F, 179.4F, 1.0F, Math.max(0.004F, Mth.cos(var4 * (float) (Math.PI / 180.0))), 0.0F);
         this.cover(var1);
         var1.rect(168.0F, 179.4F, 304.0F, var5 + 1.0F, PaperUi.a(0, 0.32F * Mth.sin(var4 * (float) (Math.PI / 180.0))));
         PaperUi.pop(var1);
      } else {
         PaperUi.push(var1, 320.0F, 179.4F, 1.0F, Math.max(0.004F, -Mth.cos(var4 * (float) (Math.PI / 180.0))), 0.0F);
         PaperUi.box(var1, 168.0F, 25.0F, 304.0F, 158.4F, 4.0F, 0, 0, this.coverColor());
         this.upper(var1);
         if (var4 < 180.0F) {
            var1.rect(173.6F, 29.6F, 292.8F, 149.79999F, PaperUi.a(1708554, 0.34F * Mth.sin(var4 * (float) (Math.PI / 180.0))));
         }

         PaperUi.pop(var1);
      }

      if (var3 > 0.5F) {
         var1.rect(173.6F, 179.0F, 292.8F, 0.8F, this.coverColor());
      }

      PaperUi.pop(var1);
      var1.alpha = var2;
      PaperUi.hint(var1, 320.0F, 342.0F, "Esc", "закрыть");
      var1.alpha = 1.0F;
   }

   private void cover(FLPVPixelCanvas var1) {
      int var2 = -2508937;
      PaperUi.box(var1, 168.0F, 178.4F, 304.0F, 158.6F, 4.0F, 0, 0, this.coverColor());
      PaperUi.quad(var1, 168.0F, 179.4F, 304.0F, 12.0F, PaperUi.a(0, 0.35F), PaperUi.a(0, 0.35F), PaperUi.a(0, 0.0F), PaperUi.a(0, 0.0F));
      PaperUi.box(var1, 178.0F, 189.4F, 284.0F, 136.0F, 3.0F, PaperUi.thin(var1), PaperUi.a(var2, 0.5F), 0);
      PaperUi.seal(var1, 320.0F, 237.4F, 32.0F, 0.0F, var2, this.sealTop(), this.sealWord(), 1.0F);
      var1.text(this.isPmc() ? "Лицензия" : "Паспорт", 168.0F, 279.4F, 304.0F, 20.0F, FLPVPixelCanvas.Align.CENTER, 15.0F, var2);
      var1.text(this.state(), 168.0F, 300.4F, 304.0F, 11.0F, FLPVPixelCanvas.Align.CENTER, PaperUi.fit(var1, this.state(), 7.0F, 254.0F), PaperUi.a(var2, 0.8F));
   }

   private String state() {
      if (this.isPmc()) {
         return this.factionName.substring("ЛИЦЕНЗИЯ ".length());
      } else {
         return this.isBlue() ? "НАТО, военный округ «Таврид»" : (this.isRed() ? "Россия, военный округ «Таврид»" : "Тавридская Федерация");
      }
   }

   private void upper(FLPVPixelCanvas var1) {
      float var2 = 149.79999F;
      PaperUi.quad(var1, 173.6F, 29.6F, 292.8F, var2, -1186350, -1186350, -2109006, -2109006);
      int var3 = PaperUi.a(4864032, 0.42F);
      int var4 = PaperUi.a(4864032, 0.0F);
      PaperUi.quad(var1, 173.6F, 161.4F, 292.8F, 18.0F, var4, var4, var3, var3);
      int var5 = this.coverColor();
      PaperUi.seal(var1, 210.4F, 62.4F, 18.0F, 0.0F, this.isRed() ? -5951446 : var5, this.sealTop(), this.sealWord(), 1.0F);
      var1.text(this.isPmc() ? "Лицензия" : "Паспорт", 238.4F, 47.0F, 19.0F, 13.2F, var5);
      PaperUi.line(var1, this.state(), 238.4F, 64.0F, 216.0F, 12.0F, FLPVPixelCanvas.Align.LEFT, 7.4F, -9743565);
      PaperUi.field(
         var1,
         "Выдан",
         this.stamped ? (this.isPmc() ? "Командование компании" : "Штаб, вербовщик базы") : "Временный, без анкеты",
         191.0F,
         91.5F,
         257.0F,
         this.in(0, 260L)
      );
      PaperUi.field(var1, "Дата выдачи", this.issueDate, 191.0F, 118.7F, 122.0F, this.in(1, 260L));
      PaperUi.field(var1, "Номер", this.number, 326.0F, 118.7F, 122.0F, this.in(2, 260L));
      String var6 = CoupleClient.line(this.ownerUuid);
      String var7 = CoupleClient.since(this.ownerUuid);
      if (!var6.isEmpty()) {
         PaperUi.field(var1, "Семейное положение", var7.isEmpty() ? var6 : var6 + ", " + var7, 191.0F, 145.9F, 196.0F, this.in(3, 260L));
      }

      if (this.stamped) {
         float var8 = PaperUi.part(this.opened, 1150L, 420L);
         PaperUi.seal(var1, 422.8F, 140.4F, 28.0F, -12.0F, this.isPmc() ? -11184033 : -11899467, this.sealTop(), this.sealWord(), var8);
         if (var8 >= 0.6F && !this.knocked) {
            this.knocked = true;
            if (this.closing == 0L) {
               PaperUi.stampSound();
            }
         }
      }
   }

   private void lower(FLPVPixelCanvas var1) {
      float var2 = 153.20001F;
      PaperUi.quad(var1, 173.6F, 179.4F, 292.8F, var2, -1779781, -1779781, -1449780, -1449780);
      int var3 = PaperUi.a(4864032, 0.22F);
      int var4 = PaperUi.a(4864032, 0.0F);
      PaperUi.quad(var1, 173.6F, 179.4F, 292.8F, 14.0F, var3, var3, var4, var4);
      FLPVReportBookScreen.photo(var1, PaperPhoto.of(this.ownerUuid, this.ownerName), 189.6F, 191.0F, 70.0F, 90.0F, 0.0F, this.in(0, 260L));
      PaperUi.field(var1, "Фамилия", this.lastName, 272.0F, 189.0F, 178.0F, this.in(1, 260L));
      PaperUi.field(var1, "Имя", this.firstName, 272.0F, 215.0F, 78.0F, this.in(2, 260L));
      String var5 = FLPVWorkBookScreen.years(this.age);
      PaperUi.field(var1, "Возраст", var5, 358.0F, 215.0F, 42.0F, this.in(3, 260L));
      PaperUi.field(var1, "Пол", this.gender.isBlank() ? "" : PaperUi.sentence(this.gender), 408.0F, 215.0F, 42.0F, this.in(4, 260L));
      PaperUi.field(var1, "Звание", this.rankName, 272.0F, 241.0F, 178.0F, this.in(5, 260L));
      var1.text("Личная подпись", 272.0F, 272.0F, 10.0F, 6.0F, -9148337);
      var1.hLine(326.0F, 285.0F, 124.0F, -4609140);
      PaperUi.signature(var1, this.signature, 334.0F, 264.5F, 108.0F, 22.0F, 0.9F, -14404257, this.in(7, 800L));
      var1.hLine(189.6F, 293.0F, 260.8F, -4609140);
      machine(var1, this.mrz1, 296.0F, this.in(6, 700L));
      machine(var1, this.mrz2, 311.0F, this.in(10, 700L));
   }

   private static void machine(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      float var4 = 7.670588F;
      int var5 = Math.round(var1.length() * var3);

      for (int var6 = 0; var6 < var5; var6++) {
         var0.text(var1.substring(var6, var6 + 1), 189.6F + var6 * var4, var2, var4, 14.0F, FLPVPixelCanvas.Align.CENTER, 8.2F, -12963290);
      }
   }

   public static ResourceLocation getSkinForPlayer(UUID var0, String var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 != null) {
         if (var0 != null && var2.getConnection() != null) {
            PlayerInfo var5 = var2.getConnection().getPlayerInfo(var0);
            if (var5 != null) {
               return var5.getSkinLocation();
            }
         }

         return var2.player != null && var0.equals(var2.player.getUUID()) ? var2.player.getSkinTextureLocation() : DefaultPlayerSkin.getDefaultSkin(var0);
      } else {
         if (var1 != null && var2.getConnection() != null) {
            for (PlayerInfo var4 : var2.getConnection().getOnlinePlayers()) {
               if (var1.equalsIgnoreCase(var4.getProfile().getName())) {
                  return var4.getSkinLocation();
               }
            }
         }

         return DefaultPlayerSkin.getDefaultSkin(UUID.nameUUIDFromBytes(("bot:" + var1).getBytes(StandardCharsets.UTF_8)));
      }
   }
}
