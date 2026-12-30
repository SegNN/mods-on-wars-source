package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.HealthStage;
import com.flpv.vehicledmg.model.WreckTimer;
import com.flpv.vehicledmg.model.ZoneSpec;
import com.flpv.vehicledmg.model.ZoneType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONPart;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class VehicleDamageCommands {
   private VehicleDamageCommands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("vdmg").requires(var0x -> var0x.hasPermission(2));
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("debug").executes(var0x -> debug(var0x, null)))
               .then(Commands.literal("on").executes(var0x -> debug(var0x, true))))
            .then(Commands.literal("off").executes(var0x -> debug(var0x, false)))
      );
      var1.then(Commands.literal("info").executes(VehicleDamageCommands::info));
      var1.then(Commands.literal("last").executes(VehicleDamageCommands::last));
      var1.then(Commands.literal("list").executes(VehicleDamageCommands::list));
      var1.then(Commands.literal("reload").executes(VehicleDamageCommands::reload));
      var1.then(Commands.literal("destroy").executes(VehicleDamageCommands::destroy));
      var1.then(Commands.literal("repair").executes(VehicleDamageCommands::repair));
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("log").then(Commands.literal("on").executes(var0x -> log(var0x, true))))
            .then(Commands.literal("off").executes(var0x -> log(var0x, false)))
      );
      var1.then(
         Commands.literal("hit")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("ammo", StringArgumentType.word()).suggests((var0x, var1x) -> {
                     for (AmmoClass var5 : AmmoClass.values()) {
                        var1x.suggest(var5.name().toLowerCase(Locale.ROOT));
                     }

                     return var1x.buildFuture();
                  }).executes(var0x -> hit(var0x, 0.0)))
                  .then(
                     Commands.argument("damage", DoubleArgumentType.doubleArg(0.1, 10000.0))
                        .executes(var0x -> hit(var0x, DoubleArgumentType.getDouble(var0x, "damage")))
                  )
            )
      );
      var1.then(
         Commands.literal("blast")
            .then(
               Commands.argument("radius", DoubleArgumentType.doubleArg(0.5, 30.0))
                  .executes(var0x -> blast(var0x, DoubleArgumentType.getDouble(var0x, "radius")))
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("sound").executes(var0x -> sound(var0x, 30.0, 3.5)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("distance", DoubleArgumentType.doubleArg(0.0, 250.0))
                     .executes(var0x -> sound(var0x, DoubleArgumentType.getDouble(var0x, "distance"), 3.5)))
                  .then(
                     Commands.argument("power", DoubleArgumentType.doubleArg(1.0, 8.0))
                        .executes(var0x -> sound(var0x, DoubleArgumentType.getDouble(var0x, "distance"), DoubleArgumentType.getDouble(var0x, "power")))
                  )
            )
      );
      var0.getDispatcher().register(var1);
   }

   private static EntityVehicleF_Physics nearest(CommandSourceStack var0, double var1) {
      ServerLevel var3 = var0.getLevel();
      WrapperWorld var4 = WrapperWorld.getWrapperFor(var3);
      if (var4 == null) {
         return null;
      } else {
         Vec3 var5 = var0.getPosition();
         EntityVehicleF_Physics var6 = null;
         double var7 = var1 * var1;

         for (EntityVehicleF_Physics var10 : new ArrayList<>(var4.getEntitiesOfType(EntityVehicleF_Physics.class))) {
            if (var10 != null && var10.isValid) {
               double var11 = var10.position.x - var5.x;
               double var13 = var10.position.y - var5.y;
               double var15 = var10.position.z - var5.z;
               double var17 = var11 * var11 + var13 * var13 + var15 * var15;
               if (var17 < var7) {
                  var7 = var17;
                  var6 = var10;
               }
            }
         }

         return var6;
      }
   }

   private static void say(CommandContext<CommandSourceStack> var0, String var1) {
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var1), false);
   }

   private static void fail(CommandContext<CommandSourceStack> var0, String var1) {
      ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal(var1));
   }

   private static int debug(CommandContext<CommandSourceStack> var0, Boolean var1) {
      ServerPlayer var2 = ((CommandSourceStack)var0.getSource()).getPlayer();
      if (var2 == null) {
         fail(var0, "Только для игрока");
         return 0;
      } else {
         boolean var3;
         if (var1 == null) {
            var3 = VehicleDiagnostics.toggle(var2.getUUID());
         } else {
            VehicleDiagnostics.set(var2.getUUID(), var1);
            var3 = var1;
         }

         say(
            var0,
            "Диагностика попаданий по технике: "
               + (var3 ? "ВКЛ (точка попадания, поражённая часть, расчёт урона, проверка брони, причина отсутствия урона)" : "выкл")
         );
         return 1;
      }
   }

   private static int log(CommandContext<CommandSourceStack> var0, boolean var1) {
      VehicleDiagnostics.setLogToFile(var1);
      say(var0, "Запись каждого попадания в лог сервера: " + (var1 ? "ВКЛ" : "выкл"));
      return 1;
   }

   private static int info(CommandContext<CommandSourceStack> var0) {
      EntityVehicleF_Physics var1 = nearest((CommandSourceStack)var0.getSource(), 12.0);
      if (var1 == null) {
         fail(var0, "Рядом (12 блоков) нет техники");
         return 0;
      } else {
         VehicleState var2 = VehicleState.of(var1);
         ClassProfile var3 = VehicleProfiles.profile(var1);
         say(var0, VehicleLifecycle.describe(var1));
         say(
            var0,
            String.format(
               Locale.ROOT,
               "  масштаб урона %.2f, взрыв при уничтожении %.1f (%s), пороги: повреждена < %.0f%%, критическая < %.0f%%, огонь < %.0f%%",
               var3.damageScale,
               var3.explosion.power,
               var3.explosion.enabled ? "вкл" : "выкл",
               var3.stage.damagedBelow * 100.0,
               var3.stage.criticalBelow * 100.0,
               var3.stage.fireBelow * 100.0
            )
         );
         say(
            var0,
            String.format(
               Locale.ROOT,
               "  броня (мм, материал): лоб %s, борт %s, корма %s, крыша %s, днище %s, стекло %s",
               z(var3, ZoneType.ARMOR_FRONT),
               z(var3, ZoneType.ARMOR_SIDE),
               z(var3, ZoneType.ARMOR_REAR),
               z(var3, ZoneType.ARMOR_ROOF),
               z(var3, ZoneType.ARMOR_BELLY),
               z(var3, ZoneType.GLASS)
            )
         );

         for (APart var5 : new ArrayList<>(var1.allParts)) {
            if (var5 instanceof PartGroundDevice) {
               PartGroundDevice var6 = ZoneResolver.realDevice((PartGroundDevice)var5);
               if (var6 == var5) {
                  String var7 = VehicleState.slotKey(var6);
                  say(
                     var0,
                     String.format(
                        Locale.ROOT,
                        "  колесо #%s: шина %.0f/%.0f, крепление %.0f/%.0f%s",
                        var7,
                        var2.tire(var7),
                        var3.tire.health,
                        var2.mount(var7),
                        var3.wheelMount.health,
                        var6.flatVar.isActive ? " [СПУЩЕНО]" : ""
                     )
                  );
               }
            } else if (var5 instanceof PartGun) {
               String var9 = VehicleState.slotKey(var5);
               say(
                  var0,
                  String.format(
                     Locale.ROOT,
                     "  вооружение #%s: крепление %.0f/%.0f%s",
                     var9,
                     var2.weapon(var9),
                     var3.weapon.health,
                     var2.weaponDisabled(var9) ? " [ЗАКЛИНИЛО]" : ""
                  )
               );
            } else if (var5 instanceof PartEngine var10) {
               double var11 = ((JSONPart)var10.definition).general.health;
               say(
                  var0,
                  String.format(
                     Locale.ROOT,
                     "  двигатель: осталось %.0f%%, мощность %.0f%%",
                     var11 > 0.0 ? (1.0 - var10.damageVar.currentValue / var11) * 100.0 : 100.0,
                     ComponentEffects.powerFactor(var1, var10) * 100.0
                  )
               );
            }
         }

         if (!var2.lastHitSummary.isEmpty()) {
            say(var0, "  последнее попадание: " + var2.lastHitSummary);
         }

         return 1;
      }
   }

   private static String z(ClassProfile var0, ZoneType var1) {
      ZoneSpec var2 = var0.zone(var1);
      return String.format(Locale.ROOT, "%.0f %s", var2.thicknessMm, var2.material.name().toLowerCase(Locale.ROOT));
   }

   private static int last(CommandContext<CommandSourceStack> var0) {
      HitReport var1 = VehicleDiagnostics.last();
      if (var1 == null) {
         say(var0, "Попаданий ещё не было");
         return 1;
      } else {
         for (String var5 : var1.full().split("\n")) {
            say(var0, var5);
         }

         return 1;
      }
   }

   private static int list(CommandContext<CommandSourceStack> var0) {
      ServerLevel var1 = ((CommandSourceStack)var0.getSource()).getLevel();
      WrapperWorld var2 = WrapperWorld.getWrapperFor(var1);
      int var3 = 0;
      long var4 = VehicleDamageSettings.get().wreckLifetimeMs();

      for (EntityVehicleF_Physics var7 : new ArrayList<>(var2.getEntitiesOfType(EntityVehicleF_Physics.class))) {
         VehicleState var8 = VehicleState.of(var7);
         if (var8.isDestroyed()) {
            var3++;
            say(
               var0,
               String.format(
                  Locale.ROOT,
                  "  %s в (%.0f, %.0f, %.0f): удаление через %s",
                  VehicleProfiles.modelId(var7),
                  var7.position.x,
                  var7.position.y,
                  var7.position.z,
                  WreckTimer.format(WreckTimer.remainingMs(var8.destroyedAt(), VehicleLifecycle.now(), var4))
               )
            );
         }
      }

      say(var0, "Остовов в этом мире: " + var3);
      return var3;
   }

   private static int reload(CommandContext<CommandSourceStack> var0) {
      VehicleDamageSettings.load();
      VehicleDamageEvents.overrideIvDespawn();
      say(
         var0,
         "Конфиг vehicle_damage.json перечитан (" + VehicleDamageSettings.path() + "), система " + (VehicleDamageSettings.enabled() ? "ВКЛЮЧЕНА" : "ВЫКЛЮЧЕНА")
      );
      return 1;
   }

   private static int destroy(CommandContext<CommandSourceStack> var0) {
      EntityVehicleF_Physics var1 = nearest((CommandSourceStack)var0.getSource(), 12.0);
      if (var1 == null) {
         fail(var0, "Рядом нет техники");
         return 0;
      } else {
         boolean var2 = VehicleLifecycle.destroy(var1, ((CommandSourceStack)var0.getSource()).getEntity(), "команда /vdmg destroy");
         say(var0, var2 ? "Уничтожена: " + VehicleProfiles.modelId(var1) : "Уже была уничтожена, повторного взрыва нет");
         return var2 ? 1 : 0;
      }
   }

   private static int repair(CommandContext<CommandSourceStack> var0) {
      EntityVehicleF_Physics var1 = nearest((CommandSourceStack)var0.getSource(), 12.0);
      if (var1 == null) {
         fail(var0, "Рядом нет техники");
         return 0;
      } else {
         VehicleState var2 = VehicleState.of(var1);
         if (var2.isDestroyed()) {
            fail(var0, "Уничтоженный остов не чинится: он исчезнет по таймеру");
            return 0;
         } else {
            try (VehicleDamageGuard.Scope var3 = VehicleDamageGuard.enter()) {
               var1.damageVar.setTo(0.0, true);

               for (APart var5 : new ArrayList<>(var1.allParts)) {
                  var5.damageVar.setTo(0.0, true);
                  if (var5 instanceof PartGroundDevice) {
                     ((PartGroundDevice)var5).setFlatState(false);
                  }
               }
            }

            var2.clearComponents();
            VehicleLifecycle.sendState(var1, var2, true);
            say(var0, "Отремонтирована: " + VehicleProfiles.modelId(var1));
            return 1;
         }
      }
   }

   private static int hit(CommandContext<CommandSourceStack> var0, double var1) {
      CommandSourceStack var3 = (CommandSourceStack)var0.getSource();
      EntityVehicleF_Physics var4 = nearest(var3, 40.0);
      if (var4 == null) {
         fail(var0, "Нет техники в 40 блоках");
         return 0;
      } else {
         String var5 = StringArgumentType.getString(var0, "ammo");

         AmmoClass var6;
         try {
            var6 = AmmoClass.valueOf(var5.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException var23) {
            fail(var0, "Неизвестный класс боеприпаса: " + var5);
            return 0;
         }

         Vec3 var7 = var3.getEntity() != null ? var3.getEntity().getEyePosition() : var3.getPosition();
         Vec3 var8 = var3.getEntity() != null ? var3.getEntity().getLookAngle() : new Vec3(0.0, 0.0, 1.0);
         Point3D var9 = new Point3D(var7.x, var7.y, var7.z);
         Point3D var10 = new Point3D(var7.x + var8.x * 60.0, var7.y + var8.y * 60.0, var7.z + var8.z * 60.0);
         Collection var11 = var4.getHitBoxes(var9, var10, new BoundingBox(var9, var10), true);
         if (var11 != null && !var11.isEmpty()) {
            double var12 = var1 > 0.0 ? var1 : defaultDamage(var6);
            AmmoInfo var14 = AmmoInfo.of(var6, var12, "cmd/" + var6.name().toLowerCase(Locale.ROOT));
            Entity var15 = var3.getEntity();
            WrapperEntity var16 = var15 != null ? WrapperEntity.getWrapperFor(var15) : null;
            Point3D var17 = new Point3D(var8.x, var8.y, var8.z);
            VehicleDamageService.RayResult var18 = VehicleDamageService.applyRay(var4, var14, var11, var17, var16, var15, "CMD");

            for (String var22 : var18.report.full().split("\n")) {
               say(var0, var22);
            }

            return 1;
         } else {
            fail(var0, "Луч взгляда не пересёк ни одного хитбокса ближайшей техники (" + VehicleProfiles.modelId(var4) + "): смотрите на машину");
            return 0;
         }
      }
   }

   private static double defaultDamage(AmmoClass var0) {
      switch (var0) {
         case SMALL_ARMS:
            return 6.0;
         case RIFLE:
            return 9.0;
         case HEAVY_MG:
            return 70.0;
         case AUTOCANNON:
            return 40.0;
         case CANNON_AP:
         case CANNON_HE:
         case ATGM_HEAT:
         case ROCKET_HEAT:
            return 100.0;
         default:
            return 20.0;
      }
   }

   private static int blast(CommandContext<CommandSourceStack> var0, double var1) {
      CommandSourceStack var3 = (CommandSourceStack)var0.getSource();
      EntityVehicleF_Physics var4 = nearest(var3, 40.0);
      Vec3 var5 = var4 != null ? new Vec3(var4.position.x, var4.position.y + 0.5, var4.position.z) : var3.getPosition();
      var3.getLevel().explode(null, var5.x, var5.y, var5.z, (float)var1, false, ExplosionInteraction.NONE);
      say(var0, "Взрыв радиуса " + var1 + " у " + (var4 != null ? VehicleProfiles.modelId(var4) : "игрока"));
      HitReport var6 = VehicleDiagnostics.last();
      if (var6 != null) {
         for (String var10 : var6.full().split("\n")) {
            say(var0, var10);
         }
      }

      return 1;
   }

   private static int sound(CommandContext<CommandSourceStack> var0, double var1, double var3) {
      ServerPlayer var5 = ((CommandSourceStack)var0.getSource()).getPlayer();
      if (var5 == null) {
         fail(var0, "Только для игрока");
         return 0;
      } else {
         VehicleBlastSound.preview(var5, var1, var3);
         say(
            var0,
            String.format(
               Locale.ROOT,
               "Звук уничтожения техники: взрыв мощности %.1f в %.0f блоках перед тобой (слои: хлопок, гул, раскат, дальний удар). Дальность звука %.0f блоков.",
               var3,
               var1,
               VehicleDamageSettings.get().sound.maxDistance
            )
         );
         return 1;
      }
   }

   static HealthStage stageByName(String var0) {
      return HealthStage.valueOf(var0);
   }
}
