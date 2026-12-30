package com.flpv.server.admin;

import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVServerEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVWarps {
   private static final int NAME_MAX = 32;
   private static FLPVWarps.State state;
   private static final SuggestionProvider<CommandSourceStack> NAMES = (var0, var1) -> SharedSuggestionProvider.suggest(
      state().warps.values().stream().map(var0x -> var0x.name), var1
   );

   private FLPVWarps() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("warps.json");
   }

   private static FLPVWarps.State state() {
      if (state == null) {
         FLPVWarps.State var0 = FLPVJson.read(file(), FLPVWarps.State.class);
         if (var0 == null) {
            var0 = new FLPVWarps.State();
         }

         var0.warps = var0.warps == null ? new TreeMap<>() : new TreeMap<>(var0.warps);
         state = var0;
      }

      return state;
   }

   private static String key(String var0) {
      return var0.trim().toLowerCase(Locale.ROOT);
   }

   public static FLPVWarps.Warp get(String var0) {
      return state().warps.get(key(var0));
   }

   private static FLPVWarps.Warp az() {
      FLPVWarps.Warp var0 = get("az");
      if (var0 != null) {
         return var0;
      } else {
         FLPVWarps.Warp var1 = new FLPVWarps.Warp();
         var1.name = "az";
         var1.x = -1104.5;
         var1.y = 64.0;
         var1.z = -6435.5;
         return var1;
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("setwarp").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .executes(var0x -> set((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("warp").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> list((CommandSourceStack)var0x.getSource())))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .suggests(NAMES)
                  .executes(var0x -> go((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("az").requires(var0x -> var0x.hasPermission(2)))
            .executes(var0x -> go((CommandSourceStack)var0x.getSource(), az()))
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("warplist").requires(var0x -> var0x.hasPermission(2)))
            .executes(var0x -> list((CommandSourceStack)var0x.getSource()))
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("delwarp").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .suggests(NAMES)
                  .executes(var0x -> delete((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
   }

   private static int set(CommandSourceStack var0, String var1) throws CommandSyntaxException {
      ServerPlayer var2 = var0.getPlayerOrException();
      String var3 = var1.trim();
      if (!var3.isEmpty() && var3.length() <= 32) {
         FLPVWarps.Warp var4 = new FLPVWarps.Warp();
         var4.name = var3;
         var4.dim = var2.serverLevel().dimension().location().toString();
         var4.x = var2.getX();
         var4.y = var2.getY();
         var4.z = var2.getZ();
         var4.yaw = var2.getYRot();
         var4.pitch = var2.getXRot();
         var4.by = var2.getGameProfile().getName();
         boolean var5 = state().warps.put(key(var3), var4) != null;
         FLPVJson.write(file(), state(), true);
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Варп] «" + var3 + "» " + (var5 ? "перенесён сюда" : "поставлен") + ": §f" + place(var4) + "§a. Попасть: /warp " + var3
            ),
            false
         );
         FLPVActionLog.log(var4.by, "Админ", var5 ? "варп перенесён" : "варп поставлен", var3 + " " + place(var4));
         return 1;
      } else {
         var0.sendFailure(Component.literal("Имя варпа: от 1 до 32 знаков."));
         return 0;
      }
   }

   private static int go(CommandSourceStack var0, String var1) throws CommandSyntaxException {
      FLPVWarps.Warp var2 = get(var1);
      if (var2 == null) {
         var0.sendFailure(Component.literal("Варпа «" + var1.trim() + "» нет. Все варпы: /warplist"));
         return 0;
      } else {
         return go(var0, var2);
      }
   }

   private static int go(CommandSourceStack var0, FLPVWarps.Warp var1) throws CommandSyntaxException {
      ServerPlayer var2 = var0.getPlayerOrException();
      ResourceLocation var3 = ResourceLocation.tryParse(var1.dim);
      ServerLevel var4 = var3 == null ? null : var2.server.getLevel(ResourceKey.create(Registries.DIMENSION, var3));
      if (var4 == null) {
         var0.sendFailure(Component.literal("Мира «" + var1.dim + "» сейчас нет."));
         return 0;
      } else {
         var2.stopRiding();
         FLPVServerEvents.preloadArrival(var4, var1.x, var1.z);
         var2.teleportTo(var4, var1.x, var1.y, var1.z, var1.yaw, var1.pitch);
         var2.fallDistance = 0.0F;
         var0.sendSuccess(() -> Component.literal("§a[Варп] Вы на «" + var1.name + "»."), false);
         FLPVActionLog.log(var2.getGameProfile().getName(), "Админ", "варп", var1.name + " " + place(var1));
         return 1;
      }
   }

   private static int delete(CommandSourceStack var0, String var1) {
      FLPVWarps.Warp var2 = state().warps.remove(key(var1));
      if (var2 == null) {
         var0.sendFailure(Component.literal("Варпа «" + var1.trim() + "» нет. Все варпы: /warplist"));
         return 0;
      } else {
         FLPVJson.write(file(), state(), true);
         var0.sendSuccess(() -> Component.literal("§e[Варп] «" + var2.name + "» удалён."), false);
         FLPVActionLog.log(var0.getTextName(), "Админ", "варп удалён", var2.name + " " + place(var2));
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      if (state().warps.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§7Варпов ещё нет. Поставить здесь: /setwarp <имя>"), false);
         return 0;
      } else {
         MutableComponent var1 = Component.literal("§6Варпы (" + state().warps.size() + "), клик переносит:");

         for (FLPVWarps.Warp var3 : state().warps.values()) {
            var1.append(
               Component.literal("\n §e» " + var3.name + " §7" + place(var3) + (var3.by.isEmpty() ? "" : ", поставил " + var3.by))
                  .withStyle(
                     var1x -> var1x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/warp " + var3.name))
                        .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("/warp " + var3.name)))
                  )
            );
         }

         var0.sendSuccess(() -> var1, false);
         return state().warps.size();
      }
   }

   private static String place(FLPVWarps.Warp var0) {
      return (int)Math.floor(var0.x)
         + " "
         + (int)Math.floor(var0.y)
         + " "
         + (int)Math.floor(var0.z)
         + ("minecraft:overworld".equals(var0.dim) ? "" : " (" + var0.dim + ")");
   }

   public static void resetForTests() {
      state = new FLPVWarps.State();
   }

   private static final class State {
      Map<String, FLPVWarps.Warp> warps = new TreeMap<>();
   }

   public static final class Warp {
      public String name = "";
      public String dim = "minecraft:overworld";
      public String by = "";
      public double x;
      public double y;
      public double z;
      public float yaw;
      public float pitch;
   }
}
