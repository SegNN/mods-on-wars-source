package com.flpv.compat.emf;

import com.flpv.FLPV;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

public final class EmfPoseCompat {
   static final boolean ENABLED = flag("flpv.emfCompat");
   static final boolean TACZ = ENABLED && flag("flpv.emfCompat.tacz");
   static final boolean PARCOOL = ENABLED && flag("flpv.emfCompat.parcool");
   static final boolean PRONE = ENABLED && flag("flpv.emfCompat.prone");
   static final boolean EXECUTION = ENABLED && flag("flpv.emfCompat.execution");
   static final boolean FADE = flag("flpv.emfCompat.fade");
   static final boolean CROUCH_FIX = ENABLED && flag("flpv.emfCompat.crouchFix");
   private static volatile boolean active;
   private static boolean taczLoaded;
   private static boolean parCoolLoaded;
   private static boolean proneLoaded;

   private EmfPoseCompat() {
   }

   private static boolean flag(String var0) {
      return !"false".equalsIgnoreCase(System.getProperty(var0));
   }

   public static void register() {
      if (ENABLED && ModList.get().isLoaded("entity_model_features")) {
         taczLoaded = TACZ && ModList.get().isLoaded("tacz");
         parCoolLoaded = PARCOOL && ModList.get().isLoaded("parcool");
         proneLoaded = PRONE && classPresent("com.locknar.taczammocheck.prone.ProneClient");
         if (taczLoaded || parCoolLoaded || proneLoaded || EXECUTION) {
            try {
               if (EmfAnimationHook.register()) {
                  active = true;
                  FLPV.LOGGER
                     .info(
                        "FrontPunch: the poses of {}{}{}{} are kept over the animation pack (Entity Model Features hook)",
                        new Object[]{
                           taczLoaded ? "TaCZ" : "",
                           taczLoaded && parCoolLoaded ? " and " : "",
                           parCoolLoaded ? "ParCool" : "",
                           proneLoaded ? " + prone" : " (no prone)"
                        }
                     );
               }
            } catch (Throwable var1) {
               FLPV.LOGGER
                  .warn("FrontPunch: cannot register the pose hook of Entity Model Features; the pack animation overwrites the poses of TaCZ and ParCool", var1);
            }
         }
      }
   }

   public static void capture(AbstractClientPlayer var0, PlayerModel<?> var1, float var2) {
      if (active) {
         if (!isLocalPlayerInFirstPerson(var0.getUUID())) {
            if (taczLoaded) {
               EmfTaczPose.capture(var0, var1, var2);
            }

            if (parCoolLoaded) {
               EmfParCoolPose.capture(var0, var1);
            }

            if (proneLoaded) {
               EmfPronePose.capture(var0, var1, var2);
            }

            if (EXECUTION) {
               EmfExecutionPose.capture(var0, var1, var2);
            }
         }
      }
   }

   private static boolean classPresent(String var0) {
      try {
         Class.forName(var0, false, EmfPoseCompat.class.getClassLoader());
         return true;
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean hidesHeldItems(Player var0) {
      return active && parCoolLoaded && EmfParCoolPose.hanging(var0.getUUID());
   }

   static boolean isLocalPlayerInFirstPerson(UUID var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.player != null && var1.player.getUUID().equals(var0) ? var1.options.getCameraType().isFirstPerson() && var1.getCameraEntity() == var1.player : false;
   }
}
