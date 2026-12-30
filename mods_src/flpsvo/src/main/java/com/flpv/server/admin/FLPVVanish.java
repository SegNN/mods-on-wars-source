package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVAdminTags;
import com.flpv.server.FLPVTabList;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.HoverEvent.Action;
import net.minecraft.network.chat.HoverEvent.EntityTooltipInfo;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVVanish {
   private static FLPVVanish.State state;

   private FLPVVanish() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("vanish.json");
   }

   private static synchronized FLPVVanish.State state() {
      if (state == null) {
         FLPVVanish.State var0 = FLPVJson.read(file(), FLPVVanish.State.class);
         if (var0 == null) {
            var0 = new FLPVVanish.State();
         }

         if (var0.players == null) {
            var0.players = new HashSet<>();
         }

         state = var0;
      }

      return state;
   }

   public static synchronized boolean isVanished(UUID var0) {
      return var0 != null && state().players.contains(var0.toString());
   }

   public static synchronized void resetForTests() {
      state = new FLPVVanish.State();
   }

   private static synchronized void set(UUID var0, boolean var1) {
      if (var1) {
         state().players.add(var0.toString());
      } else {
         state().players.remove(var0.toString());
      }

      FLPVJson.write(file(), state(), true);
   }

   public static boolean hides(Entity var0, ServerPlayer var1) {
      return var0 instanceof ServerPlayer var2 && var2 != var1 && isVanished(var2.getUUID()) && !var1.hasPermissions(2);
   }

   public static int visibleCount(MinecraftServer var0) {
      int var1 = 0;

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (!isVanished(var3.getUUID())) {
            var1++;
         }
      }

      return var1;
   }

   public static boolean hidesSystemLine(Component var0) {
      if (var0 != null && var0.getContents() instanceof TranslatableContents var1) {
         String var10 = var1.getKey();
         if (!var10.startsWith("multiplayer.player.joined") && !var10.equals("multiplayer.player.left")) {
            return false;
         } else {
            for (Object var6 : var1.getArgs()) {
               if (var6 instanceof Component var7) {
                  HoverEvent var8 = var7.getStyle().getHoverEvent();
                  EntityTooltipInfo var9 = var8 == null ? null : (EntityTooltipInfo)var8.getValue(Action.SHOW_ENTITY);
                  if (var9 != null && isVanished(var9.id)) {
                     return true;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static void hideFromTab(ServerPlayer var0, ServerPlayer var1) {
      if (var1 != var0 && !var1.hasPermissions(2)) {
         var1.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(var0.getUUID())));
      }
   }

   private static void voiceChatVisibility(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      try {
         Object var3 = Class.forName("de.maxhenkel.voicechat.Voicechat").getField("SERVER").get(null);
         if (var3 == null) {
            return;
         }

         Object var4 = var3.getClass().getMethod("getServer").invoke(var3);
         if (var4 == null) {
            return;
         }

         Object var5 = var4.getClass().getMethod("getPlayerStateManager").invoke(var4);
         if (var5 == null) {
            return;
         }

         var5.getClass().getMethod(var2 ? "onPlayerHide" : "onPlayerShow", ServerPlayer.class, ServerPlayer.class).invoke(var5, var0, var1);
      } catch (Throwable var6) {
      }
   }

   private static void retrack(ServerPlayer var0) {
      try {
         var0.serverLevel().getChunkSource().move(var0);
      } catch (Throwable var2) {
         FLPV.LOGGER.debug("vanish retrack failed", var2);
      }
   }

   public static void toggle(ServerPlayer var0) {
      boolean var1 = !isVanished(var0.getUUID());
      set(var0.getUUID(), var1);
      MinecraftServer var2 = var0.server;

      for (ServerPlayer var4 : var2.getPlayerList().getPlayers()) {
         if (var4 != var0 && !var4.hasPermissions(2)) {
            if (var1) {
               hideFromTab(var0, var4);
            } else {
               var4.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(var0)));
            }

            voiceChatVisibility(var0, var4, var1);
         }
      }

      retrack(var0);
      FLPVTabList.sendToAll(var2);
      FLPVAdminTags.vanish(var0, var1);
      var0.sendSystemMessage(
         Component.literal(var1 ? "§a[Vanish] Вы невидимы для игроков (кроме операторов): мир, таб, вход и выход." : "§e[Vanish] Вы снова видны всем.")
      );
      FLPVActionLog.log(var0.getGameProfile().getName(), "Админ", var1 ? "vanish вкл" : "vanish выкл", "");
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         MinecraftServer var6 = var1.server;
         FLPVAdminTags.vanish(var1, isVanished(var1.getUUID()));
         if (isVanished(var1.getUUID())) {
            for (ServerPlayer var4 : var6.getPlayerList().getPlayers()) {
               hideFromTab(var1, var4);
            }

            var1.sendSystemMessage(Component.literal("§a[Vanish] Вы всё ещё невидимы. /vanish — показаться."));
         }

         ArrayList<ServerPlayer> var7 = new ArrayList<>();

         for (ServerPlayer var5 : var6.getPlayerList().getPlayers()) {
            if (var5 != var1 && isVanished(var5.getUUID())) {
               var7.add(var5);
            }
         }

         for (ServerPlayer var10 : var7) {
            hideFromTab(var10, var1);
         }
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vanish").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
         ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
         toggle(var1);
         return 1;
      }));
   }

   private static final class State {
      Set<String> players = new HashSet<>();
   }
}
