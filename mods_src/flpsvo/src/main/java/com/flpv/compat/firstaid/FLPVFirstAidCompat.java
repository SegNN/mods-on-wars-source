package com.flpv.compat.firstaid;

import com.flpv.medical.FLPVBodyPart;
import ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem;
import ichttt.mods.firstaid.api.damagesystem.AbstractDamageablePart;
import ichttt.mods.firstaid.api.damagesystem.AbstractPlayerDamageModel;
import ichttt.mods.firstaid.api.enums.EnumPlayerPart;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FLPVFirstAidCompat {
   private static final Logger LOGGER = LogManager.getLogger("FLPV-FirstAidCompat");

   private FLPVFirstAidCompat() {
   }

   public static boolean isLoaded() {
      return ModList.get().isLoaded("firstaid");
   }

   public static EnumPlayerPart toEnumPart(FLPVBodyPart var0) {
      if (var0 == null) {
         return EnumPlayerPart.BODY;
      } else {
         return switch (var0) {
            case HEAD -> EnumPlayerPart.HEAD;
            case BODY -> EnumPlayerPart.BODY;
            case RIGHT_ARM -> EnumPlayerPart.RIGHT_ARM;
            case LEFT_ARM -> EnumPlayerPart.LEFT_ARM;
            case RIGHT_LEG -> EnumPlayerPart.RIGHT_LEG;
            case LEFT_LEG -> EnumPlayerPart.LEFT_LEG;
            case RIGHT_FOOT -> EnumPlayerPart.RIGHT_FOOT;
            case LEFT_FOOT -> EnumPlayerPart.LEFT_FOOT;
         };
      }
   }

   public static FLPVBodyPart fromEnumPart(EnumPlayerPart var0) {
      if (var0 == null) {
         return FLPVBodyPart.BODY;
      } else {
         return switch (var0) {
            case HEAD -> FLPVBodyPart.HEAD;
            case BODY -> FLPVBodyPart.BODY;
            case RIGHT_ARM -> FLPVBodyPart.RIGHT_ARM;
            case LEFT_ARM -> FLPVBodyPart.LEFT_ARM;
            case RIGHT_LEG -> FLPVBodyPart.RIGHT_LEG;
            case LEFT_LEG -> FLPVBodyPart.LEFT_LEG;
            case RIGHT_FOOT -> FLPVBodyPart.RIGHT_FOOT;
            case LEFT_FOOT -> FLPVBodyPart.LEFT_FOOT;
            default -> throw new IncompatibleClassChangeError();
         };
      }
   }

   public static AbstractDamageablePart getDamageablePart(AbstractPlayerDamageModel var0, FLPVBodyPart var1) {
      if (var0 != null && var1 != null) {
         return switch (var1) {
            case HEAD -> var0.HEAD;
            case BODY -> var0.BODY;
            case RIGHT_ARM -> var0.RIGHT_ARM;
            case LEFT_ARM -> var0.LEFT_ARM;
            case RIGHT_LEG -> var0.RIGHT_LEG;
            case LEFT_LEG -> var0.LEFT_LEG;
            case RIGHT_FOOT -> var0.RIGHT_FOOT;
            case LEFT_FOOT -> var0.LEFT_FOOT;
         };
      } else {
         return null;
      }
   }

   public static boolean applyDamage(ServerPlayer var0, FLPVBodyPart var1, float var2, DamageSource var3, boolean var4) {
      FLPVFirstAidCompat.DamageResult var5 = applyDamageDetailed(var0, var1, var2, var3, var4);
      return var5.success();
   }

   public static FLPVFirstAidCompat.DamageResult applyDamageDetailed(ServerPlayer var0, FLPVBodyPart var1, float var2, DamageSource var3, boolean var4) {
      if (var0 != null && var0.isAlive() && !(var2 <= 1.0E-4F)) {
         try {
            LazyOptional var5 = var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE);
            if (var5.isPresent()) {
               AbstractPlayerDamageModel var6 = (AbstractPlayerDamageModel)var5.resolve().get();
               AbstractDamageablePart var7 = getDamageablePart(var6, var1);
               if (var7 != null) {
                  float var8 = var7.currentHealth;
                  float var9 = 0.0F;
                  FLPVBodyPart var10 = null;
                  float var11 = 0.0F;
                  if (var7.currentHealth >= var2) {
                     var7.currentHealth -= var2;
                  } else {
                     var9 = var2 - var7.currentHealth;
                     var7.currentHealth = 0.0F;
                     if (var4 && var9 > 0.001F) {
                        var11 = var9 * 0.75F;
                        switch (var1) {
                           case RIGHT_ARM:
                           case LEFT_ARM:
                           case RIGHT_LEG:
                           case LEFT_LEG:
                              var10 = FLPVBodyPart.BODY;
                              applyPartDamageWithOverflow(var6, FLPVBodyPart.BODY, var6.BODY, var11, false);
                              break;
                           case RIGHT_FOOT:
                              var10 = FLPVBodyPart.RIGHT_LEG;
                              applyPartDamageWithOverflow(var6, FLPVBodyPart.RIGHT_LEG, var6.RIGHT_LEG, var11, true);
                              break;
                           case LEFT_FOOT:
                              var10 = FLPVBodyPart.LEFT_LEG;
                              applyPartDamageWithOverflow(var6, FLPVBodyPart.LEFT_LEG, var6.LEFT_LEG, var11, true);
                        }
                     }
                  }

                  float var12 = var7.currentHealth;
                  float var13 = var6.HEAD != null ? var6.HEAD.currentHealth : 0.0F;
                  float var14 = var6.BODY != null ? var6.BODY.currentHealth : 0.0F;
                  boolean var15 = var13 <= 0.0F || var14 <= 0.0F;
                  syncModel(var0, var6);
                  return new FLPVFirstAidCompat.DamageResult(true, var8, var12, var2, var11, var10, var15);
               }
            }
         } catch (Throwable var16) {
            LOGGER.error("[FLPV-FirstAidCompat] Failed to apply damage to FirstAid model", var16);
         }

         return new FLPVFirstAidCompat.DamageResult(false, 0.0F, 0.0F, 0.0F, 0.0F, null, false);
      } else {
         return new FLPVFirstAidCompat.DamageResult(false, 0.0F, 0.0F, 0.0F, 0.0F, null, false);
      }
   }

   private static void applyPartDamageWithOverflow(AbstractPlayerDamageModel var0, FLPVBodyPart var1, AbstractDamageablePart var2, float var3, boolean var4) {
      if (var2 != null && !(var3 <= 0.0F)) {
         if (var2.currentHealth >= var3) {
            var2.currentHealth -= var3;
         } else {
            float var5 = var3 - var2.currentHealth;
            var2.currentHealth = 0.0F;
            if (var4 && var5 > 0.001F) {
               float var6 = var5 * 0.75F;
               switch (var1) {
                  case RIGHT_ARM:
                  case LEFT_ARM:
                  case RIGHT_LEG:
                  case LEFT_LEG:
                     applyPartDamageWithOverflow(var0, FLPVBodyPart.BODY, var0.BODY, var6, false);
                     break;
                  case RIGHT_FOOT:
                     applyPartDamageWithOverflow(var0, FLPVBodyPart.RIGHT_LEG, var0.RIGHT_LEG, var6, true);
                     break;
                  case LEFT_FOOT:
                     applyPartDamageWithOverflow(var0, FLPVBodyPart.LEFT_LEG, var0.LEFT_LEG, var6, true);
               }
            }
         }
      }
   }

   public static void resetPlayer(ServerPlayer var0) {
      if (var0 != null) {
         try {
            var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE).ifPresent(var1 -> {
               resetPart(var1.HEAD);
               resetPart(var1.BODY);
               resetPart(var1.LEFT_ARM);
               resetPart(var1.RIGHT_ARM);
               resetPart(var1.LEFT_LEG);
               resetPart(var1.RIGHT_LEG);
               resetPart(var1.LEFT_FOOT);
               resetPart(var1.RIGHT_FOOT);
               syncModel(var0, var1);
            });
         } catch (Throwable var2) {
         }
      }
   }

   private static void resetPart(AbstractDamageablePart var0) {
      if (var0 != null) {
         var0.currentHealth = var0.getMaxHealth();
      }
   }

   public static void healPart(ServerPlayer var0, FLPVBodyPart var1, float var2, boolean var3) {
      if (var0 != null && var0.isAlive()) {
         try {
            var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE).ifPresent(var4 -> {
               AbstractDamageablePart var5x = getDamageablePart(var4, var1);
               if (var5x != null) {
                  if (var3) {
                     var5x.currentHealth = var5x.getMaxHealth();
                  } else {
                     var5x.currentHealth = Math.min((float)var5x.getMaxHealth(), var5x.currentHealth + var2);
                  }

                  syncModel(var0, var4);
               }
            });
         } catch (Throwable var5) {
         }
      }
   }

   public static float getPartHealth(ServerPlayer var0, FLPVBodyPart var1) {
      if (var0 != null && var1 != null) {
         try {
            LazyOptional var2 = var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE);
            if (var2.isPresent()) {
               AbstractDamageablePart var3 = getDamageablePart((AbstractPlayerDamageModel)var2.resolve().get(), var1);
               if (var3 != null) {
                  return var3.currentHealth;
               }
            }
         } catch (Throwable var4) {
         }

         return 0.0F;
      } else {
         return 0.0F;
      }
   }

   public static boolean hasBrokenLegs(ServerPlayer var0) {
      if (var0 != null && var0.isAlive()) {
         try {
            LazyOptional var1 = var0.getCapability(CapabilityExtendedHealthSystem.INSTANCE);
            if (var1.isPresent()) {
               AbstractPlayerDamageModel var2 = (AbstractPlayerDamageModel)var1.resolve().get();
               return var2.LEFT_LEG != null && var2.LEFT_LEG.currentHealth <= 0.05F
                  || var2.RIGHT_LEG != null && var2.RIGHT_LEG.currentHealth <= 0.05F
                  || var2.LEFT_FOOT != null && var2.LEFT_FOOT.currentHealth <= 0.05F
                  || var2.RIGHT_FOOT != null && var2.RIGHT_FOOT.currentHealth <= 0.05F;
            }
         } catch (Throwable var3) {
         }

         return false;
      } else {
         return false;
      }
   }

   public static void syncModel(ServerPlayer var0, AbstractPlayerDamageModel var1) {
      if (var0 != null && var1 != null) {
         try {
            Class var2 = Class.forName("ichttt.mods.firstaid.common.network.MessageSyncDamageModel");
            Constructor var3 = var2.getDeclaredConstructor(AbstractPlayerDamageModel.class);
            var3.setAccessible(true);
            Object var4 = var3.newInstance(var1);
            Class var5 = Class.forName("ichttt.mods.firstaid.FirstAid");
            Field var6 = var5.getDeclaredField("NETWORKING");
            var6.setAccessible(true);
            Object var7 = var6.get(null);
            Method var8 = var7.getClass().getMethod("sendTo", Object.class, ServerPlayer.class);
            var8.invoke(var7, var4, var0);
         } catch (Throwable var9) {
         }
      }
   }

   public record DamageResult(
      boolean success, float hpBefore, float hpAfter, float damageApplied, float overflowDamage, FLPVBodyPart overflowTarget, boolean isDead
   ) {
   }
}
