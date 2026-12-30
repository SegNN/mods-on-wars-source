package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import com.tacz.guns.api.item.IGun;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "flpv",
   bus = Bus.MOD
)
public final class FLPVEmoteGuard {
   private static final Set<String> DRONE_CONTROLS = Set.of("fpv_controller", "monitor_control");
   public static Predicate<Player> remoteView = var0 -> false;
   private static Method playing;
   private static boolean playingLooked;

   private FLPVEmoteGuard() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent var0) {
      var0.enqueueWork(() -> register("io.github.kosmx.emotes.api.events.server.ServerEmoteEvents", FLPVEmoteGuard::serverPlayer));
   }

   public static String refusal(Player var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            if (IvfFleet.ridden(var0) != null) {
               return "В технике эмоции недоступны.";
            }
         } catch (Throwable var2) {
         }

         if (var0.getVehicle() != null && var0.getVehicle().getClass().getName().startsWith("ivf.")) {
            return "В технике эмоции недоступны.";
         } else if (dronePilot(var0)) {
            return "Во время управления дроном эмоции недоступны.";
         } else {
            return gunInHand(var0) ? "С оружием в руках эмоции недоступны: уберите его." : null;
         }
      }
   }

   public static boolean gunInHand(Player var0) {
      try {
         return IGun.getIGunOrNull(var0.getMainHandItem()) != null || IGun.getIGunOrNull(var0.getOffhandItem()) != null;
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean dronePilot(Player var0) {
      return !droneControl(var0.getMainHandItem()) && !droneControl(var0.getOffhandItem()) && !remoteView.test(var0)
         ? var0 instanceof ServerPlayer var1 && var1.getCamera() != var1
         : true;
   }

   private static boolean droneControl(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && "fullfud".equals(var1.getNamespace()) && DRONE_CONTROLS.contains(var1.getPath());
      } else {
         return false;
      }
   }

   private static Player serverPlayer(UUID var0) {
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      return var1 != null && var0 != null ? var1.getPlayerList().getPlayer(var0) : null;
   }

   public static boolean register(String var0, Function<UUID, Player> var1) {
      try {
         Class var2 = Class.forName(var0);
         Object var3 = var2.getField("EMOTE_VERIFICATION").get(null);
         Class var4 = Class.forName(var0 + "$EmoteVerifier");
         Class var5 = Class.forName("dev.kosmx.playerAnim.core.impl.event.EventResult");
         Object var6 = var5.getField("PASS").get(null);
         Object var7 = var5.getField("FAIL").get(null);
         Object var8 = Proxy.newProxyInstance(
            var4.getClassLoader(),
            new Class[]{var4},
            (var3x, var4x, var5x) -> {
               if (var4x.getDeclaringClass() == Object.class) {
                  return switch (var4x.getName()) {
                     case "hashCode" -> System.identityHashCode(var3x);
                     case "equals" -> var3x == var5x[0];
                     default -> "FLPVEmoteGuard";
                  };
               }
               try {
                  UUID var6x = var5x != null && var5x.length > 1 && var5x[1] instanceof UUID var8x ? var8x : null;
                  return refusal(var1.apply(var6x)) != null ? var7 : var6;
               } catch (Throwable var9x) {
                  return var6;
               }
            }
         );
         Method var9 = var3.getClass().getMethod("register", Object.class);
         var9.invoke(var3, var8);
         FLPV.LOGGER.info("Emotes: no emotes in IVF vehicles and while flying a drone ({})", var2.getSimpleName());
         return true;
      } catch (ClassNotFoundException var10) {
         return false;
      } catch (Throwable var11) {
         FLPV.LOGGER.warn("Emotes: the guard could not be added to {}: {}", var0, var11.toString());
         return false;
      }
   }

   public static boolean playing(Entity var0) {
      if (!playingLooked) {
         playingLooked = true;

         try {
            playing = Class.forName("io.github.kosmx.emotes.executor.emotePlayer.IEmotePlayerEntity").getMethod("isPlayingEmote");
         } catch (Throwable var2) {
            playing = null;
         }
      }

      try {
         return playing != null && playing.getDeclaringClass().isInstance(var0) && (Boolean)playing.invoke(var0);
      } catch (Throwable var3) {
         playing = null;
         return false;
      }
   }

   public static boolean stopEmote(Entity var0) {
      try {
         Class var1 = Class.forName("io.github.kosmx.emotes.executor.emotePlayer.IEmotePlayerEntity");
         if (!var1.isInstance(var0)) {
            return false;
         } else if (!(Boolean)var1.getMethod("isPlayingEmote").invoke(var0)) {
            return false;
         } else {
            var1.getMethod("stopEmote").invoke(var0);
            return true;
         }
      } catch (Throwable var2) {
         return false;
      }
   }
}
