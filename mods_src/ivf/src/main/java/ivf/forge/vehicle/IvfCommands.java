package ivf.forge.vehicle;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.FuelTank;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class IvfCommands {
   private static final Map<UUID, Long> RECOVERED = new HashMap<>();
   private static final int RECOVER_COOLDOWN_TICKS = 600;

   private IvfCommands() {
   }

   private static CommandSyntaxException fail(String key, Object... args) {
      return new SimpleCommandExceptionType(Component.translatable(key, args)).create();
   }

   private static Component vehicleName(HumveeVariant variant) {
      return Component.translatable("entity.ivf." + variant.id());
   }

   private static Component paintName(HumveeVariant variant, HumveeLivery livery) {
      return VehiclePaints.paint(variant.family(), livery).map(p -> Component.translatable("paint.ivf." + p.id())).orElse(Component.empty());
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                                   "ivf"
                                                                                                                                                )
                                                                                                                                                .executes(
                                                                                                                                                   c -> help(
                                                                                                                                                      (CommandSourceStack)c.getSource()
                                                                                                                                                   )
                                                                                                                                                ))
                                                                                                                                             .then(
                                                                                                                                                Commands.literal(
                                                                                                                                                      "help"
                                                                                                                                                   )
                                                                                                                                                   .executes(
                                                                                                                                                      c -> help(
                                                                                                                                                         (CommandSourceStack)c.getSource()
                                                                                                                                                      )
                                                                                                                                                   )
                                                                                                                                             ))
                                                                                                                                          .then(
                                                                                                                                             ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                                      "bmp2"
                                                                                                                                                   )
                                                                                                                                                   .requires(
                                                                                                                                                      s -> s.hasPermission(
                                                                                                                                                         2
                                                                                                                                                      )
                                                                                                                                                   ))
                                                                                                                                                .executes(
                                                                                                                                                   c -> spawnTracked(
                                                                                                                                                      (CommandSourceStack)c.getSource(),
                                                                                                                                                      TrackedSpec.BMP2
                                                                                                                                                   )
                                                                                                                                                )
                                                                                                                                          ))
                                                                                                                                       .then(
                                                                                                                                          ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                                   "tracked"
                                                                                                                                                )
                                                                                                                                                .requires(
                                                                                                                                                   s -> s.hasPermission(
                                                                                                                                                      2
                                                                                                                                                   )
                                                                                                                                                ))
                                                                                                                                             .then(
                                                                                                                                                Commands.argument(
                                                                                                                                                      "model",
                                                                                                                                                      StringArgumentType.word()
                                                                                                                                                   )
                                                                                                                                                   .suggests(
                                                                                                                                                      (c, b) -> SharedSuggestionProvider.suggest(
                                                                                                                                                         TrackedSpec.all()
                                                                                                                                                            .stream()
                                                                                                                                                            .map(
                                                                                                                                                               TrackedSpec::entityId
                                                                                                                                                            ),
                                                                                                                                                         b
                                                                                                                                                      )
                                                                                                                                                   )
                                                                                                                                                   .executes(
                                                                                                                                                      c -> {
                                                                                                                                                         TrackedSpec spec = TrackedSpec.byEntityId(
                                                                                                                                                               StringArgumentType.getString(
                                                                                                                                                                  c,
                                                                                                                                                                  "model"
                                                                                                                                                               )
                                                                                                                                                            )
                                                                                                                                                            .orElseThrow(
                                                                                                                                                               () -> fail(
                                                                                                                                                                  "command.ivf.unknown_variant",
                                                                                                                                                                  Component.literal(
                                                                                                                                                                     StringArgumentType.getString(
                                                                                                                                                                        c,
                                                                                                                                                                        "model"
                                                                                                                                                                     )
                                                                                                                                                                  ),
                                                                                                                                                                  String.join(
                                                                                                                                                                     ", ",
                                                                                                                                                                     TrackedSpec.all()
                                                                                                                                                                        .stream()
                                                                                                                                                                        .map(
                                                                                                                                                                           TrackedSpec::entityId
                                                                                                                                                                        )
                                                                                                                                                                        .toList()
                                                                                                                                                                  )
                                                                                                                                                               )
                                                                                                                                                            );
                                                                                                                                                         return spawnTracked(
                                                                                                                                                            (CommandSourceStack)c.getSource(),
                                                                                                                                                            spec
                                                                                                                                                         );
                                                                                                                                                      }
                                                                                                                                                   )
                                                                                                                                             )
                                                                                                                                       ))
                                                                                                                                    .then(
                                                                                                                                       ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                                "m939"
                                                                                                                                             )
                                                                                                                                             .requires(
                                                                                                                                                s -> s.hasPermission(
                                                                                                                                                   2
                                                                                                                                                )
                                                                                                                                             ))
                                                                                                                                          .executes(
                                                                                                                                             c -> spawn(
                                                                                                                                                (CommandSourceStack)c.getSource(),
                                                                                                                                                HumveeVariant.M939,
                                                                                                                                                HumveeLivery.GREEN
                                                                                                                                             )
                                                                                                                                          )
                                                                                                                                    ))
                                                                                                                                 .then(
                                                                                                                                    ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                             "toyota"
                                                                                                                                          )
                                                                                                                                          .requires(
                                                                                                                                             s -> s.hasPermission(2)
                                                                                                                                          ))
                                                                                                                                       .executes(
                                                                                                                                          c -> spawn(
                                                                                                                                             (CommandSourceStack)c.getSource(),
                                                                                                                                             HumveeVariant.TOYOTA,
                                                                                                                                             HumveeLivery.GREEN
                                                                                                                                          )
                                                                                                                                       )
                                                                                                                                 ))
                                                                                                                              .then(
                                                                                                                                 civil(
                                                                                                                                    "scout",
                                                                                                                                    HumveeVariant.SCOUT
                                                                                                                                 )
                                                                                                                              ))
                                                                                                                           .then(
                                                                                                                              civil(
                                                                                                                                 "merc230",
                                                                                                                                 HumveeVariant.MERC230
                                                                                                                              )
                                                                                                                           ))
                                                                                                                        .then(
                                                                                                                           civil(
                                                                                                                              "fordmustang69",
                                                                                                                              HumveeVariant.FORDMUSTANG69
                                                                                                                           )
                                                                                                                        ))
                                                                                                                     .then(civil("quad", HumveeVariant.QUAD)))
                                                                                                                  .then(civil("uaz469", HumveeVariant.UAZ469)))
                                                                                                               .then(civil("uaz452", HumveeVariant.UAZ452)))
                                                                                                            .then(civil("vaz2107", HumveeVariant.VAZ2107)))
                                                                                                         .then(civil("paz3205", HumveeVariant.PAZ3205)))
                                                                                                      .then(civil("gazelle", HumveeVariant.GAZELLE)))
                                                                                                   .then(civil("landcruiser", HumveeVariant.LANDCRUISER)))
                                                                                                .then(civil("suburban", HumveeVariant.SUBURBAN)))
                                                                                             .then(civil("brdm2", HumveeVariant.BRDM2)))
                                                                                          .then(civil("ural4320", HumveeVariant.URAL4320)))
                                                                                       .then(civil("btr80", HumveeVariant.BTR80UP)))
                                                                                    .then(civil("btr80a", HumveeVariant.BTR80A)))
                                                                                 .then(civil("urals60", HumveeVariant.URAL4320_S60)))
                                                                              .then(civil("kamaz", HumveeVariant.KAMAZ4350)))
                                                                           .then(civil("grad", HumveeVariant.BM21)))
                                                                        .then(civil("himars", HumveeVariant.HIMARS)))
                                                                     .then(
                                                                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pitbike")
                                                                                 .requires(s -> s.hasPermission(2)))
                                                                              .executes(
                                                                                 c -> spawn(
                                                                                    (CommandSourceStack)c.getSource(),
                                                                                    HumveeVariant.PITBIKE,
                                                                                    HumveeLivery.GREEN
                                                                                 )
                                                                              ))
                                                                           .then(
                                                                              Commands.argument("paint", StringArgumentType.word())
                                                                                 .suggests(
                                                                                    (c, b) -> SharedSuggestionProvider.suggest(
                                                                                       HumveeVariant.PITBIKE
                                                                                          .paints()
                                                                                          .stream()
                                                                                          .map(VehiclePaints.Paint::id)
                                                                                          .toList(),
                                                                                       b
                                                                                    )
                                                                                 )
                                                                                 .executes(
                                                                                    c -> {
                                                                                       VehiclePaints.Paint paint = VehiclePaints.paint(
                                                                                             "pitbike", StringArgumentType.getString(c, "paint")
                                                                                          )
                                                                                          .orElseThrow(
                                                                                             () -> fail(
                                                                                                "command.ivf.paints",
                                                                                                String.join(
                                                                                                   ", ",
                                                                                                   HumveeVariant.PITBIKE
                                                                                                      .paints()
                                                                                                      .stream()
                                                                                                      .map(VehiclePaints.Paint::id)
                                                                                                      .toList()
                                                                                                )
                                                                                             )
                                                                                          );
                                                                                       return spawn(
                                                                                          (CommandSourceStack)c.getSource(),
                                                                                          HumveeVariant.PITBIKE,
                                                                                          paint.slot()
                                                                                       );
                                                                                    }
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     family(
                                                                        "humvee",
                                                                        HumveeVariant.M1167,
                                                                        Arrays.stream(HumveeVariant.values()).filter(v -> v.family().equals("humvee")).toList()
                                                                     )
                                                                  ))
                                                               .then(
                                                                  family(
                                                                     "tigr",
                                                                     HumveeVariant.TIGR_M1,
                                                                     Arrays.stream(HumveeVariant.values()).filter(v -> v.family().equals("tigr")).toList()
                                                                  )
                                                               ))
                                                            .then(
                                                               family(
                                                                  "maxxpro",
                                                                  HumveeVariant.MAXXPRO,
                                                                  Arrays.stream(HumveeVariant.values()).filter(v -> v.family().equals("maxxpro")).toList()
                                                               )
                                                            ))
                                                         .then(
                                                            family(
                                                               "varta",
                                                               HumveeVariant.VARTA,
                                                               Arrays.stream(HumveeVariant.values()).filter(v -> v.family().equals("varta")).toList()
                                                            )
                                                         ))
                                                      .then(
                                                         family(
                                                            "scorpion",
                                                            HumveeVariant.SCORPION_AGS,
                                                            List.of(HumveeVariant.SCORPION_AGS, HumveeVariant.SCORPION_KORD)
                                                         )
                                                      ))
                                                   .then(family("sprutb", HumveeVariant.SPRUTB, List.of(HumveeVariant.SPRUTB))))
                                                .then(
                                                   ((LiteralArgumentBuilder)Commands.literal("paint").requires(s -> s.hasPermission(2)))
                                                      .then(
                                                         Commands.argument("paint", StringArgumentType.word())
                                                            .suggests((c, b) -> {
                                                               List<String> ids;
                                                               try {
                                                                  ids = ((Paintable)targetAny((CommandSourceStack)c.getSource()))
                                                                     .paints()
                                                                     .stream()
                                                                     .map(VehiclePaints.Paint::id)
                                                                     .toList();
                                                               } catch (CommandSyntaxException var4) {
                                                                  ids = Arrays.stream(HumveeLivery.values()).map(HumveeLivery::id).toList();
                                                               }

                                                               return SharedSuggestionProvider.suggest(ids, b);
                                                            })
                                                            .executes(
                                                               c -> {
                                                                  Entity entity = targetAny((CommandSourceStack)c.getSource());
                                                                  Paintable vehicle = (Paintable)entity;
                                                                  VehiclePaints.Paint paint = VehiclePaints.paint(
                                                                        vehicle.paintFamily(), StringArgumentType.getString(c, "paint")
                                                                     )
                                                                     .orElseThrow(
                                                                        () -> fail(
                                                                           "command.ivf.paints",
                                                                           String.join(", ", vehicle.paints().stream().map(VehiclePaints.Paint::id).toList())
                                                                        )
                                                                     );
                                                                  vehicle.setPaint(paint.slot());
                                                                  ((CommandSourceStack)c.getSource())
                                                                     .sendSuccess(
                                                                        () -> Component.translatable(
                                                                           "command.ivf.painted",
                                                                           new Object[]{describe(entity), Component.translatable("paint.ivf." + paint.id())}
                                                                        ),
                                                                        false
                                                                     );
                                                                  return 1;
                                                               }
                                                            )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("kit").requires(s -> s.hasPermission(2)))
                                                   .then(
                                                      Commands.argument("kit", StringArgumentType.word())
                                                         .suggests((c, b) -> {
                                                            List<String> ids;
                                                            try {
                                                               ids = new ArrayList<>(
                                                                  kitTarget((CommandSourceStack)c.getSource())
                                                                     .fittingKits()
                                                                     .stream()
                                                                     .map(VehicleKit::id)
                                                                     .toList()
                                                               );
                                                               ids.add("none");
                                                            } catch (CommandSyntaxException var4) {
                                                               ids = Arrays.stream(VehicleKit.values()).map(VehicleKit::id).toList();
                                                            }

                                                            return SharedSuggestionProvider.suggest(ids, b);
                                                         })
                                                         .executes(
                                                            c -> {
                                                               Kitted vehicle = kitTarget((CommandSourceStack)c.getSource());
                                                               String id = StringArgumentType.getString(c, "kit");
                                                               if (id.equalsIgnoreCase("none")) {
                                                                  vehicle.setKits(List.of());
                                                                  ((CommandSourceStack)c.getSource())
                                                                     .sendSuccess(() -> Component.translatable("command.ivf.kits_removed"), false);
                                                                  return 1;
                                                               } else {
                                                                  VehicleKit kit = VehicleKit.parse(id)
                                                                     .filter(k -> vehicle.fittingKits().contains(k))
                                                                     .orElseThrow(
                                                                        () -> fail(
                                                                           "command.ivf.kits",
                                                                           String.join(", ", vehicle.fittingKits().stream().map(VehicleKit::id).toList())
                                                                        )
                                                                     );
                                                                  ArrayList<VehicleKit> kits = new ArrayList<>(vehicle.kits());
                                                                  if (!kits.remove(kit)) {
                                                                     kits.removeIf(k -> k.slot().equals(kit.slot()));
                                                                     kits.add(kit);
                                                                  }

                                                                  vehicle.setKits(kits);
                                                                  boolean fitted = vehicle.kits().contains(kit);
                                                                  ((CommandSourceStack)c.getSource())
                                                                     .sendSuccess(
                                                                        () -> Component.translatable(
                                                                           fitted ? "command.ivf.kit_fitted" : "command.ivf.kit_removed",
                                                                           new Object[]{Component.translatable("kit.ivf." + kit.id())}
                                                                        ),
                                                                        false
                                                                     );
                                                                  return 1;
                                                               }
                                                            }
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("list").executes(c -> list((CommandSourceStack)c.getSource(), 64)))
                                                .then(
                                                   Commands.argument("radius", IntegerArgumentType.integer(1, 512))
                                                      .executes(c -> list((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "radius")))
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("remove").requires(s -> s.hasPermission(2)))
                                                .executes(c -> remove((CommandSourceStack)c.getSource(), -1)))
                                             .then(
                                                Commands.argument("radius", IntegerArgumentType.integer(1, 256))
                                                   .executes(c -> remove((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "radius")))
                                             )
                                       ))
                                    .then(Commands.literal("recover").executes(c -> recover((CommandSourceStack)c.getSource()))))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("radio").requires(s -> s.hasPermission(2)))
                                       .then(Commands.literal("reload").executes(c -> VehicleRadio.reload((CommandSourceStack)c.getSource())))
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fuel").requires(s -> s.hasPermission(2)))
                                       .executes(c -> fuel((CommandSourceStack)c.getSource(), Double.NaN)))
                                    .then(
                                       Commands.argument("litres", DoubleArgumentType.doubleArg(0.0, 10000.0))
                                          .executes(c -> fuel((CommandSourceStack)c.getSource(), DoubleArgumentType.getDouble(c, "litres")))
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("netstat").requires(s -> s.hasPermission(2)))
                                    .executes(c -> netstat((CommandSourceStack)c.getSource())))
                                 .then(Commands.literal("reset").executes(c -> {
                                    NetStats.reset();
                                    ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.translatable("command.ivf.netstat_reset"), false);
                                    return 1;
                                 }))
                           ))
                        .then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vehtroop").requires(s -> s.hasPermission(2))).executes(c -> {
                           CommandSourceStack source = (CommandSourceStack)c.getSource();
                           boolean on = IvfSettings.get(source.getServer()).wrecks();
                           source.sendSuccess(
                              () -> Component.translatable(on ? "command.ivf.vehtroop_on_state" : "command.ivf.vehtroop_off_state", new Object[]{48}), false
                           );
                           return on ? 1 : 0;
                        })).then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                           CommandSourceStack source = (CommandSourceStack)c.getSource();
                           boolean on = BoolArgumentType.getBool(c, "on");
                           IvfSettings.get(source.getServer()).setWrecks(on);
                           source.getServer().overworld().getDataStorage().save();
                           source.sendSuccess(() -> Component.translatable(on ? "command.ivf.vehtroop_on" : "command.ivf.vehtroop_off", new Object[]{48}), true);
                           return 1;
                        }))))
                     .then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("icesnow").requires(s -> s.hasPermission(2))).executes(c -> {
                        CommandSourceStack source = (CommandSourceStack)c.getSource();
                        boolean on = IvfSettings.get(source.getServer()).winterGround();
                        source.sendSuccess(
                           () -> Component.translatable(on ? "command.ivf.icesnow_on_state" : "command.ivf.icesnow_off_state", new Object[]{0.5}), false
                        );
                        return on ? 1 : 0;
                     })).then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                        CommandSourceStack source = (CommandSourceStack)c.getSource();
                        boolean on = BoolArgumentType.getBool(c, "on");
                        IvfSettings.get(source.getServer()).setWinterGround(on);
                        source.getServer().overworld().getDataStorage().save();
                        source.sendSuccess(() -> Component.translatable(on ? "command.ivf.icesnow_on" : "command.ivf.icesnow_off", new Object[]{0.5}), true);
                        return 1;
                     }))))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("mode").executes(c -> {
                           VehicleSettingsService.open(((CommandSourceStack)c.getSource()).getPlayerOrException());
                           return 1;
                        }))
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("mode", StringArgumentType.word()).requires(VehicleSettingsService::canChange))
                              .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of(VehicleMode.REALISTIC.id(), VehicleMode.ARCADE.id()), b))
                              .executes(c -> {
                                 VehicleMode mode = VehicleMode.parse(StringArgumentType.getString(c, "mode"))
                                    .orElseThrow(() -> fail("command.ivf.mode_usage"));
                                 CommandSourceStack source = (CommandSourceStack)c.getSource();
                                 boolean changed = VehicleSettingsService.apply(source.getServer(), mode, source.getTextName());
                                 if (!changed) {
                                    source.sendSuccess(
                                       () -> Component.translatable("command.ivf.mode_already", new Object[]{VehicleSettingsService.name(mode)}), false
                                    );
                                 }

                                 return 1;
                              })
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tracks")
                           .executes(
                              c -> {
                                 CommandSourceStack source = (CommandSourceStack)c.getSource();
                                 source.sendSuccess(
                                    () -> Component.translatable(
                                       "command.ivf.tracks_now", new Object[]{VehicleSettingsService.name(VehicleSettingsService.tracks(source.getServer()))}
                                    ),
                                    false
                                 );
                                 return 1;
                              }
                           ))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("guard")
                                       .requires(VehicleSettingsService::canChange))
                                    .executes(c -> {
                                       CommandSourceStack source = (CommandSourceStack)c.getSource();
                                       boolean on = IvfSettings.get(source.getServer()).guard();
                                       source.sendSuccess(
                                          () -> Component.translatable(on ? "command.ivf.guard_on_state" : "command.ivf.guard_off_state", new Object[]{40}), false
                                       );
                                       return 1;
                                    }))
                                 .then(Commands.literal("on").executes(c -> {
                                    CommandSourceStack source = (CommandSourceStack)c.getSource();
                                    IvfSettings.get(source.getServer()).setGuard(true);
                                    source.getServer().overworld().getDataStorage().save();
                                    source.sendSuccess(() -> Component.translatable("command.ivf.guard_on"), true);
                                    return 1;
                                 })))
                              .then(Commands.literal("off").executes(c -> {
                                 CommandSourceStack source = (CommandSourceStack)c.getSource();
                                 IvfSettings.get(source.getServer()).setGuard(false);
                                 source.getServer().overworld().getDataStorage().save();
                                 source.sendSuccess(() -> Component.translatable("command.ivf.guard_off"), true);
                                 return 1;
                              }))
                        ))
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("tracks", StringArgumentType.word()).requires(VehicleSettingsService::canChange))
                           .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of(TrackMode.SIMPLE.id(), TrackMode.CHAIN.id()), b))
                           .executes(c -> {
                              TrackMode mode = TrackMode.parse(StringArgumentType.getString(c, "tracks")).orElseThrow(() -> fail("command.ivf.tracks_usage"));
                              CommandSourceStack source = (CommandSourceStack)c.getSource();
                              boolean changed = VehicleSettingsService.applyTracks(source.getServer(), mode, source.getTextName());
                              if (!changed) {
                                 source.sendSuccess(
                                    () -> Component.translatable("command.ivf.tracks_already", new Object[]{VehicleSettingsService.name(mode)}), false
                                 );
                              }

                              return 1;
                           })
                     )
               )
         );
   }

   private static int help(CommandSourceStack source) {
      boolean op = source.hasPermission(2);
      source.sendSuccess(() -> Component.translatable("command.ivf.help.title"), false);

      for (String line : List.of("mode", "list", "recover")) {
         source.sendSuccess(() -> Component.translatable("command.ivf.help." + line), false);
      }

      if (op) {
         for (String line : List.of("spawn", "bmp2", "paint", "kit", "fuel", "remove", "tracks", "netstat", "vehtroop", "icesnow", "radio")) {
            source.sendSuccess(() -> Component.translatable("command.ivf.help." + line), false);
         }
      }

      source.sendSuccess(() -> Component.translatable("command.ivf.help.keys", new Object[]{Component.keybind("key.ivf.controls")}), false);
      return 1;
   }

   private static List<Entity> vehicles(CommandSourceStack source, double radius) {
      Vec3 center = source.getPosition();
      AABB box = new AABB(center, center).inflate(radius);
      ArrayList<Entity> found = new ArrayList<>();
      found.addAll(source.getLevel().getEntitiesOfClass(HumveeEntity.class, box, v -> !v.isRemoved() && v.position().distanceTo(center) <= radius));
      found.addAll(source.getLevel().getEntitiesOfClass(Bmp2Entity.class, box, v -> !v.isRemoved() && v.position().distanceTo(center) <= radius));
      found.sort(Comparator.comparingDouble(v -> v.position().distanceTo(center)));
      return found;
   }

   private static Component describe(Entity vehicle) {
      return (Component)(vehicle instanceof HumveeEntity h
         ? vehicleName(h.variant())
         : (vehicle instanceof Bmp2Entity b ? Component.translatable("entity.ivf." + b.spec().entityId()) : Component.translatable("entity.ivf.bmp2")));
   }

   private static int spawnTracked(CommandSourceStack source, TrackedSpec spec) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      Vec3 v = p.getLookAngle();
      MutableComponent name = Component.translatable("entity.ivf." + spec.entityId());
      Bmp2Entity entity = Bmp2Entity.spawn(
         source.getLevel(), p.getX() + v.x * 7.0, p.getY() + 0.05, p.getZ() + v.z * 7.0, p.getYRot(), spec
      );
      if (entity == null) {
         throw fail("command.ivf.no_room", name);
      } else {
         source.sendSuccess(() -> Component.translatable("command.ivf.spawned_plain", new Object[]{name, (int)Math.round(spec.mass())}), false);
         return 1;
      }
   }

   private static int list(CommandSourceStack source, int radius) {
      List<Entity> found = vehicles(source, radius);
      Vec3 center = source.getPosition();
      if (found.isEmpty()) {
         source.sendSuccess(() -> Component.translatable("command.ivf.list_none", new Object[]{radius}), false);
         return 0;
      } else {
         source.sendSuccess(() -> Component.translatable("command.ivf.list_title", new Object[]{found.size(), radius}), false);

         for (Entity v : found.subList(0, Math.min(20, found.size()))) {
            int distance = (int)Math.round(v.position().distanceTo(center));
            source.sendSuccess(
               () -> Component.translatable(
                  "command.ivf.list_line",
                  new Object[]{describe(v), distance, v.getPassengers().size(), v.blockPosition().getX(), v.blockPosition().getY(), v.blockPosition().getZ()}
               ),
               false
            );
         }

         if (found.size() > 20) {
            source.sendSuccess(() -> Component.translatable("command.ivf.list_more", new Object[]{found.size() - 20}), false);
         }

         return found.size();
      }
   }

   private static int remove(CommandSourceStack source, int radius) throws CommandSyntaxException {
      List<Entity> doomed;
      if (radius < 0) {
         doomed = List.of(targetAny(source));
      } else {
         doomed = vehicles(source, radius).stream().filter(vx -> vx.getPassengers().isEmpty()).toList();
      }

      for (Entity v : doomed) {
         v.ejectPassengers();
         v.discard();
      }

      int count = doomed.size();
      source.sendSuccess(() -> Component.translatable("command.ivf.removed", new Object[]{count}), true);
      return count;
   }

   private static int recover(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      long now = source.getLevel().getGameTime();
      Long last = RECOVERED.get(player.getUUID());
      if (last != null && now - last < 600L && !source.hasPermission(2)) {
         throw fail("command.ivf.recover_cooldown", (600L - (now - last) + 19L) / 20L);
      } else {
         Entity vehicle = targetAny(source);
         if (vehicle instanceof HumveeEntity h && h.displayMode() || vehicle instanceof Bmp2Entity b && b.displayMode()) {
            throw fail("command.ivf.recover_exhibit");
         } else if (vehicle.getPassengers().stream().anyMatch(p -> p != player)) {
            throw fail("command.ivf.recover_occupied");
         } else {
            double speed = vehicle instanceof HumveeEntity h ? h.rig().speed() : ((Bmp2Entity)vehicle).rig().speed();
            if (Math.abs(speed) > 1.0) {
               throw fail("command.ivf.recover_moving");
            } else if (vehicle instanceof HumveeEntity hx && hx.isOverturned()) {
               throw fail("command.ivf.recover_overturned");
            } else {
               ServerLevel level = source.getLevel();
               float yaw = vehicle.getYRot();
               Component name = describe(vehicle);
               int bx = vehicle.blockPosition().getX();
               int bz = vehicle.blockPosition().getZ();
               if (player.getVehicle() == vehicle) {
                  player.stopRiding();
               }

               CompoundTag stored;
               BiFunction<Integer, int[], Boolean> place;
               Item item;
               if (vehicle instanceof HumveeEntity hx) {
                  HumveeVariant variant = hx.variant();
                  HumveeLivery livery = hx.livery();
                  stored = hx.takeAway();
                  item = VehicleRegistry.vehicleItem(variant);
                  place = (yx, xz) -> {
                     HumveeEntity placed = HumveeEntity.spawn(
                        level, xz[0] + 0.5, yx.intValue() + Math.max(0.25, variant.rootGround() + 0.1), xz[1] + 0.5, yaw, variant, livery
                     );
                     if (placed == null) {
                        return false;
                     } else {
                        placed.restoreStored(stored);
                        return true;
                     }
                  };
               } else {
                  Bmp2Entity b = (Bmp2Entity)vehicle;
                  TrackedSpec spec = b.spec();
                  stored = b.storedState();
                  b.ejectPassengers();
                  b.discard();
                  item = VehicleRegistry.trackedItem(spec);
                  place = (yx, xz) -> {
                     Bmp2Entity placed = Bmp2Entity.spawn(level, xz[0] + 0.5, yx.intValue() + 0.05, xz[1] + 0.5, yaw, spec);
                     if (placed == null) {
                        return false;
                     } else {
                        placed.restoreStored(stored);
                        return true;
                     }
                  };
               }

               for (int ring = 0; ring <= 6; ring++) {
                  for (int dx = -ring; dx <= ring; dx++) {
                     for (int dz = -ring; dz <= ring; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
                           int x = bx + dx;
                           int z = bz + dz;
                           int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                           if (place.apply(y, new int[]{x, z})) {
                              RECOVERED.put(player.getUUID(), now);
                              source.sendSuccess(() -> Component.translatable("command.ivf.recovered", new Object[]{name, x, y, z}), false);
                              return 1;
                           }
                        }
                     }
                  }
               }

               ItemStack stack = new ItemStack(item);
               stack.getOrCreateTag().merge(stored);
               if (!player.getInventory().add(stack)) {
                  player.drop(stack, false);
               }

               source.sendSuccess(() -> Component.translatable("command.ivf.recovered_item", new Object[]{name}), false);
               return 1;
            }
         }
      }
   }

   private static int netstat(CommandSourceStack source) {
      List<NetStats.Line> lines = NetStats.report();
      int players = source.getServer().getPlayerCount();
      double total = 0.0;
      source.sendSuccess(() -> Component.translatable("command.ivf.netstat_title", new Object[]{players}), false);

      for (NetStats.Line l : lines) {
         total += l.bytesPerSecond();
         source.sendSuccess(
            () -> Component.literal(
               String.format(
                  Locale.ROOT,
                  " %-18s %8.1f KB/s %7.1f pkt/s  avg %6.0f B  max %6d B",
                  l.channel(),
                  l.bytesPerSecond() / 1024.0,
                  l.packetsPerSecond(),
                  l.averagePacket(),
                  l.largestPacket()
               )
            ),
            false
         );
      }

      double sum = total;
      source.sendSuccess(() -> Component.translatable("command.ivf.netstat_total", new Object[]{String.format(Locale.ROOT, "%.1f", sum / 1024.0)}), false);
      return 1;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> family(String name, HumveeVariant first, List<HumveeVariant> variants) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(name).requires(s -> s.hasPermission(2)))
            .executes(c -> spawn((CommandSourceStack)c.getSource(), first, HumveeLivery.GREEN)))
         .then(
            ((RequiredArgumentBuilder)Commands.argument("variant", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(variants.stream().map(HumveeVariant::id).toList(), b))
                  .executes(c -> spawn((CommandSourceStack)c.getSource(), variant(StringArgumentType.getString(c, "variant"), variants), HumveeLivery.GREEN)))
               .then(
                  Commands.argument("paint", StringArgumentType.word())
                     .suggests((c, b) -> {
                        HumveeVariant chosen = HumveeVariant.parse(StringArgumentType.getString(c, "variant")).filter(variants::contains).orElse(first);
                        return SharedSuggestionProvider.suggest(chosen.paints().stream().map(VehiclePaints.Paint::id).toList(), b);
                     })
                     .executes(
                        c -> {
                           HumveeVariant variant = variant(StringArgumentType.getString(c, "variant"), variants);
                           VehiclePaints.Paint paint = VehiclePaints.paint(variant.family(), StringArgumentType.getString(c, "paint"))
                              .orElseThrow(() -> fail("command.ivf.paints", String.join(", ", variant.paints().stream().map(VehiclePaints.Paint::id).toList())));
                           return spawn((CommandSourceStack)c.getSource(), variant, paint.slot());
                        }
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> civil(String name, HumveeVariant variant) {
      List<String> paints = variant.paints().stream().map(VehiclePaints.Paint::id).toList();
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(name).requires(s -> s.hasPermission(2)))
            .executes(c -> spawn((CommandSourceStack)c.getSource(), variant, variant.paints().get(0).slot())))
         .then(
            Commands.argument("paint", StringArgumentType.word())
               .suggests((c, b) -> SharedSuggestionProvider.suggest(paints, b))
               .executes(
                  c -> {
                     VehiclePaints.Paint paint = VehiclePaints.paint(variant.family(), StringArgumentType.getString(c, "paint"))
                        .orElseThrow(() -> fail("command.ivf.paints", String.join(", ", paints)));
                     return spawn((CommandSourceStack)c.getSource(), variant, paint.slot());
                  }
               )
         );
   }

   private static HumveeVariant variant(String id, List<HumveeVariant> allowed) throws CommandSyntaxException {
      return HumveeVariant.parse(id)
         .filter(allowed::contains)
         .orElseThrow(() -> fail("command.ivf.unknown_variant", id, String.join(", ", allowed.stream().map(HumveeVariant::id).toList())));
   }

   private static int fuel(CommandSourceStack source, double litres) throws CommandSyntaxException {
      Entity vehicle = targetAny(source);
      FuelTank tank = FuelService.tank(vehicle);
      if (!Double.isNaN(litres)) {
         tank.set(litres);
         FuelService.changed(vehicle);
      }

      source.sendSuccess(
         () -> Component.translatable(
            "command.ivf.fuel",
            new Object[]{
               describe(vehicle), FuelService.litres(tank.litres()), FuelService.litres(tank.capacity()), FuelService.displayName(tank.spec().fuel().id())
            }
         ),
         !Double.isNaN(litres)
      );
      return 1;
   }

   private static HumveeEntity target(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      return p.getVehicle() instanceof HumveeEntity h
         ? h
         : p.level()
            .getEntitiesOfClass(HumveeEntity.class, p.getBoundingBox().inflate(8.0), hx -> !hx.isRemoved())
            .stream()
            .min(Comparator.comparingDouble(hx -> hx.distanceToSqr(p)))
            .orElseThrow(() -> fail("command.ivf.no_vehicle"));
   }

   private static Kitted kitTarget(CommandSourceStack source) throws CommandSyntaxException {
      if (targetAny(source) instanceof Kitted k) {
         return k;
      } else {
         throw fail("command.ivf.no_vehicle");
      }
   }

   private static Entity targetAny(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      return !(p.getVehicle() instanceof HumveeEntity) && !(p.getVehicle() instanceof Bmp2Entity)
         ? vehicles(source, 8.0).stream().findFirst().orElseThrow(() -> fail("command.ivf.no_vehicle"))
         : p.getVehicle();
   }

   private static int spawn(CommandSourceStack source, HumveeVariant variant, HumveeLivery livery) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      Vec3 v = p.getLookAngle();
      HumveeEntity vehicle = HumveeEntity.spawn(
         source.getLevel(),
         p.getX() + v.x * 5.0,
         p.getY() + Math.max(0.25, variant.rootGround() + 0.1),
         p.getZ() + v.z * 5.0,
         p.getYRot(),
         variant,
         livery
      );
      if (vehicle == null) {
         throw fail("command.ivf.no_room", vehicleName(variant));
      } else {
         source.sendSuccess(
            () -> Component.translatable("command.ivf.spawned", new Object[]{vehicleName(variant), paintName(variant, livery), (int)variant.curbMass()}), false
         );
         return 1;
      }
   }
}
