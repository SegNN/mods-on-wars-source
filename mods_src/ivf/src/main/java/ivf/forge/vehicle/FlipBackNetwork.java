package ivf.forge.vehicle;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FlipBackNetwork {
   public static final int RUNNING = 0;
   public static final int DONE = 1;
   public static final int STOPPED = 2;
   public static final int REFUSED = 3;
   public static final int NONE = 0;
   public static final int RELEASED = 1;
   public static final int FAR = 2;
   public static final int OCCUPIED = 3;
   public static final int UPRIGHT = 4;
   public static final int MOVING = 5;
   public static final int HELD = 6;
   public static final int BLOCKED = 7;
   public static final int GONE = 8;
   public static final int PLAYER = 9;
   public static final int BUSY = 10;
   public static final int LAST_REASON = 10;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "flip"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<FlipBackNetwork.State> clientReceiver = state -> {};

   private FlipBackNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, FlipBackNetwork.Hold.class, FlipBackNetwork::encodeHold, FlipBackNetwork::decodeHold, (h, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
               if (h.release()) {
                  VehicleFlipJobs.release(player);
               } else {
                  VehicleFlipJobs.hold(player, h.entity());
               }
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         1, FlipBackNetwork.State.class, (s, b) -> NetStats.counted("flip", b, () -> encodeState(s, b)), FlipBackNetwork::decodeState, (s, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientReceiver.accept(s));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public static void encodeHold(FlipBackNetwork.Hold h, FriendlyByteBuf b) {
      b.writeVarInt(h.entity());
      b.writeBoolean(h.release());
   }

   public static FlipBackNetwork.Hold decodeHold(FriendlyByteBuf b) {
      return new FlipBackNetwork.Hold(b.readVarInt(), b.readBoolean());
   }

   public static void encodeState(FlipBackNetwork.State s, FriendlyByteBuf b) {
      b.writeVarInt(s.entity());
      b.writeByte(s.state());
      b.writeVarInt(s.progress());
      b.writeByte(s.reason());
   }

   public static FlipBackNetwork.State decodeState(FriendlyByteBuf b) {
      return new FlipBackNetwork.State(b.readVarInt(), b.readUnsignedByte(), b.readVarInt(), b.readUnsignedByte());
   }

   public record Hold(int entity, boolean release) {
   }

   public record State(int entity, int state, int progress, int reason) {
      public State(int entity, int state, int progress, int reason) {
         if (state >= 0 && state <= 3 && progress >= 0 && progress <= 1000 && reason >= 0 && reason <= 10) {
            this.entity = entity;
            this.state = state;
            this.progress = progress;
            this.reason = reason;
         } else {
            throw new IllegalArgumentException("Flip-back state");
         }
      }
   }
}
