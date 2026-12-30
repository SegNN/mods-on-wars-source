package com.flpv.inbound.command;

import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.strike.StrikeService;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class InbArsenal {
   private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(
      var0 -> Component.translatable("inbound.arsenal.unknown", new Object[]{var0})
   );
   private static final Map<String, InbArsenal.Entry> WEAPONS = new LinkedHashMap<>();
   private static final Map<String, String> ALIASES = new LinkedHashMap<>();

   private InbArsenal() {
   }

   private static void add(String var0, Supplier<? extends Item> var1, String... var2) {
      WEAPONS.put(var0, new InbArsenal.Entry(var0, var1));

      for (String var6 : var2) {
         ALIASES.put(var6, var0);
      }
   }

   static InbArsenal.Entry find(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      InbArsenal.Entry var2 = WEAPONS.get(var1);
      return var2 != null ? var2 : WEAPONS.get(ALIASES.get(var1));
   }

   static List<String> names() {
      ArrayList var0 = new ArrayList<>(WEAPONS.keySet());
      var0.add("all");
      var0.addAll(ALIASES.keySet());
      return var0;
   }

   static void register(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(Commands.literal("list").executes(InbArsenal::list));
      var0.then(
         Commands.literal("give")
            .then(
               Commands.argument("players", EntityArgument.players())
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("weapon", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(names(), var1))
                           .executes(var0x -> give(var0x, 1)))
                        .then(
                           Commands.argument("count", IntegerArgumentType.integer(1, 576))
                              .executes(var0x -> give(var0x, IntegerArgumentType.getInteger(var0x, "count")))
                        )
                  )
            )
      );
   }

   private static int list(CommandContext<CommandSourceStack> var0) {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      var1.sendSystemMessage(Component.translatable("inbound.arsenal.title").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}));

      for (InbArsenal.Entry var3 : WEAPONS.values()) {
         Item var4 = var3.item.get();
         ArrayList<String> var5 = new ArrayList<>();
         ALIASES.forEach((var2, var3x) -> {
            if (var3x.equals(var3.id)) {
               var5.add(var2);
            }
         });
         MutableComponent var6 = Component.literal(var3.id)
            .withStyle(ChatFormatting.GOLD)
            .append(Component.literal(var5.isEmpty() ? "" : " (" + String.join(", ", var5) + ")").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(" — ").withStyle(ChatFormatting.GRAY))
            .append(var4.getDescription().copy().withStyle(ChatFormatting.WHITE));
         var1.sendSystemMessage(var6);
         String var7 = var4.getDescriptionId() + ".tip";
         var1.sendSystemMessage(Component.literal("   ").append(Component.translatable(var7).withStyle(ChatFormatting.GRAY)));
      }

      var1.sendSystemMessage(Component.translatable("inbound.arsenal.usage").withStyle(ChatFormatting.YELLOW));
      return WEAPONS.size();
   }

   private static int give(CommandContext<CommandSourceStack> var0, int var1) throws CommandSyntaxException {
      Collection<ServerPlayer> var2 = EntityArgument.getPlayers(var0, "players");
      String var3 = StringArgumentType.getString(var0, "weapon");
      ArrayList<InbArsenal.Entry> var4 = new ArrayList<>();
      if (var3.equalsIgnoreCase("all")) {
         var4.addAll(WEAPONS.values());
      } else {
         InbArsenal.Entry var5 = find(var3);
         if (var5 == null) {
            throw UNKNOWN.create(var3);
         }

         var4.add(var5);
      }

      int var14 = 0;

      for (ServerPlayer var7 : var2) {
         for (InbArsenal.Entry var9 : var4) {
            Item var10 = var9.item.get();
            int var11 = var1;

            while (var11 > 0) {
               int var12 = Math.min(var11, var10.getMaxStackSize());
               ItemStack var13 = var10.getDefaultInstance();
               var13.setCount(var12);
               if ((!var7.getInventory().add(var13) || !var13.isEmpty()) && !var13.isEmpty()) {
                  var7.drop(var13, false);
               }

               var11 -= var12;
            }

            var14 += var1;
         }
      }

      Object var15 = var4.size() == 1 ? ((InbArsenal.Entry)var4.get(0)).item.get().getDescription() : Component.literal("all");
      int var16 = var14;
      ArrayList<String> var17 = new ArrayList<>();

      for (ServerPlayer var19 : var2) {
         var17.add(var19.getGameProfile().getName());
      }

      StrikeService.journal(
         ((CommandSourceStack)var0.getSource()).getTextName(),
         "Админ: /inb give " + (var4.size() == 1 ? ((InbArsenal.Entry)var4.get(0)).id : "all") + " ×" + var1,
         String.join(", ", var17)
      );
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.translatable("inbound.arsenal.given", new Object[]{var15, var1, var2.size(), var16}), true);
      return var14;
   }

   static {
      add("designator", ModItems.DESIGNATOR::get, "pda", "kpk", "remote");
      add("shahed", ModItems.SHAHED::get, "drone");
      add("lancet", ModItems.LANCET::get, "loiter");
      add("cruise_missile", ModItems.CRUISE_MISSILE::get, "missile");
      add("grad", ModItems.GRAD_ROCKETS::get, "grad_rockets", "rocket");
      add("bunker_buster", ModItems.BUNKER_BUSTER::get, "bomb", "bunker");
      add("icbm", ModItems.ICBM::get);
      add("nuclear_warhead", ModItems.NUCLEAR_WARHEAD::get, "warhead", "nuke");
      add("interceptor", ModItems.INTERCEPTOR::get, "sam_missile");
      add("sam", ModItems.SAM::get, "zrk");
      add("fixed_launcher", ModItems.FIXED_LAUNCHER::get, "launcher");
      add("geiger", ModItems.GEIGER_COUNTER::get, "geiger_counter");
      add("substation", ModItems.SUBSTATION::get);
   }

   record Entry(String id, Supplier<? extends Item> item) {
   }
}
