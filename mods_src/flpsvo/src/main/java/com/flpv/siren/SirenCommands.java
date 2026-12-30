package com.flpv.siren;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SirenCommands {
   private static final SuggestionProvider<CommandSourceStack> GROUPS = (var0, var1) -> {
      ArrayList var2 = new ArrayList();
      var2.add("all");

      for (DyeColor var6 : DyeColor.values()) {
         var2.add(var6.getName());
      }

      return SharedSuggestionProvider.suggest(var2, var1);
   };

   private SirenCommands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("siren")
                              .then(
                                 Commands.literal("start")
                                    .then(Commands.argument("group", StringArgumentType.word()).suggests(GROUPS).executes(var0x -> run(var0x, true)))
                              ))
                           .then(
                              Commands.literal("stop")
                                 .then(Commands.argument("group", StringArgumentType.word()).suggests(GROUPS).executes(var0x -> run(var0x, false)))
                           ))
                        .then(Commands.literal("list").executes(SirenCommands::list)))
                     .then(Commands.literal("info").executes(SirenCommands::info))
               )
         );
   }

   private static int run(CommandContext<CommandSourceStack> var0, boolean var1) {
      String var2 = StringArgumentType.getString(var0, "group");
      ServerLevel var3 = ((CommandSourceStack)var0.getSource()).getLevel();
      int var4;
      Object var5;
      if (var2.equalsIgnoreCase("all")) {
         var4 = SirenGroups.switchAll(var3, var1);
         var5 = Component.translatable("flpv.siren.group.all");
      } else {
         DyeColor var6 = DyeColor.byName(var2.toLowerCase(Locale.ROOT), null);
         if (var6 == null) {
            ((CommandSourceStack)var0.getSource()).sendFailure(Component.translatable("flpv.siren.cmd.unknown_group", new Object[]{var2}));
            return 0;
         }

         var4 = SirenGroups.switchGroup(var3, var6.getId(), var1);
         var5 = SirenGroups.name(var6.getId());
      }

      int var7 = var4;
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(() -> Component.translatable(var1 ? "flpv.siren.msg.panel_on" : "flpv.siren.msg.panel_off", new Object[]{var5, var7}), true);
      return Math.max(1, var4);
   }

   private static int list(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getLevel();
      SirenGroups var2 = SirenGroups.get(var1);
      MutableComponent var3 = Component.translatable("flpv.siren.cmd.list");
      boolean var4 = false;

      for (int var5 = 0; var5 < 16; var5++) {
         int var6 = SirenGroups.countLoaded(var1, var5);
         if (var6 != 0 || var2.isActive(var5)) {
            var4 = true;
            var3.append("\n  ")
               .append(SirenGroups.name(var5))
               .append(": ")
               .append(Component.literal(String.valueOf(var6)))
               .append(" — ")
               .append(Component.translatable(var2.isActive(var5) ? "flpv.siren.cmd.state_on" : "flpv.siren.cmd.state_off"));
         }
      }

      if (!var4) {
         var3.append("\n  ").append(Component.translatable("flpv.siren.cmd.list_empty"));
      }

      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> var3, false);
      return 1;
   }

   private static int info(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getLevel();
      SirenAlarm.Config var2 = SirenAlarm.config();
      List<SirenBlockEntity> var3 = SirenGroups.allLoaded(var1);
      ArrayList<String> var4 = new ArrayList<>();
      var4.add(
         "§e[Сирены] §7тревога по дронам: "
            + (var2.enabled ? "§aвкл" : "§cвыкл")
            + "§7, радиус §f"
            + var2.radius
            + "§7 бл., гудит ещё §f"
            + var2.holdSeconds
            + "§7 с после последнего дрона, проверка раз в §f"
            + var2.scanTicks
            + "§7 тиков, дрон без стороны враг всем: §f"
            + (var2.unknownIsHostile ? "да" : "нет")
      );
      var4.add(
         "§7в этом мире: загруженных сирен §f"
            + var3.size()
            + "§7, шахедов/гераней/фламинго §f"
            + SirenAlarm.trackedDrones(var1)
            + "§7; прошлая проверка (все миры): в воздухе §f"
            + SirenAlarm.lastDrones
            + "§7, сирен видят врага §f"
            + SirenAlarm.lastHostileSirens
      );
      Vec3 var5 = ((CommandSourceStack)var0.getSource()).getPosition();
      SirenBlockEntity var6 = null;
      double var7 = Double.MAX_VALUE;

      for (SirenBlockEntity var10 : var3) {
         double var11 = var10.getBlockPos().distToCenterSqr(var5.x, var5.y, var5.z);
         if (var11 < var7) {
            var7 = var11;
            var6 = var10;
         }
      }

      if (var6 != null) {
         BlockPos var13 = var6.getBlockPos();
         boolean var15 = (Boolean)var6.getBlockState().getValue(SirenBlock.ACTIVE);
         var4.add(
            "§7ближайшая: §f"
               + var13.getX()
               + " "
               + var13.getY()
               + " "
               + var13.getZ()
               + " §7("
               + (int)Math.sqrt(var7)
               + " бл.), сторона §f"
               + (var6.getSide().isPlayable() ? var6.getSide().label() : "любая")
               + "§7, "
               + (var15 ? "§cвоет" : "§aмолчит")
               + (var6.isAutoOn() ? "§7 (включила тревога)" : "")
         );
      }

      for (String var16 : var4) {
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var16), false);
      }

      return 1;
   }
}
