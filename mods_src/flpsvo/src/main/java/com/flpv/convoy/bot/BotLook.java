package com.flpv.convoy.bot;

import com.flpv.convoy.ConvoySide;
import com.mojang.authlib.GameProfile;
import java.util.UUID;

public record BotLook(BotLook.Kind kind, int variant) {
   private static final long MARK = 5065512012294870065L;
   public static final int VARIANTS = 16777216;

   public static BotLook of(ConvoyBotEntity var0) {
      return new BotLook(var0.isRaider() ? BotLook.Kind.RAIDER : (var0.side() == ConvoySide.USA ? BotLook.Kind.NATO : BotLook.Kind.RF), var0.variant());
   }

   public static BotLook of(GameProfile var0) {
      UUID var1 = var0 == null ? null : var0.getId();
      if (var1 != null && var1.getMostSignificantBits() == 5065512012294870065L) {
         long var2 = var1.getLeastSignificantBits();
         int var4 = (int)(var2 >>> 32);
         return var4 >= 0 && var4 < BotLook.Kind.values().length ? new BotLook(BotLook.Kind.values()[var4], (int)var2 & 2147483647) : null;
      } else {
         return null;
      }
   }

   public GameProfile profile() {
      return new GameProfile(
         new UUID(5065512012294870065L, (long)this.kind.ordinal() << 32 | this.variant & 4294967295L), "fp_raider_" + (Math.floorMod(this.variant, 2) + 1)
      );
   }

   public String uniform() {
      return switch (this.kind) {
         case NATO -> "pendos_" + (Math.floorMod(this.variant, 4) + 1);
         case RF -> "igil_" + (Math.floorMod(this.variant, 4) + 1);
         case RAIDER -> "chvk_" + (Math.floorMod(this.variant, 2) + 1);
      };
   }

   public int pick(int var1, int var2) {
      long var3 = this.variant * -7046029254386353131L ^ var1 * -4417276706812531889L ^ this.kind.ordinal() * 1609587929392839161L;
      var3 ^= var3 >>> 32;
      var3 *= -2960836687051489901L;
      var3 ^= var3 >>> 29;
      return var2 <= 1 ? 0 : (int)Math.floorMod(var3, (long)var2);
   }

   public static enum Kind {
      NATO("Боец НАТО"),
      RF("Боец РФ"),
      RAIDER("Мародёр");

      public final String title;

      private Kind(String var3) {
         this.title = var3;
      }
   }
}
