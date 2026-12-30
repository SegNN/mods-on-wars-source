package com.raiiiden.warborn.common.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.raiiiden.warborn.common.network.ModNetworking;
import com.raiiiden.warborn.common.network.OpenPatchAdjustPacket;
import com.raiiiden.warborn.common.network.OpenPatchMenuPacket;
import com.raiiiden.warborn.common.patch.PatchApplication;
import com.raiiiden.warborn.common.patch.PatchConfig;
import com.raiiiden.warborn.common.patch.PatchData;
import com.raiiiden.warborn.common.patch.PatchItemHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class PatchCommand {
   private static final SuggestionProvider<CommandSourceStack> PATCH_SUGGESTIONS = (context, builder) -> {
      for (PatchData patch : PatchConfig.getPatches()) {
         builder.suggest(patch.id());
      }

      return builder.buildFuture();
   };

   private PatchCommand() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)Commands.literal("fracturepoint")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "patch"
                                    )
                                    .executes(PatchCommand::openMenu))
                                 .then(Commands.literal("adjust").executes(PatchCommand::openAdjust)))
                              .then(((LiteralArgumentBuilder)Commands.literal("reload").requires(source -> source.hasPermission(2))).executes(PatchCommand::reload)))
                           .then(Commands.literal("list").executes(PatchCommand::list)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set").requires(source -> source.hasPermission(2)))
                              .then(
                                 Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("patch_id", StringArgumentType.word()).suggests(PATCH_SUGGESTIONS).executes(PatchCommand::setPatch))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("remove").requires(source -> source.hasPermission(2)))
                           .then(Commands.argument("player", EntityArgument.player()).executes(PatchCommand::removePatches))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("give").requires(source -> source.hasPermission(2)))
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .then(Commands.argument("patch_id", StringArgumentType.word()).suggests(PATCH_SUGGESTIONS).executes(PatchCommand::givePatchItem))
                        )
                  )
            )
      );
   }

   private static int openMenu(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
      ModNetworking.sendToPlayer(new OpenPatchMenuPacket(), player);
      return 1;
   }

   private static int openAdjust(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
      ModNetworking.sendToPlayer(new OpenPatchAdjustPacket(), player);
      return 1;
   }

   private static int reload(CommandContext<CommandSourceStack> context) {
      PatchServerEvents.reloadAndBroadcast(((CommandSourceStack)context.getSource()).getServer());
      ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable("warborn.command.patch_reload_success"), true);
      return 1;
   }

   private static int list(CommandContext<CommandSourceStack> context) {
      if (PatchConfig.getPatches().isEmpty()) {
         ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable("warborn.command.patch_list_empty"), false);
         return 1;
      } else {
         ((CommandSourceStack)context.getSource())
            .sendSuccess(() -> Component.translatable("warborn.command.patch_list_header", new Object[]{PatchConfig.getConfigVersion()}), false);

         for (PatchData patch : PatchConfig.getPatches()) {
            ((CommandSourceStack)context.getSource())
               .sendSuccess(() -> Component.literal(" - " + patch.id() + " [" + patch.slot() + ", " + patch.profile() + "]"), false);
         }

         return PatchConfig.getPatches().size();
      }
   }

   private static int setPatch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(context, "player");
      String patchId = StringArgumentType.getString(context, "patch_id");
      PatchData patchData = PatchConfig.getPatchById(patchId);
      if (patchData == null) {
         ((CommandSourceStack)context.getSource()).sendFailure(Component.translatable("warborn.command.unknown_patch", new Object[]{patchId}));
         return 0;
      } else {
         PatchApplication.Result result = PatchApplication.apply(player, patchId, false);
         if (result == PatchApplication.Result.SUCCESS) {
            ((CommandSourceStack)context.getSource())
               .sendSuccess(
                  () -> Component.translatable("warborn.command.set_patch_success", new Object[]{player.getName().getString(), patchId, patchData.slot()}), true
               );
            return 1;
         } else {
            ((CommandSourceStack)context.getSource()).sendFailure(PatchApplication.messageFor(result, patchId, patchData.slot()));
            return result == PatchApplication.Result.ALREADY_ON_ARMOR ? 1 : 0;
         }
      }
   }

   private static int givePatchItem(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(context, "player");
      String patchId = StringArgumentType.getString(context, "patch_id");
      if (PatchConfig.getPatchById(patchId) == null) {
         ((CommandSourceStack)context.getSource()).sendFailure(Component.translatable("warborn.command.unknown_patch", new Object[]{patchId}));
         return 0;
      } else {
         ItemStack stack = PatchItemHelper.createPatchStack(patchId);
         if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
         }

         ((CommandSourceStack)context.getSource())
            .sendSuccess(() -> Component.translatable("warborn.command.give_patch_success", new Object[]{player.getName().getString(), patchId}), true);
         return 1;
      }
   }

   private static int removePatches(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      ServerPlayer player = EntityArgument.getPlayer(context, "player");
      PatchApplication.removeAll(player, false);
      ((CommandSourceStack)context.getSource())
         .sendSuccess(() -> Component.translatable("warborn.command.remove_patches_success", new Object[]{player.getName().getString()}), true);
      return 1;
   }
}
