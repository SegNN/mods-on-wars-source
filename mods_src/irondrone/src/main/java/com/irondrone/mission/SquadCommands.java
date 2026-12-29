package com.irondrone.mission;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import org.jetbrains.annotations.Nullable;

public final class SquadCommands {
    private SquadCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
            .register(
                (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                    "squad"
                                                )
                                                .then(
                                                    Commands.literal("create")
                                                        .then(Commands.argument("name", StringArgumentType.greedyString()).executes(SquadCommands::create))
                                                ))
                                            .then(
                                                Commands.literal("add").then(Commands.argument("player", EntityArgument.player()).executes(SquadCommands::add))
                                            ))
                                        .then(
                                            ((LiteralArgumentBuilder)Commands.literal("accept").executes(ctx -> answer(ctx, true, null)))
                                                .then(
                                                    Commands.argument("from", StringArgumentType.greedyString())
                                                        .executes(ctx -> answer(ctx, true, StringArgumentType.getString(ctx, "from")))
                                                )
                                        ))
                                    .then(
                                        ((LiteralArgumentBuilder)Commands.literal("decline").executes(ctx -> answer(ctx, false, null)))
                                            .then(
                                                Commands.argument("from", StringArgumentType.greedyString())
                                                    .executes(ctx -> answer(ctx, false, StringArgumentType.getString(ctx, "from")))
                                            )
                                    ))
                                .then(Commands.literal("kick").then(Commands.argument("player", EntityArgument.player()).executes(SquadCommands::kick))))
                            .then(Commands.literal("leave").executes(SquadCommands::leave)))
                        .then(Commands.literal("info").executes(SquadCommands::info)))
                    .executes(SquadCommands::info)
            );
    }

    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Squads.sync(p.server);
            KillLog.send(p);
        }
    }

    private static int create(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        Squads data = Squads.get(((CommandSourceStack)ctx.getSource()).getServer());
        String name = StringArgumentType.getString(ctx, "name").trim();
        Squads.Squad mine = data.of(me.getUUID());
        if (mine != null) {
            return fail(ctx, "message.irondrone.squad.already", mine.name);
        } else if (name.isEmpty() || name.length() > 32) {
            return fail(ctx, "message.irondrone.squad.bad_name");
        } else if (data.named(name) != null) {
            return fail(ctx, "message.irondrone.squad.exists", name);
        } else {
            data.create(name, me.getUUID());
            Squads.sync(((CommandSourceStack)ctx.getSource()).getServer());
            return ok(ctx, "message.irondrone.squad.created", name);
        }
    }

    private static int add(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        ServerPlayer who = EntityArgument.getPlayer(ctx, "player");
        Squads data = Squads.get(((CommandSourceStack)ctx.getSource()).getServer());
        Squads.Squad mine = data.of(me.getUUID());
        if (mine == null) {
            return fail(ctx, "message.irondrone.squad.none");
        } else if (!me.getUUID().equals(mine.leader)) {
            return fail(ctx, "message.irondrone.squad.not_leader");
        } else if (who == me) {
            return fail(ctx, "message.irondrone.squad.self");
        } else {
            boolean sent = Squads.invite(me, who);
            Squads.sync(((CommandSourceStack)ctx.getSource()).getServer());
            return sent ? 1 : 0;
        }
    }

    private static int answer(CommandContext<CommandSourceStack> ctx, boolean yes, @Nullable String name) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        MinecraftServer server = ((CommandSourceStack)ctx.getSource()).getServer();
        UUID by = Squads.get(server).inviter(server, me.getUUID(), name);
        if (by == null) {
            return fail(ctx, "message.irondrone.squad.no_invite");
        } else {
            boolean done = yes ? Squads.accept(me, by) : Squads.decline(me, by);
            Squads.sync(server);
            return done ? 1 : 0;
        }
    }

    private static int kick(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        ServerPlayer who = EntityArgument.getPlayer(ctx, "player");
        Squads data = Squads.get(((CommandSourceStack)ctx.getSource()).getServer());
        Squads.Squad mine = data.of(me.getUUID());
        if (mine == null) {
            return fail(ctx, "message.irondrone.squad.none");
        } else if (!me.getUUID().equals(mine.leader)) {
            return fail(ctx, "message.irondrone.squad.not_leader");
        } else if (who != me && data.of(who.getUUID()) == mine) {
            data.remove(who.getUUID());
            Squads.sync(((CommandSourceStack)ctx.getSource()).getServer());
            who.sendSystemMessage(Component.translatable("message.irondrone.squad.kicked_you", new Object[]{mine.name}).withStyle(ChatFormatting.YELLOW));
            return ok(ctx, "message.irondrone.squad.kicked", who.getDisplayName());
        } else {
            return fail(ctx, "message.irondrone.squad.not_member", who.getDisplayName());
        }
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        Squads.Squad was = Squads.get(((CommandSourceStack)ctx.getSource()).getServer()).remove(me.getUUID());
        if (was == null) {
            return fail(ctx, "message.irondrone.squad.none");
        } else {
            Squads.sync(((CommandSourceStack)ctx.getSource()).getServer());
            return ok(ctx, "message.irondrone.squad.left", was.name);
        }
    }

    private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        MinecraftServer server = ((CommandSourceStack)ctx.getSource()).getServer();
        Squads.Squad mine = Squads.get(server).of(me.getUUID());
        if (mine == null) {
            return fail(ctx, "message.irondrone.squad.none");
        } else {
            StringBuilder names = new StringBuilder();

            for (UUID m : mine.members) {
                String name = server.getProfileCache() == null ? null : server.getProfileCache().get(m).<String>map(GameProfile::getName).orElse(null);
                if (names.length() > 0) {
                    names.append(", ");
                }

                names.append(name != null ? name : m.toString().substring(0, 8)).append(m.equals(mine.leader) ? " ★" : "");
            }

            return ok(ctx, "message.irondrone.squad.info", mine.name, names.toString());
        }
    }

    private static int ok(CommandContext<CommandSourceStack> ctx, String key, Object... args) {
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.translatable(key, args).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String key, Object... args) {
        ((CommandSourceStack)ctx.getSource()).sendFailure(Component.translatable(key, args));
        return 0;
    }
}
