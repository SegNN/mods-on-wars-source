package com.flpv.scope;

import com.flpv.FLPV;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVLpvoServer {
   private FLPVLpvoServer() {
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         send(var1);
      }
   }

   private static void send(ServerPlayer var0) {
      FLPVLpvoNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVLpvoNet.SyncPacket(FLPVLpvo.snapshot()));
   }

   private static void sendAll(CommandSourceStack var0) {
      for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
         send(var2);
      }
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "lpvo"
                                 )
                                 .requires(var0x -> var0x.hasPermission(3)))
                              .executes(var0x -> list((CommandSourceStack)var0x.getSource())))
                           .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                        .then(Commands.literal("reload").executes(var0x -> {
                           FLPVLpvo.reload();
                           sendAll((CommandSourceStack)var0x.getSource());
                           return list((CommandSourceStack)var0x.getSource());
                        })))
                     .then(
                        Commands.literal("here")
                           .then(
                              Commands.argument("min", FloatArgumentType.floatArg(0.5F, 50.0F))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("max", FloatArgumentType.floatArg(0.5F, 50.0F))
                                          .executes(
                                             var0x -> here(
                                                (CommandSourceStack)var0x.getSource(),
                                                FloatArgumentType.getFloat(var0x, "min"),
                                                FloatArgumentType.getFloat(var0x, "max"),
                                                3.0F
                                             )
                                          ))
                                       .then(
                                          Commands.argument("clicks", FloatArgumentType.floatArg(1.0F, 20.0F))
                                             .executes(
                                                var0x -> here(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   FloatArgumentType.getFloat(var0x, "min"),
                                                   FloatArgumentType.getFloat(var0x, "max"),
                                                   FloatArgumentType.getFloat(var0x, "clicks")
                                                )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("set")
                        .then(
                           Commands.argument("min", FloatArgumentType.floatArg(0.5F, 50.0F))
                              .then(
                                 Commands.argument("max", FloatArgumentType.floatArg(0.5F, 50.0F))
                                    .then(
                                       Commands.argument("clicks", FloatArgumentType.floatArg(1.0F, 20.0F))
                                          .then(
                                             Commands.argument("scope", StringArgumentType.greedyString())
                                                .executes(
                                                   var0x -> set(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      StringArgumentType.getString(var0x, "scope").trim(),
                                                      new FLPVLpvo.Setting(
                                                         FloatArgumentType.getFloat(var0x, "min"),
                                                         FloatArgumentType.getFloat(var0x, "max"),
                                                         FloatArgumentType.getFloat(var0x, "clicks")
                                                      )
                                                   )
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        Commands.argument("scope", StringArgumentType.greedyString())
                           .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "scope").trim()))
                     )
               )
         );
   }

   private static int list(CommandSourceStack var0) {
      Map<String, FLPVLpvo.Setting> var1 = FLPVLpvo.snapshot();
      if (var1.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§6[LPVO] Список пуст. /lpvo here <мин> <макс> [щелчков] добавит прицел из руки."), false);
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§6[LPVO] Прицелы с плавным зумом (колёсико при прицеливании):"), false);

         for (Entry<String, FLPVLpvo.Setting> var3 : var1.entrySet()) {
            FLPVLpvo.Setting var4 = var3.getValue();
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(Locale.US, "§7%s §e%.1fx - %.1fx §7(%.0f щелчков)", var3.getKey(), var4.min(), var4.max(), var4.clicks())
               ),
               false
            );
         }

         return var1.size();
      }
   }

   private static int here(CommandSourceStack var0, float var1, float var2, float var3) {
      if (var0.getEntity() instanceof ServerPlayer var4) {
         ItemStack var8 = var4.getMainHandItem();
         IGun var6 = IGun.getIGunOrNull(var8);
         ResourceLocation var7 = var6 == null ? null : var6.getAttachmentId(var8, AttachmentType.SCOPE);
         if (var7 != null && !DefaultAssets.isEmptyAttachmentId(var7)) {
            return set(var0, var7.toString(), new FLPVLpvo.Setting(var1, var2, var3));
         } else {
            var0.sendFailure(Component.literal("§c[LPVO] На оружии в руке нет сменного прицела."));
            return 0;
         }
      } else {
         var0.sendFailure(Component.literal("§c[LPVO] Команду вызывает игрок с оружием в руке."));
         return 0;
      }
   }

   private static int set(CommandSourceStack var0, String var1, FLPVLpvo.Setting var2) {
      if (ResourceLocation.tryParse(var1) == null) {
         var0.sendFailure(Component.literal("§c[LPVO] Нет такого id прицела: " + var1));
         return 0;
      } else {
         FLPVLpvo.put(var1, var2);
         sendAll(var0);
         FLPV.LOGGER.info("[LPVO] {} set {} -> {}", new Object[]{var0.getTextName(), var1, var2});
         var0.sendSuccess(
            () -> Component.literal(String.format(Locale.US, "§a[LPVO] %s: %.1fx - %.1fx, %.0f щелчков", var1, var2.min(), var2.max(), var2.clicks())), true
         );
         return 1;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      if (!FLPVLpvo.remove(var1)) {
         var0.sendFailure(Component.literal("§c[LPVO] Прицела нет в списке: " + var1));
         return 0;
      } else {
         sendAll(var0);
         FLPV.LOGGER.info("[LPVO] {} removed {}", var0.getTextName(), var1);
         var0.sendSuccess(() -> Component.literal("§e[LPVO] Убран из списка: " + var1), true);
         return 1;
      }
   }
}
