package com.flpv.inbound.command;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.launcher.FixedLauncherBlockEntity;
import com.flpv.inbound.launcher.LauncherOrders;
import com.flpv.inbound.launcher.Mission;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.nuclear.radiation.GeigerFormat;
import com.flpv.inbound.nuclear.radiation.RadiationDose;
import com.flpv.inbound.nuclear.radiation.RadiationTicker;
import com.flpv.inbound.nuclear.world.NukeGroundFix;
import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.strike.LaunchOrigin;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.NuclearKeys;
import com.flpv.inbound.strike.ServerActions;
import com.flpv.inbound.strike.StrikeService;
import com.flpv.inbound.strike.TargetMode;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Terrain;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.Vec2Argument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

public final class InboundCommand {
   private static final SimpleCommandExceptionType TARGET_NOT_FOUND = new SimpleCommandExceptionType(Component.translatable("inbound.target_not_found"));
   private static final SimpleCommandExceptionType NO_LAUNCHER = new SimpleCommandExceptionType(Component.translatable("inbound.fixed_launcher.none_here"));
   private static final SimpleCommandExceptionType LAUNCHER_NOT_LOADED = new SimpleCommandExceptionType(
      Component.translatable("inbound.fixed_launcher.not_loaded")
   );
   private static final SimpleCommandExceptionType LAUNCHER_BUSY = new SimpleCommandExceptionType(Component.translatable("inbound.fixed_launcher.busy"));

   private InboundCommand() {
   }

