package com.flpv.inbound.command;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.grid.BlackoutWorld;
import com.flpv.inbound.grid.Blackouts;
import com.flpv.inbound.grid.ChunkSaves;
import com.flpv.inbound.grid.Node;
import com.flpv.inbound.grid.Outage;
import com.flpv.inbound.grid.PowerGrid;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.work.WorkScheduler;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class GridCommand {
   private static final DynamicCommandExceptionType NO_NODE = new DynamicCommandExceptionType(
      var0 -> Component.translatable("inbound.grid.no_node", new Object[]{var0})
   );

   private GridCommand() {
   }

   static LiteralArgumentBuilder<CommandSourceStack> build() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        "grid"
                     )
                     .requires(var0 -> var0.hasPermission(2)))
                  .then(Commands.literal("status").executes(GridCommand::status)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("node")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("add")
                                       .executes(var0 -> addNode(var0, BlockPos.containing(((CommandSourceStack)var0.getSource()).getPosition()), radius())))
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("pos", BlockPosArgument.blockPos())
                                             .executes(var0 -> addNode(var0, BlockPosArgument.getBlockPos(var0, "pos"), radius())))
                                          .then(
                                             Commands.argument("radius", IntegerArgumentType.integer(16, 16384))
                                                .executes(
                                                   var0 -> addNode(
                                                      var0, BlockPosArgument.getBlockPos(var0, "pos"), IntegerArgumentType.getInteger(var0, "radius")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(Commands.literal("remove").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GridCommand::removeNode))))
                        .then(Commands.literal("knockout").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GridCommand::knockOut))))
                     .then(Commands.literal("list").executes(GridCommand::listNodes))
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("blackout")
                     .executes(var0 -> blackout(var0, ((CommandSourceStack)var0.getSource()).getPosition(), radius())))
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("pos", Vec3Argument.vec3())
                           .executes(var0 -> blackout(var0, Vec3Argument.getVec3(var0, "pos"), radius())))
                        .then(
                           Commands.argument("radius", IntegerArgumentType.integer(16, 16384))
                              .executes(var0 -> blackout(var0, Vec3Argument.getVec3(var0, "pos"), IntegerArgumentType.getInteger(var0, "radius")))
                        )
                  )
            ))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("restore").executes(var0 -> restore(var0, (Vec3)null, 0)))
               .then(
                  Commands.literal("at")
                     .then(
                        Commands.argument("pos", Vec3Argument.vec3())
                           .then(
                              Commands.argument("radius", IntegerArgumentType.integer(1, 1000000))
                                 .executes(var0 -> restore(var0, Vec3Argument.getVec3(var0, "pos"), IntegerArgumentType.getInteger(var0, "radius")))
                           )
                     )
               )
         );
   }

   private static int radius() {
      return (Integer)InboundConfig.SERVER.gridNodeRadius.get();
   }

   private static int status(CommandContext<CommandSourceStack> var0) {
      int var1 = 0;
      int var2 = 0;
      int var3 = 0;
      int var4 = 0;

      for (ServerLevel var6 : ((CommandSourceStack)var0.getSource()).getServer().getAllLevels()) {
         PowerGrid var7 = PowerGrid.get(var6);
         var1 += var7.outages().size();

         for (Node var9 : var7.nodes()) {
            var2++;
         }

         if (ModAttachments.has(var6, ModAttachments.BLACKOUT_WORLD)) {
            int[] var31 = BlackoutWorld.get(var6).backlog();
            var3 += var31[0];
            var4 += var31[1];
         }
      }

      int var28 = var1;
      int var29 = var2;
      int var30 = var3;
      int var32 = var4;
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.status", new Object[]{var28, var29, var30, var32}), false);
      WorkClock var33 = Blackouts.clock(((CommandSourceStack)var0.getSource()).getServer());
      String var10 = String.format(Locale.ROOT, "%.2f", var33.estimateNanos() / 1000000.0);
      String var11 = String.format(Locale.ROOT, "%.2f", var33.largestRecentNanos() / 1000000.0);
      int var12 = var33.unitsLastTick();
      int var13 = (int)Math.round(WorkScheduler.gridCapNanos() / 1000000.0);
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.status_clock", new Object[]{var12, var13, var10, var11}), false);

      for (ServerLevel var15 : ((CommandSourceStack)var0.getSource()).getServer().getAllLevels()) {
         if (ModAttachments.has(var15, ModAttachments.BLACKOUT_WORLD)) {
            long[][] var16 = BlackoutWorld.get(var15).work();
            MutableComponent var17 = Component.empty();

            for (BlackoutWorld.Work var21 : BlackoutWorld.Work.values()) {
               long var22 = var16[0][var21.ordinal()];
               long var24 = var16[1][var21.ordinal()];
               if (var22 != 0L) {
                  if (!var17.getSiblings().isEmpty()) {
                     var17.append(", ");
                  }

                  String var26 = "inbound.grid.work." + var21.name().toLowerCase(Locale.ROOT);
                  var17.append(
                     var24 > 0L
                        ? Component.translatable(
                           "inbound.grid.work.timed", new Object[]{Component.translatable(var26), var22, String.format(Locale.ROOT, "%.1f", var24 / 1000000.0)}
                        )
                        : Component.translatable("inbound.grid.work.counted", new Object[]{Component.translatable(var26), var22})
                  );
               }
            }

            if (!var17.getSiblings().isEmpty()) {
               String var36 = var15.dimension().location().toString();
               ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.status_work", new Object[]{var36, 5, var17}), false);
               ChunkPos var38 = BlackoutWorld.get(var15).repeatedChunk();
               int var40 = BlackoutWorld.get(var15).repeatedTimes();
               if (var38 != null) {
                  ((CommandSourceStack)var0.getSource())
                     .sendSuccess(() -> Component.translatable("inbound.grid.status_head", new Object[]{var38.x, var38.z, var40}), false);
               }
            }
         }
      }

      long var34 = ChunkSaves.foreignReads(0);
      long var35 = ChunkSaves.foreignReads(1);
      if (var34 + var35 > 0L) {
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.status_reads", new Object[]{var34, var35}), false);
      }

      for (ServerLevel var39 : ((CommandSourceStack)var0.getSource()).getServer().getAllLevels()) {
         long var41 = var39.getGameTime();
         String var42 = var39.dimension().location().toString();

         for (Outage var43 : PowerGrid.get(var39).outages()) {
            long var25 = var43.restoreAt();
            MutableComponent var27 = var25 == Long.MAX_VALUE
               ? Component.translatable("inbound.grid.restore.never")
               : (
                  var25 <= var41
                     ? Component.translatable("inbound.grid.restore.now")
                     : Component.translatable("inbound.grid.restore.in", new Object[]{(var25 - var41 + 1199L) / 1200L})
               );
            ((CommandSourceStack)var0.getSource())
               .sendSuccess(
                  () -> Component.translatable(
                     "inbound.grid.outage", new Object[]{var43.id(), var42, Math.round(var43.x()), Math.round(var43.z()), Math.round(var43.radius()), var27}
                  ),
                  false
               );
         }
      }

      return var28;
   }

   private static int addNode(CommandContext<CommandSourceStack> var0, BlockPos var1, int var2) {
      int var3 = Math.min(var2, (Integer)InboundConfig.SERVER.gridMaxRadius.get());
      Node var4 = PowerGrid.get(((CommandSourceStack)var0.getSource()).getLevel()).addNode(var1, var3, false);
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(
            () -> Component.translatable("inbound.grid.node.added", new Object[]{var4.id(), var1.getX(), var1.getY(), var1.getZ(), var3}), true
         );
      return var4.id();
   }

   private static int removeNode(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      int var1 = IntegerArgumentType.getInteger(var0, "id");
      if (PowerGrid.get(((CommandSourceStack)var0.getSource()).getLevel()).removeNode(var1) == null) {
         throw NO_NODE.create(var1);
      } else {
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.node.removed", new Object[]{var1}), true);
         return 1;
      }
   }

   private static int knockOut(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      int var1 = IntegerArgumentType.getInteger(var0, "id");
      ServerLevel var2 = ((CommandSourceStack)var0.getSource()).getLevel();
      Node var3 = PowerGrid.get(var2).node(var1);
      if (var3 == null) {
         throw NO_NODE.create(var1);
      } else {
         Blackouts.knockOut(var2, var3);
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.node.knocked_out", new Object[]{var1}), true);
         return 1;
      }
   }

   private static int listNodes(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getLevel();
      PowerGrid var2 = PowerGrid.get(var1);
      int var3 = 0;

      for (Node var5 : var2.nodes()) {
         var3++;
         boolean var6 = var2.downOutage(var5.id(), var1.getGameTime()).isPresent();
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(
               () -> Component.translatable(
                  var6 ? "inbound.grid.node.down" : "inbound.grid.node.up",
                  new Object[]{
                     var5.id(),
                     var5.pos().getX(),
                     var5.pos().getY(),
                     var5.pos().getZ(),
                     Math.round(var5.radius()),
                     Component.translatable(var5.block() ? "inbound.grid.node.block" : "inbound.grid.node.marker")
                  }
               ),
               false
            );
      }

      if (var3 == 0) {
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.node.none"), false);
      }

      return var3;
   }

   private static int blackout(CommandContext<CommandSourceStack> var0, Vec3 var1, int var2) {
      Outage var3 = Blackouts.blackout(
         ((CommandSourceStack)var0.getSource()).getLevel(), var1, var2, (Double)InboundConfig.SERVER.gridCascadeSpeed.get() / 20.0, -1
      );
      ((CommandSourceStack)var0.getSource())
         .sendSuccess(
            () -> Component.translatable(
               "inbound.grid.blackout", new Object[]{var3.id(), Math.round(var1.x), Math.round(var1.z), Math.round(var3.radius())}
            ),
            true
         );
      return var3.id();
   }

   private static int restore(CommandContext<CommandSourceStack> var0, @Nullable Vec3 var1, int var2) {
      int var3 = 0;
      if (var1 == null) {
         for (ServerLevel var5 : ((CommandSourceStack)var0.getSource()).getServer().getAllLevels()) {
            var3 += Blackouts.restore(var5, (Vec3)null, 0.0);
         }
      } else {
         var3 = Blackouts.restore(((CommandSourceStack)var0.getSource()).getLevel(), var1, var2);
      }

      int var6 = var3;
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.grid.restored", new Object[]{var6}), true);
      return var6;
   }
}
