package com.flpv.look;

import java.util.Arrays;
import net.minecraft.network.FriendlyByteBuf;

public final class LookData {
   public static final int NONE = -1;
   public static final int MIN_CM = 160;
   public static final int MAX_CM = 200;
   public static final int BASE_CM = 180;
   public static final int BUST_MAX = 100;
   public int skin = -1;
   public int hair = -1;
   public int eyes = -1;
   public int height = 180;
   public String[] acc = new String[LookSlot.COUNT];
   public int bust;
   public int bustX;
   public int bustY;
   public int bustZ;
   public int bustRot;
   public boolean uniboob = true;
   public boolean physics = true;
   public String hairStyle = "";
   public String bow = "";
   public int bowColour = -1;
   public int face;
   public String beard = "";
   public static final float SKIN_HUE_MIN = 0.03F;
   public static final float SKIN_HUE_MAX = 0.13F;
   public static final float SKIN_SAT_MIN = 0.12F;
   public static final float SKIN_SAT_MAX = 0.78F;
   public static final float SKIN_VAL_MIN = 0.36F;
   public static final float SKIN_VAL_MAX = 0.94F;
   private static final float SKIN_EPS = 0.01F;

   public LookData copy() {
      LookData var1 = new LookData();
      var1.skin = this.skin;
      var1.hair = this.hair;
      var1.eyes = this.eyes;
      var1.height = this.height;
      var1.acc = Arrays.copyOf(this.acc == null ? new String[0] : this.acc, LookSlot.COUNT);
      var1.bust = this.bust;
      var1.bustX = this.bustX;
      var1.bustY = this.bustY;
      var1.bustZ = this.bustZ;
      var1.bustRot = this.bustRot;
      var1.uniboob = this.uniboob;
      var1.physics = this.physics;
      var1.hairStyle = HairStyles.knownStyle(this.hairStyle);
      var1.bow = HairStyles.knownBow(this.bow);
      var1.bowColour = this.bowColour;
      var1.face = this.face;
      var1.beard = HairStyles.knownBeard(this.beard);
      return var1;
   }

   public boolean bearded() {
      return this.beard != null && !this.beard.isEmpty();
   }

   public boolean styled() {
      return this.hairStyle != null && !this.hairStyle.isEmpty();
   }

   public boolean bowed() {
      return this.bow != null && !this.bow.isEmpty();
   }

   public int bowRgb() {
      return this.bowColour == -1 ? 10235701 : this.bowColour;
   }

   public String accessory(LookSlot var1) {
      return this.acc != null && var1.ordinal() < this.acc.length ? this.acc[var1.ordinal()] : null;
   }

   public void setAccessory(LookSlot var1, String var2) {
      if (this.acc == null || this.acc.length < LookSlot.COUNT) {
         this.acc = Arrays.copyOf(this.acc == null ? new String[0] : this.acc, LookSlot.COUNT);
      }

      this.acc[var1.ordinal()] = var2;
   }

   public float scale() {
      return this.height / 180.0F;
   }

