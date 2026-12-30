package com.flpv.server;

import com.flpv.FLPV;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.level.ExplosionEvent.Start;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVExplosions {
   private static final Set<String> BLASTS = Set.of(
      "strike", "shockwave", "fragment", "nuclear_blast", "player_nuclear_blast", "nuclear_thermal", "player_nuclear_thermal"
   );
   private static Boolean off;

   private FLPVExplosions() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("explosions_off.txt");
   }

   public static boolean off() {
      Boolean var0 = off;
      if (var0 == null) {
         off = var0 = Files.exists(file());
      }

      return var0;
   }

   public static void set(boolean var0) {
      off = var0;

      try {
         Files.createDirectories(file().getParent());
         if (var0) {
            Files.writeString(file(), "/fp explosions on");
         } else {
            Files.deleteIfExists(file());
         }
      } catch (Exception var2) {
         FLPV.LOGGER.warn("[FLPV] the state of the explosions is not saved: {}", var2.toString());
      }
   }

   public static boolean refuses(DamageSource var0) {
      return off() && isBlast(var0);
   }

   public static boolean isBlast(DamageSource var0) {
      if (var0 == null) {
         return false;
      } else if (var0.is(DamageTypeTags.IS_EXPLOSION)) {
         return true;
      } else {
         ResourceLocation var1 = var0.typeHolder().unwrapKey().map(var0x -> var0x.location()).orElse(null);
         return var1 != null && var1.getNamespace().equals("flpv") && BLASTS.contains(var1.getPath())
            ? true
            : var0.getDirectEntity() != null && var0.getDirectEntity().getClass().getSimpleName().contains("Shrapnel");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onStart(Start var0) {
      if (!var0.getLevel().isClientSide() && off()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonate(Detonate var0) {
      if (!var0.getLevel().isClientSide() && off()) {
         var0.getAffectedBlocks().clear();
         var0.getAffectedEntities().clear();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (!var0.getEntity().level().isClientSide() && refuses(var0.getSource())) {
         var0.setCanceled(true);
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("explosions").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> tell((CommandSourceStack)var0x.getSource(), false)))
               .then(Commands.literal("off").executes(var0x -> {
                  set(true);
                  return tell((CommandSourceStack)var0x.getSource(), true);
               })))
            .then(Commands.literal("on").executes(var0x -> {
               set(false);
               return tell((CommandSourceStack)var0x.getSource(), true);
            }))
      );
   }

   private static int tell(CommandSourceStack var0, boolean var1) {
      var0.sendSuccess(
         () -> Component.literal(
            off() ? "§a[Взрывы] Выключены: нет урона и разрушений. Включить: /fp explosions on" : "§a[Взрывы] Включены. Выключить: /fp explosions off"
         ),
         var1
      );
      return 1;
   }
}
