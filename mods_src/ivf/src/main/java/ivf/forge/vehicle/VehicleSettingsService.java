package ivf.forge.vehicle;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VehicleSettingsService {
   private static final Logger LOG = LoggerFactory.getLogger("ivf");

   private VehicleSettingsService() {
   }

   public static boolean canChange(ServerPlayer player) {
      MinecraftServer server = player.getServer();
      return player.hasPermissions(2) || server != null && server.isSingleplayerOwner(player.getGameProfile());
   }

   public static boolean canChange(CommandSourceStack source) {
      return source.hasPermission(2) || source.getEntity() instanceof ServerPlayer player && canChange(player);
   }

   public static VehicleMode mode(MinecraftServer server) {
      return IvfSettings.get(server).mode();
   }

   public static Component name(VehicleMode mode) {
      return Component.translatable("screen.ivf.settings.mode." + mode.id());
   }

   public static TrackMode tracks(MinecraftServer server) {
      return IvfSettings.get(server).tracks();
   }

   public static Component name(TrackMode mode) {
      return Component.translatable("command.ivf.tracks." + mode.id());
   }

   public static void open(ServerPlayer player) {
      send(player, true);
   }

   public static boolean change(ServerPlayer player, VehicleMode requested) {
      if (!canChange(player)) {
         player.sendSystemMessage(Component.translatable("message.ivf.mode_operator_only"));
         LOG.warn("IVF vehicle mode change to {} refused for {}: not an operator", requested.id(), player.getGameProfile().getName());
         send(player, false);
         return false;
      } else {
         boolean changed = apply(player.server, requested, player.getGameProfile().getName());
         send(player, false);
         return changed;
      }
   }

   public static boolean apply(MinecraftServer server, VehicleMode mode, String by) {
      boolean changed = IvfSettings.get(server).set(mode);
      if (changed) {
         server.overworld().getDataStorage().save();
         LOG.info("IVF vehicle mode is now {} (set by {})", mode.id(), by);
         server.getPlayerList().broadcastSystemMessage(Component.translatable("message.ivf.mode_changed", new Object[]{name(mode), by}), false);
      }

      return changed;
   }

   public static boolean changeTracks(ServerPlayer player, TrackMode requested) {
      if (!canChange(player)) {
         player.sendSystemMessage(Component.translatable("message.ivf.tracks_operator_only"));
         LOG.warn("IVF track mode change to {} refused for {}: not an operator", requested.id(), player.getGameProfile().getName());
         send(player, false);
         return false;
      } else {
         return applyTracks(player.server, requested, player.getGameProfile().getName());
      }
   }

   public static boolean applyTracks(MinecraftServer server, TrackMode mode, String by) {
      boolean changed = IvfSettings.get(server).setTracks(mode);
      if (changed) {
         server.overworld().getDataStorage().save();
         LOG.info("IVF track mode is now {} (set by {})", mode.id(), by);
         server.getPlayerList().broadcastSystemMessage(Component.translatable("message.ivf.tracks_changed", new Object[]{name(mode), by}), false);

         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player, false);
         }
      }

      return changed;
   }

   private static void send(ServerPlayer player, boolean open) {
      IvfSettings settings = IvfSettings.get(player.server);
      VehicleNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> player),
            new VehicleNetwork.Settings(settings.mode().ordinal(), settings.tracks().ordinal(), canChange(player), open)
         );
   }
}
