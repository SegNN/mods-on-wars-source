package com.flpv.client;

import com.flpv.FLPV;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVDownedBodyGuard {
   static final int WAIT_TICKS = 40;
   private static Field downedField;
   private static boolean broken;
   private static final Map<Integer, Integer> MISSING = new HashMap<>();

   private FLPVDownedBodyGuard() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !broken) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null && var1.level.getGameTime() % 5L == 0L) {
            Map var2 = downed();
            if (var2 != null) {
               MISSING.keySet().retainAll(var2.keySet());

               for (Object var4 : var2.keySet()) {
                  if (var4 instanceof Integer var5) {
                     if (!(var1.level.getEntity(var5) instanceof Player var7 && var7 != var1.player && var7.isAlive())) {
                        MISSING.remove(var5);
                     } else if (RagdollifiedApi.hasRagdoll(var5)) {
                        MISSING.remove(var5);
                     } else {
                        int var8 = MISSING.merge(var5, 5, Integer::sum);
                        if (var8 >= 40) {
                           MISSING.put(var5, -1073741824);
                           boolean var9 = false;

                           try {
                              var9 = RagdollifiedApi.spawn(var7);
                           } catch (Throwable var11) {
                              FLPV.LOGGER.warn("[FLPV] could not make the body of the downed {} here", var7.getGameProfile().getName(), var11);
                           }

                           if (!var9) {
                              RagdollifiedApi.setEntityHidden(var5, false);
                           }

                           FLPV.LOGGER
                              .info(
                                 "[FLPV] downed {}: no body came from the server in {} ticks, {}",
                                 new Object[]{var7.getGameProfile().getName(), 40, var9 ? "made one here" : "shown as a player"}
                              );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean isDowned(int var0) {
      Map var1 = downed();
      return var1 != null && var1.containsKey(var0);
   }

   private static Map<?, ?> downed() {
      try {
         if (downedField == null) {
            if (!ModList.get().isLoaded("ragdollifiedpr")) {
               broken = true;
               return null;
            }

            downedField = Class.forName("com.raiiiden.ragdollifiedpr.client.ClientDownedState").getDeclaredField("DOWNED");
            downedField.setAccessible(true);
         }

         return (Map<?, ?>)downedField.get(null);
      } catch (Throwable var1) {
         broken = true;
         FLPV.LOGGER.warn("[FLPV] the downed bodies of Ragdollified Revive cannot be checked", var1);
         return null;
      }
   }
}
