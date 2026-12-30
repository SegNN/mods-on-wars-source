package com.flpv.industry;

import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFactoryAreas;
import com.flpv.server.FLPVZones;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class FLPVIndustryCommands {
   private FLPVIndustryCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("promzone").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.literal("list")
                     .executes(
                        var0x -> {
                           int var1 = 0;

                           for (Zone var3 : FLPVZones.all()) {
                              if (var3.type == ZoneType.INDUSTRY) {
                                 var1++;
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§e"
                                             + var3.id
                                             + " §7("
                                             + var3.side
                                             + ") x "
                                             + (int)var3.minX
                                             + ".."
                                             + (int)var3.maxX
                                             + ", z "
                                             + (int)var3.minZ
                                             + ".."
                                             + (int)var3.maxZ
                                       ),
                                       false
                                    );
                              }
                           }

                           if (var1 == 0) {
                              ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Промзона] Старых промзон нет."), false);
                           }

                           return var1;
                        }
                     )
               ))
            .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.word()).executes(var0x -> {
               String var1 = StringArgumentType.getString(var0x, "id");
               Zone var2 = FLPVZones.get(var1);
               if (var2 != null && var2.type == ZoneType.INDUSTRY) {
                  FLPVZones.delete(var2.id);
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Промзона] " + var2.id + " удалена."), true);
                  return 1;
               } else {
                  ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Нет промзоны «" + var1 + "» (/promzone list)."));
                  return 0;
               }
            })))
      );
      var0.register((LiteralArgumentBuilder)FLPVFactoryAreas.node(FLPVFactoryAreas.LUMBER.root(), FLPVFactoryAreas.LUMBER).requires(var0x -> var0x.hasPermission(2)));
      var0.register((LiteralArgumentBuilder)FLPVFactoryAreas.node(FLPVFactoryAreas.OIL.root(), FLPVFactoryAreas.OIL).requires(var0x -> var0x.hasPermission(2)));
      var0.register((LiteralArgumentBuilder)FLPVFactoryAreas.node(FLPVFactoryAreas.MINE.root(), FLPVFactoryAreas.MINE).requires(var0x -> var0x.hasPermission(2)));
   }
}
