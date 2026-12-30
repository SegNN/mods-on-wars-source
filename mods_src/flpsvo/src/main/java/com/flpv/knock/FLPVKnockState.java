package com.flpv.knock;

import com.flpv.contracts.FLPVJobUnits;
import com.flpv.item.FLPVItems;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVPrisoners;
import com.flpv.medical.FLPVMedicine;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.util.FLPVUtils;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork.DownedState;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork.DownedStatePacket;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork.TimerStatePacket;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FLPVKnockState {
   private static final Logger LOGGER = LogManager.getLogger("FLPV-KnockBridge");
   private static final Map<UUID, Boolean> FALLBACK_KNOCKED = new ConcurrentHashMap<>();
   private static boolean reflectionInitialized = false;
   private static Class<?> downedManagerClass = null;
   private static Map<UUID, ?> downedMap = null;
   private static Map<Integer, ?> revivesMap = null;
   private static Map<Integer, UUID> byEntityIdMap = null;
   private static Method beginMethod = null;
   private static Method finishDeathMethod = null;
   private static Method reviveMethod = null;
   private static final Map<Class<?>, Object> REVIVER_READERS = new ConcurrentHashMap<>();
   private static final float BANDAGE_STEP = 0.005F;
   private static Method reviveProgress;
   private static Method reviveWith;
   private static Method reviveTouched;
   private static final Set<UUID> FINAL_DEATH_SET = ConcurrentHashMap.newKeySet();
   private static final UUID RPR_DRAG_SLOW = UUID.fromString("d327c9c3-473a-47df-b6c2-8fb86a21d5f7");

   private FLPVKnockState() {
   }

   private static void initReflection() {
      if (!reflectionInitialized) {
         reflectionInitialized = true;
         if (ModList.get().isLoaded("ragdollifiedpr")) {
            try {
               downedManagerClass = Class.forName("com.raiiiden.ragdollifiedpr.DownedManager");
               Field var0 = downedManagerClass.getDeclaredField("DOWNED");
               var0.setAccessible(true);
               downedMap = (Map<UUID, ?>)var0.get(null);

               try {
                  Field var1 = downedManagerClass.getDeclaredField("REVIVES");
                  var1.setAccessible(true);
                  revivesMap = (Map<Integer, ?>)var1.get(null);
               } catch (Throwable var6) {
               }

               try {
                  Field var8 = downedManagerClass.getDeclaredField("BY_ENTITY_ID");
                  var8.setAccessible(true);
                  byEntityIdMap = (Map<Integer, UUID>)var8.get(null);
               } catch (Throwable var5) {
               }

               beginMethod = downedManagerClass.getDeclaredMethod("begin", ServerPlayer.class, long.class);
               beginMethod.setAccessible(true);

               for (Method var4 : downedManagerClass.getDeclaredMethods()) {
                  if ("finishDeath".equals(var4.getName()) && var4.getParameterCount() == 2) {
                     var4.setAccessible(true);
                     finishDeathMethod = var4;
                  } else if ("revive".equals(var4.getName()) && var4.getParameterCount() == 2) {
                     var4.setAccessible(true);
                     reviveMethod = var4;
                  }
               }

               LOGGER.info("[FLPV-KnockBridge] Successfully hooked into Ragdollfield DownedManager!");
            } catch (Throwable var7) {
               LOGGER.error("[FLPV-KnockBridge] Failed to hook into Ragdollifiedpr DownedManager", var7);
            }
         }
      }
   }

   public static UUID getDownedPlayerUUID(int var0) {
      initReflection();
      return byEntityIdMap != null ? byEntityIdMap.get(var0) : null;
   }

   public static void cancelEnemyRevives(MinecraftServer var0) {
      if (var0 != null) {
         initReflection();
         if (revivesMap != null && !revivesMap.isEmpty() && byEntityIdMap != null) {
            try {
               Iterator var1 = revivesMap.entrySet().iterator();

               while (var1.hasNext()) {
                  Entry var2 = (Entry)var1.next();
                  Object var3 = var2.getKey();
                  Object var4 = var2.getValue();
                  if (var3 instanceof Integer var5 && var4 != null) {
                     UUID var6 = byEntityIdMap.get(var5);
                     if (var6 != null) {
                        UUID var7 = null;
                        Object var8 = REVIVER_READERS.computeIfAbsent(var4.getClass(), var0x -> {
                           try {
                              Method var1x = var0x.getMethod("reviver");
                              var1x.setAccessible(true);
                              return var1x;
                           } catch (Throwable var4x) {
                              try {
                                 Field var2x = var0x.getDeclaredField("reviver");
                                 var2x.setAccessible(true);
                                 return var2x;
                              } catch (Throwable var3x) {
                                 return Boolean.FALSE;
                              }
                           }
                        });

                        try {
                           if (var8 instanceof Method var9) {
                              var7 = (UUID)var9.invoke(var4);
                           } else if (var8 instanceof Field var10) {
                              var7 = (UUID)var10.get(var4);
                           }
                        } catch (Throwable var14) {
                        }

                        if (var7 != null) {
                           ServerPlayer var16 = var0.getPlayerList().getPlayer(var6);
                           ServerPlayer var17 = var0.getPlayerList().getPlayer(var7);
                           if (var16 != null && var17 != null) {
                              boolean var11 = FLPVFriendlyFire.sameFaction(var16, var17);
                              ItemStack var12 = var17.getMainHandItem();
                              boolean var13 = FLPVUtils.isBandage(var12);
                              if (!FLPVKpz.isCuffed(var7)
                                 && !var12.is((Item)FLPVItems.HANDCUFFS.get())
                                 && (var11 || var13 || FLPVPrisoners.reviveAllowed(var6, var7))) {
                                 if (!var13) {
                                    FLPVMedicine.lifting(var17, var16, 3);
                                 } else {
                                    bandageStep(var0, var2, var1, var16, var17, var12, var11);
                                 }
                              } else {
                                 var1.remove();
                              }
                           }
                        }
                     }
                  }
               }
            } catch (Throwable var15) {
            }
         }
      }
   }

   private static void bandageStep(
      MinecraftServer var0, Entry<Object, Object> var1, Iterator<?> var2, ServerPlayer var3, ServerPlayer var4, ItemStack var5, boolean var6
   ) throws ReflectiveOperationException {
      Object var7 = var1.getValue();
      if (reviveProgress == null) {
         Class var8 = var7.getClass();
         Method var9 = var8.getDeclaredMethod("progress", float.class);
         Method var10 = var8.getDeclaredMethod("lastInputTick");
         Method var11 = var8.getDeclaredMethod("progress");
         var9.setAccessible(true);
         var10.setAccessible(true);
         var11.setAccessible(true);
         reviveWith = var9;
         reviveTouched = var10;
         reviveProgress = var11;
      }

      if (var0.getTickCount() - (Long)reviveTouched.invoke(var7) <= 7L) {
         int var14 = FLPVMedicine.liftKind(var5);
         boolean var15 = var14 == 5;
         FLPVMedicine.lifting(var4, var3, var14);
         float var16 = (Float)reviveProgress.invoke(var7) + (var15 ? 2.0F : 1.0F) * 0.005F;
         if (var16 < 0.985F) {
            var1.setValue(reviveWith.invoke(var7, var16));
         } else {
            var2.remove();
            if (revive(var3)) {
               var3.setHealth(Math.max(var3.getHealth(), var15 ? 14.0F : 10.0F));
               FLPVMedicine.lifted(var4, var3, var14);
               if (var6) {
                  FLPVJobUnits.taskWith(var4, var3, FLPVJobUnits.Job.REVIVE, 10);
               }

               FLPVMedicine.spend(var4, var5);
               int var17 = var5.isEmpty() ? 0 : (var5.isDamageableItem() ? var5.getMaxDamage() - var5.getDamageValue() : 0);
               String var12 = var4.getGameProfile().getName();
               String var13 = var3.getGameProfile().getName();
               var4.sendSystemMessage(
                  Component.literal(
                     "§6[Медпомощь] §fВы подняли "
                        + (var6 ? "" : "врага ")
                        + "§e"
                        + var13
                        + "§f. "
                        + (var15 ? "В аптечке осталось: " + var17 + "." : "Потрачен 1 бинт.")
                  )
               );
               var3.sendSystemMessage(Component.literal("§6[Медпомощь] §fВас перевязал и поднял §e" + var12 + "§f."));
               FLPVActionLog.log(var12, var13, (var6 ? "поднял " : "поднял врага ") + (var15 ? "аптечкой" : "бинтом"));
            }
         }
      }
   }

   public static long knockedSince(UUID var0) throws ReflectiveOperationException {
      initReflection();
      Object var1 = downedMap == null ? null : downedMap.get(var0);
      return var1 == null ? -1L : ((Number)part(var1, "startedTick")).longValue();
   }

   private static Object part(Object var0, String var1) throws ReflectiveOperationException {
      Method var2 = var0.getClass().getDeclaredMethod(var1);
      var2.setAccessible(true);
      return var2.invoke(var0);
   }

   public static boolean prolong(ServerPlayer var0, int var1) throws ReflectiveOperationException {
      initReflection();
      Object var2 = downedMap == null ? null : downedMap.get(var0.getUUID());
      if (var2 == null) {
         return false;
      } else {
         RecordComponent[] var3 = var2.getClass().getRecordComponents();
         Class[] var4 = new Class[var3.length];
         Object[] var5 = new Object[var3.length];

         for (int var6 = 0; var6 < var3.length; var6++) {
            var4[var6] = var3[var6].getType();
            var5[var6] = part(var2, var3[var6].getName());
            if (var3[var6].getName().equals("durationTicks")) {
               var5[var6] = (Integer)var5[var6] + var1;
            }
         }

         Constructor var10 = var2.getClass().getDeclaredConstructor(var4);
         var10.setAccessible(true);
         Object var7 = var10.newInstance(var5);
         ((Map<UUID, Object>)downedMap).put(var0.getUUID(), var7);
         Vec3 var8 = (Vec3)part(var7, "position");
         int var9 = (Integer)part(var7, "entityId");
         DownedNetwork.broadcastAll(
            new DownedStatePacket(
               var9,
               var0.getUUID(),
               DownedState.STARTED,
               (Long)part(var7, "startedTick"),
               (Integer)part(var7, "durationTicks"),
               var8.x,
               var8.y,
               var8.z,
               (Float)part(var7, "bodyYaw"),
               (Float)part(var7, "pitch")
            )
         );
         DownedNetwork.broadcastAll(new TimerStatePacket(var9, (Integer)part(var7, "elapsedTicks"), (Boolean)part(var7, "timerPaused")));
         return true;
      }
   }

   public static boolean isKnocked(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         initReflection();
         if (downedMap != null) {
            try {
               if (downedMap.containsKey(var0)) {
                  return true;
               }
            } catch (Throwable var2) {
            }
         }

         return FALLBACK_KNOCKED.getOrDefault(var0, false);
      }
   }

   public static void clearStale(UUID var0) {
      if (var0 != null) {
         FALLBACK_KNOCKED.remove(var0);
         initReflection();
         if (downedMap != null) {
            try {
               downedMap.remove(var0);
            } catch (Throwable var2) {
            }
         }
      }
   }

   public static void setKnocked(UUID var0, boolean var1) {
      if (var0 != null) {
         if (var1) {
            FALLBACK_KNOCKED.put(var0, true);
         } else {
            FALLBACK_KNOCKED.remove(var0);
         }
      }
   }

   public static boolean tryKnockdown(ServerPlayer var0, DamageSource var1) {
      if (var0 == null || !var0.isAlive() || var0.isCreative() || var0.isSpectator()) {
         return false;
      } else if (isKnocked(var0.getUUID())) {
         return false;
      } else if (FLPVVehicleLastStand.noKnockdown(var0)) {
         return false;
      } else {
         initReflection();
         if (beginMethod != null) {
            try {
               long var2 = var0.server != null ? var0.server.getTickCount() : 0L;
               beginMethod.invoke(null, var0, var2);
               FALLBACK_KNOCKED.remove(var0.getUUID());
               var0.setHealth(5.0F);
               LOGGER.info("[FLPV-KnockBridge] Player '{}' entered Ragdollfield DOWNED state with 5 HP!", var0.getName().getString());
               return true;
            } catch (Throwable var4) {
               LOGGER.error("[FLPV-KnockBridge] Failed to invoke DownedManager.begin for " + var0.getName().getString(), var4);
            }
         }

         FALLBACK_KNOCKED.put(var0.getUUID(), true);
         var0.setHealth(5.0F);
         return true;
      }
   }

   public static boolean revive(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         initReflection();
         FALLBACK_KNOCKED.remove(var0.getUUID());
         if (downedMap != null && reviveMethod != null) {
            try {
               Object var1 = downedMap.get(var0.getUUID());
               if (var1 != null) {
                  reviveMethod.invoke(null, var0, var1);
                  return true;
               }
            } catch (Throwable var2) {
               LOGGER.error("[FLPV-KnockBridge] Failed to invoke DownedManager.revive", var2);
            }
         }

         return false;
      }
   }

   public static boolean isFinalizingDeath(UUID var0) {
      return var0 != null && FINAL_DEATH_SET.contains(var0);
   }

   public static void markFinalDeath(UUID var0) {
      if (var0 != null) {
         FINAL_DEATH_SET.add(var0);
      }
   }

   public static void clearFinalDeath(UUID var0) {
      if (var0 != null) {
         FINAL_DEATH_SET.remove(var0);
      }
   }

   public static boolean finishDeath(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         initReflection();
         UUID var1 = var0.getUUID();
         markFinalDeath(var1);
         FALLBACK_KNOCKED.remove(var1);
         if (downedMap != null && finishDeathMethod != null) {
            try {
               Object var2 = downedMap.get(var1);
               if (var2 != null) {
                  finishDeathMethod.invoke(null, var0, var2);
                  return true;
               }
            } catch (Throwable var3) {
               LOGGER.error("[FLPV-KnockBridge] Failed to invoke DownedManager.finishDeath", var3);
            }
         }

         return false;
      }
   }

   public static void clearLeftoverOnLogin(ServerPlayer var0) {
      if (var0 != null && !isKnocked(var0.getUUID())) {
         FINAL_DEATH_SET.remove(var0.getUUID());
         if (var0.isNoGravity()) {
            var0.setNoGravity(false);
            var0.setDeltaMovement(Vec3.ZERO);
            var0.fallDistance = 0.0F;
            LOGGER.info("[FLPV-KnockBridge] {} logged in with the NoGravity of a knockdown cut by a restart: gravity back", var0.getGameProfile().getName());
         }

         AttributeInstance var1 = var0.getAttribute(Attributes.MOVEMENT_SPEED);
         if (var1 != null && var1.getModifier(RPR_DRAG_SLOW) != null) {
            var1.removeModifier(RPR_DRAG_SLOW);
         }
      }
   }

   public static void clear() {
      FALLBACK_KNOCKED.clear();
      FINAL_DEATH_SET.clear();
   }
}
