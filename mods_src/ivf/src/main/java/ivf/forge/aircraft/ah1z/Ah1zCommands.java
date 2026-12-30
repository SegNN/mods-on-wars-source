package ivf.forge.aircraft.ah1z;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.helictl.HelicopterControlServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class Ah1zCommands {
   private Ah1zCommands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("ivf")
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ah1z")
                                 .requires(s -> s.hasPermission(2)))
                              .executes(c -> spawn((CommandSourceStack)c.getSource())))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("engines").then(Commands.literal("start").executes(c -> engines(c, true))))
                                 .then(Commands.literal("stop").executes(c -> engines(c, false)))
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("rotor").then(Commands.literal("free").executes(c -> rotor(c, Double.NaN))))
                              .then(
                                 Commands.argument("percent", DoubleArgumentType.doubleArg(0.0, 120.0))
                                    .executes(c -> rotor(c, DoubleArgumentType.getDouble(c, "percent") / 100.0))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("loadout")
                                    .then(Commands.literal("hellfire").executes(c -> loadout(c, "hellfire"))))
                                 .then(Commands.literal("aim9").executes(c -> loadout(c, "aim9"))))
                              .then(Commands.literal("full").executes(c -> loadout(c, "full"))))
                           .then(Commands.literal("clear").executes(c -> loadout(c, "clear")))
                     )
               )
         );
   }

   private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      ServerLevel level = source.getLevel();
      float yaw = player.getYRot();
      double r = Math.toRadians(yaw);
      double x = player.getX() - Math.sin(r) * 16.0;
      double z = player.getZ() + Math.cos(r) * 16.0;
      int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      Ah1zEntity e = Ah1zEntity.spawn(level, x, ground, z, yaw);
      if (e == null) {
         throw new SimpleCommandExceptionType(Component.translatable("command.ivf_ah1z.no_room")).create();
      } else {
         source.sendSuccess(() -> Component.translatable("command.ivf_ah1z.spawned"), false);
         return 1;
      }
   }

   private static Ah1zEntity target(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      if (player.getVehicle() instanceof Ah1zEntity e) {
         return e;
      } else {
         Ah1zEntity best = null;
         double d = 4096.0;

         for (Ah1zEntity e : source.getLevel().getEntitiesOfClass(Ah1zEntity.class, player.getBoundingBox().inflate(64.0))) {
            double q = e.distanceToSqr(player);
            if (q < d) {
               d = q;
               best = e;
            }
         }

         if (best == null) {
            throw new SimpleCommandExceptionType(Component.translatable("command.ivf_ah1z.none")).create();
         } else {
            return best;
         }
      }
   }

   private static int engines(CommandContext<CommandSourceStack> c, boolean start) throws CommandSyntaxException {
      Ah1zEntity e = target((CommandSourceStack)c.getSource());
      HelicopterControlState s = HelicopterControlServer.state(e);
      HelicopterControls p = s.pilot();
      float lever = start ? 1.0F : 0.0F;
      s.set(
         new HelicopterControls(
            p.collective(),
            p.trimPitch(),
            p.trimRoll(),
            p.trimPedals(),
            p.trimPitch(),
            p.trimRoll(),
            p.trimPedals(),
            new float[]{lever, lever},
            start ? 3 : 0,
            p.aids(),
            p.rotorBrake(),
            false
         )
      );
      ((CommandSourceStack)c.getSource())
         .sendSuccess(() -> Component.translatable(start ? "command.ivf_ah1z.engines_start" : "command.ivf_ah1z.engines_stop"), false);
      return 1;
   }

   private static int rotor(CommandContext<CommandSourceStack> c, double fraction) throws CommandSyntaxException {
      Ah1zEntity e = target((CommandSourceStack)c.getSource());
      e.drive().hold(fraction);
      ((CommandSourceStack)c.getSource())
         .sendSuccess(
            () -> Double.isNaN(fraction)
               ? Component.translatable("command.ivf_ah1z.rotor_free")
               : Component.translatable("command.ivf_ah1z.rotor", new Object[]{Math.round(fraction * 100.0), Math.round(e.drive().rotorRpm())}),
            false
         );
      return 1;
   }

   private static int loadout(CommandContext<CommandSourceStack> c, String which) throws CommandSyntaxException {
      Ah1zEntity e = target((CommandSourceStack)c.getSource());

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         boolean tip = Ah1zPoints.tipStation(i);
         if ((!which.equals("hellfire") || !tip) && (!which.equals("aim9") || tip)) {
            StoreType type = which.equals("clear") ? null : (tip ? Ah1zStores.AIM9 : Ah1zStores.HELLFIRE_X4);
            e.hang(i, type == null ? Loadout.Slot.EMPTY : new Loadout.Slot(type, type.rounds(), 0.0));
         }
      }

      ((CommandSourceStack)c.getSource())
         .sendSuccess(() -> Component.translatable("command.ivf_ah1z.loadout", new Object[]{Math.round(e.loadout().storesMass())}), false);
      return 1;
   }
}
