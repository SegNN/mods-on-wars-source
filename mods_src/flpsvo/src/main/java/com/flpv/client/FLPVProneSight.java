package com.flpv.client;

import com.flpv.FLPV;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVProneSight {
   private static final int PRONE = 2;
   private static final int LIES = 4;
   private static final int STANDS = 10;
   private static final long OURS = -1L;
   private static final Map<Integer, Integer> DOUBT = new HashMap<>();
   private static ClientLevel level;
   private static Map<Integer, Object> states;
   private static Constructor<?> state;
   private static Method phase;
   private static Method revision;
   private static Method anchor;
   private static boolean looked;
   private static boolean missing;

   private FLPVProneSight() {
   }

   private static boolean lookUp() {
      if (looked) {
         return !missing;
      } else {
         looked = true;

         try {
            Field var0 = Class.forName("com.locknar.taczammocheck.prone.ProneClient").getDeclaredField("STATES");
            var0.setAccessible(true);
            states = (Map<Integer, Object>)var0.get(null);
            Class var1 = Class.forName("com.locknar.taczammocheck.prone.ProneNetwork$Sync");
            state = var1.getConstructor(int.class, UUID.class, int.class, long.class, float.class, long.class, int.class, float.class);
            phase = var1.getMethod("phase");
            revision = var1.getMethod("revision");
            anchor = var1.getMethod("anchor");
         } catch (Throwable var2) {
            off(var2);
         }

         return !missing;
      }
   }

   private static void off(Throwable var0) {
      missing = true;
      FLPV.LOGGER.warn("[FLPV] who lies is left to locknar_doorkick alone: {}", var0.toString());
   }

   @SubscribeEvent
   public static void gone(EntityLeaveLevelEvent var0) {
      if (var0.getLevel().isClientSide() && var0.getEntity() instanceof AbstractClientPlayer var1 && !(var1 instanceof LocalPlayer) && !missing && lookUp()) {
         states.remove(var1.getId());
         DOUBT.remove(var1.getId());
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.phase == Phase.END && var1.level != null && !missing && lookUp()) {
         if (level != var1.level) {
            level = var1.level;
            DOUBT.clear();
         }

         try {
            for (AbstractClientPlayer var3 : var1.level.players()) {
               if (var3 != var1.player) {
                  Object var4 = states.get(var3.getId());
                  boolean var5 = var3.getPose() == Pose.SWIMMING;
                  boolean var6 = var5 && !var3.isInWater() && !var3.isPassenger() && !var3.isFallFlying();
                  if (var4 == null && !var6) {
                     DOUBT.remove(var3.getId());
                  } else {
                     boolean var7 = var4 != null && (Long)revision.invoke(var4) == -1L;
                     switch (what(var6, var5, var4 == null ? -1 : (Integer)phase.invoke(var4), var7, DOUBT.getOrDefault(var3.getId(), 0))) {
                        case 0:
                           DOUBT.remove(var3.getId());
                           break;
                        case 1:
                           DOUBT.merge(var3.getId(), 1, Integer::sum);
                           break;
                        case 2:
                           DOUBT.remove(var3.getId());
                           if (!var7 || Math.abs(Mth.wrapDegrees((Float)anchor.invoke(var4) - var3.yBodyRot)) > 1.0F) {
                              states.put(
                                 var3.getId(),
                                 state.newInstance(var3.getId(), var3.getUUID(), 2, var3.level().getGameTime(), var3.yBodyRot, -1L, 0, var3.yBodyRot)
                              );
                           }
                           break;
                        default:
                           DOUBT.remove(var3.getId());
                           states.remove(var3.getId());
                     }
                  }
               }
            }
         } catch (Throwable var8) {
            off(var8);
         }
      }
   }

   static int what(boolean var0, boolean var1, int var2, boolean var3, int var4) {
      if (var0) {
         return var3 ? 2 : (var2 != -1 ? 0 : (var4 + 1 >= 4 ? 2 : 1));
      } else {
         return var3 ? 3 : (!var1 && var2 == 2 ? (var4 + 1 >= 10 ? 3 : 1) : 0);
      }
   }
}
