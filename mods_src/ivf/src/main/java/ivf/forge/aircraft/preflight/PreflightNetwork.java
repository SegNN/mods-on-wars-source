package ivf.forge.aircraft.preflight;

import ivf.forge.aircraft.frame.AircraftEntity;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PreflightNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:preflight"), () -> "1", "1"::equals, "1"::equals);
   public static BiConsumer<Integer, CompoundTag> clientReceiver = (id, tag) -> {};

   private PreflightNetwork() {
   }

   static void register() {
      CHANNEL.messageBuilder(PreflightNetwork.Action.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder((a, b) -> {
            b.writeVarInt(a.entity());
            b.writeEnum(a.which());
            b.writeVarInt(a.arg());
         })
         .decoder(b -> new PreflightNetwork.Action(b.readVarInt(), (PreflightNetwork.Switch)b.readEnum(PreflightNetwork.Switch.class), b.readVarInt()))
         .consumerMainThread((a, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(a.entity()) instanceof AircraftEntity e) {
               Preflight.action(sender, e, a.which(), a.arg());
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(PreflightNetwork.State.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder((s, b) -> {
         b.writeVarInt(s.entity());
         b.writeNbt(s.tag());
      }).decoder(b -> new PreflightNetwork.State(b.readVarInt(), b.readNbt())).consumerMainThread((s, c) -> {
         if (s.tag() != null) {
            clientReceiver.accept(s.entity(), s.tag());
         }

         ((Context)c.get()).setPacketHandled(true);
      }).add();
   }

   public static void send(AircraftEntity e, PreflightNetwork.Switch which, int arg) {
      CHANNEL.sendToServer(new PreflightNetwork.Action(e.getId(), which, arg));
   }

   static void send(AircraftEntity e, CompoundTag tag) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), new PreflightNetwork.State(e.getId(), tag));
   }

   static void sendTo(ServerPlayer player, AircraftEntity e, CompoundTag tag) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PreflightNetwork.State(e.getId(), tag));
   }

   public static void receive(AircraftEntity e, CompoundTag tag) {
      Preflight.receive(e, tag);
   }

   public record Action(int entity, PreflightNetwork.Switch which, int arg) {
   }

   public record State(int entity, CompoundTag tag) {
   }

   public static enum Switch {
      BATTERY,
      PUMPS,
      GENERATORS,
      ENGINE_LEFT,
      ENGINE_RIGHT,
      JFS,
      THROTTLE,
      INS,
      MASTER,
      CAT,
      CHUTE,
      AUTOSTART,
      QUICK;
   }
}
