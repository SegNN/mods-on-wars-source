package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.hud.FLPVHandsHud;
import com.flpv.client.hud.FLPVNpcPlateHud;
import com.flpv.client.hud.FLPVScoreboardRenderer;
import com.flpv.client.kpk.app.AppBadges;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.MaskShopApp;
import com.flpv.client.kpk.app.OrgState;
import com.flpv.client.kpk.app.PassApp;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.org.OrgTags;
import com.flpv.server.FLPVBroadcast;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ClientEvents {
   private static final IKeyConflictContext CONTEXT = new IKeyConflictContext() {
      public boolean isActive() {
         return Minecraft.getInstance().screen == null || Minecraft.getInstance().screen instanceof TabletScreen;
      }

      public boolean conflicts(IKeyConflictContext var1) {
         return var1 == this || var1 == KeyConflictContext.IN_GAME;
      }
   };
   public static final KeyMapping TOGGLE = new KeyMapping("key.flpv.kpk_toggle", CONTEXT, Type.KEYSYM, 77, "key.categories.flpv");
   private static boolean donateAsked;
   private static boolean passAsked;

   private ClientEvents() {
   }

   public static void toggleTablet() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.screen instanceof TabletScreen var1) {
         var1.onClose();
      } else if (var0.screen == null && var0.player != null && var0.player.isAlive()) {
         if (FLPVKpzClient.jailed()) {
            var0.player.displayClientMessage(Component.literal("§cВ КПЗ планшетом пользоваться нельзя."), true);
            return;
         }

         if (FLPVKpzClient.selfCuffed()) {
            var0.player.displayClientMessage(Component.literal("§cВ наручниках планшет не достать."), true);
            return;
         }

         if (CarryClient.busy()) {
            var0.player.displayClientMessage(Component.translatable("couple.flpv.no_tablet"), true);
            return;
         }

         boolean var5 = var0.player.isSpectator() && var0.player.hasPermissions(2);
         if (!var5 && FLPVHandsHud.checkAndShow(var0)) {
            return;
         }

         try {
            var0.setScreen(new TabletScreen());
         } catch (RuntimeException | IOException var4) {
            FLPV.LOGGER.error("Unable to load the KPK tablet", var4);
            var0.player.displayClientMessage(Component.literal("КПК: ошибка загрузки ресурсов (см. latest.log)"), false);
         }
      }
   }

   static String handsBusy(Minecraft var0) {
      if (FLPVNpcPlateHud.carriedCrate(var0) != null) {
         return "ты несёшь ящик.";
      } else if (!var0.player.getMainHandItem().isEmpty()) {
         return "в руке предмет, убери его.";
      } else if (!var0.player.getOffhandItem().isEmpty()) {
         return "во второй руке предмет, убери его.";
      } else {
         return var0.player.isUsingItem() ? "ты используешь предмет." : null;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         MapFog.tick(Minecraft.getInstance());
         MapRoads.tick(Minecraft.getInstance());
         NavGuide.tick(Minecraft.getInstance());

         while (TOGGLE.consumeClick()) {
            toggleTablet();
         }

         if (passAsked) {
            Minecraft var1 = Minecraft.getInstance();
            if (var1.player == null) {
               passAsked = false;
            } else if (var1.screen == null || var1.screen instanceof ChatScreen) {
               passAsked = false;
               var1.setScreen(new AppHostScreen(Component.literal("Батлпасс"), var1x -> new PassApp(() -> var1.setScreen(null))));
            }
         }

         if (donateAsked) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.player == null) {
               donateAsked = false;
            } else if (var2.screen == null || var2.screen instanceof ChatScreen) {
               donateAsked = false;
               MaskShopApp.showStatuses();
               var2.setScreen(new AppHostScreen(Component.literal("Маркет"), var1x -> new MaskShopApp(() -> var2.setScreen(null))));
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedIn(LoggingIn var0) {
      KpkCapture.clear();
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      KpkCapture.clear();
      AppBadges.reset();
      AppsClient.clearOutdated();
      OrgState.clear();
      OrgTags.clear();
      TabletAccess.reset();
      TabletMemory.reset();
      MapFog.leave();
      MapRoads.ask(List.of());
      NavPlaces.clear();
      NavGuide.clear();
      NavMap.drop();
      FLPVClientData.forgetServerMap();
      KpkWeedRoute.clear();
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent var0) {
      if (tabletOpen()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hud(Pre var0) {
      if (tabletOpen()) {
         var0.setCanceled(true);
      }
   }

   private static boolean tabletOpen() {
      return Minecraft.getInstance().screen instanceof TabletScreen;
   }

   @SubscribeEvent
   public static void commands(RegisterClientCommandsEvent var0) {
      MapCommands.register(var0);

      for (String var4 : new String[]{"donate", "донат", "market", "маркет"}) {
         var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal(var4).executes(var0x -> {
            donateAsked = true;
            return 1;
         }));
      }

      for (String var14 : FLPVBroadcast.PASS_COMMANDS) {
         var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal(var14).executes(var0x -> {
            passAsked = true;
            return 1;
         }));
      }

      for (String var15 : new String[]{"hidesc", "hidescoreboard"}) {
         var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal(var15).executes(var0x -> {
            FLPVScoreboardRenderer.show(false);
            return 1;
         }));
      }

      for (String var16 : new String[]{"showsc", "showscoreboard"}) {
         var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal(var16).executes(var0x -> {
            FLPVScoreboardRenderer.show(true);
            return 1;
         }));
      }

      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("sc").executes(var0x -> {
         FLPVScoreboardRenderer.toggleVisibility();
         return 1;
      }));
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent var0) {
         var0.register(ClientEvents.TOGGLE);
         var0.register(MinimapHud.TOGGLE);
         TabletKeys.register(var0);
      }
   }
}