   public boolean isDefault() {
      if (!this.styled()
         && !this.bearded()
         && !this.bowed()
         && this.face == 0
         && this.skin == -1
         && this.hair == -1
         && this.eyes == -1
         && this.height == 180
         && this.bust == 0) {
         if (this.acc != null) {
            for (String var4 : this.acc) {
               if (var4 != null) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean recolours() {
      return this.styled() || this.bearded() || this.bowed() || this.face != 0 || this.skin != -1 || this.hair != -1 || this.eyes != -1;
   }

   public long colourKey() {
      long var1 = (long)(this.skin & 33554431) << 50 ^ (long)(this.hair & 33554431) << 25 ^ this.eyes & 33554431;
      if (this.styled()) {
         var1 ^= this.hairStyle.hashCode() * -7046029254386353131L;
      }

      if (this.bowed()) {
         var1 ^= (this.bow.hashCode() * 31L + this.bowRgb()) * -2960836687051489901L;
      }

      if (this.bearded()) {
         var1 ^= this.beard.hashCode() * -6884282663029611473L;
      }

      return var1 ^ this.face * -4417276706812531889L;
   }

   public LookData forSex(boolean var1) {
      LookData var2 = this.sanitized(var1);
      HairStyles.Style var3 = HairStyles.style(var2.hairStyle);
      if (var3 != null && var3.female() != var1) {
         var2.hairStyle = "";
      }

      if (var1) {
         var2.beard = "";
      } else {
         var2.bow = "";
         var2.face = 0;
      }

      return var2;
   }

   public LookData sanitized(boolean var1) {
      LookData var2 = this.copy();
      var2.skin = skinTone(colour(this.skin));
      var2.hair = colour(this.hair);
      var2.eyes = colour(this.eyes);
      var2.height = clamp(this.height, MIN_CM, MAX_CM);

      for (LookSlot var6 : LookSlot.ALL) {
         String var7 = var2.accessory(var6);
         if (var7 != null && !LookAccessories.fits(var7, var6)) {
            var2.setAccessory(var6, null);
         }
      }

      var2.bust = var1 ? clamp(this.bust, 0, 100) : 0;
      var2.bustX = clamp(this.bustX, -10, 10);
      var2.bustY = clamp(this.bustY, -10, 10);
      var2.bustZ = clamp(this.bustZ, -10, 0);
      var2.bustRot = clamp(this.bustRot, 0, 10);
      var2.bowColour = colour(this.bowColour);
      var2.face = clamp(this.face, 0, 4);
      return var2;
   }

   private static int colour(int var0) {
      return var0 < 0 ? -1 : var0 & 16777215;
   }

   public static float skinSatMax(float var0) {
      return 0.78F - 0.25F * Math.max(0.0F, Math.min(1.0F, (var0 - 0.6F) / 0.4F));
   }

   public static float skinSatMin(float var0) {
      return 0.12F + 0.1F * Math.max(0.0F, Math.min(1.0F, (var0 - 0.7F) / 0.24000001F));
   }

   public static int skinTone(int var0) {
      if (var0 < 0) {
         return -1;
      } else {
         float[] var1 = toHsv(var0);
         float var2 = var1[0];
         float var3 = var1[1];
         float var4 = var1[2];
         boolean var5 = var2 >= 0.02F && var2 <= 0.14F;
         if (var5 && var4 >= 0.35000002F && var4 <= 0.95F && var3 >= skinSatMin(var4) - 0.01F && var3 <= skinSatMax(var4) + 0.01F) {
            return var0 & 16777215;
         } else {
            if (!var5) {
               float var6 = Math.abs(var2 - 0.03F);
               float var7 = Math.abs(var2 - 0.13F);
               var2 = Math.min(var6, 1.0F - var6) <= Math.min(var7, 1.0F - var7) ? 0.03F : 0.13F;
            }

            var4 = Math.max(0.36F, Math.min(0.94F, var4));
            var3 = Math.max(skinSatMin(var4), Math.min(skinSatMax(var4), var3));
            return hsv(var2, var3, var4);
         }
      }
   }

   public static int hsv(float var0, float var1, float var2) {
      float var3 = (var0 - (float)Math.floor(var0)) * 6.0F;
      int var4 = Math.min(5, (int)var3);
      float var5 = var3 - var4;
      float var6 = var2 * (1.0F - var1);
      float var7 = var2 * (1.0F - var1 * var5);
      float var8 = var2 * (1.0F - var1 * (1.0F - var5));
      float var9;
      float var10;
      float var11;
      switch (var4) {
         case 0:
            var9 = var2;
            var10 = var8;
            var11 = var6;
            break;
         case 1:
            var9 = var7;
            var10 = var2;
            var11 = var6;
            break;
         case 2:
            var9 = var6;
            var10 = var2;
            var11 = var8;
            break;
         case 3:
            var9 = var6;
            var10 = var7;
            var11 = var2;
            break;
         case 4:
            var9 = var8;
            var10 = var6;
            var11 = var2;
            break;
         default:
            var9 = var2;
            var10 = var6;
            var11 = var7;
      }

      return Math.round(var9 * 255.0F) << 16 | Math.round(var10 * 255.0F) << 8 | Math.round(var11 * 255.0F);
   }

   public static float[] toHsv(int var0) {
      float var1 = (var0 >> 16 & 0xFF) / 255.0F;
      float var2 = (var0 >> 8 & 0xFF) / 255.0F;
      float var3 = (var0 & 0xFF) / 255.0F;
      float var4 = Math.max(var1, Math.max(var2, var3));
      float var5 = Math.min(var1, Math.min(var2, var3));
      float var6 = var4 - var5;
      float var7;
      if (var6 <= 0.0F) {
         var7 = 0.0F;
      } else if (var4 == var1) {
         var7 = ((var2 - var3) / var6 + (var2 < var3 ? 6.0F : 0.0F)) / 6.0F;
      } else if (var4 == var2) {
         var7 = ((var3 - var1) / var6 + 2.0F) / 6.0F;
      } else {
         var7 = ((var1 - var2) / var6 + 4.0F) / 6.0F;
      }

      return new float[]{var7, var4 <= 0.0F ? 0.0F : var6 / var4, var4};
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public void write(FriendlyByteBuf var1) {
      var1.writeInt(this.skin);
      var1.writeInt(this.hair);
      var1.writeInt(this.eyes);
      var1.writeByte(this.height - 150);
      var1.writeByte(LookSlot.COUNT);

      for (LookSlot var5 : LookSlot.ALL) {
         String var6 = this.accessory(var5);
         var1.writeUtf(var6 == null ? "" : var6, 48);
      }

      var1.writeByte(this.bust);
      var1.writeByte(this.bustX);
      var1.writeByte(this.bustY);
      var1.writeByte(this.bustZ);
      var1.writeByte(this.bustRot);
      var1.writeByte((this.uniboob ? 1 : 0) | (this.physics ? 2 : 0));
   }

   public static LookData read(FriendlyByteBuf var0) {
      LookData var1 = new LookData();
      var1.skin = var0.readInt();
      var1.hair = var0.readInt();
      var1.eyes = var0.readInt();
      var1.height = 150 + (var0.readByte() & 255);
      if (var0.isReadable()) {
         int var2 = var0.readByte() & 255;

         for (int var3 = 0; var3 < var2 && var3 < 16; var3++) {
            String var4 = var0.readUtf(48);
            if (var3 < LookSlot.COUNT) {
               var1.acc[var3] = var4.isEmpty() ? null : var4;
            }
         }
      }

      if (var0.readableBytes() >= 6) {
         var1.bust = var0.readByte();
         var1.bustX = var0.readByte();
         var1.bustY = var0.readByte();
         var1.bustZ = var0.readByte();
         var1.bustRot = var0.readByte();
         byte var5 = var0.readByte();
         var1.uniboob = (var5 & 1) != 0;
         var1.physics = (var5 & 2) != 0;
      }

      return var1;
   }

   public void writeHair(FriendlyByteBuf var1) {
      var1.writeUtf(this.hairStyle == null ? "" : this.hairStyle, 32);
      var1.writeUtf(this.bow == null ? "" : this.bow, 32);
      var1.writeInt(this.bowColour);
      var1.writeByte(this.face);
      var1.writeUtf(this.beard == null ? "" : this.beard, 32);
   }

   public LookData readHair(FriendlyByteBuf var1) {
      if (!var1.isReadable()) {
         return this;
      } else {
         this.hairStyle = HairStyles.knownStyle(var1.readUtf(32));
         this.bow = HairStyles.knownBow(var1.readUtf(32));
         this.bowColour = var1.readInt();
         this.face = clamp(var1.readByte(), 0, 4);
         this.beard = HairStyles.knownBeard(var1.readUtf(32));
         return this;
      }
   }

   @Override
   public boolean equals(Object var1) {
      return !(var1 instanceof LookData var2)
         ? false
         : this.skin == var2.skin
            && this.hair == var2.hair
            && this.eyes == var2.eyes
            && this.height == var2.height
            && Arrays.equals((Object[])norm(this.acc), (Object[])norm(var2.acc))
            && this.bust == var2.bust
            && this.bustX == var2.bustX
            && this.bustY == var2.bustY
            && this.bustZ == var2.bustZ
            && this.bustRot == var2.bustRot
            && this.uniboob == var2.uniboob
            && this.physics == var2.physics
            && HairStyles.knownStyle(this.hairStyle).equals(HairStyles.knownStyle(var2.hairStyle))
            && HairStyles.knownBow(this.bow).equals(HairStyles.knownBow(var2.bow))
            && this.bowColour == var2.bowColour
            && this.face == var2.face
            && HairStyles.knownBeard(this.beard).equals(HairStyles.knownBeard(var2.beard));
   }

   private static String[] norm(String[] var0) {
      return Arrays.copyOf(var0 == null ? new String[0] : var0, LookSlot.COUNT);
   }

   @Override
   public int hashCode() {
      return Long.hashCode(this.colourKey()) * 31
         + this.height * 7
         + Arrays.hashCode((Object[])norm(this.acc))
         + this.bust
         + HairStyles.knownBow(this.bow).hashCode();
   }
}
