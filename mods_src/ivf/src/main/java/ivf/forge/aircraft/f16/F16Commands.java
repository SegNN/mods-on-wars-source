package ivf.forge.aircraft.f16;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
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
public final class F16Commands {
   private F16Commands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("ivf")
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("f16").requires(s -> s.hasPermission(2)))
                        .executes(c -> spawn((CommandSourceStack)c.getSource(), false)))
                     .then(Commands.literal("air").executes(c -> spawn((CommandSourceStack)c.getSource(), true)))
               )
         );
   }

   private static int spawn(CommandSourceStack source, boolean air) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      ServerLevel level = source.getLevel();
      float yaw = player.getYRot();
      double r = Math.toRadians(yaw);
      double ahead = air ? 120.0 : 16.0;
      double x = player.getX() - Math.sin(r) * ahead;
      double z = player.getZ() + Math.cos(r) * ahead;
      int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      F16Entity e = F16Entity.spawn(level, x, air ? ground + 300 : ground, z, yaw);
      if (e == null) {
         throw new SimpleCommandExceptionType(Component.translatable("command.ivf_f16.no_room")).create();
      } else {
         if (air) {
            launch(e, yaw);
         }

         source.sendSuccess(() -> Component.translatable(air ? "command.ivf_f16.launched" : "command.ivf_f16.spawned"), false);
         return 1;
      }
   }

   public static void launch(F16Entity e, float yaw) {
      F16Assembly a = e.assembly();
      PhysicsWorld world = a.owner().physics();
      double heading = -Math.toRadians(yaw);
      Quat q = Quat.axisAngle(Vec3.Y, heading);
      Vec3 v = q.rotate(new Vec3(0.0, 0.0, 38.575));

      for (BodyHandle b : a.bodies()) {
         BodyState s = world.state(b);
         Vec3 p = a.fuselagePose()
            .position()
            .add(q.multiply(a.fuselagePose().rotation().conjugate()).rotate(s.position().subtract(a.fuselagePose().position())));
         Quat rot = q.multiply(a.fuselagePose().rotation().conjugate()).multiply(s.rotation());
         world.restoreLoosePose(b, new BodyState(p, rot, p.add(rot.rotate(world.definition(b).mass().center())), v, Vec3.ZERO, true));
      }

      e.militaryPower();
      a.aircraft().airframe().startEngine(1.0);
   }
}
