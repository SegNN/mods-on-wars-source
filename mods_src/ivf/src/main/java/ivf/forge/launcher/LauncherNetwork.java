package ivf.forge.launcher;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class LauncherNetwork {
   public static Consumer<LauncherNetwork.Blowback> clientBlowback = b -> {};
   public static Consumer<LauncherNetwork.Burst> clientBurst = b -> {};
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "launcher"), () -> "4", "4"::equals, "4"::equals
   );

   private LauncherNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, LauncherNetwork.Fire.class, (m, b) -> {
         b.writeVarInt(m.target() + 1);
         b.writeByte(m.mode());
      }, b -> new LauncherNetwork.Fire(b.readVarInt() - 1, b.readByte()), (m, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            if (c.getSender() != null) {
               LauncherServer.fire(c.getSender(), m.target(), m.mode());
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(1, LauncherNetwork.Reload.class, (m, b) -> {}, b -> new LauncherNetwork.Reload(), (m, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer p = c.getSender();
            if (p != null) {
               if (p.getVehicle() instanceof Zu23Entity gun) {
                  gun.reload(p);
               } else if (p.getVehicle() instanceof TowedGunEntity towed) {
                  towed.reload(p);
               } else {
                  LauncherServer.reload(p);
               }
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         2, LauncherNetwork.Trigger.class, (m, b) -> b.writeBoolean(m.down()), b -> new LauncherNetwork.Trigger(b.readBoolean()), (m, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               if (c.getSender() != null && c.getSender().getVehicle() instanceof Zu23Entity gun) {
                  gun.setTrigger(m.down());
               } else if (c.getSender() != null && c.getSender().getVehicle() instanceof TowedGunEntity towed) {
                  towed.setTrigger(m.down());
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         3,
         LauncherNetwork.Burst.class,
         (m, b) -> {
            b.writeUtf(m.profile(), 64);
            b.writeDouble(m.x());
            b.writeDouble(m.y());
            b.writeDouble(m.z());
            b.writeFloat(m.dx());
            b.writeFloat(m.dy());
            b.writeFloat(m.dz());
            b.writeVarInt(m.block());
            b.writeVarInt(m.hit());
            b.writeBoolean(m.atgm());
         },
         b -> new LauncherNetwork.Burst(
            b.readUtf(64),
            b.readDouble(),
            b.readDouble(),
            b.readDouble(),
            b.readFloat(),
            b.readFloat(),
            b.readFloat(),
            b.readVarInt(),
            b.readVarInt(),
            b.readBoolean()
         ),
         (m, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientBurst.accept(m));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         4, LauncherNetwork.Blowback.class, (m, b) -> b.writeByte(m.kind()), b -> new LauncherNetwork.Blowback(b.readByte()), (m, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientBlowback.accept(m));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public record Blowback(int kind) {
   }

   public record Burst(String profile, double x, double y, double z, float dx, float dy, float dz, int block, int hit, boolean atgm) {
   }

   public record Fire(int target, int mode) {
      public Fire(int target) {
         this(target, 0);
      }
   }

   public record Reload() {
   }

   public record Trigger(boolean down) {
   }
}
