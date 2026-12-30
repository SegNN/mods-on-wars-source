package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

public final class FLPVParCoolServer {
   private static final String PROFILE = "flpv_parcool_profile.v26";
   private static final String[] KEEP = new String[]{"fast_run", "vault", "hang_on", "climb_up", "hang_down"};
   private static final String[] OFF = new String[]{
      "wall_jump",
      "wall_run",
      "horizontal_wall_run",
      "long_jump",
      "charge_jump",
      "trick_jump",
      "skydive",
      "dive",
      "castaway",
      "grapple",
      "fast_swim",
      "dodge",
      "crawl",
      "slide",
      "pole_climb",
      "breakfall",
      "slide_down",
      "ride_zipline",
      "hide_in_block"
   };
   private static final Map<String, int[]> COSTS = Map.of(
      "fast_run",
      new int[]{0, 0, 0},
      "vault",
      new int[]{10, 0, 0},
      "climb_up",
      new int[]{15, 0, 0},
      "hang_on",
      new int[]{0, 1, 0},
      "hang_down",
      new int[]{0, 0, 0},
      "wall_jump",
      new int[]{20, 0, 0}
   );

   private FLPVParCoolServer() {
   }

   @SubscribeEvent
   public static void starting(ServerStartingEvent var0) {
      if (ModList.get().isLoaded("parcool")) {
         try {
            Class var1 = Class.forName("com.alrex.parcool.ParCool");
            Object var2 = var1.getMethod("getConfig").invoke(null);
            Object var3 = var2.getClass().getMethod("server").invoke(var2);
            int var4 = 0;

            for (String var8 : new String[]{"enableSkillTree", "damageWithoutGlove"}) {
               BooleanValue var9 = (BooleanValue)var3.getClass().getField(var8).get(var3);
               if ((Boolean)var9.get()) {
                  var9.set(false);
                  var9.save();
                  var4++;
               }
            }

            if (var4 > 0) {
               FLPV.LOGGER.info("FrontPunch: ParCool: the skill tree is off, everybody can use all of the actions at once");
            }

            Path var11 = var0.getServer().getWorldPath(LevelResource.ROOT).resolve("serverconfig");
            Path var12 = var11.resolve("flpv_parcool_profile.v26");
            if (Files.exists(var12)) {
               return;
            }

            int var13 = applyProfile(var1, var3);
            Files.createDirectories(var11);
            Files.writeString(
               var12,
               "FrontPunch set the ParCool actions of this world once (some switched off, cheaper stamina): "
                  + var13
                  + " settings. Delete this file to set them again.\n"
            );
            FLPV.LOGGER.info("FrontPunch: ParCool: the movement profile is set ({} settings)", var13);
         } catch (Throwable var10) {
            FLPV.LOGGER.warn("FrontPunch: could not set up the server side of ParCool", var10);
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      noFastRunSpeed(var0.getEntity());
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent var0) {
      noFastRunSpeed(var0.getEntity());
   }

   private static void noFastRunSpeed(Player var0) {
      if (var0 != null && !var0.level().isClientSide && ModList.get().isLoaded("parcool")) {
         try {
            Object var1 = Class.forName("com.alrex.parcool.api.ParCoolAttributes").getField("FAST_RUN_SPEED").get(null);
            Attribute var2 = (Attribute)var1.getClass().getMethod("get").invoke(var1);
            AttributeInstance var3 = var0.getAttribute(var2);
            if (var3 != null && var3.getBaseValue() != 0.0) {
               var3.setBaseValue(0.0);
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("FrontPunch: could not take the extra speed off the ParCool fast run", var4);
         }
      }
   }

   static int applyProfile(Class<?> var0, Object var1) throws Exception {
      Object var2 = var0.getMethod("getActionRegistry").invoke(null);
      Map<ResourceLocation, Object> var3 = (Map<ResourceLocation, Object>)var2.getClass().getMethod("getRegisteredActions").invoke(var2);
      Class var4 = Class.forName("com.alrex.parcool.api.action.ActionEntry");
      Method var5 = var1.getClass().getMethod("get", var4);
      int var6 = 0;

      for (Entry<ResourceLocation, Object> var8 : var3.entrySet()) {
         String var9 = var8.getKey().getPath();
         Object var10 = var5.invoke(var1, var8.getValue());
         if (var10 != null) {
            for (String var14 : OFF) {
               if (var14.equals(var9)) {
                  BooleanValue var15 = (BooleanValue)var10.getClass().getMethod("permit").invoke(var10);
                  var15.set(false);
                  var15.save();
                  var6++;
               }
            }

            for (String var22 : KEEP) {
               if (var22.equals(var9)) {
                  BooleanValue var24 = (BooleanValue)var10.getClass().getMethod("permit").invoke(var10);
                  var24.set(true);
                  var24.save();
                  var6++;
               }
            }

            int[] var17 = COSTS.get(var9);
            if (var17 != null) {
               String[] var19 = new String[]{"costOnStart", "costOnWorking", "costOnFinish"};

               for (int var21 = 0; var21 < 3; var21++) {
                  IntValue var23 = (IntValue)var10.getClass().getMethod(var19[var21]).invoke(var10);
                  var23.set(var17[var21]);
                  var23.save();
                  var6++;
               }
            }
         }
      }

      return var6;
   }
}
