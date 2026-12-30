package com.flpv.compat;

import com.flpv.explosives.Explosives;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.entity.GrenadeEntity;
import com.flpv.explosives.entity.LepestokEntity;
import com.flpv.explosives.entity.Pmn1Entity;
import com.flpv.explosives.entity.Tm62MEntity;
import com.flpv.explosives.item.GrenadeItem;
import com.flpv.industry.FLPVSafeClip;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVDeathCause;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegistryObject;

public final class FLPVPusk {
   private static final String P = "§6[Пуск] §f";
   private static final Map<String, FLPVPusk.Charge> CHARGES = new LinkedHashMap<>();
   private static final Map<String, RegistryObject<Item>> GRENADES = new LinkedHashMap<>();

   private FLPVPusk() {
   }

   private static List<String> names() {
      ArrayList var0 = new ArrayList<>(List.of("mortar_shell", "mortar_shell_82"));
      var0.addAll(GRENADES.keySet());
      var0.addAll(List.of("lepestok", "pmn_1", "tm_62m"));
      var0.addAll(CHARGES.keySet());

      for (FLPVDronePusk.Kind var4 : FLPVDronePusk.Kind.values()) {
         var0.add(var4.id);
      }

      return var0;
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pusk").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> {
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(() -> Component.literal("§6[Пуск] §f/pusk <название>: " + String.join(", ", names())), false);
                     return 1;
                  }))
               .then(
                  Commands.argument("name", StringArgumentType.greedyString())
                     .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(names(), var1))
                     .executes(var0x -> run((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
               )
         );
   }

   private static int run(CommandSourceStack var0, String var1) {
      String var2Raw = var1.trim().toLowerCase(Locale.ROOT);
      var2Raw = var2Raw.substring(var2Raw.indexOf(58) + 1);

      String var2 = switch (var2Raw) {
         case "mortar", "mortar_120", "mortar_120_bomb" -> "mortar_shell";
         case "mortar_82", "mortar_82_bomb" -> "mortar_shell_82";
         default -> var2Raw;
      };

      for (FLPVDronePusk.Kind var6 : FLPVDronePusk.Kind.values()) {
         if (var6.id.equals(var2)) {
            return FLPVDronePusk.launch(var0, var6);
         }
      }

      if (!names().contains(var2)) {
         var0.sendFailure(Component.literal("§6[Пуск] §fне знаю «" + var1.trim() + "». Есть: " + String.join(", ", names())));
         return 0;
      } else {
         ServerPlayer var14 = var0.getPlayer();
         if (var14 == null) {
            var0.sendFailure(Component.literal("§6[Пуск] §fтолько игрок: место берётся по взгляду"));
            return 0;
         } else {
            ServerLevel var16 = var14.serverLevel();
            Vec3 var17 = var14.getEyePosition();
            Vec3 var18 = var14.getLookAngle();
            double var7 = FLPVDronePusk.loadedReach(var16, var17, var18);
            BlockHitResult var9 = var7 < 1.0
               ? null
               : FLPVSafeClip.clip(var16, new ClipContext(var17, var17.add(var18.scale(var7)), Block.COLLIDER, Fluid.ANY, var14));
            if (var9 != null && var9.getType() == Type.BLOCK) {
               Vec3 var10 = var9.getLocation().add(Vec3.atLowerCornerOf(var9.getDirection().getNormal()).scale(0.1));
               if (!burst(var16, var14, var2, var10)) {
                  var0.sendFailure(Component.literal("§6[Пуск] §f«" + var2 + "» не сработал: нужен IVF этой же сборки"));
                  return 0;
               } else {
                  var0.sendSuccess(
                     () -> Component.literal(
                        "§6[Пуск] §f" + var2 + ": " + Mth.floor(var10.x) + " " + Mth.floor(var10.y) + " " + Mth.floor(var10.z)
                     ),
                     true
                  );
                  FLPVActionLog.log(
                     var14.getGameProfile().getName(),
                     "Взрыв",
                     "админ: /pusk " + var2,
                     "цель " + Mth.floor(var10.x) + " " + Mth.floor(var10.y) + " " + Mth.floor(var10.z)
                  );
                  return 1;
               }
            } else {
               var0.sendFailure(Component.literal("§6[Пуск] §fпо взгляду нет блока: наведитесь на землю или постройку"));
               return 0;
            }
         }
      }
   }

   private static boolean burst(ServerLevel var0, ServerPlayer var1, String var2, Vec3 var3) {
      if (var2.startsWith("mortar_shell")) {
         return IvfFleet.mortarBomb(var0, var1, var2.equals("mortar_shell"), var3);
      } else {
         RegistryObject var4 = GRENADES.get(var2);
         if (var4 != null) {
            GrenadeItem var8 = (GrenadeItem)var4.get();
            GrenadeEntity var9 = new GrenadeEntity((EntityType<? extends ThrowableItemProjectile>)Explosives.GRENADE_ENTITY.get(), var1, var0);
            var9.setItem(new ItemStack(var8));
            var9.setConfiguration(
               1,
               false,
               var8.getShrapnelCount(),
               var8.getShrapnelDamage(),
               var8.getShrapnelRange(),
               var8.getBlastLethalRadius(),
               var8.getBlastMaxRadius(),
               var8.getShrapnelSpeedCap()
            );
            var9.setPos(var3);
            return var0.addFreshEntity(FLPVDeathCause.called(var9, var2));
         } else {
            Object var5 = switch (var2) {
               case "lepestok" -> new LepestokEntity(var0, var3.x, var3.y, var3.z, var1);
               case "pmn_1" -> new Pmn1Entity(var0, var3.x, var3.y, var3.z, var1);
               case "tm_62m" -> new Tm62MEntity(var0, var3.x, var3.y, var3.z, var1);
               default -> null;
            };
            if (var5 != null) {
               FLPVDeathCause.called((BaseMineEntity)var5, var2).detonate();
               return true;
            } else {
               FLPVPusk.Charge var6 = CHARGES.get(var2);
               FLPVDeathCause.charge(
                  var1,
                  var2,
                  () -> var0.explode(
                     null,
                     var0.damageSources().explosion(var1, var1),
                     null,
                     var3.x,
                     var3.y,
                     var3.z,
                     var6.power,
                     false,
                     var6.blocks ? ExplosionInteraction.BLOCK : ExplosionInteraction.NONE
                  )
               );
               if (var6.round != null) {
                  IvfFleet.launcherBurst(var0, var6.round, var3.x, var3.y, var3.z, 0.0, -1.0, 0.0);
               }

               return true;
            }
         }
      }
   }

   static {
      CHARGES.put("tnt", new FLPVPusk.Charge("Динамит", 4.0F, true, null));
      CHARGES.put("rpg18", new FLPVPusk.Charge("РПГ-18", 1.8F, true, "rpg18"));
      CHARGES.put("rpg26", new FLPVPusk.Charge("РПГ-26", 2.2F, true, "rpg26"));
      CHARGES.put("rpg29", new FLPVPusk.Charge("РПГ-29", 3.0F, true, "rpg29_he"));
      CHARGES.put("tnt_x4", new FLPVPusk.Charge("Связка динамита", 8.0F, true, null));
      CHARGES.put("tnt_x10", new FLPVPusk.Charge("Большой заряд", 12.0F, true, null));
      GRENADES.put("rgd_5", Explosives.RGD_5);
      GRENADES.put("f_1", Explosives.F_1);
      GRENADES.put("rgo", Explosives.RGO);
      GRENADES.put("rgn", Explosives.RGN);
      GRENADES.put("m67", Explosives.M67);
      GRENADES.put("l109a2", Explosives.L109A2);
      GRENADES.put("dm51a3", Explosives.DM51A3);
   }

   private record Charge(String label, float power, boolean blocks, String round) {
   }
}
