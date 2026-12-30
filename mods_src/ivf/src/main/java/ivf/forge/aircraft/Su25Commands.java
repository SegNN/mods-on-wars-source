package ivf.forge.aircraft;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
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
public final class Su25Commands {
   private Su25Commands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("ivf")
               .then(((LiteralArgumentBuilder)Commands.literal("su25").requires(s -> s.hasPermission(2))).executes(c -> spawn((CommandSourceStack)c.getSource())))
         );
   }

   private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      ServerLevel level = source.getLevel();
      float yaw = player.getYRot();
      double r = Math.toRadians(yaw);
      double x = player.getX() - Math.sin(r) * 14.0;
      double z = player.getZ() + Math.cos(r) * 14.0;
      int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      Su25Entity e = Su25Entity.spawn(level, x, ground, z, yaw);
      if (e == null) {
         throw new SimpleCommandExceptionType(Component.translatable("command.ivf_su25.no_room")).create();
      } else {
         source.sendSuccess(() -> Component.translatable("command.ivf_su25.spawned"), false);
         return 1;
      }
   }
}
