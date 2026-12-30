package com.flpv.server.combat;

import com.flpv.medical.FLPVBodyPart;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.LivingEntity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FLPVCombatDamageProfiler {
   private static final Logger LOGGER = LogManager.getLogger("FLPV-DamageProfiler");
   public static boolean ENABLED = false;

   private FLPVCombatDamageProfiler() {
   }

   public static void logHit(
      String var0,
      LivingEntity var1,
      LivingEntity var2,
      String var3,
      FLPVBodyPart var4,
      float var5,
      double var6,
      double var8,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      FLPVBodyPart var15,
      List<String> var16,
      String var17
   ) {
      if (ENABLED) {
         String var18 = var1 != null ? var1.getName().getString() : "Environment";
         String var19 = var2 != null ? var2.getName().getString() : "Unknown";
         String var20 = var16 != null && !var16.isEmpty() ? String.join(", ", var16) : "None";
         String var21 = var14 > 0.001F && var15 != null ? String.format(" -> +%.2f to %s", var14, var15.name()) : "None";
         String var22 = String.format(
            Locale.US,
            "[FLPV-DamageProfiler] [%s] Attacker='%s' (Weapon='%s') -> Victim='%s' | Part=%s | RawDmg=%.2f | SlotArmor=(def=%.1f, tough=%.1f) | AbsDmg=%.2f | FinalDmg=%.2f | PartHP: %.2f -> %.2f | Overflow: %s | Debuffs=[%s] | Status=%s",
            var0,
            var18,
            var3 != null ? var3 : "None",
            var19,
            var4 != null ? var4.name() : "BODY",
            var5,
            var6,
            var8,
            var10,
            var11,
            var12,
            var13,
            var21,
            var20,
            var17 != null ? var17 : "ALIVE"
         );
         LOGGER.info(var22);
      }
   }
}