   public static void register(RegisterCommandsEvent var0) {
      CommandDispatcher var1 = var0.getDispatcher();
      LiteralArgumentBuilder var2 = (LiteralArgumentBuilder)Commands.literal("inb").requires(var0x -> var0x.hasPermission(2));
      var2.then(Commands.literal("help").executes(InboundCommand::help));
      var2.then(Commands.literal("clear").executes(var0x -> {
         CommandSourceStack var1x = (CommandSourceStack)var0x.getSource();
         boolean var2x;
         if (var1x.hasPermission(2) || var1x.getEntity() instanceof ServerPlayer var4 && NuclearKeys.trusted(var4)) {
            var2x = true;
         } else {
            var2x = false;
         }

         boolean var7x = var2x;
         if (!var7x && var1x.getEntity() instanceof ServerPlayer var5) {
            MutableComponent var6 = ServerActions.recall(var5);
            var1x.sendSuccess(() -> var6, false);
            return 1;
         } else {
            int var9 = ServerActions.clearAll(var1x.getServer(), var7x, var1x.getTextName());
            var1x.sendSuccess(() -> ServerActions.clearedMessage(var9, var7x), true);
            return var9;
         }
      }));
      var2.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("give").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> give(var0x, List.of(((CommandSourceStack)var0x.getSource()).getPlayerOrException()))))
            .then(Commands.argument("players", EntityArgument.players()).executes(var0x -> give(var0x, EntityArgument.getPlayers(var0x, "players"))))
      );
      InbArsenal.register(var2);
      var2.then(nuke());
      var2.then(GridCommand.build());
      var2.then(launcher());
      var2.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("radiation").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> radiation(var0x, ((CommandSourceStack)var0x.getSource()).getPlayerOrException())))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("clear")
                        .executes(var0x -> radiationClear(var0x, List.of(((CommandSourceStack)var0x.getSource()).getPlayerOrException()))))
                     .then(
                        Commands.argument("players", EntityArgument.players())
                           .executes(var0x -> radiationClear(var0x, EntityArgument.getPlayers(var0x, "players")))
                     )
               ))
            .then(Commands.argument("player", EntityArgument.player()).executes(var0x -> radiation(var0x, EntityArgument.getPlayer(var0x, "player"))))
      );
      var2.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("nukefix").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> nukeFix((CommandSourceStack)var0x.getSource(), 400)))
            .then(
               Commands.argument("radius", IntegerArgumentType.integer(16, 3000))
                  .executes(var0x -> nukeFix((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius")))
            )
      );
      LiteralArgumentBuilder var3 = Commands.literal("salvo");

      for (WeaponType var7 : WeaponType.values()) {
         for (String var11 : names(var7)) {
            var2.then(weapon(var11, var7));
            var3.then(salvo(var11, var7));
         }
      }

      var1.register((LiteralArgumentBuilder)var2.then(var3));
   }

   private static String[] names(WeaponType var0) {
      return switch (var0) {
         case DRONE -> new String[]{"drone", "shahed"};
         case MISSILE -> new String[]{"missile"};
         case BUNKER -> new String[]{"bunker"};
         case ROCKET -> new String[]{"rocket", "grad"};
         case LOITER -> new String[]{"loiter", "lancet"};
         case NUKE -> new String[0];
      };
   }

   private static <T extends ArgumentBuilder<CommandSourceStack, T>> T yieldArgs(T var0, InboundCommand.NukeAction var1) {
      return (T)var0.executes(var1x -> var1.run(var1x, Loadout.Nuke.DEFAULT.withYield((Integer)InboundConfig.SERVER.nukeDefaultYield.get())))
         .then(
            ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("kt", IntegerArgumentType.integer(1, 25))
                     .executes(var1x -> var1.run(var1x, Loadout.Nuke.DEFAULT.withYield(IntegerArgumentType.getInteger(var1x, "kt")))))
                  .then(Commands.literal("air").executes(var1x -> var1.run(var1x, new Loadout.Nuke(IntegerArgumentType.getInteger(var1x, "kt"), true)))))
               .then(Commands.literal("ground").executes(var1x -> var1.run(var1x, new Loadout.Nuke(IntegerArgumentType.getInteger(var1x, "kt"), false))))
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> nuke() {
      LiteralArgumentBuilder<CommandSourceStack> var0 = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("nuke").requires(InboundCommand::mayNuke);
      yieldArgs(var0, InboundCommand::nukeLook);
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)var0.then(
            Commands.literal("at")
               .then(
                  yieldArgs(
                     Commands.argument("pos", Vec3Argument.vec3()),
                     (var0x, var1) -> nukeAt((CommandSourceStack)var0x.getSource(), Vec3Argument.getVec3(var0x, "pos"), var1)
                  )
               )
         ))
         .then(
            ((LiteralArgumentBuilder)yieldArgs(
                  (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("now").requires(var0x -> var0x.hasPermission(2)),
                  (var0x, var1) -> nukeNow((CommandSourceStack)var0x.getSource(), lookPoint(var0x), var1)
               ))
               .then(
                  Commands.literal("at")
                     .then(
                        yieldArgs(
                           Commands.argument("pos", Vec3Argument.vec3()),
                           (var0x, var1) -> nukeNow((CommandSourceStack)var0x.getSource(), Vec3Argument.getVec3(var0x, "pos"), var1)
                        )
                     )
               )
         );
   }

   private static int nukeFix(CommandSourceStack var0, int var1) {
      BlockPos var2 = BlockPos.containing(var0.getPosition());
      if (!NukeGroundFix.start(var0.getLevel(), var2, var1, var1x -> var0.sendSuccess(() -> var1x, true))) {
         var0.sendFailure(Component.literal("Восстановление уже идёт"));
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal("Восстанавливаю землю после ядерки в радиусе " + var1 + " блоков от " + var2.getX() + " " + var2.getZ() + "..."),
            true
         );
         return 1;
      }
   }

   private static boolean mayNuke(CommandSourceStack var0) {
      if (!(Boolean)InboundConfig.SERVER.nukeEnabled.get()) {
         return false;
      } else {
         return !var0.hasPermission(2)
            ? !(Boolean)InboundConfig.SERVER.nukeOpsOnly.get() && var0.getEntity() instanceof Player var2 && ServerActions.mayUse(var2)
            : true;
      }
   }

   private static int nukeLook(CommandContext<CommandSourceStack> var0, Loadout.Nuke var1) throws CommandSyntaxException {
      ServerPlayer var2 = ((CommandSourceStack)var0.getSource()).getPlayerOrException();
      ServerActions.Aim var3 = ServerActions.fromMode(var2, new Loadout(WeaponType.NUKE, 1, 0, TargetMode.LOOK, "", var1), (UUID)null);
      return var3 != null
            && ServerActions.strike(var2, WeaponType.NUKE, 1, 0, var3, var1, Waypoints.NONE, (LaunchOrigin)null, rules((CommandSourceStack)var0.getSource()))
         ? 1
         : 0;
   }

   private static int nukeAt(CommandSourceStack var0, Vec3 var1, Loadout.Nuke var2) {
      return fire(var0, WeaponType.NUKE, 1, 0, new ServerActions.Aim(new Target.Point(var1), var1, (Component)null), var2, InboundCommand.Path.NONE);
   }

   private static Vec3 lookPoint(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      ServerPlayer var1 = ((CommandSourceStack)var0.getSource()).getPlayerOrException();
      ServerActions.Aim var2 = ServerActions.fromMode(var1, new Loadout(WeaponType.NUKE, 1, 0, TargetMode.LOOK, "", Loadout.Nuke.DEFAULT), (UUID)null);
      if (var2 == null) {
         throw TARGET_NOT_FOUND.create();
      } else {
         return var2.point();
      }
   }

   private static int nukeNow(CommandSourceStack var0, Vec3 var1, Loadout.Nuke var2) {
      Entity var3 = var0.getEntity();
      Detonation var4 = NuclearStrikes.detonateNow(
         var0.getLevel(), NuclearStrikes.ground(var0.getLevel(), var1), var2.yieldKt(), var2.airBurst(), var3 == null ? null : var3.getUUID()
      );
      double var5 = var4 != null ? var4.yieldKt() : Math.min(var2.yieldKt(), (Integer)InboundConfig.SERVER.nukeMaxYield.get());
      StrikeService.journal(
         var0.getTextName(),
         "Админ: /inb nuke now " + Math.round(var5) + " кт",
         Mth.floor(var1.x) + " " + Mth.floor(var1.y) + " " + Mth.floor(var1.z)
      );
      var0.sendSuccess(
         () -> Component.translatable(
            var4 != null ? "inbound.nuke.detonated" : "inbound.nuke.detonating",
            new Object[]{
               Math.round(var5),
               Component.translatable(var2.airBurst() ? "inbound.nuke.burst.air" : "inbound.nuke.burst.ground"),
               Mth.floor(var1.x),
               Mth.floor(var1.y),
               Mth.floor(var1.z)
            }
         ),
         true
      );
      return 1;
   }

   private static int radiation(CommandContext<CommandSourceStack> var0, ServerPlayer var1) {
      RadiationDose var2 = RadiationTicker.dose(var1);
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(
            () -> Component.translatable(
               "inbound.radiation.report",
               new Object[]{
                  var1.getDisplayName(),
                  String.format(Locale.ROOT, "%.2f", var2.doseGy()),
                  GeigerFormat.rate(var2.rate()),
                  String.format(Locale.ROOT, "%.2f", var2.contamination())
               }
            ),
            false
         );
      return Math.round(var2.doseGy() * 100.0F);
   }

   private static int radiationClear(CommandContext<CommandSourceStack> var0, Collection<ServerPlayer> var1) {
      for (ServerPlayer var3 : var1) {
         RadiationTicker.clear(var3);
      }

      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.radiation.cleared", new Object[]{var1.size()}), true);
      return var1.size();
   }

   private static LiteralArgumentBuilder<CommandSourceStack> weapon(String var0, WeaponType var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var0)
               .executes(var1x -> look(var1x, var1, 1, 0, InboundCommand.Path.NONE)))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("at")
                     .then(
                        Commands.argument("pos", Vec3Argument.vec3())
                           .executes(var1x -> at(var1x, var1, 1, 0, InboundCommand::point, InboundCommand.Path.NONE))
                     ))
                  .then(
                     Commands.argument("place", Vec2Argument.vec2())
                        .executes(var1x -> at(var1x, var1, 1, 0, InboundCommand::ground, InboundCommand.Path.NONE))
                  )
            ))
         .then(
            Commands.argument("target", EntityArgument.entity())
               .executes(var1x -> entity(var1x, var1, 1, 0, EntityArgument.getEntity(var1x, "target"), InboundCommand.Path.NONE))
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> salvo(String var0, WeaponType var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(var0)
         .then(
            Commands.argument("count", IntegerArgumentType.integer(1, 100))
               .then(
                  ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)pathArgs(
                                 Commands.argument("spread", IntegerArgumentType.integer(0, 500)),
                                 var1,
                                 (var1x, var2) -> me(var1x, var1, count(var1x), spread(var1x), var2)
                              ))
                              .then(pathArgs(Commands.literal("me"), var1, (var1x, var2) -> me(var1x, var1, count(var1x), spread(var1x), var2))))
                           .then(pathArgs(Commands.literal("look"), var1, (var1x, var2) -> look(var1x, var1, count(var1x), spread(var1x), var2))))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("at")
                                 .then(
                                    pathArgs(
                                       Commands.argument("pos", Vec3Argument.vec3()),
                                       var1,
                                       (var1x, var2) -> at(var1x, var1, count(var1x), spread(var1x), InboundCommand::point, var2)
                                    )
                                 ))
                              .then(
                                 pathArgs(
                                    Commands.argument("place", Vec2Argument.vec2()),
                                    var1,
                                    (var1x, var2) -> at(var1x, var1, count(var1x), spread(var1x), InboundCommand::ground, var2)
                                 )
                              )
                        ))
                     .then(
                        pathArgs(
                           Commands.argument("target", EntityArgument.entity()),
                           var1,
                           (var1x, var2) -> entity(var1x, var1, count(var1x), spread(var1x), EntityArgument.getEntity(var1x, "target"), var2)
                        )
                     )
               )
         );
   }

   private static <T extends ArgumentBuilder<CommandSourceStack, T>> T pathArgs(T var0, WeaponType var1, InboundCommand.Order var2) {
      RequiredArgumentBuilder var3 = (RequiredArgumentBuilder)Commands.argument("site", Vec2Argument.vec2())
         .executes(var1x -> var2.run(var1x, path(var1x, true, 0)));
      if (var1.spec().route().waypoints()) {
         var0.then(via(var2, false));
         var3.then(via(var2, true));
      }

      return (T)var0.executes(var1x -> var2.run(var1x, InboundCommand.Path.NONE))
         .then(((LiteralArgumentBuilder)Commands.literal("from").requires(var0x -> var0x.hasPermission(2))).then(var3));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> via(InboundCommand.Order var0, boolean var1) {
      RequiredArgumentBuilder var2 = null;

      for (int var3 = 5; var3 >= 1; var3--) {
         int var4 = var3;
         RequiredArgumentBuilder var5 = (RequiredArgumentBuilder)Commands.argument("point" + var3, Vec2Argument.vec2())
            .executes(var3x -> var0.run(var3x, path(var3x, var1, var4)));
         if (var2 != null) {
            var5.then(var2);
         }

         var2 = var5;
      }

      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("via").then(var2);
   }

   private static InboundCommand.Path path(CommandContext<CommandSourceStack> var0, boolean var1, int var2) {
      ArrayList var3 = new ArrayList(var2);

      for (int var4 = 1; var4 <= var2; var4++) {
         var3.add(column(var0, "point" + var4));
      }

      return new InboundCommand.Path(var1 ? new LaunchOrigin.Place(column(var0, "site")) : null, new Waypoints(var3));
   }

   private static Vec3 column(CommandContext<CommandSourceStack> var0, String var1) {
      Vec3 var2 = ((Coordinates)var0.getArgument(var1, Coordinates.class)).getPosition((CommandSourceStack)var0.getSource());
      return new Vec3(var2.x, 0.0, var2.z);
   }

   private static int count(CommandContext<CommandSourceStack> var0) {
      return IntegerArgumentType.getInteger(var0, "count");
   }

   private static int spread(CommandContext<CommandSourceStack> var0) {
      return IntegerArgumentType.getInteger(var0, "spread");
   }

   private static int look(CommandContext<CommandSourceStack> var0, WeaponType var1, int var2, int var3, InboundCommand.Path var4) throws CommandSyntaxException {
      ServerPlayer var5 = ((CommandSourceStack)var0.getSource()).getPlayerOrException();
      ServerActions.Aim var6 = ServerActions.fromMode(var5, new Loadout(var1, var2, var3, TargetMode.LOOK, "", Loadout.Nuke.DEFAULT), (UUID)null);
      return var6 != null ? fire((CommandSourceStack)var0.getSource(), var1, var2, var3, var6, Loadout.Nuke.DEFAULT, var4) : 0;
   }

   private static int me(CommandContext<CommandSourceStack> var0, WeaponType var1, int var2, int var3, InboundCommand.Path var4) {
      CommandSourceStack var5 = (CommandSourceStack)var0.getSource();
      return fire(
         var5, var1, var2, var3, new ServerActions.Aim(new Target.Point(var5.getPosition()), var5.getPosition(), (Component)null), Loadout.Nuke.DEFAULT, var4
      );
   }

   private static int at(CommandContext<CommandSourceStack> var0, WeaponType var1, int var2, int var3, InboundCommand.Place var4, InboundCommand.Path var5) {
      return fire((CommandSourceStack)var0.getSource(), var1, var2, var3, var4.aim(var0), Loadout.Nuke.DEFAULT, var5);
   }

   private static ServerActions.Aim point(CommandContext<CommandSourceStack> var0) {
      Vec3 var1 = Vec3Argument.getVec3(var0, "pos");
      return new ServerActions.Aim(new Target.Point(var1), var1, (Component)null);
   }

   private static ServerActions.Aim ground(CommandContext<CommandSourceStack> var0) {
      Vec3 var1 = column(var0, "place");
      return ServerActions.groundAim(((CommandSourceStack)var0.getSource()).getLevel(), var1.x, var1.z, Optional.empty());
   }

   private static int entity(CommandContext<CommandSourceStack> var0, WeaponType var1, int var2, int var3, Entity var4, InboundCommand.Path var5) {
      CommandSourceStack var6 = (CommandSourceStack)var0.getSource();
      if (var4.level() != var6.getLevel()) {
         var6.sendFailure(Component.translatable("inbound.player_other_world", new Object[]{var4.getDisplayName()}));
         return 0;
      } else {
         return fire(var6, var1, var2, var3, ServerActions.atPlayer(var4), Loadout.Nuke.DEFAULT, var5);
      }
   }

   private static int fire(CommandSourceStack var0, WeaponType var1, int var2, int var3, ServerActions.Aim var4, Loadout.Nuke var5, InboundCommand.Path var6) {
      ServerPlayer var8;
      if (var0.getEntity() instanceof ServerPlayer var9) {
         var8 = var9;
      } else {
         var8 = null;
      }

      ServerLevel var10 = var8 != null ? var8.serverLevel() : var0.getLevel();
      MutableComponent var11 = ServerActions.routeProblem(var10, var8, rules(var0), var1, var6.from(), var6.via(), var4.point());
      if (var11 != null) {
         var0.sendFailure(var11);
         return 0;
      } else {
         boolean var12 = var8 != null
            ? ServerActions.strike(var8, var1, var2, var3, var4, var5, var6.via(), var6.from(), rules(var0))
            : ServerActions.dispatch(var10, var0.getTextName(), var0.getRotation().y, var1, var2, var3, var4, var5, var6.via(), var6.from());
         return var12 ? 1 : 0;
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> launcher() {
      RequiredArgumentBuilder var0 = (RequiredArgumentBuilder)Commands.argument("launcher", BlockPosArgument.blockPos()).executes(var0x -> {
         FixedLauncherBlockEntity var1x = launcherAt(var0x);
         ((CommandSourceStack)var0x.getSource()).sendSuccess(var1x::status, false);
         return 1;
      });
      var0.then(Commands.literal("fire").executes(var0x -> {
         FixedLauncherBlockEntity var1x = launcherAt(var0x);
         Component var2 = var1x.fire(((CommandSourceStack)var0x.getSource()).getLevel());
         if (var2 != null) {
            ((CommandSourceStack)var0x.getSource()).sendFailure(var2);
            return 0;
         } else {
            ((CommandSourceStack)var0x.getSource()).sendSuccess(var1x::status, true);
            return 1;
         }
      }));
      var0.then(Commands.literal("clear").executes(var0x -> {
         FixedLauncherBlockEntity var1x = idleLauncherAt(var0x);
         var1x.setMission((Mission)null);
         ((CommandSourceStack)var0x.getSource()).sendSuccess(var1x::status, true);
         return 1;
      }));
      var0.then(
         Commands.literal("load")
            .then(
               Commands.argument("items", IntegerArgumentType.integer(1, 576))
                  .executes(var0x -> loadLauncher(var0x, IntegerArgumentType.getInteger(var0x, "items")))
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("owner").then(Commands.literal("none").executes(var0x -> launcherOwner(var0x, (ServerPlayer)null))))
            .then(Commands.argument("player", EntityArgument.player()).executes(var0x -> launcherOwner(var0x, EntityArgument.getPlayer(var0x, "player"))))
      );
      LiteralArgumentBuilder var1 = Commands.literal("mission");

      for (WeaponType var5 : WeaponType.values()) {
         if (Mission.accepts(var5)) {
            for (String var9 : names(var5)) {
               var1.then(
                  Commands.literal(var9)
                     .then(
                        Commands.argument("count", IntegerArgumentType.integer(1, 100))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("spread", IntegerArgumentType.integer(0, 500))
                                    .then(missionTarget(Commands.argument("pos", Vec3Argument.vec3()), var5, InboundCommand::point)))
                                 .then(missionTarget(Commands.argument("place", Vec2Argument.vec2()), var5, InboundCommand::ground))
                           )
                     )
               );
            }
         }
      }

      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("launcher").requires(var0x -> var0x.hasPermission(2)))
         .then(var0.then(var1));
   }

   private static RequiredArgumentBuilder<CommandSourceStack, Coordinates> missionTarget(
      RequiredArgumentBuilder<CommandSourceStack, Coordinates> var0, WeaponType var1, InboundCommand.Place var2
   ) {
      var0.executes(var2x -> launcherMission(var2x, var1, var2, Waypoints.NONE));
      if (var1.spec().route().waypoints()) {
         var0.then(via((var2x, var3) -> launcherMission(var2x, var1, var2, var3.via()), false));
      }

      return var0;
   }

   private static FixedLauncherBlockEntity launcherAt(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getLevel();
      BlockPos var2 = BlockPosArgument.getBlockPos(var0, "launcher");
      if (!Terrain.ready(var1, var2)) {
         throw LAUNCHER_NOT_LOADED.create();
      } else {
         BlockEntity var3 = var1.getBlockEntity(var2);
         if (var3 instanceof FixedLauncherBlockEntity) {
            return (FixedLauncherBlockEntity)var3;
         } else {
            throw NO_LAUNCHER.create();
         }
      }
   }

   private static FixedLauncherBlockEntity idleLauncherAt(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      FixedLauncherBlockEntity var1 = launcherAt(var0);
      if (LauncherOrders.busy(((CommandSourceStack)var0.getSource()).getLevel(), var1)) {
         throw LAUNCHER_BUSY.create();
      } else {
         return var1;
      }
   }

   private static int launcherMission(CommandContext<CommandSourceStack> var0, WeaponType var1, InboundCommand.Place var2, Waypoints var3) throws CommandSyntaxException {
      FixedLauncherBlockEntity var4 = idleLauncherAt(var0);
      ServerActions.Aim var5 = var2.aim(var0);
      CommandSourceStack var6 = (CommandSourceStack)var0.getSource();
      MutableComponent var7 = ServerActions.routeProblem(
         var6.getLevel(), (ServerPlayer)null, false, var1, new LaunchOrigin.Fixed(var4.getBlockPos()), var3, var5.point()
      );
      if (var7 != null) {
         var6.sendFailure(var7);
         return 0;
      } else {
         var4.setMission(new Mission(var1, count(var0), spread(var0), var5.target(), var5.point(), var3));
         var6.sendSuccess(var4::status, true);
         return 1;
      }
   }

   private static int loadLauncher(CommandContext<CommandSourceStack> var0, int var1) throws CommandSyntaxException {
      FixedLauncherBlockEntity var2 = launcherAt(var0);
      Mission var3 = var2.mission();
      if (var3 == null) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.translatable("inbound.fixed_launcher.no_mission.short"));
         return 0;
      } else {
         ItemStack var4 = var2.load(new ItemStack((ItemLike)var3.weapon().spec().munition().item().get(), var1));
         int var5 = var1 - var4.getCount();
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(() -> Component.translatable("inbound.fixed_launcher.loaded", new Object[]{var5}).append(" ").append(var2.status()), true);
         return var5;
      }
   }

   private static int launcherOwner(CommandContext<CommandSourceStack> var0, @Nullable ServerPlayer var1) throws CommandSyntaxException {
      FixedLauncherBlockEntity var2 = launcherAt(var0);
      var2.setOwner(var1 == null ? null : var1.getUUID());
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(
            () -> var1 == null
               ? Component.translatable("inbound.fixed_launcher.owner.none")
               : Component.translatable("inbound.fixed_launcher.owner", new Object[]{var1.getDisplayName()}),
            true
         );
      return 1;
   }

   private static boolean rules(CommandSourceStack var0) {
      return !var0.hasPermission(2);
   }

   private static int give(CommandContext<CommandSourceStack> var0, Collection<ServerPlayer> var1) {
      for (ServerPlayer var3 : var1) {
         if (!var3.getInventory().add(((DesignatorItem)ModItems.DESIGNATOR.get()).getDefaultInstance())) {
            var3.drop(((DesignatorItem)ModItems.DESIGNATOR.get()).getDefaultInstance(), false);
         }
      }

      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.given", new Object[]{var1.size()}), true);
      return var1.size();
   }

   private static int help(CommandContext<CommandSourceStack> var0) {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      var1.sendSystemMessage(Component.translatable("inbound.help.title").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}));

      for (int var2 = 1; var2 <= 16; var2++) {
         var1.sendSystemMessage(Component.translatable("inbound.help." + var2).withStyle(ChatFormatting.GRAY));
      }

      return 1;
   }

   private interface NukeAction {
      int run(CommandContext<CommandSourceStack> var1, Loadout.Nuke var2) throws CommandSyntaxException;
   }

   private interface Order {
      int run(CommandContext<CommandSourceStack> var1, InboundCommand.Path var2) throws CommandSyntaxException;
   }

   private record Path(@Nullable LaunchOrigin from, Waypoints via) {
      static final InboundCommand.Path NONE = new InboundCommand.Path((LaunchOrigin)null, Waypoints.NONE);
   }

   private interface Place {
      ServerActions.Aim aim(CommandContext<CommandSourceStack> var1);
   }
}
